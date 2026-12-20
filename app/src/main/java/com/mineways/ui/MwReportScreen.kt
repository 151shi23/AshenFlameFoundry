package com.mineways.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.mineways.stats.CreationLedger
import com.mineways.stats.ReportStats
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 创作足迹（年度总结）—— 2026-12 版：从四屏叙事扩成「年度数据看板 + 叙事」。
 *
 * <p><b>这一版补了什么</b>：
 * <ul>
 *   <li><b>年份切换</b>：顶部一排年份胶囊（全部 / 2026 / 2025 …），点一下整页数据跟着换
 *       （复用 [ReportStats.applyScope]，不重读盘）；</li>
 *   <li><b>数据更多</b>：总览 6 项（相伴天数 / 启动 / 核心创作 / 活跃天 / 最长连续 / 峰值时段）+
 *       核心创作 6 项 + 5 项衍生计数（广场 / 分享 / AI 对话 / 模型文件 / 视频文件）；</li>
 *   <li><b>图表更多</b>：24 小时分布柱状图、星期分布、12 月趋势折线、52 周热力图、
 *       功能使用排行（按停留时长 / 打开次数双榜）、最近动态时间线、勋章墙（带进度条）+ 解锁环；</li>
 *   <li><b>更好看</b>：卡片统一 `surface + hairline + 圆角 16`；数字走等宽字体；
 *       每张卡「小标题 + 主内容 + 副说明」三段式；空态有话说；</li>
 *   <li><b>春节态</b>：检测 [com.mineways.newyear.FestivalTheme.active]，背景叠暖幕与团花，
 *       右上角方印，分享长图同步换成春节配色 + 「春」字印。</li>
 * </ul>
 *
 * <p>口径：全部来自本机账本与本地文件，不上传。核心创作只数「真实、非报错、非功能开关」的事件。
 */
@Composable
fun MwReportScreen(context: Context, spec: MwTokens.Spec) {
    val app = context.applicationContext
    // 统计聚合（一次性；切年份只重算派生）
    val stats = remember { ReportStats.compute(app, featureCatalogMap()) }
    var scopeYear by remember { mutableIntStateOf(0) }
    LaunchedEffect(scopeYear) {
        if (scopeYear != stats.scopeYear) {
            ReportStats.applyScope(stats, scopeYear, featureCatalogMap())
        }
    }
    val scroll = rememberScrollState()
    val motion = spec.motion
    val festival = festivalActive()
    val accent = spec.accent

    Box(Modifier.fillMaxSize().background(MwTokens.bg)) {
        // 装饰层：非节庆走粒子；节庆走暖幕 + 团花（不拦触摸）
        if (festival) {
            NewYearWarmVeil(6, motion, Modifier.fillMaxSize())
        } else {
            ReportParticles(
                accent = accent, enabled = motion, count = 54,
                scrollProvider = { scroll.value.toFloat() }
            )
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = MwTokens.gutter)
        ) {
            Spacer(Modifier.height(22.dp))
            ReportHeader(stats, accent, festival, onPickYear = { scopeYear = it })
            Spacer(Modifier.height(12.dp))
            PluginSlotRaw(spec, "report", "report.top")

            Spacer(Modifier.height(18.dp))
            OverviewCard(stats, spec, festival)

            Spacer(Modifier.height(16.dp))
            CoreCard(stats, spec, festival)

            Spacer(Modifier.height(16.dp))
            RhythmSection(stats, spec, festival)

            Spacer(Modifier.height(16.dp))
            HeatmapCard(stats, spec, festival)

            Spacer(Modifier.height(16.dp))
            MonthTrendCard(stats, spec, festival)

            Spacer(Modifier.height(16.dp))
            FeaturesCard(stats, spec, festival)

            Spacer(Modifier.height(16.dp))
            RecentCard(stats, spec, festival)

            Spacer(Modifier.height(16.dp))
            BadgesCard(stats, spec, festival)

            Spacer(Modifier.height(16.dp))
            Footnote(stats, festival)

            Spacer(Modifier.height(110.dp))
        }

        // 底部固定导出条：保存长图 / 分享
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = MwTokens.gutter, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
        ) {
            ReportAction("保存长图", false, accent) {
                exportReport(context, stats, spec, festival, false)
            }
            ReportAction("分享", true, accent) {
                exportReport(context, stats, spec, festival, true)
            }
        }
    }
}

/** 节庆是否生效（容错：没有节日模块时返回 false）。 */
private fun festivalActive(): Boolean = try {
    com.mineways.newyear.FestivalTheme.active()
} catch (t: Throwable) {
    false
}

// ================================================================ 顶部

@Composable
private fun ReportHeader(
    s: ReportStats.Result,
    accent: Color,
    festival: Boolean,
    onPickYear: (Int) -> Unit,
) {
    val ink = MwTokens.ink
    val sub = MwTokens.textSecondary
    val gilt = if (festival) Color(com.mineways.newyear.FestivalTheme.gilt(MwTokens.isDark)) else accent
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(4.dp).height(22.dp).background(accent, RoundedCornerShape(2.dp)))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("创作足迹", color = ink, fontSize = 26.sp, fontWeight = FontWeight.Medium)
                Text(
                    if (s.scopeYear > 0) "${s.scopeName} 年度总结" else "全周期创作总结",
                    color = sub, fontSize = 12.sp
                )
            }
            if (festival) {
                NewYearSeal(Modifier.size(30.dp), size = 30.dp, char = '春')
            }
        }
        Spacer(Modifier.height(12.dp))
        if (s.yearList.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                YearPill("全部", s.scopeYear == 0, accent, ink) { onPickYear(0) }
                for (y in s.yearList.reversed()) {
                    YearPill(y.toString(), s.scopeYear == y, accent, ink) { onPickYear(y) }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(14.dp).height(1.dp).background(gilt.copy(alpha = 0.6f)))
            Spacer(Modifier.width(6.dp))
            Text(
                if (s.appVersion.isNotEmpty()) "AFF v${s.appVersion} · 数据来自本机" else "数据来自本机",
                color = MwTokens.textTertiary, fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun YearPill(text: String, selected: Boolean, accent: Color, ink: Color, onClick: () -> Unit) {
    val fg = if (selected) MwTokens.onColorFor(accent) else ink.copy(alpha = 0.7f)
    Box(
        Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(if (selected) accent else ink.copy(alpha = 0.07f))
            .border(1.dp, if (selected) Color.Transparent else ink.copy(alpha = 0.14f), RoundedCornerShape(100.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(text, color = fg, fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

// ================================================================ 卡片骨架

@Composable
private fun ReportCard(
    title: String,
    accent: Color,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val ink = MwTokens.ink
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MwTokens.surface)
            .border(1.dp, MwTokens.hairline, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(3.dp).height(13.dp).background(accent, RoundedCornerShape(2.dp)))
            Spacer(Modifier.width(8.dp))
            Text(title, color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f))
            if (trailing != null) trailing()
        }
        Spacer(Modifier.height(12.dp))
        content()
    }
}

// ================================================================ 总览

@Composable
private fun OverviewCard(s: ReportStats.Result, spec: MwTokens.Spec, festival: Boolean) {
    val sub = MwTokens.textSecondary
    val accent = spec.accent
    val motion = spec.motion
    ReportCard("这一年，你在 AFF 里", accent) {
        if (festival) {
            val gilt = Color(com.mineways.newyear.FestivalTheme.gilt(MwTokens.isDark))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.trap.ifEmpty { "探索者" }, color = accent, fontSize = 26.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(10.dp))
                Box(Modifier.width(30.dp).height(1.dp).background(gilt.copy(alpha = 0.6f)))
                Spacer(Modifier.width(10.dp))
                Text("年度画像", color = sub, fontSize = 11.sp)
            }
            Spacer(Modifier.height(12.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricBig(
                value = s.days.toInt().coerceAtLeast(1), label = "天相伴",
                caption = if (s.firstTs > 0) fmtDate(s.firstTs) + " 起" else "从第一天起",
                accent = accent, motion = motion, modifier = Modifier.weight(1f)
            )
            MetricBig(
                value = s.launches, label = "次打开",
                caption = if (s.streakCur > 0) "当前连续 ${s.streakCur} 天" else "回来看看就好",
                accent = accent, motion = motion, modifier = Modifier.weight(1f)
            )
            MetricBig(
                value = s.coreTotal, label = "件作品",
                caption = "成功做成的",
                accent = accent, motion = motion, modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(14.dp))
        val activeTxt = if (s.activeDays > 0) "${s.activeDays} 天" else "—"
        val streakTxt = if (s.streakMax > 0) "${s.streakMax} 天" else "—"
        val busiest = if (s.busiestHour >= 0) String.format(Locale.US, "%02d:00", s.busiestHour) else "—"
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricSmall("活跃天数", activeTxt, sub, Modifier.weight(1f))
            MetricSmall("最长连续", streakTxt, sub, Modifier.weight(1f))
            MetricSmall("峰值时段", busiest, sub, Modifier.weight(1f))
            MetricSmall("记录事件", s.totalEvents.toString(), sub, Modifier.weight(1f))
        }
        if (s.estimated > 0 && com.mineways.stats.ReportFlags.showEstimated()) {
            Spacer(Modifier.height(10.dp))
            Text("早期数据由文件时间戳估算（${s.estimated} 条）· 其余为真实记录",
                color = MwTokens.textTertiary, fontSize = 10.sp)
        }
    }
}

@Composable
private fun MetricBig(
    value: Int, label: String, caption: String, accent: Color, motion: Boolean, modifier: Modifier
) {
    val ink = MwTokens.ink
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        CountUpText(value, accent, motion, fontSize = 30.sp)
        Text(label, color = ink.copy(alpha = 0.82f), fontSize = 11.sp)
        Text(caption, color = MwTokens.textTertiary, fontSize = 9.5.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MetricSmall(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = MwTokens.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace)
        Text(label, color = color, fontSize = 9.5.sp)
    }
}

// ================================================================ 核心创作

@Composable
private fun CoreCard(s: ReportStats.Result, spec: MwTokens.Spec, festival: Boolean) {
    val accent = spec.accent
    val motion = spec.motion
    val ink = MwTokens.ink
    val sub = MwTokens.textSecondary
    val items = listOf(
        Triple("模型", s.core[CreationLedger.K_EXPORT_MODEL] ?: 0, "ic_export.png"),
        Triple("视频", s.core[CreationLedger.K_EXPORT_VIDEO] ?: 0, "ic_video.png"),
        Triple("AI 作品", s.core[CreationLedger.K_AI_GEN] ?: 0, "ic_ai.png"),
        Triple("资源", s.core[CreationLedger.K_PLAZA_DL] ?: 0, "ic_download.png"),
        Triple("分享", s.core[CreationLedger.K_SHARE] ?: 0, "ic_share.png"),
        Triple("AR 渲染", s.core[CreationLedger.K_AR_SHOT] ?: 0, "ic_camera.png")
    )
    val sum = items.sumOf { it.second }.coerceAtLeast(1)
    ReportCard(
        "你创造了什么", accent,
        trailing = { Text("共 ${s.coreTotal} 件", color = sub, fontSize = 11.sp) }
    ) {
        Row(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))) {
            items.forEachIndexed { i, it ->
                if (it.second > 0) {
                    val w = it.second.toFloat() / sum
                    Box(Modifier.weight(w).height(8.dp).background(accent.copy(alpha = 0.95f - i * 0.12f)))
                }
            }
            if (items.all { it.second == 0 }) {
                Box(Modifier.weight(1f).height(8.dp).background(ink.copy(alpha = 0.08f)))
            }
        }
        Spacer(Modifier.height(12.dp))
        items.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (label, value, icon) ->
                    CoreTile(label, value, icon, accent, motion, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (s.plazaEntries > 0 || s.shareCount > 0 || s.aiChats > 0 || s.modelFiles > 0 || s.videoFiles > 0) {
            Spacer(Modifier.height(2.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (s.modelFiles > 0) Chip("导出目录模型 ${s.modelFiles}")
                if (s.videoFiles > 0) Chip("导出目录视频 ${s.videoFiles}")
                if (s.plazaEntries > 0) Chip("广场库存 ${s.plazaEntries}")
                if (s.shareCount > 0) Chip("分享码历史 ${s.shareCount}")
                if (s.aiChats > 0) Chip("AI 对话 ${s.aiChats}")
            }
        }
    }
}

@Composable
private fun CoreTile(
    label: String, value: Int, icon: String, accent: Color, motion: Boolean, modifier: Modifier
) {
    val ink = MwTokens.ink
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ink.copy(alpha = 0.05f))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AssetImage(icon, Modifier.size(22.dp),
            colorFilter = ColorFilter.tint(if (value > 0) accent else MwTokens.textTertiary))
        Spacer(Modifier.height(6.dp))
        CountUpText(value, if (value > 0) ink else MwTokens.textTertiary, motion, fontSize = 20.sp)
        Text(label, color = MwTokens.textSecondary, fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
private fun Chip(text: String) {
    val ink = MwTokens.ink
    Box(
        Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(ink.copy(alpha = 0.06f))
            .border(1.dp, MwTokens.hairline, RoundedCornerShape(100.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text, color = ink.copy(alpha = 0.74f), fontSize = 10.5.sp, maxLines = 1)
    }
}

// ================================================================ 24h + 星期

@Composable
private fun RhythmSection(s: ReportStats.Result, spec: MwTokens.Spec, festival: Boolean) {
    val accent = spec.accent
    val motion = spec.motion
    val sub = MwTokens.textSecondary
    val weekLabels = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
    ReportCard("活跃节奏", accent) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("24 小时分布", color = sub, fontSize = 11.sp, modifier = Modifier.weight(1f))
            if (s.busiestHour >= 0) {
                Text(
                    "峰值 " + String.format(Locale.US, "%02d:00", s.busiestHour) +
                        " · 深夜占比 " + pctOf(s.hour24.take(6).sum(), s.hour24.sum()),
                    color = MwTokens.textTertiary, fontSize = 10.sp
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(132.dp)) {
            ReportBarChart(
                values = s.hour24,
                labels = (0 until 24).map { if (it % 3 == 0) it.toString() else "" },
                accent = accent, enabled = motion,
                highlight = s.busiestHour, modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("星期分布", color = sub, fontSize = 11.sp, modifier = Modifier.weight(1f))
            if (s.busiestWeekday >= 0) {
                Text("最多在 ${weekLabels[s.busiestWeekday]}", color = MwTokens.textTertiary, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(104.dp)) {
            ReportBarChart(
                values = s.weekday,
                labels = weekLabels,
                accent = accent, enabled = motion,
                highlight = s.busiestWeekday, modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private fun pctOf(part: Int, total: Int): String {
    if (total <= 0) return "0%"
    return ((part * 100f / total).roundToInt()).toString() + "%"
}

// ================================================================ 热力图

@Composable
private fun HeatmapCard(s: ReportStats.Result, spec: MwTokens.Spec, festival: Boolean) {
    val ink = MwTokens.ink
    val sub = MwTokens.textSecondary
    val accent = spec.accent
    val flat = remember(s.heat, s.scopeYear) {
        val out = IntArray(52 * 7)
        for (w in 0 until 52) for (d in 0 until 7) {
            out[w * 7 + d] = if (w < s.heat.size && d < s.heat[w].size) s.heat[w][d] else 0
        }
        out
    }
    ReportCard(
        "52 周创作日历", accent,
        trailing = {
            Text(if (s.streakMax > 0) "最长连续 ${s.streakMax} 天" else "还没有连续记录",
                color = sub, fontSize = 11.sp)
        }
    ) {
        Box(Modifier.fillMaxWidth().height(98.dp)) {
            ReportHeatmap(flat, s.heatMax.coerceAtLeast(1), accent, spec.motion, Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("少", color = MwTokens.textTertiary, fontSize = 9.5.sp)
            for (i in 0..4) {
                val a = if (i == 0) 0.06f else 0.22f + (i / 4f) * 0.68f
                Box(Modifier.size(9.dp).clip(RoundedCornerShape(2.dp))
                    .background(if (i == 0) ink.copy(alpha = 0.06f) else accent.copy(alpha = a)))
            }
            Text("多", color = MwTokens.textTertiary, fontSize = 9.5.sp)
            Spacer(Modifier.weight(1f))
            Text(
                if (s.busiestDayCount > 0) "最拼的一天 ${fmtDate(s.busiestDayTs)} · ${s.busiestDayCount} 件事"
                else "开始干活，这里就会亮起来",
                color = MwTokens.textTertiary, fontSize = 10.sp
            )
        }
    }
}

// ================================================================ 12 月趋势

@Composable
private fun MonthTrendCard(s: ReportStats.Result, spec: MwTokens.Spec, festival: Boolean) {
    val accent = spec.accent
    val sub = MwTokens.textSecondary
    val ink = MwTokens.ink
    ReportCard(
        "月度趋势", accent,
        trailing = {
            val peak = s.month12.indices.maxByOrNull { s.month12[it] } ?: -1
            if (peak >= 0 && s.month12[peak] > 0) {
                Text("最活跃 ${peak + 1} 月 · ${s.month12[peak]} 次", color = sub, fontSize = 11.sp)
            }
        }
    ) {
        Box(Modifier.fillMaxWidth().height(150.dp)) {
            ReportMonthTrend(s.month12, accent, spec.motion, Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(4.dp))
        if (s.yearList.size >= 2) {
            Spacer(Modifier.height(8.dp))
            Text("年份对比", color = sub, fontSize = 11.sp)
            Spacer(Modifier.height(6.dp))
            val maxYear = (s.yearCore.maxOrNull() ?: 1).coerceAtLeast(1)
            for (i in s.yearList.indices.reversed()) {
                val y = s.yearList[i]
                val v = s.yearCore[i]
                Row(verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Text(y.toString(), color = MwTokens.textSecondary, fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace, modifier = Modifier.width(44.dp))
                    Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))
                        .background(ink.copy(alpha = 0.07f))) {
                        Box(Modifier.fillMaxWidth((v.toFloat() / maxYear).coerceIn(0.02f, 1f))
                            .height(6.dp).background(accent.copy(alpha = 0.85f), RoundedCornerShape(3.dp)))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(v.toString(), color = ink, fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace, modifier = Modifier.width(36.dp),
                        textAlign = TextAlign.End)
                }
            }
        }
    }
}

// ================================================================ 功能排行

@Composable
private fun FeaturesCard(s: ReportStats.Result, spec: MwTokens.Spec, festival: Boolean) {
    val accent = spec.accent
    val sub = MwTokens.textSecondary
    val ink = MwTokens.ink
    var byTime by remember { mutableStateOf(true) }
    val list = if (byTime) s.topFeatures else s.topOpens
    val top = list.filter { if (byTime) it.ms > 0 else it.opens > 0 }.take(8)
    ReportCard(
        "最常用的功能", accent,
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ModeChip("按时长", byTime, accent) { byTime = true }
                ModeChip("按次数", !byTime, accent) { byTime = false }
            }
        }
    ) {
        val totalMin = (s.usageMs / 60000L).toInt()
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                if (totalMin >= 60) "${totalMin / 60} 时 ${totalMin % 60} 分" else "${totalMin} 分钟",
                color = ink, fontSize = 22.sp, fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace
            )
            Spacer(Modifier.width(8.dp))
            Text("累计停留 · ${s.usageSessions} 次进入功能页", color = sub, fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 3.dp))
        }
        Spacer(Modifier.height(12.dp))
        if (top.isEmpty()) {
            EmptyHint("还没有功能停留记录。用过一次工具页再回来，这里就有排行。")
            return@ReportCard
        }
        val maxV = if (byTime) (top.maxOf { it.ms }).coerceAtLeast(1L)
        else (top.maxOf { it.opens }).coerceAtLeast(1).toLong()
        top.forEachIndexed { i, f ->
            val v = if (byTime) f.ms else f.opens.toLong()
            val ratio = (v.toFloat() / maxV).coerceIn(0.04f, 1f)
            val valTxt = if (byTime) fmtDur(f.ms) else "${f.opens} 次"
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text("${i + 1}", color = MwTokens.textTertiary, fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace, modifier = Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(f.name, color = ink.copy(alpha = 0.86f), fontSize = 12.sp, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(valTxt, color = sub, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                        .background(ink.copy(alpha = 0.06f))) {
                        Box(Modifier.fillMaxWidth(ratio).height(5.dp)
                            .background(if (i == 0) accent else accent.copy(alpha = 0.55f),
                                RoundedCornerShape(3.dp)))
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeChip(text: String, on: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(100.dp))
            .background(if (on) accent else MwTokens.ink.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(text, color = if (on) MwTokens.onColorFor(accent) else MwTokens.ink.copy(alpha = 0.66f),
            fontSize = 10.5.sp)
    }
}

private fun fmtDur(ms: Long): String {
    val min = ms / 60000L
    return when {
        min >= 60 -> "${min / 60}时${min % 60}分"
        min >= 1 -> "${min}分"
        else -> "${ms / 1000L}秒"
    }
}

// ================================================================ 最近动态

@Composable
private fun RecentCard(s: ReportStats.Result, spec: MwTokens.Spec, festival: Boolean) {
    val accent = spec.accent
    val ink = MwTokens.ink
    ReportCard("最近动态", accent) {
        if (s.recent.isEmpty()) {
            EmptyHint("还没有创作记录。导出一次模型、用一次 AI、下载一个资源，这里就会出现时间线。")
            return@ReportCard
        }
        s.recent.forEachIndexed { i, ev ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(18.dp)) {
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(accent))
                    if (i < s.recent.size - 1) {
                        Box(Modifier.width(1.dp).height(30.dp).background(MwTokens.hairline))
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(kindLabel(ev.kind), color = accent, fontSize = 10.5.sp)
                        Spacer(Modifier.width(6.dp))
                        Text(fmtDateTime(ev.ts), color = MwTokens.textTertiary, fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace)
                    }
                    Text(ev.detail.ifEmpty { kindLabel(ev.kind) }, color = ink.copy(alpha = 0.84f),
                        fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

private fun kindLabel(kind: String): String = when (kind) {
    CreationLedger.K_EXPORT_MODEL -> "导出模型"
    CreationLedger.K_EXPORT_VIDEO -> "视频出片"
    CreationLedger.K_AI_GEN -> "AI 作品"
    CreationLedger.K_SHARE -> "分享"
    CreationLedger.K_PLAZA_DL -> "资源下载"
    CreationLedger.K_AR_SHOT -> "AR 渲染"
    else -> kind
}

// ================================================================ 勋章

@Composable
private fun BadgesCard(s: ReportStats.Result, spec: MwTokens.Spec, festival: Boolean) {
    val accent = spec.accent
    val sub = MwTokens.textSecondary
    val ink = MwTokens.ink
    val total = s.badges.size.coerceAtLeast(1)
    val ratio = s.badgeUnlocked.toFloat() / total
    ReportCard(
        "勋章墙", accent,
        trailing = { Text("${s.badgeUnlocked} / ${s.badges.size}", color = sub, fontSize = 11.sp) }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(64.dp)) {
                ReportRing(ratio, accent, spec.motion, Modifier.fillMaxSize(), stroke = 7f)
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {
                    Text("${(ratio * 100).roundToInt()}%", color = ink, fontSize = 14.sp,
                        fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        ratio >= 1f -> "全部解锁，你把这个 App 玩明白了"
                        ratio >= 0.6f -> "过半了，再攒几件作品"
                        ratio >= 0.3f -> "渐入佳境"
                        else -> "刚开始，慢慢来"
                    },
                    color = ink, fontSize = 13.sp
                )
                Spacer(Modifier.height(4.dp))
                Text("每枚勋章的进度都在下面，差多少一看就知道",
                    color = MwTokens.textTertiary, fontSize = 10.5.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        var idx = 0
        s.badges.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { b ->
                    val at = idx++
                    BadgeCellV2(b, at, accent, spec.motion, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text("数的是你成功做成了什么 · 2026-11 前为估算", color = MwTokens.textTertiary, fontSize = 10.sp,
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }
}

@Composable
private fun BadgeCellV2(
    b: ReportStats.Badge, index: Int, accent: Color, motion: Boolean, modifier: Modifier
) {
    val ink = MwTokens.ink
    val a = remember { Animatable(if (b.unlocked) 0f else 1f) }
    LaunchedEffect(b.unlocked) {
        if (b.unlocked && motion) {
            kotlinx.coroutines.delay(index * 40L)
            a.animateTo(1f, tween(420, easing = QuartEase))
        } else {
            a.snapTo(1f)
        }
    }
    val lift = (1f - a.value) * 10f
    Column(
        modifier
            .graphicsLayer(translationY = lift, alpha = 0.55f + 0.45f * a.value)
            .clip(RoundedCornerShape(12.dp))
            .background(ink.copy(alpha = if (b.unlocked) 0.05f else 0.03f))
            .border(1.dp,
                if (b.unlocked) accent.copy(alpha = 0.35f) else MwTokens.hairline,
                RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AssetImage(
                b.icon, Modifier.size(22.dp),
                colorFilter = ColorFilter.tint(if (b.unlocked) accent else MwTokens.textTertiary)
            )
            Spacer(Modifier.width(6.dp))
            Text(b.name, color = if (b.unlocked) ink else MwTokens.textTertiary, fontSize = 11.5.sp,
                fontWeight = if (b.unlocked) FontWeight.Medium else FontWeight.Normal)
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp))
            .background(ink.copy(alpha = 0.08f))) {
            Box(Modifier.fillMaxWidth((if (b.unlocked) 100 else b.pct).coerceIn(4, 100) / 100f)
                .height(3.dp).background(if (b.unlocked) accent else accent.copy(alpha = 0.5f)))
        }
        Spacer(Modifier.height(4.dp))
        Text(
            if (b.unlocked) "已解锁" else "${b.hint}（${b.pct}%）",
            color = MwTokens.textTertiary, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

// ================================================================ 脚注

@Composable
private fun Footnote(s: ReportStats.Result, festival: Boolean) {
    val sub = MwTokens.textSecondary
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (s.totalEvents > 0) {
            val region = if (com.mineways.stats.ReportFlags.showRegion()) s.loc else ""
            val suffix = if (region.isNotEmpty()) " · $region" else ""
            Text(
                "共记录 ${s.totalEvents} 条事件 · 成功 ${s.okCount} · 失败 ${s.failCount}$suffix",
                color = sub, fontSize = 10.5.sp
            )
            Spacer(Modifier.height(4.dp))
        }
        Text("数据只保存在本机，不上传 · 清空账本可在「关于 → 诊断」里操作",
            color = MwTokens.textTertiary, fontSize = 10.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun EmptyHint(text: String) {
    Text(text, color = MwTokens.textTertiary, fontSize = 11.5.sp, lineHeight = 18.sp)
}

// ================================================================ 通用

private fun fmtDate(ts: Long): String = try {
    SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date(ts))
} catch (t: Throwable) {
    ""
}

private fun fmtDateTime(ts: Long): String = try {
    SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date(ts))
} catch (t: Throwable) {
    ""
}

@Composable
private fun ReportAction(text: String, primary: Boolean, accent: Color, onClick: () -> Unit) {
    val ink = MwTokens.ink
    Box(
        Modifier
            .width(140.dp)
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(if (primary) accent else ink.copy(alpha = 0.10f))
            .border(1.dp, if (primary) Color.Transparent else ink.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (primary) MwTokens.onColorFor(accent) else ink, fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun AssetImage(
    name: String,
    modifier: Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    colorFilter: ColorFilter? = null,
    contentDescription: String? = null
) {
    val context = LocalContext.current
    val bitmap = remember(name) {
        try {
            context.assets.open("report/$name").use { android.graphics.BitmapFactory.decodeStream(it) }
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

private object QuartEase : Easing {
    override fun transform(fraction: Float): Float {
        val t = fraction.coerceIn(0f, 1f)
        return 1f - (1f - t) * (1f - t) * (1f - t) * (1f - t)
    }
}

// ================================================================ 功能标题映射

private var catalogCache: Map<String, String>? = null

/**
 * 功能 id → 标题。从本地功能表（LocalFeatures）与首页索引（HomeIndex）读一次；
 * 读不到就空表，排行里退回显示 id（不崩、不阻塞）。
 */
private fun featureCatalogMap(): Map<String, String> {
    catalogCache?.let { return it }
    val m = HashMap<String, String>()
    try {
        for (f in com.mineways.localfeat.LocalFeatures.all()) {
            try {
                if (f.key != null && f.title != null && f.key.isNotEmpty() && f.title.isNotEmpty()) {
                    m[f.key] = f.title
                }
            } catch (t: Throwable) {
            }
        }
    } catch (t: Throwable) {
    }
    try {
        for (it in com.mineways.home.HomeIndex.all()) {
            try {
                val k = it.key ?: continue
                val title = it.title ?: continue
                if (k.isNotEmpty() && title.isNotEmpty() && !m.containsKey(k)) m[k] = title
                val feat = it.feature
                if (feat != null && feat.isNotEmpty() && title.isNotEmpty() && !m.containsKey(feat)) {
                    m[feat] = title
                }
            } catch (t: Throwable) {
            }
        }
    } catch (t: Throwable) {
    }
    catalogCache = m
    return m
}

// ================================================================ 长图导出

/** 保存或分享一份完整报告长图（1080×2100，按当前数据重绘，春节态走春节配色）。 */
private fun exportReport(
    context: Context,
    s: ReportStats.Result,
    spec: MwTokens.Spec,
    festival: Boolean,
    share: Boolean
) {
    val ui = Handler(Looper.getMainLooper())
    Thread({
        try {
            val bmp = reportBitmap(s, spec, festival)
            val dir = context.getExternalFilesDir("exports") ?: File(context.filesDir, "exports")
            if (!dir.exists()) dir.mkdirs()
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA).format(Date())
            val f = File(dir, "report_$stamp.png")
            FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            if (share) {
                val uri: Uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", f)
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
            ui.post { Toast.makeText(context, "导出失败：" + (t.message ?: ""), Toast.LENGTH_SHORT).show() }
        }
    }, "report-export").start()
}

private fun reportBitmap(s: ReportStats.Result, spec: MwTokens.Spec, festival: Boolean): Bitmap {
    val w = 1080
    val h = 2100
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val accent = spec.accent.toArgb()
    val gold = if (festival) com.mineways.newyear.FestivalTheme.gilt(true) else accent
    val white = 0xFFFFFFFF.toInt()
    val secondary = MwTokens.textSecondary.toArgb()
    val tertiary = MwTokens.textTertiary.toArgb()
    val pageBg = MwTokens.bg.toArgb()
    c.drawColor(pageBg)

    // 顶部光晕
    val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    glow.shader = android.graphics.RadialGradient(
        w / 2f, 140f, 620f,
        intArrayOf((gold and 0x00FFFFFF) or 0x33000000, 0x00000000), null,
        android.graphics.Shader.TileMode.CLAMP)
    c.drawRect(0f, 0f, w.toFloat(), 760f, glow)

    text(c, "创作足迹", 72f, 150f, 64f, white, true)
    text(c, if (s.scopeYear > 0) "${s.scopeName} 年度总结" else "全周期创作总结", 74f, 206f, 28f, secondary)
    if (festival) {
        // 右上角方印 + 「春」字（与界面右上角呼应）
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = accent
        c.drawRoundRect(826f, 84f, 930f, 188f, 12f, 12f, p)
        val q = Paint(Paint.ANTI_ALIAS_FLAG)
        q.color = pageBg
        q.style = Paint.Style.STROKE
        q.strokeWidth = 4f
        c.drawRoundRect(840f, 98f, 916f, 174f, 6f, 6f, q)
        text(c, "春", 878f, 160f, 56f, pageBg, true, Paint.Align.CENTER)
    }

    // 三大数字
    text(c, s.days.toString(), 210f, 400f, 108f, accent, true, Paint.Align.CENTER)
    text(c, "天相伴", 210f, 452f, 28f, secondary, false, Paint.Align.CENTER)
    text(c, s.launches.toString(), 540f, 400f, 108f, accent, true, Paint.Align.CENTER)
    text(c, "次打开", 540f, 452f, 28f, secondary, false, Paint.Align.CENTER)
    text(c, s.coreTotal.toString(), 870f, 400f, 108f, accent, true, Paint.Align.CENTER)
    text(c, "件作品", 870f, 452f, 28f, secondary, false, Paint.Align.CENTER)

    // 核心创作 2 列
    text(c, "你创造了什么", 72f, 566f, 40f, white, true)
    val items = listOf(
        "模型" to (s.core[CreationLedger.K_EXPORT_MODEL] ?: 0),
        "视频" to (s.core[CreationLedger.K_EXPORT_VIDEO] ?: 0),
        "AI 作品" to (s.core[CreationLedger.K_AI_GEN] ?: 0),
        "资源" to (s.core[CreationLedger.K_PLAZA_DL] ?: 0),
        "分享" to (s.core[CreationLedger.K_SHARE] ?: 0),
        "AR 渲染" to (s.core[CreationLedger.K_AR_SHOT] ?: 0)
    )
    items.forEachIndexed { i, item ->
        val cx = if (i % 2 == 0) 270f else 810f
        val cy = 664f + (i / 2) * 126f
        text(c, item.second.toString(), cx, cy, 58f, white, true, Paint.Align.CENTER)
        text(c, item.first, cx, cy + 38f, 26f, secondary, false, Paint.Align.CENTER)
    }

    // 24 小时柱状图
    val chartTop = 1090f
    text(c, "活跃节奏 · 24 小时", 72f, chartTop, 36f, white, true)
    val bars = s.hour24
    val maxV = (bars.maxOrNull() ?: 0).coerceAtLeast(1)
    val baseY = chartTop + 280f
    val left = 76f
    val step = (w - 152f) / 24f
    for (i in 0 until 24) {
        val v = bars[i]
        val bh = 12f + (v.toFloat() / maxV) * 176f
        val x = left + i * step + step * 0.18f
        val bw = step * 0.64f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = if (v > 0) (if (i == s.busiestHour) gold else accent) else 0x22FFFFFF
        c.drawRoundRect(x, baseY - bh, x + bw, baseY, 6f, 6f, p)
        if (i % 3 == 0) text(c, i.toString(), x + bw / 2f, baseY + 26f, 18f, tertiary,
            false, Paint.Align.CENTER)
    }

    // 52 周热力图
    val heatTop = chartTop + 380f
    text(c, "52 周创作日历", 72f, heatTop, 36f, white, true)
    val cols = 52
    val rows = 7
    val cell = 16f
    val gap = 3f
    val ox = 76f
    val oy = heatTop + 26f
    val maxH = s.heatMax.coerceAtLeast(1)
    val hp = Paint(Paint.ANTI_ALIAS_FLAG)
    for (col in 0 until cols) {
        for (row in 0 until rows) {
            val v = if (col < s.heat.size && row < s.heat[col].size) s.heat[col][row] else 0
            val a = if (v <= 0) 0.06f else (0.20f + (v.toFloat() / maxH).coerceIn(0f, 1f) * 0.72f)
            hp.color = if (v <= 0) 0x10FFFFFF else ((a * 255).toInt() shl 24) or (accent and 0x00FFFFFF)
            c.drawRoundRect(ox + col * (cell + gap), oy + row * (cell + gap),
                ox + col * (cell + gap) + cell, oy + row * (cell + gap) + cell, 4f, 4f, hp)
        }
    }

    // 最常用功能 Top5
    val featTop = heatTop + 300f
    text(c, "最常用的功能", 72f, featTop, 36f, white, true)
    val maxMs = (s.topFeatures.map { it.ms }.maxOrNull() ?: 0L).coerceAtLeast(1L)
    s.topFeatures.filter { it.ms > 0 }.take(5).forEachIndexed { i, f ->
        val y = featTop + 52f + i * 52f
        text(c, f.name, 76f, y, 24f, white)
        text(c, fmtDur(f.ms), w - 76f, y, 22f, secondary, false, Paint.Align.RIGHT)
        val bw = ((w - 152f) * (f.ms.toFloat() / maxMs)).coerceIn(8f, w - 152f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = ((if (i == 0) gold else accent) and 0x00FFFFFF) or (0xAA shl 24)
        c.drawRoundRect(76f, y + 12f, 76f + bw, y + 22f, 5f, 5f, p)
    }

    text(c, "共记录 ${s.totalEvents} 条事件 · 成功 ${s.okCount} · 失败 ${s.failCount}", 72f, h - 122f, 22f, tertiary)
    text(c, "数据来自本机，不上传 · Mineways", 72f, h - 76f, 24f, tertiary)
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
