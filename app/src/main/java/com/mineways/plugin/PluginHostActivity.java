package com.mineways.plugin;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JsResult;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.mineways.kit.FeedbackKit;
import com.mineways.ui.MwViews;

import org.json.JSONObject;

import java.io.File;

/**
 * 网页插件宿主：file:// 加载插件入口页，顶部显示来源条（插件名/版本/作者），
 * 通过 {@link PluginBridge} 暴露 window.AFFPlugin 能力。
 *
 * <p><b>整页接管模式（{@link #EXTRA_OVERRIDE} 非空，5.72 起）</b>：不画宿主顶栏与来源条，
 * WebView 直接铺满并把状态栏 / 导航栏染成主题背景色，由插件页自绘微信风格导航栏（带返回）。
 * 插件停用、卸载、页面主文档加载失败时立即回落到原生页面（{@link #fallbackToNative()}）。
 */
public class PluginHostActivity extends Activity {

    public static final String EXTRA_ID = "plugin_id";
    public static final String EXTRA_PAGE = "plugin_page";
    /** 整页接管模式：值为被替换的原生页面类名（仅用于显示来源 / 诊断 / 失败回落）。 */
    public static final String EXTRA_OVERRIDE = "plugin_override";

    private WebView web;
    private PluginPackage pkg;
    private PluginBridge bridge;
    private boolean pageFailed;
    private boolean overrideMode;
    private boolean fallbackTried;

    public static Intent intent(Context c, String pluginId, String page) {
        Intent i = new Intent(c, PluginHostActivity.class);
        i.putExtra(EXTRA_ID, pluginId);
        if (page != null) i.putExtra(EXTRA_PAGE, page);
        return i;
    }

    /**
     * 直接打开原生页面（绕过页面接管，不经过 MainActivity.startActivity 的 override 拦截）。
     * 只允许任务 / 消息 / 插件 / 存储四个中心，防止插件借它打开任意宿主 Activity。
     */
    public static boolean openNative(Context c, String target) {
        if (c == null || target == null) return false;
        String t = target.trim();
        if (t.isEmpty()) return false;
        String low = t.toLowerCase(java.util.Locale.ROOT);
        String cls;
        if (low.equals("jobs") || low.equals("job") || low.equals("jobcenter")
                || low.equals("jobcenteractivity") || low.equals("com.mineways.jobs.jobcenteractivity")) {
            cls = "com.mineways.jobs.JobCenterActivity";
        } else if (low.equals("inbox") || low.equals("message") || low.equals("messages")
                || low.equals("inboxactivity") || low.equals("com.mineways.inboxactivity")) {
            cls = "com.mineways.InboxActivity";
        } else if (low.equals("plugin") || low.equals("plugins") || low.equals("plugincenter")
                || low.equals("plugincenteractivity")
                || low.equals("com.mineways.plugin.plugincenteractivity")) {
            cls = "com.mineways.plugin.PluginCenterActivity";
        } else if (low.equals("storage") || low.equals("storagecenter")
                || low.equals("storagecenteractivity")
                || low.equals("com.mineways.storage.storagecenteractivity")) {
            cls = "com.mineways.storage.StorageCenterActivity";
        } else {
            return false;
        }
        try {
            Intent i = new Intent(c, Class.forName(cls));
            if (!(c instanceof Activity)) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String id = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_ID);
        PluginManager mgr = PluginManager.get(this);
        pkg = mgr.find(id);
        if (pkg == null || pkg.manifest == null) {
            FeedbackKit.toast(this, "插件不存在或已卸载");
            finish();
            return;
        }
        if (!mgr.enabled(pkg)) {
            FeedbackKit.toast(this, "插件已被停用或已被云端关闭");
            finish();
            return;
        }
        String ov = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_OVERRIDE);
        overrideMode = ov != null && !ov.isEmpty();
        applyOrientation(pkg.manifest.screenOrientation);
        setContentView(buildUi());
        if (overrideMode) applyOverrideChrome();
        loadEntry();
        // 节庆广播入口：宿主切主题 / 改强度时，FestivalApi 通过这里把新令牌打给插件页
        com.mineways.newyear.FestivalApi.setHostBridge(new com.mineways.newyear.FestivalApi.HostBridge() {
            @Override
            public void evalJs(String pluginId, final String js) {
                if (web == null || isFinishing()) return;
                if (pluginId != null && PluginHostActivity.this.pkg != null
                        && !pluginId.equals(PluginHostActivity.this.pkg.id)) {
                    return;
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            if (web != null) web.evaluateJavascript(js, null);
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }
        });
    }

    private void applyOrientation(String o) {
        try {
            if ("portrait".equals(o)) {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
            } else if ("landscape".equals(o)) {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
            } else {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
            }
        } catch (Throwable ignored) {
        }
    }

    /** 整页接管：状态栏 / 导航栏染成当前主题背景色，图标深浅跟随主题。 */
    private void applyOverrideChrome() {
        try {
            JSONObject th = themeSnapshot();
            int bg = parseThemeColor(th.optString("bg", ""), MwViews.bg(this));
            int nav = parseThemeColor(th.optString("navBg", ""), bg);
            boolean light = !th.optBoolean("dark", MwViews.isDark(this));
            android.view.Window w = getWindow();
            w.setStatusBarColor(bg);
            w.setNavigationBarColor(nav);
            View dv = w.getDecorView();
            int flags = dv.getSystemUiVisibility();
            if (light) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (android.os.Build.VERSION.SDK_INT >= 26) {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
            } else {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (android.os.Build.VERSION.SDK_INT >= 26) {
                    flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
            }
            dv.setSystemUiVisibility(flags);
        } catch (Throwable ignored) {
        }
    }

    private int parseThemeColor(String value, int fallback) {
        try {
            String s = value == null ? "" : value.trim();
            return s.isEmpty() ? fallback : Color.parseColor(s);
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    /** 生成 WebView 与整页系统栏共用的完整主题快照。 */
    private JSONObject themeSnapshot() {
        JSONObject th = new JSONObject();
        try {
            th = new JSONObject(com.mineways.newyear.FestivalApi.tokens(this));
            th.put("dark", MwViews.isDark(this));
            JSONObject ext = PluginThemes.nativeTokens(this);
            java.util.Iterator<String> it = ext.keys();
            while (it.hasNext()) {
                String key = it.next();
                Object value = ext.opt(key);
                if (value != null) th.put(key, value);
            }
            if (!th.has("navBg") || th.optString("navBg", "").trim().isEmpty()) {
                JSONObject styles = th.optJSONObject("styles");
                JSONObject navStyle = styles == null ? null : styles.optJSONObject("nav.bar");
                String navBg = navStyle == null ? "" : navStyle.optString("bg", "").trim();
                if (navBg.isEmpty()) navBg = th.optString("surface", "").trim();
                if (!navBg.isEmpty()) th.put("navBg", navBg);
            }
        } catch (Throwable ignored) {
        }
        return th;
    }

    private View buildUi() {
        // 整页接管：宿主顶栏 / 来源条全部让位给插件页自绘的微信导航栏
        if (overrideMode) {
            FrameLayout host = new FrameLayout(this);
            host.setBackgroundColor(MwViews.bg(this));
            web = createWeb();
            host.addView(web, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            return host;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(MwViews.pageBackground(this));

        // 顶栏：返回 + 插件名
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int pad = MwViews.dp(this, 12);
        bar.setPadding(pad, MwViews.dp(this, 10), pad, MwViews.dp(this, 10));
        TextView back = MwViews.link(this, "返回", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        bar.addView(back);
        TextView title = new TextView(this);
        title.setText(pkg.manifest.name);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTextColor(MwViews.text(this));
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = MwViews.dp(this, 12);
        bar.addView(title, tlp);
        root.addView(bar);

        // 来源条（插件可 hideSourceBar 隐藏）
        if (!pkg.manifest.hideSourceBar) {
            TextView src = new TextView(this);
            String author = pkg.manifest.authorName.isEmpty() ? "未知作者" : pkg.manifest.authorName;
            String ov = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_OVERRIDE);
            src.setText("插件来源：" + pkg.manifest.name + " v" + pkg.manifest.version + " · " + author
                    + (ov != null && !ov.isEmpty() ? " · 接管页面 " + ov : ""));
            src.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            src.setTextColor(MwViews.text3(this));
            src.setPadding(pad, 0, pad, MwViews.dp(this, 6));
            root.addView(src);
        }

        FrameLayout host = new FrameLayout(this);
        web = createWeb();
        host.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(host, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    private WebView createWeb() {
        WebView w = new WebView(this);
        w.setBackgroundColor(overrideMode ? MwViews.bg(this) : Color.TRANSPARENT);
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        try {
            s.setAllowFileAccessFromFileURLs(true);
            s.setAllowUniversalAccessFromFileURLs(true);
        } catch (Throwable ignored) {
        }
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setSupportZoom(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(false);
        s.setTextZoom(100);
        w.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onJsAlert(WebView view, String url, String message, JsResult result) {
                FeedbackKit.alert(PluginHostActivity.this, pkg.manifest.name, message);
                result.confirm();
                return true;
            }

            @Override
            public boolean onJsConfirm(WebView view, String url, String message, final JsResult result) {
                try {
                    final android.app.AlertDialog dlg = new android.app.AlertDialog.Builder(PluginHostActivity.this)
                            .setTitle(pkg.manifest.name)
                            .setMessage(message)
                            .setPositiveButton("确定", (d, w) -> result.confirm())
                            .setNegativeButton("取消", (d, w) -> result.cancel())
                            .setOnCancelListener(d -> result.cancel())
                            .create();
                    dlg.show();
                    MwViews.styleDialog(dlg);
                } catch (Throwable t) {
                    result.cancel();
                }
                return true;
            }
        });
        w.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                pushTheme();
                PluginInjector.applyTo(PluginHostActivity.this, view, pkg.id, "plugin");
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                super.onReceivedError(view, request, error);
                try {
                    if (request != null && request.isForMainFrame()) {
                        onMainFrameFailed(error == null ? "" : String.valueOf(error.getDescription()));
                    }
                } catch (Throwable ignored) {
                }
            }

            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                super.onReceivedError(view, errorCode, description, failingUrl);
                onMainFrameFailed(description == null ? "" : description);
            }
        });
        bridge = new PluginBridge(this, pkg);
        w.addJavascriptInterface(bridge, "AFFPlugin");
        return w;
    }

    /** 主文档加载失败：记一次崩溃计数；整页接管模式立即回落原生页面，普通插件入口直接关闭。 */
    private void onMainFrameFailed(String description) {
        if (pageFailed) return;
        pageFailed = true;
        try { PluginManager.get(this).noteCrash(pkg.id); } catch (Throwable ignored) {}
        if (overrideMode && fallbackToNative()) {
            return;
        }
        FeedbackKit.toast(this, "插件页面加载失败：" + (description == null ? "" : description));
        if (overrideMode) finish();
    }

    /**
     * 整页接管失败回落：反射启动被替换的原生页面（PluginHostActivity 自己的 startActivity
     * 不经过 MainActivity 的重写，所以不会再次被 override 拦截造成循环）。
     */
    private boolean fallbackToNative() {
        if (fallbackTried) return false;
        fallbackTried = true;
        String cls = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_OVERRIDE);
        if (cls == null || cls.isEmpty()) return false;
        try {
            Intent i = new Intent(this, Class.forName(cls));
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
            finish();
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** 停用 / 卸载自身后调用：关闭当前插件页并打开原生插件中心（绕过接管）。 */
    public void fallbackToNativeCenter() {
        try {
            openNative(this, "PluginCenterActivity");
        } catch (Throwable ignored) {
        }
        finish();
    }

    private void loadEntry() {
        try {
            String pageRel = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_PAGE);
            String rel = (pageRel != null && !pageRel.isEmpty()) ? pageRel : pkg.manifest.entry;
            File entry = new File(PluginManager.get(this).pluginDir(pkg), rel);
            if (!entry.exists()) {
                FeedbackKit.toast(this, "缺少插件入口文件：" + pkg.manifest.entry);
                if (overrideMode && fallbackToNative()) return;
                finish();
                return;
            }
            web.loadUrl(Uri.fromFile(entry).toString());
        } catch (Throwable t) {
            FeedbackKit.toast(this, "插件打开失败：" + t.getMessage());
            if (overrideMode && fallbackToNative()) return;
            finish();
        }
    }

    /** 桥 hostBack()：页面能后退就后退，否则关闭当前页（返回首页 / 上一级）。 */
    public void hostBack() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                try {
                    if (web != null && web.canGoBack()) {
                        web.goBack();
                        return;
                    }
                } catch (Throwable ignored) {
                }
                finish();
            }
        });
    }

    /** 主题切换后立刻把最新令牌推给当前插件页（深浅色 / 节庆一起生效）。 */
    public void pushThemeNow() {
        pushTheme();
    }

    private void pushTheme() {
        try {
            if (web == null) return;
            // 把整套令牌（含节庆：festival/accent/gilt/bg/flow/onAccent/intensity/petal/motif）
            // 一次推到插件页：插件只要读 window.__AFF_THEME__ 或 AFFPlugin.theme() 就能跟随。
            JSONObject th = themeSnapshot();
            String js = "window.__AFF_THEME__=" + th.toString()
                    + ";window.__affTheme=window.__AFF_THEME__;"
                    + "try{window.dispatchEvent(new CustomEvent('affthemechange',{detail:window.__AFF_THEME__}));}catch(e){}";
            web.evaluateJavascript(js, null);
            if (overrideMode) applyOverrideChrome();
        } catch (Throwable ignored) {
        }
    }

    private void pushFestival() {
        try {
            if (web == null) return;
            JSONObject th = new JSONObject(com.mineways.newyear.FestivalApi.tokens(this));
            web.evaluateJavascript("window.__affFestival && window.__affFestival("
                    + th.toString() + ");", null);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onBackPressed() {
        try {
            if (web != null && web.canGoBack()) {
                web.goBack();
                return;
            }
        } catch (Throwable ignored) {
        }
        super.onBackPressed();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 插件已被停用 / 卸载 / 云控下架：当前插件页立即失效，整页接管回落原生页面
        try {
            if (pkg != null && !PluginManager.get(this).enabled(pkg)) {
                if (overrideMode && fallbackToNative()) return;
                FeedbackKit.toast(this, "插件已被停用或已被云端关闭");
                finish();
                return;
            }
        } catch (Throwable ignored) {
        }
        if (web != null) {
            try { web.onResume(); } catch (Throwable ignored) {}
        }
    }

    @Override
    protected void onPause() {
        if (web != null) {
            try { web.onPause(); } catch (Throwable ignored) {}
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 页面销毁：撤掉节庆广播桥，避免持有已死 WebView
        com.mineways.newyear.FestivalApi.setHostBridge(null);
        if (bridge != null) {
            try { bridge.destroy(); } catch (Throwable ignored) {}
        }
        if (web != null) {
            try {
                web.removeJavascriptInterface("AFFPlugin");
                web.loadUrl("about:blank");
                web.destroy();
            } catch (Throwable ignored) {}
            web = null;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (bridge != null) {
            try {
                bridge.onActivityResult(requestCode, resultCode, data);
            } catch (Throwable ignored) {
            }
        }
    }
}
