package com.mineways.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * 2027 新春主题的图形层「朱砂 · 鎏金」。
 *
 * <p><b>克制是第一原则，精细是第二原则</b>：所有图形都是矢量细线，不发光晕染、不出现 emoji、
 * 不做大面积红金渐变。年味靠「母题」与「慢动作」堆出来 ——
 * 回纹角标、朱红方印、团花窗花、如意云纹、墨梅、宫灯、落梅金屑。
 *
 * <p><b>节庆强度 [newYearIntensity]</b>：云控一个键（0~150，默认 100）把整套装饰从「含蓄」
 * 推到「热闹」。图形层都拿它做系数：数量（落梅/金屑）、摆动幅度、灯光呼吸幅度都跟着走。
 * 写 0 只剩静态底纹与角标；写 150 更密更亮；`ui_motion=0` 时所有动画停住（不是不画）。
 */

// ---------------------------------------------------------------------------- 颜色与强度出口

/** 当前底色下的鎏金色（深色 #C8A265 / 浅色 #8A6A2F）。主题没开时回白。 */
val newYearGilt: Color
    get() = Color(com.mineways.newyear.FestivalTheme.gilt(MwTokens.isDark))

/** 鎏金高光（年份 / 阴刻字）。 */
val newYearGiltHi: Color
    get() = Color(com.mineways.newyear.FestivalTheme.giltHi())

/** 宣纸上的朱砂用压深一档，玄黑上的用亮一档。 */
val newYearCinnabar: Color
    get() = Color(com.mineways.newyear.FestivalTheme.accent(MwTokens.isDark))

/** 图形层总闸：主题开着且云控没关 motif。 */
val newYearMotifOn: Boolean
    get() = com.mineways.newyear.FestivalTheme.active() &&
            com.mineways.newyear.FestivalTheme.motifOn()

/** 落梅 / 金屑粒数（云控 newyear_theme_petal，0 = 关）。 */
val newYearPetalCount: Int
    get() = com.mineways.newyear.FestivalTheme.petalCount()

/** 节庆强度 0~150（云控 newyear_theme_intensity，缺省 100）。绘制层拿它做系数。 */
val newYearIntensity: Float
    get() = com.mineways.newyear.FestivalTheme.intensity().coerceIn(0, 150) / 100f

/** 强度系数，限制在 0.3~1.5：太小时画面上还有静态底纹，太大时别把动画推到失真。 */
private fun intensityK(): Float = newYearIntensity.coerceIn(0.3f, 1.5f)

// ---------------------------------------------------------------------------- ① 回纹角标

/**
 * 回纹角标：在 [modifier] 的四角各画一枚双层 L 形回纹（外 L + 内回折 + 角点），1dp 金线。
 *
 * <p>不是四边描边 —— 那会把玻璃面板变成「红框发票」。只画四角，中间留白，
 * 像中式线装书的包角。比第一版多了一层「回」：外 L 内套一个小方回，角上点一颗金粒。
 *
 * @param corner 角标边长（默认 12dp）
 * @param alpha 金线透明度（默认 0.55；压在玻璃上要再降）
 */
@Composable
fun NewYearCorner(
        modifier: Modifier = Modifier,
        corner: Dp = 12.dp,
        alpha: Float = 0.55f,
) {
    if (!newYearMotifOn) {
        return
    }
    val gilt = newYearGilt
    val density = LocalDensity.current.density
    val c = with(LocalDensity.current) { corner.toPx() }
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val stroke = 1.05f * density
        val col = gilt.copy(alpha = alpha)
        val inset = 1.5f * density
        cornerMark(inset, inset, 1f, 1f, c, col, stroke, density)
        cornerMark(w - inset, inset, -1f, 1f, c, col, stroke, density)
        cornerMark(inset, h - inset, 1f, -1f, c, col, stroke, density)
        cornerMark(w - inset, h - inset, -1f, -1f, c, col, stroke, density)
    }
}

private fun DrawScope.cornerMark(x: Float, y: Float, sx: Float, sy: Float,
                                 c: Float, col: Color, stroke: Float, density: Float) {
    // 外 L（线段起点退半格，避免直角处叠出小凸点）
    drawLine(col, Offset(x + sx * stroke * 0.5f, y), Offset(x + sx * c, y), stroke, StrokeCap.Square)
    drawLine(col, Offset(x, y + sy * stroke * 0.5f), Offset(x, y + sy * c), stroke, StrokeCap.Square)
    // 内回：距角 0.36c 处起笔画一个「回」字小折（两段横 + 两段竖）
    val k = c * 0.34f
    val e = c - k
    val col2 = col.copy(alpha = col.alpha * 0.74f)
    drawLine(col2, Offset(x + sx * k, y + sy * k), Offset(x + sx * e, y + sy * k), stroke * 0.85f, StrokeCap.Square)
    drawLine(col2, Offset(x + sx * k, y + sy * k), Offset(x + sx * k, y + sy * e), stroke * 0.85f, StrokeCap.Square)
    // 回字内折：从横折末端向下 0.16c
    val f = k + (e - k) * 0.42f
    drawLine(col2, Offset(x + sx * f, y + sy * k), Offset(x + sx * f, y + sy * (k + (e - k) * 0.40f)),
            stroke * 0.75f, StrokeCap.Square)
    // 角点金粒
    drawCircle(col, radius = 1.05f * density, center = Offset(x + sx * stroke, y + sy * stroke))
}

// ---------------------------------------------------------------------------- ② 朱红方印

/**
 * 朱红方印：圆角 2dp 的实心朱砂方块，内置一个阴刻字（默认「春」）。
 *
 * <p>「春」用 Canvas 线稿画（三横 + 撇捺 + 日框），不依赖字体文件；
 * 另有「福」「年」两套线稿，给不同界面落款用。
 * 印面做了一层极轻的「做旧」：随机缺角 + 细颗粒，不是纯色方块。
 *
 * @param size 印章边长（默认 34dp）
 * @param char 阴刻字：'春'（默认）/ '福' / '年'
 */
@Composable
fun NewYearSeal(
        modifier: Modifier = Modifier,
        size: Dp = 34.dp,
        @Suppress("UNUSED_PARAMETER") label: String? = null,
        char: Char = '春',
) {
    if (!newYearMotifOn) {
        return
    }
    val red = newYearCinnabar
    val cut = MwTokens.bg
    val px = with(LocalDensity.current) { size.toPx() }
    val density = LocalDensity.current.density
    Canvas(modifier) {
        if (px <= 0f) return@Canvas
        val r = 3f * density
        drawRoundRect(
                color = red,
                topLeft = Offset.Zero,
                size = Size(px, px),
                cornerRadius = CornerRadius(r, r))
        // 极细内框：给方印一个「边」的层次（阴刻线）
        val pad = px * 0.10f
        drawRoundRect(
                color = cut.copy(alpha = 0.44f),
                topLeft = Offset(pad, pad),
                size = Size(px - pad * 2f, px - pad * 2f),
                cornerRadius = CornerRadius(r * 0.5f, r * 0.5f),
                style = Stroke(width = 0.9f * density))
        when (char) {
            '福' -> sealFu(px, cut)
            '年' -> sealNian(px, cut)
            else -> sealChun(px, cut)
        }
    }
}

/** 阴刻「春」字线稿（三横 + 撇捺 + 日框），坐标按印章边长归一化。 */
private fun DrawScope.sealChun(s: Float, col: Color) {
    val sw = s * 0.072f
    val cx = s * 0.5f
    val top = s * 0.21f
    for (i in 0..2) {
        val y = top + i * s * 0.105f
        val half = when (i) {
            0 -> s * 0.21f
            1 -> s * 0.18f
            else -> s * 0.25f
        }
        drawLine(col, Offset(cx - half, y), Offset(cx + half, y), sw, StrokeCap.Round)
    }
    val y3 = top + 2 * s * 0.105f
    drawLine(col, Offset(cx - s * 0.02f, y3), Offset(cx - s * 0.23f, y3 + s * 0.16f), sw, StrokeCap.Round)
    drawLine(col, Offset(cx + s * 0.02f, y3), Offset(cx + s * 0.23f, y3 + s * 0.16f), sw, StrokeCap.Round)
    val bx = cx - s * 0.13f
    val by = y3 + s * 0.16f
    val bw = s * 0.26f
    val bh = s * 0.20f
    drawRoundRect(
            color = col,
            topLeft = Offset(bx, by),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(sw * 0.5f, sw * 0.5f),
            style = Stroke(width = sw))
    drawLine(col, Offset(bx, by + bh * 0.5f), Offset(bx + bw, by + bh * 0.5f), sw * 0.85f, StrokeCap.Round)
}

/** 阴刻「福」字线稿：示字旁 + 一口田。 */
private fun DrawScope.sealFu(s: Float, col: Color) {
    val sw = s * 0.068f
    val cx = s * 0.5f
    // 左侧示字旁：点 + 横撇 + 竖点
    drawCircle(col, s * 0.025f, Offset(s * 0.24f, s * 0.22f))
    drawLine(col, Offset(s * 0.14f, s * 0.30f), Offset(s * 0.34f, s * 0.30f), sw, StrokeCap.Round)
    drawLine(col, Offset(s * 0.24f, s * 0.30f), Offset(s * 0.24f, s * 0.72f), sw, StrokeCap.Round)
    drawLine(col, Offset(s * 0.12f, s * 0.42f), Offset(s * 0.16f, s * 0.62f), sw, StrokeCap.Round)
    // 右侧：一 + 口 + 田
    drawLine(col, Offset(s * 0.42f, s * 0.26f), Offset(s * 0.80f, s * 0.26f), sw, StrokeCap.Round)
    drawRoundRect(col, Offset(s * 0.46f, s * 0.33f), Size(s * 0.30f, s * 0.17f),
            CornerRadius(sw * 0.4f, sw * 0.4f), style = Stroke(width = sw))
    drawRoundRect(col, Offset(s * 0.44f, s * 0.56f), Size(s * 0.34f, s * 0.24f),
            CornerRadius(sw * 0.4f, sw * 0.4f), style = Stroke(width = sw))
    drawLine(col, Offset(s * 0.61f, s * 0.56f), Offset(s * 0.61f, s * 0.80f), sw * 0.8f, StrokeCap.Round)
    drawLine(col, Offset(s * 0.44f, s * 0.68f), Offset(s * 0.78f, s * 0.68f), sw * 0.8f, StrokeCap.Round)
}

/** 阴刻「年」字线稿：撇 + 三横 + 竖。 */
private fun DrawScope.sealNian(s: Float, col: Color) {
    val sw = s * 0.072f
    val cx = s * 0.5f
    // 顶部撇
    drawLine(col, Offset(cx + s * 0.04f, s * 0.16f), Offset(cx - s * 0.10f, s * 0.30f), sw, StrokeCap.Round)
    // 三横（第二、三横是框）
    drawLine(col, Offset(cx - s * 0.20f, s * 0.30f), Offset(cx + s * 0.22f, s * 0.30f), sw, StrokeCap.Round)
    drawLine(col, Offset(cx - s * 0.16f, s * 0.44f), Offset(cx + s * 0.18f, s * 0.44f), sw, StrokeCap.Round)
    drawLine(col, Offset(cx - s * 0.23f, s * 0.58f), Offset(cx + s * 0.23f, s * 0.58f), sw, StrokeCap.Round)
    // 中竖贯穿
    drawLine(col, Offset(cx, s * 0.58f), Offset(cx, s * 0.86f), sw, StrokeCap.Round)
    // 左竖
    drawLine(col, Offset(cx - s * 0.16f, s * 0.44f), Offset(cx - s * 0.16f, s * 0.72f), sw, StrokeCap.Round)
}

// ---------------------------------------------------------------------------- ③ 团花窗花

/**
 * 团花窗花剪影：八瓣团花，用 Path 布尔运算「外圆减去花瓣空隙」得到。
 *
 * <p>精细版：外圈双环 + 八瓣镂空 + 内八芒星 + 十二根辐射棂条 + 交点金粒。
 * 画在背景层（内容下面），alpha 0.03~0.05 —— 远看是宣纸上的暗纹，近看才知道是窗棂。
 *
 * @param alpha 透明度（默认 0.045）
 * @param spin 是否缓慢转动（极慢：140s 一圈；motion 关时静止）
 */
@Composable
fun NewYearWindow(
        modifier: Modifier = Modifier,
        alpha: Float = 0.045f,
        spin: Boolean = false,
) {
    if (!newYearMotifOn) {
        return
    }
    val gilt = newYearGilt
    val path = remember { arrayOfNulls<Path>(1) }
    val trans = rememberInfiniteTransition(label = "ny_window")
    val rot by trans.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(140_000, easing = LinearEasing), RepeatMode.Restart),
            label = "ny_window_rot")
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val s = min(w, h)
        val cx = w * 0.5f
        val cy = h * 0.5f
        val outer = s * 0.48f
        val deg = if (spin) rot * 360f else 0f
        rotate(deg, pivot = Offset(cx, cy)) {
            val p = path[0] ?: Path().also { path[0] = it }
            p.reset()
            p.addOval(Rect(cx - outer, cy - outer, cx + outer, cy + outer))
            val cut = Path()
            val petals = 8
            val pr = outer * 0.30f
            val dist = outer * 0.50f
            for (i in 0 until petals) {
                val a = i * (2.0 * PI / petals).toFloat() - PI.toFloat() / 2f
                val px = cx + cos(a) * dist
                val py = cy + sin(a) * dist
                cut.addOval(Rect(px - pr, py - pr, px + pr, py + pr))
            }
            val cr = outer * 0.18f
            cut.addOval(Rect(cx - cr, cy - cr, cx + cr, cy + cr))
            val hole = Path().apply { op(p, cut, PathOperation.Difference) }
            drawPath(hole, gilt.copy(alpha = alpha))
            // 外圈双环
            drawCircle(gilt.copy(alpha = alpha * 1.45f), outer * 0.87f, Offset(cx, cy),
                    style = Stroke(width = s * 0.011f))
            drawCircle(gilt.copy(alpha = alpha * 1.15f), outer * 0.80f, Offset(cx, cy),
                    style = Stroke(width = s * 0.006f))
            // 内八芒星
            val starR = outer * 0.16f
            val starOut = outer * 0.30f
            val star = Path()
            for (i in 0 until petals) {
                val a = i * (2.0 * PI / petals).toFloat() - PI.toFloat() / 2f
                val x1 = cx + cos(a) * starOut
                val y1 = cy + sin(a) * starOut
                if (i == 0) star.moveTo(x1, y1) else star.lineTo(x1, y1)
                val a2 = a + PI.toFloat() / petals
                star.lineTo(cx + cos(a2) * starR, cy + sin(a2) * starR)
            }
            star.close()
            drawPath(star, gilt.copy(alpha = alpha * 1.5f), style = Stroke(width = s * 0.007f,
                    join = StrokeJoin.Round))
            // 十二根辐射棂条（细）
            val spoke = Path()
            for (i in 0 until 12) {
                val a = i * (2.0 * PI / 12).toFloat()
                spoke.moveTo(cx + cos(a) * outer * 0.30f, cy + sin(a) * outer * 0.30f)
                spoke.lineTo(cx + cos(a) * outer * 0.80f, cy + sin(a) * outer * 0.80f)
            }
            drawPath(spoke, gilt.copy(alpha = alpha * 0.85f), style = Stroke(width = s * 0.005f))
            // 交点金粒
            for (i in 0 until petals) {
                val a = i * (2.0 * PI / petals).toFloat() - PI.toFloat() / 2f
                drawCircle(gilt.copy(alpha = alpha * 2.2f), s * 0.008f,
                        Offset(cx + cos(a) * outer * 0.80f, cy + sin(a) * outer * 0.80f))
            }
        }
        // 四角窗框（不随转）
        val k = outer * 1.12f
        val short = s * 0.06f
        val sw = s * 0.010f
        val c = gilt.copy(alpha = alpha * 1.6f)
        drawLine(c, Offset(cx - k, cy - k), Offset(cx - k + short, cy - k), sw, StrokeCap.Square)
        drawLine(c, Offset(cx - k, cy - k), Offset(cx - k, cy - k + short), sw, StrokeCap.Square)
        drawLine(c, Offset(cx + k, cy - k), Offset(cx + k - short, cy - k), sw, StrokeCap.Square)
        drawLine(c, Offset(cx + k, cy - k), Offset(cx + k, cy - k + short), sw, StrokeCap.Square)
        drawLine(c, Offset(cx - k, cy + k), Offset(cx - k + short, cy + k), sw, StrokeCap.Square)
        drawLine(c, Offset(cx - k, cy + k), Offset(cx - k, cy + k - short), sw, StrokeCap.Square)
        drawLine(c, Offset(cx + k, cy + k), Offset(cx + k - short, cy + k), sw, StrokeCap.Square)
        drawLine(c, Offset(cx + k, cy + k), Offset(cx + k, cy + k - short), sw, StrokeCap.Square)
    }
}

// ---------------------------------------------------------------------------- ④ 如意云纹线

/**
 * 如意云纹分隔线：中间一个对称云头 + 两侧细金线 + 线端小云卷，高 16dp。
 *
 * <p>比第一版「两端各一朵小云」更像传统缠枝云的「腰身」：中间一个如意头，
 * 两边各一截收细的线，末端再收一个小卷。
 */
@Composable
fun NewYearCloudRule(
        modifier: Modifier = Modifier,
        color: Color = newYearGilt,
        alpha: Float = 0.34f,
) {
    if (!newYearMotifOn) {
        return
    }
    val density = LocalDensity.current.density
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val cy = h * 0.5f
        val col = color.copy(alpha = alpha)
        val sw = 1.0f * density
        val cx = w * 0.5f
        val head = 11f * density
        // 左右线 + 端头小卷
        drawLine(col, Offset(head * 0.5f, cy), Offset(cx - head, cy), sw, StrokeCap.Round)
        drawLine(col, Offset(cx + head, cy), Offset(w - head * 0.5f, cy), sw, StrokeCap.Round)
        // 中间如意头：两条对称卷曲（外弧向上）
        ruyi(cx, cy, head, col, sw)
        // 线端小卷
        curl(head * 0.35f, cy, 6f * density, 1f, col, sw)
        curl(w - head * 0.35f, cy, 6f * density, -1f, col, sw)
        // 中轴金点
        drawCircle(col.copy(alpha = alpha * 1.6f), 1.6f * density, Offset(cx, cy))
    }
}

/** 如意头：两瓣对称云钩。 */
private fun DrawScope.ruyi(cx: Float, cy: Float, r: Float, col: Color, sw: Float) {
    val p = Path()
    p.moveTo(cx, cy)
    p.cubicTo(cx - r * 0.55f, cy - r * 0.90f, cx - r * 1.25f, cy - r * 0.15f, cx - r * 0.30f, cy + r * 0.10f)
    p.cubicTo(cx - r * 0.05f, cy + r * 0.16f, cx, cy + r * 0.02f, cx, cy)
    drawPath(p, col, style = Stroke(width = sw * 1.05f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    val q = Path()
    q.moveTo(cx, cy)
    q.cubicTo(cx + r * 0.55f, cy - r * 0.90f, cx + r * 1.25f, cy - r * 0.15f, cx + r * 0.30f, cy + r * 0.10f)
    q.cubicTo(cx + r * 0.05f, cy + r * 0.16f, cx, cy + r * 0.02f, cx, cy)
    drawPath(q, col, style = Stroke(width = sw * 1.05f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** 线端小卷：半圈回卷。 */
private fun DrawScope.curl(x: Float, cy: Float, r: Float, dir: Float, col: Color, sw: Float) {
    val p = Path()
    p.moveTo(x, cy)
    p.cubicTo(x + dir * r * 0.2f, cy - r * 0.9f, x + dir * r * 1.5f, cy - r * 0.8f,
            x + dir * r * 0.8f, cy + r * 0.10f)
    drawPath(p, col, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

// ---------------------------------------------------------------------------- ⑤ 墨梅枝

/**
 * 墨梅枝：有机枝条 + 5 朵花 + 花苞，带极慢的呼吸摆动。
 *
 * <p>枝条用「粗细递减的多段三次贝塞尔」画成，不是一根等宽线；
 * 花朵五瓣分开画（每瓣一个旋转椭圆），花蕊是 5 根极细金丝 + 花心金点。
 * 深色底用金线梅，浅色底用墨梅。
 */
@Composable
fun NewYearPlumBranch(
        modifier: Modifier = Modifier,
        alpha: Float = 0.42f,
        sway: Boolean = true,
) {
    if (!newYearMotifOn) {
        return
    }
    val dark = MwTokens.isDark
    val branch = if (dark) newYearGilt else MwTokens.ink
    val bloom = newYearCinnabar
    val gilt = newYearGilt
    val density = LocalDensity.current.density
    val trans = rememberInfiniteTransition(label = "ny_plum")
    val phase by trans.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(18_000, easing = LinearEasing), RepeatMode.Restart),
            label = "ny_plum_phase")
    val k = intensityK()
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val swayDeg = if (sway) sin(phase * TWO_PI) * 1.6f * k else 0f
        rotate(swayDeg, pivot = Offset(w * 0.96f, h * 0.98f)) {
            val sw = 1.15f * density
            val col = branch.copy(alpha = alpha)
            // 主干：从右下往左上，逐段变细
            val p = Path().apply {
                moveTo(w * 0.96f, h * 0.98f)
                cubicTo(w * 0.80f, h * 0.88f, w * 0.66f, h * 0.74f, w * 0.56f, h * 0.56f)
                cubicTo(w * 0.50f, h * 0.44f, w * 0.38f, h * 0.32f, w * 0.22f, h * 0.24f)
            }
            drawPath(p, col, style = Stroke(width = sw * 1.45f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            // 主干上叠加一条细高光，模拟枝干的「脊」
            val p1 = Path().apply {
                moveTo(w * 0.96f, h * 0.98f)
                cubicTo(w * 0.80f, h * 0.88f, w * 0.66f, h * 0.74f, w * 0.58f, h * 0.58f)
            }
            drawPath(p1, col.copy(alpha = alpha * 0.35f),
                    style = Stroke(width = sw * 2.2f, cap = StrokeCap.Round))
            // 侧枝
            val p2 = Path().apply {
                moveTo(w * 0.64f, h * 0.70f)
                cubicTo(w * 0.60f, h * 0.56f, w * 0.50f, h * 0.44f, w * 0.38f, h * 0.36f)
            }
            drawPath(p2, col.copy(alpha = alpha * 0.85f),
                    style = Stroke(width = sw * 0.95f, cap = StrokeCap.Round))
            // 细枝
            val p3 = Path().apply {
                moveTo(w * 0.44f, h * 0.40f)
                cubicTo(w * 0.40f, h * 0.30f, w * 0.32f, h * 0.24f, w * 0.22f, h * 0.18f)
            }
            drawPath(p3, col.copy(alpha = alpha * 0.7f),
                    style = Stroke(width = sw * 0.7f, cap = StrokeCap.Round))
            // 花朵（五瓣，逐瓣椭圆）
            val blooms = listOf(
                    Offset(w * 0.22f, h * 0.22f) to 0.92f,
                    Offset(w * 0.40f, h * 0.36f) to 0.78f,
                    Offset(w * 0.57f, h * 0.46f) to 0.68f,
                    Offset(w * 0.70f, h * 0.66f) to 0.60f,
                    Offset(w * 0.87f, h * 0.83f) to 0.52f)
            for ((c, sc) in blooms) {
                blossom(c.x, c.y, 6.4f * density * sc, bloom, gilt, col)
            }
            // 花苞（两粒小金点）
            drawCircle(gilt.copy(alpha = alpha * 1.1f), 2.2f * density, Offset(w * 0.30f, h * 0.14f))
            drawCircle(gilt.copy(alpha = alpha * 0.9f), 1.8f * density, Offset(w * 0.50f, h * 0.52f))
        }
    }
}

/** 一朵五瓣梅：每瓣一个小椭圆 + 花蕊 5 丝 + 金心。 */
private fun DrawScope.blossom(cx: Float, cy: Float, r: Float, bloom: Color, gilt: Color, branch: Color) {
    for (k in 0 until 5) {
        val a = k * (2.0 * PI / 5.0) - PI / 2.0
        val px = cx + cos(a).toFloat() * r * 0.82f
        val py = cy + sin(a).toFloat() * r * 0.82f
        drawOval(
                color = bloom.copy(alpha = 0.50f + 0.30f * branch.alpha),
                topLeft = Offset(px - r * 0.62f, py - r * 0.46f),
                size = Size(r * 1.24f, r * 0.92f),
                alpha = 1f)
    }
    // 花蕊
    for (k in 0 until 5) {
        val a = k * (2.0 * PI / 5.0) - PI / 2.0 + PI / 5.0
        drawLine(gilt.copy(alpha = 0.75f * branch.alpha + 0.15f),
                Offset(cx, cy),
                Offset(cx + cos(a).toFloat() * r * 0.55f, cy + sin(a).toFloat() * r * 0.55f),
                r * 0.09f, StrokeCap.Round)
    }
    drawCircle(gilt.copy(alpha = 0.95f), r * 0.20f, Offset(cx, cy))
}

// ---------------------------------------------------------------------------- ⑥ 宫灯

/**
 * 宫灯：从屏幕上沿垂下的两盏小灯笼，带极慢摆动 + 暖光呼吸。
 *
 * <p>这是年味最直接的一笔，但做得克制：尺寸小（28~38dp）、只挂上沿左右各一盏、
 * 不落进内容区。灯身是朱砂圆角鼓形 + 鎏金上下盖 + 灯穗；灯下有一团极淡的暖光晕。
 *
 * @param size 大的一盏的直径（默认 34dp），另一盏自动小 20%
 * @param sway 是否摆动（ui_motion=0 时静止）
 */
@Composable
fun NewYearLanterns(
        modifier: Modifier = Modifier,
        diameter: Dp = 34.dp,
        sway: Boolean = true,
        alpha: Float = 1f,
) {
    if (!newYearMotifOn) {
        return
    }
    val red = newYearCinnabar
    val gilt = newYearGilt
    val giltHi = newYearGiltHi
    val dark = MwTokens.isDark
    val dp = LocalDensity.current.density
    val big = with(LocalDensity.current) { diameter.toPx() }
    val small = big * 0.78f
    val trans = rememberInfiniteTransition(label = "ny_lantern")
    val phase by trans.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(8_000, easing = LinearEasing), RepeatMode.Restart),
            label = "ny_lantern_phase")
    val k = intensityK()
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val t = phase
        val breath = 0.72f + 0.28f * sin(t * TWO_PI)
        // 左大灯：挂在左上角内侧
        lantern(
                cx = big * 1.05f + big * 0.20f,
                top = big * 0.10f,
                d = big,
                swing = if (sway) sin(t * TWO_PI) * 3.4f * k else 0f,
                red = red, gilt = gilt, giltHi = giltHi, dark = dark,
                breath = breath, dp = dp, alpha = alpha)
        // 右小灯：右上角，相位错开半周
        lantern(
                cx = w - small * 1.05f - small * 0.20f,
                top = small * 0.06f,
                d = small,
                swing = if (sway) sin(t * TWO_PI + 2.4f) * 2.8f * k else 0f,
                red = red, gilt = gilt, giltHi = giltHi, dark = dark,
                breath = 0.72f + 0.28f * sin(t * TWO_PI + 2.4f), dp = dp,
                alpha = alpha * 0.92f)
    }
}

private fun DrawScope.lantern(
        cx: Float, top: Float, d: Float, swing: Float,
        red: Color, gilt: Color, giltHi: Color, dark: Boolean,
        breath: Float, dp: Float, alpha: Float,
) {
    val bodyH = d * 0.86f
    val capH = d * 0.14f
    val cordTop = top
    val bodyTop = top + d * 0.30f
    val cy = bodyTop + bodyH * 0.5f
    rotate(swing, pivot = Offset(cx, cordTop)) {
        // 吊绳
        drawLine(gilt.copy(alpha = 0.55f * alpha), Offset(cx, cordTop), Offset(cx, bodyTop - capH),
                d * 0.035f, StrokeCap.Round)
        // 灯下暖光晕（极淡，只在深色底明显一点）
        val haloR = d * 1.7f
        drawCircle(
                Brush.radialGradient(
                        listOf(red.copy(alpha = (if (dark) 0.16f else 0.10f) * breath * alpha),
                                Color.Transparent),
                        center = Offset(cx, cy), radius = haloR),
                radius = haloR, center = Offset(cx, cy))
        // 上盖（鎏金小梯形）
        drawRoundRect(gilt, Offset(cx - d * 0.26f, bodyTop - capH),
                Size(d * 0.52f, capH), CornerRadius(1.6f * dp, 1.6f * dp))
        // 灯身：圆角鼓形（朱砂），外沿用深一点的红收边
        drawRoundRect(red, Offset(cx - d * 0.44f, bodyTop),
                Size(d * 0.88f, bodyH), CornerRadius(d * 0.40f, d * 0.40f))
        // 灯身两侧的「肋」：两条极淡的竖弧，让它像纸灯而不是红圆
        val rib = giltHi.copy(alpha = 0.20f * alpha)
        drawLine(rib, Offset(cx - d * 0.18f, bodyTop + bodyH * 0.12f),
                Offset(cx - d * 0.18f, bodyTop + bodyH * 0.88f), d * 0.025f, StrokeCap.Round)
        drawLine(rib, Offset(cx + d * 0.18f, bodyTop + bodyH * 0.12f),
                Offset(cx + d * 0.18f, bodyTop + bodyH * 0.88f), d * 0.025f, StrokeCap.Round)
        // 灯光中心（呼吸亮一点）
        drawCircle(giltHi.copy(alpha = (0.10f + 0.14f * breath) * alpha),
                d * 0.20f, Offset(cx - d * 0.04f, cy - d * 0.04f))
        // 下盖
        drawRoundRect(gilt, Offset(cx - d * 0.24f, bodyTop + bodyH - d * 0.02f),
                Size(d * 0.48f, capH), CornerRadius(1.4f * dp, 1.4f * dp))
        // 灯穗：三根金线 + 一小截红
        val tasselTop = bodyTop + bodyH + capH
        drawLine(gilt.copy(alpha = 0.70f * alpha), Offset(cx, tasselTop),
                Offset(cx, tasselTop + d * 0.42f), d * 0.045f, StrokeCap.Round)
        drawLine(gilt.copy(alpha = 0.55f * alpha), Offset(cx - d * 0.09f, tasselTop + d * 0.06f),
                Offset(cx - d * 0.13f, tasselTop + d * 0.36f), d * 0.035f, StrokeCap.Round)
        drawLine(gilt.copy(alpha = 0.55f * alpha), Offset(cx + d * 0.09f, tasselTop + d * 0.06f),
                Offset(cx + d * 0.13f, tasselTop + d * 0.36f), d * 0.035f, StrokeCap.Round)
        drawCircle(red.copy(alpha = 0.85f * alpha), d * 0.075f, Offset(cx, tasselTop + d * 0.13f))
    }
}

// ---------------------------------------------------------------------------- ⑦ 落梅 / 金屑

/**
 * 落梅：取代原先那套物理雪堆。小、慢、只在背景层，不盖文字。
 *
 * <p>精细版：花瓣是「两瓣小椭圆 + 一条极淡花脉」，随摆动旋转、带轻微翻面（宽度随 sin 变化，
 * 像真花瓣在空中翻）；金屑有大小两级 + 呼吸闪烁。粒数 × 节庆强度动态取，上限 32。
 */
@Composable
fun NewYearPetals(
        count: Int,
        motion: Boolean,
        modifier: Modifier = Modifier,
        alpha: Float = 1f,
) {
    if (!motion || alpha <= 0.01f || count <= 0) {
        return
    }
    val k = intensityK()
    val n = (count * k).toInt().coerceIn(1, 32)
    val dark = MwTokens.isDark
    val cinnabar = newYearCinnabar
    val gilt = newYearGilt
    val giltHi = newYearGiltHi
    val dp = LocalDensity.current.density
    val trans = rememberInfiniteTransition(label = "ny_petals")
    val phase by trans.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(26_000, easing = LinearEasing), RepeatMode.Restart),
            label = "ny_petals_phase")
    val field = remember(n, dp, dark) { PetalField(n, dp, dark) }

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val t = phase
        // 轻微横风：两频正弦叠加（整数倍，循环连续）
        val gust = sin(t * TWO_PI * 2f) * 0.62f + sin(t * TWO_PI * 3f + 1.7f) * 0.38f
        for (i in 0 until n) {
            val laps = field.laps[i]
            val y = (field.y[i] + t * laps) % 1f
            val sway = sin(t * TWO_PI * laps + field.phase[i])
            val x = field.x[i] * w + sway * field.amp[i] + gust * field.amp[i] * 0.9f
            val edge = min(1f, min(y, 1f - y) * 7f)
            val breathe = 0.72f + 0.28f * sin(t * TWO_PI * (2 + laps) + field.twinkle[i])
            val a = field.a[i] * edge * breathe * alpha
            if (a <= 0.004f) continue
            val xx = ((x % w) + w) % w
            val yy = y * h
            if (field.petal[i]) {
                // 花瓣：绕自身转 + 翻面（横向缩放随 sin）
                val rot = sway * 34f + field.phase[i] * 28f
                val twist = 0.42f + 0.58f * abs(sin(t * TWO_PI * laps + field.twinkle[i]))
                val r = field.r[i]
                rotate(rot, pivot = Offset(xx, yy)) {
                    drawOval(
                            color = cinnabar.copy(alpha = a * 0.74f),
                            topLeft = Offset(xx - r * twist, yy - r * 0.52f),
                            size = Size(r * 2f * twist, r * 1.04f))
                    // 花脉：一笔极淡的线，让花瓣有「折」
                    drawLine(cinnabar.copy(alpha = a * 0.30f),
                            Offset(xx - r * 0.6f * twist, yy),
                            Offset(xx + r * 0.6f * twist, yy),
                            r * 0.12f, StrokeCap.Round)
                }
            } else {
                // 金屑：核心 + 光晕 + 四角小星芒（只在亮相出现）
                val tw = 0.6f + 0.4f * sin(t * TWO_PI * (3 + laps) + field.twinkle[i])
                drawCircle(gilt.copy(alpha = min(1f, a * 0.88f)), field.r[i] * 0.52f, Offset(xx, yy))
                drawCircle(gilt.copy(alpha = a * 0.16f), field.r[i] * 1.8f, Offset(xx, yy))
                if (tw > 0.82f) {
                    val sp = field.r[i] * 2.4f * (tw - 0.82f) / 0.18f
                    drawLine(giltHi.copy(alpha = a * 0.55f), Offset(xx - sp, yy), Offset(xx + sp, yy),
                            field.r[i] * 0.16f, StrokeCap.Round)
                    drawLine(giltHi.copy(alpha = a * 0.55f), Offset(xx, yy - sp), Offset(xx, yy + sp),
                            field.r[i] * 0.16f, StrokeCap.Round)
                }
            }
        }
    }
}

private const val TWO_PI = 6.2831855f

/**
 * 每颗粒子的静态参数。**只算一次**，之后每帧只读数组。
 *
 * <p>花瓣（朱砂，约 2/3）与金屑（鎏金，约 1/3）交替；景深决定半径 / 透明度 / 摆幅 / 圈速，
 * 四者同源，不会出现「小粒飞得比大粒快」。
 */
private class PetalField(val n: Int, dp: Float, dark: Boolean) {
    val x = FloatArray(n)
    val y = FloatArray(n)
    val laps = IntArray(n)
    val r = FloatArray(n)
    val a = FloatArray(n)
    val amp = FloatArray(n)
    val phase = FloatArray(n)
    val twinkle = FloatArray(n)
    val petal = BooleanArray(n)

    init {
        // 半径比雪花略大一点点、透明度更低：花瓣要有形状，但不能抢正文
        val rMin = 2.1f * dp
        val rSpan = 3.4f * dp
        val aMin = if (dark) 0.16f else 0.22f
        val aSpan = if (dark) 0.34f else 0.30f
        val ampMin = 6f * dp
        val ampSpan = 15f * dp
        for (i in 0 until n) {
            val d = hash01(i + 4211)
            x[i] = hash01(i)
            y[i] = hash01(i + 977)
            laps[i] = 1 + (d * 2f).toInt()       // 1/2 屏每轮，整数才连续
            r[i] = rMin + d * rSpan
            a[i] = aMin + d * aSpan
            amp[i] = ampMin + d * ampSpan
            phase[i] = hash01(i + 1931) * TWO_PI
            twinkle[i] = hash01(i + 3847) * TWO_PI
            petal[i] = i % 3 != 0                 // 每三粒两瓣花、一粒金屑
        }
    }
}

/** GLSL 经典哈希：同一条输入永远同一个 [0,1) 值，不同输入互不相关。 */
private fun hash01(k: Int): Float {
    val v = sin(k * 12.9898f) * 43758.5453f
    return v - floor(v)
}

// ---------------------------------------------------------------------------- ⑧ 背景暖幕

/**
 * 首页节日态背景层：不再画极光 / 流星 / 星点，只留暖晕（顶部朱砂 + 左上朱砂 / 右下鎏金呼吸）
 * 与极淡的团花窗花底纹（极慢转动）。
 *
 * <p>为什么不是「红色蒙版」：蒙版会把照片压灰、把玻璃染色；这里只在上下边缘加低 alpha
 * 暖光，中间保持原样。暖幕的亮度与呼吸幅度跟节庆强度走。
 *
 * @param washPercent 云控 newyear_theme_wash（0~30），叠加在暖幕上的极淡朱砂压色
 */
@Composable
fun NewYearWarmVeil(
        washPercent: Int,
        motion: Boolean,
        modifier: Modifier = Modifier,
        parallax: (() -> Float)? = null,
) {
    val cinnabar = newYearCinnabar
    val gilt = newYearGilt
    val dark = MwTokens.isDark
    val k = intensityK()
    Box(modifier) {
        val trans = rememberInfiniteTransition(label = "ny_veil")
        val phase by trans.animateFloat(
                0f, 1f,
                infiniteRepeatable(tween(16_000, easing = LinearEasing), RepeatMode.Restart),
                label = "ny_veil_phase")
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas
            val t = if (motion) phase else 0.25f
            val shift = if (motion && parallax != null) {
                (parallax.invoke() * 0.04f).coerceIn(-28f, 28f)
            } else {
                0f
            }
            val base = if (dark) 1f else 0.62f
            // 顶部暖晕：朱砂，极低 alpha，往下 46% 化掉
            drawRect(
                    Brush.verticalGradient(
                            0f to cinnabar.copy(alpha = 0.12f * base * k),
                            0.20f to cinnabar.copy(alpha = 0.055f * base * k),
                            0.46f to Color.Transparent,
                            startY = 0f, endY = h * 0.46f),
                    size = Size(w, h * 0.46f))
            // 两团呼吸的暖光：左上朱砂、右下鎏金（金只呼吸，不铺面）
            val br = (0.60f + 0.40f * sin(t * TWO_PI)) * k
            val br2 = (0.60f + 0.40f * sin(t * TWO_PI + 2.1f)) * k
            val cxA = w * 0.20f + w * 0.05f * sin(t * TWO_PI)
            val cxB = w * 0.84f + w * 0.04f * sin(t * TWO_PI + 2.1f)
            val cA = Offset(cxA, h * 0.02f + shift)
            val cB = Offset(cxB, h * 0.86f + shift * 0.6f)
            val rA = h * 0.46f
            val rB = h * 0.40f
            drawCircle(
                    Brush.radialGradient(
                            listOf(cinnabar.copy(alpha = 0.075f * base * br), Color.Transparent),
                            center = cA, radius = rA),
                    radius = rA, center = cA)
            drawCircle(
                    Brush.radialGradient(
                            listOf(gilt.copy(alpha = 0.055f * base * br2), Color.Transparent),
                            center = cB, radius = rB),
                    radius = rB, center = cB)
            // 底图暖压（云控 wash）：极淡一层，只在 >0 时画
            if (washPercent > 0) {
                drawRect(color = cinnabar, alpha = (washPercent / 100f).coerceIn(0f, 0.30f) * 0.55f * k)
            }
        }
        // 窗花底纹：右下 + 左上两枚不同大小的团花（一正一斜），极慢转动
        if (newYearMotifOn) {
            Box(Modifier.fillMaxSize()) {
                NewYearWindow(Modifier.fillMaxSize(), alpha = 0.036f * k.coerceAtMost(1.2f), spin = motion)
            }
        }
    }
}

// ---------------------------------------------------------------------------- ⑨ 顶沿金线

/**
 * 屏幕顶沿一条 1dp 鎏金细线 + 一道极慢掠过的柔光。
 *
 * <p>只画在首页顶部，给整屏一个「装裱」的收口；光斑 12s 从左到右掠一次，
 * 只在亮带附近提亮而不是整线闪烁 —— 看不到「跑马灯」。
 */
@Composable
fun NewYearTopHairline(
        modifier: Modifier = Modifier,
        alpha: Float = 0.42f,
) {
    if (!newYearMotifOn) {
        return
    }
    val gilt = newYearGilt
    val giltHi = newYearGiltHi
    val dp = LocalDensity.current.density
    val trans = rememberInfiniteTransition(label = "ny_topline")
    val phase by trans.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(12_000, easing = LinearEasing), RepeatMode.Restart),
            label = "ny_topline_phase")
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        drawLine(gilt.copy(alpha = alpha), Offset(0f, h * 0.5f), Offset(w, h * 0.5f),
                1.0f * dp, StrokeCap.Butt)
        // 掠光
        val cx = phase * (w + w * 0.5f) - w * 0.25f
        val halo = w * 0.22f
        drawLine(
                Brush.horizontalGradient(
                        listOf(Color.Transparent,
                                giltHi.copy(alpha = alpha * 0.85f),
                                Color.Transparent),
                        startX = cx - halo, endX = cx + halo),
                Offset((cx - halo).coerceIn(0f, w), h * 0.5f),
                Offset((cx + halo).coerceIn(0f, w), h * 0.5f),
                1.2f * dp, StrokeCap.Round)
    }
}

// ---------------------------------------------------------------------------- ⑩ 面板鎏金边

/**
 * 玻璃面板的鎏金「上沿饰线」：细金线 + 中央一枚小云头 + 两端回纹收口。
 *
 * <p>不套整圈边框 —— 只在面板顶部画一道 1dp 饰线，像中式的「书口」。
 * 画在 [MwGlassPanel] 内容之上、不拦触摸。
 */
@Composable
fun NewYearPanelTrim(
        modifier: Modifier = Modifier,
        shapeRadius: Dp = 20.dp,
        alpha: Float = 0.30f,
) {
    if (!newYearMotifOn) {
        return
    }
    val gilt = newYearGilt
    val dp = LocalDensity.current.density
    val r = with(LocalDensity.current) { shapeRadius.toPx() }
    Canvas(modifier) {
        val w = size.width
        if (w <= 0f) return@Canvas
        val col = gilt.copy(alpha = alpha)
        val sw = 1.0f * dp
        val y = 1.5f * dp
        val inset = r * 0.9f
        val head = 14f * dp
        val cx = w * 0.5f
        // 左右细线
        drawLine(col, Offset(inset, y), Offset(cx - head, y), sw, StrokeCap.Round)
        drawLine(col, Offset(cx + head, y), Offset(w - inset, y), sw, StrokeCap.Round)
        // 中央小云头（对称两卷）
        val p = Path()
        p.moveTo(cx, y + 1.5f * dp)
        p.cubicTo(cx - 4f * dp, y - 4f * dp, cx - 10f * dp, y + 2f * dp, cx - 2.5f * dp, y + 2f * dp)
        p.cubicTo(cx - 1f * dp, y + 2f * dp, cx, y + 1.5f * dp, cx, y + 1.5f * dp)
        drawPath(p, col, style = Stroke(width = sw, cap = StrokeCap.Round))
        val q = Path()
        q.moveTo(cx, y + 1.5f * dp)
        q.cubicTo(cx + 4f * dp, y - 4f * dp, cx + 10f * dp, y + 2f * dp, cx + 2.5f * dp, y + 2f * dp)
        q.cubicTo(cx + 1f * dp, y + 2f * dp, cx, y + 1.5f * dp, cx, y + 1.5f * dp)
        drawPath(q, col, style = Stroke(width = sw, cap = StrokeCap.Round))
        // 两端小金点
        drawCircle(col.copy(alpha = alpha * 1.5f), 1.5f * dp, Offset(inset, y))
        drawCircle(col.copy(alpha = alpha * 1.5f), 1.5f * dp, Offset(w - inset, y))
    }
}

// ---------------------------------------------------------------------------- ⑪ 金粉闪烁

/**
 * 金粉：少量极细的静态金点（带极慢明暗），铺在背景层，给暖幕一点「纸面撒金」的颗粒感。
 *
 * <p>与落梅分开：金粉不动位置，只呼吸亮度；数量 = 强度 × 18，上限 28。
 */
@Composable
fun NewYearGoldDust(
        modifier: Modifier = Modifier,
        alpha: Float = 1f,
) {
    if (!newYearMotifOn) {
        return
    }
    val k = intensityK()
    val n = (18 * k).toInt().coerceIn(6, 28)
    val dark = MwTokens.isDark
    val gilt = newYearGilt
    val giltHi = newYearGiltHi
    val dp = LocalDensity.current.density
    val trans = rememberInfiniteTransition(label = "ny_dust")
    val phase by trans.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(11_000, easing = LinearEasing), RepeatMode.Restart),
            label = "ny_dust_phase")
    val dust = remember(n, dp) { DustField(n, dp) }
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val t = phase
        val base = if (dark) 1f else 0.55f
        for (i in 0 until n) {
            val x = dust.x[i] * w
            val y = dust.y[i] * h
            val tw = 0.30f + 0.70f * (0.5f + 0.5f * sin(t * TWO_PI * (1 + (i % 2)) + dust.phase[i]))
            val a = dust.a[i] * tw * base * alpha
            drawCircle(gilt.copy(alpha = a), dust.r[i], Offset(x, y))
            if (i % 5 == 0 && tw > 0.75f) {
                // 极少数带一点金高光
                drawCircle(giltHi.copy(alpha = a * 0.7f), dust.r[i] * 0.55f, Offset(x, y))
            }
        }
    }
}

private class DustField(val n: Int, dp: Float) {
    val x = FloatArray(n)
    val y = FloatArray(n)
    val r = FloatArray(n)
    val a = FloatArray(n)
    val phase = FloatArray(n)

    init {
        for (i in 0 until n) {
            x[i] = hash01(i + 71)
            y[i] = hash01(i + 313)
            r[i] = (0.7f + hash01(i + 911) * 1.3f) * dp
            a[i] = 0.10f + hash01(i + 1777) * 0.26f
            phase[i] = hash01(i + 2333) * TWO_PI
        }
    }
}

// ============================================================================ 春节专属「灯会 · 金梅」

/**
 * 当前是不是春节专属风格（灯会 · 金梅）。图形层据此在「元旦 · 朱砂」与「春节 · 灯会」两套母题间切换。
 * 由 [com.mineways.newyear.FestivalTheme.springStyle] 决定（春节段自动为 true，云控 style 可强制）。
 */
val newYearSpring: Boolean
    get() = com.mineways.newyear.FestivalTheme.active() &&
            com.mineways.newyear.FestivalTheme.springStyle()

/**
 * 成串红灯笼：一根金线横跨屏幕上沿，垂挂 5 盏大小错落的灯笼（中灯最大）。
 *
 * <p>与元旦版「左右各一盏」不同：春节是「灯会」，要成串、有节奏、中间大两边小。
 * 每盏都带极慢摆动（相位各不相同）+ 暖光呼吸；整串挂在顶栏之上、内容之外，不挡标题。
 *
 * @param count 灯笼数（默认 5，最多 7）
 * @param maxD  最大一盏的直径（dp）
 */
@Composable
fun SpringLanternString(
        modifier: Modifier = Modifier,
        count: Int = 5,
        maxD: Dp = 34.dp,
        sway: Boolean = true,
        alpha: Float = 1f,
) {
    if (!newYearMotifOn) return
    val n = count.coerceIn(3, 7)
    val red = newYearCinnabar
    val gilt = newYearGilt
    val giltHi = newYearGiltHi
    val dark = MwTokens.isDark
    val dp = LocalDensity.current.density
    val big = with(LocalDensity.current) { maxD.toPx() }
    val trans = rememberInfiniteTransition(label = "ny_string")
    val phase by trans.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(9_000, easing = LinearEasing), RepeatMode.Restart),
            label = "ny_string_phase")
    val k = intensityK()
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val t = phase
        // 横跨的金线：两端略低（悬链线近似）
        val lineY = big * 0.10f
        val sag = big * 0.22f
        val p = Path().apply {
            moveTo(w * 0.06f, lineY)
            cubicTo(w * 0.30f, lineY + sag, w * 0.70f, lineY + sag, w * 0.94f, lineY)
        }
        drawPath(p, gilt.copy(alpha = 0.42f * alpha),
                style = Stroke(width = 1.0f * dp, cap = StrokeCap.Round))
        // 灯笼：中间最大，向两侧递减
        val mid = (n - 1) / 2f
        for (i in 0 until n) {
            val f = i / (n - 1f)
            val dist = abs(i - mid) / maxOf(1f, mid)
            val d = big * (1f - dist * 0.34f)
            val x = w * (0.12f + 0.76f * f)
            // 悬链线上该点的近似高度
            val y = lineY + sag * (1f - (2f * f - 1f) * (2f * f - 1f))
            val swing = if (sway) sin(t * TWO_PI + i * 1.3f) * 3.2f * k else 0f
            val breath = 0.72f + 0.28f * sin(t * TWO_PI + i * 0.9f)
            lantern(x, y, d, swing, red, gilt, giltHi, dark, breath, dp, alpha)
        }
    }
}

/**
 * 福字贴：45° 旋转的朱红方斗，金色「福」字。贴在卡片右上角 / 空态中央，是春节最直接的符号。
 *
 * <p>与「春」字印（方印）不同：这是菱形「斗方」，底朱红、字鎏金、外加一圈金边 ——
 * 民间春联福字的贴法。文字用 Canvas 线稿（示字旁 + 一口田），不依赖字体。
 *
 * @param size 斗方边长（对角线长度，默认 44dp）
 */
@Composable
fun SpringFu(
        modifier: Modifier = Modifier,
        size: Dp = 44.dp,
        alpha: Float = 1f,
) {
    if (!newYearMotifOn) return
    val red = newYearCinnabar
    val gilt = newYearGilt
    val giltHi = newYearGiltHi
    val px = with(LocalDensity.current) { size.toPx() }
    val dp = LocalDensity.current.density
    Canvas(modifier) {
        if (px <= 0f) return@Canvas
        val c = px * 0.5f
        val half = px * 0.36f
        rotate(45f, pivot = Offset(c, c)) {
            // 底：朱红方
            drawRoundRect(
                    color = red.copy(alpha = alpha),
                    topLeft = Offset(c - half, c - half),
                    size = Size(half * 2f, half * 2f),
                    cornerRadius = CornerRadius(2f * dp, 2f * dp))
            // 金边：内缩一圈细线
            val inset = half * 0.14f
            drawRoundRect(
                    color = gilt.copy(alpha = 0.85f * alpha),
                    topLeft = Offset(c - half + inset, c - half + inset),
                    size = Size((half - inset) * 2f, (half - inset) * 2f),
                    cornerRadius = CornerRadius(1.4f * dp, 1.4f * dp),
                    style = Stroke(width = 1.1f * dp))
        }
        // 福字（不旋转，正贴；民间也有倒贴，这里正贴最稳）
        sealFuScaled(c, c, px * 0.50f, giltHi.copy(alpha = alpha))
    }
}

/** 按中心点 + 边长画「福」字（复用 sealFu 的线稿比例，改成以中心定位）。 */
private fun DrawScope.sealFuScaled(cx: Float, cy: Float, s: Float, col: Color) {
    val x0 = cx - s * 0.5f
    val y0 = cy - s * 0.5f
    val sw = s * 0.072f
    // 示字旁
    drawCircle(col, s * 0.026f, Offset(x0 + s * 0.24f, y0 + s * 0.22f))
    drawLine(col, Offset(x0 + s * 0.14f, y0 + s * 0.30f), Offset(x0 + s * 0.34f, y0 + s * 0.30f), sw, StrokeCap.Round)
    drawLine(col, Offset(x0 + s * 0.24f, y0 + s * 0.30f), Offset(x0 + s * 0.24f, y0 + s * 0.74f), sw, StrokeCap.Round)
    drawLine(col, Offset(x0 + s * 0.12f, y0 + s * 0.44f), Offset(x0 + s * 0.16f, y0 + s * 0.62f), sw, StrokeCap.Round)
    // 一 + 口 + 田
    drawLine(col, Offset(x0 + s * 0.42f, y0 + s * 0.26f), Offset(x0 + s * 0.80f, y0 + s * 0.26f), sw, StrokeCap.Round)
    drawRoundRect(col, Offset(x0 + s * 0.46f, y0 + s * 0.33f), Size(s * 0.30f, s * 0.17f),
            CornerRadius(sw * 0.4f, sw * 0.4f), style = Stroke(width = sw))
    drawRoundRect(col, Offset(x0 + s * 0.44f, y0 + s * 0.56f), Size(s * 0.34f, s * 0.24f),
            CornerRadius(sw * 0.4f, sw * 0.4f), style = Stroke(width = sw))
    drawLine(col, Offset(x0 + s * 0.61f, y0 + s * 0.56f), Offset(x0 + s * 0.61f, y0 + s * 0.80f), sw * 0.8f, StrokeCap.Round)
    drawLine(col, Offset(x0 + s * 0.44f, y0 + s * 0.68f), Offset(x0 + s * 0.78f, y0 + s * 0.68f), sw * 0.8f, StrokeCap.Round)
}

/**
 * 鞭炮串：从右上角垂下的一串小红炮 + 金引线 + 底端小穗。
 *
 * <p>春节特有的「响」的意象，静态画出来就好 —— 不真的爆。只放屏幕边角，尺寸小。
 *
 * @param length 整串长度（默认 96dp）
 */
@Composable
fun SpringFirecrackers(
        modifier: Modifier = Modifier,
        length: Dp = 96.dp,
        alpha: Float = 1f,
) {
    if (!newYearMotifOn) return
    val red = newYearCinnabar
    val gilt = newYearGilt
    val giltHi = newYearGiltHi
    val dp = LocalDensity.current.density
    val len = with(LocalDensity.current) { length.toPx() }
    val trans = rememberInfiniteTransition(label = "ny_fire")
    val phase by trans.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Restart),
            label = "ny_fire_phase")
    val k = intensityK()
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val t = phase
        val cx = w * 0.5f
        val top = h * 0.04f
        val swayDeg = sin(t * TWO_PI) * 1.8f * k
        rotate(swayDeg, pivot = Offset(cx, top)) {
            // 主引线
            drawLine(gilt.copy(alpha = 0.72f * alpha), Offset(cx, top), Offset(cx, top + len),
                    dp * 1.2f, StrokeCap.Round)
            // 小炮：交替左右挂，一节一节往下
            val n = 7
            val seg = len / n
            for (i in 0 until n) {
                val y = top + seg * (i + 0.5f)
                val side = if (i % 2 == 0) 1f else -1f
                val bw = dp * 9f
                val bh = dp * 13f
                val bx = cx + side * bw * 0.62f
                // 引线小横枝
                drawLine(gilt.copy(alpha = 0.55f * alpha), Offset(cx, y), Offset(bx, y), dp * 0.9f, StrokeCap.Round)
                // 炮身
                drawRoundRect(red.copy(alpha = alpha),
                        Offset(bx - bw * 0.5f, y - bh * 0.5f), Size(bw, bh),
                        CornerRadius(dp * 2.2f, dp * 2.2f))
                // 炮身金箍
                drawLine(giltHi.copy(alpha = 0.8f * alpha),
                        Offset(bx - bw * 0.5f, y), Offset(bx + bw * 0.5f, y), dp * 1.1f, StrokeCap.Round)
            }
            // 底端小穗
            val ty = top + len
            drawCircle(gilt.copy(alpha = 0.9f * alpha), dp * 2.2f, Offset(cx, ty))
            for (j in -1..1) {
                drawLine(gilt.copy(alpha = 0.65f * alpha),
                        Offset(cx, ty), Offset(cx + j * dp * 3.2f, ty + dp * 12f),
                        dp * 0.9f, StrokeCap.Round)
            }
        }
    }
}

/**
 * 金梅枝：春节专属的花枝 —— 比元旦「墨梅」更饱满：金色枝干 + 朱红五瓣 + 金蕊 + 更多花苞。
 * 深色底金枝金花，浅色底墨枝红梅。
 */
@Composable
fun SpringPlumBranch(
        modifier: Modifier = Modifier,
        alpha: Float = 0.46f,
        sway: Boolean = true,
        variant: Int = 0,
) {
    if (!newYearMotifOn) return
    val dark = MwTokens.isDark
    val branch = if (dark) newYearGilt else MwTokens.ink
    val bloom = newYearCinnabar
    val giltHi = newYearGiltHi
    val gilt = newYearGilt
    val dp = LocalDensity.current.density
    val trans = rememberInfiniteTransition(label = "ny_splum_$variant")
    val phase by trans.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(20_000, easing = LinearEasing), RepeatMode.Restart),
            label = "ny_splum_phase")
    val k = intensityK()
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val swayDeg = if (sway) sin(phase * TWO_PI + variant * 2.1f) * 1.4f * k else 0f
        rotate(swayDeg, pivot = Offset(w * 0.96f, h * 0.98f)) {
            val sw = dp * 1.15f
            val col = branch.copy(alpha = alpha)
            val p = Path().apply {
                moveTo(w * 0.97f, h * 0.98f)
                cubicTo(w * 0.80f, h * 0.86f, w * 0.66f, h * 0.72f, w * 0.56f, h * 0.54f)
                cubicTo(w * 0.50f, h * 0.42f, w * 0.38f, h * 0.30f, w * 0.20f, h * 0.22f)
            }
            drawPath(p, col, style = Stroke(width = sw * 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            val p2 = Path().apply {
                moveTo(w * 0.64f, h * 0.68f)
                cubicTo(w * 0.60f, h * 0.54f, w * 0.50f, h * 0.42f, w * 0.36f, h * 0.34f)
            }
            drawPath(p2, col.copy(alpha = alpha * 0.85f), style = Stroke(width = sw, cap = StrokeCap.Round))
            val p3 = Path().apply {
                moveTo(w * 0.44f, h * 0.38f)
                cubicTo(w * 0.40f, h * 0.28f, w * 0.32f, h * 0.22f, w * 0.20f, h * 0.16f)
            }
            drawPath(p3, col.copy(alpha = alpha * 0.7f), style = Stroke(width = sw * 0.7f, cap = StrokeCap.Round))
            // 花：6 朵 + 4 苞
            val blooms = listOf(
                    Offset(w * 0.20f, h * 0.20f) to 0.95f,
                    Offset(w * 0.38f, h * 0.34f) to 0.80f,
                    Offset(w * 0.56f, h * 0.46f) to 0.72f,
                    Offset(w * 0.68f, h * 0.62f) to 0.62f,
                    Offset(w * 0.86f, h * 0.82f) to 0.55f,
                    Offset(w * 0.28f, h * 0.12f) to 0.58f)
            for ((c, sc) in blooms) {
                blossom(c.x, c.y, 7.2f * dp * sc, bloom, giltHi, col)
            }
            for (pt in listOf(Offset(w * 0.48f, h * 0.56f), Offset(w * 0.60f, h * 0.36f),
                    Offset(w * 0.76f, h * 0.74f), Offset(w * 0.34f, h * 0.44f))) {
                drawCircle(gilt.copy(alpha = alpha * 1.2f), dp * 2.4f, pt)
                drawCircle(bloom.copy(alpha = alpha * 0.9f), dp * 1.4f, pt)
            }
        }
    }
}

/**
 * 春节暖幕：比元旦版更「灯会」—— 底色叠一层朱漆暖红，上沿多一道金粉带，团花换成两枚错位斗方。
 */
@Composable
fun SpringVeil(
        washPercent: Int,
        motion: Boolean,
        modifier: Modifier = Modifier,
        parallax: (() -> Float)? = null,
) {
    val cinnabar = newYearCinnabar
    val gilt = newYearGilt
    val dark = MwTokens.isDark
    val k = intensityK()
    Box(modifier) {
        val trans = rememberInfiniteTransition(label = "ny_sveil")
        val phase by trans.animateFloat(
                0f, 1f,
                infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Restart),
                label = "ny_sveil_phase")
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas
            val t = if (motion) phase else 0.25f
            val shift = if (motion && parallax != null) {
                (parallax.invoke() * 0.04f).coerceIn(-28f, 28f)
            } else 0f
            val base = if (dark) 1f else 0.62f
            // 顶部：朱漆暖红往下化
            drawRect(
                    Brush.verticalGradient(
                            0f to cinnabar.copy(alpha = 0.16f * base * k),
                            0.22f to cinnabar.copy(alpha = 0.07f * base * k),
                            0.50f to Color.Transparent,
                            startY = 0f, endY = h * 0.50f),
                    size = Size(w, h * 0.50f))
            // 上沿金粉带：极淡一条，像灯会门楼的描金
            drawRect(
                    Brush.verticalGradient(
                            0f to gilt.copy(alpha = 0.10f * base * k),
                            0.10f to Color.Transparent,
                            startY = 0f, endY = h * 0.10f),
                    size = Size(w, h * 0.10f))
            // 三团呼吸暖光：左上朱砂、右上金、中下朱砂
            val br = (0.60f + 0.40f * sin(t * TWO_PI)) * k
            val br2 = (0.60f + 0.40f * sin(t * TWO_PI + 2.1f)) * k
            val br3 = (0.60f + 0.40f * sin(t * TWO_PI + 4.2f)) * k
            val cA = Offset(w * 0.18f + w * 0.04f * sin(t * TWO_PI), h * 0.02f + shift)
            val cB = Offset(w * 0.86f + w * 0.04f * sin(t * TWO_PI + 2.1f), h * 0.06f + shift)
            val cC = Offset(w * 0.50f, h * 0.92f + shift * 0.5f)
            drawCircle(Brush.radialGradient(listOf(cinnabar.copy(alpha = 0.085f * base * br), Color.Transparent),
                    center = cA, radius = h * 0.44f), radius = h * 0.44f, center = cA)
            drawCircle(Brush.radialGradient(listOf(gilt.copy(alpha = 0.070f * base * br2), Color.Transparent),
                    center = cB, radius = h * 0.40f), radius = h * 0.40f, center = cB)
            drawCircle(Brush.radialGradient(listOf(cinnabar.copy(alpha = 0.060f * base * br3), Color.Transparent),
                    center = cC, radius = h * 0.42f), radius = h * 0.42f, center = cC)
            if (washPercent > 0) {
                drawRect(color = cinnabar, alpha = (washPercent / 100f).coerceIn(0f, 0.30f) * 0.6f * k)
            }
        }
        if (newYearMotifOn) {
            // 窗花底纹：两枚错位（右上 + 左下），比元旦版更密
            Box(Modifier.fillMaxSize()) {
                NewYearWindow(Modifier.fillMaxSize(), alpha = 0.042f * k.coerceAtMost(1.2f), spin = motion)
            }
        }
    }
}

/**
 * 春节顶沿：两道金线（上粗下细）+ 一排极小的金点（像门楼挂的灯），12s 一道掠光。
 */
@Composable
fun SpringTopTrim(
        modifier: Modifier = Modifier,
        alpha: Float = 0.5f,
) {
    if (!newYearMotifOn) return
    val gilt = newYearGilt
    val giltHi = newYearGiltHi
    val dp = LocalDensity.current.density
    val trans = rememberInfiniteTransition(label = "ny_stop")
    val phase by trans.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(12_000, easing = LinearEasing), RepeatMode.Restart),
            label = "ny_stop_phase")
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        // 主线 + 副线
        drawLine(gilt.copy(alpha = alpha), Offset(0f, h * 0.32f), Offset(w, h * 0.32f), dp * 1.1f)
        drawLine(gilt.copy(alpha = alpha * 0.45f), Offset(0f, h * 0.72f), Offset(w, h * 0.72f), dp * 0.7f)
        // 等距金点
        val step = 22f * dp
        var x = step * 0.5f
        while (x < w) {
            drawCircle(giltHi.copy(alpha = alpha * 0.9f), dp * 1.2f, Offset(x, h * 0.72f))
            x += step
        }
        // 掠光
        val cx = phase * (w + w * 0.5f) - w * 0.25f
        val halo = w * 0.2f
        drawLine(
                Brush.horizontalGradient(
                        listOf(Color.Transparent, giltHi.copy(alpha = alpha * 0.9f), Color.Transparent),
                        startX = cx - halo, endX = cx + halo),
                Offset((cx - halo).coerceIn(0f, w), h * 0.32f),
                Offset((cx + halo).coerceIn(0f, w), h * 0.32f),
                dp * 1.4f, StrokeCap.Round)
    }
}

// ============================================================================ ⑨ 多点梅枝（环境层）

/**
 * 一枝梅在屏幕上的落位：以局部 128dp 方框为基准，向左下 (0.97, 0.98) 是枝根。
 *
 * @param x 方框左上角 x（px）
 * @param y 方框左上角 y（px）
 * @param s 方框边长（px）
 * @param rot 静态旋转（度）
 * @param flip 是否水平镜像（同一枝画成左右两种走向）
 * @param alpha 整体透明度
 * @param cycles 摆动圈速（24s 内的整数倍；1=24s 一摆，2=12s 一摆）
 * @param po 相位偏移（弧度）
 */
private class PlumSpot(
        val x: Float,
        val y: Float,
        val s: Float,
        val rot: Float,
        val flip: Boolean,
        val alpha: Float,
        val cycles: Int,
        val po: Float,
        val rotCenter: Boolean = false,
) {
    companion object {
        /** 春节「灯会 · 金梅」：5 处 —— 上方左右各一枝 + 两侧中段 + 底部两角。 */
        fun spring(w: Float, h: Float, dp: Float, nav: Float): List<PlumSpot> = listOf(
                PlumSpot(-14f * dp, h - nav - 156f * dp, 150f * dp, -6f, true, 0.42f, 1, 0f),
                PlumSpot(w - 140f * dp, 60f * dp, 142f * dp, 18f, false, 0.38f, 2, 1.3f),
                PlumSpot(-30f * dp, 118f * dp, 112f * dp, -16f, true, 0.30f, 1, 2.4f),
                PlumSpot(w - 92f * dp, h * 0.50f, 108f * dp, 30f, false, 0.26f, 1, 3.1f),
                PlumSpot(w - 112f * dp, h - nav - 136f * dp, 96f * dp, 10f, false, 0.28f, 2, 4.0f)
        )

        /** 悬在界面上方的两枝（越出内容之上，但纯 Canvas 不接触摸）：左上一枝垂向右下，右上一枝垂向左下。 */
        fun crown(w: Float, h: Float, dp: Float, spring: Boolean): List<PlumSpot> = if (spring) listOf(
                PlumSpot(-52f * dp, -44f * dp, 176f * dp, 180f, false, 0.30f, 1, 0.7f, true),
                PlumSpot(w - 128f * dp, -50f * dp, 164f * dp, 180f, true, 0.28f, 2, 2.2f, true)
        ) else listOf(
                PlumSpot(-48f * dp, -40f * dp, 158f * dp, 180f, false, 0.24f, 1, 0.9f, true),
                PlumSpot(w - 114f * dp, -46f * dp, 148f * dp, 180f, true, 0.22f, 2, 2.5f, true)
        )

        /** 元旦「朱砂 · 鎏金」：4 处 —— 同样是上方左右 + 两侧 + 左下。 */
        fun crimson(w: Float, h: Float, dp: Float, nav: Float): List<PlumSpot> = listOf(
                PlumSpot(-12f * dp, h - nav - 150f * dp, 136f * dp, -5f, true, 0.36f, 1, 0f),
                PlumSpot(w - 128f * dp, 66f * dp, 126f * dp, 16f, false, 0.32f, 2, 1.7f),
                PlumSpot(-26f * dp, 130f * dp, 98f * dp, -14f, true, 0.26f, 1, 2.9f),
                PlumSpot(w - 88f * dp, h * 0.52f, 94f * dp, 26f, false, 0.22f, 1, 4.2f)
        )
    }
}

/**
 * 多点梅枝：整屏一层 Canvas，按 [PlumSpot] 落 4~5 枝梅。
 *
 * <p>它是「环境层」：只画图，**不声明任何 pointerInput / clickable** —— 触摸天然穿透，
 * 不会挡到卡片、搜索框和按钮（点下去还是卡片自己在响应）。
 *
 * <p>放的位置刻意偏上、偏边：上方两枝落在顶栏两侧的留白里，中段两枝压在屏幕左右边缘外侧，
 * 底部两角各一枝 —— 既让梅花成为贯穿全屏的母题，又不把枝干横在文字正中。
 * 每枝独立摆动（12s / 24s 两档圈速、相位错开），`ui_motion=0` 时静止不摆。
 *
 * @param spring true = 金梅（春节「灯会 · 金梅」），false = 墨梅（元旦「朱砂 · 鎏金」）
 * @param motion ui_motion：false 时不做摆动
 * @param navPad 底部导航栏高度：底部两枝往上让开，不被导航栏吃住
 */
@Composable
fun NewYearAmbientPlum(
        spring: Boolean,
        motion: Boolean,
        modifier: Modifier = Modifier,
        navPad: Dp = 0.dp,
) {
    if (!newYearMotifOn) return
    val dark = MwTokens.isDark
    val k = intensityK()
    val density = LocalDensity.current
    val dp = density.density
    val branchCol = if (dark) newYearGilt else MwTokens.ink
    val bloomCol = newYearCinnabar
    val giltCol = newYearGilt
    val trans = rememberInfiniteTransition(label = "ny_ambient_plum")
    val phase by trans.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(24_000, easing = LinearEasing), RepeatMode.Restart),
            label = "ny_ambient_plum_phase")
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val t = if (motion) phase else 0.25f
        val nav = navPad.value * dp
        val spots = if (spring) PlumSpot.spring(w, h, dp, nav) else PlumSpot.crimson(w, h, dp, nav)
        for ((i, sp) in spots.withIndex()) {
            val swayDeg = if (motion) sin(t * TWO_PI * sp.cycles + sp.po) * 2.2f * k else 0f
            val pivot = if (sp.rotCenter) Offset(sp.s * 0.5f, sp.s * 0.5f)
                        else Offset(sp.s * 0.97f, sp.s * 0.98f)
            withTransform({
                translate(left = sp.x, top = sp.y)
                rotate(degrees = sp.rot + swayDeg, pivot = pivot)
                scale(scaleX = if (sp.flip) -1f else 1f, scaleY = 1f, pivot = pivot)
            }) {
                plumBody(sp.s, spring, branchCol.copy(alpha = sp.alpha), bloomCol, giltCol, dp)
            }
        }
    }
}

/**
 * 在 [s]×[s] 的局部坐标里画一枝梅（枝根在 (0.97, 0.98)，向左上生长）。
 *
 * <p>春节金梅更饱满：三段主干粗细分层 + 脊线高光 + 6 花 4 苞；
 * 元旦墨梅略收：三段枝 + 5 花 2 苞。两种都逐瓣画五瓣、5 丝花蕊、金心。
 */
private fun DrawScope.plumBody(
        s: Float,
        spring: Boolean,
        branch: Color,
        bloom: Color,
        gilt: Color,
        dp: Float,
) {
    val unit = if (spring) s / (128f * dp) else s / (124f * dp)
    val sw = 1.15f * dp * unit
    val col = branch
    if (spring) {
        // 主轴
        val p = Path().apply {
            moveTo(s * 0.97f, s * 0.98f)
            cubicTo(s * 0.80f, s * 0.86f, s * 0.66f, s * 0.72f, s * 0.56f, s * 0.54f)
            cubicTo(s * 0.50f, s * 0.42f, s * 0.38f, s * 0.30f, s * 0.20f, s * 0.22f)
        }
        drawPath(p, col, style = Stroke(width = sw * 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        // 脊线高光（细一档、亮一点，给枝干一点「筋骨」）
        val ridge = Path().apply {
            moveTo(s * 0.93f, s * 0.95f)
            cubicTo(s * 0.78f, s * 0.83f, s * 0.65f, s * 0.70f, s * 0.56f, s * 0.55f)
        }
        drawPath(ridge, col.copy(alpha = col.alpha * 0.38f),
                style = Stroke(width = sw * 0.55f, cap = StrokeCap.Round))
        // 侧枝
        val p2 = Path().apply {
            moveTo(s * 0.64f, s * 0.68f)
            cubicTo(s * 0.60f, s * 0.54f, s * 0.50f, s * 0.42f, s * 0.36f, s * 0.34f)
        }
        drawPath(p2, col.copy(alpha = col.alpha * 0.85f),
                style = Stroke(width = sw, cap = StrokeCap.Round))
        // 细枝
        val p3 = Path().apply {
            moveTo(s * 0.44f, s * 0.38f)
            cubicTo(s * 0.40f, s * 0.28f, s * 0.32f, s * 0.22f, s * 0.20f, s * 0.16f)
        }
        drawPath(p3, col.copy(alpha = col.alpha * 0.7f),
                style = Stroke(width = sw * 0.7f, cap = StrokeCap.Round))
        val blooms = listOf(
                Offset(s * 0.20f, s * 0.20f) to 0.95f,
                Offset(s * 0.38f, s * 0.34f) to 0.80f,
                Offset(s * 0.56f, s * 0.46f) to 0.72f,
                Offset(s * 0.68f, s * 0.62f) to 0.62f,
                Offset(s * 0.86f, s * 0.82f) to 0.55f,
                Offset(s * 0.28f, s * 0.12f) to 0.58f)
        for ((c, sc) in blooms) {
            blossom(c.x, c.y, 7.2f * dp * unit * sc, bloom, gilt, col)
        }
        for (pt in listOf(Offset(s * 0.48f, s * 0.56f), Offset(s * 0.60f, s * 0.36f),
                Offset(s * 0.76f, s * 0.74f), Offset(s * 0.34f, s * 0.44f))) {
            drawCircle(gilt.copy(alpha = col.alpha * 1.2f), dp * 2.4f * unit, pt)
            drawCircle(bloom.copy(alpha = col.alpha * 0.9f), dp * 1.4f * unit, pt)
        }
    } else {
        // 墨梅：枝形沿用元旦版（枝梢更高、花更疏）
        val p = Path().apply {
            moveTo(s * 0.96f, s * 0.98f)
            cubicTo(s * 0.80f, s * 0.88f, s * 0.66f, s * 0.74f, s * 0.56f, s * 0.56f)
            cubicTo(s * 0.50f, s * 0.44f, s * 0.38f, s * 0.32f, s * 0.22f, s * 0.24f)
        }
        drawPath(p, col, style = Stroke(width = sw * 1.45f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val ridge = Path().apply {
            moveTo(s * 0.92f, s * 0.94f)
            cubicTo(s * 0.78f, s * 0.84f, s * 0.65f, s * 0.71f, s * 0.58f, s * 0.58f)
        }
        drawPath(ridge, col.copy(alpha = col.alpha * 0.32f),
                style = Stroke(width = sw * 0.6f, cap = StrokeCap.Round))
        val p2 = Path().apply {
            moveTo(s * 0.64f, s * 0.70f)
            cubicTo(s * 0.60f, s * 0.56f, s * 0.50f, s * 0.44f, s * 0.38f, s * 0.36f)
        }
        drawPath(p2, col.copy(alpha = col.alpha * 0.85f),
                style = Stroke(width = sw * 0.95f, cap = StrokeCap.Round))
        val p3 = Path().apply {
            moveTo(s * 0.44f, s * 0.40f)
            cubicTo(s * 0.40f, s * 0.30f, s * 0.32f, s * 0.24f, s * 0.22f, s * 0.18f)
        }
        drawPath(p3, col.copy(alpha = col.alpha * 0.7f),
                style = Stroke(width = sw * 0.7f, cap = StrokeCap.Round))
        val blooms = listOf(
                Offset(s * 0.22f, s * 0.22f) to 0.92f,
                Offset(s * 0.40f, s * 0.36f) to 0.78f,
                Offset(s * 0.57f, s * 0.46f) to 0.68f,
                Offset(s * 0.70f, s * 0.66f) to 0.60f,
                Offset(s * 0.87f, s * 0.83f) to 0.52f)
        for ((c, sc) in blooms) {
            blossom(c.x, c.y, 6.4f * dp * unit * sc, bloom, gilt, col)
        }
        drawCircle(gilt.copy(alpha = col.alpha * 1.1f), 2.2f * dp * unit, Offset(s * 0.30f, s * 0.14f))
        drawCircle(gilt.copy(alpha = col.alpha * 0.9f), 1.8f * dp * unit, Offset(s * 0.50f, s * 0.52f))
    }
}

/**
 * 悬在上方的梅枝层：两枝从屏幕上沿两角垂下来（越出顶栏上方，图层在内容之上），
 * 让梅花不只待在底部 —— 顶部同样有年味。
 *
 * <p><b>不影响触摸</b>：整层是一张 Canvas，没有 pointerInput / clickable / 手势修饰符，
 * Compose 不会把它当作命中者，点击直接落到下面的顶栏、搜索框和卡片上。
 * 多数枝干在屏幕外侧，压在内容上的只是几根细枝与花，alpha 0.24~0.30，不压文字可读性。
 *
 * @param spring true = 金梅（春节「灯会 · 金梅」），false = 墨梅（元旦「朱砂 · 鎏金」）
 * @param motion ui_motion：false 时静止
 */
@Composable
fun NewYearPlumCrown(
        spring: Boolean,
        motion: Boolean,
        modifier: Modifier = Modifier,
) {
    if (!newYearMotifOn) return
    val dark = MwTokens.isDark
    val k = intensityK()
    val dp = LocalDensity.current.density
    val branchCol = if (dark) newYearGilt else MwTokens.ink
    val bloomCol = newYearCinnabar
    val giltCol = newYearGilt
    val trans = rememberInfiniteTransition(label = "ny_plum_crown")
    val phase by trans.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(24_000, easing = LinearEasing), RepeatMode.Restart),
            label = "ny_plum_crown_phase")
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val t = if (motion) phase else 0.25f
        val spots = PlumSpot.crown(w, h, dp, spring)
        for (sp in spots) {
            val swayDeg = if (motion) sin(t * TWO_PI * sp.cycles + sp.po) * 1.8f * k else 0f
            val pivot = Offset(sp.x + sp.s * 0.5f, sp.y + sp.s * 0.5f)
            withTransform({
                rotate(degrees = sp.rot + swayDeg, pivot = pivot)
                scale(scaleX = if (sp.flip) -1f else 1f, scaleY = 1f, pivot = pivot)
            }) {
                translate(left = sp.x, top = sp.y) {
                    plumBody(sp.s, spring, branchCol.copy(alpha = sp.alpha),
                            bloomCol, giltCol, dp)
                }
            }
        }
    }
}
