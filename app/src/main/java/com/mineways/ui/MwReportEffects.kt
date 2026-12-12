package com.mineways.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 年度报告的 Canvas 动效层。
 *
 * 设计原则（转译自 impeccable / frontend-dev 技能，适配 Compose）：
 *  - 只动 transform/opacity 等价物：这里直接在 Canvas 里算坐标与 alpha，不触发重组布局。
 *  - 缓动用 expo-out / quart-out（真实减速），不用弹性回弹。
 *  - reduced-motion（spec.motion=false）：粒子静止、逐格立即点亮，不做无限循环。
 *  - 移动端粒子上限 100（技能硬指标）。
 *  - 所有颜色由调用方传 accent（MwTokens.Spec.accent），素材本身中性白，云控换色即跟随。
 */

/** expo-out：cubic-bezier(0.16, 1, 0.3, 1) 的近似，confident deceleration。 */
private val ExpoOut = Easing { t ->
    if (t >= 1f) 1f else (1f - Math.pow(2.0, -10.0 * t)).toFloat()
}

/** quart-out：cubic-bezier(0.25, 1, 0.5, 1)，smooth refined。 */
private val QuartOut = Easing { t -> 1f - (1f - t) * (1f - t) * (1f - t) * (1f - t) }

private data class Particle(
    val x: Float, val y: Float, val r: Float,
    val speed: Float, val phase: Float, val drift: Float, val alpha: Float
)

/** 白光粒子缓慢上浮 —— 装饰层，铺在页面背景上。 */
@Composable
fun ReportParticles(
    accent: Color,
    enabled: Boolean,
    count: Int = 60,
    modifier: Modifier = Modifier,
    scrollProvider: (() -> Float)? = null
) {
    val n = count.coerceAtMost(100)   // 移动端硬上限
    val particles = remember(n) {
        val rnd = Random(20261122)
        List(n) {
            Particle(
                x = rnd.nextFloat(), y = rnd.nextFloat(),
                r = 1.5f + rnd.nextFloat() * 3.5f,
                speed = 0.012f + rnd.nextFloat() * 0.03f,
                phase = rnd.nextFloat() * 6.28f,
                drift = 0.3f + rnd.nextFloat() * 0.7f,
                alpha = 0.15f + rnd.nextFloat() * 0.45f
            )
        }
    }
    val infinite = rememberInfiniteTransition(label = "reportParticles")
    val t by infinite.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "t"
    )
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // 视差：粒子随滚动反向缓移，远近层速度不同（scroll-driven，只改绘制坐标不触发布局）
        val par = if (enabled && scrollProvider != null) scrollProvider() else 0f
        for (p in particles) {
            val baseY = if (enabled) {
                val f = (p.y - t * p.speed) % 1f
                (if (f < 0f) f + 1f else f) * h
            } else p.y * h
            val hh = if (h <= 0f) 1f else h
            var shiftedY = (baseY - par * (0.06f + p.r * 0.02f)) % hh
            if (shiftedY < 0f) shiftedY += hh
            val xx = p.x * w + (if (enabled) sin(t * 6.28f + p.phase) * p.drift * 18f else 0f)
            drawCircle(
                color = accent.copy(alpha = p.alpha),
                radius = p.r,
                center = Offset(xx, shiftedY)
            )
        }
    }
}

/**
 * 网格逐格点亮 —— 屏2/屏3 用。lit 为已点亮格数，动画从 0 涨到 lit。
 * 每格错开延迟（stagger），总时长封顶。
 */
@Composable
fun ReportGridReveal(
    accent: Color,
    lit: Int,
    cols: Int,
    rows: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(lit, enabled) {
        if (enabled) {
            progress.animateTo(1f, animationSpec = tween(700, easing = QuartOut))
        } else {
            progress.snapTo(1f)   // reduced-motion：立即全亮
        }
    }
    val p = progress.value
    Canvas(modifier.fillMaxSize()) {
        val total = cols * rows
        val cellW = size.width / cols
        val cellH = size.height / rows
        val pad = cellW * 0.12f
        for (i in 0 until total) {
            // stagger：每格延迟 0..0.5 的进度窗口
            val start = (i.toFloat() / total) * 0.5f
            val local = ((p - start) / 0.5f).coerceIn(0f, 1f)
            val eased = QuartOut.transform(local)
            val isLit = i < lit
            val lineAlpha = 0.12f + 0.25f * eased
            val fillAlpha = if (isLit) 0.55f * eased else 0f
            val x = (i % cols) * cellW
            val y = (i / cols) * cellH
            drawRect(
                color = accent.copy(alpha = fillAlpha),
                topLeft = Offset(x + pad, y + pad),
                size = androidx.compose.ui.geometry.Size(cellW - pad * 2, cellH - pad * 2)
            )
            // 细线边框（中性白描边，不随 accent 染色过深）
            drawRect(
                color = Color.White.copy(alpha = lineAlpha),
                topLeft = Offset(x + pad, y + pad),
                size = androidx.compose.ui.geometry.Size(cellW - pad * 2, cellH - pad * 2),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f)
            )
        }
    }
}

/**
 * Signature moment：一道白光从底部升起，扫过封面后消散。
 * 只播一次（用 Animatable 而不是 infinite），是屏1的记忆点。
 * reduced-motion 时直接给一个静态的柔光带，不做位移。
 */
@Composable
fun ReportLightRise(
    accent: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(enabled) {
        if (enabled) p.animateTo(1f, animationSpec = tween(1500, easing = ExpoOut))
        else p.snapTo(1f)
    }
    val progress = p.value
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // 光带中心从底部移到顶部；尾部拖一条渐隐的光晕
        val cy = h * (1f - progress)
        val bandH = h * 0.28f
        for (i in 0..8) {
            val off = (i - 4) * (bandH / 9f)
            val yy = cy + off
            if (yy < 0f || yy > h) continue
            val falloff = 1f - (kotlin.math.abs(i - 4) / 4f)
            val alpha = 0.16f * falloff * falloff
            drawRect(
                color = accent.copy(alpha = alpha),
                topLeft = Offset(0f, yy),
                size = androidx.compose.ui.geometry.Size(w, bandH / 9f + 1f)
            )
        }
        // 光带前沿一条亮线
        val edgeAlpha = (1f - progress) * 0.5f + 0.12f
        drawLine(
            color = Color.White.copy(alpha = edgeAlpha),
            start = Offset(0f, cy), end = Offset(w, cy),
            strokeWidth = 1.5f
        )
    }
}

/**
 * 数字滚动：从 0 数到 target（quart-out 减速）。
 * "让数据活起来"的核心——数字不是跳出来，是被点亮的过程。
 * reduced-motion 直接显示终值。
 */
@Composable
fun CountUpText(
    target: Int,
    color: Color,
    enabled: Boolean,
    fontSize: androidx.compose.ui.unit.TextUnit = 44.sp,
    suffix: String = ""
) {
    val v = remember { Animatable(0f) }
    var shown by remember { mutableStateOf(0) }
    LaunchedEffect(target, enabled) {
        if (!enabled || target <= 0) {
            v.snapTo(target.toFloat())
            shown = target
            return@LaunchedEffect
        }
        v.animateTo(target.toFloat(), animationSpec = tween(900, easing = QuartOut)) {
            shown = value.toInt()
        }
        shown = target
    }
    Text(
        text = "$shown$suffix",
        color = color,
        fontSize = fontSize,
        fontWeight = FontWeight.Medium
    )
}

/**
 * 每日活跃折线图（样式参考系统用量页，配色改成本软件纯黑白光）。
 *
 * 8 个数据点（每 3 小时一桶），画法：
 *  - 横向虚线网格 100/75/50/25/0%
 *  - 折线 + 线下渐变填充（accent 高→透明）
 *  - 末端空心圆点（当前时段）
 *  - 进场从左到右描线（progress 截断），reduced-motion 直接全显
 *
 * @param points 每桶计数（>=0），内部按最大值归一化到 0..1
 */
@Composable
fun ReportDailyChart(
    points: IntArray,
    accent: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(points.joinToString(), enabled) {
        if (enabled) progress.animateTo(1f, animationSpec = tween(1100, easing = ExpoOut))
        else progress.snapTo(1f)
    }
    val p = progress.value
    val rightPad = 34f   // 右侧百分比文字留白（与 Canvas 内一致）
    val bottomPad = 22f

    // 图形层：Canvas 只画网格线/折线/填充/末端点；文字层用 Text 叠加，绕开 drawText 的 API 差异。
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val leftPad = 8f
            val topPad = 10f
            val plotW = (w - leftPad - rightPad).coerceAtLeast(1f)
            val plotH = (h - topPad - bottomPad).coerceAtLeast(1f)

            val dash = PathEffect.dashPathEffect(floatArrayOf(4f, 6f), 0f)
            for (i in 0..4) {
                val ratio = i / 4f
                val y = topPad + plotH * (1f - ratio)
                drawLine(
                    color = Color.White.copy(alpha = 0.13f),
                    start = Offset(leftPad, y), end = Offset(leftPad + plotW, y),
                    strokeWidth = 1f, pathEffect = dash
                )
            }
            val n = points.size.coerceAtLeast(2)
            val maxV = (points.maxOrNull() ?: 1).coerceAtLeast(1)
            val xs = FloatArray(n) { leftPad + plotW * (it.toFloat() / (n - 1)) }
            val ys = FloatArray(n) {
                val norm = points[it].toFloat() / maxV
                topPad + plotH * (1f - (0.04f + 0.96f * norm))
            }

            val drawn = (p * (n - 1))
            val full = drawn >= (n - 1).toFloat() - 0.001f
            val upto = kotlin.math.floor(drawn).toInt().coerceIn(0, n - 1)

            val fill = Path()
            fill.moveTo(xs[0], topPad + plotH)
            fill.lineTo(xs[0], ys[0])
            for (i in 1..upto) fill.lineTo(xs[i], ys[i])
            if (!full && upto < n - 1) {
                val frac = drawn - upto
                fill.lineTo(
                    xs[upto] + (xs[upto + 1] - xs[upto]) * frac,
                    ys[upto] + (ys[upto + 1] - ys[upto]) * frac
                )
            }
            val lastX = if (full) xs[n - 1] else {
                val frac = drawn - upto
                xs[upto] + (if (upto + 1 < n) (xs[upto + 1] - xs[upto]) * frac else 0f)
            }
            fill.lineTo(lastX, topPad + plotH)
            fill.close()
            drawPath(
                path = fill,
                brush = Brush.verticalGradient(
                    colors = listOf(accent.copy(alpha = 0.26f), accent.copy(alpha = 0.01f)),
                    startY = topPad, endY = topPad + plotH
                )
            )

            val line = Path()
            line.moveTo(xs[0], ys[0])
            for (i in 1..upto) line.lineTo(xs[i], ys[i])
            if (!full && upto < n - 1) {
                val frac = drawn - upto
                line.lineTo(
                    xs[upto] + (xs[upto + 1] - xs[upto]) * frac,
                    ys[upto] + (ys[upto + 1] - ys[upto]) * frac
                )
            }
            drawPath(
                path = line, color = accent,
                style = Stroke(width = 3f, cap = StrokeCap.Round,
                    join = androidx.compose.ui.graphics.StrokeJoin.Round)
            )

            if (p > 0.92f) {
                val tipAlpha = ((p - 0.92f) / 0.08f).coerceIn(0f, 1f)
                drawCircle(color = MwTokens.bg, radius = 7f,
                    center = Offset(xs[n - 1], ys[n - 1]))
                drawCircle(color = accent.copy(alpha = tipAlpha), radius = 7f,
                    center = Offset(xs[n - 1], ys[n - 1]), style = Stroke(width = 2.5f))
            }
        }

        // 右侧百分比：100/75/50/25/0，按网格 5 等分对齐
        androidx.compose.foundation.layout.Column(
            Modifier
                .fillMaxSize()
                .padding(top = 4.dp, bottom = bottomPad.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
        ) {
            for (v in listOf("100%", "75%", "50%", "25%", "0%")) {
                Text(v, color = MwTokens.textTertiary, fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.End))
            }
        }
        // 底部时间刻度：0/3/6/9/12/15/18/现在
        androidx.compose.foundation.layout.Row(
            Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(end = rightPad.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
        ) {
            for (lab in listOf("0", "3", "6", "9", "12", "15", "18", "现在")) {
                Text(lab, color = MwTokens.textTertiary, fontSize = 11.sp)
            }
        }
    }
}

/** 环形呼吸光晕 —— 中心焦点，第 05 镜头工具矩阵用。 */
@Composable
fun ReportHalo(
    accent: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "reportHalo")
    val pulse by infinite.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(2600, easing = QuartOut), RepeatMode.Reverse),
        label = "pulse"
    )
    val v = if (enabled) pulse else 0.5f
    Canvas(modifier.fillMaxSize()) {
        val cx = size.width / 2
        val cy = size.height / 2
        val base = minOf(size.width, size.height) * 0.18f
        for (i in 6 downTo 1) {
            val r = base + i * 22f + v * 14f
            drawCircle(
                color = accent.copy(alpha = (0.16f - i * 0.02f).coerceAtLeast(0.01f)),
                radius = r, center = Offset(cx, cy),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
            )
        }
    }
}
