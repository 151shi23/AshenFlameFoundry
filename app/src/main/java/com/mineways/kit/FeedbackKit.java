package com.mineways.kit;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.Toast;

import com.mineways.AppLog;
import com.mineways.ui.MwViews;

/**
 * 统一提示层（O FeedbackKit）。
 *
 * <p>此前提示散落：221 处 {@code Toast.makeText}（73 个文件）、124 处 {@code AlertDialog.Builder}
 * （34 个文件），同一个页面连点按钮会叠出好几条一样的 Toast，弹窗颜色也不跟主题。
 * 新代码统一调用这里：
 * <ul>
 *   <li>{@link #toast} —— 唯一轻提示：主线程派发、同文案 1.2 秒内去重、长文案自动 LONG；</li>
 *   <li>{@link #confirm} —— 确认对话（危险操作统一「取消」在左、主按钮按强调色）；</li>
 *   <li>{@link #alert} —— 告知对话；</li>
 *   <li>{@link #choose} —— 单选列表对话；</li>
 *   <li>{@link #copy} / {@link #shareText} —— 转发到 {@link ShareKit}，保证「复制/分享」文案一致。</li>
 * </ul>
 * 所有方法 try/catch 自包裹：提示本身不能成为第二个崩溃源；弹窗统一走 {@link MwViews#styleDialog}
 * 适配深浅色与主题强调色。
 */
public final class FeedbackKit {

    /** 同文案去重窗口：连点按钮不叠 Toash。 */
    private static final long DEDUPE_MS = 1200L;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static String lastToast;
    private static long lastToastAt;

    private FeedbackKit() {
    }

    /** 唯一轻提示入口。 */
    public static void toast(final Context ctx, final CharSequence msg) {
        if (ctx == null || msg == null) {
            return;
        }
        final String text = msg.toString();
        if (text.trim().length() == 0) {
            return;
        }
        final Context app = ctx.getApplicationContext() != null
                ? ctx.getApplicationContext() : ctx;
        final Runnable show = new Runnable() {
            @Override
            public void run() {
                try {
                    final long now = SystemClock.uptimeMillis();
                    if (text.equals(lastToast) && now - lastToastAt < DEDUPE_MS) {
                        return;
                    }
                    lastToast = text;
                    lastToastAt = now;
                    Toast.makeText(app, text,
                            text.length() > 28 ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT).show();
                } catch (Throwable ignored) {
                }
            }
        };
        if (Looper.myLooper() == Looper.getMainLooper()) {
            show.run();
        } else {
            MAIN.post(show);
        }
    }

    public static void toast(Context ctx, int resId) {
        if (ctx == null) {
            return;
        }
        try {
            toast(ctx, ctx.getText(resId));
        } catch (Throwable ignored) {
        }
    }

    /** 确认对话：{@code onOk} 在点主按钮后于主线程执行。 */
    public static void confirm(final Activity act, String title, String message,
            String confirmLabel, final Runnable onOk) {
        if (act == null || act.isFinishing()) {
            return;
        }
        try {
            final AlertDialog dlg = new AlertDialog.Builder(act)
                    .setTitle(title == null ? "" : title)
                    .setMessage(message == null ? "" : message)
                    .setPositiveButton(confirmLabel == null || confirmLabel.length() == 0 ? "确定" : confirmLabel,
                            (d, w) -> {
                                if (onOk != null) {
                                    try {
                                        onOk.run();
                                    } catch (Throwable t) {
                                        AppLog.e("FeedbackKit", "confirm callback", t);
                                        toast(act, "操作失败：" + t.getClass().getSimpleName());
                                    }
                                }
                            })
                    .setNegativeButton("取消", null)
                    .create();
            dlg.show();
            MwViews.styleDialog(dlg);
        } catch (Throwable t) {
            AppLog.e("FeedbackKit", "confirm", t);
            toast(act, "弹窗失败：" + t.getClass().getSimpleName());
        }
    }

    /** 告知对话（单按钮）。 */
    public static void alert(Activity act, String title, String message) {
        alert(act, title, message, null, null);
    }

    /** 告知对话，可带关闭后的回调。 */
    public static void alert(final Activity act, String title, String message,
            String okLabel, final Runnable onDismiss) {
        if (act == null || act.isFinishing()) {
            return;
        }
        try {
            final AlertDialog dlg = new AlertDialog.Builder(act)
                    .setTitle(title == null ? "" : title)
                    .setMessage(message == null ? "" : message)
                    .setPositiveButton(okLabel == null || okLabel.length() == 0 ? "知道了" : okLabel,
                            (d, w) -> {
                                if (onDismiss != null) {
                                    try {
                                        onDismiss.run();
                                    } catch (Throwable t) {
                                        AppLog.e("FeedbackKit", "alert callback", t);
                                    }
                                }
                            })
                    .create();
            dlg.show();
            MwViews.styleDialog(dlg);
        } catch (Throwable t) {
            AppLog.e("FeedbackKit", "alert", t);
            toast(act, "弹窗失败：" + t.getClass().getSimpleName());
        }
    }

    /** 单选列表对话。 */
    public interface OnPick {
        void picked(int index);
    }

    public static void choose(final Activity act, String title, final String[] items, final OnPick pick) {
        if (act == null || act.isFinishing() || items == null || items.length == 0) {
            return;
        }
        try {
            final AlertDialog dlg = new AlertDialog.Builder(act)
                    .setTitle(title == null ? "" : title)
                    .setItems(items, (d, which) -> {
                        if (pick != null) {
                            try {
                                pick.picked(which);
                            } catch (Throwable t) {
                                AppLog.e("FeedbackKit", "choose callback", t);
                            }
                        }
                    })
                    .setNegativeButton("取消", null)
                    .create();
            dlg.show();
            MwViews.styleDialog(dlg);
        } catch (Throwable t) {
            AppLog.e("FeedbackKit", "choose", t);
            toast(act, "弹窗失败：" + t.getClass().getSimpleName());
        }
    }

    /** 统一复制（带提示）。 */
    public static void copy(Activity act, String label, String text) {
        ShareKit.copy(act, label, text);
    }

    /** 统一纯文本分享。 */
    public static boolean shareText(Activity act, String subject, String text) {
        return ShareKit.shareText(act, "分享", subject, text);
    }
}
