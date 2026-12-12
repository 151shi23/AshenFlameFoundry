package ue.container;

import ue.ExtractResult;
import ue.Extractor;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * PMX 贴图引用清单提取器：只解析到 texture 区，不全量解析模型。
 * 输出：
 *  - refs_report/texture_refs.txt：全部引用路径 + 存在/缺失
 *  - 存在的引用文件复制到 textures/（保持相对路径）
 * PMX 结构（大端）：
 *  "PMX " | ver f32 | globals[8] | 文本×4 | vertexCount | vertices... | faceCount | faces...
 *  | textureCount | textureName...（textLen u32 + UTF16LE/UTF8）
 */
public final class PmxRefs {

    private PmxRefs() {}

    /** 只解析贴图引用路径列表（不落盘，scan/preview 用） */
    public static List<String> listTextureRefs(Path file) throws Exception {
        byte[] all = Files.readAllBytes(file);
        BE r = new BE(all);
        String magic = new String(all, 0, 4, StandardCharsets.ISO_8859_1);
        if (!magic.equals("PMX ")) throw new IllegalArgumentException("非 PMX 文件");
        r.skip(4); // magic
        r.skip(4); // version f32
        int gCount = r.u8();
        int[] globals = new int[gCount];
        for (int i = 0; i < gCount; i++) globals[i] = r.u8();
        int textEnc = gCount > 0 ? globals[0] : 0;
        int addVec4 = gCount > 1 ? globals[1] : 0;
        int vIdxSize = gCount > 2 ? globals[2] : 1;
        int bIdxSize = gCount > 5 ? globals[5] : 2;
        r.textCs = textEnc == 1 ? StandardCharsets.UTF_8 : StandardCharsets.UTF_16LE;
        for (int i = 0; i < 4; i++) r.skipText();
        int vertexCount = r.i32();
        for (int i = 0; i < vertexCount; i++) {
            r.skip(12 + 12 + 8 + addVec4 * 16);
            int deform = r.u8();
            switch (deform) {
                case 0: r.skip(bIdxSize); break;
                case 1: r.skip(bIdxSize * 2 + 4); break;
                case 2: case 4: r.skip(bIdxSize * 4 + 16); break;
                case 3: r.skip(bIdxSize * 2 + 4 + 36); break;
                default: throw new IllegalArgumentException("未知顶点变形类型 " + deform + " @vertex " + i);
            }
            r.skip(4);
        }
        int faceCount = r.i32();
        r.skip((long) faceCount * vIdxSize);
        int texCount = r.i32();
        List<String> refs = new ArrayList<>();
        for (int i = 0; i < texCount; i++) refs.add(r.text());
        return refs;
    }

    public static ExtractResult extract(Path file, ExtractResult res, Path outDir, Extractor.Opt opt) throws Exception {
        byte[] all = Files.readAllBytes(file);
        BE r = new BE(all);
        String magic = new String(all, 0, 4, StandardCharsets.ISO_8859_1);
        if (!magic.equals("PMX ")) throw new IllegalArgumentException("非 PMX 文件");
        r.skip(4); // magic
        float ver = Float.intBitsToFloat(r.i32());
        int gCount = r.u8();
        int[] globals = new int[gCount];
        for (int i = 0; i < gCount; i++) globals[i] = r.u8();
        int textEnc = gCount > 0 ? globals[0] : 0; // 0=UTF16LE 1=UTF8
        int addVec4 = gCount > 1 ? globals[1] : 0;
        int vIdxSize = gCount > 2 ? globals[2] : 1;
        int tIdxSize = gCount > 3 ? globals[3] : 1;
        int mIdxSize = gCount > 4 ? globals[4] : 1;
        int bIdxSize = gCount > 5 ? globals[5] : 2;

        Charset cs = textEnc == 1 ? StandardCharsets.UTF_8 : StandardCharsets.UTF_16LE;
        r.textCs = cs;
        r.skipText(); // 名字（日）
        r.skipText(); // 名字（英）
        r.skipText(); // 注释（日）
        r.skipText(); // 注释（英）

        // 顶点（PMX 全文件小端）
        int vertexCount = r.i32();
        for (int i = 0; i < vertexCount; i++) {
            r.skip(12 + 12 + 8 + addVec4 * 16); // pos/normal/uv/additionalUV(vec4×addVec4)
            int deform = r.u8();
            switch (deform) {
                case 0: r.skip(bIdxSize); break;                  // BDEF1: 1 骨
                case 1: r.skip(bIdxSize * 2 + 4); break;          // BDEF2: 2 骨 + w1
                case 2: r.skip(bIdxSize * 4 + 16); break;         // BDEF4: 4 骨 + 4 权重
                case 3: r.skip(bIdxSize * 2 + 4 + 36); break;     // SDEF: BDEF2 结构 + C/R0/R1
                case 4: r.skip(bIdxSize * 4 + 16); break;         // QDEF(PMX2.1)
                default: throw new IllegalArgumentException("未知顶点变形类型 " + deform + " @vertex " + i);
            }
            r.skip(4); // edge scale f32
        }

        // 面（face_vert_count 即索引总数，不乘 3）
        int faceCount = r.i32();
        r.skip((long) faceCount * vIdxSize);

        // 贴图列表
        int texCount = r.i32();
        List<String> refs = new ArrayList<>();
        for (int i = 0; i < texCount; i++) {
            refs.add(r.text());
        }

        Path dir = file.toAbsolutePath().getParent();
        StringBuilder report = new StringBuilder();
        report.append("PMX ").append(ver).append(" 贴图引用清单：共 ").append(texCount).append(" 条\n");
        report.append("来源: ").append(file.getFileName()).append("\n");
        int foundCnt = 0, missCnt = 0;
        for (String ref : refs) {
            Path f = dir.resolve(ref).normalize();
            boolean found = Files.exists(f) && Files.isRegularFile(f);
            report.append(String.format("%-6s %s%n", found ? "[有]" : "[缺]", ref));
            if (found) {
                Path target = outDir.resolve("textures").resolve(ref);
                if (!target.normalize().startsWith(outDir.resolve("textures").normalize())) {
                    res.warnings.add("引用路径越界: " + ref);
                    continue;
                }
                Files.createDirectories(target.getParent());
                Files.copy(f, target, StandardCopyOption.REPLACE_EXISTING);
                res.items.add(new ExtractResult.Item("textures", extOf(ref), ref,
                        "textures/" + ref, Files.size(f)));
                res.bump("textures");
                res.externalRefs.add(new ExtractResult.Ref(ref, true, "textures/" + ref));
                foundCnt++;
            } else {
                res.externalRefs.add(new ExtractResult.Ref(ref, false, null));
                missCnt++;
            }
        }
        report.append("\n汇总: 存在 ").append(foundCnt).append(" / 缺失 ").append(missCnt).append("\n");
        Files.createDirectories(outDir.resolve("refs_report"));
        Files.write(outDir.resolve("refs_report/texture_refs.txt"),
                report.toString().getBytes(StandardCharsets.UTF_8));
        res.detectedType = "pmx";
        res.warnings.add("PMX 只做贴图引用解析（模型本体不导出）；缺失贴图需同目录补齐后重跑");
        return res;
    }

    private static String extOf(String p) {
        int i = p.lastIndexOf('.');
        return i < 0 ? "bin" : p.substring(i + 1).toLowerCase(java.util.Locale.ROOT);
    }

    /** 大端 + PMX 文本读取 */
    static final class BE {
        final byte[] a;
        long pos;
        Charset textCs = StandardCharsets.UTF_16LE;
        BE(byte[] a) { this.a = a; }
        int u8() { return a[(int) pos++] & 0xFF; }
        int i32() { int v = (a[(int) pos] & 0xFF) | (a[(int) pos + 1] & 0xFF) << 8
                | (a[(int) pos + 2] & 0xFF) << 16 | (a[(int) pos + 3] & 0xFF) << 24; pos += 4; return v; }
        void skipText() {
            int len = i32();
            pos += len;
        }
        /** 读文本并返回字符串（贴图区专用，textCs 已设） */
        String text() {
            int len = i32();
            String s = new String(a, (int) pos, len, textCs);
            pos += len;
            return s;
        }
        void skip(long n) { pos += n; }
    }
}
