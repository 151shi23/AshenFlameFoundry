package com.mineways.mocap;

import java.util.List;
import java.util.Locale;

/**
 * 动作捕捉的三项验收指标：关节误差、静止抖动、群延迟。
 *
 * <p>为什么单独抽一个类：{@link ValidationSuite} 原来只输出 L∞ 误差，
 * 「不抖了」这种结论没有数字支撑，改完滤波只能靠肉眼看。这里把三项统一成
 * 可打印、可对比的 JSON，改前改后各跑一次就能看出差值。
 *
 * <p>口径说明：
 * <ul>
 *   <li><b>jointLInfDeg</b>：与真值逐帧逐通道的最大角差（需要真值，传感器路径没有）；</li>
 *   <li><b>jitterRmsDeg</b>：相邻帧角度差的 RMS —— 静止段应接近 0，快速运动段会自然变大，
 *       所以只在 idle 片段上比较；</li>
 *   <li><b>groupDelayMs</b>：滤波链引入的固定群延迟估算（中值窗 + 平滑），
 *       <b>不是端到端延迟</b>；端到端（相机→MediaPipe→输出）必须在真机上测。</li>
 * </ul>
 */
public final class MocapMetrics {

    public final String clip;
    public final int frames;
    public final double jitterRmsDeg;
    public final double groupDelayMs;
    /** 处理耗时（毫秒）；由调用方用 PerfProbe 或桩值填入，-1 表示未测。 */
    public final double processingMs;

    private MocapMetrics(String clip, int frames, double jitterRmsDeg,
                         double groupDelayMs, double processingMs) {
        this.clip = clip;
        this.frames = frames;
        this.jitterRmsDeg = jitterRmsDeg;
        this.groupDelayMs = groupDelayMs;
        this.processingMs = processingMs;
    }

    /** 从相机路径的帧序列统计抖动；groupDelay 传滤波链的估算值。 */
    public static MocapMetrics of(String clip, List<PoseSolver.Frame> frames,
                                  double groupDelayMs, double processingMs) {
        if (frames == null || frames.size() < 3) {
            return new MocapMetrics(clip, frames == null ? 0 : frames.size(), 0, groupDelayMs, processingMs);
        }
        double sum = 0;
        int n = 0;
        for (String bone : frames.get(0).rotDeg.keySet()) {
            for (int i = 1; i < frames.size(); i++) {
                double[] a = frames.get(i - 1).rotDeg.get(bone);
                double[] b = frames.get(i).rotDeg.get(bone);
                if (a == null || b == null) {
                    continue;
                }
                for (int k = 0; k < 3; k++) {
                    double d = EulerBedrock.angDiffDeg(a[k], b[k]);
                    sum += d * d;
                    n++;
                }
            }
        }
        double rms = n > 0 ? Math.sqrt(sum / n) : 0;
        return new MocapMetrics(clip, frames.size(), rms, groupDelayMs, processingMs);
    }

    public boolean passes(double jitterTargetDeg) {
        return jitterRmsDeg <= jitterTargetDeg;
    }

    public String toJson() {
        return String.format(Locale.US,
                "{\"clip\":\"%s\",\"frames\":%d,\"jitterRmsDeg\":%.3f," +
                        "\"groupDelayMs\":%.1f,\"processingMs\":%.1f}",
                clip, frames, jitterRmsDeg, groupDelayMs, processingMs);
    }

    @Override
    public String toString() {
        return toJson();
    }
}
