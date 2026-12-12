package ue;

import java.util.Locale;

/**
 * Minecraft 皮肤自动识别（不依赖文件名）。
 * 规则：尺寸 64×64 / 64×32 + 头部正面区 (8,8)-(16,16) 大量非透明 + 全图非透明占比合理。
 * 皮肤主体几乎必然绘制头部，且 64 宽贴图中大量区域透明（新格式）或集中在人物区（旧格式）。
 */
public final class SkinDetector {

    private SkinDetector() {}

    public static boolean isSkin(int w, int h, byte[] rgba) {
        if (w != 64 || (h != 32 && h != 64)) return false;

        // 头部正面 (8,8)-(16,16)：非透明率 ≥ 0.6，平均 alpha ≥ 150
        double hf = regionOpaqueRatio(rgba, w, 8, 8, 8, 8);
        if (hf < 0.6) return false;

        // body 前面 (20,20)-(28,32)：非透明率 ≥ 0.3
        double bf = regionOpaqueRatio(rgba, w, 20, 20, 8, 12);
        if (bf < 0.3) return false;

        // 全图非透明占比上限：皮肤 < 0.62（贴纸类贴图往往满画布）
        double all = regionOpaqueRatio(rgba, w, 0, 0, w, h);
        if (all > 0.62 && h == 64) return false;

        // 新格式 64×64：帽子层 (32,0)-(64,16) 或左侧部件区 (0,48)-(64,64) 至少一处有像素
        if (h == 64) {
            double hat = regionOpaqueRatio(rgba, w, 32, 0, 32, 16);
            double legL = regionOpaqueRatio(rgba, w, 0, 48, 64, 16);
            if (hat < 0.02 && legL < 0.02) return false;
        }
        return true;
    }

    /** 模型代际：4px 臂 classic（true）；3px 臂 alex（false，检测右臂 depth 特征） */
    public static String detectModel(int w, int h, byte[] rgba) {
        // Alex 特征：右臂 bottom 区 (48,16)-(52,20) 若全部透明而 bottom 真实区在 3px 布局
        // 简化判定：右臂 right 面 (40,20) 列 d=3 与 d=4 边界像素 (47,20..31) 是否透明
        if (w == 64 && h == 64) {
            // classic: (40,20,4,12) right 面应全满；alex: 右臂 right 面 x∈(40,44) 但 bottom (48,16) 全透明
            double rb = regionOpaqueRatio(rgba, w, 48, 16, 4, 4);
            if (rb < 0.05) return "alex";
        }
        return "classic";
    }

    private static double regionOpaqueRatio(byte[] rgba, int w, int x0, int y0, int rw, int rh) {
        int n = 0, hit = 0;
        for (int y = y0; y < y0 + rh; y++)
            for (int x = x0; x < x0 + rw; x++) {
                n++;
                if ((rgba[(y * w + x) * 4 + 3] & 0xFF) > 32) hit++;
            }
        return n == 0 ? 0 : (double) hit / n;
    }

    public static String describe(int w, int h, byte[] rgba) {
        return String.format(Locale.ROOT, "%s %dx%d", detectModel(w, h, rgba), w, h);
    }
}
