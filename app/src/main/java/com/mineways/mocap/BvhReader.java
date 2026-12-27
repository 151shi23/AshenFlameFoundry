package com.mineways.mocap;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * BVH 读取（配合 {@link BvhWriter} 的 6 骨输出）：把 BVH 文本解析回可预览的 {@link AnimJson.Clip}。
 *
 * <p>支持 ROOT 6 通道（Xposition Yposition Zposition Zrotation Yrotation Xrotation）+ 每个 JOINT
 * 3 通道（Zrotation Yrotation Xrotation）。角度按 ZYX 欧拉（R = Rz·Ry·Rx）与解算器同源，
 * 写回 Clip 时按 JSON 空间约定（x/y 取反）存，直接喂 {@link AnimPose} 就能画。
 */
public final class BvhReader {

    private BvhReader() {}

    public static AnimJson.Clip read(String text) {
        if (text == null || text.trim().isEmpty()) throw new IllegalArgumentException("BVH 内容为空");
        String[] lines = text.split("\\r?\\n");
        List<String> joints = new ArrayList<String>();
        String root = null;
        int motionAt = -1;
        for (int i = 0; i < lines.length; i++) {
            String l = lines[i].trim();
            if (l.startsWith("ROOT ")) {
                root = l.substring(5).trim();
                joints.add(root);
            } else if (l.startsWith("JOINT ")) {
                joints.add(l.substring(6).trim());
            } else if (l.equals("MOTION")) {
                motionAt = i;
                break;
            }
        }
        if (root == null || motionAt < 0) throw new IllegalArgumentException("不是有效的 BVH（缺 ROOT/MOTION）");
        int frames = 0;
        double ft = 1.0 / 30.0;
        int dataAt = motionAt + 1;
        for (int i = motionAt + 1; i < lines.length; i++) {
            String l = lines[i].trim();
            if (l.startsWith("Frames:")) {
                frames = Integer.parseInt(l.substring(7).trim());
                dataAt = i + 1;
            } else if (l.startsWith("Frame Time:")) {
                ft = Double.parseDouble(l.substring(11).trim());
                dataAt = i + 1;
            } else if (!l.isEmpty() && dataAt == i) {
                dataAt = i;
                break;
            }
        }
        AnimJson.Clip c = new AnimJson.Clip();
        c.name = "animation.mocap4mc.bvh_preview";
        c.loop = Boolean.TRUE;
        int cols = 6 + 3 * (joints.size() - 1);
        List<double[]> rows = new ArrayList<double[]>();
        for (int i = dataAt; i < lines.length && rows.size() < Math.max(1, frames); i++) {
            String l = lines[i].trim();
            if (l.isEmpty()) continue;
            String[] tok = l.split("\\s+");
            if (tok.length < cols) break;
            double[] v = new double[cols];
            for (int k = 0; k < cols; k++) v[k] = Double.parseDouble(tok[k]);
            rows.add(v);
        }
        if (rows.isEmpty()) throw new IllegalArgumentException("BVH 没有动作帧数据");
        c.length = (rows.size() - 1) * ft;
        Map<String, List<KeyframeDecimator.Sample>> pos = new LinkedHashMap<String, List<KeyframeDecimator.Sample>>();
        List<KeyframeDecimator.Sample> rootRot = new ArrayList<KeyframeDecimator.Sample>();
        List<KeyframeDecimator.Sample> rootPos = new ArrayList<KeyframeDecimator.Sample>();
        for (int i = 0; i < rows.size(); i++) {
            double t = i * ft;
            double[] v = rows.get(i);
            // 位置：米 → 模型像素（1 px = 1/16 m），body 基准高度 24 px
            rootPos.add(new KeyframeDecimator.Sample(t,
                    new double[]{v[0] * 16.0, (v[1] - 1.5) * 16.0, v[2] * 16.0}));
            // 旋转通道顺序 Z,Y,X → 内部欧拉 (x,y,z) = (Xrot, Yrot, Zrot) → JSON 空间 x/y 取反
            rootRot.add(new KeyframeDecimator.Sample(t,
                    new double[]{-v[5], -v[4], v[3]}));
            for (int j = 1; j < joints.size(); j++) {
                int o = 6 + (j - 1) * 3;
                double[] e = {-v[o + 2], -v[o + 1], v[o]};
                List<KeyframeDecimator.Sample> l = c.bones.get(joints.get(j));
                if (l == null) {
                    l = new ArrayList<KeyframeDecimator.Sample>();
                    c.bones.put(joints.get(j), l);
                }
                l.add(new KeyframeDecimator.Sample(t, e));
            }
        }
        c.bones.put(root, rootRot);
        pos.put(root, rootPos);
        c.positions.putAll(pos);
        return c;
    }

    /** 从 Clip 生成 BVH 文本（编辑器「BVH 预览」用，不落盘也能转）。 */
    public static String writeText(AnimJson.Clip c) {
        java.io.File tmp;
        try {
            tmp = java.io.File.createTempFile("mocap_bvh_", ".bvh");
            BvhWriter.write(tmp, c.bones, c.positions, c.length);
            String s = new String(java.nio.file.Files.readAllBytes(tmp.toPath()), java.nio.charset.StandardCharsets.UTF_8);
            //noinspection ResultOfMethodCallIgnored
            tmp.delete();
            return s;
        } catch (Exception e) {
            throw new RuntimeException("生成 BVH 预览失败：" + e, e);
        }
    }

    /** 一行摘要（界面显示）。 */
    public static String summary(AnimJson.Clip c) {
        return String.format(Locale.US, "BVH：%d 骨骼 · %.2f 秒", c.bones.size(), c.length);
    }
}
