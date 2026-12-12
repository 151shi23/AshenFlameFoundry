package com.mineways.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as GfxCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 冰晶雪：替代旧版「白色圆点」的落雪层。
 *
 * <p>为什么重写而不是调参：旧实现每粒每帧都要 `Color.copy` + 4 次 `sin` 哈希，
 * 120 粒就是每帧几百个临时对象；而且圆点在手机上看起来就是噪点，没有风雪感。
 *
 * <p>现在的做法是「预渲染精灵 + 静态粒子表」：
 * <ul>
 *   <li>形状在 [remember] 里一次性画进 4 张 [ImageBitmap]（六角冰晶 / 虚化雪片），
 *       绘制期只调 `drawImage`，<b>不再创建 Color / Path / Rect</b>；</li>
 *   <li>粒子属性（初相位、速度、尺寸索引、透明度、摆幅）存在 FloatArray/IntArray，
 *       不建粒子对象；</li>
 *   <li>坐标仍随 progress 每帧算，但只有算术运算，不产生分配。</li>
 * </ul>
 *
 * <p>三层景深由调用方用 [SnowLayer] 指定：远景小而慢、中景中等、近景大而虚。
 * 档位（[MwTier]）决定层数与粒数上限，低端机不会因为装饰掉帧。
 */
enum class SnowLayer {
    /** 远景：最小、最慢、数量最多，垫在内容下面给纵深。 */
    FAR,

    /** 中景：六角冰晶，画在内容上方但低于顶栏。 */
    MID,

    /** 近景：大颗虚化雪片，数量少；FLAT 机型不画。 */
    NEAR
}

/**
 * 画一层冰晶雪。
 *
 * @param accent     主题色（少量冰晶染成极光色，避免整层纯白）
 * @param motion     系统/云控是否允许动效；false 时一帧都不画
 * @param count      期望粒数（会被档位与层上限再压一次）
 * @param tier       设备档位
 * @param layer      景深层
 */
@Composable
fun CrystalSnow(
        accent: Color,
        motion: Boolean,
        count: Int,
        tier: MwTier,
        layer: SnowLayer,
        modifier: Modifier = Modifier,
) {
    if (!motion || count <= 0) {
        return
    }
    // FLAT 只保留远景的少量冰晶：没有 RenderEffect 的机器上，近景虚化雪最容易糊成一片。
    if (tier == MwTier.FLAT && layer != SnowLayer.FAR) {
        return
    }

    val cap = when (layer) {
        SnowLayer.FAR -> if (tier == MwTier.FLAT) 24 else 64
        SnowLayer.MID -> 28
        SnowLayer.NEAR -> if (tier == MwTier.HIGH) 14 else 8
    }
    val n = count.coerceIn(1, cap)

    val density = androidx.compose.ui.platform.LocalDensity.current
    val spritePx = remember(density, layer) {
        with(density) {
            when (layer) {
                SnowLayer.FAR -> 20.dp.toPx().toInt().coerceAtLeast(12)
                SnowLayer.MID -> 32.dp.toPx().toInt().coerceAtLeast(20)
                SnowLayer.NEAR -> 64.dp.toPx().toInt().coerceAtLeast(40)
            }
        }
    }
    val sprites = remember(spritePx, layer, accent, tier) {
        buildSprites(spritePx, layer, accent, tier)
    }
    val field = remember(n, layer, tier, spritePx) {
        ParticleField(n, layer, tier, spritePx)
    }

    val trans = rememberInfiniteTransition(label = "crystal_snow")
    val progress by trans.animateFloat(
            0f,
            1f,
            infiniteRepeatable(
                    tween(field.cycleMs, easing = LinearEasing),
                    RepeatMode.Restart),
            label = "crystal_snow_phase")

    // 绘制兜底：雪层异常只让雪消失，不能让首页崩。
    val broken = remember { booleanArrayOf(false) }
    Canvas(modifier) {
        if (broken[0]) {
            return@Canvas
        }
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f || sprites.isEmpty()) {
            return@Canvas
        }
        com.mineways.perf.PerfProbe.begin("snow.draw")
        try {
        // 风向：整层缓慢左右摆，近景幅度大一点；每粒再按自身相位错开，避免整齐平移。
        val wind = sin(progress * TWO_PI * 0.30f) *
                (if (layer == SnowLayer.NEAR) 0.080f else 0.040f) * w
        for (i in 0 until field.count) {
            val lap = field.laps[i]
            val phase = progress * lap + field.phase[i]
            val y = ((field.y[i] + progress * lap) % 1f + 1f) % 1f
            val sway = sin(phase * TWO_PI) * field.amp[i]
            val x = ((field.x[i] * w + sway + wind * (0.6f + 0.4f * field.phase[i])) % w + w) % w

            val idx = field.sizeIdx[i]
            val s = field.spriteSizes[idx]
            val img = sprites[idx]
            drawImage(
                    image = img,
                    dstOffset = IntOffset((x - s * 0.5f).toInt(), (y * h - s * 0.5f).toInt()),
                    dstSize = IntSize(s, s),
                    alpha = field.alpha[i])
        }
        } catch (t: Throwable) {
            broken[0] = true
            com.mineways.perf.PerfProbe.count("snow.drawError", 1)
        } finally {
            com.mineways.perf.PerfProbe.end("snow.draw")
        }
    }
}

private const val TWO_PI = 6.2831855f

/**
 * 预计算好的粒子表。
 *
 * <p>刻意用并行数组而不是 `List<Particle>`：120 个对象在 60fps 下就是每秒 7200 次分配，
 * 正好是 GC 抖动的来源。数组在 remember 里建一次，之后只读。
 */
private class ParticleField(
        val count: Int,
        layer: SnowLayer,
        tier: MwTier,
        spritePx: Int,
) {
    val x = FloatArray(count)
    val y = FloatArray(count)
    val laps = FloatArray(count)
    val phase = FloatArray(count)
    val amp = FloatArray(count)
    val alpha = FloatArray(count)
    val sizeIdx = IntArray(count)
    val spriteSizes = IntArray(count)

    /** 整层循环周期：近景最慢、远景最快；FLAT 放慢一半，少一点视觉噪声。 */
    val cycleMs: Int

    init {
        val rnd = java.util.Random((layer.ordinal * 7919 + tier.ordinal * 104729).toLong())
        val speedScale = when (layer) {
            SnowLayer.FAR -> 1.0f
            SnowLayer.MID -> 0.72f
            SnowLayer.NEAR -> 0.5f
        }
        cycleMs = ((if (layer == SnowLayer.NEAR) 32000 else 24000) *
                (if (tier == MwTier.FLAT) 1.5f else 1f)).toInt()

        // 先把三种尺寸填好：粒子只存索引，不能指望每个索引都被抽中
        spriteSizes[0] = (spritePx * 0.5f).toInt().coerceAtLeast(6)
        spriteSizes[1] = (spritePx * 0.75f).toInt().coerceAtLeast(8)
        spriteSizes[2] = spritePx.coerceAtLeast(10)

        for (i in 0 until count) {
            x[i] = rnd.nextFloat()
            y[i] = rnd.nextFloat()
            laps[i] = (1 + rnd.nextInt(3)) * speedScale
            phase[i] = rnd.nextFloat()
            amp[i] = (6f + rnd.nextFloat() * 18f) * (if (layer == SnowLayer.NEAR) 1.8f else 1f)
            // 近景更透明：它画在内容之上，太亮会盖住文字
            val aMin = when (layer) {
                SnowLayer.FAR -> 0.30f
                SnowLayer.MID -> 0.14f
                SnowLayer.NEAR -> 0.10f
            }
            val aSpan = when (layer) {
                SnowLayer.FAR -> 0.34f
                SnowLayer.MID -> 0.20f
                SnowLayer.NEAR -> 0.12f
            }
            alpha[i] = aMin + rnd.nextFloat() * aSpan

            // 3 种尺寸：小冰晶居多，大雪片偶发，避免整层一样大
            val r = rnd.nextFloat()
            val idx = when {
                r < 0.55f -> 0
                r < 0.85f -> 1
                else -> 2
            }
            sizeIdx[i] = idx
        }
    }
}

/**
 * 生成 3 张精灵：小冰晶 / 中冰晶 / 大虚化雪片。
 * 只在这里做颜色与路径计算，绘制期不再碰。
 */
private fun buildSprites(
        sizePx: Int,
        layer: SnowLayer,
        accent: Color,
        tier: MwTier,
): List<ImageBitmap> {
    val out = ArrayList<ImageBitmap>(3)
    for (i in 0 until 3) {
        val px = (sizePx * when (i) {
            0 -> 0.5f
            1 -> 0.75f
            else -> 1.0f
        }).toInt().coerceAtLeast(8)
        // 少量精灵染主题色（每 3 张里 1 张），让雪与极光同源
        val tint = if (i == 1 && tier != MwTier.FLAT) accent else Color.White
        out.add(
                if (layer == SnowLayer.NEAR || i == 2) {
                    softFlake(px, tint)
                } else {
                    crystal(px, tint)
                })
    }
    return out
}

/** 六角冰晶：三条交叉线 + 一个小芯，线宽按尺寸缩放。 */
private fun crystal(px: Int, tint: Color): ImageBitmap {
    val bmp = ImageBitmap(px, px)
    val canvas = GfxCanvas(bmp)
    CanvasDrawScope().draw(
            Density(1f), LayoutDirection.Ltr, canvas,
            Size(px.toFloat(), px.toFloat())) {
        val c = Offset(px * 0.5f, px * 0.5f)
        val r = px * 0.40f
        val stroke = (px / 22f).coerceAtLeast(0.8f)
        for (k in 0 until 3) {
            val a = k * PI / 3.0
            val dx = (cos(a) * r).toFloat()
            val dy = (sin(a) * r).toFloat()
            drawLine(
                    color = tint.copy(alpha = 0.95f),
                    start = Offset(c.x - dx, c.y - dy),
                    end = Offset(c.x + dx, c.y + dy),
                    strokeWidth = stroke)
        }
        drawCircle(tint.copy(alpha = 0.85f), radius = (px / 18f).coerceAtLeast(0.8f), center = c)
    }
    return bmp
}

/** 虚化雪片：径向渐变，边缘自然收掉，不需要在绘制期做模糊。 */
private fun softFlake(px: Int, tint: Color): ImageBitmap {
    val bmp = ImageBitmap(px, px)
    val canvas = GfxCanvas(bmp)
    CanvasDrawScope().draw(
            Density(1f), LayoutDirection.Ltr, canvas,
            Size(px.toFloat(), px.toFloat())) {
        val c = Offset(px * 0.5f, px * 0.5f)
        val r = px * 0.42f
        drawCircle(
                brush = Brush.radialGradient(
                        colors = listOf(
                                tint.copy(alpha = 0.85f),
                                tint.copy(alpha = 0.38f),
                                tint.copy(alpha = 0.0f)),
                        center = c,
                        radius = r),
                radius = r,
                center = c)
    }
    return bmp
}
