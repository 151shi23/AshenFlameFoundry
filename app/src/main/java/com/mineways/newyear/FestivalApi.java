package com.mineways.newyear;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

/**
 * 新春主题的「插件适配层」：给插件（网页 / 主题包 / 原生脚本）读写节庆状态与令牌。
 *
 * <p><b>为什么要单独一层</b>：插件代码、主题脚本、自绘背景层（WebView）分处三种进程/上下文，
 * 它们都不能直接碰 [FestivalTheme] 的静态字段（那是宿主绘制热路径读的）。这里把三件事收口：
 * <ol>
 *   <li><b>令牌 JSON</b>（{@link #tokens(Context)}）：accent / gilt / bg / flow / onAccent … 一套，
 *       插件页与自绘背景层都拿同一份，避免「宿主是朱砂、插件页还是蓝」；</li>
 *   <li><b>订阅 / 通知</b>：插件可以 <code>AFFPlugin.festivalOn('change', fn)</code> 订阅节庆切换，
 *       宿主在 {@link #refresh(Context)} 时把事件派发给插件页；</li>
 *   <li><b>插件自带节庆覆盖</b>：主题包里写 <code>"festival": { … }</code> 时，选主题后这些键
 *       临时压过云控的 <code>newyear_theme_*</code>，取消选择即恢复。</li>
 * </ol>
 *
 * <p><b>云控总闸仍是最高优先</b>：<code>newyear_theme=0</code> 时即使插件写了节庆主题也不开，
 * 这是「云端一句话压住」的既有约定，插件不能绕过。
 */
public final class FestivalApi {

    private static final String PREFS = "aff_plugins";
    private static final String K_OVERRIDE = "festival_override";   // pluginId|name \n json

    private FestivalApi() {
    }

    // ---------------------------------------------------------------- 令牌

    /**
     * 当前主题令牌（JSON 字符串）。插件页的 <code>AFFPlugin.theme()</code> 与
     * 自绘背景层的 <code>AFF.tokens</code> 都从这里取，保证与宿主渲染一致。
     */
    public static String tokens(Context c) {
        try {
            JSONObject o = new JSONObject();
            o.put("dark", com.mineways.ui.MwViews.isDark(c));
            boolean on = FestivalTheme.active();
            o.put("festival", on);
            o.put("style", FestivalTheme.styleName());
            o.put("accent", hex(com.mineways.ui.MwViews.accent(c)));
            o.put("gilt", hex(FestivalTheme.gilt(com.mineways.ui.MwViews.isDark(c))));
            o.put("giltHi", hex(FestivalTheme.giltHi()));
            o.put("bg", hex(com.mineways.ui.MwViews.bg(c)));
            o.put("text", hex(com.mineways.ui.MwViews.text(c)));
            o.put("flow", hex(FestivalTheme.flowTint() | 0xFF000000));
            o.put("onAccent", hex(com.mineways.ui.MwViews.onAccent(c)));
            o.put("intensity", FestivalTheme.intensity());
            o.put("petal", FestivalTheme.petalCount());
            o.put("motif", FestivalTheme.motifOn());
            o.put("window", "newyear");
            if (FestivalTheme.active() && c != null) {
                if (FestivalTheme.inSpring(c)) o.put("window", "spring");
                else if (FestivalTheme.inNewYear(c)) o.put("window", "newyear");
            }
            return o.toString();
        } catch (Throwable t) {
            return "{}";
        }
    }

    private static String hex(int argb) {
        return String.format("#%06x", argb & 0xFFFFFF);
    }

    /** 当前节庆是否生效（给脚本 / 桥快速判断，不解析 JSON）。 */
    public static boolean active() {
        return FestivalTheme.active();
    }

    /** 当前节庆强度 0~150。 */
    public static int intensity() {
        return FestivalTheme.intensity();
    }

    /**
     * 插件临时改节庆强度（0~150，-1 = 取消覆盖回到云控值）。
     * 只在本次进程内有效，不改云控、不写盘 —— 给插件做「节庆预览」用。
     */
    public static void setIntensity(int v) {
        FestivalTheme.setIntensityOverride(v < 0 ? -1 : Math.max(0, Math.min(150, v)));
    }

    // ---------------------------------------------------------------- 插件节庆覆盖

    /**
     * 选择一个插件节庆覆盖（主题包里的 <code>festival</code> 对象）。
     *
     * <p>支持键：<code>style / accent / accentLight / gilt / giltLight / flow / petal / wash /
     * intensity / motif / snow</code>。写入后需调用 {@link #refresh(Context)} 生效。
     */
    public static void setOverride(Context c, String pluginId, JSONObject spec) {
        if (c == null) return;
        try {
            if (spec == null || pluginId == null || pluginId.isEmpty()) {
                clearOverride(c);
                return;
            }
            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString(K_OVERRIDE, pluginId + "|" + spec.toString()).apply();
        } catch (Throwable ignored) {
        }
    }

    /** 清掉插件节庆覆盖，回到云控 / 出厂。 */
    public static void clearOverride(Context c) {
        if (c == null) return;
        try {
            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .remove(K_OVERRIDE).apply();
        } catch (Throwable ignored) {
        }
    }

    /** 当前有没有插件节庆覆盖（主题中心提示用）。 */
    public static boolean hasOverride(Context c) {
        if (c == null) return false;
        try {
            String v = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(K_OVERRIDE, "");
            return v != null && !v.isEmpty();
        } catch (Throwable t) {
            return false;
        }
    }

    /** 读覆盖并转成 FestivalTheme 的键值对映射（不改静态字段）。 */
    public static java.util.Map<String, String> overrideKeys(Context c) {
        if (c == null) return null;
        try {
            String raw = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getString(K_OVERRIDE, "");
            if (raw == null || raw.isEmpty()) return null;
            int bar = raw.indexOf('|');
            if (bar <= 0 || bar + 1 >= raw.length()) return null;
            JSONObject o = new JSONObject(raw.substring(bar + 1));
            java.util.Map<String, String> m = new java.util.LinkedHashMap<>();
            putHex(m, "newyear_theme_style", o, "style", true);
            putHex(m, "newyear_theme_accent", o, "accent", false);
            putHex(m, "newyear_theme_accent_light", o, "accentLight", false);
            putHex(m, "newyear_theme_gilt", o, "gilt", false);
            putHex(m, "newyear_theme_gilt_light", o, "giltLight", false);
            putHex(m, "newyear_theme_flow", o, "flow", false);
            putInt(m, "newyear_theme_petal", o, "petal", 0, 32);
            putInt(m, "newyear_theme_wash", o, "wash", 0, 30);
            putInt(m, "newyear_theme_intensity", o, "intensity", 0, 150);
            if (o.has("motif")) m.put("newyear_theme_motif", o.optBoolean("motif", true) ? "1" : "0");
            if (o.has("snow")) m.put("newyear_theme_snow_on", o.optBoolean("snow", true) ? "1" : "0");
            return m;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void putHex(java.util.Map<String, String> m, String key, JSONObject o,
                               String src, boolean isStyle) {
        String v = o.optString(src, "").trim();
        if (v.isEmpty()) return;
        if (isStyle) {
            if ("blue".equalsIgnoreCase(v) || "crimson".equalsIgnoreCase(v)
                    || "spring".equalsIgnoreCase(v)) m.put(key, v.toLowerCase());
            return;
        }
        if (v.startsWith("#")) v = v.substring(1);
        if (v.length() == 6) m.put(key, "#" + v);
    }

    private static void putInt(java.util.Map<String, String> m, String key, JSONObject o,
                               String src, int min, int max) {
        if (!o.has(src)) return;
        try {
            int v = (int) Math.round(o.optDouble(src, Double.NaN));
            if (Double.isNaN(v)) return;
            m.put(key, String.valueOf(Math.max(min, Math.min(max, v))));
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- 订阅

    /**
     * 插件页订阅节庆切换。回调名存在静态表里；宿主切主题时由 {@link #notifyTopic(Context)}
     * 通过插件页宿主 Activity 的 WebView 派发（JS 里调 window.__affFestival(...)）。
     *
     * <p>键 = "pluginId\ncb"，值无意义；同一插件同一回调只登记一次。
     */
    private static final java.util.Map<String, String> SUBS =
            java.util.Collections.synchronizedMap(new java.util.HashMap<String, String>());

    public static boolean subscribe(Context c, String pluginId, String ev, String cb) {
        if (pluginId == null || cb == null || cb.trim().isEmpty()) return false;
        String e = ev == null ? "change" : ev.trim().toLowerCase(java.util.Locale.ROOT);
        if (!"change".equals(e) && !"*".equals(e)) return false;
        SUBS.put(pluginId + "\n" + cb.trim(), e);
        return true;
    }

    public static java.util.List<String> callbacksFor(String pluginId) {
        java.util.List<String> out = new java.util.ArrayList<>();
        synchronized (SUBS) {
            for (String k : SUBS.keySet()) {
                int nl = k.indexOf('\n');
                if (nl > 0 && k.substring(0, nl).equals(pluginId)) out.add(k.substring(nl + 1));
            }
        }
        return out;
    }

    /**
     * 前台插件页宿主回调：PluginHostActivity 在 onCreate 注册、onDestroy 反注册。
     * 用接口而不是反射去 WebView 里取字段 —— 反射碰不得混淆与私有成员。
     */
    public interface HostBridge {
        /** 在 UI 线程把一段 JS 打到插件页 WebView。pluginId = 当前页所属插件。 */
        void evalJs(String pluginId, String js);
    }

    private static volatile HostBridge sHost;

    public static void setHostBridge(HostBridge b) {
        sHost = b;
    }

    /**
     * 通知所有插件页：节庆状态变了。由宿主在主题切换 / 强度变化后调用。
     * 仅当插件页宿主在前台时派发；失败静默。
     */
    public static void notifyChange(Context c) {
        try {
            HostBridge b = sHost;
            if (b == null) return;
            org.json.JSONObject o = new org.json.JSONObject(tokens(c));
            StringBuilder list = new StringBuilder();
            synchronized (SUBS) {
                for (String k : SUBS.keySet()) {
                    int nl = k.indexOf('\n');
                    if (nl <= 0) continue;
                    String pid = k.substring(0, nl);
                    String cb = k.substring(nl + 1);
                    String js = "window.__affFestival && window.__affFestival("
                            + o.toString() + "," + org.json.JSONObject.quote(cb) + ");";
                    b.evalJs(pid, js);
                    if (list.length() > 0) list.append(',');
                    list.append(pid);
                }
            }
            if (list.length() == 0) {
                // 没有显式订阅也广播一次：页面里自己挂 window.__affFestival 也能收到
                b.evalJs(null, "window.__affFestival && window.__affFestival(" + o.toString() + ");");
            }
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- 刷新

    /**
     * 重新解析节庆状态：把插件覆盖写进 FestivalTheme 的临时键，再走一遍 refresh。
     * 插件选择/取消主题、改强度之后调用。
     */
    public static void refresh(Context c) {
        try {
            FestivalTheme.applyOverride(overrideKeys(c));
            boolean was = FestivalTheme.active();
            int wasK = FestivalTheme.intensity();
            FestivalTheme.refresh(c);
            boolean now = FestivalTheme.active();
            boolean changed = was != now || wasK != FestivalTheme.intensity();
            if (changed) {
                try {
                    com.mineways.ui.MwFestival.INSTANCE.bump();
                } catch (Throwable ignored) {
                }
                notifyChange(c);
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * 进程启动 / 回到前台时调一次：把磁盘里的插件节庆覆盖装回静态字段并重算。
     * 放在 MainActivity.onResume 的 IconSwitch.apply 旁边 —— 否则进程重启后
     * sOverride 归零，主题包里的 festival 配置就丢了。
     */
    public static void boot(Context c) {
        try {
            FestivalTheme.applyOverride(overrideKeys(c));
        } catch (Throwable ignored) {
        }
    }
}
