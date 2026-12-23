package com.mineways.plugin;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 插件设置项：让插件把自己的开关 / 选项 / 输入框 / 按钮挂进「个性化（界面与主题）」设置页。
 *
 * <p>两种声明方式，效果一样：
 * <ul>
 *   <li>清单 {@code contributes.settings}（静态数组）</li>
 *   <li>JS 运行时 {@code AFF.defineSetting({...})}（动态登记，需插件带 script）</li>
 * </ul>
 *
 * <p>每个设置项：
 * <pre>
 * {
 *   "key": "glow",                 // 必填，插件内唯一
 *   "title": "霓虹描边",
 *   "desc": "给卡片加一圈发光边",
 *   "type": "switch",              // switch | choice | text | button | info
 *   "default": true,               // switch 用 true/false；其余用字符串
 *   "options": [                   // choice 专用；可写 ["a","b"] 或 [{"value":"a","label":"甲"}]
 *     { "value": "soft", "label": "柔和" },
 *     { "value": "hard", "label": "锐利" }
 *   ],
 *   "service": "myplugin.reset"    // button 专用：点击时调用该服务
 * }
 * </pre>
 *
 * <p>取值落在 SharedPreferences（{@code aff_plugin_settings}），键为
 * {@code <pluginId>.<key>}；插件通过 {@code AFF.getSetting(key, def)} /
 * {@code AFF.setSetting(key, value)} 读写同一份数据。插件停用 / 卸载 / 云控下架后
 * 它的设置项立刻从设置页消失，值保留（重新启用后还在）。
 */
public final class PluginSettings {

    private static final String PREFS = "aff_plugin_settings";

    /** JS 动态登记的定义：pluginId -> (key -> item)。 */
    private static final Map<String, Map<String, JSONObject>> JS_DEFS = new HashMap<>();

    private PluginSettings() {
    }

    // ---------------------------------------------------------------- 注册

    /** 由 JS 运行时 AFF.defineSetting 调用：登记（或覆盖）一个设置项。 */
    public static void defineFromJs(String pluginId, String json) {
        if (pluginId == null || json == null || json.trim().isEmpty()) return;
        try {
            JSONObject one;
            String t = json.trim();
            if (t.startsWith("[")) {
                JSONArray arr = new JSONArray(t);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null) defineOne(pluginId, o);
                }
                return;
            }
            one = new JSONObject(t);
            defineOne(pluginId, one);
        } catch (Throwable ignored) {
        }
    }

    private static void defineOne(String pluginId, JSONObject o) {
        String key = o.optString("key", "").trim();
        if (key.isEmpty()) return;
        synchronized (JS_DEFS) {
            Map<String, JSONObject> m = JS_DEFS.get(pluginId);
            if (m == null) {
                m = new LinkedHashMap<>();
                JS_DEFS.put(pluginId, m);
            }
            m.put(key, o);
        }
    }

    /** 插件停用 / 卸载 / 云控下架时清掉它动态登记的项（清单里的项按启用状态自动隐藏）。 */
    public static void forget(String pluginId) {
        if (pluginId == null) return;
        synchronized (JS_DEFS) {
            JS_DEFS.remove(pluginId);
        }
    }

    // ---------------------------------------------------------------- 取值 / 存值

    public static String get(Context c, String pluginId, String key, String def) {
        if (c == null || pluginId == null || key == null) return def;
        try {
            SharedPreferences sp = c.getApplicationContext()
                    .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            return sp.getString(pluginId + "." + key, def);
        } catch (Throwable t) {
            return def;
        }
    }

    public static boolean getBool(Context c, String pluginId, String key, boolean def) {
        String v = get(c, pluginId, key, def ? "true" : "false");
        return "true".equalsIgnoreCase(v) || "1".equals(v) || "on".equalsIgnoreCase(v);
    }

    public static int getInt(Context c, String pluginId, String key, int def) {
        try {
            return Integer.parseInt(get(c, pluginId, key, String.valueOf(def)).trim());
        } catch (Throwable t) {
            return def;
        }
    }

    public static void set(Context c, String pluginId, String key, String value) {
        if (c == null || pluginId == null || key == null) return;
        try {
            c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putString(pluginId + "." + key, value == null ? "" : value).apply();
        } catch (Throwable ignored) {
        }
    }

    /** 某插件的全部设置项当前值（JSON 对象），给插件一次性读取。 */
    public static JSONObject all(Context c, String pluginId) {
        JSONObject out = new JSONObject();
        try {
            for (JSONObject it : itemsOf(c, pluginId, false)) {
                String k = it.optString("key", "");
                if (k.isEmpty()) continue;
                out.put(k, it.optString("value", ""));
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    // ---------------------------------------------------------------- 给设置页用

    /** 全部启用插件的设置项（按插件顺序，已填好当前值）。 */
    public static List<JSONObject> items(Context c) {
        List<JSONObject> out = new ArrayList<>();
        try {
            PluginManager mgr = PluginManager.get(c);
            for (PluginPackage p : mgr.enabledList()) {
                out.addAll(itemsOf(c, p.id, true));
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    /** 单个插件的全部设置项（带 pluginId / pluginName / value），供插件设置页用。 */
    public static List<JSONObject> itemsFor(Context c, String pluginId) {
        // 停用的插件也返回它的设置项：插件设置页允许在停用状态下查看 / 预改，启用后生效
        return itemsOf(c, pluginId, true, false);
    }

    /** 把某个插件的全部设置恢复默认（删掉它写在 SharedPreferences 里的所有键）。 */
    public static void resetAll(Context c, String pluginId) {
        if (c == null || pluginId == null) return;
        try {
            SharedPreferences sp = c.getApplicationContext()
                    .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            SharedPreferences.Editor ed = sp.edit();
            String pre = pluginId + ".";
            for (String k : sp.getAll().keySet()) {
                if (k != null && k.startsWith(pre)) ed.remove(k);
            }
            ed.apply();
        } catch (Throwable ignored) {
        }
    }

    private static List<JSONObject> itemsOf(Context c, String pluginId, boolean withMeta) {
        return itemsOf(c, pluginId, withMeta, true);
    }

    private static List<JSONObject> itemsOf(Context c, String pluginId, boolean withMeta,
            boolean requireEnabled) {
        List<JSONObject> out = new ArrayList<>();
        try {
            PluginManager mgr = PluginManager.get(c);
            PluginPackage p = mgr.find(pluginId);
            if (p == null) return out;
            if (requireEnabled && !mgr.enabled(p)) return out;
            Map<String, JSONObject> defs = new LinkedHashMap<>();
            if (p.manifest != null && p.manifest.contributes != null) {
                JSONArray arr = p.manifest.contributes.optJSONArray("settings");
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.optJSONObject(i);
                        if (o == null) continue;
                        String k = o.optString("key", "").trim();
                        if (!k.isEmpty()) defs.put(k, o);
                    }
                }
            }
            synchronized (JS_DEFS) {
                Map<String, JSONObject> m = JS_DEFS.get(pluginId);
                if (m != null) {
                    for (Map.Entry<String, JSONObject> e : m.entrySet()) {
                        if (!defs.containsKey(e.getKey())) defs.put(e.getKey(), e.getValue());
                    }
                }
            }
            for (Map.Entry<String, JSONObject> e : defs.entrySet()) {
                JSONObject o = e.getValue();
                JSONObject item = new JSONObject(o.toString());
                String key = e.getKey();
                String type = item.optString("type", "switch").trim().toLowerCase();
                if (type.isEmpty()) type = "switch";
                item.put("type", type);
                item.put("key", key);
                item.put("pluginId", pluginId);
                if (withMeta) {
                    item.put("pluginName", p.name == null ? pluginId : p.name);
                }
                String def = String.valueOf(item.opt("default") == null ? "" : item.opt("default"));
                if ("switch".equals(type)) {
                    if (def.isEmpty()) def = "false";
                    item.put("default", def);
                } else if ("choice".equals(type) && def.isEmpty()) {
                    // 没写 default 的选项：默认取第一个，避免界面上一项都没选中
                    try {
                        JSONArray opts = item.optJSONArray("options");
                        if (opts != null && opts.length() > 0) {
                            Object v0 = opts.opt(0);
                            if (v0 instanceof JSONObject) def = ((JSONObject) v0).optString("value", "");
                            else if (v0 != null) def = String.valueOf(v0);
                        }
                    } catch (Throwable ignored) {
                    }
                    item.put("default", def);
                }
                if (!item.has("title")) item.put("title", key);
                item.put("value", get(c, pluginId, key, def));
                out.add(item);
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    /** 把 choice 的 options 归一化成 [{value,label}] 数组字符串，给 Kotlin 侧直接解析。 */
    public static String optionsJson(JSONObject item) {
        JSONArray out = new JSONArray();
        try {
            JSONArray opts = item.optJSONArray("options");
            if (opts != null) {
                for (int i = 0; i < opts.length(); i++) {
                    Object v = opts.opt(i);
                    JSONObject o = new JSONObject();
                    if (v instanceof JSONObject) {
                        JSONObject src = (JSONObject) v;
                        String val = src.optString("value", "");
                        o.put("value", val);
                        o.put("label", src.optString("label", val));
                    } else if (v != null) {
                        o.put("value", String.valueOf(v));
                        o.put("label", String.valueOf(v));
                    }
                    out.put(o);
                }
            }
        } catch (Throwable ignored) {
        }
        return out.toString();
    }

    /** 诊断用：当前所有已登记的 key 列表。 */
    public static JSONObject dump(Context c) {
        JSONObject out = new JSONObject();
        try {
            Iterator<JSONObject> it = items(c).iterator();
            while (it.hasNext()) {
                JSONObject o = it.next();
                out.put(o.optString("pluginId") + "." + o.optString("key"), o.optString("value"));
            }
        } catch (Throwable ignored) {
        }
        return out;
    }
}
