package com.mineways.magicloader;

import android.content.Context;
import android.util.Log;

/**
 * 在 {@code :game} 进程里自动巡检线程状态。
 *
 * <p>为什么必须在这里做：{@link Thread#getAllStackTraces()} 只看得到<strong>本进程</strong>的线程，
 * 而真正卡住的是 Bedrock 的 C++ 世界（{@code android_main}、{@code Minecraft Main}）。
 * 诊断页跑在主进程 {@code com.mineways}，那边抓线程栈只会抓到自己的空壳，
 * 一文不值。所以必须由游戏进程自己定时抓、落盘，诊断页只负责读文件。
 *
 * <p>采集节奏：首帧 +20s（此时引擎刚把图形上下文拿到、网络刚起来），之后每 25s 一轮，
 * 覆盖写同一份文件。这样无论用户什么时候打开诊断页，看到的都是<strong>最近一次</strong>
 * 的真实线程状态，而不是一份过期快照。
 *
 * <p>开销：一轮是遍历几十个 Thread + 读几十个 {@code /proc} 小文件，实测量级是毫秒，
 * 放在单独的低优先级 daemon 线程里，对帧率没有可见影响。
 */
public final class XalWatch {

    private static final String TAG = "MwXalWatch";
    private static volatile boolean started = false;

    private XalWatch() {
    }

    /** 幂等：重复调用只会启动一次。 */
    public static void start(Context context) {
        if (started) return;
        started = true;
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(20000L);
                } catch (InterruptedException ignored) {
                }
                int round = 0;
                while (true) {
                    try {
                        round++;
                        String dump = ThreadDump.capture();
                        Log.i(TAG, "第 " + round + " 轮线程巡检完成，长度 " + dump.length());
                    } catch (Throwable t) {
                        Log.w(TAG, "线程巡检失败", t);
                    }
                    try {
                        // 原生日志必须由 :game 自己抓（--pid），主进程抓会掺进一堆历史崩溃。
                        // 放在线程快照之后，保证两份证据的时间点接近。
                        String nativeText = NativeLog.captureSelf();
                        Log.i(TAG, "第 " + round + " 轮原生日志抓取完成，长度 "
                                + (nativeText == null ? -1 : nativeText.length()));
                    } catch (Throwable t) {
                        Log.w(TAG, "原生日志抓取失败", t);
                    }
                    try {
                        Thread.sleep(25000L);
                    } catch (InterruptedException ignored) {
                    }
                }
            }
        }, "MwXalWatch");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
        Log.i(TAG, "线程巡检已启动（首帧 +20s，之后每 25s 一轮）");
        XalHttpLog.trace("线程巡检已启动：:game 进程将每 25s 落一份线程快照");
    }
}
