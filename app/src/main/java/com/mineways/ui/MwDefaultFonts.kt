package com.mineways.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.fonts.Font
import android.graphics.fonts.FontFamily
import android.graphics.fonts.FontStyle
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.compose.ui.text.font.AndroidFont
import androidx.compose.ui.text.font.FontLoadingStrategy
import androidx.compose.ui.text.font.FontStyle as ComposeFontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import java.util.concurrent.ConcurrentHashMap
import androidx.compose.ui.text.font.FontFamily as ComposeFontFamily

/**
 * 默认轻量双语字体与等宽数字：
 * - 英文 / 数字 / 标点：Google Sans Variable（180KB，OFL 开源协议）
 * - 中文 / 符号 / Emoji：在 API 29+ 通过系统 sans-serif 回落链自动渲染，避免打入大体积 CJK 字体包
 * - 全站启用 OpenType 等宽数字（`tnum`），数值刷新与多行对齐不抖动
 *
 * 与 v5.12 的自定义字体系统（[com.mineways.ui.skin.MwFonts]）兼容：
 * 用户导入自定义字体或选用 serif/mono/cursive 时优先生效，本类仅作为默认 sans 的高质量回落。
 */
object MwDefaultFonts {

    const val TABULAR_NUMS = "tnum"
    private const val ASSET_LATIN = "fonts/google_sans_vf.ttf"

    private val cache = ConcurrentHashMap<Int, Typeface>()

    /**
     * 获取指定字重（400 / 500 / 600 / 700）与斜体状态的默认 Typeface。
     * 线程安全，按 (weight, italic) 缓存。
     */
    @JvmStatic
    fun typeface(context: Context, weight: Int = 400, italic: Boolean = false): Typeface {
        val normWeight = normalizeWeight(weight)
        val key = (normWeight shl 1) or (if (italic) 1 else 0)
        cache[key]?.let { return it }
        val created = buildTypeface(context.applicationContext, normWeight, italic)
        cache[key] = created
        return created
    }

    private fun normalizeWeight(weight: Int): Int = when {
        weight >= 650 -> 700
        weight >= 550 -> 600
        weight >= 450 -> 500
        else -> 400
    }

    private fun buildTypeface(ctx: Context, weight: Int, italic: Boolean): Typeface {
        val styleInt = when {
            weight >= 600 && italic -> Typeface.BOLD_ITALIC
            weight >= 600 -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val slant = if (italic) FontStyle.FONT_SLANT_ITALIC else FontStyle.FONT_SLANT_UPRIGHT
                val latinFont = Font.Builder(ctx.assets, ASSET_LATIN)
                        .setWeight(weight)
                        .setSlant(slant)
                        .setFontVariationSettings("'wght' $weight")
                        .build()
                val latinFamily = FontFamily.Builder(latinFont).build()
                return Typeface.CustomFallbackBuilder(latinFamily)
                        .setSystemFallback("sans-serif")
                        .setStyle(FontStyle(weight, slant))
                        .build()
            } catch (_: Throwable) {
                // 回退到系统默认字体，绝不拖崩启动
            }
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                Typeface.create(Typeface.SANS_SERIF, weight, italic)
            } catch (_: Throwable) {
                Typeface.create(Typeface.SANS_SERIF, styleInt)
            }
        } else {
            Typeface.create(Typeface.SANS_SERIF, styleInt)
        }
    }

    /** 给单个 TextView 应用默认双语字体与等宽数字；等宽代码视图仅补齐 tnum，不覆盖等宽字族。 */
    @JvmStatic
    fun apply(tv: TextView?) {
        if (tv == null) return
        val existing = tv.typeface
        if (existing == Typeface.MONOSPACE) {
            tv.fontFeatureSettings = TABULAR_NUMS
            return
        }
        val italic = existing != null && existing.isItalic
        val weight = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && existing != null -> existing.weight
            existing != null && existing.isBold -> 700
            else -> 400
        }
        apply(tv, weight, italic)
    }

    @JvmStatic
    fun apply(tv: TextView?, weight: Int, italic: Boolean = false) {
        if (tv == null) return
        try {
            tv.typeface = typeface(tv.context, weight, italic)
            tv.fontFeatureSettings = TABULAR_NUMS
        } catch (_: Throwable) {
        }
    }

    /** 递归给整棵 View 树内的所有 TextView 应用默认字体与等宽数字。 */
    @JvmStatic
    fun applyTree(root: View?) {
        if (root == null) return
        if (root is TextView) {
            apply(root)
        } else if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                applyTree(root.getChildAt(i))
            }
        }
    }

    /** Compose 侧多字重 FontFamily（保留 400/500/600/700 字重层次）。 */
    val composeFontFamily: ComposeFontFamily by lazy {
        ComposeFontFamily(
                MwAndroidFont(FontWeight.Normal, ComposeFontStyle.Normal),
                MwAndroidFont(FontWeight.Medium, ComposeFontStyle.Normal),
                MwAndroidFont(FontWeight.SemiBold, ComposeFontStyle.Normal),
                MwAndroidFont(FontWeight.Bold, ComposeFontStyle.Normal),
                MwAndroidFont(FontWeight.Normal, ComposeFontStyle.Italic),
                MwAndroidFont(FontWeight.Medium, ComposeFontStyle.Italic),
                MwAndroidFont(FontWeight.SemiBold, ComposeFontStyle.Italic),
                MwAndroidFont(FontWeight.Bold, ComposeFontStyle.Italic),
        )
    }

    private class MwAndroidFont(
            override val weight: FontWeight,
            override val style: ComposeFontStyle,
    ) : AndroidFont(
            loadingStrategy = FontLoadingStrategy.Blocking,
            typefaceLoader = Loader,
            variationSettings = FontVariation.Settings(weight, style),
    )

    private object Loader : AndroidFont.TypefaceLoader {
        override fun loadBlocking(context: Context, font: AndroidFont): Typeface {
            val italic = font.style == ComposeFontStyle.Italic
            return typeface(context, font.weight.weight, italic)
        }

        override suspend fun awaitLoad(context: Context, font: AndroidFont): Typeface =
                loadBlocking(context, font)
    }
}
