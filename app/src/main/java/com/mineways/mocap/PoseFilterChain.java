package com.mineways.mocap;

/**
 * 三级滤波链：中值 3 → 双路 One-Euro → 按速度混合。
 *
 * <p>为什么在 One-Euro 前面再加中值：One-Euro 是线性低通，遇到单帧离群尖峰
 * （MediaPipe 偶发把关节甩到画面另一侧）会先跟着跳一下再慢慢拉回，观感上就是「抽搐」。
 * 中值 3 对这种稀疏尖峰是零畸变的（对匀速运动也不改变斜率），代价是 1 帧群延迟。
 *
 * <p>为什么是双路而不是调一个 beta：单个 One-Euro 在「静止够稳」和「快速够跟手」之间
 * 只能二选一。这里同时跑一条重平滑（静止用）和一条轻平滑（运动用），再按当前角速度
 * 混合 —— 静止时几乎是重平滑那条，快速挥手时切到轻平滑，两段都持续更新，切换不跳变。
 *
 * <p>相机路径没有接这条链：{@link PoseSolver} 的后处理已经做了 5 点中值
 * （{@code median5}），再叠一层中值 3 只会增加延迟；传感器路径原先只有单级 One-Euro，
 * 所以这条链先落在 {@link SensorMocap}。
 */
public final class PoseFilterChain {

    private final boolean adaptive;
    /** [0] = 重平滑（静止），[1] = 轻平滑（运动）。三条通道各一个实例。 */
    private final OneEuro[][] paths = new OneEuro[2][3];
    private final double[][] window = new double[3][3];
    private int seen;
    private double lastRawX, lastRawY, lastRawZ;
    private double lastT = Double.NaN;
    private boolean hasRaw;

    private PoseFilterChain(boolean adaptive,
                            double staticCut, double staticBeta,
                            double dynamicCut, double dynamicBeta) {
        this.adaptive = adaptive;
        for (int k = 0; k < 3; k++) {
            paths[0][k] = new OneEuro(staticCut, staticBeta, 1.0);
            paths[1][k] = new OneEuro(dynamicCut, dynamicBeta, 1.0);
        }
    }

    /** 传感器方向向量：静止要稳，快速挥手要跟手。 */
    public static PoseFilterChain sensor() {
        return new PoseFilterChain(true, 0.9, 0.010, 1.8, 0.030);
    }

    /** 头部关键点：段短、噪声占比高，不做双路（沿用原来的 0.30Hz 重平滑）。 */
    public static PoseFilterChain head() {
        return new PoseFilterChain(false, 0.30, 0.008, 0.30, 0.008);
    }

    /**
     * 过滤一个方向向量。
     *
     * @param tSec 时间（秒，单调）
     * @param v    输入方向（无需归一化）
     * @return 过滤后的方向（未归一化，调用方按原逻辑 norm）
     */
    public Vec3 filter(double tSec, Vec3 v) {
        double speed = 0;
        if (hasRaw && !Double.isNaN(lastT)) {
            double dt = Math.max(1e-4, tSec - lastT);
            double dx = v.x - lastRawX, dy = v.y - lastRawY, dz = v.z - lastRawZ;
            speed = Math.sqrt(dx * dx + dy * dy + dz * dz) / dt;
        }
        lastRawX = v.x;
        lastRawY = v.y;
        lastRawZ = v.z;
        lastT = tSec;
        hasRaw = true;

        // 中值 3 窗
        int slot = seen % 3;
        window[0][slot] = v.x;
        window[1][slot] = v.y;
        window[2][slot] = v.z;
        seen++;
        double mx = median3(window[0], seen);
        double my = median3(window[1], seen);
        double mz = median3(window[2], seen);

        double[] slow = new double[]{
                paths[0][0].filter(tSec, mx),
                paths[0][1].filter(tSec, my),
                paths[0][2].filter(tSec, mz)};
        if (!adaptive) {
            return new Vec3(slow[0], slow[1], slow[2]);
        }
        double[] fast = new double[]{
                paths[1][0].filter(tSec, mx),
                paths[1][1].filter(tSec, my),
                paths[1][2].filter(tSec, mz)};

        // 0.35 /s 以下视为静止（全用重平滑）；1.55 /s 以上视为快速（全用轻平滑）
        double w = clamp((speed - 0.35) / 1.20, 0, 1);
        return new Vec3(
                slow[0] + (fast[0] - slow[0]) * w,
                slow[1] + (fast[1] - slow[1]) * w,
                slow[2] + (fast[2] - slow[2]) * w);
    }

    /** 当前估计的群延迟（毫秒）：中值窗 1 帧 + One-Euro 的经验延迟。 */
    public double groupDelayMs(double frameMs) {
        return frameMs * (adaptive ? 1.0 : 1.0) + 8.0;
    }

    private static double median3(double[] a, int n) {
        if (n <= 0) {
            return 0;
        }
        if (n == 1) {
            return a[0];
        }
        if (n == 2) {
            return (a[0] + a[1]) * 0.5;
        }
        double x = a[0], y = a[1], z = a[2];
        double lo = Math.min(x, Math.min(y, z));
        double hi = Math.max(x, Math.max(y, z));
        return x + y + z - lo - hi;
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
