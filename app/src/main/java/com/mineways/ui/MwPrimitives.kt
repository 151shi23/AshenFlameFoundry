package com.mineways.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 设计层的基元：页面里所有可见东西都由这几块拼出来。
 *
 * 之所以不用现成 `Card`/`Surface`：Material 默认件一眼就是"安卓原生"。国产 App 的观感差别
 * 主要落在**层次**上 —— 半透玻璃、上亮下暗的描边、按下时整块微缩、分组之间的呼吸。
 * 这些必须亲手控。
 */

/** 字阶：中文界面比拉丁文要大半号，这套按主流国产 App 的实测取。 */
object MwType {
    /*
     * 这里的 TextStyle 把颜色烘进了常量。如果直接 `val x = TextStyle(color = MwTokens.textPrimary)`，
     * 颜色就在 object 第一次被读到的那一刻定死 —— 之后用户在「界面与主题」里改文字主色，
     * 字色纹丝不动。那是标准死参数。
     *
     * 做法：按 MwTokens 的主题代数缓存。代数没变就返回同一份实例（零分配、不进重组），
     * 变了就整批重建一次。六个样式的读取频率是每帧几十次，不能每次 new。
     */
    private var stamp = -1
    private var tDisplay: TextStyle = TextStyle()
    private var tTitle: TextStyle = TextStyle()
    private var tHeadline: TextStyle = TextStyle()
    private var tBody: TextStyle = TextStyle()
    private var tCaption: TextStyle = TextStyle()
    private var tMono: TextStyle = TextStyle()
    private val tBadge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 10.5.sp,
            lineHeight = 13.sp, letterSpacing = 0.6.sp,
            fontFeatureSettings = MwDefaultFonts.TABULAR_NUMS)

    private fun fresh() {
        if (stamp == MwTokens.themeStamp) {
            return
        }
        stamp = MwTokens.themeStamp
        // 行高倍数与字间距是"排版微调"，只乘在 lineHeight / letterSpacing 上，不动 fontSize：
        // 字号由 fontScale 管（走 LocalDensity），两处同时改字号会互相打架。
        val k = MwTokens.lineScale / 100f
        val track = (MwTokens.letterScale / 10f).sp
        fun lh(base: Float): TextUnit = (base * k).sp
        /*
         * 字体分家：标题系（display/title/headline）与正文系（body/caption/mono）各一支。
         * 未指定用户自定义字体时默认回落到轻量双语字体（Google Sans 英文数字 + 系统默认中文），
         * 全站开启 OpenType 等宽数字（tnum）。
         */
        val bf = MwTokens.bodyFamily ?: MwDefaultFonts.composeFontFamily
        val tf = MwTokens.titleFamily ?: bf
        val tw = MwTokens.titleWeight
        val tnum = MwDefaultFonts.TABULAR_NUMS
        tDisplay = TextStyle(fontWeight = tw ?: FontWeight.Bold, fontSize = 26.sp,
                lineHeight = lh(32f), letterSpacing = track, fontFamily = tf,
                fontFeatureSettings = tnum, color = MwTokens.textPrimary)
        tTitle = TextStyle(fontWeight = tw ?: FontWeight.Bold, fontSize = 18.sp,
                lineHeight = lh(24f), letterSpacing = track, fontFamily = tf,
                fontFeatureSettings = tnum, color = MwTokens.textPrimary)
        tHeadline = TextStyle(fontWeight = tw ?: FontWeight.SemiBold, fontSize = 15.5.sp,
                lineHeight = lh(21f), letterSpacing = track, fontFamily = tf,
                fontFeatureSettings = tnum, color = MwTokens.textPrimary)
        tBody = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.5.sp, lineHeight = lh(19f),
                letterSpacing = track, fontFamily = bf,
                fontFeatureSettings = tnum, color = MwTokens.textSecondary)
        tCaption = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = lh(16f),
                letterSpacing = track, fontFamily = bf,
                fontFeatureSettings = tnum, color = MwTokens.textTertiary)
        tMono = TextStyle(fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = lh(15f),
                letterSpacing = track, fontFamily = FontFamily.Monospace,
                fontFeatureSettings = tnum, color = MwTokens.textTertiary)
    }

    val display: TextStyle get() { fresh(); return tDisplay }
    val title: TextStyle get() { fresh(); return tTitle }
    val headline: TextStyle get() { fresh(); return tHeadline }
    val body: TextStyle get() { fresh(); return tBody }
    val caption: TextStyle get() { fresh(); return tCaption }
    val badge: TextStyle get() = tBadge
    val mono: TextStyle get() { fresh(); return tMono }
}

/** 云控没生效时的出厂参数；界面代码写默认值时引用它，不要各处 new。 */
val MwDefaultSpec = MwTokens.Spec(
        accent = MwTokens.accentDefault,
        radius = 14.dp,
        glass = true,
        motion = true,
        flow = true,
        blurDp = 2.dp,
        refractDp = 32.dp,
        legacyHome = false,
        fromCloud = false)

/**
 * 屏幕底：纯黑。层次全部交给白色流光与玻璃，这里只负责把底铺死。
 */
@Composable
fun MwScreenBackground(spec: MwTokens.Spec, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().drawWithCache {
            onDrawBehind { drawRect(MwTokens.bg) }
        })
        content()
    }
}

/**
 * 玻璃面板：内部一层白纱 + 上亮下暗的描边 + 一点点模糊。
 * `spec.glass=false`（云控关掉）时退成实心 surface，低端机不吃合成开销。
 */
@Composable
fun MwGlass(
        modifier: Modifier = Modifier,
        spec: MwTokens.Spec = MwDefaultSpec,
        strong: Boolean = false,
        content: @Composable () -> Unit,
) {
    val shape = MwTokens.shape(spec.radius)
    val edge = Brush.verticalGradient(listOf(MwTokens.glassEdgeTop, MwTokens.glassEdgeBottom))
    val inner = if (!spec.glass) {
        Brush.verticalGradient(listOf(MwTokens.surface, MwTokens.surface))
    } else {
        Brush.verticalGradient(listOf(
                MwTokens.glassFillStrong.copy(alpha = if (strong) 0.80f else 0.55f),
                MwTokens.glassFill.copy(alpha = if (strong) 0.42f else 0.26f)))
    }
    // 不再给面板自己套 Modifier.blur(0.6.dp)：那既不是“透出背后”的真模糊（模糊的是面板自己的
    // 内容），又要每个面板多开一个 RenderEffect 图层 —— 长列表里就是纯掉帧。
    val bw = MwTokens.cardBorder
    Box(modifier.clip(shape).background(inner)
            .then(if (bw > 0.dp) Modifier.border(bw, edge, shape) else Modifier)) { content() }
}

/** 带统一内边距的玻璃块，绝大多数分区用它。 */
@Composable
fun MwPanel(
        modifier: Modifier = Modifier,
        spec: MwTokens.Spec = MwDefaultSpec,
        inner: PaddingValues = PaddingValues(MwTokens.gapLg),
        strong: Boolean = false,
        content: @Composable () -> Unit,
) {
    MwGlass(modifier, spec, strong) {
        Box(Modifier.padding(inner)) { content() }
    }
}

/**
 * 按压缩放：整块缩到 0.975 并略微变暗，松手用**弹簧**弹回。
 * 国产 App 的"跟手"感几乎全靠这个；线性的 Material ripple 反而更像系统控件。
 */
@Composable
fun Modifier.mwPress(source: MutableInteractionSource, motion: Boolean): Modifier {
    val pressed by source.collectIsPressedAsState()
    // 云控关掉动效时用极硬的弹簧（几乎瞬时到位），类型仍然是 Float 的动画规范
    // 按压反馈：Emil 的 apple-design 表 —— 默认 UI 弹簧是**临界阻尼**（damping 1.0，不过冲），
    // 回弹只留给"甩动/拖拽释放"；时长 100~160ms。0.62 的欠阻尼会抖一下，正是清单里的
    // "Bounce / elastic / overshoot on UI = 模板味"。云控关动效时用极硬弹簧，几乎瞬时到位。
    val press = spring<Float>(dampingRatio = 1.0f, stiffness = 320f)
    val scale = animateFloatAsState(
            if (pressed && motion) MwTokens.pressScaleTarget else 1f,
            if (motion) press else spring(stiffness = Spring.StiffnessHigh), label = "mw-press")
    val dim = animateFloatAsState(
            // 变暗下限来自主题 press_dim（50–100，100 = 只缩放不变暗）
            if (pressed && motion) MwTokens.pressDimTarget else 1f,
            if (motion) press else spring(stiffness = Spring.StiffnessHigh), label = "mw-press-dim")
    return this.then(Modifier.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        alpha = dim.value
    })
}

/** 图标底托：把线条图标垫在渐变 squircle 里，替掉"系统默认图标"的观感。 */
@Composable
fun MwIconTile(
        tint: Color,
        modifier: Modifier = Modifier,
        size: Dp = MwTokens.iconTile,
        content: @Composable () -> Unit,
) {
    val shape = MwTokens.iconShape(size)
    Box(modifier.size(size).clip(shape)
            .background(Brush.linearGradient(listOf(
                    tint.copy(alpha = 0.30f), tint.copy(alpha = 0.10f))))
            .border(1.dp, tint.copy(alpha = 0.26f), shape),
            contentAlignment = Alignment.Center) { content() }
}

/** 语义徽标：档位、云端新增、已停用都用它，全站一套尺寸与字距。 */
@Composable
fun MwBadge(text: String, color: Color, filled: Boolean = false, modifier: Modifier = Modifier) {
    // 主题 badge_scale（80–130%）整体缩放：尺寸、圆角、内边距、字号一起走，避免只大字不撑框。
    // 组件样式钩子 badge.scale 优先级更高（百分比，50–200）。
    val badgeHook = pluginStyle("badge").psInt("scale", 100).coerceIn(50, 200) / 100f
    val k = MwTokens.badgeScale * badgeHook
    val shape = com.kyant.shapes.RoundedRectangle((8f * k).dp, com.kyant.shapes.RoundedCornerStyle.Continuous)
    // 主题 badge_filled 可以统一改成实心/描边；auto 时听调用点的。
    val solid = MwTokens.badgeFilled ?: filled
    Box(modifier.heightIn(min = (18f * k).dp)
            .background(if (solid) color else color.copy(alpha = 0.16f), shape)
            .padding(horizontal = (6f * k).dp, vertical = (2f * k).dp)) {
        BasicText(text, style = MwType.badge.copy(
                fontSize = MwType.badge.fontSize * k,
                color = if (solid) MwTokens.onColorFor(color) else color))
    }
}

/** 可点行：命中区一律不小于 56dp（技能硬规定 ≥48dp，这里留足余量）。 */
@Composable
fun MwRow(
        modifier: Modifier = Modifier,
        onClick: (() -> Unit)? = null,
        interaction: MutableInteractionSource? = null,
        spec: MwTokens.Spec = MwDefaultSpec,
        verticalPadding: Dp = 12.dp,
        content: @Composable RowScope.() -> Unit,
) {
    val src = interaction ?: rememberMutableSource()
    val clickableModifier = if (onClick == null) Modifier else Modifier
            .clip(MwTokens.shape(spec.radius))
            .clickable(interactionSource = src, indication = null, onClick = onClick)
    Row(modifier.fillMaxWidth().heightIn(min = MwTokens.rowMinHeight)
            .then(clickableModifier)
            .then(if (onClick == null) Modifier else Modifier.mwPress(src, spec.motion))
            .padding(vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MwTokens.gapMd),
            content = content)
}

/** interactionSource 的默认值：用 remember 自己造，不依赖各版本挪来挪去的工厂函数。 */
@Composable
private fun rememberMutableSource(): MutableInteractionSource =
        androidx.compose.runtime.remember { MutableInteractionSource() }

/** 分组头：左侧强调色短条 + 标题 + 这一组几条，节奏和抖音/QQ 一致。 */
@Composable
fun MwSectionHeader(title: String, subtitle: String? = null, trailing: String? = null,
        spec: MwTokens.Spec = MwDefaultSpec,
        modifier: Modifier = Modifier) {
    // 组件样式钩子 sectionBar：强调条形态（bar/dot/none）与隐藏
    val secSt = pluginStyle("sectionBar")
    if (secSt.psRemove()) return
    val secStyle = secSt.psStr("style", MwTokens.sectionBarStyle)
    Row(modifier.fillMaxWidth().padding(top = MwTokens.gapXl, bottom = MwTokens.gapMd),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(MwTokens.gapSm)) {
        when (secStyle) {
            "dot" -> Box(Modifier.size(5.dp)
                    .background(spec.accent, RoundedCornerShape(3.dp)))
            "none" -> Unit
            else -> Box(Modifier.width(3.dp).height(15.dp)
                    .background(spec.accent, RoundedCornerShape(2.dp)))
        }
        Column(Modifier.weight(1f)) {
            BasicText(title, style = MwType.title)
            if (!subtitle.isNullOrEmpty()) {
                BasicText(subtitle, style = MwType.caption, modifier = Modifier.padding(top = 2.dp))
            }
        }
        if (trailing != null) {
            BasicText(trailing, style = MwType.caption)
        }
    }
}

/** 组内分割线：左内缩到文字起点（微信的做法），否则像系统 ListView。 */
/**
 * 组内分割线。左内缩到文字起点（微信的做法），否则像系统 ListView。
 *
 * <p>样式由主题 divider_style 决定：line 细线 / dot 虚点 / none 不画；
 * show_dividers 关掉时整体不画（两项是 AND 关系，任一关掉都没有线）。
 */
@Composable
fun MwDivider(inset: Dp = 52.dp, modifier: Modifier = Modifier) {
    if (!MwTokens.showDividers) {
        return
    }
    if (MwTokens.dividerStyle == "dot") {
        Box(modifier.fillMaxWidth().height(1.dp).padding(start = inset).drawBehind {
            val w = 3.dp.toPx()
            val gap = 3.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawRect(MwTokens.hairline,
                        topLeft = androidx.compose.ui.geometry.Offset(x, 0f),
                        size = androidx.compose.ui.geometry.Size(
                                minOf(w, size.width - x), size.height))
                x += w + gap
            }
        })
        return
    }
    // 新春态：分隔线换成鎏金细线（只换色，不加装饰；祥云线只在空态 / 头部用）
    val lineColor = if (com.mineways.newyear.FestivalTheme.active() &&
            com.mineways.newyear.FestivalTheme.motifOn()) {
        Color(com.mineways.newyear.FestivalTheme.gilt(MwTokens.isDark)).copy(alpha = 0.22f)
    } else {
        MwTokens.hairline
    }
    Box(modifier.fillMaxWidth().height(1.dp).padding(start = inset)
            .background(lineColor))
}

/** 一行小灰字说明。 */
@Composable
fun MwNote(text: String, modifier: Modifier = Modifier, style: TextStyle = MwType.caption) {
    BasicText(text, modifier = modifier, style = style)
}

/** 条目序号（保留原来 01/02 的秩序感，但压到角落，不跟标题抢）。 */
@Composable
fun MwIndex(text: String, modifier: Modifier = Modifier) {
    BasicText(text, modifier = modifier, style = MwType.mono)
}
