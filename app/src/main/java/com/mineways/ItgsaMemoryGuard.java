package com.mineways;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Parcel;

import com.mineways.plaza.PlazaImages;

/**
 * 金标联盟（ITGSA）「公平运行内存机制」适配。
 *
 * <p>系统在内存紧张时按以下顺序发广播：
 * <ul>
 *   <li>{@code itgsa.intent.action.TRIM} —— 通知应用主动释放可重建的内存（图片缓存、转场截图等）；</li>
 *   <li>{@code itgsa.intent.action.KILL} —— 通知应用保存现场，3 秒内必须回调，否则按未处理统计。</li>
 * </ul>
 * 两种广播都通过 {@code common} Bundle 携带 {@code notifyType / notifyId / reason / callback}，
 * 通过 {@code extra} Bundle 携带 {@code heapAlloc / heapCapacity / pss / pssLimit}。
 * 收到后必须用 {@code callback} 的 {@code transact(FIRST_CALL_TRANSACTION)} 回写
 * {@code notifyType、notifyId、result、extra("reply")}，否则系统会认为应用未适配。
 *
 * <p>本类只做「可重建资源」的释放：内存图片缓存与转场截图。业务数据一直是实时落盘的，
 * 不在这里做写盘，避免在内存预警回调里做重 IO 拖慢 3 秒时限。
 */
public final class ItgsaMemoryGuard {

    private static final String TAG = "ItgsaMem";

    private static final String ACTION_TRIM = "itgsa.intent.action.TRIM";
    private static final String ACTION_KILL = "itgsa.intent.action.KILL";

    /** 1000 = 物理内存预警；2000 = Java 堆预警。 */
    private static final int TYPE_PHYSICAL = 1000;
    private static final int TYPE_JAVA_HEAP = 2000;

    /** 0 = 已正确处理；1 = 未处理。 */
    private static final int RESULT_HANDLED = 0;

    private static volatile boolean installed;

    private static HandlerThread thread;
    private static BroadcastReceiver receiver;

    private ItgsaMemoryGuard() {
    }

    /** 在 Application.onCreate 里调用一次（幂等）。 */
    public static void install(Context context) {
        if (context == null || installed) {
            return;
        }
        final Context app = context.getApplicationContext();
        if (app == null) {
            return;
        }
        synchronized (ItgsaMemoryGuard.class) {
            if (installed) {
                return;
            }
            try {
                // 广播在主线程处理会卡住界面，统一放到独立线程
                thread = new HandlerThread("itgsa-mem");
                thread.start();
                Handler handler = new Handler(thread.getLooper());
                receiver = new Receiver();
                IntentFilter filter = new IntentFilter();
                filter.addAction(ACTION_TRIM);
                filter.addAction(ACTION_KILL);
                if (Build.VERSION.SDK_INT >= 33) {
                    // 广播来自系统进程，必须显式声明为可接收外部广播
                    app.registerReceiver(receiver, filter, null, handler, Context.RECEIVER_EXPORTED);
                } else {
                    app.registerReceiver(receiver, filter, null, handler);
                }
                installed = true;
                AppLog.i(TAG, "ITGSA 公平运行内存机制已注册");
            } catch (Throwable t) {
                installed = false;
                AppLog.e(TAG, "ITGSA 注册失败", t);
            }
        }
    }

    private static final class Receiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            try {
                final String action = intent.getAction();
                Bundle common = intent.getBundleExtra("common");
                if (common == null) {
                    common = intent.getExtras();
                }
                final Bundle extra = intent.getBundleExtra("extra");

                final int notifyType = common == null ? 0 : common.getInt("notifyType", 0);
                final int notifyId = common == null ? 0 : common.getInt("notifyId", 0);
                final String reason = common == null ? "" : String.valueOf(common.getString("reason"));
                final IBinder callback = common == null ? null : common.getBinder("callback");

                long pss = 0;
                long pssLimit = 0;
                if (extra != null) {
                    // 官方定义：extra 里的内存数值都是 int，单位 KB
                    pss = extra.getInt("pss", 0);
                    pssLimit = extra.getInt("pssLimit", 0);
                }

                final boolean kill = ACTION_KILL.equals(action);
                AppLog.i(TAG, (kill ? "KILL" : "TRIM")
                        + " type=" + typeName(notifyType)
                        + " id=" + notifyId
                        + " reason=" + reason
                        + " pss=" + pss + "KB/" + pssLimit + "KB");

                // 先把可重建的图片内存让出去，再回调，保证 3 秒内完成
                releaseMemory(kill ? "KILL" : "TRIM");

                // 回调必须在 3 秒内发出：result=0 表示已正确处理
                reply(callback, notifyType, notifyId, "released");
            } catch (Throwable t) {
                AppLog.e(TAG, "处理 ITGSA 广播失败", t);
            }
        }
    }

    /** 释放内存缓存与转场截图；这些内容都能随时重建。 */
    private static void releaseMemory(String why) {
        long before = usedHeap();
        try {
            PlazaImages.clearMemory();
        } catch (Throwable ignored) {
        }
        try {
            AvatarLoader.clearMemory();
        } catch (Throwable ignored) {
        }
        try {
            com.mineways.ui.MwSharedView.releaseMemory();
        } catch (Throwable ignored) {
        }
        long after = usedHeap();
        AppLog.i(TAG, why + " 释放完成 heap=" + (before / 1024) + "KB→" + (after / 1024) + "KB");
    }

    /**
     * 按官方协议回写处理结果。
     *
     * <p>data 依次写入 notifyType、notifyId、result，再写入一个只含 "reply" 的 Bundle。
     */
    private static void reply(IBinder callback, int notifyType, int notifyId, String note) {
        if (callback == null) {
            return;
        }
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInt(notifyType);
            data.writeInt(notifyId);
            data.writeInt(RESULT_HANDLED);
            Bundle bundle = new Bundle();
            bundle.putString("reply", note);
            data.writeBundle(bundle);
            callback.transact(IBinder.FIRST_CALL_TRANSACTION, data, reply, IBinder.FLAG_ONEWAY);
            reply.readException();
        } catch (Throwable t) {
            AppLog.e(TAG, "ITGSA 回调失败", t);
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    private static String typeName(int type) {
        if (type == TYPE_PHYSICAL) {
            return "物理内存";
        }
        if (type == TYPE_JAVA_HEAP) {
            return "Java堆";
        }
        return String.valueOf(type);
    }

    private static long usedHeap() {
        Runtime rt = Runtime.getRuntime();
        return rt.totalMemory() - rt.freeMemory();
    }
}
