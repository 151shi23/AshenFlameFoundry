package com.mineways.ui

import android.app.Activity
import android.content.Context
import android.graphics.Color as AndroidColor
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mineways.newyear.NewYearGreeting
import kotlinx.coroutines.delay
import java.util.Calendar

/**
 * 2027 新年祝福弹窗：全屏玻璃卡 + 等宽倒计时。
 *
 * <p>为什么不再是 [android.app.AlertDialog]：那个容器只有标题 + 一坨可滚动长文本，
 * 云控一下发整篇就变成「公告」，用户原话是「像宣传片」。现在改成：
 * 倒计时（仪式感）→ 一句人话（最多 3 行，超出省略，不滚动）→ 两枚明确动作。
 *
 * <p>实现方式与 [NewYearIntro] 一致：作为 decorView 上的 overlay，而不是 Android Dialog。
 * 这样 ComposeView 处在 Activity 的 ViewTree 里，生命周期 owner 自动可解析，
 * 不需要手工注入 lifecycle / savedstate；关闭时整层移除，不残留引用。
 */
object NewYearDialog {

    private const val TAG = "newyear_dialog_overlay"

    /**
     * 显示弹窗。
     *
     * @param onReport   点「看看我的这一年」时调用
     * @param onFallback 视图加上去了但没渲染出内容（宽高为 0）时调用，用来回退原生弹窗
     * @return true = 已经加到屏幕上；false = 没加上，调用方必须走兜底，且不能记「今年弹过」
     */
    @JvmStatic
    fun show(activity: Activity, onReport: Runnable?): Boolean =
            show(activity, onReport, null)

    @JvmStatic
    fun show(activity: Activity, onReport: Runnable?, onFallback: Runnable?): Boolean {
        return try {
            if (activity.isFinishing) {
                return false
            }
            val decor = activity.window?.decorView as? ViewGroup ?: return false
            if (decor.findViewWithTag<View>(TAG) != null) {
                // 已经有一层在显示，算成功，不要重复叠
                return true
            }
            val overlay = FrameLayout(activity)
            overlay.tag = TAG
            overlay.setBackgroundColor(AndroidColor.TRANSPARENT)

            val compose = ComposeView(activity)
            try {
                compose.setContent {
                    androidx.compose.runtime.CompositionLocalProvider(
                            LocalPluginStyles provides com.mineways.plugin.PluginUi.composeStyles(activity)) {
                        DialogContent(onClose = {
                            dismiss(overlay)
                        }, onReport = {
                            dismiss(overlay)
                            onReport?.run()
                        })
                    }
                }
            } catch (t: Throwable) {
                return false
            }
            overlay.addView(compose, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT))
            overlay.alpha = 0f
            decor.addView(overlay, ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT))
            if (overlay.parent !== decor) {
                return false
            }
            overlay.animate().alpha(1f).setDuration(180).start()

            // Compose 内容要是没渲染出来，overlay 会是一块透明的空层：用户什么都看不见。
            // 这种情况摘掉它并交给调用方弹原生兜底。
            overlay.post {
                if (overlay.parent != null && (overlay.width == 0 || overlay.height == 0)) {
                    dismiss(overlay)
                    try {
                        onFallback?.run()
                    } catch (t: Throwable) {
                    }
                }
            }
            true
        } catch (t: Throwable) {
            false
        }
    }

    private fun dismiss(overlay: FrameLayout) {
        try {
            overlay.animate()
                    .alpha(0f)
                    .setDuration(160)
                    .withEndAction { (overlay.parent as? ViewGroup)?.removeView(overlay) }
                    .start()
        } catch (t: Throwable) {
            (overlay.parent as? ViewGroup)?.removeView(overlay)
        }
    }

    /** 调试：清掉「今年弹过」的标记。 */
    @JvmStatic
    fun resetForDebug(activity: Activity) {
        try {
            activity.getSharedPreferences("newyear", Context.MODE_PRIVATE)
                    .edit().remove("newyear_dialog_shown").apply()
        } catch (t: Throwable) {
        }
    }
}

@Composable
private fun DialogContent(onClose: () -> Unit, onReport: () -> Unit) {
    val context = LocalContext.current
    val accent = Color(com.mineways.newyear.FestivalTheme.accent(true))
    val giltHi = Color(com.mineways.newyear.FestivalTheme.giltHi())
    val gilt = Color(com.mineways.newyear.FestivalTheme.gilt(true))
    val cardTop = Color(0xF2160F10)
    val cardBottom = Color(0xF20A0809)
    val title = remember { runCatching { NewYearGreeting.title(context) }.getOrDefault("新年快乐") }
    val body = remember {
        runCatching { NewYearGreeting.text(context) }
                .getOrDefault("新的一年，愿你把想造的东西都造出来。")
    }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }
    val remain = remainMsSafe(now)
    val years = Calendar.getInstance().apply {
        timeInMillis = now
        if (get(Calendar.MONTH) == Calendar.DECEMBER) {
            add(Calendar.YEAR, 1)
        }
    }.get(Calendar.YEAR)

    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enter.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
    }
    // 组件样式钩子 dialog：圆角 / 底色 / 不透明度 / 宽度百分比（主题与插件弹层统一生效）
    val dlgSt = pluginStyle("dialog")
    val dlgRadius = dlgSt.psInt("radius", 24).coerceIn(0, 40).dp
    val dlgWidth = dlgSt.psInt("width", 86).coerceIn(50, 100) / 100f
    val dlgBg = dlgSt.psColor("bg", Color.Unspecified)
    val dlgAlpha = dlgSt.psInt("alpha", 95).coerceIn(0, 100) / 100f
    val cardShape = RoundedCornerShape(dlgRadius)
    val cardFill: Brush = if (dlgBg.isSpecified) {
        Brush.verticalGradient(listOf(
                dlgBg.copy(alpha = dlgAlpha),
                dlgBg.copy(alpha = (dlgAlpha * 0.88f).coerceIn(0f, 1f))))
    } else {
        Brush.verticalGradient(listOf(cardTop, cardBottom))
    }

    Box(
            modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.66f))
                    .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null) { onClose() },
            contentAlignment = Alignment.Center) {

        // 弹窗背后：春节走「灯会」版暖幕 + 成串灯笼，元旦走左右两盏宫灯
        if (newYearSpring) {
            SpringVeil(0, true, Modifier.fillMaxSize())
            SpringTopTrim(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(10.dp),
                    alpha = 0.5f)
            SpringLanternString(
                    Modifier.align(Alignment.TopCenter).fillMaxWidth().height(126.dp)
                            .padding(top = 8.dp),
                    count = 5, maxD = 38.dp, sway = true, alpha = 0.95f)
        } else {
            NewYearWarmVeil(0, true, Modifier.fillMaxSize())
            NewYearLanterns(
                    Modifier.align(Alignment.TopCenter).fillMaxWidth().height(120.dp)
                            .padding(top = 10.dp),
                    diameter = 40.dp, sway = true, alpha = 0.95f)
        }

        Box(
                modifier = Modifier
                        .fillMaxWidth(dlgWidth)
                        .graphicsLayer(alpha = enter.value, translationY = (1f - enter.value) * 28f)
                        .clip(cardShape)
                        .background(cardFill)
                        .border(
                                width = 1.dp,
                                color = gilt.copy(alpha = 0.42f),
                                shape = cardShape)
                        // 卡片自己吃掉点击，避免点正文就关掉
                        .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null) { }
                        .padding(22.dp)) {
        // 四角回纹角标（压在卡片内沿，金线 0.34）
        NewYearCorner(Modifier.matchParentSize().padding(6.dp), corner = 12.dp, alpha = 0.34f)
        Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally) {

            // 落款：春节挂斗方「福」，元旦用「春」字方印
            if (newYearSpring) {
                SpringFu(Modifier.size(34.dp), size = 34.dp)
            } else {
                NewYearSeal(Modifier.size(30.dp), size = 30.dp)
            }
            Spacer(Modifier.height(14.dp))
            if (remain > 0) {
                Text(
                        text = formatRemain(remain),
                        color = giltHi,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = 2.sp)
            } else {
                Text(
                        text = years.toString(),
                        color = giltHi,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 46.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = 6.sp)
            }

            Spacer(Modifier.height(12.dp))
            Box(Modifier.width(40.dp).height(1.dp).background(gilt.copy(alpha = 0.55f)))
            Spacer(Modifier.height(12.dp))
            Text(
                    text = title,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    letterSpacing = 1.sp)
            Spacer(Modifier.height(10.dp))
            // 长祝福可滚动：短文案自然高度，超过 210dp 就在卡片里滚。
            // 底部加一层渐隐，提示「下面还有」—— 没有滚动条，不加提示用户不知道能滑。
            val bodyScroll = rememberScrollState()
            Box(
                    modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 210.dp)) {
                Text(
                        text = body,
                        color = Color.White.copy(alpha = 0.74f),
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(bodyScroll)
                                .padding(bottom = 12.dp))
                val canScroll by remember {
                    derivedStateOf { bodyScroll.canScrollForward }
                }
                if (canScroll) {
                    Box(Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(20.dp)
                            .background(Brush.verticalGradient(listOf(
                                    Color(0x000A0809), cardBottom))))
                }
            }
            Spacer(Modifier.height(22.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogButton(
                        text = "继续创作",
                        primary = false,
                        accent = accent,
                        modifier = Modifier.weight(1f),
                        onClick = onClose)
                DialogButton(
                        text = "看看我的这一年",
                        primary = true,
                        accent = accent,
                        modifier = Modifier.weight(1f),
                        onClick = onReport)
            }
        }
        }
    }
}

@Composable
private fun DialogButton(
        text: String,
        primary: Boolean,
        accent: Color,
        modifier: Modifier = Modifier,
        onClick: () -> Unit,
) {
    // 主按钮：朱砂实底 + 白字（onColorFor 按亮度选黑/白，朱砂亮度过阈值会用白字）
    // 次按钮：透明底 + 鎏金细线描边，文字用墨色
    val gilt = Color(com.mineways.newyear.FestivalTheme.gilt(true))
    Box(
            modifier = modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                            if (primary) accent else Color.Transparent)
                    .border(
                            width = 1.dp,
                            color = if (primary) Color.Transparent
                            else gilt.copy(alpha = 0.42f),
                            shape = RoundedCornerShape(12.dp))
                    .clickable { onClick() },
            contentAlignment = Alignment.Center) {
        Text(
                text = text,
                color = if (primary) MwTokens.onColorFor(accent) else Color.White.copy(alpha = 0.86f),
                fontSize = 14.sp,
                fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1)
    }
}

private fun remainMsSafe(now: Long): Long {
    return try {
        val c = Calendar.getInstance()
        c.timeInMillis = now
        val year = c.get(Calendar.YEAR)
        val target = Calendar.getInstance().apply {
            clear()
            set(year + 1, Calendar.JANUARY, 1, 0, 0, 0)
        }
        (target.timeInMillis - now).coerceAtLeast(0L)
    } catch (t: Throwable) {
        0L
    }
}

private fun formatRemain(ms: Long): String {
    val total = ms / 1000L
    val h = total / 3600L
    val m = (total % 3600L) / 60L
    val s = total % 60L
    return String.format(java.util.Locale.US, "%02d:%02d:%02d", h, m, s)
}
