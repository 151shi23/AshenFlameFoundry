package com.mineways.jobs;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;

import com.mineways.AppLog;

import java.util.List;

/**
 * 任务中心的通知层：
 * <ul>
 *   <li>进行中：一条合并的常驻进度通知（低优先级、不响、不进角标），由 {@link JobService} 作为前台通知持有；</li>
 *   <li>结果：完成 / 失败各发一条可点开的通知（默认优先级）；取消不打扰。</li>
 * </ul>
 * 进度类刷新合并 250ms 一次，避免通知栏被高频 notify 刷屏。
 */
final class JobNotify {

    private static final String TAG = "JobCenter";

    static final String CH_PROGRESS = "job_center_progress";
    static final String CH_DONE = "job_center_done";
    static final int ID_PROGRESS = 52601;
    static final int ID_DONE = 52602;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static boolean pending;
    private static Context app;

    private static final Runnable REFRESH_RUN = new Runnable() {
        @Override
        public void run() {
            pending = false;
            Context c = app;
            if (c == null) {
                return;
            }
            try {
                refresh(c);
            } catch (Throwable t) {
                AppLog.e(TAG, "任务通知刷新失败", t);
            }
        }
    };

    private JobNotify() {
    }

    static void onCreate(Context c) {
        ensureChannels(c);
    }

    static void ensureChannels(Context c) {
        if (c == null) {
            return;
        }
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) {
                return;
            }
            NotificationChannel p = new NotificationChannel(CH_PROGRESS, "任务进度",
                    NotificationManager.IMPORTANCE_LOW);
            p.setShowBadge(false);
            p.setSound(null, null);
            p.enableVibration(false);
            nm.createNotificationChannel(p);
            NotificationChannel d = new NotificationChannel(CH_DONE, "任务结果",
                    NotificationManager.IMPORTANCE_DEFAULT);
            d.setShowBadge(true);
            nm.createNotificationChannel(d);
        } catch (Throwable t) {
            AppLog.e(TAG, "任务通知渠道创建失败", t);
        }
    }

    /** 任务状态有任何变化时调用（任意线程）。 */
    static void onJobsChanged(Context c) {
        if (c == null) {
            return;
        }
        app = c.getApplicationContext();
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                if (pending) {
                    return;
                }
                pending = true;
                MAIN.postDelayed(REFRESH_RUN, 250L);
            }
        });
    }

    private static NotificationManager nm(Context c) {
        return (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    private static PendingIntent openCenter(Context ctx, int req) {
        Intent open = new Intent(ctx, JobCenterActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(ctx, req, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** 按当前任务状态刷新：决定是否拉前台服务、更新或撤掉常驻进度通知。 */
    private static void refresh(Context ctx) {
        if (!JobFlags.on()) {
            cancelProgress(ctx);
            JobService.stop(ctx);
            return;
        }
        int running = 0;
        int queued = 0;
        for (Job j : JobCenter.list()) {
            if (Job.RUNNING.equals(j.state)) {
                running++;
            } else if (Job.QUEUED.equals(j.state)) {
                queued++;
            }
        }
        if (running + queued == 0) {
            cancelProgress(ctx);
            JobService.stop(ctx);
            return;
        }
        ensureChannels(ctx);
        if (JobFlags.foreground()) {
            if (!JobService.isRunning()) {
                JobService.start(ctx);
            }
            NotificationManager m = nm(ctx);
            if (m != null) {
                try {
                    m.notify(ID_PROGRESS, buildProgress(ctx));
                } catch (Throwable t) {
                    AppLog.e(TAG, "任务进度通知更新失败", t);
                }
            }
        } else {
            // 云控关了前台保活：仍给一条普通进度通知，但不拉服务
            NotificationManager m = nm(ctx);
            if (m != null) {
                try {
                    m.notify(ID_PROGRESS, buildProgress(ctx));
                } catch (Throwable t) {
                    AppLog.e(TAG, "任务进度通知更新失败", t);
                }
            }
        }
    }

    /** 常驻进度通知：标题说明状态，正文是当前任务标题 + 阶段，带确定/不确定进度条。 */
    static Notification buildProgress(Context ctx) {
        int running = 0;
        int queued = 0;
        Job cur = null;
        for (Job j : JobCenter.list()) {
            if (Job.RUNNING.equals(j.state)) {
                running++;
                if (cur == null) {
                    cur = j;
                }
            } else if (Job.QUEUED.equals(j.state)) {
                queued++;
            }
        }
        String title;
        String text;
        boolean indeterminate;
        int pct = 0;
        if (cur != null) {
            title = running > 1 ? "任务中心 · " + running + " 个进行中" : "任务中心 · 进行中";
            String msg = TextUtils.isEmpty(cur.message) ? "" : " · " + cur.message;
            text = cur.title + msg;
            pct = cur.percent();
            indeterminate = pct < 0;
        } else {
            title = "任务中心 · 排队中";
            text = queued + " 个任务等待执行";
            indeterminate = true;
        }
        Notification.Builder b = new Notification.Builder(ctx, CH_PROGRESS)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(openCenter(ctx, 1))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setPriority(Notification.PRIORITY_LOW)
                .setCategory(Notification.CATEGORY_PROGRESS);
        if (!indeterminate) {
            b.setProgress(100, Math.max(0, Math.min(100, pct)), false);
        } else {
            b.setProgress(0, 0, true);
        }
        if (queued > 0) {
            b.setSubText(queued + " 个排队");
        }
        return b.build();
    }

    private static void cancelProgress(Context ctx) {
        try {
            NotificationManager m = nm(ctx);
            if (m != null) {
                m.cancel(ID_PROGRESS);
            }
        } catch (Throwable ignored) {
        }
    }

    /** 完成 / 失败通知（取消不打扰）。 */
    static void announce(Context ctx, Job job) {
        if (ctx == null || job == null || !JobFlags.on()) {
            return;
        }
        final boolean done = Job.DONE.equals(job.state);
        if (!done && !Job.FAILED.equals(job.state)) {
            return;
        }
        try {
            ensureChannels(ctx);
            NotificationManager m = nm(ctx);
            if (m == null) {
                return;
            }
            String title = (done ? "任务完成：" : "任务失败：") + job.title;
            String text = job.message;
            if (done && !TextUtils.isEmpty(job.result)) {
                text = job.result;
            }
            if (TextUtils.isEmpty(text)) {
                text = done ? "已生成产物" : "未提供错误信息";
            }
            Notification n = new Notification.Builder(ctx, CH_DONE)
                    .setSmallIcon(done
                            ? android.R.drawable.stat_sys_download_done
                            : android.R.drawable.stat_notify_error)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setStyle(new Notification.BigTextStyle().bigText(text))
                    .setContentIntent(openCenter(ctx, 2))
                    .setAutoCancel(true)
                    .setWhen(System.currentTimeMillis())
                    .setShowWhen(true)
                    .build();
            m.notify(ID_DONE, n);
        } catch (Throwable t) {
            AppLog.e(TAG, "任务结果通知发送失败", t);
        }
    }
}
