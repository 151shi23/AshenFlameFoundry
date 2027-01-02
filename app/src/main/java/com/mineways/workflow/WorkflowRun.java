package com.mineways.workflow;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;

import com.mineways.conv.ConvRouting;
import com.mineways.conv.FmtConv;
import com.mineways.conv.ImageConvert;
import com.mineways.conv.ModelArchive;
import com.mineways.jobs.JobContext;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

final class WorkflowRun {
    static final String KIND = "workflow";
    static final int MAX_INPUTS = 200;
    private static final Set<String> DOCUMENT_TYPES = new HashSet<>(Arrays.asList("txt", "md", "pdf",
            "csv", "tsv", "json", "xml", "yaml", "yml", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "html"));
    private static final Set<String> VIDEO_TYPES = new HashSet<>(Arrays.asList("mp4", "mov", "mkv",
            "webm", "avi", "mpeg", "mpg", "m4v", "flv", "wmv", "ts"));
    private static final Set<String> MODEL_TYPES = new HashSet<>(Arrays.asList("glb", "stl", "ply", "obj",
            "mtl", "fbx", "gltf", "blend", "dae", "3ds", "pmx", "prisma", "bbmodel"));

    private final File root;
    private final Context context;
    private final ContentResolver resolver;
    private final JobContext job;
    private final int stageCount;

    static final class Asset {
        final String diskPath;
        final String archivePath;

        Asset(String diskPath, String archivePath) {
            this.diskPath = diskPath;
            this.archivePath = archivePath;
        }
    }

    WorkflowRun(Context context, String id, List<WorkflowStep> steps, JobContext job) {
        root = folder(context, id);
        this.context = context;
        resolver = context.getContentResolver();
        this.job = job;
        stageCount = steps.size() + 2;
    }

    static File folder(Context context, String id) {
        return new File(new File(context.getCacheDir(), "workflows"), id);
    }

    static void removeOldRuns(Context context, String current) {
        File[] folders = folder(context, current).getParentFile().listFiles();
        if (folders == null) return;
        for (File folder : folders) {
            if (!folder.getName().equals(current)) ModelArchive.deleteTree(folder);
        }
    }

    static File archive(Context context, String id) {
        return new File(folder(context, id), "result.zip");
    }

    void run(List<Uri> inputs, List<WorkflowStep> steps) throws Exception {
        File zip = new File(root, "result.zip");
        if (!zip.isFile()) {
            directory(root);
            List<Asset> assets = checkpoint(0, "导入文件", dir -> importFiles(dir, inputs));
            for (int index = 0; index < steps.size(); index++) {
                WorkflowStep step = steps.get(index);
                int stage = index + 1;
                final List<Asset> previous = assets;
                assets = checkpoint(stage, step.kind.title, dir -> process(dir, previous, step, stage));
            }
            List<Asset> finished = assets;
            writeArchive(root, zip, finished, job::throwIfCancelled, (index, name) ->
                    progress(stageCount - 1, index, finished.size(), "生成 ZIP · " + name));
        }
        for (int index = 0; index < stageCount - 1; index++) {
            ModelArchive.deleteTree(new File(root, "stage-" + index));
        }
        job.result("结果已生成，可在工作流中心保存 ZIP");
    }

    private interface Stage {
        List<Asset> run(File directory) throws Exception;
    }

    private List<Asset> checkpoint(int index, String label, Stage work) throws Exception {
        job.throwIfCancelled();
        File dir = new File(root, "stage-" + index);
        File checkpoint = new File(dir, "complete.json");
        if (checkpoint.isFile()) {
            List<Asset> assets = readCheckpoint(checkpoint);
            if (assets != null) {
                job.progress((index + 1f) / stageCount, label + " · 已完成");
                return assets;
            }
        }
        for (int later = index + 1; later < stageCount - 1; later++) {
            Files.deleteIfExists(new File(root, "stage-" + later + "/complete.json").toPath());
        }
        ModelArchive.deleteTree(dir);
        if (dir.exists()) {
            throw new IOException("无法清理上次未完成的步骤：" + label);
        }
        directory(dir);
        job.progress(index / (float) stageCount, label);
        boolean complete = false;
        try {
            List<Asset> assets = work.run(dir);
            job.throwIfCancelled();
            JSONArray entries = new JSONArray();
            for (Asset asset : assets) {
                entries.put(new JSONObject().put("file", asset.diskPath).put("name", asset.archivePath));
            }
            File temporary = new File(dir, "checkpoint.tmp");
            Files.write(temporary.toPath(), entries.toString().getBytes(StandardCharsets.UTF_8));
            Files.move(temporary.toPath(), checkpoint.toPath(), StandardCopyOption.ATOMIC_MOVE);
            complete = true;
            return assets;
        } catch (IOException error) {
            throw new IOException(label + "：" + error.getMessage(), error);
        } finally {
            if (!complete) ModelArchive.deleteTree(dir);
        }
    }

    private List<Asset> readCheckpoint(File checkpoint) {
        try {
            JSONArray entries = new JSONArray(new String(Files.readAllBytes(checkpoint.toPath()),
                    StandardCharsets.UTF_8));
            List<Asset> assets = new ArrayList<>();
            for (int index = 0; index < entries.length(); index++) {
                JSONObject entry = entries.getJSONObject(index);
                String diskPath = entry.getString("file");
                if (!new File(root, diskPath).isFile()) return null;
                assets.add(new Asset(diskPath, entry.getString("name")));
            }
            return assets.isEmpty() ? null : assets;
        } catch (IOException | org.json.JSONException error) {
            return null;
        }
    }

    private List<Asset> importFiles(File dir, List<Uri> inputs) throws IOException {
        List<Asset> assets = new ArrayList<>();
        Set<String> names = new HashSet<>();
        File files = new File(dir, "files");
        directory(files);
        for (int index = 0; index < inputs.size(); index++) {
            job.throwIfCancelled();
            Uri uri = inputs.get(index);
            String name = uniqueName(names, documentName(uri, index));
            progress(0, index, inputs.size(), "导入文件 · " + name);
            File target = new File(files, name);
            try (InputStream in = resolver.openInputStream(uri);
                 OutputStream out = Files.newOutputStream(target.toPath())) {
                if (in == null) throw new IOException("无法读取 " + name);
                copy(in, out, job::throwIfCancelled);
            } catch (SecurityException | java.io.FileNotFoundException error) {
                throw new IOException("无法读取 " + name + "，请重新选择源文件", error);
            }
            assets.add(asset(target, "files/" + name));
        }
        return assets;
    }

    private String documentName(Uri uri, int index) {
        try (Cursor cursor = resolver.query(uri, new String[]{OpenableColumns.DISPLAY_NAME},
                null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                String name = cursor.getString(0);
                if (name != null) {
                    name = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
                    // Limit UTF-8 length with room for a collision suffix and a converted extension.
                    if (!name.isEmpty() && !name.equals(".") && !name.equals("..")) {
                        if (name.length() <= 72) return name;
                        String extension = ConvRouting.extOf(new File(name));
                        return name.substring(0, name.offsetByCodePoints(0, 36))
                                + (extension.length() > 0 && extension.length() <= 12 ? "." + extension : "");
                    }
                }
            }
        } catch (RuntimeException ignored) {
            // Some document providers do not implement metadata queries.
        }
        return "file-" + (index + 1);
    }

    private List<Asset> process(File dir, List<Asset> input, WorkflowStep step, int stage)
            throws Exception {
        List<Asset> output = new ArrayList<>();
        Set<String> paths = new HashSet<>();
        for (Asset asset : input) paths.add(asset.archivePath.toLowerCase(Locale.ROOT));
        if (step.kind == WorkflowStep.Kind.INVENTORY) return inventory(dir, input, paths);
        int number = 0;
        boolean converted = false;
        for (int index = 0; index < input.size(); index++) {
            job.throwIfCancelled();
            Asset asset = input.get(index);
            File source = new File(root, asset.diskPath);
            progress(stage, index, input.size(), step.kind.title + " · " + asset.archivePath);
            String ext = ConvRouting.extOf(source);
            boolean convertModel = ext.equals("glb") || ext.equals("stl") || ext.equals("ply");
            ConvRouting.Kind kind = ConvRouting.kindOf(source);
            boolean image = kind == ConvRouting.Kind.IMAGE;
            boolean modelOutput = asset.archivePath.startsWith("models/");
            boolean model = modelOutput || MODEL_TYPES.contains(ext);
            switch (step.kind) {
                case FILTER:
                    if (matchesFilter(step.option, image, model, kind, ext)) output.add(asset);
                    break;
                case IMAGE:
                    output.add(image && !modelOutput ? convertImage(dir, source, asset, paths, step) : asset);
                    break;
                case RESIZE:
                    output.add(image && !modelOutput ? resize(dir, source, asset, paths, step.option) : asset);
                    break;
                case RENAME:
                    if (model || ext.equals("bin") || !asset.archivePath.startsWith("files/")) {
                        output.add(asset);
                    } else {
                        paths.remove(asset.archivePath.toLowerCase(Locale.ROOT));
                        String prefix = String.format(Locale.ROOT, "%03d-", ++number);
                        String name = "files/" + (step.option == 1 ? "素材-" : "") + prefix
                                + asset.archivePath.substring("files/".length());
                        output.add(new Asset(asset.diskPath, uniqueName(paths, name)));
                    }
                    break;
                case MODEL:
                    if (convertModel) {
                        output.addAll(convertModel(dir, source, stage, index));
                    } else {
                        output.add(asset);
                    }
                    break;
                case P3D:
                    if (ext.equals("prisma")) {
                        String path = "models/p3d-" + stage + "-" + (index + 1) + "/";
                        File group = new File(dir, path);
                        try {
                            WorkflowConversions.p3d(source, group, stem(source.getName()), step.option,
                                    job::throwIfCancelled);
                        } catch (IOException error) {
                            throw new IOException(asset.archivePath + "：" + error.getMessage(), error);
                        }
                        output.addAll(filesIn(group, path));
                        converted = true;
                    } else {
                        output.add(asset);
                    }
                    break;
                case WORLD:
                    if (ext.equals("zip") || ext.equals("mcworld")) {
                        String extension = step.worldFormat().startsWith("JAVA") ? ".zip" : ".mcworld";
                        String name = "worlds/" + stage + "-" + (index + 1) + "/" + stem(source.getName()) + extension;
                        File target = new File(dir, name);
                        File scratch = new File(dir, "world-input-" + (index + 1));
                        int position = index;
                        boolean wrote;
                        try {
                            wrote = WorkflowConversions.world(context, source, scratch, target, step.worldFormat(), job,
                                    fraction -> job.progress((float) ((stage + (position + fraction) / input.size())
                                            / stageCount), "转换存档 · " + asset.archivePath));
                        } catch (IOException error) {
                            throw new IOException(asset.archivePath + "：" + error.getMessage(), error);
                        }
                        output.add(wrote ? asset(target, name) : asset);
                        converted |= wrote;
                    } else {
                        output.add(asset);
                    }
                    break;
                case INVENTORY:
                    break;
            }
        }
        if (!converted && step.kind == WorkflowStep.Kind.P3D) throw new IOException("请选择 .prisma 工程文件");
        if (!converted && step.kind == WorkflowStep.Kind.WORLD) {
            throw new IOException("请选择包含 level.dat 的 ZIP 或 .mcworld 存档");
        }
        if (output.isEmpty()) throw new IOException("没有符合条件的文件");
        return output;
    }

    private static boolean matchesFilter(int option, boolean image, boolean model,
            ConvRouting.Kind kind, String ext) {
        switch (option) {
            case 0: return image;
            case 1: return model;
            case 2: return DOCUMENT_TYPES.contains(ext);
            case 3: return kind == ConvRouting.Kind.AUDIO || VIDEO_TYPES.contains(ext);
            default: return false;
        }
    }

    private List<Asset> inventory(File dir, List<Asset> input, Set<String> paths) throws IOException {
        String name = uniqueName(paths, "reports/文件清单.tsv");
        File target = new File(dir, name);
        directory(target.getParentFile());
        List<String> rows = new ArrayList<>();
        rows.add("文件\t字节数");
        for (Asset asset : input) {
            job.throwIfCancelled();
            rows.add(asset.archivePath + "\t" + Files.size(new File(root, asset.diskPath).toPath()));
        }
        Files.write(target.toPath(), rows, StandardCharsets.UTF_8);
        List<Asset> output = new ArrayList<>(input);
        output.add(asset(target, name));
        return output;
    }

    private Asset resize(File dir, File source, Asset asset, Set<String> paths, int option) throws IOException {
        int limit = new int[]{640, 1280, 1920, 2560}[option];
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(source.getPath(), bounds);
        int longest = Math.max(bounds.outWidth, bounds.outHeight);
        if (longest <= 0) throw new IOException("无法读取图片尺寸：" + asset.archivePath);
        if (longest <= limit) return asset;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = Integer.highestOneBit(longest / limit);
        Bitmap decoded = BitmapFactory.decodeFile(source.getPath(), options);
        if (decoded == null) throw new IOException("无法打开图片：" + asset.archivePath);
        Bitmap scaled = decoded;
        try {
            job.throwIfCancelled();
            int width = Math.max(1, Math.round(bounds.outWidth * (limit / (float) longest)));
            int height = Math.max(1, Math.round(bounds.outHeight * (limit / (float) longest)));
            scaled = Bitmap.createScaledBitmap(decoded, width, height, true);
            paths.remove(asset.archivePath.toLowerCase(Locale.ROOT));
            String path = uniqueName(paths, stem(asset.archivePath) + ".png");
            File target = new File(dir, path);
            directory(target.getParentFile());
            try (OutputStream out = Files.newOutputStream(target.toPath())) {
                if (!scaled.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    throw new IOException("无法写入图片：" + asset.archivePath);
                }
            }
            return asset(target, path);
        } finally {
            if (scaled != decoded) scaled.recycle();
            decoded.recycle();
        }
    }

    private Asset convertImage(File dir, File source, Asset asset, Set<String> paths, WorkflowStep step)
            throws IOException {
        paths.remove(asset.archivePath.toLowerCase(Locale.ROOT));
        String path = uniqueName(paths, stem(asset.archivePath) + "." + step.imageExtension());
        File target = new File(dir, path);
        directory(target.getParentFile());
        ImageConvert.Result result = ImageConvert.convert(source, target, step.imageExtension(), step.quality);
        if (!result.ok || target.length() == 0) throw new IOException(asset.archivePath + "：" + result.message);
        return asset(target, path);
    }

    private List<Asset> convertModel(File dir, File source, int stage, int index) throws IOException {
        String path = "models/" + stage + "-" + (index + 1) + "/";
        File targetDir = new File(dir, path);
        directory(targetDir);
        File target = new File(targetDir, stem(source.getName()) + ".obj");
        FmtConv.Result result = FmtConv.convertModel(source.getAbsolutePath(), target.getAbsolutePath());
        if (!result.ok || target.length() == 0) throw new IOException(source.getName() + "：" + result.message);
        return filesIn(targetDir, path);
    }

    private List<Asset> filesIn(File targetDir, String path) throws IOException {
        List<Asset> outputs = new ArrayList<>();
        try (java.util.stream.Stream<java.nio.file.Path> files = Files.walk(targetDir.toPath())) {
            for (java.nio.file.Path file : (Iterable<java.nio.file.Path>) files.sorted()::iterator) {
                job.throwIfCancelled();
                if (Files.isRegularFile(file)) {
                    outputs.add(asset(file.toFile(), path + targetDir.toPath().relativize(file)
                            .toString().replace(File.separatorChar, '/')));
                }
            }
        }
        return outputs;
    }

    static void writeArchive(File root, File zip, List<Asset> assets, Runnable checkCancelled,
            BiConsumer<Integer, String> report) throws IOException {
        File temporary = new File(root, "result.tmp");
        try {
            try (ZipOutputStream out = new ZipOutputStream(new BufferedOutputStream(
                    Files.newOutputStream(temporary.toPath())))) {
                for (int index = 0; index < assets.size(); index++) {
                    checkCancelled.run();
                    Asset asset = assets.get(index);
                    report.accept(index, asset.archivePath);
                    out.putNextEntry(new ZipEntry(asset.archivePath));
                    try (InputStream input = Files.newInputStream(new File(root, asset.diskPath).toPath())) {
                        copy(input, out, checkCancelled);
                    }
                    out.closeEntry();
                }
            }
            checkCancelled.run();
            Files.move(temporary.toPath(), zip.toPath(), StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temporary.toPath());
        }
    }

    static void saveZip(Context context, File zip, Uri tree, String name, JobContext job) throws IOException {
        job.stage("正在保存 ZIP");
        job.throwIfCancelled();
        ContentResolver resolver = context.getContentResolver();
        Uri directory = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
        boolean complete = false;
        Uri created = null;
        try (InputStream in = Files.newInputStream(zip.toPath())) {
            created = DocumentsContract.createDocument(resolver, directory, "application/zip", name);
            if (created == null) throw new IOException("无法在所选文件夹创建 ZIP");
            try (OutputStream out = resolver.openOutputStream(created, "wt")) {
                if (out == null) throw new IOException("无法打开保存位置");
                copy(in, out, job::throwIfCancelled);
            }
            complete = true;
        } finally {
            if (created != null && !complete) {
                try {
                    DocumentsContract.deleteDocument(resolver, created);
                } catch (IOException | RuntimeException ignored) {
                    // Some providers permit creation but do not support deletion.
                }
            }
        }
        job.result("ZIP 已保存到所选位置");
    }

    private Asset asset(File file, String path) {
        return new Asset(root.toPath().relativize(file.toPath()).toString(), path);
    }

    private void progress(int stage, int index, int total, String text) {
        job.progress((stage + index / (float) total) / stageCount,
                text + "（" + (index + 1) + "/" + total + "）");
    }

    private static String stem(String name) {
        int dot = name.lastIndexOf('.');
        return dot > name.lastIndexOf('/') + 1 ? name.substring(0, dot) : name;
    }

    static String uniqueName(Set<String> names, String desired) {
        String stem = stem(desired);
        String suffix = desired.substring(stem.length());
        String name = desired;
        for (int number = 2; !names.add(name.toLowerCase(Locale.ROOT)); number++) {
            name = stem + " (" + number + ")" + suffix;
        }
        return name;
    }

    private static void directory(File file) throws IOException {
        Files.createDirectories(file.toPath());
    }

    private static void copy(InputStream in, OutputStream out, Runnable checkCancelled) throws IOException {
        byte[] buffer = new byte[64 * 1024];
        int count;
        while ((count = in.read(buffer)) != -1) {
            checkCancelled.run();
            out.write(buffer, 0, count);
        }
        checkCancelled.run();
    }
}
