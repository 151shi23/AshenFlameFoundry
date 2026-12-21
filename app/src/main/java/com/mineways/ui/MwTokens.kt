package com.mineways.ui

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedCornerStyle
import com.kyant.shapes.RoundedRectangle
import com.mineways.cloud.CloudCatalog
import com.mineways.cloud.UiFlags
import com.mineways.ui.skin.MwCloudTheme
import com.mineways.ui.skin.MwSkin
import com.mineways.ui.skin.MwTheme

/**
 * 界面重构的唯一设计源：颜色、圆角、间距、字号、时长全部从这里出，界面代码里不许再写十六进制色。
 *
 * 2026-10-17 二次重写，他拍板的方向（推翻上一版「禁纯黑纯白」的自审规则——那是我的旧判例，
 * 这一条以他这次的话为准）：
 *
 *  · **纯黑打底** `#000000`：内容坐在黑上，层次靠透明白的明度阶梯，不再有暖黑/暖白/灰色块；
 *  · **白色流光是唯一光源**：光带画在共享背板里（[MwFlow]），玻璃折射它；强调色 = 白本身，
 *    熔炉橙与橙→玫红渐变退役；
 *  · **玻璃是次界面**：全透明 + 全折射，浮在黑底与流光之上。
 *
 * 云控（铁律：效果只能云控下发，绝不写死进包）：
 *
 * ```
 * FLAG key=ui_home to=legacy           # 整个首页退回旧 View 实现
 * FLAG key=ui_accent to=#RRGGBB        # 强行换一支流光/强调色（不填 = 白）
 * FLAG key=ui_radius to=16             # 卡片圆角（dp）
 * FLAG key=ui_glass to=0               # 关玻璃层（低端机省电省合成）
 * FLAG key=ui_flow to=0                # 关流光/照片（纯黑静底）
 * FLAG key=ui_motion to=0              # 关动效
 * FLAG key=ui_tier to=high|balanced|flat   # 强制设备档位
 * FLAG key=ui_blur to=6                # FULL 面板模糊半径（dp，0~24）
 * FLAG key=ui_refract to=16            # lens 折射强度（dp，0~48）
 * ```
 *
 * 首页右上角「三个点」= AI 入口（液态玻璃水波纹 + 悬浮输入框），单独三个开关：
 *
 * ```
 * FLAG key=ui_ai to=0                  # 旧包总闸；新包配了任一 ai_* 后忽略它
 * FLAG key=ai_off to=1                 # 硬闸：新旧包都关（可选）
 * FLAG key=ui_ai_ripple to=0           # 只关水波纹，AI 框照常出现（低端机省一次全屏重绘）
 * FLAG key=ui_ai_hint to=...           # 自定义输入框占位文案
 * FLAG key=ai_whitelist to=1           # 白名单用户可用（默认 1，写 0 关闭）
 * FLAG key=ai_models to=2210132C,PJD*  # 特定机型（逗号/空格分隔，* 通配）
 * FLAG key=ai_sdk_min to=33            # 特定系统：最低 SDK
 * FLAG key=ai_sdk_max to=99            # 特定系统：最高 SDK
 * FLAG key=ai_all to=1                 # 全员开放（慎用）
 * FLAG key=api_env to=prod             # 默认环境
 * FLAG key=api_env_whitelist to=dev    # 白名单用户单独走的环境（优先）
 * FLAG key=api_base to=https://...     # 直接指定 AI 接口域名（优先级最高）
 * ```
 *
 * 全部支持 `if=` 条件 —— 按机型/系统版本下发示例：
 *
 * ```
 * FLAG key=ui_tier to=balanced if="sdk_int < 33"
 * FLAG key=ui_blur to=6 if="brand 开头是 Xiaomi"
 * FLAG key=ui_refract to=12 if="model 匹配 2210132C"
 * ```
 *
 * 读不到云端（没网、没生效）时全部走下面的出厂默认值，界面照常能用。
 */
object MwTokens {

    // ---------------------------------------------------------------- 深浅色主题状态

    private val _isDarkState = mutableStateOf(true)

    /** 当前是否深色模式（与用户皮肤及系统深浅色自动同步）。 */
    @JvmStatic
    var isDark: Boolean
        get() = _isDarkState.value
        set(value) {
            if (_isDarkState.value != value) {
                _isDarkState.value = value
                _stamp++
            }
        }

    /** View/Application 侧同步当前深浅色（尊重用户皮肤，出厂默认跟随系统）。 */
    @JvmStatic
    fun syncSystemDark(ctx: Context?): Boolean {
        val dark = !MwSkin.isLightActive(ctx)
        isDark = dark
        return dark
    }

    /** Compose 侧在根 Composable 中同步深浅色（通过 SideEffect 避免组合期写状态）。 */
    @Composable
    fun syncComposeTheme(): Boolean {
        val ctx = LocalContext.current
        // 读取系统深浅色确保系统切换日夜模式时触发重组
        isSystemInDarkTheme()
        val dark = !MwSkin.isLightActive(ctx)
        if (_isDarkState.value != dark) {
            SideEffect { isDark = dark }
        }
        return dark
    }

    // ---------------------------------------------------------------- 色板（自适应深浅色）

    /**
     * 屏幕底色：由主题 [MwTheme.bg] 驱动（applyTheme 写入 _bg）。
     * 深色默认纯黑、浅色默认清透云白；新春主题下换成玄黑 / 宣纸。
     * 以前这里写死 if (isDark) 0xFF000000 else 0xFFF2F5FA，主题里改 bg 在浅色下不生效。
     */
    val bg: Color
        get() = if (com.mineways.newyear.FestivalTheme.active()) {
            Color(com.mineways.newyear.FestivalTheme.bg(isDark))
        } else {
            _bg
        }

    /** 顶部底色（同样由主题 bgTop 驱动）。 */
    val bgTop: Color
        get() = if (com.mineways.newyear.FestivalTheme.active()) {
            Color(com.mineways.newyear.FestivalTheme.bg(isDark))
        } else {
            _bgTop
        }

    /** 墨色基准：深色为纯白，浅色为高对比墨黑，替代页面内硬编码 Color.White。 */
    val ink: Color get() = if (isDark) Color.White else Color(0xFF0E1117)

    /** FLAT 档 / 关玻璃时的兜底面。 */
    val surfaceHigh: Color get() = if (isDark) Color(0x14FFFFFF) else Color(0xE6FFFFFF)
    val surfaceTop: Color get() = if (isDark) Color(0x1FFFFFFF) else Color(0xFFFFFFFF)

    /** 玻璃层：浮在内容之上的半透面。 */
    val glassFill: Color get() = if (isDark) Color(0x0AFFFFFF) else Color(0x52FFFFFF)
    val glassFillStrong: Color get() = if (isDark) Color(0x14FFFFFF) else Color(0x88FFFFFF)

    /**
     * 玻璃上边缘那道高光：按 glass_edge（0–100）缩放 alpha。
     */
    val glassEdgeTop: Color
        get() = (if (isDark) Color(0x33FFFFFF) else Color(0xCCFFFFFF)).let {
            it.copy(alpha = it.alpha * glassEdge)
        }
    val glassEdgeBottom: Color get() = if (isDark) Color(0x08FFFFFF) else Color(0x180F172A)

    val textInverse: Color get() = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val onAccent: Color get() = onColorFor(_accent)

    // ---------------------------------------------------------------- 用户主题令牌桥
    //
    // 「界面与主题」里的 文字主色 / 文字次色 / 三级文字 / 卡片表面 / 分隔线 / 图标着色
    // 都写到这里。这几支原来是写死的 `val`：界面上给了色板入口，滑了没反应 —— 死参数。
    // 现在改成「私有可变 + 公开只读」，渲染层读到的就是主题值，一处改、全站跟随。
    //
    // 为什么不做成 Compose 的 mutableStateOf：写状态发生在组合期（spec() 里）会触发
    // 「composition 期间写 state」的告警甚至递归重组。主题变更本来就走
    // MwSkin.bump() → 页面重建这条路，重建时 spec() 再灌一次就够，不必抢组合期。
    private var _bg = Color(0xFF000000)
    private var _bgTop = Color(0xFF000000)
    private var _surface = Color(0x0DFFFFFF)
    private var _hairline = Color(0x1AFFFFFF)
    private var _textPrimary = Color(0xFFFFFFFF)
    private var _textSecondary = Color(0x99FFFFFF)
    private var _textTertiary = Color(0x5CFFFFFF)
    private var _accent = Color(0xFFFFFFFF)
    private var _iconTint = "original"
    private var _accent2 = Color(0xFFFFFFFF)
    private var _gradAngle = 90
    private var _glassTint = "neutral"
    private var _okFree = Color(0xFF4FBF7B)
    private var _paidBlue = Color(0xFF59A8FF)
    private var _limitAmber = Color(0xFFE09551)
    private var _link = Color(0xFF576B95)
    private var _danger = Color(0xFFFA5151)
    private var _warning = Color(0xFFFA9D3B)
    private var _success = Color(0xFF06AE56)
    private var _info = Color(0xFF10AEFF)
    private var _accentPressed = 0
    private var _surfacePressed = 0
    private var _textDisabled = 0
    private var _spacing = 100
    private var _gutter = 16
    private var _panelPad = 16
    private var _lineScale = 100
    private var _letterScale = 0
    private var _animEnter = "rise"
    private var _iconRadius = 12
    private var _iconAlpha = 10
    private var _rowHeight = 64
    private var _cardGap = 12
    private var _titleSize = 145
    private var _subSize = 120
    // ---- 第三批（2026-11-28）----
    private var _quickCols = 4
    private var _gridCols = 2
    private var _cornerStyle = "round"
    private var _cardBorder = 1
    private var _iconShape = "round"
    private var _iconSize = 22
    private var _topbarAlign = "left"
    private var _pressScale = 28
    private var _animDuration = 240
    private var _animStagger = 45
    private var _bgVignette = 0
    private var _bgNoise = 0
    private var _glassEdge = 100
    private var _titleWeight = "inherit"
    private var _showSub = true
    private var _titleFamily: FontFamily? = null
    private var _bodyFamily: FontFamily? = null
    private var _iconColor = 0
    private var _searchHeight = 48
    private var _badgeFilled = "auto"
    private var _cardRadius = 16
    private var _searchStyle = "pill"
    private var _dividerStyle = "line"
    private var _sectionBarStyle = "bar"
    private var _cardIconSide = "left"
    private var _showArrow = true
    private var _showDividers = true
    private var _showPanelHeader = true
    private var _quickLabelLines = 1
    private var _cardTitleAlign = "left"
    private var _panelGap = 12
    private var _topbarFade = 45
    private var _categoryCols = 2
    private var _glassQuality = "auto"
    private var _glassChroma = true
    private var _glassShadow = 100
    private var _panelTint = 0
    private var _panelTintAlpha = 0
    private var _flowPeak = 100
    private var _gyroStrength = 100
    private var _pressDim = 86
    private var _animEasing = "standard"
    private var _vignetteRadius = 100
    private var _noiseScale = 1
    private var _imageMaxPx = 2560
    private var _snowDensity = 100
    // ---- 第五批（2026-11-29）：卡片 / 导航 / 顶栏 / 布局 ----
    private var _cardMinHeight = 116
    private var _cardPress = 7
    private var _dividerInset = 68
    private var _cardSubLines = 1
    private var _cardArrowSize = 11
    private var _cardArrowAlpha = 28
    private var _badgeScale = 100
    private var _navIndicator = "glass"
    private var _navDim = 36
    private var _navHairline = false
    private var _navGlassBlur = 6
    private var _navGlassLens = 38
    private var _topbarActions = "more"
    private var _topbarBgAlpha = 74
    private var _searchIcon = true
    private var _searchHint = ""
    private var _contentWidth = "full"
    private var _listTopGap = 0
    private var _bgZoom = 100
    private var _animTransition = true
    private var _animTransitionMs = 320
    private var _tabAccent0 = 0
    private var _tabAccent1 = 0
    private var _tabAccent2 = 0
    private var _tabAccent3 = 0
    // ---- 第六批（2026-11-29）：首页动效深度优化 ----
    private var _rollThreshold = 420
    private var _rollDistance = 22
    private var _rollScale = 25
    private var _scrollParallax = 30
    private var _pressHighlight = true
    private var _enterOvershoot = 40
    private var _ambientFps = 60
    private var _categoryFloat = false
    private var _enterRowStagger = 25
    /** 全局动效幅度：所有弹簧刚度 / 插值时长共用（以前只作用于入场）。 */
    private var _motionScale = 100

    /**
     * 主题代数。每 [applyTheme] 一次 +1。
     *
     * 给那些「把颜色烘进常量」的地方用（[MwType] 的 TextStyle 就是典型）：它们不能在
     * object 初始化时把颜色定死，否则改主题后字色永远停在第一次读到的那一版。
     */
    private var _stamp = 0

    val themeStamp: Int get() = _stamp

    /** FLAT 档 / 关玻璃时的卡片表面。 */
    val surface: Color get() = _surface

    /** 分隔线：1px 细线，默认白 10%。 */
    val hairline: Color get() = _hairline

    val textPrimary: Color get() = _textPrimary
    val textSecondary: Color get() = _textSecondary
    val textTertiary: Color get() = _textTertiary

    /**
     * 图标着色策略（主题 icon_tint）：
     *  · original —— 尊重调用点传进来的 tint（默认，各处的语义色不被打乱）
     *  · text     —— 一律跟随文字主色，整屏图标变成一个色系
     *  · accent   —— 一律跟随强调色（节日主题下会自动变成那支蓝）
     */
    fun tintFor(requested: Color): Color {
        // 自选色优先级最高：设了就整站图标一个色，不管 icon_tint 选的什么。
        if (_iconColor != 0) {
            return Color(_iconColor)
        }
        return when (_iconTint) {
            "text" -> _textPrimary
            "accent" -> _accent
            else -> requested
        }
    }

    /** 把用户主题灌进令牌。每次 [spec] 建页调一次，幂等且极便宜。 */
    @JvmStatic
    fun applyTheme(t: MwTheme) {
        _isDarkState.value = !MwSkin.isLightColor(t.bg)
        _bg = Color(t.bg)
        _bgTop = Color(t.bgTop)
        _surface = Color(t.surface)
        _hairline = Color(t.hairline)
        _textPrimary = Color(t.textPrimary)
        _textSecondary = Color(t.textSecondary)
        _textTertiary = Color(t.textTertiary)
        _accent = Color(t.accent)
        _iconTint = t.iconTint
        _accent2 = Color(t.accent2)
        _gradAngle = t.gradAngle
        _glassTint = t.glassTint
        _okFree = Color(t.okFree)
        _paidBlue = Color(t.paidBlue)
        _limitAmber = Color(t.limitAmber)
        _link = Color(t.link)
        _danger = Color(t.danger)
        _warning = Color(t.warning)
        _success = Color(t.success)
        _info = Color(t.info)
        _accentPressed = t.accentPressed
        _surfacePressed = t.surfacePressed
        _textDisabled = t.textDisabled
        _spacing = t.spacing.coerceIn(80, 120)
        _gutter = t.gutter.coerceIn(12, 28)
        _panelPad = t.panelPad.coerceIn(8, 20)
        _lineScale = t.lineScale.coerceIn(90, 140)
        _letterScale = t.letterScale.coerceIn(-2, 6)
        _animEnter = t.animEnter
        _iconRadius = t.iconRadius
        _iconAlpha = t.iconAlpha
        _rowHeight = t.rowHeight
        _cardGap = t.cardGap
        _titleSize = t.titleSize
        _subSize = t.subSize
        _quickCols = t.quickCols.coerceIn(3, 5)
        _gridCols = t.gridCols.coerceIn(2, 3)
        _cornerStyle = t.cornerStyle
        _cardBorder = t.cardBorder.coerceIn(0, 3)
        _iconShape = t.iconShape
        _iconSize = t.iconSize.coerceIn(16, 30)
        _topbarAlign = t.topbarAlign
        _pressScale = t.pressScale.coerceIn(0, 80)
        _animDuration = t.animDuration.coerceIn(100, 600)
        _animStagger = t.animStagger.coerceIn(0, 90)
        _bgVignette = t.bgVignette.coerceIn(0, 100)
        _bgNoise = t.bgNoise.coerceIn(0, 30)
        _glassEdge = t.glassEdge.coerceIn(0, 100)
        _titleWeight = t.titleWeight
        _showSub = t.showSub
        _iconColor = t.iconColor
        _searchHeight = t.searchHeight.coerceIn(40, 56)
        _badgeFilled = t.badgeFilled
        _cardRadius = t.cardRadius.coerceIn(0, 28)
        _searchStyle = t.searchStyle
        _dividerStyle = t.dividerStyle
        _sectionBarStyle = t.sectionBarStyle
        _cardIconSide = t.cardIconSide
        _showArrow = t.showArrow
        _showDividers = t.showDividers
        _showPanelHeader = t.showPanelHeader
        _quickLabelLines = t.quickLabelLines.coerceIn(1, 2)
        _cardTitleAlign = t.cardTitleAlign
        _panelGap = t.panelGap.coerceIn(4, 24)
        _topbarFade = t.topbarFade.coerceIn(0, 100)
        _categoryCols = t.categoryCols.coerceIn(1, 2)
        _glassQuality = t.glassQuality
        _glassChroma = t.glassChroma
        _glassShadow = t.glassShadow.coerceIn(0, 100)
        _panelTint = t.panelTint
        _panelTintAlpha = t.panelTintAlpha.coerceIn(0, 30)
        // 新春主题下流光换成暖金，峰值压到 55%：金线不能像白色流光那样亮
        _flowPeak = ((t.flowPeak.coerceIn(0, 150)
                * com.mineways.newyear.FestivalTheme.flowScale()).toInt()).coerceIn(0, 150)
        _gyroStrength = t.gyroStrength.coerceIn(0, 150)
        _pressDim = t.pressDim.coerceIn(50, 100)
        _animEasing = t.animEasing
        _vignetteRadius = t.vignetteRadius.coerceIn(60, 160)
        _noiseScale = t.noiseScale.coerceIn(1, 4)
        _imageMaxPx = t.imageMaxPx.coerceIn(1280, 2560)
        _snowDensity = t.snowDensity.coerceIn(0, 200)
        _cardMinHeight = t.cardMinHeight.coerceIn(88, 160)
        _cardPress = t.cardPress.coerceIn(0, 20)
        _dividerInset = t.dividerInset.coerceIn(0, 96)
        _cardSubLines = t.cardSubLines.coerceIn(1, 2)
        _cardArrowSize = t.cardArrowSize.coerceIn(8, 16)
        _cardArrowAlpha = t.cardArrowAlpha.coerceIn(20, 60)
        _badgeScale = t.badgeScale.coerceIn(80, 130)
        _navIndicator = t.navIndicator
        _navDim = t.navDim.coerceIn(30, 100)
        _navHairline = t.navHairline
        _navGlassBlur = t.navGlassBlur.coerceIn(0, 16)
        _navGlassLens = t.navGlassLens.coerceIn(0, 48)
        _topbarActions = t.topbarActions
        _topbarBgAlpha = t.topbarBgAlpha.coerceIn(40, 100)
        _searchIcon = t.searchIcon
        _searchHint = t.searchHint.take(24)
        _contentWidth = t.contentWidth
        _listTopGap = t.listTopGap.coerceIn(0, 32)
        _bgZoom = t.bgZoom.coerceIn(100, 150)
        _animTransition = t.animTransition
        _animTransitionMs = t.animTransitionMs.coerceIn(200, 600)
        _tabAccent0 = t.tabAccent0
        _tabAccent1 = t.tabAccent1
        _tabAccent2 = t.tabAccent2
        _tabAccent3 = t.tabAccent3
        _rollThreshold = t.rollThreshold.coerceIn(200, 800)
        _rollDistance = t.rollDistance.coerceIn(8, 40)
        _rollScale = t.rollScale.coerceIn(0, 60)
        _scrollParallax = t.scrollParallax.coerceIn(0, 100)
        _pressHighlight = t.pressHighlight
        _enterOvershoot = t.enterOvershoot.coerceIn(0, 100)
        _ambientFps = t.ambientFps
        _categoryFloat = t.categoryFloat
        _enterRowStagger = t.enterRowStagger.coerceIn(0, 80)
        _motionScale = t.motionScale.coerceIn(50, 150)
        _stamp++
    }

    /**
     * 标题字体（与正文分开）。
     *
     * <p>字体是 Compose 类型，主题层只存文件名，解析要 Context —— 由 [MwHost] 在
     * 建 Compose 树时灌进来。传 null = 标题跟正文同一支（默认）。
     * 改这一项要 bump 代数，否则 [MwType] 那六个缓存样式不会重建。
     */
    @JvmStatic
    fun setTitleFamily(f: FontFamily?) {
        if (_titleFamily == f) {
            return
        }
        _titleFamily = f
        _stamp++
    }

    val titleFamily: FontFamily? get() = _titleFamily

    /**
     * 正文字体。和标题分开两条，才能做到「标题一支、正文另一支」。
     *
     * <p>为什么不由 LocalTextStyle 统一给：界面里几乎所有文字都走 [MwType] 的
     * TextStyle（BasicText 不吃 LocalTextStyle），只塞 CompositionLocal 等于没设。
     */
    @JvmStatic
    fun setBodyFamily(f: FontFamily?) {
        if (_bodyFamily == f) {
            return
        }
        _bodyFamily = f
        _stamp++
    }

    val bodyFamily: FontFamily? get() = _bodyFamily

    // ---------------------------------------------------------------- 形状（主题 corner_style / icon_shape）

    /**
     * 面板 / 卡片形状：默认与胶囊/平角均采用 G2 连续曲率圆角（RoundedCornerStyle.Continuous），
     * 视觉过渡顺滑且与 backdrop 透镜折射的 minCornerRadius 兼容。
     */
    fun shape(radius: Dp): Shape = when (_cornerStyle) {
        "pill" -> Capsule(RoundedCornerStyle.Continuous)
        "flat" -> RoundedRectangle((radius.value * 0.35f).dp, RoundedCornerStyle.Continuous)
        "squircle" -> RoundedCornerShape(
                topStart = (radius.value * 1.30f).dp,
                topEnd = (radius.value * 0.70f).dp,
                bottomEnd = (radius.value * 1.30f).dp,
                bottomStart = (radius.value * 0.70f).dp)
        else -> RoundedRectangle(radius, RoundedCornerStyle.Continuous)
    }

    /** 图标底托形状：round 连续圆角方 / circle 正圆 / squircle 大曲率连续方。 */
    fun iconShape(size: Dp): Shape = when (_iconShape) {
        "circle" -> CircleShape
        "squircle" -> RoundedRectangle((size.value * 0.34f).dp, RoundedCornerStyle.Continuous)
        else -> RoundedRectangle(_iconRadius.dp, RoundedCornerStyle.Continuous)
    }

    /** 描边宽度（dp）。0 = 不画描边。 */
    val cardBorder: Dp get() = _cardBorder.dp

    val quickCols: Int get() = _quickCols
    val searchHeight: Dp get() = _searchHeight.dp
    val cardRadius: Dp get() = _cardRadius.dp

    // ---------------------------------------------------------------- 第四批令牌

    /** 搜索框形状：pill 连续胶囊 / round 连续圆角方 / flat 近直角。 */
    fun searchShape(radius: Dp = 16.dp): Shape = when (_searchStyle) {
        "round" -> RoundedRectangle(radius, RoundedCornerStyle.Continuous)
        "flat" -> RoundedRectangle(4.dp, RoundedCornerStyle.Continuous)
        else -> Capsule(RoundedCornerStyle.Continuous)
    }

    val dividerStyle: String get() = _dividerStyle
    val sectionBarStyle: String get() = _sectionBarStyle

    /** 图标是否在右侧（工具行）。 */
    val iconOnRight: Boolean get() = _cardIconSide == "right"
    val showArrow: Boolean get() = _showArrow
    val showDividers: Boolean get() = _showDividers && _dividerStyle != "none"
    val showPanelHeader: Boolean get() = _showPanelHeader
    val quickLabelLines: Int get() = _quickLabelLines
    val titleCenter: Boolean get() = _cardTitleAlign == "center"
    val panelGap: Dp get() = _panelGap.dp
    val categoryCols: Int get() = _categoryCols

    /** 顶栏滚动淡出的幅度系数（0 = 完全不动）。 */
    val topbarFade: Float get() = _topbarFade / 100f

    /** 玻璃质量覆盖：返回 "full" / "lite" / null（null = 按调用点/档位）。 */
    val glassQualityOverride: String? get() = when (_glassQuality) {
        "full" -> "full"
        "lite" -> "lite"
        else -> null
    }

    val glassChroma: Boolean get() = _glassChroma
    val glassShadow: Float get() = _glassShadow / 100f

    /** 玻璃染色：没设色或强度为 0 时返回 Unspecified，调用点照旧。 */
    val panelTint: Color
        get() = if (_panelTint == 0 || _panelTintAlpha == 0) {
            Color.Unspecified
        } else {
            Color(_panelTint).copy(alpha = _panelTintAlpha / 100f)
        }

    val gyroScale: Float get() = _gyroStrength / 100f

    /** 按压变暗下限（1 = 不暗）。 */
    val pressDimTarget: Float get() = _pressDim / 100f

    val animEasing: String get() = _animEasing

    /** 暗角范围系数（越大压得越靠中间）。 */
    val vignetteScale: Float get() = _vignetteRadius / 100f

    /** 颗粒大小倍数。 */
    val noiseScale: Float get() = _noiseScale.toFloat()

    /** 背景图解码上限（px）。 */
    val imageMaxPx: Int get() = _imageMaxPx

    /** 落雪密度系数。 */
    val snowScale: Float get() = _snowDensity / 100f

    /** 徽标是否实心：null = 交给调用点（auto）。 */
    val badgeFilled: Boolean? get() = when (_badgeFilled) {
        "filled" -> true
        "outline" -> false
        else -> null
    }
    val gridCols: Int get() = _gridCols
    val iconSize: Int get() = _iconSize
    val topbarAlign: String get() = _topbarAlign
    val showSub: Boolean get() = _showSub

    /** 按压缩放：返回 1 - v/1000。0 = 不缩放（只保留变暗）。 */
    val pressScaleTarget: Float get() = 1f - _pressScale / 1000f

    val animDuration: Int get() = _animDuration
    val animStagger: Int get() = _animStagger

    /** 背景暗角 / 颗粒强度（0–1），给背景绘制层用。 */
    val bgVignette: Float get() = _bgVignette / 100f
    val bgNoise: Float get() = _bgNoise / 100f

    /** 玻璃边缘亮度系数（0–1）。 */
    val glassEdge: Float get() = _glassEdge / 100f

    /** 标题字重：inherit 时返回 null，交给调用点继承。 */
    val titleWeight: FontWeight? get() = when (_titleWeight) {
        "normal" -> FontWeight.Normal
        "medium" -> FontWeight.Medium
        "bold" -> FontWeight.Bold
        else -> null
    }

    /** 强调色出厂值：深色纯白 / 浅色石板墨黑；ui_accent 可覆盖成任意一支。 */
    val accentDefault: Color get() = if (isDark) Color(0xFFFFFFFF) else Color(0xFF182230)
    val accentSoft: Color get() = if (isDark) Color(0x1AFFFFFF) else Color(0x14182230)

    /** 强调色第二色（渐变末端）。 */
    val accent2: Color get() = _accent2

    /**
     * 强调渐变画刷。角度按 0=右 / 45=右下 / 90=下 / 135=左下 解释。
     *
     * 为什么不用 `Brush.linearGradient(colors)` 的默认方向：Compose 默认从左上到右下，
     * 而设计上"90=从上到下"是竖切，两者差 45°，所以这里显式算端点。
     */
    fun accentBrush(widthPx: Float = 320f, heightPx: Float = 120f): Brush {
        val a = Math.toRadians(_gradAngle.toDouble())
        val cx = widthPx / 2f
        val cy = heightPx / 2f
        val dx = (Math.cos(a) * widthPx / 2f).toFloat()
        val dy = (Math.sin(a) * heightPx / 2f).toFloat()
        return Brush.linearGradient(
                colors = listOf(_accent, _accent2),
                start = androidx.compose.ui.geometry.Offset(cx - dx, cy - dy),
                end = androidx.compose.ui.geometry.Offset(cx + dx, cy + dy))
    }

    /**
     * 玻璃色调：在纯白玻璃上叠一层极淡的色，冷偏蓝、暖偏琥珀。
     * 幅度只有 4% —— 再高就不是"色调"而是"染色"，会跟背景照片打架。
     */
    fun glassTintColor(): Color = when (_glassTint) {
        "cool" -> Color(0xFF9EC8FF)
        "warm" -> Color(0xFFFFD9A8)
        else -> Color.Transparent
    }

    /**
     * 压在某个实心色块上的文字色：按相对亮度选黑或白。
     *
     * <p>不能写死黑或白 —— 强调色可能来自云控 `ui_accent`，也可能是 2027 主题的蓝，
     * 任何一支都可能让「白字压白底」或「黑字压蓝底」变得看不清。
     */
    fun onColorFor(c: Color): Color {
        val lum = 0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue
        return if (lum > 0.55f) Color(0xFF000000) else Color(0xFFFFFFFF)
    }

    /**
     * 档位与状态：免费绿 / 白名单蓝 / 限制橙 / 停用红。
     * 前三支现在可以在「界面与主题 → 语义色」里改；停用红保持写死（危险色不该被调浅）。
     */
    val okFree: Color get() = _okFree
    val paidBlue: Color get() = _paidBlue
    val limitAmber: Color get() = _limitAmber
    val link: Color get() = _link
    val warning: Color get() = _warning
    val success: Color get() = _success
    val info: Color get() = _info

    /** 语义危险色：主题可覆盖，默认 WeUI #FA5151。 */
    val danger: Color get() = _danger

    /** 强调色按下态：主题可覆盖，未设时把 accent 压暗 16%。 */
    val accentPressed: Color
        get() = if (_accentPressed != 0) Color(_accentPressed)
        else Color(
                red = (_accent.red * 0.84f).coerceIn(0f, 1f),
                green = (_accent.green * 0.84f).coerceIn(0f, 1f),
                blue = (_accent.blue * 0.84f).coerceIn(0f, 1f),
                alpha = _accent.alpha)

    /** 表面按下态：主题可覆盖，未设时把 surface 的 alpha 抬高 8%。 */
    val surfacePressed: Color
        get() = if (_surfacePressed != 0) Color(_surfacePressed)
        else _surface.copy(alpha = (_surface.alpha + 0.08f).coerceAtMost(1f))

    /** 禁用态文字：主题可覆盖，未设时取三级文字再降一档。 */
    val textDisabled: Color
        get() = if (_textDisabled != 0) Color(_textDisabled)
        else _textTertiary.copy(alpha = _textTertiary.alpha * 0.7f)

    /**
     * 页面底流光的峰值透明度（主带 / 副带）。玻璃里再叠一份，所以底上不能太亮。
     *
     * <p>原来这两个是 const —— 主题里给了「流光强度」也没地方落。现在按
     * `flow_peak`（0–150）缩放，0 就是完全没有流光。
     */
    val flowPeak: Float get() = 0.13f * (_flowPeak / 100f)
    val flowPeak2: Float get() = 0.07f * (_flowPeak / 100f)

    // ---------------------------------------------------------------- 尺寸（8dp 栅格）

    /**
     * 间距全部走「主题留白 × 间距密度」：
     *  · gutter（12–28dp）决定左右留白的绝对值；
     *  · spacing（80–120%）再统一缩放一遍，让紧凑/宽松能一把推。
     * 用 getter 而不是常量，是因为它们在每次建页时都可能变。
     */
    private fun scaled(dp: Int): Dp = (dp * _spacing / 100f).dp

    val gutter: Dp get() = scaled(_gutter)
    val gapXs: Dp get() = scaled(4)
    val gapSm: Dp get() = scaled(8)
    val gapMd: Dp get() = scaled(12)
    val gapLg: Dp get() = scaled(16)
    val gapXl: Dp get() = scaled(24)
    val gapXxl: Dp get() = scaled(32)

    /** 玻璃面板内容内边距。 */
    val panelPad: Dp get() = scaled(_panelPad)

    /** 行高倍数（90–140）与字间距（0.1sp 为单位），给 [MwType] 用。 */
    val lineScale: Int get() = _lineScale
    val letterScale: Int get() = _letterScale

    /** 入场形态：rise 上浮 / fade 纯淡入 / zoom 缩放淡入。 */
    val animEnter: String get() = _animEnter

    /** 卡片与图标细调，渲染层直接读这里，避免给每个调用点加参数。 */
    val iconRadius: Int get() = _iconRadius
    val iconAlpha: Int get() = _iconAlpha
    val rowHeight: Int get() = _rowHeight
    val cardGap: Int get() = _cardGap
    val titleSize: Int get() = _titleSize
    val subSize: Int get() = _subSize

    // ---- 第五批（2026-11-29）：卡片 / 导航 / 顶栏 / 布局 ----
    /** 卡片按下时叠的白底强度（0–0.2）。 */
    val cardPress: Float get() = _cardPress / 100f
    val dividerInset: Dp get() = _dividerInset.dp
    val cardSubLines: Int get() = _cardSubLines
    val cardArrowSize: Dp get() = _cardArrowSize.dp
    val cardArrowAlpha: Float get() = _cardArrowAlpha / 100f
    val badgeScale: Float get() = _badgeScale / 100f
    val navIndicator: String get() = _navIndicator
    val navDim: Float get() = _navDim / 100f
    val navHairline: Boolean get() = _navHairline
    val navGlassBlur: Dp get() = _navGlassBlur.dp
    val navGlassLens: Dp get() = _navGlassLens.dp
    val topbarActions: String get() = _topbarActions
    val topbarBgAlpha: Float get() = _topbarBgAlpha / 100f
    val searchIcon: Boolean get() = _searchIcon
    val searchHint: String get() = _searchHint

    /** 内容最大宽度；null = 全宽（手机默认）。 */
    val contentWidth: Dp? get() = when (_contentWidth) {
        "720" -> 720.dp
        "840" -> 840.dp
        else -> null
    }
    val listTopGap: Dp get() = _listTopGap.dp
    val bgZoom: Float get() = _bgZoom / 100f
    val animTransition: Boolean get() = _animTransition
    val animTransitionMs: Int get() = _animTransitionMs

    // ---- 第六批：首页动效 ----
    val rollThresholdPx: Float get() = _rollThreshold.toFloat()
    val rollDistancePx: Float get() = _rollDistance.toFloat()
    /** 千分之一：25 = 每帧最多缩 2.5%。 */
    val rollScaleTarget: Float get() = _rollScale / 1000f
    /** 差速系数：0 = 同速；100 = 背景 12% / 卡片 4%。 */
    val parallaxBg: Float get() = _scrollParallax / 100f * 0.12f
    val parallaxCard: Float get() = _scrollParallax / 100f * 0.04f
    val pressHighlight: Boolean get() = _pressHighlight
    /** 入场弹簧阻尼：1.0 不过冲；0 → 0.5 明显回弹。 */
    val enterDamping: Float get() = 1f - (_enterOvershoot.coerceIn(0, 100) / 200f)
    val ambientFps: Int get() = if (_ambientFps == 30) 30 else 60
    val categoryFloat: Boolean get() = _categoryFloat
    /** 组内逐行入场错峰（ms）。 */
    val enterRowStagger: Int get() = _enterRowStagger
    /** 全局动效幅度系数（0.5–1.5）：弹簧刚度、插值时长、轮播间隔都乘它。 */
    val motionScaleK: Float get() = _motionScale / 100f

    /** 每个页签的独立强调色；未设（0）返回 null = 跟随全局强调色。 */
    fun tabAccent(index: Int): Color? {
        val v = when (index) {
            0 -> _tabAccent0
            1 -> _tabAccent1
            2 -> _tabAccent2
            3 -> _tabAccent3
            else -> 0
        }
        return if (v == 0) null else Color(v)
    }

    val rowMinHeight = 56.dp      // 列表行最小高（命中区一定 ≥48dp）
    /** 网格卡最小高：主题可调 88–160dp。 */
    val cardMinHeight: Dp get() = _cardMinHeight.dp
    val iconTile = 40.dp          // 图标底托（squircle）
    val iconGlyph = 22.dp
    val heroHeight = 168.dp       // 首页沉浸头图区

    /**
     * 悬浮 dock 的高度：搜索胶囊 46 + 上下各 8 + 分类导轨 44 ≈ 106，取 108。
     * 内容整块向下让出这个高度，dock 浮在它上面 —— 滚动内容从玻璃下面穿过。
     */
    val dockHeight = 108.dp

    // ---------------------------------------------------------------- 时长

    val pressMs = 170
    val enterMs = 240
    val swapMs = 200

    // ---------------------------------------------------------------- 云控覆盖

    /**
     * 每次建页面读一次就够（门面是内存里的最终状态，不便宜到可以随便轮询）。
     * `legacy` 判定也在这里，界面宿主只问这一个对象。
     */
    data class Spec(
            val accent: Color,
            val radius: Dp,
            val glass: Boolean,
            val motion: Boolean,
            /** 流光开关（ui_flow=0 关掉，页面退纯黑静底）。 */
            val flow: Boolean,
            /** FULL 面板的模糊半径（ui_blur，dp）。云控可按机型/系统版本条件下发。 */
            val blurDp: Dp,
            /** lens 折射强度（ui_refract，dp）。0 = 关折射。 */
            val refractDp: Dp,
            val legacyHome: Boolean,
            /** 云控里到底有没有动过这些值 —— 状态面板要说清是出厂还是下发。 */
            val fromCloud: Boolean,
            /**
             * 2027 新年主题是否生效（12-31 ~ 01-07 自动开，可调试强制）。
             * 首页据此画落雪，[accent] 与流光色也已由它决定。
             */
            val festival: Boolean = false,
            // ---- 界面控件显隐（ui_show_* / ui_hide）与说明文字（ui_hide_desc / ui_desc_*）----
            val showTopBar: Boolean = true,
            val showSearch: Boolean = true,
            val showAi: Boolean = true,
            val showQuick: Boolean = true,
            val showCats: Boolean = true,
            val showIntro: Boolean = true,
            val showFooter: Boolean = true,
            val showStory: Boolean = true,
            val showVideo: Boolean = true,
            val showEmpty: Boolean = true,
            val descIntro: String = "",
            val descFooter: String = "",
            val descAbout: String = "",
            val descVisible: Boolean = true,
            /** 合并后的用户主题。云端显式值已经在这里压过用户值。 */
            val theme: MwTheme = MwSkin.factory(),
            /** 云控/节日/出厂基线；主题不在某个页签生效时回落到它。 */
            val baseTheme: MwTheme = MwSkin.factory(),
    )

    fun spec(context: Context): Spec {
        val gate = CloudCatalog.gate()
        val home = gate.flag("ui_home", "")
        val accentRaw = gate.flag("ui_accent", "")
        val radiusRaw = gate.flag("ui_radius", "")
        val glassRaw = gate.flag("ui_glass", "")
        val motionRaw = gate.flag("ui_motion", "")
        val flowRaw = gate.flag("ui_flow", "")
        val blurRaw = gate.flag("ui_blur", "")
        val refractRaw = gate.flag("ui_refract", "")
        val cloud = home.length > 0 || accentRaw.length > 0 || radiusRaw.length > 0 ||
                glassRaw.length > 0 || motionRaw.length > 0 || flowRaw.length > 0 ||
                blurRaw.length > 0 || refractRaw.length > 0
        /*
         * 机型策略压在最上面一层：`deep` 时模糊与折射各有上限，流光与动效一起关。
         * 这里改的是**同一份 Spec**，所以 Compose 与 View 两条路自动一致 ——
         * 如果只在其中一处判断，就会出现"顶栏还是玻璃、面板已经变平"那种半截效果。
         */
        // 用户主题先合并，云端显式值由 MwSkin.resolve 压在最上面。
        val cloudTheme = MwCloudTheme(
                accent = parseColor(accentRaw)?.toArgb(),
                radius = parseDp(radiusRaw)?.value?.toInt(),
                glass = if (glassRaw.isBlank()) null else !"0".equals(glassRaw),
                motion = if (motionRaw.isBlank()) null else !"0".equals(motionRaw),
                flow = if (flowRaw.isBlank()) null else !"0".equals(flowRaw),
                blur = if (blurRaw.isBlank()) null else parseDpRange(blurRaw, 2.dp, 0, 24).value.toInt(),
                refract = if (refractRaw.isBlank()) null else parseDpRange(refractRaw, 32.dp, 0, 48).value.toInt(),
        )
        var theme = MwSkin.resolve(context, cloudTheme)
        val userAccentSet = try {
            MwSkin.allowed(context) && !MwSkin.locked(context, "accent") &&
                    MwSkin.raw(context).has("accent")
        } catch (t: Throwable) {
            false
        }
        // 2027 新年主题：云控显式 > 节日窗口 > 用户显式 > 出厂。
        // 节日窗口内让新年主题接管强调色，但用户主题文件一行不改；窗口结束自动回用户色。
        val festival = try {
            // 走 MwFestival 而不是直接读 FestivalTheme：前者顺带订阅主题切换，切了会重组
            MwFestival.active
        } catch (t: Throwable) {
            false
        }
        try {
            // 自动保存用户主题快照；节日结束后只清理快照，不覆盖用户后来的修改。
            MwSkin.onFestival(context, festival)
        } catch (t: Throwable) {
        }
        val lightTheme = MwSkin.isLightColor(theme.bg)
        // 朱砂按底色分两档：玄黑用 #D63F35，宣纸用压深的 #B83A2E（白字 / 纸面都过 AA）
        val accentColor = parseColor(accentRaw)
                ?: if (festival) {
                    Color(com.mineways.newyear.FestivalTheme.accent(!lightTheme))
                } else if (userAccentSet || lightTheme) {
                    Color(theme.accent)
                } else {
                    Color(com.mineways.newyear.FestivalTheme.accent())
                }
        theme = theme.copy(accent = accentColor.toArgb())
        // 节日态整页底色也接管：玄黑 / 宣纸。用户主题文件不动，窗口结束自动回用户底。
        if (festival) {
            val nyBg = com.mineways.newyear.FestivalTheme.bg(!lightTheme)
            theme = theme.copy(bg = nyBg, bgTop = nyBg)
        }
        /*
         * 强调二色也要跟着节日走。之前只接管了 accent，accent2 还留着用户配的颜色，
         * 节日窗口里主按钮/预览条就成了「新年蓝 → 用户白」这种缝合渐变。
         * 优先级与 accent 一致：云控显式 > 节日 > 用户 > 出厂。
         * 云控目前没有 ui_accent2 键，所以这里只需判断"节日接管了 accent"。
         */
        // 只在节日真正接管了 accent 时改 accent2；用户主题文件一行都不写，
        // 所以窗口一结束，accent 与 accent2 会一起回到用户自己的配色。
        if (festival && parseColor(accentRaw) == null) {
            theme = theme.copy(accent2 = com.mineways.newyear.FestivalTheme.accent2(!lightTheme))
        }

        var blur = theme.blur.dp
        var refract = theme.refract.dp
        val capBlur = com.mineways.GlassPolicy.blurCapDp()
        if (capBlur >= 0 && blur > capBlur.dp) {
            blur = capBlur.dp
        }
        val capRefract = com.mineways.GlassPolicy.refractCapDp()
        if (capRefract >= 0 && refract > capRefract.dp) {
            refract = capRefract.dp
        }
        theme = theme.copy(blur = blur.value.toInt(), refract = refract.value.toInt())
        // 基线：只有云控显式值 + 节日强调色 + 出厂值（跟随深浅色），不含用户主题。
        val factoryTheme = if (MwSkin.isLightActive(context)) MwSkin.daylight() else MwSkin.factory()
        val baseTheme = factoryTheme.copy(
                accent = accentColor.toArgb(),
                radius = cloudTheme.radius ?: factoryTheme.radius,
                glass = cloudTheme.glass ?: factoryTheme.glass,
                motion = cloudTheme.motion ?: factoryTheme.motion,
                flow = cloudTheme.flow ?: factoryTheme.flow,
                blur = (cloudTheme.blur ?: factoryTheme.blur).coerceAtMost(blur.value.toInt()),
                refract = (cloudTheme.refract ?: factoryTheme.refract)
                        .coerceAtMost(refract.value.toInt()),
        )
        // 流光带与强调色同源。改这一处，Compose 背板 / 原生页底流光 / 玻璃折射一起跟随；
        // 若只在调用点传参，漏一处就会「背景是蓝的、折射还是白的」。
        try {
            MwFlow.setTint(com.mineways.newyear.FestivalTheme.flowTint())
        } catch (t: Throwable) {
        }
        // 用户主题的色板先落到令牌上，再建 Spec —— 页面里所有 MwTokens.xxx 都跟着变。
        applyTheme(theme)
        val hiddenSections = theme.sectionHidden.split(',')
                .map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        return Spec(
                accent = accentColor,
                radius = theme.radius.dp,
                glass = com.mineways.GlassPolicy.glassOn(context, theme.glass),
                motion = theme.motion && !com.mineways.GlassPolicy.dropMotion(),
                flow = theme.flow && !com.mineways.GlassPolicy.dropFlow(),
                blurDp = blur,
                refractDp = refract,
                legacyHome = "legacy".equals(home, ignoreCase = true),
                fromCloud = cloud,
                festival = festival,
                // 云控仍可强制隐藏；用户侧只能再关掉，不能越过云控打开。
                showTopBar = UiFlags.show(UiFlags.TOPBAR) && theme.showTopBar,
                showSearch = UiFlags.show(UiFlags.SEARCH) && theme.showSearch,
                showAi = UiFlags.show(UiFlags.AI) && theme.showAi,
                showQuick = UiFlags.show(UiFlags.QUICK) && theme.showQuick && "quick" !in hiddenSections,
                showCats = UiFlags.show(UiFlags.CATS) && theme.showCats && "cats" !in hiddenSections,
                showIntro = UiFlags.show(UiFlags.INTRO) && theme.showIntro && "intro" !in hiddenSections,
                showFooter = UiFlags.show(UiFlags.FOOTER) && theme.showFooter && "footer" !in hiddenSections,
                showStory = UiFlags.show(UiFlags.STORY) && theme.showStory && "story" !in hiddenSections,
                showVideo = UiFlags.show(UiFlags.VIDEO) && theme.showVideo && "video" !in hiddenSections,
                showEmpty = UiFlags.show(UiFlags.EMPTY),
                descIntro = UiFlags.desc(UiFlags.INTRO, ""),
                descFooter = UiFlags.desc(UiFlags.FOOTER, ""),
                descAbout = UiFlags.desc("about", ""),
                descVisible = UiFlags.descVisible(),
                theme = theme,
                baseTheme = baseTheme,
        )
    }

    /** `#RRGGBB` / `#AARRGGBB`，坏值一律当没填（不能因为一条手误的配置炸界面）。 */
    private fun parseColor(raw: String): Color? {
        var s = raw.trim()
        if (s.isEmpty()) {
            return null
        }
        if (s.startsWith("#")) {
            s = s.substring(1)
        }
        if (s.length != 6 && s.length != 8) {
            return null
        }
        return try {
            val v = s.toLong(16)
            if (s.length == 6) Color(0xFF000000L or v) else Color(v)
        } catch (t: Throwable) {
            null
        }
    }

    private fun parseDp(raw: String): Dp? {
        val n = raw.trim().toIntOrNull() ?: return null
        if (n < 0 || n > 32) {
            return null
        }
        return n.dp
    }

    /** 带范围的解析：坏值回默认（不能因为一条手误的配置炸界面）。 */
    private fun parseDpRange(raw: String, fallback: Dp, min: Int, max: Int): Dp {
        val n = raw.trim().toIntOrNull() ?: return fallback
        if (n < min || n > max) {
            return fallback
        }
        return n.dp
    }
}
