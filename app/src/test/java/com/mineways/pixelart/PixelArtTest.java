package com.mineways.pixelart;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * 图片转模型的背景判定回归。
 *
 * <p>四类背景各一条：纯色、透明、阴影、渐变。
 * 前两类必须能转；阴影要判成「有背景」；渐变必须明确拒绝（solid=false），
 * <b>不能</b>为了让用例变绿就把渐变硬判成纯色 —— 那会把前景一起吞掉。
 */
public class PixelArtTest {

    private static final int W = 128;
    private static final int H = 128;
    private static final int FG = 0xFF2F6BFF;

    @Test
    public void solidBackgroundConverts() {
        int[][] px = filled(W, H, 0xFFFFFFFF);
        blitSquare(px, 44, 84, FG);
        PixelArtConverter.ConvertResult r =
                PixelArtConverter.convert(px, W, H, 4, 12, 0.5, "solid");
        // 40×40 物理像素 / blk=4 = 10×10 逻辑格 = 100 个方块
        assertEquals("40x40 前景 / blk=4 应得到 100 个方块", 100, r.cubes);
        assertNotNull(r.obj);
        assertTrue(r.obj.contains("v "));
        assertTrue(r.obj.contains("f "));
    }

    @Test
    public void transparentBackgroundConverts() {
        int[][] px = filled(W, H, 0x00000000);
        blitSquare(px, 44, 84, FG);
        PixelArtConverter.BgResult bg = PixelArtConverter.detectBackground(px, W, H, 12);
        assertTrue("透明底应判为有背景", bg.solid);
        PixelArtConverter.ConvertResult r =
                PixelArtConverter.convert(px, W, H, 4, 12, 0.5, "alpha");
        assertEquals(100, r.cubes);
    }

    @Test
    public void shadowBackgroundStillDetected() {
        // 边缘一圈暗灰、内部稍亮：模拟拍屏/扫描阴影
        int[][] px = filled(W, H, 0xFF2A2A2A);
        for (int x = 0; x < W; x++) {
            px[0][x] = 0xFF1A1A1A;
            px[H - 1][x] = 0xFF1A1A1A;
        }
        for (int y = 0; y < H; y++) {
            px[y][0] = 0xFF1A1A1A;
            px[y][W - 1] = 0xFF1A1A1A;
        }
        PixelArtConverter.BgResult bg = PixelArtConverter.detectBackground(px, W, H, 12);
        assertTrue("阴影底应判为有背景", bg.solid);
        assertTrue("边缘命中率应足够高", bg.ratio >= 0.6);
    }

    @Test
    public void gradientBackgroundIsRejected() {
        // 沿 Y 平滑渐变：亮度 16 → 160
        int[][] px = new int[H][W];
        for (int y = 0; y < H; y++) {
            int v = 16 + (144 * y / (H - 1));
            int c = 0xFF000000 | (v << 16) | (v << 8) | v;
            for (int x = 0; x < W; x++) {
                px[y][x] = c;
            }
        }
        PixelArtConverter.BgResult bg = PixelArtConverter.detectBackground(px, W, H, 12);
        assertFalse("渐变底必须明确拒绝，不能硬猜", bg.solid);
    }

    @Test
    public void cornerOccupiedByForegroundDoesNotInvert() {
        // 四角压着同一个前景色，但边缘大部分是白底：量化众数应把背景找回来
        int[][] px = filled(W, H, 0xFFFFFFFF);
        blitSquare(px, 44, 84, FG);
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                px[y][x] = FG;                       // 左上
                px[y][W - 1 - x] = FG;               // 右上
                px[H - 1 - y][x] = FG;               // 左下
                px[H - 1 - y][W - 1 - x] = FG;       // 右下
            }
        }
        PixelArtConverter.BgResult bg = PixelArtConverter.detectBackground(px, W, H, 12);
        assertTrue("四角被前景占住时仍应找到背景", bg.solid);
    }

    // ---------------------------------------------------------------- 工具

    private static int[][] filled(int w, int h, int color) {
        int[][] px = new int[h][w];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                px[y][x] = color;
            }
        }
        return px;
    }

    private static void blitSquare(int[][] px, int from, int to, int color) {
        for (int y = from; y < to; y++) {
            for (int x = from; x < to; x++) {
                px[y][x] = color;
            }
        }
    }
}
