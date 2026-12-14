package com.mineways.komi;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.komicore.model.Repo;
import com.mineways.ui.MwViews;

/** 开源商店的界面小件：与首页同一套玻璃材质、字阶与间距。 */
final class KomiUi {

    static final int PAGE_MAX_DP = 760;

    private KomiUi() {
    }

    /** 页面内容列：窄屏铺满，横屏/平板居中并限制行宽。 */
    static LinearLayout page(Context c) {
        LinearLayout col = new MaxColumn(c, PAGE_MAX_DP);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(c, 16), dp(c, 10), dp(c, 16), dp(c, 96));
        return col;
    }

    /** 页面外壳：滚动 + 居中列，根 View 必须唯一，MwPageGlass 才能套玻璃顶栏。 */
    static View wrap(Activity act, LinearLayout col) {
        FrameLayout root = new FrameLayout(act);
        root.setBackground(MwViews.pageBackground(act));

        ScrollView sv = new ScrollView(act);
        sv.setFillViewport(true);
        sv.setClipToPadding(false);
        root.addView(sv, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        sv.addView(col, lp);
        return root;
    }

    static TextView text(Context c, CharSequence s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(MwViews.resolveTextColor(c, color));
        if (bold) {
            t.setTypeface(Typeface.DEFAULT_BOLD);
        }
        t.setLineSpacing(dp(c, 2), 1.25f);
        return t;
    }

    static LinearLayout card(Context c, int topMarginDp) {
        LinearLayout box = MwViews.card(c, topMarginDp);
        box.setOrientation(LinearLayout.VERTICAL);
        return box;
    }

    static View space(Context c, int dp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, dp)));
        return v;
    }

    static TextView section(Context c, String s) {
        TextView t = text(c, s, 12.5f, MwViews.TEXT_2, true);
        t.setLetterSpacing(0.04f);
        t.setPadding(0, dp(c, 16), 0, dp(c, 8));
        return t;
    }

    /** 筛选胶囊：选中走强调渐变，未选中走 1px 描边。 */
    static TextView tab(Context c, String label, boolean active, View.OnClickListener go) {
        TextView t = text(c, label, 12.5f, active ? MwViews.onAccent(c) : MwViews.text2(c), true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 16), dp(c, 9), dp(c, 16), dp(c, 9));
        t.setBackground(active
                ? MwViews.accentFill(c, 100, true)
                : MwViews.outline(c, 100, MwViews.hairline(c)));
        t.setOnClickListener(go);
        return t;
    }

    static TextView badge(Context c, String s, int color) {
        return MwViews.chip(c, s, color);
    }

    /** 仓库首字母圆徽，省掉头像网络请求。 */
    static TextView monogram(Context c, String name) {
        String letter = (name == null || name.isEmpty())
                ? "?" : name.substring(0, 1).toUpperCase();
        TextView t = text(c, letter, 17f, MwViews.style(c).accent, true);
        t.setGravity(Gravity.CENTER);
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setColor(MwViews.alpha(MwViews.style(c).accent, 0x22));
        gd.setStroke(dp(c, 1), MwViews.alpha(MwViews.style(c).accent, 0x3D));
        t.setBackground(gd);
        int size = dp(c, 42);
        t.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        return t;
    }

    static String license(Repo r) {
        if (r == null || r.license == null) {
            return "未标注协议";
        }
        String s = r.license.spdxId;
        if (s == null || s.isEmpty() || "NOASSERTION".equalsIgnoreCase(s)) {
            s = r.license.name;
        }
        return (s == null || s.isEmpty()) ? "未标注协议" : s;
    }

    static void toast(Context c, String s) {
        Toast.makeText(c, s, Toast.LENGTH_SHORT).show();
    }

    static int dp(Context c, int v) {
        return MwViews.dp(c, v);
    }

    private static final class MaxColumn extends LinearLayout {
        private final int maxPx;

        MaxColumn(Context c, int maxDp) {
            super(c);
            this.maxPx = dp(c, maxDp);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int size = MeasureSpec.getSize(widthMeasureSpec);
            if (size > maxPx) {
                widthMeasureSpec = MeasureSpec.makeMeasureSpec(maxPx, MeasureSpec.EXACTLY);
            }
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        }
    }
}
