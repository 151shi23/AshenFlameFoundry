package com.mineways.mocap;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 程序化表情（scale 通道）：单目 Pose 模型没有人脸关键点，表情按可复现的规则生成。
 *
 * <ul>
 *   <li>{@code leftEye/rightEye}：每 3.4 秒眨一次眼（0.12 秒，y 轴缩到 0.12）；</li>
 *   <li>{@code mouth}：随头部俯仰开合（抬头/低头越大嘴越张开，y 轴 0.65~1.0）。</li>
 * </ul>
 *
 * <p>只有骨架里存在这三根骨（{@link RigDefaults#vanillaWithFace()} / {@code full(..., face=true)}）
 * 时才写出；导出到 .bbmodel 后，模型里同名骨骼按 scale 生效。
 */
public final class ExpressionTrack {

    private ExpressionTrack() {}

    public static final double BLINK_PERIOD = 3.4;
    public static final double BLINK_DUR = 0.12;
    public static final double EYE_CLOSED = 0.12;

    public static Map<String, List<KeyframeDecimator.Sample>> build(
            List<PoseSolver.Frame> frames, double durSec) {
        Map<String, List<KeyframeDecimator.Sample>> out = new LinkedHashMap<String, List<KeyframeDecimator.Sample>>();
        if (frames == null || frames.isEmpty() || durSec <= 0) return out;
        List<KeyframeDecimator.Sample> eye = new ArrayList<KeyframeDecimator.Sample>();
        List<KeyframeDecimator.Sample> mouth = new ArrayList<KeyframeDecimator.Sample>();
        int steps = Math.max(2, (int) Math.round(durSec * 30));
        for (int i = 0; i <= steps; i++) {
            double t = Math.min(durSec, i * durSec / steps);
            double phase = t % BLINK_PERIOD;
            double sy = phase < BLINK_DUR ? EYE_CLOSED : 1.0;
            eye.add(new KeyframeDecimator.Sample(t, new double[]{1, sy, 1}));
            double pitch = 0;
            int idx = Math.min(frames.size() - 1, (int) Math.round(t / durSec * (frames.size() - 1)));
            double[] h = frames.get(idx).rotDeg.get("head");
            if (h != null) pitch = Math.abs(h[0]);
            double open = Math.min(1.0, pitch / 45.0);
            mouth.add(new KeyframeDecimator.Sample(t, new double[]{1, 1.0 - 0.35 * open, 1}));
        }
        out.put("leftEye", KeyframeDecimator.decimate(eye, 0.02));
        out.put("rightEye", KeyframeDecimator.decimate(eye, 0.02));
        out.put("mouth", KeyframeDecimator.decimate(mouth, 0.02));
        return out;
    }

    /** t 时刻是否在眨眼（预览/测试用）。 */
    public static boolean blinking(double t) {
        return (t % BLINK_PERIOD) < BLINK_DUR;
    }
}
