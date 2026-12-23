package com.mineways.plugin;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Color;
import android.net.Uri;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.mineways.ui.MwViews;

import org.json.JSONObject;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 插件页签的页面本体：标题条 + 插件自己的 WebView 页面。
 *
 * <p>和 {@link PluginHostActivity} 的区别是这里没有返回键 —— 它是底部导航的一个页签，
 * 由导航栏切换，不是从别处打开的二级页面。WebView 配置与宿主页保持一致（本地文件、
 * JS、DOM 存储、来源条可隐藏）。</p>
 *
 * <p><b>整页接管（{@link PluginTabs.Tab#fullBleed}）</b>：页签声明 fullBleed 后不再画
 * 宿主的「页签名 + 来源」标题条，WebView 铺满整个页签；插件页自己画顶栏，和原生页
 * 视觉上没有接缝。两种模式都挂 {@link PluginBridge}（window.AFFPlugin），并推送主题令牌
 * 与回前台事件（affresume），让插件页能跟随深浅色、在登录 / 云控变化后刷新数据。</p>
 */
public final class PluginTabView extends FrameLayout {

    /** 存活中的页签视图（回前台时统一通知刷新）。 */
    private static final List<WeakReference<PluginTabView>> LIVE = new ArrayList<>();

    private WebView web;
    private PluginBridge bridge;
    private PluginPackage pkg;

    public PluginTabView(Context c, PluginTabs.Tab tab) {
        super(c);
        setBackground(MwViews.pageBackground(c));

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);

        // 标题条：页签名 + 来源说明（插件自己要求隐藏时不画；fullBleed 整条都不画）
        PluginManager mgr = PluginManager.get(c);
        pkg = mgr.find(tab.pluginId);
        boolean hideSrc = pkg != null && pkg.manifest != null && pkg.manifest.hideSourceBar;
        boolean fullBleed = tab.fullBleed;

        if (!fullBleed) {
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
        }

        web = new WebView(c);
        // 整页接管：铺主题底色（插件页加载前不闪白）；普通模式保持透明沿用宿主背景
        web.setBackgroundColor(fullBleed ? MwViews.bg(c) : Color.TRANSPARENT);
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
        s.setTextZoom(100);
        // 性能：本地页面不需要开新窗口 / 过度滚动，减少 WebView 额外合成与嵌套滚动开销
        try {
            s.setSupportMultipleWindows(false);
            s.setJavaScriptCanOpenWindowsAutomatically(false);
            web.setOverScrollMode(View.OVER_SCROLL_NEVER);
            web.setVerticalScrollBarEnabled(false);
            web.setHorizontalScrollBarEnabled(false);
        } catch (Throwable ignored) {
        }

        final Activity act = findActivity(c);
        if (act != null && pkg != null) {
            bridge = new PluginBridge(act, pkg);
            bridge.setTabInfo(baseIndexOf(tab), tab.title);
            web.addJavascriptInterface(bridge, "AFFPlugin");
        }
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                pushTheme();
                try {
                    if (act != null && pkg != null) {
                        PluginInjector.applyTo(act, view, pkg.id, "plugin");
                    }
                } catch (Throwable ignored) {
                }
            }
        });

        if (fullBleed) {
            addView(web, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            col.addView(web, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            addView(col, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        synchronized (LIVE) {
            Iterator<WeakReference<PluginTabView>> it = LIVE.iterator();
            while (it.hasNext()) {
                if (it.next().get() == null) it.remove();
            }
            LIVE.add(new WeakReference<>(this));
        }

        load(c, tab, pkg);
    }

    /** 从 Context（可能是 ContextThemeWrapper）里找 Activity。 */
    private static Activity findActivity(Context c) {
        Context cur = c;
        int guard = 0;
        while (cur != null && guard++ < 8) {
            if (cur instanceof Activity) return (Activity) cur;
            if (cur instanceof ContextWrapper) {
                Context base = ((ContextWrapper) cur).getBaseContext();
                if (base == cur) break;
                cur = base;
            } else {
                break;
            }
        }
        return null;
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
            // 把页签身份带进页面：tab = 顶替的内置页签索引（0 全部 / 1 免费 / 2 白名单功能 / 3 关于 / 4 资源），
            // 多个页签共用一个页面模板时（如首页三档）由页面按 tab 取对应数据；title = 页签标题。
            Uri uri = Uri.fromFile(entry);
            try {
                int base = baseIndexOf(tab);
                if (base >= 0) {
                    uri = uri.buildUpon()
                            .appendQueryParameter("tab", String.valueOf(base))
                            .appendQueryParameter("title", tab.title == null ? "" : tab.title)
                            .build();
                }
            } catch (Throwable ignored) {
            }
            web.loadUrl(uri.toString());
        } catch (Throwable t) {
            fail("插件页打开失败：" + t.getMessage());
        }
    }

    /** 页签顶替的内置页签索引（按 PluginNav 的别名顺序匹配标题）；不是内置页签返回 -1。 */
    public static int baseIndexOf(PluginTabs.Tab tab) {
        if (tab == null || tab.title == null) return -1;
        String[] names = {"全部", "免费", "白名单功能", "关于", "资源"};
        for (int i = 0; i < names.length; i++) {
            if (names[i].equals(tab.title)) return i;
        }
        return -1;
    }

    private void fail(String msg) {
        TextView v = new TextView(getContext());
        v.setText(msg);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        v.setTextColor(MwViews.text3(getContext()));
        v.setGravity(Gravity.CENTER);
        if (web != null) {
            try {
                removeView(web);
            } catch (Throwable ignored) {
            }
            try {
                web.destroy();
            } catch (Throwable ignored) {
            }
            web = null;
        }
        addView(v, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** 把整套令牌（含节庆）推到插件页：读 window.__AFF_THEME__ 或 AFFPlugin.theme() 都能跟随。 */
    private void pushTheme() {
        if (web == null) return;
        try {
            JSONObject th = new JSONObject(com.mineways.newyear.FestivalApi.tokens(getContext()));
            th.put("dark", MwViews.isDark(getContext()));
            String js = "window.__AFF_THEME__=" + th.toString()
                    + ";window.__affTheme=window.__AFF_THEME__;"
                    + "try{window.dispatchEvent(new CustomEvent('affthemechange',{detail:window.__AFF_THEME__}));}catch(e){}";
            web.evaluateJavascript(js, null);
        } catch (Throwable ignored) {
        }
    }

    /** 宿主主题 / 新年主题切换时主动推一次令牌（不等页面重建），页面收 affthemechange 自行换色。 */
    public void refreshThemeNow() {
        if (web == null) return;
        pushTheme();
    }

    /** 宿主回到前台：通知插件页刷新（登录态 / 云控 / 主题都可能变了）。 */
    private void onHostResume() {
        if (web == null) return;
        pushTheme();
        try {
            web.evaluateJavascript("try{window.__affResume&&window.__affResume();"
                    + "window.dispatchEvent(new Event('affresume'));}catch(e){}", null);
        } catch (Throwable ignored) {
        }
    }

    /** MainActivity.onResume 调用：所有存活的页签页刷新一次。 */
    public static void dispatchResume() {
        List<PluginTabView> alive = new ArrayList<>();
        synchronized (LIVE) {
            Iterator<WeakReference<PluginTabView>> it = LIVE.iterator();
            while (it.hasNext()) {
                PluginTabView v = it.next().get();
                if (v == null) {
                    it.remove();
                } else {
                    alive.add(v);
                }
            }
        }
        for (final PluginTabView v : alive) {
            try {
                // 只通知当前真正显示在屏上的页签（Stage 4.1 起所有插件页 WebView 都常驻 attached，
                // 必须用 isShown() 判断可见性；否则回前台会 5 个页签一起跑 hostHome 造成卡顿）。
                if (!v.isShown()) continue;
                v.invalidateHostCache();
                v.post(new Runnable() {
                    @Override
                    public void run() {
                        if (v.isShown()) v.onHostResume();
                    }
                });
            } catch (Throwable ignored) {
            }
        }
    }

    /** 宿主切到本页签（visibility 由 GONE → VISIBLE）：通知页面刷新底栏选中态，不重新取数 / 不重绘内容。 */
    public void onShown() {
        if (web == null) return;
        try {
            web.evaluateJavascript("try{window.__affShown&&window.__affShown();"
                    + "window.dispatchEvent(new Event('affshown'));}catch(e){}", null);
        } catch (Throwable ignored) {
        }
    }

    /** 宿主数据变了（回前台 / 动作执行后）：清掉桥里缓存，下次 hostHome 重新取。 */
    public void invalidateHostCache() {
        if (bridge != null) {
            try {
                bridge.clearHostCache();
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        // 切回本页签（View 从缓存里重新挂回）：恢复 WebView 渲染与 JS 定时器，页面不用重新加载。
        if (web != null) {
            try {
                web.onResume();
                web.resumeTimers();
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        // 只暂停、不销毁：MainActivity 按页签缓存 PluginTabView，切页回来直接复用同一个 WebView
        // （以前在这里 loadUrl("about:blank") + destroy()，每次切页都要在主线程销毁并重建
        //  WebView + 重载页面，是"切页卡死 / 点击没反应"的主要来源）。
        if (web != null) {
            try {
                web.onPause();
            } catch (Throwable ignored) {
            }
        }
    }

    /** 真正销毁（Activity 销毁 / 插件停用重建时由 MainActivity 调用）。 */
    public void destroy() {
        synchronized (LIVE) {
            Iterator<WeakReference<PluginTabView>> it = LIVE.iterator();
            while (it.hasNext()) {
                if (it.next().get() == this) it.remove();
            }
        }
        if (bridge != null) {
            try {
                bridge.destroy();
            } catch (Throwable ignored) {
            }
            bridge = null;
        }
        if (web != null) {
            try {
                web.stopLoading();
                web.removeJavascriptInterface("AFFPlugin");
                web.loadUrl("about:blank");
                web.destroy();
            } catch (Throwable ignored) {
            }
            web = null;
        }
    }
}
