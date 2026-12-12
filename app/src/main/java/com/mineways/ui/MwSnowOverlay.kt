package com.mineways.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.PixelFormat
import android.graphics.RectF
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.mineways.ui.skin.MwTheme
import com.mineways.ui.snow.MwSnowScene
import com.mineways.ui.snow.SnowLog
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * 新年落雪（粒子 + 物理雪堆）在 Compose 里的唯一入口。
 *
 * <p><b>为什么不用 AndroidView 盖在内容上</b>：全屏 AndroidView 即使
 * `dispatchTouchEvent` 返回 false，Compose 的命中测试仍会把它当成最上层节点，
 * 结果是列表滑不动、按钮点不到。
 *
 * <p>现在把 [MwSnowScene] 挂到 Activity 的独立 Window 上，并设置
 * [WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE]。它是真正的系统层窗口：
 * 视觉在按钮/卡片上方，触摸直接穿透给 App 主窗口。雪堆 surface 仍由
 * [listState] 的可见项矩形提供。
 */
@Composable
fun MwSnowOverlay(
    spec: MwTokens.Spec,
    tier: MwTier,
    modifier: Modifier = Modifier,
    /** 首页列表：可见卡片也会接雪。null = 只让顶栏/搜索框/底栏接雪。 */
    listState: LazyListState? = null,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val theme = spec.theme

    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val gutter = with(density) { MwTokens.gutter.toPx() }
        val topPad = with(density) { 10.dp.toPx() }
        val barH = with(density) { theme.topbarHeight.dp.toPx() }
        val searchH = with(density) { theme.searchHeight.dp.toPx() }
        val gap = with(density) { theme.panelGap.dp.toPx() }
        val navH = with(density) { theme.navHeight.dp.toPx() }
        val radius = barH / 2f

        // 顶栏 + 搜索框：不随滚动变化。
        // 导航栏不再作为雪面，雪堆不会堆在底栏上。
        val fixed = remember(
                wPx, gutter, topPad, barH, searchH, gap,
                spec.showTopBar, spec.showSearch) {
            val out = ArrayList<RectF>(1)
            if (spec.showTopBar || spec.showSearch) {
                var bottom = topPad
                if (spec.showTopBar) {
                    bottom += barH
                    if (spec.showSearch) bottom += gap
                }
                if (spec.showSearch) bottom += searchH
                out.add(RectF(gutter, topPad, (wPx - gutter).coerceAtLeast(gutter + 1f), bottom))
            }
            out
        }

        val scene = remember(activity) {
            activity?.let {
                try {
                    MwSnowScene(it)
                } catch (t: Throwable) {
                    SnowLog.e("overlay.create", "scene construct failed", t)
                    null
                }
            }
        }

        // 独立 Window：视觉在最上层，FLAG_NOT_TOUCHABLE 保证触摸穿透。
        DisposableEffect(activity, scene, hPx, navH) {
            var added = false
            var wm: WindowManager? = null
            if (activity != null && scene != null) {
                try {
                    wm = activity.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                    val params = WindowManager.LayoutParams(
                            WindowManager.LayoutParams.MATCH_PARENT,
                            if (navH > 0f && hPx > navH) (hPx - navH).toInt()
                            else WindowManager.LayoutParams.MATCH_PARENT,
                            WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
                            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                    or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                                    or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                                    or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                            PixelFormat.TRANSLUCENT)
                    params.token = activity.window.decorView.windowToken
                    params.gravity = Gravity.TOP or Gravity.START
                    params.x = 0
                    params.y = 0
                    scene.isClickable = false
                    scene.isFocusable = false
                    scene.setGroundPile(false)
                    wm.addView(scene, params)
                    added = true
                    SnowLog.i("overlay.window", "attached not-touchable h="
                            + params.height)
                } catch (t: Throwable) {
                    SnowLog.e("overlay.window", "addView failed", t)
                }
            }
            onDispose {
                try {
                    scene?.setRunning(false)
                } catch (t: Throwable) {
                    SnowLog.e("overlay.dispose", "setRunning failed", t)
                }
                if (added && wm != null && scene != null) {
                    try {
                        wm.removeViewImmediate(scene)
                        SnowLog.i("overlay.window", "detached")
                    } catch (t: Throwable) {
                        SnowLog.e("overlay.window", "removeView failed", t)
                    }
                }
            }
        }

        // 固定面 + 主题参数
        LaunchedEffect(scene, fixed, theme, spec.motion) {
            val v = scene ?: return@LaunchedEffect
            try {
                v.setSurfaces(fixed, radius)
                applySnowTheme(v, theme, spec.motion)
            } catch (t: Throwable) {
                SnowLog.e("overlay.update", "apply theme/surfaces failed", t)
            }
        }

        // 可见卡片 → 雪面；只推 View，不触发 Compose 重组。
        LaunchedEffect(scene, listState, theme.snowCoverCards, fixed, wPx, gutter) {
            val v = scene ?: return@LaunchedEffect
            val state = listState ?: return@LaunchedEffect
            if (!theme.snowCoverCards) {
                return@LaunchedEffect
            }
            var lastCount = -1
            snapshotFlow<List<Int>> {
                val layout = state.layoutInfo
                val base = layout.viewportStartOffset
                val info = layout.visibleItemsInfo
                val flat = ArrayList<Int>(info.size * 2)
                for (i in info.indices) {
                    val item = info[i]
                    val h = item.size
                    if (h < 40) continue
                    flat.add(item.offset - base)
                    flat.add(h)
                }
                flat
            }
                    .distinctUntilChanged()
                    .collect { flat ->
                        val rects = ArrayList<RectF>(fixed.size + flat.size / 2)
                        rects.addAll(fixed)
                        var i = 0
                        while (i + 1 < flat.size && rects.size < 16) {
                            val off = flat[i]
                            val h = flat[i + 1]
                            rects.add(RectF(gutter, off.toFloat(),
                                    wPx - gutter, (off + h).toFloat()))
                            i += 2
                        }
                        try {
                            v.setSurfaces(rects, radius)
                            if (rects.size != lastCount) {
                                lastCount = rects.size
                                SnowLog.i("surface", "n=" + rects.size
                                        + " (fixed=" + fixed.size + ")")
                            }
                        } catch (t: Throwable) {
                            SnowLog.e("surface", "setSurfaces failed n=" + rects.size, t)
                        }
                    }
        }
    }
}

/** 把主题参数灌进场景（factory 与 update 共用一份，避免两处漂移）。 */
private fun applySnowTheme(v: MwSnowScene, theme: MwTheme, motion: Boolean) {
    v.setIntensity(theme.snowDensity / 100f)
    v.setWind(theme.snowWind / 100f)
    v.setBloom(theme.snowBloom / 100f)
    v.setPhysics(theme.snowPhysics / 100f)
    v.setLook(theme.snowEave / 100f, theme.snowSparkle / 100f,
            theme.snowMelt / 100f, theme.snowPileAlpha / 100f)
    v.setPile(theme.snowPile)
    v.setGusts(theme.snowGust)
    v.setRunning(motion)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
