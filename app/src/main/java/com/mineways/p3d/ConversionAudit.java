package com.mineways.p3d;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * P3D → bbmodel 的对账：不看「转换成功」这四个字，只看产物里到底有什么。
 *
 * <p>为什么需要它：转换链路的失败有两种，一种会抛异常（好办），另一种是
 * <b>产出了一个语法正确、但内容空掉的 bbmodel</b> —— 界面照样提示完成，
 * 用户打开才发现没模型。这里用元素数、组数、包围盒三个硬指标把后者挡下来。
 *
 * <p>刻意不引 JSON 库：桌面 JVM 测试与 Android 用的是两套解析器（org.json 在
 * 桌面没有），对账若依赖其中一套就会得出不同结论。这里只做字符串扫描，
 * 两边行为完全一致。
 */
public final class ConversionAudit {

    public final int elements;
    public final int groups;
    public final double minX, minY, minZ;
    public final double maxX, maxY, maxZ;
    public final boolean hasBounds;

    private ConversionAudit(int elements, int groups,
                            double minX, double minY, double minZ,
                            double maxX, double maxY, double maxZ, boolean hasBounds) {
        this.elements = elements;
        this.groups = groups;
        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxY = maxY;
        this.maxZ = maxZ;
        this.hasBounds = hasBounds;
    }

    public static ConversionAudit of(P3d2Bb.Result r) {
        return r == null || r.bbmodel == null
                ? new ConversionAudit(0, 0, 0, 0, 0, 0, 0, 0, false)
                : of(r.bbmodel);
    }

    public static ConversionAudit of(byte[] bbmodel) {
        String s = new String(bbmodel, StandardCharsets.UTF_8);
        // 这个转换器输出的是 Blockbench 自由格式：每个 element 带 vertices{v0..v7}，
        // 没有 from/to 盒子。按 vertices 计数才是元素数，按 from 数永远是 0。
        int elements = count(s, "\"vertices\":{");
        int groups = count(s, "\"children\":[");
        double[] box = new double[]{Double.NaN, Double.NaN, Double.NaN,
                Double.NaN, Double.NaN, Double.NaN};
        scanVertices(s, box);
        boolean has = !Double.isNaN(box[0]);
        return new ConversionAudit(elements, groups, box[0], box[1], box[2],
                box[3], box[4], box[5], has);
    }

    /** 产物是否「看起来真的有东西」：有元素、有组、包围盒非退化。 */
    public boolean plausible() {
        if (elements <= 0 || groups <= 0 || !hasBounds) {
            return false;
        }
        double dx = maxX - minX, dy = maxY - minY, dz = maxZ - minZ;
        return Math.max(dx, Math.max(dy, dz)) > 1e-6;
    }

    public String report() {
        return String.format(Locale.US,
                "elements=%d groups=%d bbox=[%.3f,%.3f,%.3f]~[%.3f,%.3f,%.3f]",
                elements, groups, minX, minY, minZ, maxX, maxY, maxZ);
    }

    private static int count(String s, String needle) {
        int n = 0;
        int i = s.indexOf(needle);
        while (i >= 0) {
            n++;
            i = s.indexOf(needle, i + needle.length());
        }
        return n;
    }

    /**
     * 扫描所有 `"vN":[x,y,z]` 顶点，把 min 写到 out[0..2]、max 写到 out[3..5]。
     * 只认「v + 数字 + ":[ 三个数]」这一种形状；`"version"` 之类的键不会误命中。
     */
    private static void scanVertices(String s, double[] out) {
        int i = 0;
        while ((i = s.indexOf("\"v", i)) >= 0) {
            int p = i + 2;
            int q = p;
            while (q < s.length() && Character.isDigit(s.charAt(q))) {
                q++;
            }
            if (q == p || q + 1 >= s.length()
                    || s.charAt(q) != '"' || s.charAt(q + 1) != ':') {
                i = p;
                continue;
            }
            int b = s.indexOf('[', q);
            int e = b < 0 ? -1 : s.indexOf(']', b);
            if (b < 0 || e < 0) {
                break;
            }
            String[] parts = s.substring(b + 1, e).split(",");
            if (parts.length == 3) {
                try {
                    for (int k = 0; k < 3; k++) {
                        double v = Double.parseDouble(parts[k].trim());
                        int lo = k;
                        int hi = k + 3;
                        out[lo] = Double.isNaN(out[lo]) ? v : Math.min(out[lo], v);
                        out[hi] = Double.isNaN(out[hi]) ? v : Math.max(out[hi], v);
                    }
                } catch (NumberFormatException ignored) {
                    // 非数值顶点直接跳过
                }
            }
            i = e;
        }
    }
}
