package ue;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

/**
 * 零依赖 PNG 编码器（RGBA 8bit）。
 * 用于 PSD 图层导出、以及任何需要把原始像素落盘为 PNG 的场景。
 * 结构：签名 + IHDR + IDAT(deflate, 每行前置 filter 0) + IEND。
 */
public final class PngWriter {

    private PngWriter() {}

    /** rgba 长度必须 = w*h*4，行优先，预乘无关（直接存直色） */
    public static void write(Path file, int w, int h, byte[] rgba) throws Exception {
        try (OutputStream os = Files.newOutputStream(file)) {
            write(os, w, h, rgba);
        }
    }

    /** 流式输出（内存预览用） */
    public static void write(OutputStream os, int w, int h, byte[] rgba) throws Exception {
        if (rgba.length != (long) w * h * 4)
            throw new IllegalArgumentException("RGBA 长度不符: " + rgba.length + " != " + (long) w * h * 4);
        {
            os.write(new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});

            // IHDR
            byte[] ihdr = new byte[13];
            putI32(ihdr, 0, w);
            putI32(ihdr, 4, h);
            ihdr[8] = 8;   // bit depth
            ihdr[9] = 6;   // color type: RGBA
            ihdr[10] = 0;  // compression
            ihdr[11] = 0;  // filter
            ihdr[12] = 0;  // interlace
            chunk(os, "IHDR", ihdr);

            // 原始行数据（filter 0 + 行）
            byte[] raw = new byte[h * (1 + w * 4)];
            for (int y = 0; y < h; y++) {
                int dst = y * (1 + w * 4);
                raw[dst] = 0; // filter: None
                System.arraycopy(rgba, y * w * 4, raw, dst + 1, w * 4);
            }
            Deflater def = new Deflater(Deflater.BEST_SPEED);
            def.setInput(raw);
            def.finish();
            byte[] idat = new byte[raw.length + 64];
            int n = 0;
            while (!def.finished()) {
                n += def.deflate(idat, n, idat.length - n);
            }
            def.end();
            byte[] idatExact = new byte[n];
            System.arraycopy(idat, 0, idatExact, 0, n);
            chunk(os, "IDAT", idatExact);

            chunk(os, "IEND", new byte[0]);
        }
    }

    private static void chunk(OutputStream os, String type, byte[] data) throws Exception {
        byte[] len = new byte[4];
        putI32(len, 0, data.length);
        os.write(len);
        byte[] tb = type.getBytes(StandardCharsets.US_ASCII);
        os.write(tb);
        os.write(data);
        CRC32 crc = new CRC32();
        crc.update(tb);
        crc.update(data);
        byte[] cb = new byte[4];
        putI32(cb, 0, (int) crc.getValue());
        os.write(cb);
    }

    private static void putI32(byte[] b, int off, int v) {
        b[off]     = (byte) (v >>> 24);
        b[off + 1] = (byte) (v >>> 16);
        b[off + 2] = (byte) (v >>> 8);
        b[off + 3] = (byte) v;
    }
}
