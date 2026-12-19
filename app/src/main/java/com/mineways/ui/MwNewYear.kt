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
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

/**
 * 2027 新春主题的视觉层。三件事：天幕、远景雪、近景雪。
 *
 * <p><b>为什么远景和天幕合成一张画布</b>：两者都在内容下面、照片上面，z 序相同。
 * 拆成两个 Canvas 就是每帧两次全屏重绘；合成一个，天幕的渐变几乎不增加成本。
 *
 * <p><b>为什么近景要单独一层</b>：它必须画在滚动内容之上、顶栏与 dock 之下 ——
 * 远景垫在卡片底下，卡片一多就基本看不见了。只有远景的话，用户滚到列表中部会以为雪停了。
 *
 * <p><b>性能纪律</b>：一年只活 12-31 到 01-07，不是常驻装饰，所以允许每帧重绘；但
 * 每帧的活必须省着干 ——
 * <ul>
 *   <li>每颗粒子的随机量（位置、半径、透明度、摆幅、相位）在 [SnowField] 里**只算一次**，
 *       进 Canvas 之前就定好。老实现每帧每粒要算 5 次 sin 哈希，120 粒就是 600 次 sin/帧；</li>
 *   <li>每帧每粒只剩两次 sin（摆动 + 闪烁）和一次 drawCircle；</li>
 *   <li>天幕的三支 Brush 在绘制块里建，不缓存 —— 因为它们随 alpha 变化，缓存的收益抵不过失效判断。</li>
 * </ul>
 *
 * <p><b>两个真机坑，都写进代码了</b>：
 * <ol>
 *   <li>不能用「黄金分割取模」当随机数：x 与 y 都是同一个 s 的线性函数时，粒子会排在几条斜线上，
 *       看着像噪点不像雪。这里用 GLSL 那个 sin 哈希，每个属性独立取。</li>
 *   <li>圈速必须是整数：`fract(seed + t * 整数)` 在 t 从 1 回到 0 时位置连续，不会整屏跳一下。
 *       摆动与闪烁的角频率同理，也必须是整数倍，否则循环处会「抽」一下。</li>
 * </ol>
 */

// ---------------------------------------------------------------------------- 天幕 + 远景雪

/**
 * 天幕与远景落雪。
 *
 * @param accent 主题强调色（2027 蓝）
 * @param motion 云控 ui_motion / 档位策略关掉时整层不画
 * @param count  远景粒数（云控 newyear_theme_snow，0 = 关）
 * @param alpha  整层透明度，主题切换时用来淡入淡出；1 = 正常
 */
@Composable
fun NewYearBackdrop(
        accent: Color,
        motion: Boolean,
        count: Int,
        modifier: Modifier = Modifier,
        alpha: Float = 1f,
) {
    if (!motion || alpha <= 0.01f) {
        return
    }
    val n = count.coerceIn(0, 120)
    val dp = LocalDensity.current.density
    // 26s 一轮。粒子圈速是 1~3 屏，所以单粒实际下落 8.7~26 秒一屏。
    val trans = rememberInfiniteTransition(label = "ny_sky")
    val phase by trans.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(26_000, easing = LinearEasing), RepeatMode.Restart),
            label = "ny_sky_phase")
    val field = remember(n, dp) { SnowField(n, near = false, dp = dp) }

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) {
            return@Canvas
        }
        val t = phase
        val a = alpha

        // ---- ① 天幕：顶部一层冷光，往下 46% 化掉。
        //      不是「蓝色蒙版」——蒙版会把照片压灰；这里只在顶部加光，中下部保持原样。
        //      浅色底上同一支 alpha 会偏重（白底没有黑色压着，蓝光显得"糊"），压到七成。
        val skyA = if (MwTokens.isDark) 1f else 0.68f
        drawRect(
                Brush.verticalGradient(
                        0.00f to accent.copy(alpha = 0.13f * a * skyA),
                        0.20f to accent.copy(alpha = 0.062f * a * skyA),
                        0.46f to Color.Transparent,
                        startY = 0f, endY = h * 0.46f),
                size = Size(w, h * 0.46f))

        // ---- ② 两团极光：固定圆心、只呼吸 alpha，避免每帧重建渐变几何。
        //      左右各一团、相位错开，天幕就不是一整条平的光，而是有强弱的两处。
        val breatheA = 0.60f + 0.40f * sin(t * TWO_PI)
        val breatheB = 0.60f + 0.40f * sin(t * TWO_PI + 2.1f)
        val r = h * 0.46f
        // 圆心也慢慢横向漂移（整数倍角频率，循环处连续）。只呼吸不移动的话，
        // 天幕是"静态图 + 明暗闪烁"；加上漂移才是真的在流动。
        val cxA = w * 0.22f + w * 0.06f * sin(t * TWO_PI)
        val cxB = w * 0.86f + w * 0.05f * sin(t * TWO_PI + 2.1f)
        val cA = Offset(cxA, -h * 0.04f)
        val cB = Offset(cxB, h * 0.02f)
        drawCircle(
                Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.085f * a * breatheA), Color.Transparent),
                        center = cA, radius = r),
                radius = r, center = cA)
        drawCircle(
                Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.070f * a * breatheB), Color.Transparent),
                        center = cB, radius = r * 0.86f),
                radius = r * 0.86f, center = cB)

        // ---- ③ 远景雪
        drawSnow(field, accent, t, w, h, a, nearAlphaScale = 0.85f)
    }
}

// ---------------------------------------------------------------------------- 近景雪

/**
 * 近景落雪：画在滚动内容之上、顶栏与 dock 之下。
 *
 * <p>粒大、慢、暗 —— 太亮会盖住正文。数量由云控远景粒数除以 4 得到（6~18 粒）。
 */
@Composable
fun NewYearForegroundSnow(
        accent: Color,
        motion: Boolean,
        count: Int,
        modifier: Modifier = Modifier,
        alpha: Float = 1f,
) {
    if (!motion || alpha <= 0.01f || count <= 0) {
        return
    }
    val n = count.coerceIn(1, 40)
    val dp = LocalDensity.current.density
    // 36s 一轮：比远景慢 40%，近景才有"贴在镜头前"的滞后感
    val trans = rememberInfiniteTransition(label = "ny_near")
    val phase by trans.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(36_000, easing = LinearEasing), RepeatMode.Restart),
            label = "ny_near_phase")
    val field = remember(n, dp) { SnowField(n, near = true, dp = dp) }

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) {
            return@Canvas
        }
        drawSnow(field, accent, phase, w, h, alpha, nearAlphaScale = 1f)
    }
}

// ---------------------------------------------------------------------------- 四周外发光

/**
 * 屏幕四周的**外发光**：一圈柔和的彩虹光晕从边缘往里渗，呼吸起伏。
 *
 * <p><b>不是沿边跑的光点</b>。之前做过彗星沿周长走，那是"描边动画"，不是"泛光"。
 * 泛光的主体是光晕本身：四条边的渐变 + 四个角的径向补光，边缘内侧最亮、往里 160dp 化掉，
 * 像屏幕边框在往外发光。画在屏幕内侧是因为画布外面画不了 —— 视觉上等价。
 *
 * <p><b>循环彩虹</b>：色相 9s 走完整个色环，四边依次相差 1/4 圈
 * （上 t、右 t+0.25、下 t+0.5、左 t+0.75），所以整圈是一张转动的彩虹，不是固定七色。
 * 四个角取相邻两边的中间色相（+0.125 等），否则直角处会硬接。
 *
 * <p><b>呼吸渐变</b>：明暗 `0.24~1`、光晕宽度也跟着伸缩。两者同步，比只改 alpha 更像呼吸。
 *
 * <p><b>常光</b>：四边光晕与内侧细线都留一段不参与呼吸的底（alpha 0.055 / 0.16），
 * 任何时刻边框都在 —— 全灭再亮起像闪屏。
 *
 * <p><b>流动泛光条</b>：两道 340dp 的软光带沿同一条周长等速循环，一道亮一道暗、相差半周。
 * 每道由 12 个径向光晕叠成，所以看着是"一条光在流"，不是"一个点在跑"。
 * 这是唯一真正"动位置"的一层；彩虹、呼吸、常光都只是颜色/亮度变化。
 *
 * <p>成本：4 个线性渐变矩形 + 4 个角光 + 24 个径向光晕 + 1 条细线。
 * 这层只在首页画 —— 功能页是干活的地方，节日动画跟过去就成干扰。
 */
@Composable
fun NewYearRim(
        accent: Color,
        motion: Boolean,
        modifier: Modifier = Modifier,
        alpha: Float = 1f,
) {
    if (!motion || alpha <= 0.01f) {
        return
    }
    val trans = rememberInfiniteTransition(label = "ny_rim")
    val phase by trans.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(9_000, easing = LinearEasing), RepeatMode.Restart),
            label = "ny_rim_phase")
    val density = LocalDensity.current.density

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) {
            return@Canvas
        }
        val dp = density
        val a = alpha
        // 呼吸：9s 一轮，最暗时留 24% 亮度而不是全灭 —— 全灭再亮起会像闪屏
        val breath = 0.62f + 0.38f * sin(phase * TWO_PI)
        // 光晕半径也呼吸：亮的时候渗得更深（具体半径在下面四边泛光里算）
        val hue = phase % 1f
        // 常光 + 呼吸光拆在同一支 alpha 里，不额外多画一层：
        // 0.055 是常光底（任何时刻都在），0.145 才跟着呼吸走。
        val glowA = (0.055f + 0.145f * breath) * a
        val sat = 0.56f
        // 光带沿这条圆角矩形走；inset 吃掉描边一半，光才不会被画布边界切掉
        val inset = 5f * dp
        val r = 30f * dp
        val rw = w - inset * 2f
        val rh = h - inset * 2f

        // ---- 四边泛光：圆心放在屏幕外侧，光从边缘渗进来。
        //      不用四条线性渐变 —— 那样相邻两边在角上会叠出矩形接缝（预览里很明显）。
        //      径向的圆心在屏外，光晕到角上自然收口，四边衔接是连续的。
        val grow = 0.85f + 0.15f * breath
        val vR = h * 0.40f * grow
        val hR = w * 0.90f * grow
        val edgeGlows = arrayOf(
                Triple(Offset(w * 0.5f, -h * 0.12f), vR, hue),
                Triple(Offset(w * 0.5f, h * 1.12f), vR, hue + 0.5f),
                Triple(Offset(-w * 0.25f, h * 0.5f), hR, hue + 0.75f),
                Triple(Offset(w * 1.25f, h * 0.5f), hR, hue + 0.25f))
        for ((c, rad, ch) in edgeGlows) {
            drawCircle(
                    Brush.radialGradient(
                            listOf(hsv(ch, sat, 1f, glowA), Color.Transparent),
                            center = c, radius = rad),
                    radius = rad, center = c)
        }

        // ---- 流动泛光条：两道柔光沿边框等速循环，一道亮一道暗、相差半周。
        //      不是细线 —— 每道由 12 个径向光晕叠成一条 260dp 的软光带，
        //      所以看着是"一条光在流"，不是"一个点在跑"。
        val per = rimPerimeter(rw, rh, r)
        val stripLen = 340f * dp
        val p = RimPoint()
        for (s in 0..1) {
            val head = (phase + s * 0.5f) * per
            val sa = if (s == 0) a else a * 0.55f
            for (k in 0 until 12) {
                val frac = k / 11f
                val f = 1f - frac
                rimPoint(rw, rh, r, inset, head - stripLen * frac, p)
                val ch = hue + s * 0.5f + frac * 0.24f
                val rad = (18f + 22f * f) * dp
                val c = Offset(p.x, p.y)
                drawCircle(
                        Brush.radialGradient(
                                listOf(hsv(ch, 0.45f, 1f, 0.30f * sa * f * f),
                                        Color.Transparent),
                                center = c, radius = rad),
                        radius = rad, center = c)
            }
        }

        // ---- 发光源：一条很细的彩虹线。只是"光源"，主体是上面那圈光晕。
        val path = Path().apply {
            addRoundRect(RoundRect(inset, inset, w - inset, h - inset, r, r))
        }
        // 细线也留常光底（0.16），呼吸只加 0.36 —— 暗相时边框不会整条消失。
        // 掺 30% 主题蓝：彩虹再怎么转，边框的根还是 2027 这支蓝。
        val lineHue = hsv(hue + 0.125f, 0.42f, 1f, 1f)
        val lineAlpha = (0.16f + 0.36f * breath) * a
        drawPath(path, Color(
                red = 0.70f * lineHue.red + 0.30f * accent.red,
                green = 0.70f * lineHue.green + 0.30f * accent.green,
                blue = 0.70f * lineHue.blue + 0.30f * accent.blue,
                alpha = lineAlpha), style = Stroke(1.2f * dp))
    }
}

/** 圆角矩形周长：四条直边 + 四个 1/4 圆。 */
private fun rimPerimeter(w: Float, h: Float, r: Float): Float =
        2f * (w - 2f * r) + 2f * (h - 2f * r) + 2f * PI.toFloat() * r

/** 复用同一个点容器 —— 两道光 × 12 个采样，不能每采样 new 一个对象。 */
private class RimPoint(var x: Float = 0f, var y: Float = 0f)

/**
 * 沿边框走 [s] 像素后的位置，顺时针，从「上边左端」起算。
 *
 * <p>直边按长度、圆角按弧长（`角度 = d / r`），用的是同一把尺子 —— 这是等速的关键。
 * 旋转 sweep 渐变做不到这一点：角度到周长非线性，横边上会明显加速。
 */
private fun rimPoint(w: Float, h: Float, r: Float, inset: Float, s: Float, out: RimPoint): RimPoint {
    val per = rimPerimeter(w, h, r)
    var d = ((s % per) + per) % per
    val sw = w - 2f * r
    val sh = h - 2f * r
    val arc = PI.toFloat() * r / 2f

    if (d < sw) {
        out.x = inset + r + d
        out.y = inset
        return out
    }
    d -= sw
    if (d < arc) {
        val ang = -PI.toFloat() / 2f + d / r
        out.x = inset + w - r + cos(ang) * r
        out.y = inset + r + sin(ang) * r
        return out
    }
    d -= arc
    if (d < sh) {
        out.x = inset + w
        out.y = inset + r + d
        return out
    }
    d -= sh
    if (d < arc) {
        val ang = d / r
        out.x = inset + w - r + cos(ang) * r
        out.y = inset + h - r + sin(ang) * r
        return out
    }
    d -= arc
    if (d < sw) {
        out.x = inset + w - r - d
        out.y = inset + h
        return out
    }
    d -= sw
    if (d < arc) {
        val ang = PI.toFloat() / 2f + d / r
        out.x = inset + r + cos(ang) * r
        out.y = inset + h - r + sin(ang) * r
        return out
    }
    d -= arc
    if (d < sh) {
        out.x = inset
        out.y = inset + h - r - d
        return out
    }
    d -= sh
    val ang = PI.toFloat() + d / r
    out.x = inset + r + cos(ang) * r
    out.y = inset + r + sin(ang) * r
    return out
}

/** Compose 没有 hsv 构造器 —— 有，但这里包一层统一饱和度/亮度，免得四处写魔数。 */
private fun hsv(hue: Float, sat: Float, value: Float, alpha: Float): Color {
    val h = ((hue % 1f) + 1f) % 1f * 6f
    val i = h.toInt()
    val f = h - i
    val q = value * (1f - sat)
    val p = value * (1f - sat * f)
    val t = value * (1f - sat * (1f - f))
    val (rr, gg, bb) = when (i) {
        0 -> Triple(value, t, q)
        1 -> Triple(p, value, q)
        2 -> Triple(q, value, t)
        3 -> Triple(q, p, value)
        4 -> Triple(t, q, value)
        else -> Triple(value, q, p)
    }
    return Color(rr, gg, bb, alpha.coerceIn(0f, 1f))
}

// ---------------------------------------------------------------------------- 落雪绘制

/**
 * 浅色主题下的雪色：把强调色按比例压暗成冷灰蓝。
 *
 * <p>为什么不能继续用白色：浅色底本身就是云白（`#F2F5FA`），纯白颗粒和底色的
 * 对比度不到 3%，等于整层雪看不见 —— 节日主题在浅色下会"凭空消失"。
 * 压到 42% 亮度后与云白底形成稳定对比，同时保留"雪来自强调色"的同源感。
 */
private fun lightSnowTone(accent: Color): Color =
        Color(
                red = accent.red * 0.42f,
                green = accent.green * 0.44f,
                blue = accent.blue * 0.52f,
                alpha = 1f)

/**
 * 一次把所有粒子画完。远景近景共用，只有 [SnowField] 里的参数不同。
 *
 * @param nearAlphaScale 远景整体压暗一点，免得在深色照片上抢内容
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSnow(
        f: SnowField,
        accent: Color,
        t: Float,
        w: Float,
        h: Float,
        alpha: Float,
        nearAlphaScale: Float,
) {
    // 全局风：两条整数倍频的正弦叠加，一个来回约 9~13 秒，很轻。
    // 必须是整数倍，否则 t 从 1 回到 0 时风会突变。
    val gust = sin(t * TWO_PI * 2f) * 0.62f + sin(t * TWO_PI * 3f + 1.7f) * 0.38f
    // 天幕的呼吸也顺带影响雪的亮度：整体像被极光照亮，而不是一层固定的点
    val light = 0.90f + 0.10f * sin(t * TWO_PI)

    for (i in 0 until f.n) {
        val laps = f.laps[i]
        // 纵向：t * 整数圈，循环处连续
        val y = (f.y[i] + t * laps) % 1f
        // 横向摆动：角频率同样取整数倍（laps），循环处才不抽
        val sway = sin(t * TWO_PI * laps + f.phase[i])
        val x = f.x[i] * w + sway * f.amp[i] + gust * f.amp[i] * 1.15f

        // 上下边缘淡入淡出：粒子在 y=0/1 处不是"突然出现"，而是淡着来
        val edge = min(1f, min(y, 1f - y) * 9f)
        // 闪烁：每粒自己的频率（2+laps 仍是整数），像雪面反光
        val twinkle = 0.74f + 0.26f * sin(t * TWO_PI * (2 + laps) + f.twinkle[i])

        val aa = f.a[i] * edge * twinkle * light * alpha * nearAlphaScale
        if (aa <= 0.004f) {
            continue
        }
        // 主题色颗粒不能是「纯蓝点」——在深色底上会和星点/噪点混在一起，一眼假。
        // 掺 58% 白，做成淡淡的冰蓝，只在近处才隐约看出和强调色同源。
        //
        // 浅色主题下这套取色整体反过来：纯白颗粒在云白底上等于不存在，
        // 掺白的冰蓝更是直接消失。所以浅色底改用「强调色压暗」的冷灰蓝 ——
        // 同样是雪，只是深色底画亮、浅色底画暗，两边都能看见。
        val light = !MwTokens.isDark
        val plainTone = if (light) lightSnowTone(accent) else Color.White
        val tintedTone = if (light) lightSnowTone(accent) else iceTone(accent)
        val c = if (f.tinted[i]) {
            tintedTone.copy(alpha = min(1f, aa * 1.15f))
        } else {
            plainTone.copy(alpha = min(1f, aa))
        }
        // 横向绕回：粒子从右边出界后从左边界进来
        val xx = ((x % w) + w) % w
        drawCircle(c, f.r[i], Offset(xx, y * h))
    }
}

/**
 * 每颗粒子的静态参数。**只算一次**，之后每帧只读数组。
 *
 * <p>景深 `d` 决定半径、透明度、摆幅、圈速四件事 —— 四者必须同源，否则会出现
 * 「小颗粒飞得比大颗粒快」这种一眼假的组合。
 */
private class SnowField(val n: Int, near: Boolean, dp: Float) {
    val x = FloatArray(n)
    val y = FloatArray(n)
    val laps = IntArray(n)
    val r = FloatArray(n)
    val a = FloatArray(n)
    val amp = FloatArray(n)
    val phase = FloatArray(n)
    val twinkle = FloatArray(n)
    val tinted = BooleanArray(n)

    init {
        /*
         * 参数是在 1080×1920 的实际像素上校过的（拿包内 mw_bg 合成后逐版看），
         * 不是拍脑袋。第一版半径给到 8px、alpha 给到 0.78，结果像一层浮尘/气泡，
         * 完全不是雪。雪花要小、要暗、要密，只有极少数近景片允许虚成大 bokeh。
         */
        val rMin = (if (near) 1.55f else 0.55f) * dp
        val rSpan = (if (near) 3.0f else 1.45f) * dp
        val aMin = if (near) 0.07f else 0.20f
        val aSpan = if (near) 0.10f else 0.46f
        val ampMin = (if (near) 8f else 3.0f) * dp
        val ampSpan = (if (near) 16f else 9.0f) * dp
        // 冰蓝颗粒很稀疏：远景 1/12、近景 1/6；再多就成了彩色噪点
        val tintEvery = if (near) 6 else 12

        for (i in 0 until n) {
            val d = hash(i + 4211)                    // 景深 0..1，0 最远
            x[i] = hash(i)
            y[i] = hash(i + 977)
            laps[i] = 1 + (d * 3f).toInt()            // 1/2/3 屏，整数才连续
            r[i] = rMin + d * rSpan
            a[i] = aMin + d * aSpan
            amp[i] = ampMin + d * ampSpan
            phase[i] = hash(i + 1931) * TWO_PI
            twinkle[i] = hash(i + 3847) * TWO_PI
            tinted[i] = i % tintEvery == 0
        }
    }
}

private const val TWO_PI = 6.2831855f

/** 冰蓝：58% 白 + 42% 强调色。纯蓝点太假，纯白点又和强调色脱节。 */
private fun iceTone(accent: Color): Color = Color(
        red = 0.58f + 0.42f * accent.red,
        green = 0.58f + 0.42f * accent.green,
        blue = 0.58f + 0.42f * accent.blue,
        alpha = 1f)

/** GLSL 那个经典哈希：同一条输入永远同一个 [0,1) 值，不同输入之间互不相关。 */
private fun hash(k: Int): Float {
    val v = sin(k * 12.9898f) * 43758.5453f
    return v - floor(v)
}

// ---------------------------------------------------------------------------- 面板霜边

/**
 * 新春主题下玻璃面板的「霜边」：顶部一层极淡的强调色反光，往下 55% 化掉。
 *
 * <p>为什么放在面板而不是再加一层覆盖物：主题要"到处都在"，但每加一层全屏覆盖物就是
 * 一次全屏合成。改面板自己的 surface 是零成本的 —— 面板本来就要画那一层白反光，
 * 只是把它染成主题色。
 *
 * @param accent 强调色
 * @param strength 0~1，主题淡入淡出时用
 */
fun newYearFrost(accent: Color, strength: Float = 1f): Brush {
    return Brush.verticalGradient(
            0f to accent.copy(alpha = 0.085f * strength),
            1f to Color.Transparent)
}

/** 霜边的描边色：比常规的白 10% 更亮一点，且带主题色。 */
fun newYearEdge(accent: Color, strength: Float = 1f): Color {
    return accent.copy(alpha = 0.10f + 0.16f * strength)
}
