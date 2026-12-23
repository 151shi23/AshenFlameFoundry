package com.mineways.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mineways.plugin.PluginUi
import com.mineways.ui.skin.MwSkin
import org.json.JSONArray
import org.json.JSONObject

/**
 * 组件样式钩子（Stage 2）：Compose 组件读取主题/插件在 `styles` 里声明的槽位覆盖。
 *
 * <p>数据源是 [PluginUi.styles]（已按启用状态 + 主题文件签名缓存）。CompositionLocal 由
 * 宿主在 Compose 根处注入一份快照；没注入的 ComposeView（插件页、独立 Activity）
 * 会退回到 [pluginStyle] 的按槽位直读，不会失效。</p>
 */
val LocalPluginStyles = compositionLocalOf<Map<String, JSONObject>> { emptyMap() }

/** 读取某个槽位的样式对象；没有配置返回 null。 */
@Composable
fun pluginStyle(slot: String): JSONObject? {
    val local = LocalPluginStyles.current[slot]
    if (local != null) return local
    val ctx = LocalContext.current
    val ver = MwSkin.version(ctx)
    return remember(ctx, ver, slot) { PluginUi.style(ctx, slot) }
}

fun JSONObject?.psHas(key: String): Boolean = this != null && has(key) && !isNull(key)

fun JSONObject?.psInt(key: String, def: Int): Int {
    if (this == null || !has(key) || isNull(key)) return def
    return try {
        val d = optDouble(key, Double.NaN)
        if (d.isNaN()) optString(key, "").trim().toDoubleOrNull()?.let { Math.round(it).toInt() } ?: def
        else Math.round(d).toInt()
    } catch (t: Throwable) {
        def
    }
}

fun JSONObject?.psFloat(key: String, def: Float): Float {
    if (this == null || !has(key) || isNull(key)) return def
    return try {
        optDouble(key, def.toDouble()).toFloat()
    } catch (t: Throwable) {
        def
    }
}

fun JSONObject?.psBool(key: String, def: Boolean): Boolean {
    if (this == null || !has(key) || isNull(key)) return def
    val v = opt(key)
    return when (v) {
        is Boolean -> v
        is Number -> v.toInt() != 0
        else -> {
            val s = v?.toString()?.trim()?.lowercase() ?: return def
            !(s == "0" || s == "false" || s == "off" || s == "no")
        }
    }
}

fun JSONObject?.psStr(key: String, def: String): String {
    if (this == null || !has(key) || isNull(key)) return def
    val v = optString(key, "")
    return if (v.isEmpty()) def else v
}

fun JSONObject?.psColor(key: String, def: Color): Color {
    if (this == null || !has(key) || isNull(key)) return def
    return try {
        val s = optString(key, "").trim()
        if (s.startsWith("#") && (s.length == 7 || s.length == 9)) {
            Color(android.graphics.Color.parseColor(s))
        } else def
    } catch (t: Throwable) {
        def
    }
}

fun JSONObject?.psDp(key: String, def: Dp): Dp =
    psInt(key, def.value.toInt()).coerceAtLeast(0).dp

/** remove 子键：true 表示该组件隐藏。 */
fun JSONObject?.psRemove(): Boolean = psBool("remove", false)

/** add 子键：受控的文本徽标列表（最多 3 个）。 */
fun JSONObject?.psAddTexts(): List<String> {
    if (this == null || !has("add") || isNull("add")) return emptyList()
    val out = ArrayList<String>()
    try {
        when (val add = opt("add")) {
            is JSONObject -> add.optString("text", "").trim().takeIf { it.isNotEmpty() }?.let { out.add(it) }
            is JSONArray -> {
                for (i in 0 until add.length()) {
                    if (out.size >= 3) break
                    val it = add.opt(i)
                    val t = if (it is JSONObject) it.optString("text", "").trim() else it?.toString()?.trim() ?: ""
                    if (t.isNotEmpty()) out.add(t)
                }
            }
            null -> {}
            else -> add.toString().trim().takeIf { it.isNotEmpty() }?.let { out.add(it) }
        }
    } catch (t: Throwable) {
    }
    return out
}

/** replace 子键：受控的文案/标题替换。 */
fun JSONObject?.psReplace(key: String, def: String): String {
    if (this == null || !has("replace") || isNull("replace")) return def
    return try {
        val rep = optJSONObject("replace") ?: return def
        val v = rep.optString(key, "")
        if (v.isNotEmpty()) v else rep.optString("text", "").ifEmpty { def }
    } catch (t: Throwable) {
        def
    }
}
