package com.mineways.ui

import android.content.Context
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mineways.ui.skin.MwFonts
import com.mineways.ui.skin.MwSkin

/**
 * Java 侧把 Compose 界面挂上去的唯一入口。
 *
 * 走的是这个 App 里已经验证过的路子：底部玻璃导航栏（{@link com.mineways.LiquidGlassNav}）
 * 就是「View 壳里塞一个 ComposeView」，它不手动设任何 owner —— 因为 ComposeView 找宿主环境时
 * 会沿父链往上找，而页面本来就挂在 Activity 的视图树里。照抄这个成熟做法，不引入新依赖，
 * 也不必为 API 30 以下写一套降级（那正是"ComposeView requires a ViewTreeLifecycleOwner"
 * 崩溃最容易冒出来的地方）。
 */
object MwHost {

    /** 页签屏（全部 / 免费 / 白名单功能 / 限制）。 */
    @JvmStatic
    fun tabView(context: Context, index: Int, bottomPadDp: Int): ComposeView =
            view(context, bottomPadDp) { host, pad -> MwTabScreen(host, index, pad) }

    /** 关于页。 */
    @JvmStatic
    fun aboutView(context: Context, bottomPadDp: Int): ComposeView =
            view(context, bottomPadDp) { host, pad -> MwAboutScreen(host, pad) }

    private fun view(context: Context, bottomPadDp: Int,
            content: @Composable (MwUiHost, Dp) -> Unit): ComposeView {
        val host = context as? MwUiHost
                ?: throw IllegalStateException("宿主 Activity 必须实现 MwUiHost")
        val view = ComposeView(context)
        // 玻璃导航栏悬浮在内容之上，页面要能滚到它下面那片空白才算到底
        view.clipToPadding = false
        view.setContent {
            // 播放悬浮条不再挂在这里：它挂在 Activity 的内容层上（见 MwMusicFloat），
            // 这样切到任何页面都还在，而且只有一份、不会跟页面级玻璃抢同一棵树的录制。
            //
            // 自定义字体：主题里存的是 fonts/ 下的文件名，这里把它变成 FontFamily 塞进
            // LocalTextStyle —— 所有没有显式指定字体的 Text 都会跟随，不用逐处改调用点。
            val ver = MwSkin.version(context)
            val theme = remember(ver) { MwSkin.load(context) }
            val family = remember(ver) {
                // 优先用导入的外部字体；没导入时，默认 sans 使用轻量双语字体（Google Sans + 系统中文）
                MwFonts.family(context, theme.fontFile) ?: when (theme.font) {
                    "serif" -> FontFamily.Serif
                    "mono" -> FontFamily.Monospace
                    "cursive" -> FontFamily.Cursive
                    else -> MwDefaultFonts.composeFontFamily
                }
            }
            /*
             * 字号 / 界面缩放：改的是 LocalDensity，不是逐个 Text 改 sp。
             *  · fontScale（85–115）只影响 sp → 字变大变小，卡片高度跟着自适应；
             *  · uiScale（88–112）连 dp 一起放大 → 整屏等比缩放，给"字大但行距太挤"的人用。
             * 两者相乘而不是覆盖：先定界面尺度，再叠字号，顺序颠倒会让 dp 也跟着字号跑。
             */
            val base = LocalDensity.current
            val scaled = remember(base, theme.fontScale, theme.uiScale) {
                Density(base.density * (theme.uiScale / 100f), base.fontScale * (theme.fontScale / 100f))
            }
            val weight = remember(ver) {
                when (theme.fontWeight) {
                    "medium" -> FontWeight.Medium
                    "bold" -> FontWeight.SemiBold
                    else -> null
                }
            }
            /*
             * 字体分家：正文一支、标题一支。
             *
             * 之前只往 LocalTextStyle 塞了正文那一支，但界面里所有文字都走 MwType 的
             * TextStyle（BasicText 不读 LocalTextStyle），所以「标题独立字体」等于没设。
             * 这里把两支一起灌进 MwTokens，由 MwType 显式写进 TextStyle。
             */
            MwTokens.setBodyFamily(family)
            val titleFamily = remember(ver) { MwFonts.family(context, theme.titleFontFile) }
            MwTokens.setTitleFamily(titleFamily ?: family)
            val pluginStyles = remember(ver) {
                com.mineways.plugin.PluginUi.composeStyles(context)
            }
            CompositionLocalProvider(
                    LocalPluginStyles provides pluginStyles,
                    LocalDensity provides scaled,
                    LocalTextStyle provides LocalTextStyle.current.copy(
                            fontFamily = family,
                            fontWeight = weight ?: LocalTextStyle.current.fontWeight,
                            fontFeatureSettings = MwDefaultFonts.TABULAR_NUMS)
            ) {
                content(host, bottomPadDp.dp)
            }
        }
        return view
    }
}
