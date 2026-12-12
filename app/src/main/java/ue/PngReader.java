package ue;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.Inflater;

/**
 * 零依赖 PNG 解码器（只读）。
 * 支持范围：8bit 的灰度(0)/RGB(2)/索引(3)/灰度A(4)/RGBA(6)；全部 5 种行滤波；
 * PLTE/tRNS；无隔行（Adam7 不支持）。统一输出 RGBA8。
 * 用途：MC 皮肤渲染、图片预览尺寸/像素分析。
 */
public final class PngReader {

    /** 解码结果：RGBA8 像素 + 尺寸 */
    public static final class Image {
        public final int w, h;
        public final byte[] rgba; // w*h*4
        public Image(int w, int h, byte[] rgba) { this.w = w; this.h = h; this.rgba = rgba; }
    }

    private PngReader() {}

    /** 快速读尺寸（只扫 IHDR，不解码像素） */
    public static int[] size(Path file) throws Exception {
        byte[] head = new byte[33];
        int n = readUpTo(file, head);
        if (n < 33 || head[0] != (byte) 0x89 || head[1] != 'P') throw new IllegalArgumentException("非 PNG");
        int w = i32(head, 16), h = i32(head, 20);
        return new int[]{w, h};
    }

    /** 字节版快速尺寸（IHDR） */
    public static int[] sizeOf(byte[] d) {
        if (d.length < 24 || d[0] != (byte) 0x89 || d[1] != 'P') throw new IllegalArgumentException("非 PNG 数据");
        return new int[]{i32(d, 16), i32(d, 20)};
    }

    /** 字节版别名（PreviewService 用） */
    public static Image decodeBytes(byte[] d) throws Exception {
        return read(d);
    }

    public static Image read(Path file) throws Exception {
        return read(Files.readAllBytes(file));
    }

    public static Image read(byte[] d) throws Exception {
        if (d.length < 33 || d[0] != (byte) 0x89 || d[1] != 'P' || d[2] != 'N' || d[3] != 'G')
            throw new IllegalArgumentException("非 PNG 数据");
        int w = i32(d, 16), h = i32(d, 20);
        int bitDepth = d[24] & 0xFF;
        int colorType = d[25] & 0xFF;
        int interlace = d[28] & 0xFF;
        if (w <= 0 || h <= 0 || (long) w * h > 50_000_000L)
            throw new IllegalArgumentException("尺寸异常 " + w + "x" + h);
        if (bitDepth != 8) throw new IllegalArgumentException("仅支持 8bit PNG，收到 " + bitDepth + "bit");
        if (interlace != 0) throw new IllegalArgumentException("不支持隔行 PNG(Adam7)");
        if (colorType != 0 && colorType != 2 && colorType != 3 && colorType != 4 && colorType != 6)
            throw new IllegalArgumentException("不支持的颜色类型 " + colorType);

        // 扫块：PLTE/tRNS/IDAT
        int[] palette = null;
        byte[] trns = null;
        ByteArrayOutputStream idat = new ByteArrayOutputStream();
        int pos = 8;
        while (pos + 8 <= d.length) {
            int len = i32(d, pos);
            String type = new String(d, pos + 4, 4, StandardCharsets.US_ASCII);
            if (type.equals("IEND")) break;
            if (type.equals("PLTE")) {
                palette = new int[len / 3];
                for (int i = 0; i < palette.length; i++)
                    palette[i] = (d[pos + 8 + i * 3] & 0xFF) << 16 | (d[pos + 8 + i * 3 + 1] & 0xFF) << 8
                            | (d[pos + 8 + i * 3 + 2] & 0xFF);
            } else if (type.equals("tRNS")) {
                trns = new byte[len];
                System.arraycopy(d, pos + 8, trns, 0, len);
            } else if (type.equals("IDAT")) {
                idat.write(d, pos + 8, len);
            }
            pos += 12 + len;
        }
        if (idat.size() == 0) throw new IllegalArgumentException("PNG 无 IDAT");

        Inflater inf = new Inflater();
        try {
            inf.setInput(idat.toByteArray());
            byte[] raw = new byte[rawSize(w, h, colorType)];
            int got = inf.inflate(raw);
            if (got < raw.length) throw new IllegalArgumentException("PNG 像素数据不足（预期 " + raw.length + " 得 " + got + "）");
            while (!inf.finished()) {
                if (inf.needsInput()) throw new IllegalArgumentException("PNG 数据流意外结束");
                inf.inflate(new byte[4096]);
            }
            return compose(w, h, colorType, palette, trns, raw);
        } finally {
            inf.end();
        }
    }

    private static int rawSize(int w, int h, int colorType) {
        int bpp = channels(colorType);
        return h * (1 + w * bpp);
    }

    private static int channels(int colorType) {
        switch (colorType) {
            case 0: return 1;   // 灰
            case 2: return 3;   // RGB
            case 3: return 1;   // 索引
            case 4: return 2;   // 灰A
            default: return 4;  // RGBA
        }
    }

    /** 反滤波 + 调色板展开 → RGBA */
    static Image compose(int w, int h, int colorType, int[] palette, byte[] trns, byte[] raw) {
        int bpp = channels(colorType);
        int stride = w * bpp;
        byte[] cur = new byte[stride];
        byte[] prev = new byte[stride];
        byte[] rgba = new byte[w * h * 4];
        int p = 0;
        for (int y = 0; y < h; y++) {
            int filter = raw[p++] & 0xFF;
            System.arraycopy(raw, p, cur, 0, stride);
            p += stride;
            unfilter(filter, cur, prev, bpp);
            for (int x = 0; x < w; x++) {
                int o = (y * w + x) * 4;
                int c = x * bpp;
                switch (colorType) {
                    case 0: {
                        int g = cur[c] & 0xFF;
                        int a = (trns != null && (g & 0xFFFF) < trns.length) ? (trns[g] & 0xFF) : 255;
                        rgba[o] = rgba[o + 1] = rgba[o + 2] = (byte) g;
                        rgba[o + 3] = (byte) a;
                        break;
                    }
                    case 4: {
                        int g = cur[c] & 0xFF;
                        rgba[o] = rgba[o + 1] = rgba[o + 2] = (byte) g;
                        rgba[o + 3] = cur[c + 1];
                        break;
                    }
                    case 2: {
                        rgba[o] = cur[c];
                        rgba[o + 1] = cur[c + 1];
                        rgba[o + 2] = cur[c + 2];
                        rgba[o + 3] = (byte) 255;
                        break;
                    }
                    case 3: {
                        int idx = cur[c] & 0xFF;
                        if (palette == null || idx >= palette.length)
                            throw new IllegalArgumentException("索引越界 idx=" + idx);
                        int rgb = palette[idx];
                        rgba[o] = (byte) (rgb >> 16);
                        rgba[o + 1] = (byte) (rgb >> 8);
                        rgba[o + 2] = (byte) rgb;
                        rgba[o + 3] = (trns != null && idx < trns.length) ? trns[idx] : (byte) 255;
                        break;
                    }
                    default: {
                        rgba[o] = cur[c];
                        rgba[o + 1] = cur[c + 1];
                        rgba[o + 2] = cur[c + 2];
                        rgba[o + 3] = cur[c + 3];
                    }
                }
            }
            byte[] t = prev;
            prev = cur;
            cur = t;
        }
        return new Image(w, h, rgba);
    }

    private static void unfilter(int filter, byte[] cur, byte[] prev, int bpp) {
        switch (filter) {
            case 0: return;
            case 1: // Sub
                for (int i = bpp; i < cur.length; i++)
                    cur[i] = (byte) ((cur[i] & 0xFF) + (cur[i - bpp] & 0xFF));
                return;
            case 2: // Up
                for (int i = 0; i < cur.length; i++)
                    cur[i] = (byte) ((cur[i] & 0xFF) + (prev[i] & 0xFF));
                return;
            case 3: // Average
                for (int i = 0; i < cur.length; i++) {
                    int left = i >= bpp ? (cur[i - bpp] & 0xFF) : 0;
                    int up = prev[i] & 0xFF;
                    cur[i] = (byte) ((cur[i] & 0xFF) + ((left + up) >>> 1));
                }
                return;
            case 4: // Paeth
                for (int i = 0; i < cur.length; i++) {
                    int a = i >= bpp ? (cur[i - bpp] & 0xFF) : 0;
                    int b = prev[i] & 0xFF;
                    int c = i >= bpp ? (prev[i - bpp] & 0xFF) : 0;
                    cur[i] = (byte) ((cur[i] & 0xFF) + paeth(a, b, c));
                }
                return;
            default:
                throw new IllegalArgumentException("未知 PNG 行滤波 " + filter);
        }
    }

    private static int paeth(int a, int b, int c) {
        int p = a + b - c;
        int pa = Math.abs(p - a), pb = Math.abs(p - b), pc = Math.abs(p - c);
        if (pa <= pb && pa <= pc) return a;
        if (pb <= pc) return b;
        return c;
    }

    private static int i32(byte[] b, int off) {
        return (b[off] & 0xFF) << 24 | (b[off + 1] & 0xFF) << 16 | (b[off + 2] & 0xFF) << 8 | (b[off + 3] & 0xFF);
    }

    private static int readUpTo(Path f, byte[] buf) throws Exception {
        java.io.InputStream is = Files.newInputStream(f);
        try {
            int off = 0, r;
            while (off < buf.length && (r = is.read(buf, off, buf.length - off)) >= 0) off += r;
            return off;
        } finally {
            is.close();
        }
    }
}
