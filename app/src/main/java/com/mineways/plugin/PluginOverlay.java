package com.mineways.plugin;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

/**
 * 悬浮贴图层：把插件提供的图片盖在任意页面之上，位置由插件说了算。
 *
 * <p>挂在 Activity 的 decorView 上，所以对 View 页和 Compose 页一视同仁 —— Compose
 * 内部控件遍历不到，但这一层永远在最上面。整层不接收触摸，滑动、点击照样落到下面的
 * 真实控件上。</p>
 */
public final class PluginOverlay extends FrameLayout {

    private static final String TAG = "aff_plugin_overlay";

    private PluginOverlay(Activity a) {
        super(a);
        setTag(TAG);
        setClipChildren(false);
        setClipToPadding(false);
        setClickable(false);
        setFocusable(false);
    }

    /** 取当前页面的悬浮层，没有就建一个。 */
    private static PluginOverlay of(Activity a) {
        View decor = a.getWindow().getDecorView();
        if (!(decor instanceof ViewGroup)) {
            return null;
        }
        ViewGroup root = (ViewGroup) decor;
        for (int i = 0; i < root.getChildCount(); i++) {
            View v = root.getChildAt(i);
            if (v instanceof PluginOverlay && TAG.equals(v.getTag())) {
                return (PluginOverlay) v;
            }
        }
        PluginOverlay layer = new PluginOverlay(a);
        root.addView(layer, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return layer;
    }

    /** 清掉上一轮的贴图（每次 resume 重建，避免叠加）。 */
    public static void removeFrom(Activity a) {
        try {
            View decor = a.getWindow().getDecorView();
            if (!(decor instanceof ViewGroup)) {
                return;
            }
            ViewGroup root = (ViewGroup) decor;
            for (int i = root.getChildCount() - 1; i >= 0; i--) {
                View v = root.getChildAt(i);
                if (v instanceof PluginOverlay && TAG.equals(v.getTag())) {
                    root.removeViewAt(i);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * 加一张图。
     *
     * @param x,y   相对 gravity 的偏移（dp，已换算成 px）
     * @param w,h   目标尺寸（px，0 表示按原图）
     * @param gravity 形如 {@code top|start} / {@code center} / {@code bottom|end}
     */
    public static void add(Activity a, Bitmap bmp, int x, int y, int w, int h, String gravity) {
        try {
            PluginOverlay layer = of(a);
            if (layer == null || bmp == null) {
                return;
            }
            ImageView iv = new ImageView(a);
            iv.setImageDrawable(new BitmapDrawable(a.getResources(), bmp));
            iv.setScaleType(ImageView.ScaleType.FIT_XY);
            iv.setClickable(false);
            iv.setFocusable(false);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    w > 0 ? w : ViewGroup.LayoutParams.WRAP_CONTENT,
                    h > 0 ? h : ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.gravity = parseGravity(gravity);
            lp.leftMargin = x;
            lp.topMargin = y;
            layer.addView(iv, lp);
        } catch (Throwable ignored) {
        }
    }

    private static int parseGravity(String g) {
        if (g == null || g.isEmpty()) {
            return Gravity.TOP | Gravity.START;
        }
        int out = 0;
        for (String part : g.split("\\|")) {
            switch (part.trim().toLowerCase()) {
                case "top": out |= Gravity.TOP; break;
                case "bottom": out |= Gravity.BOTTOM; break;
                case "start":
                case "left": out |= Gravity.START; break;
                case "end":
                case "right": out |= Gravity.END; break;
                case "center": out |= Gravity.CENTER; break;
                case "center_horizontal": out |= Gravity.CENTER_HORIZONTAL; break;
                case "center_vertical": out |= Gravity.CENTER_VERTICAL; break;
                default: break;
            }
        }
        return out == 0 ? (Gravity.TOP | Gravity.START) : out;
    }
}
