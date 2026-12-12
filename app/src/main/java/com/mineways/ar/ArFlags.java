package com.mineways.ar;

import com.mineways.cloud.CloudFlags;

/**
 * AR 实景摆放云控开关。所有键走统一 CloudFlags，支持 if / rollout / 时间窗 / 版本窗。
 *
 * <p>云端覆盖示例（config 明文，签名后用 sign-features.py 发布）：
 * <pre>
 * FLAG key=ar_on to=0
 * FLAG key=ar_render to=0
 * FLAG key=ar_max_scale to=8
 * </pre>
 */
public final class ArFlags {

    private ArFlags() {
    }

    /** 总闸：关掉后首页入口隐藏，Activity 也会二次拦截。 */
    public static boolean on() {
        return bool("ar_on", true);
    }

    /** 生成渲染图（摄像头背景 + 模型合成）。 */
    public static boolean render() {
        return on() && bool("ar_render", true);
    }

    /** 调整模型大小（滑块 + 预设）。 */
    public static boolean resize() {
        return on() && bool("ar_resize", true);
    }

    /** 陀螺仪跟随视角。 */
    public static boolean sensor() {
        return on() && bool("ar_sensor", true);
    }

    /** 默认缩放倍率（1.0 = 适配视图后的尺寸）。 */
    public static float defaultScale() {
        try {
            return CloudFlags.num("ar_default_scale", 100, 20, 500) / 100f;
        } catch (Throwable t) {
            return 1f;
        }
    }

    /** 缩放上限倍率（相对适配尺寸）。 */
    public static float maxScale() {
        try {
            return CloudFlags.num("ar_max_scale", 300, 100, 1000) / 100f;
        } catch (Throwable t) {
            return 3f;
        }
    }

    private static boolean bool(String key, boolean def) {
        try {
            return CloudFlags.bool(key, def);
        } catch (Throwable t) {
            return def;
        }
    }
}
