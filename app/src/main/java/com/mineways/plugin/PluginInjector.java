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
            // 先注入宿主节庆 CSS 变量：插件页什么都不用写就能用 var(--aff-accent) 等跟随新春主题。
            // 放在最前，插件自己的 inject CSS 可以覆盖它。
            injectFestivalVars(ctx, web);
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

    /**
     * 宿主节庆 CSS 变量：把当前令牌以 CSS 自定义属性塞进插件页 / 在线页。
     *
     * <p>插件只要写 <code>background: var(--aff-bg); color: var(--aff-ink);
     * border:1px solid var(--aff-gilt)</code> 就自动跟随新春主题（玄黑/宣纸、朱砂、鎏金）。
     * 非节日期间这些变量回落到宿主常规令牌，不用写两套。
     */
    private static void injectFestivalVars(Context ctx, WebView web) {
        try {
            JSONObject t = new JSONObject(com.mineways.newyear.FestivalApi.tokens(ctx));
            String css = ":root{"
                    + "--aff-accent:" + t.optString("accent", "#4f8cff") + ";"
                    + "--aff-accent2:" + t.optString("gilt", "#C8A265") + ";"
                    + "--aff-gilt:" + t.optString("gilt", "#C8A265") + ";"
                    + "--aff-gilt-hi:" + t.optString("giltHi", "#E9D2A0") + ";"
                    + "--aff-bg:" + t.optString("bg", "#000000") + ";"
                    + "--aff-ink:" + t.optString("text", "#ffffff") + ";"
                    + "--aff-on-accent:" + t.optString("onAccent", "#ffffff") + ";"
                    + "--aff-flow:" + t.optString("flow", "#D9A45B") + ";"
                    + "--aff-festival:" + (t.optBoolean("festival", false) ? "1" : "0") + ";"
                    + "--aff-window:'" + t.optString("window", "newyear") + "';"
                    + "}\n"
                    + "html[data-aff-festival=\"1\"] body{background-color:var(--aff-bg);}\n"
                    // 通用按钮：插件页用 class="aff-btn" 即自动朱砂实底 + 白字（节日态）
                    + ".aff-btn{background:var(--aff-accent);color:var(--aff-on-accent);"
                    + "border:1px solid transparent;border-radius:10px;}\n"
                    + ".aff-card{border-color:var(--aff-gilt) !important;}\n";
            String quoted = JSONObject.quote(css);
            String flag = t.optBoolean("festival", false) ? "true" : "false";
            web.evaluateJavascript("(function(){try{"
                    + "var s=document.createElement('style');s.id='aff-festival-vars';s.textContent=" + quoted
                    + ";(document.head||document.documentElement).appendChild(s);"
                    + "document.documentElement.setAttribute('data-aff-festival'," + flag + ");"
                    + "document.documentElement.style.setProperty('--aff-accent2'," 
                    + JSONObject.quote(t.optString("gilt", "#C8A265")) + ");"
                    + "}catch(e){}})();", null);
        } catch (Throwable ignored) {
        }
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
