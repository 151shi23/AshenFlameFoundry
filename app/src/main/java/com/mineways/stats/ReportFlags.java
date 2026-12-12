package com.mineways.stats;

import com.mineways.cloud.CloudFlags;

/** 创作足迹（年度报告）云控开关。走统一 CloudFlags，支持灰度/时间窗/版本窗。 */
public final class ReportFlags {

    private ReportFlags() {
    }

    /** 总闸：关掉后关于页入口隐藏，Activity 二次拦截。 */
    public static boolean on() {
        try {
            return CloudFlags.bool("report_on", true);
        } catch (Throwable t) {
            return true;
        }
    }

    /** 是否显示估算数据标记（屏1 那句"早期由时间戳估算"）。 */
    public static boolean showEstimated() {
        return on() && bool("report_show_estimated", true);
    }

    /** 是否在报告里显示地区（loc）。 */
    public static boolean showRegion() {
        return on() && bool("report_show_region", true);
    }

    private static boolean bool(String key, boolean def) {
        try {
            return CloudFlags.bool(key, def);
        } catch (Throwable t) {
            return def;
        }
    }
}
