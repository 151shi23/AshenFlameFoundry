package com.mineways.music;

import android.util.Log;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

/**
 * 母带-V 诊断日志（进程内环形缓冲，最近 60 行，带时间戳）。
 *
 * <p>同时写 logcat（tag=MasterTape）和内存环；用户长按音效抽屉里的母带卡片
 * 即可把最近日志复制到剪贴板发给开发者——不需要 adb。
 */
public final class MasterTapeLog {

    private static final String TAG = "MasterTape";
    private static final int CAP = 120;
    private static final ArrayDeque<String> LINES = new ArrayDeque<>();
    private static final SimpleDateFormat FMT =
            new SimpleDateFormat("MM-dd HH:mm:ss", Locale.ROOT);

    private MasterTapeLog() {
    }

    public static synchronized void log(String msg) {
        try {
            Log.w(TAG, msg);
        } catch (Throwable ignored) {
        }
        LINES.addLast(FMT.format(new Date()) + " " + msg);
        while (LINES.size() > CAP) {
            LINES.removeFirst();
        }
    }

    public static synchronized void log(String msg, Throwable t) {
        log(msg + " → " + t.getClass().getSimpleName() + ": " + t.getMessage());
    }

    public static synchronized String dump() {
        StringBuilder sb = new StringBuilder("母带-V 诊断日志（最近 ")
                .append(LINES.size()).append(" 条）\n");
        if (LINES.isEmpty()) {
            sb.append("(暂无记录：先播放一首歌并开启母带-V)\n");
        }
        for (String s : LINES) {
            sb.append(s).append('\n');
        }
        return sb.toString();
    }
}
