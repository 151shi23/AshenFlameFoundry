package com.mineways.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Foundation
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Texture
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shadow as TextShadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import android.content.Context
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.components.LiquidMenuButton
import com.kyant.backdrop.catalog.utils.InteractiveHighlight
import com.kyant.backdrop.catalog.components.LiquidTitleChip
import com.kyant.backdrop.catalog.components.LiquidTopBar
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.drawPlainBackdrop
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
import com.kyant.shapes.RoundedRectangle
import com.mineways.AiPolicy
import com.mineways.AiTools
import com.mineways.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/**
 * 首页与其它三个页签。
 *
 * 版式与 backdrop 层级照 liquid-glass 技能的 **完整应用框架**
 * （`templates/glass-app-framework.kt`）：
 *
 * ```
 * 真实照片（layerBackdrop → sceneBd）
 *   └─ 页面内容（layerBackdrop → contentBd）
 *        └─ combinedBackdrop(sceneBd, contentBd) → 顶栏 / 搜索条
 * ```
 *
 * 为什么上一版"不是真玻璃"：玻璃背后是自己画的渐变 + 点阵，没有真实画面可折。现在背后
 * 是一张真实的星空雪山照片 —— 星星、山脊、银河的颗粒就是折射的显影剂；顶栏和搜索条再用
 * combinedBackdrop，把**正在滚动的列表内容**也折进去，内容从玻璃下面穿过去时边缘会真的弯。
 *
 * 反 AI 味：删掉四团彩色光斑、糖果色图标底托、3D 方块插画、"精选"大卡。图标统一白色，
 * 颜色交给照片；版式回到"顶栏 + 搜索 + 分组列表"。
 *
 * 性能：一屏 6~9 个玻璃层；列表行不是玻璃；照片只画一次。BALANCED/FLAT 不做 contentBd
 * 捕获（那是一层全屏录制），顶栏只折射照片。
 */
/** 统一文案覆盖（主界面页面作用域）：Compose 侧静态文案走这里，与 View 侧共用 MwStrings 规则。 */
internal fun mwText(ctx: Context, s: String): String =
        com.mineways.plugin.MwStrings.tPage(ctx, "MainActivity", s)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MwHomeScreen(
        host: MwUiHost,
        index: Int,
        spec: MwTokens.Spec,
        meta: MwTabMeta,
        blocks: List<MwBlock>,
        query: String,
        onQuery: (String) -> Unit,
        rail: Int,
        onRail: (Int) -> Unit,
        bottomPad: Dp,
        onCell: (MwCell) -> Unit,
        onAsk: (MwCell) -> Unit,
) {
    val context = LocalContext.current
    val tier = rememberMwTier(context)
    val tilt = rememberMwTilt(spec.motion)
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val navDp by MwInsets.bottomNavDp
    val navPad = if (navDp > 0) navDp.dp else bottomPad
    // 云端背景图版本：BG 落地/删除后 recreateUi 重建界面，这里只在版本变化时重新解码
    val photoVer = remember { com.mineways.cloud.CloudAssets.backgroundVersion() }
    // 展示栏视频（VIDEO add，云控下发）；序号顺延一位给 quick 之后的入场
    val uiVideos = remember { com.mineways.cloud.CloudCatalog.uiVideos() }
    // 入场只播一次：滚回来重组的 item 不再重播（否则就成了"每次滚动都动画"）
    val played = remember { HashSet<Int>() }
    // 顶栏搜索按钮：点一下把焦点塞进搜索框（主题 topbar_actions 含 search 时才有这个按钮）
    val searchFocus = remember { FocusRequester() }

    // 三个点 → 液态玻璃水波纹 + AI 输入悬浮框。
    // 云控 ui_ai=0 时退回「关于」页（那条路以前断在 MainActivity.run 的 default 分支，已补）。
    val aiGate = remember { com.mineways.cloud.CloudCatalog.gate() }
    // 放行 = 白名单 / 特定机型 / 特定系统 任一命中；环境按人群算（白名单可单独走 dev）
    val aiAccess = remember(aiGate) {
        com.mineways.AiAccess.refreshAndAllowed(context) to com.mineways.ApiEnv.isDev()
    }
    val aiEnabled = aiAccess.first
    /** 云控 ui_show_ai=0 时，入口、面板、长按问 AI 一起消失（不是只藏按钮）。 */
    val aiVisible = aiEnabled && spec.showAi
    val aiDev = aiAccess.second
    val aiRipple = remember(aiGate) { aiGate.flag("ui_ai_ripple", "") != "0" }
    val aiHint = remember(aiGate) {
        aiGate.flag("ui_ai_hint", "").ifBlank { "问我任何问题，比如：帮我找一个转换工具…" }
    }
    // 会话状态全站共享（首页与各功能页同一条上下文、同一份 chat.json）
    val aiChat = MwAi.chat
    // 全局开关：MainActivity 的返回键要靠它先收面板（而不是直接切页/退出）
    var aiOpen by MwAiBus.open
    // 后台更新检查状态：有可用新版本时在顶栏显示不透明蓝色「更新」按钮
    val hasUpdate by MwUpdateBus.available
    // 面板展开时把底部导航栏藏掉 —— 它是后加进 FrameLayout 的，会压住全屏输入条
    LaunchedEffect(aiOpen, aiVisible) {
        if (!aiVisible) aiOpen = false
        if (aiVisible) {
            host.run(MwUiHost.ACTION_AI_OPEN, null, if (aiOpen) "1" else "0")
        }
    }
    /**
     * 长按卡片「问 AI」是否生效：人群放行 + 云控 `ai_entries_off` 没点名 card。
     * 关掉时长按就是没有这个手势（不是画了个按钮再禁用）。
     */
    val askCell: (MwCell) -> Unit =
            if (aiVisible && AiPolicy.entryAllowed(AiTools.FLAGS, AiPolicy.E_CARD)) {
                onAsk
            } else {
                {}
            }
    /** 搜索没搜到时的「问 AI」兜底（`ai_entries_off=search` 可关）。 */
    val askSearch: (() -> Unit)? =
            if (aiVisible && AiPolicy.entryAllowed(AiTools.FLAGS, AiPolicy.E_SEARCH)) {
                {
                    MwAiBus.prefill.value = if (query.isBlank()) {
                        "帮我从这些功能里挑：我还说不清要哪一个"
                    } else {
                        "首页里搜不到「$query」，有没有能实现这个目的的功能？"
                    }
                    aiOpen = true
                }
            } else {
                null
            }

    val shown = remember(blocks, query) { filterBlocks(blocks, query) }
    val allCells = remember(blocks) { blocks.flatMap { it.cells } }
    val shownCells = remember(shown) { shown.flatMap { it.cells } }

    val quick = remember(allCells) {
        val out = ArrayList<MwCell>()
        val seen = HashSet<String>()
        for (c in allCells) {
            if (c.iconRes == 0 || !seen.add(c.title)) {
                continue
            }
            out.add(c)
            if (out.size >= 8) {
                break
            }
        }
        out
    }

    // 默认不挂说明条：只有云端专门下发了 ui_desc_intro 才显示，避免首页一进来就是一段解释。
    val showIntro = spec.showIntro && spec.descVisible && spec.descIntro.isNotBlank()
    val showVideo = uiVideos.isNotEmpty() && spec.showVideo
    val showQuick = query.isBlank() && quick.isNotEmpty() && spec.showQuick
    val showCats = query.isBlank() && meta.categories.size > 1 && spec.showCats
    /*
     * 故事墙横幅：内容在仓库根目录 story.txt，入口由云控按
     * 机型 / 系统版本 / 本地已安装包 / 登录账号 共同决定（见 StoryGate）。
     * 搜索态不显示，免得和搜索结果抢位置。
     */
    val storyShown = remember(query, spec.showStory) {
        query.isBlank() && spec.showStory && com.mineways.StoryGate.allowed(context)
    }
    // 配了 story_pkg 但 Android 11+ 读不到应用列表时，弹一次说明。
    // 注意：QUERY_ALL_PACKAGES 是普通权限，申请不了，这里只是把情况说清楚。
    LaunchedEffect(Unit) {
        (context as? android.app.Activity)?.let {
            com.mineways.StoryGate.maybeAskPackageAccess(it)
        }
    }
    // 工具区之前有几个 item：intro + 视频 + 故事墙 + 快捷 + 分类
    val toolsIndex = (if (showIntro) 1 else 0) + (if (showVideo) 1 else 0) +
            (if (storyShown) 1 else 0) + (if (showQuick) 1 else 0) + (if (showCats) 1 else 0)
    // 区块顺序：主题包 / 插件布局可重排（section_order），未列出的按出厂顺序补在后面；显隐由 spec 决定。
    val sectionOrder = remember(
            spec.theme.sectionOrder, spec.showIntro, spec.showStory, spec.showVideo, spec.showQuick,
            spec.showCats, spec.showEmpty, spec.showFooter) {
        com.mineways.ui.skin.MwLayout.orderFor(spec.theme.sectionOrder).filter { s ->
            when (s) {
                com.mineways.ui.skin.MwSection.INTRO -> spec.showIntro
                com.mineways.ui.skin.MwSection.STORY -> spec.showStory
                com.mineways.ui.skin.MwSection.VIDEO -> spec.showVideo
                com.mineways.ui.skin.MwSection.QUICK -> spec.showQuick
                com.mineways.ui.skin.MwSection.CATS -> spec.showCats
                com.mineways.ui.skin.MwSection.TOOLS -> spec.showEmpty
                com.mineways.ui.skin.MwSection.FOOTER -> spec.showFooter
            }
        }
    }

    val sceneBd = rememberLayerBackdrop()
    // 顶栏 / 搜索条直接用静态场景背板（sceneBd）。
    // 以前 HIGH 档给整条 LazyColumn 套 layerBackdrop(contentBd) + combinedBackdrop(sceneBd, contentBd)：
    // 滚动时每一帧都要重录整屏列表、再和场景混合给顶栏做 blur/lens —— 这是首页滑动「特别卡」的大头。
    // 场景背板（照片/渐变）不再随滚动或传感器逐帧变化，各玻璃面板只采样一张静态图，
    // 液态玻璃的 vibrancy / blur / lens / 高光 / 内阴影全部保留不变。
    val chromeBd = sceneBd
    val contentModifier = Modifier

    val theme = spec.theme
    // 组件样式钩子：remove=true 时顶栏/搜索框整块不占位（与组件内部早退保持一致）
    val showTopBarEff = spec.showTopBar && !pluginStyle("home.topbar").psRemove()
    val showSearchEff = spec.showSearch && !pluginStyle("home.search").psRemove()
    val bgMode = theme.bgMode
    val isDark = MwTokens.syncComposeTheme()
    // 浅色默认底色才铺日光场景；用户/主题把 bg/bgTop 改成别的颜色时走纯色/渐变分支，
    // 不能再用写死的浅色渐变盖住主题色（以前浅色背景写死、主题改 bg 不生效）。
    val defaultLightBg = theme.bg == 0xFFF2F5FA.toInt() && theme.bgTop == 0xFFEAF0F8.toInt()
    val useLightBackdrop = !isDark && theme.bgImage.isEmpty() && bgMode == "auto" &&
            (spec.festival || defaultLightBg)
    val isPhoto = bgMode == "image" || (bgMode == "auto" && spec.flow && isDark)
    val gyroLight = useLightBackdrop && theme.bgParallax && spec.flow
    val gyroPhoto = isPhoto && theme.bgParallax
    // 背景三档（照片 / 纯色 / 渐变 / 本地图）的绘制统一走这里；
    // 浅色默认模式铺日光柔和渐变与柔色光斑，让液态玻璃透镜能真正折射色彩。
    Box(Modifier.fillMaxSize().background(Color(theme.bg))) {
        Box(Modifier.fillMaxSize().layerBackdrop(sceneBd)) {
            if (useLightBackdrop) {
                MwLightSceneBackdrop(spec, photoVer, context)
            } else if (isPhoto) {
                // 背景照片不再挂滚动视差：每帧平移会让 sceneBd 重录、所有玻璃跟着重采样，
                // 观感只是背景慢了 3.6%，代价却是整屏掉帧，直接去掉。
                MwBackdropImage(theme, tier, context, photoVer, Modifier.fillMaxSize())
                // 深色用暗幕保对比；浅色自定义照片用轻薄雾面保字色清晰
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                        if (isDark) listOf(
                                Color.Black.copy(alpha = 0.35f),
                                Color.Black.copy(alpha = 0.10f),
                                Color.Black.copy(alpha = 0.45f))
                        else listOf(
                                Color(0xFFF2F6FC).copy(alpha = 0.62f),
                                Color(0xFFF7FAFF).copy(alpha = 0.46f),
                                Color(0xFFEAF0FA).copy(alpha = 0.68f)))))
                if (spec.festival) {
                    if (newYearSpring) {
                        SpringVeil(
                                com.mineways.newyear.FestivalTheme.washPercent(),
                                spec.motion,
                                Modifier.fillMaxSize(),
                                parallax = {
                                    (listState.firstVisibleItemIndex * 600f
                                            + listState.firstVisibleItemScrollOffset).toFloat()
                                })
                    } else {
                        NewYearWarmVeil(
                                com.mineways.newyear.FestivalTheme.washPercent(),
                                spec.motion,
                                Modifier.fillMaxSize(),
                                parallax = {
                                    (listState.firstVisibleItemIndex * 600f
                                            + listState.firstVisibleItemScrollOffset).toFloat()
                                })
                    }
                }
            } else {
                Box(Modifier.fillMaxSize().background(
                        MwBackgroundBrush(theme, spec.accent, theme.bgFollowAccent)))
                if (spec.festival) {
                    if (newYearSpring) {
                        SpringVeil(
                                (com.mineways.newyear.FestivalTheme.washPercent() * 0.7f).toInt(),
                                spec.motion,
                                Modifier.fillMaxSize(),
                                parallax = {
                                    (listState.firstVisibleItemIndex * 600f
                                            + listState.firstVisibleItemScrollOffset).toFloat()
                                })
                    } else {
                        NewYearWarmVeil(
                                (com.mineways.newyear.FestivalTheme.washPercent() * 0.7f).toInt(),
                                spec.motion,
                                Modifier.fillMaxSize(),
                                parallax = {
                                    (listState.firstVisibleItemIndex * 600f
                                            + listState.firstVisibleItemScrollOffset).toFloat()
                                })
                    }
                }
            }
            // 新春态：多点梅枝环境层（上方左右两枝 + 两侧中段 + 底部两角，共 4~5 枝；纯 Canvas 无指针声明，触摸穿透）
            if (spec.festival && query.isBlank() && MwFestival.version >= 0) {
                NewYearAmbientPlum(
                        spring = newYearSpring,
                        motion = spec.motion,
                        navPad = navPad,
                        modifier = Modifier.fillMaxSize())
            }
            // 新春态：背景撒金（静态金点 + 极慢明暗）
            if (spec.festival && tier != MwTier.FLAT) {
                NewYearGoldDust(Modifier.fillMaxSize())
            }
        }
        // 陀螺仪高光挪到场景背板之外：加速度计 50Hz 更新只动这一层，
        // 不再让 sceneBd 每 20ms 重录一次（那会让所有玻璃面板跟着每秒重采样 50 次）。
        if (gyroLight || gyroPhoto) {
            MwGyroGlow(tilt, spec.motion)
        }

        // ② 落梅 / 金屑：取代原先的物理雪堆（雪堆是独立 Window + 高度场，会压在卡片与文字上）。
        //    现在是背景层 Canvas，慢、淡、不碰触摸；ui_motion=0 或 petal=0 整层不画。
        //    位置在内容层之前（背景），所以不会盖住任何文字。
        if (spec.festival && spec.theme.snowOn && tier != MwTier.FLAT) {
            NewYearPetals(
                    com.mineways.newyear.FestivalTheme.petalCount(),
                    spec.motion,
                    Modifier.fillMaxSize())
        }
        // ②b 顶沿金线（带一道 12s 掠光）
        //    宫灯不挂首页：顶栏是通宽玻璃胶囊，挂上沿会被吃掉或压住标题；灯挂到开场与祝福弹窗。
        if (spec.festival && query.isBlank()) {
            if (newYearSpring) {
                // 春节：两道金线 + 等距金点（灯会门楼描金）
                SpringTopTrim(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(10.dp),
                        alpha = 0.5f)
            } else {
                NewYearTopHairline(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(2.dp))
            }
        }
        // ②c 春节专属：右上角垂下一串鞭炮 + 中部右侧一枚斗方「福」（不挡内容；搜索态不挂）
        if (spec.festival && query.isBlank()) {
            if (newYearSpring) {
                SpringFirecrackers(
                        Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 10.dp)
                                .size(56.dp, 104.dp),
                        length = 92.dp, alpha = 0.85f)
            }
        }

        // ③ 内容层：从顶栏下面滚过去
        // 关掉安卓 12+ 的 overscroll stretch：玻璃层叠在内容上时，
        // 系统的拉伸动画会把整页（连同背板）拉成一大团，观感极差
        @OptIn(ExperimentalFoundationApi::class)
        CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        // 内容最大宽度（平板 / 折叠屏 / 横屏）：超出的宽度左右均分，卡片池居中，不拉成一条长条。
        val maxContent = MwTokens.contentWidth
        val screenW = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
        val sidePad = if (maxContent != null && screenW > maxContent) {
            (screenW - maxContent) / 2
        } else {
            0.dp
        }
        LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize()
                        .then(contentModifier),
                contentPadding = PaddingValues(start = MwTokens.gutter + sidePad,
                        end = MwTokens.gutter + sidePad,
                        top = (when {
                            showTopBarEff && showSearchEff -> 136.dp
                            showTopBarEff -> 80.dp
                            showSearchEff -> 72.dp
                            else -> 24.dp
                        }) + MwTokens.listTopGap,
                        bottom = navPad + 24.dp),
        ) {
            for (section in sectionOrder) {
                when (section) {
                    com.mineways.ui.skin.MwSection.INTRO -> if (showIntro) {
                        item(key = "intro") {
                            Column(Modifier.then(rememberMwEnter(
                                    section.animOrder, spec.motion, played,
                                    spec.theme.motionScale))) {
                                MwGlassPanel(sceneBd, spec, tier, Modifier.fillMaxWidth(),
                                        quality = MwGlassQuality.LITE, radius = spec.radius) {
                                    Row(Modifier.fillMaxWidth().padding(
                                            horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(Modifier.size(8.dp).clip(Capsule(RoundedCornerStyle.Continuous))
                                                .background(spec.accent.copy(alpha = 0.9f)))
                                        BasicText(
                                                spec.descIntro.ifEmpty {
                                                    meta.hint.ifEmpty { meta.stats }
                                                },
                                                style = MwType.body.copy(fontSize = 12.5.sp,
                                                        color = MwTokens.ink.copy(alpha = 0.78f)),
                                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                            }
                        }
                    }
                    com.mineways.ui.skin.MwSection.STORY -> if (storyShown) {
                        item(key = "story") {
                            Column(Modifier.then(rememberMwEnter(
                                    section.animOrder, spec.motion, played,
                                    spec.theme.motionScale))) {
                                MwStoryBanner(spec, tier, sceneBd) {
                                    // 走统一的一镜到底入口：目标页 MwChrome 会挂同名共享元素。
                                    val story = android.content.Intent(
                                            context, com.mineways.StoryWallActivity::class.java)
                                    val act = context as? android.app.Activity
                                    if (act == null || !MwSharedView.start(act, story, 18f)) {
                                        context.startActivity(story)
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                            }
                        }
                    }
                    com.mineways.ui.skin.MwSection.VIDEO -> if (showVideo) {
                        item(key = "video") {
                            Column(Modifier.then(rememberMwEnter(
                                    section.animOrder, spec.motion, played,
                                    spec.theme.motionScale))) {
                                MwVideoPanel(uiVideos, spec, tier, sceneBd, context)
                                Spacer(Modifier.height(6.dp))
                            }
                        }
                    }
                    com.mineways.ui.skin.MwSection.QUICK -> if (showQuick) {
                        item(key = "quick") {
                            Column(Modifier.then(rememberMwEnter(
                                    section.animOrder, spec.motion, played,
                                    spec.theme.motionScale))) {
                                MwQuickPanel(quick, spec, tier, sceneBd, onCell, askCell,
                                        title = "", trailing = null, onTrailing = null,
                                        accent = spec.accent,
                                        quickStyle = spec.theme.quickStyle)
                            }
                        }
                    }
                    com.mineways.ui.skin.MwSection.CATS -> if (showCats) {
                        // 分类栏可吸附到顶栏下方（theme category_float）；默认仍是普通 item。
                        val catsContent: @Composable () -> Unit = {
                            Column(Modifier.then(rememberMwEnter(
                                    section.animOrder, spec.motion, played,
                                    spec.theme.motionScale))) {
                                MwCategoryPanel(meta.categories, rail, spec, tier, sceneBd,
                                        onSelect = { i ->
                                            onRail(i)
                                            scope.launch {
                                                listState.animateScrollToItem(toolsIndex)
                                            }
                                        },
                                        title = "", accent = spec.accent)
                            }
                        }
                        item(key = "cats") {
                            // 分类栏「浮动感」：滚动时轻微下压 + 收缩，仍留在列表流里，
                            // 不用 stickyHeader（当前 Compose 版本的 API 不稳定，且会压住悬浮顶栏）。
                            Box(Modifier.then(if (MwTokens.categoryFloat) {
                                Modifier.mwCategoryFloat(listState)
                            } else {
                                Modifier
                            })) {
                                catsContent()
                            }
                        }
                    }
                    com.mineways.ui.skin.MwSection.TOOLS -> {
                        item(key = "slot-home-header") {
                            PluginSlotList(host, spec, "home", "home.header")
                        }
                        item(key = "tools-title") {
                            Column(Modifier.then(rememberMwEnter(
                                    section.animOrder, spec.motion, played,
                                    spec.theme.motionScale))) {
                                MwGlassPanel(sceneBd, spec, tier, Modifier.fillMaxWidth(),
                                        quality = MwGlassQuality.LITE, radius = spec.radius) {
                                    Column(Modifier.fillMaxWidth()) {
                                        MwPanelHeader(
                                                title = when {
                                                    query.isNotBlank() -> mwText(context, "搜索结果")
                                                    rail > 0 && rail < meta.categories.size ->
                                                        meta.categories[rail]
                                                    index == 0 -> mwText(context, "全部工具")
                                                    else -> meta.title
                                                },
                                                subtitle = null,
                                                trailing = if (rail > 0 || query.isNotBlank())
                                                    mwText(context, "清除") else null,
                                                onTrailing = if (rail > 0 || query.isNotBlank()) {
                                                    {
                                                        onRail(0)
                                                        onQuery("")
                                                    }
                                                } else {
                                                    null
                                                },
                                                accent = spec.accent,
                                                // 首页头部那一个面板挂朱红方印（全页唯一一块高饱和红面）
                                                seal = index == 0 && rail == 0 && query.isBlank())
                                    }
                                }
                                Spacer(Modifier.height(MwTokens.panelGap))
                            }
                        }
                        if (shown.isEmpty() && spec.showEmpty) {
                            item(key = "empty") { MwEmptyPanel(query, askSearch) }
                        } else {
                            itemsIndexed(shown,
                                    key = { i, b -> "g" + i + "-" + (b.title ?: "") }) { i, block ->
                                // 只有前 3 组做入场：后面的组是滚出来的，做了就成每次滚动都重播
                                val enter = if (i < 3) {
                                    // 10+i：避开 STORY=5 / FOOTER=6 的 played 键，否则那两组永远不播
                                    rememberMwEnter(10 + i, spec.motion, played,
                                    spec.theme.motionScale)
                                } else {
                                    Modifier
                                }
                                Column(Modifier
                                        .animateItem(
                                                placementSpec =
                                                    androidx.compose.animation.core.spring(
                                                            dampingRatio = MwTokens.enterDamping
                                                                    .coerceIn(0.6f, 1f),
                                                            stiffness = 380f /
                                                                    (spec.theme.motionScale
                                                                            .coerceIn(50, 150) / 100f)))
                                        .then(enter)) {
                                    MwGroupPanel(block, spec, tier, sceneBd, onCell, askCell)
                                    Spacer(Modifier.height(MwTokens.cardGap.dp))
                                }
                            }
                        }
                    }
                    com.mineways.ui.skin.MwSection.FOOTER -> {
                        item(key = "slot-home-footer") {
                            PluginSlotList(host, spec, "home", "home.footer")
                        }
                        if (spec.showFooter && spec.descVisible && spec.descFooter.isNotBlank()) {
                            item(key = "footer") {
                                Spacer(Modifier.height(4.dp))
                                MwGlassPanel(sceneBd, spec, tier, Modifier.fillMaxWidth(),
                                        quality = MwGlassQuality.LITE, radius = spec.radius) {
                                    BasicText(spec.descFooter.ifEmpty {
                                        "共 ${shownCells.size} 项 · 云端配置在启动时自动同步"
                                    },
                                            style = MwType.caption.copy(
                                                    textAlign = TextAlign.Center,
                                                    color = MwTokens.ink.copy(alpha = 0.6f)),
                                            modifier = Modifier.fillMaxWidth().padding(
                                                    horizontal = 16.dp, vertical = 12.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // ③ 悬浮玻璃顶栏 + 搜索：折射照片与滚动内容。
        //    滚动时顶栏上移、缩小、淡出，给内容让出阅读空间；读 state 在 draw 阶段，不重组。
        if (showTopBarEff || showSearchEff) {
            Column(Modifier.align(Alignment.TopCenter).fillMaxWidth()
                    .mwScrollHeader(listState, spec.motion)
                    .padding(horizontal = MwTokens.gutter, vertical = 12.dp)) {
                if (showTopBarEff) {
                    MwTopBar(
                            title = meta.heroTitle ?: (if (index == 0) "工具箱" else meta.title),
                            spec = spec, tier = tier, bd = chromeBd,
                            actionIcon = Icons.Rounded.MoreHoriz,
                            onAction = {
                                if (aiVisible) {
                                    aiOpen = true
                                } else {
                                    host.run(MwUiHost.ACTION_ABOUT, null, null)
                                }
                            },
                            onSearch = if (showSearchEff) {
                                { try { searchFocus.requestFocus() } catch (t: Throwable) { } }
                            } else {
                                null
                            },
                            showUpdate = hasUpdate,
                            onUpdate = { host.run(MwUiHost.ACTION_UPDATE, null, null) })
                }
                if (showTopBarEff && showSearchEff) {
                    Spacer(Modifier.height(MwTokens.panelGap))
                }
                if (showSearchEff) {
                    MwSearchField(query, onQuery,
                            MwTokens.searchHint.ifEmpty {
                                meta.searchHint.ifEmpty { "搜索功能、站点、分类" }
                            },
                            spec, tier, chromeBd, searchFocus)
                }
            }
        }

        // ③b 顶部梅枝层：从屏幕上沿两角垂下（画在界面之上、AI 之下）。
        //     纯 Canvas、不声明任何指针事件 —— 触摸天然穿透到顶栏 / 搜索框 / 卡片。
        if (spec.festival && query.isBlank() && MwFestival.version >= 0) {
            NewYearPlumCrown(
                    spring = newYearSpring,
                    motion = spec.motion,
                    modifier = Modifier.fillMaxSize())
        }

        // ④ AI 入口：暗场 + 液态玻璃水波纹 + 悬浮输入框（画在最上层，压住顶栏与列表）
        if (aiVisible) {
            MwAiOverlay(
                    visible = aiOpen,
                    onDismiss = { aiOpen = false },
                    backdrop = chromeBd,
                    spec = spec,
                    tier = tier,
                    hint = aiHint,
                    ripple = aiRipple && spec.motion,
                    dev = aiDev,
                    chat = aiChat)
        }
    }
}

/**
 * 顶栏：三种形态，确保云控开关都真的生效。
 *  · 玻璃开 + 动效开：技能的 LiquidTopBar + LiquidTitleChip（+ LiquidMenuButton）
 *  · 玻璃开 + ui_motion=0：静态玻璃胶囊，不做按压缩放
 *  · ui_glass=0 或 FLAT 档：半透明暗底胶囊 + 1px 描边
 */
@Composable
internal fun MwTopBar(
        title: String,
        spec: MwTokens.Spec,
        tier: MwTier,
        bd: Backdrop,
        actionIcon: ImageVector,
        onAction: () -> Unit,
        /** 顶栏搜索按钮；主题 topbar_actions 含 search 时才用得到。 */
        onSearch: (() -> Unit)? = null,
        /** 后台检出新版本时显示不透明蓝色「更新」按钮。 */
        showUpdate: Boolean = false,
        onUpdate: (() -> Unit)? = null,
) {
    /*
     * 顶栏密度（主题 topbar_style）：
     *  · stack  —— 56dp 高、20dp 内边距、15sp 标题、38dp 按钮。默认，手指最容易点。
     *  · inline —— 46dp 高、14dp 内边距、13.5sp 标题、32dp 按钮。给"顶部按钮太多遮挡内容"
     *              的场景让位，同样高度差 10dp 就能多露出一行卡片。
     * 三条渲染分支（玻璃+动效 / 玻璃无动效 / 无玻璃）共用这一组尺寸，
     * 否则切换密度时会出现"玻璃那版变了、平的那版没变"的半截效果。
     */
    val compact = spec.theme.topbarStyle == "inline"
    val th = spec.theme
    // 组件样式钩子 home.topbar：高度/标题字号/对齐/右侧动作/标题替换/徽标/隐藏
    val topSt = pluginStyle("home.topbar")
    if (topSt.psRemove()) return
    val barH = topSt.psInt("height", th.topbarHeight).dp
    val padH = if (compact) 14.dp else 20.dp
    val titleSp = (topSt.psInt("titleSize", th.topbarTitleSize) / 10f).sp
    val btnDp = th.topbarButtonSize.dp
    val iconDp = (btnDp.value * 0.46f).dp
    val glassOn = spec.glass && tier != MwTier.FLAT && MwGlass.supported()
    val dark = MwTokens.isDark
    val ink = MwTokens.ink
    // 标题对齐（主题 topbar_align / 样式钩子 align）：left 靠左 / center 居中。
    val centerTitle = topSt.psStr("align", th.topbarAlign) == "center"
    // 右侧动作（主题 topbar_actions / 样式钩子 actions）：more 更多 / search 搜索 / both 两个 / none 不要。
    val actions = topSt.psStr("actions", MwTokens.topbarActions)
    val barTitle = topSt.psReplace("title", title)
    val barBadges = topSt.psAddTexts()
    val showMore = actions == "more" || actions == "both"
    val showSearchBtn = (actions == "search" || actions == "both") && onSearch != null
    if (glassOn && spec.motion) {
        LiquidTopBar(
                backdrop = bd,
                isDark = dark,
                modifier = Modifier.fillMaxWidth().height(barH),
        ) { topBarBackdrop ->
            LiquidTitleChip(
                    backdrop = topBarBackdrop,
                    title = barTitle,
                    isDark = dark,
                    // 字号与高度也跟着主题走，否则「顶栏标题字号」在玻璃那版是死参数。
                    titleSize = titleSp,
                    chipHeight = (barH.value - 12f).coerceIn(32f, 48f).dp,
                    modifier = if (centerTitle) {
                        Modifier.align(Alignment.Center)
                    } else {
                        Modifier.align(Alignment.CenterStart).padding(start = 8.dp)
                    })
            Row(Modifier.align(Alignment.CenterEnd).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showUpdate && onUpdate != null) {
                    MwUpdateChip(
                            height = (barH.value - 18f).coerceIn(30f, 38f).dp,
                            motion = spec.motion,
                            onClick = onUpdate)
                }
                if (showSearchBtn) {
                    MwGlassPanel(topBarBackdrop, spec, tier, Modifier.size(btnDp),
                            quality = MwGlassQuality.FULL, radius = 100.dp,
                            onClick = { onSearch?.invoke() }) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            IconVec(Icons.Rounded.Search, ink.copy(alpha = 0.92f), iconDp)
                        }
                    }
                }
                if (showMore) {
                    if (actionIcon == Icons.Rounded.MoreHoriz) {
                        LiquidMenuButton(
                                backdrop = topBarBackdrop,
                                isDark = dark,
                                onClick = onAction,
                                modifier = Modifier.size(44.dp))
                    } else {
                        MwGlassPanel(topBarBackdrop, spec, tier, Modifier.size(btnDp),
                                quality = MwGlassQuality.FULL, radius = 100.dp,
                                onClick = onAction) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                IconVec(actionIcon, ink.copy(alpha = 0.92f), iconDp)
                            }
                        }
                    }
                }
                MwStyleBadges(barBadges, ink)
            }
            // 新春态：顶栏四角回纹角标（只四角，中间留白）
            if (MwFestival.active) {
                NewYearCorner(Modifier.matchParentSize().padding(7.dp),
                        corner = 9.dp, alpha = 0.34f)
            }
        }
        return
    }
    if (glassOn) {
        // ui_motion=0：玻璃还在，但不做任何按压动画
        MwGlassPanel(bd, spec, tier, Modifier.fillMaxWidth().height(barH),
                quality = MwGlassQuality.FULL, radius = 100.dp) {
            Row(Modifier.fillMaxSize().padding(horizontal = padH),
                    verticalAlignment = Alignment.CenterVertically) {
                if (centerTitle) Spacer(Modifier.weight(1f))
                BasicText(barTitle, style = MwType.headline.copy(fontSize = titleSp))
                Spacer(Modifier.weight(1f))
                if (showUpdate && onUpdate != null) {
                    MwUpdateChip(
                            height = (barH.value - 18f).coerceIn(30f, 38f).dp,
                            motion = false,
                            onClick = onUpdate)
                    Spacer(Modifier.width(8.dp))
                }
                if (showSearchBtn) {
                    Box(Modifier.size(btnDp).clip(Capsule(RoundedCornerStyle.Continuous)).clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null, onClick = { onSearch?.invoke() }),
                            contentAlignment = Alignment.Center) {
                        IconVec(Icons.Rounded.Search, ink.copy(alpha = 0.9f), iconDp)
                    }
                }
                if (showMore) {
                    Box(Modifier.size(btnDp).clip(Capsule(RoundedCornerStyle.Continuous)).clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null, onClick = onAction),
                            contentAlignment = Alignment.Center) {
                        IconVec(actionIcon, ink.copy(alpha = 0.9f), iconDp)
                    }
                }
                MwStyleBadges(barBadges, ink)
            }
        }
        return
    }
    // ui_glass=0 / FLAT：不画 RenderEffect，结构与上面一致
    val shape = Capsule(RoundedCornerStyle.Continuous)
    val flatBg = if (dark) Color(0xFF0A0C12).copy(alpha = MwTokens.topbarBgAlpha)
    else Color.White.copy(alpha = maxOf(0.88f, MwTokens.topbarBgAlpha))
    val flatRim = if (dark) Color.White.copy(alpha = 0.12f) else Color(0xFF0F172A).copy(alpha = 0.10f)
    Row(Modifier.fillMaxWidth().height(barH).clip(shape)
            .background(flatBg)
            .border(1.dp, flatRim, shape)
            .padding(horizontal = padH),
            verticalAlignment = Alignment.CenterVertically) {
        if (centerTitle) Spacer(Modifier.weight(1f))
        BasicText(barTitle, style = MwType.headline.copy(fontSize = titleSp))
        Spacer(Modifier.weight(1f))
        if (showUpdate && onUpdate != null) {
            MwUpdateChip(
                    height = (barH.value - 18f).coerceIn(30f, 38f).dp,
                    motion = false,
                    onClick = onUpdate)
            Spacer(Modifier.width(8.dp))
        }
        if (showSearchBtn) {
            Box(Modifier.size(btnDp).clip(Capsule(RoundedCornerStyle.Continuous)).clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null, onClick = { onSearch?.invoke() }),
                    contentAlignment = Alignment.Center) {
                IconVec(Icons.Rounded.Search, ink.copy(alpha = 0.9f), iconDp)
            }
        }
        if (showMore) {
            Box(Modifier.size(btnDp).clip(Capsule(RoundedCornerStyle.Continuous)).clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null, onClick = onAction),
                    contentAlignment = Alignment.Center) {
                IconVec(actionIcon, ink.copy(alpha = 0.9f), iconDp)
            }
        }
        MwStyleBadges(barBadges, ink)
    }
}

/** 样式钩子 add 子键：组件内受控的文本徽标（顶栏 / 分组标题共用）。 */
@Composable
internal fun MwStyleBadges(texts: List<String>, ink: Color) {
    if (texts.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically) {
        for (t in texts) {
            val shape = Capsule(RoundedCornerStyle.Continuous)
            Box(Modifier.clip(shape).background(ink.copy(alpha = 0.08f))
                    .border(1.dp, ink.copy(alpha = 0.12f), shape)
                    .padding(horizontal = 8.dp, vertical = 3.dp)) {
                BasicText(t, style = MwType.caption.copy(fontSize = 11.sp,
                        color = ink.copy(alpha = 0.8f)), maxLines = 1)
            }
        }
    }
}

/** 顶栏不透明蓝色「更新」胶囊按钮：含向上箭头图标 + 文字，深浅模式下都保持高对比度。 */
@Composable
private fun MwUpdateChip(
        height: Dp,
        motion: Boolean,
        onClick: () -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
            targetValue = if (motion && pressed) 0.95f else 1f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
            label = "update_chip_scale")
    val shape = Capsule(RoundedCornerStyle.Continuous)
    Row(
            modifier = Modifier
                    .height(height)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(shape)
                    .background(Color(0xFF1A73E8))
                    .clickable(interactionSource = src, indication = null, onClick = onClick)
                    .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconVec(Icons.Rounded.ArrowUpward, Color.White, 15.dp)
        BasicText(
                text = "更新",
                style = MwType.badge.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White))
    }
}

// ================================================================ 搜索

@Composable
private fun MwSearchField(
        value: String,
        onValueChange: (String) -> Unit,
        placeholder: String,
        spec: MwTokens.Spec,
        tier: MwTier,
        bd: Backdrop,
        /** 顶栏搜索按钮点的就是它：把焦点塞进输入框。 */
        focus: FocusRequester? = null,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    // 组件样式钩子 home.search：高度/形状/占位文案/搜索图标/隐藏
    val st = pluginStyle("home.search")
    if (st.psRemove()) return
    val searchH = st.psInt("height", MwTokens.searchHeight.value.toInt()).coerceIn(36, 72).dp
    val searchShape = when (st.psStr("style", "")) {
        "round" -> RoundedRectangle(16.dp, RoundedCornerStyle.Continuous)
        "flat" -> RoundedRectangle(4.dp, RoundedCornerStyle.Continuous)
        "pill" -> Capsule(RoundedCornerStyle.Continuous)
        else -> MwTokens.searchShape()
    }
    val shownPlaceholder = st.psStr("hint", placeholder)
    val showSearchIcon = st.psBool("showIcon", MwTokens.searchIcon)
    var focused by remember { mutableStateOf(false) }
    val ring by animateFloatAsState(if (focused) 1f else 0f, tween((MwTokens.animDuration * 0.75f).toInt().coerceIn(80, 400)), label = "search-ring")
    Box(Modifier.fillMaxWidth().height(searchH)
            .border(1.dp, spec.accent.copy(alpha = 0.55f * ring), searchShape)) {
    MwGlassPanel(bd, spec, tier, Modifier.fillMaxSize(),
            quality = MwGlassQuality.FULL, radius = 100.dp, chromatic = true,
            shapeOverride = searchShape) {
        Row(Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (showSearchIcon) {
                IconVec(Icons.Rounded.Search, MwTokens.ink.copy(alpha = 0.55f), 18.dp)
            }
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    BasicText(shownPlaceholder, style = MwType.body.copy(fontSize = 13.sp),
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = MwType.headline.copy(fontSize = 14.sp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                        cursorBrush = SolidColor(spec.accent),
                        modifier = Modifier.fillMaxWidth()
                                .then(if (focus != null) Modifier.focusRequester(focus) else Modifier)
                                .onFocusChanged { focused = it.isFocused })
            }
            if (value.isNotEmpty()) {
                Box(Modifier.size(28.dp).clip(Capsule(RoundedCornerStyle.Continuous)).clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null) { onValueChange("") },
                        contentAlignment = Alignment.Center) {
                    IconVec(Icons.Rounded.Close, MwTokens.ink.copy(alpha = 0.6f), 14.dp)
                }
            }
        }
        // 新春态：搜索框四角回纹角标
        if (MwFestival.active) {
            NewYearCorner(Modifier.matchParentSize().padding(6.dp),
                    corner = 8.dp, alpha = 0.34f)
        }
    }
    }
}

// ================================================================ 快捷访问 / 分类

@Composable
internal fun MwQuickPanel(
        cells: List<MwCell>,
        spec: MwTokens.Spec,
        tier: MwTier,
        bd: Backdrop?,
        onCell: (MwCell) -> Unit,
        onAsk: (MwCell) -> Unit,
        title: String,
        trailing: String? = null,
        onTrailing: (() -> Unit)? = null,
        accent: Color = MwTokens.accentDefault,
        /** grid4=四列宫格（默认）；row=单行横滑。 */
        quickStyle: String = "grid4",
) {
    MwGlassPanel(bd, spec, tier, Modifier.fillMaxWidth(),
            quality = MwGlassQuality.FULL, radius = spec.radius) {
        // Box 会把所有子元素叠在一起：标题和内容必须包进同一个 Column
        Column(Modifier.fillMaxWidth()) {
        if (title.isNotEmpty() || trailing != null) {
            MwPanelHeader(title, null, trailing, onTrailing, accent)
        }
        if (quickStyle == "row") {
            // 单行横滑：入口多、又不想占竖屏高度时用。
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 12.dp)
                    .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (c in cells) {
                    MwQuickTile(c, spec.motion && MwTokens.pressHighlight,
                            Modifier.width(64.dp),
                            onClick = { onCell(c) },
                            onAsk = if (c.item == null) null else {
                                { onAsk(c) }
                            })
                }
            }
        } else {
        // 列数由主题 quick_cols 决定（3–5）。入口多时多一列，图标小一点但一屏放得下。
        val cols = MwTokens.quickCols.coerceIn(3, 5)
        Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 12.dp)) {
            var i = 0
            while (i < cells.size) {
                Row(Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (k in 0 until cols) {
                        val c = cells.getOrNull(i + k)
                        if (c != null) {
                            MwQuickTile(c, spec.motion && MwTokens.pressHighlight,
                                    Modifier.weight(1f),
                                    onClick = { onCell(c) },
                                    onAsk = if (c.item == null) null else {
                                        { onAsk(c) }
                                    })
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                i += cols
            }
        }
        }
    }
    }
}

/**
 * 点击瞬间把共用转场代理挪到这张卡片的位置（见 MwSharedView.armSource）。
 *
 * 坐标在点击时从 LayoutCoordinates 现取，列表里不再为每行挂一个 AndroidView 代理：
 * 那 50 多个原生 ImageView 才是首页滑动卡顿的大头；同时这里不做任何截图，
 * 同步的 decor.draw 已经不在了（截图交给 start() 里的 PixelCopy 异步完成）。
 */
private fun armShared(
        ctx: android.content.Context,
        coords: androidx.compose.ui.layout.LayoutCoordinates?,
        out: android.graphics.Rect,
) {
    if (coords == null || !coords.isAttached) {
        return
    }
    var c: android.content.Context? = ctx
    while (c is android.content.ContextWrapper && c !is android.app.Activity) {
        c = c.baseContext
    }
    val act = c as? android.app.Activity ?: return
    try {
        val pos = coords.localToWindow(Offset.Zero)
        val x = pos.x.toInt()
        val y = pos.y.toInt()
        out.set(x, y, x + coords.size.width, y + coords.size.height)
        if (!out.isEmpty) {
            com.mineways.ui.MwSharedView.armSource(act, out)
        }
    } catch (t: Throwable) {
    }
}

/** 快捷格：白色图标 + 一层很薄的底托。不再用糖果色 —— 颜色交给背后的照片。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MwQuickTile(cell: MwCell, motion: Boolean, modifier: Modifier = Modifier,
        onAsk: (() -> Unit)? = null, onClick: () -> Unit) {
    // 技能 InteractiveHighlight：按压 1+4dp/h 放大、tanh 跟手、方向性拉伸
    val scope = rememberCoroutineScope()
    val hl = remember(scope, motion) { if (motion) InteractiveHighlight(scope) else null }
    // 快捷格也要有一镜到底：只记布局坐标，点击时把共用代理挪过来挂源（不常驻原生 View）
    val entryCoords = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }
    val entryRect = remember { android.graphics.Rect() }
    val entryCtx = androidx.compose.ui.platform.LocalContext.current
    Column(modifier.fillMaxWidth().heightIn(min = 82.dp)
            .onGloballyPositioned { entryCoords[0] = it }
            .graphicsLayer {
                val h = size.height.coerceAtLeast(1f)
                val w = size.width.coerceAtLeast(1f)
                val p = hl?.pressProgress ?: 0f
                val base = lerp(1f, 1f + 4.dp.toPx() / h, p)
                val maxOff = size.minDimension.coerceAtLeast(1f)
                val off = hl?.offset ?: Offset.Zero
                translationX = maxOff * tanh(0.05f * off.x / maxOff)
                translationY = maxOff * tanh(0.05f * off.y / maxOff)
                val maxDrag = 4.dp.toPx() / h
                val angle = atan2(off.y, off.x)
                scaleX = base + maxDrag * abs(cos(angle) * off.x / size.maxDimension) *
                        (w / h).fastCoerceAtMost(1f)
                scaleY = base + maxDrag * abs(sin(angle) * off.y / size.maxDimension) *
                        (h / w).fastCoerceAtMost(1f)
            }
            .clip(RoundedRectangle(MwGlass.concentric(20.dp, 8.dp, 8.dp), RoundedCornerStyle.Continuous))
            .drawBehind {
                val p = hl?.pressProgress ?: 0f
                if (p > 0f) {
                    drawRect(MwTokens.ink.copy(alpha = 0.07f * p), size = size)
                }
            }
            .combinedClickable(interactionSource = null, indication = null,
                    onClick = {
                        armShared(entryCtx, entryCoords[0], entryRect)
                        onClick()
                    }, onLongClick = onAsk)
            .then(if (hl != null) Modifier.then(hl.modifier).then(hl.gestureModifier) else Modifier)
            .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
        val dark = MwTokens.isDark
        val ink = MwTokens.ink
        val qBox = (MwTokens.iconSize + 24).dp
        val qShape = MwTokens.iconShape(qBox)
        Box(Modifier.size(qBox).clip(qShape)
                .background(if (dark) Color.White.copy(alpha = 0.10f) else Color(0xFF0F172A).copy(alpha = 0.06f))
                .border(1.dp, if (dark) Color.White.copy(alpha = 0.16f) else Color(0xFF0F172A).copy(alpha = 0.10f), qShape),
                contentAlignment = Alignment.Center) {
            IconCell(cell, ink.copy(alpha = 0.92f), MwTokens.iconSize.dp)
        }
        BasicText(cell.title, style = MwType.caption.copy(fontSize = 11.sp,
                color = ink.copy(alpha = if (dark) 0.72f else 0.80f), textAlign = TextAlign.Center),
                maxLines = MwTokens.quickLabelLines, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp))
}
}

@Composable
internal fun MwCategoryPanel(
        labels: List<String>,
        selected: Int,
        spec: MwTokens.Spec,
        tier: MwTier,
        bd: Backdrop?,
        onSelect: (Int) -> Unit,
        title: String,
        accent: Color = MwTokens.accentDefault,
) {
    MwGlassPanel(bd, spec, tier, Modifier.fillMaxWidth(),
            quality = MwGlassQuality.FULL, radius = spec.radius) {
        Column(Modifier.fillMaxWidth()) {
        if (title.isNotEmpty()) {
            MwPanelHeader(title, null, null, null, accent)
        }
        val catCols = MwTokens.categoryCols.coerceIn(1, 2)
        Column(Modifier.fillMaxWidth().padding(8.dp)) {
            var i = 0
            while (i < labels.size) {
                Row(Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (k in 0 until catCols) {
                        val idx = i + k
                        val label = labels.getOrNull(idx)
                        if (label != null) {
                            MwCategoryRow(label, idx == selected, spec.accent,
                                    spec.motion && MwTokens.pressHighlight,
                                    Modifier.weight(1f)) { onSelect(idx) }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                if (i + catCols < labels.size) {
                    Spacer(Modifier.height(6.dp))
                }
                i += catCols
            }
        }
    }
    }
}

/** 分类行：中性玻璃。彩色胶囊是"AI 仪表盘"的典型味道，这里不用。 */
@Composable
private fun MwCategoryRow(
        label: String,
        selected: Boolean,
        accent: Color,
        motion: Boolean,
        modifier: Modifier = Modifier,
        onClick: () -> Unit,
) {
    val shape = MwTokens.shape(MwTokens.cardRadius)
    val scope = rememberCoroutineScope()
    val hl = remember(scope, motion) { if (motion) InteractiveHighlight(scope) else null }
    val dark = MwTokens.isDark
    val ink = MwTokens.ink
    // 选中态用颜色动画过渡（180ms），不是硬切
    val fill by animateColorAsState(
            if (selected) accent.copy(alpha = if (dark) 0.18f else 0.12f)
            else if (dark) Color.White.copy(alpha = 0.06f) else Color(0xFF0F172A).copy(alpha = 0.04f),
            tween((MwTokens.animDuration * 0.75f).toInt().coerceIn(80, 400)), label = "cat-fill")
    val edge by animateColorAsState(
            if (selected) accent.copy(alpha = if (dark) 0.45f else 0.35f)
            else if (dark) Color.White.copy(alpha = 0.10f) else Color(0xFF0F172A).copy(alpha = 0.08f),
            tween((MwTokens.animDuration * 0.75f).toInt().coerceIn(80, 400)), label = "cat-edge")
    Row(modifier.height(48.dp).clip(shape)
            .background(fill, shape)
            .then(if (MwTokens.cardBorder > 0.dp) {
                Modifier.border(MwTokens.cardBorder, edge, shape)
            } else {
                Modifier
            })
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .then(if (hl != null) Modifier.then(hl.modifier).then(hl.gestureModifier) else Modifier)
            .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(28.dp).clip(RoundedRectangle(8.dp, RoundedCornerStyle.Continuous))
                .background(if (dark) Color.White.copy(alpha = 0.10f) else Color(0xFF0F172A).copy(alpha = 0.07f)),
                contentAlignment = Alignment.Center) {
            IconVec(MwCategoryIcons.of(label), ink.copy(alpha = 0.85f), 14.dp)
        }
        BasicText(label, style = MwType.headline.copy(fontSize = 12.5.sp, lineHeight = 16.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MwTokens.textPrimary else ink.copy(alpha = 0.82f)),
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f))
        IconVec(Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                ink.copy(alpha = 0.35f), 14.dp)
    }
}

// ================================================================ 分组列表

@Composable
internal fun MwGroupPanel(
        block: MwBlock,
        spec: MwTokens.Spec,
        tier: MwTier,
        bd: Backdrop?,
        onCell: (MwCell) -> Unit,
        onAsk: (MwCell) -> Unit,
) {
    val all = block.cells
    if (all.isEmpty()) {
        return
    }
    // 组件样式钩子 home.card：圆角/底色/不透明度/描边/行高/箭头/副标题/分隔线/对齐/图标侧/徽标
    val cardSt = pluginStyle("home.card")
    val cardRadius = cardSt.psDp("radius", spec.radius)
    val cardFill = cardSt.psColor("fill", Color.Unspecified)
    val cardAlpha = cardSt.psFloat("alpha", -1f)
    val cardBorder = cardSt.psInt("border", MwTokens.cardBorder.value.toInt()).coerceIn(0, 4).dp
    val rowH = cardSt.psInt("rowHeight", MwTokens.rowHeight).coerceIn(40, 110)
    val showArrow = cardSt.psBool("showArrow", MwTokens.showArrow)
    val showSub = cardSt.psBool("showSub", MwTokens.showSub)
    val showDividers = cardSt.psBool("showDividers", MwTokens.showDividers)
    val titleCenter = cardSt.psStr("titleAlign", if (MwTokens.titleCenter) "center" else "left") == "center"
    val iconOnRight = cardSt.psStr("iconSide", if (MwTokens.iconOnRight) "right" else "left") == "right"
    val cardBadges = cardSt.psAddTexts()
    var expanded by remember(block.title) { mutableStateOf(false) }
    val collapsed = !expanded && all.size > 8
    val cells = if (collapsed) all.subList(0, 6) else all
    // 组内逐行入场：每个分组自己的 played 集合，滚回来不重播。
    val rowPlayed = remember(block.title) { HashSet<Int>() }
    /*
     * 工具卡形态（主题 card_style）：
     *  · list    —— 64dp 行 + 分隔线 + 右侧箭头。信息量最大，长标题最友好。
     *  · compact —— 50dp 行、无分隔线、图标缩到 32dp。一屏多塞两行。
     *  · grid    —— 双列方块，图标居中、标题一行。视觉上最"App 抽屉"，适合图标好认的清单。
     *
     * 为什么分组要拆成多块玻璃再叠放（见 CHUNK 常量）：
     * 一块 glass 面板 = 一个带 RenderEffect（blur + lens）的图层。46 个本地工具全展开时整块面板
     * 高约 9000px（3x 屏），超过 GPU 单图层 8192px 上限：后半段（动作捕捉以下 / GIF 工具以下）
     * 既画不出来也点不动，而且整块大图层每帧做模糊/折射会拖垮滚动。
     * 拆成每块 ≤8 行的小玻璃：层级高度回到安全范围，每一行都可见可点，玻璃观感一致。
     */
    val style = spec.theme.cardStyle
    val chunkSize = 8

    if (style == "grid") {
        val cols = MwTokens.gridCols.coerceIn(2, 3)
        val rowList = cells.chunked(cols)
        val rowChunks = rowList.chunked(4)   // 每块至多 4 行瓦片 = 8~12 格
        Column(Modifier.fillMaxWidth()) {
            rowChunks.forEachIndexed { ci, chunkRows ->
                if (ci > 0) Spacer(Modifier.height(8.dp))
                MwGlassPanel(bd, spec, tier, Modifier.fillMaxWidth(),
                        quality = MwGlassQuality.FULL, radius = cardRadius,
                        fillOverride = cardFill, alphaOverride = cardAlpha) {
                    Column(Modifier.fillMaxWidth()) {
                        if (ci == 0 && MwTokens.showPanelHeader) {
                            MwPanelHeader(block.title ?: "", null, null, null, spec.accent)
                            if (cardBadges.isNotEmpty()) {
                                Row(Modifier.fillMaxWidth().padding(horizontal = MwTokens.panelPad,
                                        vertical = 2.dp)) {
                                    MwStyleBadges(cardBadges, MwTokens.ink)
                                }
                            }
                        }
                        Column(Modifier.fillMaxWidth()
                                .padding(horizontal = (MwTokens.panelPad - 4.dp).coerceAtLeast(4.dp),
                                        vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            chunkRows.forEachIndexed { ri, rowCells ->
                                val baseIdx = ci * 4 * cols + ri * cols
                                Row(Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    for (k in 0 until cols) {
                                        val c = rowCells.getOrNull(k)
                                        Box(Modifier.weight(1f)
                                                .then(if (c != null) {
                                                    rememberMwItemEnter(baseIdx + k, spec.motion,
                                                            rowPlayed, spec.theme.motionScale)
                                                } else {
                                                    Modifier
                                                })) {
                                            if (c != null) {
                                                MwToolTile(c, onCell, onAsk, motion = spec.motion,
                                                        cardBorder = cardBorder)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        val chunks = cells.chunked(chunkSize)
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            chunks.forEachIndexed { ci, chunk ->
                if (ci > 0) Spacer(Modifier.height(8.dp))
                MwGlassPanel(bd, spec, tier, Modifier.fillMaxWidth(),
                        quality = MwGlassQuality.FULL, radius = cardRadius,
                        fillOverride = cardFill, alphaOverride = cardAlpha) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        if (ci == 0 && MwTokens.showPanelHeader) {
                            MwPanelHeader(block.title ?: "", null, null, null, spec.accent)
                            if (cardBadges.isNotEmpty()) {
                                Row(Modifier.fillMaxWidth().padding(horizontal = MwTokens.panelPad,
                                        vertical = 2.dp)) {
                                    MwStyleBadges(cardBadges, MwTokens.ink)
                                }
                            }
                        }
                        for (k in chunk.indices) {
                            val j = ci * chunkSize + k
                            val cell = chunk[k]
                            if (k > 0 && style != "compact" && showDividers) {
                                MwDivider(inset = MwTokens.dividerInset)
                            }
                            Box(Modifier.then(rememberMwItemEnter(j, spec.motion, rowPlayed,
                                    spec.theme.motionScale))) {
                                MwToolRow(cell, onCell, onAsk,
                                        dense = style == "compact", motion = spec.motion,
                                        rowHeight = rowH, showArrow = showArrow, showSub = showSub,
                                        titleCenter = titleCenter, iconOnRight = iconOnRight)
                            }
                        }
                    }
                }
            }
        }
    }
    if (collapsed) {
        Spacer(Modifier.height(8.dp))
        val expandLabel = mwText(androidx.compose.ui.platform.LocalContext.current, "展开")
        MwExpandPill(expandLabel, spec, tier, bd) { expanded = true }
    }
}

/**
 * 工具方块：card_style=grid 时的双列形态。
 *
 * 和 [MwToolRow] 共用同一套点击语义（点开 = 打开，长按 = 问 AI），只是排布不同。
 * 不做共享元素截图 —— 方块没有"整行"这个落点，强行套用会让返回动画从角落飞回来。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MwToolTile(cell: MwCell, onCell: (MwCell) -> Unit,
        onAsk: (MwCell) -> Unit = {},
        motion: Boolean = true,
        cardBorder: Dp = MwTokens.cardBorder) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    // 缩放与变暗都走动画（以前是硬切背景色），关动效时目标恒为 0。
    val dim by animateFloatAsState(
            targetValue = if (pressed && motion) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.80f, stiffness = 520f),
            label = "tile_dim")
    val tileCard = MwTokens.shape(MwTokens.cardRadius)
    val dark = MwTokens.isDark
    val ink = MwTokens.ink
    Column(Modifier.fillMaxWidth()
            .heightIn(min = MwTokens.cardMinHeight)
            .mwPressScale(pressed, motion)
            .clip(tileCard)
            .background(androidx.compose.ui.graphics.lerp(
                    MwTokens.surface,
                    ink.copy(alpha = MwTokens.cardPress), dim))
            .then(if (cardBorder > 0.dp) {
                Modifier.border(cardBorder, MwTokens.hairline, tileCard)
            } else {
                Modifier
            })
            .combinedClickable(interactionSource = src, indication = null,
                    onClick = { onCell(cell) },
                    onLongClick = if (cell.item == null) null else {
                        { onAsk(cell) }
                    })
            .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val tBox = (MwTokens.iconSize + 20).dp
        val tileShape = MwTokens.iconShape(tBox)
        Box(Modifier.size(tBox).clip(tileShape)
                .background(if (dark) Color.White.copy(alpha = MwTokens.iconAlpha / 100f)
                else Color(0xFF0F172A).copy(alpha = (MwTokens.iconAlpha / 100f * 0.65f).coerceIn(0.04f, 0.16f)))
                .border(1.dp, MwTokens.hairline, tileShape),
                contentAlignment = Alignment.Center) {
            IconCell(cell, ink.copy(alpha = 0.92f), MwTokens.iconSize.dp)
        }
        BasicText(cell.title, style = MwType.headline.copy(
                fontSize = (MwTokens.titleSize / 10f).sp, textAlign = TextAlign.Center),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth())
        val note = cell.note
        if (note != null) {
            BasicText(note, style = MwType.caption.copy(fontSize = 10.5.sp,
                    color = Color(cell.noteArgb), textAlign = TextAlign.Center),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth())
        }
    }
}

/** 工具行：点开是打开，长按是「问 AI」（云控 `ai_entries_off=card` 关掉后长按无效果）。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MwToolRow(cell: MwCell, onCell: (MwCell) -> Unit,
        onAsk: (MwCell) -> Unit = {},
        /** compact 形态：行高压到 50dp、图标 32dp、不画箭头，一屏能多露两行。 */
        dense: Boolean = false,
        motion: Boolean = true,
        rowHeight: Int = MwTokens.rowHeight,
        showArrow: Boolean = MwTokens.showArrow,
        showSub: Boolean = MwTokens.showSub,
        titleCenter: Boolean = MwTokens.titleCenter,
        iconOnRight: Boolean = MwTokens.iconOnRight) {
    val note = cell.note
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val dim by animateFloatAsState(
            targetValue = if (pressed && motion) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.80f, stiffness = 520f),
            label = "row_dim")
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // 这张行的布局坐标：点击时现取窗口矩形，把共用代理挪过来（不再每行挂一个 AndroidView）
    val rowCoords = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }
    val rowRect = remember { android.graphics.Rect() }
    val dark = MwTokens.isDark
    val ink = MwTokens.ink
    Row(Modifier.fillMaxWidth().onGloballyPositioned { rowCoords[0] = it }
            .heightIn(min = if (dense) 50.dp else rowHeight.dp)
            // 按压回弹只作用于绘制层，不挤动相邻行
            .mwPressScale(pressed, motion)
            .background(androidx.compose.ui.graphics.lerp(
                    Color.Transparent,
                    ink.copy(alpha = MwTokens.cardPress * 0.7f), dim))
            .combinedClickable(interactionSource = src, indication = null,
                    onClick = {
                        // 只摆共用代理并登记源；截图由 start() 里的 PixelCopy 异步抓
                        armShared(ctx, rowCoords[0], rowRect)
                        onCell(cell)
                    },
                    onLongClick = if (cell.item == null) null else {
                        { onAsk(cell) }
                    })
            .padding(horizontal = MwTokens.panelPad, vertical = if (dense) 6.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (dense) 8.dp else 12.dp)) {
        // 底托用令牌（卡片表面 / 分隔线），「界面与主题」里那两支滑块才看得见效果。
        // dense 时底托只比图标大 10dp，常规行大 18dp —— 两档共用同一个 icon_size。
        val rBox = (MwTokens.iconSize + if (dense) 10 else 18).dp
        val rGlyph = (MwTokens.iconSize - if (dense) 5 else 2).dp
        val iconShape = MwTokens.iconShape(rBox)
        val iconBlock: @Composable () -> Unit = {
            Box(Modifier.size(rBox)
                    .clip(iconShape)
                    .background(if (dark) Color.White.copy(alpha = MwTokens.iconAlpha / 100f)
                    else Color(0xFF0F172A).copy(alpha = (MwTokens.iconAlpha / 100f * 0.65f).coerceIn(0.04f, 0.16f)))
                    .border(1.dp, MwTokens.hairline, iconShape),
                    contentAlignment = Alignment.Center) {
                IconCell(cell, ink.copy(alpha = 0.92f), rGlyph)
            }
        }
        if (!iconOnRight) {
            iconBlock()
        }
        Column(Modifier.weight(1f),
                horizontalAlignment = if (titleCenter) Alignment.CenterHorizontally
                else Alignment.Start) {
            Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BasicText(cell.title, style = MwType.headline.copy(
                        fontSize = (MwTokens.titleSize / 10f).sp),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false))
                val badge = cell.badge
                if (badge != null) {
                    MwBadge(badge, Color(cell.badgeArgb))
                }
            }
            if (showSub && cell.sub.isNotEmpty()) {
                BasicText(cell.sub, style = MwType.caption.copy(
                        fontSize = (MwTokens.subSize / 10f).sp),
                        maxLines = MwTokens.cardSubLines, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp))
            }
            if (note != null) {
                Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconVec(Icons.Rounded.CloudOff, Color(cell.noteArgb), 12.dp)
                    BasicText(note, style = MwType.caption.copy(fontSize = 11.sp,
                            color = Color(cell.noteArgb)), maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (iconOnRight) {
            iconBlock()
        }
        if (!dense && showArrow) {
            IconVec(Icons.AutoMirrored.Rounded.ArrowForwardIos,
                    ink.copy(alpha = MwTokens.cardArrowAlpha), MwTokens.cardArrowSize)
        }
    }
}

@Composable
private fun MwExpandPill(text: String, spec: MwTokens.Spec, tier: MwTier, bd: Backdrop?,
        onClick: () -> Unit) {
    MwGlassButton(text, false, spec, tier, bd,
            Modifier.fillMaxWidth().height(42.dp), onClick)
}

/**
 * 强调色渐变填充：按 [MwTokens.accentBrush] 的角度铺满实际尺寸。
 *
 * 为什么不用 `Modifier.background(brush)`：Brush 的端点必须在拿到绘制尺寸后才能算，
 * 固定端点的渐变在不同宽度的按钮上会"切偏"。drawWithCache 里拿 `size` 最准，
 * 而且尺寸没变时不会重建 shader。
 */
internal fun Modifier.mwAccentFill(): Modifier = drawWithCache {
    val brush = MwTokens.accentBrush(size.width, size.height)
    onDrawBehind { drawRect(brush) }
}

/**
 * 玻璃按钮：主按钮 = 强调色实底（参照图的 CTA），次按钮 = 真·液态玻璃胶囊。
 * 次按钮走 [MwGlassPanel]，带 InteractiveHighlight 的液态按压与 ui_glass/ui_tier 降级。
 */
@Composable
internal fun MwGlassButton(
        text: String,
        primary: Boolean,
        spec: MwTokens.Spec,
        tier: MwTier,
        bd: Backdrop?,
        modifier: Modifier = Modifier,
        onClick: () -> Unit,
) {
    // 组件样式钩子 button：高度 / 圆角 / 字号 / 隐藏
    val btnSt = pluginStyle("button")
    if (btnSt.psRemove()) return
    val btnH = btnSt.psInt("height", 40).coerceIn(30, 64).dp
    val btnRadiusRaw = btnSt.psInt("radius", 100)
    val btnShape: Shape = if (btnRadiusRaw >= 50) Capsule(RoundedCornerStyle.Continuous)
            else RoundedRectangle(btnRadiusRaw.coerceIn(0, 48).dp, RoundedCornerStyle.Continuous)
    val btnTextSp = (btnSt.psInt("textSize", 135) / 10f).sp
    if (primary) {
        val src = remember { MutableInteractionSource() }
        val pressed by src.collectIsPressedAsState()
        val scale by animateFloatAsState(
                if (pressed && spec.motion) MwTokens.pressScaleTarget else 1f,
                spring(dampingRatio = 0.80f, stiffness = 520f), label = "btn-scale")
        Box(modifier.height(btnH)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .clip(btnShape)
                .then(Modifier.mwAccentFill())
                .clickable(interactionSource = src, indication = null, onClick = onClick)
                .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center) {
            BasicText(text, style = MwType.headline.copy(fontSize = btnTextSp,
                    fontWeight = FontWeight.Bold, color = MwTokens.onColorFor(spec.accent)))
        }
        return
    }
    // 内容横向贴文字（fillMaxHeight 只吃高度），否则胶囊会撑满整行、把文字压在底下
    MwGlassPanel(bd, spec, tier, modifier.height(btnH).widthIn(min = 96.dp),
            quality = MwGlassQuality.FULL, radius = 100.dp, liquid = true, onClick = onClick,
            shapeOverride = btnShape) {
        Box(Modifier.fillMaxHeight().padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center) {
            BasicText(text, style = MwType.headline.copy(fontSize = btnTextSp,
                    color = MwTokens.ink.copy(alpha = 0.88f)))
        }
    }
}

/**
 * 空列表。搜不到 ≠ 没这个能力 —— 放行且云控没关 `search` 入口时，这里给一颗「问 AI」，
 * 点了直接把这句搜索词交给 AI 让它从功能清单里挑。
 */
@Composable
private fun MwEmptyPanel(query: String, onAsk: (() -> Unit)?) {
    val ink = MwTokens.ink
    val emptyCtx = androidx.compose.ui.platform.LocalContext.current
    // 组件样式钩子 empty：空态标题 / 隐藏
    val emptySt = pluginStyle("empty")
    if (emptySt.psRemove()) return
    val emptyTitle = emptySt.psStr("title",
            emptySt.psReplace("title", if (query.isBlank()) "这一页还没有功能" else "没有找到「$query」"))
    val emptyShape = RoundedRectangle(20.dp, RoundedCornerStyle.Continuous)
    Box(Modifier.fillMaxWidth().heightIn(min = 140.dp)
            .clip(emptyShape)
            .background(ink.copy(alpha = 0.05f))
            .border(1.dp, ink.copy(alpha = 0.10f), emptyShape),
            contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 16.dp)) {
            IconVec(Icons.Rounded.Search, ink.copy(alpha = 0.45f), 26.dp)
            BasicText(emptyTitle, style = MwType.headline)
            if (onAsk != null) {
                Spacer(Modifier.height(4.dp))
                val askShape = Capsule(RoundedCornerStyle.Continuous)
                Box(Modifier.clip(askShape)
                        .background(ink.copy(alpha = 0.10f))
                        .border(1.dp, ink.copy(alpha = 0.18f), askShape)
                        .clickable(interactionSource = remember { MutableInteractionSource() },
                                indication = null, onClick = onAsk)
                        .padding(horizontal = 16.dp, vertical = 8.dp)) {
                    BasicText(mwText(emptyCtx, "让 AI 帮我找"), style = MwType.headline.copy(fontSize = 13.sp))
                }
            }
        }
    }
}

// ================================================================ 小件

/** 分类行的小图标：按板块名取，取不到就用文件夹。 */
internal object MwCategoryIcons {
    fun of(label: String): ImageVector = when {
        label.contains("全部") -> Icons.Rounded.Apps
        label.contains("本地") -> Icons.Rounded.PhoneAndroid
        label.contains("素材") || label.contains("视频") -> Icons.Rounded.Image
        label.contains("皮肤") || label.contains("头像") -> Icons.Rounded.Face
        label.contains("模型") || label.contains("粒子") -> Icons.Rounded.ViewInAr
        label.contains("材质") -> Icons.Rounded.Texture
        label.contains("建筑") -> Icons.Rounded.Foundation
        label.contains("命令") -> Icons.Rounded.Terminal
        label.contains("像素") -> Icons.Rounded.GridOn
        label.contains("音乐") -> Icons.Rounded.MusicNote
        label.contains("社区") -> Icons.Rounded.Groups
        label.contains("服务器") -> Icons.Rounded.Dns
        else -> Icons.Rounded.Folder
    }
}

/**
 * 入场编排：错峰 + 淡入 + 位移/缩放弹簧。整条曲线统一受 anim_easing / enter_overshoot 控制。
 *
 * `order` 只决定错峰（封顶 5），工具组用 `10 + i` 避开 STORY=5 / FOOTER=6 的 played 键。
 * `motion=false` 时一帧都不动，也不启动协程。
 */
@Composable
internal fun rememberMwEnter(
        order: Int,
        motion: Boolean,
        played: MutableSet<Int>,
        /** 动效幅度 50–150（主题 motion_scale），同时缩放时长/位移/刚度/缩放起点。 */
        scale: Int = 100,
): Modifier {
    // 组合期只读不写：played.add 挪进 LaunchedEffect，避免组合副作用。
    val first = remember(order) { !played.contains(order) }
    val play = motion && first
    val k = scale.coerceIn(50, 150) / 100f
    val mode = MwTokens.animEnter
    val damping = MwTokens.enterDamping
    val alpha = remember(order) { Animatable(if (play) 0f else 1f) }
    val shift = remember(order) { Animatable(if (play && mode == "rise") 14f * k else 0f) }
    val zoom = remember(order) { Animatable(if (play && mode == "zoom") 1f - 0.04f * k else 1f) }
    // 动画结束就撤掉 graphicsLayer：不播的、播完的区块不再常驻一层图层（减图层数=减合成开销）
    var active by remember(order) { mutableStateOf(play) }
    LaunchedEffect(order) {
        if (!play) {
            active = false
            return@LaunchedEffect
        }
        played.add(order)
        delay((order.coerceAtMost(5) * MwTokens.animStagger * k).toLong())
        val ease = when (MwTokens.animEasing) {
            "decel" -> androidx.compose.animation.core.LinearOutSlowInEasing
            else -> FastOutSlowInEasing
        }
        val dur = (MwTokens.animDuration * k).toInt().coerceIn(80, 700)
        // 弹性令牌同时作用于位移和缩放；spring 模式更大，standard/decel 按令牌值。
        val bouncy = MwTokens.animEasing == "spring"
        val d = if (bouncy) {
            (damping * 0.85f).coerceIn(0.45f, 0.95f)
        } else {
            damping.coerceIn(0.7f, 1f)
        }
        coroutineScope {
            launch {
                alpha.animateTo(1f, tween(dur, easing = ease))
            }
            launch {
                shift.animateTo(0f, spring(dampingRatio = d, stiffness = 320f / k))
            }
            launch {
                zoom.animateTo(1f, spring(
                        dampingRatio = d,
                        stiffness = (if (bouncy) 260f else 320f) / k))
            }
        }
        active = false
    }
    if (!active) {
        return Modifier
    }
    return Modifier.graphicsLayer {
        this.alpha = alpha.value
        translationY = shift.value
        scaleX = zoom.value
        scaleY = zoom.value
    }
}

/**
 * 工具组内部的逐行入场：组容器落位后，行再按 enter_row_stagger 依次上浮淡入。
 * 每组持有自己的 played 集合，滚回来不重播；错峰设为 0 时整组同时出现。
 */
@Composable
internal fun rememberMwItemEnter(
        rowIndex: Int,
        motion: Boolean,
        played: MutableSet<Int>,
        scale: Int = 100,
): Modifier {
    val key = rowIndex
    val first = remember(key) { !played.contains(key) }
    val play = motion && MwTokens.enterRowStagger > 0 && first
    val k = scale.coerceIn(50, 150) / 100f
    val alpha = remember(key) { Animatable(if (play) 0f else 1f) }
    val shift = remember(key) { Animatable(if (play) 10f * k else 0f) }
    // 播完即撤图层：长分组展开时几十行各带一层 graphicsLayer 是没必要的常驻合成开销
    var active by remember(key) { mutableStateOf(play) }
    LaunchedEffect(key) {
        if (!play) {
            active = false
            return@LaunchedEffect
        }
        played.add(key)
        delay((rowIndex.coerceAtMost(8) * MwTokens.enterRowStagger * k).toLong())
        val dur = (MwTokens.animDuration * 0.72f * k).toInt().coerceIn(80, 500)
        coroutineScope {
            launch {
                alpha.animateTo(1f, tween(dur, easing = FastOutSlowInEasing))
            }
            launch {
                shift.animateTo(0f, spring(
                        dampingRatio = MwTokens.enterDamping.coerceIn(0.6f, 1f),
                        stiffness = 380f / k))
            }
        }
        active = false
    }
    if (!active) {
        return Modifier
    }
    return Modifier.graphicsLayer {
        this.alpha = alpha.value
        translationY = shift.value
    }
}

/**
 * 面板内的小节标题：首页"全覆盖"后，节标题都住进各自的玻璃面板里，
 * 不再裸排在照片上（裸排的部分就是"没被玻璃盖住"的部分）。
 */
@Composable
internal fun MwPanelHeader(
        title: String,
        subtitle: String? = null,
        trailing: String? = null,
        onTrailing: (() -> Unit)? = null,
        accent: Color = MwTokens.accentDefault,
        /** 新春态：标题行右侧加一枚朱红方印（只在首页头部那一个面板传 true）。 */
        seal: Boolean = false,
) {
    // show_panel_header 关掉后卡片直接从第一行开始。
    if (!MwTokens.showPanelHeader) {
        return
    }
    // 组件样式钩子 sectionBar：强调条形态（bar/dot/none）/ 徽标 / 隐藏
    val secSt = pluginStyle("sectionBar")
    if (secSt.psRemove()) return
    val secBarStyle = secSt.psStr("style", MwTokens.sectionBarStyle)
    val secBadges = secSt.psAddTexts()
    val festival = MwFestival.active
    Row(Modifier.fillMaxWidth().padding(
            start = MwTokens.panelPad, end = 10.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically) {
        when (secBarStyle) {
            "dot" -> Box(Modifier.size(5.dp).background(accent, RoundedRectangle(3.dp)))
            "none" -> Unit
            else -> Box(Modifier.width(3.dp).height(14.dp)
                    .background(accent, RoundedRectangle(2.dp)))
        }
        Spacer(Modifier.width(8.dp))
        // 新春态：面板标题右侧挂一枚极小的回纹折角，给面板一个"线装书"的落款感
        if (festival) {
            NewYearCorner(Modifier.size(10.dp), corner = 5.dp, alpha = 0.45f)
            Spacer(Modifier.width(6.dp))
        }
        if (seal && festival) {
            if (newYearSpring) {
                // 春节：斗方「福」（菱形朱红金边）
                SpringFu(Modifier.size(22.dp), size = 22.dp)
            } else {
                NewYearSeal(Modifier.size(20.dp), size = 20.dp)
            }
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.weight(1f)) {
            BasicText(title, style = MwType.title.copy(fontSize = 15.sp),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (secBadges.isNotEmpty()) {
            MwStyleBadges(secBadges, MwTokens.ink)
            Spacer(Modifier.width(6.dp))
        }
        if (trailing != null) {
            val click = if (onTrailing != null) {
                Modifier.clickable(interactionSource = remember { MutableInteractionSource() },
                        indication = null, onClick = onTrailing)
            } else {
                Modifier
            }
            Row(click.padding(start = 12.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(trailing, style = MwType.caption.copy(
                        color = MwTokens.ink.copy(alpha = 0.62f), fontSize = 12.sp))
                if (onTrailing != null) {
                    IconVec(Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            MwTokens.ink.copy(alpha = 0.5f), 14.dp)
                }
            }
        }
    }
}

/**
 * 展示栏：内嵌视频轮播。
 *
 * 只用一个 WebView：轮播切视频 = 往同一个 WebView 里 load 下一条播放页地址，
 * 避免多个 WebView 叠加的内存与手势冲突；8 秒自动换片，圆点可点。
 * WebView 只允许加载两家官方播放器域名（VideoEmbed.isAllowedPlayerUrl 把关）。
 */
@Composable
internal fun MwVideoPanel(
        videos: List<Array<String>>,
        spec: MwTokens.Spec,
        tier: MwTier,
        bd: Backdrop,
        context: Context,
) {
    val page = remember { mutableIntStateOf(0) }
    val webview = remember { mutableStateOf<WebView?>(null) }
    val loaded = remember { mutableStateOf("") }
    // 容器比例跟着视频走：抖音以竖屏/方图为主，固定 16:9 会把画面裁得只剩半截
    val aspect = remember { mutableFloatStateOf(16f / 9f) }
    // 加载失败要在界面上说出来（「直接不加载」最忌讳的就是一片空白什么都不写）
    val fault = remember { mutableStateOf("") }

    MwGlassPanel(bd, spec, tier, Modifier.fillMaxWidth(),
            quality = MwGlassQuality.FULL, radius = spec.radius) {
        Column(Modifier.fillMaxWidth()) {
            MwPanelHeader("视频展示", null,
                    if (videos.size > 1) "${page.intValue + 1}/${videos.size}" else null,
                    null, spec.accent)
            // 容器比例完全跟随视频（全界面显示）：竖屏/方图给足高度，不再封顶裁画面
            Box(Modifier.fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .aspectRatio(aspect.floatValue)
                    .clip(RoundedRectangle(14.dp))) {
                AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            // 自定义触摸：按下就向上申请「不许父级拦截」——双保险，配合
                            // isNestedScrollingEnabled=false，视频框内的滚动/点击一定归 WebView
                            object : WebView(ctx) {
                                override fun onTouchEvent(ev: android.view.MotionEvent): Boolean {
                                    if (ev.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
                                        parent?.requestDisallowInterceptTouchEvent(true)
                                    }
                                    return super.onTouchEvent(ev)
                                }
                            }.apply {
                                settings.javaScriptEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = true
                                // 包装页走 file:// 直载（cacheDir），必须允许文件访问
                                settings.allowFileAccess = true
                                settings.allowContentAccess = false
                                settings.domStorageEnabled = true
                                // iframe 相对 file:// 父页是第三方上下文：WebView 默认不给
                                // 第三方 iframe 发 cookie，播放器可能因此拒绝渲染 → 打开
                                android.webkit.CookieManager.getInstance()
                                        .setAcceptThirdPartyCookies(this, true)
                                // 关键：WebView 默认参与嵌套滚动，播放器页的滚动手势会被
                                // 首页的滚动容器抢走（页面有滚动条却滚不动）。关掉嵌套滚动 =
                                // 视频框内的滚动归 WebView 自己，首页只在视频框外滚。
                                isNestedScrollingEnabled = false
                                // 不透明纯黑：视频没画出来时看得见「是黑的」而不是「透出玻璃」，
                                // 排查时这两种情况含义完全不同；黑也正是这套设计的底色
                                setBackgroundColor(android.graphics.Color.BLACK)
                                webChromeClient = object : android.webkit.WebChromeClient() {
                                    // 播放器右下角「全屏」：没有这个回调，点全屏是死的（12 分钟的
                                    // 视频塞在首页小框里不放全屏，等于没法看）
                                    override fun onShowCustomView(view: android.view.View,
                                            cb: android.webkit.WebChromeClient.CustomViewCallback) {
                                        val host = (context as? android.app.Activity)
                                                ?.window?.decorView as? android.widget.FrameLayout
                                        if (host == null || view.parent != null) {
                                            cb.onCustomViewHidden()
                                            return
                                        }
                                        videoFullCb = cb
                                        videoFullView = view
                                        host.addView(view, android.widget.FrameLayout
                                                .LayoutParams(-1, -1))
                                    }

                                    override fun onHideCustomView() {
                                        val v = videoFullView
                                        videoFullView = null
                                        (v?.parent as? android.view.ViewGroup)?.removeView(v)
                                        try {
                                            videoFullCb?.onCustomViewHidden()
                                        } catch (t: Throwable) {
                                        }
                                        videoFullCb = null
                                    }

                                    override fun onConsoleMessage(m: android.webkit.ConsoleMessage)
                                            : Boolean {
                                        // 只留错误类日志做线索，成功路径不写（否则会把真错误挤掉）
                                        val s = m.message() ?: ""
                                        if (lastVideoFault.startsWith("加载中")
                                                && (s.contains("error", true) || s.contains("fail", true)
                                                        || s.contains("denied", true) || s.contains("412")
                                                        || s.contains("352"))) {
                                            lastVideoFault = "页内报错 " + s.take(160)
                                        }
                                        return super.onConsoleMessage(m)
                                    }
                                }
                                // 播放器页面里会点到 snssdk1128://（抖音唤端）这类 scheme：
                                // 交给系统唤起对应 App，没装/被 ROM 拦就静默放弃（绝不让 WebView 报错页）
                                webViewClient = object : android.webkit.WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                            view: WebView,
                                            request: android.webkit.WebResourceRequest,
                                    ): Boolean {
                                        val scheme = request.url.scheme ?: return false
                                        val s = scheme.lowercase()
                                        // http(s) 与 WebView 自己的内部 scheme 一律放行
                                        if (s == "http" || s == "https" || s == "data" || s == "about"
                                                || s == "file" || s == "blob" || s == "javascript") {
                                            return false
                                        }
                                        // 其余（snssdk1128 / bilibili / intent / taobao…）都按唤端处理
                                        return try {
                                            view.context.startActivity(
                                                    android.content.Intent.parseUri(
                                                            request.url.toString(),
                                                            android.content.Intent.URI_INTENT_SCHEME)
                                                            .addFlags(
                                                                    android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                                            true
                                        } catch (t: Throwable) {
                                            true   // 没装就安静留着，不让它变成整页错误
                                        }
                                    }

                                    override fun onPageStarted(view: WebView, url: String?,
                                            favicon: android.graphics.Bitmap?) {
                                        super.onPageStarted(view, url, favicon)
                                        lastVideoFault = "加载中 " + (url?.take(70) ?: "空")
                                        fault.value = lastVideoFault
                                    }

                                    override fun onPageFinished(view: WebView, url: String?) {
                                        super.onPageFinished(view, url)
                                        if (lastVideoFault.startsWith("加载中")) {
                                            lastVideoFault = "页面已加载完，标题：" + view.title
                                        }
                                        fault.value = if (view.progress >= 100) "" else lastVideoFault
                                    }

                                    override fun onReceivedError(view: WebView,
                                            req: android.webkit.WebResourceRequest,
                                            err: android.webkit.WebResourceError) {
                                        super.onReceivedError(view, req, err)
                                        if (req.isForMainFrame) {
                                            lastVideoFault = "主文档失败 code=${err.errorCode} " +
                                                    "${err.description} host=${req.url?.host}"
                                            fault.value = lastVideoFault
                                        }
                                    }

                                    override fun onReceivedHttpError(view: WebView,
                                            req: android.webkit.WebResourceRequest,
                                            resp: android.webkit.WebResourceResponse) {
                                        super.onReceivedHttpError(view, req, resp)
                                        if (req.isForMainFrame) {
                                            lastVideoFault = "主文档 HTTP ${resp.statusCode} " +
                                                    "${resp.reasonPhrase} ${req.url}"
                                            fault.value = lastVideoFault
                                        }
                                    }

                                    override fun onReceivedSslError(view: WebView,
                                            handler: android.webkit.SslErrorHandler,
                                            error: android.net.http.SslError) {
                                        // 不放行：证书有问题就当失败写出来，让它可见而不是悄悄放行
                                        lastVideoFault = "SSL 错误 ${error.primaryError} " +
                                                "${error.url}"
                                        fault.value = lastVideoFault
                                        handler.cancel()
                                    }

                                    override fun onRenderProcessGone(view: WebView,
                                            detail: android.webkit.RenderProcessGoneDetail): Boolean {
                                        lastVideoFault = "WebView 渲染进程退出（内存不足或被系统杀）"
                                        fault.value = lastVideoFault
                                        return true
                                    }
                                }
                                webview.value = this
                                fault.value = ""
                                loadVideoUrl(videos[page.intValue][2],
                                        { aspect.floatValue = it }) { src ->
                                    applyVideo(this, src)
                                }
                                loaded.value = videos[page.intValue][2]
                            }
                        },
                        update = { wv ->
                            val want = videos[page.intValue][2]
                            if (loaded.value != want) {
                                loaded.value = want
                                lastVideoFault = ""
                                fault.value = ""
                                loadVideoUrl(want, { aspect.floatValue = it }) { src ->
                                    applyVideo(wv, src)
                                }
                            }
                        })
                // 诊断芯片：WebView 吃掉视频区的所有触摸，放一枚角标做「点击复制诊断」
                Box(Modifier.align(Alignment.TopEnd).padding(6.dp)
                        .clip(Capsule())
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable(interactionSource = remember { MutableInteractionSource() },
                                indication = null) {
                            copyVideoDiagnostics(context, webview.value,
                                    loaded.value, aspect.floatValue)
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp)) {
                    BasicText("诊断", style = MwType.badge.copy(color = Color.White))
                }
                // 加载状态/失败原因直接写在画面上：一片黑却什么都不说是最难查的
                if (fault.value.isNotEmpty()) {
                    BasicText(
                            fault.value,
                            modifier = Modifier.align(Alignment.BottomStart)
                                    .padding(8.dp)
                                    .clip(RoundedRectangle(8.dp))
                                    .background(Color.Black.copy(alpha = 0.78f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MwType.badge.copy(color = Color(0xFFFFC9C9)),
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            if (videos.size > 1) {
                Row(Modifier.fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically) {
                    for (i in videos.indices) {
                        val on = i == page.intValue
                        Box(Modifier
                                .padding(horizontal = 4.dp)
                                .size(if (on) 8.dp else 6.dp)
                                .clip(Capsule())
                                .background(if (on) spec.accent
                                else Color.White.copy(alpha = 0.30f))
                                .clickable(interactionSource = remember { MutableInteractionSource() },
                                        indication = null) { page.intValue = i })
                    }
                }
            }
        }
    }

    // 自动轮播：8 秒换下一条（ui_motion=0 关掉）
    if (videos.size > 1 && spec.motion) {
        LaunchedEffect(videos.size) {
            while (true) {
                // 轮播间隔也跟全局幅度走：动效调快时换页更勤，调慢时更从容。
                delay((8000f / MwTokens.motionScaleK).toLong())
                page.intValue = (page.intValue + 1) % videos.size
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            webview.value?.stopLoading()
            webview.value?.onPause()
        }
    }
}

/**
 * 陀螺仪高光：一道隐隐约约的白光铺在背景上，手机往哪边倾，光就往哪边照。
 *
 * 实现要点（这是它"不卡"的原因）：光斑是预画的径向渐变，动的是 `graphicsLayer` 的
 * **transform** —— 传感器事件只挪图层，不触发背板重录，玻璃照常按同一帧采样。
 * `MwTilt` 是加速度计低通（不漂、不用权限），静止在阈值内时高光停在中间。
 * 强度刻意压到 9%：是"隐约能看见"，不是"很明显"。
 */
@Composable
internal fun BoxScope.MwGyroGlow(tilt: MwTilt?, enabled: Boolean) {
    if (!enabled) {
        return
    }
    Box(Modifier.matchParentSize()
            .graphicsLayer {
                translationX = (tilt?.x ?: 0f) * size.width * 0.30f
                translationY = (tilt?.y ?: 0f) * size.height * 0.18f
            }
            .drawBehind {
                // 强度来自主题 gyro_strength（0 = 完全不画光）
                val a = 0.09f * MwTokens.gyroScale
                if (a <= 0f) {
                    return@drawBehind
                }
                drawRect(Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = a), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.42f),
                        radius = size.width * 0.62f))
            })
}

/** 照片上的文字要一层很轻的投影，深色压暗影、浅色压微亮边。 */
internal fun textShadow(): TextShadow = if (MwTokens.isDark) {
    TextShadow(
            color = Color.Black.copy(alpha = 0.55f),
            offset = Offset(0f, 1.5f),
            blurRadius = 6f)
} else {
    TextShadow(
            color = Color.White.copy(alpha = 0.45f),
            offset = Offset(0f, 1f),
            blurRadius = 3f)
}

/** 浅色模式背板：柔和天光渐变 + 三团低饱和淡彩光斑 + 轻薄景色纹理，让液态玻璃透镜产生真实折射。 */
@Composable
internal fun MwLightSceneBackdrop(spec: MwTokens.Spec, photoVer: Long, context: Context) {
    // 新春态：浅色背景换成「宣纸 + 朱砂 / 鎏金暖晕」，不再铺冷蓝天光与三团蓝紫青
    if (spec.festival) {
        val cinnabar = Color(com.mineways.newyear.FestivalTheme.accent(false))
        val gilt = Color(com.mineways.newyear.FestivalTheme.gilt(false))
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
                    Color(0xFFF6F1E7),
                    Color(0xFFFBF7EF),
                    Color(0xFFF2EBDD)))))
            Box(Modifier.fillMaxSize().drawBehind {
                drawCircle(
                        brush = Brush.radialGradient(
                                listOf(cinnabar.copy(alpha = 0.10f), Color.Transparent),
                                center = Offset(size.width * 0.14f, size.height * 0.10f),
                                radius = size.width * 0.74f),
                        center = Offset(size.width * 0.14f, size.height * 0.10f),
                        radius = size.width * 0.74f)
                drawCircle(
                        brush = Brush.radialGradient(
                                listOf(gilt.copy(alpha = 0.13f), Color.Transparent),
                                center = Offset(size.width * 0.88f, size.height * 0.34f),
                                radius = size.width * 0.68f),
                        center = Offset(size.width * 0.88f, size.height * 0.34f),
                        radius = size.width * 0.68f)
                drawCircle(
                        brush = Brush.radialGradient(
                                listOf(cinnabar.copy(alpha = 0.07f), Color.Transparent),
                                center = Offset(size.width * 0.30f, size.height * 0.88f),
                                radius = size.width * 0.72f),
                        center = Offset(size.width * 0.30f, size.height * 0.88f),
                        radius = size.width * 0.72f)
            })
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
                    Color(0xFFF8F3E9).copy(alpha = 0.34f),
                    Color(0xFFFCF8F0).copy(alpha = 0.18f),
                    Color(0xFFF1E9D9).copy(alpha = 0.38f)))))
        }
        return
    }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
                Color(0xFFDDE9FA),
                Color(0xFFEEF3FC),
                Color(0xFFE3ECFA)))))
        if (spec.flow) {
            val cloudBg = remember(photoVer) {
                com.mineways.cloud.CloudAssets.backgroundBitmap(context)
            }
            if (cloudBg != null) {
                Image(
                        bitmap = cloudBg.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.30f,
                        modifier = Modifier.fillMaxSize())
            } else {
                Image(
                        painter = painterResource(R.drawable.mw_bg),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.28f,
                        modifier = Modifier.fillMaxSize())
            }
            Box(Modifier.fillMaxSize().drawBehind {
                drawCircle(
                        brush = Brush.radialGradient(
                                listOf(Color(0x6678B4FF), Color.Transparent),
                                center = Offset(size.width * 0.16f, size.height * 0.12f),
                                radius = size.width * 0.72f),
                        center = Offset(size.width * 0.16f, size.height * 0.12f),
                        radius = size.width * 0.72f)
                drawCircle(
                        brush = Brush.radialGradient(
                                listOf(Color(0x52C09CFF), Color.Transparent),
                                center = Offset(size.width * 0.88f, size.height * 0.36f),
                                radius = size.width * 0.68f),
                        center = Offset(size.width * 0.88f, size.height * 0.36f),
                        radius = size.width * 0.68f)
                drawCircle(
                        brush = Brush.radialGradient(
                                listOf(Color(0x4D7CE0C8), Color.Transparent),
                                center = Offset(size.width * 0.30f, size.height * 0.86f),
                                radius = size.width * 0.74f),
                        center = Offset(size.width * 0.30f, size.height * 0.86f),
                        radius = size.width * 0.74f)
            })
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
                    Color(0xFFF2F6FC).copy(alpha = 0.42f),
                    Color(0xFFF7FAFF).copy(alpha = 0.26f),
                    Color(0xFFEAF0FA).copy(alpha = 0.46f)))))
        }
    }
}

@Composable
internal fun MwSectionTitle(
        title: String,
        subtitle: String? = null,
        trailing: String? = null,
        onTrailing: (() -> Unit)? = null,
        accent: Color = MwTokens.accentDefault,
) {
    Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
        // 3dp 强调色短条：ui_accent 在 Compose 侧最直观的落点
        Box(Modifier.width(3.dp).height(14.dp).background(accent, RoundedRectangle(2.dp)))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            BasicText(title, style = MwType.title.copy(fontSize = 16.sp, shadow = textShadow()),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrEmpty()) {
                BasicText(subtitle, style = MwType.caption.copy(
                        color = MwTokens.ink.copy(alpha = 0.6f), shadow = textShadow()),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp))
            }
        }
        if (trailing != null) {
            val click = if (onTrailing != null) {
                Modifier.clickable(interactionSource = remember { MutableInteractionSource() },
                        indication = null, onClick = onTrailing)
            } else {
                Modifier
            }
            Row(click.padding(start = 12.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(trailing, style = MwType.caption.copy(
                        color = MwTokens.ink.copy(alpha = 0.62f), fontSize = 12.sp,
                        shadow = textShadow()))
                if (onTrailing != null) {
                    IconVec(Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            MwTokens.ink.copy(alpha = 0.5f), 14.dp)
                }
            }
        }
    }
}

@Composable
internal fun IconVec(vector: ImageVector, tint: Color, size: Dp = 18.dp,
        modifier: Modifier = Modifier) {
    // 图标着色策略（主题 icon_tint）在令牌层统一裁决：original 原样、text 跟随文字主色、
    // accent 跟随强调色。放在这里而不是每个调用点，才不会出现"首页变了、关于页没变"。
    Image(imageVector = vector, contentDescription = null,
            modifier = modifier.size(size),
            colorFilter = ColorFilter.tint(MwTokens.tintFor(tint)))
}

/**
 * 单元格图标：插件 / 主题包换过图（cell.iconPath 非空）就画那张图，否则还是原来的 vector。
 * 尺寸与着色口径跟 IconRes 保持一致，换图不会让列表节奏变样。
 */
@Composable
internal fun IconCell(cell: MwCell, tint: Color, size: Dp) {
    val path = cell.iconPath
    if (!path.isNullOrEmpty()) {
        val bmp = remember(path) {
            runCatching {
                android.graphics.BitmapFactory.decodeFile(path)?.asImageBitmap()
            }.getOrNull()
        }
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier.size(size),
                colorFilter = ColorFilter.tint(MwTokens.tintFor(tint)),
            )
            return
        }
    }
    IconRes(cell.iconRes, tint, size)
}

@Composable
internal fun IconRes(id: Int, tint: Color, size: Dp = 20.dp,
        modifier: Modifier = Modifier) {
    if (id == 0) {
        IconVec(Icons.Rounded.Apps, tint, size, modifier)
    } else {
        Image(painter = painterResource(id), contentDescription = null,
                modifier = modifier.size(size),
                colorFilter = ColorFilter.tint(MwTokens.tintFor(tint)))
    }
}

/**
 * 首页的「故事墙」横幅。
 *
 * 设计上刻意和工具卡片拉开距离，但只占一条窄条：
 *  · 金色竖条 + 金色标题（工具卡片全是白字，一眼能认出来是"另一类东西"）；
 *  · 高度只有工具卡片的一半，不抢视线；
 *  · 竖条有一点点呼吸，`ui_motion=0` 或低端机时是静态的。
 */
@Composable
private fun MwStoryBanner(
        spec: MwTokens.Spec,
        tier: MwTier,
        bd: Backdrop?,
        onClick: () -> Unit,
) {
    val accent = if (MwTokens.isDark) Color(0xFFFFC86B) else Color(0xFFB7791F)
    val glow: Float = if (spec.motion) {
        val t = rememberInfiniteTransition(label = "story")
        val a by t.animateFloat(
                initialValue = 0.35f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                        animation = tween(2200, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse),
                label = "storyGlow")
        a
    } else {
        1f
    }

    val storyCoords = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }
    val storyRect = remember { android.graphics.Rect() }
    val storyCtx = androidx.compose.ui.platform.LocalContext.current
    MwGlassPanel(bd, spec, tier, Modifier.fillMaxWidth()
            .onGloballyPositioned { storyCoords[0] = it },
            quality = MwGlassQuality.LITE, radius = spec.radius, onClick = {
                armShared(storyCtx, storyCoords[0], storyRect)
                onClick()
            }) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.width(3.dp).height(28.dp).clip(Capsule(RoundedCornerStyle.Continuous))
                    .background(accent.copy(alpha = 0.45f + 0.55f * glow)))
            Column(Modifier.weight(1f)) {
                BasicText("故事墙",
                        style = MwType.headline.copy(fontSize = 14.sp, color = accent))
            }
            BasicText("›",
                    style = MwType.headline.copy(fontSize = 22.sp,
                            color = MwTokens.ink.copy(alpha = 0.42f)))
        }
    }
}

private fun filterBlocks(blocks: List<MwBlock>, query: String): List<MwBlock> {
    if (query.isBlank()) {
        return blocks
    }
    val q = query.trim().lowercase()
    val out = ArrayList<MwBlock>()
    for (b in blocks) {
        val kept = ArrayList<MwCell>()
        for (c in b.cells) {
            if ((c.title + " " + c.sub).lowercase().contains(q)) {
                kept.add(c)
            }
        }
        if (kept.isNotEmpty()) {
            val copy = MwBlock()
            copy.title = b.title
            copy.subtitle = b.subtitle
            copy.trailing = kept.size.toString() + " 项"
            copy.grid = b.grid
            copy.expandable = b.expandable
            copy.cells = kept
            out.add(copy)
        }
    }
    return out
}

// ================================================================ 玻璃面板

enum class MwGlassQuality {
    FULL,
    LITE,
}

/**
 * 一块液态玻璃。参数沿用技能规范：blur 2dp、lens 12/24、高光 0.15 / 阴影 0.08 / 内阴影 4dp·0.1。
 *
 * lens 提到 16/32：背后是真实照片（星星/山脊），折射深一点才看得出来；形状最小圆角 ≥20dp，
 * 16dp 的折射高度安全。色散只给顶栏、搜索条（HIGH 档）。
 */
@Composable
fun MwGlassPanel(
        bd: Backdrop?,
        spec: MwTokens.Spec,
        tier: MwTier,
        modifier: Modifier = Modifier,
        quality: MwGlassQuality = MwGlassQuality.FULL,
        radius: Dp = spec.radius,
        tint: Color = Color.Unspecified,
        chromatic: Boolean = false,
        liquid: Boolean = false,
        onClick: (() -> Unit)? = null,
        /** 调用点直接指定形状（搜索框要跟 search_style 走，不能按 radius 推）。 */
        shapeOverride: Shape? = null,
        /** 组件样式钩子 home.card：底色覆盖（Unspecified = 用默认玻璃底色）。 */
        fillOverride: Color = Color.Unspecified,
        /** 组件样式钩子 home.card：不透明度百分比 0..100（<0 = 不覆盖）。 */
        alphaOverride: Float = -1f,
        content: @Composable BoxScope.() -> Unit,
) {
    // 胶囊（radius≥100）用连续曲率胶囊；其余走主题圆角风格。
    val shape = shapeOverride
            ?: if (radius >= 100.dp) Capsule(RoundedCornerStyle.Continuous) else MwTokens.shape(radius)
    // 主题 glass_quality 可以强制全效果 / 省合成，压过调用点传的 quality。
    val effQuality = when (MwTokens.glassQualityOverride) {
        "full" -> MwGlassQuality.FULL
        "lite" -> MwGlassQuality.LITE
        else -> quality
    }
    // 主题玻璃染色：调用点没指定 tint 时用主题那支。
    val effTint = if (tint.isSpecified) tint else MwTokens.panelTint
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed && spec.motion) 1f else 0f,
            MwGlass.Press, label = "mw-glass-press")
    val dark = MwTokens.isDark
    val glassOn = bd != null && spec.glass && tier != MwTier.FLAT && MwGlass.supported()
    val click = if (onClick != null) {
        Modifier.clickable(interactionSource = src, indication = null, onClick = onClick)
    } else {
        Modifier
    }
    val base = if (fillOverride.isSpecified) {
        val a = if (alphaOverride >= 0f) (alphaOverride / 100f).coerceIn(0f, 1f)
        else fillOverride.alpha
        fillOverride.copy(alpha = a)
    } else if (effTint.isSpecified) {
        (if (dark) Color(0xFF0A0C12).copy(alpha = 0.40f) else Color.White.copy(alpha = 0.84f))
                .compositeOver(effTint)
    } else {
        if (dark) Color(0xFF0A0C12).copy(alpha = 0.40f) else Color.White.copy(alpha = 0.84f)
    }
    val flatBorder = if (dark) Color.White.copy(alpha = 0.10f * MwTokens.glassEdge)
    else Color(0xFF0F172A).copy(alpha = 0.10f * MwTokens.glassEdge)

    if (!glassOn) {
        Box(modifier.clip(shape).background(base)
                .then(if (MwTokens.cardBorder > 0.dp) {
                    Modifier.border(MwTokens.cardBorder, flatBorder, shape)
                } else {
                    Modifier
                })
                .then(click),
                content = content)
        return
    }

    val surface: DrawScope.() -> Unit = {
        if (fillOverride.isSpecified) {
            val a = if (alphaOverride >= 0f) (alphaOverride / 100f).coerceIn(0f, 1f)
            else fillOverride.alpha
            drawRect(fillOverride.copy(alpha = a))
            drawRect(Brush.verticalGradient(listOf(
                    Color.White.copy(alpha = (if (dark) 0.05f else 0.18f) + 0.05f * press),
                    Color.Transparent), startY = 0f, endY = size.height * 0.38f))
        } else if (dark) {
            drawRect(Color(0xFF0A0C12).copy(alpha = 0.34f))
            drawRect(Brush.verticalGradient(listOf(
                    Color.White.copy(alpha = 0.05f + 0.05f * press),
                    Color.Transparent), startY = 0f, endY = size.height * 0.38f))
        } else {
            // 浅色清透液态玻璃：低不透明度白纱（24%）+ 顶部高光反光，让透镜折射与色散真正显现
            drawRect(Color.White.copy(alpha = 0.24f))
            drawRect(Brush.verticalGradient(listOf(
                    Color.White.copy(alpha = 0.38f + 0.12f * press),
                    Color.Transparent), startY = 0f, endY = size.height * 0.45f))
        }
        if (effTint.isSpecified) {
            drawRect(effTint.copy(alpha = 0.16f))
        }
    }
    val sheen: ((androidx.compose.ui.graphics.GraphicsLayerScope.() -> Unit))? =
            if (liquid && spec.motion) {
                {
                    val k = 1f - 0.014f * press
                    scaleX = k
                    scaleY = k
                }
            } else {
                null
            }
    val m = if (effQuality == MwGlassQuality.LITE) {
        modifier.drawPlainBackdrop(
                backdrop = bd,
                shape = { shape },
                effects = {
                    vibrancy()
                    if (!dark) {
                        colorControls(brightness = 0.03f, contrast = 1.06f, saturation = 1.25f)
                    }
                    blur(maxOf(6.dp, spec.blurDp).toPx())
                },
                layerBlock = sheen,
                onDrawSurface = surface,
        )
    } else {
        modifier.drawBackdrop(
                backdrop = bd,
                shape = { shape },
                effects = {
                    vibrancy()
                    if (!dark) {
                        colorControls(brightness = 0.03f, contrast = 1.06f, saturation = 1.25f)
                    }
                    blur(spec.blurDp.toPx())
                    val refr = if (radius >= 100.dp) minOf(16.dp, spec.refractDp)
                    else minOf(spec.refractDp, radius)
                    lens(refr.toPx(), spec.refractDp.toPx(),
                            chromaticAberration = chromatic && MwTokens.glassChroma &&
                                    tier == MwTier.HIGH)
                },
                highlight = {
                    Highlight(
                            width = if (dark) 0.8f.dp else 1.1f.dp,
                            blurRadius = 0.4f.dp,
                            alpha = (if (dark) (0.18f + 0.40f * press) else (0.82f + 0.16f * press)) * MwTokens.glassEdge,
                            style = HighlightStyle.Default(angle = -2.356f, falloff = 1.5f))
                },
                shadow = {
                    Shadow(
                            radius = if (dark) 12.dp else 16.dp,
                            alpha = (if (dark) (0.10f + 0.24f * press) else (0.12f + 0.10f * press)) * MwTokens.glassShadow)
                },
                innerShadow = {
                    InnerShadow(radius = 4f.dp + 8f.dp * press,
                            alpha = if (dark) (0.12f + 0.30f * press) else (0.07f + 0.09f * press))
                },
                layerBlock = sheen,
                onDrawSurface = surface,
        )
    }
    Box(m.then(click)) {
        content()
        // 新春态：面板上沿一道 1dp 鎏金饰线（中央小云头 + 两端回纹收口）。
        // 只做「上沿」不做整圈边框 —— 整圈会像红框发票；饰线不拦触摸。
        if (spec.festival && radius < 100.dp && newYearMotifOn) {
            NewYearPanelTrim(Modifier.fillMaxWidth(), shapeRadius = radius,
                    alpha = if (dark) 0.30f else 0.24f)
        }
    }
}

/**
 * 展示栏唯一的加载方式：**把各家官方「复制嵌入代码」给的那段 iframe 原样放进一个宿主页里** ——
 * 也就是任何网站嵌 B 站/抖音视频的标准做法。不做直链抓取，不重写它们的参数。
 *
 * 为什么必须是 iframe 嵌入而不是把播放器地址当顶层页面打开：实测 B 站对**顶层导航**会 302 到
 * `/blackboard/webplayer/mbplayer.html`（手机版页面），那份页面在这台 WebView 里数据全通
 * （readyState=4、时长、直链都有）却不画画面；作为 iframe 嵌入才是它设计出来的用法。
 * iframe 的尺寸用 JS 赋像素：这台 WebView 会把 `aspect-ratio` / `min()` / `calc()` 量成 0
 * （抖音那轮用诊断芯片证实过），而容器比例已经跟着视频真实宽高，铺满即可、不用再加减。
 */
private fun applyVideo(wv: WebView, src: String) {
    val html = """<!DOCTYPE html><html><head>
<meta name="viewport" content="width=device-width,initial-scale=1">
<style>html,body{margin:0;padding:0;height:100%;background:rgb(0,0,0);overflow:hidden}
#box{position:absolute;left:0;top:0;right:0;bottom:0}
iframe{border:0;position:absolute;left:0;top:0}</style></head>
<body><div id="box"><iframe src="$src" scrolling="no" frameborder="no" framespacing="0"
 allowfullscreen="true" referrerpolicy="origin"
 onload="window.__iframeOk=1" onerror="window.__iframeErr=1"></iframe></div>
<script>
window.__boot=1;
function vp(){var v=window.visualViewport;return [Math.round(v&&v.width||window.innerWidth||0),
 Math.round(v&&v.height||window.innerHeight||document.documentElement.clientHeight||0)]}
function size(){try{var f=document.querySelector('iframe');if(!f){window.__noIframe=1;return}
 var s=vp();if(!s[0]||!s[1]){setTimeout(size,120);return}
 f.style.width=s[0]+'px';f.style.height=s[1]+'px';window.__fit=s[0]+'x'+s[1];}
 catch(e){window.__jsError=String(e)}}
function tell(msg){var d=document.createElement('div');
 d.style.cssText='position:absolute;left:0;top:0;right:0;bottom:0;color:#fff;font-size:13px;'
 +'display:flex;align-items:center;justify-content:center;text-align:center;padding:10px;'
 +'background:rgb(0,0,0);pointer-events:none;line-height:1.5';
 d.textContent=msg;document.body.appendChild(d);window.__told=msg}
size();
setTimeout(size,150);setTimeout(size,500);setTimeout(size,1200);
window.addEventListener('resize',size);
window.addEventListener('message',function(){size()});
// 3.5 秒后还立不起来，就把现场写在视频区里（不等日志、不靠截图）
setTimeout(function(){size();var f=document.querySelector('iframe');
 var r=f?f.getBoundingClientRect():[0,0,0,0,0,0];
 if(!window.__iframeOk){tell('官方播放器没响应：iframe 没有触发加载（网络被拦 / 地址失效？）');return}
 if(!f||r.width<8||r.height<8){tell('播放器加载了但没立起来：'+Math.round(r?r.width:0)+'x'
  +Math.round(r?r.height:0)+' 视口'+vp()[0]+'x'+vp()[1]+' 脚本'+(window.__boot?'跑了':'没跑'))}
},3500);
</script></body></html>"""
    writeWrapperAndLoad(wv, html, src)
}

private fun writeWrapperAndLoad(wv: WebView, html: String, fallbackUrl: String) {
    try {
        val f = java.io.File(wv.context.cacheDir, "player_embed.html")
        java.io.FileWriter(f).use { it.write(html) }
        wv.loadUrl("file://" + f.absolutePath)
    } catch (t: Throwable) {
        wv.loadUrl(fallbackUrl)   // 写文件失败就直载，宁可画面不完美不能没视频
    }
}

/** 抓分享页：返回（正文, Set-Cookie 里的 ttwid）。第一跳分享页自己会种 ttwid。 */
private fun fetchDouyinShare(share: String, cookie: String?): Pair<String, String?> {
    var ttwid: String? = null
    val conn = java.net.URL(share).openConnection() as java.net.HttpURLConnection
    try {
        conn.connectTimeout = 8000
        conn.readTimeout = 10000
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("User-Agent", DOUYIN_UA)
        if (cookie != null) conn.setRequestProperty("Cookie", cookie)
        conn.responseCode
        for ((k, v) in conn.headerFields) {
            if (k != null && k.equals("set-cookie", ignoreCase = true)) {
                for (c in v) {
                    val pair = c.substringBefore(';').trim()
                    if (pair.startsWith("ttwid=")) ttwid = pair
                }
            }
        }
        val body = conn.inputStream.use { it.readBytes().decodeToString() }
        return body to ttwid
    } finally {
        conn.disconnect()
    }
}

/**
 * 「诊断」芯片：把视频加载链的现场状态整段复制到剪贴板（他报「黑屏」时贴回来定位）。
 * 收集：目标地址、容器比例、ttwid cookie 有无、WebView 版本、页面 url/title/进度/内容高度、
 * 包装文件的存在与开头 300 字节。
 */
/** 诊断用：最近一次 ttwid 预取的结果。 */
private var lastPrewarmStatus: String = "未运行"

/** 诊断用：视频 WebView 最近一次加载状态/失败原因（主线程读写）。 */
private var lastVideoFault: String = ""

/** 播放器全屏用：退出全屏时要回给 WebView 的那个回调。 */
private var videoFullCb: android.webkit.WebChromeClient.CustomViewCallback? = null

/** 播放器全屏用：盖在 decor 上的那个视图，退出时按它摘下来。 */
private var videoFullView: android.view.View? = null

private fun copyVideoDiagnostics(context: Context, wv: WebView?, loaded: String, aspect: Float) {
    // WebView 的所有 getter 都必须在主线程调（后台线程调用会直接抛 RuntimeException）
    android.os.Handler(android.os.Looper.getMainLooper()).post {
        val sb = StringBuilder()
        try {
            sb.append("loaded=").append(loaded).append('\n')
            sb.append("aspect=").append(aspect).append('\n')
            sb.append("prewarm=").append(lastPrewarmStatus).append('\n')
            sb.append("fault=").append(lastVideoFault).append('\n')
            sb.append("ua=").append(if (wv == null) "无 WebView" else {
                val uaNow = wv.settings.userAgentString ?: ""
                (if (uaNow.contains("; wv")) "仍带 wv 标记" else "浏览器 UA") + " len=" + uaNow.length
            }).append('\n')
            try {
                val ck = android.webkit.CookieManager.getInstance()
                        .getCookie("https://open.douyin.com/")
                sb.append("cookie=").append(
                        if (ck != null && ck.contains("ttwid")) "ttwid有(" +
                                (ck?.length ?: 0) + "B)" else "ttwid无 raw=" + (ck ?: "空")).append('\n')
            } catch (t: Throwable) {
                sb.append("cookie=读取失败 ").append(t.javaClass.simpleName).append('\n')
            }
            try {
                val pi = context.packageManager.getPackageInfo("com.google.android.webview", 0)
                sb.append("wvVer=").append(pi.versionName).append('\n')
            } catch (t: Throwable) {
                sb.append("wvVer=未知\n")
            }
            if (wv == null) {
                sb.append("wv=null\n")
            } else {
                sb.append("wv.url=").append(wv.url).append('\n')
                sb.append("wv.progress=").append(wv.progress).append('\n')
                sb.append("wv.contentHeight=").append(wv.contentHeight).append('\n')
                sb.append("wv.size=").append(wv.width).append('x').append(wv.height).append('\n')
                sb.append("wv.layer=").append(wv.layerType).append('\n')
            }
            val f = java.io.File(context.cacheDir, "player_embed.html")
            sb.append("wrapper.exists=").append(f.exists())
            if (f.exists()) {
                sb.append(" len=").append(f.length()).append('\n')
            }
            // 页面内部：iframe（抖音包装页）与 video（B 站直载）都探一遍，谁在、多大、有没有报错
            if (wv != null) {
                wv.evaluateJavascript(
                        "(function(){var f=document.querySelector('iframe');" +
                                "var v=document.querySelector('video');" +
                                "var r=f?f.getBoundingClientRect():null;" +
                                "return JSON.stringify({n:document.querySelectorAll('iframe').length," +
                                "ok:window.__iframeOk===1,err:window.__iframeErr===1," +
                                "iw:window.innerWidth,ih:window.innerHeight,fit:window.__fit||'未执行'," +
                                "w:r?Math.round(r.width):0,h:r?Math.round(r.height):0," +
                                "boot:window.__boot===1,noIf:window.__noIframe===1," +
                                "jsErr:(window.__jsError||'').slice(0,80)," +
                                "told:(window.__told||'').slice(0,70)," +
                                "istyle:f?(f.getAttribute('style')||'未写尺寸').slice(0,60):''," +
                                "url:location.href.slice(0,110),title:(document.title||'').slice(0,40)," +
                                "vid:!!v,vready:v?v.readyState:-1,verr:v&&v.error?v.error.code:0," +
                                "vdur:v?v.duration:-1,vcur:v?v.currentTime:-1," +
                                "vr:v?(function(){var r=v.getBoundingClientRect();" +
                                "return Math.round(r.width)+'x'+Math.round(r.height)+'@'+Math.round(r.left)+','+Math.round(r.top)})():''," +
                                "pr:v&&v.parentElement?(function(){var r=v.parentElement.getBoundingClientRect();" +
                                "return Math.round(r.width)+'x'+Math.round(r.height)})():''," +
                                "cs:v?(function(){var c=getComputedStyle(v);" +
                                "return c.display+'/'+c.visibility+'/'+c.opacity+'/'+c.objectFit})():''," +
                                "vw:v?v.videoWidth:0,vh:v?v.videoHeight:0," +
                                "vis:document.visibilityState," +
                                "vsrc:v?(v.currentSrc||v.src||'').slice(0,70):''," +
                                "txt:(document.body?document.body.innerText:'')" +
                                ".replace(/\\s+/g,' ').slice(0,140)});})()",
                ) { result ->
                    val extra = sb.toString() + "\npage=" +
                            result.removeSurrounding("\"").replace("\\\"", "\"")
                    try {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE)
                                as android.content.ClipboardManager
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("video-diag", extra))
                        android.widget.Toast.makeText(context, "诊断已复制，发给开发者",
                                android.widget.Toast.LENGTH_SHORT).show()
                    } catch (t: Throwable) {
                    }
                }
                return@post
            }
        } catch (t: Throwable) {
            sb.append("diagErr=").append(t.javaClass.name).append(':').append(t.message).append('\n')
        }
        try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE)
                    as android.content.ClipboardManager
            cm.setPrimaryClip(android.content.ClipData.newPlainText("video-diag", sb.toString()))
            android.widget.Toast.makeText(context, "诊断已复制，发给开发者",
                    android.widget.Toast.LENGTH_SHORT).show()
        } catch (t: Throwable) {
        }
    }
}

/**
 * 加载前置（后台线程跑，完了回主线程交给 [go]）。**不改写、不替换官方嵌入地址**，只做两件配套事：
 *  · **ttwid 预取**：抖音侧对没有 ttwid cookie 的请求会 SSR 出「视频只能在抖音观看」的兜底页
 *    （实测），所以先 HTTP 跳一次分享页，把 Set-Cookie 里的 ttwid 写进 CookieManager。
 *  · **真实宽高**：问开放平台 `get_iframe_by_video`（官方接口、无需权限）要 `video_width/height`
 *    回报 [onAspect] —— 抖音以竖屏/方图为主，容器固定 16:9 会把画面裁掉半截。
 * B 站的官方嵌入码本身就是 16:9，不需要预取。任一环节失败都只是不预取，绝不阻塞加载。
 */
private fun loadVideoUrl(url: String, onAspect: (Float) -> Unit, go: (String) -> Unit) {
    val host = runCatching { android.net.Uri.parse(url).host ?: "" }.getOrDefault("")
    if (!host.contains("douyin")) {
        go(url)
        return
    }
    val vid = Regex("vid=(\\d{6,})").find(url)?.groupValues?.get(1).orEmpty()
    Thread {
        // 只为拿 ttwid cookie（短链/分享页那条路要用），视频本身仍走官方嵌入地址。
        var ttwid = ""
        if (vid.isNotEmpty()) {
            try {
                val share = "https://www.iesdouyin.com/share/video/" + vid + "/"
                ttwid = fetchDouyinShare(share, null).second.orEmpty()
                lastPrewarmStatus = "ttwid=" + (if (ttwid.isEmpty()) "无（响应里没给）" else "有")
            } catch (t: Throwable) {
                lastPrewarmStatus = "分享页失败:" + t.javaClass.simpleName
            }
        }
        // 官方 API 拿真实宽高（video_width / video_height），换算容器比例
        var ratio = 0f
        if (vid.isNotEmpty()) {
            try {
                val api = java.net.URL("https://open.douyin.com/api/douyin/v1/video/"
                        + "get_iframe_by_video?video_id=" + vid)
                        .openConnection() as java.net.HttpURLConnection
                api.connectTimeout = 8000
                api.readTimeout = 8000
                api.setRequestProperty("User-Agent", DOUYIN_UA)
                api.responseCode
                val body = api.inputStream.readBytes().decodeToString()
                api.disconnect()
                val w = Regex("\"video_width\"\\s*:\\s*(\\d+)").find(body)
                        ?.groupValues?.get(1)?.toFloatOrNull() ?: 0f
                val h = Regex("\"video_height\"\\s*:\\s*(\\d+)").find(body)
                        ?.groupValues?.get(1)?.toFloatOrNull() ?: 0f
                if (w > 0f && h > 0f) {
                    ratio = (w / h).coerceIn(0.5f, 2.0f)
                }
            } catch (t: Throwable) {
            }
        }
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            try {
                val cm = android.webkit.CookieManager.getInstance()
                if (ttwid.isNotEmpty()) {
                    // setCookie 不带 Domain 属性 = host-only，必须每个要用的域各写一份
                    cm.setCookie("https://www.iesdouyin.com", ttwid)
                    cm.setCookie("https://open.douyin.com", ttwid)
                    cm.setCookie("https://www.douyin.com", ttwid)
                }
                cm.flush()
            } catch (t: Throwable) {
            }
            if (ratio > 0f) {
                onAspect(ratio)
            }
            go(url)
        }
    }.start()
}

private const val DOUYIN_UA =
        "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/120 Mobile Safari/537.36"
