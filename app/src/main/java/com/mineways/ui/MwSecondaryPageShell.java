package com.mineways.ui;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.webkit.WebView;

import com.mineways.R;

/**
 * 二级功能页的共同布局骨架。
 *
 * <p>页面原有的业务 View 保留为内容层，外面只增加一层统一容器。列表、表单、工具和详情
 * 页面由同一套主题令牌、底部安全间距、入场动效、按压反馈和状态卡承载，页面内部仍然
 * 可以使用自己的控件与数据流程。</p>
 */
public final class MwSecondaryPageShell {
    public enum Kind { LIST, FORM, TOOL, DETAIL }

    public enum State { IDLE, LOADING, READY, EMPTY, FAILED }

    private MwSecondaryPageShell() {
    }

    /** 生命周期统一入口使用的安全名单：插件宿主、WebView 和自绘页保持原有根布局。 */
    public static boolean allowed(Activity activity) {
        if (activity == null) return false;
        String name = activity.getClass().getSimpleName();
        if ("MainActivity".equals(name)
                || "UpdateGateActivity".equals(name)
                || "CloudGateActivity".equals(name)
                || "AstrBotActivity".equals(name)
                || "LogAnalyzerActivity".equals(name)
                || "GuardLinkActivity".equals(name)
                || "GuardConfirmActivity".equals(name)
                || "OpenCutActivity".equals(name)
                || "BlockbenchActivity".equals(name)
                || "AiAnimActivity".equals(name)
                || "MiniGameActivity".equals(name)
                || "SnowstormActivity".equals(name)
                || "RhineLabActivity".equals(name)
                || "ObjPreviewActivity".equals(name)
                || "PanoActivity".equals(name)
                || "PrismScreenTestActivity".equals(name)
                || "PhotoCraftGameActivity".equals(name)
                || "GameBootActivity".equals(name)
                || "MineImatorWorksActivity".equals(name)
                || "WebToolActivity".equals(name)
                || "SocialWebActivity".equals(name)
                || "SocialRedirectActivity".equals(name)
                || "OAuthWebActivity".equals(name)
                || "OpenWithActivity".equals(name)
                || "PluginCenterActivity".equals(name)
                || "PluginHostActivity".equals(name)
                || "PluginLinkActivity".equals(name)
                || "PluginProbeActivity".equals(name)
                || "PluginSettingsActivity".equals(name)
                || "PlazaActivity".equals(name)
                || "PlazaLegacyActivity".equals(name)) {
            return false;
        }
        View root = activity.findViewById(android.R.id.content);
        return root != null && !containsWebView(root) && !containsSurfaceView(root);
    }

    /** 按页面职责选骨架类型；类型主要影响统一页头的分类小字。 */
    public static Kind kindFor(Activity activity) {
        String name = activity == null ? "" : activity.getClass().getSimpleName();
        if (name.contains("Center") || name.contains("Store") || name.contains("Inbox")
                || name.contains("Music") || name.contains("Player")) {
            return Kind.LIST;
        }
        if (name.contains("Detail") || name.contains("Report") || name.contains("Vault")) {
            return Kind.DETAIL;
        }
        if (name.contains("Export") || name.contains("Convert") || name.contains("SeedMap")
                || name.contains("Skin") || name.contains("Settings")) {
            return Kind.FORM;
        }
        return Kind.TOOL;
    }

    public static Controller install(Activity activity) {
        if (activity == null || !allowed(activity)) return null;
        return install(activity, kindFor(activity), MwPageGlass.pageTitle(activity), "");
    }

    /** 把当前 Activity 根布局包进骨架；重复调用安全。 */
    public static Controller install(Activity activity, Kind kind, String title, String subtitle) {
        if (activity == null) {
            return null;
        }
        ViewGroup content = activity.findViewById(android.R.id.content);
        if (!(content instanceof FrameLayout) || content.getChildCount() == 0) {
            return null;
        }
        Object contentTag = content.getTag(R.id.mw_shell);
        if (contentTag instanceof Controller) {
            Controller existing = (Controller) contentTag;
            if (existing.isAttachedTo(content)) {
                return existing;
            }
            content.setTag(R.id.mw_shell, null);
        }
        View current = content.getChildAt(0);
        if (current instanceof MwSecondaryPageRoot) {
            Object tag = current.getTag(R.id.mw_shell);
            return tag instanceof Controller ? (Controller) tag : null;
        }

        MwSecondaryPageRoot shell = new MwSecondaryPageRoot(activity);
        shell.setBackground(MwViews.pageBackground(activity));
        content.removeView(current);
        shell.bindContent(current);
        Controller controller = new Controller(shell, kind, title, subtitle);
        shell.setTag(R.id.mw_shell, controller);
        content.setTag(R.id.mw_shell, controller);
        content.addView(shell, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return controller;
    }

    /** 原生页面的统一页头；分类小字按四种骨架自动选择。 */
    public static View header(Context context, Kind kind, String title, String subtitle) {
        return MwViews.header(context, eyebrow(kind), title, subtitle);
    }

    public static TextView section(Context context, String title) {
        return MwViews.section(context, title);
    }

    public static LinearLayout card(Context context, int topMarginDp) {
        return MwViews.card(context, topMarginDp);
    }

    public static TextView primary(Context context, String label, View.OnClickListener listener) {
        return MwViews.pillButton(context, label, true, listener);
    }

    public static TextView secondary(Context context, String label, View.OnClickListener listener) {
        return MwViews.pillButton(context, label, false, listener);
    }

    /** 状态卡构造器：页面可把已有的异步状态接入统一视觉。 */
    public static View stateCard(Context context, State state, String message) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        int pad = MwViews.dp(context, 14);
        card.setPadding(pad, pad, pad, pad);
        card.setBackground(MwViews.glass(context, MwViews.style(context), 16,
                MwViews.surface(context), card));

        TextView mark = new TextView(context);
        mark.setText(stateMark(state));
        mark.setTextSize(16f);
        mark.setGravity(Gravity.CENTER);
        mark.setTypeface(Typeface.DEFAULT_BOLD);
        mark.setTextColor(stateColor(context, state));
        card.addView(mark, new LinearLayout.LayoutParams(
                MwViews.dp(context, 32), MwViews.dp(context, 32)));

        TextView copy = MwViews.body(context, message == null ? "" : message,
                MwViews.text(context), 13f);
        LinearLayout.LayoutParams copyLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        copyLp.leftMargin = MwViews.dp(context, 10);
        card.addView(copy, copyLp);

        if (state == State.LOADING) {
            ProgressBar progress = new ProgressBar(context);
            progress.setIndeterminate(true);
            MwViews.styleProgressBar(progress, MwViews.style(context));
            card.addView(progress, new LinearLayout.LayoutParams(
                    MwViews.dp(context, 22), MwViews.dp(context, 22)));
        }
        return card;
    }

    private static String eyebrow(Kind kind) {
        if (kind == Kind.LIST) return "列表工具";
        if (kind == Kind.FORM) return "配置工具";
        if (kind == Kind.DETAIL) return "详情工具";
        return "本机工具";
    }

    private static String stateMark(State state) {
        if (state == State.LOADING) return "…";
        if (state == State.READY) return "✓";
        if (state == State.EMPTY) return "—";
        if (state == State.FAILED) return "!";
        return "·";
    }

    private static int stateColor(Context context, State state) {
        if (state == State.READY) return MwViews.ok(context);
        if (state == State.FAILED) return MwViews.danger(context);
        if (state == State.EMPTY) return MwViews.warn(context);
        if (state == State.LOADING) return MwViews.info(context);
        return MwViews.text2(context);
    }

    private static boolean containsWebView(View view) {
        if (view instanceof WebView) return true;
        if (!(view instanceof ViewGroup)) return false;
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            if (containsWebView(group.getChildAt(i))) return true;
        }
        return false;
    }

    private static boolean containsSurfaceView(View view) {
        if (view instanceof SurfaceView) return true;
        if (!(view instanceof ViewGroup)) return false;
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            if (containsSurfaceView(group.getChildAt(i))) return true;
        }
        return false;
    }

    /** 状态卡默认隐藏，页面需要时再显示，避免覆盖业务内容。 */
    public static final class Controller {
        private final MwSecondaryPageRoot root;
        private final Kind kind;
        private final String title;
        private final String subtitle;
        private final FrameLayout stateLayer;

        private Controller(MwSecondaryPageRoot root, Kind kind, String title, String subtitle) {
            this.root = root;
            this.kind = kind == null ? Kind.TOOL : kind;
            this.title = title == null ? "" : title;
            this.subtitle = subtitle == null ? "" : subtitle;
            stateLayer = new FrameLayout(root.getContext());
            stateLayer.setVisibility(View.GONE);
            stateLayer.setPadding(MwViews.dp(root.getContext(), 16), 0,
                    MwViews.dp(root.getContext(), 16), MwViews.dp(root.getContext(), 16));
            root.addView(stateLayer, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM));
        }

        public Kind kind() {
            return kind;
        }

        public String title() {
            return title;
        }

        public String subtitle() {
            return subtitle;
        }

        private boolean isAttachedTo(ViewGroup content) {
            View current = root;
            while (current != null) {
                if (current == content) return true;
                if (!(current.getParent() instanceof View)) return false;
                current = (View) current.getParent();
            }
            return false;
        }

        public void setState(State state, String message) {
            if (state == null || state == State.IDLE) {
                stateLayer.removeAllViews();
                stateLayer.setVisibility(View.GONE);
                return;
            }
            View next = stateCard(root.getContext(), state, message);
            stateLayer.removeAllViews();
            stateLayer.addView(next, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            stateLayer.setVisibility(View.VISIBLE);
            if (MwViews.style(root.getContext()).motion) {
                next.setAlpha(0f);
                next.setTranslationY(MwViews.dp(root.getContext(), 12));
                next.animate().alpha(1f).translationY(0f).setDuration(220L).start();
            }
        }

        public void clearState() {
            setState(State.IDLE, null);
        }
    }

    /** 只承载内容与状态层，不改变业务 View 的 ID。 */
    private static final class MwSecondaryPageRoot extends FrameLayout {
        MwSecondaryPageRoot(Context context) {
            super(context);
            setClipToPadding(false);
            setClipChildren(false);
        }

        void bindContent(View view) {
            view.setLayoutParams(new FrameLayout.LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
            // 旧页面各自铺的纯黑/深灰根底会遮住骨架的流光背景；内容根沿用同一套主题底，
            // 内部的图片、语义色和卡片仍由页面自己保留。
            view.setBackground(MwViews.pageBackground(getContext()));
            addView(view, 0);
            if (view instanceof ViewGroup) {
                ((ViewGroup) view).setClipToPadding(false);
            }
            View scroll = findScroll(view);
            if (scroll instanceof ScrollView) {
                ScrollView sv = (ScrollView) scroll;
                sv.setClipToPadding(false);
                sv.setVerticalScrollBarEnabled(false);
                sv.setPadding(sv.getPaddingLeft(), sv.getPaddingTop(), sv.getPaddingRight(),
                        Math.max(sv.getPaddingBottom(), MwViews.dp(getContext(), 32)));
            }
        }

        private View findScroll(View view) {
            if (view instanceof ScrollView) return view;
            if (!(view instanceof ViewGroup)) return null;
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findScroll(group.getChildAt(i));
                if (found != null) return found;
            }
            return null;
        }
    }
}
