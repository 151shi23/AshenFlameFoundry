package com.mineways.ui

import android.app.Activity
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Calendar

/**
 * 跨年开场。约 2.2 秒，点击跳过，一个跨年只播一次。
 *
 * 失败处理是这里的重点，因为开场如果卡住，后面的祝福弹窗就永远不弹：
 * - 加视图失败 → 不写「今年播过」，下次启动还能再试；
 * - 动画或协程卡住 → 4 秒看门狗强制收场并回调；
 * - Activity 被销毁 / 视图被摘掉 → onDetachedFromWindow 补一次回调；
 * - 回调前检查 Activity 是否还活着，避免在已销毁页面上弹窗。
 */
object NewYearIntro {

    private const val PREF = "newyear"
    private const val KEY_YEAR = "intro_year"
    private const val TAG = "newyear_intro_overlay"

    @JvmStatic
    fun maybeShow(activity: Activity, onDone: Runnable?): Boolean =
            maybeShow(activity, onDone, false)

    /**
     * @param force 调试用：跳过日期与「今年播过」检查，强制再播一次
     * @return true 表示已经加上屏幕（调用方不要再弹祝福）；false 表示没播，调用方应立即弹祝福
     */
    @JvmStatic
    fun maybeShow(activity: Activity, onDone: Runnable?, force: Boolean): Boolean {
        return try {
            if (!alive(activity)) {
                return false
            }
            if (!force && !com.mineways.newyear.FestivalTheme.active()) {
                return false
            }
            val year = targetYear()
            val sp = activity.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            if (!force && sp.getInt(KEY_YEAR, -1) == year) {
                return false
            }
            val decor = activity.window?.decorView as? ViewGroup ?: return false
            if (decor.findViewWithTag<View>(TAG) != null) {
                return false
            }

            val overlay = NewYearIntroOverlay(activity, year) {
                // Activity 已经关了就别再往上弹东西；下次 onResume 会补
                if (alive(activity)) {
                    try {
                        onDone?.run()
                    } catch (t: Throwable) {
                        // 回调失败不影响开场本身
                    }
                }
            }
            overlay.tag = TAG
            decor.addView(overlay, ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT))

            // 加上了才算「今年播过」。加不上不记账，下次启动还能重试。
            if (overlay.parent !== decor) {
                false
            } else {
                sp.edit().putInt(KEY_YEAR, year).apply()
                true
            }
        } catch (t: Throwable) {
            false
        }
    }

    private fun alive(activity: Activity): Boolean {
        if (activity.isFinishing) {
            return false
        }
        return Build.VERSION.SDK_INT < 17 || !activity.isDestroyed
    }

    /** 12 月启动时目标是明年；1 月启动时目标就是今年。 */
    private fun targetYear(): Int {
        val c = Calendar.getInstance()
        val year = c.get(Calendar.YEAR)
        return if (c.get(Calendar.MONTH) == Calendar.DECEMBER) year + 1 else year
    }

    /** 今年是否已经播过；调试入口用它判断「再点一次该演示还是该还原」。 */
    @JvmStatic
    fun hasPlayed(activity: Activity): Boolean {
        return try {
            activity.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                    .getInt(KEY_YEAR, -1) == targetYear()
        } catch (t: Throwable) {
            false
        }
    }

    /** 调试：清掉「今年播过」的标记。 */
    @JvmStatic
    fun resetForDebug(activity: Activity) {
        try {
            activity.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                    .edit().remove(KEY_YEAR).apply()
        } catch (t: Throwable) {
        }
    }
}

private class NewYearIntroOverlay(
        context: Context,
        private val year: Int,
        private val onFinished: () -> Unit,
) : FrameLayout(context) {

    private var finishing = false
    private var notified = false
    private val compose = ComposeView(context)

    init {
        setBackgroundColor(AndroidColor.BLACK)
        try {
            compose.setContent {
                IntroContent(year) { finish() }
            }
            addView(compose, LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT))
        } catch (t: Throwable) {
            // Compose 内容都建不起来，别留一块黑屏挡着首页
            post { forceFinish() }
        }
        // 动画/协程任何一环卡住，到点强制收场
        postDelayed({ forceFinish() }, 4000L)
    }

    private fun finish() {
        if (finishing) {
            return
        }
        finishing = true
        try {
            animate()
                    .alpha(0f)
                    .setDuration(200)
                    .withEndAction { detachAndNotify() }
                    .start()
        } catch (t: Throwable) {
            detachAndNotify()
            return
        }
        // 系统关掉动画时 withEndAction 不保证执行，再补一个定时
        postDelayed({ detachAndNotify() }, 400L)
    }

    private fun forceFinish() {
        finishing = true
        try {
            animate().cancel()
        } catch (t: Throwable) {
        }
        detachAndNotify()
    }

    private fun detachAndNotify() {
        if (notified) {
            return
        }
        notified = true
        try {
            (parent as? ViewGroup)?.removeView(this)
        } catch (t: Throwable) {
        }
        try {
            onFinished()
        } catch (t: Throwable) {
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        // Activity 销毁或视图被摘掉：保证回调只发生一次，祝福不会丢
        notified = true
        try {
            onFinished()
        } catch (t: Throwable) {
        }
    }
}

@Composable
private fun IntroContent(year: Int, onSkip: () -> Unit) {
    val tier = MwDevice.tier(androidx.compose.ui.platform.LocalContext.current)
    val light = !MwTokens.isDark
    // 朱砂 · 鎏金：年份用鎏金高光（黑底 12:1 / 宣纸 6:1），印章与落款压朱砂
    val cinnabar = Color(com.mineways.newyear.FestivalTheme.accent(!light))
    val giltHi = Color(com.mineways.newyear.FestivalTheme.giltHi())
    val gilt = Color(com.mineways.newyear.FestivalTheme.gilt(!light))
    val enter = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }
    val skipped = remember { booleanArrayOf(false) }

    LaunchedEffect(Unit) {
        enter.animateTo(1f, tween(820, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(1500)
        exit.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
        if (!skipped[0]) {
            skipped[0] = true
            onSkip()
        }
    }

    // 玄黑 / 宣纸：与主界面同一套底，不再「点进来突然换一个 App」
    val introBg = if (light) Color(com.mineways.newyear.FestivalTheme.BG_LIGHT)
    else Color(com.mineways.newyear.FestivalTheme.BG_DARK)
    Box(
            modifier = Modifier
                    .fillMaxSize()
                    .background(introBg)
                    .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null) {
                        if (!skipped[0]) {
                            skipped[0] = true
                            onSkip()
                        }
                    },
            contentAlignment = Alignment.Center) {

        // 暖幕：春节走「灯会」版（朱漆暖红 + 上沿金粉），元旦走暖金版
        if (newYearSpring) {
            SpringVeil(0, true, Modifier.fillMaxSize())
            SpringTopTrim(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(10.dp),
                    alpha = 0.55f)
            // 春节开场：成串红灯笼（中间大两边小）垂在上沿，比元旦的两盏更有灯会感
            SpringLanternString(
                    Modifier.align(Alignment.TopCenter).fillMaxWidth().height(130.dp)
                            .padding(top = 2.dp),
                    count = 5, maxD = 44.dp, sway = true, alpha = 1f)
        } else {
            NewYearWarmVeil(0, true, Modifier.fillMaxSize())
            NewYearTopHairline(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(2.dp))
            NewYearLanterns(
                    Modifier.align(Alignment.TopCenter).fillMaxWidth().height(120.dp)
                            .padding(top = 6.dp),
                    diameter = 46.dp, sway = true, alpha = 1f)
        }

        val alpha = enter.value * (1f - exit.value)
        val scale = 0.94f + 0.06f * enter.value

        Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.graphicsLayer(
                        alpha = alpha,
                        scaleX = scale,
                        scaleY = scale)) {
            val yearColor = if (newYearSpring) Color(com.mineways.newyear.FestivalTheme.giltHi())
            else giltHi
            // 上下两条极细金线 + 两端金点：给年份一个"画框"的仪式感
            Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(4.dp).background(gilt.copy(alpha = 0.8f), RoundedCornerShape(2.dp)))
                Box(Modifier.width(46.dp).height(1.dp).background(gilt.copy(alpha = 0.55f)))
                Box(Modifier.size(4.dp).background(gilt.copy(alpha = 0.8f), RoundedCornerShape(2.dp)))
            }
            Spacer(Modifier.height(14.dp))
            Text(
                    text = year.toString(),
                    color = yearColor,
                    fontSize = 68.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 12.sp)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(4.dp).background(gilt.copy(alpha = 0.8f), RoundedCornerShape(2.dp)))
                Box(Modifier.width(46.dp).height(1.dp).background(gilt.copy(alpha = 0.55f)))
                Box(Modifier.size(4.dp).background(gilt.copy(alpha = 0.8f), RoundedCornerShape(2.dp)))
            }
            Spacer(Modifier.height(18.dp))
            // 落款：春节挂「福」斗方 + 新春快乐；元旦用「春」字方印 + 新年快乐
            Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (newYearSpring) {
                    SpringFu(Modifier.size(24.dp), size = 24.dp)
                } else {
                    NewYearSeal(Modifier.size(22.dp), size = 22.dp)
                }
                Text(
                        text = if (newYearSpring) "AFF · 新春快乐" else "AFF · 新年快乐",
                        color = (if (light) Color(0xFF0E1117) else Color.White).copy(alpha = 0.62f),
                        fontSize = 13.sp,
                        letterSpacing = 4.sp)
            }
        }

        Text(
                text = "点击任意处跳过",
                color = (if (light) Color(0xFF0E1117) else Color.White).copy(alpha = 0.28f * alpha),
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 44.dp))
    }
}
