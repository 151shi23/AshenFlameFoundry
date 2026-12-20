package com.mineways.music;

import android.media.MediaCodec;

import java.io.IOException;
import java.nio.ByteBuffer;

/**
 * FLAC 直喂流器（v.29）：<b>绕过 MediaExtractor</b>，把 KGM 明文流按字节直接喂给
 * {@code audio/flac} 解码器。
 *
 * <p><b>为什么必须有这一层。</b>本机的 {@code MediaExtractor} 会把 FLAC 轨标成
 * {@code mime=audio/raw}（同一份格式里却带着只有 STREAMINFO 才有的
 * {@code bits-per-sample=24} 与精确 {@code durationUs}）。于是
 * {@code createDecoderByType("audio/raw")} 拿到的是 {@code c2.android.raw.decoder}
 * —— 一个裸 PCM 转换器，它把 FLAC 压缩比特流原样当 PCM 吐出来，听感就是杂音。
 * 容器标签不可信，那就自己按 FLAC 帧结构喂流，解码器自己解析 {@code fLaC} 头与帧。
 *
 * <p><b>随机访问仍然成立</b>：KGM 的 XOR 流密码只依赖绝对偏移，所以
 * {@link Src#read} 可以读任意位置。seek = 按平均码率估目标字节 → 往回找最近的
 * 合法帧头 → 拼上 {@code fLaC}+metadata 头（让解码器完成初始化）→ 从该帧继续，
 * 只需丢弃「目标样本 - 该帧起始样本」这一小段（一帧以内，≤48ms），不需要从头解。
 *
 * <p>本类只做读流与帧头解析，不持有解码器；{@code MasterTapeEngine} 负责
 * dequeue/queue 与输出。所有方法只在 IO 线程调用（{@link #seek} 由暂停点切入）。
 */
final class FlacFeed {

    /** 明文随机读源（KGM 解密流或普通文件）。 */
    interface Src {
        /** 读 {@code len} 字节到 {@code dst[off..]}；返回实际字节数，≤0 表示到尾部。 */
        int read(long pos, byte[] dst, int off, int len) throws IOException;

        long size();
    }

    /** 一次喂给解码器的块大小；与 FLAC 最大帧尺寸同量级，避免切在帧中间太碎。 */
    private static final int CHUNK = 32 * 1024;
    /** seek 往回找帧头的最远距离（FLAC 单帧远小于此）。 */
    private static final long BACK_SCAN = 1L << 20;

    private final Src src;
    private final long size;
    private final byte[] meta;        // [0, audioStart)：fLaC 标记 + 全部 metadata 块
    private final byte[] streamInfo;  // STREAMINFO 体（34B），配置解码器当 csd-0
    private final long audioStart;
    private final int sampleRate;
    private final int channels;
    private final int bitsPerSample;
    private final long totalSamples;
    private final int maxBlock;

    private final byte[] chunk = new byte[CHUNK];
    private long pos;
    private int metaSent = -1;      // -1 = 本次不用补头；≥0 = 已发字节数
    private long skipSamples;       // seek 后需要丢弃的解码样本（跨块累积）
    private long queuedBytes;
    private int eosSent;

    private FlacFeed(Src src, byte[] meta, byte[] streamInfo, long audioStart,
            int rate, int ch, int bps, long total, int maxBlock) {
        this.src = src;
        this.size = src.size();
        this.meta = meta;
        this.streamInfo = streamInfo;
        this.audioStart = audioStart;
        this.sampleRate = rate;
        this.channels = ch;
        this.bitsPerSample = bps;
        this.totalSamples = total;
        this.maxBlock = maxBlock;
        this.pos = audioStart;
        this.metaSent = 0; // 从流开头开始：先补头
    }

    // ------------------------------------------------------------ 打开

    /** 解析明文流的 FLAC 头；不是 FLAC / 头不完整返回 null。 */
    static FlacFeed open(Src src) {
        if (src == null) {
            return null;
        }
        try {
            return parse(src);
        } catch (Throwable t) {
            MasterTapeLog.log("FlacFeed 解析失败：" + t);
            return null;
        }
    }

    private static FlacFeed parse(Src src) throws IOException {
        byte[] magic = new byte[4];
        if (readFully(src, 0, magic, 4) < 4
                || magic[0] != 'f' || magic[1] != 'L' || magic[2] != 'a' || magic[3] != 'C') {
            return null;
        }
        long p = 4;
        boolean last = false;
        byte[] si = null;
        int maxBlock = 0;
        long size = src.size();
        for (int guard = 0; guard < 128; guard++) {
            byte[] h = new byte[4];
            if (readFully(src, p, h, 4) < 4) {
                return null;
            }
            last = (h[0] & 0x80) != 0;
            int type = h[0] & 0x7F;
            int len = ((h[1] & 0xff) << 16) | ((h[2] & 0xff) << 8) | (h[3] & 0xff);
            if (len < 0 || p + 4 + len > size) {
                return null;
            }
            if (type == 0 && len >= 34) {
                si = new byte[34];
                if (readFully(src, p + 4, si, 34) < 34) {
                    return null;
                }
                maxBlock = ((si[2] & 0xff) << 8) | (si[3] & 0xff);
            }
            p += 4 + len;
            if (last) {
                break;
            }
        }
        if (si == null || !last) {
            return null;
        }
        long v = 0;
        for (int i = 10; i < 18; i++) {
            v = (v << 8) | (si[i] & 0xff);
        }
        int rate = (int) (v >>> 44);
        int ch = (int) ((v >>> 41) & 0x07) + 1;
        int bps = (int) ((v >>> 36) & 0x1F) + 1;
        long total = v & 0xFFFFFFFFFL;
        if (rate < 8000 || rate > 768000 || ch < 1 || ch > 8) {
            return null;
        }
        byte[] meta = new byte[(int) p];
        if (readFully(src, 0, meta, (int) p) < (int) p) {
            return null;
        }
        MasterTapeLog.log("FlacFeed：明文流是合法 FLAC，音频起点=" + p + " 帧同步字="
                + countSync(src, p, Math.min(65536, size - p))
                + " sampleRate=" + rate + "Hz ch=" + ch + " bps=" + bps
                + " totalSamples=" + total);
        return new FlacFeed(src, meta, si, p, rate, ch, bps, total, maxBlock);
    }

    int sampleRate() {
        return sampleRate;
    }

    int channels() {
        return channels;
    }

    int bitsPerSample() {
        return bitsPerSample;
    }

    /** 给 MediaFormat 的 csd-0（部分设备的 FLAC 解码器靠它拿采样率/声道）。 */
    ByteBuffer streamInfo() {
        return ByteBuffer.wrap(streamInfo.clone());
    }

    long totalSamples() {
        return totalSamples;
    }

    // ------------------------------------------------------------ 喂流

    /**
     * 往一个输入缓冲填数据并排队。返回 true 表示已排入 EOS。
     *
     * <p>seek 之后第一次调用会先把 {@code fLaC}+metadata 头单独发一遍：
     * libFLAC 必须在流起点看到标记与 STREAMINFO 才会进入帧解析，否则整段丢同步。
     */
    boolean feed(MediaCodec codec, int idx) throws IOException {
        ByteBuffer b = codec.getInputBuffer(idx);
        if (b == null) {
            return false;
        }
        b.clear();
        if (metaSent >= 0 && metaSent < meta.length) {
            int n = Math.min(meta.length - metaSent, b.capacity());
            b.put(meta, metaSent, n);
            codec.queueInputBuffer(idx, 0, n, queuedBytes, 0);
            metaSent += n;
            queuedBytes += n;
            return false;
        }
        if (pos >= size || eosSent > 0) {
            codec.queueInputBuffer(idx, 0, 0, queuedBytes, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
            eosSent++;
            return true;
        }
        int want = Math.min(CHUNK, (int) Math.min(b.capacity(), size - pos));
        int n = readFully(src, pos, chunk, want);
        if (n <= 0) {
            codec.queueInputBuffer(idx, 0, 0, queuedBytes, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
            eosSent++;
            return true;
        }
        b.put(chunk, 0, n);
        codec.queueInputBuffer(idx, 0, n, queuedBytes, 0);
        pos += n;
        queuedBytes += n;
        return false;
    }

    // ------------------------------------------------------------ 跳转

    /**
     * 跳到 {@code us}。返回需要丢弃的解码样本数（≤ 一帧，通常几十毫秒）。
     *
     * <p>不从头解：按平均码率估目标字节，往回最多 {@link #BACK_SCAN} 找最近的合法帧头，
     * 读出该帧自带的样本号，差值就是要丢的量。FLAC 帧头里有 UTF-8 编码的
     * 帧号（固定块长）或样本号（可变块长），所以落点是**样本级精确**的。
     */
    long seek(long us) throws IOException {
        long target = (long) ((double) Math.max(0, us) * sampleRate / 1_000_000.0);
        if (target < 0) {
            target = 0;
        }
        long duration = totalSamples > 0 ? totalSamples
                : (long) ((double) (size - audioStart) * sampleRate / 48000.0); // 退化兜底
        if (duration > 0 && target >= duration) {
            target = duration - 1;
        }
        long est = audioStart;
        if (duration > 0) {
            est = audioStart + (long) ((double) (size - audioStart)
                    * ((double) target / (double) duration));
        }
        long sync = -1;
        long startSample = -1;
        long probe = Math.min(size - 1, Math.max(audioStart, est));
        for (int attempt = 0; attempt < 4; attempt++) {
            long found = findSync(probe);
            if (found < 0) {
                probe -= BACK_SCAN;
                if (probe <= audioStart) {
                    break;
                }
                continue;
            }
            long[] fh = frameHeaderAt(found);
            if (fh == null || (fh[0] > target && found > audioStart)) {
                // 该帧落在目标之后：把探测点退回它前面一个字节，再找上一个帧头
                probe = Math.max(audioStart, found - 1);
                if (probe <= audioStart) {
                    break;
                }
                continue;
            }
            sync = found;
            startSample = fh[0];
            break;
        }
        if (sync <= 0 || sync >= size) {
            // 找不到帧头：退回从音频起点解，代价是要丢弃到目标为止的全部样本
            pos = audioStart;
            startSample = 0;
            MasterTapeLog.log("FlacFeed.seek：未找到帧头，退回从头解（目标样本 " + target + "）");
        } else {
            pos = sync;
            long drop = target - Math.max(0, startSample);
            skipSamples = drop;
            MasterTapeLog.log("FlacFeed.seek：target=" + target + " 帧起点=" + sync
                    + " 帧样本号=" + startSample + " → 丢弃 " + drop + " 样本（"
                    + String.format(java.util.Locale.ROOT, "%.1f", drop * 1000.0 / sampleRate)
                    + "ms）");
        }
        metaSent = 0;   // 从头喂的兜底路径也要求补头
        queuedBytes = 0;
        eosSent = 0;
        return Math.max(0, skipSamples);
    }

    /** 引擎取走本次要丢弃的解码样本数。 */
    long takeSkip() {
        long v = skipSamples;
        skipSamples = 0;
        return v;
    }

    // ------------------------------------------------------------ 帧头解析

    /**
     * 从 {@code est} 往回找最近的合法 FLAC 帧头（返回绝对偏移，找不到 -1）。
     *
     * <p>压缩流里 {@code FF F8/F9} 的巧合出现率约 1/32768，所以必须做**整段帧头校验**
     * （块长码/采样率码/声道分配/样本位深/reserved 位全合法），否则一个假同步会把
     * 解码器带到沟里（表现为那段静音）。
     */
    private long findSync(long est) throws IOException {
        long from = Math.max(audioStart, est - BACK_SCAN);
        long to = Math.min(size, est + 65536);
        int len = (int) Math.min(Integer.MAX_VALUE, to - from);
        if (len < 16) {
            return -1;
        }
        byte[] w = new byte[len];
        int n = readFully(src, from, w, len);
        if (n < 16) {
            return -1;
        }
        for (int i = n - 8; i >= 0; i--) {
            if ((w[i] & 0xff) != 0xFF || (w[i + 1] & 0xFE) != 0xF8) {
                continue;
            }
            long abs = from + i;
            if (abs > est) {
                continue;
            }
            if (frameHeaderAt(w, i, n) != null) {
                return abs;
            }
        }
        return -1;
    }

    /** 便于对内存窗口直接校验（seek 时用）。 */
    private long[] frameHeaderAt(long abs) throws IOException {
        byte[] w = new byte[24];
        int n = readFully(src, abs, w, w.length);
        long[] r = frameHeaderAt(w, 0, n);
        if (r == null) {
            return null;
        }
        if (r[0] >= 0) {
            return r;
        }
        return null;
    }

    /**
     * 解析帧头，返回 {@code {样本号, 帧块长}}；不合法返回 null。
     * 固定块长流（b1 bit0=0）的号是帧号，要乘块长才是样本号。
     */
    private long[] frameHeaderAt(byte[] b, int i, int n) {
        if (i + 6 > n) {
            return null;
        }
        int b1 = b[i + 1] & 0xff;
        int b2 = b[i + 2] & 0xff;
        int b3 = b[i + 3] & 0xff;
        if ((b1 & 0xFE) != 0xF8) {
            return null;
        }
        int bsCode = (b2 >> 4) & 0x0F;
        int srCode = b2 & 0x0F;
        int chCode = (b3 >> 4) & 0x0F;
        int ssCode = (b3 >> 1) & 0x07;
        if ((b3 & 1) != 0 || bsCode == 0 || srCode == 0x0F || chCode > 0x0A || ssCode == 0x03) {
            return null;
        }
        int p = i + 4;
        int first = b[p] & 0xff;
        long num;
        int extra;
        if (first < 0x80) {
            num = first;
            extra = 1;
        } else if ((first & 0xE0) == 0xC0) {
            num = ((first & 0x1F) << 6) | (b[p + 1] & 0x3F);
            extra = 2;
        } else if ((first & 0xF0) == 0xE0) {
            num = ((long) (first & 0x0F) << 12) | ((b[p + 1] & 0x3F) << 6) | (b[p + 2] & 0x3F);
            extra = 3;
        } else if ((first & 0xF8) == 0xF0) {
            num = ((long) (first & 0x07) << 18) | ((b[p + 1] & 0x3F) << 12)
                    | ((b[p + 2] & 0x3F) << 6) | (b[p + 3] & 0x3F);
            extra = 4;
        } else if ((first & 0xFC) == 0xF8) {
            num = ((long) (first & 0x03) << 24) | ((b[p + 1] & 0x3F) << 18)
                    | ((b[p + 2] & 0x3F) << 12) | ((b[p + 3] & 0x3F) << 6) | (b[p + 4] & 0x3F);
            extra = 5;
        } else if ((first & 0xFE) == 0xFC) {
            num = ((long) (first & 0x01) << 30) | ((b[p + 1] & 0x3F) << 24)
                    | ((b[p + 2] & 0x3F) << 18) | ((b[p + 3] & 0x3F) << 12)
                    | ((b[p + 4] & 0x3F) << 6) | (b[p + 5] & 0x3F);
            extra = 6;
        } else if (first == 0xFE) {
            num = ((long) (b[p + 1] & 0x3F) << 30) | ((b[p + 2] & 0x3F) << 24)
                    | ((b[p + 3] & 0x3F) << 18) | ((b[p + 4] & 0x3F) << 12)
                    | ((b[p + 5] & 0x3F) << 6) | (b[p + 6] & 0x3F);
            extra = 7;
        } else {
            return null;
        }
        int q = p + extra;
        if (q > n) {
            return null;
        }
        int blockSize = blockSizeOf(bsCode);
        if (bsCode == 6) {
            if (q >= n) {
                return null;
            }
            blockSize = (b[q] & 0xff) + 1;
            q += 1;
        } else if (bsCode == 7) {
            if (q + 1 >= n) {
                return null;
            }
            blockSize = ((b[q] & 0xff) << 8 | (b[q + 1] & 0xff)) + 1;
            q += 2;
        }
        if (blockSize <= 0) {
            blockSize = maxBlock > 0 ? maxBlock : 4096;
        }
        if (q > n) {
            return null;
        }
        boolean variable = (b1 & 0x01) != 0;
        long sampleIndex = variable ? num : num * (long) blockSize;
        if (sampleIndex < 0) {
            return null;
        }
        return new long[]{sampleIndex, blockSize};
    }

    private static int blockSizeOf(int code) {
        switch (code) {
            case 1: return 192;
            case 2: return 576;
            case 3: return 1152;
            case 4: return 2304;
            case 5: return 4608;
            default: return 0; // 6/7 看尾部附加字节；其余非法
        }
    }

    // ------------------------------------------------------------ 小工具

    private static int readFully(Src src, long pos, byte[] dst, int len) throws IOException {
        int got = 0;
        while (got < len) {
            int n = src.read(pos + got, dst, got, len - got);
            if (n <= 0) {
                break;
            }
            got += n;
        }
        return got;
    }

    /** 诊断：一段明文里出现多少个合法帧头（判断解密结果是否真是 FLAC 流）。 */
    private static int countSync(Src src, long from, long len) {
        int want = (int) Math.min(65536, len);
        if (want < 16) {
            return 0;
        }
        byte[] w = new byte[want];
        int n;
        try {
            n = readFully(src, from, w, want);
        } catch (Throwable t) {
            return 0;
        }
        int c = 0;
        for (int i = 0; i + 6 < n; i++) {
            if ((w[i] & 0xff) == 0xFF && (w[i + 1] & 0xFE) == 0xF8) {
                int b2 = w[i + 2] & 0xff;
                int b3 = w[i + 3] & 0xff;
                if (((b2 >> 4) & 0x0F) != 0 && (b2 & 0x0F) != 0x0F
                        && ((b3 >> 4) & 0x0F) <= 0x0A && ((b3 >> 1) & 0x07) != 0x03
                        && (b3 & 1) == 0) {
                    c++;
                    i += 5;
                }
            }
        }
        return c;
    }
}
