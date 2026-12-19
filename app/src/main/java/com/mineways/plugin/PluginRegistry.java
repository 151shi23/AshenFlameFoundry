package com.mineways.plugin;

import android.content.Context;
import android.content.Intent;

import com.mineways.R;
import com.mineways.home.HomeIndex;
import com.mineways.localfeat.LocalFeature;
import com.mineways.localfeat.LocalFeatures;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 插件投影层：把插件声明的 tools / sites 投影成 LocalFeature 与 HomeIndex.Row。
 *
 * <p>投影后自动继承云控（{@code plugin_<id>_on}）、本地开关、门禁；首页通过
 * {@code HomeIndex.Row.iconKey = 投影 key} 找到对应 LocalFeature 的 Intent 与图标。
 */
public final class PluginRegistry {

    public static final String PREFIX = "plugin_";
    public static final String CENTER_KEY = "plugin_center";

    private PluginRegistry() {
    }

    public static String normKey(String s) {
        return s == null ? "" : s.replaceAll("[^a-zA-Z0-9_]", "_").toLowerCase(Locale.ROOT);
    }

    /** 投影到 LocalFeatures（会先清掉上一次的插件投影）。 */
    public static void project(Context c) {
        if (c == null) return;
        final PluginManager mgr = PluginManager.get(c);
        LocalFeatures.removeByPrefix(PREFIX);
        if (!PluginManager.systemOn()) {
            return;
        }
        if (PluginManager.centerOn()) {
            LocalFeatures.add(new LocalFeature.Builder(CENTER_KEY, "插件中心",
                    "导入与管理插件：网页功能、站点合集、主题与内容包", R.drawable.ic_plugin,
                    PluginCenterActivity.class)
                    .flag("plugin_center_on", true)
                    .build());
        }
        List<PluginPackage> active = new ArrayList<>();
        for (final PluginPackage p : mgr.all()) {
            if (!mgr.enabled(p) || p.manifest == null) continue;
            active.add(p);
            JSONArray tools = p.manifest.contributes.optJSONArray("tools");
            if (tools == null) continue;
            for (int i = 0; i < tools.length(); i++) {
                JSONObject t = tools.optJSONObject(i);
                if (t == null) continue;
                String tk = t.optString("key", "tool" + i).trim();
                if (tk.isEmpty()) tk = "tool" + i;
                final String toolKey = tk;
                String title = t.optString("title", p.name).trim();
                String desc = t.optString("desc", "").trim();
                String key = featureKey(p.id, toolKey);
                LocalFeatures.add(new LocalFeature.Builder(key, title, desc, R.drawable.ic_plugin, null)
                        .flag(mgr.flagKey(p), true)
                        .intent(new LocalFeature.IntentFactory() {
                            @Override
                            public Intent make(Context ctx) {
                                return PluginHostActivity.intent(ctx, p.id, toolKey);
                            }
                        })
                        .build());
            }
        }
        // 元数据覆盖：contributes.overrides 可改内置/插件条目的标题与描述
        for (PluginPackage p : active) {
            JSONArray ov = p.manifest.contributes.optJSONArray("overrides");
            if (ov == null) continue;
            for (int i = 0; i < ov.length(); i++) {
                JSONObject o = ov.optJSONObject(i);
                if (o == null) continue;
                String target = o.optString("target", "").trim();
                if (target.isEmpty()) continue;
                LocalFeatures.override(target, o.optString("title", ""), o.optString("desc", ""), 0);
            }
        }
    }

    public static String featureKey(String pluginId, String toolKey) {
        return PREFIX + PluginManifest.flagId(pluginId) + "_" + normKey(toolKey);
    }

    /** 给 MainActivity.rows() 追加的行：插件工具（本地）+ 插件站点（网页）。 */
    public static List<HomeIndex.Row> rows(Context c) {
        List<HomeIndex.Row> out = new ArrayList<>();
        if (c == null || !PluginManager.systemOn()) return out;
        PluginManager mgr = PluginManager.get(c);
        for (PluginPackage p : mgr.all()) {
            if (!mgr.enabled(p) || p.manifest == null) continue;
            JSONArray tools = p.manifest.contributes.optJSONArray("tools");
            if (tools != null) {
                for (int i = 0; i < tools.length(); i++) {
                    JSONObject t = tools.optJSONObject(i);
                    if (t == null) continue;
                    String tk = t.optString("key", "tool" + i).trim();
                    if (tk.isEmpty()) tk = "tool" + i;
                    String title = t.optString("title", p.name).trim();
                    String desc = t.optString("desc", "").trim();
                    out.add(new HomeIndex.Row(title, desc, featureKey(p.id, tk), "free local", "", false, ""));
                }
            }
            JSONArray sites = p.manifest.contributes.optJSONArray("sites");
            if (sites != null) {
                for (int i = 0; i < sites.length(); i++) {
                    JSONObject s = sites.optJSONObject(i);
                    if (s == null) continue;
                    String url = s.optString("url", "").trim();
                    if (url.isEmpty()) continue;
                    String title = s.optString("title", p.name).trim();
                    String desc = s.optString("desc", "").trim();
                    String cat = s.optString("cat", "w_sinc").trim();
                    if (cat.isEmpty()) cat = "w_sinc";
                    out.add(new HomeIndex.Row(title, desc, "preview", "free web", cat, true, url));
                }
            }
        }
        return out;
    }
}
