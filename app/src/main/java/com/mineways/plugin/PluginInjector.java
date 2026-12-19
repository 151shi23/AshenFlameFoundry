package com.mineways.plugin;

import android.content.Context;
import android.webkit.WebView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;

/**
 * WebView 页面注入：按安装顺序把 contributors.inject 的 css/js 内联追加到页面。
 *
 * <p>只对 WebView 承载的页面生效（插件页、在线工具页），原生页面无法注入。
 * 同一注入连续失败 3 次 → 熔断停用该注入（不影响插件其余功能）。
 */
public final class PluginInjector {

    private static final String PREFS = "aff_plugins";

    private PluginInjector() {
    }

    /**
     * @param pageKey 页面标识：插件页传 plugin id；在线工具页可传 "web"
     */
    public static void applyTo(Context ctx, WebView web, String pluginId, String pageKey) {
        if (ctx == null || web == null) return;
        try {
            PluginManager mgr = PluginManager.get(ctx);
            for (PluginPackage p : mgr.all()) {
                if (!mgr.enabled(p) || p.manifest == null) continue;
                JSONArray arr = p.manifest.contributes.optJSONArray("inject");
                if (arr == null) continue;
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject it = arr.optJSONObject(i);
                    if (it == null) continue;
                    if (!matchPages(it.optJSONArray("pages"), pageKey, p.id)) continue;
                    String failKey = "inject_fail_" + PluginManifest.flagId(p.id) + "_" + i;
                    int fails = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(failKey, 0);
                    if (fails >= 3) continue;
                    boolean ok = injectOne(ctx, web, mgr.pluginDir(p), it.optString("css", ""), false)
                            & injectOne(ctx, web, mgr.pluginDir(p), it.optString("js", ""), true);
                    ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                            .putInt(failKey, ok ? 0 : fails + 1).apply();
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static boolean matchPages(JSONArray pages, String pageKey, String pluginId) {
        if (pages == null || pages.length() == 0) return true;
        for (int i = 0; i < pages.length(); i++) {
            String pat = pages.optString(i, "").trim();
            if (pat.isEmpty()) continue;
            if ("*".equals(pat) || "web:*".equals(pat) || pat.equals(pageKey)
                    || (pluginId != null && pat.equals(pluginId))) return true;
            if (pat.endsWith("*")) {
                String pre = pat.substring(0, pat.length() - 1);
                if ((pageKey != null && pageKey.startsWith(pre))
                        || (pluginId != null && pluginId.startsWith(pre))) return true;
            }
        }
        return false;
    }

    private static boolean injectOne(Context ctx, WebView web, File dir, String rel, boolean js) {
        if (rel == null || rel.trim().isEmpty()) return true;
        try {
            File f = new File(dir, PluginManifest.cleanRel(rel));
            if (!f.exists()) {
                return false;
            }
            byte[] b = PluginInstaller.readEntry(new FileInputStream(f), 8L * 1024 * 1024);
            if (b == null) return false;
            String content = new String(b, "UTF-8");
            if (js) {
                web.evaluateJavascript("(function(){" + content + "})();", null);
            } else {
                String quoted = JSONObject.quote(content);
                web.evaluateJavascript("(function(){var s=document.createElement('style');s.textContent=" + quoted + ";(document.head||document.documentElement).appendChild(s);})();", null);
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
