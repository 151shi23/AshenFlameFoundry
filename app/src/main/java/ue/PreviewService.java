package ue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 统一预览服务：给 UI 层（安卓 ImageView / 桌面看图）提供"导出前先看效果"的数据。
 * kind:
 *   image    → png = 资源原字节（UI 直接显示），info 含尺寸
 *   skin3d   → png = 3/4 主图，png2 = 前后左右四视图（软件光栅化渲染）
 *   audio    → png=null，info 含格式/采样率/声道/时长
 *   video    → info 含容器 brand/大小
 *   model    → info 含模型格式说明（不做 3D 预览）
 *   psd-layer→ png = 指定图层的 RGBA 渲染
 * 零依赖，纯 Java 8。
 */
public final class PreviewService {

    public static final class Out {
        public String kind;
        public byte[] png;        // 预览图（可能 null）
        public byte[] png2;       // 第二张（皮肤四视图，可能 null）
        public int w, h;
        public Map<String, String> info = new LinkedHashMap<>();
        public boolean skin;      // 是否 MC 皮肤
        public String skinModel;  // classic / alex
    }

    private PreviewService() {}

    /** 图片资源预览：原图直出；若为 MC 皮肤则额外渲染 3D 实体预览 */
    public static Out image(byte[] bytes, String fmt) throws Exception {
        Out o = new Out();
        o.kind = "image";
        o.png = bytes;
        if ("png".equals(fmt)) {
            int[] size = PngReader.sizeOf(bytes);
            o.w = size[0];
            o.h = size[1];
            o.info.put("尺寸", o.w + "×" + o.h);
            ue.PngReader.Image img = PngReader.decodeBytes(bytes);
            if (SkinDetector.isSkin(img.w, img.h, img.rgba)) {
                o.skin = true;
                o.skinModel = SkinDetector.detectModel(img.w, img.h, img.rgba);
                o.kind = "skin3d";
                java.io.ByteArrayOutputStream b1 = new java.io.ByteArrayOutputStream();
                java.io.ByteArrayOutputStream b2 = new java.io.ByteArrayOutputStream();
                SkinRenderer.renderTo(img.rgba, img.w, img.h, b1, b2);
                o.png = b1.toByteArray();
                o.png2 = b2.toByteArray();
                o.info.put("模型", o.skinModel);
            }
        } else {
            o.info.put("格式", fmt);
        }
        o.info.put("大小", bytes.length + " B");
        return o;
    }

    /** 音频元信息（wav/ogg/mp3/flac） */
    public static Out audio(byte[] bytes, String fmt) {
        Out o = new Out();
        o.kind = "audio";
        o.info.put("格式", fmt);
        o.info.put("大小", bytes.length + " B");
        try {
            switch (fmt) {
                case "wav": parseWav(bytes, o); break;
                case "ogg": parseOgg(bytes, o); break;
                case "mp3": parseMp3(bytes, o); break;
                case "flac": parseFlac(bytes, o); break;
                default: break;
            }
        } catch (Exception e) {
            o.info.put("解析", "头部解析失败: " + e.getMessage());
        }
        return o;
    }

    /** 视频容器信息（ftyp brand） */
    public static Out video(byte[] bytes, String fmt) {
        Out o = new Out();
        o.kind = "video";
        o.info.put("格式", fmt);
        o.info.put("大小", bytes.length + " B");
        if (bytes.length > 12 && bytes[4] == 'f' && bytes[5] == 't' && bytes[6] == 'y' && bytes[7] == 'p') {
            String brand = new String(bytes, 8, 4, StandardCharsets.US_ASCII);
            o.info.put("brand", brand);
        }
        return o;
    }

    // ---------------- 音频头解析 ----------------

    private static void parseWav(byte[] b, Out o) {
        // RIFF....WAVE → 找 "fmt " chunk
        int p = 12;
        while (p + 8 <= b.length) {
            String id = new String(b, p, 4, StandardCharsets.US_ASCII);
            int len = (b[p + 4] & 0xFF) | (b[p + 5] & 0xFF) << 8 | (b[p + 6] & 0xFF) << 16 | (b[p + 7] & 0xFF) << 24;
            if ("fmt ".equals(id) && p + 8 + 16 <= b.length) {
                int ch = (b[p + 10] & 0xFF) | (b[p + 11] & 0xFF) << 8;
                int rate = (b[p + 12] & 0xFF) | (b[p + 13] & 0xFF) << 8 | (b[p + 14] & 0xFF) << 16 | (b[p + 15] & 0xFF) << 24;
                int bits = (b[p + 22] & 0xFF) | (b[p + 23] & 0xFF) << 8;
                o.info.put("声道", String.valueOf(ch));
                o.info.put("采样率", rate + " Hz");
                o.info.put("位深", bits + " bit");
                o.info.put("_rate", String.valueOf(rate));
                o.info.put("_ch", String.valueOf(ch));
                o.info.put("_bits", String.valueOf(bits));
            } else if ("data".equals(id)) {
                o.info.put("data长度", len + " B");
                o.info.put("_data", String.valueOf(len));
                break;
            }
            p += 8 + len + (len & 1);
        }
        // 时长合成（fmt + data 都齐时）
        try {
            long data = Long.parseLong(o.info.getOrDefault("_data", "0"));
            int rate = Integer.parseInt(o.info.getOrDefault("_rate", "0"));
            int ch = Integer.parseInt(o.info.getOrDefault("_ch", "0"));
            int bits = Integer.parseInt(o.info.getOrDefault("_bits", "0"));
            if (data > 0 && rate > 0 && ch > 0 && bits > 0)
                o.info.put("时长", String.format("%.1f 秒", data / (rate * ch * bits / 8.0)));
        } catch (Exception ignore) {}
        o.info.keySet().removeIf(k -> k.startsWith("_"));
    }

    private static void parseOgg(byte[] b, Out o) {
        // 第一页 header 后为识别包：Vorbis (1 vorbis...) 或 OpusHead
        int p = 28;
        if (p + 8 <= b.length && b[p + 1] == 'v' && b[p + 2] == 'o' && b[p + 3] == 'r'
                && b[p + 4] == 'b' && b[p + 5] == 'i' && b[p + 6] == 's') {
            int rate = (b[p + 12] & 0xFF) | (b[p + 13] & 0xFF) << 8 | (b[p + 14] & 0xFF) << 16 | (b[p + 15] & 0xFF) << 24;
            int ch = b[p + 11] & 0xFF;
            o.info.put("编码", "Vorbis");
            o.info.put("声道", String.valueOf(ch));
            o.info.put("采样率", rate + " Hz");
        } else if (p + 8 <= b.length && new String(b, p, 8, StandardCharsets.US_ASCII).contains("OpusHead")) {
            o.info.put("编码", "Opus");
            o.info.put("采样率", "48000 Hz（内部恒定）");
        } else {
            o.info.put("编码", "未知 Ogg 流");
        }
    }

    private static void parseMp3(byte[] b, Out o) {
        int p = 0;
        if (b.length > 3 && b[0] == 'I' && b[1] == 'D' && b[2] == '3') {
            int sz = ((b[6] & 0x7F) << 21) | ((b[7] & 0x7F) << 14) | ((b[8] & 0x7F) << 7) | (b[9] & 0x7F);
            p = 10 + sz;
            o.info.put("ID3", sz + " B");
        }
        // 找帧同步 0xFF Ex
        while (p + 4 <= b.length && (b[p] & 0xFF) != 0xFF) p++;
        if (p + 4 > b.length) return;
        int h = ((b[p] & 0xFF) << 24) | ((b[p + 1] & 0xFF) << 16) | ((b[p + 2] & 0xFF) << 8) | (b[p + 3] & 0xFF);
        int ver = (h >> 19) & 3, layer = (h >> 17) & 3, brIdx = (h >> 12) & 0xF, srIdx = (h >> 10) & 3, chMode = (h >> 6) & 3;
        int[][] SR = {{44100, 48000, 32000}, {22050, 24000, 16000}, {11025, 12000, 8000}};
        int[] BR = {0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 0}; // MPEG1 L3
        if (ver <= 2 && srIdx < 3) {
            int sr = SR[Math.min(ver, 2)][srIdx];
            o.info.put("采样率", sr + " Hz");
            o.info.put("声道", chMode == 3 ? "单声道" : "立体声");
            if (brIdx > 0 && brIdx < 15) {
                int kbps = ver == 3 ? BR[brIdx] : BR[brIdx] / 2;
                o.info.put("比特率", kbps + " kbps（约）");
                o.info.put("时长（约）", String.format("%.1f 秒", bytesLen(b) * 8.0 / (kbps * 1000)));
            }
        }
    }

    private static void parseFlac(byte[] b, Out o) {
        // fLaC + STREAMINFO(4B头+34B)
        if (b.length < 42) return;
        int p = 4;
        int sr = (b[p + 10] & 0xFF) << 12 | (b[p + 11] & 0xFF) << 4 | (b[p + 12] & 0xFF) >>> 4;
        int ch = ((b[p + 12] >> 1) & 0x7) + 1;
        int bits = (((b[p + 12] & 1) << 4) | (b[p + 13] & 0xFF) >>> 4) + 1;
        long total = (b[p + 13] & 0xF) & 0xFFFFFFFFL;
        total = (total << 32) | ((b[p + 14] & 0xFFL) << 24) | ((b[p + 15] & 0xFFL) << 16)
                | ((b[p + 16] & 0xFFL) << 8) | (b[p + 17] & 0xFFL);
        o.info.put("采样率", sr + " Hz");
        o.info.put("声道", String.valueOf(ch));
        o.info.put("位深", bits + " bit");
        if (sr > 0 && total > 0) o.info.put("时长", String.format("%.1f 秒", total / (double) sr));
    }

    private static int bytesLen(byte[] b) { return b.length; }
}
