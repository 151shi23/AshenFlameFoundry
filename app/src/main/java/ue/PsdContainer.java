package ue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.Deflater;

/**
 * PSD 图层解析与提取（Adobe Photoshop File Format 规范实现）。
 * 支持范围：
 *  - 8bit 深度；模式 1(灰度) / 3(RGB)；通道 3 或 4
 *  - 图层数据压缩：0 raw / 1 RLE(PackBits)
 *  - 导出：每图层一张 RGBA PNG（名字取 luni/Pascal）+ 合成图 composite.png
 * 不支持：16/32bit、CMYK/Lab/多通道、2xx PSD、图层效果渲染（只导原始像素）。
 *
 * 文件结构（大端）：
 *  Header(26) | ColorModeData(u32+len) | ImageResources(u32+len)
 *  | LayerAndMaskInfo(u32+len){ LayerInfo(u32+len){ count u16 + N 条 LayerRecord + 全部通道数据 }
 *     | GlobalLayerMaskInfo(u32+len) | 额外图层信息... }
 *  | ImageData(合成图)
 */
public final class PsdContainer {

    private PsdContainer() {}

    /** 解析结果：图层 + 合成图（preview 与 extract 共用） */
    public static final class PsdLayer {
        public final String name; public final int w, h; public final byte[] rgba;
        PsdLayer(String name, int w, int h, byte[] rgba) { this.name = name; this.w = w; this.h = h; this.rgba = rgba; }
    }

    public static final class Parsed {
        public int width, height, depth, mode, channels;
        public java.util.List<PsdLayer> layers = new java.util.ArrayList<>(); // 顺序 = 文件层序
        public PsdLayer composite;
        public java.util.List<String> warnings = new java.util.ArrayList<>();
    }

    /** 完整解析 PSD（图层 RGBA + 合成图）。供 extract / preview 共用。 */
    public static Parsed parse(byte[] all) throws Exception {
        Parsed out = new Parsed();
        BE r = new BE(all);

        // ---- Header ----
        r.skip(4);                       // 8BPS
        int version = r.u16();           // 1
        if (version != 1) throw new IllegalArgumentException("仅支持 PSD(v1)，收到版本 " + version);
        r.skip(6);                       // 保留
        int channels = r.u16();
        int height = r.u32();
        int width = r.u32();
        int depth = r.u16();
        int mode = r.u16();
        if (depth != 8) throw new IllegalArgumentException("仅支持 8bit PSD，收到 " + depth + "bit");
        if (mode != 1 && mode != 3) throw new IllegalArgumentException("仅支持灰度/RGB 模式，收到 mode=" + mode);
        out.depth = depth; out.mode = mode; out.channels = channels;
        out.width = width; out.height = height;

        // ---- ColorModeData ----
        int cmLen = (int) r.u32();
        r.skip(cmLen);
        // ---- ImageResources ----
        int irLen = (int) r.u32();
        r.skip(irLen);
        // ---- LayerAndMaskInfo ----
        long lamiStart = r.pos;
        long lamiLen = r.u32();
        long lamiEnd = lamiStart + 4 + lamiLen;  // lamiLen 不含长度字段自身

        long layerInfoLen = r.u32();     // LayerInfo 块长（相对其后）
        long layerInfoEnd = r.pos + layerInfoLen;
        int layerCount = r.u16();
        boolean firstIsTransparency = false;
        if (layerCount < 0) { firstIsTransparency = true; layerCount = -layerCount; }

        // LayerRecord × N
        int n = layerCount;
        int[] tops = new int[n], lefts = new int[n], bottoms = new int[n], rights = new int[n];
        int[][] chIds = new int[n][];
        long[][] chLens = new long[n][];
        String[] names = new String[n];

        for (int i = 0; i < n; i++) {
            tops[i] = r.i32(); lefts[i] = r.i32(); bottoms[i] = r.i32(); rights[i] = r.i32();
            int w = rights[i] - lefts[i], h = bottoms[i] - tops[i];
            int chCount = r.u16();
            chIds[i] = new int[chCount];
            chLens[i] = new long[chCount];
            for (int c = 0; c < chCount; c++) {
                chIds[i][c] = r.i16();
                chLens[i][c] = r.u32(); // 含 2 字节压缩标记
            }
            r.skip(4 + 4 + 1 + 1 + 1 + 1);  // 8BIM + blendKey + opacity + clipping + flags + filler
            long extraLen = r.u32();
            long extraEnd = r.pos + extraLen;
            // mask data
            long maskLen = r.u32();
            if (maskLen > 0) r.skip(maskLen);
            // blending ranges
            long brLen = r.u32();
            if (brLen > 0) r.skip(brLen);
            // Pascal name
            int nameLen = r.u8();
            int padded = ((nameLen + 4) & ~3);
            String pascal = new String(all, (int) r.pos, nameLen, StandardCharsets.ISO_8859_1);
            r.skip(padded - 1);
            names[i] = pascal;
            // additional info blocks（找 luni 真名）
            while (r.pos + 8 <= extraEnd) {
                String sig = str(all, (int) r.pos, 4);
                r.skip(4);
                String key = str(all, (int) r.pos, 4);
                r.skip(4);
                long dLen = key.equals("lmfx") || key.equals("vscm") || key.equals("cinf")
                        && sig.equals("8B64") ? r.u64() : r.u32();
                if (dLen < 0 || r.pos + dLen > extraEnd) { r.pos = extraEnd; break; }
                long blkStart = r.pos;
                if (key.equals("luni")) {
                    long chars = r.u32();
                    long bytesAvail = dLen - 4;
                    int take = (int) Math.min(chars * 2, bytesAvail);
                    String uni = new String(all, (int) r.pos, take, StandardCharsets.UTF_16BE);
                    uni = uni.replace("\0", "").trim();
                    if (!uni.isEmpty()) names[i] = uni;
                }
                r.pos = blkStart + dLen;  // 无论是否读取内容，块游标强制收敛到块尾
                if (r.pos > extraEnd) r.pos = extraEnd;
            }
            r.pos = extraEnd;
        }

        // 通道数据（紧跟所有 record 之后，顺序同 record）
        int pngIdx = 1;
        for (int i = 0; i < n; i++) {
            int w = rights[i] - lefts[i], h = bottoms[i] - tops[i];
            if (w <= 0 || h <= 0 || (long) w * h > 200_000_000L) {
                out.warnings.add("图层 " + i + " 尺寸异常(" + w + "x" + h + ")，跳过");
                continue;
            }
            byte[][] planes = new byte[4][]; // 0R 1G 2B -1A
            for (int c = 0; c < chIds[i].length; c++) {
                long blkStart = r.pos;
                int comp = r.u16();
                long dataLen = chLens[i][c] - 2;
                int id = chIds[i][c];
                int map = mapChannel(id, mode);
                if (map < 0 && id != -2 && id != -3) { r.skip(dataLen); continue; }
                byte[] plane;
                if (comp == 0) {
                    plane = new byte[w * h];
                    r.readFully(plane, 0, plane.length);
                } else if (comp == 1) {
                    long tblStart = r.pos;
                    int rows = h;
                    r.skip((long) rows * 2);
                    plane = new byte[w * h];
                    for (int y = 0; y < h; y++) {
                        int lineLen = ((all[(int) (tblStart + y * 2)] & 0xFF) << 8)
                                | (all[(int) (tblStart + y * 2 + 1)] & 0xFF);
                        byte[] packed = new byte[lineLen];
                        r.readFully(packed, 0, lineLen);
                        unpackBits(packed, 0, plane, y * w, w);
                    }
                } else {
                    r.skip(dataLen);
                    continue;
                }
                // 消费量与记录值校验，防止解码读飞污染后续通道
                if (r.pos != blkStart + chLens[i][c]) {
                    out.warnings.add("图层 " + i + " 通道 id=" + id + " 消费 " + (r.pos - blkStart)
                            + "B 与记录 " + chLens[i][c] + "B 不符，已收敛");
                    r.pos = blkStart + chLens[i][c];
                }
                if (map >= 0 && map < 4) planes[map] = plane;
            }
            byte[] rgba = new byte[w * h * 4];
            boolean isGray = (mode == 1);
            for (int p = 0; p < w * h; p++) {
                int R = planes[0] == null ? 0 : planes[0][p] & 0xFF;
                int G = planes[1] == null ? R : planes[1][p] & 0xFF;
                int B = planes[2] == null ? R : planes[2][p] & 0xFF;
                if (isGray) { G = R; B = R; }
                int A = planes[3] == null ? 255 : planes[3][p] & 0xFF;
                if (firstIsTransparency && i == 0 && planes[3] == null) A = 255;
                rgba[p * 4] = (byte) R;
                rgba[p * 4 + 1] = (byte) G;
                rgba[p * 4 + 2] = (byte) B;
                rgba[p * 4 + 3] = (byte) A;
            }
            String safe = safeName(names[i]);
            out.layers.add(new PsdLayer(names[i], w, h, rgba));
        }
        r.pos = lamiEnd;

        // ---- 合成图 ImageData ----
        int comp = r.u16();
        byte[] rgba = new byte[width * height * 4];
        if (comp == 0) {
            int chs = channels;
            byte[] planeR = new byte[width * height];
            r.readFully(planeR, 0, planeR.length);
            byte[] planeG = chs >= 3 ? new byte[width * height] : planeR;
            byte[] planeB = chs >= 3 ? new byte[width * height] : planeR;
            byte[] planeA = chs >= 4 ? new byte[width * height] : null;
            if (chs >= 3) { r.readFully(planeG, 0, planeG.length); r.readFully(planeB, 0, planeB.length); }
            if (planeA != null) r.readFully(planeA, 0, planeA.length);
            fillComposite(rgba, planeR, planeG, planeB, planeA, width * height, mode == 1);
        } else if (comp == 1) {
            int rows = height;
            long tblStart = r.pos;
            r.skip((long) rows * channels * 2);
            int px = width * height;
            byte[][] planes = new byte[channels][];
            for (int c = 0; c < channels; c++) {
                planes[c] = new byte[px];
                for (int y = 0; y < height; y++) {
                    int off = (int) (tblStart + (c * rows + y) * 2);
                    int lineLen = ((all[off] & 0xFF) << 8) | (all[off + 1] & 0xFF);
                    byte[] packed = new byte[lineLen];
                    r.readFully(packed, 0, lineLen);
                    unpackBits(packed, 0, planes[c], y * width, width);
                }
            }
            byte[] pR = mode == 1 ? planes[0] : planes[0];
            byte[] pG = mode == 1 ? planes[0] : (channels >= 3 ? planes[1] : planes[0]);
            byte[] pB = mode == 1 ? planes[0] : (channels >= 3 ? planes[2] : planes[0]);
            byte[] pA = channels >= 4 ? planes[3] : null;
            fillComposite(rgba, pR, pG, pB, pA, px, mode == 1);
        } else {
            out.warnings.add("合成图压缩方式 " + comp + " 不支持，未导出 composite");
        }
        if (comp == 0 || comp == 1) {
            out.composite = new PsdLayer("composite", width, height, rgba);
        }

        return out;
    }

    /** 选择性导出（select: "@layer:N" / "@composite"；null = 全部） */
    public static ExtractResult extract(Path file, ExtractResult res, Path outDir, Extractor.Opt opt) throws Exception {
        byte[] all = Files.readAllBytes(file);
        Parsed psd = parse(all);
        res.warnings.addAll(psd.warnings);
        java.util.Set<String> sel = opt.select;
        boolean selected = sel == null;
        int pngIdx = 1;
        for (PsdLayer l : psd.layers) {
            if (sel != null && !sel.contains("@layer:" + (psd.layers.indexOf(l)))) continue;
            selected = true;
            String safe = safeName(l.name);
            Path out = outDir.resolve(String.format("psd_layers/%02d_%s.png", pngIdx++, safe));
            Files.createDirectories(out.getParent());
            PngWriter.write(out, l.w, l.h, l.rgba);
            res.items.add(new ExtractResult.Item("psd_layers", "layer", l.name,
                    "psd_layers/" + out.getFileName(), (long) l.rgba.length));
            res.bump("psd_layers");
        }
        if ((sel == null || sel.contains("@composite")) && psd.composite != null) {
            selected = true;
            Path out = outDir.resolve("psd_layers/composite.png");
            Files.createDirectories(out.getParent());
            PngWriter.write(out, psd.composite.w, psd.composite.h, psd.composite.rgba);
            res.items.add(new ExtractResult.Item("psd_layers", "composite", "(合成图)",
                    "psd_layers/composite.png", (long) psd.composite.rgba.length));
            res.bump("psd_layers");
        }
        if (sel != null && !selected) res.warnings.add("PSD 选择集未命中任何图层/合成图");
        res.detectedType = "psd";
        res.warnings.add("PSD 支持范围: 8bit 灰度/RGB；16bit、CMYK/Lab、智能对象效果不支持");
        return res;
    }

    private static void fillComposite(byte[] rgba, byte[] pR, byte[] pG, byte[] pB, byte[] pA, int px, boolean gray) {
        for (int p = 0; p < px; p++) {
            int R = pR[p] & 0xFF;
            int G = gray ? R : (pG[p] & 0xFF);
            int B = gray ? R : (pB[p] & 0xFF);
            int A = pA == null ? 255 : (pA[p] & 0xFF);
            rgba[p * 4] = (byte) R;
            rgba[p * 4 + 1] = (byte) G;
            rgba[p * 4 + 2] = (byte) B;
            rgba[p * 4 + 3] = (byte) A;
        }
    }

    private static int mapChannel(int id, int mode) {
        switch (id) {
            case -1: return 3; // alpha
            case 0:  return 0; // R / Gray
            case 1:  return 1; // G
            case 2:  return 2; // B
            default: return -1;
        }
    }

    /** PackBits 解码（PSD RLE） */
    static void unpackBits(byte[] in, int inOff, byte[] out, int outOff, int rowLen) {
        int ip = inOff, op = outOff, end = outOff + rowLen;
        while (op < end && ip < in.length) {
            int b = in[ip++];
            if (b >= 0) {                       // 字面量 n+1
                int cnt = b + 1;
                cnt = Math.min(cnt, end - op);
                for (int k = 0; k < cnt; k++) out[op++] = in[ip++];
            } else if (b >= -127) {             // 重复 -b+1
                int cnt = -b + 1;
                cnt = Math.min(cnt, end - op);
                byte v = in[ip++];
                for (int k = 0; k < cnt; k++) out[op++] = v;
            } // -128: noop
        }
        while (op < end) out[op++] = 0; // 不足补 0
    }

    private static String str(byte[] all, int off, int len) {
        return new String(all, off, len, StandardCharsets.US_ASCII);
    }

    static String safeName(String name) {
        String s = name == null ? "layer" : name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        if (s.isEmpty()) s = "layer";
        return s.length() > 48 ? s.substring(0, 48) : s;
    }

    /** 大端读取器 */
    static final class BE {
        final byte[] a;
        long pos;
        BE(byte[] a) { this.a = a; }
        int u8()  { return a[(int) pos++] & 0xFF; }
        int u16() { int v = ((a[(int) pos] & 0xFF) << 8) | (a[(int) pos + 1] & 0xFF); pos += 2; return v; }
        int i16() { return (short) u16(); }
        int u32() { int v = (int) ((a[(int) pos] & 0xFF) << 24 | (a[(int) pos + 1] & 0xFF) << 16
                    | (a[(int) pos + 2] & 0xFF) << 8 | (a[(int) pos + 3] & 0xFF)); pos += 4; return v; }
        int i32() { return u32(); }
        long u64() { return (u32() & 0xFFFFFFFFL) << 32 | (u32() & 0xFFFFFFFFL); }
        void skip(long n) { pos += n; }
        void readFully(byte[] dst, int off, int len) {
            System.arraycopy(a, (int) pos, dst, off, len);
            pos += len;
        }
    }
}
