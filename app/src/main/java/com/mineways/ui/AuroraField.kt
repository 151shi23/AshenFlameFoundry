package com.mineways.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.sin

/**
 * 首页新年态背景：极光天幕 + 星点 + 流星。
 *
 * 两条路径：
 *  - API 33+ 且 HIGH 档：AGSL 单 pass 着色器（fbm 帘幕 + 竖向光丝 + 星点），
 *    一帧只提交一次 drawRect；着色器编译或运行出错就永久退回渐变路径。
 *  - 其余：预建 Brush 的三层渐变带 + Canvas 星点，零分配。
 *
 * 时间自己用 withFrameNanos 驱动，压到 30fps —— 极光是慢速运动，30fps 看不出差别，
 * GPU 占用却省一半。时间值写在 draw 阶段读取的 State 里，只失效重绘，不触发重组。
 *
 * @param parallax 首页滚动偏移（draw 阶段读取）。极光层按 5% 位移做视差，
 *                 不随内容滚动而整块移动。
 */
@Composable
fun AuroraField(
        accent: Color,
        motion: Boolean,
        tier: MwTier,
        washPercent: Int,
        modifier: Modifier = Modifier,
        parallax: (() -> Float)? = null,
) {
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        if (wPx <= 0f || hPx <= 0f) {
            return@BoxWithConstraints
        }

        val cold = remember { Color(0xFF3FE0C8) }
        val warm = remember { Color(0xFF7B5CFF) }
        val layer = remember(tier) {
            if (tier == MwTier.HIGH) createAuroraLayer() else null
        }
        val bands = remember(accent, wPx, hPx, tier) { buildBands(accent, wPx, hPx, tier) }
        val stars = remember(wPx, hPx, tier) {
            if (tier == MwTier.FLAT) null else buildStars(wPx, hPx, tier)
        }

        val time = remember { mutableFloatStateOf(0f) }
        val broken = remember { booleanArrayOf(false) }

        if (motion) {
            LaunchedEffect(Unit) {
                var last = 0L
                while (true) {
                    withFrameNanos { ns ->
                        // 环境帧率来自主题 ambient_fps：30fps 省电 / 60fps 更顺
                        val intervalNs = if (com.mineways.ui.MwTokens.ambientFps >= 60) {
                            16_000_000L
                        } else {
                            33_000_000L
                        }
                        if (last == 0L || ns - last >= intervalNs) {
                            last = ns
                            time.floatValue = (ns / 1_000_000_000f) % 3600f
                        }
                    }
                }
            }
        }

        Canvas(Modifier.fillMaxSize()) {
            val shift = if (motion && parallax != null) {
                (parallax.invoke() * 0.05f
                        * (1f + com.mineways.ui.MwTokens.parallaxBg * 2f))
                        .coerceIn(-36f, 36f)
            } else {
                0f
            }

            if (!broken[0] && layer != null) {
                try {
                    translate(top = shift) {
                        layer.draw(this, if (motion) time.floatValue else 0f, cold, warm)
                    }
                } catch (t: Throwable) {
                    // AGSL 首次 draw 才编译，语法/驱动问题都在这里爆。
                    // 标记后永久走渐变，不再每帧重试。
                    broken[0] = true
                    com.mineways.perf.PerfProbe.count("aurora.shaderError", 1)
                }
            }

            if (broken[0] || layer == null) {
                val cycle = if (motion) (time.floatValue / 48f) % 1f else 0.25f
                drawFallback(bands, stars, motion, cycle, tier, shift)
            }

            if (washPercent > 0) {
                drawRect(color = accent, alpha = (washPercent / 100f).coerceIn(0f, 0.30f))
            }
        }
    }
}

private const val TAU = 6.2831855f

private class Band(
        val brush: Brush,
        val left: Float,
        val top: Float,
        val width: Float,
        val height: Float,
        val pivot: Offset,
        val angle: Float,
        val baseAlpha: Float,
        val speed: Float,
        val phase: Float,
        val drift: Float,
)

private fun buildBands(accent: Color, w: Float, h: Float, tier: MwTier): List<Band> {
    val cyan = Color(0xFF4FD8FF)
    val violet = Color(0xFF7B5CFF)
    val count = when (tier) {
        MwTier.HIGH -> 4
        MwTier.BALANCED -> 3
        MwTier.FLAT -> 2
    }
    val out = ArrayList<Band>(count)
    for (i in 0 until count) {
        // 最后一条压到下半屏：渐变降级时也不能只有上半截有光
        val bottom = i == count - 1
        val top = if (bottom) h * 0.74f else h * (0.02f + i * 0.075f)
        val height = if (bottom) h * 0.34f else h * (0.34f - i * 0.035f)
        val left = -w * 0.30f
        val width = w * 1.60f
        val colors = listOf(
                accent.copy(alpha = 0f),
                accent.copy(alpha = 0.10f - i * 0.012f),
                cyan.copy(alpha = 0.15f - i * 0.02f),
                if (i == 0) violet.copy(alpha = 0.07f) else accent.copy(alpha = 0.04f),
                accent.copy(alpha = 0f))
        out.add(Band(
                brush = Brush.linearGradient(
                        colors = colors,
                        start = Offset(w * 0.5f, top),
                        end = Offset(w * 0.5f, top + height)),
                left = left,
                top = top,
                width = width,
                height = height,
                pivot = Offset(w * 0.5f, top + height * 0.5f),
                angle = -15f - i * 4f,
                baseAlpha = 0.95f - i * 0.10f,
                speed = 0.55f + i * 0.22f,
                phase = i * 0.33f,
                drift = w * (0.035f + i * 0.018f)))
    }
    return out
}

private fun DrawScope.drawFallback(
        bands: List<Band>,
        stars: Stars?,
        motion: Boolean,
        cycle: Float,
        tier: MwTier,
        shift: Float,
) {
    if (stars != null) {
        drawStars(stars, cycle, tier)
    }
    val count = if (motion) bands.size else 1
    val t = if (motion) cycle else 0.25f
    translate(top = shift) {
        for (i in 0 until count) {
            drawBand(bands[i], t, i == 0 && tier == MwTier.HIGH)
        }
        if (motion && tier == MwTier.HIGH) {
            drawShootingStar(t)
        }
    }
}

private fun DrawScope.drawBand(band: Band, t: Float, disperse: Boolean) {
    val phase = t * band.speed + band.phase
    val drift = sin(phase * TAU) * band.drift
    val breathe = 0.72f + 0.28f * (0.5f + 0.5f * sin(phase * TAU + 1.7f))
    val alpha = band.baseAlpha * breathe

    rotate(band.angle, pivot = band.pivot) {
        if (disperse) {
            drawRect(
                    brush = band.brush,
                    topLeft = Offset(band.left + drift - 2f, band.top),
                    size = Size(band.width, band.height),
                    alpha = alpha * 0.10f)
            drawRect(
                    brush = band.brush,
                    topLeft = Offset(band.left + drift + 2f, band.top),
                    size = Size(band.width, band.height),
                    alpha = alpha * 0.08f)
        }
        drawRect(
                brush = band.brush,
                topLeft = Offset(band.left + drift, band.top),
                size = Size(band.width, band.height),
                alpha = alpha)
    }
}

private class Stars(
        val points: Array<Offset>,
        val radius: FloatArray,
        val phase: FloatArray,
)

private fun buildStars(w: Float, h: Float, tier: MwTier): Stars {
    val n = if (tier == MwTier.HIGH) 56 else 28
    val rnd = java.util.Random(20270101L)
    val points = Array(n) { Offset(rnd.nextFloat() * w, rnd.nextFloat() * h * 0.78f) }
    val radius = FloatArray(n) { 0.6f + rnd.nextFloat() * 1.3f }
    val phase = FloatArray(n) { rnd.nextFloat() }
    return Stars(points, radius, phase)
}

private fun DrawScope.drawStars(stars: Stars, cycle: Float, tier: MwTier) {
    val limit = if (tier == MwTier.HIGH) stars.points.size else stars.points.size / 2
    for (i in 0 until limit) {
        val a = 0.16f + 0.30f * (0.5f + 0.5f * sin((cycle * 1.4f + stars.phase[i]) * TAU))
        drawCircle(
                color = Color.White,
                radius = stars.radius[i],
                center = stars.points[i],
                alpha = a)
    }
}

private fun DrawScope.drawShootingStar(t: Float) {
    val local = (t * (48f / 14f)) % 1f
    if (local > 0.045f) {
        return
    }
    val k = local / 0.045f
    val startX = size.width * (0.86f - 0.34f * k)
    val startY = size.height * 0.08f + size.height * 0.26f * k
    val tail = 46f + 30f * k
    val fade = 1f - k
    drawLine(
            color = Color(0xFF4FD8FF),
            start = Offset(startX, startY),
            end = Offset(startX - tail, startY - tail * 0.55f),
            strokeWidth = 1.6f,
            alpha = 0.55f * fade)
}
