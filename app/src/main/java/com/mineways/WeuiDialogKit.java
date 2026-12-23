package com.mineways;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * WeUI 原生弹窗风格工具（微信主题 styles["dialog"].style="weui" 时启用）。
 *
 * <p>与公告弹窗、登录主弹窗保持同一套 WeUI 2.6 视觉：12dp 圆角实底卡片、微信绿 #07C160、
 * 发丝线、居中 17sp 粗体标题、固定深浅文字色（不走 MwViews.styleDialog 的浅色文字适配）。
 * 供登录流程里的二级弹窗（OAuth / 手机号 / 邮箱验证码）复用，停用微信主题即回落原生风格。</p>
 */
public final class WeuiDialogKit {

    public static final int BRAND = 0xFF07C160;
    public static final int ON_BRAND = 0xFFFFFFFF;

    private WeuiDialogKit() {
    }

    public static boolean isWeui(Context c) {
        try {
            return "weui".equalsIgnoreCase(
                    com.mineways.plugin.PluginUi.styleStr(c, "dialog", "style", ""));
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean dark(Context c) {
        return com.mineways.ui.MwViews.isDark(c);
    }

    public static int cardBg(Context c) {
        return dark(c) ? 0xFF191919 : 0xFFFFFFFF;
    }

    public static int text(Context c) {
        return dark(c) ? 0xFFD1D1D1 : 0xFF191919;
    }

    public static int dim(Context c) {
        return dark(c) ? 0xFFA0A0A0 : 0xFF808080;
    }

    public static int line(Context c) {
        return dark(c) ? 0x1FFFFFFF : 0x1A000000;
    }

    public static int fieldBg(Context c) {
        return dark(c) ? 0xFF2C2C2C : 0xFFF7F7F7;
    }

    public static int danger(Context c) {
        return dark(c) ? 0xFFFF8A80 : 0xFFE64340;
    }

    public static int ok(Context c) {
        return dark(c) ? 0xFF7DE08A : 0xFF07C160;
    }

    public static int warn(Context c) {
        return dark(c) ? 0xFFFFC46B : 0xFFC26A18;
    }

    /** 12dp 圆角实底卡片背景。 */
    public static GradientDrawable card(Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(cardBg(c));
        d.setCornerRadius(dp(c, 12));
        return d;
    }

    /** 圆角裁切（让卡片背景的圆角真正生效）。 */
    public static void clipCard(View root) {
        try {
            root.setClipToOutline(true);
            root.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
        } catch (Throwable ignored) {
        }
    }

    /** WeUI 输入框底：8dp 圆角、浅灰实底、无描边。 */
    public static GradientDrawable field(Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fieldBg(c));
        d.setCornerRadius(dp(c, 8));
        return d;
    }

    /** WeUI 主按钮：微信绿实底 + 白字，8dp 圆角。 */
    public static GradientDrawable primaryButton(Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(BRAND);
        d.setCornerRadius(dp(c, 8));
        return d;
    }

    /** WeUI 发丝线：横向 1px 或纵向 1px。 */
    public static View lineView(Context c, boolean vertical) {
        View v = new View(c);
        v.setBackgroundColor(line(c));
        if (vertical) {
            v.setLayoutParams(new LinearLayout.LayoutParams(1, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
        }
        return v;
    }

    /** 弹窗窗口：透明背景、宽度 min(屏宽×0.8, 320dp)、高度自适应。 */
    public static void configureWindow(Activity a, Dialog d) {
        Window w = d.getWindow();
        if (w == null) return;
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        w.setGravity(Gravity.CENTER);
        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        int width = Math.min((int) (dm.widthPixels * 0.8f),
                (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 320, dm));
        w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    /** WeUI 弹窗文字固定色，不走 styleDialog 的浅色文字适配。 */
    public static void show(Dialog d, View root) {
        try {
            d.show();
            com.mineways.ui.MwDefaultFonts.applyTree(root);
        } catch (Throwable ignored) {
        }
    }

    /** 居中标题（17sp 粗体）。 */
    public static TextView title(Context c, String label) {
        TextView t = new TextView(c);
        t.setText(label);
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(text(c));
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 24), dp(c, 24), dp(c, 24), dp(c, 4));
        return t;
    }

    /** WeUI 底部文字按钮（17sp 居中，主按钮微信绿加粗，ripple）。 */
    public static TextView footButton(Context c, String label, boolean primary) {
        TextView b = new TextView(c);
        b.setText(label);
        b.setTextSize(17);
        b.setGravity(Gravity.CENTER);
        b.setTextColor(primary ? BRAND : text(c));
        if (primary) b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setPadding(dp(c, 12), dp(c, 16), dp(c, 12), dp(c, 16));
        b.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(dark(c) ? 0x33FFFFFF : 0x14000000), null, null));
        return b;
    }

    public static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics());
    }
}
