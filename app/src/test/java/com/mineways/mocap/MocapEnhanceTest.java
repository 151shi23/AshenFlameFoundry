package com.mineways.mocap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 动作捕捉增强项单测：三节指骨、躯干/脚部、遮挡补全、滑步抑制、表情、自定义骨架、
 * 关键帧编辑/镜像/循环/根位移、撤销、叠加、裁剪、bbmodel、BVH 预览、GIF 编码。
 */
public class MocapEnhanceTest {

    // ------------------------------------------------------------ 采集读数

    @Test
    public void liveMetricsReportsAnglesAndVisibility() {
        SyntheticMocap.Result r = SyntheticMocap.generate(SyntheticMocap.idle(), 7L);
        Pose33 p = r.clip.frames.get(0);
        LiveMetrics.Info info = LiveMetrics.compute(p, r.clip.imgW, r.clip.imgH);
        assertTrue("合成姿态应有足够可见关键点，实际 " + info.visibleCount, info.visibleCount >= 12);
        assertTrue("肘角应在 0~180", info.elbowL >= 0 && info.elbowL <= 180);
        assertTrue(info.visArmL >= 0 && info.visArmL <= 1);
        assertTrue(info.text.contains("角度"));
        assertTrue(info.text.contains("可见度"));
    }

    // ------------------------------------------------------------ 手指三节

    private static Pose33 withHands(Pose33 src) {
        Pose33 q = new Pose33();
        q.tMs = src.tMs;
        System.arraycopy(src.x, 0, q.x, 0, 33);
        System.arraycopy(src.y, 0, q.y, 0, 33);
        System.arraycopy(src.z, 0, q.z, 0, 33);
        System.arraycopy(src.vis, 0, q.vis, 0, 33);
        System.arraycopy(src.pres, 0, q.pres, 0, 33);
        double[][] pts = {
                {0.50, 0.56}, {0.47, 0.53}, {0.455, 0.51}, {0.445, 0.49}, {0.435, 0.47},
                {0.49, 0.50}, {0.49, 0.47}, {0.49, 0.45}, {0.49, 0.43},
                {0.50, 0.50}, {0.50, 0.47}, {0.50, 0.45}, {0.50, 0.43},
                {0.51, 0.50}, {0.51, 0.47}, {0.51, 0.45}, {0.51, 0.43},
                {0.52, 0.51}, {0.52, 0.48}, {0.52, 0.46}, {0.52, 0.44}};
        for (int h = 0; h < 2; h++) {
            for (int i = 0; i < 21; i++) {
                q.handX[h][i] = pts[i][0];
                q.handY[h][i] = pts[i][1];
                q.handZ[h][i] = 0;
                q.handVis[h][i] = 1;
            }
            q.handSeen[h] = true;
        }
        return q;
    }

    /** 给合成帧补上脚后跟 / 脚尖（MediaPipe 29~32 点）：合成数据默认不含这四点。 */
    private static Pose33 withFeet(Pose33 src) {
        Pose33 q = new Pose33();
        q.tMs = src.tMs;
        System.arraycopy(src.x, 0, q.x, 0, 33);
        System.arraycopy(src.y, 0, q.y, 0, 33);
        System.arraycopy(src.z, 0, q.z, 0, 33);
        System.arraycopy(src.vis, 0, q.vis, 0, 33);
        System.arraycopy(src.pres, 0, q.pres, 0, 33);
        for (int h = 0; h < 2; h++) {
            System.arraycopy(src.handX[h], 0, q.handX[h], 0, 21);
            System.arraycopy(src.handY[h], 0, q.handY[h], 0, 21);
            System.arraycopy(src.handZ[h], 0, q.handZ[h], 0, 21);
            System.arraycopy(src.handVis[h], 0, q.handVis[h], 0, 21);
            q.handSeen[h] = src.handSeen[h];
        }
        int[] ankle = {Pose33.L_ANKLE, Pose33.R_ANKLE};
        for (int h = 0; h < 2; h++) {
            double ax = src.x[ankle[h]], ay = src.y[ankle[h]];
            int heel = h == 0 ? 29 : 30, tip = h == 0 ? 31 : 32;
            q.x[heel] = ax - 0.008; q.y[heel] = ay + 0.018; q.z[heel] = 0; q.vis[heel] = 1;
            q.x[tip] = ax + 0.012; q.y[tip] = ay + 0.040; q.z[tip] = 0; q.vis[tip] = 1;
        }
        return q;
    }

    @Test
    public void handSolverProducesThreeSegmentsPerFinger() {
        SyntheticMocap.Result r = SyntheticMocap.generate(SyntheticMocap.idle(), 3L);
        MocapIO.Clip clip = r.clip;
        List<Pose33> frames = new ArrayList<Pose33>();
        for (Pose33 p : clip.frames) frames.add(withHands(p));
        PoseSolver solver = new PoseSolver(RigDefaults.vanilla(), clip.imgW, clip.imgH);
        List<PoseSolver.Frame> solved = solver.solveClip(frames);
        HandSolver.Result hr = solver.solveHand(frames.get(0), solved.get(0), true);
        assertNotNull(hr);
        assertEquals("每手五指各有三节", 15, hr.segments.size());
        assertEquals(5, hr.fingers.size());
        assertNotNull(hr.segments.get("Index1"));
        assertNotNull(hr.segments.get("Index2"));
        assertNotNull(hr.segments.get("Index3"));
        // 近端 = 旧 fingers 的值
        assertTrue(hr.segments.get("Index1") == hr.fingers.get("Index"));
    }

    // ------------------------------------------------------------ 骨架与自定义

    @Test
    public void fullRigHasTorsoFeetFingers3AndFace() {
        RigConfig rig = RigDefaults.full(true, true, true, true, true);
        assertTrue(rig.byKind("body").animated);
        assertNotNull(rig.byName("leftFoot"));
        assertNotNull(rig.byName("rightToe"));
        assertNotNull(rig.byName("leftIndex1"));
        assertNotNull(rig.byName("leftIndex3"));
        assertNotNull(rig.byName("rightPinky2"));
        assertNotNull(rig.byName("leftEye"));
        assertNotNull(rig.byName("mouth"));
        RigConfig legacy = RigDefaults.full(false, false, true, false, false);
        assertNotNull(legacy.byName("leftIndex"));
        assertNull(legacy.byName("leftIndex1"));
        assertNull(legacy.byName("leftFoot"));
        assertFalse(legacy.byKind("body").animated);
    }

    @Test
    public void customRigRoundTrip() {
        RigConfig rc = RigConfig.fromJson(RigDefaults.TEMPLATE_JSON);
        assertEquals("my-rig", rc.rigName);
        assertEquals(6, rc.bones.size());
        RigConfig again = RigConfig.fromJson(rc.toJson());
        assertEquals(rc.rigName, again.rigName);
        assertEquals(rc.bones.size(), again.bones.size());
        assertEquals(rc.byName("head").parent, again.byName("head").parent);
    }

    // ------------------------------------------------------------ 脚部 / 滑步

    @Test
    public void slipSuppressedWhenBothFeetPlanted() {
        double[][] raw = {{0, 0}, {1, 0}, {2, 0}, {3, 0}, {4, 0}};
        boolean[] swing = {false, false, true, false, false};
        double[][] out = FootIK.suppressSlip(raw, swing);
        assertEquals(0, out[0][0], 1e-9);
        assertEquals("双支撑冻结", 0, out[1][0], 1e-9);
        assertEquals("迈步放行", 2, out[2][0], 1e-9);
        assertEquals("与上一帧摆动相邻放行", 3, out[3][0], 1e-9);
        assertEquals("双支撑再次冻结", 3, out[4][0], 1e-9);
    }

    @Test
    public void footBonesSolvedAndSlipSuppressionInPipeline() throws Exception {
        SyntheticMocap.Result r = SyntheticMocap.generate(SyntheticMocap.walk(), 11L);
        List<Pose33> withFeetFrames = new ArrayList<Pose33>();
        for (Pose33 p : r.clip.frames) withFeetFrames.add(withFeet(p));
        r.clip.frames.clear();
        r.clip.frames.addAll(withFeetFrames);
        RigConfig rig = RigDefaults.full(true, true, false, false, false);
        Main.Options opt = new Main.Options();
        opt.rootMotion = true;
        opt.torso = true;
        opt.feet = true;
        opt.heightScale = 1.0;
        File out = File.createTempFile("mocap_enh_", ".animation.json");
        out.deleteOnExit();
        Main.PipelineOut po = Main.pipeline(r.clip, rig, "animation.mocap4mc.enh", true,
                out.getAbsolutePath(), null, 0.5, opt);
        assertNotNull("躯干旋转应写出 body", po.keyframes.get("body"));
        assertNotNull("脚部应写出 leftFoot", po.keyframes.get("leftFoot"));
        assertNotNull("脚趾应写出 rightToe", po.keyframes.get("rightToe"));
        assertNotNull("根位移应有 body.position", po.positions);
        assertNotNull(po.positions.get("body"));
        AnimJson.Clip clip = AnimJson.read(out.getAbsolutePath());
        assertTrue(clip.bones.containsKey("body"));
        assertTrue(clip.positions.containsKey("body"));
    }

    // ------------------------------------------------------------ 遮挡补全

    @Test
    public void occludedArmMirrorsOppositeLimb() {
        SyntheticMocap.Result r = SyntheticMocap.generate(SyntheticMocap.wave(), 5L);
        MocapIO.Clip c = new MocapIO.Clip();
        c.imgW = r.clip.imgW;
        c.imgH = r.clip.imgH;
        for (Pose33 p : r.clip.frames) {
            Pose33 q = new Pose33();
            q.tMs = p.tMs;
            System.arraycopy(p.x, 0, q.x, 0, 33);
            System.arraycopy(p.y, 0, q.y, 0, 33);
            System.arraycopy(p.z, 0, q.z, 0, 33);
            System.arraycopy(p.vis, 0, q.vis, 0, 33);
            // 左臂肘/腕不可见（肩仍可见，躯干基才能成立）
            q.vis[Pose33.L_ELBOW] = 0;
            q.vis[Pose33.L_WRIST] = 0;
            c.frames.add(q);
        }
        List<PoseSolver.Frame> frames = new PoseSolver(RigDefaults.vanilla(), c.imgW, c.imgH).solveClip(c.frames);
        int inferred = 0;
        for (PoseSolver.Frame f : frames) if (f.inferred.contains("leftArm")) inferred++;
        assertTrue("左臂被遮挡时应走镜像补全", inferred > frames.size() / 2);
    }

    // ------------------------------------------------------------ 表情

    @Test
    public void expressionTrackHasBlinkAndMouth() {
        SyntheticMocap.Result r = SyntheticMocap.generate(SyntheticMocap.idle(), 9L);
        List<PoseSolver.Frame> frames = new PoseSolver(RigDefaults.vanilla(), r.clip.imgW, r.clip.imgH)
                .solveClip(r.clip.frames);
        Map<String, List<KeyframeDecimator.Sample>> sc = ExpressionTrack.build(frames, 3.6);
        assertNotNull(sc.get("leftEye"));
        assertNotNull(sc.get("rightEye"));
        assertNotNull(sc.get("mouth"));
        assertTrue(ExpressionTrack.blinking(0.0));
        assertFalse(ExpressionTrack.blinking(1.0));
        // 眨眼时 y 缩到 EYE_CLOSED
        assertEquals(ExpressionTrack.EYE_CLOSED, sc.get("leftEye").get(0).e[1], 1e-6);
    }

    // ------------------------------------------------------------ 动画编辑增强

    private static AnimJson.Clip sampleClip() {
        AnimJson.Clip c = new AnimJson.Clip();
        c.name = "animation.test";
        c.loop = Boolean.TRUE;
        c.length = 1.0;
        List<KeyframeDecimator.Sample> head = new ArrayList<KeyframeDecimator.Sample>();
        head.add(new KeyframeDecimator.Sample(0, new double[]{10, 0, 0}));
        head.add(new KeyframeDecimator.Sample(1.0, new double[]{20, 5, 0}));
        c.bones.put("head", head);
        List<KeyframeDecimator.Sample> la = new ArrayList<KeyframeDecimator.Sample>();
        la.add(new KeyframeDecimator.Sample(0, new double[]{0, 0, 30}));
        la.add(new KeyframeDecimator.Sample(0.5, new double[]{10, 20, 30}));
        c.bones.put("leftArm", la);
        List<KeyframeDecimator.Sample> pos = new ArrayList<KeyframeDecimator.Sample>();
        pos.add(new KeyframeDecimator.Sample(0, new double[]{0, 0, 0}));
        pos.add(new KeyframeDecimator.Sample(1.0, new double[]{2, 4, -1}));
        c.positions.put("body", pos);
        return c;
    }

    @Test
    public void jsonRoundTripAndKeyframeCrud() throws Exception {
        AnimJson.Clip c = sampleClip();
        AnimJson.Clip back = AnimJson.readJson(AnimJson.toJson(c));
        assertEquals(c.length, back.length, 1e-6);
        assertEquals(2, AnimJson.keyList(back, "head").size());
        AnimJson.setKey(back, "head", 0.5, new double[]{15, 0, 0});
        assertEquals(3, AnimJson.keyList(back, "head").size());
        assertTrue(AnimJson.deleteKey(back, "head", 0.5, 0.01));
        assertEquals(2, AnimJson.keyList(back, "head").size());
        assertFalse(AnimJson.deleteKey(back, "head", 0.77, 0.01));
    }

    @Test
    public void mirrorSwapsSidesAndFlipsSigns() {
        AnimJson.Clip c = sampleClip();
        AnimJson.Clip m = AnimJson.mirror(c);
        assertTrue(m.bones.containsKey("rightArm"));
        assertFalse(m.bones.containsKey("leftArm"));
        double[] e = m.bones.get("rightArm").get(1).e;
        assertEquals(10, e[0], 1e-9);
        assertEquals(-20, e[1], 1e-9);
        assertEquals(-30, e[2], 1e-9);
        double[] p = m.positions.get("body").get(1).e;
        assertEquals(-2, p[0], 1e-9);
        assertEquals(4, p[1], 1e-9);
        assertEquals(-1, p[2], 1e-9);
    }

    @Test
    public void copyPasteBoneShiftsTime() {
        AnimJson.Clip c = sampleClip();
        List<KeyframeDecimator.Sample> src = AnimJson.copyBone(c, "head");
        assertNotNull(src);
        int n = AnimJson.pasteBone(c, "rightArm", src, 0.25, false);
        assertEquals(2, n);
        assertEquals(0.25, c.bones.get("rightArm").get(0).t, 1e-9);
        assertEquals(1.25, c.length, 1e-6);
    }

    @Test
    public void loopAlignMakesEndEqualStart() {
        AnimJson.Clip c = sampleClip();
        int n = AnimJson.loopAlign(c);
        assertTrue(n >= 3);
        for (Map<String, List<KeyframeDecimator.Sample>> map
                : new Map[]{c.bones, c.positions, c.scales}) {
            for (List<KeyframeDecimator.Sample> l : map.values()) {
                if (l == null || l.isEmpty()) continue;
                KeyframeDecimator.Sample first = l.get(0), last = l.get(l.size() - 1);
                assertEquals(c.length, last.t, 1e-6);
                for (int k = 0; k < 3; k++) assertEquals(first.e[k], last.e[k], 1e-9);
            }
        }
    }

    @Test
    public void rootMotionClearScaleOffset() {
        AnimJson.Clip c = sampleClip();
        AnimJson.scaleRoot(c, 2.0);
        assertEquals(4, c.positions.get("body").get(1).e[0], 1e-9);
        AnimJson.offsetRoot(c, 0, 1, 0);
        assertEquals(9, c.positions.get("body").get(1).e[1], 1e-9);
        assertTrue(AnimJson.clearRoot(c));
        assertNull(c.positions.get("body"));
        assertFalse(AnimJson.clearRoot(c));
    }

    @Test
    public void undoRedoStack() {
        UndoStack st = new UndoStack(5);
        st.push("A");
        st.push("B");
        assertTrue(st.canUndo());
        assertEquals("B", st.undo("C"));
        assertEquals("A", st.undo("B"));
        assertNull(st.undo("A"));
        assertTrue(st.canRedo());
        assertEquals("B", st.redo("A"));
        assertEquals("C", st.redo("B"));
    }

    @Test
    public void trimEditorClipKeepsRanges() {
        AnimJson.Clip c = sampleClip();
        double[][] rs = TrimEditor.parseRanges("0.2-0.7", c.length);
        TrimEditor.Plan plan = TrimEditor.trimClip(c, rs);
        assertEquals(0.5, c.length, 1e-9);
        assertEquals(0.5, plan.newLen[0], 1e-9);
        for (List<KeyframeDecimator.Sample> l : c.bones.values()) {
            for (KeyframeDecimator.Sample s : l) {
                assertTrue(s.t >= -1e-9 && s.t <= c.length + 1e-9);
            }
        }
    }

    @Test
    public void additiveComposeClipsSumsRotations() {
        AnimJson.Clip a = sampleClip();
        AnimJson.Clip b = sampleClip();
        for (KeyframeDecimator.Sample s : b.bones.get("head")) s.e[0] = 5;
        AnimJson.Clip out = AdditiveComposer.composeClips(a, b, 1.0);
        assertEquals(15, out.bones.get("head").get(0).e[0], 1e-6);
        AnimJson.Clip half = AdditiveComposer.composeClips(a, b, 0.5);
        assertEquals(12.5, half.bones.get("head").get(0).e[0], 1e-6);
    }

    // ------------------------------------------------------------ 导出

    @Test
    public void bbmodelExportAndApplyToLocalModel() throws Exception {
        AnimJson.Clip c = sampleClip();
        String json = BbmodelExporter.export(c, RigDefaults.vanilla(), "test_model");
        @SuppressWarnings("unchecked")
        Map<String, Object> root = (Map<String, Object>) MiniJson.parse(json);
        assertNotNull(root.get("elements"));
        assertNotNull(root.get("outliner"));
        List<?> anims = (List<?>) root.get("animations");
        assertEquals(1, anims.size());
        // 应用到一份空模型：追加；再应用同名：替换不重复
        String model = "{\"meta\":{\"format_version\":\"4.10\",\"model_format\":\"bedrock\"},\"name\":\"m\",\"elements\":[],\"outliner\":[],\"animations\":[]}";
        String once = BbmodelExporter.applyToModel(model, c, "animation.test");
        String twice = BbmodelExporter.applyToModel(once, c, "animation.test");
        @SuppressWarnings("unchecked")
        Map<String, Object> r2 = (Map<String, Object>) MiniJson.parse(twice);
        assertEquals(1, ((List<?>) r2.get("animations")).size());
    }

    @Test
    public void bvhTextRoundTripIntoPreviewClip() {
        AnimJson.Clip c = sampleClip();
        String bvh = BvhReader.writeText(c);
        AnimJson.Clip back = BvhReader.read(bvh);
        assertNotNull(back.bones.get("head"));
        assertNotNull(back.bones.get("leftArm"));
        assertNotNull(back.positions.get("body"));
        assertEquals(1.0, back.length, 0.05);
    }

    @Test
    public void gifEncoderWritesValidContainer() {
        GifEncoder enc = new GifEncoder(16, 16, 7);
        int[] px = new int[16 * 16];
        for (int i = 0; i < px.length; i++) px[i] = (i % 2 == 0) ? 0xFFFFFFFF : 0xFF000000;
        enc.addFrame(px);
        enc.addFrame(px);
        byte[] out = enc.toBytes();
        assertEquals(2, enc.frameCount());
        assertEquals('G', out[0]);
        assertEquals('I', out[1]);
        assertEquals('F', out[2]);
        assertEquals(0x3B, out[out.length - 1] & 0xFF);
        String s = new String(out, java.nio.charset.StandardCharsets.ISO_8859_1);
        assertTrue(s.contains("NETSCAPE2.0"));
    }

    @Test
    public void pipelineWithAllEnhancementsProducesValidAnimation() throws Exception {
        SyntheticMocap.Result r = SyntheticMocap.generate(SyntheticMocap.walk(), 21L);
        MocapIO.Clip clip = r.clip;
        List<Pose33> withHandsFrames = new ArrayList<Pose33>();
        for (Pose33 p : clip.frames) withHandsFrames.add(withHands(withFeet(p)));
        clip.frames.clear();
        clip.frames.addAll(withHandsFrames);
        RigConfig rig = RigDefaults.full(true, true, true, true, true);
        Main.Options opt = new Main.Options();
        opt.rootMotion = true;
        opt.fingers = true;
        opt.ultra = false;
        opt.smooth = true;
        opt.overridePose = true;
        opt.torso = true;
        opt.feet = true;
        opt.fingers3 = true;
        opt.expression = true;
        opt.heightScale = 1.1;
        File out = File.createTempFile("mocap_all_", ".animation.json");
        out.deleteOnExit();
        Main.PipelineOut po = Main.pipeline(clip, rig, "animation.mocap4mc.all", true,
                out.getAbsolutePath(), null, 0.5, opt);
        assertTrue(po.handFrames > 0);
        assertNotNull(po.scales);
        AnimCheck.Result chk = AnimCheck.check(out.getAbsolutePath(), "animation.mocap4mc.all");
        assertTrue("生成文件应通过规范自检：" + chk.message, chk.ok);
        AnimJson.Clip read = AnimJson.read(out.getAbsolutePath());
        assertTrue(read.bones.containsKey("leftIndex1"));
        assertTrue(read.bones.containsKey("leftIndex3"));
        assertTrue(read.scales.containsKey("leftEye"));
        assertTrue(read.bones.containsKey("leftFoot"));
        assertTrue(read.bones.containsKey("body"));
        assertTrue(read.positions.containsKey("body"));
    }
}
