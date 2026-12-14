package com.mineways.ui

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mineways.stats.CreationLedger

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 创作足迹（年度报告）—— 四屏动态叙事。
 *
 * 设计上下文：
 *  - 受众：只有手机的 Minecraft 中国创作者，在「关于」里回看自己的创作历程。
 *  - 情绪：惊喜 + 分享欲，不是数据看板。
 *  - 调性：纯黑底 + 中性白光，数据像被白光逐个"点亮"。
 *  - 差异化：粒子是用户自己的创作碎片；所有高亮跟随云控 accent。
 *
 * 所有数字来自 CreationLedger.summary().core（只数成功做成了什么）。
 * 动效遵守 MwTokens.Spec.motion（reduced-motion 时立即呈现、粒子静止）。
 */
@Composable
fun MwReportScreen(context: Context, spec: MwTokens.Spec) {
    val data = remember { loadData(context) }
    val scroll = rememberScrollState()
    val motion = spec.motion

    Box(
        Modifier
            .fillMaxSize()
            .background(MwTokens.bg)
    ) {
        // 全局粒子层（最底，装饰，不拦截触摸）；随滚动做反向视差
        ReportParticles(
            accent = spec.accent, enabled = motion, count = 60,
            scrollProvider = { scroll.value.toFloat() }
        )

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = MwTokens.gutter)
        ) {
            Spacer(Modifier.height(28.dp))
            ScreenOne(data, spec)
            ScreenTwo(data, spec)
            ScreenActivity(data, spec)
            ScreenThree(data, spec)
            ScreenFour(data, spec)
            Spacer(Modifier.height(104.dp))
        }

        // 底部固定导出：保存长图 / 分享。长图由 reportBitmap 按当前数据重绘，
        // 不依赖截屏，滚动到哪都能导出完整一份。
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = MwTokens.gutter, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
        ) {
            ReportAction("保存长图", false, spec.accent) { exportReport(context, data, spec, false) }
            ReportAction("分享", true, spec.accent) { exportReport(context, data, spec, true) }
        }
    }
}

@Composable
private fun ReportAction(text: String, primary: Boolean, accent: Color, onClick: () -> Unit) {
    val secondaryBg = if (MwTokens.isDark) Color(0x26FFFFFF) else Color(0x140F172A)
    Box(
        Modifier
            .width(150.dp)
            .height(46.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(23.dp))
            .background(if (primary) accent else secondaryBg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (primary) MwTokens.onColorFor(accent) else MwTokens.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/** 从 assets/report/ 读图并缓存成 ImageBitmap（项目现成做法，不引第三方图片库）。 */
@Composable
private fun AssetImage(
    name: String,
    modifier: Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    colorFilter: ColorFilter? = null,
    contentDescription: String? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val bitmap = remember(name) {
        try {
            context.assets.open("report/$name").use { BitmapFactory.decodeStream(it) }
        } catch (t: Throwable) {
            null
        }?.asImageBitmap()
    }
    if (bitmap != null) {
        Image(bitmap, contentDescription, modifier, contentScale = contentScale, colorFilter = colorFilter)
    } else {
        Spacer(modifier)
    }
}

private class ReportData(
    val days: Long, val launches: Long,
    val core: Map<String, Int>, val firstTs: Long, val lastTs: Long,
    val estimated: Int, val loc: String,
    /** 每 3 小时一个桶，共 8 点（0/3/6/…/21），值为该时段的真实事件数。 */
    val hourly: IntArray,
    /** feature_use 累计停留毫秒（真实使用时长）。 */
    val usageMs: Long
)

private fun loadData(c: Context): ReportData {
    val s = CreationLedger.summary(c)
    val core = HashMap<String, Int>()
    s.optJSONObject("core")?.let { obj ->
        val it = obj.keys()
        while (it.hasNext()) {
            val k = it.next()
            core[k] = obj.optInt(k)
        }
    }
    val prefs = c.getSharedPreferences("aff_notice", Context.MODE_PRIVATE)
    val first = prefs.getLong("first_at", 0L)
    val launches = prefs.getInt("launches", 0).toLong()
    val firstTs = if (s.optLong("firstTs") > 0) s.optLong("firstTs") else first
    val days = if (firstTs > 0) (System.currentTimeMillis() - firstTs) / 86400000L + 1 else 1L

    // 每日活跃：按本地时区的小时分 8 桶（每 3 小时），并累计 feature_use 的停留时长。
    // 排除估算事件与 feature_open（打开不算"活跃"，只算真实干活/停留）。
    val hourly = IntArray(8)
    var usageMs = 0L
    val cal = java.util.Calendar.getInstance()
    try {
        val arr = CreationLedger.all(c)
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optInt("est") == 1) continue          // 历史估算不进活跃曲线
            val kind = o.optString("kind")
            val ts = o.optLong("ts")
            if (ts <= 0) continue
            cal.timeInMillis = ts
            val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
            if ("feature_use" == kind) {
                val detail = o.optString("detail")
                val ms = try { org.json.JSONObject(detail).optLong("ms") } catch (t: Throwable) { 0L }
                usageMs += ms
                hourly[hour / 3] += 1
            } else if (kind != "feature_open" && !kind.startsWith("summary:")
                    && kind != "error" && kind != "install") {
                hourly[hour / 3] += 1
            }
        }
    } catch (t: Throwable) {
    }
    return ReportData(
        days = days.coerceAtLeast(1), launches = launches.coerceAtLeast(0),
        core = core, firstTs = firstTs, lastTs = s.optLong("lastTs"),
        estimated = s.optInt("estimated"), loc = s.optString("loc"),
        hourly = hourly, usageMs = usageMs
    )
}

/** 屏1 开篇：相伴天数 + 打开次数。封面图在上，文字渐显。 */
@Composable
private fun ScreenOne(d: ReportData, spec: MwTokens.Spec) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (spec.motion) appear.animateTo(1f, tween(650, easing = QuartEase))
        else appear.snapTo(1f)
    }
    Column(
        Modifier
            .fillMaxWidth()
            .alpha(appear.value),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(240.dp)
                .clipToBounds()
        ) {
            AssetImage("cover.png", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            // signature：白光从底部升起扫过封面，化成粒子铺满后续屏
            ReportLightRise(spec.accent, spec.motion, Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(18.dp))
        Text("创作足迹", color = MwTokens.textPrimary, fontSize = 30.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        Text(
            "从你打开 AFF 的第一天起",
            color = MwTokens.textSecondary, fontSize = 13.sp
        )
        Spacer(Modifier.height(26.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            BigNumber(d.days.toInt(), "天相伴", spec.accent, spec.motion)
            BigNumber(d.launches.toInt(), "次打开", spec.accent, spec.motion)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            if (d.estimated > 0 && com.mineways.stats.ReportFlags.showEstimated())
                "早期数据由文件时间戳估算" else "数据来自本机，不上传",
            color = MwTokens.textTertiary, fontSize = 11.sp
        )
    }
}

@Composable
private fun BigNumber(value: Int, label: String, accent: Color, motion: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        CountUpText(value, accent, motion)
        Text(label, color = MwTokens.textSecondary, fontSize = 12.sp)
    }
}

/** 屏2 创造了什么：6 个核心数字 + 网格逐格点亮。 */
@Composable
private fun ScreenTwo(d: ReportData, spec: MwTokens.Spec) {
    Spacer(Modifier.height(48.dp))
    SectionTitle("你创造了什么", spec.motion)
    Spacer(Modifier.height(16.dp))
    val items = listOf(
        Triple("模型", d.core[CreationLedger.K_EXPORT_MODEL] ?: 0, "ic_export.png"),
        Triple("视频", d.core[CreationLedger.K_EXPORT_VIDEO] ?: 0, "ic_video.png"),
        Triple("AI 作品", d.core[CreationLedger.K_AI_GEN] ?: 0, "ic_ai.png"),
        Triple("资源", d.core[CreationLedger.K_PLAZA_DL] ?: 0, "ic_download.png"),
        Triple("分享", d.core[CreationLedger.K_SHARE] ?: 0, "ic_share.png"),
        Triple("AR 渲染", d.core[CreationLedger.K_AR_SHOT] ?: 0, "ic_camera.png")
    )
    // 背景网格（8×12 逐格点亮，lit 按有数据的比例）
    Box(Modifier.height(260.dp)) {
        ReportGridReveal(
            accent = spec.accent,
            lit = items.count { it.second > 0 } * 8,
            cols = 8, rows = 12,
            enabled = spec.motion,
            modifier = Modifier.fillMaxSize()
        )
    }
    Spacer(Modifier.height(20.dp))
    items.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            pair.forEach { (label, value, icon) ->
                StatCard(label, value, icon, spec.accent, spec.motion, Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun StatCard(
    label: String, value: Int, icon: String, accent: Color, motion: Boolean, modifier: Modifier
) {
    Row(
        modifier
            .background(MwTokens.surface, androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AssetImage(icon, Modifier.size(26.dp), colorFilter = ColorFilter.tint(accent))
        Spacer(Modifier.width(10.dp))
        Column {
            CountUpText(value, MwTokens.textPrimary, motion, fontSize = 22.sp)
            Text(label, color = MwTokens.textSecondary, fontSize = 11.sp)
        }
    }
}

/** 每日活跃：使用时长大数字 + 图例 + 每日活跃折线图（样式参考系统用量页）。 */
@Composable
private fun ScreenActivity(d: ReportData, spec: MwTokens.Spec) {
    Spacer(Modifier.height(48.dp))
    SectionTitle("每日活跃", spec.motion)
    Spacer(Modifier.height(14.dp))

    // 总时长 = feature_use 累计毫秒 → "X 时 Y 分"
    val totalMin = (d.usageMs / 60000L).toInt()
    val hours = totalMin / 60
    val mins = totalMin % 60
    Row(verticalAlignment = Alignment.CenterVertically) {
        CountUpText(hours, spec.accent, spec.motion, fontSize = 40.sp)
        Text("时", color = MwTokens.textSecondary, fontSize = 15.sp,
            modifier = Modifier.padding(start = 4.dp, end = 6.dp, top = 14.dp))
        CountUpText(mins, spec.accent, spec.motion, fontSize = 40.sp)
        Text("分", color = MwTokens.textSecondary, fontSize = 15.sp,
            modifier = Modifier.padding(start = 4.dp, top = 14.dp))
    }
    Spacer(Modifier.height(8.dp))
    // 图例：创作活跃（accent）/ 停留时长（白）
    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        LegendDot("创作活跃", spec.accent)
        LegendDot("停留时长", MwTokens.ink.copy(alpha = 0.55f))
    }
    Spacer(Modifier.height(10.dp))
    Box(Modifier
        .fillMaxWidth()
        .height(200.dp)
        .background(MwTokens.surface, androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
        .padding(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 8.dp)) {
        ReportDailyChart(d.hourly, spec.accent, spec.motion, Modifier.fillMaxSize())
    }
    Spacer(Modifier.height(6.dp))
    Text(
        "按本机真实事件统计 · 每 3 小时一格",
        color = MwTokens.textTertiary, fontSize = 10.sp,
        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
    )
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier
            .size(8.dp)
            .background(color, androidx.compose.foundation.shape.CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(label, color = MwTokens.textSecondary, fontSize = 11.sp)
    }
}

/** 屏3 创作 DNA：活跃天数格 + 环形光晕 + 创作身份。 */
@Composable
private fun ScreenThree(d: ReportData, spec: MwTokens.Spec) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Spacer(Modifier.height(48.dp))
    SectionTitle("你的创作 DNA", spec.motion)
    Spacer(Modifier.height(16.dp))
    // 活跃天数由账本真实事件聚合（核心数据口径）
    val activeDays = remember {
        val arr = CreationLedger.all(context)
        val days = HashSet<Long>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optInt("est") == 1) continue
            if (o.optString("kind") == "feature_open") continue
            days.add(o.optLong("ts") / 86400000L)
        }
        days.size
    }
    Box(Modifier.height(180.dp)) {
        ReportHalo(accent = spec.accent, enabled = spec.motion, modifier = Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(identity(d), color = spec.accent, fontSize = 22.sp, fontWeight = FontWeight.Medium)
            Text("创作身份", color = MwTokens.textSecondary, fontSize = 11.sp)
        }
    }
    Spacer(Modifier.height(10.dp))
    val region = if (com.mineways.stats.ReportFlags.showRegion()) d.loc else ""
    Text(
        if (region.isNotEmpty()) "活跃 $activeDays 天 · $region" else "活跃 $activeDays 天",
        color = MwTokens.textTertiary, fontSize = 11.sp,
        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
    )
}

private fun identity(d: ReportData): String {
    val c = d.core
    val video = c[CreationLedger.K_EXPORT_VIDEO] ?: 0
    val model = c[CreationLedger.K_EXPORT_MODEL] ?: 0
    val ai = c[CreationLedger.K_AI_GEN] ?: 0
    return when {
        video > model && video > ai -> "动画导演"
        ai > model && ai > video -> "AI 玩家"
        model > 0 -> "世界搬运工"
        else -> "探索者"
    }
}

/** 屏4 勋章墙：10 枚 icon 用 accent 染色，逐枚显现。 */
@Composable
private fun ScreenFour(d: ReportData, spec: MwTokens.Spec) {
    Spacer(Modifier.height(48.dp))
    SectionTitle("勋章墙", spec.motion)
    Spacer(Modifier.height(16.dp))
    val badges = listOf(
        Triple("初来乍到", "badge_star.png", d.launches >= 1),
        Triple("第一次搬运", "badge_box.png", (d.core[CreationLedger.K_EXPORT_MODEL] ?: 0) >= 1),
        Triple("导演梦", "badge_clap.png", (d.core[CreationLedger.K_EXPORT_VIDEO] ?: 0) >= 1),
        Triple("量产大师", "badge_blocks.png", (d.core[CreationLedger.K_EXPORT_MODEL] ?: 0) >= 50),
        Triple("AI 搭档", "badge_robot.png", (d.core[CreationLedger.K_AI_GEN] ?: 0) >= 20),
        Triple("收藏家", "badge_book.png", (d.core[CreationLedger.K_PLAZA_DL] ?: 0) >= 30),
        Triple("夜猫子", "badge_moon.png", false),
        Triple("全勤创作", "badge_calendar.png", d.days >= 7),
        Triple("实景魔法师", "badge_camera.png", (d.core[CreationLedger.K_AR_SHOT] ?: 0) >= 5),
        Triple("终极成就", "badge_trophy.png", d.core.values.sum() >= 100)
    )
    var idx = 0
    badges.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { (name, icon, unlocked) ->
                val at = idx++
                BadgeCell(name, icon, unlocked, at, spec.accent, Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    Spacer(Modifier.height(20.dp))
    Text(
        "数的是你成功做成了什么 · 2026-11 前为估算",
        color = MwTokens.textTertiary, fontSize = 10.sp,
        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
    )
}

@Composable
private fun BadgeCell(
    name: String, icon: String, unlocked: Boolean, index: Int,
    accent: Color, modifier: Modifier
) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(unlocked) {
        // stagger：每枚错开 40ms，10 枚总延迟 400ms 封顶（技能要求）
        if (unlocked) {
            kotlinx.coroutines.delay(index * 40L)
            a.animateTo(1f, tween(500, easing = QuartEase))
        } else {
            a.snapTo(0.22f)
        }
    }
    // 真"升起"：graphicsLayer 只动 transform（GPU-only），从下方 12dp 浮上来
    val liftDp = (1f - a.value) * 12f
    Row(
        modifier
            .graphicsLayer { translationY = liftDp * density; alpha = a.value }
            .background(MwTokens.surface, androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AssetImage(
            icon, Modifier.size(28.dp),
            colorFilter = ColorFilter.tint(if (unlocked) accent else MwTokens.textTertiary)
        )
        Spacer(Modifier.width(8.dp))
        Text(name, color = if (unlocked) MwTokens.textPrimary else MwTokens.textTertiary, fontSize = 12.sp)
    }
}

@Composable
private fun SectionTitle(text: String, motion: Boolean = true) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (motion) a.animateTo(1f, tween(500, easing = QuartEase))
        else a.snapTo(1f)
    }
    Text(
        text, color = MwTokens.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Medium,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = a.value
                translationY = (1f - a.value) * 8f * density
            }
    )
}

/** quart-out 缓动（1-(1-t)^4），esp. refined。 */
private object QuartEase : androidx.compose.animation.core.Easing {
    override fun transform(fraction: Float): Float {
        val t = fraction.coerceIn(0f, 1f)
        return 1f - (1f - t) * (1f - t) * (1f - t) * (1f - t)
    }
}

// ---------------------------------------------------------------- 长图导出

/** 保存或分享一份完整报告长图（1080×1500，按当前数据重绘，不受滚动位置影响）。 */
private fun exportReport(context: Context, data: ReportData, spec: MwTokens.Spec, share: Boolean) {
    val app = context.applicationContext
    val ui = Handler(Looper.getMainLooper())
    Thread({
        try {
            val bmp = reportBitmap(data, spec)
            val dir = context.getExternalFilesDir("exports") ?: File(context.filesDir, "exports")
            if (!dir.exists()) dir.mkdirs()
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA).format(Date())
            val f = File(dir, "report_$stamp.png")
            FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            if (share) {
                val uri: Uri = FileProvider.getUriForFile(
                    context, context.packageName + ".fileprovider", f)
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(send, "分享创作足迹")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(chooser)
            } else {
                ui.post { Toast.makeText(context, "已保存长图：" + f.absolutePath, Toast.LENGTH_LONG).show() }
            }
        } catch (t: Throwable) {
            ui.post { Toast.makeText(context, "导出失败：" + (t.message ?: ""), Toast.LENGTH_LONG).show() }
        }
    }, "report-export").start()
}

private fun reportBitmap(d: ReportData, spec: MwTokens.Spec): Bitmap {
    val w = 1080
    val h = 1500
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val accent = spec.accent.toArgb()
    val white = 0xFFFFFFFF.toInt()
    val secondary = MwTokens.textSecondary.toArgb()
    val tertiary = MwTokens.textTertiary.toArgb()
    c.drawColor(MwTokens.bg.toArgb())

    // 顶部极光：和页面的光晕呼应，但只画一层，避免长图过重。
    val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    glow.shader = android.graphics.RadialGradient(
        w / 2f, 160f, 560f,
        intArrayOf(accent and 0x33FFFFFF, 0x00000000), null,
        android.graphics.Shader.TileMode.CLAMP)
    c.drawRect(0f, 0f, w.toFloat(), 720f, glow)

    text(c, "创作足迹", 72f, 150f, 62f, white, true)
    text(c, "从你打开 AFF 的第一天起", 74f, 204f, 28f, secondary)
    text(c, d.days.toString(), 270f, 400f, 118f, accent, true, Paint.Align.CENTER)
    text(c, "天相伴", 270f, 452f, 28f, secondary, false, Paint.Align.CENTER)
    text(c, d.launches.toString(), 810f, 400f, 118f, accent, true, Paint.Align.CENTER)
    text(c, "次打开", 810f, 452f, 28f, secondary, false, Paint.Align.CENTER)

    text(c, "你创造了什么", 72f, 572f, 40f, white, true)
    val items = listOf(
        "模型" to (d.core[CreationLedger.K_EXPORT_MODEL] ?: 0),
        "视频" to (d.core[CreationLedger.K_EXPORT_VIDEO] ?: 0),
        "AI 作品" to (d.core[CreationLedger.K_AI_GEN] ?: 0),
        "资源" to (d.core[CreationLedger.K_PLAZA_DL] ?: 0),
        "分享" to (d.core[CreationLedger.K_SHARE] ?: 0),
        "AR 渲染" to (d.core[CreationLedger.K_AR_SHOT] ?: 0)
    )
    items.forEachIndexed { i, item ->
        val cx = if (i % 2 == 0) 270f else 810f
        val cy = 690f + (i / 2) * 150f
        text(c, item.second.toString(), cx, cy, 64f, white, true, Paint.Align.CENTER)
        text(c, item.first, cx, cy + 40f, 28f, secondary, false, Paint.Align.CENTER)
    }

    text(c, "创作活跃", 72f, 1194f, 40f, white, true)
    val bars = d.hourly
    val maxV = (bars.maxOrNull() ?: 0).coerceAtLeast(1)
    val baseY = 1400f
    val left = 90f
    val step = (w - 180f) / 8f
    for (i in 0 until 8) {
        val v = if (i < bars.size) bars[i] else 0
        val bh = 20f + (v.toFloat() / maxV) * 150f
        val x = left + i * step + step * 0.2f
        val bw = step * 0.6f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = if (v > 0) accent else 0x33FFFFFF
        c.drawRoundRect(x, baseY - bh, x + bw, baseY, 8f, 8f, p)
        text(c, (i * 3).toString(), x + bw / 2f, baseY + 32f, 22f, tertiary, false, Paint.Align.CENTER)
    }
    text(c, "数据来自本机，不上传 · Mineways", 72f, 1470f, 24f, tertiary)
    return bmp
}

private fun text(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int,
                 bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.color = color
    p.textSize = size
    p.textAlign = align
    p.typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
    c.drawText(s, x, y, p)
}
