package com.mineways.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.shapes.RoundedRectangle
import com.mineways.R

/**
 * 两个屏的入口：
 *  · [MwTabScreen] —— 全部 / 免费 / 白名单功能 / 限制，四个页签共用 [MwHomeScreen]；
 *  · [MwAboutScreen] —— 关于页，沿用同一张照片背景与同一枚顶栏玻璃。
 *
 * 判定一个字节都不做：点哪、能不能点、点了要问谁，全部回给 Java 的 [MwUiHost.run]，
 * 所以云控的档位、停用、mode=ask、激活码与白名单顺序完全沿用原路径。
 */

@Composable
fun MwTabScreen(host: MwUiHost, index: Int, bottomPad: Dp) {
    val context = LocalContext.current
    val isDark = MwTokens.syncComposeTheme()
    // 键里带上主题版本号与深浅色状态：切换皮肤或系统深浅色时 spec 必须重算。
    // scoped：主题只在 scopeTabs 里生效，其他页签回落到云控/出厂基线。
    val spec = remember(host, index, MwFestival.version,
            com.mineways.ui.skin.MwSkin.version(context), isDark) {
        com.mineways.ui.skin.MwSkin.scoped(context, host.spec(), index)
    }
    val meta = remember(host, index) { host.tabMeta(index) }
    var query by rememberSaveable("q$index") { mutableStateOf("") }
    var rail by rememberSaveable("r$index") { mutableStateOf(0) }
    val blocks = remember(host, index, rail) { host.blocksFiltered(index, rail) }

    val onCell: (MwCell) -> Unit = { cell ->
        if (cell.action >= 0) {
            host.run(cell.action, cell.item, cell.url)
        } else {
            cell.item?.let { host.run(MwUiHost.ACTION_OPEN_ITEM, it, null) }
        }
    }
    val onAsk: (MwCell) -> Unit = { cell ->
        cell.item?.let { host.run(MwUiHost.ACTION_AI_ASK, it, cell.title) }
    }

    // 自定义画布已整体移除：四个页签统一走经典首页，结构由云端 spec 决定。
    MwHomeScreen(
            host = host,
            index = index,
            spec = spec,
            meta = meta,
            blocks = blocks,
            query = query,
            onQuery = { query = it },
            rail = rail,
            onRail = { rail = it },
            bottomPad = bottomPad,
            onCell = onCell,
            onAsk = onAsk)
}

/**
 * 关于页二级菜单分组：标题 → 概览 / 社区 / 诊断 / 鸣谢。
 * 只按标题判定（标题由 aboutBlocks 固定，云控只改说明不改标题），缺省进「鸣谢」，
 * 这样以后新增的鸣谢板块不会漏掉。
 */
private fun aboutSectionOf(title: String?, context: android.content.Context? = null): Int {
    val t = title ?: ""
    fun hit(vararg names: String): Boolean =
            names.any { it == t || (context != null && mwText(context, it) == t) }
    return when {
        hit("关于本应用", "快捷入口", "设置分享", "登录与身份", "个性化") -> 0
        hit("说明与社区", "开发者", "贡献者", "友链") -> 1
        hit("诊断与日志", "云端配置") -> 2
        else -> 3
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MwAboutScreen(host: MwUiHost, bottomPad: Dp) {
    val context = LocalContext.current
    val isDark = MwTokens.syncComposeTheme()
    // 键里带上主题版本号（皮肤 / 主题切换）、节日版本与深浅色：切主题或系统深浅色时
    // spec 必须重算，否则在「界面与主题」里改完回到关于页还是旧配色（同 MwTabScreen）。
    val skinVer = try {
        com.mineways.ui.skin.MwSkin.version(context)
    } catch (t: Throwable) {
        0
    }
    val spec = remember(host, MwFestival.version, skinVer, isDark) { host.spec() }
    val meta = remember(host, skinVer) { host.aboutMeta() }
    val blocks = remember(host) { host.aboutBlocks() }
    // 二级菜单：关于页四大组；计数随云控下架实时变化，切换状态跨重组保存
    val sections = remember(skinVer) {
        listOf(mwText(context, "概览"), mwText(context, "社区"),
                mwText(context, "诊断"), mwText(context, "鸣谢"))
    }
    var section by rememberSaveable("about_section") { mutableStateOf(0) }
    val counts = remember(blocks) {
        intArrayOf(0, 0, 0, 0).also { arr ->
            for (b in blocks) arr[aboutSectionOf(b.title, context)]++
        }
    }
    val tier = rememberMwTier(LocalContext.current)
    val tilt = rememberMwTilt(spec.motion)
    val listState = rememberLazyListState()
    val navDp by MwInsets.bottomNavDp
    val navPad = if (navDp > 0) navDp.dp else bottomPad
    val played = remember { HashSet<Int>() }
    val photoVer = remember { com.mineways.cloud.CloudAssets.backgroundVersion() }

    val sceneBd = rememberLayerBackdrop()
    val contentBd = rememberLayerBackdrop()
    val chromeBd = if (tier == MwTier.HIGH) {
        rememberCombinedBackdrop(sceneBd, contentBd)
    } else {
        sceneBd
    }
    val contentModifier = if (tier == MwTier.HIGH) {
        Modifier.layerBackdrop(contentBd)
    } else {
        Modifier
    }

    val theme = spec.theme
    val useLightBackdrop = !isDark && theme.bgImage.isEmpty() && theme.bgMode == "auto"
    Box(Modifier.fillMaxSize().background(if (isDark) Color(theme.bg) else MwTokens.bg)) {
        // 背景层：浅色默认走柔和日光天光背板，深色走照片/暗幕 + 陀螺仪高光
        Box(Modifier.fillMaxSize().layerBackdrop(sceneBd)) {
            val isPhoto = theme.bgMode == "image" || (theme.bgMode == "auto" && spec.flow)
            if (useLightBackdrop) {
                MwLightSceneBackdrop(spec, photoVer, context)
                if (theme.bgParallax && spec.flow) MwGyroGlow(tilt, spec.motion)
            } else if (isPhoto) {
                MwBackdropImage(theme, tier, context, photoVer, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                        if (isDark) listOf(
                                Color.Black.copy(alpha = 0.35f),
                                Color.Black.copy(alpha = 0.10f),
                                Color.Black.copy(alpha = 0.45f))
                        else listOf(
                                Color(0xFFF2F6FC).copy(alpha = 0.62f),
                                Color(0xFFF7FAFF).copy(alpha = 0.46f),
                                Color(0xFFEAF0FA).copy(alpha = 0.68f)))))
                if (theme.bgParallax) MwGyroGlow(tilt, spec.motion)
            } else {
                Box(Modifier.fillMaxSize().background(
                        MwBackgroundBrush(theme, spec.accent, theme.bgFollowAccent)))
            }
        }

        // 内容层：关掉安卓 12+ 的 overscroll stretch（玻璃层叠在内容上时，系统拉伸会把整页拉成一大团）
        @OptIn(ExperimentalFoundationApi::class)
        CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize()
                        .then(contentModifier),
                contentPadding = PaddingValues(start = MwTokens.gutter, end = MwTokens.gutter,
                        top = if (spec.showTopBar) 80.dp else 24.dp,
                        bottom = navPad + 24.dp),
        ) {
            // 身份卡：应用图标 + 应用名 + 版本 / 工具数（原来版本号只藏在顶栏之外，关于页没有入口）
            item(key = "about-hero") {
                Column(Modifier.then(rememberMwEnter(0, spec.motion, played, spec.theme.motionScale))) {
                    MwGlassPanel(sceneBd, spec, tier, Modifier.fillMaxWidth(),
                            quality = MwGlassQuality.LITE, radius = spec.radius) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Image(
                                    painter = painterResource(R.mipmap.ic_launcher_foreground),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(54.dp))
                            Column(Modifier.weight(1f)) {
                                BasicText(context.getString(R.string.app_name),
                                        style = MwType.headline.copy(fontSize = 19.sp,
                                                color = MwTokens.ink, shadow = textShadow()),
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(3.dp))
                                BasicText(meta.hint,
                                        style = MwType.caption.copy(fontSize = 11.5.sp,
                                                color = MwTokens.ink.copy(alpha = 0.62f)),
                                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
            if (spec.showIntro && spec.descVisible && spec.descAbout.isNotBlank()) {
                item(key = "about-intro") {
                    Column(Modifier.then(rememberMwEnter(1, spec.motion, played, spec.theme.motionScale))) {
                        BasicText(spec.descAbout.ifEmpty { meta.hint },
                                style = MwType.body.copy(fontSize = 12.5.sp,
                                        color = MwTokens.ink.copy(alpha = 0.72f), shadow = textShadow()),
                                maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
            // 二级菜单：四枚玻璃胶囊，选中的走强调色实底（与首页分类导轨同一套视觉）
            item(key = "about-rail") {
                Column(Modifier.then(rememberMwEnter(2, spec.motion, played, spec.theme.motionScale))) {
                    Row(Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (i in sections.indices) {
                            val selected = i == section
                            MwGlassPanel(sceneBd, spec, tier,
                                    Modifier.weight(1f).height(38.dp),
                                    quality = MwGlassQuality.LITE, radius = 100.dp,
                                    onClick = { section = i }) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    BasicText(sections[i] + " " + counts[i],
                                            style = MwType.headline.copy(fontSize = 11.5.sp,
                                                    color = if (selected) spec.accent
                                                    else MwTokens.ink.copy(alpha = 0.66f)),
                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
            val visible = blocks.filter { aboutSectionOf(it.title, context) == section }
            if (visible.isEmpty()) {
                item(key = "about-empty") {
                    MwGlassPanel(sceneBd, spec, tier, Modifier.fillMaxWidth(),
                            quality = MwGlassQuality.LITE, radius = spec.radius) {
                        BasicText("这一组暂时没有内容。",
                                style = MwType.body.copy(fontSize = 12.5.sp,
                                        color = MwTokens.ink.copy(alpha = 0.62f)),
                                modifier = Modifier.fillMaxWidth().padding(16.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
            itemsIndexed(visible, key = { i, b -> "a" + section + "-" + i + "-" + (b.title ?: "") }) { i, block ->
                val enter = if (i < 3) rememberMwEnter(3 + i, spec.motion, played, spec.theme.motionScale) else Modifier
                Column(Modifier.then(enter)) {
                    MwAboutBlock(block, host, spec, tier, sceneBd)
                }
            }
            if (spec.showFooter && spec.descVisible && spec.descFooter.isNotBlank()) {
                item(key = "about-footer") {
                    Spacer(Modifier.height(8.dp))
                    BasicText(spec.descFooter.ifEmpty {
                        "MinewaysMobile · 界面由云控 ui_* 开关控制，出问题可在「关于」里回滚"
                    },
                            style = MwType.caption.copy(textAlign = TextAlign.Center,
                                    color = MwTokens.ink.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
                }
            }
            item(key = "slot-about-top") {
                PluginSlotList(host, spec, "about", "about.top")
            }
            // 最底部：已接入的联盟 / 官方标准声明（图标为官方原始素材，不是自绘）
            item(key = "about-standard") {
                Spacer(Modifier.height(4.dp))
                MwStandardBadge(spec, tier, sceneBd, context)
            }
            item(key = "slot-about-footer") {
                PluginSlotList(host, spec, "about", "about.footer")
            }
        }
        }

        // 悬浮玻璃顶栏（折射照片与滚动内容）
        if (spec.showTopBar) {
            Column(Modifier.align(Alignment.TopCenter).fillMaxWidth()
                    .padding(horizontal = MwTokens.gutter, vertical = 12.dp)) {
                MwTopBar(
                        title = "关于",
                        spec = spec, tier = tier, bd = chromeBd,
                        actionIcon = Icons.Rounded.Refresh,
                        onAction = { host.run(MwUiHost.ACTION_REFRESH, null, null) })
            }
        }

        // 统一登录面板：与顶栏同一层 backdrop，所以它折射的是背后真实的页面，不是半透明黑块
        MwLoginSheet(host, spec, tier, chromeBd, tilt)
    }
}
/**
 * 关于页的一块玻璃面板。长清单（云端配置 / 鸣谢 / 收录网站）默认折叠成前 4 行 + 数量提示，
 * 点面板右上角或底部胶囊展开；短块直接整块显示。
 */
@Composable
private fun MwAboutBlock(block: MwBlock, host: MwUiHost, spec: MwTokens.Spec,
        tier: MwTier, bd: Backdrop?) {
    val all = block.cells
    if (all.isEmpty()) return
    val collapsible = block.expandable && all.size > 5
    var expanded by remember(block.title, all.size) { mutableStateOf(!collapsible) }
    val shown = if (collapsible && !expanded) all.subList(0, 4) else all
    val toggle: () -> Unit = { expanded = !expanded }
    Column(Modifier.fillMaxWidth()) {
        MwGlassPanel(bd, spec, tier, Modifier.fillMaxWidth(),
                quality = MwGlassQuality.LITE, radius = spec.radius) {
            Column(Modifier.fillMaxWidth()) {
                MwPanelHeader(block.title ?: "", null,
                        if (collapsible) (if (expanded) "收起" else "全部 " + all.size + " 项") else null,
                        if (collapsible) toggle else null, spec.accent)
                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    for (j in shown.indices) {
                        if (j > 0) {
                            MwDivider(inset = if (shown[j].iconRes != 0) 68.dp else 16.dp)
                        }
                        MwAboutCell(shown[j], host, spec, tier, bd)
                    }
                }
            }
        }
        if (collapsible) {
            Spacer(Modifier.height(8.dp))
            MwGlassButton(if (expanded) "收起" else "展开全部 · " + all.size + " 项",
                    false, spec, tier, bd,
                    Modifier.fillMaxWidth().height(40.dp), toggle)
        }
        Spacer(Modifier.height(12.dp))
    }
}
/**
 * 关于页最底部的「标准与 SDK」声明卡。
 *
 * <p>图标全部来自各平台官方素材（金标联盟官网、Shizuku 官方仓库、MediaPipe / Android 官方品牌图形），
 * 没有自绘；每一行可点，打开对应官网。
 */
@Composable
private fun MwStandardBadge(spec: MwTokens.Spec, tier: MwTier, bd: Backdrop?,
        context: android.content.Context) {
    MwGlassPanel(bd, spec, tier, Modifier.fillMaxWidth(),
            quality = MwGlassQuality.LITE, radius = spec.radius) {
        Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                BasicText("本应用已接入以下标准与 SDK",
                        style = MwType.headline.copy(fontSize = 13.5.sp, shadow = textShadow()))
                Spacer(Modifier.height(4.dp))
                BasicText("图标均来自各平台官方素材",
                        style = MwType.caption.copy(fontSize = 10.5.sp,
                                color = MwTokens.ink.copy(alpha = 0.50f)))
            }
            Spacer(Modifier.height(8.dp))
            MwDivider(inset = 16.dp)
            MwBadgeRow("金标联盟（ITGSA）", "公平运行内存机制 · 内存预警主动释放",
                    "https://www.itgsa.com/", context) {
                Image(painter = painterResource(R.drawable.itgsa_logo),
                        contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize())
            }
            MwDivider(inset = 14.dp)
            MwBadgeRow("Shizuku", "系统级权限调用 · 玩机工具箱",
                    "https://shizuku.rikka.app", context) {
                Image(painter = painterResource(R.drawable.shizuku_logo),
                        contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize())
            }
            MwDivider(inset = 14.dp)
            MwBadgeRow("MediaPipe", "端侧姿态与手势识别 · 动作捕捉",
                    "https://ai.google.dev/edge/mediapipe/solutions/guide", context) {
                Image(painter = painterResource(R.drawable.ic_mediapipe),
                        contentDescription = null,
                        modifier = Modifier.size(21.dp))
            }
            MwDivider(inset = 14.dp)
            MwBadgeRow("Android", "官方 API · AndroidX · Jetpack Compose",
                    "https://developer.android.com/jetpack/androidx", context) {
                Image(painter = painterResource(R.drawable.ic_android),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp))
            }
            MwDivider(inset = 14.dp)
            MwBadgeRow("腾讯 Shiply · 热修复", "RFix 补丁下发 · 无需发版修复线上问题",
                    "https://shiply.tds.qq.com/", context) {
                Image(painter = painterResource(R.drawable.tencent_logo),
                        contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize())
            }
            MwDivider(inset = 16.dp)
            BasicText("另有 CameraX、Lottie、Accompanist 等组件；完整清单见上方「开源项目鸣谢」。",
                    style = MwType.caption.copy(fontSize = 10.5.sp,
                            color = MwTokens.ink.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp))
        }
    }
}

/** 声明卡里的一行：官方图标 + 名称 + 用途，点击打开官网。 */
@Composable
private fun MwBadgeRow(title: String, sub: String, url: String,
        context: android.content.Context, icon: @Composable () -> Unit) {
    val ink = MwTokens.ink
    val open: () -> Unit = {
        try {
            context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse(url)))
        } catch (t: Throwable) {
        }
    }
    Row(Modifier.fillMaxWidth()
            .clickable(interactionSource = remember { MutableInteractionSource() },
                    indication = null, onClick = open)
            .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(com.kyant.shapes.RoundedRectangle(10.dp, com.kyant.shapes.RoundedCornerStyle.Continuous))
                .background(ink.copy(alpha = 0.07f)),
                contentAlignment = Alignment.Center) {
            icon()
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            BasicText(title, style = MwType.body.copy(fontSize = 13.sp,
                    color = ink.copy(alpha = 0.92f), shadow = textShadow()),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            BasicText(sub, style = MwType.caption.copy(fontSize = 10.5.sp,
                    color = ink.copy(alpha = 0.56f)),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        BasicText("↗", style = MwType.caption.copy(fontSize = 11.sp,
                color = ink.copy(alpha = 0.36f)))
    }
}

/** 关于页的一行：整段说明 / 工具行 / 带按钮的行 / 「标签—值」行 / 纯文字行。 */
@Composable
private fun MwAboutCell(cell: MwCell, host: MwUiHost, spec: MwTokens.Spec,
        tier: MwTier, bd: Backdrop?) {
    val click: (() -> Unit)? = if (cell.action >= 0) {
        { host.run(cell.action, cell.item, cell.url) }
    } else {
        null
    }
    val paragraph = cell.paragraph
    val value = cell.value
    val actionLabel = cell.actionLabel

    when {
        paragraph != null -> Column(Modifier.fillMaxWidth()
                .then(if (click != null) Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null, onClick = click) else Modifier)
                .padding(horizontal = 16.dp, vertical = 12.dp)) {
            if (cell.title.isNotEmpty()) {
                BasicText(cell.title, style = MwType.headline.copy(fontSize = 14.sp))
            }
            BasicText(paragraph, style = MwType.body.copy(fontSize = 12.5.sp),
                    modifier = Modifier.padding(top = if (cell.title.isNotEmpty()) 4.dp else 0.dp))
        }

        cell.iconRes != 0 -> MwToolRow(cell, onCell = { c ->
            if (c.action >= 0) {
                host.run(c.action, c.item, c.url)
            } else {
                c.item?.let { host.run(MwUiHost.ACTION_OPEN_ITEM, it, null) }
            }
        })

        actionLabel != null -> Row(Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                BasicText(cell.title, style = MwType.headline.copy(fontSize = 14.sp))
                if (cell.sub.isNotEmpty()) {
                    BasicText(cell.sub, style = MwType.caption,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp))
                }
            }
            MwGlassButton(actionLabel, cell.primary, spec, tier, bd) { click?.invoke() }
        }

        value != null -> Row(Modifier.fillMaxWidth()
                .then(if (click != null) Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null, onClick = click) else Modifier)
                .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // 标题与值按比例分宽：值再长也会换行，不会把标题挤成一列单字
            BasicText(cell.title, style = MwType.headline.copy(fontSize = 13.5.sp),
                    maxLines = 2, modifier = Modifier.weight(1f))
            BasicText(value, style = MwType.body.copy(fontSize = 12.sp,
                    textAlign = TextAlign.End), maxLines = 8,
                    modifier = Modifier.weight(1.35f))
        }

        else -> Row(Modifier.fillMaxWidth()
                .then(if (click != null) Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null, onClick = click) else Modifier)
                .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BasicText(cell.title, style = MwType.headline.copy(fontSize = 14.sp),
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false))
                    val badge = cell.badge
                    if (!badge.isNullOrEmpty()) {
                        // 徽标跟随主题墨色：以前固定灰蓝在浅色主题下对比度不够
                        MwBadge(badge, MwTokens.ink.copy(alpha = 0.60f))
                    }
                }
                if (cell.sub.isNotEmpty()) {
                    BasicText(cell.sub, style = MwType.caption,
                            modifier = Modifier.padding(top = 2.dp))
                }
            }
            if (click != null && !cell.url.isNullOrEmpty()) {
                BasicText("↗", style = MwType.caption.copy(fontSize = 11.sp,
                        color = MwTokens.ink.copy(alpha = 0.36f)))
            }
        }
    }
}


