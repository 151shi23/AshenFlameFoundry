package com.mineways.mocap;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Minecraft 方块人 6 骨骼 BVH 导出。
 *
 * <p>骨架（Y-up，单位 m，30 FPS）：body(root) + head + 左右臂 + 左右腿。
 * 只有 body 有位置通道，其余骨骼只旋转。ROOT 的 OFFSET 为 0，身体高度写在
 * 每帧 body 的 Yposition 里，避免不同 BVH 解析器把 root offset 重复加到位移上。
 * 1 单位 = 1 m，身体 1.5 m，导入 Blender 默认比例就是正常人高，不需要再乘 0.01。</p>
 *
 * <p>旋转通道声明为 {@code Zrotation Yrotation Xrotation}。BVH 解析器按声明顺序
 * 左乘：R = Rz * Ry * Rx，正好对应项目内部的 {@link EulerBedrock#toMatrix}
 * 约定，不额外做欧拉角重排，减少符号错误。</p>
 */
public final class BvhWriter {

    private static final int FPS = 30;
    /** Minecraft 模型 1 px = 1/16 方块 = 0.0625 m。 */
    private static final double PX_M = 1.0 / 16.0;
    private static final double BODY_Y_M = 24.0 * PX_M;
    private static final String CH = "Zrotation Yrotation Xrotation";

    private BvhWriter() {
    }

    public static void write(File out, Map<String, List<KeyframeDecimator.Sample>> rotations,
                             Map<String, List<KeyframeDecimator.Sample>> positions,
                             double durationSec) throws IOException {
        if (out == null) throw new IOException("BVH 输出路径为空");
        File parent = out.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            throw new IOException("无法创建输出目录");
        }
        double duration = Math.max(0.0, durationSec);
        int frames = Math.max(2, (int) Math.round(duration * FPS) + 1);
        double frameTime = 1.0 / FPS;

        StringBuilder b = new StringBuilder(4096);
        b.append("HIERARCHY\n");
        b.append("ROOT body\n");
        b.append("{\n");
        b.append("  OFFSET 0.000000 0.000000 0.000000\n");
        b.append("  CHANNELS 6 Xposition Yposition Zposition Zrotation Yrotation Xrotation\n");
        joint(b, "head", 0.0, 0.0, 0.0, 0.0, 0.5, 0.0, 1);
        joint(b, "leftArm", 0.3125, -0.125, 0.0, 0.0, -0.75, 0.0, 1);
        joint(b, "rightArm", -0.3125, -0.125, 0.0, 0.0, -0.75, 0.0, 1);
        joint(b, "leftLeg", 0.125, -0.75, 0.0, 0.0, -0.75, 0.0, 1);
        joint(b, "rightLeg", -0.125, -0.75, 0.0, 0.0, -0.75, 0.0, 1);
        b.append("}\n");
        b.append("MOTION\n");
        b.append("Frames: ").append(frames).append('\n');
        b.append("Frame Time: ").append(fmt(frameTime, 6)).append('\n');

        Map<String, List<KeyframeDecimator.Sample>> r = rotations == null
                ? new LinkedHashMap<>() : rotations;
        Map<String, List<KeyframeDecimator.Sample>> p = positions == null
                ? new LinkedHashMap<>() : positions;
        for (int i = 0; i < frames; i++) {
            double t = i * frameTime;
            double[] bodyR = at(r.get("body"), t);
            double[] bodyP = at(p.get("body"), t);
            double x = bodyP == null ? 0.0 : bodyP[0] * PX_M;
            double y = BODY_Y_M + (bodyP == null ? 0.0 : bodyP[1] * PX_M);
            double z = bodyP == null ? 0.0 : bodyP[2] * PX_M;
            append(b, x, y, z, bodyR);
            appendRot(b, at(r.get("head"), t));
            appendRot(b, at(r.get("leftArm"), t));
            appendRot(b, at(r.get("rightArm"), t));
            appendRot(b, at(r.get("leftLeg"), t));
            appendRot(b, at(r.get("rightLeg"), t));
            b.append('\n');
        }
        try (BufferedWriter w = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(out), StandardCharsets.UTF_8))) {
            w.write(b.toString());
        }
    }

    private static void joint(StringBuilder b, String name, double ox, double oy, double oz,
                              double ex, double ey, double ez, int indent) {
        String pad = indent(indent);
        b.append(pad).append("JOINT ").append(name).append('\n');
        b.append(pad).append("{\n");
        b.append(pad).append("  OFFSET ").append(fmt(ox, 4)).append(' ')
                .append(fmt(oy, 4)).append(' ').append(fmt(oz, 4)).append('\n');
        b.append(pad).append("  CHANNELS 3 ").append(CH).append('\n');
        b.append(pad).append("  End Site\n");
        b.append(pad).append("  {\n");
        b.append(pad).append("    OFFSET ").append(fmt(ex, 4)).append(' ')
                .append(fmt(ey, 4)).append(' ').append(fmt(ez, 4)).append('\n');
        b.append(pad).append("  }\n");
        b.append(pad).append("}\n");
    }

    private static String indent(int n) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < n; i++) s.append("  ");
        return s.toString();
    }

    private static void append(StringBuilder b, double x, double y, double z, double[] rot) {
        b.append(fmt(x, 4)).append(' ').append(fmt(y, 4)).append(' ').append(fmt(z, 4));
        appendRot(b, rot);
    }

    /** 内部欧拉 {x,y,z} → 通道 Zrotation Yrotation Xrotation。 */
    private static void appendRot(StringBuilder b, double[] e) {
        if (e == null) e = new double[]{0, 0, 0};
        b.append(' ').append(fmt(e[2], 5)).append(' ')
                .append(fmt(e[1], 5)).append(' ').append(fmt(e[0], 5));
    }

    private static double[] at(List<KeyframeDecimator.Sample> list, double t) {
        if (list == null || list.isEmpty()) return new double[]{0, 0, 0};
        if (t <= list.get(0).t) return list.get(0).e.clone();
        int last = list.size() - 1;
        if (t >= list.get(last).t) return list.get(last).e.clone();
        for (int i = 1; i <= last; i++) {
            KeyframeDecimator.Sample b = list.get(i);
            if (t <= b.t) {
                KeyframeDecimator.Sample a = list.get(i - 1);
                double d = b.t - a.t;
                double k = d <= 1e-9 ? 0 : (t - a.t) / d;
                return new double[]{
                        a.e[0] + (b.e[0] - a.e[0]) * k,
                        a.e[1] + (b.e[1] - a.e[1]) * k,
                        a.e[2] + (b.e[2] - a.e[2]) * k
                };
            }
        }
        return list.get(last).e.clone();
    }

    private static String fmt(double v, int decimals) {
        if (Double.isNaN(v) || Double.isInfinite(v)) v = 0;
        return String.format(Locale.US, "%." + decimals + "f", v);
    }
}
