package com.mineways.plugin;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 扩展点注册表：插件向具名扩展点（slot / event / service / pipeline）登记条目，宿主与其它插件按点取用。
 *
 * <p>这是"扩展点地图"的落地：宿主页面在固定位置留一个点（如 {@code slot:about.bottom}），
 * 插件往这个点里插自己的条目，不需要宿主为每个插件写适配代码。
 *
 * <p>条目来源有两种：
 * <ul>
 *   <li>清单 {@code contributes.slots}（声明式）</li>
 *   <li>JS 运行时 {@code AFF.provide(point, id, title, desc)}（脚本式）</li>
 * </ul>
 * 取用时按插件是否启用过滤（云控停用/下架即失效）。
 */
public final class PluginExt {

    /** 一个扩展条目。 */
    public static final class Entry {
        public String point;
        public String id;
        public String title;
        public String desc;
        public String pluginId;
        public String action;   // open:page | url:<url> | service:<name> | component
        public String url;
        /** 声明式组件 JSON（action=component 时）：text / button / card / row / image / svg / switch / progress / spacer。 */
        public String json;
        /** 可选图标规格（SVG / 图片 / URL，与 PluginIcons 同一套写法）。 */
        public String icon;

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("point", point);
                o.put("id", id);
                o.put("title", title == null ? "" : title);
                o.put("desc", desc == null ? "" : desc);
                o.put("pluginId", pluginId == null ? "" : pluginId);
                o.put("action", action == null ? "" : action);
                o.put("url", url == null ? "" : url);
                if (json != null && !json.isEmpty()) o.put("json", json);
                if (icon != null && !icon.isEmpty()) o.put("icon", icon);
            } catch (Throwable ignored) {
            }
            return o;
        }
    }

    private static final Map<String, List<Entry>> REG = new HashMap<>();

    private PluginExt() {
    }

    public static void register(Entry e) {
        if (e == null || e.point == null || e.point.isEmpty()) return;
        synchronized (REG) {
            List<Entry> l = REG.get(e.point);
            if (l == null) {
                l = new ArrayList<>();
                REG.put(e.point, l);
            }
            // 同插件同 id 覆盖
            for (int i = l.size() - 1; i >= 0; i--) {
                Entry old = l.get(i);
                if (old.pluginId != null && old.pluginId.equals(e.pluginId)
                        && old.id != null && old.id.equals(e.id)) {
                    l.remove(i);
                }
            }
            l.add(e);
        }
    }

    public static void unregisterPlugin(String pluginId) {
        if (pluginId == null) return;
        synchronized (REG) {
            for (List<Entry> l : REG.values()) {
                l.removeIf(x -> pluginId.equals(x.pluginId));
            }
        }
    }

    /** 取某扩展点的全部启用条目（按插件启用状态过滤）。 */
    public static List<Entry> entries(Context c, String point) {
        List<Entry> out = new ArrayList<>();
        if (point == null) return out;
        List<Entry> all;
        synchronized (REG) {
            List<Entry> l = REG.get(point);
            all = l == null ? new ArrayList<>() : new ArrayList<>(l);
        }
        if (all.isEmpty()) return out;
        try {
            PluginManager mgr = PluginManager.get(c);
            for (Entry e : all) {
                PluginPackage p = mgr.find(e.pluginId);
                if (p != null && mgr.enabled(p)) out.add(e);
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    /** 从清单 contributes.slots 读取声明式条目并登记。 */
    public static void loadFromManifest(PluginPackage p) {
        if (p == null || p.manifest == null) return;
        try {
            JSONObject c = p.manifest.contributes;
            if (c == null) return;
            JSONArray arr = c.optJSONArray("slots");
            if (arr == null) return;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                Entry e = new Entry();
                e.pluginId = p.id;
                e.point = o.optString("point", "").trim();
                if (e.point.isEmpty()) e.point = o.optString("slot", "").trim();
                e.id = o.optString("id", "s" + i);
                e.title = o.optString("title", p.name);
                e.desc = o.optString("desc", "");
                e.action = o.optString("action", "open:page");
                e.url = o.optString("url", "");
                e.icon = o.optString("icon", "");
                Object js = o.opt("component");
                if (js == null) js = o.opt("json");
                if (js != null) e.json = String.valueOf(js);
                if (e.json != null && !e.json.isEmpty() && "open:page".equals(e.action)) {
                    e.action = "component";
                }
                register(e);
            }
        } catch (Throwable ignored) {
        }
    }

    /** 插件停用/卸载时清掉它的全部条目。 */
    public static void forget(String pluginId) {
        unregisterPlugin(pluginId);
    }
}
