package com.mineways;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.mineways.cloud.LoginPolicy;

import java.util.List;

/**
 * 统一的登录入口 —— 关于页只有<b>一行</b>「登录」，点开这里。
 *
 * <p>以前关于页并排两行（社区授权登录 / 白名单账号登录），两个按钮各说各的登录态，
 * 用户要自己猜「点哪个才算是登录成功了」。现在三档身份（论坛 / Google / 酷狗）在同一张面板里，
 * 每档一行：状态、登录、退出，一目了然；点登录之后才给这一档自己的方式。
 *
 * <p>面板不做判定 —— 谁是白名单、哪个功能要哪一档，全在 {@link LoginPolicy} 与云控里。
 * 这里只负责把 {@link Identities} 的现状摆出来。
 */
public final class LoginDialog {

    private static final int PANEL = 0xFF15171A, TEXT = 0xFFEDEDED, DIM = 0xFF9AA1AB,
            ACCENT = 0xFFD9D9D9;

    /** 登录态变了（成功或退出），界面要重建一次。 */
    public interface Changed {
        void onLoginChanged();
    }

    private LoginDialog() {
    }

    /** 微信主题在 styles["dialog"].style="weui" 时，登录弹窗按 WeUI 原生弹窗风格绘制。 */
    private static boolean weui(Activity a) {
        try {
            return "weui".equalsIgnoreCase(
                    com.mineways.plugin.PluginUi.styleStr(a, "dialog", "style", ""));
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static void show(final Activity a, final Changed cb) {
        if (a == null || a.isFinishing()) {
            return;
        }
        if (weui(a)) {
            showWeui(a, cb);
            return;
        }
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(a, 20), dp(a, 16), dp(a, 20), dp(a, 6));

        TextView head = new TextView(a);
        head.setTextSize(17);
        head.setTypeface(Typeface.DEFAULT_BOLD);
        head.setTextColor(com.mineways.ui.MwViews.text(a));
        com.mineways.ui.MwDefaultFonts.apply(head, 700, false);
        head.setText("登录");
        root.addView(head);

        TextView sub = new TextView(a);
        sub.setTextSize(12);
        sub.setTextColor(com.mineways.ui.MwViews.text2(a));
        com.mineways.ui.MwDefaultFonts.apply(sub, 400, false);
        sub.setLineSpacing(dp(a, 3), 1f);
        sub.setPadding(0, dp(a, 8), 0, dp(a, 14));
        sub.setText("用哪一种方式登录都行。功能要不要登录、要不要在名单里，由云端配置逐条规定；"
                + "现在这一版给 " + LoginAccess.gatedCount() + " 个功能配了登录门禁。\n"
                + LoginAccess.debugLine(a));
        root.addView(sub);

        for (String scope : LoginPolicy.PANEL) {
            root.addView(row(a, scope, cb));
        }

        if (Identities.hasAny(a)) {
            TextView out = btn(a, "全部退出", false);
            out.setOnClickListener(v -> {
                Identities.logoutAll(a);
                toast(a, "已退出全部登录");
                close(cb, a);
            });
            root.addView(wrap(a, out));
        }

        AlertDialog dlg = new AlertDialog.Builder(a)
                .setView(root)
                .setNegativeButton("关闭", null)
                .create();
        com.mineways.ui.MwViews.styleDialog(dlg);
        dlg.show();
    }

    /** 一档一行：档名 + 现状 + 登录 / 退出。 */
    private static View row(Activity a, String scope, Changed cb) {
        Identities.Account acc = Identities.of(a, scope);
        if (LoginPolicy.KUGOU.equals(scope) && !acc.live()) {
            // 酷狗那一行同时代表网易云备用档
            Identities.Account ne = Identities.of(a, LoginPolicy.NETEASE);
            if (ne.live()) {
                acc = ne;
            }
        }
        LinearLayout line = new LinearLayout(a);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(dp(a, 16), dp(a, 12), dp(a, 16), dp(a, 12));
        line.setBackground(round(a, com.mineways.ui.MwViews.surface(a), 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(a, 8);
        line.setLayoutParams(lp);

        LinearLayout texts = new LinearLayout(a);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView name = new TextView(a);
        name.setTextSize(14);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(com.mineways.ui.MwViews.text(a));
        com.mineways.ui.MwDefaultFonts.apply(name, 700, false);
        name.setText(LoginPolicy.scopeCn(scope));
        texts.addView(name);

        TextView st = new TextView(a);
        st.setTextSize(11);
        st.setTextColor(com.mineways.ui.MwViews.text2(a));
        com.mineways.ui.MwDefaultFonts.apply(st, 400, false);
        st.setPadding(0, dp(a, 3), 0, 0);
        st.setText(acc.live()
                ? ("已登录：" + acc.display() + (hits(a, scope) ? " · 已在名单里" : " · 还没进名单"))
                : (LoginPolicy.KUGOU.equals(scope)
                        ? "使用酷狗账号验证身份（短信验证码，酷狗不可用时自动切换备用通道）"
                        : SocialLogin.statusOf(a, scope)));
        texts.addView(st);
        line.addView(texts);

        if (acc.live()) {
            line.addView(btn(a, "退出", false, v -> {
                if (LoginPolicy.KUGOU.equals(scope)) {
                    Identities.logout(a, LoginPolicy.KUGOU);
                    Identities.logout(a, LoginPolicy.NETEASE);
                } else {
                    Identities.logout(a, scope);
                }
                toast(a, "已退出" + LoginPolicy.scopeCn(scope));
                close(cb, a);
            }));
        } else {
            line.addView(btn(a, "登录", true, v -> enter(a, scope, cb)));
        }
        return line;
    }

    /** 这一档点「登录」之后走哪条路。 */
    private static void enter(Activity a, String scope, Changed cb) {
        if (LoginPolicy.FORUM.equals(scope)) {
            forumChooser(a, cb);
            return;
        }
        if (LoginPolicy.KUGOU.equals(scope)) {
            // 酷狗档：手机号 + 短信验证码，拿的是真实酷狗登录态（不走 OAuth）
            PhoneLoginDialog.show(a, account -> close(cb, a));
            return;
        }
        if (!SocialLogin.available(scope)) {
            toast(a, SocialLogin.cfg(scope).whyNot());
            return;
        }
        SocialLogin.start(a, scope, (ok, s, msg) -> {
            toast(a, (ok ? "登录成功：" : "没成：") + msg);
            if (ok) {
                close(cb, a);
            }
        });
    }

    /**
     * 论坛档的两种方式（都在同一个入口里，不再各占关于页一行）：
     * ① 授权码 / 一键授权（论坛 OAuth，能同步社区身份）；② 邮箱验证码（账密那一路已下线）。
     *
     * <p>注意这里以前崩过一次：点按钮时先 {@code close(cb)} 再 {@code show(子对话框)}，
     * 而 {@code cb} 会 {@code recreate()} 掉整个 Activity —— 窗口 token 当场失效，表现就是「一点就闪退」。
     * 现在只关自己的面板，重建界面交给<b>登录成功</b>那条回调。
     */
    private static void forumChooser(final Activity a, final Changed cb) {
        if (weui(a)) {
            forumChooserWeui(a, cb);
            return;
        }
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(a, 20), dp(a, 14), dp(a, 20), dp(a, 6));
        TextView t = new TextView(a);
        t.setTextSize(15);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(com.mineways.ui.MwViews.text(a));
        com.mineways.ui.MwDefaultFonts.apply(t, 700, false);
        t.setText("论坛登录");
        box.addView(t);
        TextView s = new TextView(a);
        s.setTextSize(12);
        s.setTextColor(com.mineways.ui.MwViews.text2(a));
        com.mineways.ui.MwDefaultFonts.apply(s, 400, false);
        s.setPadding(0, dp(a, 6), 0, dp(a, 12));
        s.setText("授权码登录能带回头像与注册时间；只注册过、没设过密码的账号用「邮箱验证码」。");
        box.addView(s);

        // 先拿住 holder：按钮的点击回调要在对话框创建之前写好，dismiss 只能延后引用
        final AlertDialog[] self = new AlertDialog[1];
        box.addView(btn(a, "授权码 / 一键授权", true, v -> {
            dismiss(self);
            OAuthDialog.show(a, account -> close(cb, a));
        }, true));
        box.addView(btn(a, "邮箱验证码登录", true, v -> {
            dismiss(self);
            ProLoginDialog.show(a, record -> close(cb, a));
        }, true));
        self[0] = new AlertDialog.Builder(a).setView(box).setNegativeButton("返回", null).create();
        com.mineways.ui.MwViews.styleDialog(self[0]);
        self[0].show();
    }

    private static void dismiss(AlertDialog[] d) {
        if (d[0] != null && d[0].isShowing()) {
            d[0].dismiss();
        }
    }

    // ============================================================ 小件

    private static boolean hits(Activity a, String scope) {
        return LoginAccess.hitsList(a, scope);
    }

    private static void close(Changed cb, Activity a) {
        if (a != null && !a.isFinishing()) {
            a.runOnUiThread(() -> {
                if (cb != null) {
                    cb.onLoginChanged();
                }
            });
        }
    }

    private static TextView btn(Activity a, String text, boolean accent) {
        return btn(a, text, accent, null, false);
    }

    private static TextView btn(Activity a, String text, boolean accent,
            android.view.View.OnClickListener click) {
        return btn(a, text, accent, click, false);
    }

    private static TextView btn(Activity a, String text, boolean accent,
            android.view.View.OnClickListener click, boolean fullWidth) {
        TextView b = new TextView(a);
        b.setTextSize(13);
        b.setTextColor(accent ? com.mineways.ui.MwViews.onAccent(a) : com.mineways.ui.MwViews.text(a));
        com.mineways.ui.MwDefaultFonts.apply(b, accent ? 700 : 500, false);
        b.setText(text);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(a, 16), dp(a, 10), dp(a, 16), dp(a, 10));
        b.setBackground(round(a, accent ? com.mineways.ui.MwViews.accent(a)
                : com.mineways.ui.MwViews.surfaceHigh(a), 999));
        if (click != null) {
            b.setOnClickListener(click);
        }
        if (fullWidth) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(a, 8);
            b.setLayoutParams(lp);
        } else {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.leftMargin = dp(a, 10);
            b.setLayoutParams(lp);
        }
        return b;
    }

    private static View wrap(Activity a, TextView b) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(a, 6);
        box.setLayoutParams(lp);
        b.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        box.addView(b);
        return box;
    }

    private static GradientDrawable round(Activity a, int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(a, radiusDp));
        return d;
    }

    private static int dp(Activity a, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                a.getResources().getDisplayMetrics());
    }

    private static void toast(Activity a, String s) {
        android.widget.Toast.makeText(a, s, android.widget.Toast.LENGTH_SHORT).show();
    }

    // ============================================================ WeUI 原生弹窗风格（微信主题）

    private static void showWeui(final Activity a, final Changed cb) {
        final boolean dark = com.mineways.ui.MwViews.isDark(a);
        final int normal = dark ? 0xFFD1D1D1 : 0xFF191919;
        final int dim = dark ? 0xFFA0A0A0 : 0xFF808080;
        final int line = dark ? 0x1FFFFFFF : 0x1A000000;
        final int green = 0xFF07C160;
        final int cardBg = dark ? 0xFF191919 : 0xFFFFFFFF;

        final android.app.Dialog d = new android.app.Dialog(a);
        d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        d.setCancelable(true);

        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(round(a, cardBg, 12));
        try {
            root.setClipToOutline(true);
            root.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
        } catch (Throwable ignored) {
        }

        TextView head = new TextView(a);
        head.setText("登录");
        head.setTextSize(17);
        head.setTypeface(Typeface.DEFAULT_BOLD);
        head.setTextColor(normal);
        head.setGravity(Gravity.CENTER);
        head.setPadding(dp(a, 24), dp(a, 24), dp(a, 24), dp(a, 6));
        root.addView(head);

        TextView sub = new TextView(a);
        sub.setTextSize(14);
        sub.setTextColor(dim);
        sub.setGravity(Gravity.CENTER);
        sub.setLineSpacing(dp(a, 4), 1f);
        sub.setPadding(dp(a, 24), dp(a, 4), dp(a, 24), dp(a, 16));
        sub.setText("选择一种方式登录。功能是否要登录、要不要在名单里，由云端配置逐条规定；"
                + "当前给 " + LoginAccess.gatedCount() + " 个功能配了登录门禁。");
        root.addView(sub);

        for (String scope : LoginPolicy.PANEL) {
            root.addView(weuiRow(a, scope, cb, normal, dim, line, green, dark));
        }

        if (Identities.hasAny(a)) {
            TextView out = weuiBtn(a, "全部退出", false, normal, dark);
            out.setOnClickListener(v -> {
                Identities.logoutAll(a);
                toast(a, "已退出全部登录");
                d.dismiss();
                close(cb, a);
            });
            root.addView(weuiLine(a, line, false));
            root.addView(out, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        root.addView(weuiLine(a, line, false));
        TextView closeBtn = weuiBtn(a, "关闭", false, normal, dark);
        closeBtn.setOnClickListener(v -> d.dismiss());
        root.addView(closeBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        showWeuiDialog(a, d, root);
    }

    /** WeUI 里一档一行：档名 + 现状 + 微信绿登录 / 灰色退出。 */
    private static View weuiRow(final Activity a, final String scope, final Changed cb,
            int normal, int dim, int line, int green, boolean dark) {
        Identities.Account acc = Identities.of(a, scope);
        if (LoginPolicy.KUGOU.equals(scope) && !acc.live()) {
            Identities.Account ne = Identities.of(a, LoginPolicy.NETEASE);
            if (ne.live()) acc = ne;
        }
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(a, 20), dp(a, 14), dp(a, 16), dp(a, 14));

        LinearLayout texts = new LinearLayout(a);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView name = new TextView(a);
        name.setTextSize(16);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(normal);
        name.setText(LoginPolicy.scopeCn(scope));
        texts.addView(name);

        TextView st = new TextView(a);
        st.setTextSize(12);
        st.setTextColor(dim);
        st.setPadding(0, dp(a, 3), 0, 0);
        st.setText(acc.live()
                ? ("已登录：" + acc.display() + (hits(a, scope) ? " · 已在名单里" : " · 还没进名单"))
                : (LoginPolicy.KUGOU.equals(scope)
                        ? "酷狗账号验证身份（短信验证码）"
                        : SocialLogin.statusOf(a, scope)));
        texts.addView(st);
        row.addView(texts);

        TextView action;
        if (acc.live()) {
            action = weuiBtn(a, "退出", false, normal, dark);
            action.setOnClickListener(v -> {
                if (LoginPolicy.KUGOU.equals(scope)) {
                    Identities.logout(a, LoginPolicy.KUGOU);
                    Identities.logout(a, LoginPolicy.NETEASE);
                } else {
                    Identities.logout(a, scope);
                }
                toast(a, "已退出" + LoginPolicy.scopeCn(scope));
                close(cb, a);
            });
        } else {
            action = weuiBtn(a, "登录", true, normal, dark);
            if (green != 0) action.setTextColor(0xFFFFFFFF);
            action.setBackground(round(a, green, 6));
            action.setPadding(dp(a, 18), dp(a, 8), dp(a, 18), dp(a, 8));
            action.setOnClickListener(v -> enter(a, scope, cb));
        }
        row.addView(action);

        LinearLayout wrap = new LinearLayout(a);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(row);
        wrap.addView(weuiLine(a, line, false));
        return wrap;
    }

    /** 论坛登录选择（WeUI 风格）。 */
    private static void forumChooserWeui(final Activity a, final Changed cb) {
        final boolean dark = com.mineways.ui.MwViews.isDark(a);
        final int normal = dark ? 0xFFD1D1D1 : 0xFF191919;
        final int dim = dark ? 0xFFA0A0A0 : 0xFF808080;
        final int line = dark ? 0x1FFFFFFF : 0x1A000000;
        final int green = 0xFF07C160;
        int cardBg = dark ? 0xFF191919 : 0xFFFFFFFF;

        final android.app.Dialog[] self = new android.app.Dialog[1];
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(round(a, cardBg, 12));
        try {
            root.setClipToOutline(true);
            root.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
        } catch (Throwable ignored) {
        }

        TextView t = new TextView(a);
        t.setText("论坛登录");
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(normal);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(a, 24), dp(a, 24), dp(a, 24), dp(a, 6));
        root.addView(t);

        TextView s = new TextView(a);
        s.setTextSize(14);
        s.setTextColor(dim);
        s.setGravity(Gravity.CENTER);
        s.setPadding(dp(a, 24), dp(a, 4), dp(a, 24), dp(a, 16));
        s.setText("授权码登录能带回头像与注册时间；只注册过、没设过密码的账号用「邮箱验证码」。");
        root.addView(s);

        final TextView oauth = weuiBtn(a, "授权码 / 一键授权", true, normal, dark);
        oauth.setTextColor(0xFFFFFFFF);
        oauth.setBackground(round(a, green, 8));
        oauth.setOnClickListener(v -> {
            if (self[0] != null && self[0].isShowing()) self[0].dismiss();
            OAuthDialog.show(a, account -> close(cb, a));
        });
        root.addView(weuiLine(a, line, false));
        root.addView(oauth, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final TextView mail = weuiBtn(a, "邮箱验证码登录", false, normal, dark);
        mail.setOnClickListener(v -> {
            if (self[0] != null && self[0].isShowing()) self[0].dismiss();
            ProLoginDialog.show(a, record -> close(cb, a));
        });
        root.addView(weuiLine(a, line, false));
        root.addView(mail, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(weuiLine(a, line, false));
        TextView back = weuiBtn(a, "返回", false, normal, dark);
        back.setOnClickListener(v -> self[0].dismiss());
        root.addView(back, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        self[0] = new android.app.Dialog(a);
        self[0].requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        self[0].setCancelable(true);
        showWeuiDialog(a, self[0], root);
    }

    private static void showWeuiDialog(Activity a, android.app.Dialog d, View root) {
        d.setContentView(root);
        android.view.Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
            android.util.DisplayMetrics dm = a.getResources().getDisplayMetrics();
            int width = Math.min((int) (dm.widthPixels * 0.8f),
                    (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 320, dm));
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        try {
            d.show();
            com.mineways.ui.MwDefaultFonts.applyTree(root);
        } catch (Throwable ignored) {
        }
    }

    private static TextView weuiBtn(Activity a, String label, boolean primary, int normal, boolean dark) {
        TextView b = new TextView(a);
        b.setText(label);
        b.setTextSize(16);
        b.setGravity(Gravity.CENTER);
        b.setTextColor(primary ? 0xFF07C160 : normal);
        if (primary) b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setPadding(dp(a, 14), dp(a, 14), dp(a, 14), dp(a, 14));
        b.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(dark ? 0x33FFFFFF : 0x14000000), null, null));
        return b;
    }

    private static View weuiLine(Activity a, int color, boolean vertical) {
        View v = new View(a);
        v.setBackgroundColor(color);
        if (vertical) v.setLayoutParams(new LinearLayout.LayoutParams(1, ViewGroup.LayoutParams.MATCH_PARENT));
        else v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
        return v;
    }

    /** 便于状态面板复用：现在的身份摘要（与关于页那一行同一份数据）。 */
    public static String summary(Activity a) {
        List<String> s = new java.util.ArrayList<>();
        for (Identities.Account acc : Identities.all(a)) {
            s.add(LoginPolicy.scopeCn(acc.scope) + (acc.live() ? "√" : "×"));
        }
        return String.join(" ", s);
    }
}
