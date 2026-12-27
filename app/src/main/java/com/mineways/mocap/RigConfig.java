package com.mineways.mocap;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 骨架配置（rig JSON）。
 *
 * 默认随包两套：
 *   rig.vanilla.json —— MC 原版人模骨骼名（head/body/leftArm/rightArm/leftLeg/rightLeg），
 *                       body 默认 passive（不动画）→ 实际动画骨骼恰好 5 根，即“MC 五骨骼人模”。
 *   rig.fivebone.json —— 五骨合并示例（legs 合一），演示配置驱动的骨骼子集映射。
 *
 * kind 决定解算器用哪些关键点构造目标方向：
 *   body: 躯干姿态（肩髋基）   head: 耳/鼻   armL/armR: 肩→肘→腕   legL/legR: 髋→膝→踝
 *   footL/footR: 脚跟→脚尖   toeL/toeR: 脚趾俯仰   handL/handR: 手掌   fingerL…/fingerR…: 手指
 *
 * 自定义骨架：{@code fromJson(String)} 直接吃 JSON 文本；{@code parent}/{@code length}
 * 可选（.bbmodel 导出用来搭层级与骨长），缺省按命名推断。
 */
public final class RigConfig {
    public static final class Bone {
        public String name;
        public String kind;
        public double[] pivot = new double[3];
        public boolean animated = true;
        /** 父骨名（可空）：仅导出 .bbmodel / 层级预览用，解算不依赖。 */
        public String parent;
        /** 骨长（像素，可空=0）：.bbmodel 元素尺寸与自定义骨架比例参考。 */
        public double length;
    }

    public String rigName;
    public final List<Bone> bones = new ArrayList<Bone>();
    /** 解算用真值骨架（米），与 MediaPipe 端拍摄距离/人体尺寸解耦（ torso 归一化）。 */
    public double torsoLen = 0.45;

    public static RigConfig load(String path) throws java.io.IOException {
        String s = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(path)),
            java.nio.charset.StandardCharsets.UTF_8);
        return fromJson(s);
    }

    public static RigConfig fromJson(String json) {
        Object root = MiniJson.parse(json);
        if (!(root instanceof Map)) throw new IllegalArgumentException("骨架配置必须是 JSON 对象");
        RigConfig rc = fromMap(root);
        if (rc.bones.isEmpty()) throw new IllegalArgumentException("骨架配置里没有任何骨骼");
        return rc;
    }

    @SuppressWarnings("unchecked")
    static RigConfig fromMap(Object root) {
        RigConfig rc = new RigConfig();
        Map<String, Object> m = (Map<String, Object>) root;
        Object rn = m.get("rig_name");
        rc.rigName = rn instanceof String ? (String) rn : "custom";
        Object torso = m.get("skeleton_torso_len_m");
        if (torso instanceof Number) rc.torsoLen = ((Number) torso).doubleValue();
        List<Object> arr = (List<Object>) m.get("bones");
        if (arr == null) throw new IllegalArgumentException("骨架配置缺少 bones 数组");
        for (Object o : arr) {
            Map<String, Object> b = (Map<String, Object>) o;
            Bone bo = new Bone();
            bo.name = (String) b.get("name");
            if (bo.name == null || bo.name.trim().isEmpty()) continue;
            bo.kind = (String) b.get("kind");
            List<Object> pv = (List<Object>) b.get("pivot");
            if (pv != null) {
                for (int i = 0; i < 3 && i < pv.size(); i++) {
                    if (pv.get(i) instanceof Number) bo.pivot[i] = ((Number) pv.get(i)).doubleValue();
                }
            }
            Object anim = b.get("animated");
            bo.animated = !(anim instanceof Boolean) || (Boolean) anim;
            Object parent = b.get("parent");
            if (parent instanceof String) bo.parent = (String) parent;
            Object len = b.get("length");
            if (len instanceof Number) bo.length = ((Number) len).doubleValue();
            rc.bones.add(bo);
        }
        return rc;
    }

    public Bone byKind(String kind) {
        for (Bone b : bones) if (kind.equals(b.kind)) return b;
        return null;
    }

    public Bone byName(String name) {
        for (Bone b : bones) if (name.equals(b.name)) return b;
        return null;
    }

    public boolean hasName(String name) {
        return byName(name) != null;
    }

    /** 深拷贝：解算器只读，但导出/选项会临时改 animated，不能污染调用方那一份。 */
    public RigConfig copy() {
        RigConfig rc = new RigConfig();
        rc.rigName = rigName;
        rc.torsoLen = torsoLen;
        for (Bone b : bones) {
            Bone n = new Bone();
            n.name = b.name;
            n.kind = b.kind;
            n.pivot = new double[]{b.pivot[0], b.pivot[1], b.pivot[2]};
            n.animated = b.animated;
            n.parent = b.parent;
            n.length = b.length;
            rc.bones.add(n);
        }
        return rc;
    }

    /** 导出为 rig JSON（用户可改完再导入当自定义骨架）。 */
    public String toJson() {
        StringBuilder s = new StringBuilder();
        s.append("{\"rig_name\":\"").append(esc(rigName == null ? "custom" : rigName))
                .append("\",\"skeleton_torso_len_m\":").append(MiniJson.fmt(torsoLen))
                .append(",\"bones\":[");
        for (int i = 0; i < bones.size(); i++) {
            Bone b = bones.get(i);
            if (i > 0) s.append(',');
            s.append("{\"name\":\"").append(esc(b.name)).append("\",\"kind\":\"")
                    .append(esc(b.kind == null ? b.name : b.kind)).append("\",\"pivot\":[")
                    .append(MiniJson.fmt(b.pivot[0])).append(',').append(MiniJson.fmt(b.pivot[1]))
                    .append(',').append(MiniJson.fmt(b.pivot[2])).append("],\"animated\":")
                    .append(b.animated);
            if (b.parent != null) s.append(",\"parent\":\"").append(esc(b.parent)).append('"');
            if (b.length > 0) s.append(",\"length\":").append(MiniJson.fmt(b.length));
            s.append('}');
        }
        s.append("]}");
        return s.toString();
    }

    private static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
