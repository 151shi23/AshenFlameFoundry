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
 * 主题令牌驱动的原生弹窗工具（插件扩展系统通用能力，与任何具体主题/plugin 无关）。
 *
 * <p>任一主题包在 {@code styles["dialog"]} 写 {@code mode:"flat"}（或 {@code custom} / {@code token}）
 * 即启用「按当前生效主题令牌渲染的扁平弹窗」：颜色、圆角、宽度全部来自 {@code MwTheme}
 * 与 {@code styles["dialog"]} 覆盖值，宿主不写死任何具体配色。主题包停用或未声明时回落原生玻璃弹窗。
 * 登录主弹窗、公告弹窗、OAuth / 手机号 / 邮箱验证码弹窗统一走这套工具，任何主题包都能定制。</p>
 */
public final class ThemeDialogKit {

    private ThemeDialogKit() {
    }

    /** 弹窗是否走主题令牌扁平风格：由 styles["dialog"].mode 决定，插件无关。 */
    public static boolean isFlat(Context c) {
        try {
            String mode = com.mineways.plugin.PluginUi.styleStr(c, "dialog", "mode", "");
            if (mode.isEmpty()) mode = com.mineways.plugin.PluginUi.styleStr(c, "dialog", "style", "");
            return "flat".equalsIgnoreCase(mode) || "custom".equalsIgnoreCase(mode)
                    || "token".equalsIgnoreCase(mode) || "weui".equalsIgnoreCase(mode);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static com.mineways.ui.skin.MwTheme th(Context c) {
        return com.mineways.ui.skin.MwSkin.load(c);
    }

    public static boolean dark(Context c) {
        return com.mineways.ui.MwViews.isDark(c);
    }

    /** 颜色令牌：styles["dialog"] 覆盖优先，其次当前主题令牌，最后兜底。 */
    public static int token(Context c, String key, int def) {
        int v = com.mineways.plugin.PluginUi.styleColor(c, "dialog", key, 0);
        return v != 0 ? v : def;
    }

    public static int cardBg(Context c) {
        return token(c, "bg", th(c).getSurface());
    }

    public static int text(Context c) {
        return token(c, "fg", th(c).getTextPrimary());
    }

    public static int dim(Context c) {
        return token(c, "fg2", th(c).getTextSecondary());
    }

    public static int line(Context c) {
        return token(c, "line", th(c).getHairline());
    }

    public static int fieldBg(Context c) {
        return token(c, "fieldBg", dark(c) ? 0xFF2C2C2C : 0xFFF4F4F4);
    }

    public static int accent(Context c) {
        return token(c, "accent", th(c).getAccent());
    }

    public static int onAccent(Context c) {
        return token(c, "onAccent", onColor(accent(c)));
    }

    private static int onColor(int c) {
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        return (r * 299 + g * 587 + b * 114) / 1000 > 150 ? 0xFF000000 : 0xFFFFFFFF;
    }

    public static int danger(Context c) {
        return token(c, "danger", th(c).getDanger());
    }

    public static int ok(Context c) {
        return token(c, "ok", th(c).getSuccess());
    }

    public static int warn(Context c) {
        return token(c, "warn", th(c).getWarning());
    }

    public static int radiusDp(Context c) {
        return com.mineways.plugin.PluginUi.styleInt(c, "dialog", "radius", th(c).getRadius());
    }

    public static int widthDp(Context c) {
        return com.mineways.plugin.PluginUi.styleInt(c, "dialog", "width", 320);
    }

    /** 圆角实底卡片背景（圆角/底色均来自主题令牌）。 */
    public static GradientDrawable card(Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(cardBg(c));
        d.setCornerRadius(dp(c, radiusDp(c)));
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

    /** 输入框底：圆角来自主题令牌，浅灰实底。 */
    public static GradientDrawable field(Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fieldBg(c));
        d.setCornerRadius(dp(c, 8));
        return d;
    }

    /** 主按钮：主题强调色实底，圆角来自主题令牌。 */
    public static GradientDrawable primaryButton(Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(accent(c));
        d.setCornerRadius(dp(c, Math.min(8, radiusDp(c))));
        return d;
    }

    /** 发丝线：横向 1px 或纵向 1px。 */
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

    /** 弹窗窗口：透明背景、宽度 min(屏宽×0.8, width 令牌)、高度自适应。 */
    public static void configureWindow(Activity a, Dialog d) {
        Window w = d.getWindow();
        if (w == null) return;
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        w.setGravity(Gravity.CENTER);
        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        int width = Math.min((int) (dm.widthPixels * 0.8f),
                (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, widthDp(a), dm));
        w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    /** 弹窗文字用主题令牌，不走 styleDialog 的浅色文字适配。 */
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

    /** 底部文字按钮（17sp 居中，主按钮主题强调色加粗，ripple）。 */
    public static TextView footButton(Context c, String label, boolean primary) {
        TextView b = new TextView(c);
        b.setText(label);
        b.setTextSize(17);
        b.setGravity(Gravity.CENTER);
        b.setTextColor(primary ? accent(c) : text(c));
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
