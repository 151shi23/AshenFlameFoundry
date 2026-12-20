package com.mineways.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.shapes.RoundedRectangle
import com.kyant.shapes.RoundedCornerStyle
import com.mineways.plugin.PluginExt
import com.mineways.plugin.PluginIcons
import com.mineways.plugin.PluginServices
import com.mineways.plugin.PluginSettings
import org.json.JSONArray
import org.json.JSONObject

/**
 * 插件声明式组件：让插件在 Compose 页面（首页 / 关于 / 年度总结 / 设置 / 插件中心）里「加东西」。
 *
 * <p>为什么是声明式：Compose 页面没有原生 View 树可遍历，插件不能直接塞 View；宿主在页面里
 * 预埋若干语义插槽（{@code slot:home.header} 等），插件往点里登记条目（清单
 * {@code contributes.slots} 或脚本 {@code AFF.provide}），条目带一个组件 JSON，由这里用原生
 * Compose 渲染 —— 不把任意代码塞进主线程 UI，也能跟随主题与深浅色。
 *
 * <p><b>组件 JSON 写法</b>（单对象或数组；缺省按 card 渲染）：
 * <pre>
 * { "type": "card", "title": "标题", "desc": "说明", "icon": "icons/a.svg",
 *   "action": "url:https://…", "children": [ { "type": "button", "label": "点我", "action": "service:my.x" } ] }
 * { "type": "text", "text": "一段文字", "size": 13, "color": "#FF3366", "bold": false }
 * { "type": "button", "label": "按钮", "primary": true, "action": "url:…|service:…|open:<pluginId>[/<page>]" }
 * { "type": "row", "children": [ … ] }
 * { "type": "image", "src": "icons/banner.png", "height": 96 }
 * { "type": "progress", "value": 0.6, "label": "进度" }
 * { "type": "switch", "key": "glow", "label": "开关", "default": true }
 * { "type": "spacer", "height": 8 }
 * </pre>
 */
@Composable
fun PluginSlotList(
    host: MwUiHost,
    spec: MwTokens.Spec,
    page: String,
    point: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val raw = remember(page, point, MwTokens.themeStamp) {
        try {
            host.pluginSlot(page, point)
        } catch (t: Throwable) {
            "[]"
        }
    }
    val entries = remember(raw) { parseEntries(raw) }
    if (entries.isEmpty()) return
    val tier = MwDevice.tier(context)
    Column(modifier.fillMaxWidth()) {
        for (e in entries) {
            PluginSlotEntry(host, spec, tier, e, page)
            Spacer(Modifier.height(10.dp))
        }
    }
}

private class SlotEntry(
    val id: String,
    val title: String,
    val desc: String,
    val pluginId: String,
    val action: String,
    val url: String,
    val json: String,
    val icon: String,
)

private fun parseEntries(raw: String): List<SlotEntry> {
    val out = ArrayList<SlotEntry>()
    try {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                SlotEntry(
                    id = o.optString("id", ""),
                    title = o.optString("title", ""),
                    desc = o.optString("desc", ""),
                    pluginId = o.optString("pluginId", ""),
                    action = o.optString("action", ""),
                    url = o.optString("url", ""),
                    json = o.optString("json", ""),
                    icon = o.optString("icon", ""),
                )
            )
        }
    } catch (t: Throwable) {
    }
    return out
}

@Composable
private fun PluginSlotEntry(
    host: MwUiHost?,
    spec: MwTokens.Spec,
    tier: MwTier,
    e: SlotEntry,
    page: String,
    actCb: ((String, String?) -> Unit)? = null,
) {
    fun act(spec2: String, args: String?) {
        if (actCb != null) actCb(spec2, args)
        else host?.pluginAction(spec2, args)
    }
    val context = LocalContext.current
    val comps = remember(e.json) { parseComponents(e.json) }
    val clickSpec = when {
        e.action == "component" || e.action.isEmpty() -> ""
        e.action == "open:page" -> "open:${e.pluginId}"
        else -> e.action
    }
    val fallbackAction = when {
        e.url.isNotEmpty() -> "url:${e.url}"
        clickSpec.isNotEmpty() -> clickSpec
        else -> ""
    }
    // 用页面本身的玻璃面板承接，观感与首页卡片一致
    Column(Modifier.fillMaxWidth()) {
        if (comps.isEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedRectangle(spec.radius, RoundedCornerStyle.Continuous))
                    .background(MwTokens.surface.copy(alpha = 0.72f))
                    .border(1.dp, MwTokens.hairline, RoundedRectangle(spec.radius, RoundedCornerStyle.Continuous))
                    .then(if (fallbackAction.isNotEmpty()) Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { act(fallbackAction, null) } else Modifier)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val bmp = remember(e.icon, MwTokens.themeStamp) { loadIconBitmap(context, e.icon) }
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(spec.accent),
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Column(Modifier.weight(1f)) {
                    if (e.title.isNotEmpty()) {
                        BasicText(e.title, style = MwType.body.copy(
                            fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            color = MwTokens.ink))
                    }
                    if (e.desc.isNotEmpty()) {
                        BasicText(e.desc, style = MwType.caption.copy(
                            fontSize = 11.5.sp, color = MwTokens.ink.copy(alpha = 0.62f)))
                    }
                }
                if (fallbackAction.isNotEmpty()) {
                    SlotButton("打开", false, spec.accent) {
                        act(fallbackAction, null)
                    }
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedRectangle(spec.radius, RoundedCornerStyle.Continuous))
                    .background(MwTokens.surface.copy(alpha = 0.72f))
                    .border(1.dp, MwTokens.hairline, RoundedRectangle(spec.radius, RoundedCornerStyle.Continuous))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                for (c in comps) {
                    RenderComponent(host, spec, c, page, e.pluginId, actCb)
                }
            }
        }
    }
}

@Composable
private fun RenderComponent(
    host: MwUiHost?,
    spec: MwTokens.Spec,
    c: JSONObject,
    page: String,
    pluginId: String,
    actCb: ((String, String?) -> Unit)? = null,
) {
    val context = LocalContext.current
    val type = c.optString("type", "card").lowercase()
    val ink = MwTokens.ink
    when (type) {
        "text" -> {
            val sz = c.optDouble("size", 13.0).toFloat().coerceIn(9f, 28f)
            val bold = c.optBoolean("bold", false)
            val col = parseColor(c.optString("color", ""), ink.copy(alpha = 0.86f))
            BasicText(
                c.optString("text", c.optString("title", "")),
                style = MwType.body.copy(
                    fontSize = sz.sp,
                    color = col,
                    fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
                ),
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            )
        }
        "button" -> {
            val label = c.optString("label", c.optString("text", "执行"))
            val primary = c.optBoolean("primary", false)
            val action = c.optString("action", c.optString("click", ""))
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                SlotButton(label, primary, spec.accent) {
                    if (action.isNotEmpty()) {
                        val args = c.optString("args", "")
                        if (actCb != null) actCb(action, args) else host?.pluginAction(action, args)
                    }
                }
            }
        }
        "row" -> {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val kids = c.optJSONArray("children")
                if (kids != null) {
                    for (i in 0 until kids.length()) {
                        val k = kids.optJSONObject(i) ?: continue
                        Box(Modifier.weight(1f)) {
                            RenderComponent(host, spec, k, page, pluginId, actCb)
                        }
                    }
                }
            }
        }
        "image" -> {
            val src = c.optString("src", "")
            val h = c.optDouble("height", 96.0).toFloat().coerceIn(24f, 320f).dp
            val bmp = remember(src, MwTokens.themeStamp) { loadIconBitmap(context, src) }
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(h).padding(vertical = 4.dp),
                )
            }
        }
        "progress" -> {
            val v = c.optDouble("value", 0.0).toFloat().coerceIn(0f, 1f)
            val label = c.optString("label", "")
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                if (label.isNotEmpty()) {
                    BasicText(label, style = MwType.caption.copy(fontSize = 11.5.sp,
                        color = ink.copy(alpha = 0.7f)))
                    Spacer(Modifier.height(4.dp))
                }
                Box(Modifier.fillMaxWidth().height(6.dp)
                    .clip(RoundedRectangle(3.dp, RoundedCornerStyle.Continuous))
                    .background(ink.copy(alpha = 0.12f))) {
                    Box(Modifier.fillMaxWidth(v).height(6.dp)
                        .background(spec.accent, RoundedRectangle(3.dp, RoundedCornerStyle.Continuous)))
                }
            }
        }
        "switch" -> {
            val key = c.optString("key", "")
            val label = c.optString("label", key)
            var checked by remember(key, MwTokens.themeStamp) {
                mutableStateOf(
                    if (key.isEmpty()) c.optBoolean("default", false)
                    else PluginSettings.getBool(context, pluginId, key, c.optBoolean("default", false))
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(label, style = MwType.body.copy(fontSize = 13.sp, color = ink),
                    modifier = Modifier.weight(1f))
                SlotToggle(checked, spec.accent) { on ->
                    checked = on
                    if (key.isNotEmpty()) PluginSettings.set(context, pluginId, key, if (on) "true" else "false")
                }
            }
        }
        "spacer" -> {
            Spacer(Modifier.height(c.optDouble("height", 8.0).toFloat().coerceIn(0f, 64f).dp))
        }
        else -> {
            // card（默认）：标题 + 说明 + 图标 + 子组件
            val title = c.optString("title", "")
            val desc = c.optString("desc", "")
            val icon = c.optString("icon", "")
            val action = c.optString("action", "")
            Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val bmp = remember(icon, MwTokens.themeStamp) { loadIconBitmap(context, icon) }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(spec.accent),
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        if (title.isNotEmpty()) {
                            BasicText(title, style = MwType.body.copy(fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold, color = ink))
                        }
                        if (desc.isNotEmpty()) {
                            BasicText(desc, style = MwType.caption.copy(fontSize = 11.5.sp,
                                color = ink.copy(alpha = 0.62f)))
                        }
                    }
                    if (action.isNotEmpty()) {
                        SlotButton("打开", false, spec.accent) {
                            if (actCb != null) actCb(action, null) else host?.pluginAction(action, null)
                        }
                    }
                }
                val kids = c.optJSONArray("children")
                if (kids != null) {
                    Spacer(Modifier.height(6.dp))
                    for (i in 0 until kids.length()) {
                        val k = kids.optJSONObject(i) ?: continue
                        RenderComponent(host, spec, k, page, pluginId, actCb)
                    }
                }
            }
        }
    }
}

@Composable
private fun SlotButton(label: String, primary: Boolean, accent: Color, onClick: () -> Unit) {
    val ink = MwTokens.ink
    Box(
        Modifier
            .clip(RoundedRectangle(100.dp, RoundedCornerStyle.Continuous))
            .background(if (primary) accent else ink.copy(alpha = 0.08f))
            .border(
                1.dp,
                if (primary) Color.Transparent else ink.copy(alpha = 0.16f),
                RoundedRectangle(100.dp, RoundedCornerStyle.Continuous),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            label,
            style = MwType.caption.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (primary) MwTokens.onColorFor(accent) else ink.copy(alpha = 0.86f),
            ),
        )
    }
}

@Composable
private fun SlotToggle(checked: Boolean, accent: Color, onChange: (Boolean) -> Unit) {
    val ink = MwTokens.ink
    Box(
        Modifier
            .size(44.dp, 26.dp)
            .clip(RoundedRectangle(13.dp, RoundedCornerStyle.Continuous))
            .background(if (checked) accent else ink.copy(alpha = 0.16f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onChange(!checked) },
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            Modifier.padding(horizontal = 3.dp).size(20.dp)
                .clip(RoundedRectangle(10.dp, RoundedCornerStyle.Continuous))
                .background(Color.White),
        )
    }
}

private fun parseComponents(json: String): List<JSONObject> {
    val out = ArrayList<JSONObject>()
    if (json.isNullOrBlank()) return out
    try {
        val t = json.trim()
        if (t.startsWith("[")) {
            val arr = JSONArray(t)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i)
                if (o != null) out.add(o)
            }
        } else if (t.startsWith("{")) {
            out.add(JSONObject(t))
        }
    } catch (t: Throwable) {
    }
    return out
}

private fun parseColor(s: String, def: Color): Color {
    if (s == null || s.isEmpty()) return def
    return try {
        Color(android.graphics.Color.parseColor(s))
    } catch (t: Throwable) {
        def
    }
}

private fun loadIconBitmap(context: android.content.Context, spec: String): Bitmap? {
    if (spec == null || spec.isEmpty()) return null
    return try {
        PluginIcons.bitmapFor(context, spec)
    } catch (t: Throwable) {
        null
    }
}

/**
 * 独立版插槽（不依赖 MwUiHost）：给年度总结、设置页等没有宿主桥的 Compose 页面用。
 * 直接读 PluginExt.entries，动作直接派发（url / service / open）。
 */
@Composable
fun PluginSlotRaw(
    spec: MwTokens.Spec,
    page: String,
    point: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val raw = remember(page, point, MwTokens.themeStamp) {
        try {
            val full = if (point.startsWith("slot:")) point else "slot:$point"
            val list = PluginExt.entries(context, full)
            val arr = JSONArray()
            var i = 0
            while (i < list.size) {
                val e = list.get(i)
                if (e != null) arr.put(e.toJson())
                i++
            }
            arr.toString()
        } catch (t: Throwable) {
            "[]"
        }
    }
    val entries = remember(raw) { parseEntries(raw) }
    if (entries.isEmpty()) return
    val tier = MwDevice.tier(context)
    Column(modifier.fillMaxWidth()) {
        for (e in entries) {
            PluginSlotEntry(null, spec, tier, e, page) { act, args ->
                runSlotAction(context, act, args)
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

/** 无宿主时的动作派发：url: 打开链接 / service: 调服务 / open: 打开插件页。 */
private fun runSlotAction(context: android.content.Context, act: String, args: String?) {
    try {
        if (act.isEmpty()) return
        when {
            act.startsWith("url:") -> {
                val i = android.content.Intent(android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse(act.substring(4)))
                i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(i)
            }
            act.startsWith("service:") -> {
                val r = PluginServices.call(context, act.substring(8), args ?: "")
                if (r != null && r.isNotEmpty()) {
                    android.widget.Toast.makeText(context, r, android.widget.Toast.LENGTH_SHORT).show()
                }
            }
            act.startsWith("open:") -> {
                val rest = act.substring(5)
                val bar = rest.indexOf('/')
                val pid = if (bar > 0) rest.substring(0, bar) else rest
                val pg = if (bar > 0) rest.substring(bar + 1) else null
                val i = android.content.Intent()
                i.setClassName(context, "com.mineways.plugin.PluginHostActivity")
                i.putExtra("plugin_id", pid)
                if (pg != null) i.putExtra("plugin_page", pg)
                i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(i)
            }
        }
    } catch (t: Throwable) {
    }
}
