package com.mineways;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * 首次启动的协议闸门：服务条款 / 用户协议 / 隐私声明。
 *
 * <p>未同意时返回 false，调用方应直接 return，把其余启动逻辑（权限申请、云端公告、
 * 闹钟设置等）全部挡在同意之后；用户点“同意并继续”后通过 recreate() 重新走完整启动流程。
 */
public final class LegalConsent {

    private static final String SP = "mw_legal";
    private static final String KEY = "agreed_v1";

    private LegalConsent() {
    }

    public static boolean agreed(Context ctx) {
        return ctx.getSharedPreferences(SP, Context.MODE_PRIVATE).getBoolean(KEY, false);
    }

    /**
     * 已同意返回 true；否则弹出协议并返回 false（同意后自动 recreate 当前 Activity）。
     */
    public static boolean ensure(final Activity act) {
        if (agreed(act)) {
            return true;
        }
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(act, 20);
        box.setPadding(pad, dp(act, 6), pad, dp(act, 4));

        TextView intro = new TextView(act);
        intro.setTextSize(14);
        intro.setTextColor(com.mineways.ui.MwViews.text(act));
        intro.setLineSpacing(dp(act, 3), 1f);
        intro.setText("欢迎使用 AshenFlame Foundry（Mineways Mobile）。\n\n"
                + "开始使用前，请你完整阅读并同意以下文件。它们逐条说明了我们提供哪些服务、"
                + "你享有哪些权利、我们处理哪些信息以及如何处理：\n\n"
                + "· 服务条款：服务内容与边界、使用规范、第三方与开源组件、知识产权、免责与争议解决\n"
                + "· 用户协议：使用资格、用户内容与授权、使用许可与限制、风险提示、责任限制\n"
                + "· 隐私声明：信息清单、系统权限、本地数据、第三方共享、你的权利\n\n"
                + "文档版本 v1.0 · 2026-11-26");
        box.addView(intro);

        box.addView(link(act, "《服务条款》", R.raw.legal_terms));
        box.addView(link(act, "《用户协议》", R.raw.legal_user));
        box.addView(link(act, "《隐私声明》", R.raw.legal_privacy));

        TextView tip = new TextView(act);
        tip.setTextSize(12);
        tip.setTextColor(com.mineways.ui.MwViews.text2(act));
        tip.setPadding(0, dp(act, 12), 0, 0);
        tip.setLineSpacing(dp(act, 2), 1f);
        tip.setText("点击上方标题可查看完整内容。不同意将无法使用本应用。");
        box.addView(tip);

        ScrollView scroll = new ScrollView(act);
        scroll.addView(box, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        /*
         * 按钮回调里不能直接 recreate/finish：AlertController 在 onClick 返回之后
         * 还会给自己发一条「dismiss 对话框」的消息；此时 Activity 窗口若已被销毁，
         * dismiss 就会抛 "DecorView not attached to window manager"。
         * 因此这里只记录选择，等对话框真正关闭（OnDismissListener）后再重建。
         */
        final int[] choice = {0};
        AlertDialog dlg = new AlertDialog.Builder(act)
                .setTitle("服务条款与隐私政策")
                .setView(scroll)
                .setCancelable(false)
                .setPositiveButton("同意并继续", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        act.getSharedPreferences(SP, Context.MODE_PRIVATE)
                                .edit().putBoolean(KEY, true).apply();
                        choice[0] = 1;
                    }
                })
                .setNegativeButton("不同意", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        choice[0] = 2;
                    }
                })
                .create();
        dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(android.content.DialogInterface d) {
                if (act.isFinishing() || act.isDestroyed()) {
                    return;
                }
                if (choice[0] == 1) {
                    act.recreate();
                } else if (choice[0] == 2) {
                    act.finishAffinity();
                }
            }
        });
        dlg.setCanceledOnTouchOutside(false);
        dlg.setOnKeyListener(new android.content.DialogInterface.OnKeyListener() {
            @Override
            public boolean onKey(android.content.DialogInterface d, int keyCode, KeyEvent event) {
                return keyCode == KeyEvent.KEYCODE_BACK;
            }
        });
        dlg.show();
        com.mineways.ui.MwViews.styleDialog(dlg);
        return false;
    }

    private static View link(final Activity act, String label, final int raw) {
        TextView tv = new TextView(act);
        tv.setText(label);
        tv.setTextSize(16);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(com.mineways.ui.MwViews.isDark(act) ? 0xFF7FB2FF : 0xFF1A73E8);
        tv.setPadding(0, dp(act, 12), 0, 0);
        tv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDoc(act, v instanceof TextView ? ((TextView) v).getText().toString() : "条款", raw);
            }
        });
        return tv;
    }

    private static void showDoc(Activity act, String title, int raw) {
        TextView body = new TextView(act);
        int pad = dp(act, 18);
        body.setPadding(pad, dp(act, 8), pad, dp(act, 8));
        body.setTextSize(13);
        body.setTextColor(com.mineways.ui.MwViews.text(act));
        body.setLineSpacing(dp(act, 4), 1f);
        body.setText(read(act, raw));
        body.setTextIsSelectable(true);
        ScrollView sv = new ScrollView(act);
        sv.addView(body, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        AlertDialog docDlg = new AlertDialog.Builder(act)
                .setTitle(title)
                .setView(sv)
                .setPositiveButton("关闭", null)
                .create();
        docDlg.show();
        com.mineways.ui.MwViews.styleDialog(docDlg);
    }

    private static String read(Activity act, int raw) {
        java.io.InputStream in = null;
        try {
            in = act.getResources().openRawResource(raw);
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            return new String(out.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Throwable t) {
            return "内容读取失败，请稍后重试。";
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static int dp(Activity a, int v) {
        return Math.round(v * a.getResources().getDisplayMetrics().density);
    }
}
