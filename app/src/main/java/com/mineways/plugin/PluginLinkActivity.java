package com.mineways.plugin;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;

/**
 * 通用插件协议路由（软件适配插件的核心基础设施）。
 *
 * <p>宿主只注册一次 scheme，之后任何插件都能通过清单声明实现「网页 ↔ App」联动，
 * 不需要再为单个插件改原生。宿主不认识任何具体功能、域名或业务逻辑。
 *
 * <p>协议格式：{@code aff://<插件id>/<action>?任意参数}
 * <ul>
 *   <li>host = 插件 id（决定路由到哪个插件）</li>
 *   <li>path 第一段 = action（必须在插件清单 {@code contributes.links[].actions} 里声明）</li>
 *   <li>查询参数原样注入插件 JS（如 cb / feature / 任意扩展参数）</li>
 * </ul>
 *
 * <p>插件清单声明示例：
 * <pre>
 * "contributes": {
 *   "links": [{
 *     "actions": ["probe"],            // 允许的 action
 *     "script": "probe.js",            // 处理脚本（缺省用 manifest.script）
 *     "hosts": ["151shi23.github.io"], // 回调域名白名单（可选，有则校验 cb）
 *     "transparent": true,             // 透明页（默认 true）
 *     "timeout": 8000                  // 兜底结束毫秒
 *   }]
 * }
 * </pre>
 *
 * <p>插件 JS 拿到 {@code window.AFFLink = {state, args, action, decl}} 后自行判定，
 * 调 {@code AFFLink.done(ok, url)} 决定是否回调；宿主只守住清单白名单这条底线。
 */
public class PluginLinkActivity extends Activity {

    private final Handler main = new Handler(Looper.getMainLooper());
    private WebView web;
    private PluginPackage pkg;
    private JSONObject linkDecl;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Uri data = getIntent() == null ? null : getIntent().getData();
        if (data == null) { finish(); return; }

        // 新格式：aff://<插件id>/<action>?参数；兼容旧格式：affprobe://probe?plugin=<插件id>&...
        String pluginId = data.getHost();
        if (pluginId == null || pluginId.isEmpty() || "probe".equals(pluginId)) {
            String legacy = param(data, "plugin");
            if (!legacy.isEmpty()) pluginId = legacy;
        }
        String action = firstPath(data);
        if (action.isEmpty() || "probe".equals(action)) {
            String legacyAction = param(data, "action");
            if (!legacyAction.isEmpty()) action = legacyAction;
        }
        pkg = pluginId == null ? null : PluginManager.get(this).find(pluginId);
        if (pkg == null || pkg.manifest == null || !mgr().enabled(pkg)) { finish(); return; }

        // 找插件清单里声明的 link 规则（匹配 action）
        linkDecl = findLinkDecl(action);
        if (linkDecl == null) { finish(); return; }

        // 回调域名白名单（清单声明了 hosts 才校验 cb）
        String cb = param(data, "cb");
        if (!cb.isEmpty() && !allowedByDecl(cb)) { finish(); return; }

        try {
            JSONObject args = new JSONObject();
            for (String key : data.getQueryParameterNames()) args.put(key, param(data, key));
            args.put("__plugin", pkg.id);
            args.put("__action", action);

            String scriptRel = linkDecl.optString("script", pkg.manifest.script);
            File dir = mgr().pluginDir(pkg);
            File script = new File(dir, PluginManifest.cleanRel(scriptRel));
            byte[] jsb = PluginInstaller.readEntry(new java.io.FileInputStream(script), 2 * 1024 * 1024);
            String js = jsb == null ? "" : new String(jsb, "UTF-8");

            web = new WebView(this);
            WebSettings s = web.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true);
            web.addJavascriptInterface(new Bridge(), "AFFLink");
            web.setWebViewClient(new WebViewClient());

            String html = "<!doctype html><meta charset='utf-8'><script>"
                    + "window.AFFLinkHost={state:" + com.mineways.MinewaysApp.probeState(this)
                    + ",args:" + args.toString()
                    + ",action:" + JSONObject.quote(action)
                    + ",decl:" + linkDecl.toString() + "};"
                    + "</script><script>" + js + "</script>";
            web.loadDataWithBaseURL("file://" + dir.getAbsolutePath() + "/", html,
                    "text/html", "utf-8", null);

            int timeout = linkDecl.optInt("timeout", 8000);
            main.postDelayed(new Runnable() {
                @Override public void run() { finish(); }
            }, timeout);
        } catch (Throwable t) {
            finish();
        }
    }

    private PluginManager mgr() { return PluginManager.get(this); }

    /** 从 contributes.links 里找匹配 action 的声明；没声明 links 时用 manifest.script 兜底（兼容旧插件）。 */
    private JSONObject findLinkDecl(String action) {
        JSONArray links = pkg.manifest.contributes.optJSONArray("links");
        if (links == null) {
            // 兼容：清单有 probe 声明但没 links 的旧插件
            JSONObject probe = pkg.manifest.contributes.optJSONObject("probe");
            if (probe != null) {
                JSONObject o = new JSONObject();
                try {
                    o.put("script", pkg.manifest.script);
                    o.put("hosts", probe.optJSONArray("hosts"));
                    o.put("features", probe.optJSONObject("features"));
                    JSONArray acts = new JSONArray(); acts.put("probe"); o.put("actions", acts);
                } catch (Throwable ignored) {}
                return "probe".equals(action) ? o : null;
            }
            return null;
        }
        for (int i = 0; i < links.length(); i++) {
            JSONObject o = links.optJSONObject(i);
            if (o == null) continue;
            JSONArray acts = o.optJSONArray("actions");
            if (acts == null) continue;
            for (int j = 0; j < acts.length(); j++) {
                if (action.equals(acts.optString(j))) return o;
            }
        }
        return null;
    }

    private boolean allowedByDecl(String cb) {
        try {
            Uri u = Uri.parse(cb);
            String scheme = u.getScheme();
            if (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme)) return false;
            String host = u.getHost();
            if (host == null) return false;
            host = host.toLowerCase();
            JSONArray hosts = linkDecl.optJSONArray("hosts");
            if (hosts == null) return false;
            for (int i = 0; i < hosts.length(); i++) {
                String h = hosts.optString(i, "").trim().toLowerCase();
                if (!h.isEmpty() && (host.equals(h) || host.endsWith("." + h))) return true;
            }
        } catch (Throwable ignored) {}
        return false;
    }

    /** 插件 JS 的完整回调桥：打开 URL / 打开宿主功能 / 结束，全部走清单白名单校验。 */
    private final class Bridge {
        /** 判定完成：ok=true 时校验回调 URL 白名单后打开。 */
        @JavascriptInterface
        public void done(final boolean ok, final String callbackUrl) {
            main.post(new Runnable() {
                @Override public void run() {
                    if (ok && callbackUrl != null && allowedByDecl(callbackUrl)) {
                        try {
                            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(callbackUrl)));
                        } catch (Throwable ignored) {}
                    }
                    finish();
                }
            });
        }

        /** 打开宿主功能页（key 来自 hostTools() 列表），无需插件自己造 Intent。 */
        @JavascriptInterface
        public void openTool(final String key, final String argsJson) {
            main.post(new Runnable() {
                @Override public void run() {
                    try { PluginBridge.openToolStatic(PluginLinkActivity.this, key, argsJson); }
                    catch (Throwable ignored) {}
                }
            });
        }

        /** 直接打开外部 URL（仍受清单 hosts 白名单约束）。 */
        @JavascriptInterface
        public void openUrl(final String url) {
            main.post(new Runnable() {
                @Override public void run() {
                    if (url != null && allowedByDecl(url)) {
                        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
                        catch (Throwable ignored) {}
                    }
                }
            });
        }

        /** 结束透明页（插件判定不生效时主动调用，不必等兜底）。 */
        @JavascriptInterface
        public void close() {
            main.post(new Runnable() {
                @Override public void run() { finish(); }
            });
        }
    }

    private static String firstPath(Uri u) {
        try {
            String p = u.getPath();
            if (p == null) return "";
            String[] seg = p.split("/");
            for (String s : seg) if (!s.isEmpty()) return s;
        } catch (Throwable ignored) {}
        return "";
    }

    private static String param(Uri u, String key) {
        try {
            String v = u.getQueryParameter(key);
            return v == null ? "" : v.trim();
        } catch (Throwable t) { return ""; }
    }

    @Override
    protected void onDestroy() {
        try {
            if (web != null) { web.removeJavascriptInterface("AFFLink"); web.destroy(); }
        } catch (Throwable ignored) {}
        super.onDestroy();
    }
}
