package ue.container;

import ue.ExtractResult;
import ue.Extractor;
import ue.MiniJson;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * bbmodel（Blockbench 工程）容器：textures[] 的 source(data:) / path（相对工程）。
 * 顺带记录 textures 元信息。
 */
public final class BbmodelContainer {

    private BbmodelContainer() {}

    /** 扫描 textures 清单 */
    @SuppressWarnings("unchecked")
    public static List<String[]> scanTextures(Path file) throws Exception {
        Map<String, Object> root = (Map<String, Object>) MiniJson.parse(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
        List<Map<String, Object>> textures = MiniJson.get(root, "textures");
        List<String[]> out = new java.util.ArrayList<>();
        if (textures != null) {
            for (int i = 0; i < textures.size(); i++) {
                Map<String, Object> t = textures.get(i);
                String name = MiniJson.get(t, "name");
                String mode = MiniJson.get(t, "source") != null ? "data-uri"
                        : MiniJson.get(t, "path") != null ? "外部:" + MiniJson.get(t, "path") : "?";
                out.add(new String[]{String.valueOf(i), (name == null ? "texture" + i : name) + " (" + mode + ")"});
            }
        }
        return out;
    }

    /** 取第 index 张贴图字节（data-uri 解码 / 相对路径读回） */
    @SuppressWarnings("unchecked")
    public static byte[] getTextureBytes(Path file, int index) throws Exception {
        Map<String, Object> root = (Map<String, Object>) MiniJson.parse(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
        List<Map<String, Object>> textures = MiniJson.get(root, "textures");
        if (textures == null || index < 0 || index >= textures.size()) return null;
        Map<String, Object> t = textures.get(index);
        String source = MiniJson.get(t, "source");
        if (source != null && source.startsWith("data:")) {
            return java.util.Base64.getMimeDecoder().decode(source.substring(source.indexOf(',') + 1));
        }
        String path = MiniJson.get(t, "path");
        if (path != null) {
            Path ref = file.toAbsolutePath().getParent().resolve(path.replace('\\', '/')).normalize();
            return Files.exists(ref) ? Files.readAllBytes(ref) : null;
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    public static ExtractResult extract(Path file, ExtractResult res, Path outDir, Extractor.Opt opt) throws Exception {
        String json = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        Map<String, Object> root;
        try {
            root = (Map<String, Object>) MiniJson.parse(json);
        } catch (Exception e) {
            res.warnings.add("bbmodel JSON 解析失败: " + e.getMessage());
            return res;
        }
        List<Map<String, Object>> textures = MiniJson.get(root, "textures");
        Path dir = file.toAbsolutePath().getParent();
        int idx = 0;
        if (textures != null) {
            for (Map<String, Object> t : textures) {
                String source = MiniJson.get(t, "source");
                String path = MiniJson.get(t, "path");
                String name = MiniJson.get(t, "name");
                String label = name == null ? ("texture_" + idx) : name;
                if (source != null && source.startsWith("data:")) {
                    int comma = source.indexOf(',');
                    try {
                        byte[] data = java.util.Base64.getMimeDecoder().decode(source.substring(comma + 1));
                        String ext = sniffExt(data);
                        Path target = outDir.resolve("images/" + String.format("%02d_%s.%s", idx, safe(label), ext));
                        Files.createDirectories(target.getParent());
                        Files.write(target, data);
                        res.items.add(new ExtractResult.Item("images", ext, "textures[" + idx + "].source(data-uri)",
                                "images/" + target.getFileName(), data.length));
                        res.bump("images");
                    } catch (Exception e) {
                        res.warnings.add("textures[" + idx + "] data URI 解码失败: " + e.getMessage());
                    }
                } else if (path != null) {
                    Path ref = dir.resolve(path).normalize();
                    if (Files.exists(ref)) {
                        Path target = outDir.resolve("images/" + String.format("%02d_%s", idx, safe(path)));
                        Files.createDirectories(target.getParent());
                        Files.copy(ref, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                        res.items.add(new ExtractResult.Item("images", extOf(path), "textures[" + idx + "].path",
                                "images/" + target.getFileName(), Files.size(target)));
                        res.bump("images");
                    } else {
                        res.externalRefs.add(new ExtractResult.Ref(path, false, null));
                    }
                } else {
                    res.warnings.add("textures[" + idx + "] 无 source/path，跳过");
                }
                idx++;
            }
        }
        res.detectedType = "bbmodel";
        return res;
    }

    private static String sniffExt(byte[] d) {
        if (d.length >= 4 && (d[0] & 0xFF) == 0x89 && d[1] == 'P') return "png";
        if (d.length >= 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8) return "jpg";
        if (d.length >= 2 && d[0] == 'B' && d[1] == 'M') return "bmp";
        if (d.length >= 4 && d[0] == 'G' && d[1] == 'I' && d[2] == 'F') return "gif";
        return "bin";
    }

    private static String extOf(String p) {
        int i = p.lastIndexOf('.');
        return i < 0 ? "bin" : p.substring(i + 1).toLowerCase(java.util.Locale.ROOT);
    }

    private static String safe(String s) {
        return s == null ? "tex" : s.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
    }
}
