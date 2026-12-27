package com.mineways.mocap;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * 纯 Java GIF89a 编码器（无第三方依赖，JVM 可单测）。
 *
 * <p>调色板用固定 3-3-2 RGB（256 色）：R 3 位、G 3 位、B 2 位，索引 = (r>>5)<<5 | (g>>5)<<2 | (b>>6)。
 * 对火柴人预览（深底 + 几根彩色线条）完全够用，且不需要量化搜索。
 * 支持循环（NETSCAPE2.0）、逐帧延时（1/100 秒）与 LZW 压缩。
 */
public final class GifEncoder {

    private final int w, h, delayCs;
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private boolean headerDone = false;
    private int frameCount = 0;

    public GifEncoder(int width, int height, int delayCs) {
        if (width <= 0 || height <= 0) throw new IllegalArgumentException("尺寸必须为正");
        this.w = width;
        this.h = height;
        this.delayCs = Math.max(1, delayCs);
    }

    private static byte[] palette() {
        byte[] p = new byte[768];
        for (int i = 0; i < 256; i++) {
            int r = ((i >> 5) & 7) * 255 / 7;
            int g = ((i >> 2) & 7) * 255 / 7;
            int b = (i & 3) * 255 / 3;
            p[i * 3] = (byte) r;
            p[i * 3 + 1] = (byte) g;
            p[i * 3 + 2] = (byte) b;
        }
        return p;
    }

    /** 加一帧（ARGB，长度 = w*h）。 */
    public void addFrame(int[] argb) {
        if (argb.length < w * h) throw new IllegalArgumentException("帧像素不足");
        if (!headerDone) writeHeader();
        byte[] idx = new byte[w * h];
        for (int i = 0; i < w * h; i++) {
            int c = argb[i];
            int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
            idx[i] = (byte) (((r >> 5) << 5) | ((g >> 5) << 2) | (b >> 6));
        }
        // Graphic Control Extension
        out.write(0x21);
        out.write(0xF9);
        out.write(0x04);
        out.write(0x04);                       // disposal = 1 (do not dispose), no transparency
        out.write(delayCs & 0xFF);
        out.write((delayCs >> 8) & 0xFF);
        out.write(0x00);
        out.write(0x00);
        // Image Descriptor
        out.write(0x2C);
        writeShort(0);
        writeShort(0);
        writeShort(w);
        writeShort(h);
        out.write(0x00);                       // no local color table, not interlaced
        out.write(0x08);                       // LZW minimum code size = 8
        lzw(idx);
        frameCount++;
    }

    private void writeHeader() {
        headerDone = true;
        writeAscii("GIF89a");
        writeShort(w);
        writeShort(h);
        out.write(0xF7);                       // GCT flag=1, color res=7, sort=0, size=7 (256)
        out.write(0x00);                       // background color index
        out.write(0x00);                       // pixel aspect ratio
        out.write(palette(), 0, 768);
        // NETSCAPE2.0 loop forever
        out.write(0x21);
        out.write(0xFF);
        out.write(0x0B);
        writeAscii("NETSCAPE2.0");
        out.write(0x03);
        out.write(0x01);
        writeShort(0);
        out.write(0x00);
    }

    /** 结束并写出 GIF（OutputStream 由调用方关闭）。 */
    public void finish(OutputStream os) throws IOException {
        if (!headerDone) writeHeader();
        out.write(0x3B);
        out.writeTo(os);
        os.flush();
    }

    public byte[] toBytes() {
        if (!headerDone) writeHeader();
        out.write(0x3B);
        return out.toByteArray();
    }

    public int frameCount() {
        return frameCount;
    }

    private void writeAscii(String s) {
        for (int i = 0; i < s.length(); i++) out.write(s.charAt(i));
    }

    private void writeShort(int v) {
        out.write(v & 0xFF);
        out.write((v >> 8) & 0xFF);
    }

    // ---------------------------------------------------------------- LZW

    private void lzw(byte[] pixels) {
        int clear = 256, eoi = 257;
        int codeSize = 9;
        int next = 258;
        int maxCode = 511;
        java.util.HashMap<Integer, Integer> table = new java.util.HashMap<Integer, Integer>();
        ByteArrayOutputStream bits = new ByteArrayOutputStream();

        int bitBuf = 0, bitCnt = 0;
        // 写 clear
        bitBuf |= clear << bitCnt;
        bitCnt += codeSize;
        while (bitCnt >= 8) {
            bits.write(bitBuf & 0xFF);
            bitBuf >>>= 8;
            bitCnt -= 8;
        }
        int prefix = pixels[0] & 0xFF;
        for (int i = 1; i < pixels.length; i++) {
            int c = pixels[i] & 0xFF;
            int key = (prefix << 8) | c;
            Integer code = table.get(key);
            if (code != null) {
                prefix = code;
                continue;
            }
            // 输出 prefix
            bitBuf |= prefix << bitCnt;
            bitCnt += codeSize;
            while (bitCnt >= 8) {
                bits.write(bitBuf & 0xFF);
                bitBuf >>>= 8;
                bitCnt -= 8;
            }
            if (next <= 4095) {
                table.put(key, next);
                next++;
            }
            // 注意：编码器 add 条目比解码器早一步（编码器在发码后立即入表，解码器收到码后才入表，
            // 且首码不入表），所以位宽必须等 next 越过 maxCode+1 再升；否则会比解码器早一码切位宽，
            // 生成的文件在部分解码器（Android / PIL / 浏览器）里直接报「图片损坏」。
            if (next > maxCode + 1 && codeSize < 12) {
                codeSize++;
                maxCode = (1 << codeSize) - 1;
            }
            if (next > 4095) {
                // 字典满：发 clear，重置
                bitBuf |= clear << bitCnt;
                bitCnt += codeSize;
                while (bitCnt >= 8) {
                    bits.write(bitBuf & 0xFF);
                    bitBuf >>>= 8;
                    bitCnt -= 8;
                }
                table.clear();
                next = 258;
                codeSize = 9;
                maxCode = 511;
            }
            prefix = c;
        }
        // 输出最后一个 prefix
        bitBuf |= prefix << bitCnt;
        bitCnt += codeSize;
        while (bitCnt >= 8) {
            bits.write(bitBuf & 0xFF);
            bitBuf >>>= 8;
            bitCnt -= 8;
        }
        // 输出 EOI
        bitBuf |= eoi << bitCnt;
        bitCnt += codeSize;
        while (bitCnt >= 8) {
            bits.write(bitBuf & 0xFF);
            bitBuf >>>= 8;
            bitCnt -= 8;
        }
        if (bitCnt > 0) bits.write(bitBuf & 0xFF);

        byte[] data = bits.toByteArray();
        // 子块：每块最多 255 字节
        int off = 0;
        while (off < data.length) {
            int n = Math.min(255, data.length - off);
            out.write(n);
            out.write(data, off, n);
            off += n;
        }
        out.write(0x00);
    }
}
