package com.mineways.mocap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 网页子传感器链路回归：欧拉→四元数、节点 2 秒校准、多节点按骨合并、
 * 晚接入节点时间偏移、骨骼互斥分配、DIRECT 玩法模式走 TargetedMocap。
 */
public class WebSensorTest {

    private static double[] qx(double deg) {
        double h = Math.toRadians(deg) / 2;
        return new double[]{Math.cos(h), Math.sin(h), 0, 0};
    }

    private static double[] qz(double deg) {
        double h = Math.toRadians(deg) / 2;
        return new double[]{Math.cos(h), 0, 0, Math.sin(h)};
    }

    private static double[] qy(double deg) {
        double h = Math.toRadians(deg) / 2;
        return new double[]{Math.cos(h), 0, Math.sin(h), 0};
    }

    private static void assertQuat(double[] want, double[] got) {
        double dot = Math.abs(want[0] * got[0] + want[1] * got[1] + want[2] * got[2] + want[3] * got[3]);
        assertEquals("四元数应一致", 1.0, dot, 1e-6);
    }

    private static Vec3 dir(double[] e) {
        double[] m = EulerBedrock.toMatrix(e[0], e[1], e[2]);
        return Vec3.norm(EulerBedrock.apply(m, new Vec3(0, -1, 0)));
    }

    private static void feedStatic(WebSensorSession s, String id, long from, long to) {
        for (long t = from; t <= to; t += 20) {
            s.onSample(id, t, new double[]{1, 0, 0, 0}, null, null, "abs");
        }
    }

    private static void feedTurn(WebSensorSession s, String id, long from, long to, double fromDeg, double toDeg) {
        int n = (int) ((to - from) / 20);
        for (int i = 0; i <= n; i++) {
            double u = n == 0 ? 1 : i / (double) n;
            s.onSample(id, from + i * 20L, qx(fromDeg + (toDeg - fromDeg) * u), null, null, "abs");
        }
    }

    // ------------------------------------------------------------ 欧拉 → 四元数

    @Test
    public void eulerToQuatMatchesAxisRotations() {
        assertQuat(new double[]{1, 0, 0, 0}, WebSensorNode.eulerToQuat(0, 0, 0));
        assertQuat(qz(90), WebSensorNode.eulerToQuat(90, 0, 0));
        assertQuat(qx(90), WebSensorNode.eulerToQuat(0, 90, 0));
        assertQuat(qy(90), WebSensorNode.eulerToQuat(0, 0, 90));
        // 组合：qz(30)*qx(40)*qy(50)
        double[] want = SensorMocap.mul(SensorMocap.mul(qz(30), qx(40)), qy(50));
        assertQuat(want, WebSensorNode.eulerToQuat(30, 40, 50));
    }

    @Test
    public void eulerSampleEqualsQuatSample() {
        WebSensorSession a = new WebSensorSession();
        WebSensorSession b = new WebSensorSession();
        String na = a.addNode("A", 0, true, false, false, true).id;
        String nb = b.addNode("B", 0, true, false, false, true).id;
        a.startCollect(0);
        b.startCollect(0);
        for (long t = 0; t <= 2000; t += 20) {
            a.onSample(na, t, new double[]{1, 0, 0, 0}, null, null, "abs");
            b.onSample(nb, t, null, new double[]{0, 0, 0}, null, "eo");
        }
        for (long t = 2020; t <= 2600; t += 20) {
            double deg = (t - 2000) * 0.2;
            a.onSample(na, t, qx(deg), null, null, "abs");
            b.onSample(nb, t, null, new double[]{0, deg, 0}, null, "eo");
        }
        WebSensorSession.Result ra = a.build(CaptureMode.free(), 0.5, 50);
        WebSensorSession.Result rb = b.build(CaptureMode.free(), 0.5, 50);
        Vec3 da = dir(ra.curves.get("rightArm").get(ra.curves.get("rightArm").size() - 1).e);
        Vec3 db = dir(rb.curves.get("rightArm").get(rb.curves.get("rightArm").size() - 1).e);
        assertEquals("四元数与欧拉两条输入应解出同一方向", 1.0,
                Math.abs(da.x * db.x + da.y * db.y + da.z * db.z), 1e-3);
    }

    // ------------------------------------------------------------ 节点校准与单骨解算

    @Test
    public void nodeCalibratesInTwoSecondsAndProducesCurve() {
        WebSensorSession s = new WebSensorSession();
        WebSensorNode n = s.addNode("旧手机", 0, true, false, true, true);
        assertEquals(SensorMocap.Limb.RIGHT_ARM, n.bone);
        assertTrue(s.startCollect(0));
        assertEquals(WebSensorSession.Phase.CALIBRATING, s.phase());
        assertEquals(2000, s.sessionZeroMs());

        // 静止 2 秒（带一个任意初始朝向：手机斜着绑）
        double[] q0 = SensorMocap.mul(qz(30), qx(40));
        for (long t = 0; t <= 2000; t += 20) {
            s.onSample(n.id, t, q0, null, null, "abs");
        }
        assertFalse("校准结束后应进入采集", n.calibrating);
        assertTrue(n.recording);
        assertNotNull(n.q0);
        assertEquals(2000, n.zeroMs);
        assertEquals(WebSensorSession.Phase.RECORDING, s.phase());

        // 绕设备 X 轴转 90°
        for (long t = 2020; t <= 2800; t += 20) {
            double deg = (t - 2000) / 8.0;
            s.onSample(n.id, t, SensorMocap.mul(q0, qx(deg)), null, null, "abs");
        }
        WebSensorSession.Result r = s.build(CaptureMode.free(), 0.5, 50);
        assertNotNull(r.curves.get("rightArm"));
        List<KeyframeDecimator.Sample> c = r.curves.get("rightArm");
        assertTrue(c.size() >= 2);
        Vec3 first = dir(c.get(0).e);
        Vec3 last = dir(c.get(c.size() - 1).e);
        assertEquals("起始应朝下", -1.0, first.y, 0.05);
        assertTrue("转 90° 后方向应明显变化", Math.abs(last.y + 1.0) > 0.3);
        assertEquals(1, r.reports.size());
        assertTrue(r.reports.get(0).summary().contains("右臂"));
    }

    @Test
    public void badSamplesAreIgnored() {
        WebSensorSession s = new WebSensorSession();
        WebSensorNode n = s.addNode("设备", 0, true, false, false, false);
        s.startCollect(0);
        assertFalse(s.onSample(n.id, 20, new double[]{Double.NaN, 0, 0, 0}, null, null, "abs"));
        assertFalse(s.onSample(n.id, 40, new double[]{1, 2}, null, null, "abs"));
        assertTrue(n.badFrames >= 2);
    }

    // ------------------------------------------------------------ 多节点合并

    @Test
    public void twoNodesDriveTwoLimbsTogether() {
        WebSensorSession s = new WebSensorSession();
        WebSensorNode a = s.addNode("右臂手机", 0, true, false, true, true);
        WebSensorNode b = s.addNode("左臂手表", 0, true, false, false, true);
        assertEquals(SensorMocap.Limb.RIGHT_ARM, a.bone);
        assertEquals(SensorMocap.Limb.LEFT_ARM, b.bone);
        assertTrue(s.startCollect(0));

        for (long t = 0; t <= 2000; t += 20) {
            s.onSample(a.id, t, new double[]{1, 0, 0, 0}, null, null, "abs");
            s.onSample(b.id, t, new double[]{1, 0, 0, 0}, null, null, "abs");
        }
        // 右臂 +90°，左臂 -90°
        feedTurn(s, a.id, 2020, 2800, 0, 90);
        for (long t = 2020; t <= 2800; t += 20) {
            double deg = -(t - 2000) / 8.0;
            s.onSample(b.id, t, qx(deg), null, null, "abs");
        }
        WebSensorSession.Result r = s.build(CaptureMode.free(), 0.5, 50);
        assertNotNull(r.curves.get("rightArm"));
        assertNotNull(r.curves.get("leftArm"));
        assertEquals(2, r.curves.size());
        assertEquals(2, r.reports.size());
        List<KeyframeDecimator.Sample> ca = r.curves.get("rightArm");
        List<KeyframeDecimator.Sample> cb = r.curves.get("leftArm");
        Vec3 da = dir(ca.get(ca.size() - 1).e);
        Vec3 db = dir(cb.get(cb.size() - 1).e);
        assertTrue("两侧应向相反方向偏转", da.z * db.z < -0.2 || da.x * db.x < -0.2);
        assertEquals(0.0, ca.get(0).t, 1e-6);
        assertEquals(0.0, cb.get(0).t, 1e-6);
    }

    @Test
    public void lateJoiningNodeIsShiftedOnSessionTimeline() {
        WebSensorSession s = new WebSensorSession();
        WebSensorNode a = s.addNode("A", 0, true, false, false, false);
        s.startCollect(0);
        feedStatic(s, a.id, 0, 2000);
        assertEquals(WebSensorSession.Phase.RECORDING, s.phase());
        feedTurn(s, a.id, 2020, 5000, 0, 90);

        // 采集途中接入：从 2000ms 起自己校准 2 秒（零点 4000ms）
        WebSensorNode b = s.addNode("B", 2000, true, false, false, false);
        assertTrue(b.calibrating);
        for (long t = 2000; t <= 4000; t += 20) {
            s.onSample(b.id, t, new double[]{1, 0, 0, 0}, null, null, "abs");
        }
        assertTrue(b.recording);
        assertEquals(4000, b.zeroMs);
        for (long t = 4020; t <= 5000; t += 20) {
            double deg = (t - 4000) / 10.0;
            s.onSample(b.id, t, qx(deg), null, null, "abs");
        }
        WebSensorSession.Result r = s.build(CaptureMode.free(), 0.5, 50);
        assertNotNull(r.curves.get("rightArm"));
        assertNotNull(r.curves.get("leftArm"));
        List<KeyframeDecimator.Sample> cb = r.curves.get("leftArm");
        assertEquals("晚 2 秒接入的节点曲线应平移 2 秒", 2.0, cb.get(0).t, 0.1);
        assertEquals(3.0, r.durationSec, 0.15);
        assertEquals(0.0, r.curves.get("rightArm").get(0).t, 1e-6);
    }

    @Test
    public void boneAssignmentAvoidsCollisions() {
        WebSensorSession s = new WebSensorSession();
        WebSensorNode a = s.addNode("A", 0, true, false, false, false);
        WebSensorNode b = s.addNode("B", 0, true, false, false, false);
        assertEquals(SensorMocap.Limb.RIGHT_ARM, a.bone);
        assertEquals(SensorMocap.Limb.LEFT_ARM, b.bone);
        // B 想绑 rightArm：被 A 占用 → 保持/换到空闲骨
        SensorMocap.Limb got = s.assignBone(b.id, SensorMocap.Limb.RIGHT_ARM);
        assertTrue(got != SensorMocap.Limb.RIGHT_ARM);
        assertTrue(got != a.bone);
        // B 换到右腿（空闲）
        assertEquals(SensorMocap.Limb.RIGHT_LEG, s.updateBind(b.id, "rightLeg", true));
        assertTrue(b.reversed);
        // 未知骨骼名不改变当前绑定
        assertEquals(SensorMocap.Limb.RIGHT_LEG, s.updateBind(b.id, "tail", false));
    }

    @Test
    public void removingPrimaryPromotesNextNode() {
        WebSensorSession s = new WebSensorSession();
        WebSensorNode a = s.addNode("A", 0, true, false, false, false);
        WebSensorNode b = s.addNode("B", 0, true, false, false, false);
        assertEquals(a.id, s.primaryId());
        s.removeNode(a.id);
        assertEquals(b.id, s.primaryId());
        assertEquals(1, s.nodes().size());
    }

    // ------------------------------------------------------------ DIRECT 玩法模式

    @Test
    public void directModePrimaryUsesTargetedMocapAndOthersJoinByLimb() {
        WebSensorSession s = new WebSensorSession();
        WebSensorNode a = s.addNode("主手机", 0, true, false, false, false);
        WebSensorNode b = s.addNode("副手", 0, true, false, false, false);
        s.assignBone(b.id, SensorMocap.Limb.LEFT_LEG);
        s.startCollect(0);
        for (long t = 0; t <= 2000; t += 20) {
            s.onSample(a.id, t, new double[]{1, 0, 0, 0}, null, null, "abs");
            s.onSample(b.id, t, new double[]{1, 0, 0, 0}, null, null, "abs");
        }
        feedTurn(s, a.id, 2020, 2800, 0, 60);
        feedTurn(s, b.id, 2020, 2800, 0, 45);
        WebSensorSession.Result r = s.build(CaptureMode.byKey("sword_attack"), 0.5, 50);
        assertTrue("DIRECT 主节点应产出 rightArm", r.curves.containsKey("rightArm"));
        assertTrue("其它节点按肢体并入", r.curves.containsKey("leftLeg"));
        assertNotNull(r.reports.get(0).summary());
        // 主节点排第一
        assertEquals(a.id, r.reports.get(0).id);
    }

    @Test
    public void buildWithoutSamplesThrows() {
        WebSensorSession s = new WebSensorSession();
        s.addNode("A", 0, true, false, false, false);
        boolean threw = false;
        try {
            s.build(CaptureMode.free(), 0.5, 50);
        } catch (IllegalArgumentException e) {
            threw = true;
        }
        assertTrue(threw);
    }

    @Test
    public void protocolMessagesRoundTripThroughMiniJson() {
        String msg = "{\"t\":\"s\",\"ct\":123.4,\"q\":[1,0,0,0],\"g\":[0.1,-0.2,0.3],\"src\":\"abs\"}";
        Object o = MiniJson.parse(msg);
        assertTrue(o instanceof Map);
        @SuppressWarnings("unchecked")
        Map<String, Object> m = (Map<String, Object>) o;
        assertEquals("s", m.get("t"));
        assertEquals(4, ((List<?>) m.get("q")).size());
        String back = MiniJson.write(m, false);
        assertTrue(back.contains("\"t\":\"s\""));
        assertTrue(back.contains("\"q\""));
    }

    @Test
    public void nodeCapsAndOffline() {
        WebSensorNode n = new WebSensorNode("n1", 1000);
        n.capAbs = true;
        n.capGyro = true;
        assertTrue(n.capsText().contains("绝对方向"));
        assertTrue(n.online(1000 + WebSensorNode.OFFLINE_MS));
        assertFalse(n.online(1000 + WebSensorNode.OFFLINE_MS + 1));
    }

    // ------------------------------------------------------------ 稳定性与兜底

    @Test
    public void rejectsBadQuaternionAndWildGyro() {
        WebSensorSession s = new WebSensorSession();
        WebSensorNode n = s.addNode("设备", 0, true, false, true, false);
        s.startCollect(0);
        assertFalse(s.onSample(n.id, 20, new double[]{0, 0, 0, 0}, null, null, "abs"));
        assertFalse(s.onSample(n.id, 40, new double[]{0.1, 0, 0, 0}, null, null, "abs"));
        assertFalse(s.onSample(n.id, 60, new double[]{Double.NaN, 0, 0, 0}, null, null, "abs"));
        assertTrue(n.badFrames >= 3);
        // 陀螺超量程丢弃，但姿态仍接收
        assertTrue(s.onSample(n.id, 80, new double[]{1, 0, 0, 0}, null, new double[]{100, 0, 0}, "abs"));
        assertEquals(0, n.gyroFrames);
        assertEquals(1, n.badGyro);
        assertTrue(s.onSample(n.id, 100, new double[]{1, 0, 0, 0}, null, new double[]{0.5, 0, 0}, "abs"));
        assertEquals(1, n.gyroFrames);
    }

    @Test
    public void dropsDuplicateTimestamps() {
        WebSensorSession s = new WebSensorSession();
        WebSensorNode n = s.addNode("设备", 0, true, false, false, false);
        s.startCollect(0);
        assertTrue(s.onSample(n.id, 100, new double[]{1, 0, 0, 0}, null, null, "abs"));
        assertFalse("1ms 内重复到达应丢弃", s.onSample(n.id, 101, new double[]{1, 0, 0, 0}, null, null, "abs"));
        assertEquals(1, n.dupFrames);
        assertTrue(s.onSample(n.id, 120, new double[]{1, 0, 0, 0}, null, null, "abs"));
        assertEquals(1, n.dupFrames);
    }

    @Test
    public void calibrationJitterIsDetected() {
        WebSensorSession s = new WebSensorSession();
        WebSensorNode n = s.addNode("抖动设备", 0, true, false, false, false);
        s.startCollect(0);
        for (long t = 0; t <= 2000; t += 20) {
            double deg = ((t / 20) % 2 == 0) ? 25 : -25;
            s.onSample(n.id, t, qx(deg), null, null, "abs");
        }
        assertTrue(n.recording);
        assertTrue("校准期间大幅晃动应被标记", n.calibUnstable);
        assertTrue(n.calibJitterDeg > 15);
    }

    @Test
    public void calibrationTimeoutCompletesOrFailsCleanly() {
        // 低帧率但样本 >=2：宽限后仍可完成标定
        WebSensorSession s = new WebSensorSession();
        WebSensorNode n = s.addNode("低帧率设备", 0, true, false, false, false);
        s.startCollect(0);
        s.onSample(n.id, 100, new double[]{1, 0, 0, 0}, null, null, "abs");
        s.onSample(n.id, 1100, new double[]{1, 0, 0, 0}, null, null, "abs");
        assertTrue(n.calibrating);
        s.onSample(n.id, 3200, new double[]{1, 0, 0, 0}, null, null, "abs");
        assertFalse(n.calibrating);
        assertTrue(n.recording);
        assertNotNull(n.q0);
        assertEquals(2000, n.zeroMs);

        // 只有一个样本：tick 超时后标失败，会话不卡在校准态
        WebSensorSession s2 = new WebSensorSession();
        WebSensorNode n2 = s2.addNode("哑设备", 0, true, false, false, false);
        s2.startCollect(0);
        s2.onSample(n2.id, 100, new double[]{1, 0, 0, 0}, null, null, "abs");
        s2.tick(7000);
        assertTrue(n2.calibFailed);
        assertFalse(n2.calibrating);
        assertEquals(WebSensorSession.Phase.IDLE, s2.phase());
    }

    @Test
    public void tickFinishesStuckCalibration() {
        WebSensorSession s = new WebSensorSession();
        WebSensorNode n = s.addNode("卡住设备", 0, true, false, false, false);
        s.startCollect(0);
        s.onSample(n.id, 100, new double[]{1, 0, 0, 0}, null, null, "abs");
        s.onSample(n.id, 500, new double[]{1, 0, 0, 0}, null, null, "abs");
        assertEquals(WebSensorSession.Phase.CALIBRATING, s.phase());
        s.tick(6000);
        assertFalse(n.calibrating);
        assertTrue(n.recording);
        assertNotNull(n.q0);
        assertEquals(WebSensorSession.Phase.RECORDING, s.phase());
    }

    @Test
    public void stopCollectStopsAppendingButKeepsSamples() {
        WebSensorSession s = new WebSensorSession();
        WebSensorNode a = s.addNode("A", 0, true, false, false, false);
        s.startCollect(0);
        feedStatic(s, a.id, 0, 2000);
        feedTurn(s, a.id, 2020, 2600, 0, 60);
        int before = a.rv.size();
        assertTrue(before >= 2);
        s.stopCollect();
        assertFalse("停止后节点不应继续记录", a.recording);
        assertEquals(WebSensorSession.Phase.IDLE, s.phase());
        // 停止后子设备仍可能继续发样本（网页不会立刻停）：不得再追加进时间轴，否则动画越变越长
        feedTurn(s, a.id, 2620, 3600, 60, 120);
        assertEquals("停止后样本数不应增长", before, a.rv.size());
        WebSensorSession.Result r = s.build(CaptureMode.free(), 0.5, 50);
        assertNotNull(r.curves.get("rightArm"));
        assertTrue(r.reports.get(0).summary().contains("右臂"));
        // 重新采集：清空上一轮，重新校准
        assertTrue(s.startCollect(4000));
        assertEquals(0, a.rv.size());
        assertTrue(a.calibrating);
    }

    @Test
    public void offlineNodeKeepsSamplesForBuild() {
        WebSensorSession s = new WebSensorSession();
        WebSensorNode a = s.addNode("A", 0, true, false, false, false);
        s.startCollect(0);
        feedStatic(s, a.id, 0, 2000);
        feedTurn(s, a.id, 2020, 2800, 0, 60);
        s.stopCollect();
        s.markOffline(a.id, 3000);
        assertFalse(a.online(3000));
        assertTrue(a.disconnected);
        WebSensorSession.Result r = s.build(CaptureMode.free(), 0.5, 50);
        assertNotNull(r.curves.get("rightArm"));
        assertTrue(r.reports.get(0).offline);
        assertTrue(r.reports.get(0).summary().contains("断开"));
    }

    @Test
    public void resumeNodeReusesSameIdBoneAndSamples() {
        WebSensorSession s = new WebSensorSession();
        WebSensorNode a = s.addNode("A", 0, true, false, false, false);
        s.startCollect(0);
        feedStatic(s, a.id, 0, 2000);
        feedTurn(s, a.id, 2020, 2600, 0, 45);
        int samples = a.rv.size();
        s.markOffline(a.id, 3000);
        WebSensorNode again = s.resumeNode(a.id, 4000);
        assertNotNull(again);
        assertEquals(a.id, again.id);
        assertFalse(again.disconnected);
        assertEquals(samples, again.rv.size());
        assertEquals(a.bone, again.bone);
    }

    @Test
    public void failedNodeIsIsolatedInBuild() {
        WebSensorSession s = new WebSensorSession();
        WebSensorNode a = s.addNode("正常", 0, true, false, false, false);
        WebSensorNode b = s.addNode("坏数据", 0, true, false, false, false);
        s.startCollect(0);
        for (long t = 0; t <= 2000; t += 20) {
            s.onSample(a.id, t, new double[]{1, 0, 0, 0}, null, null, "abs");
            s.onSample(b.id, t, new double[]{1, 0, 0, 0}, null, null, "abs");
        }
        feedTurn(s, a.id, 2020, 2800, 0, 60);
        // B 只有两帧（间隔 10ms）：解算时长不足会抛异常
        s.onSample(b.id, 2020, new double[]{1, 0, 0, 0}, null, null, "abs");
        s.onSample(b.id, 2030, new double[]{1, 0, 0, 0}, null, null, "abs");
        WebSensorSession.Result r = s.build(CaptureMode.free(), 0.5, 50);
        assertNotNull(r.curves.get("rightArm"));
        assertFalse(r.curves.containsKey("leftArm"));
        assertEquals(1, r.failedNodes());
        assertNotNull(r.reports.get(1).error);
        assertTrue(r.reports.get(1).summary().contains("解算失败"));
    }

    @Test
    public void sampleTimeUsesHostArrivalAndIgnoresClockOffset() {
        WebSensorSession s = new WebSensorSession();
        WebSensorNode n = s.addNode("时钟修正", 0, true, false, false, false);
        s.startCollect(0);
        for (long t = 0; t <= 2000; t += 20) {
            s.onSample(n.id, t, new double[]{1, 0, 0, 0}, null, null, "abs");
        }
        // 即使 offset 估计有偏差（ct 与到达时间差 500ms），样本时间也必须按主机到达时间走，
        // 否则采集途中 offset 重估会让时间轴跳变。
        n.hasOffset = true;
        n.offsetMs = 100;
        s.onSample(n.id, 3000, 2500, qx(30), null, null, "abs");
        SensorMocap.Rv last = n.rv.get(n.rv.size() - 1);
        assertEquals(1000.0, last.tMs, 1.0);
    }

    @Test
    public void outOfOrderArrivalIsForcedMonotonic() {
        WebSensorSession s = new WebSensorSession();
        WebSensorNode n = s.addNode("乱序", 0, true, false, false, false);
        s.startCollect(0);
        for (long t = 0; t <= 2000; t += 20) {
            s.onSample(n.id, t, new double[]{1, 0, 0, 0}, null, null, "abs");
        }
        s.onSample(n.id, 2100, qx(10), null, null, "abs");
        s.onSample(n.id, 2080, qx(20), null, null, "abs"); // 到达时间回退
        s.onSample(n.id, 2140, qx(30), null, null, "abs");
        for (int i = 1; i < n.rv.size(); i++) {
            assertTrue("样本时间必须严格递增", n.rv.get(i).tMs > n.rv.get(i - 1).tMs);
        }
    }

    @Test
    public void cleanDropsBadSamples() {
        List<KeyframeDecimator.Sample> in = new ArrayList<>();
        in.add(new KeyframeDecimator.Sample(0.0, new double[]{1, 2, 3}));
        in.add(new KeyframeDecimator.Sample(0.0, new double[]{4, 5, 6}));
        in.add(new KeyframeDecimator.Sample(0.5, new double[]{Double.NaN, 0, 0}));
        in.add(new KeyframeDecimator.Sample(1.0, new double[]{7, 8, 9}));
        List<KeyframeDecimator.Sample> out = WebSensorSession.clean(in);
        assertEquals(2, out.size());
        assertEquals(1.0, out.get(1).t, 1e-9);
    }

    @Test
    public void sessionCapsNodeCount() {
        WebSensorSession s = new WebSensorSession();
        for (int i = 0; i < WebSensorSession.MAX_NODES; i++) {
            assertNotNull(s.addNode("n" + i, 0, true, false, false, false));
        }
        assertEquals(null, s.addNode("overflow", 0, true, false, false, false));
    }
}
