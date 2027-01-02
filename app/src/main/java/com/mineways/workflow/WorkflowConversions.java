package com.mineways.workflow;

import android.content.Context;

import com.mineways.ChunkerConverter;
import com.mineways.conv.ModelArchive;
import com.mineways.jobs.JobContext;
import com.mineways.p3d.P3DConvert;
import com.mineways.p3d.P3DPack;
import com.mineways.p3d.P3DToObj;
import com.mineways.p3d.P3DToObj3;
import com.mineways.p3d.P3d2Bb;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.function.DoubleConsumer;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** Adapts file-based P3D and Chunker engines to one workflow step directory. */
final class WorkflowConversions {
    private static final long MAX_WORLD_BYTES = 4L * 1024 * 1024 * 1024;
    private static final int MAX_WORLD_ENTRIES = 65_536;

    private WorkflowConversions() { }

    static void p3d(File source, File output, String name, int option, Runnable checkCancelled) throws Exception {
        long budget = Math.min(128L * 1024 * 1024, Runtime.getRuntime().maxMemory() / 4);
        if (source.length() > budget) throw new IOException("P3D 工程超过此次设备可处理的大小");
        try (ZipFile zip = new ZipFile(source)) {
            long expanded = 0;
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                checkCancelled.run();
                long size = entries.nextElement().getSize();
                if (size < 0 || size > budget - expanded) throw new IOException("P3D 工程展开后超过内存处理上限");
                expanded += size;
            }
        }
        byte[] raw = Files.readAllBytes(source.toPath());
        Files.createDirectories(output.toPath());
        if (option == 1 || option == 2) {
            P3d2Bb.Opts options = new P3d2Bb.Opts();
            options.rig = option == 2;
            options.rigPivot = options.rig;
            write(output, name + ".bbmodel", P3d2Bb.convert(raw, options).bbmodel, checkCancelled);
            return;
        }
        if (option == 3) {
            write(output, name + "_v20.prisma", P3DConvert.toV200(raw).zip, checkCancelled);
            return;
        }
        P3DPack.Pack pack = P3DPack.open(raw);
        P3DToObj.Result result = pack.version == P3DPack.V_300 ? P3DToObj3.convert(pack)
                : P3DToObj.convert(pack);
        if (result == null) throw new IOException("P3D 工程中没有可导出的网格");
        write(output, "model.obj", result.obj.getBytes(StandardCharsets.UTF_8), checkCancelled);
        write(output, "model.mtl", result.mtl.getBytes(StandardCharsets.UTF_8), checkCancelled);
        for (Map.Entry<String, byte[]> texture : result.textures.entrySet()) {
            String path = texture.getKey().replace('\\', '/');
            String basename = path.substring(path.lastIndexOf('/') + 1);
            write(output, basename, texture.getValue(), checkCancelled);
        }
    }

    private static void write(File output, String name, byte[] data, Runnable checkCancelled) throws IOException {
        checkCancelled.run();
        if (data == null || name.isEmpty() || name.equals(".") || name.equals("..")) {
            throw new IOException("P3D 工程没有生成可用文件");
        }
        Path target = output.toPath().resolve(name).normalize();
        if (!output.toPath().equals(target.getParent())) throw new IOException("P3D 文件名无效");
        if (Files.exists(target) && !Arrays.equals(data, Files.readAllBytes(target))) {
            throw new IOException("P3D 工程包含不同的同名贴图：" + name);
        }
        Files.write(target, data);
    }

    static boolean world(Context context, File source, File scratch, File target, String format, JobContext job,
            DoubleConsumer progress) throws IOException {
        try {
            Path input = new File(scratch, "input").toPath();
            try (ZipFile zip = new ZipFile(source)) {
                if (!unpackWorld(zip, input, job::throwIfCancelled)) return false;
            }
            File output = new File(scratch, "converted");
            String[] failure = new String[1];
            boolean[] cancelled = new boolean[1];
            ChunkerConverter.convertBlocking(context, input.toFile(), output, format,
                    new ChunkerConverter.ProgressListener() {
                        @Override public void onProgress(double value) { progress.accept(value); }
                        @Override public void onSuccess(String message) { }
                        @Override public void onFailure(String message) { failure[0] = message; }
                        @Override public void onCancelled() { cancelled[0] = true; }
                    }, job::isCancelled);
            job.throwIfCancelled();
            if (cancelled[0]) throw new CancellationException();
            if (failure[0] != null) throw new IOException(failure[0]);
            if (!new File(output, "level.dat").isFile()) throw new IOException("转换未生成有效的存档");
            packWorld(output.toPath(), target.toPath(), job);
            return true;
        } finally {
            ModelArchive.deleteTree(scratch);
        }
    }

    /** Normalizes a single world folder inside a ZIP so Chunker receives a directory with level.dat at its root. */
    static boolean unpackWorld(ZipFile zip, Path output, Runnable checkCancelled) throws IOException {
        String prefix = null;
        Enumeration<? extends ZipEntry> entries = zip.entries();
        while (entries.hasMoreElements()) {
            checkCancelled.run();
            ZipEntry entry = entries.nextElement();
            String name = entry.getName();
            if (entry.isDirectory() || name.startsWith("__MACOSX/")) continue;
            if (!name.equals("level.dat") && !name.endsWith("/level.dat")) continue;
            if (prefix != null) throw new IOException("一个压缩包只能包含一个存档，请分别打包再转换");
            prefix = name.substring(0, name.length() - "level.dat".length());
        }
        if (prefix == null) return false;
        entries = zip.entries();
        Set<String> files = new HashSet<>();
        byte[] buffer = new byte[64 * 1024];
        long total = 0;
        while (entries.hasMoreElements()) {
            checkCancelled.run();
            ZipEntry entry = entries.nextElement();
            String name = entry.getName();
            if (entry.isDirectory() || !name.startsWith(prefix) || name.startsWith("__MACOSX/")) continue;
            String relative = name.substring(prefix.length());
            if (relative.isEmpty() || relative.indexOf('\\') >= 0 || relative.indexOf(':') >= 0
                    || Arrays.asList(relative.split("/", -1)).contains("..")) {
                throw new IOException("存档压缩包包含无效文件路径");
            }
            Path file = output.resolve(relative).normalize();
            if (!file.startsWith(output) || file.equals(output)
                    || !files.add(output.relativize(file).toString().toLowerCase(Locale.ROOT))) {
                throw new IOException("存档压缩包包含无效或重复的文件路径");
            }
            if (files.size() > MAX_WORLD_ENTRIES) throw new IOException("存档压缩包文件数超过上限");
            if (entry.getSize() > MAX_WORLD_BYTES - total) throw new IOException("存档展开后超过 4 GiB 上限");
            Files.createDirectories(file.getParent());
            try (InputStream in = zip.getInputStream(entry); OutputStream out = Files.newOutputStream(file)) {
                int size;
                while ((size = in.read(buffer)) != -1) {
                    checkCancelled.run();
                    total += size;
                    if (total > MAX_WORLD_BYTES) throw new IOException("存档展开后超过 4 GiB 上限");
                    out.write(buffer, 0, size);
                }
            }
        }
        return Files.isRegularFile(output.resolve("level.dat"));
    }

    private static void packWorld(Path source, Path target, JobContext job) throws IOException {
        Files.createDirectories(target.getParent());
        try (Stream<Path> paths = Files.walk(source);
             ZipOutputStream out = new ZipOutputStream(new BufferedOutputStream(Files.newOutputStream(target)))) {
            byte[] buffer = new byte[64 * 1024];
            for (Path file : (Iterable<Path>) paths.filter(Files::isRegularFile)::iterator) {
                job.throwIfCancelled();
                out.putNextEntry(new ZipEntry(source.relativize(file).toString().replace(File.separatorChar, '/')));
                try (InputStream in = Files.newInputStream(file)) {
                    int size;
                    while ((size = in.read(buffer)) != -1) {
                        job.throwIfCancelled();
                        out.write(buffer, 0, size);
                    }
                }
                out.closeEntry();
            }
        }
    }
}
