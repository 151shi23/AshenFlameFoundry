package com.mineways.mocap;

import java.util.List;

/**
 * 脚底 / 滑步抑制（纯算法，可在 JVM 断言）。
 *
 * <p><b>滑步抑制</b>：单目根位移是从髋中点相对画面中心的变化算出来的，脚踩地时人整体
 * 也会因为相机/取景漂移而"平移"，导出后就是脚在地上滑。这里用脚踝相对髋的竖直伸展量
 * 判断支撑相：<b>双脚都在支撑（legDown ≥ 85% 最大伸展）时冻结根水平位移</b>，
 * 只有迈步（至少一只脚抬起）时才让根位移通过。
 *
 * <p>脚底朝向与脚趾俯仰在 {@link PoseSolver} 里按 kind=footL/footR/toeL/toeR 解算；
 * 这里只做根位移的后处理。
 */
public final class FootIK {

    private FootIK() {}

    /** 每帧是否处于"可位移"（至少一只脚离地）状态。输入帧与姿态一一对应。 */
    public static boolean[] swingFlags(List<Pose33> poses, List<PoseSolver.Frame> frames,
                                       int imgW, int imgH) {
        int n = Math.min(poses == null ? 0 : poses.size(), frames == null ? 0 : frames.size());
        boolean[] swing = new boolean[n];
        if (n == 0) return swing;
        double[] legDownL = new double[n], legDownR = new double[n];
        double maxL = 1e-6, maxR = 1e-6;
        for (int i = 0; i < n; i++) {
            Pose33 p = poses.get(i);
            PoseSolver.Frame f = frames.get(i);
            double torso = f.torsoPx > 1 ? f.torsoPx : 1;
            double hipY = (p.y[Pose33.L_HIP] + p.y[Pose33.R_HIP]) * 0.5;
            double hipPx = (0.5 - hipY) * imgH;
            double aL = (0.5 - p.y[Pose33.L_ANKLE]) * imgH;
            double aR = (0.5 - p.y[Pose33.R_ANKLE]) * imgH;
            legDownL[i] = (hipPx - aL) / torso;
            legDownR[i] = (hipPx - aR) / torso;
            if (legDownL[i] > maxL) maxL = legDownL[i];
            if (legDownR[i] > maxR) maxR = legDownR[i];
        }
        for (int i = 0; i < n; i++) {
            boolean plantedL = legDownL[i] >= 0.85 * maxL;
            boolean plantedR = legDownR[i] >= 0.85 * maxR;
            swing[i] = !(plantedL && plantedR);
        }
        return swing;
    }

    /**
     * 冻结双支撑期的根水平位移。
     *
     * @param rawXZ 每帧原始根位移 {x, z}（模型像素）
     * @param swing 每帧是否可位移（null 则原样返回）
     * @return 抑制后的 {x, z}
     */
    public static double[][] suppressSlip(double[][] rawXZ, boolean[] swing) {
        if (rawXZ == null) return null;
        int n = rawXZ.length;
        double[][] out = new double[n][2];
        if (n == 0) return out;
        out[0][0] = rawXZ[0][0];
        out[0][1] = rawXZ[0][1];
        for (int i = 1; i < n; i++) {
            boolean move = swing == null || (i < swing.length && (swing[i] || swing[i - 1]));
            if (move) {
                out[i][0] = rawXZ[i][0];
                out[i][1] = rawXZ[i][1];
            } else {
                // 双脚都在地上：根水平位移保持上一帧，脚不再滑动
                out[i][0] = out[i - 1][0];
                out[i][1] = out[i - 1][1];
            }
        }
        return out;
    }
}
