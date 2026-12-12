package com.mineways.uniextract;

import com.mineways.cloud.CloudFlags;

/**
 * 通用资源提取的云控开关。全部走统一 {@link CloudFlags}，支持 if / rollout / 时间窗 / 版本窗。
 *
 * <pre>
 * ue_on=0              入口 + 页面整块下线
 * ue_preview=0         关闭预览面板与单条预览
 * ue_search=0          关闭搜索与分类筛选
 * ue_max_depth=2       嵌套容器递归层数（1~4）
 * ue_max_entries=120000  单容器最多记录的条目数（1000~200000）
 * ue_max_data_mb=64    data 类（json/txt/lang…）单条目落盘上限（MB，1~4096）
 * ue_autoselect=0      扫描后默认不勾选
 * ue_folder=通用资源提取  导出到「下载/<这个名字>/」
 * ue_notice=…          页面顶部提示条，留空隐藏
 * </pre>
 */
public final class UeFlags {

    private UeFlags() {
    }

    public static boolean on() {
        return bool("ue_on", true);
    }

    public static boolean preview() {
        return on() && bool("ue_preview", true);
    }

    public static boolean search() {
        return on() && bool("ue_search", true);
    }

    public static boolean autoSelect() {
        return bool("ue_autoselect", true);
    }

    public static int maxDepth() {
        return num("ue_max_depth", 2, 1, 4);
    }

    public static int maxEntries() {
        return num("ue_max_entries", 120_000, 1_000, 200_000);
    }

    public static int maxDataMb() {
        return num("ue_max_data_mb", 64, 1, 4096);
    }

    public static String folder() {
        String v = str("ue_folder", "通用资源提取");
        return v.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
    }

    public static String notice() {
        return str("ue_notice", "");
    }

    private static String str(String key, String def) {
        try {
            String v = CloudFlags.str(key, def);
            return v == null ? def : v.trim();
        } catch (Throwable t) {
            return def;
        }
    }

    private static boolean bool(String key, boolean def) {
        try {
            return CloudFlags.bool(key, def);
        } catch (Throwable t) {
            return def;
        }
    }

    private static int num(String key, int def, int min, int max) {
        try {
            return CloudFlags.num(key, def, min, max);
        } catch (Throwable t) {
            return def;
        }
    }
}
