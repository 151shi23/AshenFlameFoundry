package ue;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

/**
 * zip 系容器提取：apk / jar / zip / mcpack / mcaddon / mcworld / litemod / obb / ipa / docx...
 * 策略：
 *  - APP_META（classes*.dex / resources.arsc / META-INF / AndroidManifest.xml）只计数不导出
 *  - 资源按魔数分类导出到 <out>/<category>/<容器内相对路径>
 *  - 嵌套 zip 系容器（如欢太壳 assets/base.apk）递归一层
 *  - ZipFile 定位 EOCD 失败（真 APK 尾部附加数据/加固块常见）→ 自动降级 ZipInputStream 流式读取
 *  - zip-slip 防护 + 容量/条目数上限
 */
public final class ZipContainer {

    static final long MAX_TOTAL_BYTES = 6L * 1024 * 1024 * 1024; // 单容器累计解压 6GB
    static final long MAX_ENTRY_BYTES = 2L  * 1024 * 1024 * 1024; // 单条目 2GB
    static final int  MAX_ENTRIES     = 120_000;
    static final long MAX_DATA_BYTES  = 64L * 1024 * 1024;        // 单条 data 文本超过 64MB 视为非素材，跳过
    static final int  HEAD_SIZE       = 4096;                     // 嗅探窗口（模型 json 深检需要）

    private static int maxEntries(Extractor.Opt o) {
        return o != null && o.maxEntries > 0 ? o.maxEntries : MAX_ENTRIES;
    }

    private static long maxDataBytes(Extractor.Opt o) {
        return o != null && o.maxDataBytes > 0 ? o.maxDataBytes : MAX_DATA_BYTES;
    }

    private ZipContainer() {}

    public static ExtractResult extract(Path zipFile, ExtractResult res, Path outDir,
                                        Extractor.Opt opt, int depth) throws IOException {
        try (ZipFile zf = new ZipFile(zipFile.toFile())) {
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                if (e.isDirectory()) continue;
                InputStream is = zf.getInputStream(e);
                try {
                    consume(e.getName(), is, e.getSize(), res, outDir, opt, depth);
                } finally {
                    is.close();
                }
            }
        } catch (IOException zipErr) {
            // EOCD/CEN 定位失败（尾部附加数据、加固块等）→ 流式降级
            if (!isStructureError(zipErr)) throw zipErr;
            res.warnings.add("zip 中央目录定位失败(" + zipErr.getMessage() + ")，降级 ZipInputStream 流式读取");
            int recovered = 0;
            try (InputStream fis = Files.newInputStream(zipFile);
                 ZipInputStream zis = new ZipInputStream(fis, java.nio.charset.Charset.forName("UTF-8"))) {
                ZipEntry e;
                while (true) {
                    try {
                        e = zis.getNextEntry();
                    } catch (IOException adv) {
                        res.warnings.add("流式前进失败(尾段数据残缺，停止): " + adv.getMessage());
                        break;
                    }
                    if (e == null) break;
                    if (e.isDirectory()) continue;
                    try {
                        consume(e.getName(), zis, -1, res, outDir, opt, depth);
                        recovered++;
                    } catch (IOException single) {
                        res.warnings.add("流式模式条目解压失败(跳过): " + e.getName() + " : " + single.getMessage());
                    }
                }
            }
            if (recovered == 0) throw zipErr;
        }
        return res;
    }

    private static boolean isStructureError(IOException e) {
        String m = e.getMessage() == null ? "" : e.getMessage();
        return m.contains("END header") || m.contains("CEN header") || m.contains("invalid CEN")
                || m.contains("zip file is empty") || m.contains("offline");
    }

    /** 单条目单流消费：head 嗅探 → 分类导出 / 嵌套递归 */
    private static void consume(String rawName, InputStream in, long sizeHint,
                                ExtractResult res, Path outDir, Extractor.Opt opt, int depth) throws IOException {
        if (res.items.size() > maxEntries(opt)) return;
        String name = sanitize(rawName);
        if (name.isEmpty()) return;

        if (isAppMeta(name)) {
            res.bump("app_meta(skip)");
            return;
        }

        // 选择性导出：不在选中集的条目只消耗流，不落盘
        boolean selected = opt.select == null || opt.select.contains(rawName);

        byte[] head = new byte[HEAD_SIZE];
        int hn = readHead(in, head);

        MagicSniffer.Det det = MagicSniffer.detect(head, hn, name);

        // 嵌套 zip 容器：递归一层（select 模式下嵌套容器本身不作为选择对象，跳过递归）
        if (det.cat == MagicSniffer.Cat.ARCHIVE && det.fmt.matches("apk|jar|zip|mcpack|mcaddon|mcworld|litemod|obb")
                && depth < opt.maxDepth && selected) {
            Path tmp = Files.createTempFile("ue_nested_", ".zip");
            long copied;
            try {
                try (OutputStream os = Files.newOutputStream(tmp)) {
                    os.write(head, 0, hn);
                    copied = hn + copyBounded(in, os, MAX_ENTRY_BYTES);
                }
                if (copied < 8) { res.bump("other"); return; }
                Path nestedOut = outDir.resolve("nested").resolve(stripExt(baseName(name)) + "_extracted");
                Files.createDirectories(nestedOut);
                ExtractResult nestedRes = new ExtractResult();
                nestedRes.sourcePath = res.sourcePath + " :: " + name;
                nestedRes.detectedType = det.fmt;
                nestedRes.containerCat = "NESTED";
                nestedRes.sourceSize = copied;
                ZipContainer.extract(tmp, nestedRes, nestedOut, opt, depth + 1);
                res.nested.add(name + " -> " + nestedOut.getFileName() + " ("
                        + nestedRes.items.size() + " 项, " + nestedRes.warnings.size() + " 警告)");
                res.bump("nested_containers");
                for (ExtractResult.Item it : nestedRes.items) {
                    if (it.outPath != null) it.outPath = "nested/" + nestedOut.getFileName() + "/" + it.outPath;
                    res.items.add(it);
                }
                res.externalRefs.addAll(nestedRes.externalRefs);
                res.warnings.addAll(nestedRes.warnings);
            } finally {
                Files.deleteIfExists(tmp);
            }
            return;
        }

        // APP_META 只计数；ARCHIVE 已在上面处理；超大 DATA 文件跳过，其余（json/txt/lang 等）照常导出
        if (det.cat == MagicSniffer.Cat.APP_META || det.cat == MagicSniffer.Cat.ARCHIVE
                || (det.cat == MagicSniffer.Cat.DATA && sizeHint > maxDataBytes(opt))) {
            res.bump(det.cat == MagicSniffer.Cat.ARCHIVE ? "archives(skip)" : dirName(det.cat) + "(skip)");
            res.items.add(new ExtractResult.Item(dirName(det.cat) + "(skip)", det.fmt, name, null, sizeHint));
            return;
        }

        // 分类导出（head 前缀 + 流余量）；未选中条目只消耗流不落盘
        if (!selected) {
            res.bump(dirName(det.cat) + "(unselected)");
            res.items.add(new ExtractResult.Item(dirName(det.cat) + "(unselected)", det.fmt, name, null, sizeHint));
            copyBounded(in, java.io.OutputStream.nullOutputStream(), MAX_ENTRY_BYTES);
            return;
        }
        Path target = outDir.resolve(dirName(det.cat)).resolve(name);
        Files.createDirectories(target.getParent());
        long total;
        try (OutputStream os = Files.newOutputStream(target)) {
            os.write(head, 0, hn);
            total = hn + copyBounded(in, os, MAX_ENTRY_BYTES);
        }
        res.items.add(new ExtractResult.Item(dirName(det.cat), det.fmt, name,
                dirName(det.cat) + "/" + name, total));
        res.bump(dirName(det.cat));
    }

    /** 扫描模式：遍历条目分类记录，不落盘；zip 内 PNG 深检 MC 皮肤 */
    public static void scanZip(Path zipFile, Extractor.ScanResult res, Extractor.Opt opt, int depth) throws IOException {
        try (ZipFile zf = new ZipFile(zipFile.toFile())) {
            Enumeration<? extends ZipEntry> en = zf.entries();
            int count = 0;
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                if (e.isDirectory()) continue;
                if (++count > maxEntries(opt)) break;
                if (isAppMeta(e.getName())) continue;
                try (InputStream is = zf.getInputStream(e)) {
                    scanEntry(e.getName(), is, e.getSize(), res, depth, opt);
                } catch (IOException single) { /* 单条目容错 */ }
            }
            return;
        } catch (IOException zerr) {
            if (!isStructureError(zerr)) throw zerr;
            res.warnings.add(zerr.getMessage());
            try (InputStream fis = Files.newInputStream(zipFile);
                 ZipInputStream zis = new ZipInputStream(fis, java.nio.charset.Charset.forName("UTF-8"))) {
                ZipEntry e;
                while ((e = zis.getNextEntry()) != null) {
                    if (e.isDirectory()) continue;
                    try {
                        scanEntry(e.getName(), zis, -1, res, depth, opt);
                    } catch (IOException single) { /* 流式扫描容错 */ }
                }
            }
        }
    }

    /** 单条目扫描（不落盘）：分类 + 预览能力标记 + 皮肤深检 */
    private static void scanEntry(String rawName, InputStream in, long size, Extractor.ScanResult res,
                                  int depth, Extractor.Opt opt) throws IOException {
        String name = sanitize(rawName);
        if (name.isEmpty()) return;
        byte[] head = new byte[HEAD_SIZE];
        int hn = readHead(in, head);
        MagicSniffer.Det det = MagicSniffer.detect(head, hn, name);

        Extractor.ScanItem it = new Extractor.ScanItem();
        it.id = rawName;
        it.category = dirName(det.cat);
        it.format = det.fmt;
        it.size = size;
        it.display = name;

        if (det.cat == MagicSniffer.Cat.IMAGE && "png".equals(det.fmt)
                && (size <= 0 || size < 4L * 1024 * 1024)) {
            try {
                java.io.ByteArrayOutputStream full = new java.io.ByteArrayOutputStream();
                full.write(head, 0, hn);
                copyBounded(in, full, 4L * 1024 * 1024);
                byte[] bytes = full.toByteArray();
                ue.PngReader.Image img = ue.PngReader.decodeBytes(bytes);
                if (ue.SkinDetector.isSkin(img.w, img.h, img.rgba)) {
                    it.skin = true;
                    it.skinModel = ue.SkinDetector.detectModel(img.w, img.h, img.rgba);
                    it.preview = "skin3d";
                } else {
                    it.preview = "image";
                }
            } catch (Exception probe) {
                it.preview = "image"; // 解码失败仍可当普通图片预览
            }
        } else if (det.cat == MagicSniffer.Cat.IMAGE) {
            it.preview = "image";
        } else if (det.cat == MagicSniffer.Cat.AUDIO || det.cat == MagicSniffer.Cat.VIDEO) {
            it.preview = "info";
        }
        res.items.add(it);
    }

    /** 防(zip-slip)：拒绝绝对路径与 .. 穿越 */    static String sanitize(String entry) {
        String n = entry.replace('\\', '/');
        while (n.startsWith("/")) n = n.substring(1);
        if (n.contains(":") && !n.matches("[A-Za-z]:.*")) n = n.replace(':', '_');
        StringBuilder sb = new StringBuilder();
        for (String seg : n.split("/")) {
            if (seg.isEmpty() || seg.equals(".")) continue;
            if (seg.equals("..")) return "";           // 直接拒绝穿越条目
            sb.append(seg).append('/');
        }
        if (sb.length() == 0) return "";
        return sb.substring(0, sb.length() - 1);
    }

    /** 分类 → 导出子目录名（复数形式，全工程统一） */
    static String dirName(MagicSniffer.Cat cat) {
        switch (cat) {
            case IMAGE:   return "images";
            case AUDIO:   return "audio";
            case VIDEO:   return "video";
            case MODEL:   return "models";
            case FONT:    return "fonts";
            case DATA:    return "data";
            case ARCHIVE: return "archives";
            default:      return "other";
        }
    }

    static boolean isAppMeta(String name) {
        String n = name.toUpperCase(Locale.ROOT);
        if (n.startsWith("META-INF/")) return true;
        if (n.equals("ANDROIDMANIFEST.XML") || n.equals("RESOURCES.ARSC")) return true;
        if (n.startsWith("CLASSES") && n.endsWith(".DEX")) return true;
        return false;
    }

    public static int readHead(InputStream is, byte[] head) throws IOException {
        int off = 0;
        while (off < head.length) {
            int r = is.read(head, off, head.length - off);
            if (r < 0) break;
            off += r;
        }
        return off;
    }

    static long copyBounded(InputStream is, OutputStream os, long max) throws IOException {
        byte[] buf = new byte[1 << 16];
        long total = 0;
        int r;
        while ((r = is.read(buf)) >= 0) {
            total += r;
            if (total > max) throw new IOException("条目超过大小上限 " + max);
            os.write(buf, 0, r);
        }
        return total;
    }

    static String baseName(String path) {
        int p = path.lastIndexOf('/');
        return p < 0 ? path : path.substring(p + 1);
    }

    static String stripExt(String name) {
        int p = name.lastIndexOf('.');
        return p <= 0 ? name : name.substring(0, p);
    }
}
