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
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.mineways.kit.FeedbackKit;
import com.mineways.ui.MwViews;

import java.io.File;

/**
 * 网页插件宿主：file:// 加载插件入口页，顶部显示来源条（插件名/版本/作者），
 * 通过 {@link PluginBridge} 暴露 window.AFFPlugin 能力。
 */
public class PluginHostActivity extends Activity {

    public static final String EXTRA_ID = "plugin_id";
    public static final String EXTRA_PAGE = "plugin_page";

    private WebView web;
    private PluginPackage pkg;
    private PluginBridge bridge;
    private boolean pageFailed;

    public static Intent intent(Context c, String pluginId, String page) {
        Intent i = new Intent(c, PluginHostActivity.class);
        i.putExtra(EXTRA_ID, pluginId);
        if (page != null) i.putExtra(EXTRA_PAGE, page);
        return i;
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
        applyOrientation(pkg.manifest.screenOrientation);
        setContentView(buildUi());
        loadEntry();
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

    private View buildUi() {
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
            src.setText("插件来源：" + pkg.manifest.name + " v" + pkg.manifest.version + " · " + author);
            src.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            src.setTextColor(MwViews.text3(this));
            src.setPadding(pad, 0, pad, MwViews.dp(this, 6));
            root.addView(src);
        }

        FrameLayout host = new FrameLayout(this);
        web = new WebView(this);
        web.setBackgroundColor(Color.TRANSPARENT);
        WebSettings s = web.getSettings();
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
        web.setWebChromeClient(new WebChromeClient() {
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
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                pushTheme();
                PluginInjector.applyTo(PluginHostActivity.this, view, pkg.id, "plugin");
            }

            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                super.onReceivedError(view, errorCode, description, failingUrl);
                if (!pageFailed) {
                    pageFailed = true;
                    PluginManager.get(PluginHostActivity.this).noteCrash(pkg.id);
                    FeedbackKit.toast(PluginHostActivity.this, "插件页面加载失败：" + description);
                }
            }
        });
        bridge = new PluginBridge(this, pkg);
        web.addJavascriptInterface(bridge, "AFFPlugin");
        host.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(host, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    private void loadEntry() {
        try {
            File entry = new File(PluginManager.get(this).pluginDir(pkg), pkg.manifest.entry);
            if (!entry.exists()) {
                FeedbackKit.toast(this, "缺少插件入口文件：" + pkg.manifest.entry);
                finish();
                return;
            }
            web.loadUrl(Uri.fromFile(entry).toString());
        } catch (Throwable t) {
            FeedbackKit.toast(this, "插件打开失败：" + t.getMessage());
            finish();
        }
    }

    private void pushTheme() {
        try {
            boolean dark = MwViews.isDark(this);
            int accent = MwViews.accent(this);
            String js = "window.__AFF_THEME__={dark:" + dark + ",accent:'#" + String.format("%06x", accent & 0xFFFFFF) + "'};";
            web.evaluateJavascript(js, null);
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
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
