package com.mineways.ui.skin

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mineways.cloud.CloudCatalog
import com.mineways.ui.MwTokens
import org.json.JSONObject
import java.util.Base64
import java.util.zip.CRC32

/**
 * 一级页面自定义主题。
 *
 * <p>只存用户真正改过的键，读的时候盖在 [factory] 上。云端显式值永远压过用户值；
 * 云端 [ui_skin]=0 时整份用户主题不参与，直接回出厂。
 *
 * <p>数据层不依赖 Compose 的 Color：颜色统一用 ARGB Int，渲染层再转。
 */
data class MwTheme(
        val preset: String = "light",
        val accent: Int = 0xFFFFFFFF.toInt(),
        val gradient: Boolean = true,
        val textPrimary: Int = 0xFFFFFFFF.toInt(),
        val textSecondary: Int = 0x99FFFFFF.toInt(),
        val textTertiary: Int = 0x5CFFFFFF.toInt(),
        val bg: Int = 0xFF000000.toInt(),
        val bgTop: Int = 0xFF000000.toInt(),
        val surface: Int = 0x0DFFFFFF,
        val hairline: Int = 0x1AFFFFFF,
        val glass: Boolean = true,
        val surfaceAlpha: Int = 6,
        val radius: Int = 20,
        val blur: Int = 2,
        val refract: Int = 32,
        val flow: Boolean = true,
        val bgMode: String = "auto",
        val bgDim: Int = 55,
        val font: String = "sans",
        /** fonts/ 下的自定义字体文件名；空 = 用 [font] 对应的系统字体。 */
        val fontFile: String = "",
        val fontScale: Int = 100,
        val fontWeight: String = "normal",
        val motion: Boolean = true,
        val motionScale: Int = 100,
        val uiScale: Int = 100,
        val iconTint: String = "original",
        val cardStyle: String = "list",
        val quickStyle: String = "grid4",
        val topbarStyle: String = "stack",
        val navLabels: String = "labels",
        // ---- 2026-11-27 第二批自定义参数 ----
        /** 间距密度 80–120%：栅格留白、卡片间隙、行内边距一起等比缩放。 */
        val spacing: Int = 100,
        /** 页面左右留白（dp），和 [spacing] 相乘后生效。 */
        val gutter: Int = 16,
        /** 玻璃面板内容内边距（dp）。 */
        val panelPad: Int = 16,
        /** 行高倍数 90–140%：只影响 lineHeight，不动字号。 */
        val lineScale: Int = 100,
        /** 字间距，单位 0.1sp（-2 ~ +6，即 -0.2sp ~ +0.6sp）。 */
        val letterScale: Int = 0,
        /** 强调色第二色：和 [accent] 组成渐变，给主按钮 / 选中态用。 */
        val accent2: Int = 0xFFFFFFFF.toInt(),
        /** 渐变角度：0=右、45=右下、90=下、135=左下。 */
        val gradAngle: Int = 90,
        /** 玻璃色调：cool 冷 / neutral 中性 / warm 暖。纯黑体系里唯一能改"温度"的旋钮。 */
        val glassTint: String = "neutral",
        /** 语义色：免费 / 白名单 / 限制。原来写死在 MwTokens 里。 */
        val okFree: Int = 0xFF4FBF7B.toInt(),
        val paidBlue: Int = 0xFF59A8FF.toInt(),
        val limitAmber: Int = 0xFFE09551.toInt(),
        /** WeUI 语义色：链接 / 危险 / 警告 / 成功 / 提示。 */
        val link: Int = 0xFF576B95.toInt(),
        val danger: Int = 0xFFFA5151.toInt(),
        val warning: Int = 0xFFFA9D3B.toInt(),
        val success: Int = 0xFF06AE56.toInt(),
        val info: Int = 0xFF10AEFF.toInt(),
        /** 按下态 / 禁用态；0 = 由渲染层按 accent/surface/textTertiary 自动派生。 */
        val accentPressed: Int = 0,
        val surfacePressed: Int = 0,
        val textDisabled: Int = 0,
        /** 节日落雪独立开关：想留动效但不要雪时用。 */
        val snowOn: Boolean = true,
        /** 入场形态：rise 上浮 / fade 纯淡入 / zoom 缩放淡入。 */
        val animEnter: String = "rise",
        // ---- 背景三档各自的完整参数（2026-11-27 补齐）----
        /** 本地背景图文件名（skin/background/ 下）；空 = 用云端/包内图。仅 bgMode=image 生效。 */
        val bgImage: String = "",
        /** 背景图模糊（dp，0–24）。仅图片/本地图档生效，FLAT 机型自动跳过。 */
        val bgBlur: Int = 0,
        /** 背景图填充方式：crop 裁切铺满 / fit 完整显示 / stretch 拉伸铺满。 */
        val bgFit: String = "crop",
        /** 背景图跟随陀螺仪视差。关掉可省一次绘制层位移。 */
        val bgParallax: Boolean = true,
        /** 渐变方向：v 纵向 / h 横向 / d 斜向 / r 径向。 */
        val gradDir: String = "v",
        /** 纯色档：底色跟随强调色（节日窗口里自动变新年蓝）。 */
        val bgFollowAccent: Boolean = false,
        // ---- 首页区块显隐（用户侧覆盖；云端仍可强制隐藏）----
        val showTopBar: Boolean = true,
        val showSearch: Boolean = true,
        val showAi: Boolean = true,
        val showQuick: Boolean = true,
        val showCats: Boolean = true,
        val showIntro: Boolean = true,
        val showFooter: Boolean = true,
        val showStory: Boolean = true,
        val showVideo: Boolean = true,
        // ---- 卡片 / 图标细调（单位 0.1sp 的字号字段见注释）----
        /** 图标底托圆角 0–24dp。 */
        val iconRadius: Int = 12,
        /** 图标底托白纱透明度 0–30%。 */
        val iconAlpha: Int = 10,
        /** 工具行最小高度 48–96dp。 */
        val rowHeight: Int = 64,
        /** 工具分组之间的间隙 4–28dp。 */
        val cardGap: Int = 12,
        /** 卡片标题字号（0.1sp，120–180 → 12–18sp）。 */
        val titleSize: Int = 145,
        /** 卡片副标题字号（0.1sp，100–150 → 10–15sp）。 */
        val subSize: Int = 120,
        // ---- 顶栏细调 ----
        /** 顶栏高度 40–72dp。 */
        val topbarHeight: Int = 56,
        /** 顶栏标题字号（0.1sp，120–200 → 12–20sp）。 */
        val topbarTitleSize: Int = 150,
        /** 顶栏动作按钮尺寸 28–52dp。 */
        val topbarButtonSize: Int = 40,
        // ---- 底部导航细调 ----
        /** 导航栏高度 56–88dp。 */
        val navHeight: Int = 64,
        /** 导航图标尺寸 16–30dp。 */
        val navIconSize: Int = 20,
        /** 导航文字字号（0.1sp，90–140 → 9–14sp）。 */
        val navLabelSize: Int = 110,
        /** all=全部页签；tabs=只对 scopeTabs 里的页签生效。 */
        val scopeMode: String = "all",
        /** 0=全部 1=免费 2=白名单 3=限制。 */
        val scopeTabs: String = "0,1,2,3",
        // ---- 2026-11-28 第三批：列数 / 形状 / 动效细节 / 背景氛围 / 每页签强调色 ----
        /** 快捷入口列数 3–5（quick_style=grid4 时生效；row 横滑不看这个）。 */
        val quickCols: Int = 4,
        /** 工具卡列数 2–3（card_style=grid 时生效）。 */
        val gridCols: Int = 2,
        /** 圆角风格：round 常规 / pill 胶囊 / squircle 不对称花瓣 / flat 近直角。 */
        val cornerStyle: String = "round",
        /** 卡片与面板描边宽度 0–3dp。0 = 无描边（纯靠明度分层）。 */
        val cardBorder: Int = 1,
        /** 图标底托形状：round 圆角方 / circle 正圆 / squircle 连续曲率。 */
        val iconShape: String = "round",
        /** 工具图标尺寸 16–30dp（底托跟着 ±8dp 自适应）。 */
        val iconSize: Int = 22,
        /** 顶栏标题对齐：left 靠左 / center 居中。 */
        val topbarAlign: String = "left",
        /** 按压缩放幅度 0–80（÷1000，即 0–8%）。0 = 只有变暗不缩放。 */
        val pressScale: Int = 20,
        /** 入场时长 100–600ms。 */
        val animDuration: Int = 240,
        /** 入场错峰间隔 0–90ms（每组比前一组晚多少）。 */
        val animStagger: Int = 45,
        /** 背景暗角 0–100：四周压暗、中间留亮，照片背景更有纵深。 */
        val bgVignette: Int = 0,
        /** 背景颗粒噪点 0–30：给纯色/渐变底加一点胶片颗粒，避免大面积死平。 */
        val bgNoise: Int = 0,
        /** 玻璃边缘亮度 0–100（100 = 原样）。压低会让玻璃更"薄"。 */
        val glassEdge: Int = 100,
        /** 标题独立字体（fonts/ 下的文件名）；空 = 跟正文同一支。 */
        val titleFontFile: String = "",
        /** 标题字重：inherit 跟随全局 / normal / medium / bold。 */
        val titleWeight: String = "inherit",
        /** 工具卡副标题（说明文字）显隐：关掉后一行只留标题，一屏多露两行。 */
        val showSub: Boolean = true,
        /** 首页区块顺序：逗号分隔的 section key（intro/story/video/quick/cats/tools/footer）；空 = 出厂顺序。 */
        val sectionOrder: String = "",
        /** 首页隐藏的区块：逗号分隔的 section key；支持主题包 / 布局覆盖。 */
        val sectionHidden: String = "",
        /** 每个页签的独立强调色（0 = 跟随主题）。页签顺序：全部/免费/白名单/限制。 */
        val tabAccent0: Int = 0,
        val tabAccent1: Int = 0,
        val tabAccent2: Int = 0,
        val tabAccent3: Int = 0,
        /** 图标自选色（0 = 按 icon_tint 策略）。设了它，所有图标一律这支色。 */
        val iconColor: Int = 0,
        /** 搜索框高度 40–56dp。 */
        val searchHeight: Int = 48,
        /** 徽标样式：auto 按调用点 / filled 实心 / outline 描边。 */
        val badgeFilled: String = "auto",
        /** 工具卡自己的圆角 0–28dp（和面板圆角分开，卡片能更方或更圆）。 */
        val cardRadius: Int = 16,
        // ---- 2026-11-28 第四批 · 普通自定义 ----
        /** 搜索框形状：pill 胶囊 / round 圆角方 / flat 近直角。 */
        val searchStyle: String = "pill",
        /** 分隔线样式：line 细线 / dot 虚点 / none 不画。 */
        val dividerStyle: String = "line",
        /** 分组头前的小标记：bar 竖条 / dot 圆点 / none 不画。 */
        val sectionBarStyle: String = "bar",
        /** 工具行图标位置：left 左侧 / right 右侧。 */
        val cardIconSide: String = "left",
        /** 工具行右侧箭头显隐。 */
        val showArrow: Boolean = true,
        /** 工具行之间分隔线显隐（与 [dividerStyle] 叠加：任一关掉就没有）。 */
        val showDividers: Boolean = true,
        /** 分组标题（面板头）显隐：关掉后卡片直接从第一行开始。 */
        val showPanelHeader: Boolean = true,
        /** 快捷入口文字行数 1–2。 */
        val quickLabelLines: Int = 1,
        /** 卡片标题对齐：left 靠左 / center 居中。 */
        val cardTitleAlign: String = "left",
        /** 面板之间（区块之间）的垂直间距 4–24dp。 */
        val panelGap: Int = 12,
        /** 顶栏随滚动淡出的幅度 0–100（0 = 顶栏不动）。 */
        val topbarFade: Int = 45,
        /** 分类导轨列数 1–2。 */
        val categoryCols: Int = 2,
        // ---- 2026-11-28 第四批 · 高级自定义 ----
        /** 玻璃质量：auto 按档位 / full 强制全效果 / lite 省合成（低端机或省电）。 */
        val glassQuality: String = "auto",
        /** 玻璃色散（边缘彩边）。HIGH 档才有效果，关掉省一次采样。 */
        val glassChroma: Boolean = true,
        /** 玻璃投影强度 0–100（100 = 原样）。 */
        val glassShadow: Int = 100,
        /** 玻璃染色（0 = 不染）。叠在玻璃表面的一层色，给"暖玻璃/冷玻璃"用。 */
        val panelTint: Int = 0,
        /** 玻璃染色强度 0–30%。 */
        val panelTintAlpha: Int = 0,
        /** 页面流光强度 0–150（100 = 原样，0 = 没有流光）。 */
        val flowPeak: Int = 100,
        /** 陀螺仪光晕强度 0–150。 */
        val gyroStrength: Int = 100,
        /** 按压变暗下限 50–100（100 = 不暗，只缩放）。 */
        val pressDim: Int = 86,
        /** 入场曲线：standard 标准 / decel 强减速 / spring 弹性。 */
        val animEasing: String = "standard",
        /** 暗角范围 60–160（越大压得越靠中间）。 */
        val vignetteRadius: Int = 100,
        /** 背景颗粒大小 1–4（1 = 细沙，4 = 粗颗粒）。 */
        val noiseScale: Int = 1,
        /** 背景图解码上限 1280 / 1920 / 2560（越低越省内存）。 */
        val imageMaxPx: Int = 2560,
        /** 节日落雪密度 0–200（100 = 原样）。 */
        val snowDensity: Int = 100,
        /** 雪花风力 0–100（35 = 无风基线）。 */
        val snowWind: Int = 35,
        /** 雪花泛光（bloom）强度 0–150。 */
        val snowBloom: Int = 100,
        /** 雪堆物理强度 0–200：冲击凹陷、表面波纹、溅射、雪崩、抖雪一起缩放。 */
        val snowPhysics: Int = 100,
        /** 堆雪开关：关掉只留飘雪。 */
        val snowPile: Boolean = true,
        /** 阵风调度：每 25–40 秒随机吹一阵，吹散雪堆防无限堆高。 */
        val snowGust: Boolean = true,
        /** 雪檐长度 0–200：雪从控件边缘垂下的长度。 */
        val snowEave: Int = 100,
        /** 雪面闪光（微晶体反光）0–200。 */
        val snowSparkle: Int = 100,
        /** 融化速度 0–200（想留住积雪就调低）。 */
        val snowMelt: Int = 100,
        /** 雪堆不透明度 60–100：压低一点让液态玻璃的边缘高光透出来。 */
        val snowPileAlpha: Int = 96,
        /** 卡片也接雪（关掉只有顶栏/搜索框/底栏积雪）。 */
        val snowCoverCards: Boolean = true,
        // ---- 2026-11-29 第五批 · 卡片 / 导航 / 顶栏 / 布局 ----
        /** 网格卡最小高度 88–160dp（列表行不看这个）。 */
        val cardMinHeight: Int = 116,
        /** 卡片按下时叠的白底强度 0–20%（0 = 只变暗不加白）。 */
        val cardPress: Int = 7,
        /** 行间分割线左缩进 0–96dp（0 = 通栏）。 */
        val dividerInset: Int = 68,
        /** 工具卡副标题行数 1–2（需要 show_sub 打开）。 */
        val cardSubLines: Int = 1,
        /** 列表行右侧箭头尺寸 8–16dp。 */
        val cardArrowSize: Int = 11,
        /** 列表行右侧箭头透明度 20–60%。 */
        val cardArrowAlpha: Int = 28,
        /** 档位徽标整体缩放 80–130%。 */
        val badgeScale: Int = 100,
        /** 导航选中指示器：glass 玻璃胶囊 / dot 圆点 / underline 下划线 / none 无。 */
        val navIndicator: String = "glass",
        /** 导航未选中项透明度 30–100%。 */
        val navDim: Int = 36,
        /** 导航栏顶部分割线（1dp 白线）。 */
        val navHairline: Boolean = false,
        /** 导航玻璃模糊 0–16dp。 */
        val navGlassBlur: Int = 6,
        /** 导航玻璃折射 0–48dp（0 = 关折射）。 */
        val navGlassLens: Int = 38,
        /** 顶栏右侧动作：more 更多 / search 搜索 / both 两个 / none 不显示。 */
        val topbarActions: String = "more",
        /** 顶栏底色不透明度 40–100%。 */
        val topbarBgAlpha: Int = 74,
        /** 搜索框左侧放大镜图标显隐。 */
        val searchIcon: Boolean = true,
        /** 搜索框占位文案；空 = 内置「搜索功能、站点、分类」，最长 24 字。 */
        val searchHint: String = "",
        /** 内容最大宽度：full 全宽 / 720 / 840（平板、折叠屏、横屏）。 */
        val contentWidth: String = "full",
        /** 列表顶部额外留白 0–32dp（悬浮顶栏自动让出的那部分之外）。 */
        val listTopGap: Int = 0,
        /** 背景图缩放 100–150%（配合 bg_fit 与视差）。 */
        val bgZoom: Int = 100,
        /** 页面转场（共享元素）开关。 */
        val animTransition: Boolean = true,
        /** 页面转场时长 200–600ms。 */
        val animTransitionMs: Int = 320,
        // ---- 2026-11-29 第六批 · 首页动效深度优化 ----
        /** 顶栏滚动联动的触发距离 200–800px（越大越晚开始收）。 */
        val rollThreshold: Int = 420,
        /** 顶栏滚动上移幅度 8–40px。 */
        val rollDistance: Int = 22,
        /** 顶栏滚动缩放幅度 0–60（千分比，25 = 2.5%）。 */
        val rollScale: Int = 25,
        /** 背景 / 卡片差速视差强度 0–100（0 = 全同速）。 */
        val scrollParallax: Int = 30,
        /** 工具行跟手高光（拖动时边缘形变）。 */
        val pressHighlight: Boolean = true,
        /** 入场弹簧弹性 0–100（0 = 临界阻尼不过冲，100 = 明显回弹）。 */
        val enterOvershoot: Int = 40,
        /** 极光 / 流光环境动效帧率 30 或 60。 */
        val ambientFps: Int = 60,
        /** 分类栏随滚动吸附到顶栏下方（结构变化，默认关）。 */
        val categoryFloat: Boolean = false,
        /** 组内逐行入场的错峰间隔 0–80ms（0 = 整组一起进）。 */
        val enterRowStagger: Int = 25,
) {
    fun appliesTo(index: Int): Boolean {
        if (scopeMode != "tabs") {
            return true
        }
        return scopeTabs.split(',').any { it.trim().toIntOrNull() == index }
    }

    fun toMap(): Map<String, String> = linkedMapOf(
            "preset" to preset,
            "accent" to argb(accent),
            "gradient" to (if (gradient) "1" else "0"),
            "text_primary" to argb(textPrimary),
            "text_secondary" to argb(textSecondary),
            "text_tertiary" to argb(textTertiary),
            "bg" to argb(bg),
            "bg_top" to argb(bgTop),
            "surface" to argb(surface),
            "hairline" to argb(hairline),
            "glass" to (if (glass) "1" else "0"),
            "surface_alpha" to surfaceAlpha.toString(),
            "radius" to radius.toString(),
            "blur" to blur.toString(),
            "refract" to refract.toString(),
            "flow" to (if (flow) "1" else "0"),
            "bg_mode" to bgMode,
            "bg_dim" to bgDim.toString(),
            "font" to font,
            "font_file" to fontFile,
            "font_scale" to fontScale.toString(),
            "font_weight" to fontWeight,
            "motion" to (if (motion) "1" else "0"),
            "motion_scale" to motionScale.toString(),
            "ui_scale" to uiScale.toString(),
            "icon_tint" to iconTint,
            "card_style" to cardStyle,
            "quick_style" to quickStyle,
            "topbar_style" to topbarStyle,
            "nav_labels" to navLabels,
            "spacing" to spacing.toString(),
            "gutter" to gutter.toString(),
            "panel_pad" to panelPad.toString(),
            "line_scale" to lineScale.toString(),
            "letter_scale" to letterScale.toString(),
            "accent2" to argb(accent2),
            "grad_angle" to gradAngle.toString(),
            "glass_tint" to glassTint,
            "ok_free" to argb(okFree),
            "paid_blue" to argb(paidBlue),
            "limit_amber" to argb(limitAmber),
            "link" to argb(link),
            "danger" to argb(danger),
            "warning" to argb(warning),
            "success" to argb(success),
            "info" to argb(info),
            "accent_pressed" to argb(accentPressed),
            "surface_pressed" to argb(surfacePressed),
            "text_disabled" to argb(textDisabled),
            "snow_on" to (if (snowOn) "1" else "0"),
            "anim_enter" to animEnter,
            "bg_image" to bgImage,
            "bg_blur" to bgBlur.toString(),
            "bg_fit" to bgFit,
            "bg_parallax" to (if (bgParallax) "1" else "0"),
            "grad_dir" to gradDir,
            "bg_follow_accent" to (if (bgFollowAccent) "1" else "0"),
            "show_top_bar" to (if (showTopBar) "1" else "0"),
            "show_search" to (if (showSearch) "1" else "0"),
            "show_ai" to (if (showAi) "1" else "0"),
            "show_quick" to (if (showQuick) "1" else "0"),
            "show_cats" to (if (showCats) "1" else "0"),
            "show_intro" to (if (showIntro) "1" else "0"),
            "show_footer" to (if (showFooter) "1" else "0"),
            "show_story" to (if (showStory) "1" else "0"),
            "show_video" to (if (showVideo) "1" else "0"),
            "icon_radius" to iconRadius.toString(),
            "icon_alpha" to iconAlpha.toString(),
            "row_height" to rowHeight.toString(),
            "card_gap" to cardGap.toString(),
            "title_size" to titleSize.toString(),
            "sub_size" to subSize.toString(),
            "topbar_height" to topbarHeight.toString(),
            "topbar_title_size" to topbarTitleSize.toString(),
            "topbar_button_size" to topbarButtonSize.toString(),
            "nav_height" to navHeight.toString(),
            "nav_icon_size" to navIconSize.toString(),
            "nav_label_size" to navLabelSize.toString(),
            "scope_mode" to scopeMode,
            "scope_tabs" to scopeTabs,
            "quick_cols" to quickCols.toString(),
            "grid_cols" to gridCols.toString(),
            "corner_style" to cornerStyle,
            "card_border" to cardBorder.toString(),
            "icon_shape" to iconShape,
            "icon_size" to iconSize.toString(),
            "topbar_align" to topbarAlign,
            "press_scale" to pressScale.toString(),
            "anim_duration" to animDuration.toString(),
            "anim_stagger" to animStagger.toString(),
            "bg_vignette" to bgVignette.toString(),
            "bg_noise" to bgNoise.toString(),
            "glass_edge" to glassEdge.toString(),
            "title_font_file" to titleFontFile,
            "title_weight" to titleWeight,
            "show_sub" to (if (showSub) "1" else "0"),
            "section_order" to sectionOrder,
            "section_hidden" to sectionHidden,
            "tab_accent0" to argb(tabAccent0),
            "tab_accent1" to argb(tabAccent1),
            "tab_accent2" to argb(tabAccent2),
            "tab_accent3" to argb(tabAccent3),
            "icon_color" to argb(iconColor),
            "search_height" to searchHeight.toString(),
            "badge_filled" to badgeFilled,
            "card_radius" to cardRadius.toString(),
            "search_style" to searchStyle,
            "divider_style" to dividerStyle,
            "section_bar_style" to sectionBarStyle,
            "card_icon_side" to cardIconSide,
            "show_arrow" to (if (showArrow) "1" else "0"),
            "show_dividers" to (if (showDividers) "1" else "0"),
            "show_panel_header" to (if (showPanelHeader) "1" else "0"),
            "quick_label_lines" to quickLabelLines.toString(),
            "card_title_align" to cardTitleAlign,
            "panel_gap" to panelGap.toString(),
            "topbar_fade" to topbarFade.toString(),
            "category_cols" to categoryCols.toString(),
            "glass_quality" to glassQuality,
            "glass_chroma" to (if (glassChroma) "1" else "0"),
            "glass_shadow" to glassShadow.toString(),
            "panel_tint" to argb(panelTint),
            "panel_tint_alpha" to panelTintAlpha.toString(),
            "flow_peak" to flowPeak.toString(),
            "gyro_strength" to gyroStrength.toString(),
            "press_dim" to pressDim.toString(),
            "anim_easing" to animEasing,
            "vignette_radius" to vignetteRadius.toString(),
            "noise_scale" to noiseScale.toString(),
            "image_max_px" to imageMaxPx.toString(),
            "snow_density" to snowDensity.toString(),
            "snow_wind" to snowWind.toString(),
            "snow_bloom" to snowBloom.toString(),
            "snow_physics" to snowPhysics.toString(),
            "snow_pile" to (if (snowPile) "1" else "0"),
            "snow_gust" to (if (snowGust) "1" else "0"),
            "snow_eave" to snowEave.toString(),
            "snow_sparkle" to snowSparkle.toString(),
            "snow_melt" to snowMelt.toString(),
            "snow_pile_alpha" to snowPileAlpha.toString(),
            "snow_cover_cards" to (if (snowCoverCards) "1" else "0"),
            "card_min_height" to cardMinHeight.toString(),
            "card_press" to cardPress.toString(),
            "divider_inset" to dividerInset.toString(),
            "card_sub_lines" to cardSubLines.toString(),
            "card_arrow_size" to cardArrowSize.toString(),
            "card_arrow_alpha" to cardArrowAlpha.toString(),
            "badge_scale" to badgeScale.toString(),
            "nav_indicator" to navIndicator,
            "nav_dim" to navDim.toString(),
            "nav_hairline" to (if (navHairline) "1" else "0"),
            "nav_glass_blur" to navGlassBlur.toString(),
            "nav_glass_lens" to navGlassLens.toString(),
            "topbar_actions" to topbarActions,
            "topbar_bg_alpha" to topbarBgAlpha.toString(),
            "search_icon" to (if (searchIcon) "1" else "0"),
            "search_hint" to searchHint,
            "content_width" to contentWidth,
            "list_top_gap" to listTopGap.toString(),
            "bg_zoom" to bgZoom.toString(),
            "anim_transition" to (if (animTransition) "1" else "0"),
            "anim_transition_ms" to animTransitionMs.toString(),
            "roll_threshold" to rollThreshold.toString(),
            "roll_distance" to rollDistance.toString(),
            "roll_scale" to rollScale.toString(),
            "scroll_parallax" to scrollParallax.toString(),
            "press_highlight" to (if (pressHighlight) "1" else "0"),
            "enter_overshoot" to enterOvershoot.toString(),
            "ambient_fps" to ambientFps.toString(),
            "category_float" to (if (categoryFloat) "1" else "0"),
            "enter_row_stagger" to enterRowStagger.toString(),
    )

    companion object {
        private fun argb(c: Int): String = String.format("#%08X", c)
    }
}

/** 云端显式覆盖；null 表示云端没写这一项，用户值可以生效。 */
data class MwCloudTheme(
        val accent: Int? = null,
        val radius: Int? = null,
        val glass: Boolean? = null,
        val motion: Boolean? = null,
        val flow: Boolean? = null,
        val blur: Int? = null,
        val refract: Int? = null,
)

data class MwThemePreset(
        val id: String,
        val name: String,
        val accent: Int,
        val bg: Int = 0xFF000000.toInt(),
        val gradient: Boolean = true,
)

object MwSkin {

    private const val PREF = "mw_skin"
    private const val KEY_THEME = "theme_v1"
    private const val KEY_FESTIVAL = "theme_before_festival"
    private const val KEY_VERSION = "version"
    private const val CODE_PREFIX = "MWSKIN1-"
    /** 压缩版主题码（Deflate），导入端两种都认。 */
    private const val CODE_PREFIX2 = "MWSKIN2-"

    @Volatile
    private var dirty = false

    /** 出厂主题：纯黑 + 白光，和现有 MwTokens 一致。 */
    fun factory(): MwTheme = MwTheme()

    /** 浅色模式出厂主题：清透日光底 + 高对比墨色文字 + 柔和石板蓝强调色。 */
    fun daylight(): MwTheme = factory().copy(
            preset = "daylight",
            accent = 0xFF182230.toInt(),
            accent2 = 0xFF3A4A5E.toInt(),
            textPrimary = 0xFF0E1117.toInt(),
            textSecondary = 0xC70E1117.toInt(),
            textTertiary = 0x990E1117.toInt(),
            bg = 0xFFF2F5FA.toInt(),
            bgTop = 0xFFEAF0F8.toInt(),
            surface = 0xD9FFFFFF.toInt(),
            hairline = 0x1F0F172A.toInt(),
            okFree = 0xFF1E874B.toInt(),
            paidBlue = 0xFF1D6FE0.toInt(),
            limitAmber = 0xFFB86B1A.toInt(),
    )

    /** 亮度判定：相对亮度 > 0.55 视为浅色背景。 */
    @JvmStatic
    fun isLightColor(argb: Int): Boolean {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return 0.2126f * r + 0.7152f * g + 0.0722f * b > 0.55f
    }

    @JvmStatic
    fun isSystemDark(ctx: Context?): Boolean {
        if (ctx == null) return true
        val mask = ctx.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
        return mask != android.content.res.Configuration.UI_MODE_NIGHT_NO
    }

    private fun parseColorHex(raw: String): Int? {
        var s = raw.trim()
        if (s.isEmpty()) return null
        if (s.startsWith("#")) s = s.substring(1)
        if (s.length != 6 && s.length != 8) return null
        return try {
            val v = s.toLong(16)
            if (s.length == 6) (0xFF000000L or v).toInt() else v.toInt()
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * 当前生效主题是否为浅色模式：
     * - 用户显式选了「浅色」预设或自定义浅色底色 → 浅色；
     * - 用户显式选了任意深色预设或自定义深色底色 → 尊重用户皮肤（深色）；
     * - 出厂默认（未改预设与底色）→ 跟随手机系统深浅色自动切换。
     */
    /**
     * 只看用户主题（不含插件主题包覆盖）的深浅判定。
     * overlayMap 需要按深浅取 light/dark 子对象，不能反过来调 isLightActive（会递归）。
     */
    @JvmStatic
    fun isLightRaw(ctx: Context?): Boolean {
        if (ctx == null) return false
        val o = raw(ctx)
        val preset = o.optString("preset", "")
        if (preset == "daylight") return true
        if (o.has("bg")) {
            val parsed = parseColorHex(o.optString("bg", ""))
            if (parsed != null) return isLightColor(parsed)
        }
        if (preset.isNotEmpty() && preset != "light") return false
        return !isSystemDark(ctx)
    }

    @JvmStatic
    fun isLightActive(ctx: Context?): Boolean {
        if (ctx == null) return false
        if (!allowed(ctx)) return !isSystemDark(ctx)
        // 插件主题包显式给了 bg：深浅以它为准（否则浅色系统套深色主题包会被当成浅色）
        try {
            val obg = com.mineways.plugin.PluginThemes.overlayMap(ctx)?.get("bg")
            if (obg != null) {
                val parsed = parseColorHex(obg)
                if (parsed != null) return isLightColor(parsed)
            }
        } catch (t: Throwable) {
        }
        return isLightRaw(ctx)
    }

    /** 9 套视觉预设（含浅色），只改强调色与底色，不改布局。 */
    fun presets(): List<MwThemePreset> = listOf(
            MwThemePreset("light", "拾光白", 0xFFFFFFFF.toInt()),
            MwThemePreset("daylight", "浅色", 0xFF182230.toInt(), 0xFFF2F5FA.toInt(), true),
            MwThemePreset("pure", "极简纯黑", 0xFFE8E8E8.toInt(), 0xFF000000.toInt(), false),
            MwThemePreset("silver", "磨砂银", 0xFFD9DEE7.toInt()),
            MwThemePreset("deep", "深海", 0xFF4FA8FF.toInt(), 0xFF02070E.toInt()),
            MwThemePreset("forge", "熔炉", 0xFFD9603A.toInt(), 0xFF080604.toInt()),
            MwThemePreset("cyber", "赛博", 0xFF9B7BFF.toInt(), 0xFF05030B.toInt()),
            MwThemePreset("forest", "森野", 0xFF6FBF8B.toInt(), 0xFF030805.toInt()),
            MwThemePreset("paper", "纸质", 0xFFE8DCC8.toInt(), 0xFF0A0907.toInt(), false),
    )

    /**
     * 页签级生效：主题的 scope 不包含这个页签时，回落到 baseTheme（云控/节日/出厂）。
     * 玻璃、动效、圆角、模糊、折射跟着一起回落，不会出现「背景回退了、玻璃还在」的半截状态。
     */
    @JvmStatic
    fun scoped(ctx: Context, spec: MwTokens.Spec, index: Int): MwTokens.Spec {
        val base = if (spec.theme.appliesTo(index)) {
            spec
        } else {
            val t = spec.baseTheme
            spec.copy(
                    theme = t,
                    accent = Color(t.accent),
                    radius = t.radius.dp,
                    glass = spec.glass && t.glass,
                    motion = spec.motion && t.motion,
                    flow = spec.flow && t.flow,
                    blurDp = t.blur.dp,
                    refractDp = t.refract.dp,
            )
        }
        /*
         * 页签独立强调色：四个页签可以各带一支色，0 表示跟随主主题。
         *
         * 令牌也要跟着重灌（[MwTokens.applyTheme]）——主按钮渐变、分组头短条、选中态
         * 读的都是令牌而不是 spec.accent，只改 spec 会出现"顶栏变了、按钮还是旧色"。
         */
        val tab = tabAccent(base.theme, index)
        if (tab == 0) {
            return base
        }
        val theme = base.theme.copy(accent = tab)
        MwTokens.applyTheme(theme)
        return base.copy(accent = Color(tab), theme = theme)
    }

    /**
     * 节日主题切换时保留用户主题。
     *
     * <p>用户主题本来就在 theme_v1 里；这里再存一份切换前快照，目的是：
     * 1. 节日期间用户继续改主题，快照不覆盖新值；
     * 2. 节日结束后只删快照，用户主题原样还在，不会出现「过完年变成出厂白」。
     */
    @JvmStatic
    fun onFestival(ctx: Context, active: Boolean) {
        try {
            val p = sp(ctx)
            if (active) {
                if (!p.contains(KEY_FESTIVAL)) {
                    p.edit().putString(KEY_FESTIVAL, raw(ctx).toString()).apply()
                }
            } else if (p.contains(KEY_FESTIVAL)) {
                // 不 restore：用户节日期间改过就保留新值；没改也和快照一致。
                p.edit().remove(KEY_FESTIVAL).apply()
            }
        } catch (t: Throwable) {
        }
    }

    /** 节日切换前的用户主题快照，诊断/调试用；没有就返回空串。 */
    @JvmStatic
    fun festivalSnapshot(ctx: Context): String {
        return try {
            sp(ctx).getString(KEY_FESTIVAL, "") ?: ""
        } catch (t: Throwable) {
            ""
        }
    }

    /**
     * 调试「回到我的主题」：把节日开始前的用户主题快照写回去，再删快照。
     * 这是显式还原，和节日自然结束不同 —— 自然结束保留用户节日期间的新修改，
     * 调试还原则要保证「预览前是什么，回来就是什么」。
     */
    @JvmStatic
    fun restoreFestivalSnapshot(ctx: Context): Boolean {
        return try {
            val p = sp(ctx)
            val snap = p.getString(KEY_FESTIVAL, "") ?: ""
            if (snap.isEmpty()) {
                false
            } else {
                p.edit().putString(KEY_THEME, snap).remove(KEY_FESTIVAL).apply()
                bump(ctx)
                true
            }
        } catch (t: Throwable) {
            false
        }
    }

    /** 原生 View 侧取用户强调色：节日关闭时不再一律回出厂白。 */
    @JvmStatic
    fun accent(ctx: Context): Int = resolve(ctx, MwCloudTheme()).accent

    @JvmStatic
    fun summary(ctx: Context): String {
        val t = load(ctx)
        val name = presets().firstOrNull { it.id == t.preset }?.name ?: "自定义"
        val bg = when (t.bgMode) {
            "solid" -> "纯色"
            "gradient" -> "渐变"
            "image" -> "本地图"
            else -> "照片"
        }
        return "$name · 圆角 ${t.radius}dp · $bg"
    }

    fun preset(id: String): MwTheme {
        if (id == "daylight") return daylight()
        val p = presets().firstOrNull { it.id == id } ?: return factory()
        return factory().copy(
                preset = p.id,
                accent = p.accent,
                bg = p.bg,
                bgTop = p.bg,
                gradient = p.gradient,
        )
    }

    /** 云端总闸：ui_skin=0 时禁用所有自定义入口并强制出厂。 */
    @JvmStatic
    fun allowed(ctx: Context?): Boolean {
        return try {
            val gate = CloudCatalog.gate()
            gate.flag("ui_skin", "1").trim() != "0"
        } catch (t: Throwable) {
            true
        }
    }

    /** ui_skin_lock=accent,layout,studio，逗号分隔；空串表示没锁。 */
    fun locked(ctx: Context?, token: String): Boolean {
        return try {
            val raw = CloudCatalog.gate().flag("ui_skin_lock", "")
            raw.split(',').any { it.trim().equals(token, true) }
        } catch (t: Throwable) {
            false
        }
    }

    private fun sp(ctx: Context) = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    /** 只读用户改过的键。 */
    fun raw(ctx: Context): JSONObject {
        return try {
            JSONObject(sp(ctx).getString(KEY_THEME, "{}") ?: "{}")
        } catch (t: Throwable) {
            JSONObject()
        }
    }

    @JvmStatic
    fun load(ctx: Context): MwTheme {
        val followLight = isLightActive(ctx)
        if (!allowed(ctx)) {
            return if (followLight) daylight() else factory()
        }
        val base = if (followLight) daylight() else factory()
        val o = raw(ctx)
        val keys = o.keys()
        val map = HashMap<String, String>()
        while (keys.hasNext()) {
            val k = keys.next()
            map[k] = o.optString(k, "")
        }
        return applyMap(base, map)
    }

    /** 用户改了哪几项就只写哪几项，避免把出厂值冻结进本机。 */
    fun save(ctx: Context, theme: MwTheme) {
        val def = factory().toMap()
        val cur = theme.toMap()
        val out = JSONObject()
        for ((k, v) in cur) {
            if (v != def[k]) {
                out.put(k, v)
            }
        }
        sp(ctx).edit().putString(KEY_THEME, out.toString()).apply()
        bump(ctx)
    }

    @JvmStatic
    fun clear(ctx: Context) {
        sp(ctx).edit().remove(KEY_THEME).apply()
        bump(ctx)
    }

    /**
     * 清掉老版本自定义布局残留（可视化排版已整体移除）。
     *
     * <p>只删 skin/ 下已知的布局文件名，不碰 gallery/media/fonts 里的用户素材。
     */
    @JvmStatic
    fun purgeLegacyLayoutFiles(ctx: Context) {
        try {
            val dir = java.io.File(ctx.filesDir, "skin")
            if (!dir.isDirectory) {
                return
            }
            val names = arrayListOf("layout_v1.json")
            for (i in 0 until 4) {
                names.add("layout_v2_p" + i + ".json")
                names.add("layout_v2_p" + i + ".json.tmp")
            }
            for (n in names) {
                val f = java.io.File(dir, n)
                if (f.isFile) {
                    f.delete()
                }
            }
        } catch (t: Throwable) {
        }
    }

    /** 合并优先级：云端显式 > 锁定后的出厂 > 用户 > 出厂。 */
    fun resolve(ctx: Context, cloud: MwCloudTheme): MwTheme {
        val defTheme = if (isLightActive(ctx)) daylight() else factory()
        if (!allowed(ctx)) {
            return pluginOverlay(ctx, applyCloud(defTheme, cloud))
        }
        var t = load(ctx)
        if (locked(ctx, "accent")) {
            t = t.copy(accent = defTheme.accent)
        }
        if (locked(ctx, "layout")) {
            // 布局模式与自定义排序已移除；这里只锁剩余的卡片/快捷/顶栏样式。
            t = t.copy(
                    cardStyle = "list",
                    quickStyle = "grid4",
                    topbarStyle = "stack",
            )
        }
        return pluginOverlay(ctx, applyCloud(t, cloud))
    }

    /** 插件主题包全局覆盖：选中主题包后，其色板/圆角/间距/字体/玻璃同时作用于宿主全部界面。 */
    private fun pluginOverlay(ctx: Context, base: MwTheme): MwTheme {
        return try {
            val m = com.mineways.plugin.PluginThemes.overlayMap(ctx)
            if (m == null || m.isEmpty()) base else applyMap(base, m)
        } catch (e: Throwable) {
            base
        }
    }

    private fun applyCloud(t: MwTheme, cloud: MwCloudTheme): MwTheme {
        return t.copy(
                accent = cloud.accent ?: t.accent,
                radius = cloud.radius ?: t.radius,
                glass = cloud.glass ?: t.glass,
                motion = cloud.motion ?: t.motion,
                flow = cloud.flow ?: t.flow,
                blur = cloud.blur ?: t.blur,
                refract = cloud.refract ?: t.refract,
        )
    }

    private fun applyMap(base: MwTheme, m: Map<String, String>): MwTheme {
        fun b(k: String, d: Boolean): Boolean = when (m[k]) {
            null -> d
            "1", "true", "on" -> true
            "0", "false", "off" -> false
            else -> d
        }

        fun i(k: String, d: Int, min: Int, max: Int): Int =
                (m[k]?.toIntOrNull() ?: d).coerceIn(min, max)

        fun c(k: String, d: Int): Int = parseColor(m[k]) ?: d

        fun s(k: String, d: String, vararg allowed: String): String {
            val v = m[k]?.trim() ?: return d
            return if (allowed.isEmpty() || allowed.any { it.equals(v, true) }) v else d
        }

        return MwTheme(
                preset = s("preset", base.preset),
                accent = c("accent", base.accent),
                gradient = b("gradient", base.gradient),
                textPrimary = c("text_primary", base.textPrimary),
                textSecondary = c("text_secondary", base.textSecondary),
                textTertiary = c("text_tertiary", base.textTertiary),
                bg = c("bg", base.bg),
                bgTop = c("bg_top", base.bgTop),
                surface = c("surface", base.surface),
                hairline = c("hairline", base.hairline),
                glass = b("glass", base.glass),
                surfaceAlpha = i("surface_alpha", base.surfaceAlpha, 0, 30),
                radius = i("radius", base.radius, 0, 32),
                blur = i("blur", base.blur, 0, 24),
                refract = i("refract", base.refract, 0, 48),
                flow = b("flow", base.flow),
                bgMode = s("bg_mode", base.bgMode, "auto", "solid", "gradient", "image"),
                bgDim = i("bg_dim", base.bgDim, 0, 80),
                font = s("font", base.font),
                fontFile = safeFileName(m["font_file"]) ?: base.fontFile,
                fontScale = i("font_scale", base.fontScale, 85, 115),
                fontWeight = s("font_weight", base.fontWeight, "normal", "medium", "bold"),
                motion = b("motion", base.motion),
                motionScale = i("motion_scale", base.motionScale, 50, 150),
                uiScale = i("ui_scale", base.uiScale, 88, 112),
                iconTint = s("icon_tint", base.iconTint, "original", "text", "accent"),
                cardStyle = s("card_style", base.cardStyle, "list", "grid", "compact"),
                quickStyle = s("quick_style", base.quickStyle, "grid4", "row"),
                topbarStyle = s("topbar_style", base.topbarStyle, "stack", "inline"),
                navLabels = s("nav_labels", base.navLabels, "labels", "icons", "text"),
                spacing = i("spacing", base.spacing, 80, 120),
                gutter = i("gutter", base.gutter, 12, 28),
                panelPad = i("panel_pad", base.panelPad, 8, 20),
                lineScale = i("line_scale", base.lineScale, 90, 140),
                letterScale = i("letter_scale", base.letterScale, -2, 6),
                accent2 = c("accent2", base.accent2),
                gradAngle = i("grad_angle", base.gradAngle, 0, 135),
                glassTint = s("glass_tint", base.glassTint, "cool", "neutral", "warm"),
                okFree = c("ok_free", base.okFree),
                paidBlue = c("paid_blue", base.paidBlue),
                limitAmber = c("limit_amber", base.limitAmber),
                link = c("link", base.link),
                danger = c("danger", base.danger),
                warning = c("warning", base.warning),
                success = c("success", base.success),
                info = c("info", base.info),
                accentPressed = c("accent_pressed", base.accentPressed),
                surfacePressed = c("surface_pressed", base.surfacePressed),
                textDisabled = c("text_disabled", base.textDisabled),
                snowOn = b("snow_on", base.snowOn),
                animEnter = s("anim_enter", base.animEnter, "rise", "fade", "zoom"),
                bgImage = safeFileName(m["bg_image"]) ?: base.bgImage,
                bgBlur = i("bg_blur", base.bgBlur, 0, 24),
                bgFit = s("bg_fit", base.bgFit, "crop", "fit", "stretch"),
                bgParallax = b("bg_parallax", base.bgParallax),
                gradDir = s("grad_dir", base.gradDir, "v", "h", "d", "r"),
                bgFollowAccent = b("bg_follow_accent", base.bgFollowAccent),
                showTopBar = b("show_top_bar", base.showTopBar),
                showSearch = b("show_search", base.showSearch),
                showAi = b("show_ai", base.showAi),
                showQuick = b("show_quick", base.showQuick),
                showCats = b("show_cats", base.showCats),
                showIntro = b("show_intro", base.showIntro),
                showFooter = b("show_footer", base.showFooter),
                showStory = b("show_story", base.showStory),
                showVideo = b("show_video", base.showVideo),
                iconRadius = i("icon_radius", base.iconRadius, 0, 24),
                iconAlpha = i("icon_alpha", base.iconAlpha, 0, 30),
                rowHeight = i("row_height", base.rowHeight, 48, 96),
                cardGap = i("card_gap", base.cardGap, 4, 28),
                titleSize = i("title_size", base.titleSize, 120, 180),
                subSize = i("sub_size", base.subSize, 100, 150),
                topbarHeight = i("topbar_height", base.topbarHeight, 40, 72),
                topbarTitleSize = i("topbar_title_size", base.topbarTitleSize, 120, 200),
                topbarButtonSize = i("topbar_button_size", base.topbarButtonSize, 28, 52),
                navHeight = i("nav_height", base.navHeight, 56, 88),
                navIconSize = i("nav_icon_size", base.navIconSize, 16, 30),
                navLabelSize = i("nav_label_size", base.navLabelSize, 90, 140),
                scopeMode = s("scope_mode", base.scopeMode, "all", "tabs"),
                scopeTabs = m["scope_tabs"]?.take(32) ?: base.scopeTabs,
                quickCols = i("quick_cols", base.quickCols, 3, 5),
                gridCols = i("grid_cols", base.gridCols, 2, 3),
                cornerStyle = s("corner_style", base.cornerStyle,
                        "round", "pill", "squircle", "flat"),
                cardBorder = i("card_border", base.cardBorder, 0, 3),
                iconShape = s("icon_shape", base.iconShape, "round", "circle", "squircle"),
                iconSize = i("icon_size", base.iconSize, 16, 30),
                topbarAlign = s("topbar_align", base.topbarAlign, "left", "center"),
                pressScale = i("press_scale", base.pressScale, 0, 80),
                animDuration = i("anim_duration", base.animDuration, 100, 600),
                animStagger = i("anim_stagger", base.animStagger, 0, 90),
                bgVignette = i("bg_vignette", base.bgVignette, 0, 100),
                bgNoise = i("bg_noise", base.bgNoise, 0, 30),
                glassEdge = i("glass_edge", base.glassEdge, 0, 100),
                titleFontFile = safeFileName(m["title_font_file"]) ?: base.titleFontFile,
                titleWeight = s("title_weight", base.titleWeight,
                        "inherit", "normal", "medium", "bold"),
                showSub = b("show_sub", base.showSub),
                sectionOrder = (m["section_order"] ?: base.sectionOrder).take(200),
                sectionHidden = (m["section_hidden"] ?: base.sectionHidden).take(200),
                tabAccent0 = c("tab_accent0", base.tabAccent0),
                tabAccent1 = c("tab_accent1", base.tabAccent1),
                tabAccent2 = c("tab_accent2", base.tabAccent2),
                tabAccent3 = c("tab_accent3", base.tabAccent3),
                iconColor = c("icon_color", base.iconColor),
                searchHeight = i("search_height", base.searchHeight, 40, 56),
                badgeFilled = s("badge_filled", base.badgeFilled,
                        "auto", "filled", "outline"),
                cardRadius = i("card_radius", base.cardRadius, 0, 28),
                searchStyle = s("search_style", base.searchStyle, "pill", "round", "flat"),
                dividerStyle = s("divider_style", base.dividerStyle, "line", "dot", "none"),
                sectionBarStyle = s("section_bar_style", base.sectionBarStyle,
                        "bar", "dot", "none"),
                cardIconSide = s("card_icon_side", base.cardIconSide, "left", "right"),
                showArrow = b("show_arrow", base.showArrow),
                showDividers = b("show_dividers", base.showDividers),
                showPanelHeader = b("show_panel_header", base.showPanelHeader),
                quickLabelLines = i("quick_label_lines", base.quickLabelLines, 1, 2),
                cardTitleAlign = s("card_title_align", base.cardTitleAlign, "left", "center"),
                panelGap = i("panel_gap", base.panelGap, 4, 24),
                topbarFade = i("topbar_fade", base.topbarFade, 0, 100),
                categoryCols = i("category_cols", base.categoryCols, 1, 2),
                glassQuality = s("glass_quality", base.glassQuality, "auto", "full", "lite"),
                glassChroma = b("glass_chroma", base.glassChroma),
                glassShadow = i("glass_shadow", base.glassShadow, 0, 100),
                panelTint = c("panel_tint", base.panelTint),
                panelTintAlpha = i("panel_tint_alpha", base.panelTintAlpha, 0, 30),
                flowPeak = i("flow_peak", base.flowPeak, 0, 150),
                gyroStrength = i("gyro_strength", base.gyroStrength, 0, 150),
                pressDim = i("press_dim", base.pressDim, 50, 100),
                animEasing = s("anim_easing", base.animEasing,
                        "standard", "decel", "spring"),
                vignetteRadius = i("vignette_radius", base.vignetteRadius, 60, 160),
                noiseScale = i("noise_scale", base.noiseScale, 1, 4),
                imageMaxPx = i("image_max_px", base.imageMaxPx, 1280, 2560),
                snowDensity = i("snow_density", base.snowDensity, 0, 200),
                snowWind = i("snow_wind", base.snowWind, 0, 100),
                snowBloom = i("snow_bloom", base.snowBloom, 0, 150),
                snowPhysics = i("snow_physics", base.snowPhysics, 0, 200),
                snowPile = b("snow_pile", base.snowPile),
                snowGust = b("snow_gust", base.snowGust),
                snowEave = i("snow_eave", base.snowEave, 0, 200),
                snowSparkle = i("snow_sparkle", base.snowSparkle, 0, 200),
                snowMelt = i("snow_melt", base.snowMelt, 0, 200),
                snowPileAlpha = i("snow_pile_alpha", base.snowPileAlpha, 60, 100),
                snowCoverCards = b("snow_cover_cards", base.snowCoverCards),
                cardMinHeight = i("card_min_height", base.cardMinHeight, 88, 160),
                cardPress = i("card_press", base.cardPress, 0, 20),
                dividerInset = i("divider_inset", base.dividerInset, 0, 96),
                cardSubLines = i("card_sub_lines", base.cardSubLines, 1, 2),
                cardArrowSize = i("card_arrow_size", base.cardArrowSize, 8, 16),
                cardArrowAlpha = i("card_arrow_alpha", base.cardArrowAlpha, 20, 60),
                badgeScale = i("badge_scale", base.badgeScale, 80, 130),
                navIndicator = s("nav_indicator", base.navIndicator,
                        "glass", "dot", "underline", "none"),
                navDim = i("nav_dim", base.navDim, 30, 100),
                navHairline = b("nav_hairline", base.navHairline),
                navGlassBlur = i("nav_glass_blur", base.navGlassBlur, 0, 16),
                navGlassLens = i("nav_glass_lens", base.navGlassLens, 0, 48),
                topbarActions = s("topbar_actions", base.topbarActions,
                        "more", "search", "both", "none"),
                topbarBgAlpha = i("topbar_bg_alpha", base.topbarBgAlpha, 40, 100),
                searchIcon = b("search_icon", base.searchIcon),
                searchHint = m["search_hint"]?.take(24) ?: base.searchHint,
                contentWidth = s("content_width", base.contentWidth, "full", "720", "840"),
                listTopGap = i("list_top_gap", base.listTopGap, 0, 32),
                bgZoom = i("bg_zoom", base.bgZoom, 100, 150),
                animTransition = b("anim_transition", base.animTransition),
                animTransitionMs = i("anim_transition_ms", base.animTransitionMs, 200, 600),
                rollThreshold = i("roll_threshold", base.rollThreshold, 200, 800),
                rollDistance = i("roll_distance", base.rollDistance, 8, 40),
                rollScale = i("roll_scale", base.rollScale, 0, 60),
                scrollParallax = i("scroll_parallax", base.scrollParallax, 0, 100),
                pressHighlight = b("press_highlight", base.pressHighlight),
                enterOvershoot = i("enter_overshoot", base.enterOvershoot, 0, 100),
                ambientFps = if (m["ambient_fps"]?.trim() == "30") 30 else 60,
                categoryFloat = b("category_float", base.categoryFloat),
                enterRowStagger = i("enter_row_stagger", base.enterRowStagger, 0, 80),
        )
    }

    /**
     * 玻璃色调 → ARGB（0 = 中性）。
     *
     * <p>放在这里而不是 MainActivity 里拼：冷/暖两支色只有一份定义，
     * 否则 Compose 侧（[MwTokens.glassTintColor]）与原生侧迟早漂移成两种蓝。
     */
    @JvmStatic
    fun glassTintArgb(t: MwTheme): Int = when (t.glassTint) {
        "cool" -> 0xFF9EC8FF.toInt()
        "warm" -> 0xFFFFD9A8.toInt()
        else -> 0
    }

    /**
     * 主题码：`MWSKIN2-<base64url(Deflate(JSON))>-<crc32>`。只导出当前值，不含图片/音频。
     *
     * <p>为什么不再用 MWSKIN1 的明文 base64：主题字段已经 120+，原始 JSON 约 4KB，
     * base64 后超过二维码 M 级纠错的上限（2.3KB），分享图会直接生成失败。
     * Deflate 对「重复键名 + 大量短值」压缩率很高，典型 800~1200 字节，二维码放得下。
     * 导入端同时认 MWSKIN1（旧码）与 MWSKIN2。
     */
    fun exportCode(theme: MwTheme): String {
        val json = JSONObject(theme.toMap()).toString()
        val bytes = json.toByteArray(Charsets.UTF_8)
        val packed = try {
            deflate(bytes)
        } catch (t: Throwable) {
            bytes
        }
        val b64 = Base64.getUrlEncoder().withoutPadding().encodeToString(packed)
        val crc = CRC32().apply { update(bytes) }.value
        return CODE_PREFIX2 + b64 + "-" + java.lang.Long.toHexString(crc)
    }

    private fun deflate(src: ByteArray): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        java.util.zip.DeflaterOutputStream(out).use { it.write(src) }
        return out.toByteArray()
    }

    private fun inflate(src: ByteArray): ByteArray {
        return java.util.zip.InflaterInputStream(src.inputStream()).use { it.readBytes() }
    }

    /** 导入结果：theme 非空即成功；失败时 reason 说明卡在哪一步，界面上直接显示。 */
    data class ImportResult(val theme: MwTheme?, val reason: String)

    /** 导入失败返回 null；坏 base64、CRC 不符、未知键都不接受。 */
    fun importCode(code: String): MwTheme? = importCodeEx(code).theme

    /**
     * 宽松导入：微信 / QQ 转发时码前后会带说明文字、换行、零宽字符，甚至整段话，
     * 这里一律先在全文中定位 `MWSKIN1-`，再只取紧随其后的合法字符（base64url + 校验段）。
     *
     * <p>以前的写法是 `trim()` 后 `startsWith`，只要多一句「用导入码粘贴这段」就直接判无效；
     * 另外把 CRC 之后的所有内容都塞进 `parseLong`，粘贴时末尾多一个句号也失败 —— 两个坑都在这里修掉。
     */
    fun importCodeEx(raw: String?): ImportResult {
        if (raw == null || raw.isBlank()) {
            return ImportResult(null, "内容是空的")
        }
        val cleaned = raw.replace("\u200B", "").replace("\uFEFF", "").replace('\u00A0', ' ')
        // 两种前缀都认：MWSKIN2 是压缩码（新），MWSKIN1 是旧码。
        val at2 = cleaned.indexOf(CODE_PREFIX2, ignoreCase = true)
        val at1 = cleaned.indexOf(CODE_PREFIX, ignoreCase = true)
        val v2 = at2 >= 0 && (at1 < 0 || at2 <= at1)
        val at = if (v2) at2 else at1
        if (at < 0) {
            return ImportResult(null, "没找到 MWSKIN1- / MWSKIN2- 开头的主题码")
        }
        val prefix = if (v2) CODE_PREFIX2 else CODE_PREFIX
        val rest = cleaned.substring(at + prefix.length)
        val body = Regex("^[A-Za-z0-9_\\-]+").find(rest)?.value
        if (body.isNullOrEmpty()) {
            return ImportResult(null, "主题码正文是空的")
        }
        val cut = body.lastIndexOf('-')
        if (cut <= 0) {
            return ImportResult(null, "缺校验段，主题码可能被截断了")
        }
        val decoded = try {
            Base64.getUrlDecoder().decode(body.substring(0, cut))
        } catch (t: Throwable) {
            return ImportResult(null, "正文不是合法的 base64")
        }
        val bytes = if (v2) {
            try {
                inflate(decoded)
            } catch (t: Throwable) {
                return ImportResult(null, "压缩内容损坏")
            }
        } else {
            decoded
        }
        val want = try {
            java.lang.Long.parseLong(body.substring(cut + 1), 16)
        } catch (t: Throwable) {
            return ImportResult(null, "校验段损坏")
        }
        val crc = CRC32().apply { update(bytes) }.value
        if (crc != want) {
            return ImportResult(null, "校验不通过（多半是复制时被截断或改了字符）")
        }
        return try {
            val o = JSONObject(String(bytes, Charsets.UTF_8))
            val map = HashMap<String, String>()
            val keys = o.keys()
            var hit = 0
            while (keys.hasNext()) {
                val k = keys.next()
                if (KNOWN_KEYS.contains(k)) {
                    map[k] = o.optString(k, "")
                    hit++
                }
            }
            if (hit == 0) {
                ImportResult(null, "里面没有可识别的主题字段")
            } else {
                ImportResult(applyMap(factory(), map), "")
            }
        } catch (t: Throwable) {
            ImportResult(null, "主题内容解析失败")
        }
    }

    @JvmStatic
    fun version(ctx: Context): Int = sp(ctx).getInt(KEY_VERSION, 0)

    /** 主题变了，通知界面重算。Java 侧可直接 MwSkin.bump(ctx)。 */
    @JvmStatic
    fun bump(ctx: Context) {
        sp(ctx).edit().putInt(KEY_VERSION, version(ctx) + 1).apply()
        dirty = true
    }

    /** 首页 onResume 只消费一次，避免每次回前台都重建。 */
    @JvmStatic
    fun consumeDirty(): Boolean {
        val d = dirty
        dirty = false
        return d
    }

    /** 字体文件名只留安全字符；非法返回空串（= 清除），null 表示沿用原值。 */
    private fun safeFileName(raw: String?): String? {
        if (raw == null) {
            return null
        }
        return MwFonts.safeName(raw)
    }

    private fun parseColor(raw: String?): Int? {        if (raw == null) {
            return null
        }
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
            if (s.length == 6) (0xFF000000L or v).toInt() else v.toInt()
        } catch (t: Throwable) {
            null
        }
    }

    /**
     * 合法键 = [MwTheme] 的全部字段。
     *
     * <p>以前这里是一份手写清单：每次加新参数忘了补，导出的主题码再导入时
     * 新参数就被静默丢掉（用户看到"分享码导进来少了一半设置"）。改成从
     * [MwTheme.toMap] 直接取，永远跟字段同步，不会再漏。
     */
    private val KNOWN_KEYS: Set<String>
        get() = MwTheme().toMap().keys

    /** 页签独立强调色：0 = 跟随主题。越界索引返回 0。 */
    @JvmStatic
    fun tabAccent(t: MwTheme, index: Int): Int = when (index) {
        0 -> t.tabAccent0
        1 -> t.tabAccent1
        2 -> t.tabAccent2
        3 -> t.tabAccent3
        else -> 0
    }
}

/** 渲染层从这里取当前主题；没有 Provider 时回出厂，预览/单测不会崩。 */
val LocalMwSkin = staticCompositionLocalOf { MwSkin.factory() }
