package com.mineways.mocap;

/**
 * 内置骨架配置：MC 原版人模（Bedrock 骨骼名）。
 *
 * <p>body 是 passive（不动画），真正输出的恰好 5 根：head / leftArm / rightArm / leftLeg / rightLeg
 * —— 与 Blockbench、Bedrock animation controller、GeckoLib additive 都能直接对骨骼名叠加。
 *
 * <p>增强版骨架按需追加（都由 {@link #full} 组合）：
 * <ul>
 *   <li>躯干主动：body 可动（躯干三轴旋转）；</li>
 *   <li>脚部：leftFoot/rightFoot + leftToe/rightToe（脚底朝向与脚趾俯仰）；</li>
 *   <li>手指三节：每手 leftHand + 15 根指骨（leftThumb1..3 / leftIndex1..3 …）；</li>
 *   <li>表情：leftEye/rightEye/mouth（scale 通道，程序化眨眼/嘴型）。</li>
 * </ul>
 *
 * <p>pivot 只用于姿态快照（{@code writeSnapshots}）与 .bbmodel 导出，不参与解算；
 * 这里给的是 Bedrock 玩家模型的常规像素枢轴。
 */
public final class RigDefaults {

    private RigDefaults() {}

    public static final String VANILLA_JSON =
            "{"
            + "\"rig_name\":\"vanilla\","
            + "\"skeleton_torso_len_m\":0.45,"
            + "\"bones\":["
            + "{\"name\":\"body\",\"kind\":\"body\",\"pivot\":[0,24,0],\"animated\":false},"
            + "{\"name\":\"head\",\"kind\":\"head\",\"pivot\":[0,24,0],\"animated\":true},"
            + "{\"name\":\"leftArm\",\"kind\":\"armL\",\"pivot\":[5,22,0],\"animated\":true},"
            + "{\"name\":\"rightArm\",\"kind\":\"armR\",\"pivot\":[-5,22,0],\"animated\":true},"
            + "{\"name\":\"leftLeg\",\"kind\":\"legL\",\"pivot\":[2,12,0],\"animated\":true},"
            + "{\"name\":\"rightLeg\",\"kind\":\"legR\",\"pivot\":[-2,12,0],\"animated\":true}"
            + "]"
            + "}";

    /** 自定义骨架模板（用户复制后改骨名/枢轴/父骨即可导入）。 */
    public static final String TEMPLATE_JSON =
            "{\"rig_name\":\"my-rig\",\"skeleton_torso_len_m\":0.45,\"bones\":["
            + "{\"name\":\"body\",\"kind\":\"body\",\"pivot\":[0,24,0],\"animated\":true,\"parent\":null,\"length\":12},"
            + "{\"name\":\"head\",\"kind\":\"head\",\"pivot\":[0,24,0],\"animated\":true,\"parent\":\"body\",\"length\":8},"
            + "{\"name\":\"leftArm\",\"kind\":\"armL\",\"pivot\":[5,22,0],\"animated\":true,\"parent\":\"body\",\"length\":12},"
            + "{\"name\":\"rightArm\",\"kind\":\"armR\",\"pivot\":[-5,22,0],\"animated\":true,\"parent\":\"body\",\"length\":12},"
            + "{\"name\":\"leftLeg\",\"kind\":\"legL\",\"pivot\":[2,12,0],\"animated\":true,\"parent\":\"body\",\"length\":12},"
            + "{\"name\":\"rightLeg\",\"kind\":\"legR\",\"pivot\":[-2,12,0],\"animated\":true,\"parent\":\"body\",\"length\":12}"
            + "]}";

    /** 每次新建：{@link RigConfig} 是可变的，解算器只读它，但别让多线程共用一份。 */
    public static RigConfig vanilla() {
        return RigConfig.fromMap(MiniJson.parse(VANILLA_JSON));
    }

    /** 原版 + 躯干主动（body 三轴旋转）。 */
    public static RigConfig vanillaTorso() {
        RigConfig rc = vanilla();
        RigConfig.Bone body = rc.byKind("body");
        if (body != null) body.animated = true;
        return rc;
    }

    /** 原版 + 脚 / 脚趾四骨。 */
    public static RigConfig vanillaWithFeet() {
        RigConfig rc = vanilla();
        addFoot(rc, "leftFoot", "footL", new double[]{2, 12, 0}, "leftLeg");
        addFoot(rc, "leftToe", "toeL", new double[]{2, 2, 0}, "leftFoot");
        addFoot(rc, "rightFoot", "footR", new double[]{-2, 12, 0}, "rightLeg");
        addFoot(rc, "rightToe", "toeR", new double[]{-2, 2, 0}, "rightFoot");
        return rc;
    }

    private static void addFoot(RigConfig rc, String name, String kind, double[] pivot, String parent) {
        RigConfig.Bone b = new RigConfig.Bone();
        b.name = name;
        b.kind = kind;
        b.pivot = pivot;
        b.animated = true;
        b.parent = parent;
        b.length = 4;
        rc.bones.add(b);
    }

    /**
     * 五骨人模 + 双手手掌与五指（超高精度模式，每指一根骨，近端指节）。
     *
     * <p>骨骼名：{@code leftHand/rightHand} + {@code leftThumb/leftIndex/leftMiddle/leftRing/leftPinky}
     * （右手同理）。手指骨是手掌的子骨 —— 模型里也必须这样挂，否则手掌与手指会各转一次。
     */
    public static RigConfig vanillaWithHands() {
        RigConfig rc = vanilla();
        for (int s = 0; s < 2; s++) {
            boolean left = s == 0;
            String hand = (left ? "left" : "right") + "Hand";
            double x = left ? 5 : -5;
            RigConfig.Bone hb = addBone(rc, hand, left ? "handL" : "handR", new double[]{x, 10, 0});
            hb.parent = left ? "leftArm" : "rightArm";
            double fx = x;
            String[] names = {"Thumb", "Index", "Middle", "Ring", "Pinky"};
            for (int f = 0; f < names.length; f++) {
                RigConfig.Bone fb = addBone(rc, (left ? "left" : "right") + names[f],
                        (left ? "fingerL" : "fingerR") + names[f],
                        new double[]{fx, 9.5, 0});
                fb.parent = hand;
                fb.length = 3;
                fx += left ? 0.4 : -0.4;
            }
        }
        return rc;
    }

    /** 五骨 + 双手 + 每指三节（15 根指骨/手）：{@code leftIndex1/2/3} 等。 */
    public static RigConfig vanillaWithHands3() {
        RigConfig rc = vanilla();
        String[] names = {"Thumb", "Index", "Middle", "Ring", "Pinky"};
        for (int s = 0; s < 2; s++) {
            boolean left = s == 0;
            String side = left ? "left" : "right";
            String hand = side + "Hand";
            double x = left ? 5 : -5;
            RigConfig.Bone hb = addBone(rc, hand, left ? "handL" : "handR", new double[]{x, 10, 0});
            hb.parent = side + "Arm";
            double fx = x;
            for (int f = 0; f < names.length; f++) {
                String parent = hand;
                for (int seg = 1; seg <= 3; seg++) {
                    RigConfig.Bone fb = addBone(rc, side + names[f] + seg,
                            (left ? "fingerL" : "fingerR") + names[f] + seg,
                            new double[]{fx, 9.5 - seg * 1.1, 0});
                    fb.parent = parent;
                    fb.length = 1.1;
                    parent = fb.name;
                }
                fx += left ? 0.4 : -0.4;
            }
        }
        return rc;
    }

    /** 原版 + 表情三骨（scale 通道：眨眼/嘴型）。 */
    public static RigConfig vanillaWithFace() {
        RigConfig rc = vanilla();
        RigConfig.Bone le = addBone(rc, "leftEye", "face", new double[]{1.5, 27, 4});
        le.parent = "head";
        RigConfig.Bone re = addBone(rc, "rightEye", "face", new double[]{-1.5, 27, 4});
        re.parent = "head";
        RigConfig.Bone mo = addBone(rc, "mouth", "face", new double[]{0, 25.5, 4});
        mo.parent = "head";
        return rc;
    }

    /**
     * 按增强开关拼一套完整骨架：躯干主动 / 脚 / 手指三节（否则旧单节） / 表情。
     */
    public static RigConfig full(boolean torso, boolean feet, boolean fingers, boolean fingers3,
                                 boolean face) {
        RigConfig rc = vanilla();
        if (torso) {
            RigConfig.Bone body = rc.byKind("body");
            if (body != null) body.animated = true;
        }
        if (feet) {
            addFoot(rc, "leftFoot", "footL", new double[]{2, 12, 0}, "leftLeg");
            addFoot(rc, "leftToe", "toeL", new double[]{2, 2, 0}, "leftFoot");
            addFoot(rc, "rightFoot", "footR", new double[]{-2, 12, 0}, "rightLeg");
            addFoot(rc, "rightToe", "toeR", new double[]{-2, 2, 0}, "rightFoot");
        }
        if (fingers) {
            String[] names = {"Thumb", "Index", "Middle", "Ring", "Pinky"};
            for (int s = 0; s < 2; s++) {
                boolean left = s == 0;
                String side = left ? "left" : "right";
                String hand = side + "Hand";
                double x = left ? 5 : -5;
                RigConfig.Bone hb = addBone(rc, hand, left ? "handL" : "handR", new double[]{x, 10, 0});
                hb.parent = side + "Arm";
                double fx = x;
                if (fingers3) {
                    for (int f = 0; f < names.length; f++) {
                        String parent = hand;
                        for (int seg = 1; seg <= 3; seg++) {
                            RigConfig.Bone fb = addBone(rc, side + names[f] + seg,
                                    (left ? "fingerL" : "fingerR") + names[f] + seg,
                                    new double[]{fx, 9.5 - seg * 1.1, 0});
                            fb.parent = parent;
                            fb.length = 1.1;
                            parent = fb.name;
                        }
                        fx += left ? 0.4 : -0.4;
                    }
                } else {
                    for (int f = 0; f < names.length; f++) {
                        RigConfig.Bone fb = addBone(rc, side + names[f],
                                (left ? "fingerL" : "fingerR") + names[f],
                                new double[]{fx, 9.5, 0});
                        fb.parent = hand;
                        fb.length = 3;
                        fx += left ? 0.4 : -0.4;
                    }
                }
            }
        }
        if (face) {
            RigConfig.Bone le = addBone(rc, "leftEye", "face", new double[]{1.5, 27, 4});
            le.parent = "head";
            RigConfig.Bone re = addBone(rc, "rightEye", "face", new double[]{-1.5, 27, 4});
            re.parent = "head";
            RigConfig.Bone mo = addBone(rc, "mouth", "face", new double[]{0, 25.5, 4});
            mo.parent = "head";
        }
        return rc;
    }

    private static RigConfig.Bone addBone(RigConfig rc, String name, String kind, double[] pivot) {
        RigConfig.Bone b = new RigConfig.Bone();
        b.name = name;
        b.kind = kind;
        b.pivot = pivot;
        b.animated = true;
        rc.bones.add(b);
        return b;
    }
}
