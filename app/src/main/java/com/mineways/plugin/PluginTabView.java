package com.mineways.plugin;

import android.content.Context;
import android.graphics.Color;
import android.net.Uri;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.mineways.ui.MwViews;

import java.io.File;

/**
 * 插件页签的页面本体：标题条 + 插件自己的 WebView 页面。
 *
 * <p>和 {@link PluginHostActivity} 的区别是这里没有返回键 —— 它是底部导航的一个页签，
 * 由导航栏切换，不是从别处打开的二级页面。WebView 配置与宿主页保持一致（本地文件、
 * JS、DOM 存储、来源条可隐藏）。</p>
 */
public final class PluginTabView extends FrameLayout {

    private final WebView web;

    public PluginTabView(Context c, PluginTabs.Tab tab) {
        super(c);
        setBackground(MwViews.pageBackground(c));

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 标题条：页签名 + 来源说明（插件自己要求隐藏时不画）
        PluginManager mgr = PluginManager.get(c);
        PluginPackage pkg = mgr.find(tab.pluginId);
        boolean hideSrc = pkg != null && pkg.manifest != null && pkg.manifest.hideSourceBar;

        TextView title = new TextView(c);
        title.setText(tab.title);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f);
        title.setTextColor(MwViews.text(c));
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        int pad = MwViews.dp(c, 18);
        title.setPadding(pad, MwViews.dp(c, 16), pad, 0);
        col.addView(title);

        if (!hideSrc) {
            TextView src = new TextView(c);
            String author = pkg == null || pkg.manifest == null || pkg.manifest.authorName.isEmpty()
                    ? "未知作者" : pkg.manifest.authorName;
            src.setText("插件：" + tab.pluginName + " · " + author);
            src.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            src.setTextColor(MwViews.text3(c));
            src.setPadding(pad, MwViews.dp(c, 3), pad, MwViews.dp(c, 8));
            col.addView(src);
        } else {
            title.setPadding(pad, MwViews.dp(c, 16), pad, MwViews.dp(c, 8));
        }

        web = new WebView(c);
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
        s.setLoadWithOverviewMode(true);
        col.addView(web, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        load(c, tab, pkg);
    }

    private void load(Context c, PluginTabs.Tab tab, PluginPackage pkg) {
        try {
            if (pkg == null) {
                fail("插件不存在或已卸载");
                return;
            }
            File dir = PluginManager.get(c).pluginDir(pkg);
            File entry = new File(dir, tab.page);
            if (!entry.exists()) {
                fail("缺少页面文件：" + tab.page);
                return;
            }
            web.loadUrl(Uri.fromFile(entry).toString());
        } catch (Throwable t) {
            fail("插件页打开失败：" + t.getMessage());
        }
    }

    private void fail(String msg) {
        TextView v = new TextView(getContext());
        v.setText(msg);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        v.setTextColor(MwViews.text3(getContext()));
        v.setGravity(Gravity.CENTER);
        ((ViewGroup) ((LinearLayout) getChildAt(0))).removeView(web);
        ((LinearLayout) getChildAt(0)).addView(v, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    }
}
