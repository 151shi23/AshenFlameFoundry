package com.mineways.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * 首页动效（绘制阶段读滚动状态，不触发重组）：
 *  · 顶栏随滚动上移 / 缩小 / 淡出，阈值、位移、缩放幅度全部来自主题令牌；
 *  · 背景照片差速视差；
 *  · 按压缩放只作用于绘制层，不挤动相邻行。
 *
 * 已删掉 `mwStaggerEnter`：一份无人调用的重复入场实现，和 MwHome 的 rememberMwEnter 重复。
 */

/** 顶栏随滚动收缩。motion=false 时完全静止，不产生位移。 */
fun Modifier.mwScrollHeader(state: LazyListState, motion: Boolean = true): Modifier = graphicsLayer {
    if (!motion) {
        return@graphicsLayer
    }
    val first = state.firstVisibleItemIndex
    val offset = state.firstVisibleItemScrollOffset
    val base = MwTokens.rollThresholdPx
    val scrolled = if (first == 0) offset.toFloat() else base * 2.1f + offset
    val p = (scrolled / base).coerceIn(0f, 1f)
    val fade = MwTokens.topbarFade
    translationY = -p * MwTokens.rollDistancePx * (fade * 2f)
    // 最多淡到 35%：原来 fade=100 会淡到 0，顶栏整条消失，和「让位不是消失」相反。
    alpha = 1f - p * fade * 0.65f
    val s = 1f - p * MwTokens.rollScaleTarget * (fade * 2f)
    scaleX = s
    scaleY = s
}

/** 背景差速视差：正向 factor 让背景比内容滚得慢，仍在 draw 阶段读状态。 */
fun Modifier.mwScrollParallax(state: LazyListState, factor: Float): Modifier = graphicsLayer {
    if (factor <= 0f) {
        return@graphicsLayer
    }
    val first = state.firstVisibleItemIndex
    val offset = state.firstVisibleItemScrollOffset
    val scrolled = if (first == 0) offset.toFloat() else MwTokens.rollThresholdPx * 2.1f + offset
    translationY = scrolled * factor
}

/** 分类栏的浮动感：滚动时轻微下压 + 收缩，绘制阶段读状态，不挤动列表。 */
fun Modifier.mwCategoryFloat(state: LazyListState): Modifier = graphicsLayer {
    val first = state.firstVisibleItemIndex
    val offset = state.firstVisibleItemScrollOffset
    val base = MwTokens.rollThresholdPx
    val scrolled = if (first == 0) offset.toFloat() else base * 2.1f + offset
    val p = (scrolled / base).coerceIn(0f, 1f)
    translationY = p * 6f
    val s = 1f - p * 0.02f
    scaleX = s
    scaleY = s
}

/**
 * 行按压的绘制层回弹：幅度来自主题 press_scale，关动效时直接回到 1f。
 * 变暗由调用点的动画背景处理（见 MwToolRow / MwToolTile），这里只负责缩放。
 */
@Composable
fun Modifier.mwPressScale(pressed: Boolean, motion: Boolean = true): Modifier {
    val s by animateFloatAsState(
            targetValue = if (pressed && motion) MwTokens.pressScaleTarget else 1f,
            animationSpec = spring(dampingRatio = 0.80f, stiffness = 520f),
            label = "row_press")
    // 静止（未按压）时不挂 graphicsLayer：列表几十行各常驻一层图层会白白增加合成开销；
    // 只有按压动画期间才动态加一层，松手回到 1f 即撤掉。
    if (s == 1f) {
        return this
    }
    return this.graphicsLayer {
        scaleX = s
        scaleY = s
    }
}
