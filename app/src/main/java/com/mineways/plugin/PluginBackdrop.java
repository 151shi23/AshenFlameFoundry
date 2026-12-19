package com.mineways.plugin;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;

/**
 * 主题自定义绘制层：让主题包 / 插件用 HTML + CSS + Canvas / SVG / WebGL 自己画背景与动画。
 *
 * <p>旧版主题只能返回令牌字段（accent / background / radius …），画不出东西。
 * 现在主题 JSON（或 JS 主题 {@code AFF.themeTokens()} 的返回值）里可以写：
 * <pre>
 * { "backdrop": "themes/backdrop.html", "backdropOpacity": 1.0 }
 * </pre>
 * 或直接给脚本：
 * <pre>
 * { "backdrop": "themes/backdrop.js" }
 * </pre>
 * 宿主在每个页面 onResume 时把这一层盖在窗口最上面（透明、不接收触摸），
 * 页面里的按钮、列表、滑动全部照常 —— 这一层只负责"画"。
 *
 * <p>绘制层里同样有 {@code AFF} 对象：
 * <ul>
 *   <li>{@code AFF.dark} —— 当前是否深色</li>
 *   <li>{@code AFF.tokens} —— 当前主题令牌（accent / bg / surface …）</li>
 *   <li>{@code AFF.setting(key, def)} —— 读取本插件在设置页登记的项</li>
 *   <li>{@code AFF.log(msg)} / {@code AFF.toast(msg)}</li>
 *   <li>{@code AFF.onResize(fn)} —— 尺寸变化回调</li>
 * </ul>
 *
 * <p><b>云控约束</b>：主题所属插件被停用 / 卸载 / 云端下架时，本层立刻移除；
 * 插件总开关关闭时同样移除。
 */
public final class PluginBackdrop {

    private static final String TAG = "aff_theme_backdrop";
    private static final int MAX_HTML = 512 * 1024;

    private PluginBackdrop() {
    }

    /** 每个 Activity resume 时调用：有背景绘制就挂上，没有就移除旧的。 */
    public static void attach(Activity a) {
        if (a == null) return;
        try {
            if (!PluginManager.systemOn()) {
                remove(a);
                return;
            }
            PluginThemes.Theme th = PluginThemes.selected(a);
            if (th == null || th.backdrop == null || th.backdrop.trim().isEmpty()) {
                remove(a);
                return;
            }
            PluginManager mgr = PluginManager.get(a);
            PluginPackage pkg = mgr.find(th.pluginId);
            if (pkg == null || !mgr.enabled(pkg)) {
                remove(a);
                return;
            }
            File dir = mgr.pluginDir(pkg);
            File f = new File(dir, PluginManifest.cleanRel(th.backdrop));
            if (!f.exists() || !f.isFile()) {
                remove(a);
                return;
            }
            View decor = a.getWindow().getDecorView();
            if (!(decor instanceof ViewGroup)) return;
            ViewGroup root = (ViewGroup) decor;
            boolean dark = false;
            try {
                dark = com.mineways.ui.MwTokens.INSTANCE.isDark();
            } catch (Throwable ignored) {
            }
            String key = pkg.id + "|" + th.backdrop + "|" + f.lastModified() + ":" + f.length()
                    + "|" + (dark ? "d" : "l") + "|" + th.backdropOpacity;
            View old = root.findViewWithTag(TAG);
            if (old != null && key.equals(old.getContentDescription())) {
                return;   // 已经是同一份，不重建（避免每次 resume 闪一下）
            }
            remove(a);
            String html = buildHtml(a, pkg, f, th, dark);
            if (html == null) return;

            BackdropView wv = new BackdropView(a);
            wv.setTag(TAG);
            wv.setContentDescription(key);
            wv.setBackgroundColor(Color.TRANSPARENT);
            wv.setVerticalScrollBarEnabled(false);
            wv.setHorizontalScrollBarEnabled(false);
            wv.setOverScrollMode(View.OVER_SCROLL_NEVER);
            wv.setFocusable(false);
            wv.setFocusableInTouchMode(false);
            wv.setClickable(false);
            if (Build.VERSION.SDK_INT >= 16) {
                wv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            }
            WebSettings st = wv.getSettings();
            st.setJavaScriptEnabled(true);
            st.setAllowFileAccess(true);
            st.setAllowContentAccess(false);
            st.setDomStorageEnabled(false);
            st.setDatabaseEnabled(false);
            st.setMediaPlaybackRequiresUserGesture(false);
            st.setCacheMode(WebSettings.LOAD_NO_CACHE);
            try {
                st.setAllowFileAccessFromFileURLs(true);
                st.setAllowUniversalAccessFromFileURLs(true);
            } catch (Throwable ignored) {
            }
            wv.setWebViewClient(new WebViewClient());
            wv.addJavascriptInterface(new PluginScript.Host(a.getApplicationContext(), pkg.id), "AFFHost");
            float op = 1f;
            try {
                op = Float.parseFloat(th.backdropOpacity);
            } catch (Throwable ignored) {
            }
            if (op < 0f) op = 0f;
            if (op > 1f) op = 1f;
            wv.setAlpha(op);
            wv.loadDataWithBaseURL("file://" + dir.getAbsolutePath() + "/", html, "text/html", "utf-8", null);
            root.addView(wv, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } catch (Throwable ignored) {
        }
    }

    /** 移除当前页面的绘制层。 */
    public static void remove(Activity a) {
        try {
            if (a == null) return;
            View decor = a.getWindow().getDecorView();
            if (!(decor instanceof ViewGroup)) return;
            ViewGroup root = (ViewGroup) decor;
            for (int i = root.getChildCount() - 1; i >= 0; i--) {
                View v = root.getChildAt(i);
                if (v instanceof BackdropView && TAG.equals(v.getTag())) {
                    root.removeViewAt(i);
                    try {
                        ((WebView) v).destroy();
                    } catch (Throwable ignored) {
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static String buildHtml(Context c, PluginPackage pkg, File f, PluginThemes.Theme th, boolean dark) {
        try {
            byte[] b = PluginInstaller.readEntry(new FileInputStream(f), MAX_HTML);
            if (b == null) return null;
            String body = new String(b, "UTF-8");
            JSONObject tokens = new JSONObject();
            try {
                tokens.put("pluginId", th.pluginId);
                tokens.put("name", th.name);
                tokens.put("accent", th.accent);
                tokens.put("background", th.background);
                tokens.put("surface", th.surface);
                tokens.put("textPrimary", th.textPrimary);
                tokens.put("textSecondary", th.textSecondary);
                tokens.put("radius", th.radius);
                tokens.put("gap", th.gap);
            } catch (Throwable ignored) {
            }
            String shim = "<script>\n"
                    + "window.AFF = {\n"
                    + "  dark: " + (dark ? "true" : "false") + ",\n"
                    + "  tokens: " + tokens.toString() + ",\n"
                    + "  pluginId: " + JSONObject.quote(pkg.id) + ",\n"
                    + "  setting: function(k, d) { try { return AFFHost.getSetting(String(k), d == null ? '' : String(d)); } catch (e) { return d == null ? '' : String(d); } },\n"
                    + "  log: function(m) { try { AFFHost.log(String(m)); } catch (e) {} },\n"
                    + "  toast: function(m) { try { AFFHost.toast(String(m)); } catch (e) {} },\n"
                    + "  _rs: [],\n"
                    + "  onResize: function(fn) { this._rs.push(fn); try { fn(window.innerWidth, window.innerHeight); } catch (e) {} },\n"
                    + "  _fireResize: function() { for (var i = 0; i < this._rs.length; i++) { try { this._rs[i](window.innerWidth, window.innerHeight); } catch (e) {} } }\n"
                    + "};\n"
                    + "window.addEventListener('resize', function() { try { AFF._fireResize(); } catch (e) {} });\n"
                    + "</script>\n";
            String lower = f.getName().toLowerCase();
            if (lower.endsWith(".js")) {
                return "<!doctype html><html><head><meta charset=\"utf-8\">"
                        + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1,maximum-scale=1\">"
                        + "<style>html,body{margin:0;padding:0;height:100%;background:transparent;overflow:hidden}</style>"
                        + shim
                        + "</head><body><script>\ntry{\n" + body + "\n}catch(e){try{AFFHost.log('backdrop error: '+e);}catch(x){}}\n</script></body></html>";
            }
            // HTML：把 shim 塞进 <head>（没有 head 就塞到最前面）
            int head = body.toLowerCase().indexOf("<head");
            if (head >= 0) {
                int end = body.indexOf('>', head);
                if (end > 0) {
                    return body.substring(0, end + 1) + shim + body.substring(end + 1);
                }
            }
            return shim + body;
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * 绘制层专用 WebView：永远不接收触摸，事件继续落到下面的真实控件上。
     * 放在窗口最上层是为了盖过各页面自己的不透明底色（Compose 页也能盖住）。
     */
    public static final class BackdropView extends WebView {
        BackdropView(Context c) {
            super(c);
        }

        @Override
        public boolean dispatchTouchEvent(android.view.MotionEvent ev) {
            return false;
        }

        @Override
        public boolean onTouchEvent(android.view.MotionEvent ev) {
            return false;
        }

        @Override
        public boolean onInterceptTouchEvent(android.view.MotionEvent ev) {
            return false;
        }
    }
}
