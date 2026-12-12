package com.mineways.ui

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.mineways.R
import com.mineways.cloud.CloudAssets
import com.mineways.ui.skin.MwBackground
import com.mineways.ui.skin.MwTheme

/**
 * 背景三档的公共绘制层。
 *
 * <p>之前「照片 / 纯色 / 渐变」只有档位没有各自的参数，而且同一段绘制逻辑
 * 在首页、四个页签屏、广场页各写了一遍 —— 加一个参数要改三处，漏一处就
 * "首页变了、别的页没变"。这里收成一处，三个调用点只传 theme 和 modifier。
 *
 * <p>本地图档（bgMode=image）走 [MwBackground] 从 filesDir 解码；
 * 没有选图或解码失败时自动回落到云端图 / 包内星空图，不出现空白底。
 */
@Composable
fun MwBackdropImage(
        theme: MwTheme,
        tier: MwTier,
        context: Context,
        photoVer: Long,
        modifier: Modifier,
) {
    /*
     * 外层 Box 只为了多挂一层「暗角 + 颗粒」。
     * 两者都是主题参数（bg_vignette / bg_noise），都为 0 时这层直接返回，不建绘制节点。
     */
    Box(modifier) {
        MwRawBackdrop(theme, tier, context, photoVer, Modifier.matchParentSize())
        MwBackdropFx(theme)
    }
}

/** 暗角 + 颗粒：画在底图之上、内容之下。 */
@Composable
private fun MwBackdropFx(theme: MwTheme) {
    val vig = theme.bgVignette.coerceIn(0, 100) / 100f
    val noise = theme.bgNoise.coerceIn(0, 30) / 100f
    if (vig <= 0f && noise <= 0f) {
        return
    }
    Box(Modifier.fillMaxSize().drawWithCache {
        // 半径按对角线算，四角才压得透；颗粒点固定种子，每次重建位置不变（不会"闪"）。
        // vignette_radius 越大，暗角压得越靠中间（半径变小 = 亮的区域变小）。
        val radius = kotlin.math.hypot(size.width.toDouble(), size.height.toDouble())
                .toFloat() / 2f / MwTokens.vignetteScale
        val pts: Array<Offset> = if (noise > 0f) {
            val rnd = java.util.Random(20261128L)
            val count = (size.width * size.height / 1100f).toInt().coerceIn(90, 900)
            Array(count) {
                Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height)
            }
        } else {
            emptyArray()
        }
        val dot = Color.White.copy(alpha = 0.045f * noise)
        onDrawBehind {
            if (vig > 0f) {
                drawRect(Brush.radialGradient(
                        colors = listOf(Color.Transparent,
                                Color.Black.copy(alpha = 0.62f * vig)),
                        center = center,
                        radius = radius))
            }
            // noise_scale 改颗粒大小：1 = 细沙，4 = 粗颗粒。
            val r = 1.1f * MwTokens.noiseScale
            for (p in pts) {
                drawCircle(dot, radius = r, center = p)
            }
        }
    })
}

/** 底图本体：本地图 → 云端图 → 包内星空，逐级回落。 */
@Composable
private fun MwRawBackdrop(
        theme: MwTheme,
        tier: MwTier,
        context: Context,
        photoVer: Long,
        modifier: Modifier,
) {
    val dim = ((100 - theme.bgDim).coerceIn(20, 100)) / 100f
    val filter = ColorFilter.colorMatrix(
            androidx.compose.ui.graphics.ColorMatrix().apply { setToScale(dim, dim, dim, 1f) })

    if (theme.bgMode == "image" && theme.bgImage.isNotEmpty()) {
        // 解码上限跟着主题 image_max_px 走：2560 最清晰，1280 最省内存。
        val bmp = remember(theme.bgImage, photoVer, theme.imageMaxPx) {
            MwBackground.bitmap(context, theme.bgImage, theme.imageMaxPx)
        }
        if (bmp != null) {
            val scale = when (theme.bgFit) {
                "fit" -> ContentScale.Fit
                "stretch" -> ContentScale.FillBounds
                else -> ContentScale.Crop
            }
            val blur = if (theme.bgBlur > 0 && tier != MwTier.FLAT) {
                Modifier.blur(theme.bgBlur.dp)
            } else {
                Modifier
            }
            // 背景图缩放（主题 bg_zoom 100–150%）：放大后裁掉溢出部分，
            // 配合 bg_fit=crop 与视差，照片可以更"贴脸"。
            val zoom = theme.bgZoom.coerceIn(100, 150) / 100f
            val zoomMod = if (zoom > 1f) {
                Modifier.graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                }.clipToBounds()
            } else {
                Modifier
            }
            Image(bitmap = bmp.asImageBitmap(), contentDescription = null,
                    contentScale = scale, colorFilter = filter,
                    modifier = modifier.then(zoomMod).then(blur))
            return
        }
    }

    val cloudBg = remember(photoVer) { CloudAssets.backgroundBitmap(context) }
    if (cloudBg != null) {
        Image(bitmap = cloudBg.asImageBitmap(), contentDescription = null,
                contentScale = ContentScale.Crop, colorFilter = filter,
                modifier = modifier)
    } else {
        Image(painter = painterResource(R.drawable.mw_bg), contentDescription = null,
                contentScale = ContentScale.Crop, colorFilter = filter,
                modifier = modifier)
    }
}

/**
 * 纯色 / 渐变档的画刷。
 *
 * <p>gradDir 四种方向：v 纵向（默认）、h 横向、d 斜向、r 径向。
 * 纯色档也走这里：gradient 开关关掉时两端同色，等于平涂。
 * [followAccent] 为 true 时起始色用强调色 —— 节日窗口里底色会跟着变成新年蓝。
 */
fun MwBackgroundBrush(
        theme: MwTheme,
        accent: Color,
        followAccent: Boolean = false,
): Brush {
    val start = if (followAccent && theme.bgMode == "solid") accent else Color(theme.bgTop)
    val end = if (followAccent && theme.bgMode == "solid") accent else Color(theme.bg)
    // gradient 开关对「纯色」和「渐变」两档都生效：关掉 = 平涂。
    // 以前只判 bgMode == "solid"，渐变档里这个开关滑了完全没反应。
    if (!theme.gradient) {
        return Brush.linearGradient(listOf(end, end))
    }
    return when (theme.gradDir) {
        "h" -> Brush.linearGradient(listOf(start, end),
                start = Offset.Zero, end = Offset.Infinite.copy(y = 0f))
        "d" -> Brush.linearGradient(listOf(start, end),
                start = Offset.Zero, end = Offset.Infinite)
        "r" -> Brush.radialGradient(listOf(start, end))
        else -> Brush.linearGradient(listOf(start, end),
                start = Offset(0f, 0f), end = Offset(0f, Float.POSITIVE_INFINITY))
    }
}
