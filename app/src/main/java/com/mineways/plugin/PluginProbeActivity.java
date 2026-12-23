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
 * 通用协议探测页（入口全开）：GitHub Pages 上的按钮通过
 * {@code affprobe://probe?plugin=<插件id>&cb=<回调URL>&...任意参数} 唤起本页。
 *
 * <p>宿主只做三件事，不写死任何插件/域名/功能判定：
 * <ol>
 *   <li>按 {@code plugin} 找到已启用插件；</li>
 *   <li>校验回调 URL 在该插件清单 {@code contributes.probe.hosts} 声明的白名单内（底线：仅 http/https）；</li>
 *   <li>把全部查询参数 + 宿主状态注入透明 WebView，加载插件脚本，由插件 JS 判定并调用
 *       {@code AFFProbe.done(ok, callbackUrl)} 决定是否回调。</li>
 * </ol>
 *
 * <p>判定逻辑、支持哪些功能、回调地址怎么拼——全部由插件决定，宿主不认识任何具体功能。
 * 8 秒兜底静默结束，绝不留透明页在后台。
 */
public class PluginProbeActivity extends Activity {

    private final Handler main = new Handler(Looper.getMainLooper());
    private WebView web;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Uri data = getIntent() == null ? null : getIntent().getData();
        final String pluginId = data == null ? "" : val(data, "plugin");
        final String cb = data == null ? "" : val(data, "cb");

        PluginManager mgr = PluginManager.get(this);
        final PluginPackage pkg = pluginId.isEmpty() ? null : mgr.find(pluginId);
        if (pkg == null || pkg.manifest == null || !mgr.enabled(pkg)
                || pkg.manifest.script == null || pkg.manifest.script.isEmpty()) {
            finish();
            return;
        }
        // 白名单来自插件自己的声明；宿主只保留「必须是 http(s)」这条底线
        if (!allowedByManifest(pkg, cb)) {
            finish();
            return;
        }

        try {
            // 收集全部查询参数打包给插件（功能、来源、任意扩展参数）
            JSONObject args = new JSONObject();
            for (String key : data.getQueryParameterNames()) {
                args.put(key, val(data, key));
            }
            args.put("cb", cb);
            args.put("__plugin", pkg.id);

            web = new WebView(this);
            WebSettings s = web.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true);
            web.addJavascriptInterface(new Bridge(), "AFFProbe");
            web.setWebViewClient(new WebViewClient());

            File dir = mgr.pluginDir(pkg);
            File script = new File(dir, PluginManifest.cleanRel(pkg.manifest.script));
            byte[] jsb = PluginInstaller.readEntry(new java.io.FileInputStream(script), 2 * 1024 * 1024);
            String js = jsb == null ? "" : new String(jsb, "UTF-8");
            // 插件清单里声明的 capabilities（features 表等）整段注入，供插件 JS 动态判定
            JSONObject probeDecl = pkg.manifest.contributes.optJSONObject("probe");
            String decl = probeDecl == null ? "{}" : probeDecl.toString();
            // 注入宿主状态 + 参数 + 清单声明；插件脚本内容直接内联
            String html = "<!doctype html><meta charset='utf-8'><script>"
                    + "window.AFFProbeHost={state:" + com.mineways.MinewaysApp.probeState(this) + ",args:"
                    + args.toString() + ",decl:" + decl + "};"
                    + "</script><script>" + js + "</script>";
            web.loadDataWithBaseURL("file://" + dir.getAbsolutePath() + "/", html,
                    "text/html", "utf-8", null);
            main.postDelayed(new Runnable() {
                @Override public void run() { finish(); }
            }, 8000L);
        } catch (Throwable t) {
            finish();
        }
    }

    /** 插件 JS 调 AFFProbe.done(ok, callbackUrl)：ok=true 时打开回调页。 */
    private final class Bridge {
        @JavascriptInterface
        public void done(final boolean ok, final String callbackUrl) {
            main.post(new Runnable() {
                @Override public void run() {
                    if (ok && callbackUrl != null && allowedByManifest(pkgOfThis(), callbackUrl)) {
                        try {
                            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(callbackUrl)));
                        } catch (Throwable ignored) {
                        }
                    }
                    finish();
                }
            });
        }
    }

    // Bridge 需要再校验一次回调（防止 JS 被篡改后回调到别处）
    private PluginPackage pkgOfThis() {
        try {
            Uri d = getIntent() == null ? null : getIntent().getData();
            String id = d == null ? "" : val(d, "plugin");
            return id.isEmpty() ? null : PluginManager.get(this).find(id);
        } catch (Throwable t) {
            return null;
        }
    }

    private static String val(Uri u, String key) {
        try {
            String v = u.getQueryParameter(key);
            return v == null ? "" : v.trim();
        } catch (Throwable t) {
            return "";
        }
    }

    /** 白名单来自插件清单 contributes.probe.hosts（数组，域名或域名后缀）。 */
    private static boolean allowedByManifest(PluginPackage pkg, String cb) {
        if (pkg == null || pkg.manifest == null) return false;
        try {
            Uri u = Uri.parse(cb);
            String scheme = u.getScheme();
            if (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme)) return false;
            String host = u.getHost();
            if (host == null) return false;
            host = host.toLowerCase();
            JSONObject probe = pkg.manifest.contributes.optJSONObject("probe");
            if (probe == null) return false;
            JSONArray hosts = probe.optJSONArray("hosts");
            if (hosts == null) return false;
            for (int i = 0; i < hosts.length(); i++) {
                String h = hosts.optString(i, "").trim().toLowerCase();
                if (h.isEmpty()) continue;
                if (host.equals(h) || host.endsWith("." + h)) return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    @Override
    protected void onDestroy() {
        try {
            if (web != null) {
                web.removeJavascriptInterface("AFFProbe");
                web.destroy();
            }
        } catch (Throwable ignored) {
        }
        super.onDestroy();
    }
}
