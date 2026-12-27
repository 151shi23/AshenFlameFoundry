package com.mineways.mocap;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 网页子传感器会话：管理多个浏览器节点、统一时基、逐节点解算并按骨合并。
 *
 * <p>纯 Java（不依赖 Android），可 JVM 单测。原单设备链路（{@link SensorCapture} +
 * {@link SensorMocap}/{@link TargetedMocap}）保持不变；这里只是在其旁边新增一条
 * "多节点网页输入"路径，复用同一套标定与解算实现。
 *
 * <p>合并规则：
 * <ul>
 *   <li>自由肢体模式（{@link CaptureMode.Map#LIMB}）：每个节点按自己绑定的肢体走
 *       {@link SensorMocap#build}，产出该肢体一根骨；多个节点绑不同肢体即多肢同时驱动。</li>
 *   <li>玩法模式（{@link CaptureMode.Map#DIRECT}）：主节点（最先接入的节点）走
 *       {@link TargetedMocap#build}（主骨 + 联动骨 + 副手脚本）；其余节点仍按各自肢体走
 *       {@link SensorMocap#build}，与主节点结果冲突的骨以主节点为准。</li>
 *   <li>时间轴：同一批开始的节点零点一致（校准开始 + 2 秒）；采集途中加入的节点零点更晚，
 *       合并时按其零点相对会话零点的偏移平移。</li>
 * </ul>
 *
 * <p>稳定性兜底：
 * <ul>
 *   <li>节点断线不删数据：{@link #markOffline} 只让节点离线，已采样本仍参与 {@link #build}；</li>
 *   <li>网页重连可用原节点 id 调 {@link #resumeNode} 续上，不必重新分配骨骼；</li>
 *   <li>单节点解算失败只记进报告，不影响其它节点（全部失败才抛异常）；</li>
 *   <li>{@link #tick} 定时收尾卡在校准态的节点；曲线合并前再做一遍时间单调/有限值清理。</li>
 * </ul>
 */
public final class WebSensorSession {

    public enum Phase { IDLE, CALIBRATING, RECORDING }

    /** 单次会话最多接入的节点数（防滥用；骨骼只有 4 根，超出会冲突跳过）。 */
    public static final int MAX_NODES = 8;

    /** 单节点解算报告（给 UI 显示用）。 */
    public static final class NodeReport {
        public final String id, name, bone, boneLabel, source;
        public final int frames, badFrames, dupFrames, gyroFrames, rvSamples, gaps;
        public final double durationSec, maxRateDegPerSec, shiftSec, rttMs;
        public final double calibJitterDeg;
        public final int calibSamples;
        public final boolean calibrated, calibUnstable, calibFailed, offline;
        public final List<String> bones;
        /** 非空表示该节点解算失败（已跳过，不影响其它节点）。 */
        public final String error;

        NodeReport(WebSensorNode n, int gaps, double durationSec, double maxRateDegPerSec,
                   double shiftSec, List<String> bones, String error, boolean offline) {
            this.id = n.id;
            this.name = n.name;
            this.bone = n.bone.bone;
            this.boneLabel = n.bone.label;
            this.source = n.lastSource;
            this.frames = n.frames;
            this.badFrames = n.badFrames;
            this.dupFrames = n.dupFrames;
            this.gyroFrames = n.gyroFrames;
            this.rvSamples = n.rv.size();
            this.gaps = gaps;
            this.durationSec = durationSec;
            this.maxRateDegPerSec = maxRateDegPerSec;
            this.shiftSec = shiftSec;
            this.rttMs = n.rttMs;
            this.calibrated = n.q0 != null;
            this.calibJitterDeg = n.calibJitterDeg;
            this.calibSamples = n.calibSamples;
            this.calibUnstable = n.calibUnstable;
            this.calibFailed = n.calibFailed;
            this.offline = offline;
            this.bones = bones;
            this.error = error;
        }

        public String summary() {
            StringBuilder b = new StringBuilder();
            b.append(name).append("（").append(boneLabel).append("）");
            if (error != null && !error.isEmpty()) {
                b.append("：解算失败，已跳过 - ").append(error);
                return b.toString();
            }
            if (bones.isEmpty()) {
                b.append("：与主节点骨骼冲突，未并入");
                return b.toString();
            }
            b.append("：").append(rvSamples).append(" 样本 · ")
                    .append(String.format(java.util.Locale.US, "%.2f", durationSec)).append(" 秒");
            if (gaps > 0) b.append(" · 断档 ").append(gaps).append(" 次");
            if (maxRateDegPerSec > 0) {
                b.append(" · 最大角速度 ").append(Math.round(maxRateDegPerSec)).append("°/s");
            }
            if (shiftSec > 0.05) {
                b.append(" · 晚 ").append(String.format(java.util.Locale.US, "%.1f", shiftSec)).append(" 秒接入");
            }
            if (calibUnstable) {
                b.append(" · 校准晃动偏大（")
                        .append(String.format(java.util.Locale.US, "%.0f", calibJitterDeg))
                        .append("°）建议重来");
            }
            if (offline) b.append(" · 生成时已断开（数据已保留）");
            if (badFrames > 0) b.append(" · 无效帧 ").append(badFrames);
            if (dupFrames > 0) b.append(" · 重复帧 ").append(dupFrames);
            return b.toString();
        }
    }

    /** 多节点合并后的动画数据（直接喂给 AnimationWriter / BvhWriter）。 */
    public static final class Result {
        public final Map<String, List<KeyframeDecimator.Sample>> curves;
        public final Map<String, List<KeyframeDecimator.Sample>> positions;
        public final Map<String, List<KeyframeDecimator.Sample>> scales;
        public final double durationSec;
        public final List<NodeReport> reports;

        Result(Map<String, List<KeyframeDecimator.Sample>> curves,
               Map<String, List<KeyframeDecimator.Sample>> positions,
               Map<String, List<KeyframeDecimator.Sample>> scales,
               double durationSec, List<NodeReport> reports) {
            this.curves = curves;
            this.positions = positions;
            this.scales = scales;
            this.durationSec = durationSec;
            this.reports = reports;
        }

        public String bonesText() {
            StringBuilder b = new StringBuilder();
            for (String k : curves.keySet()) {
                if (b.length() > 0) b.append("、");
                b.append(k);
            }
            return b.toString();
        }

        /** 参与解算失败的节点数量（给 UI 决定是否提示）。 */
        public int failedNodes() {
            int n = 0;
            for (NodeReport r : reports) if (r.error != null && !r.error.isEmpty()) n++;
            return n;
        }
    }

    private static final SensorMocap.Limb[] ASSIGN_ORDER = {
            SensorMocap.Limb.RIGHT_ARM, SensorMocap.Limb.LEFT_ARM,
            SensorMocap.Limb.LEFT_LEG, SensorMocap.Limb.RIGHT_LEG};

    private final Map<String, WebSensorNode> nodes = new LinkedHashMap<>();
    private String primaryId;
    private Phase phase = Phase.IDLE;
    private long collectStartMs;
    private long sessionZeroMs;
    private int nextId = 1;

    public synchronized WebSensorNode addNode(String name, long nowMs, boolean capAbs, boolean capRel,
                                              boolean capGyro, boolean capEuler) {
        if (nodes.size() >= MAX_NODES) return null;
        String id = "n" + (nextId++);
        WebSensorNode n = new WebSensorNode(id, nowMs);
        n.name = (name == null || name.trim().isEmpty()) ? "网页设备" : name.trim();
        n.capAbs = capAbs;
        n.capRel = capRel;
        n.capGyro = capGyro;
        n.capEuler = capEuler;
        SensorMocap.Limb fb = freeBone(null);
        n.bone = fb == null ? SensorMocap.Limb.RIGHT_ARM : fb;
        nodes.put(id, n);
        if (primaryId == null) primaryId = id;
        // 采集途中接入：从接入时刻起先做 2 秒校准，零点比会话零点晚
        if (phase != Phase.IDLE) {
            n.beginCollect(nowMs);
        }
        return n;
    }

    /** 显式移除节点（一般不用；断线走 {@link #markOffline} 保留数据）。 */
    public synchronized void removeNode(String id) {
        if (id == null) return;
        nodes.remove(id);
        if (id.equals(primaryId)) {
            primaryId = nodes.isEmpty() ? null : nodes.keySet().iterator().next();
        }
    }

    /** 连接断开：节点离线但保留已采数据（仍可参与本轮 build）；重连走 {@link #resumeNode}。 */
    public synchronized void markOffline(String id, long nowMs) {
        WebSensorNode n = nodes.get(id);
        if (n == null) return;
        n.disconnected = true;
        n.lastSeenMs = nowMs - WebSensorNode.OFFLINE_MS - 1;
    }

    /** 网页断线重连：沿用原节点（保留已采数据/骨骼/偏移），采集中途重连则重新校准。 */
    public synchronized WebSensorNode resumeNode(String id, long nowMs) {
        WebSensorNode n = nodes.get(id);
        if (n == null) return null;
        n.disconnected = false;
        n.lastSeenMs = nowMs;
        if (phase != Phase.IDLE && !n.recording && !n.calibrating) {
            n.beginCollect(nowMs);
        }
        return n;
    }

    public synchronized WebSensorNode node(String id) {
        return id == null ? null : nodes.get(id);
    }

    public synchronized List<WebSensorNode> nodes() {
        return new ArrayList<>(nodes.values());
    }

    public synchronized String primaryId() {
        return primaryId;
    }

    public synchronized Phase phase() {
        return phase;
    }

    public synchronized boolean collecting() {
        return phase != Phase.IDLE;
    }

    public synchronized long sessionZeroMs() {
        return sessionZeroMs;
    }

    public synchronized int onlineCount(long nowMs) {
        int n = 0;
        for (WebSensorNode x : nodes.values()) if (x.online(nowMs)) n++;
        return n;
    }

    public synchronized int totalFrames() {
        int s = 0;
        for (WebSensorNode x : nodes.values()) s += x.frames;
        return s;
    }

    public synchronized int totalSamples() {
        int s = 0;
        for (WebSensorNode x : nodes.values()) s += x.rv.size();
        return s;
    }

    /** 找一个没被占用的肢体；全满返回 null。 */
    private SensorMocap.Limb freeBone(String forNodeId) {
        for (SensorMocap.Limb l : ASSIGN_ORDER) {
            boolean used = false;
            for (WebSensorNode x : nodes.values()) {
                if (x.id.equals(forNodeId)) continue;
                if (x.bone == l) { used = true; break; }
            }
            if (!used) return l;
        }
        return null;
    }

    /**
     * 给节点改绑定骨骼：想绑的骨被别的节点占用时自动换到空闲骨；全满保持原骨；
     * 未知骨骼名（null）保持当前绑定不变。
     *
     * @return 实际生效的骨骼
     */
    public synchronized SensorMocap.Limb assignBone(String id, SensorMocap.Limb want) {
        WebSensorNode n = nodes.get(id);
        if (n == null) return want;
        SensorMocap.Limb target = want;
        if (target == null) {
            return n.bone;
        } else {
            boolean used = false;
            for (WebSensorNode x : nodes.values()) {
                if (!x.id.equals(id) && x.bone == target) { used = true; break; }
            }
            if (used) {
                SensorMocap.Limb fb = freeBone(id);
                if (fb != null) target = fb;
                else return n.bone;
            }
        }
        n.bone = target;
        return target;
    }

    public synchronized SensorMocap.Limb updateBind(String id, String boneName, boolean reversed) {
        SensorMocap.Limb want = WebSensorNode.limbOf(boneName);
        SensorMocap.Limb got = assignBone(id, want);
        WebSensorNode n = nodes.get(id);
        if (n != null) n.reversed = reversed;
        return got;
    }

    /**
     * 开始校准 + 采集：先清空所有节点上一轮数据，再让所有在线节点同时进入 2 秒校准窗口，
     * 会话零点 = now + 2 秒。
     *
     * @return 是否至少有一个在线节点
     */
    public synchronized boolean startCollect(long nowMs) {
        for (WebSensorNode n : nodes.values()) n.cancelCollect();
        boolean any = false;
        for (WebSensorNode n : nodes.values()) {
            if (!n.online(nowMs)) continue;
            n.beginCollect(nowMs);
            any = true;
        }
        if (!any) return false;
        collectStartMs = nowMs;
        sessionZeroMs = nowMs + WebSensorNode.CALIB_MS;
        phase = Phase.CALIBRATING;
        return true;
    }

    /** 停止本轮采集：所有节点停止记录（保留已采样本，不再追加），供随后的 {@link #build} 使用。 */
    public synchronized void stopCollect() {
        phase = Phase.IDLE;
        for (WebSensorNode n : nodes.values()) n.stopRecording();
    }

    /** 彻底放弃本轮数据。 */
    public synchronized void reset() {
        phase = Phase.IDLE;
        for (WebSensorNode n : nodes.values()) n.cancelCollect();
    }

    /** 旧签名（不带网页端时间戳）。 */
    public synchronized boolean onSample(String id, long hostMs, double[] q, double[] euler,
                                         double[] gyro, String src) {
        return onSample(id, hostMs, Double.NaN, q, euler, gyro, src);
    }

    public synchronized boolean onSample(String id, long hostMs, double ct, double[] q, double[] euler,
                                         double[] gyro, String src) {
        WebSensorNode n = nodes.get(id);
        if (n == null) return false;
        boolean ok = n.onSample(hostMs, ct, q, euler, gyro, src);
        advancePhase(hostMs);
        return ok;
    }

    /**
     * 定时兜底：收尾长时间卡在校准态的节点，并推进/回退会话阶段。
     * UI 每次刷新调用一次即可（纯逻辑，不依赖时钟）。
     */
    public synchronized void tick(long nowMs) {
        for (WebSensorNode n : nodes.values()) n.markCalibTimeout(nowMs);
        advancePhase(nowMs);
    }

    private void advancePhase(long nowMs) {
        if (phase == Phase.CALIBRATING) {
            boolean anyRec = false, anyCalib = false;
            for (WebSensorNode x : nodes.values()) {
                if (!x.online(nowMs) && !x.recording) continue;
                if (x.recording) anyRec = true;
                if (x.calibrating && x.online(nowMs)) anyCalib = true;
            }
            if (anyRec && !anyCalib) {
                phase = Phase.RECORDING;
                return;
            }
            // 没有任何在线节点还在校准/采集（全失败或全掉线）：回 IDLE，避免界面永久卡"校准中"
            if (!anyRec && !anyCalib) {
                boolean anyActive = false;
                for (WebSensorNode x : nodes.values()) {
                    if (x.online(nowMs) && (x.calibrating || x.recording)) { anyActive = true; break; }
                }
                if (!anyActive) phase = Phase.IDLE;
            }
        }
    }

    /**
     * 逐节点解算 + 按骨合并。单节点失败只记报告不中断；全部失败才抛异常。
     *
     * @param mode   当前玩法模式（null 按自由肢体）；主节点在 DIRECT 模式下走玩法解算
     * @param tolDeg RDP 容差（超高精度 0.02，普通 0.5）
     * @param hz     重采样频率（推荐 50）
     */
    public synchronized Result build(CaptureMode mode, double tolDeg, double hz) {
        if (mode == null) mode = CaptureMode.free();
        List<WebSensorNode> active = new ArrayList<>();
        // 停止后 recording=false，但已校准且有样本的节点仍要参与解算（stopCollect 保留数据）
        for (WebSensorNode n : nodes.values()) {
            if (n.q0 != null && n.rv.size() >= 2) active.add(n);
        }
        if (active.isEmpty()) {
            throw new IllegalArgumentException("没有采到姿态：先让设备静止 2 秒完成校准，再做动作");
        }
        if (primaryId != null) {
            for (int i = 0; i < active.size(); i++) {
                if (active.get(i).id.equals(primaryId)) {
                    WebSensorNode p = active.remove(i);
                    active.add(0, p);
                    break;
                }
            }
        }
        Map<String, List<KeyframeDecimator.Sample>> curves = new LinkedHashMap<>();
        Map<String, List<KeyframeDecimator.Sample>> positions = new LinkedHashMap<>();
        Map<String, List<KeyframeDecimator.Sample>> scales = new LinkedHashMap<>();
        List<NodeReport> reports = new ArrayList<>();
        double dur = 0;
        boolean first = true;
        String firstError = null;
        for (WebSensorNode n : active) {
            double shift = Math.max(0.0, (n.zeroMs - sessionZeroMs) / 1000.0);
            Map<String, List<KeyframeDecimator.Sample>> rc;
            Map<String, List<KeyframeDecimator.Sample>> rp = null;
            Map<String, List<KeyframeDecimator.Sample>> rs = null;
            int gaps = 0;
            double rate = 0, d = 0;
            try {
                boolean isPrimary = primaryId != null ? primaryId.equals(n.id) : first;
                if (isPrimary && mode.map == CaptureMode.Map.DIRECT) {
                    TargetedMocap.Result r = TargetedMocap.build(
                            mode, n.bone, n.reversed, n.q0, n.rv, n.gyro, tolDeg, hz);
                    rc = r.curves;
                    rp = r.positions;
                    rs = r.scales;
                    gaps = r.gaps;
                    rate = r.maxRateDegPerSec;
                    d = r.durationSec;
                } else {
                    SensorMocap.Result r = SensorMocap.build(
                            n.bone, n.reversed, n.q0, n.rv, n.gyro, tolDeg, hz);
                    rc = new LinkedHashMap<>();
                    rc.put(n.bone.bone, r.curve);
                    gaps = r.gaps;
                    rate = r.maxRateDegPerSec;
                    d = r.durationSec;
                }
            } catch (Throwable t) {
                // 单节点失败隔离：记报告，继续解其它节点
                String msg = t.getMessage() == null ? t.toString() : t.getMessage();
                if (firstError == null) firstError = n.name + "：" + msg;
                reports.add(new NodeReport(n, 0, 0, 0, shift, new ArrayList<String>(), msg, n.disconnected));
                continue;
            }
            first = false;
            List<String> added = new ArrayList<>();
            for (Map.Entry<String, List<KeyframeDecimator.Sample>> e : rc.entrySet()) {
                if (curves.containsKey(e.getKey())) continue;
                List<KeyframeDecimator.Sample> clean = clean(e.getValue());
                if (clean.isEmpty()) continue;
                curves.put(e.getKey(), shift(clean, shift));
                added.add(e.getKey());
            }
            if (rp != null) {
                for (Map.Entry<String, List<KeyframeDecimator.Sample>> e : rp.entrySet()) {
                    if (positions.containsKey(e.getKey())) continue;
                    List<KeyframeDecimator.Sample> clean = clean(e.getValue());
                    if (!clean.isEmpty()) positions.put(e.getKey(), shift(clean, shift));
                }
            }
            if (rs != null) {
                for (Map.Entry<String, List<KeyframeDecimator.Sample>> e : rs.entrySet()) {
                    if (scales.containsKey(e.getKey())) continue;
                    List<KeyframeDecimator.Sample> clean = clean(e.getValue());
                    if (!clean.isEmpty()) scales.put(e.getKey(), shift(clean, shift));
                }
            }
            dur = Math.max(dur, shift + d);
            reports.add(new NodeReport(n, gaps, d, rate, shift, added, null, n.disconnected));
        }
        if (curves.isEmpty()) {
            throw new IllegalArgumentException(firstError != null
                    ? ("全部节点解算失败：" + firstError)
                    : "解算结果为空：各节点绑定的骨骼与玩法模式冲突");
        }
        return new Result(curves, positions.isEmpty() ? null : positions,
                scales.isEmpty() ? null : scales, Math.max(0.05, dur), reports);
    }

    /** 合并前最后一道兜底：去掉非有限值、保证时间严格递增（重复时间保留后者）。 */
    static List<KeyframeDecimator.Sample> clean(List<KeyframeDecimator.Sample> in) {
        List<KeyframeDecimator.Sample> out = new ArrayList<>();
        if (in == null) return out;
        double lastT = -1e18;
        for (KeyframeDecimator.Sample s : in) {
            if (s == null || s.e == null || s.e.length < 3) continue;
            if (Double.isNaN(s.t) || Double.isInfinite(s.t) || s.t <= lastT) continue;
            if (!finite3(s.e)) continue;
            out.add(s);
            lastT = s.t;
        }
        return out;
    }

    private static boolean finite3(double[] e) {
        for (int i = 0; i < 3; i++) {
            if (Double.isNaN(e[i]) || Double.isInfinite(e[i])) return false;
        }
        return true;
    }

    private static List<KeyframeDecimator.Sample> shift(List<KeyframeDecimator.Sample> in, double dt) {
        if (in == null) return null;
        if (dt == 0) return in;
        List<KeyframeDecimator.Sample> out = new ArrayList<>(in.size());
        for (KeyframeDecimator.Sample s : in) {
            out.add(new KeyframeDecimator.Sample(s.t + dt, s.e.clone(),
                    s.pre == null ? null : s.pre.clone(), s.lerp));
        }
        return out;
    }
}
