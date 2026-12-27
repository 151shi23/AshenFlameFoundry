package com.mineways.mocap;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * GIF89a 编码器单测：用独立的最小 LZW 解码器把编码结果解回像素索引，
 * 逐帧逐像素比对（含大噪点帧触发字典清表、纯色帧、单像素帧）。
 *
 * <p>这组用例就是「导出的 GIF 图片损坏」的回归闸门：编码器位宽切换时机错一码时，
 * 解码会在这里直接失败。
 */
public class GifEncoderTest {

    // ------------------------------------------------------------ 最小 GIF 解码器

    private static final class Decoded {
        int w, h, frames;
        final List<byte[]> pixels = new ArrayList<>();
        final List<int[]> delays = new ArrayList<>();
        boolean loop;
    }

    private static int u16(byte[] d, int p) {
        return (d[p] & 0xFF) | ((d[p + 1] & 0xFF) << 8);
    }

    private static Decoded decodeGif(byte[] d) {
        assertEquals('G', d[0]);
        assertEquals('I', d[1]);
        assertEquals('F', d[2]);
        Decoded out = new Decoded();
        out.w = u16(d, 6);
        out.h = u16(d, 8);
        int packed = d[10] & 0xFF;
        int pos = 13;
        int gctSize = 0;
        if ((packed & 0x80) != 0) {
            gctSize = 3 * (1 << ((packed & 7) + 1));
            pos += gctSize;
        }
        int delay = 0;
        while (pos < d.length) {
            int b = d[pos++] & 0xFF;
            if (b == 0x3B) break;
            if (b == 0x21) {
                int label = d[pos++] & 0xFF;
                if (label == 0xF9) {
                    int sz = d[pos++] & 0xFF;
                    assertEquals(4, sz);
                    delay = u16(d, pos + 1);
                    pos += sz;
                    assertEquals(0, d[pos++] & 0xFF); // terminator
                } else if (label == 0xFF) {
                    int sz = d[pos++] & 0xFF;
                    String name = new String(d, pos, sz, java.nio.charset.StandardCharsets.US_ASCII);
                    pos += sz;
                    while (true) {
                        int n = d[pos++] & 0xFF;
                        if (n == 0) break;
                        if (name.startsWith("NETSCAPE") && n == 3 && (d[pos] & 0xFF) == 1) {
                            out.loop = u16(d, pos + 1) == 0;
                        }
                        pos += n;
                    }
                } else {
                    while (true) {
                        int n = d[pos++] & 0xFF;
                        if (n == 0) break;
                        pos += n;
                    }
                }
            } else if (b == 0x2C) {
                int iw = u16(d, pos + 4);
                int ih = u16(d, pos + 6);
                int ipacked = d[pos + 8] & 0xFF;
                pos += 9;
                if ((ipacked & 0x80) != 0) pos += 3 * (1 << ((ipacked & 7) + 1));
                int minCode = d[pos++] & 0xFF;
                ByteArrayOutputStream data = new ByteArrayOutputStream();
                while (true) {
                    int n = d[pos++] & 0xFF;
                    if (n == 0) break;
                    data.write(d, pos, n);
                    pos += n;
                }
                byte[] px = lzwDecode(data.toByteArray(), minCode, iw * ih);
                assertEquals(iw, out.w);
                assertEquals(ih, out.h);
                out.pixels.add(px);
                out.delays.add(new int[]{delay});
                out.frames++;
            } else {
                throw new IllegalStateException("未知块 0x" + Integer.toHexString(b) + " @" + pos);
            }
        }
        return out;
    }

    /** 标准 GIF LZW 解码（与浏览器/系统解码器同一套规则：next == 1<<codeSize 时升位宽）。 */
    private static byte[] lzwDecode(byte[] data, int minCode, int expected) {
        int clear = 1 << minCode;
        int eoi = clear + 1;
        int codeSize = minCode + 1;
        int next = eoi + 1;
        List<int[]> table = new ArrayList<>();
        for (int i = 0; i < clear; i++) table.add(new int[]{i});
        table.add(new int[0]); // clear
        table.add(new int[0]); // eoi

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        long bitBuf = 0;
        int bitCnt = 0;
        int pos = 0;
        int prev = -1;
        int firstChar = 0;
        while (true) {
            while (bitCnt < codeSize) {
                if (pos >= data.length) throw new IllegalStateException("LZW 数据提前结束");
                bitBuf |= ((long) (data[pos++] & 0xFF)) << bitCnt;
                bitCnt += 8;
            }
            int code = (int) (bitBuf & ((1 << codeSize) - 1));
            bitBuf >>>= codeSize;
            bitCnt -= codeSize;
            if (code == clear) {
                codeSize = minCode + 1;
                next = eoi + 1;
                while (table.size() > next) table.remove(table.size() - 1);
                prev = -1;
                continue;
            }
            if (code == eoi) break;
            int[] entry;
            if (code < table.size()) {
                entry = table.get(code);
            } else if (code == next && prev >= 0) {
                int[] p = table.get(prev);
                entry = new int[p.length + 1];
                System.arraycopy(p, 0, entry, 0, p.length);
                entry[p.length] = firstChar;
            } else {
                throw new IllegalStateException("非法 LZW 码 " + code + "（表大小 " + table.size()
                        + "，位宽 " + codeSize + "，已输出 " + out.size() + "）");
            }
            for (int i = 0; i < entry.length; i++) out.write(entry[i] & 0xFF);
            firstChar = entry[0];
            if (prev >= 0 && next < 4096) {
                int[] p = table.get(prev);
                int[] ne = new int[p.length + 1];
                System.arraycopy(p, 0, ne, 0, p.length);
                ne[p.length] = entry[0];
                if (table.size() == next) table.add(ne);
                else table.set(next, ne);
                next++;
                if (next == (1 << codeSize) && codeSize < 12) codeSize++;
            }
            prev = code;
        }
        assertEquals("解码像素数应与图像尺寸一致", expected, out.size());
        return out.toByteArray();
    }

    private static byte[] expectedIndices(int[] argb) {
        byte[] idx = new byte[argb.length];
        for (int i = 0; i < argb.length; i++) {
            int c = argb[i];
            int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
            idx[i] = (byte) (((r >> 5) << 5) | ((g >> 5) << 2) | (b >> 6));
        }
        return idx;
    }

    // ------------------------------------------------------------ 用例

    @Test
    public void encodesSimpleFramesAndDecodesBackExactly() {
        int w = 120, h = 100;
        GifEncoder e = new GifEncoder(w, h, 7);
        int[][] frames = new int[5][];
        for (int f = 0; f < 5; f++) {
            int[] px = new int[w * h];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int c = 0xFF11131A;
                    if (Math.abs(x - (20 + f * 15)) < 6 && y > 20 && y < 80) c = 0xFFFFC24B;
                    if ((x + y + f * 3) % 37 == 0) c = 0xFF5B8CFF;
                    px[y * w + x] = c;
                }
            }
            frames[f] = px;
            e.addFrame(px);
        }
        Decoded g = decodeGif(e.toBytes());
        assertEquals(5, g.frames);
        assertEquals(w, g.w);
        assertEquals(h, g.h);
        assertTrue("应写入 NETSCAPE 循环块", g.loop);
        for (int f = 0; f < 5; f++) {
            assertEquals(7, g.delays.get(f)[0]);
            assertArrayEquals("第 " + f + " 帧像素索引应完全还原", expectedIndices(frames[f]), g.pixels.get(f));
        }
    }

    @Test
    public void largeNoiseFrameTriggersDictionaryClearAndStillDecodes() {
        int w = 400, h = 300;
        GifEncoder e = new GifEncoder(w, h, 5);
        Random rnd = new Random(7);
        int[][] frames = new int[4][];
        for (int f = 0; f < 4; f++) {
            int[] px = new int[w * h];
            for (int i = 0; i < px.length; i++) {
                if (f == 0) px[i] = 0xFF11131A;
                else if (f == 1) px[i] = 0xFFFFFFFF;
                else px[i] = 0xFF000000 | rnd.nextInt(0xFFFFFF);
            }
            frames[f] = px;
            e.addFrame(px);
        }
        Decoded g = decodeGif(e.toBytes());
        assertEquals(4, g.frames);
        for (int f = 0; f < 4; f++) {
            assertArrayEquals("噪点帧 " + f + " 应完全还原（含字典清表）",
                    expectedIndices(frames[f]), g.pixels.get(f));
        }
    }

    @Test
    public void singlePixelFrameAndSolidColorFrame() {
        GifEncoder one = new GifEncoder(1, 1, 5);
        one.addFrame(new int[]{0xFFFF0000});
        Decoded g1 = decodeGif(one.toBytes());
        assertEquals(1, g1.frames);
        assertArrayEquals(expectedIndices(new int[]{0xFFFF0000}), g1.pixels.get(0));

        GifEncoder solid = new GifEncoder(64, 48, 10);
        int[] px = new int[64 * 48];
        java.util.Arrays.fill(px, 0xFF07C160);
        solid.addFrame(px);
        Decoded g2 = decodeGif(solid.toBytes());
        assertEquals(1, g2.frames);
        assertArrayEquals(expectedIndices(px), g2.pixels.get(0));
    }
}
