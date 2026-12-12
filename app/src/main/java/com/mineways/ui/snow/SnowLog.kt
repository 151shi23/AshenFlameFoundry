package com.mineways.ui.snow

import com.mineways.AppLog

/**
 * 落雪统一日志出口。
 *
 * <p>雪层每帧都在跑，不能让一个坏堆/坏 surface 把 app.log 刷爆；同一个 key
 * 5 秒内只记一条。错误仍然写 AppLog.e（会进 last-error.txt 和完整诊断）。
 */
object SnowLog {

    private val last = HashMap<String, Long>()

    @Synchronized
    private fun allow(key: String, gapMs: Long): Boolean {
        val now = System.currentTimeMillis()
        val prev = last[key] ?: 0L
        if (now - prev < gapMs) {
            return false
        }
        last[key] = now
        return true
    }

    @JvmStatic
    fun e(key: String, msg: String, t: Throwable? = null) {
        if (allow("e:" + key, 5_000L)) {
            AppLog.e("snow", "[$key] $msg", t)
        }
    }

    @JvmStatic
    fun i(key: String, msg: String) {
        if (allow("i:" + key, 10_000L)) {
            AppLog.i("snow", "[$key] $msg")
        }
    }
}
