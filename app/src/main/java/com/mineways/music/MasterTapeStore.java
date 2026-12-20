package com.mineways.music;

import android.content.Context;

/**
 * 「卤蛋臻享母带-V」开关的持久化。
 *
 * <p>刻意独立一个 SharedPreferences 文件、绝不写 {@code mw_audio_fx}：
 * 母带开启期间系统音效链被完全接管，关闭后 AudioFx 按原值自动重挂，
 * 「恢复用户之前的音效设置」靠的就是 mw_audio_fx 从未被改动。
 */
public final class MasterTapeStore {

    private static final String SP = "mw_mastertape";
    public static final String K_ON = "mastertape_on";

    private MasterTapeStore() {
    }

    public static boolean enabled(Context c) {
        try {
            return c.getSharedPreferences(SP, Context.MODE_PRIVATE)
                    .getBoolean(K_ON, false);
        } catch (Throwable t) {
            return false;
        }
    }

    public static void setEnabled(Context c, boolean on) {
        try {
            c.getSharedPreferences(SP, Context.MODE_PRIVATE)
                    .edit().putBoolean(K_ON, on).apply();
        } catch (Throwable ignored) {
        }
    }
}
