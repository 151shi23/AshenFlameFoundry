package com.mineways.music;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.MediaCodec;
import android.media.MediaDataSource;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * 「卤蛋臻享母带-V」自研播放管线：MediaExtractor → MediaCodec → 自研 DSP → AudioTrack。
 *
 * <p>母带档开启时整体取代 MediaPlayer：解码、重采样、DSP、输出率全在自己手里
 * （AudioFlinger 只做路由），这是与商用播放器同级架构的关键。
 *
 * <p>线程模型：一个专用 IO 线程跑 解码→DSP→写 AudioTrack 全循环；
 * Service 主线程经本类的同步方法下发 play/pause/seek/release。
 * 回调（onReady/onError/onCompletion）从 IO 线程发出，调用方自行 post 到主线程。
 *
 * <p>暂停不调 AudioTrack.pause()，只停喂流等欠载（underrun 出静音、写循环阻塞风险为零）；
 * 恢复时补 track.play() 即继续。
 */
final class MasterTapeEngine {

    interface Listener {
        /** AudioTrack 已建好、开始可写。sessionId 用于挂 Visualizer。 */
        void onReady(int sessionId, long durationMs);

        /** 初始化或运行失败。Service 负责 Toast + 自动回退 MediaPlayer。 */
        void onError(String reason);

        /** 播到 EOS。 */
        void onCompletion();
    }

    private static final int TIMEOUT_US = 10_000;
    /** 母带档声场系数（专业向定版 2026-12-11：中高频 1.15，低频 120Hz 以下单声道）。 */
    static final float MASTER_WIDTH = 1.15f;

    private final Context ctx;
    private final MediaDataSource dataSource; // KGM 解密流（普通文件为 null）
    private final String plainPath;           // 普通文件路径（KGM 为 null）
    private final long durHint;
    private final Listener cb;
    /** 明文流真实编码（flac/mp3/…），由服务探测得到；容器误判时靠它决定自喂流。 */
    private String codecHint;

    private MediaExtractor extractor;
    private MediaCodec codec;
    private AudioTrack track;
    private long dsp;
    private ByteBuffer outBuf; // DSP 输出（交错立体声 float 或 int16）
    private java.nio.FloatBuffer outFb; // outBuf 的 float 视图
    private java.nio.ShortBuffer outSb; // outBuf 的 short 视图（int16 峰值诊断用）
    private byte[] outCopy;    // int16 路径的 byte[] 写入块
    private float[] outFloatCopy; // float 路径的 float[] 写入块（float track 不收 byte[]）
    private Thread ioThread;
    private int trackIdx = -1;
    /** 非空 = 走 FLAC 直喂流（容器把 FLAC 误判成 audio/raw 时的正路）。 */
    private FlacFeed flac;
    /** seek 后待丢弃的解码样本数（跨块累积，pumpOutput 消费）。 */
    private final java.util.concurrent.atomic.AtomicLong skipFrames =
            new java.util.concurrent.atomic.AtomicLong();

    private volatile boolean released;
    private volatile boolean done;       // EOS 已发 onCompletion
    private volatile boolean paused;
    private volatile boolean ready;      // onReady 已发
    private boolean errorSent;
    private boolean writeLogged;         // 首块写入已记日志
    private boolean inputLogged;         // 首个入解码器样本已记日志
    private boolean zeroLogged;          // DSP 返回 0 帧已记日志
    /** 连续「输出全静音」块计数。冷启动的头几块本来就可能是 0（编码器延迟/文件留白），
     *  只有连续到 40 块（约 1.5 秒）才判定为真故障，避免误报。 */
    private int silentBlocks;
    private long blockCount;             // 已写入块数（进度汇总用）
    private boolean silenceReported;     // 静音告警只报一次
    private int outRateField = 48000;    // 实际输出采样率（算静音秒数用）
    private static final int SILENT_ALARM_BLOCKS = 40;
    /** 进度汇总间隔。v.29 从 64 降到 16：用户往往听几秒就停，64 块（约 5 秒）常常一条都留不下来。 */
    private static final int SUMMARY_EVERY_BLOCKS = 16;
    private int dspInCh = 2;
    private boolean dspInFloat;
    private boolean dspOutFloat;
    private int inRateField = 48000;     // 内容采样率（重建 DSP 用）
    /**
     * 输入编码是否已用真实数据核对定案（v28）。
     *
     * <p>不再盲信解码器自报的 pcm-encoding：实测这台设备的解码器把「输出 float」写在
     * OUTPUT_FORMAT_CHANGED 里，吐出来的却是 int16 —— DSP 按 float 读，满刻度 int16
     * 0x7F76 会被解释成 3.27e38 的浮点，EQ 之后直接 Inf，整条链被 NaN 永久毒死。
     * 判据见 {@link #probeInEncoding}。
     */
    private boolean inEncodingLocked;
    private boolean probeLogged;
    private String probeText = "";
    private static boolean selfTested;   // 自检只需每进程跑一次

    private final Object pauseLock = new Object();
    private final Object codecLock = new Object(); // pump 与 seek/flush 串行化

    /** 普通文件路径版。 */
    MasterTapeEngine(Context c, String plainPath, long durationMsHint, Listener cb) {
        this.ctx = c.getApplicationContext();
        this.plainPath = plainPath;
        this.dataSource = null;
        this.durHint = durationMsHint;
        this.cb = cb;
    }

    /** KGM 解密流版（dataSource 归引擎所有，release 时关闭）。 */
    MasterTapeEngine(Context c, MediaDataSource source, long durationMsHint, Listener cb) {
        this(c, source, durationMsHint, cb, null);
    }

    /**
     * KGM 解密流版 + 明文真实编码提示。
     *
     * <p>{@code hint} 来自 {@code KgmCore.probe}（flac/mp3/ogg/…）。容器把 FLAC 误判成
     * {@code audio/raw} 时，靠它切到 {@link FlacFeed} 自喂流，不再让
     * {@code c2.android.raw.decoder} 把压缩比特流当 PCM 播。
     */
    MasterTapeEngine(Context c, MediaDataSource source, long durationMsHint, Listener cb,
            String hint) {
        this.ctx = c.getApplicationContext();
        this.plainPath = null;
        this.dataSource = source;
        this.durHint = durationMsHint;
        this.cb = cb;
        this.codecHint = hint;
    }

    /** 启动后台初始化与 IO 循环。 */
    void start() {
        MasterTapeLog.log("引擎启动：来源=" + (dataSource != null ? "KGM解密流" : "普通文件")
                + " durHint=" + durHint);
        ioThread = new Thread(this::ioLoop, "mw-master-io");
        ioThread.start();
    }

    // ------------------------------------------------------------ 对 Service 的接口

    void play() {
        synchronized (pauseLock) {
            paused = false;
            pauseLock.notifyAll();
        }
        try {
            if (track != null && track.getPlayState() != AudioTrack.PLAYSTATE_PLAYING) {
                track.play();
            }
        } catch (Throwable ignored) {
        }
    }

    void pause() {
        synchronized (pauseLock) {
            paused = true;
        }
    }

    void seekTo(long us) {
        synchronized (codecLock) {
            if (flac != null) {
                // 直喂流：按帧头跳，只丢一帧以内的样本量（≤48ms），不从头解
                long skip = 0;
                try {
                    skip = flac.seek(us);
                } catch (Throwable t) {
                    MasterTapeLog.log("FlacFeed.seek 失败", t);
                }
                try {
                    codec.flush();
                } catch (Throwable ignored) {
                }
                if (skip > 0) {
                    skipFrames.addAndGet(skip);
                }
            } else {
                try {
                    if (extractor != null) {
                        extractor.seekTo(us, MediaExtractor.SEEK_TO_CLOSEST_SYNC);
                    }
                } catch (Throwable ignored) {
                }
                try {
                    codec.flush();
                } catch (Throwable ignored) {
                }
            }
            if (dsp != 0) {
                try {
                    MasterTapeNative.nativeReset(dsp);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** 当前播放位置（毫秒）。用 AudioTrack 回放头，比 extractor 取样点更贴近听感。 */
    long posMs() {
        try {
            if (track != null) {
                long head = track.getPlaybackHeadPosition() & 0xFFFFFFFFL;
                return head * 1000L / Math.max(1, track.getSampleRate());
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    long durationMs() {
        if (durHint > 0) {
            return durHint;
        }
        if (plainPath != null) {
            MediaMetadataRetriever r = new MediaMetadataRetriever();
            try {
                r.setDataSource(plainPath);
                String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                return d == null ? 0 : Long.parseLong(d);
            } catch (Throwable ignored) {
                return 0;
            } finally {
                try {
                    r.release();
                } catch (Throwable ignored) {
                }
            }
        }
        return 0;
    }

    int sessionId() {
        try {
            return track == null ? 0 : track.getAudioSessionId();
        } catch (Throwable t) {
            return 0;
        }
    }

    boolean isPlaying() {
        return !released && !done && !paused && ready;
    }

    /** 释放全部资源（幂等）。 */
    void release() {
        if (released) {
            return;
        }
        released = true;
        MasterTapeLog.log("引擎释放（done=" + done + " ready=" + ready + "）");
        synchronized (pauseLock) {
            paused = true;
            pauseLock.notifyAll();
        }
        Thread t = ioThread;
        if (t != null && Thread.currentThread() != t) {
            try {
                t.join(1500);
            } catch (InterruptedException ignored) {
            }
        }
        try {
            if (track != null) {
                track.pause();
                track.flush();
            }
        } catch (Throwable ignored) {
        }
        try {
            if (codec != null) {
                codec.stop();
                codec.release();
            }
        } catch (Throwable ignored) {
        }
        codec = null;
        try {
            if (track != null) {
                track.release();
            }
        } catch (Throwable ignored) {
        }
        track = null;
        if (dsp != 0) {
            try {
                MasterTapeNative.nativeRelease(dsp);
            } catch (Throwable ignored) {
            }
            dsp = 0;
        }
        try {
            if (extractor != null) {
                extractor.release();
            }
        } catch (Throwable ignored) {
        }
        extractor = null;
        try {
            if (dataSource != null) {
                dataSource.close();
            }
        } catch (Throwable ignored) {
        }
    }

    // ------------------------------------------------------------ IO 循环

    private void ioLoop() {
        try {
            initExtractor();
            MasterTapeLog.log("extractor/codec 就绪");
        } catch (Throwable t) {
            MasterTapeLog.log("initExtractor 失败", t);
            sendError("打不开音频：" + t.getMessage());
            return;
        }

        boolean eosQueued = false;
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();

        try {
            while (!released && !done && !errorSent) {
                // 1) 喂输入：一次把空闲输入槽全部填满。
                // 以前每轮只喂一个槽，解码器经常在下一次 dequeue 之前就空了，
                // 吞吐被 IO 循环的节奏卡住 → AudioTrack 反复欠载 → 听起来像断续/爆响。
                if (!eosQueued) {
                    synchronized (codecLock) {
                        for (int g = 0; g < 16 && !eosQueued && !released; g++) {
                            int idx = codec.dequeueInputBuffer(g == 0 ? TIMEOUT_US : 0);
                            if (idx < 0) {
                                break;
                            }
                            eosQueued = feedInput(idx);
                        }
                    }
                }

                // 2) 收输出
                int outIdx;
                synchronized (codecLock) {
                    outIdx = released ? MediaCodec.INFO_TRY_AGAIN_LATER
                            : codec.dequeueOutputBuffer(info, TIMEOUT_US);
                }
                if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!ready && !adoptFormat(codec.getOutputFormat())) {
                        return;
                    }
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    continue;
                } else if (outIdx >= 0) {
                    if (!ready) {
                        // 个别解码器先吐 PCM 再报格式：按源格式兜底建一次
                        MediaFormat f = extractor.getTrackFormat(trackIdx);
                        if (!adoptFormat(f)) {
                            return;
                        }
                    }
                    boolean eos = (info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                    pumpOutput(outIdx, info);
                    if (eos) {
                        done = true;
                        try {
                            double[] st = MasterTapeNative.nativeStats(dsp);
                            MasterTapeLog.log("EOS：累计 in/out=" + (long) st[0] + "/" + (long) st[1]
                                    + " dspOutPeak=" + String.format(
                                            java.util.Locale.ROOT, "%.4f", st[3]));
                        } catch (Throwable ignored) {
                        }
                        sendCompletion();
                    }
                }
            }
        } catch (Throwable t) {
            if (!released) {
                MasterTapeLog.log("播放管线异常", t);
                sendError("播放管线异常：" + t.getMessage());
            }
        }
    }

    /** 从数据源取一块塞进 codec 输入缓冲。返回是否已排入 EOS。 */
    private boolean feedInput(int idx) {
        if (flac != null) {
            try {
                return flac.feed(codec, idx);
            } catch (Throwable t) {
                MasterTapeLog.log("FlacFeed.feed 失败：" + t);
                try {
                    codec.queueInputBuffer(idx, 0, 0, 0,
                            MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                } catch (Throwable ignored) {
                }
                return true;
            }
        }
        ByteBuffer b = codec.getInputBuffer(idx);
        if (b != null) {
            b.clear(); // position/limit 复位，否则第二次 readSampleData 可能从残留 position 续写
        }
        long pts = extractor.getSampleTime();
        // EOS 的可靠判定：readSampleData 返回 -1（extractor 没有独立的 EOS 常量可查）
        int n = b == null ? -1 : extractor.readSampleData(b, 0);
        if (n < 0) {
            codec.queueInputBuffer(idx, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
            return true;
        }
        if (!inputLogged) {
            inputLogged = true;
            // 解封装通关证据：这一行的前 8 字节是「extractor 实际交给解码器的数据」。
            // FLAC 应该是 66 4C 61 43（fLaC）；15 00 00 00 或 00 开头说明它只给了控制帧/空样本。
            StringBuilder hex = new StringBuilder();
            try {
                for (int i = 0; i < 24 && i < n; i++) {
                    hex.append(String.format(java.util.Locale.ROOT, "%02X", b.get(i)));
                }
            } catch (Throwable ignored) {
            }
            MasterTapeLog.log("首样入解码器：size=" + n + " pts=" + pts + " hex=" + hex);
        }
        codec.queueInputBuffer(idx, 0, n, pts, 0);
        return false;
    }

    /**
     * 解码输出格式确定：建 DSP 与 AudioTrack。失败发 onError 并返回 false。
     */
    private boolean adoptFormat(MediaFormat f) {
        int inRate = f.containsKey(MediaFormat.KEY_SAMPLE_RATE)
                ? f.getInteger(MediaFormat.KEY_SAMPLE_RATE) : 0;
        int inCh = f.containsKey(MediaFormat.KEY_CHANNEL_COUNT)
                ? f.getInteger(MediaFormat.KEY_CHANNEL_COUNT) : 2;
        int enc = f.containsKey(MediaFormat.KEY_PCM_ENCODING)
                ? f.getInteger(MediaFormat.KEY_PCM_ENCODING) : -1;
        MasterTapeLog.log("解码输出格式：" + f);
        if (enc == AudioFormat.ENCODING_PCM_FLOAT) {
            dspInFloat = true;
        } else {
            // 16bit 是设计好的 dither 回退路径；未上报编码（源格式兜底）也按 16bit 处理
            dspInFloat = false;
        }
        if (inRate < 8000 || inCh < 1) {
            sendError("解码输出参数异常（" + inRate + "Hz/" + inCh + "ch）");
            return false;
        }
        dspInCh = Math.min(inCh, 8);
        return setupOutput(inRate, inCh);
    }

    private boolean setupOutput(int inRate, int inCh) {
        AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        int outRate = 48000;
        int framesPerBuf = 512;
        if (am != null) {
            try {
                String r = am.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE);
                String f = am.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER);
                if (r != null) {
                    outRate = Math.max(8000, Integer.parseInt(r));
                }
                if (f != null) {
                    framesPerBuf = Math.max(64, Integer.parseInt(f));
                }
            } catch (Throwable ignored) {
            }
        }
        int session = am != null ? am.generateAudioSessionId() : 0;
        MasterTapeLog.log("输出参数：in=" + inRate + "Hz/" + dspInCh + "ch/"
                + (dspInFloat ? "float" : "int16") + " out=" + outRate + "Hz session=" + session);
        if (session == 0) {
            sendError("拿不到音频会话 id");
            return false;
        }

        int frames = Math.max(framesPerBuf * 4, 4096);
        outRateField = outRate;
        inRateField = inRate;
        runSelfTest(inRate, outRate);

        // 输出容器 int16+TPDF 抖动为主（2026-12-11 定版）：内部处理链仍是 32-bit float，
        // 抖动后 16bit ≈ 96dB 动态、听感透明；float 输出在部分设备/模拟器音频 HAL 上
        // 会出现「写入成功但无声」，不再做主路径。int16 建不成才回退 float。
        for (int attempt = 0; attempt < 2; attempt++) {
            dspOutFloat = attempt == 1;
            try {
                if (!reinitDsp()) {
                    sendError("DSP 内核初始化失败");
                    return false;
                }
                int bytesPerFrame = dspOutFloat ? 8 : 4; // 2ch × (4|2) 字节
                AudioFormat af = new AudioFormat.Builder()
                        .setSampleRate(outRate)
                        .setEncoding(dspOutFloat ? AudioFormat.ENCODING_PCM_FLOAT
                                : AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build();
                AudioAttributes attr = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build();
                track = new AudioTrack.Builder()
                        .setAudioAttributes(attr)
                        .setAudioFormat(af)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .setBufferSizeInBytes(frames * bytesPerFrame)
                        .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_NONE)
                        .setSessionId(session)
                        .build();
                if (track.getState() != AudioTrack.STATE_INITIALIZED) {
                    throw new IllegalStateException("AudioTrack 初始化失败");
                }
                outBuf = ByteBuffer.allocateDirect(frames * bytesPerFrame)
                        .order(ByteOrder.nativeOrder());
                if (dspOutFloat) {
                    outFb = outBuf.asFloatBuffer();
                    outFloatCopy = new float[frames * 2];
                } else {
                    outSb = outBuf.asShortBuffer();
                    outCopy = new byte[frames * bytesPerFrame];
                }
                track.play();
                MasterTapeLog.log("AudioTrack 就绪（" + (dspOutFloat ? "float" : "int16")
                        + ", buffer=" + frames * bytesPerFrame + "B）");
                ready = true;
                sendReady(session);
                return true;
            } catch (Throwable t) {
                MasterTapeLog.log("AudioTrack 构建 attempt=" + attempt + " 失败", t);
                if (attempt == 1) {
                    sendError("输出设备初始化失败：" + t.getMessage());
                    return false;
                }
                // float 路径失败，转 int16 + dither 再试一次
            }
        }
        return false;
    }

    /**
     * 按当前 dspInFloat / dspOutFloat 重建 DSP 内核（释放旧的）。
     *
     * <p>只重建内核、不碰 AudioTrack：输出格式没变，改的只是「怎么读输入」。
     * 编码核对定案时走这条路，出声不中断（EQ/限幅状态复位，最多一记极轻的起始瞬态）。
     */
    private boolean reinitDsp() {
        if (dsp != 0) {
            try {
                MasterTapeNative.nativeRelease(dsp);
            } catch (Throwable ignored) {
            }
            dsp = 0;
        }
        try {
            dsp = MasterTapeNative.nativeInit(inRateField, dspInCh, !dspInFloat,
                    outRateField, !dspOutFloat, !dspOutFloat /* dither 仅 int16 路径 */,
                    MASTER_WIDTH);
        } catch (Throwable t) {
            MasterTapeLog.log("DSP 内核重建失败（in=" + inRateField + "Hz/"
                    + dspInCh + "ch/" + (dspInFloat ? "float" : "int16") + "）", t);
            dsp = 0;
        }
        return dsp != 0;
    }

    /**
     * 内核上线自检（每个进程一次）。
     *
     * <p>用 1 kHz / −6 dB 正弦跑一遍**同一份**重采样→EQ→M/S→限幅→int16 链，
     * 报输入/输出峰值。这是把「内核会不会把静音放大成噪声」从推断变成测量：
     * 输出 ≈ 输入 ⇒ 内核线性，问题在上游（解码/喂流）；明显偏大 ⇒ 内核自身有问题。
     */
    private void runSelfTest(int inRate, int outRate) {
        if (selfTested) {
            return;
        }
        selfTested = true;
        try {
            double[] r = MasterTapeNative.nativeSelfTest(inRate, outRate);
            if (r == null || r.length < 3) {
                MasterTapeLog.log("DSP 自检：拿不到结果（null）");
                return;
            }
            double ip = r[1];
            double op = r[2];
            boolean ok = ip > 0.4 && op > 0.3 && op < 0.9;
            MasterTapeLog.log(String.format(java.util.Locale.ROOT,
                    "DSP 自检（1kHz/-6dB 正弦 %d→%d）：帧=%d in=%.4f out=%.4f → %s",
                    inRate, outRate, (long) r[0], ip, op,
                    ok ? "线性正常（问题不在内核）" : "异常放大/衰减，内核有问题"));
        } catch (Throwable t) {
            MasterTapeLog.log("DSP 自检失败", t);
        }
    }

    // ------------------------------------------------------------ 输入编码对账（v28）

    /** 按小端取一个样本（MediaCodec 输出恒为设备本机字节序，ARM 即小端）。 */
    private static float sampleAt(ByteBuffer b, int base, int idx, boolean asFloat) {
        if (asFloat) {
            int o = base + idx * 4;
            int bits = (b.get(o) & 0xff)
                    | ((b.get(o + 1) & 0xff) << 8)
                    | ((b.get(o + 2) & 0xff) << 16)
                    | ((b.get(o + 3) & 0xff) << 24);
            return Float.intBitsToFloat(bits);
        }
        int o = base + idx * 2;
        return (short) ((b.get(o) & 0xff) | ((b.get(o + 1) & 0xff) << 8)) / 32768f;
    }

    /** 相邻样本相关系数（只取第 0 声道）：真音频强相关，错读字节必然接近 0。 */
    private static double corr1(ByteBuffer b, int base, int frames, int ch, boolean asFloat) {
        int unit = asFloat ? 4 : 2;
        int room = (b.capacity() - base) / (unit * ch);
        int n = Math.min(frames, room);
        if (n < 32) {
            return 0;
        }
        double s1 = 0, s2 = 0, s11 = 0, s22 = 0, s12 = 0;
        float prev = sampleAt(b, base, 0, asFloat);
        for (int i = 1; i < n; i++) {
            float cur = sampleAt(b, base, i * ch, asFloat);
            s1 += prev;
            s2 += cur;
            s11 += (double) prev * prev;
            s22 += (double) cur * cur;
            s12 += (double) prev * cur;
            prev = cur;
        }
        int m = n - 1;
        double num = m * s12 - s1 * s2;
        double den = Math.sqrt(Math.max(1e-30, (m * s11 - s1 * s1) * (m * s22 - s2 * s2)));
        double r = num / den;
        return (r > -1 && r < 1) ? r : 0;
    }

    /**
     * 用真实样本判输入编码：1=float，0=int16，-1=这一段还判不出来（真静音）。
     *
     * <p>三条判据，任一成立即可定案：
     * <ol>
     * <li>按 float 读出现 NaN/Inf/|x|&gt;4 → 一定是 int16（满刻度 int16 的位型当 float 读
     *     就是 1e38 级天文数字，这正是本次故障）。</li>
     * <li>按 float 读全是 1e-30 级次正规数、按 int16 读却有正常幅度 → int16。</li>
     * <li>两种读法都有幅度 → 比相邻样本相关性，强者为真。</li>
     * </ol>
     * 真静音段两种读法都是 0，此时不锁定，等下一块再看。
     */
    private int probeInEncoding(ByteBuffer pcm, int base, int size, int ch) {
        if (pcm == null || ch < 1 || size < 64) {
            return -1;
        }
        int unitF = 4 * ch;
        int unitS = 2 * ch;
        int nF = Math.min((size / unitF), Math.min(1024, (pcm.capacity() - base) / unitF));
        int nS = Math.min((size / unitS), Math.min(1024, (pcm.capacity() - base) / unitS));
        if (nF < 16) {
            return -1;
        }
        float fpk = 0;
        int fbad = 0;
        for (int i = 0; i < nF; i++) {
            float v = sampleAt(pcm, base, i * ch, true);
            if (!(v > -4f && v < 4f)) {
                fbad++;
            } else if (Math.abs(v) > fpk) {
                fpk = Math.abs(v);
            }
        }
        float spk = 0;
        for (int i = 0; i < nS; i++) {
            float v = sampleAt(pcm, base, i * ch, false);
            if (Math.abs(v) > spk) {
                spk = Math.abs(v);
            }
        }
        probeText = String.format(java.util.Locale.ROOT,
                "floatPeak=%.3e floatBad=%d int16Peak=%.4f", fpk, fbad, spk);
        if (fbad > 0 || fpk > 1.5f) {
            return 0;
        }
        boolean fQuiet = fpk < 1e-9f;
        boolean sQuiet = spk < 0.001f;
        if (fQuiet && sQuiet) {
            return -1;
        }
        if (fQuiet) {
            return 0;
        }
        if (sQuiet) {
            return 1;
        }
        double cf = corr1(pcm, base, nF, ch, true);
        double cs = corr1(pcm, base, nS, ch, false);
        probeText += String.format(java.util.Locale.ROOT, " corrF=%.3f corrS=%.3f", cf, cs);
        return Math.abs(cf) >= Math.abs(cs) ? 1 : 0;
    }

    /** 把一个解码输出块喂进 DSP 并写入 AudioTrack。 */
    private void pumpOutput(int bufIdx, MediaCodec.BufferInfo info) {
        ByteBuffer pcm = null;
        try {
            pcm = codec.getOutputBuffer(bufIdx);
        } catch (Throwable ignored) {
        }
        if (pcm == null) {
            codec.releaseOutputBuffer(bufIdx, false);
            return;
        }
        int pcmSize = info.size;
        int baseOff = info.offset;
        int frameBytes = dspInCh * (dspInFloat ? 4 : 2);
        // seek 落点对齐：丢弃目标位置之前多解出来的样本（直喂流按帧头跳，通常 <48ms）
        long sk = skipFrames.get();
        if (sk > 0 && frameBytes > 0) {
            int carry = (int) Math.min(sk, pcmSize / frameBytes);
            if (carry > 0) {
                baseOff += carry * frameBytes;
                pcmSize -= carry * frameBytes;
                skipFrames.addAndGet(-carry);
            }
            if (pcmSize <= 0) {
                codec.releaseOutputBuffer(bufIdx, false);
                return;
            }
        }
        // 编码对账（v28）：先用真实字节定案，再按定案算帧数。
        // 帧宽一旦判错，一半数据会被当成「不足一帧」丢掉，DSP 还会读到天文数字。
        if (!inEncodingLocked && pcmSize > 0) {
            int v = probeInEncoding(pcm, baseOff, pcmSize, dspInCh);
            if (v >= 0) {
                boolean wantFloat = v == 1;
                String declared = dspInFloat ? "float" : "int16";
                inEncodingLocked = true;
                boolean rebuilt = false;
                if (wantFloat != dspInFloat) {
                    dspInFloat = wantFloat;
                    rebuilt = true;
                    reinitDsp();
                }
                frameBytes = dspInCh * (dspInFloat ? 4 : 2);
                MasterTapeLog.log("输入编码对账：实测=" + (wantFloat ? "float" : "int16")
                        + "，解码器自报=" + declared
                        + (rebuilt ? " → 不符，已按实测重建内核" : " → 相符")
                        + " · " + probeText);
            } else if (!probeLogged) {
                probeLogged = true;
                MasterTapeLog.log("输入编码待定（本块近静音，两种读法都判不出，等有幅度再定）："
                        + probeText);
            }
        }
        int inFrames = pcmSize / frameBytes;
        if (inFrames <= 0) {
            codec.releaseOutputBuffer(bufIdx, false);
            return;
        }
        int bytesPerFrame = dspOutFloat ? 8 : 4;
        int outCapFrames = outBuf.capacity() / bytesPerFrame;
        int startFrame = 0;

        while (startFrame < inFrames && !released && !done) {
            // 暂停 = 停喂（欠载静音），恢复后继续
            synchronized (pauseLock) {
                while (paused && !released && !done) {
                    try {
                        pauseLock.wait(250);
                    } catch (InterruptedException e) {
                        break;
                    }
                }
            }
            if (released || done) {
                break;
            }
            // JNI 取的是缓冲基址（position 被忽略），偏移必须显式传字节
            int byteOffset = baseOff + startFrame * frameBytes;
            int n = MasterTapeNative.nativeProcess(dsp, pcm, byteOffset,
                    inFrames - startFrame, outBuf, outCapFrames);
            // 消费记账（v28）：内核实际吃掉的输入帧数才是下一次的偏移。
            // 以前拿返回值（输出帧数）推进，重采样 2:1 时只走了一半，同一段输入被
            // 重复喂两遍 —— 听感是拖慢/结巴，而且越到后面累积越乱。
            int used = 0;
            try {
                used = MasterTapeNative.nativeLastInputFrames(dsp);
            } catch (Throwable ignored) {
            }
            if (used <= 0) {
                // 旧内核没有这个入口时的兜底：至少前进，不能死循环
                used = Math.min(inFrames - startFrame, Math.max(1, n));
            }
            if (used > inFrames - startFrame) {
                used = inFrames - startFrame;
            }
            if (used <= 0) {
                // 理论不可达（mt_process 只要有输入就一定消费）；万一内核不认账就手动前进一帧，
                // 宁可丢一帧也绝不能在这里原地打转把 IO 线程卡死。
                used = 1;
            }
            if (n <= 0) {
                if (!zeroLogged) {
                    zeroLogged = true;
                    MasterTapeLog.log("DSP 返回 " + n + " 帧（本块消费 " + used
                            + " 帧，输出容量 " + outCapFrames + "，以后不重复记）");
                }
                startFrame += used;
                break;
            }
            int bytes = n * bytesPerFrame;
            int written;
            if (dspOutFloat) {
                // float 编码的 AudioTrack 不收 write(byte[])（该重载只支持 8/16bit，
                // float 会返回 ERROR_INVALID_OPERATION=-3）—— 必须走 float[] 重载
                outBuf.position(0);
                outBuf.limit(bytes);
                outFb.position(0);
                outFb.limit(n * 2);
                outFb.get(outFloatCopy, 0, n * 2);
                int want = n * 2;
                written = track.write(outFloatCopy, 0, want, AudioTrack.WRITE_BLOCKING);
                // 部分写入必须补写：WRITE_BLOCKING 也可能短写，短写丢弃会让音频被切成
                // 碎片（听感是断续/爆响，很容易被当成"噪声"），而且位置再也对不上。
                int done = written;
                for (int g = 0; g < 8 && done >= 0 && done < want; g++) {
                    int more = track.write(outFloatCopy, done, want - done,
                            AudioTrack.WRITE_BLOCKING);
                    if (more <= 0) {
                        break;
                    }
                    done += more;
                }
                if (done > 0) {
                    written = done;
                }
            } else {
                outBuf.position(0);
                outBuf.limit(bytes);
                outBuf.get(outCopy, 0, bytes);
                written = track.write(outCopy, 0, bytes, AudioTrack.WRITE_BLOCKING);
                int done = written;
                for (int g = 0; g < 8 && done >= 0 && done < bytes; g++) {
                    int more = track.write(outCopy, done, bytes - done,
                            AudioTrack.WRITE_BLOCKING);
                    if (more <= 0) {
                        break;
                    }
                    done += more;
                }
                if (done > 0) {
                    written = done;
                }
            }
            if (written < 0) {
                codec.releaseOutputBuffer(bufIdx, false);
                sendError("AudioTrack 写入失败（" + written + "）");
                return;
            }
            // 每块都算输出峰值：1792 帧 × 2 声道也就几千次比较，代价可忽略。
            // 静音看门狗靠它区分「冷启动头几块为 0」与「整条链路真的没声」。
            float peak = 0;
            if (dspOutFloat) {
                if (outFloatCopy != null) {
                    for (int i = 0; i < n * 2 && i < outFloatCopy.length; i++) {
                        float av = Math.abs(outFloatCopy[i]);
                        if (av > peak) {
                            peak = av;
                        }
                    }
                }
            } else if (outSb != null) {
                int cap = outSb.capacity();
                for (int i = 0; i < n * 2 && i < cap; i++) {
                    int sv = outSb.get(i);
                    float av = (sv < 0 ? -sv : sv) / 32768f;
                    if (av > peak) {
                        peak = av;
                    }
                }
            }
            blockCount++;
            if (peak <= 0.00003f) {
                silentBlocks++;
            } else {
                silentBlocks = 0;
            }
            if (!silenceReported && silentBlocks >= SILENT_ALARM_BLOCKS) {
                silenceReported = true;
                float secs = (float) ((long) silentBlocks * n) / (float) outRateField;
                MasterTapeLog.log("静音告警：连续 " + silentBlocks + " 块输出全为 0（约 "
                        + String.format(java.util.Locale.ROOT, "%.2f", secs) + " 秒）"
                        + (dataSource != null
                        ? "，来源=KGM解密流 → 查 KgmCore.decodeRange 是否整段解出 0、"
                        + "音频区长度是否漏减 HEADER_LEN"
                        : "，来源=普通文件 → 查该音轨本身是否静音、解码器是否没吐数据"));
            }
            if (!writeLogged) {
                writeLogged = true;
                // 解码首块体检：输入缓冲头部十六进制 + 输入浮点峰值 + NaN 计数 + flags
                // （区分「解码器吐零/NaN」vs「内核读错内存」vs「首块是 codec-config」）
                StringBuilder hex = new StringBuilder();
                try {
                    for (int i = 0; i < 24 && baseOff + i < pcm.capacity(); i++) {
                        hex.append(String.format(java.util.Locale.ROOT, "%02X",
                                pcm.get(baseOff + i)));
                    }
                } catch (Throwable ignored) {
                }
                // 双解读实测：同一批字节分别按 float / int16 读，峰值差几个数量级就说明
                // 「解码器自报的编码」是假的（本次故障即此）。旧的 asFloatBuffer() 还把
                // baseOff 按 4 整除过，非 4 对齐时看的位置都是错的。
                float fpk = 0;
                int fbad = 0;
                int probeN = Math.min(256, (pcmSize / 4) / Math.max(1, dspInCh));
                for (int i = 0; i < probeN; i++) {
                    float v = sampleAt(pcm, baseOff, i * dspInCh, true);
                    if (!(v > -4f && v < 4f)) {
                        fbad++;
                    } else if (Math.abs(v) > fpk) {
                        fpk = Math.abs(v);
                    }
                }
                float spk = 0;
                int probeS = Math.min(256, (pcmSize / 2) / Math.max(1, dspInCh));
                for (int i = 0; i < probeS; i++) {
                    float v = sampleAt(pcm, baseOff, i * dspInCh, false);
                    if (Math.abs(v) > spk) {
                        spk = Math.abs(v);
                    }
                }
                // 输出前 8 个 int16：和输入峰值一起看，就能判「内核是不是自己造出了声音」。
                // 输入近似静音而输出有明显波形/直流，就是内核侧的问题，不是解码。
                StringBuilder o8 = new StringBuilder();
                try {
                    if (outSb != null) {
                        for (int i = 0; i < 8 && i < n * 2; i++) {
                            if (i > 0) {
                                o8.append('/');
                            }
                            o8.append(outSb.get(i));
                        }
                    }
                } catch (Throwable ignored) {
                }
                // 整块输入峰值（Java 侧读法）↔ dspInPeak（内核侧读法）的 A/B 对照：
                // 两者不一致就说明内核读到的内存和这里读的不是同一块（direct 地址问题），
                // 那才是「输出凭空出现声音」的唯一合理解释。
                float fpkAll = 0;
                try {
                    int nAll = Math.min(inFrames, Math.min(4096,
                            (pcmSize / (4 * Math.max(1, dspInCh)))));
                    for (int i = 0; i < nAll; i++) {
                        float v = sampleAt(pcm, baseOff, i * dspInCh, true);
                        if (v > -1e3f && v < 1e3f) {
                            float a = Math.abs(v);
                            if (a > fpkAll) {
                                fpkAll = a;
                            }
                        }
                    }
                } catch (Throwable ignored) {
                }
                double[] st = null;
                try {
                    st = MasterTapeNative.nativeStats(dsp);
                } catch (Throwable ignored) {
                }
                String first = st == null ? "?" : String.format(
                        java.util.Locale.ROOT,
                        "%.6g/%.6g/%.6g/%.6g/%.6g/%.6g/%.6g/%.6g",
                        st[4], st[5], st[6], st[7], st[8], st[9], st[10], st[11]);
                // 增益体检：这条链理论上最多 +4.2dB（EQ），实测比值远超就说明
                // 输出不是从这段输入算出来的（缓冲区串了 / 内核被喂了别的数据）。
                String ratio = "?";
                if (st != null && st[2] > 1e-9) {
                    ratio = String.format(java.util.Locale.ROOT, "%.1fx（%+.1fdB）",
                            st[3] / st[2], 20 * Math.log10(Math.max(1e-9, st[3] / st[2])));
                }
                MasterTapeLog.log("首块体检：inSize=" + pcmSize + " offset=" + baseOff
                        + " flags=0x" + Integer.toHexString(info.flags)
                        + " byteOffset=" + (baseOff + startFrame * frameBytes)
                        + " inFrames=" + (inFrames - startFrame) + " 消费=" + used
                        + " 返回帧=" + n + " 帧宽=" + frameBytes + "B（"
                        + (dspInFloat ? "float" : "int16") + "）"
                        + " 按float读:peak=" + String.format(java.util.Locale.ROOT, "%.3e", fpk)
                        + "/bad=" + fbad
                        + " 按int16读:peak=" + String.format(java.util.Locale.ROOT, "%.4f", spk)
                        + " 整块floatPeak=" + String.format(java.util.Locale.ROOT, "%.6g", fpkAll)
                        + " hex=" + hex
                        + " → 写入=" + written + "B outPeak="
                        + String.format(java.util.Locale.ROOT, "%.4f", peak)
                        + " 累计in/out=" + (st == null ? "?" : (long) st[0] + "/" + (long) st[1])
                        + " dspInPeak/dspOutPeak=" + (st == null ? "?"
                                : String.format(java.util.Locale.ROOT, "%.4f/%.4f", st[2], st[3]))
                        + " 增益=" + ratio
                        + " out8=[" + o8 + "]"
                        + " dspFirst8=[" + first + "]");
            }
            // 周期汇总：一条日志就能看出「累计进了多少帧、峰值多少、是否还在静音」，
            // 不用再靠用户只贴首块那几行去猜。
            if (blockCount % SUMMARY_EVERY_BLOCKS == 0) {
                double[] st2 = null;
                try {
                    st2 = MasterTapeNative.nativeStats(dsp);
                } catch (Throwable ignored) {
                }
                MasterTapeLog.log("进度汇总：块=" + blockCount
                        + " 累计in/out=" + (st2 == null ? "?" : (long) st2[0] + "/" + (long) st2[1])
                        + " dspInPeak/dspOutPeak=" + (st2 == null ? "?"
                                : String.format(java.util.Locale.ROOT, "%.4f/%.4f", st2[2], st2[3]))
                        + " 连续静音块=" + silentBlocks);
            }
            // 消费记账：偏移必须按内核实际吃掉的输入帧推进（见上面的 used）
            startFrame += used;
        }
        try {
            codec.releaseOutputBuffer(bufIdx, false);
        } catch (Throwable ignored) {
        }
    }

    // ------------------------------------------------------------ 初始化

    /**
     * 走 FLAC 直喂流的条件与实现（v.29）。
     *
     * <p>触发条件：KGM 解密流 + 明文探测为 flac。此时**不再经过 MediaExtractor** ——
     * 本机的容器层会把 FLAC 轨报成 {@code audio/raw} 并把样本数据当成裸 PCM，
     * 选中的 {@code c2.android.raw.decoder} 只是字节搬运，压缩比特流被当波形播 = 杂音。
     * 自己按字节喂 {@code audio/flac}，解码器解析 {@code fLaC}+帧，才是真正的解码。
     *
     * <p>解码器建不起来（个别 ROM 没软解）就返回 false，退回原容器路径，
     * 行为与本版之前一致，不会把能放的文件放坏。
     */
    private boolean tryFlacDirect() {
        if (dataSource == null || !"flac".equals(codecHint)) {
            return false;
        }
        FlacFeed feed = FlacFeed.open(new KgmSrc(dataSource));
        if (feed == null) {
            MasterTapeLog.log("明文不是可解析的 FLAC 头，继续用容器路径");
            return false;
        }
        MediaCodec c = null;
        try {
            c = MediaCodec.createDecoderByType("audio/flac");
        } catch (Throwable t) {
            MasterTapeLog.log("本机没有 audio/flac 解码器，退回容器路径", t);
            return false;
        }
        try {
            MediaFormat fmt = MediaFormat.createAudioFormat("audio/flac",
                    feed.sampleRate(), feed.channels());
            // 请求 float：24bit 内容能保住精度；是否真给由 probeInEncoding() 实测裁决
            fmt.setInteger(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_FLOAT);
            fmt.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 32768);
            // 部分设备的 FLAC 解码器从 csd-0 取 STREAMINFO，缺了会 configure 失败
            fmt.setByteBuffer("csd-0", feed.streamInfo());
            c.configure(fmt, null, null, 0);
            c.start();
        } catch (Throwable t) {
            MasterTapeLog.log("audio/flac 解码器配置失败，退回容器路径", t);
            try {
                c.release();
            } catch (Throwable ignored) {
            }
            return false;
        }
        codec = c;
        flac = feed;
        String name = "?";
        try {
            name = c.getName();
        } catch (Throwable ignored) {
        }
        MasterTapeLog.log("改用 FLAC 直喂流：解码器=" + name + " " + feed.sampleRate() + "Hz/"
                + feed.channels() + "ch/" + feed.bitsPerSample() + "bit"
                + " totalSamples=" + feed.totalSamples()
                + "（容器把 FLAC 报成 audio/raw，raw 解码器不解码，只能自喂）");
        return true;
    }

    /** {@link FlacFeed.Src} 的 KGM 明文适配：随机读走 {@code KgmMediaDataSource}。 */
    private static final class KgmSrc implements FlacFeed.Src {
        private final MediaDataSource ds;

        KgmSrc(MediaDataSource ds) {
            this.ds = ds;
        }

        @Override
        public int read(long pos, byte[] dst, int off, int len) {
            try {
                return ds.readAt(pos, dst, off, len);
            } catch (Throwable t) {
                return -1;
            }
        }

        @Override
        public long size() {
            try {
                return ds.getSize();
            } catch (Throwable t) {
                return 0;
            }
        }
    }

    private void initExtractor() throws Exception {
        if (tryFlacDirect()) {
            return;
        }
        initExtractorLegacy();
    }

    private void initExtractorLegacy() throws Exception {
        extractor = new MediaExtractor();
        if (dataSource != null) {
            extractor.setDataSource(dataSource);
        } else {
            extractor.setDataSource(plainPath);
        }
        for (int i = 0; i < extractor.getTrackCount(); i++) {
            MediaFormat tf = extractor.getTrackFormat(i);
            String mime = tf.getString(MediaFormat.KEY_MIME);
            // 全轨道落日志：mime 是判断「容器嗅探成了什么」的第一手证据，
            // 只记选中的那一条容易漏掉「其实还有另一条真音轨」。
            MasterTapeLog.log("轨道 #" + i + " mime=" + mime + " 格式=" + tf);
            if (trackIdx < 0 && mime != null && mime.startsWith("audio/")) {
                trackIdx = i;
            }
        }
        if (trackIdx < 0) {
            throw new Exception("找不到音频轨道");
        }
        extractor.selectTrack(trackIdx);
        MediaFormat src = extractor.getTrackFormat(trackIdx);
        String mime = src.getString(MediaFormat.KEY_MIME);
        MasterTapeLog.log("选中轨道 #" + trackIdx + " mime=" + mime + " 源格式=" + src);
        codec = MediaCodec.createDecoderByType(mime);
        // 请求 float 输出（24bit 内容能保住精度）；是否真的给 float 不由它说了算 ——
        // 实测这台设备把 pcm-encoding=4 写进 OUTPUT_FORMAT_CHANGED，吐的却是 int16。
        // 所以真值以 probeInEncoding() 的实测为准，这里只是「申请」。
        src.setInteger(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_FLOAT);
        codec.configure(src, null, null, 0);
        codec.start();
        String cn = "?";
        try {
            cn = codec.getName();
        } catch (Throwable ignored) {
        }
        MasterTapeLog.log("解码器实例：" + cn + "（请求 float 输出，实际以实测对账为准）");
    }

    // ------------------------------------------------------------ 回调（各自只发一次）

    private void sendReady(int sessionId) {
        try {
            if (cb != null) {
                cb.onReady(sessionId, durationMs());
            }
        } catch (Throwable ignored) {
        }
    }

    private void sendCompletion() {
        try {
            if (cb != null) {
                cb.onCompletion();
            }
        } catch (Throwable ignored) {
        }
    }

    private void sendError(String reason) {
        MasterTapeLog.log("初始化/运行失败：" + reason);
        if (errorSent) {
            return;
        }
        errorSent = true;
        try {
            if (cb != null) {
                cb.onError(reason == null ? "未知错误" : reason);
            }
        } catch (Throwable ignored) {
        }
    }
}
