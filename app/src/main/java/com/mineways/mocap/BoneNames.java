package com.mineways.mocap;

import java.util.Locale;

/** 导出 JSON 前的骨骼名归一：MC / Blockbench 使用 head、body、leftArm… 的驼峰写法。 */
public final class BoneNames {
    private BoneNames() {
    }

    public static String canonical(String raw) {
        if (raw == null) return "";
        String key = raw.trim().replace("_", "").replace("-", "")
                .replace(" ", "").toLowerCase(Locale.ROOT);
        if (key.isEmpty()) return "";
        if ("head".equals(key)) return "head";
        if ("body".equals(key)) return "body";
        if ("root".equals(key)) return "root";
        if ("leftarm".equals(key)) return "leftArm";
        if ("rightarm".equals(key)) return "rightArm";
        if ("leftleg".equals(key)) return "leftLeg";
        if ("rightleg".equals(key)) return "rightLeg";
        if ("lefthand".equals(key)) return "leftHand";
        if ("righthand".equals(key)) return "rightHand";
        String[] fingers = {"thumb", "index", "middle", "ring", "pinky"};
        for (String f : fingers) {
            String cap = Character.toUpperCase(f.charAt(0)) + f.substring(1);
            if (("left" + f).equals(key)) return "left" + cap;
            if (("right" + f).equals(key)) return "right" + cap;
        }
        // 未知骨骼保持原样，避免把用户自定义骨骼名改坏。
        return raw.trim();
    }
}
