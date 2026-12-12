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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.floor
import kotlin.math.sin

/**
 * 2027 新年主题的 Compose 侧。
 *
 * <p>主题本身的状态在 [com.mineways.newyear.FestivalTheme]（Java 静态，绘制热路径要读它，
 * 不能每帧读盘）。但静态字段不是 Compose 的 State，改了不会重组 —— 所以这里放一个
 * 版本号：[MwFestival.version] 被 [MwTokens.spec] 读一次，切换主题时 [bump] 一下，
 * 所有在组合期取过 spec 的页面自动重组，不用 recreate Activity。
 *
 * <p>注意：`remember(host) { host.spec() }` 那种缓存会把重组吃掉 —— 缓存键里必须带上
 * [version]，否则切了主题首页还是旧配色（真机上就是这么漏的）。
 */
object MwFestival {

    /** 主题版本号。切换主题时 +1；读它的组合会被标记为需要重组。 */
    var version by mutableIntStateOf(0)
        private set

    /** 主题变了，通知界面重算。 */
    fun bump() {
        version++
    }

    /**
     * 当前是不是 2027 主题。
     *
     * <p>读 [version] 是刻意的：在组合期调用一次这个属性，就订阅了主题切换 ——
     * 之后 [bump] 会让调用方重组。真实状态仍以
     * [com.mineways.newyear.FestivalTheme.active] 为准（那边绘制热路径也在读）。
     */
    val active: Boolean
        get() = version >= 0 && com.mineways.newyear.FestivalTheme.active()
}

/**
 * 落雪。
 *
 * <p>两层：远景（[near] = false）垫在内容下面，粒小、数量多、速度快，给深度；
 * 近景（[near] = true）画在内容之上、顶栏之下，粒大、数量少、速度慢、透明度低，
 * 保证滚动区域里也一定看得到。只有一层远景的话，卡片一多就基本被盖住了。
 *
 * <p>为什么这个「无限循环」可以留：① 一年只活 12-31 到 01-07，不是常驻装饰；
 * ② 纯 [Canvas.drawCircle]，没有模糊、没有路径效果、不进布局；③ 读 [progress]
 * 发生在绘制阶段而不是组合阶段，只失效重绘，不触发重组。
 *
 * <p>两个坑，都是真机上踩出来的：
 * <ul>
 *   <li><b>不能用「黄金分割取模」当随机数</b>。x 与 y 都是同一个 s 的线性函数时，
 *       粒子会排在几条斜线上，看着像噪点不像雪。这里用 GLSL 那个 sin 哈希，
 *       每个属性独立取，互不相关。</li>
 *   <li><b>圈速必须是整数</b>。`fract(seed + progress * 整数)` 在 progress 从 1 回到 0
 *       时位置连续，不会整屏跳一下。</li>
 * </ul>
 */
@Composable
fun NewYearSnow(
        accent: Color,
        motion: Boolean,
        count: Int,
        modifier: Modifier = Modifier,
        near: Boolean = false,
) {
    if (!motion || count <= 0) {
        return
    }
    val n = count.coerceAtMost(120)
    val trans = rememberInfiniteTransition(label = "newyear_snow")
    val progress by trans.animateFloat(
            0f,
            1f,
            infiniteRepeatable(
                    tween(if (near) 36000 else 26000, easing = LinearEasing),
                    RepeatMode.Restart),
            label = "newyear_snow_phase")

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) {
            return@Canvas
        }
        // 用 dp 而不是屏宽比例：不然小屏上一粒只有一两个像素，等于没画
        val dp = density
        val rMin = (if (near) 2.4f else 0.9f) * dp
        val rSpan = (if (near) 4.2f else 2.0f) * dp
        val aMin = if (near) 0.13f else 0.42f
        val aSpan = if (near) 0.15f else 0.46f
        val swayAmp = (if (near) 26f else 12f) * dp

        for (i in 0 until n) {
            val x0 = hash(i)                                   // 起始横向位置
            val y0 = hash(i + 977)                             // 起始纵向位置
            val laps = 1 + (hash(i + 1931) * 3f).toInt()       // 1/2/3 屏每轮，整数才连续
            val y = (y0 + progress * laps) % 1f
            val sway = sin(progress * 6.2831855f * laps + i * 1.7f)
            val x = x0 * w + sway * swayAmp
            val r = rMin + hash(i + 2887) * rSpan
            val a = aMin + hash(i + 3847) * aSpan
            // 每 7 粒掺一颗主题色的，让雪跟强调色同源，不是纯白噪点
            val c = if (i % 7 == 0) accent.copy(alpha = (a * 1.15f).coerceAtMost(1f))
            else Color.White.copy(alpha = a)
            drawCircle(c, r, Offset(((x % w) + w) % w, y * h))
        }
    }
}

/** GLSL 那个经典哈希：同一条输入永远同一个 [0,1) 值，不同输入之间互不相关。 */
private fun hash(k: Int): Float {
    val v = sin(k * 12.9898f) * 43758.5453f
    return v - floor(v)
}
