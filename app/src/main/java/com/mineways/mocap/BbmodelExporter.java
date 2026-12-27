package com.mineways.mocap;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * .bbmodel（Blockbench 工程文件）导出 / 应用到本地模型。
 *
 * <p>导出内容：
 * <ul>
 *   <li>{@code meta/model_format=bedrock}、{@code resolution}；</li>
 *   <li>{@code elements}：原版人模方块（body/head/arms/legs，带 uuid）；</li>
 *   <li>{@code outliner}：按骨架枢轴与父子关系搭的骨组；</li>
 *   <li>{@code animations}：当前动画按 BB 的 animator 结构内嵌（rotation/position/scale）。</li>
 * </ul>
 *
 * <p>应用到本地模型：读入用户选的 .bbmodel，把同名动画替换（没有就追加），其余字段原样保留。
 */
public final class BbmodelExporter {

    private BbmodelExporter() {}

    /** 默认人模方块：名称、from、to、origin（像素）。 */
    private static final double[][] DEFAULT_BOX = {
            // name 由索引表给出
    };

    private static final String[] BOX_NAMES = {"body", "head", "leftArm", "rightArm", "leftLeg", "rightLeg"};
    private static final double[][][] BOXES = {
            {{-4, 12, -2}, {4, 24, 2}},
            {{-4, 24, -4}, {4, 32, 4}},
            {{4, 12, -2}, {8, 24, 2}},
            {{-8, 12, -2}, {-4, 24, 2}},
            {{0, 0, -2}, {4, 12, 2}},
            {{-4, 0, -2}, {0, 12, 2}},
    };

    public static String export(AnimJson.Clip clip, RigConfig rig, String modelName) {
        Map<String, Object> root = new LinkedHashMap<String, Object>();
        Map<String, Object> meta = new LinkedHashMap<String, Object>();
        meta.put("format_version", "4.10");
        meta.put("model_format", "bedrock");
        meta.put("box_uv", Boolean.FALSE);
        root.put("meta", meta);
        root.put("name", modelName == null || modelName.isEmpty() ? "mocap" : modelName);
        Map<String, Object> res = new LinkedHashMap<String, Object>();
        res.put("width", 16);
        res.put("height", 16);
        root.put("resolution", res);

        List<Object> elements = new ArrayList<Object>();
        Map<String, String> uuidOf = new LinkedHashMap<String, String>();
        for (int i = 0; i < BOX_NAMES.length; i++) {
            String name = BOX_NAMES[i];
            String uuid = UUID.randomUUID().toString();
            uuidOf.put(name, uuid);
            Map<String, Object> el = new LinkedHashMap<String, Object>();
            el.put("name", name);
            el.put("type", "cube");
            el.put("uuid", uuid);
            double[] from = BOXES[i][0], to = BOXES[i][1];
            el.put("from", new double[]{from[0], from[1], from[2]});
            el.put("to", new double[]{to[0], to[1], to[2]});
            double[] pivot = pivotOf(rig, name);
            el.put("origin", new double[]{pivot[0], pivot[1], pivot[2]});
            el.put("faces", new LinkedHashMap<String, Object>());
            elements.add(el);
        }
        root.put("elements", elements);

        // 骨组：按 parent 关系嵌套；没有 parent 的都挂在顶层
        List<Object> outliner = new ArrayList<Object>();
        Map<String, Map<String, Object>> groups = new LinkedHashMap<String, Map<String, Object>>();
        Map<String, List<Object>> children = new LinkedHashMap<String, List<Object>>();
        for (RigConfig.Bone b : rig.bones) {
            Map<String, Object> g = new LinkedHashMap<String, Object>();
            g.put("name", b.name);
            g.put("origin", new double[]{b.pivot[0], b.pivot[1], b.pivot[2]});
            g.put("rotation", new double[]{0, 0, 0});
            g.put("color", 0);
            g.put("uuid", UUID.randomUUID().toString());
            groups.put(b.name, g);
            children.put(b.name, new ArrayList<Object>());
            String elUuid = uuidOf.get(b.name);
            if (elUuid != null) children.get(b.name).add(elUuid);
        }
        for (RigConfig.Bone b : rig.bones) {
            String parent = b.parent;
            if (parent != null && groups.containsKey(parent)) {
                children.get(parent).add(groups.get(b.name));
            } else {
                outliner.add(groups.get(b.name));
            }
        }
        for (Map.Entry<String, Map<String, Object>> e : groups.entrySet()) {
            List<Object> ch = children.get(e.getKey());
            if (!ch.isEmpty()) e.getValue().put("children", ch);
        }
        root.put("outliner", outliner);
        root.put("textures", new ArrayList<Object>());

        List<Object> anims = new ArrayList<Object>();
        anims.add(animatorObject(clip));
        root.put("animations", anims);
        return MiniJson.write(root, true);
    }

    private static double[] pivotOf(RigConfig rig, String name) {
        if (rig != null) {
            RigConfig.Bone b = rig.byName(name);
            if (b != null) return b.pivot;
        }
        return new double[]{0, 12, 0};
    }

    /** 一份 bbmodel 动画对象（Blockbench animator 结构）。 */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> animatorObject(AnimJson.Clip clip) {
        Map<String, Object> a = new LinkedHashMap<String, Object>();
        a.put("uuid", UUID.randomUUID().toString());
        a.put("name", clip.name == null ? "animation.mocap4mc.mocap" : clip.name);
        Object loop = clip.loop;
        a.put("loop", AnimSpec.isLooping(loop) ? "loop" : (AnimSpec.isHold(loop) ? "hold" : "once"));
        a.put("override", Boolean.TRUE);
        a.put("length", AnimSpec.rd(clip.length, 4));
        a.put("snapping", 24);
        a.put("selected", Boolean.FALSE);
        a.put("saved", Boolean.TRUE);
        a.put("path", "");
        a.put("anim_time_update", "");
        a.put("blend_weight", "");
        a.put("start_delay", "");
        a.put("loop_delay", "");
        Map<String, Object> animators = new LinkedHashMap<String, Object>();
        java.util.Set<String> names = new java.util.LinkedHashSet<String>();
        names.addAll(clip.bones.keySet());
        names.addAll(clip.positions.keySet());
        names.addAll(clip.scales.keySet());
        for (String bone : names) {
            Map<String, Object> an = new LinkedHashMap<String, Object>();
            an.put("name", bone);
            an.put("type", "bone");
            putChannel(an, "rotation", clip.bones.get(bone));
            putChannel(an, "position", clip.positions.get(bone));
            putChannel(an, "scale", clip.scales.get(bone));
            animators.put(bone, an);
        }
        a.put("animators", animators);
        return a;
    }

    private static void putChannel(Map<String, Object> an, String ch,
                                   List<KeyframeDecimator.Sample> list) {
        if (list == null || list.isEmpty()) return;
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        for (KeyframeDecimator.Sample s : list) {
            m.put(MiniJson.fmtTime(s.t), new double[]{s.e[0], s.e[1], s.e[2]});
        }
        an.put(ch, m);
    }

    /**
     * 应用到本地 .bbmodel：把同名动画替换（没有就追加），其余内容原样保留。
     *
     * @return 新的 bbmodel JSON 文本
     */
    @SuppressWarnings("unchecked")
    public static String applyToModel(String modelJson, AnimJson.Clip clip, String animName) {
        Object parsed = MiniJson.parse(modelJson);
        if (!(parsed instanceof Map)) throw new IllegalArgumentException("不是有效的 .bbmodel JSON");
        Map<String, Object> root = (Map<String, Object>) parsed;
        Map<String, Object> anim = animatorObject(clip);
        if (animName != null && !animName.trim().isEmpty()) anim.put("name", animName.trim());
        String want = String.valueOf(anim.get("name"));
        List<Object> list = null;
        Object old = root.get("animations");
        if (old instanceof List) list = (List<Object>) old;
        if (list == null) {
            list = new ArrayList<Object>();
            root.put("animations", list);
        }
        boolean replaced = false;
        for (int i = 0; i < list.size(); i++) {
            Object o = list.get(i);
            if (o instanceof Map && want.equals(String.valueOf(((Map<String, Object>) o).get("name")))) {
                list.set(i, anim);
                replaced = true;
                break;
            }
        }
        if (!replaced) list.add(anim);
        return MiniJson.write(root, true);
    }
}
