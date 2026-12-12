package com.mineways.mocap;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 针对性动捕解算：在 {@link SensorMocap} 的基础上，把手机姿态按
 * {@link CaptureMode} 映射到主骨 + 联动骨 + 副手脚本。
 *
 * <p>DIRECT 模式：相对四元数 → 设备轴映射（X→-X、Y→+Z、Z→+Y，即「屏幕朝上、顶端朝前」
 * 时手机长轴就是武器指向）→ Bedrock 的 ZYX 欧拉 → 逐通道 One-Euro → 中值 → RDP。
 *
 * <p>LIMB 模式：直接复用原肢体方向拟合结果，只补基准角与联动。
 */
public final class TargetedMocap {

    private TargetedMocap() {}

    public static final class Result {
        public final Map<String, List<KeyframeDecimator.Sample>> curves;
        /** 位移通道（物品飞出等）；没有则为 null。 */
        public final Map<String, List<KeyframeDecimator.Sample>> positions;
        /** 缩放通道（拿出 / 收起物品）；没有则为 null。 */
        public final Map<String, List<KeyframeDecimator.Sample>> scales;
        public final double durationSec;
        public final int gaps;
        public final double maxRateDegPerSec;
        public final double hz;
        public final String bone;

        Result(Map<String, List<KeyframeDecimator.Sample>> curves,
               Map<String, List<KeyframeDecimator.Sample>> positions,
               Map<String, List<KeyframeDecimator.Sample>> scales,
               double durationSec, int gaps, double maxRateDegPerSec, double hz, String bone) {
            this.curves = curves;
            this.positions = positions;
            this.scales = scales;
            this.durationSec = durationSec;
            this.gaps = gaps;
            this.maxRateDegPerSec = maxRateDegPerSec;
            this.hz = hz;
            this.bone = bone;
        }
    }

    /** 一次解算产出的三层通道。 */
    private static final class Layers {
        final Map<String, List<KeyframeDecimator.Sample>> rot;
        final Map<String, List<KeyframeDecimator.Sample>> pos;
        final Map<String, List<KeyframeDecimator.Sample>> scale;

        Layers(Map<String, List<KeyframeDecimator.Sample>> rot,
               Map<String, List<KeyframeDecimator.Sample>> pos,
               Map<String, List<KeyframeDecimator.Sample>> scale) {
            this.rot = rot;
            this.pos = pos;
            this.scale = scale;
        }
    }

    /** 设备轴 → 模型轴：手机 X→-X、Y→+Z、Z→+Y（行主序）。 */
    private static final double[] DEV2MODEL = {-1, 0, 0, 0, 0, 1, 0, 1, 0};
    /** 倒装：再绕设备 X 轴转 180°。 */
    private static final double[] DEV2MODEL_REV = {1, 0, 0, 0, 0, -1, 0, -1, 0};

    public static Result build(CaptureMode mode, SensorMocap.Limb limb, boolean reversed,
                               double[] q0, List<SensorMocap.Rv> rv, List<SensorMocap.Gyro> gyro,
                               double tolDeg, double hz) {
        if (mode.map == CaptureMode.Map.LIMB) {
            return buildLimb(mode, limb, reversed, q0, rv, gyro, tolDeg, hz);
        }
        return buildDirect(mode, reversed, q0, rv, gyro, tolDeg, hz);
    }

    // ------------------------------------------------------------ 肢体路径

    private static Result buildLimb(CaptureMode mode, SensorMocap.Limb limb, boolean reversed,
                                    double[] q0, List<SensorMocap.Rv> rv, List<SensorMocap.Gyro> gyro,
                                    double tolDeg, double hz) {
        SensorMocap.Result r = SensorMocap.build(limb, reversed, q0, rv, gyro, tolDeg, hz);
        List<KeyframeDecimator.Sample> primary = new ArrayList<KeyframeDecimator.Sample>();
        for (KeyframeDecimator.Sample s : r.curve) {
            double[] e = new double[3];
            for (int k = 0; k < 3; k++) e[k] = mode.rest[k] + s.e[k];
            primary.add(new KeyframeDecimator.Sample(s.t, e, s.pre, s.lerp));
        }
        Layers layers = compose(mode, limb.bone, primary, r.durationSec);
        return new Result(layers.rot, layers.pos, layers.scale,
                r.durationSec, r.gaps, r.maxRateDegPerSec, r.hz, limb.bone);
    }

    // ------------------------------------------------------------ 直接姿态路径

    private static Result buildDirect(CaptureMode mode, boolean reversed, double[] q0,
                                      List<SensorMocap.Rv> rv, List<SensorMocap.Gyro> gyro,
                                      double tolDeg, double hz) {
        if (rv == null || rv.size() < 2) {
            throw new IllegalArgumentException("姿态采样太少（至少 2 帧），无法生成动画");
        }
        List<SensorMocap.Rv> fused = SensorMocap.fuse(rv, gyro);
        if (fused.size() < 2) {
            throw new IllegalArgumentException("融合后姿态采样太少");
        }
        double t0 = fused.get(0).tMs;
        double t1 = fused.get(fused.size() - 1).tMs;
        if (t1 - t0 < 120) {
            throw new IllegalArgumentException("采集时长太短（不足 0.12 秒）");
        }
        double step = 1000.0 / Math.max(10.0, Math.min(200.0, hz));
        double[] map = reversed ? DEV2MODEL_REV : DEV2MODEL;

        OneEuro fx = OneEuro.poseDefault();
        OneEuro fy = OneEuro.poseDefault();
        OneEuro fz = OneEuro.poseDefault();

        List<PoseSolver.Frame> frames = new ArrayList<PoseSolver.Frame>();
        int gaps = 0;
        boolean inGap = false;
        double gapStart = 0;
        double[] lastE = null;
        int i = 0;
        for (double t = t0; t <= t1 + 1e-6; t += step) {
            while (i < fused.size() - 2 && fused.get(i + 1).tMs <= t) {
                i++;
            }
            SensorMocap.Rv a = fused.get(i);
            SensorMocap.Rv b = fused.get(Math.min(i + 1, fused.size() - 1));
            double[] e;
            if (b.tMs - a.tMs > 150.0) {
                if (t >= b.tMs - 1e-6) {
                    inGap = false;
                    e = eulerOf(map, q0, b);
                } else {
                    double miss = t - (inGap ? gapStart : (gapStart = a.tMs));
                    if (!inGap) {
                        inGap = true;
                        gaps++;
                    }
                    e = lastE == null ? eulerOf(map, q0, a) : new double[]{lastE[0], lastE[1], lastE[2]};
                    if (miss > 250) {
                        double k = Math.min(1.0, (miss - 250) / 400.0);
                        for (int c = 0; c < 3; c++) e[c] = e[c] * (1 - k);
                    }
                }
            } else {
                inGap = false;
                double span = Math.max(1e-6, b.tMs - a.tMs);
                double u = clamp((t - a.tMs) / span, 0, 1);
                double[] q = SensorMocap.slerp(
                        new double[]{a.w, a.x, a.y, a.z},
                        new double[]{b.w, b.x, b.y, b.z}, u);
                e = eulerOfQ(map, q0, q);
            }
            // 角度连续化（避免 ±180 跳变）后再滤波
            if (lastE != null) {
                for (int c = 0; c < 3; c++) {
                    while (e[c] - lastE[c] > 180) e[c] -= 360;
                    while (e[c] - lastE[c] < -180) e[c] += 360;
                }
            }
            lastE = e;
            double[] sm = new double[3];
            sm[0] = fx.filter(t / 1000.0, e[0]);
            sm[1] = fy.filter(t / 1000.0, e[1]);
            sm[2] = fz.filter(t / 1000.0, e[2]);
            PoseSolver.Frame f = new PoseSolver.Frame();
            f.tMs = t - t0;
            f.rotDeg.put(mode.bone, sm);
            frames.add(f);
        }
        if (frames.size() < 2) {
            throw new IllegalArgumentException("解算帧数不足");
        }
        PoseSolver.unwrapAngles(frames);
        PoseSolver.median5(frames);

        List<KeyframeDecimator.Sample> raw = new ArrayList<KeyframeDecimator.Sample>();
        for (PoseSolver.Frame f : frames) {
            double[] e = f.rotDeg.get(mode.bone);
            double[] v = new double[3];
            for (int c = 0; c < 3; c++) v[c] = mode.rest[c] + e[c] * mode.gain[c];
            raw.add(new KeyframeDecimator.Sample(f.tMs / 1000.0, v));
        }
        List<KeyframeDecimator.Sample> primary = KeyframeDecimator.decimate(raw, tolDeg);
        double dur = (t1 - t0) / 1000.0;
        Layers layers = compose(mode, mode.bone, primary, dur);
        return new Result(layers.rot, layers.pos, layers.scale,
                dur, gaps, maxRate(fused), 1000.0 / step, mode.bone);
    }

    // ------------------------------------------------------------ 组骨

    private static Layers compose(
            CaptureMode mode, String primaryBone, List<KeyframeDecimator.Sample> primary, double dur) {
        List<KeyframeDecimator.Sample> work = new ArrayList<KeyframeDecimator.Sample>(primary.size());
        for (KeyframeDecimator.Sample s : primary) {
            work.add(new KeyframeDecimator.Sample(s.t, new double[]{s.e[0], s.e[1], s.e[2]}, s.pre, s.lerp));
        }
        String offBone = offBone(primaryBone);

        // 换弹 / 拿出 / 收起 / 投掷：副手或主手走脚本；后坐：主骨加回弹
        List<KeyframeDecimator.Sample> script = null;
        if (mode.ghost == CaptureMode.Ghost.RELOAD) {
            script = script(GhostKind.RELOAD, dur, mode.offRest);
        } else if (mode.ghost == CaptureMode.Ghost.DRAW || mode.ghost == CaptureMode.Ghost.THROW
                || mode.ghost == CaptureMode.Ghost.PUT_AWAY) {
            GhostKind kind = mode.ghost == CaptureMode.Ghost.DRAW ? GhostKind.DRAW
                    : mode.ghost == CaptureMode.Ghost.THROW ? GhostKind.THROW : GhostKind.PUT_AWAY;
            script = script(kind, dur, mode.offRest);
        }
        if (mode.ghost == CaptureMode.Ghost.RECOIL) {
            double uc = peakU(work);
            for (KeyframeDecimator.Sample s : work) {
                double k = kick(s.t / Math.max(1e-6, dur), uc);
                s.e[0] -= 14.0 * k;
                s.e[2] += 3.0 * k;
            }
        }

        Map<String, List<KeyframeDecimator.Sample>> out =
                new LinkedHashMap<String, List<KeyframeDecimator.Sample>>();
        out.put(primaryBone, work);
        String scriptBone = scriptBone(primaryBone);
        for (RigConfig.Bone b : RigDefaults.vanilla().bones) {
            if (!b.animated && !"body".equals(b.name)) continue;
            if (b.name.equals(primaryBone)) continue;
            if (script != null && b.name.equals(scriptBone)) {
                out.put(b.name, script);
            } else if ("body".equals(b.name)) {
                out.put(b.name, couple(work, mode.bodyX, mode.bodyY, dur));
            } else if ("head".equals(b.name)) {
                out.put(b.name, couple(work, mode.headX, mode.headY, dur));
            } else if (b.name.equals(offBone)) {
                if (mode.ghost == CaptureMode.Ghost.SUPPORT) {
                    out.put(b.name, support(work, mode.offRest, dur));
                } else {
                    out.put(b.name, constant(mode.offRest, dur));
                }
            } else {
                out.put(b.name, constant(new double[]{0, 0, 0}, dur));
            }
        }
        // 主骨不在原版骨架上（item）：补一根右臂承载脚本，避免模型上没人动
        if (script != null && !out.containsKey(scriptBone)) {
            out.put(scriptBone, script);
        }

        // 手机模拟的是「角色手里的物品」：拿出/收起用缩放表示出现/消失，
        // 丢出则在出手后用位移让物品离开手心。
        Map<String, List<KeyframeDecimator.Sample>> pos = null;
        Map<String, List<KeyframeDecimator.Sample>> scale = null;
        if ("item".equals(primaryBone)) {
            if ("item_take_out".equals(mode.key)) {
                scale = new LinkedHashMap<String, List<KeyframeDecimator.Sample>>();
                scale.put("item", new ArrayList<KeyframeDecimator.Sample>(java.util.Arrays.asList(
                        new KeyframeDecimator.Sample(0, new double[]{0, 0, 0}),
                        new KeyframeDecimator.Sample(dur * 0.22, new double[]{0, 0, 0}),
                        new KeyframeDecimator.Sample(dur * 0.45, new double[]{1, 1, 1}))));
            } else if ("item_put_away".equals(mode.key)) {
                scale = new LinkedHashMap<String, List<KeyframeDecimator.Sample>>();
                scale.put("item", new ArrayList<KeyframeDecimator.Sample>(java.util.Arrays.asList(
                        new KeyframeDecimator.Sample(0, new double[]{1, 1, 1}),
                        new KeyframeDecimator.Sample(dur * 0.70, new double[]{1, 1, 1}),
                        new KeyframeDecimator.Sample(dur * 0.92, new double[]{0, 0, 0}))));
            } else if ("item_throw".equals(mode.key)) {
                pos = new LinkedHashMap<String, List<KeyframeDecimator.Sample>>();
                // 出手后向角色前方（模型 -Z）+ 斜上飞出
                pos.put("item", new ArrayList<KeyframeDecimator.Sample>(java.util.Arrays.asList(
                        new KeyframeDecimator.Sample(0, new double[]{0, 0, 0}),
                        new KeyframeDecimator.Sample(dur * 0.60, new double[]{0, 0, 0}),
                        new KeyframeDecimator.Sample(dur * 0.78, new double[]{0, 4, -10}),
                        new KeyframeDecimator.Sample(dur, new double[]{0, 2, -26}))));
            }
        }
        return new Layers(out, pos, scale);
    }

    private static String offBone(String primary) {
        if ("leftArm".equals(primary)) return "rightArm";
        return "leftArm";
    }

    /** 手机=物品 / 躯干时，脚本动作给右手；其余模式脚本给副手。 */
    private static String scriptBone(String primary) {
        if ("item".equals(primary) || "body".equals(primary)) return "rightArm";
        return offBone(primary);
    }

    private static List<KeyframeDecimator.Sample> constant(double[] v, double dur) {
        List<KeyframeDecimator.Sample> l = new ArrayList<KeyframeDecimator.Sample>();
        l.add(new KeyframeDecimator.Sample(0, new double[]{v[0], v[1], v[2]}));
        l.add(new KeyframeDecimator.Sample(Math.max(0.05, dur), new double[]{v[0], v[1], v[2]}));
        return l;
    }

    /** 身体 / 头：按比例跟随主骨。 */
    private static List<KeyframeDecimator.Sample> couple(
            List<KeyframeDecimator.Sample> primary, double gx, double gy, double dur) {
        List<KeyframeDecimator.Sample> l = new ArrayList<KeyframeDecimator.Sample>(primary.size());
        for (KeyframeDecimator.Sample s : primary) {
            l.add(new KeyframeDecimator.Sample(s.t, new double[]{s.e[0] * gx, s.e[1] * gy, 0}));
        }
        return l;
    }

    /** 副手托举：基准角 + 少量跟随。 */
    private static List<KeyframeDecimator.Sample> support(
            List<KeyframeDecimator.Sample> primary, double[] rest, double dur) {
        List<KeyframeDecimator.Sample> l = new ArrayList<KeyframeDecimator.Sample>();
        for (KeyframeDecimator.Sample s : primary) {
            l.add(new KeyframeDecimator.Sample(s.t,
                    new double[]{rest[0] + s.e[0] * 0.06, rest[1] + s.e[1] * 0.04, rest[2]}));
        }
        return l;
    }

    // ------------------------------------------------------------ 脚本动作

    private enum GhostKind { DRAW, THROW, RELOAD, PUT_AWAY }

    private static List<KeyframeDecimator.Sample> script(GhostKind kind, double dur, double[] rest) {
        double[] tx, tvx, tz, tvz;
        if (kind == GhostKind.THROW) {
            tx = new double[]{0, 0.22, 0.50, 0.66, 0.82, 1.0};
            tvx = new double[]{0, 24, -42, -52, -34, 0};
            tz = new double[]{0, 1.0};
            tvz = new double[]{0, 0};
        } else if (kind == GhostKind.DRAW) {
            tx = new double[]{0, 0.25, 0.60, 0.85, 1.0};
            tvx = new double[]{0, -30, -52, -44, -40};
            tz = new double[]{0, 1.0};
            tvz = new double[]{0, 0};
        } else if (kind == GhostKind.PUT_AWAY) {
            tx = new double[]{0, 0.30, 0.72, 1.0};
            tvx = new double[]{-40, -46, -12, 0};
            tz = new double[]{0, 0.55, 1.0};
            tvz = new double[]{0, 10, 0};
        } else {
            tx = new double[]{0, 0.16, 0.42, 0.60, 0.76, 1.0};
            tvx = new double[]{0, 26, 30, 4, 22, 0};
            tz = new double[]{0, 0.18, 0.42, 0.58, 0.74, 1.0};
            tvz = new double[]{0, 16, 18, 2, 12, 0};
        }
        List<KeyframeDecimator.Sample> l = new ArrayList<KeyframeDecimator.Sample>();
        double step = 1.0 / 20.0;
        for (double u = 0; u <= 1.0 + 1e-9; u += step) {
            double x = rest[0] + lerpKey(tx, tvx, u);
            double z = rest[2] + lerpKey(tz, tvz, u);
            l.add(new KeyframeDecimator.Sample(u * dur, new double[]{x, rest[1], z}));
        }
        return KeyframeDecimator.decimate(l, 0.5);
    }

    private static double lerpKey(double[] ts, double[] vs, double u) {
        if (u <= ts[0]) return vs[0];
        for (int i = 1; i < ts.length; i++) {
            if (u <= ts[i]) {
                double f = (u - ts[i - 1]) / Math.max(1e-9, ts[i] - ts[i - 1]);
                return vs[i - 1] + (vs[i] - vs[i - 1]) * f;
            }
        }
        return vs[vs.length - 1];
    }

    /** 最快时刻（归一化 0~1），后坐力打在这里。 */
    private static double peakU(List<KeyframeDecimator.Sample> l) {
        double best = 0, bu = 0.6;
        for (int i = 1; i < l.size(); i++) {
            double dt = Math.max(1e-6, l.get(i).t - l.get(i - 1).t);
            double d = 0;
            for (int c = 0; c < 3; c++) {
                d += Math.abs(l.get(i).e[c] - l.get(i - 1).e[c]);
            }
            double rate = d / dt;
            if (rate > best) {
                best = rate;
                bu = l.get(i).t;
            }
        }
        double dur = Math.max(1e-6, l.get(l.size() - 1).t);
        return clamp(bu / dur, 0.05, 0.95);
    }

    private static double kick(double u, double uc) {
        double d = (u - uc) / 0.06;
        return Math.exp(-d * d);
    }

    // ------------------------------------------------------------ 数学

    private static double[] eulerOf(double[] map, double[] q0, SensorMocap.Rv r) {
        return eulerOfQ(map, q0, new double[]{r.w, r.x, r.y, r.z});
    }

    private static double[] eulerOfQ(double[] map, double[] q0, double[] q) {
        double[] rel = SensorMocap.mul(SensorMocap.conj(SensorMocap.norm(q0)), SensorMocap.norm(q));
        double[] rd = quatToMatrix(rel);
        double[] mr = mul(map, mul(rd, transpose(map)));
        return eulerZYX(mr);
    }

    private static double[] quatToMatrix(double[] q) {
        double w = q[0], x = q[1], y = q[2], z = q[3];
        return new double[]{
                1 - 2 * (y * y + z * z), 2 * (x * y - w * z), 2 * (x * z + w * y),
                2 * (x * y + w * z), 1 - 2 * (x * x + z * z), 2 * (y * z - w * x),
                2 * (x * z - w * y), 2 * (y * z + w * x), 1 - 2 * (x * x + y * y)};
    }

    private static double[] mul(double[] a, double[] b) {
        double[] c = new double[9];
        for (int r = 0; r < 3; r++) {
            for (int k = 0; k < 3; k++) {
                double s = 0;
                for (int j = 0; j < 3; j++) s += a[r * 3 + j] * b[j * 3 + k];
                c[r * 3 + k] = s;
            }
        }
        return c;
    }

    private static double[] transpose(double[] m) {
        return new double[]{m[0], m[3], m[6], m[1], m[4], m[7], m[2], m[5], m[8]};
    }

    /** R = Rz·Ry·Rx → (x, y, z) 度（EulerBedrock.toMatrix 的逆）。 */
    private static double[] eulerZYX(double[] m) {
        double sy = clamp(-m[6], -1, 1);
        double y = Math.asin(sy);
        double x, z;
        if (Math.abs(sy) > 0.999999) {
            x = Math.atan2(-m[5], m[4]);
            z = 0;
        } else {
            x = Math.atan2(m[7], m[8]);
            z = Math.atan2(m[3], m[0]);
        }
        return new double[]{Math.toDegrees(x), Math.toDegrees(y), Math.toDegrees(z)};
    }

    private static double maxRate(List<SensorMocap.Rv> fused) {
        double max = 0;
        for (int i = 1; i < fused.size(); i++) {
            double dt = (fused.get(i).tMs - fused.get(i - 1).tMs) / 1000.0;
            if (dt <= 1e-4) continue;
            SensorMocap.Rv a = fused.get(i - 1), b = fused.get(i);
            double d = Math.abs(SensorMocap.dot(new double[]{a.w, a.x, a.y, a.z},
                    new double[]{b.w, b.x, b.y, b.z}));
            double ang = 2 * Math.acos(clamp(d, -1, 1));
            max = Math.max(max, Math.toDegrees(ang) / dt);
        }
        return max;
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
