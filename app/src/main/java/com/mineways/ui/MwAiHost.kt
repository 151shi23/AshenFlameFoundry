package com.mineways.ui

import android.view.View
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.delay

/**
 * 全局 AI 浮层（插件页签也能用）。
 *
 * <p>原来 AI 面板只画在原生首页 [MwHomeScreen] 里；一旦「全部 / 免费 / 白名单功能」这些页签被
 * 插件页整页接管（{@code contributes.tabs[].replace + fullBleed}），原生首页不在屏上，
 * 插件页调 {@code AFFPlugin.hostAi()} 只会改状态、看不到面板。这里把同一块 [MwAiOverlay]
 * 挂到 MainActivity 内容层最上面，只在「当前是插件页签」时接管显示（原生页签仍由首页自己画，
 * 两者互不重叠）。</p>
 *
 * <p>显示 / 隐藏与导航栏让位沿用同一条路径：[MwUiHost.ACTION_AI_OPEN]（url = "1"/"0"），
 * 所以返回键、底栏隐藏动画、会话状态（[MwAi.chat]）与原生入口完全一致。</p>
 */
@androidx.compose.runtime.Composable
fun MwAiGlobalOverlay() {
    var open by MwAiBus.open
    var active by MwAiBus.pluginActive
    val context = LocalContext.current
    val isDark = MwTokens.syncComposeTheme()
    val spec = remember(context, isDark, com.mineways.ui.skin.MwSkin.version(context)) {
        MwTokens.spec(context)
    }
    val tier = rememberMwTier(context)
    val bd = rememberLayerBackdrop()
    val gate = remember { com.mineways.cloud.CloudCatalog.gate() }
    val hint = remember(gate) {
        gate.flag("ui_ai_hint", "").ifBlank { "问我任何问题，比如：帮我找一个转换工具…" }
    }
    val ripple = remember(gate) { gate.flag("ui_ai_ripple", "") != "0" }
    val dev = remember { com.mineways.ApiEnv.isDev() }
    val show = open && active
    LaunchedEffect(show) {
        try {
            findHost(context)?.run(MwUiHost.ACTION_AI_OPEN, null, if (show) "1" else "0")
        } catch (t: Throwable) {
        }
    }
    MwAiOverlay(
        visible = show,
        onDismiss = { MwAiBus.open.value = false },
        backdrop = bd,
        spec = spec,
        tier = tier,
        hint = hint,
        ripple = ripple && spec.motion,
        dev = dev,
        chat = MwAi.chat,
    )
}

/** 从 Context（可能是 ContextThemeWrapper）里找实现了 [MwUiHost] 的 Activity。 */
private fun findHost(c: android.content.Context?): MwUiHost? {
    var cur = c
    var guard = 0
    while (cur != null && guard++ < 8) {
        if (cur is MwUiHost) return cur
        if (cur is android.content.ContextWrapper) {
            val base = cur.baseContext
            if (base === cur) break
            cur = base
        } else {
            break
        }
    }
    return null
}

/**
 * 给 MainActivity 用：造一块挂 [MwAiGlobalOverlay] 的全屏 ComposeView。
 *
 * <p>不可见时整块 View 置 GONE（不拦截触摸、不参与布局），显示时再置 VISIBLE；
 * 退出动画（180ms 淡出）播完再收起，不会硬切。</p>
 */
object MwAiHost {

    @JvmStatic
    fun createOverlayView(context: android.content.Context): View {
        val cv = ComposeView(context)
        cv.visibility = View.GONE
        cv.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        cv.setContent {
            val show = MwAiBus.open.value && MwAiBus.pluginActive.value
            LaunchedEffect(show) {
                if (show) {
                    cv.visibility = View.VISIBLE
                } else {
                    delay(260)
                    cv.visibility = View.GONE
                }
            }
            MwAiGlobalOverlay()
        }
        return cv
    }
}
