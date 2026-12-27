package com.mineways.plugin;

import aff.api.NativePage;

import android.app.Activity;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;

import com.mineways.R;
import com.mineways.ui.MwViews;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.json.JSONObject;

/**
 * 原生 Java 页面接管引擎（主进程运行，为所有插件服务）。
 *
 * <p>与 HTML 页面接管（{@link PluginPages#overrideIntent} 跳转 {@link PluginHostActivity} + WebView）不同，
 * 原生接管让目标 Activity 照常启动，然后在它的 {@code android.R.id.content} 里原位替换子 View 树：
 * <ul>
 *   <li>保留原 Activity 实例、Intent extras、返回栈、后台任务与 ActivityResult 派发。</li>
 *   <li>插件用 Java / Kotlin 写 {@link NativePage} 子类返回原生 View 树，所有数据通过
 *       {@link NativeHostBridge} 走宿主插件桥（权限由 manifest.permissions 二次复核）。</li>
 *   <li>回退链：dex 缺失/加载失败 → 若规则带 HTML entry 则退回原 HTML 接管页 → 否则保留原生界面；
 *       插件被停用/卸载/云控下架时立即恢复原 View 树与窗口外观（无需重启页面）。</li>
 * </ul>
 */
public final class NativePageHost {

    public static final String EXTRA_BYPASS = "aff.native.bypass";

    private static final String TAG = "NativePageHost";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Map<String, ClassLoader> LOADERS = new HashMap<>();

    /** 每个已挂载 holder 自带的巡检 runnable（插件被停用 / 视图被替换时及时恢复）。 */
    private static final Map<Holder, Runnable> WATCHERS = new HashMap<>();

    private NativePageHost() {
    }

    private static final class Holder {
        PluginPages.Rule rule;
        PluginPackage pkg;
        NativePage page;
        NativeHostBridge bridge;
        FrameLayout content;
        FrameLayout layer;
        List<View> originals = new ArrayList<>();
        List<ViewGroup.LayoutParams> originalLps = new ArrayList<>();
        List<Integer> originalVis = new ArrayList<>();
        boolean mounted;
        int padL, padT, padR, padB;
        int statusBarColor, navBarColor, sysUiVisibility;
        OnBackPressedCallback backCallback;
        boolean resumed;
        boolean destroyed;
        String themeSignature = "";
        ViewGroup.OnHierarchyChangeListener hierarchyListener;
        final List<BorrowRec> borrowed = new ArrayList<>();
    }

    private static final class BorrowRec {
        View view;
        ViewGroup parent;
        int index;
        ViewGroup.LayoutParams lp;
    }

    /** 当前原生接管下仍挂在 content 上的原生根 View 列表（供原生控件桥查找；已切换/移除的旧根不计入）。 */
    static List<View> originalRoots(Activity act) {
        Holder h = holderOf(act);
        List<View> out = new ArrayList<>();
        if (h == null || h.destroyed) return out;
        for (int i = 0; i < h.originals.size(); i++) {
            View v = h.originals.get(i);
            if (v != null && v.getParent() == h.content) out.add(v);
        }
        return out;
    }

    private static Holder holderOf(Activity act) {
        try {
            Object o = act.getWindow().getDecorView().getTag(R.id.native_page_holder);
            return o instanceof Holder ? (Holder) o : null;
        } catch (Throwable t) {
            return null;
        }
    }

    // ================================================================ 宿主生命周期入口

    /** 在 {@code Application.ActivityLifecycleCallbacks#onActivityCreated} 调用（Activity.onCreate 已执行完）。 */
    public static void onHostCreated(Activity act) {
        if (act == null) return;
        reconcile(act);
        try {
            act.getWindow().getDecorView().post(new Runnable() {
                @Override
                public void run() {
                    reconcile(act);
                }
            });
        } catch (Throwable ignored) {
        }
    }

    /** 在 {@code onActivityResumed} 调用：确保规则生效、同步插件 onResume、启动停用巡检。 */
    public static void onHostResumed(final Activity act) {
        if (act == null) return;
        reconcile(act);
        final Holder h = holderOf(act);
        if (h == null || h.destroyed) return;
        if (!h.resumed) {
            h.resumed = true;
            try { h.page.onResume(); } catch (Throwable t) { Log.w(TAG, "page onResume error", t); }
        }
        startWatcher(act, h);
    }

    /** 在 {@code onActivityPaused} 调用。 */
    public static void onHostPaused(Activity act) {
        if (act == null) return;
        final Holder h = holderOf(act);
        if (h == null || h.destroyed) return;
        stopWatcher(h);
        if (h.resumed) {
            h.resumed = false;
            try { h.page.onPause(); } catch (Throwable t) { Log.w(TAG, "page onPause error", t); }
        }
    }

    /** 在 {@code onActivityDestroyed} 调用。 */
    public static void onHostDestroyed(Activity act) {
        if (act == null) return;
        final Holder h = holderOf(act);
        if (h == null) return;
        cleanup(act, h, false);
    }

    // ================================================================ 接管与回退

    /** 核对当前 Activity 是否应当被原生规则接管；可重复调用（幂等）。 */
    public static void reconcile(Activity act) {
        try {
            if (act == null || act.isFinishing()) return;
            Holder h = holderOf(act);
            if (act instanceof PluginHostActivity || PluginPages.isProtectedTarget(act.getClass().getName())) {
                if (h != null) cleanup(act, h, true);
                return;
            }
            if (act.getIntent() != null && act.getIntent().getBooleanExtra(EXTRA_BYPASS, false)) {
                if (h != null) cleanup(act, h, true);
                return;
            }
            PluginPages.Rule rule = PluginPages.nativeOverrideFor(act, act.getClass().getName());
            if (rule == null) {
                if (h != null) cleanup(act, h, true);
                return;
            }
            if (h != null && !h.destroyed && sameRule(h.rule, rule)) {
                ensureLayerMounted(h);
                return;
            }
            if (h != null) cleanup(act, h, true);
            install(act, rule);
        } catch (Throwable t) {
            Log.w(TAG, "reconcile failed for " + act.getClass().getSimpleName(), t);
        }
    }

    private static boolean sameRule(PluginPages.Rule a, PluginPages.Rule b) {
        return a != null && b != null
                && eq(a.pluginId, b.pluginId)
                && eq(a.className, b.className)
                && eq(a.dex, b.dex);
    }

    private static boolean eq(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    private static void install(Activity act, PluginPages.Rule rule) {
        PluginManager mgr = PluginManager.get(act);
        PluginPackage pkg = mgr.find(rule.pluginId);
        if (pkg == null || !mgr.enabled(pkg)) return;

        File dir = mgr.pluginDir(pkg);
        File dex = new File(dir, PluginManifest.cleanRel(rule.dex));
        if (!dex.isFile()) {
            // 常见兜底：默认根目录 classes.dex / plugin.dex
            File alt = new File(dir, "classes.dex");
            if (!alt.isFile()) alt = new File(dir, "plugin.dex");
            if (alt.isFile()) dex = alt;
        }
        if (!dex.isFile()) {
            Log.w(TAG, "dex missing for plugin " + rule.pluginId + " rule " + rule.dex);
            fallbackHtmlIfAvailable(act, rule);
            return;
        }

        Holder h = new Holder();
        h.rule = rule;
        h.pkg = pkg;
        try {
            // Android 14+ 要求动态加载的 dex 为只读
            try { dex.setReadOnly(); } catch (Throwable ignored) {}
            ClassLoader cl = loaderFor(act, pkg, dir, dex);
            Class<?> cls = Class.forName(rule.className, true, cl);
            if (!NativePage.class.isAssignableFrom(cls)) {
                throw new IllegalArgumentException(rule.className + " 未继承 aff.api.NativePage");
            }
            NativePage page = (NativePage) cls.getDeclaredConstructor().newInstance();
            NativeHostBridge bridge = new NativeHostBridge(act, pkg);
            View root = page.onCreateView(act, bridge);
            if (root == null) {
                try { page.onDestroy(); } catch (Throwable ignored) {}
                bridge.destroy();
                Log.w(TAG, "onCreateView returned null: " + rule.className);
                fallbackHtmlIfAvailable(act, rule);
                return;
            }
            h.page = page;
            h.bridge = bridge;
            try { h.themeSignature = bridge.themeTokens(); } catch (Throwable ignored) { h.themeSignature = ""; }

            FrameLayout content = act.findViewById(android.R.id.content);
            if (content == null) throw new IllegalStateException("android.R.id.content is null");
            h.content = content;
            h.padL = content.getPaddingLeft();
            h.padT = content.getPaddingTop();
            h.padR = content.getPaddingRight();
            h.padB = content.getPaddingBottom();
            saveWindowChrome(act, h);

            FrameLayout layer = new FrameLayout(act);
            layer.setTag(R.id.native_page_holder, Boolean.TRUE);
            layer.setBackgroundColor(themeColor(bridge, "bg", MwViews.bg(act)));
            h.layer = layer;

            mountLayer(h, root);
            attachHierarchyListener(h);
            act.getWindow().getDecorView().setTag(R.id.native_page_holder, h);

            attachBackHandler(act, h);
            applyWindowChrome(act, h);

            // 若当前 Activity 已处于 RESUMED（例如运行中规则变更触发 reconcile），立即对齐生命周期
            try {
                if (act instanceof LifecycleOwner
                        && ((LifecycleOwner) act).getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
                    h.resumed = true;
                    h.page.onResume();
                    startWatcher(act, h);
                }
            } catch (Throwable ignored) {
            }
            Log.i(TAG, "native page attached: " + rule.className + " -> " + act.getClass().getSimpleName()
                    + " (plugin " + rule.pluginId + ")");
        } catch (Throwable t) {
            Log.e(TAG, "native page install failed: " + rule.className, t);
            cleanup(act, h, true);
            fallbackHtmlIfAvailable(act, rule);
        }
    }

    /**
     * 把 h.layer 不透明叠到 content 最上层；原生子 View 保持 VISIBLE 在底层继续正常 measure/layout 与跑业务
     * （WebView 引擎的 WebGL / iframe、Compose 测距、自定义动画都不会因 GONE 停摆或被系统节流）。
     */
    private static void mountLayer(Holder h, View root) {
        FrameLayout content = h.content;
        h.layer.removeAllViews();
        h.layer.addView(root, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        h.originals.clear();
        h.originalLps.clear();
        h.originalVis.clear();
        hideNonLayerChildren(h);
        content.setPadding(0, 0, 0, 0);
        content.addView(h.layer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        content.bringChildToFront(h.layer);
        h.mounted = true;
    }

    /** 收编非 layer 子 View（不改动它们的 visibility，只保证插件层在最上方）。 */
    private static void hideNonLayerChildren(Holder h) {
        FrameLayout content = h.content;
        for (int i = 0; i < content.getChildCount(); i++) {
            View child = content.getChildAt(i);
            if (child == h.layer) continue;
            recordOriginal(h, child);
        }
    }

    private static void recordOriginal(Holder h, View child) {
        if (h == null || child == null || child == h.layer) return;
        if (!h.originals.contains(child)) {
            h.originals.add(child);
            h.originalLps.add(child.getLayoutParams());
            h.originalVis.add(child.getVisibility());
        }
    }

    private static void forgetOriginal(Holder h, View child) {
        if (h == null || child == null) return;
        int idx = h.originals.indexOf(child);
        if (idx >= 0) {
            h.originals.remove(idx);
            if (idx < h.originalLps.size()) h.originalLps.remove(idx);
            if (idx < h.originalVis.size()) h.originalVis.remove(idx);
        }
    }

    /** 监听原页面运行时 setContentView / addContentView：立即把新子 View 收进底层并让插件层保持置顶。 */
    private static void attachHierarchyListener(final Holder h) {
        if (h.content == null || h.hierarchyListener != null) return;
        final FrameLayout content = h.content;
        h.hierarchyListener = new ViewGroup.OnHierarchyChangeListener() {
            @Override public void onChildViewAdded(View parent, final View child) {
                if (child == h.layer || h.destroyed) return;
                MAIN.post(new Runnable() {
                    @Override public void run() {
                        if (h.destroyed || child.getParent() != content) return;
                        recordOriginal(h, child);
                        ensureLayerMounted(h);
                    }
                });
            }

            @Override public void onChildViewRemoved(View parent, View child) {
                if (child != h.layer) forgetOriginal(h, child);
            }
        };
        content.setOnHierarchyChangeListener(h.hierarchyListener);
    }

    private static void ensureLayerMounted(Holder h) {
        try {
            if (h.content == null || h.layer == null) return;
            if (h.layer.getParent() != h.content) {
                if (h.layer.getParent() instanceof ViewGroup) {
                    ((ViewGroup) h.layer.getParent()).removeView(h.layer);
                }
                h.content.addView(h.layer, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            }
            h.mounted = true;
            hideNonLayerChildren(h);
            h.content.bringChildToFront(h.layer);
        } catch (Throwable t) {
            Log.w(TAG, "ensureLayerMounted failed", t);
        }
    }

    private static void fallbackHtmlIfAvailable(Activity act, PluginPages.Rule rule) {
        try {
            if (rule.entry == null || rule.entry.isEmpty()) return;
            if (act.isFinishing() || act.isDestroyed()) return;
            PluginManager mgr = PluginManager.get(act);
            PluginPackage pkg = mgr.find(rule.pluginId);
            if (pkg == null) return;
            File html = new File(mgr.pluginDir(pkg), PluginManifest.cleanRel(rule.entry));
            if (!html.isFile()) return;
            IntentBridge.openHtmlOverride(act, rule, html);
        } catch (Throwable t) {
            Log.w(TAG, "fallbackHtml failed", t);
        }
    }

    /** 内部小工具：跳回插件原来的 HTML 接管页（PluginHostActivity 自己仍有回落原生逻辑）。 */
    private static final class IntentBridge {
        static void openHtmlOverride(Activity act, PluginPages.Rule rule, File html) {
            android.content.Intent i = PluginHostActivity.intent(act, rule.pluginId, rule.entry);
            i.putExtra(PluginHostActivity.EXTRA_OVERRIDE, act.getClass().getName());
            act.startActivity(i);
            act.finish();
        }
    }

    /** 移除插件 layer、恢复原 View 与窗口外观、回调 onDestroy、释放桥。 */
    private static void cleanup(Activity act, Holder h, boolean restoreOriginal) {
        if (h == null) return;
        stopWatcher(h);
        returnAllBorrowed(h);
        if (h.content != null && h.hierarchyListener != null) {
            try { h.content.setOnHierarchyChangeListener(null); } catch (Throwable ignored) {}
            h.hierarchyListener = null;
        }
        if (h.backCallback != null) {
            try { h.backCallback.remove(); } catch (Throwable ignored) {}
            h.backCallback = null;
        }
        if (restoreOriginal) {
            try {
                if (h.content != null) {
                    if (h.layer != null) h.content.removeView(h.layer);
                    h.content.setPadding(h.padL, h.padT, h.padR, h.padB);
                    for (int i = 0; i < h.originals.size(); i++) {
                        View v = h.originals.get(i);
                        if (v == null) continue;
                        if (v.getParent() == null) {
                            try { h.content.addView(v, h.originalLps.get(i)); } catch (Throwable ignored) {}
                        }
                        try { v.setVisibility(h.originalVis.get(i)); } catch (Throwable ignored) {}
                    }
                }
                restoreWindowChrome(act, h);
            } catch (Throwable t) {
                Log.w(TAG, "restore original view failed", t);
            }
        } else if (h.layer != null) {
            try {
                if (h.layer.getParent() instanceof ViewGroup) {
                    ((ViewGroup) h.layer.getParent()).removeView(h.layer);
                }
            } catch (Throwable ignored) {
            }
        }
        h.originals.clear();
        h.originalLps.clear();
        h.originalVis.clear();
        if (!h.destroyed) {
            h.destroyed = true;
            if (h.page != null) {
                try { h.page.onDestroy(); } catch (Throwable t) { Log.w(TAG, "page onDestroy error", t); }
            }
            if (h.bridge != null) h.bridge.destroy();
        }
        try {
            if (holderOf(act) == h) act.getWindow().getDecorView().setTag(R.id.native_page_holder, null);
        } catch (Throwable ignored) {
        }
        Log.i(TAG, "native page detached (restoreOriginal=" + restoreOriginal + ")");
    }

    private static void saveWindowChrome(Activity act, Holder h) {
        try {
            android.view.Window w = act.getWindow();
            h.statusBarColor = w.getStatusBarColor();
            h.navBarColor = w.getNavigationBarColor();
            h.sysUiVisibility = w.getDecorView().getSystemUiVisibility();
        } catch (Throwable ignored) {
        }
    }

    private static void applyWindowChrome(Activity act, Holder h) {
        try {
            int bg = themeColor(h == null ? null : h.bridge, "bg", MwViews.bg(act));
            int nav = themeColor(h == null ? null : h.bridge, "navBg", bg);
            boolean light = !themeBoolean(h == null ? null : h.bridge, "dark", MwViews.isDark(act));
            android.view.Window w = act.getWindow();
            w.setStatusBarColor(bg);
            w.setNavigationBarColor(nav);
            View dv = w.getDecorView();
            int flags = dv.getSystemUiVisibility();
            if (light) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (android.os.Build.VERSION.SDK_INT >= 26) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            } else {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (android.os.Build.VERSION.SDK_INT >= 26) flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            dv.setSystemUiVisibility(flags);
        } catch (Throwable ignored) {
        }
    }

    private static int themeColor(aff.api.NativeBridge bridge, String key, int fallback) {
        try {
            if (bridge == null) return fallback;
            JSONObject o = new JSONObject(bridge.themeTokens());
            String s = o.optString(key, "").trim();
            if (s.isEmpty()) return fallback;
            return Color.parseColor(s);
        } catch (Throwable t) {
            return fallback;
        }
    }

    private static boolean themeBoolean(aff.api.NativeBridge bridge, String key, boolean fallback) {
        try {
            if (bridge == null) return fallback;
            return new JSONObject(bridge.themeTokens()).optBoolean(key, fallback);
        } catch (Throwable t) {
            return fallback;
        }
    }

    private static void restoreWindowChrome(Activity act, Holder h) {
        try {
            android.view.Window w = act.getWindow();
            w.setStatusBarColor(h.statusBarColor);
            w.setNavigationBarColor(h.navBarColor);
            w.getDecorView().setSystemUiVisibility(h.sysUiVisibility);
        } catch (Throwable ignored) {
        }
    }

    private static void attachBackHandler(final Activity act, final Holder h) {
        try {
            if (!(act instanceof ComponentActivity)) return;
            OnBackPressedCallback cb = new OnBackPressedCallback(true) {
                @Override
                public void handleOnBackPressed() {
                    Holder cur = holderOf(act);
                    boolean handled = false;
                    if (cur != null && !cur.destroyed && cur.page != null) {
                        try { handled = cur.page.onBackPressed(); } catch (Throwable t) {
                            Log.w(TAG, "plugin onBackPressed threw", t);
                        }
                    }
                    if (!handled) {
                        cbRef.remove();
                        act.onBackPressed();
                    }
                }

                // 内部持有自身引用用于 remove
                final OnBackPressedCallback cbRef = this;
            };
            h.backCallback = cb;
            ((ComponentActivity) act).getOnBackPressedDispatcher().addCallback((LifecycleOwner) act, cb);
        } catch (Throwable t) {
            Log.w(TAG, "back handler attach failed", t);
        }
    }

    // ================================================================ 停用/卸载巡检

    private static void startWatcher(final Activity act, final Holder h) {
        stopWatcher(h);
        final Runnable r = new Runnable() {
            @Override
            public void run() {
                if (h.destroyed) return;
                try {
                    PluginPages.Rule cur = PluginPages.nativeOverrideFor(act, act.getClass().getName());
                    boolean still = cur != null && sameRule(cur, h.rule) && !act.isFinishing();
                    if (!still) {
                        cleanup(act, h, true);
                        return;
                    }
                    String theme = h.bridge == null ? "" : h.bridge.themeTokens();
                    if (!theme.equals(h.themeSignature)) {
                        h.themeSignature = theme;
                        try { h.page.onThemeChanged(theme); } catch (Throwable t) {
                            Log.w(TAG, "page onThemeChanged error", t);
                        }
                        applyWindowChrome(act, h);
                        if (h.layer != null) h.layer.setBackgroundColor(themeColor(h.bridge, "bg", MwViews.bg(act)));
                    }
                    // 原页面在 onResume / setContentView 重建了子 View：收编新根并确保插件层在最上方
                    ensureLayerMounted(h);
                    hideNonLayerChildren(h);
                } catch (Throwable ignored) {
                }
                MAIN.postDelayed(this, 3000L);
            }
        };
        synchronized (WATCHERS) {
            WATCHERS.put(h, r);
        }
        MAIN.postDelayed(r, 3000L);
    }

    private static void stopWatcher(Holder h) {
        synchronized (WATCHERS) {
            Runnable r = WATCHERS.remove(h);
            if (r != null) MAIN.removeCallbacks(r);
        }
    }

    // ================================================================ 原显示容器借出 / 归还

    static View borrowOriginal(final Activity act, final String selector) {
        if (act == null) return null;
        final View[] out = new View[1];
        runOnUiSync(act, new Runnable() {
            @Override public void run() { out[0] = borrowSync(act, selector); }
        });
        return out[0];
    }

    static boolean returnOriginal(Activity act, final View view) {
        if (act == null || view == null) return false;
        final boolean[] ok = {false};
        runOnUiSync(act, new Runnable() {
            @Override public void run() {
                Holder h = holderOf(act);
                if (h == null) return;
                ok[0] = returnOneBorrowed(h, view);
            }
        });
        return ok[0];
    }

    static void returnAllOriginals(Activity act) {
        if (act == null) return;
        runOnUiSync(act, new Runnable() {
            @Override public void run() {
                Holder h = holderOf(act);
                if (h != null) returnAllBorrowed(h);
            }
        });
    }

    private static View borrowSync(Activity act, String selector) {
        Holder h = holderOf(act);
        if (h == null || h.destroyed || selector == null || selector.trim().isEmpty()) return null;
        String sel = selector.trim();
        android.content.res.Resources res = act.getResources();

        // 已在借出列表里的同一 View 直接复用
        for (int i = 0; i < h.borrowed.size(); i++) {
            View bv = h.borrowed.get(i).view;
            if (matchesSelector(bv, sel, res, false)) return bv;
        }

        List<View> pool = new ArrayList<>();
        for (View root : h.originals) {
            if (root != null && root.getParent() == h.content) collectAll(root, pool);
        }
        for (int i = 0; i < h.borrowed.size(); i++) {
            collectAll(h.borrowed.get(i).view, pool);
        }
        View found = null;
        if (sel.startsWith("parentOf:")) {
            String inner = "class:" + sel.substring("parentOf:".length()).trim();
            if (sel.substring("parentOf:".length()).trim().startsWith("id:")) {
                inner = sel.substring("parentOf:".length()).trim();
            } else if (sel.substring("parentOf:".length()).startsWith("desc:")) {
                inner = sel.substring("parentOf:".length()).trim();
            }
            for (View v : pool) {
                if (matchesSelector(v, inner, res, false)) {
                    android.view.ViewParent p = v.getParent();
                    if (p instanceof View && p != h.content && p != h.layer) { found = (View) p; break; }
                }
            }
            if (found == null) return null;
        } else {
            for (View v : pool) {
                if (matchesSelector(v, sel, res, false)) { found = v; break; }
            }
        }
        if (found == null) return null;

        // 已在插件层中（之前借出但记录被外部清理）→ 直接返回，不重复挪动
        if (isDescendantOf(found, h.layer)) return found;
        if (!(found.getParent() instanceof ViewGroup)) return null;

        ViewGroup parent = (ViewGroup) found.getParent();
        BorrowRec rec = new BorrowRec();
        rec.view = found;
        rec.parent = parent;
        rec.index = parent.indexOfChild(found);
        rec.lp = found.getLayoutParams();
        try {
            parent.removeView(found);
        } catch (Throwable t) {
            return null;
        }
        // CameraX PreviewView 切到 TextureView 模式：嵌进插件不透明层里也能正常出画面且支持上方骨架叠加。
        forceTexturePreview(found);
        h.borrowed.add(rec);
        return found;
    }

    private static void forceTexturePreview(View v) {
        if (v == null) return;
        try {
            if (v instanceof androidx.camera.view.PreviewView) {
                ((androidx.camera.view.PreviewView) v).setImplementationMode(
                        androidx.camera.view.PreviewView.ImplementationMode.COMPATIBLE);
            }
        } catch (Throwable ignored) {
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) forceTexturePreview(g.getChildAt(i));
        }
    }

    private static boolean returnOneBorrowed(Holder h, View view) {
        for (int i = 0; i < h.borrowed.size(); i++) {
            BorrowRec rec = h.borrowed.get(i);
            if (rec.view != view) continue;
            try {
                if (view.getParent() instanceof ViewGroup) {
                    ((ViewGroup) view.getParent()).removeView(view);
                }
            } catch (Throwable ignored) {}
            h.borrowed.remove(i);
            if (rec.parent != null && view.getParent() == null) {
                try {
                    if (rec.index >= 0 && rec.index <= rec.parent.getChildCount()) {
                        rec.parent.addView(view, rec.index, rec.lp);
                    } else {
                        rec.parent.addView(view, rec.lp);
                    }
                } catch (Throwable t) {
                    try { rec.parent.addView(view); } catch (Throwable ignored) {}
                }
            }
            return true;
        }
        return false;
    }

    private static void returnAllBorrowed(Holder h) {
        for (int i = h.borrowed.size() - 1; i >= 0; i--) {
            returnOneBorrowed(h, h.borrowed.get(i).view);
        }
    }

    private static boolean containsView(View root, View target) {
        if (root == null) return false;
        if (root == target) return true;
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (containsView(g.getChildAt(i), target)) return true;
            }
        }
        return false;
    }

    private static boolean isDescendantOf(View v, ViewGroup ancestor) {
        if (v == null || ancestor == null) return false;
        android.view.ViewParent p = v.getParent();
        while (p != null) {
            if (p == ancestor) return true;
            if (!(p instanceof View)) break;
            p = p.getParent();
        }
        return false;
    }

    private static void collectAll(View v, List<View> out) {
        if (v == null) return;
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectAll(g.getChildAt(i), out);
        }
    }

    private static boolean matchesSelector(View v, String sel, android.content.res.Resources res, boolean deep) {
        if (v == null || sel == null) return false;
        if (sel.startsWith("id:")) {
            String name = sel.substring(3).trim();
            try {
                return v.getId() != View.NO_ID && res != null
                        && name.equals(res.getResourceEntryName(v.getId()));
            } catch (Throwable t) { return false; }
        }
        if (sel.startsWith("class:")) {
            String name = sel.substring(6).trim();
            String simple = v.getClass().getSimpleName();
            return simple.equalsIgnoreCase(name)
                    || simple.toLowerCase(java.util.Locale.ROOT).contains(name.toLowerCase(java.util.Locale.ROOT))
                    || v.getClass().getName().equalsIgnoreCase(name);
        }
        if (sel.startsWith("desc:")) {
            CharSequence cd = v.getContentDescription();
            return cd != null && sel.substring(5).trim().contentEquals(cd);
        }
        if (sel.startsWith("tag:")) {
            Object tg = v.getTag();
            return tg != null && sel.substring(4).trim().contentEquals(String.valueOf(tg));
        }
        // 无前缀：类简单名精确匹配优先
        return v.getClass().getSimpleName().equalsIgnoreCase(sel);
    }

    private static void runOnUiSync(Activity act, Runnable r) {
        if (Looper.myLooper() == Looper.getMainLooper()) { r.run(); return; }
        final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
        final Runnable wrapped = new Runnable() {
            @Override public void run() { try { r.run(); } finally { latch.countDown(); } }
        };
        act.runOnUiThread(wrapped);
        try { latch.await(5, java.util.concurrent.TimeUnit.SECONDS); } catch (Throwable ignored) {}
    }

    // ================================================================ 类加载器缓存

    private static ClassLoader loaderFor(Activity act, PluginPackage pkg, File pluginDir, File dex) throws Exception {
        String key = pkg.id + "|" + dex.getAbsolutePath() + "|" + dex.length() + "|" + dex.lastModified()
                + "|" + pkg.version;
        synchronized (LOADERS) {
            ClassLoader cached = LOADERS.get(key);
            if (cached != null) return cached;
            // 清理同插件的旧版本缓存
            java.util.Iterator<Map.Entry<String, ClassLoader>> it = LOADERS.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<String, ClassLoader> e = it.next();
                if (e.getKey().startsWith(pkg.id + "|")) it.remove();
            }
            File opt = new File(act.getCacheDir(), "native_ui_dex");
            if (!opt.exists()) opt.mkdirs();
            File libDir = new File(pluginDir, "lib");
            NativePageClassLoader cl = new NativePageClassLoader(dex.getAbsolutePath(), opt.getAbsolutePath(),
                    libDir.getAbsolutePath(), NativePageHost.class.getClassLoader());
            LOADERS.put(key, cl);
            return cl;
        }
    }
}
