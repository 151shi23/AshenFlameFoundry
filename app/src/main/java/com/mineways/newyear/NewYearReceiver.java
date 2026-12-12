package com.mineways.newyear;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * 新年祝福的定时/开机接收器。
 *
 * <p>两种触发：① {@link NewYearGreeting#ACTION_FIRED} 精确闹钟到点；
 * ② 开机后重设闹钟（用户新年当天开机也能赶上）。真正的准点兜底靠 MainActivity.onResume。
 */
public class NewYearReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context ctx, Intent intent) {
        String a = intent == null ? null : intent.getAction();
        if (a == null) return;
        // 12-31 00:00：不打开 App 也把桌面图标换成 2027 版，然后把下一年的闹钟续上
        if (IconSwitch.ACTION_ICON.equals(a)) {
            IconSwitch.apply(ctx);
            IconSwitch.ensureAlarm(ctx);
            return;
        }
        if (NewYearGreeting.ACTION_FIRED.equals(a)
                || Intent.ACTION_BOOT_COMPLETED.equals(a)
                || "android.intent.action.LOCKED_BOOT_COMPLETED".equals(a)
                || Intent.ACTION_TIME_CHANGED.equals(a)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(a)) {
            IconSwitch.apply(ctx);
            IconSwitch.ensureAlarm(ctx);
            NewYearGreeting.onAlarm(ctx);
        }
    }
}
