package ue.container;

import ue.ExtractResult;
import ue.Extractor;
import ue.MagicSniffer;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * FBX 嵌入纹理 best-effort 提取（二进制 FBX）：
 *  - 收集 Video 对象的 Filename 属性字符串（提示原始文件名）
 *  - 全文扫描 'R' raw 属性块：长度合理且数据头为图片魔数 → 提取
 * ASCII FBX / 加密内容不处理（如实警告）。
 */
public final class FbxScan {

    private FbxScan() {}

    public static ExtractResult extract(Path file, ExtractResult res, Path outDir, Extractor.Opt opt) throws Exception {
        byte[] all = Files.readAllBytes(file);
        boolean binary = new String(all, 0, Math.min(20, all.length), StandardCharsets.US_ASCII)
                .startsWith("Kaydara FBX Binary");
        if (!binary) {
            res.warnings.add("ASCII FBX 不做嵌入纹理扫描");
            res.detectedType = "fbx-ascii";
            return res;
        }
        // 收集 Filename 属性字符串（'S' 类型跟在 'Filename' 键后 —— 简化为全文找 Filename 后的第一段字符串属性）
        List<String> names = new ArrayList<>();
        int idx = 0;
        while ((idx = indexOf(all, "Filename", idx + 1)) >= 0) {
            int p = idx + 8;
            // 跳到下一个属性区：找紧随其后的字符串属性长度模式（u32 长度 + 可打印文本）
            if (p + 4 <= all.length) {
                int len = (all[p] & 0xFF) | (all[p + 1] & 0xFF) << 8 | (all[p + 2] & 0xFF) << 16 | (all[p + 3] & 0xFF) << 24;
                if (len > 0 && len < 512 && p + 4 + len <= all.length) {
                    String s = new String(all, p + 4, len, StandardCharsets.UTF_8);
                    boolean printable = !s.isEmpty() && s.chars().allMatch(c -> c >= 32 && c < 127 || c > 127);
                    if (printable && s.contains(".")) names.add(s);
                }
            }
        }

        // 扫描 'R' raw 块（二进制 FBX 属性类型码 'R' + u32 长度 + 数据）
        List<byte[]> textures = new ArrayList<>();
        ByteBuffer bb = ByteBuffer.wrap(all).order(ByteOrder.BIG_ENDIAN);
        int i = 23; // 跳过头
        while (i + 5 <= all.length) {
            if (all[i] == 'R') {
                int len = (all[i + 1] & 0xFF) << 24 | (all[i + 2] & 0xFF) << 16 | (all[i + 3] & 0xFF) << 8 | (all[i + 4] & 0xFF);
                if (len >= 64 && len <= 64 * 1024 * 1024 && i + 5 + len <= all.length) {
                    byte[] probe = new byte[Math.min(32, len)];
                    System.arraycopy(all, i + 5, probe, 0, probe.length);
                    MagicSniffer.Det det = MagicSniffer.detect(probe, probe.length, "tex");
                    if (det.cat == MagicSniffer.Cat.IMAGE) {
                        byte[] tex = new byte[len];
                        System.arraycopy(all, i + 5, tex, 0, len);
                        textures.add(tex);
                        i += 5 + len;
                        continue;
                    }
                }
            }
            i++;
        }

        Files.createDirectories(outDir.resolve("images"));
        for (int t = 0; t < textures.size(); t++) {
            byte[] tex = textures.get(t);
            MagicSniffer.Det det = MagicSniffer.detect(tex, Math.min(tex.length, 32), "tex");
            String origName = t < names.size() ? sanitize(names.get(t)) : null;
            String outName = origName != null ? origName : String.format("fbx_embed_%02d.%s", t, det.fmt);
            if (!outName.contains(".")) outName += "." + det.fmt;
            Path target = outDir.resolve("images/" + outName);
            Files.write(target, tex);
            res.items.add(new ExtractResult.Item("images", det.fmt, origName == null ? "(embed #" + t + ")" : origName,
                    "images/" + outName, tex.length));
            res.bump("images");
        }
        if (names.size() > textures.size()) {
            res.warnings.add("Filename 记录 " + names.size() + " 条 > 实际嵌入纹理 " + textures.size()
                    + " 条；部分为外部引用（不做复制）");
        }
        res.detectedType = "fbx";
        res.warnings.add("FBX 嵌入纹理为 best-effort 扫描（'R' raw 块 + 图片魔数），非完整节点树解析");
        return res;
    }

    private static int indexOf(byte[] hay, String needle, int from) {
        byte[] nd = needle.getBytes(StandardCharsets.US_ASCII);
        outer:
        for (int i = Math.max(from, 0); i + nd.length <= hay.length; i++) {
            for (int k = 0; k < nd.length; k++) if (hay[i + k] != nd[k]) continue outer;
            return i;
        }
        return -1;
    }

    private static String sanitize(String s) {
        return s.replaceAll("[\\\\/:*?\"<>|]", "_");
    }
}
