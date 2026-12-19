package com.mineways.jobs;

import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

import com.mineways.AppLog;

/**
 * 任务中心的前台服务：有任务在跑时把进程优先级提上来，并持有那条合并进度通知，
 * 切到别的应用后系统不会把正在干活的后台线程当普通缓存进程回收。
 *
 * <p>写法沿用 {@code GuardService} / {@code AstrBotService}（{@code dataSync} 类型）。
 * 任务跑完（{@link JobCenter#activeCount()} == 0）就 {@link #stopSelf()}，不留常驻。
 */
public class JobService extends Service {

    private static final String TAG = "JobCenter";
    private static final int NOTIFY_ID = JobNotify.ID_PROGRESS;

    private static volatile boolean alive;

    static boolean isRunning() {
        return alive;
    }

    static void start(Context c) {
        if (c == null) {
            return;
        }
        try {
            Intent it = new Intent(c, JobService.class);
            if (Build.VERSION.SDK_INT >= 26) {
                c.startForegroundService(it);
            } else {
                c.startService(it);
            }
        } catch (Throwable t) {
            AppLog.e(TAG, "任务前台服务拉不起来", t);
        }
    }

    static void stop(Context c) {
        if (c == null) {
            return;
        }
        try {
            c.stopService(new Intent(c, JobService.class));
        } catch (Throwable ignored) {
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        alive = true;
        JobNotify.onCreate(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // 必须先 startForeground 再判断要不要停：被 startForegroundService 拉起后 5 秒内不挂通知会 ANR
        startForegroundSafe(JobNotify.buildProgress(this));
        if (JobCenter.activeCount() == 0) {
            stopSelf();
            return START_NOT_STICKY;
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        alive = false;
        super.onDestroy();
    }

    private void startForegroundSafe(Notification n) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIFY_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
            } else {
                startForeground(NOTIFY_ID, n);
            }
        } catch (Throwable t) {
            AppLog.e(TAG, "任务前台通知挂不上", t);
        }
    }
}
