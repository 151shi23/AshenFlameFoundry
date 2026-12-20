package com.mineways.music;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 酷狗 KGM / KGMA / VPR 加密音频的<b>纯 JVM 解密内核</b>（无安卓依赖）。
 *
 * <p>协议依据 {@code kgm_unlock/docs/接入文档.md}：KGM 不是"另一种音频格式"，
 * 它只是给标准 FLAC/MP3/OGG 套了一层 <b>XOR 流密码</b>。剥掉这层壳得到的就是原始音频，
 * 因此"解密"与"无损"是同一件事 —— 输出与母带比特完全相同，不转码、不降采样、不降位深。
 *
 * <p><b>关键性质：随机访问成立。</b>任一字节只依赖它在解密流里的绝对偏移 {@code p}，
 * 与前后字节无关。所以可以只解密要播的那一段（比如 Range: bytes=50000000-50010000），
 * 不需要从头解、也不需要整文件载入内存 —— 这是"边解密边播放、全程不落盘"的技术基础。
 *
 * <pre>
 * 文件结构
 *   0x000  4   魔数 7C D5 32 EB
 *   0x010  4   数据偏移 0x00000400 (1024)
 *   0x01C  16  本文件私钥 own_key[0..15]   ← 每文件唯一，无需联网
 *   0x400  N   密文音频流（N = 文件长度 - 1024）
 *
 * 逐字节公式（p 为解密流内绝对偏移）
 *   T(x)  = x ^ ((x &amp; 0x0F) &lt;&lt; 4)
 *   med8  = T( own_key[p % 17] ^ C[p] )
 *   msk8  = T( MEND[p % 272] ^ PUBKEY[p / 16] )
 *   P[p]  = med8 ^ msk8
 * </pre>
 *
 * <p>这个类刻意不引安卓类：改协议时可以直接 {@code javac + java} 在桌面用官方测试向量
 * 跑通，不用装 APK。
 */
public final class KgmCore {

    // ------------------------------------------------------------ 常量

    /** 固定 1024 字节头。 */
    public static final int HEADER_LEN = 1024;
    /** 私钥长度（16 字节 + 补 0 的第 17 字节）。 */
    private static final int OWN_KEY_LEN = 17;
    /** 公钥表下标步长：{@code PUBKEY[p / 16]}。 */
    private static final int PUB_MAG = 16;

    private static final byte[] MAGIC = {
            0x7c, (byte) 0xd5, 0x32, (byte) 0xeb, (byte) 0x86, 0x02, 0x7f, 0x4b,
            (byte) 0xa8, (byte) 0xaf, (byte) 0xa6, (byte) 0x8e, 0x0f,
            (byte) 0xff, (byte) 0x99, 0x14, 0x00, 0x04, 0x00, 0x00, 0x03,
            0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00
    };

    /** 272 字节相位表 MEND（接入文档 附录 A）。 */
    private static final int[] MEND = {
            0xb8, 0xd5, 0x3d, 0xb2, 0xe9, 0xaf, 0x78, 0x8c, 0x83, 0x33, 0x71, 0x51, 0x76, 0xa0, 0xcd, 0x37,
            0x2f, 0x3e, 0x35, 0x8d, 0xa9, 0xbe, 0x98, 0xb7, 0xe7, 0x8c, 0x22, 0xce, 0x5a, 0x61, 0xdf, 0x68,
            0x69, 0x89, 0xfe, 0xa5, 0xb6, 0xde, 0xa9, 0x77, 0xfc, 0xc8, 0xbd, 0xbd, 0xe5, 0x6d, 0x3e, 0x5a,
            0x36, 0xef, 0x69, 0x4e, 0xbe, 0xe1, 0xe9, 0x66, 0x1c, 0xf3, 0xd9, 0x02, 0xb6, 0xf2, 0x12, 0x9b,
            0x44, 0xd0, 0x6f, 0xb9, 0x35, 0x89, 0xb6, 0x46, 0x6d, 0x73, 0x82, 0x06, 0x69, 0xc1, 0xed, 0xd7,
            0x85, 0xc2, 0x30, 0xdf, 0xa2, 0x62, 0xbe, 0x79, 0x2d, 0x62, 0x62, 0x3d, 0x0d, 0x7e, 0xbe, 0x48,
            0x89, 0x23, 0x02, 0xa0, 0xe4, 0xd5, 0x75, 0x51, 0x32, 0x02, 0x53, 0xfd, 0x16, 0x3a, 0x21, 0x3b,
            0x16, 0x0f, 0xc3, 0xb2, 0xbb, 0xb3, 0xe2, 0xba, 0x3a, 0x3d, 0x13, 0xec, 0xf6, 0x01, 0x45, 0x84,
            0xa5, 0x70, 0x0f, 0x93, 0x49, 0x0c, 0x64, 0xcd, 0x31, 0xd5, 0xcc, 0x4c, 0x07, 0x01, 0x9e, 0x00,
            0x1a, 0x23, 0x90, 0xbf, 0x88, 0x1e, 0x3b, 0xab, 0xa6, 0x3e, 0xc4, 0x73, 0x47, 0x10, 0x7e, 0x3b,
            0x5e, 0xbc, 0xe3, 0x00, 0x84, 0xff, 0x09, 0xd4, 0xe0, 0x89, 0x0f, 0x5b, 0x58, 0x70, 0x4f, 0xfb,
            0x65, 0xd8, 0x5c, 0x53, 0x1b, 0xd3, 0xc8, 0xc6, 0xbf, 0xef, 0x98, 0xb0, 0x50, 0x4f, 0x0f, 0xea,
            0xe5, 0x83, 0x58, 0x8c, 0x28, 0x2c, 0x84, 0x67, 0xcd, 0xd0, 0x9e, 0x47, 0xdb, 0x27, 0x50, 0xca,
            0xf4, 0x63, 0x63, 0xe8, 0x97, 0x7f, 0x1b, 0x4b, 0x0c, 0xc2, 0xc1, 0x21, 0x4c, 0xcc, 0x58, 0xf5,
            0x94, 0x52, 0xa3, 0xf3, 0xd3, 0xe0, 0x68, 0xf4, 0x00, 0x23, 0xf3, 0x5e, 0x0a, 0x7b, 0x93, 0xdd,
            0xab, 0x12, 0xb2, 0x13, 0xe8, 0x84, 0xd7, 0xa7, 0x9f, 0x0f, 0x32, 0x4c, 0x55, 0x1d, 0x04, 0x36,
            0x52, 0xdc, 0x03, 0xf3, 0xf9, 0x4e, 0x42, 0xe9, 0x3d, 0x61, 0xef, 0x7c, 0xb6, 0xb3, 0x93, 0x50
    };

    /** T(x) = x ^ ((x &amp; 0x0F) &lt;&lt; 4)，自逆置换，查表。 */
    private static final int[] T = new int[256];

    static {
        for (int i = 0; i < 256; i++) {
            T[i] = (i ^ ((i & 0x0f) << 4)) & 0xff;
        }
    }

    // ------------------------------------------------------------ 结果

    /** 一次探测的结果：真实编码、真实参数。 */
    public static final class Info {
        public boolean ok;
        public String message = "";
        /** flac / mp3 / ogg / m4a / wav / ape / unknown */
        public String codec = "unknown";
        public String mime = "application/octet-stream";
        /** 解密后音频字节数。 */
        public long audioSize;
        public long encryptedSize;
        /** FLAC STREAMINFO 才有；其它编码为 0。 */
        public int sampleRate;
        public int channels;
        public int bitsPerSample;
        public long totalSamples;
        /** 时长（毫秒），拿不到为 0。 */
        public long durationMs;
        /** 等效码率（kbps），拿不到为 0。 */
        public int bitrateKbps;
        /** 是否位级无损（FLAC/APE/WAV = 真，MP3/OGG 有损）。 */
        public boolean lossless;
    }

    private KgmCore() {
    }

    // ------------------------------------------------------------ 对外

    /** 这个文件是不是 KGM 家族（按魔数判，不看扩展名 —— 扩展名只是提示）。 */
    public static boolean looksKgm(File f) {
        if (f == null || !f.isFile() || f.length() < HEADER_LEN) {
            return false;
        }
        try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
            byte[] head = new byte[4];
            r.readFully(head);
            for (int i = 0; i < 4; i++) {
                if (head[i] != MAGIC[i]) {
                    return false;
                }
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 按扩展名判是否 KGM 家族（给路由用，便宜）。 */
    public static boolean looksKgmName(String name) {
        String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
        return n.endsWith(".kgm") || n.endsWith(".kgma") || n.endsWith(".vpr")
                || n.contains(".kgm.") || n.contains(".vpr.");
    }

    /**
     * 探测一个已打开的通道：解密头部 → 嗅探真实编码 → 解析参数。
     *
     * <p>只解密前 64KB，不落盘、不整读。
     *
     * <p>参数是 {@link FileChannel} 而不是 {@code File}：SAF 选来的文件只有 content Uri，
     * 拿不到路径。通道的 {@code read(ByteBuffer,long)} 是<b>绝对定位</b>且线程安全，
     * 天然适合"多个连接同时拖进度条"。
     */
    public static Info probe(FileChannel ch, byte[] pubKey) {
        Info out = new Info();
        if (ch == null) {
            out.message = "文件通道为空";
            return out;
        }
        try {
            long fileSize = ch.size();
            out.encryptedSize = fileSize;
            if (fileSize < HEADER_LEN) {
                out.message = "文件太短，不是 KGM";
                return out;
            }
            byte[] head = readAt(ch, 0, HEADER_LEN);
            if (!magicOk(head)) {
                out.message = "不是 KGM（魔数不匹配）";
                return out;
            }
            byte[] ownKey = ownKeyOf(head);
            long audioSize = fileSize - HEADER_LEN;
            int n = (int) Math.min(audioSize, 65536);
            byte[] cipher = readAt(ch, HEADER_LEN, n);
            byte[] plain = decode(cipher, 0, ownKey, pubKey);

            String[] fmt = sniff(plain);
            out.codec = fmt[0];
            out.mime = fmt[1];
            out.audioSize = audioSize;
            out.lossless = "flac".equals(out.codec) || "ape".equals(out.codec) || "wav".equals(out.codec);
            if ("flac".equals(out.codec)) {
                parseFlacStreamInfo(plain, out);
            }
            if (out.durationMs > 0 && audioSize > 0) {
                out.bitrateKbps = (int) Math.round(audioSize * 8.0 / out.durationMs);
            }
            out.ok = true;
            out.message = "ok";
            return out;
        } catch (Throwable t) {
            out.message = t.getClass().getSimpleName() + ": " + t.getMessage();
            return out;
        }
    }

    /** 从通道的指定绝对位置读满 {@code len} 字节。 */
    public static byte[] readAt(FileChannel ch, long pos, int len) throws IOException {
        byte[] buf = new byte[len];
        ByteBuffer bb = ByteBuffer.wrap(buf);
        long p = pos;
        while (bb.hasRemaining()) {
            int n = ch.read(bb, p);
            if (n <= 0) {
                break;
            }
            p += n;
        }
        if (bb.hasRemaining()) {
            // 短读：把尾部截掉，调用方按实际长度用
            return java.util.Arrays.copyOf(buf, bb.position());
        }
        return buf;
    }

    /**
     * 解密 {@code [pos, pos+length)} 区间的音频字节（pos 相对解密流起点）。
     *
     * <p>随机访问：直接读通道的 {@code HEADER_LEN + pos} 位置，只读这一段、只解这一段。
     * 通道的绝对定位读不改自身 position，所以多线程并发安全。
     */
    public static byte[] decodeRange(FileChannel ch, byte[] ownKey, byte[] pubKey,
            long pos, int length) throws IOException {
        if (ch == null || pos < 0 || length <= 0) {
            return new byte[0];
        }
        long audioSize = ch.size() - HEADER_LEN;
        if (pos >= audioSize) {
            return new byte[0];
        }
        int n = (int) Math.min(length, audioSize - pos);
        byte[] buf = readAt(ch, HEADER_LEN + pos, n);
        return decode(buf, pos, ownKey, pubKey);
    }

    /** 从 1024 字节头取 own_key（16 字节 + 第 17 字节补 0）。 */
    public static byte[] ownKeyOf(byte[] head) {
        byte[] own = new byte[OWN_KEY_LEN];
        System.arraycopy(head, 0x1c, own, 0, 16);
        own[16] = 0;
        return own;
    }

    /** 魔数校验（只比前 28 字节，够用且不受后面保留区影响）。 */
    public static boolean magicOk(byte[] head) {
        if (head == null || head.length < MAGIC.length) {
            return false;
        }
        for (int i = 0; i < MAGIC.length; i++) {
            if (head[i] != MAGIC[i]) {
                return false;
            }
        }
        return true;
    }

    /** 公钥表至少需要多少字节才能解完这个长度的音频。 */
    public static int neededPubKey(long audioSize) {
        return (int) (audioSize / PUB_MAG + 2);
    }

    // ------------------------------------------------------------ 解密核心

    /**
     * 就地解密 {@code buf} 全部内容，{@code base} 是这段在解密流里的起始绝对偏移。
     *
     * <p>热循环里只有三次数组下标和两次异或，没有分支、没有分配 —— 单线程几十 MB/s 起步。
     */
    public static byte[] decode(byte[] buf, long base, byte[] ownKey, byte[] pubKey) {
        int n = buf.length;
        int keyLen = pubKey == null ? 0 : pubKey.length;
        // 用 long 递推：2 GB 以上的文件 int 会溢出，p % 17 一旦为负，解密结果整段崩。
        long p = base;
        for (int i = 0; i < n; i++, p++) {
            int idx = (int) (p / PUB_MAG);
            int pkb = idx < keyLen ? (pubKey[idx] & 0xff) : 0;
            int med = T[(ownKey[(int) (p % OWN_KEY_LEN)] & 0xff) ^ (buf[i] & 0xff)];
            int msk = T[MEND[(int) (p % 272)] ^ pkb];
            buf[i] = (byte) (med ^ msk);
        }
        return buf;
    }

    // ------------------------------------------------------------ 格式嗅探

    /** 返回 {codec, mime}。 */
    public static String[] sniff(byte[] h) {
        if (h == null) {
            return new String[]{"unknown", "application/octet-stream"};
        }
        if (h.length >= 4 && eq(h, 0, "fLaC")) {
            return new String[]{"flac", "audio/flac"};
        }
        if (h.length >= 3 && eq(h, 0, "ID3")) {
            return new String[]{"mp3", "audio/mpeg"};
        }
        if (h.length >= 4 && eq(h, 0, "OggS")) {
            return new String[]{"ogg", "audio/ogg"};
        }
        if (h.length >= 8 && eq(h, 4, "ftyp")) {
            return new String[]{"m4a", "audio/mp4"};
        }
        if (h.length >= 12 && eq(h, 0, "RIFF") && eq(h, 8, "WAVE")) {
            return new String[]{"wav", "audio/wav"};
        }
        if (h.length >= 4 && eq(h, 0, "MAC ")) {
            return new String[]{"ape", "audio/x-ape"};
        }
        if (h.length >= 2 && (h[0] & 0xff) == 0xff && ((h[1] & 0xe0) == 0xe0)) {
            return new String[]{"mp3", "audio/mpeg"};
        }
        return new String[]{"unknown", "application/octet-stream"};
    }

    private static boolean eq(byte[] h, int off, String s) {
        if (h.length < off + s.length()) {
            return false;
        }
        for (int i = 0; i < s.length(); i++) {
            if (h[off + i] != (byte) s.charAt(i)) {
                return false;
            }
        }
        return true;
    }

    /** 给未加密的普通 FLAC 用：直接从明文头解析 STREAMINFO。 */
    public static void probePlainInfo(byte[] plainHead, Info out) {
        parseFlacStreamInfo(plainHead, out);
    }

    /**
     * 解析 FLAC STREAMINFO（34 字节固定块），填采样率 / 声道 / 位深 / 总样本数。
     *
     * <p>位布局：{@code b[10..18]} 共 64 bit ——
     * 20 bit 采样率、3 bit 声道数-1、5 bit 位深-1、36 bit 总样本数。
     */
    private static void parseFlacStreamInfo(byte[] data, Info out) {
        if (data.length < 4 + 4 + 34 || !eq(data, 0, "fLaC")) {
            return;
        }
        int off = 4;
        while (off + 4 <= data.length) {
            int hdr = data[off] & 0xff;
            boolean last = (hdr & 0x80) != 0;
            int btype = hdr & 0x7f;
            int blen = ((data[off + 1] & 0xff) << 16) | ((data[off + 2] & 0xff) << 8) | (data[off + 3] & 0xff);
            if (btype == 0 && off + 4 + 34 <= data.length) {
                int b = off + 4;
                long packed = 0;
                for (int i = 10; i < 18; i++) {
                    packed = (packed << 8) | (data[b + i] & 0xffL);
                }
                out.sampleRate = (int) ((packed >>> 44) & 0xfffff);
                out.channels = (int) (((packed >>> 41) & 0x7) + 1);
                out.bitsPerSample = (int) (((packed >>> 36) & 0x1f) + 1);
                out.totalSamples = packed & 0xfffffffffL;
                if (out.sampleRate > 0 && out.totalSamples > 0) {
                    out.durationMs = out.totalSamples * 1000L / out.sampleRate;
                }
                return;
            }
            if (last) {
                break;
            }
            off += 4 + blen;
        }
    }

    // ------------------------------------------------------------ 公钥表

    /**
     * 从 {@code kugou_key.bin} 读取公钥表。
     *
     * <p>整表 73 MB，但下标上界只有 {@code audioSize/16}，105 MB 音频也只要 6.88 MB 前缀。
     * 这里按需只读前缀，不整读 —— 手机内存经不起 73 MB 常驻。
     */
    public static byte[] readPubKeyPrefix(File keyBin, long audioSize) throws IOException {
        int need = Math.max(1024, neededPubKey(audioSize));
        if (keyBin == null || !keyBin.isFile()) {
            throw new IOException("缺少公钥表 kugou_key.bin");
        }
        long avail = keyBin.length();
        int n = (int) Math.min(need, avail);
        byte[] out = new byte[n];
        try (RandomAccessFile r = new RandomAccessFile(keyBin, "r")) {
            r.readFully(out);
        }
        return out;
    }

    /** 探测结果的简短人话，给界面直接用。 */
    public static String describe(Info i) {
        if (i == null) {
            return "未知";
        }
        if (!i.ok) {
            return i.message;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(i.codec.toUpperCase(Locale.ROOT));
        if (i.sampleRate > 0) {
            sb.append(" · ").append(i.sampleRate / 1000.0 == Math.rint(i.sampleRate / 1000.0)
                    ? String.valueOf(i.sampleRate / 1000) : String.format(Locale.ROOT, "%.1f", i.sampleRate / 1000.0))
                    .append(" kHz");
        }
        if (i.bitsPerSample > 0) {
            sb.append(" · ").append(i.bitsPerSample).append(" bit");
        }
        if (i.channels > 0) {
            sb.append(" · ").append(i.channels == 1 ? "单声道" : (i.channels == 2 ? "立体声" : i.channels + " 声道"));
        }
        if (i.bitrateKbps > 0) {
            sb.append(" · ").append(i.bitrateKbps).append(" kbps");
        }
        sb.append(i.lossless ? " · 无损" : " · 有损");
        return sb.toString();
    }

    /** 时长格式化成 m:ss。 */
    public static String fmtDuration(long ms) {
        if (ms <= 0) {
            return "--:--";
        }
        long total = ms / 1000;
        return String.format(Locale.ROOT, "%d:%02d", total / 60, total % 60);
    }

    /** 给诊断用：把 Info 转成可读 map。 */
    public static Map<String, String> toMap(Info i) {
        Map<String, String> m = new LinkedHashMap<>();
        if (i == null) {
            return m;
        }
        m.put("ok", String.valueOf(i.ok));
        m.put("message", i.message);
        m.put("codec", i.codec);
        m.put("mime", i.mime);
        m.put("audioSize", String.valueOf(i.audioSize));
        m.put("encryptedSize", String.valueOf(i.encryptedSize));
        m.put("sampleRate", String.valueOf(i.sampleRate));
        m.put("channels", String.valueOf(i.channels));
        m.put("bitsPerSample", String.valueOf(i.bitsPerSample));
        m.put("durationMs", String.valueOf(i.durationMs));
        m.put("bitrateKbps", String.valueOf(i.bitrateKbps));
        m.put("lossless", String.valueOf(i.lossless));
        return m;
    }

    /** UTF-8 小工具（给需要拼响应头的调用方）。 */
    static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }
}
