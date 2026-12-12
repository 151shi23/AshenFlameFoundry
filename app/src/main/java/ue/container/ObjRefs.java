package ue.container;

import ue.ExtractResult;
import ue.Extractor;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * OBJ（+MTL）外部贴图引用清单：
 *  - 解析 mtllib → .mtl（存在则一并解析 map_Kd/map_Ka/map_Ks/map_bump/bump/map_d/disp）
 *  - 引用文件存在 → 复制到 textures/；缺失 → refs_report
 */
public final class ObjRefs {

    private ObjRefs() {}

    /** 只解析贴图引用列表（mtllib 展开 + map_* 指令），scan/preview 用 */
    public static java.util.List<String> listTextureRefs(Path file) throws Exception {
        Path dir = file.toAbsolutePath().getParent();
        Set<String> mtlRefs = new LinkedHashSet<>();
        Set<String> texRefs = new LinkedHashSet<>();
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            line = line.trim();
            if (line.startsWith("mtllib ")) {
                String v = line.substring(7).trim();
                if (!v.isEmpty()) mtlRefs.add(v.replace('\\', '/'));
            }
        }
        for (String mtl : mtlRefs) {
            Path f = dir.resolve(mtl);
            if (!Files.exists(f)) continue;
            for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                line = line.trim();
                if (line.startsWith("map_") || line.startsWith("bump ") || line.startsWith("disp ")) {
                    String[] tok = line.split("\\s+", 2);
                    if (tok.length == 2 && !tok[1].trim().isEmpty() && tok[1].trim().charAt(0) != '-')
                        texRefs.add(tok[1].trim().replace('\\', '/'));
                }
            }
        }
        return new java.util.ArrayList<>(texRefs);
    }

    public static ExtractResult extract(Path file, ExtractResult res, Path outDir, Extractor.Opt opt) throws Exception {
        Path dir = file.toAbsolutePath().getParent();
        Set<String> mtlRefs = new LinkedHashSet<>();
        Set<String> texRefs = new LinkedHashSet<>();

        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            line = line.trim();
            if (line.startsWith("mtllib ")) {
                String v = line.substring(7).trim();
                if (!v.isEmpty()) mtlRefs.add(v);
            }
        }
        for (String mtl : mtlRefs) {
            Path p = dir.resolve(mtl).normalize();
            if (!Files.exists(p)) {
                res.externalRefs.add(new ExtractResult.Ref(mtl, false, null));
                continue;
            }
            for (String line : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                line = line.trim();
                for (String key : new String[]{"map_Kd", "map_Ka", "map_Ks", "map_bump", "bump", "map_d", "disp", "refl"}) {
                    if (line.startsWith(key + " ")) {
                        String v = line.substring(key.length()).trim();
                        // 去掉 MTL 选项参数（-s 1 1 1 等）
                        while (v.startsWith("-")) {
                            String[] parts = v.split("\\s+", 3);
                            if (parts.length >= 3) v = parts[2];
                            else v = "";
                        }
                        v = v.replace('\\', '/');
                        if (!v.isEmpty()) texRefs.add(v);
                        break;
                    }
                }
            }
        }

        StringBuilder report = new StringBuilder();
        report.append("OBJ 贴图引用清单：mtllib ").append(mtlRefs.size())
              .append(" 个，贴图引用 ").append(texRefs.size()).append(" 条\n");
        int found = 0, miss = 0;
        for (String ref : texRefs) {
            Path f = dir.resolve(ref).normalize();
            boolean ok = Files.exists(f);
            report.append(String.format("%-6s %s%n", ok ? "[有]" : "[缺]", ref));
            if (ok) {
                Path target = outDir.resolve("textures").resolve(ref.replace('/', '_'));
                Files.createDirectories(target.getParent());
                Files.copy(f, target, StandardCopyOption.REPLACE_EXISTING);
                res.items.add(new ExtractResult.Item("textures", extOf(ref), ref,
                        "textures/" + target.getFileName(), Files.size(f)));
                res.bump("textures");
                res.externalRefs.add(new ExtractResult.Ref(ref, true, "textures/" + target.getFileName()));
                found++;
            } else {
                res.externalRefs.add(new ExtractResult.Ref(ref, false, null));
                miss++;
            }
        }
        report.append("\n汇总: 存在 ").append(found).append(" / 缺失 ").append(miss).append("\n");
        Files.createDirectories(outDir.resolve("refs_report"));
        Files.write(outDir.resolve("refs_report/texture_refs.txt"), report.toString().getBytes(StandardCharsets.UTF_8));
        res.detectedType = "obj";
        return res;
    }

    private static String extOf(String p) {
        int i = p.lastIndexOf('.');
        return i < 0 ? "bin" : p.substring(i + 1).toLowerCase(java.util.Locale.ROOT);
    }
}
