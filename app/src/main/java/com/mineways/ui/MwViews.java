package com.mineways.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.Toolbar;
import androidx.core.widget.NestedScrollView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.mineways.R;
import com.mineways.cloud.CloudCatalog;
import com.mineways.cloud.FeatureGate;

/**
 * 原生 View 页面的统一视觉内核：所有工具页共用的字阶、色阶、圆角、间距、按钮、输入框、
 * 分隔线都从这里出，页面里不再自己写十六进制色和 {@code new GradientDrawable()}。
 *
 * <p>为什么做成「内核 + 遍历重写」而不是一页页改：这个 App 有二十多个工具页，每页都各自手搓
 * {@code round(PANEL, 14)}（BrandScrub 12 处、ColorCode 8 处、Gif 8 处…）。一页页改要几十次提交，
 * 还会漏；把样式收进一个内核，再把每个页面那几个私有构造方法改成转发到内核，**所有页面同时**
 * 换成同一套设计，业务逻辑一行都不碰。{@link MwChrome} 还会在生命周期上兜一次底，
 * 新加的页面就算忘了接也是这个视觉。
 *
 * <p>内核只改「看起来怎样」，不改结构、不改 id、不改文本、不改点击行为。唯一例外是
 * {@link #round} —— 它是各页背景构造方法的替身，遇到有彩色（色卡、状态色）会原样保留实心，
 * 只有中性深色底才被换成玻璃层，免得把「选颜色」这种功能洗成透明的。
 *
 * <p>全部参数云控（{@code ui_accent / ui_radius / ui_glass / ui_motion / ui_restyle}），
 * 真机上观感不对可以一句话下发退回，不用重编包。
 */
public final class MwViews {

    // ── 出厂色板（保留兼容常量 + 按 Context 实时切换深浅色）──────────────
    public static final int BG = 0xFF000000;
    public static final int BG_TOP = 0xFF000000;
    public static final int SURFACE = 0x0FFFFFFF;
    public static final int SURFACE_HIGH = 0x14FFFFFF;
    public static final int TEXT = 0xFFFFFFFF;
    public static final int TEXT_2 = 0x99FFFFFF;
    public static final int TEXT_3 = 0x5CFFFFFF;
    public static final int HAIRLINE = 0x1AFFFFFF;
    public static final int ACCENT = 0xFFFFFFFF;
    public static final int GRAD_FROM = 0xFFFFFFFF;
    public static final int GRAD_TO = 0xFFC9CDD2;
    public static final int ON_ACCENT = 0xFF000000;
    public static final int OK = 0xFF4FBF7B;
    public static final int INFO = 0xFF59A8FF;
    public static final int WARN = 0xFFE09551;
    public static final int DANGER = 0xFFE07B7B;

    // 浅色色板（柔光天光冷白底 + 高对比深墨字 + 压深语义色）
    public static final int BG_LIGHT = 0xFFEBF1FA;
    public static final int SURFACE_LIGHT = 0xBDFFFFFF;
    public static final int SURFACE_HIGH_LIGHT = 0xDBFFFFFF;
    public static final int TEXT_LIGHT = 0xFF0E1117;
    public static final int TEXT_2_LIGHT = 0xC70E1117;
    public static final int TEXT_3_LIGHT = 0x990E1117;
    public static final int HAIRLINE_LIGHT = 0x1E0F172A;
    public static final int ACCENT_LIGHT = 0xFF111318;
    public static final int GRAD_TO_LIGHT = 0xFF2B3140;
    public static final int ON_ACCENT_LIGHT = 0xFFFFFFFF;
    public static final int OK_LIGHT = 0xFF168A4C;
    public static final int INFO_LIGHT = 0xFF1D6FE2;
    public static final int WARN_LIGHT = 0xFFC26A18;
    public static final int DANGER_LIGHT = 0xFFD63E3E;

    /** 当前生效主题是否为深色模式（尊重用户在 MwSkin 选择的皮肤，出厂默认跟随系统）。 */
    public static boolean isDark(Context c) {
        if (c == null) {
            return MwTokens.isDark();
        }
        return !com.mineways.ui.skin.MwSkin.isLightActive(c);
    }

    /** 强调色上的文字：按当前强调色的相对亮度选黑或白。 */
    public static int onAccent() {
        return onColor(S.accent);
    }

    public static int bg(Context c) {
        boolean dark = isDark(c);
        if (com.mineways.newyear.FestivalTheme.active()) {
            return com.mineways.newyear.FestivalTheme.bg(dark);
        }
        return dark ? 0xFF07080D : BG_LIGHT;
    }
    public static int surface(Context c) { return isDark(c) ? SURFACE : SURFACE_LIGHT; }
    public static int surfaceHigh(Context c) { return isDark(c) ? SURFACE_HIGH : SURFACE_HIGH_LIGHT; }
    public static int text(Context c) { return isDark(c) ? TEXT : TEXT_LIGHT; }
    public static int text2(Context c) { return isDark(c) ? TEXT_2 : TEXT_2_LIGHT; }
    public static int text3(Context c) { return isDark(c) ? TEXT_3 : TEXT_3_LIGHT; }
    public static int hairline(Context c) { return isDark(c) ? HAIRLINE : HAIRLINE_LIGHT; }
    public static int accent(Context c) { return isDark(c) ? ACCENT : ACCENT_LIGHT; }
    public static int onAccent(Context c) {
        int acc = style(c).accent;
        return onColor(acc);
    }
    public static int ok(Context c) { return isDark(c) ? OK : OK_LIGHT; }
    public static int info(Context c) { return isDark(c) ? INFO : INFO_LIGHT; }
    public static int warn(Context c) { return isDark(c) ? WARN : WARN_LIGHT; }
    public static int danger(Context c) { return isDark(c) ? DANGER : DANGER_LIGHT; }

    /** 浅色模式下把原本针对暗底的偏亮语义色稍微压深，保证白底可读性。 */
    public static int adaptSemantic(Context c, int color) {
        if (isDark(c) || !isSemantic(color)) {
            return color;
        }
        int a = color >>> 24;
        int r = Color.red(color), g = Color.green(color), b = Color.blue(color);
        int lum = (r * 299 + g * 587 + b * 114) / 1000;
        if (lum <= 135) {
            return color;
        }
        return Color.argb(a, Math.round(r * 0.68f), Math.round(g * 0.68f), Math.round(b * 0.68f));
    }

    /** 一次运行的界面参数（云控覆盖 + 系统深浅色）。 */
    public static final class Style {
        public int accent = ACCENT;
        public int radiusDp = 16;
        public boolean glass = true;
        public boolean motion = true;
        /** ui_flow=0 时页底流光关掉（纯静底）。 */
        public boolean flow = true;
        /** ui_restyle=0 时整套重写关掉。 */
        public boolean restyle = true;
        /** 是否为深色模式（跟随系统）。 */
        public boolean dark = true;
    }

    private static final Style S = new Style();

    private MwViews() {
    }

    /** 读云控覆盖并同步当前皮肤/系统深浅色。 */
    public static Style style(Context ctx) {
        boolean dark = isDark(ctx);
        S.dark = dark;
        FeatureGate gate = CloudCatalog.gate();
        String accentRaw = com.mineways.cloud.CloudFlags.str(gate, "ui_accent", "");
        if (accentRaw != null && accentRaw.trim().length() > 0) {
            S.accent = parseColor(accentRaw, dark ? ACCENT : ACCENT_LIGHT);
        } else if (com.mineways.newyear.FestivalTheme.active()) {
            S.accent = com.mineways.newyear.FestivalTheme.accent(dark);
        } else {
            S.accent = com.mineways.ui.skin.MwSkin.accent(ctx);
        }
        MwFlow.setTint(com.mineways.newyear.FestivalTheme.flowTint());
        S.radiusDp = com.mineways.cloud.CloudFlags.num(gate, "ui_radius", 16, 0, 32);
        S.glass = com.mineways.GlassPolicy.glassOn(ctx,
                com.mineways.cloud.CloudFlags.bool(gate, "ui_glass", true));
        S.motion = com.mineways.cloud.CloudFlags.bool(gate, "ui_motion", true)
                && !com.mineways.GlassPolicy.dropMotion();
        S.flow = com.mineways.cloud.CloudFlags.bool(gate, "ui_flow", true)
                && !com.mineways.GlassPolicy.dropFlow();
        S.restyle = com.mineways.cloud.CloudFlags.bool(gate, "ui_restyle", true);
        return S;
    }

    /**
     * 页面根底：深色纯黑 + 星空流光；浅色柔光冷白 + 柔和氛围（{@code ui_flow=0} 时纯静底）。
     */
    public static Drawable pageBackground(Context c) {
        Style st = style(c);
        if (!st.flow) {
            return new android.graphics.drawable.ColorDrawable(bg(c));
        }
        return new FlowLightDrawable(c, st);
    }

    // ── 页面重写（由 MwChrome 在生命周期上触发）──────────────────────────────

    /**
     * Activity 建完内容后调一次：整棵视图树换新视觉。
     *
     * <p>页面自己也可以在建完界面后手动调一次（比如异步刷新列表之后加了新行）。
     */
    public static void restyle(Activity act) {
        Style st = style(act);
        if (!st.restyle) {
            return;
        }
        // 两个启动闸门页已经按同一套体系手工铺好（玻璃卡 + 胶囊按钮 + 流光底），
        // 不再走遍历重写：遍历会按字号重刷文字色，主按钮的深色字会被刷成浅色而看不清。
        final String gate = act.getClass().getSimpleName();
        if ("UpdateGateActivity".equals(gate) || "CloudGateActivity".equals(gate)
                || "AstrBotActivity".equals(gate) || "LogAnalyzerActivity".equals(gate)
                || "GuardLinkActivity".equals(gate) || "GuardConfirmActivity".equals(gate)) {
            return;
        }
        View root = act.findViewById(android.R.id.content);
        if (root == null) {
            return;
        }
        // 首页那块 content 正是底部玻璃导航栏每帧采样的源：给它刷一层死黑，栏里透出来的就是黑边
        // （真机反馈「不通透 / 有黑边」的根因）。所以首页只重写子树，根底一律不碰；其它页面
        // 「没有底」或「还铺着旧调色板的深灰底」都换成纯黑 + 白色流光 —— 玻璃面板透出来的才是活的。
        // 自绘界面（OpenCut / Blockbench / 小游戏这些，名单同 MwPageGlass.SKIP）不动它们的底。
        boolean main = "MainActivity".equals(act.getClass().getSimpleName());
        if (!main && (root.getBackground() == null || isOldRootDark(root.getBackground())
                || isPlainSurface(root.getBackground()))) {
            root.setBackground(new FlowLightDrawable(act, st));
        }
        walk((ViewGroup) root, st, 0, main);
        if (!main) {
            enhanceSecondaryPage(root, st);
        }
    }

    /**
     * 二级功能页的共同细节：一次性的轻入场、平滑滚动与可点控件的触感反馈。
     *
     * <p>页面本身仍保留原来的结构和业务控件；这里仅在统一视觉层补足层次，避免每个工具页
     * 各自复制一套动画和触摸处理。动效受 {@code ui_motion} 控制，低端机或云端关闭时保持
     * 立即可用的静态布局。</p>
     */
    private static void enhanceSecondaryPage(final View root, final Style st) {
        if (root == null) {
            return;
        }
        root.post(new Runnable() {
            @Override
            public void run() {
                ViewGroup content = findMotionContainer(root);
                if (content == null) {
                    return;
                }
                if (content instanceof ScrollView) {
                    ((ScrollView) content).setSmoothScrollingEnabled(true);
                    content.setVerticalScrollBarEnabled(false);
                    content.setClipToPadding(false);
                }
                // 原生工具页经常在异步回调里追加结果行。把可滚动内容的边界留出来，
                // 让最后一张结果卡停在底部悬浮层之上，避免按钮被导航栏压住。
                if (content instanceof ScrollView) {
                    ScrollView scroll = (ScrollView) content;
                    int bottom = Math.max(scroll.getPaddingBottom(), dp(scroll, 28));
                    if (bottom != scroll.getPaddingBottom()) {
                        scroll.setPadding(scroll.getPaddingLeft(), scroll.getPaddingTop(),
                                scroll.getPaddingRight(), bottom);
                    }
                }
                content.setTag(R.id.mw_entrance_played, Boolean.TRUE);
                if (!st.motion) {
                    return;
                }
                int order = 0;
                for (int i = 0; i < content.getChildCount(); i++) {
                    View child = content.getChildAt(i);
                    if (child.getVisibility() != View.VISIBLE || child.getId() == R.id.mw_overlay) {
                        continue;
                    }
                    // 页面根通常只有一个纵向列，再向下展开一层让卡片按顺序出现。
                    if (content.getChildCount() == 1 && child instanceof ViewGroup) {
                        animateChildren((ViewGroup) child, st, order);
                    } else {
                        animateOne(child, st, order++);
                    }
                    break;
                }
            }
        });
    }

    private static ViewGroup findMotionContainer(View root) {
        if (!(root instanceof ViewGroup)) {
            return null;
        }
        ViewGroup group = (ViewGroup) root;
        if (group.getTag(R.id.mw_entrance_played) != null) {
            return null;
        }
        // 二级页骨架与水印层都可能包在 content 根外面；穿透骨架后继续对真实滚动容器
        // 做分组入场，避免整个页面被当成一个大卡片同时淡入。
        if (group.getTag(R.id.mw_shell) != null && group.getChildCount() > 0) {
            View child = group.getChildAt(0);
            if (child instanceof ViewGroup) {
                ViewGroup nested = (ViewGroup) child;
                if (nested instanceof ScrollView) {
                    return nested;
                }
                ViewGroup found = findMotionContainer(nested);
                if (found != null) {
                    return found;
                }
            }
        }
        ViewGroup nestedShell = findShellDescendant(group);
        if (nestedShell != null) {
            ViewGroup found = findMotionContainer(nestedShell);
            if (found != null) {
                return found;
            }
        }
        View current = group;
        // content 根 → ScrollView → 页面纵向列。
        for (int depth = 0; depth < 3 && current instanceof ViewGroup; depth++) {
            ViewGroup g = (ViewGroup) current;
            if (g.getTag(R.id.mw_entrance_played) != null) {
                return null;
            }
            if (g instanceof ScrollView) {
                return g;
            }
            if (g.getChildCount() != 1 || !(g.getChildAt(0) instanceof ViewGroup)) {
                return g;
            }
            current = g.getChildAt(0);
        }
        return current instanceof ViewGroup ? (ViewGroup) current : null;
    }

    private static ViewGroup findShellDescendant(ViewGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (!(child instanceof ViewGroup)) {
                continue;
            }
            ViewGroup nested = (ViewGroup) child;
            if (nested.getTag(R.id.mw_shell) != null) {
                return nested;
            }
            ViewGroup found = findShellDescendant(nested);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static void animateChildren(ViewGroup group, Style st, int startOrder) {
        int order = startOrder;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE || child.getHeight() == 0) {
                continue;
            }
            animateOne(child, st, order++);
        }
    }

    private static void animateOne(final View child, Style st, int order) {
        if (child.getHeight() == 0 || child.getTag(R.id.mw_entrance_played) != null) {
            return;
        }
        child.setTag(R.id.mw_entrance_played, Boolean.TRUE);
        child.setAlpha(0f);
        child.setTranslationY(dp(child, 12));
        child.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(Math.min(180L, order * 38L))
                .setDuration(260L)
                .setInterpolator(new android.view.animation.DecelerateInterpolator(1.35f))
                .withEndAction(() -> {
                    child.setAlpha(1f);
                    child.setTranslationY(0f);
                })
                .start();
    }

    /** 主题或 XML 铺的纯色表面底，也统一换上自适应流光底。 */
    private static boolean isPlainSurface(Drawable d) {
        if (!(d instanceof android.graphics.drawable.ColorDrawable)) {
            return false;
        }
        int color = ((android.graphics.drawable.ColorDrawable) d).getColor();
        return color != 0 && !isSemantic(color);
    }

    /** 旧页面自己铺的深灰根底（每页本地 BG 常量）→ 值得换成流光；自绘的黑/彩底不动。 */
    private static boolean isOldRootDark(Drawable d) {
        int color;
        try {
            if (d instanceof GradientDrawable) {
                android.content.res.ColorStateList c = ((GradientDrawable) d).getColor();
                color = c == null ? 0 : c.getDefaultColor();
            } else if (d instanceof android.graphics.drawable.ColorDrawable) {
                color = ((android.graphics.drawable.ColorDrawable) d).getColor();
            } else {
                return false;
            }
        } catch (Throwable ignored) {
            return false;
        }
        return color != 0 && !isSemantic(color) && isOldNeutral(color);
    }

    /** 递归重写：统一视觉与所有残留原生安卓控件（按钮、顶栏、输入框、开关、复选/单选、下拉框、进度条）。 */
    private static void walk(ViewGroup group, Style st, int depth, boolean isMain) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View v = group.getChildAt(i);
            if (v.getTag(com.mineways.R.id.native_page_holder) != null) continue;
            // WebView 与 ComposeView 的子树各归其渲染体系，整块跳过
            if (v instanceof android.webkit.WebView
                    || v instanceof androidx.compose.ui.platform.AbstractComposeView) {
                continue;
            }
            decorateClickable(v, st);
            if (depth == 0 && !isMain && v instanceof ViewGroup && isPlainSurface(v.getBackground())) {
                v.setBackground(null);
            }
            if (v instanceof Toolbar) {
                styleToolbar((Toolbar) v, st);
                continue;
            }
            if (v instanceof TextInputLayout) {
                styleTextInputLayout((TextInputLayout) v, st);
                walk((ViewGroup) v, st, depth + 1, isMain);
                continue;
            }
            if (v instanceof MaterialButton) {
                styleMaterialButton((MaterialButton) v, st);
                continue;
            }
            if (v instanceof SwitchCompat) {
                styleSwitchCompat((SwitchCompat) v, st);
                continue;
            }
            if (v instanceof Switch) {
                styleSwitch((Switch) v, st);
                continue;
            }
            if (v instanceof CheckBox || v instanceof RadioButton) {
                styleCompound((CompoundButton) v, st);
                continue;
            }
            if (v instanceof Spinner) {
                styleSpinner((Spinner) v, st);
                continue;
            }
            if (v instanceof SeekBar) {
                styleSeekBar((SeekBar) v, st);
                continue;
            }
            if (v instanceof ProgressBar) {
                styleProgressBar((ProgressBar) v, st);
                continue;
            }

            boolean insideTil = v instanceof TextInputEditText
                    || (v.getParent() instanceof View && v.getParent().getParent() instanceof TextInputLayout);
            if (!insideTil) {
                decolor(v, st);
            }
            if (v instanceof TextView && !(v instanceof Button) && !(v instanceof EditText)) {
                paintText((TextView) v, st);
            }
            if (v instanceof EditText) {
                if (insideTil) {
                    styleTextInputChild((EditText) v, st);
                } else {
                    styleInput((EditText) v, st);
                }
            }
            if (v instanceof Button) {
                pill((Button) v, st);
            }
            if ((v instanceof LinearLayout || v instanceof FrameLayout) && !(v instanceof TextInputLayout)) {
                panel((ViewGroup) v, st);
            }
            if (v instanceof ScrollView) {
                ScrollView sv = (ScrollView) v;
                sv.setClipToPadding(false);
                sv.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
            } else if (v instanceof NestedScrollView) {
                NestedScrollView nsv = (NestedScrollView) v;
                nsv.setClipToPadding(false);
                nsv.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
            } else if (v instanceof HorizontalScrollView) {
                v.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
            }
            if (v instanceof ViewGroup) {
                walk((ViewGroup) v, st, depth + 1, isMain);
            }
        }
    }

    /**
     * 给页面自建的可点击容器补上统一的按压层。背景仍由页面自己决定，
     * 这里只提供一圈轻微的高光反馈，避免点击后像没有响应；已经有前景层的控件不重复覆盖。
     */
    private static void decorateClickable(View v, Style st) {
        if (v == null || !v.isClickable() || v.getId() == R.id.mw_overlay
                || v.getTag(R.id.mw_feedback) != null) {
            return;
        }
        v.setTag(R.id.mw_feedback, Boolean.TRUE);
        if (v.getForeground() == null && !(v.getBackground() instanceof android.graphics.drawable.RippleDrawable)
                && (v instanceof TextView || v instanceof ViewGroup)) {
            int color = st.dark ? 0x24FFFFFF : 0x180F172A;
            addRipple(v, color);
        }
    }

    /**
     * 去漆：功能页各自手写的旧中性深色实底（BlenderActivity 的 CARD/INPUT、ActivationDialog 的
     * BG 这类，每页一套本地常量）一律换成透明玻璃，让黑底与流光透出来。
     *
     * <p>只碰「确认是旧调色板」的颜色：语义色（色卡、状态色）原样保留，改了就是改功能。
     */
    private static void decolor(View v, Style st) {
        if (v instanceof android.webkit.WebView || v.getBackground() == null
                || v.getId() == R.id.bb2obj_panel) {
            return;
        }
        Drawable d = v.getBackground();
        int color;
        int radiusDp = 14;
        try {
            if (d instanceof GradientDrawable) {
                GradientDrawable gd = (GradientDrawable) d;
                android.content.res.ColorStateList c = gd.getColor();
                color = c == null ? 0 : c.getDefaultColor();
                radiusDp = Math.round(gd.getCornerRadius()
                        / v.getResources().getDisplayMetrics().density);
            } else if (d instanceof android.graphics.drawable.ColorDrawable) {
                color = ((android.graphics.drawable.ColorDrawable) d).getColor();
            } else {
                return;
            }
        } catch (Throwable ignored) {
            return;
        }
        if (color == 0 || isSemantic(color) || !isOldNeutral(color)) {
            return;
        }
        v.setBackground(glass(v.getContext(), st, radiusDp <= 0 ? 14 : radiusDp, color, v));
    }

    /** 旧调色板的中性深色（每页本地常量的值域）：黑到深灰蓝、无彩或极低饱和。 */
    static boolean isOldNeutral(int color) {
        if ((color >>> 24) < 0x60) {
            return false;
        }
        int r = Color.red(color), g = Color.green(color), b = Color.blue(color);
        int mx = Math.max(r, Math.max(g, b));
        if (mx - Math.min(r, Math.min(g, b)) > 32) {
            return false;
        }
        return mx <= 0x48;
    }

    /**
     * 字阶：按现有字号归类，不新增控件也不改文本。
     * 18sp 以上是大标题，15~18 是卡片标题，12.5~15 是正文，再小是说明。
     */
    private static void paintText(TextView t, Style st) {
        Context c = t.getContext();
        float sp = t.getTextSize() / t.getResources().getDisplayMetrics().scaledDensity;
        int cur = t.getCurrentTextColor();
        if (t.getHint() != null && cur == Color.TRANSPARENT) {
            return;
        }
        // 文字压在不透明实色底上时按 WCAG 对比度保护，避免刷成「字和底同色」
        int solid = solidFill(t);
        if (solid != 0) {
            if (contrastRatio(flat(cur, solid), solid) < 3.0) {
                t.setTextColor(onColor(solid));
            }
            MwDefaultFonts.apply(t);
            return;
        }
        // 旧品牌橙 = 退役的强调色，全部转成现在的强调色；语义橙 WARN 不在列
        if (cur == 0xFFD9603A) {
            cur = st.accent;
        }
        int txt1 = text(c);
        int txt2 = text2(c);
        int txt3 = text3(c);
        if (sp >= 18f) {
            t.setTextColor(isSemantic(cur) ? adaptSemantic(c, cur) : txt1);
            MwDefaultFonts.apply(t, 700, false);
            t.setLineSpacing(dp(t, 2), 1.12f);
        } else if (sp >= 15f) {
            t.setTextColor(isSemantic(cur) ? adaptSemantic(c, cur) : txt1);
            MwDefaultFonts.apply(t, 700, false);
            t.setLineSpacing(dp(t, 2), 1.2f);
        } else if (sp >= 12.5f) {
            t.setTextColor(isSemantic(cur) ? adaptSemantic(c, cur) : txt2);
            MwDefaultFonts.apply(t);
            t.setLineSpacing(dp(t, 3), 1.32f);
        } else {
            t.setTextColor(isSemantic(cur) ? adaptSemantic(c, cur) : txt3);
            MwDefaultFonts.apply(t);
            t.setLineSpacing(dp(t, 2), 1.35f);
        }
    }

    private static void bold(TextView t) {
        MwDefaultFonts.apply(t, 700, false);
    }

    /** 这颗文字的底是不是「不透明实色」（alpha >= 0xE0）。 */
    private static int solidFill(TextView t) {
        Drawable d = t.getBackground();
        if (d == null) {
            return 0;
        }
        int color;
        try {
            if (d instanceof GradientDrawable) {
                android.content.res.ColorStateList cs = ((GradientDrawable) d).getColor();
                color = cs == null ? 0 : cs.getDefaultColor();
            } else if (d instanceof android.graphics.drawable.ColorDrawable) {
                color = ((android.graphics.drawable.ColorDrawable) d).getColor();
            } else {
                return 0;
            }
        } catch (Throwable ignored) {
            return 0;
        }
        return (color >>> 24) >= 0xE0 ? color : 0;
    }

    /** 压在任意实色上的文字色：按该色的相对亮度选黑或白。 */
    public static int onColor(int bg) {
        float r = ((bg >> 16) & 0xFF) / 255f;
        float g = ((bg >> 8) & 0xFF) / 255f;
        float b = (bg & 0xFF) / 255f;
        float lum = 0.2126f * r + 0.7152f * g + 0.0722f * b;
        return lum > 0.55f ? 0xFF000000 : 0xFFFFFFFF;
    }

    /** 半透明文字按自身 alpha 合成到底色上。 */
    private static int flat(int color, int bg) {
        int a = color >>> 24;
        if (a >= 0xFF) {
            return color;
        }
        float k = a / 255f;
        int r = Math.round(Color.red(color) * k + Color.red(bg) * (1 - k));
        int g = Math.round(Color.green(color) * k + Color.green(bg) * (1 - k));
        int b = Math.round(Color.blue(color) * k + Color.blue(bg) * (1 - k));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static double relLum(int c) {
        double r = channel(Color.red(c) / 255.0);
        double g = channel(Color.green(c) / 255.0);
        double b = channel(Color.blue(c) / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double channel(double v) {
        return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    /** 两色的 WCAG 对比度（1~21）；3.0 是大字/按钮的最低可读线。 */
    public static double contrastRatio(int a, int b) {
        double la = relLum(a);
        double lb = relLum(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    /** 有彩色倾向（不是灰白黑）就当语义色保留：橙/绿/蓝/红/紫，还有色卡页的那些真颜色。 */
    public static boolean isSemantic(int color) {
        int a = color >>> 24;
        if (a < 0x80) {
            return false;
        }
        int r = Color.red(color), g = Color.green(color), b = Color.blue(color);
        int mx = Math.max(r, Math.max(g, b));
        int mn = Math.min(r, Math.min(g, b));
        return mx - mn > 40;
    }

    /** 面板：原来用纯色圆角的地方换成玻璃层（半透渐变 + 上亮下暗描边）。 */
    private static void panel(ViewGroup v, Style st) {
        Drawable d = v.getBackground();
        if (!(d instanceof GradientDrawable)) {
            return;
        }
        GradientDrawable gd = (GradientDrawable) d;
        int tint;
        try {
            android.content.res.ColorStateList c = gd.getColor();
            int color = c == null ? 0 : c.getDefaultColor();
            if (color == 0 || isSemantic(color)) {
                return;      // 语义底（进度条、色块、状态提示）不动，改了就是改功能
            }
            tint = color;
        } catch (Throwable ignored) {
            return;          // 渐变底的面板保持原样更安全
        }
        v.setBackground(glass(v.getContext(), st, dpOf(v, gd), tint, v));
    }

    // ── 背景：各页私有 round() 的替身 ────────────────────────────────────────

    /**
     * 背景构造：中性深色底 → 玻璃层；有彩色底（色卡、档位色、状态提示）→ 原色但收圆、
     * 加一道顶部高光。返回的一律是可用的 Drawable，页面调用点一个都不用改签名。
     */
    public static Drawable round(Context c, int color, int radiusDp) {
        return round(c, style(c), color, radiusDp);
    }

    static Drawable round(Context c, Style st, int color, int radiusDp) {
        if (isSemantic(color)) {
            GradientDrawable gd = new GradientDrawable();
            gd.setCornerRadius(dp(c, fix(radiusDp)));
            gd.setColor(color);
            return gd;
        }
        return glass(c, st, radiusDp <= 0 ? st.radiusDp : radiusDp, color);
    }

    /** 一块玻璃面板底（不绑定宿主：折射退化成平面玻璃）。 */
    public static Drawable glass(Context c, Style st, int radiusDp, int tint) {
        return glass(c, st, radiusDp, tint, null);
    }

    /**
     * 一块玻璃面板底，并绑定宿主 View。
     *
     * <p>宿主只用来算「这块玻璃在整页的坐标」：页底的光带是解析函数，知道位置就能在
     * 面板内部按同一函数取样再偏移几 dp —— 不需要抓位图，也不会多一层 RenderEffect。
     * 这是原生工具页从「半透明色块」变成「真玻璃」的关键。
     */
    public static Drawable glass(Context c, Style st, int radiusDp, int tint, View host) {
        boolean dark = st != null ? st.dark : isDark(c);
        MwSurfaceDrawable d = new MwSurfaceDrawable(dp(c, fix(radiusDp)),
                st == null || st.glass, tint == 0 ? surface(c) : tint, dark);
        d.setDensity(c.getResources().getDisplayMetrics().density);
        d.setFlow(st == null || st.flow);
        d.setHost(host);
        return d;
    }

    /** 强调色实心底（主按钮、选中态），深色白→银灰，浅色深墨→炭灰。 */
    public static Drawable accentFill(Context c, int radiusDp, boolean gradient) {
        Style st = style(c);
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(c, fix(radiusDp)));
        if (gradient) {
            gd.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);
            if (com.mineways.newyear.FestivalTheme.active()) {
                // 朱砂态：朱砂 → 鎏金（金只占末端，才能是"点缀"而不是红金渐变）
                int gilt = com.mineways.newyear.FestivalTheme.gilt(st.dark);
                gd.setColors(new int[]{st.accent, blend(st.accent, gilt, 0.38f)});
            } else {
                int to = st.dark ? GRAD_TO : GRAD_TO_LIGHT;
                gd.setColors(new int[]{st.accent, blend(st.accent, to, 0.55f)});
            }
        } else {
            gd.setColor(st.accent);
        }
        return gd;
    }

    /** 描边底（次要按钮、chip）。 */
    public static Drawable outline(Context c, int radiusDp, int strokeColor) {
        boolean dark = isDark(c);
        int actualStroke = (strokeColor == HAIRLINE && !dark) ? HAIRLINE_LIGHT : strokeColor;
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(c, fix(radiusDp)));
        gd.setColor(dark ? 0x0DFFFFFF : 0xB8FFFFFF);
        gd.setStroke(dp(c, 1), actualStroke);
        return gd;
    }

    /** 圆角归一到三档（对齐 4dp/8dp 栅格）：小胶囊 8 / 卡片 16 / 大面板 20 / 胶囊 100。 */
    private static int fix(int radiusDp) {
        if (radiusDp >= 100) {
            return 100;                  // 胶囊
        }
        if (radiusDp <= 8) {
            return 8;
        }
        return radiusDp <= 16 ? 16 : 20;
    }

    private static int dpOf(View v, GradientDrawable gd) {
        float r = gd.getCornerRadius();
        return Math.round(r / v.getResources().getDisplayMetrics().density);
    }

    // ── 结构件：新页面骨架直接用 ────────────────────────────────────────────

    /**
     * 二级页头部：小字类目 + 大标题 + 可读副标题。
     *
     * <p>顶部悬浮层负责全局返回与当前页定位，这块 hero 负责说明「这个工具能做什么」。
     * 原先第三参数虽然由页面传入却没有显示，导致很多二级页只剩一个孤立标题；现在把它
     * 重新放回同一张玻璃卡中，和首页的标题层级保持一致。</p>
     */
    public static View header(Context c, String eyebrow, String title, String sub) {
        Style st = style(c);
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(c, 18), dp(c, 17), dp(c, 18), dp(c, 16));
        col.setBackground(glass(c, st, 20, surface(c), col));
        LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        heroLp.leftMargin = dp(c, 16);
        heroLp.rightMargin = dp(c, 16);
        heroLp.topMargin = dp(c, 10);
        heroLp.bottomMargin = dp(c, 2);
        col.setLayoutParams(heroLp);
        if (eyebrow != null && eyebrow.length() > 0) {
            TextView e = new TextView(c);
            e.setText(eyebrow);
            e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            MwDefaultFonts.apply(e, 700, false);
            e.setTextColor(st.accent);
            e.setLetterSpacing(0.16f);
            GradientDrawable mark = new GradientDrawable();
            mark.setColor(st.accent);
            mark.setCornerRadius(dp(c, 2));
            mark.setBounds(0, 0, dp(c, 3), dp(c, 12));
            e.setCompoundDrawables(mark, null, null, null);
            e.setCompoundDrawablePadding(dp(c, 7));
            col.addView(e);
        }
        TextView t = new TextView(c);
        t.setText(title);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        MwDefaultFonts.apply(t, 700, false);
        t.setTextColor(text(c));
        t.setPadding(0, dp(c, eyebrow == null || eyebrow.length() == 0 ? 0 : 7), 0, 0);
        col.addView(t);
        if (sub != null && sub.trim().length() > 0) {
            TextView s = new TextView(c);
            s.setText(sub);
            s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            s.setTextColor(text2(c));
            MwDefaultFonts.apply(s, 400, false);
            s.setLineSpacing(dp(c, 3), 1.18f);
            s.setPadding(0, dp(c, 6), 0, 0);
            col.addView(s);
        }
        // 页头底部保留一条短光带，给长表单提供明确的起始锚点；它与首页玻璃高光同色，
        // 亮度很低，不会抢主标题的注意力。
        View rule = new View(c);
        GradientDrawable ruleBg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{alpha(st.accent, 0xC0), alpha(st.accent, 0x12), 0x00000000});
        ruleBg.setCornerRadius(dp(c, 2));
        rule.setBackground(ruleBg);
        LinearLayout.LayoutParams ruleLp = new LinearLayout.LayoutParams(dp(c, 42), dp(c, 2));
        ruleLp.topMargin = dp(c, 12);
        col.addView(rule, ruleLp);
        return col;
    }

    public static View header(Context c, String title, String sub) {
        return header(c, null, title, sub);
    }

    /** 区块标题：一句小字，左边一道强调色短竖。 */
    public static TextView section(Context c, String s) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        MwDefaultFonts.apply(t, 700, false);
        t.setTextColor(text(c));
        t.setLetterSpacing(0.04f);
        t.setPadding(dp(c, 16), dp(c, 18), dp(c, 16), dp(c, 8));
        // 与 Compose 首页同一套短竖条，给原生页的长内容建立清晰的分区锚点。
        GradientDrawable mark = new GradientDrawable();
        mark.setColor(style(c).accent);
        mark.setCornerRadius(dp(c, 2));
        mark.setBounds(0, 0, dp(c, 3), dp(c, 16));
        t.setCompoundDrawables(mark, null, null, null);
        t.setCompoundDrawablePadding(dp(c, 8));
        return t;
    }

    /** 说明文字（弱），页面里满屏的 hint/tip 都走它；传入深色静态常量时在浅色模式下自动映射为对应深墨灰。 */
    public static TextView body(Context c, String s, int color, float sizeSp) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        MwDefaultFonts.apply(t, 400, false);
        t.setTextColor(resolveTextColor(c, color));
        t.setLineSpacing(dp(c, 3), 1.3f);
        return t;
    }

    /** 把调用方传入的传统深色常量（TEXT / TEXT_2 / TEXT_3 / 泛白中性色 / 语义色）映射到当前深浅色。 */
    public static int resolveTextColor(Context c, int color) {
        if (isDark(c)) {
            return color;
        }
        if (color == TEXT || color == 0xFFEDEDED || color == 0xFFF2F3F5 || color == 0xFFF4F8FF) {
            return TEXT_LIGHT;
        }
        if (color == TEXT_2 || color == 0xFF9AA1AB || color == 0xFFC2CDDD) {
            return TEXT_2_LIGHT;
        }
        if (color == TEXT_3 || color == 0xFF8C98AA || color == 0xFF8A9099) {
            return TEXT_3_LIGHT;
        }
        if (isSemantic(color)) {
            return adaptSemantic(c, color);
        }
        // 兜底：任意浅灰/半透明白等深色模式中性字色，在浅色模式下映射为对应层级深墨色
        int a = color >>> 24;
        if (a >= 0x30) {
            int r = Color.red(color), g = Color.green(color), b = Color.blue(color);
            int mx = Math.max(r, Math.max(g, b));
            int mn = Math.min(r, Math.min(g, b));
            int lum = (r * 299 + g * 587 + b * 114) / 1000;
            if (mx - mn <= 38 && lum >= 165) {
                if (a >= 0xD0) {
                    return TEXT_LIGHT;
                }
                if (a >= 0x70) {
                    return TEXT_2_LIGHT;
                }
                return TEXT_3_LIGHT;
            }
        }
        return color;
    }

    /** 一行文字按钮（可点），替代原来「一个 TextView 挂点击」到处乱摆的做法。 */
    public static TextView link(Context c, String s, View.OnClickListener go) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        MwDefaultFonts.apply(t, 600, false);
        t.setTextColor(style(c).accent);
        t.setPadding(dp(c, 16), dp(c, 8), dp(c, 16), dp(c, 8));
        t.setBackground(outline(c, 100, hairline(c)));
        addRipple(t, isDark(c) ? 0x24FFFFFF : 0x180F172A);
        if (go != null) {
            t.setOnClickListener(go);
        }
        return t;
    }

    /** 胶囊按钮：主要走强调渐变，次要走 1px 描边。 */
    public static TextView pillButton(Context c, String label, boolean primary, View.OnClickListener go) {
        TextView t = new TextView(c);
        t.setText(label);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        MwDefaultFonts.apply(t, 700, false);
        t.setTextColor(primary ? onAccent(c) : text2(c));
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(c, 48));
        t.setAllCaps(false);
        t.setPadding(dp(c, 20), dp(c, 12), dp(c, 20), dp(c, 12));
        t.setBackground(primary ? accentFill(c, 100, true) : outline(c, 100, hairline(c)));
        addRipple(t, primary ? (isDark(c) ? 0x35FFFFFF : 0x240F172A)
                : (isDark(c) ? 0x24FFFFFF : 0x180F172A));
        if (go != null) {
            t.setOnClickListener(go);
        }
        return t;
    }

    /** 小标签 chip（档位、状态、筛选）。 */
    public static TextView chip(Context c, String text, int color) {
        int col = adaptSemantic(c, color);
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        MwDefaultFonts.apply(t, 600, false);
        t.setTextColor(col);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 8), dp(c, 4), dp(c, 8), dp(c, 4));
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(c, 100));
        gd.setColor(alpha(col, isDark(c) ? 0x26 : 0x1A));
        gd.setStroke(dp(c, 1), alpha(col, isDark(c) ? 0x59 : 0x40));
        t.setBackground(gd);
        return t;
    }

    /** 内缩分隔线。 */
    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(hairline(c));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 1));
        lp.leftMargin = dp(c, 16);
        lp.rightMargin = dp(c, 16);
        v.setLayoutParams(lp);
        return v;
    }

    /** 一张玻璃卡容器（横向内边距交给页面，卡片自己只负责底）。 */
    public static LinearLayout card(Context c) {
        return card(c, 0);
    }

    public static LinearLayout card(Context c, int topMarginDp) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(c, 18), dp(c, 17), dp(c, 18), dp(c, 17));
        box.setBackground(glass(c, style(c), 16, surface(c), box));
        box.setClipToPadding(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, topMarginDp);
        box.setLayoutParams(lp);
        return box;
    }

    /** 输入框：磨砂圆角 + 1px 描边（消除原生 EditText 下划线）。 */
    public static void styleInput(EditText e, Style st) {
        Context c = e.getContext();
        e.setTextColor(text(c));
        e.setHintTextColor(text3(c));
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        MwDefaultFonts.apply(e, 400, false);
        int r = st.radiusDp >= 16 ? 16 : st.radiusDp;
        if (st.glass) {
            e.setBackground(glass(c, st, r, surface(c), e));
            e.setPadding(dp(e, 12), dp(e, 12), dp(e, 12), dp(e, 12));
            return;
        }
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(e, fix(r)));
        gd.setColor(surfaceHigh(c));
        gd.setStroke(dp(e, 1), hairline(c));
        e.setBackground(gd);
        int pad = dp(e, 12);
        e.setPadding(pad, pad, pad, pad);
    }

    public static EditText input(Context c, String hint) {
        EditText e = new EditText(c);
        e.setHint(hint);
        styleInput(e, style(c));
        return e;
    }

    /** 原生 Button 的统一胶囊美化。 */
    private static void pill(Button b, Style st) {
        Context c = b.getContext();
        if (st.glass) {
            b.setBackground(glass(c, st, 100, surface(c), b));
        } else {
            GradientDrawable gd = new GradientDrawable();
            gd.setCornerRadius(dp(b, 100));
            gd.setColor(surfaceHigh(c));
            gd.setStroke(dp(b, 1), hairline(c));
            b.setBackground(gd);
        }
        b.setTextColor(text(c));
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        MwDefaultFonts.apply(b, 700, false);
        b.setPadding(dp(b, 16), dp(b, 12), dp(b, 16), dp(b, 12));
        b.setStateListAnimator(null);
        addRipple(b, st.dark ? 0x28FFFFFF : 0x180F172A);
    }

    /** 保留玻璃背景，同时补一层轻量按压光晕，避免二级页的按钮点击后像没有响应。 */
    private static void addRipple(View v, int color) {
        if (android.os.Build.VERSION.SDK_INT < 21 || v == null) {
            return;
        }
        try {
            GradientDrawable mask = new GradientDrawable();
            mask.setColor(Color.WHITE);
            float radius = dp(v, 100);
            Drawable bg = v.getBackground();
            if (bg instanceof GradientDrawable) {
                float r = ((GradientDrawable) bg).getCornerRadius();
                if (r > 0f) radius = r;
            } else if (bg instanceof MwSurfaceDrawable) {
                radius = ((MwSurfaceDrawable) bg).radius;
            }
            mask.setCornerRadius(radius);
            v.setForeground(new RippleDrawable(ColorStateList.valueOf(color), null,
                    mask));
        } catch (Throwable ignored) {
            // 某些旧 ROM 不允许给特定控件设置 foreground，保留原有背景即可。
        }
    }

    /** 统一 MaterialButton（解决 backgroundTint 覆盖导致残留原生安卓绿按钮的问题）。 */
    private static void styleMaterialButton(MaterialButton b, Style st) {
        Context c = b.getContext();
        boolean outlined = b.getStrokeWidth() > 0;
        if (!outlined) {
            ColorStateList bgTint = b.getBackgroundTintList();
            if (bgTint != null && Color.alpha(bgTint.getDefaultColor()) < 0x30) {
                outlined = true;
            }
        }
        b.setCornerRadius(dp(b, 100));
        b.setInsetTop(0);
        b.setInsetBottom(0);
        b.setElevation(0f);
        b.setStateListAnimator(null);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        MwDefaultFonts.apply(b, 700, false);
        if (outlined) {
            b.setBackgroundTintList(ColorStateList.valueOf(st.dark ? 0x16FFFFFF : 0xD6FFFFFF));
            b.setStrokeWidth(dp(b, 1));
            b.setStrokeColor(ColorStateList.valueOf(hairline(c)));
            int fg = text(c);
            b.setTextColor(fg);
            b.setIconTint(ColorStateList.valueOf(fg));
        } else {
            b.setBackgroundTintList(ColorStateList.valueOf(st.accent));
            b.setStrokeWidth(0);
            int fg = onAccent(c);
            b.setTextColor(fg);
            b.setIconTint(ColorStateList.valueOf(fg));
        }
    }

    /** 统一 MaterialToolbar / Toolbar：去原生色块底、对齐双语粗体标题与返回图标着色。 */
    private static void styleToolbar(Toolbar tb, Style st) {
        Context c = tb.getContext();
        tb.setBackgroundColor(Color.TRANSPARENT);
        tb.setElevation(0f);
        int fg = text(c);
        tb.setTitleTextColor(fg);
        tb.setSubtitleTextColor(text2(c));
        Drawable nav = tb.getNavigationIcon();
        if (nav != null) {
            nav.mutate().setTint(fg);
        }
        Drawable overflow = tb.getOverflowIcon();
        if (overflow != null) {
            overflow.mutate().setTint(fg);
        }
        for (int i = 0; i < tb.getChildCount(); i++) {
            View child = tb.getChildAt(i);
            if (child instanceof TextView) {
                TextView tv = (TextView) child;
                tv.setTextColor(fg);
                MwDefaultFonts.apply(tv, 700, false);
            }
        }
    }

    /** 统一 TextInputLayout（ExportActivity 等 XML 表单页）。 */
    private static void styleTextInputLayout(TextInputLayout til, Style st) {
        Context c = til.getContext();
        float r = dp(til, 16);
        til.setBoxCornerRadii(r, r, r, r);
        til.setBoxBackgroundColor(st.dark ? 0x14FFFFFF : 0xD6FFFFFF);
        ColorStateList stroke = new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_focused}, new int[]{}},
                new int[]{st.accent, hairline(c)});
        til.setBoxStrokeColorStateList(stroke);
        ColorStateList hint = ColorStateList.valueOf(text3(c));
        til.setDefaultHintTextColor(hint);
        til.setHintTextColor(ColorStateList.valueOf(st.accent));
        til.setEndIconTintList(ColorStateList.valueOf(text2(c)));
        til.setStartIconTintList(ColorStateList.valueOf(text2(c)));
    }

    private static void styleTextInputChild(EditText e, Style st) {
        Context c = e.getContext();
        e.setTextColor(text(c));
        e.setHintTextColor(text3(c));
        MwDefaultFonts.apply(e, 400, false);
    }

    /** 统一原生 Switch：自定义平滑胶囊轨道 + 圆形滑块，告别系统默认绿/灰开关。 */
    private static void styleSwitch(Switch sw, Style st) {
        Context c = sw.getContext();
        sw.setTextColor(text(c));
        MwDefaultFonts.apply(sw, 500, false);
        sw.setTrackDrawable(buildSwitchTrack(c, st));
        sw.setThumbDrawable(buildSwitchThumb(c, st));
        sw.setShowText(false);
    }

    private static void styleSwitchCompat(SwitchCompat sw, Style st) {
        Context c = sw.getContext();
        sw.setTextColor(text(c));
        MwDefaultFonts.apply(sw, 500, false);
        sw.setTrackDrawable(buildSwitchTrack(c, st));
        sw.setThumbDrawable(buildSwitchThumb(c, st));
        sw.setShowText(false);
    }

    private static Drawable buildSwitchTrack(Context c, Style st) {
        int h = dp(c, 28);
        int w = dp(c, 48);
        GradientDrawable on = new GradientDrawable();
        on.setShape(GradientDrawable.RECTANGLE);
        on.setSize(w, h);
        on.setCornerRadius(h / 2f);
        on.setColor(st.accent);

        GradientDrawable off = new GradientDrawable();
        off.setShape(GradientDrawable.RECTANGLE);
        off.setSize(w, h);
        off.setCornerRadius(h / 2f);
        off.setColor(st.dark ? 0x26FFFFFF : 0x240F172A);
        off.setStroke(dp(c, 1), hairline(c));

        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_checked}, on);
        sld.addState(new int[]{}, off);
        return sld;
    }

    private static Drawable buildSwitchThumb(Context c, Style st) {
        int d = dp(c, 22);
        GradientDrawable on = new GradientDrawable();
        on.setShape(GradientDrawable.OVAL);
        on.setSize(d, d);
        on.setColor(onAccent(c));

        GradientDrawable off = new GradientDrawable();
        off.setShape(GradientDrawable.OVAL);
        off.setSize(d, d);
        off.setColor(st.dark ? 0xFFDADEE6 : 0xFFFFFFFF);
        off.setStroke(dp(c, 1), st.dark ? 0x33000000 : 0x240F172A);

        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_checked}, on);
        sld.addState(new int[]{}, off);
        return sld;
    }

    /** 统一 CheckBox / RadioButton 着色与字阶。 */
    private static void styleCompound(CompoundButton cb, Style st) {
        Context c = cb.getContext();
        cb.setTextColor(text(c));
        MwDefaultFonts.apply(cb, 500, false);
        cb.setButtonTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{st.accent, text3(c)}));
        cb.setMinHeight(dp(cb, 44));
    }

    /** 统一 Spinner 下拉框为圆角磨砂胶囊 + 统一弹层背景。 */
    private static void styleSpinner(Spinner sp, Style st) {
        Context c = sp.getContext();
        sp.setBackground(glass(c, st, 12, surface(c), sp));
        sp.setPadding(dp(sp, 12), dp(sp, 8), dp(sp, 24), dp(sp, 8));
        GradientDrawable popup = new GradientDrawable();
        popup.setCornerRadius(dp(sp, 16));
        popup.setColor(st.dark ? 0xF5161922 : 0xFAFFFFFF);
        popup.setStroke(dp(sp, 1), hairline(c));
        sp.setPopupBackgroundDrawable(popup);
    }

    /** 统一 SeekBar 轨道与滑块。 */
    private static void styleSeekBar(SeekBar sb, Style st) {
        Context c = sb.getContext();
        sb.setProgressTintList(ColorStateList.valueOf(st.accent));
        sb.setThumbTintList(ColorStateList.valueOf(st.accent));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(hairline(c)));
    }

    /** 统一 ProgressBar（横条换圆角胶囊进度条，圆圈换中性强调色）。 */
    public static void styleProgressBar(ProgressBar pb, Style st) {
        Context c = pb.getContext();
        pb.setIndeterminateTintList(ColorStateList.valueOf(st.accent));
        pb.setProgressTintList(ColorStateList.valueOf(st.accent));
        pb.setProgressBackgroundTintList(ColorStateList.valueOf(st.dark ? 0x22FFFFFF : 0x1A0F172A));
        if (!pb.isIndeterminate() && pb.getProgressDrawable() != null) {
            Boolean taggedDark = pb.getTag(R.id.mw_overlay) instanceof Boolean
                    ? (Boolean) pb.getTag(R.id.mw_overlay) : null;
            if (taggedDark == null || taggedDark != st.dark) {
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(pb, 100));
                bg.setColor(st.dark ? 0x22FFFFFF : 0x1A0F172A);
                GradientDrawable fg = new GradientDrawable();
                fg.setCornerRadius(dp(pb, 100));
                fg.setColor(st.accent);
                ClipDrawable clip = new ClipDrawable(fg, Gravity.START, ClipDrawable.HORIZONTAL);
                LayerDrawable ld = new LayerDrawable(new Drawable[]{bg, clip});
                ld.setId(0, android.R.id.background);
                ld.setId(1, android.R.id.progress);
                pb.setProgressDrawable(ld);
                pb.setTag(R.id.mw_overlay, Boolean.valueOf(st.dark));
            }
        }
    }

    /** 统一自定义/系统 Dialog 的窗口背景、字体与深浅色按钮。 */
    public static void styleDialog(Dialog d) {
        if (d == null) {
            return;
        }
        try {
            Context c = d.getContext();
            // 主题包在 styles["dialog"] 声明 style="weui" 时，所有自绘 Dialog（登录子级弹窗等）
            // 统一按 WeUI 原生风格绘制：12dp 圆角纯色卡片、绿色主按钮、灰色正文、WeUI 输入框。
            boolean weui = false;
            try {
                weui = "weui".equalsIgnoreCase(
                        com.mineways.plugin.PluginUi.styleStr(c, "dialog", "style", ""));
            } catch (Throwable ignored) {
            }
            if (weui && (d instanceof android.app.AlertDialog || d instanceof androidx.appcompat.app.AlertDialog)) {
                styleWeuiAlertDialog(d, c);
                return;
            }
            if (weui) {
                styleWeuiDialog(d, c);
                return;
            }
            Style st = style(c);
            android.view.Window w = d.getWindow();
            if (w != null) {
                View decor = w.getDecorView();
                if (decor != null) {
                    MwDefaultFonts.applyTree(decor);
                    if (!st.dark && decor instanceof ViewGroup) {
                        adaptDialogTexts((ViewGroup) decor, c);
                    }
                }
            }
            if (d instanceof android.app.AlertDialog) {
                android.app.AlertDialog ad = (android.app.AlertDialog) d;
                styleDialogBtn(ad.getButton(android.app.AlertDialog.BUTTON_POSITIVE), st, true);
                styleDialogBtn(ad.getButton(android.app.AlertDialog.BUTTON_NEGATIVE), st, false);
                styleDialogBtn(ad.getButton(android.app.AlertDialog.BUTTON_NEUTRAL), st, false);
            } else if (d instanceof androidx.appcompat.app.AlertDialog) {
                androidx.appcompat.app.AlertDialog ad = (androidx.appcompat.app.AlertDialog) d;
                styleDialogBtn(ad.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE), st, true);
                styleDialogBtn(ad.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE), st, false);
                styleDialogBtn(ad.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEUTRAL), st, false);
            }
        } catch (Throwable ignored) {
        }
    }

    /** 读取 styles["dialog"] 令牌颜色，未声明时回退默认值（默认即 WeUI 原生色）。 */
    private static int dlgColor(Context c, String key, int fallback) {
        try {
            String s = com.mineways.plugin.PluginUi.styleStr(c, "dialog", key, "");
            if (s == null || s.length() == 0) return fallback;
            return Color.parseColor(s);
        } catch (Throwable t) {
            return fallback;
        }
    }

    /** 读取 styles["dialog"] 令牌尺寸（dp），未声明时回退默认值。 */
    private static int dlgDim(Context c, String key, int defDp) {
        try {
            String s = com.mineways.plugin.PluginUi.styleStr(c, "dialog", key, "");
            if (s == null || s.length() == 0) return dp(c, defDp);
            float f = Float.parseFloat(s.trim());
            return f > 0 ? dp(c, (int) Math.round(f)) : dp(c, defDp);
        } catch (Throwable t) {
            return dp(c, defDp);
        }
    }

    /** WeUI 原生自绘 Dialog：令牌圆角纯色卡片 + 宽度令牌 + 令牌语义色树改。 */
    private static void styleWeuiDialog(Dialog d, Context c) {
        try {
            boolean dark = isDark(c);
            android.view.Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
                android.util.DisplayMetrics dm = c.getResources().getDisplayMetrics();
                int width = Math.min((int) (dm.widthPixels * 0.86f), dlgDim(c, "width", 320));
                w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            View content = d.findViewById(android.R.id.content);
            View root = null;
            if (content instanceof ViewGroup && ((ViewGroup) content).getChildCount() > 0) {
                root = ((ViewGroup) content).getChildAt(0);
            }
            if (root == null && w != null) {
                root = w.getDecorView();
            }
            if (root instanceof ScrollView && ((ScrollView) root).getChildCount() > 0) {
                root = ((ScrollView) root).getChildAt(0);
            }
            if (root == null) {
                return;
            }
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(dlgColor(c, "bg", dark ? 0xFF191919 : 0xFFFFFFFF));
            bg.setCornerRadius(dlgDim(c, "radius", 12));
            root.setBackground(bg);
            root.setPadding(dp(c, 20), dp(c, 16), dp(c, 20), dp(c, 16));
            styleWeuiTree(root, dark, c);
        } catch (Throwable ignored) {
        }
    }

    /**
     * WeUI 原生 AlertDialog：不改动弹窗内容（全部参数项原样保留），只改容器背景、圆角、标题与按钮栏样式。
     * 适用于导出选项（更多配置）等参数弹窗。
     */
    private static void styleWeuiAlertDialog(Dialog d, Context c) {
        try {
            boolean dark = isDark(c);
            android.view.Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
                android.util.DisplayMetrics dm = c.getResources().getDisplayMetrics();
                int width = Math.min((int) (dm.widthPixels * 0.92f), dlgDim(c, "width", 320) + dp(c, 32));
                w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            int bg = dlgColor(c, "bg", dark ? 0xFF191919 : 0xFFFFFFFF);
            int fg = dlgColor(c, "fg", dark ? 0xCCFFFFFF : 0xFF191919);
            int accent = dlgColor(c, "accent", 0xFF07C160);
            int radius = dlgDim(c, "radius", 12);

            // 设置窗口整体圆角实底（decor 背景）
            if (w != null) {
                GradientDrawable decorBg = new GradientDrawable();
                decorBg.setColor(bg);
                decorBg.setCornerRadius(radius);
                w.getDecorView().setBackground(decorBg);
            }
            View content = d.findViewById(android.R.id.content);
            ViewGroup decor = w != null ? (ViewGroup) w.getDecorView() : null;
            // 美化内容树（标题 TextView 是 appcompat 的 alertTitle，不在 android.R.id.content 内，单独处理）
            if (decor != null) {
                styleWeuiDecorTitle(decor, c, fg);
            }
            if (content instanceof ViewGroup && ((ViewGroup) content).getChildCount() > 0) {
                View body = ((ViewGroup) content).getChildAt(0);
                if (body != null) {
                    body.setPadding(dp(c, 16), dp(c, 8), dp(c, 16), dp(c, 8));
                    styleWeuiTree(body, dark, c);
                }
            }
            // 按钮栏：正/中/负 三键按 WeUI 主色与中性色排列
            android.widget.Button pos = d instanceof androidx.appcompat.app.AlertDialog
                    ? ((androidx.appcompat.app.AlertDialog) d).getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
                    : ((android.app.AlertDialog) d).getButton(android.app.AlertDialog.BUTTON_POSITIVE);
            android.widget.Button neg = d instanceof androidx.appcompat.app.AlertDialog
                    ? ((androidx.appcompat.app.AlertDialog) d).getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE)
                    : ((android.app.AlertDialog) d).getButton(android.app.AlertDialog.BUTTON_NEGATIVE);
            android.widget.Button neu = d instanceof androidx.appcompat.app.AlertDialog
                    ? ((androidx.appcompat.app.AlertDialog) d).getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEUTRAL)
                    : ((android.app.AlertDialog) d).getButton(android.app.AlertDialog.BUTTON_NEUTRAL);
            android.widget.Button[] allBtns = {pos, neu, neg};
            for (int i = 0; i < allBtns.length; i++) {
                android.widget.Button b = allBtns[i];
                if (b == null) continue;
                b.setAllCaps(false);
                b.setBackgroundColor(Color.TRANSPARENT);
                b.setTextColor(i == 0 ? accent : (fg == 0 ? fg : Color.argb(178, Color.red(fg), Color.green(fg), Color.blue(fg))));
                b.setTextSize(16);
                b.setMinHeight(dp(c, 46));
                if (b.getParent() instanceof ViewGroup) {
                    ((ViewGroup) b.getParent()).setBackgroundColor(Color.TRANSPARENT);
                }
            }
            // 给按钮栏父容器画顶部发丝线（WeUI 分割样式）
            if (neg != null && neg.getParent() instanceof ViewGroup) {
                ViewGroup bar = (ViewGroup) neg.getParent();
                bar.setPadding(0, dp(c, 4), 0, dp(c, 8));
                for (int i = 0; i < bar.getChildCount(); i++) {
                    View b = bar.getChildAt(i);
                    if (b instanceof android.widget.Button) {
                        ((android.widget.Button) b).setTextColor(i == bar.indexOfChild(pos) ? accent
                                : Color.argb(178, Color.red(fg), Color.green(fg), Color.blue(fg)));
                    }
                }
            }
            MwDefaultFonts.applyTree(content != null ? content : d.getWindow().getDecorView());
        } catch (Throwable ignored) {
        }
    }

    private static void styleWeuiDecorTitle(ViewGroup v, Context c, int fg) {
        for (int i = 0; i < v.getChildCount(); i++) {
            View ch = v.getChildAt(i);
            if (ch instanceof TextView && !(ch instanceof android.widget.Button)) {
                String id = "";
                try { id = ch.getResources().getResourceEntryName(ch.getId()); } catch (Throwable ignored) {}
                if ("alertTitle".equals(id)) {
                    TextView t = (TextView) ch;
                    t.setGravity(Gravity.CENTER);
                    t.setTextColor(fg);
                    t.setTextSize(17);
                    t.setTypeface(Typeface.DEFAULT_BOLD);
                    t.setPadding(dp(c, 20), dp(c, 20), dp(c, 20), dp(c, 6));
                }
            }
            if (ch instanceof ViewGroup) styleWeuiDecorTitle((ViewGroup) ch, c, fg);
        }
    }

    private static void styleWeuiTree(View v, boolean dark, Context c) {
        if (v == null) {
            return;
        }
        int tokenAccent = dlgColor(c, "accent", 0xFF07C160);
        int tokenFg = dlgColor(c, "fg", dark ? 0xFFE5E5E5 : 0xFF191919);
        if (v instanceof EditText) {
            EditText et = (EditText) v;
            GradientDrawable g = new GradientDrawable();
            g.setColor(dlgColor(c, "fieldBg", dark ? 0xFF2C2C2C : 0xFFF7F7F7));
            g.setCornerRadius(dp(c, 4));
            et.setBackground(g);
            et.setTextColor(tokenFg);
            et.setHintTextColor(dark ? 0xFF6B6B6B : 0xFFB2B2B2);
            et.setPadding(dp(c, 10), dp(c, 10), dp(c, 10), dp(c, 10));
        } else if (v instanceof TextView && !(v instanceof Button)) {
            TextView tv = (TextView) v;
            int solid = solidFill(tv);
            if (tv.isClickable() && solid != 0) {
                // 实心按钮（如「验证码登录」）：WeUI 主按钮 = 绿底 8dp 圆角白字加粗
                float[] bh = new float[3];
                Color.colorToHSV(solid, bh);
                boolean accentFill = bh[1] > 0.30f && bh[2] > 0.25f;
                GradientDrawable bg = new GradientDrawable();
                if (accentFill) {
                    bg.setColor(tokenAccent);
                    tv.setTextColor(dlgColor(c, "onAccent", 0xFFFFFFFF));
                    tv.setTypeface(Typeface.DEFAULT_BOLD);
                } else {
                    bg.setColor(dark ? 0xFF2C2C2C : 0xFFFFFFFF);
                    tv.setTextColor(dark ? 0xFFE5E5E5 : 0xFF191919);
                }
                bg.setCornerRadius(dp(c, 8));
                tv.setBackground(bg);
                return;
            }
            int col = tv.getCurrentTextColor();
            if (Color.alpha(col) > 0) {
                float[] hsv = new float[3];
                Color.colorToHSV(col, hsv);
                boolean colored = hsv[1] > 0.30f && hsv[2] > 0.20f;
                if (colored) {
                    float h = hsv[0];
                    if (h >= 340f || h < 20f) {
                        tv.setTextColor(0xFFFA5151);
                    } else if (h >= 90f && h < 170f) {
                        tv.setTextColor(0xFF07C160);
                    } else if (h >= 190f && h < 270f) {
                        tv.setTextColor(dark ? 0xFF7D90B5 : 0xFF576B95);
                    } else {
                        tv.setTextColor(0xFFFA9D3B);
                    }
                } else if ((tv.getPaintFlags() & android.graphics.Paint.UNDERLINE_TEXT_FLAG) != 0) {
                    tv.setTextColor(dark ? 0xFF7D90B5 : 0xFF576B95);
                } else {
                    Typeface tf = tv.getTypeface();
                    boolean strong = (tf != null && tf.isBold())
                            || tv.getTextSize() / c.getResources().getDisplayMetrics().scaledDensity >= 15.5f;
                    if (strong) {
                        tv.setTextColor(dark ? 0xFFE5E5E5 : 0xFF191919);
                    } else {
                        tv.setTextColor(dark ? 0xFFA0A0A0 : 0xFF808080);
                    }
                }
            }
        } else if (v instanceof Button) {
            Button b = (Button) v;
            b.setAllCaps(false);
            b.setTextColor(dark ? 0xFFE5E5E5 : 0xFF191919);
        }
        if (v instanceof ViewGroup && !(v instanceof CompoundButton)) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                styleWeuiTree(g.getChildAt(i), dark, c);
            }
        }
    }

    private static void adaptDialogTexts(ViewGroup group, Context c) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View v = group.getChildAt(i);
            if (v instanceof Button) {
                continue;
            }
            if (v instanceof TextView) {
                TextView tv = (TextView) v;
                if (solidFill(tv) == 0) {
                    int cur = tv.getCurrentTextColor();
                    int mapped = resolveTextColor(c, cur);
                    if (mapped != cur) {
                        tv.setTextColor(mapped);
                    }
                }
            }
            if (v instanceof ViewGroup) {
                adaptDialogTexts((ViewGroup) v, c);
            }
        }
    }

    private static void styleDialogBtn(Button b, Style st, boolean primary) {
        if (b == null) {
            return;
        }
        Context c = b.getContext();
        b.setAllCaps(false);
        b.setTextColor(primary ? st.accent : text2(c));
        MwDefaultFonts.apply(b, primary ? 700 : 600, false);
    }

    // ── 小工具 ────────────────────────────────────────────────────────────

    public static int dp(View v, int dps) {
        return dp(v.getContext(), dps);
    }

    public static int dp(Context c, int dps) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dps,
                c.getResources().getDisplayMetrics()));
    }

    /** 把不透明色改写成指定 alpha 的底（chip 那种「同色淡底 + 同色描边」）。 */
    public static int alpha(int color, int a) {
        return (a << 24) | (color & 0x00FFFFFF);
    }

    public static int blend(int from, int to, float t) {
        int r = (int) (Color.red(from) + (Color.red(to) - Color.red(from)) * t);
        int g = (int) (Color.green(from) + (Color.green(to) - Color.green(from)) * t);
        int b = (int) (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t);
        return Color.argb(Math.round(Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * t),
                r, g, b);
    }

    private static int clampInt(String raw, int def, int lo, int hi) {
        try {
            int n = Integer.parseInt(raw.trim());
            return n < lo || n > hi ? def : n;
        } catch (Throwable e) {
            return def;
        }
    }

    private static int parseColor(String raw, int def) {
        String s = raw == null ? "" : raw.trim();
        if (s.startsWith("#")) {
            s = s.substring(1);
        }
        try {
            if (s.length() == 6) {
                return (int) (0xFF000000L | Long.parseLong(s, 16));
            }
            if (s.length() == 8) {
                return (int) Long.parseLong(s, 16);
            }
        } catch (Throwable ignored) {
        }
        return def;
    }

    /**
     * 玻璃面板背景：全透明（透出黑底与流光）+ 顶缘高光 + 一条 1px 渐变描边。
     *
     * <p>不用 Material 的 {@code CardView} 是因为它自带投影与实心底，一眼就是安卓；
     * 这里的玻璃是「身后那道光能透过来、边缘亮一道」，白纱只有 4~7%。
     */
    public static final class MwSurfaceDrawable extends Drawable {
        private final float radius;
        private final boolean glass;
        private final int tint;
        private final boolean dark;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint band = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private float density = 3f;
        private java.lang.ref.WeakReference<View> host;
        private boolean refract;
        private boolean flow = true;
        private boolean pressed;
        private final int[] loc = new int[2];
        private final int[] rootLoc = new int[2];
        private final float[] pts = new float[4];

        MwSurfaceDrawable(float radiusPx, boolean glass, int tint, boolean dark) {
            this.radius = radiusPx;
            this.glass = glass;
            this.tint = tint;
            this.dark = dark;
        }

        void setDensity(float d) {
            this.density = d;
        }

        void setFlow(boolean f) {
            this.flow = f;
        }

        /**
         * 绑定宿主 View：折射要知道「这块玻璃在整页的哪个位置」，才能把页底那道光
         * 按同一函数取样、再偏移一点画进来 —— 这就是原生 View 页的"真玻璃"。
         * 拿不到宿主（代码里 new 出来还没挂上去）时退化成原来的平面玻璃。
         */
        void setHost(View v) {
            if (v == null) {
                host = null;
                refract = false;
                return;
            }
            host = new java.lang.ref.WeakReference<>(v);
            try {
                refract = MwDevice.tierWithCloud(v.getContext()) != MwTier.FLAT;
            } catch (Throwable t) {
                refract = true;
            }
        }

        @Override
        public void draw(Canvas canvas) {
            RectF r = new RectF(getBounds());
            float stroke = Math.max(1f, density * 0.7f);
            r.inset(stroke / 2f, stroke / 2f);
            path.reset();
            path.addRoundRect(r, radius, radius, Path.Direction.CW);
            if (glass) {
                if (dark) {
                    fill.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                            new int[]{0x590A0C12, 0x330A0C12}, null, Shader.TileMode.CLAMP));
                    canvas.drawPath(path, fill);
                    if (pressed) {
                        fill.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                                new int[]{0x14FFFFFF, 0x04FFFFFF}, null, Shader.TileMode.CLAMP));
                        canvas.drawPath(path, fill);
                    }
                    if (refract && flow) {
                        drawRefraction(canvas);
                    }
                    fill.setShader(new LinearGradient(r.left, r.top,
                            r.left + r.width() * 0.62f, r.top + r.height() * 0.95f,
                            new int[]{0x18FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
                } else {
                    fill.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                            new int[]{0xE3FFFFFF, 0xC4FFFFFF}, null, Shader.TileMode.CLAMP));
                    canvas.drawPath(path, fill);
                    if (pressed) {
                        fill.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                                new int[]{0x120F172A, 0x080F172A}, null, Shader.TileMode.CLAMP));
                        canvas.drawPath(path, fill);
                    }
                    fill.setShader(new LinearGradient(r.left, r.top,
                            r.left + r.width() * 0.62f, r.top + r.height() * 0.95f,
                            new int[]{0x70FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
                }
            } else {
                int baseTint = dark ? tint : (isOldNeutral(tint) ? SURFACE_HIGH_LIGHT : tint);
                fill.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                        new int[]{baseTint, darken(baseTint)}, null, Shader.TileMode.CLAMP));
            }
            canvas.drawPath(path, fill);
            edge.setStyle(Paint.Style.STROKE);
            edge.setStrokeWidth(stroke);
            if (dark) {
                edge.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                        new int[]{glass ? (pressed ? 0x70FFFFFF : 0x40FFFFFF) : HAIRLINE,
                                glass ? 0x0AFFFFFF : 0x00000000},
                        null, Shader.TileMode.CLAMP));
            } else {
                edge.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                        new int[]{pressed ? 0x330F172A : 0xFFFFFFFF,
                                glass ? 0x1A0F172A : HAIRLINE_LIGHT},
                        null, Shader.TileMode.CLAMP));
            }
            canvas.drawPath(path, edge);
        }

        private void drawRefraction(Canvas canvas) {
            View v = host == null ? null : host.get();
            if (v == null) {
                return;
            }
            View root = v.getRootView();
            if (root == null) {
                return;
            }
            int rw = root.getWidth();
            int rh = root.getHeight();
            if (rw <= 0 || rh <= 0) {
                return;
            }
            // 整页容器（ScrollView / 铺满的根布局）不做折射：它一折射就等于把光带在
            // 整屏上又画了一遍，会变成重影。只给真正"浮在内容上"的面板做。
            if (v instanceof ScrollView) {
                return;
            }
            Rect own = getBounds();
            if (own.width() >= rw * 0.90f && own.height() >= rh * 0.50f) {
                return;
            }
            try {
                v.getLocationInWindow(loc);
                root.getLocationInWindow(rootLoc);
            } catch (Throwable t) {
                return;
            }
            float dx = rootLoc[0] - loc[0];
            float dy = rootLoc[1] - loc[1];
            float shift = density * 10f;
            float ox = (float) Math.cos(MwFlow.BASE_ANGLE) * shift;
            float oy = (float) Math.sin(MwFlow.BASE_ANGLE) * shift;
            MwFlow.band(rw, rh, 24_000L, MwFlow.PERIOD_MAIN, 0f, MwFlow.BASE_ANGLE, pts);
            band.setShader(new LinearGradient(pts[0] + dx + ox, pts[1] + dy + oy,
                    pts[2] + dx + ox, pts[3] + dy + oy,
                    MwFlow.colors(0.12f), MwFlow.STOPS, Shader.TileMode.CLAMP));
            canvas.drawPath(path, band);
            MwFlow.band(rw, rh, 24_000L, MwFlow.PERIOD_SECOND, 0.5f, MwFlow.BASE_ANGLE, pts);
            band.setShader(new LinearGradient(pts[0] + dx + ox, pts[1] + dy + oy,
                    pts[2] + dx + ox, pts[3] + dy + oy,
                    MwFlow.colors(0.06f), MwFlow.STOPS, Shader.TileMode.CLAMP));
            canvas.drawPath(path, band);

            // 两条细光丝也一起错位：它们的高频边缘比光带更能显出"玻璃有厚度"。
            int save = canvas.save();
            canvas.clipPath(path);
            band.setShader(null);
            band.setStyle(Paint.Style.STROKE);
            band.setStrokeWidth(Math.max(1f, density * 1.2f));
            band.setColor(0x1CFFFFFF);
            canvas.drawLine(-rw * 0.1f + dx + ox, rh * 0.30f + dy + oy,
                    rw * 1.1f + dx + ox, rh * 0.15f + dy + oy, band);
            band.setStrokeWidth(Math.max(1f, density));
            band.setColor(0x12FFFFFF);
            canvas.drawLine(-rw * 0.1f + dx + ox, rh * 0.66f + dy + oy,
                    rw * 1.1f + dx + ox, rh * 0.51f + dy + oy, band);
            band.setStyle(Paint.Style.FILL);
            canvas.restoreToCount(save);
        }

        private static int darken(int color) {
            return Color.argb(Color.alpha(color),
                    Math.max(0, Color.red(color) - 8),
                    Math.max(0, Color.green(color) - 8),
                    Math.max(0, Color.blue(color) - 8));
        }

        /** 按压态：可点控件按下时提亮一层、边缘更亮 —— 原生按钮的"液态反馈"。 */
        @Override
        protected boolean onStateChange(int[] state) {
            boolean p = false;
            for (int s2 : state) {
                if (s2 == android.R.attr.state_pressed) {
                    p = true;
                    break;
                }
            }
            if (p != pressed) {
                pressed = p;
                invalidateSelf();
                return true;
            }
            return false;
        }

        @Override
        public boolean isStateful() {
            return true;
        }

        @Override
        public void setAlpha(int alpha) {
            fill.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter cf) {
            fill.setColorFilter(cf);
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    /**
     * 页面底：深冷灰蓝渐变 + 四团低饱和色雾 + 两道白色光带 + 点阵细节。
     *
     * <p>与 Compose 侧 {@code MwHome.drawMwScene()} 是同一套场景，所以首页与工具页同色温。
     * 为什么是静态：逐帧 invalidate 会让整棵视图树（连同每块玻璃）每帧重画，是上一版
     * 「骁龙 8 至尊版都卡」的根因之一。静态场景只画一次，玻璃照样有光可折。
     * {@code ui_flow=0} 仍然只留底色，不画光带与点阵。
     */
    public static final class FlowLightDrawable extends Drawable {

        private static Bitmap sPhoto;
        private static long sPhotoVer = -1;
        private static boolean sPhotoIsCloud;

        private final boolean flow;
        private final boolean dark;
        private final float density;
        private final Context context;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint photoPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[] pts = new float[4];
        private Shader photo;
        private Shader scrim;
        private Shader base;
        private int builtW;
        private int builtH;

        FlowLightDrawable(Context c, Style st) {
            flow = st != null && st.flow;
            dark = st != null ? st.dark : isDark(c);
            density = c.getResources().getDisplayMetrics().density;
            context = c.getApplicationContext();
            if (dark) {
                ColorMatrix cm = new ColorMatrix();
                cm.setScale(0.45f, 0.45f, 0.45f, 1f);
                photoPaint.setColorFilter(new ColorMatrixColorFilter(cm));
            } else {
                photoPaint.setAlpha(72);
            }
        }

        /**
         * 背景照片只解码一次（多页共用同一张 Bitmap）。
         * 云端下发的背景（BG set，sha256 校验过的那张）优先，包内星空兜底；
         * 版本号变了（新图落地 / BG reset）才重新解码。
         */
        private static Bitmap photo(Context c) {
            long ver = com.mineways.cloud.CloudAssets.backgroundVersion();
            if (sPhoto == null || sPhoto.isRecycled() || sPhotoVer != ver) {
                sPhoto = null;
                try {
                    java.io.File f = com.mineways.cloud.CloudAssets.backgroundFile(c);
                    if (f != null) {
                        sPhoto = BitmapFactory.decodeFile(f.getPath());
                        sPhotoIsCloud = true;
                    }
                } catch (Throwable t) {
                    sPhoto = null;
                }
                if (sPhoto == null) {
                    try {
                        sPhoto = BitmapFactory.decodeResource(c.getResources(), R.drawable.mw_bg);
                    } catch (Throwable t) {
                        sPhoto = null;
                    }
                    sPhotoIsCloud = false;
                }
                sPhotoVer = ver;
            }
            return sPhoto;
        }

        private void build(int w, int h) {
            builtW = w;
            builtH = h;
            Bitmap bmp = photo(context);
            if (bmp != null) {
                // 居中裁切铺满（与 Compose 侧 ContentScale.Crop 一致）
                float s = Math.max((float) w / bmp.getWidth(), (float) h / bmp.getHeight());
                Matrix m = new Matrix();
                m.setScale(s, s);
                m.postTranslate((w - bmp.getWidth() * s) * 0.5f,
                        (h - bmp.getHeight() * s) * 0.5f);
                BitmapShader bs = new BitmapShader(bmp,
                        Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                bs.setLocalMatrix(m);
                photo = bs;
            } else {
                photo = new LinearGradient(0, 0, 0, h,
                        new int[]{0xFF07080D, 0xFF0C0E16}, null, Shader.TileMode.CLAMP);
            }
            if (dark) {
                scrim = new LinearGradient(0, 0, 0, h,
                        new int[]{0x59000000, 0x1A000000, 0x73000000},
                        new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
                base = new LinearGradient(0, 0, 0, h,
                        new int[]{0xFF07080D, 0xFF0C0E16, 0xFF05060A},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            } else {
                scrim = new LinearGradient(0, 0, 0, h,
                        new int[]{0x70EEF4FC, 0x52F6F9FE, 0x78E7EEF9},
                        new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
                base = new LinearGradient(0, 0, 0, h,
                        new int[]{0xFFDDE9FA, 0xFFEEF3FC, 0xFFE2EBFA},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            }
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            int w = b.width();
            int h = b.height();
            if (w <= 0 || h <= 0) {
                return;
            }
            if (photo == null || builtW != w || builtH != h) {
                build(w, h);
            }
            int save = canvas.save();
            canvas.translate(b.left, b.top);
            paint.setStyle(Paint.Style.FILL);
            if (!dark) {
                paint.setShader(base);
                canvas.drawRect(0, 0, w, h, paint);
                if (flow) {
                    photoPaint.setShader(photo);
                    canvas.drawRect(0, 0, w, h, photoPaint);
                    paint.setShader(scrim);
                    canvas.drawRect(0, 0, w, h, paint);
                }
            } else if (flow) {
                photoPaint.setShader(photo);
                canvas.drawRect(0, 0, w, h, photoPaint);
                paint.setShader(scrim);
                canvas.drawRect(0, 0, w, h, paint);
                // 两道很淡的白光带：原生面板的"折射"靠它们错位显形，峰值接主题 flow_peak。
                float flowK = Math.max(0f, Math.min(1.5f,
                        com.mineways.ui.MwTokens.INSTANCE.getFlowPeak() / 0.13f));
                MwFlow.band(w, h, 24_000L, MwFlow.PERIOD_MAIN, 0f, MwFlow.BASE_ANGLE, pts);
                drawBand(canvas, w, h, pts, 0.10f * flowK);
                MwFlow.band(w, h, 24_000L, MwFlow.PERIOD_SECOND, 0.5f,
                        MwFlow.BASE_ANGLE, pts);
                drawBand(canvas, w, h, pts, 0.05f * flowK);
            } else {
                paint.setShader(base);
                canvas.drawRect(0, 0, w, h, paint);
            }
            canvas.restoreToCount(save);
        }

        private void drawBand(Canvas canvas, float w, float h, float[] p, float peak) {
            paint.setShader(new LinearGradient(p[0], p[1], p[2], p[3],
                    MwFlow.colors(peak), MwFlow.STOPS, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, paint);
        }

        @Override
        protected boolean onStateChange(int[] state) {
            return false;
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter cf) {
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }

        @Override
        protected void onBoundsChange(Rect bounds) {
            super.onBoundsChange(bounds);
            photo = null;
            invalidateSelf();
        }
    }
}
