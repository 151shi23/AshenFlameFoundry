package com.mineways.mocap;

/**
 * 实时采集时的数值读数：关键点可见度 + 主要关节角度（肘 / 肩 / 髋 / 膝）+ 躯干前倾/转向。
 *
 * <p>只做二维（x/y 像素尺度）角度与 MediaPipe 可见度统计，够实时显示、够在 JVM 上断言；
 * 不参与解算。像素尺度必须与解算器一致（x 按宽、y 按高），否则角度会被画面宽高比拉偏。
 */
public final class LiveMetrics {

    private LiveMetrics() {}

    public static final class Info {
        public double elbowL = Double.NaN, elbowR = Double.NaN;
        public double shoulderL = Double.NaN, shoulderR = Double.NaN;
        public double hipL = Double.NaN, hipR = Double.NaN;
        public double kneeL = Double.NaN, kneeR = Double.NaN;
        public double torsoLean = Double.NaN, torsoYaw = Double.NaN;
        /** 分组最低可见度：左臂 / 右臂 / 左腿 / 右腿 / 头。 */
        public double visArmL, visArmR, visLegL, visLegR, visHead;
        public double visMin;
        public int visibleCount;
        public String text = "";

        public String summary() {
            StringBuilder b = new StringBuilder();
            b.append(String.format(java.util.Locale.US,
                    "可见度 臂 %.2f/%.2f 腿 %.2f/%.2f 头 %.2f（可见 %d/33）",
                    visArmL, visArmR, visLegL, visLegR, visHead, visibleCount));
            b.append("\n角度 肘 ").append(deg(elbowL)).append(" / ").append(deg(elbowR))
                    .append(" · 肩 ").append(deg(shoulderL)).append(" / ").append(deg(shoulderR))
                    .append(" · 髋 ").append(deg(hipL)).append(" / ").append(deg(hipR))
                    .append(" · 膝 ").append(deg(kneeL)).append(" / ").append(deg(kneeR));
            if (!Double.isNaN(torsoLean) || !Double.isNaN(torsoYaw)) {
                b.append("\n躯干 前倾 ").append(deg(torsoLean)).append(" · 转向 ").append(deg(torsoYaw));
            }
            return b.toString();
        }

        private static String deg(double v) {
            return Double.isNaN(v) ? "--" : (Math.round(v) + "°");
        }
    }

    public static Info compute(Pose33 p, int imgW, int imgH) {
        Info o = new Info();
        if (p == null || imgW <= 0 || imgH <= 0) return o;
        double[][] P = new double[33][2];
        int visCount = 0;
        double min = 1;
        for (int i = 0; i < 33; i++) {
            P[i][0] = (p.x[i] - 0.5) * imgW;
            P[i][1] = (0.5 - p.y[i]) * imgH;
            if (p.vis[i] >= 0.3 && finite(p.x[i]) && finite(p.y[i])) visCount++;
            min = Math.min(min, p.vis[i]);
        }
        o.visibleCount = visCount;
        o.visMin = min;
        o.visArmL = grp(p, Pose33.L_SHOULDER, Pose33.L_ELBOW, Pose33.L_WRIST);
        o.visArmR = grp(p, Pose33.R_SHOULDER, Pose33.R_ELBOW, Pose33.R_WRIST);
        o.visLegL = grp(p, Pose33.L_HIP, Pose33.L_KNEE, Pose33.L_ANKLE);
        o.visLegR = grp(p, Pose33.R_HIP, Pose33.R_KNEE, Pose33.R_ANKLE);
        o.visHead = grp(p, Pose33.NOSE, Pose33.L_EAR, Pose33.R_EAR);

        o.elbowL = angle(P, Pose33.L_SHOULDER, Pose33.L_ELBOW, Pose33.L_WRIST);
        o.elbowR = angle(P, Pose33.R_SHOULDER, Pose33.R_ELBOW, Pose33.R_WRIST);
        o.shoulderL = angle(P, Pose33.L_ELBOW, Pose33.L_SHOULDER, Pose33.L_HIP);
        o.shoulderR = angle(P, Pose33.R_ELBOW, Pose33.R_SHOULDER, Pose33.R_HIP);
        o.hipL = angle(P, Pose33.L_KNEE, Pose33.L_HIP, Pose33.L_SHOULDER);
        o.hipR = angle(P, Pose33.R_KNEE, Pose33.R_HIP, Pose33.R_SHOULDER);
        o.kneeL = angle(P, Pose33.L_HIP, Pose33.L_KNEE, Pose33.L_ANKLE);
        o.kneeR = angle(P, Pose33.R_HIP, Pose33.R_KNEE, Pose33.R_ANKLE);

        // 躯干：髋中点 → 肩中点
        double hx = (P[Pose33.L_HIP][0] + P[Pose33.R_HIP][0]) / 2;
        double hy = (P[Pose33.L_HIP][1] + P[Pose33.R_HIP][1]) / 2;
        double sx = (P[Pose33.L_SHOULDER][0] + P[Pose33.R_SHOULDER][0]) / 2;
        double sy = (P[Pose33.L_SHOULDER][1] + P[Pose33.R_SHOULDER][1]) / 2;
        double dx = sx - hx, dy = sy - hy;
        if (Math.hypot(dx, dy) > 1e-3) {
            o.torsoLean = Math.toDegrees(Math.atan2(dx, dy));      // 向画面右侧为正
        }
        // 转向：肩线 z 差 / 肩线 x 差（MediaPipe 的 z 以画面宽为单位）
        double dz = p.z[Pose33.L_SHOULDER] - p.z[Pose33.R_SHOULDER];
        double dxx = p.x[Pose33.L_SHOULDER] - p.x[Pose33.R_SHOULDER];
        double spanX = Math.abs(dxx) * imgW;
        double spanZ = Math.abs(dz) * imgW;
        if (spanX + spanZ > 1e-3) {
            o.torsoYaw = Math.toDegrees(Math.atan2(dz, dxx));
        }
        o.text = o.summary();
        return o;
    }

    private static double grp(Pose33 p, int a, int b, int c) {
        return Math.min(p.vis[a], Math.min(p.vis[b], p.vis[c]));
    }

    private static double angle(double[][] P, int a, int b, int c) {
        double v1x = P[a][0] - P[b][0], v1y = P[a][1] - P[b][1];
        double v2x = P[c][0] - P[b][0], v2y = P[c][1] - P[b][1];
        double n1 = Math.hypot(v1x, v1y), n2 = Math.hypot(v2x, v2y);
        if (n1 < 1e-6 || n2 < 1e-6) return Double.NaN;
        double cs = (v1x * v2x + v1y * v2y) / (n1 * n2);
        cs = Math.max(-1, Math.min(1, cs));
        return Math.toDegrees(Math.acos(cs));
    }

    private static boolean finite(double v) {
        return !Double.isNaN(v) && !Double.isInfinite(v);
    }
}
