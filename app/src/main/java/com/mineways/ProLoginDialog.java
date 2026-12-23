package com.mineways;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 白名单账号登录弹窗 —— <b>只剩邮箱验证码一种方式</b>。
 *
 * <pre>
 *   邮箱 + 邮件验证码（auth/send-code → auth/verify）
 * </pre>
 *
 * <p>3.9.31 把「邮箱 + 密码」那一路摘了：一是它解决不了「只注册过、没设过密码」的账号，
 * 二是同一个账号有两套凭证会让白名单按邮箱判定时出现「密码登录成功但名单判不过」的错觉。
 * 现在唯一的入口是验证码 —— 邮箱由用户自己填、又用邮件验证码证明了归属，
 * 白名单按邮箱配置必然命中，不存在两套口径。
 *
 * <p>细节：60 秒重发冷却（避免触发服务端限流）、邮箱本地格式预检、上次填的邮箱会记住、
 * 失败时把服务端原话直接显示出来（诊断信息可长按复制）。
 */
public final class ProLoginDialog {

    public interface Callback {
        void onLoggedIn(ProAuth.Record record);
    }

    private static final String PREFS = "pro_login";
    private static final String K_EMAIL = "last_email";

    private static final int TEXT = 0xFFEDEDED;
    private static final int DIM = 0xFF8A9099;
    private static final int ACCENT = 0xFFFFFFFF;
    private static final int OK_GREEN = 0xFF7DE08A;
    private static final int ERR_RED = 0xFFFF8A80;
    private static final int LINE = 0x1FFFFFFF;

    private ProLoginDialog() {
    }

    public static void show(final Activity activity, final Callback cb) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        final Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(true);

        final boolean weui = ThemeDialogKit.isFlat(activity);
        final int pad = dp(activity, 20);
        final SharedPreferences sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        final int textC = weui ? ThemeDialogKit.text(activity) : com.mineways.ui.MwViews.text(activity);
        final int dimC = weui ? ThemeDialogKit.dim(activity) : com.mineways.ui.MwViews.text2(activity);
        final int accentC = weui ? ThemeDialogKit.accent(activity) : com.mineways.ui.MwViews.accent(activity);
        final int okC = weui ? ThemeDialogKit.ok(activity) : OK_GREEN;
        final int errC = weui ? ThemeDialogKit.danger(activity) : ERR_RED;

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        if (weui) {
            root.setPadding(0, 0, 0, 0);
            root.setBackground(ThemeDialogKit.card(activity));
            ThemeDialogKit.clipCard(root);
        } else {
            root.setPadding(pad, pad, pad, pad);
            root.setBackground(com.mineways.ui.MwViews.glass(
                    activity, com.mineways.ui.MwViews.style(activity), 20,
                    com.mineways.ui.MwViews.isDark(activity) ? 0xFF141821 : 0xFAFCFFFF, root));
        }

        TextView head = weui ? ThemeDialogKit.title(activity, "论坛账号登录") : new TextView(activity);
        if (!weui) {
            head.setText("论坛账号登录");
            head.setTextSize(16);
            head.setTypeface(Typeface.DEFAULT_BOLD);
            head.setTextColor(textC);
            com.mineways.ui.MwDefaultFonts.apply(head, 700, false);
        }
        root.addView(head);

        TextView tip = new TextView(activity);
        tip.setText("用论坛邮箱收一条验证码就能登录。账号在授权名单里才会解锁白名单功能。");
        tip.setTextSize(weui ? 14 : 12);
        tip.setTextColor(dimC);
        if (weui) tip.setGravity(Gravity.CENTER);
        else com.mineways.ui.MwDefaultFonts.apply(tip, 400, false);
        com.mineways.ui.MwDefaultFonts.apply(tip, 400, false);
        tip.setLineSpacing(dp(activity, 4), 1f);
        tip.setPadding(0, dp(activity, 8), 0, dp(activity, 12));
        root.addView(tip);

        // ---- 邮箱 ----
        final EditText email = input(activity, "论坛邮箱（如 you@qq.com）", weui);
        email.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        String last = sp.getString(K_EMAIL, "");
        if (last.length() > 0) {
            email.setText(last);
            email.setSelection(last.length());
        }
        root.addView(email);

        // ---- 验证码 + 获取 ----
        final EditText code = input(activity, "邮件里的验证码", weui);
        code.setInputType(InputType.TYPE_CLASS_NUMBER);
        final TextView send = new TextView(activity);
        send.setText("获取验证码");
        send.setTextSize(13);
        send.setTypeface(Typeface.DEFAULT_BOLD);
        send.setTextColor(accentC);
        com.mineways.ui.MwDefaultFonts.apply(send, 700, false);
        send.setPadding(dp(activity, 12), dp(activity, 10), 0, dp(activity, 10));
        send.setClickable(true);

        final LinearLayout codeRow = new LinearLayout(activity);
        codeRow.setOrientation(LinearLayout.HORIZONTAL);
        codeRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams codeLp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        codeLp.topMargin = dp(activity, 8);
        codeRow.addView(code, codeLp);
        codeRow.addView(send);
        root.addView(codeRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final TextView status = new TextView(activity);
        status.setTextSize(12);
        status.setTextColor(errC);
        com.mineways.ui.MwDefaultFonts.apply(status, 400, false);
        status.setPadding(0, dp(activity, 10), 0, 0);
        status.setVisibility(View.GONE);
        status.setTextIsSelectable(true);       // 服务端原话可以长按复制
        root.addView(status);

        // ---- 按钮 ----
        final TextView submit = new TextView(activity);
        submit.setText("验证码登录");
        submit.setTextSize(15);
        submit.setTypeface(Typeface.DEFAULT_BOLD);
        submit.setTextColor(weui ? ThemeDialogKit.onAccent(activity) : com.mineways.ui.MwViews.onAccent(activity));
        com.mineways.ui.MwDefaultFonts.apply(submit, 700, false);
        submit.setGravity(Gravity.CENTER);
        submit.setPadding(dp(activity, 16), dp(activity, 12), dp(activity, 16), dp(activity, 12));
        submit.setBackground(weui ? ThemeDialogKit.primaryButton(activity)
                : com.mineways.ui.MwViews.accentFill(activity, 999, true));
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(activity, 16);
        submit.setClickable(true);
        root.addView(submit, subLp);

        TextView cancel = new TextView(activity);
        cancel.setText("取消");
        cancel.setTextSize(13);
        cancel.setTextColor(dimC);
        com.mineways.ui.MwDefaultFonts.apply(cancel, 500, false);
        cancel.setGravity(Gravity.CENTER);
        cancel.setPadding(0, dp(activity, 10), 0, 0);
        cancel.setClickable(true);
        cancel.setOnClickListener(v -> dialog.dismiss());
        root.addView(cancel);

        // ---- 60 秒重发冷却 ----
        final Handler handler = new Handler(Looper.getMainLooper());
        final int[] left = {0};
        final Runnable tick = new Runnable() {
            @Override
            public void run() {
                if (left[0] <= 0) {
                    send.setText("获取验证码");
                    send.setEnabled(true);
                    return;
                }
                send.setText("重发 " + left[0] + "s");
                send.setEnabled(false);
                left[0]--;
                handler.postDelayed(this, 1000);
            }
        };

        send.setOnClickListener(v -> {
            final String em = OAuthClient.normEmail(email.getText().toString());
            if (!looksLikeEmail(em)) {
                show(status, "邮箱格式不对，检查一下（要有 @ 和域名）", errC);
                return;
            }
            sp.edit().putString(K_EMAIL, em).apply();
            send.setEnabled(false);
            send.setText("发送中…");
            status.setVisibility(View.GONE);
            new Thread(() -> {
                final ProAuth.Result r = ProAuth.sendCode(em);
                activity.runOnUiThread(() -> {
                    if (r.ok) {
                        show(status, r.message, okC);
                        left[0] = 60;
                        handler.post(tick);
                        code.requestFocus();
                    } else {
                        send.setEnabled(true);
                        send.setText("获取验证码");
                        show(status, r.message, errC);
                    }
                });
            }, "pro-send-code").start();
        });

        submit.setOnClickListener(v -> {
            final String em = OAuthClient.normEmail(email.getText().toString());
            final String cd = code.getText().toString().trim();
            if (!looksLikeEmail(em)) {
                show(status, "邮箱格式不对，检查一下（要有 @ 和域名）", errC);
                return;
            }
            if (cd.length() == 0) {
                show(status, "请填邮件里收到的验证码（没收到点「获取验证码」）", errC);
                return;
            }
            sp.edit().putString(K_EMAIL, em).apply();
            submit.setEnabled(false);
            submit.setText("登录中…");
            status.setVisibility(View.GONE);
            new Thread(() -> {
                final ProAuth.Result r = ProAuth.loginByCode(em, cd);
                activity.runOnUiThread(() -> {
                    submit.setEnabled(true);
                    submit.setText("验证码登录");
                    if (!r.ok) {
                        show(status, r.message, errC);
                        return;
                    }
                    ProAuth.save(activity, r.record);
                    ProAuth.reverifyInBackground(activity);
                    dialog.dismiss();
                    cb.onLoggedIn(r.record);
                });
            }, "pro-login").start();
        });

        dialog.setOnDismissListener(d -> handler.removeCallbacksAndMessages(null));
        if (weui) root.addView(ThemeDialogKit.lineView(activity, false), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 1));
        dialog.setContentView(root);
        if (weui) {
            ThemeDialogKit.configureWindow(activity, dialog);
            ThemeDialogKit.show(dialog, root);
        } else {
            Window w = dialog.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                DisplayMetrics dm = activity.getResources().getDisplayMetrics();
                w.setLayout((int) (dm.widthPixels * 0.92f), ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            dialog.show();
        }
    }

    // ---------------------------------------------------------------- 小件

    /** 邮箱本地预检：有 @、@ 前后都有内容、域名里有点。 */
    static boolean looksLikeEmail(String email) {
        if (email == null) {
            return false;
        }
        String e = email.trim();
        int at = e.indexOf('@');
        if (at <= 0 || at != e.lastIndexOf('@') || at == e.length() - 1) {
            return false;
        }
        String domain = e.substring(at + 1);
        int dot = domain.indexOf('.');
        return dot > 0 && dot < domain.length() - 1 && e.indexOf(' ') < 0;
    }

    private static void show(TextView tv, String text, int color) {
        tv.setText(text);
        tv.setTextColor(color);
        tv.setVisibility(View.VISIBLE);
    }

    private static EditText input(Context ctx, String hint, boolean weui) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setHintTextColor(weui ? ThemeDialogKit.dim(ctx) : com.mineways.ui.MwViews.text3(ctx));
        et.setTextColor(weui ? ThemeDialogKit.text(ctx) : com.mineways.ui.MwViews.text(ctx));
        et.setTextSize(14);
        com.mineways.ui.MwDefaultFonts.apply(et, 400, false);
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        if (weui) {
            et.setBackground(ThemeDialogKit.field(ctx));
        } else {
            GradientDrawable fieldBg = new GradientDrawable();
            fieldBg.setColor(com.mineways.ui.MwViews.surface(ctx));
            fieldBg.setCornerRadius(dp(ctx, 12));
            fieldBg.setStroke(dp(ctx, 1), com.mineways.ui.MwViews.hairline(ctx));
            et.setBackground(fieldBg);
        }
        et.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
        return et;
    }

    private static int dp(Context ctx, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                ctx.getResources().getDisplayMetrics());
    }
}
