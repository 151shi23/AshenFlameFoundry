package com.mineways.plugin;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 定时任务与开机重排程的广播接收器。 */
public class PluginScheduleReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(final Context context, Intent intent) {
        if (context == null) return;
        final Context app = context.getApplicationContext();
        String action = intent == null ? null : intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            PluginScheduler.rescheduleAll(app);
            return;
        }
        final String id = intent == null ? null : intent.getStringExtra(PluginScheduler.EXTRA_SCHED_ID);
        if (id == null || id.isEmpty()) return;
        final PendingResult pr = goAsync();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    PluginScheduler.fire(app, id);
                } finally {
                    try { pr.finish(); } catch (Throwable ignored) {}
                }
            }
        }, "plugin-sched").start();
    }
}
