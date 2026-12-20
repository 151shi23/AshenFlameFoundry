package com.mineways.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/**
 * 2027 新春主题的 Compose 侧。
 *
 * <p>主题本身的状态在 [com.mineways.newyear.FestivalTheme]（Java 静态，绘制热路径要读它，
 * 不能每帧读盘）。但静态字段不是 Compose 的 State，改了不会重组 —— 所以这里放一个
 * 版本号：[MwFestival.version] 被 [MwTokens.spec] 读一次，切换主题时 [bump] 一下，
 * 所有在组合期取过 spec 的页面自动重组，不用 recreate Activity。
 *
 * <p>注意：`remember(host) { host.spec() }` 那种缓存会把重组吃掉 —— 缓存键里必须带上
 * [version]，否则切了主题首页还是旧配色（真机上就是这么漏的）。
 *
 * <p>旧版 NewYearSnow（落雪）已删除：落梅 / 金屑现在在 MwNewYearMotif.kt 的
 * [NewYearPetals]。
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
     * 当前是不是新春主题。
     *
     * <p>读 [version] 是刻意的：在组合期调用一次这个属性，就订阅了主题切换 ——
     * 之后 [bump] 会让调用方重组。真实状态仍以
     * [com.mineways.newyear.FestivalTheme.active] 为准（那边绘制热路径也在读）。
     */
    val active: Boolean
        get() = version >= 0 && com.mineways.newyear.FestivalTheme.active()
}
