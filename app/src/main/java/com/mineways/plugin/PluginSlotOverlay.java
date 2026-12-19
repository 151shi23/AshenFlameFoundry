package com.mineways.plugin;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * 全界面插槽条：任意 Activity 的底部都能出现插件登记在扩展点里的条目。
 *
 * <p>不需要每个页面改代码：{@code MinewaysApp} 的 ActivityLifecycleCallbacks 在每次
 * onResume 时调用 {@link #attach(Activity)}，按两个扩展点取条目：
 * <ul>
 *   <li>{@code slot:global.bottom} —— 所有页面</li>
 *   <li>{@code slot:<Activity简单类名>.bottom} —— 指定页面，如 {@code slot:ExportActivity.bottom}</li>
 * </ul>
 * 没有条目就不挂任何 View；插件被停用 / 云控下架时条目自动消失。
 */
public final class PluginSlotOverlay {

    private PluginSlotOverlay() {
    }

    public static void attach(Activity a) {
        try {
            if (a == null) return;
            String simple = a.getClass().getSimpleName();
            if (simple.startsWith("PluginHost") || simple.startsWith("PluginCenter")) return;
            List<PluginExt.Entry> list = new ArrayList<>();
            list.addAll(PluginExt.entries(a, "slot:global.bottom"));
            list.addAll(PluginExt.entries(a, "slot:" + simple + ".bottom"));
            if (list.isEmpty()) return;
            ViewGroup content = a.findViewById(android.R.id.content);
            if (content == null) return;
            // 已挂过就跳过（同一个 Activity 多次 resume 不重复加）
            if (content.findViewWithTag("aff_plugin_slot_bar") != null) return;

            final Context ctx = a;
            LinearLayout bar = new LinearLayout(ctx);
            bar.setTag("aff_plugin_slot_bar");
            bar.setOrientation(LinearLayout.VERTICAL);
            int pad = dp(ctx, 8);
            bar.setPadding(pad, pad, pad, pad);

            for (final PluginExt.Entry e : list) {
                TextView tv = new TextView(ctx);
                tv.setText(e.title == null || e.title.isEmpty() ? e.id : e.title);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                tv.setTextColor(Color.parseColor("#EAF2FF"));
                tv.setGravity(Gravity.CENTER_VERTICAL);
                tv.setPadding(dp(ctx, 12), dp(ctx, 8), dp(ctx, 12), dp(ctx, 8));
                GradientDrawable gd = new GradientDrawable();
                gd.setCornerRadius(dp(ctx, 12));
                gd.setColor(Color.parseColor("#CC2F6BFF"));
                tv.setBackground(gd);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.topMargin = dp(ctx, 6);
                tv.setLayoutParams(lp);
                tv.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            if (e.url != null && !e.url.isEmpty()) {
                                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(e.url));
                                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                ctx.startActivity(i);
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                });
                bar.addView(tv);
            }
            FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            flp.gravity = Gravity.BOTTOM;
            flp.bottomMargin = dp(ctx, 64);
            content.addView(bar, flp);
        } catch (Throwable ignored) {
        }
    }

    private static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics());
    }
}
