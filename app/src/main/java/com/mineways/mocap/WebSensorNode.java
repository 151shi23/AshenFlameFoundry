package com.mineways.mocap;

import java.util.ArrayList;
import java.util.List;

/**
 * 网页子传感器节点：一台通过浏览器网页接入的设备。
 *
 * <p>纯 Java（不依赖 Android），可直接 JVM 单测。数据格式与原有单设备链路完全同源：
 * 网页端每个样本给出一组设备→世界四元数（Generic Orientation Sensor 的 quaternion，
 * 或 W3C deviceorientation 的 alpha/beta/gamma 欧拉，由本类转四元数），可选附带
 * 陀螺角速度（设备坐标，rad/s）。采样时间用主机单调时钟打戳，保证多节点同一时基。
 *
 * <p>校准与 {@link SensorCapture} 同一套语义：开始后先收集 2 秒静止样本求平均四元数 q0，
 * 只保留相对旋转（手机怎么绑都行）；校准窗口固定 2 秒，零点 = 校准开始 + 2 秒，
 * 因此同一批开始的节点零点完全一致。
 *
 * <p>稳定性兜底：
 * <ul>
 *   <li>四元数模长校验（拒绝全 0 / 缩放 / NaN），陀螺超量程（>40 rad/s）直接丢弃；</li>
 *   <li>2ms 内重复到达的样本丢弃（网页端 100Hz 上限 + 主机到达抖动）；</li>
 *   <li>可选客户端时钟修正：ct + offset（由主机 ping/pong 估计），与到达时间偏差超过
 *       500ms 时不采用，避免坏时钟把时间轴拉歪；</li>
 *   <li>动作样本时间强制严格递增，保证下游 {@link SensorMocap#fuse} 的单调假设；</li>
 *   <li>校准样本不足时给出宽限窗口（+1.2s），仍不足则标记 calibFailed 不阻塞其它节点；</li>
 *   <li>校准期间晃动检测（最大角偏差 >18° 标 calibUnstable，提示用户重来，不直接丢弃）。</li>
 * </ul>
 */
public final class WebSensorNode {

    /** 校准窗口（毫秒），与原单设备一致。 */
    public static final int CALIB_MS = 2000;
    /** 校准所需最少样本数（50Hz 下 2 秒约 100 帧；低端机 10Hz 也有 20 帧）。 */
    public static final int CALIB_MIN_SAMPLES = 8;
    /** 校准满 2 秒但样本不够时的宽限（毫秒）；宽限后样本 >=2 仍可标定，否则判失败。 */
    public static final int CALIB_GRACE_MS = 1200;
    /** 校准晃动告警门限（度）：静止标定期间最大角偏差超过它说明设备没拿稳。 */
    public static final double CALIB_JITTER_WARN_DEG = 18.0;
    /** 陀螺合理量程（rad/s）：超过它必是坏值（≈2290°/s）。 */
    public static final double MAX_GYRO_RAD_S = 40.0;
    /** 超过这么久没有样本视为离线。 */
    public static final long OFFLINE_MS = 5000;

    public final String id;
    public String name = "网页设备";
    public boolean capAbs, capRel, capGyro, capEuler;
    public SensorMocap.Limb bone = SensorMocap.Limb.RIGHT_ARM;
    public boolean reversed;
    public final long connectedAtMs;
    public volatile long lastSeenMs;
    /** 连接是否已断开（数据保留；由会话/服务端维护，用于报告里标明"生成时已断开"）。 */
    public volatile boolean disconnected;

    public boolean calibrating;
    public boolean recording;
    public boolean calibFailed;
    public boolean calibUnstable;
    public double calibJitterDeg;
    public int calibSamples;
    public long calibStartMs;
    /** 本节点时间轴零点（主机时钟毫秒）：固定为 calibStartMs + CALIB_MS。 */
    public long zeroMs;
    public double[] q0;
    public final List<SensorMocap.Rv> calib = new ArrayList<>();
    public final List<SensorMocap.Rv> rv = new ArrayList<>();
    public final List<SensorMocap.Gyro> gyro = new ArrayList<>();
    /** 收到的样本总数 / 无效样本 / 重复到达被丢弃 / 陀螺样本 / 坏陀螺。 */
    public int frames;
    public int badFrames;
    public int dupFrames;
    public int gyroFrames;
    public int badGyro;
    public double rttMs = -1;
    /** 诊断用：主机时钟 - 网页 performance.now()（毫秒，含单向延迟补偿）；不参与样本时间轴。 */
    public double offsetMs;
    public boolean hasOffset;
    public String lastSource = "";
    /** 最近一次样本的四元数（用于 UI 展示是否在动，可为 null）。 */
    public double[] lastQ;

    private long lastSampleHostMs = -1;
    private double lastActionT = -1;

    public WebSensorNode(String id, long nowMs) {
        this.id = id;
        this.connectedAtMs = nowMs;
        this.lastSeenMs = nowMs;
    }

    public boolean online(long nowMs) {
        return nowMs - lastSeenMs <= OFFLINE_MS;
    }

    public String capsText() {
        StringBuilder b = new StringBuilder();
        if (capAbs) b.append("绝对方向 ");
        if (capRel) b.append("相对方向 ");
        if (capGyro) b.append("陀螺 ");
        if (capEuler) b.append("方向角 ");
        String s = b.toString().trim();
        return s.isEmpty() ? "能力未知" : s;
    }

    /** 开始一轮校准 + 采集：清空上一轮数据。 */
    public void beginCollect(long nowMs) {
        calibrating = true;
        recording = false;
        calibFailed = false;
        calibUnstable = false;
        calibJitterDeg = 0;
        calibSamples = 0;
        calibStartMs = nowMs;
        zeroMs = 0;
        q0 = null;
        calib.clear();
        rv.clear();
        gyro.clear();
        frames = 0;
        badFrames = 0;
        dupFrames = 0;
        gyroFrames = 0;
        badGyro = 0;
        lastSampleHostMs = -1;
        lastActionT = -1;
    }

    /**
     * 停止记录：保留已采样本（供 build 使用），但不再追加新样本。
     * 由 {@link WebSensorSession#stopCollect()} 调用，避免"停止后子设备继续发样本导致时间轴无限增长"。
     */
    public void stopRecording() {
        calibrating = false;
        recording = false;
        calib.clear();
    }

    /** 放弃本轮采集并清空数据（不动连接/偏移等连接态信息）。 */
    public void cancelCollect() {
        calibrating = false;
        recording = false;
        calibFailed = false;
        calibUnstable = false;
        calib.clear();
        rv.clear();
        gyro.clear();
        q0 = null;
        zeroMs = 0;
        lastSampleHostMs = -1;
        lastActionT = -1;
    }

    /** 旧签名：不带客户端时间（测试 / 无时钟修正场景）。 */
    public boolean onSample(long hostMs, double[] q, double[] eulerDeg, double[] gyroRad, String src) {
        return onSample(hostMs, Double.NaN, q, eulerDeg, gyroRad, src);
    }

    /**
     * 收到一条网页样本。
     *
     * @param hostMs   主机单调时钟毫秒（到达时间）
     * @param ct       网页 performance.now()（毫秒）；没有/未知传 NaN
     * @param q        四元数 [w,x,y,z]；没有可传 null
     * @param eulerDeg W3C deviceorientation 欧拉 [alpha,beta,gamma] 度；没有可传 null
     * @param gyroRad  陀螺 [wx,wy,wz] rad/s（设备坐标）；没有可传 null
     * @param src      来源标记（abs/rel/eo）
     * @return 样本是否被接收（校准或采集状态）
     */
    public boolean onSample(long hostMs, double ct, double[] q, double[] eulerDeg,
                            double[] gyroRad, String src) {
        // 2ms 内重复到达：丢弃（防止同一帧被重复送入时间轴）
        if (lastSampleHostMs >= 0 && hostMs - lastSampleHostMs < 2) {
            dupFrames++;
            return false;
        }
        lastSampleHostMs = hostMs;
        lastSeenMs = hostMs;
        disconnected = false;
        frames++;
        if (src != null && !src.isEmpty()) lastSource = src;

        double[] qn = null;
        if (q != null && q.length == 4 && finite(q)) {
            double n2 = q[0] * q[0] + q[1] * q[1] + q[2] * q[2] + q[3] * q[3];
            // 模长平方在 [0.25, 2.25]（模长 0.5~1.5）之外视为坏四元数，不让 norm() 兜成 identity
            if (n2 > 0.25 && n2 < 2.25) qn = SensorMocap.norm(q);
        }
        if (qn == null && eulerDeg != null && eulerDeg.length == 3 && finite(eulerDeg)) {
            qn = eulerToQuat(eulerDeg[0], eulerDeg[1], eulerDeg[2]);
        }
        if (qn == null) {
            badFrames++;
            return false;
        }
        lastQ = qn;

        double[] g = null;
        if (gyroRad != null && gyroRad.length == 3) {
            if (finite(gyroRad) && Math.abs(gyroRad[0]) <= MAX_GYRO_RAD_S
                    && Math.abs(gyroRad[1]) <= MAX_GYRO_RAD_S
                    && Math.abs(gyroRad[2]) <= MAX_GYRO_RAD_S) {
                g = gyroRad;
                gyroFrames++;
            } else {
                badGyro++;
            }
        }

        // 时间轴统一用主机到达时间：局域网抖动只有几毫秒，下游 50Hz 重采样 + 滤波能吸收；
        // 而 ct+offset 的偏移量是 ping/pong 估计出来的（RTT 抖动、中途才估到、重连后重估都会跳），
        // 一旦跳变样本时间会回退，被 addAction 的「严格递增」挤压成 1ms 间隔，整条时间轴失真。
        // ct 与 offsetMs 仅保留作诊断展示，不参与样本时间。
        long tHost = hostMs;

        if (calibrating) {
            calib.add(new SensorMocap.Rv(hostMs - calibStartMs, qn[0], qn[1], qn[2], qn[3]));
            if (hostMs >= calibStartMs + CALIB_MS) {
                if (calib.size() >= CALIB_MIN_SAMPLES) {
                    finishCalib(tHost, qn, g);
                } else if (hostMs >= calibStartMs + CALIB_MS + CALIB_GRACE_MS) {
                    if (calib.size() >= 2) {
                        finishCalib(tHost, qn, g);
                    } else {
                        calibrating = false;
                        calibFailed = true;
                    }
                }
            }
            return true;
        }
        if (recording) {
            addAction(tHost, qn, g);
            return true;
        }
        return false;
    }

    /**
     * 定时兜底（由 {@link WebSensorSession#tick} 调用）：节点长时间没样本仍卡在校准态时强制收尾，
     * 样本够就完成标定，不够就标失败，绝不阻塞其它节点。
     */
    public boolean markCalibTimeout(long nowMs) {
        if (!calibrating) return false;
        if (nowMs <= calibStartMs + CALIB_MS + CALIB_GRACE_MS + 800) return false;
        if (calib.size() >= 2) {
            finishCalib(nowMs, null, null);
            return true;
        }
        calibrating = false;
        calibFailed = true;
        calib.clear();
        return true;
    }

    private void finishCalib(long tHost, double[] qn, double[] g) {
        q0 = SensorMocap.calibrate(new ArrayList<>(calib));
        calibSamples = calib.size();
        calibJitterDeg = jitterDeg(calib, q0);
        calibUnstable = calibJitterDeg > CALIB_JITTER_WARN_DEG;
        zeroMs = calibStartMs + CALIB_MS;
        calibrating = false;
        recording = true;
        calib.clear();
        lastActionT = -1;
        if (qn != null) addAction(tHost, qn, g);
    }

    private static double jitterDeg(List<SensorMocap.Rv> samples, double[] q0) {
        double max = 0;
        for (SensorMocap.Rv r : samples) {
            double d = Math.abs(r.w * q0[0] + r.x * q0[1] + r.y * q0[2] + r.z * q0[3]);
            d = Math.min(1.0, Math.max(0.0, d));
            double ang = Math.toDegrees(2.0 * Math.acos(d));
            if (ang > max) max = ang;
        }
        return max;
    }

    private void addAction(long tHost, double[] qn, double[] g) {
        double t = Math.max(0.0, tHost - zeroMs);
        // 严格递增：下游 fuse 的游标推进依赖时间单调
        if (lastActionT >= 0 && t <= lastActionT + 0.5) t = lastActionT + 1.0;
        lastActionT = t;
        rv.add(new SensorMocap.Rv(t, qn[0], qn[1], qn[2], qn[3]));
        if (g != null) {
            gyro.add(new SensorMocap.Gyro(t, g[0], g[1], g[2]));
        }
    }

    private static boolean finite(double[] v) {
        for (double d : v) {
            if (Double.isNaN(d) || Double.isInfinite(d)) return false;
        }
        return true;
    }

    /**
     * W3C deviceorientation 欧拉（alpha/beta/gamma，度）→ 四元数 [w,x,y,z]。
     *
     * <p>旋转顺序与规范一致：q = qz(alpha) * qx(beta) * qy(gamma)，
     * 坐标系为设备→世界（东-北-天），与 Android ROTATION_VECTOR 一致；
     * 标定只取相对旋转，所以整体朝向偏差不影响动作。
     */
    public static double[] eulerToQuat(double alphaDeg, double betaDeg, double gammaDeg) {
        double a = Math.toRadians(alphaDeg) / 2.0;
        double b = Math.toRadians(betaDeg) / 2.0;
        double g = Math.toRadians(gammaDeg) / 2.0;
        double ca = Math.cos(a), sa = Math.sin(a);
        double cb = Math.cos(b), sb = Math.sin(b);
        double cg = Math.cos(g), sg = Math.sin(g);
        double w = ca * cb * cg - sa * sb * sg;
        double x = ca * sb * cg - sa * cb * sg;
        double y = ca * cb * sg + sa * sb * cg;
        double z = sa * cb * cg + ca * sb * sg;
        return SensorMocap.norm(new double[]{w, x, y, z});
    }

    /** 骨骼名（rightArm / leftArm / rightLeg / leftLeg）→ Limb；未知返回 null。 */
    public static SensorMocap.Limb limbOf(String bone) {
        if (bone == null) return null;
        for (SensorMocap.Limb l : SensorMocap.Limb.values()) {
            if (l.bone.equalsIgnoreCase(bone.trim())) return l;
        }
        return null;
    }
}
