package com.mineways.stats;

import android.content.Context;

import org.json.JSONObject;

/**
 * 功能使用时长记录 —— 年度报告"你最常用的功能/花了多少时间"的数据源。
 *
 * <p>设计：一次功能使用 = 一对事件（open / close）。
 * <ul>
 *   <li>{@link #opened(Context, String, String)} 在功能启动时调，记 {ts, kind=feature_open, feature=id, name=标题}；
 *       同时用一个"当前前台功能"字段记住开始时间和 id。</li>
 *   <li>{@link #closed(Context)} 在 MainActivity 回到前台/退出时调，把上一次 open 配对成
 *       {ts, kind=feature_use, feature=id, ms=停留毫秒}，直接写进 {@link CreationLedger}。</li>
 * </ul>
 * 全部异常吞掉，绝不影响功能启动。
 *
 * <p>注意：这是"首页的功能页"口径。用户进入功能页开始计时，返回首页（MainActivity onResume）算结束。
 * 中途切到别的 App 不会结束（简化处理），报告里"使用时长"应理解为"功能页停留近似时长"。
 */
public final class FeatureUsage {

    private static final String PREFS = "feature_usage";
    private static final String K_FEATURE = "cur_feature";
    private static final String K_NAME = "cur_name";
    private static final String K_START = "cur_start";
    private static final Object LOCK = new Object();

    private FeatureUsage() {
    }

    private static android.content.SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** 功能启动：记一条 feature_open，并把当前功能存进 pref 供 closed 配对。 */
    public static void opened(Context c, String featureId, String name) {
        if (c == null || featureId == null || featureId.isEmpty()) return;
        synchronized (LOCK) {
            try {
                long now = System.currentTimeMillis();
                // 先结算上一个未关闭的功能（防止用户从 A 直接跳 B 漏记）
                closeCurrent(c, now);
                CreationLedger.record(c, "feature_open", safe(name) + " [" + featureId + "]", false, now);
                sp(c).edit()
                        .putString(K_FEATURE, featureId)
                        .putString(K_NAME, safe(name))
                        .putLong(K_START, now)
                        .apply();
            } catch (Throwable ignored) {
            }
        }
    }

    /** 回到首页/退出：结算当前功能的停留时长，写一条 feature_use（带 ms）。 */
    public static void closed(Context c) {
        synchronized (LOCK) {
            try {
                closeCurrent(c, System.currentTimeMillis());
            } catch (Throwable ignored) {
            }
        }
    }

    /** 当前是否有未结算的功能（供诊断/报告用）。 */
    public static String current(Context c) {
        try {
            return sp(c).getString(K_FEATURE, "");
        } catch (Throwable t) {
            return "";
        }
    }

    private static void closeCurrent(Context c, long now) {
        try {
            android.content.SharedPreferences p = sp(c);
            String id = p.getString(K_FEATURE, "");
            long start = p.getLong(K_START, 0);
            if (id == null || id.isEmpty() || start <= 0) return;
            String name = p.getString(K_NAME, "");
            long ms = Math.max(0, now - start);
            // 太短的点击（<1s）不记时长，避免误触污染统计，但 open 事件已在账本里
            if (ms >= 1000) {
                JSONObject detail = new JSONObject();
                detail.put("feature", id);
                detail.put("name", name);
                detail.put("ms", ms);
                CreationLedger.record(c, "feature_use", detail.toString(), false, now);
            }
            p.edit().remove(K_FEATURE).remove(K_NAME).remove(K_START).apply();
        } catch (Throwable ignored) {
        }
    }

    private static String safe(String s) {
        if (s == null) return "";
        return s.length() <= 60 ? s.replace('\n', ' ') : s.substring(0, 60).replace('\n', ' ');
    }
}
