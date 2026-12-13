package com.mineways.music;

import java.nio.ByteBuffer;

/**
 * 「卤蛋臻享母带-V」DSP 内核（libmasterdsp.so）的 JNI 桥。
 *
 * <p>缓冲约定：in / out 都是 direct ByteBuffer。in 按 in_int16 解释为
 * int16 或 float 的交错样本（in_channels 声道）；out 永远是交错立体声
 * （float 或 int16，按 out_int16）。句柄由 nativeInit 返回，0 表示失败。
 */
public final class MasterTapeNative {

    static {
        System.loadLibrary("masterdsp");
    }

    private MasterTapeNative() {
    }

    /** 创建 DSP 管线。返回句柄，0=失败。 */
    public static native long nativeInit(int inRate, int inChannels, boolean inInt16,
            int outRate, boolean outInt16, boolean dither16, float width);

    /**
     * 处理一块输入。
     *
     * @param inByteOffset 本块数据在 in 里的字节偏移（MediaCodec info.offset 语义；
     *                     注意 JNI 侧取的是缓冲基址，position 被忽略，偏移必须显式传）
     * @return 写入 out 的帧数（≥0）；句柄无效返回 -1。
     *         重采样有半窗 look-ahead，返回 0 表示输入还不够产出一帧，正常现象。
     */
    public static native int nativeProcess(long h, ByteBuffer in, int inByteOffset,
            int inFrames, ByteBuffer out, int outCapFrames);

    /**
     * 上一次 nativeProcess 实际消费的输入帧数。
     *
     * <p>必须按它推进输入偏移。返回值是输出帧数，重采样 2:1 时两者差一倍，
     * 拿输出帧数当输入步进会重复喂同一段（拖慢/结巴）。
     */
    public static native int nativeLastInputFrames(long h);

    /** 复位全部内部状态（seek 后调用）。 */
    public static native void nativeReset(long h);

    /** 释放句柄。之后不得再用。 */
    public static native void nativeRelease(long h);

    /**
     * 运行统计（诊断）：返回 12 个 double——
     * [0]=累计输入帧数 [1]=累计输出帧数 [2]=输入峰值 [3]=输出峰值 [4..11]=最初 8 个输入样本。
     */
    public static native double[] nativeStats(long h);

    /**
     * 内核自检：用 1 kHz / −6 dB 正弦跑一遍完整链（重采样→EQ→M/S→限幅→int16）。
     *
     * @return {输出帧数, 输入峰值, 输出峰值}。{@code 输出峰值 ≈ 0.5} 表示内核线性；
     *         明显偏大即为内核自身增益/发散，与解码无关。
     */
    public static native double[] nativeSelfTest(int inRate, int outRate);
}
