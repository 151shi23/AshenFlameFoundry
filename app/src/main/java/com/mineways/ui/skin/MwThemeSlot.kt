package com.mineways.ui.skin

import android.content.Context

/**
 * 主题存档槽（3 套）。
 *
 * <p>为什么复用 [MwSkin.exportCode] 而不是另造一套 JSON：主题码已经带 base64 + CRC32
 * 校验、已经做过未知键过滤、已经能跨版本容错（缺项回落出厂）。再写一套序列化，
 * 两边的兼容策略迟早会漂移，最后就是"导出的码能读、存档的读不回来"。
 *
 * <p>存储用独立的 SharedPreferences，不塞进 `MwSkin` 的主题偏好里 —— 主题本体是
 * "当前生效的一份"，存档是"备用的三份"，生命周期完全不同，混在一起清主题时会误删存档。
 */
object MwThemeSlot {

    const val COUNT = 3

    private const val PREF = "mw_skin_slots"
    private const val KEY_CODE = "code_"
    private const val KEY_NAME = "name_"
    private const val KEY_TIME = "time_"

    private fun sp(c: Context) = c.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    private fun ok(i: Int): Boolean = i in 0 until COUNT

    fun has(c: Context, i: Int): Boolean = ok(i) && code(c, i).isNotEmpty()

    fun code(c: Context, i: Int): String =
            if (ok(i)) sp(c).getString(KEY_CODE + i, "").orEmpty() else ""

    fun name(c: Context, i: Int): String =
            if (ok(i)) sp(c).getString(KEY_NAME + i, "").orEmpty() else ""

    fun time(c: Context, i: Int): Long =
            if (ok(i)) sp(c).getLong(KEY_TIME + i, 0L) else 0L

    /** 存一套。返回 false 只在槽号越界时发生。 */
    fun save(c: Context, i: Int, theme: MwTheme, label: String): Boolean {
        if (!ok(i)) {
            return false
        }
        sp(c).edit()
                .putString(KEY_CODE + i, MwSkin.exportCode(theme))
                .putString(KEY_NAME + i, label.take(24))
                .putLong(KEY_TIME + i, System.currentTimeMillis())
                .apply()
        return true
    }

    /** 读一套；码坏了或槽是空的都返回 null。 */
    fun load(c: Context, i: Int): MwTheme? {
        val raw = code(c, i)
        if (raw.isEmpty()) {
            return null
        }
        return MwSkin.importCode(raw)
    }

    fun rename(c: Context, i: Int, label: String) {
        if (!ok(i) || !has(c, i)) {
            return
        }
        sp(c).edit().putString(KEY_NAME + i, label.take(24)).apply()
    }

    fun clear(c: Context, i: Int) {
        if (!ok(i)) {
            return
        }
        sp(c).edit()
                .remove(KEY_CODE + i)
                .remove(KEY_NAME + i)
                .remove(KEY_TIME + i)
                .apply()
    }

    /** 槽的默认名：空槽给"空槽 1"，有内容就用存的时候起的名字。 */
    fun label(c: Context, i: Int): String {
        val n = name(c, i)
        return if (n.isNotEmpty()) n else "空槽 " + (i + 1)
    }

    /** 「11-27 20:41」这种短时间戳，给槽位副标题用。 */
    fun timeText(c: Context, i: Int): String {
        val t = time(c, i)
        if (t <= 0L) {
            return ""
        }
        val f = java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault())
        return f.format(java.util.Date(t))
    }
}
