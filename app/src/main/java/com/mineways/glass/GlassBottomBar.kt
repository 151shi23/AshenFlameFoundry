package com.mineways.glass

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.mineways.ui.MwTokens
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedCornerStyle

/**
 * 底部液态玻璃导航栏 —— 玻璃全部交给玄戒工具箱用的那个库（io.github.kyant0:backdrop）。
 *
 * 关键结构（照着上游 LiquidBottomTabs 的三层摆法）：
 *
 *   ① 透明副本：图标 + 文字用 alpha(0) 再画一遍，用 layerBackdrop 录进 tabsBackdrop —— 这是
 *      滑块能"碾糊"图标文字的素材来源（原生 View 画在 Compose 之上，录不进来，所以标签格
 *      必须由 Compose 画）。
 *   ② 背板：Capsule · vibrancy + colorControls（提饱和提对比）· lens(28dp, 38dp, 立体 + 色散)
 *      · blur(14dp) · 加宽边光 · 容器色 #121212@45%
 *      —— 顺序是"先折射再糊"：库用 blur 的半径把采样层向外撑开（padding），折射才采得到
 *      形状外侧的真实画面，否则会糊到边缘像素上出现暗缝。
 *   ③ 滑块（画在最上层）：背景 = combined(屏幕快照, 图标层)，所以拖动时边缘扫过的文字与图标
 *      会被折射 + 糊掉。强度 level = 0.45 + 0.55×按下进度 —— **静止时就有一档玻璃**，
 *      按下才拉满：lens(14dp·L, 22dp·L, 立体 + 色散) · blur(6dp·L) · 宽边光 · 投影 · 内阴影
 *
 * 触摸不在这里：标签格的原生触摸由 LiquidGlassNav 在 onInterceptTouchEvent 接管，
 * 再通过 [controller] 驱动这里的弹簧动画（spring(1f,1000f) 等，参数同玄戒）。
 */
@Composable
fun GlassBottomBar(
    titles: List<String>,
    iconRes: List<Int>,
    selectedIndex: Int,
    /** 插件/主题包用 SVG / 图片覆盖后的图标位图；与 iconRes 等长，null 表示用 iconRes。 */
    iconBitmap: List<android.graphics.Bitmap?> = emptyList(),
    backdrop: Backdrop,
    accentColor: Color,
    dimColor: Color,
    onSelect: (Int) -> Unit,
    controller: GlassNavController = remember { GlassNavController() },
    modifier: Modifier = Modifier,
    barHeight: Dp = 64.dp,
    /** 0=图标+文字，1=仅图标，2=仅文字。 */
    labelMode: Int = 0,
    /** 导航图标与文字尺寸，由「界面与主题 → 底部导航」滑块给出。 */
    iconSize: Dp = 22.dp,
    labelSize: androidx.compose.ui.unit.TextUnit = 10.sp,
    /**
     * 玻璃浓度：背板那层白纱的不透明度（0..0.30）。
     * 之前这个值写死 0.10，主题里的「玻璃浓度」滑块改了不生效。
     */
    surfaceAlpha: Float = 0.10f,
    /** 采样兜底色：源视图没画到的位置用它，避免玻璃透出死黑。 */
    sceneColor: Color = Color(0xFF07080D),
    /**
     * 玻璃色调：透明 = 中性；给一支色相就按 18% 掺进白纱里（冷偏蓝 / 暖偏琥珀）。
     * 掺比固定 18% —— 再高就不是"色调"而是"染色"，会和背景照片打架。
     */
    tintColor: Color = Color.Transparent,
    /**
     * 扁平全宽底栏（主题 nav.bar style=flat）：整条贴底、纯色底 + 顶部发丝线，
     * 不画玻璃胶囊与滑块。给 WeUI / 微信这类「白底 tabbar」主题用，与插件页无缝衔接。
     */
    flat: Boolean = false,
    flatBg: Color = Color.White,
    flatHairline: Boolean = true,
) {
    val tabsCount = titles.size
    if (tabsCount == 0 || iconRes.size != tabsCount) {
        return
    }
    val isDark = com.mineways.ui.MwTokens.syncComposeTheme()
    // 库的模糊要 API 31+、折射要 33+；浅色玻璃保持清透白纱（>=0.26f），背后滚过的内容与渐变才能真正透出并折射。
    val containerColor =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val base = if (tintColor.alpha == 0f) {
                Color.White
            } else {
                androidx.compose.ui.graphics.lerp(Color.White, tintColor, 0.18f)
            }
            val effAlpha = if (isDark) surfaceAlpha.coerceIn(0f, 0.30f)
            else maxOf(0.26f, surfaceAlpha.coerceIn(0f, 0.36f))
            base.copy(alpha = effAlpha)
        } else {
            if (isDark) sceneColor.copy(alpha = 0.94f) else Color(0xFFF4F7FC).copy(alpha = 0.94f)
        }
    // 浅色模式下提高未选中项对比度，避免 36% 透明字在亮底上发虚
    val effectiveDim = dimColor.copy(alpha = if (isDark) MwTokens.navDim else maxOf(0.58f, MwTokens.navDim))
    val animationScope = rememberCoroutineScope()
    val currentOnSelect by rememberUpdatedState(onSelect)
    var tabWidth by remember { mutableFloatStateOf(0f) }

    // 扁平全宽底栏：整条贴底、纯色底 + 顶部发丝线，不画玻璃胶囊 / 滑块 / 拖拽。
    if (flat) {
        Box(modifier.fillMaxWidth().background(flatBg)) {
            Row(
                Modifier.fillMaxWidth().height(barHeight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                titles.forEachIndexed { index, title ->
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { currentOnSelect(index) }
                    ) {
                        TabItem(
                            title = title,
                            iconRes = iconRes[index],
                            iconBitmap = if (index < iconBitmap.size) iconBitmap[index] else null,
                            selected = index == selectedIndex,
                            accentColor = accentColor,
                            dimColor = effectiveDim,
                            labelMode = labelMode,
                            iconSize = iconSize,
                            labelSize = labelSize
                        )
                    }
                }
            }
            if (flatHairline) {
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(
                            if (isDark) Color.White.copy(alpha = 0.08f)
                            else Color.Black.copy(alpha = 0.08f)
                        )
                )
            }
        }
        return
    }

    // ② 背板玻璃、③ 滑块玻璃分别采样：屏幕内容 + 栏自身的图标文字层
    val tabsBackdrop = rememberLayerBackdrop()
    val pillBackdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop)

    val dampedDragAnimation = remember(animationScope, tabsCount) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = selectedIndex.toFloat(),
            valueRange = 0f..(tabsCount - 1).toFloat(),
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScale = 78f / 56f,
            onDrag = { _, dragAmount ->
                if (tabWidth > 0f) {
                    updateValue(
                        (targetValue + dragAmount.x / tabWidth)
                            .fastCoerceIn(0f, (tabsCount - 1).toFloat())
                    )
                }
            },
        )
    }

    LaunchedEffect(selectedIndex) {
        if (selectedIndex in 0 until tabsCount) {
            dampedDragAnimation.animateToValue(selectedIndex.toFloat())
        }
    }

    SideEffect {
        controller.pressAction = { dampedDragAnimation.press() }
        controller.releaseAction = { dampedDragAnimation.release() }
        controller.dragAction = { dx ->
            if (tabWidth > 0f) {
                dampedDragAnimation.updateValue(
                    (dampedDragAnimation.targetValue + dx / tabWidth)
                        .fastCoerceIn(0f, (tabsCount - 1).toFloat())
                )
            }
        }
        controller.settleAction = { dragged ->
            val index =
                if (dragged) {
                    dampedDragAnimation.targetValue.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                } else {
                    selectedIndex
                }
            dampedDragAnimation.animateToValue(index.toFloat())
            if (dragged && index != selectedIndex) {
                currentOnSelect(index)
            }
        }
        controller.indexAction = { x ->
            if (tabWidth > 0f) {
                (x / tabWidth).toInt().fastCoerceIn(0, tabsCount - 1)
            } else {
                0
            }
        }
    }

    val tabsContent: @Composable RowScope.() -> Unit = {
        titles.forEachIndexed { index, title ->
            Box(Modifier.weight(1f).fillMaxHeight()) {
                TabItem(
                    title = title,
                    iconRes = iconRes[index],
                    iconBitmap = if (index < iconBitmap.size) iconBitmap[index] else null,
                    selected = index == selectedIndex,
                    accentColor = accentColor,
                    dimColor = effectiveDim,
                    labelMode = labelMode,
                    iconSize = iconSize,
                    labelSize = labelSize
                )
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterStart
    ) {
        val density = LocalDensity.current
        tabWidth = with(density) {
            (constraints.maxWidth.toFloat() - 8f.dp.toPx()) / tabsCount
        }

        // ① 透明副本：只为把图标 + 文字录进 tabsBackdrop
        Row(
            Modifier
                .clearAndSetSemantics { }
                .alpha(0f)
                .layerBackdrop(tabsBackdrop)
                .height(barHeight)
                .fillMaxWidth()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabsContent()
        }

        // ② 背板：饱和 + 提对比 + 折射（含立体感与色散）+ 模糊 + 容器色
        Row(
            Modifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule(RoundedCornerStyle.Continuous) },
                    effects = {
                        // 原始折射链（他确认原版效果是对的，此后不再动这里）：
                        // 先折射再糊 —— blur 的半径会把采样层向外撑开（scope.padding），
                        // 折射才采得到形状之外的真实画面
                        vibrancy()
                        colorControls(
                            brightness = if (isDark) 0.02f else 0.03f,
                            contrast = 1.08f,
                            saturation = if (isDark) 1.25f else 1.32f
                        )
                        val lensDp = MwTokens.navGlassLens.value
                        lens(
                            (lensDp * 0.74f).dp.toPx(),
                            lensDp.dp.toPx(),
                            depthEffect = true,
                            chromaticAberration = true
                        )
                        // 折射链原样；糊的半径交给主题 nav_glass_blur（默认 6dp：
                        // 14dp 的糊会把文字折射出来的错位抹掉）
                        blur(MwTokens.navGlassBlur.value.dp.toPx())
                    },
                    highlight = {
                        Highlight(
                            width = if (isDark) 1f.dp else 1.2f.dp,
                            blurRadius = 1.4f.dp,
                            alpha = if (isDark) 0.8f else 0.92f,
                            style = HighlightStyle.Default(angle = 60f, falloff = 0.7f)
                        )
                    },
                    shadow = {
                        Shadow(
                            radius = if (isDark) 26f.dp else 22f.dp,
                            offset = DpOffset(0f.dp, if (isDark) 7f.dp else 6f.dp),
                            alpha = if (isDark) 0.9f else 0.20f
                        )
                    },
                    layerBlock = {
                        val progress = dampedDragAnimation.pressProgress
                        val scale = lerp(1f, 1f + 16f.dp.toPx() / size.width, progress)
                        scaleX = scale
                        scaleY = scale
                    },
                    onDrawSurface = { drawRect(containerColor) }
                )
                .drawWithContent {
                    val progress = dampedDragAnimation.pressProgress
                    if (progress > 0f) {
                        drawRect(Color.White.copy(0.34f * progress), blendMode = BlendMode.Plus)
                    }
                    drawContent()
                    // 主题 nav_hairline：栏顶 1px 白线，把导航和内容分开
                    if (MwTokens.navHairline) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.14f),
                            start = androidx.compose.ui.geometry.Offset(0f, 1f),
                            end = androidx.compose.ui.geometry.Offset(size.width, 1f),
                            strokeWidth = 1f
                        )
                    }
                }
                .height(barHeight)
                .fillMaxWidth()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabsContent()
        }

        // ③ 指示器（最上层）：主题 nav_indicator 决定形状
        //    glass = 原版玻璃胶囊滑块；dot/underline = 小圆点/下划线；none = 不画
        when (MwTokens.navIndicator) {
            "dot", "underline" -> {
                val underline = MwTokens.navIndicator == "underline"
                Box(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .graphicsLayer {
                            translationX = dampedDragAnimation.value * tabWidth
                        }
                        .fillMaxWidth(1f / tabsCount)
                        .height(barHeight),
                    contentAlignment = if (underline) Alignment.BottomCenter else Alignment.Center
                ) {
                    Box(
                        (if (underline) {
                            Modifier.padding(bottom = 6.dp).width(18.dp).height(2.dp)
                        } else {
                            Modifier.size(6.dp)
                        })
                            .clip(Capsule())
                            .background(accentColor.copy(alpha = 0.85f))
                    )
                }
            }
            "none" -> Unit
            else -> Box(
            Modifier
                .padding(horizontal = 4.dp)
                .graphicsLayer {
                    translationX = dampedDragAnimation.value * tabWidth
                }
                .drawBackdrop(
                    backdrop = pillBackdrop,
                    shape = { Capsule(RoundedCornerStyle.Continuous) },
                    effects = {
                        val level = 0.45f + 0.55f * dampedDragAnimation.pressProgress
                        lens(
                            14f.dp.toPx() * level,
                            22f.dp.toPx() * level,
                            depthEffect = true,
                            chromaticAberration = true
                        )
                        blur(6f.dp.toPx() * level)
                    },
                    highlight = {
                        val progress = dampedDragAnimation.pressProgress
                        Highlight(
                            width = 1.2f.dp,
                            blurRadius = 1.6f.dp,
                            alpha = 0.55f + 0.45f * progress,
                            style = HighlightStyle.Default(angle = 60f, falloff = 0.72f)
                        )
                    },
                    shadow = {
                        val progress = dampedDragAnimation.pressProgress
                        Shadow(
                            radius = if (isDark) 22f.dp else 16f.dp,
                            offset = DpOffset(0f.dp, if (isDark) 6f.dp else 4f.dp),
                            alpha = if (isDark) (0.4f + 0.6f * progress) else (0.10f + 0.14f * progress)
                        )
                    },
                    innerShadow = {
                        val progress = dampedDragAnimation.pressProgress
                        val level = 0.45f + 0.55f * progress
                        InnerShadow(
                            radius = 12f.dp * level,
                            offset = DpOffset(0f.dp, 4f.dp * level),
                            color = Color.Black.copy(alpha = if (isDark) 0.22f else 0.08f),
                            alpha = if (isDark) (0.5f + 0.5f * progress) else (0.35f + 0.25f * progress)
                        )
                    },
                    layerBlock = {
                        scaleX = dampedDragAnimation.scaleX
                        scaleY = dampedDragAnimation.scaleY
                        val velocity = dampedDragAnimation.velocity / 10f
                        scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                        scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                    },
                    onDrawSurface = {
                        val progress = dampedDragAnimation.pressProgress
                        // 静止态就是一块有明暗的厚玻璃：深色 18→6%，浅色清透高光 36→12%
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.White.copy(alpha = if (isDark) 0.18f else 0.36f),
                                1f to Color.White.copy(alpha = if (isDark) 0.06f else 0.12f)
                            ),
                            alpha = 1f - progress
                        )
                        drawRect(Color.Black.copy(alpha = (if (isDark) 0.05f else 0.04f) * progress))
                    }
                )
                .height(barHeight)
                .fillMaxWidth(1f / tabsCount)
            )
        }
    }
}

/** 一个标签格：图标 + 文字（Compose 画，才能被录进玻璃背景）。 */
@Composable
private fun TabItem(
    title: String,
    iconRes: Int,
    iconBitmap: android.graphics.Bitmap? = null,
    selected: Boolean,
    accentColor: Color,
    dimColor: Color,
    labelMode: Int = 0,
    iconSize: Dp = 22.dp,
    labelSize: androidx.compose.ui.unit.TextUnit = 10.sp,
) {
    val color = if (selected) accentColor else dimColor
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (labelMode != 2) {
            if (iconBitmap != null && !iconBitmap.isRecycled) {
                Image(
                    bitmap = iconBitmap.asImageBitmap(),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(color),
                    modifier = Modifier.size(iconSize)
                )
            } else {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(color),
                    modifier = Modifier.size(iconSize)
                )
            }
            if (labelMode != 1) {
                Spacer(Modifier.height(4.dp))
            }
        }
        if (labelMode != 1) {
            BasicText(
                text = title,
                style = TextStyle(
                    color = color,
                    fontFamily = com.mineways.ui.MwTokens.bodyFamily
                            ?: com.mineways.ui.MwDefaultFonts.composeFontFamily,
                    fontSize = labelSize,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    fontFeatureSettings = com.mineways.ui.MwDefaultFonts.TABULAR_NUMS,
                )
            )
        }
    }
}

/**
 * 把「玻璃后面那块屏幕内容」交给库：模糊 / 折射 / 高光仍由它的着色器算，这里只负责把背景铺上去。
 *
 * 关键：**不能**在绘制里直接 view.draw()。同一个窗口的 View 树此刻正在录 DisplayList，
 * 再进一次 beginRecording 就抛 "Recording currently in progress - missing #endRecording()"。
 * 所以内容由外面按帧快照成一张**软件位图**（Canvas(bitmap) 走软件路径，不碰 RenderNode），
 * 绘制阶段只贴这张图。
 */
class ViewBackdrop(
    private val bitmap: () -> Bitmap?,
    private val bitmapOriginInWindow: () -> Offset,
    private val bitmapScale: () -> Float,
    private val paddingPx: Float = 48f,
) : Backdrop {

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)

    override val isCoordinatesDependent: Boolean = true

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) {
        val bmp = bitmap() ?: return
        if (bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0) {
            return
        }
        val scale = bitmapScale().coerceAtLeast(0.01f)
        val origin = bitmapOriginInWindow()
        val node = coordinates?.positionInWindow() ?: Offset.Zero
        val left = origin.x - node.x
        val top = origin.y - node.y
        val right = left + bmp.width / scale
        val bottom = top + bmp.height / scale
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            val save = native.save()
            // 玻璃只采样本节点附近的像素，裁一圈就够
            native.clipRect(-paddingPx, -paddingPx, size.width + paddingPx, size.height + paddingPx)
            native.drawBitmap(bmp, null, RectF(left, top, right, bottom), paint)
            native.restoreToCount(save)
        }
    }
}
