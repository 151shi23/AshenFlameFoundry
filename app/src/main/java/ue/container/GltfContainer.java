package ue.container;

import ue.ExtractResult;
import ue.Extractor;
import ue.MagicSniffer;
import ue.MiniJson;
import ue.ZipContainer;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * glTF 家族容器：GLB（二进制）与 .gltf（JSON）。
 * 提取范围：
 *  - images[]: bufferView 嵌入（GLB 常见）→ 直接落盘
 *  - images[]: "data:" URI（gltf 常见）→ base64 解码落盘
 *  - images[]/buffers[]: 外部 uri（同目录存在则复制 + 引用记录）
 */
public final class GltfContainer {

    private GltfContainer() {}

    /** 扫描 images 清单：返回 [index, 描述] */
    public static List<String[]> scanImages(Path file) throws Exception {
        String json = jsonOf(file);
        Map<String, Object> root = (Map<String, Object>) MiniJson.parse(json);
        List<Map<String, Object>> images = MiniJson.get(root, "images");
        List<String[]> out = new java.util.ArrayList<>();
        if (images != null) {
            for (int i = 0; i < images.size(); i++) {
                String mime = MiniJson.get(images.get(i), "mimeType");
                String uri = MiniJson.get(images.get(i), "uri");
                Number bv = MiniJson.get(images.get(i), "bufferView");
                String src = bv != null ? "bufferView#" + bv.intValue()
                        : uri != null && uri.startsWith("data:") ? "data-uri"
                        : uri != null ? "外部:" + uri : "?";
                out.add(new String[]{String.valueOf(i), (mime == null ? "?" : mime) + " (" + src + ")"});
            }
        }
        return out;
    }

    /** 取第 index 张嵌入图片字节（bufferView / data-uri；外部文件存在则读回） */
    public static byte[] getImageBytes(Path file, int index) throws Exception {
        String json = jsonOf(file);
        Map<String, Object> root = (Map<String, Object>) MiniJson.parse(json);
        List<Map<String, Object>> bufferViews = MiniJson.get(root, "bufferViews");
        List<Map<String, Object>> images = MiniJson.get(root, "images");
        if (images == null || index < 0 || index >= images.size()) return null;
        Map<String, Object> img = images.get(index);
        String uri = MiniJson.get(img, "uri");
        Number bv = MiniJson.get(img, "bufferView");
        if (bv != null) {
            byte[] bin = glbBinOf(file);
            if (bin == null) return null;
            Map<String, Object> view = bufferViews.get(bv.intValue());
            int off = MiniJson.get(view, "byteOffset") == null ? 0 : (int) Math.round(((Number) MiniJson.get(view, "byteOffset")).doubleValue());
            int len = (int) Math.round(((Number) MiniJson.get(view, "byteLength")).doubleValue());
            len = Math.min(len, bin.length - off);
            byte[] data = new byte[len];
            System.arraycopy(bin, off, data, 0, len);
            return data;
        }
        if (uri != null && uri.startsWith("data:")) {
            return java.util.Base64.getMimeDecoder().decode(uri.substring(uri.indexOf(',') + 1));
        }
        if (uri != null) {
            Path ref = file.toAbsolutePath().getParent().resolve(uri).normalize();
            return Files.exists(ref) ? Files.readAllBytes(ref) : null;
        }
        return null;
    }

    static String jsonOf(Path file) throws Exception {
        byte[] head = new byte[8];
        int hn;
        try (InputStream is = Files.newInputStream(file)) { hn = ZipContainer.readHead(is, head); }
        if (hn >= 4 && head[0] == 'g' && head[1] == 'l' && head[2] == 'T' && head[3] == 'F') {
            byte[] all = Files.readAllBytes(file);
            int cLen = (int) u32(all, 12);
            return new String(all, 20, cLen, StandardCharsets.UTF_8);
        }
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    static byte[] glbBinOf(Path file) throws Exception {
        byte[] all = Files.readAllBytes(file);
        long totalLen = u32(all, 8);
        long pos = 12;
        while (pos + 8 <= totalLen && pos + 8 <= all.length) {
            int cLen = (int) u32(all, (int) pos);
            int cType = (int) u32(all, (int) pos + 4);
            if (cType == 0x004E4942) { // BIN
                byte[] bin = new byte[cLen];
                System.arraycopy(all, (int) pos + 8, bin, 0, cLen);
                return bin;
            }
            pos += 8 + cLen + ((cLen & 3) == 0 ? 0 : (4 - (cLen & 3)));
        }
        return null;
    }

    public static ExtractResult extract(Path file, ExtractResult res, Path outDir, Extractor.Opt opt) throws Exception {
        byte[] head = new byte[64];
        int hn;
        try (InputStream is = Files.newInputStream(file)) { hn = ZipContainer.readHead(is, head); }
        boolean glb = hn >= 4 && head[0] == 'g' && head[1] == 'l' && head[2] == 'T' && head[3] == 'F';

        String json;
        Path dir = file.toAbsolutePath().getParent();

        if (glb) {
            byte[] all = Files.readAllBytes(file);
            long totalLen = u32(all, 8);
            long pos = 12;
            String jsonStr = null;
            byte[] bin = null;
            while (pos + 8 <= totalLen && pos + 8 <= all.length) {
                int cLen = (int) u32(all, (int) pos);
                int cType = (int) u32(all, (int) pos + 4);
                if (cType == 0x4E4F534A) { // JSON chunk
                    jsonStr = new String(all, (int) pos + 8, cLen, StandardCharsets.UTF_8);
                } else if (cType == 0x004E4942) { // BIN chunk
                    bin = new byte[cLen];
                    System.arraycopy(all, (int) pos + 8, bin, 0, cLen);
                }
                pos += 8 + cLen + ((cLen & 3) == 0 ? 0 : (4 - (cLen & 3)));
            }
            if (jsonStr == null) throw new IllegalArgumentException("GLB 缺少 JSON chunk");
            handleJson(jsonStr, bin, res, outDir, dir);
        } else {
            json = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            handleJson(json, null, res, outDir, dir);
        }
        res.detectedType = glb ? "glb" : "gltf";
        return res;
    }

    @SuppressWarnings("unchecked")
    private static void handleJson(String json, byte[] bin, ExtractResult res, Path outDir, Path dir) throws Exception {
        Map<String, Object> root = (Map<String, Object>) MiniJson.parse(json);
        List<Map<String, Object>> bufferViews = MiniJson.get(root, "bufferViews");
        List<Map<String, Object>> buffers = MiniJson.get(root, "buffers");
        List<Map<String, Object>> images = MiniJson.get(root, "images");

        int imgIdx = 0;
        if (images != null) {
            for (Map<String, Object> img : images) {
                String mime = MiniJson.get(img, "mimeType");
                String ext = "bin";
                if (mime != null) {
                    if (mime.contains("png")) ext = "png";
                    else if (mime.contains("jpeg") || mime.contains("jpg")) ext = "jpg";
                    else if (mime.contains("webp")) ext = "webp";
                    else if (mime.contains("ktx")) ext = "ktx2";
                }
                String uri = MiniJson.get(img, "uri");
                Number bv = MiniJson.get(img, "bufferView");
                int bvi = bv == null ? -1 : bv.intValue();
                byte[] data = null;
                String srcDesc;
                if (bv != null && bin != null && bufferViews != null && bvi >= 0 && bvi < bufferViews.size()) {
                    Map<String, Object> view = bufferViews.get(bvi);
                    int off = MiniJson.get(view, "byteOffset") == null ? 0 : (int) Math.round(((Number) MiniJson.get(view, "byteOffset")).doubleValue());
                    int len = (int) Math.round(((Number) MiniJson.get(view, "byteLength")).doubleValue());
                    len = Math.min(len, bin.length - off);
                    data = new byte[len];
                    System.arraycopy(bin, off, data, 0, len);
                    srcDesc = "bufferView#" + bvi;
                } else if (uri != null && uri.startsWith("data:")) {
                    int comma = uri.indexOf(',');
                    data = java.util.Base64.getMimeDecoder().decode(uri.substring(comma + 1));
                    srcDesc = "data-uri";
                } else if (uri != null) {
                    // 外部引用
                    Path ref = dir.resolve(uri).normalize();
                    if (Files.exists(ref)) {
                        Path target = outDir.resolve("images/" + String.format("gltf_img_%02d_%s", imgIdx, fileName(uri)));
                        Files.createDirectories(target.getParent());
                        Files.copy(ref, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                        res.items.add(new ExtractResult.Item("images", ext, "uri:" + uri,
                                "images/" + target.getFileName(), Files.size(target)));
                        res.bump("images");
                    } else {
                        res.externalRefs.add(new ExtractResult.Ref(uri, false, null));
                    }
                    imgIdx++;
                    continue;
                } else {
                    imgIdx++;
                    continue;
                }
                // 魔数校验真实格式
                MagicSniffer.Det det = MagicSniffer.detect(data, Math.min(data.length, 32), "img." + ext);
                Path target = outDir.resolve("images/" + String.format("gltf_img_%02d.%s", imgIdx, det.fmt));
                Files.createDirectories(target.getParent());
                Files.write(target, data);
                res.items.add(new ExtractResult.Item("images", det.fmt + " (" + srcDesc + ")",
                        "images[" + imgIdx + "]", "images/" + target.getFileName(), data.length));
                res.bump("images");
                imgIdx++;
            }
        }

        // 外部 .bin buffer 引用记录（.gltf 场景）
        if (bin == null && buffers != null) {
            for (Map<String, Object> buf : buffers) {
                String uri = MiniJson.get(buf, "uri");
                if (uri != null && !uri.startsWith("data:")) {
                    Path ref = dir.resolve(uri).normalize();
                    res.externalRefs.add(new ExtractResult.Ref(uri, Files.exists(ref), null));
                    if (Files.exists(ref)) {
                        Path target = outDir.resolve("models/" + fileName(uri));
                        Files.createDirectories(target.getParent());
                        Files.copy(ref, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                        res.items.add(new ExtractResult.Item("models", "bin", "buffers.uri:" + uri,
                                "models/" + fileName(uri), Files.size(target)));
                        res.bump("models");
                    }
                }
            }
        }
    }

    private static String fileName(String uri) {
        String u = uri.replace('\\', '/');
        int p = u.lastIndexOf('/');
        return p < 0 ? u : u.substring(p + 1);
    }

    private static long u32(byte[] b, int off) {
        return (b[off] & 0xFF) | (b[off + 1] & 0xFF) << 8 | (b[off + 2] & 0xFF) << 16 | (long) (b[off + 3] & 0xFF) << 24;
    }
}
