package com.mineways.plaza

import android.content.Context
import android.content.Intent
import android.widget.FrameLayout
import androidx.compose.ui.platform.ComposeView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Image as ImageIcon
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.ImageView
import android.widget.Toast
import com.mineways.blender.Downloader
import com.mineways.BbPreviewActivity
import com.mineways.ObjZipPreviewActivity
import com.mineways.R
import com.mineways.ui.MwInsets
import com.mineways.ui.MwGlassPanel
import com.mineways.ui.MwGlassQuality
import com.mineways.ui.MwTier
import com.mineways.ui.MwTokens
import com.mineways.ui.rememberMwTier
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/** 底部「资源」Tab 的 Compose 宿主；玻璃导航栏仍由 MainActivity 的 LiquidGlassNav 负责。 */
class PlazaTabView(context: Context) : FrameLayout(context) {
    init {
        val compose = ComposeView(context)
        compose.clipToPadding = false
        compose.setContent {
            val isDark = MwTokens.syncComposeTheme()
            val ff = MwTokens.bodyFamily ?: com.mineways.ui.MwDefaultFonts.composeFontFamily
            val tnum = com.mineways.ui.MwDefaultFonts.TABULAR_NUMS
            val baseTypo = Typography()
            fun TextStyle.withMw(): TextStyle = copy(fontFamily = ff, fontFeatureSettings = tnum)
            val typo = Typography(
                displayLarge = baseTypo.displayLarge.withMw(),
                displayMedium = baseTypo.displayMedium.withMw(),
                displaySmall = baseTypo.displaySmall.withMw(),
                headlineLarge = baseTypo.headlineLarge.withMw(),
                headlineMedium = baseTypo.headlineMedium.withMw(),
                headlineSmall = baseTypo.headlineSmall.withMw(),
                titleLarge = baseTypo.titleLarge.withMw(),
                titleMedium = baseTypo.titleMedium.withMw(),
                titleSmall = baseTypo.titleSmall.withMw(),
                bodyLarge = baseTypo.bodyLarge.withMw(),
                bodyMedium = baseTypo.bodyMedium.withMw(),
                bodySmall = baseTypo.bodySmall.withMw(),
                labelLarge = baseTypo.labelLarge.withMw(),
                labelMedium = baseTypo.labelMedium.withMw(),
                labelSmall = baseTypo.labelSmall.withMw(),
            )
            MaterialTheme(
                colorScheme = if (isDark) darkColorScheme(
                    background = Color.Black,
                    surface = Color(0xFF101114),
                    primary = Color.White,
                    onPrimary = Color.Black,
                    onBackground = Color.White,
                    onSurface = Color.White,
                ) else lightColorScheme(
                    background = Color(0xFFF2F5FA),
                    surface = Color(0xFFFAFBFD),
                    primary = Color(0xFF182230),
                    onPrimary = Color.White,
                    onBackground = Color(0xFF0E1117),
                    onSurface = Color(0xFF0E1117),
                ),
                typography = typo
            ) {
                PlazaTabScreen(context)
            }
        }
        addView(compose, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }
}

/**
 * 液态玻璃环境：背景录制 + 云控档位，和首页 MwHome 同一套（ui_tier / ui_glass / ui_radius
 * 直接生效；Android 12 以下自动降级成半透底 + 描边）。
 */
private class PlazaGlass(
    val bd: LayerBackdrop,
    val spec: MwTokens.Spec,
    val tier: MwTier,
)

@Composable
private fun rememberPlazaGlass(): PlazaGlass {
    val context = LocalContext.current
    val isDark = MwTokens.syncComposeTheme()
    val tier = rememberMwTier(context)
    val spec = remember(context, isDark, com.mineways.ui.skin.MwSkin.version(context)) {
        MwTokens.spec(context)
    }
    val bd = rememberLayerBackdrop()
    return remember(tier, spec, bd) { PlazaGlass(bd, spec, tier) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlazaTabScreen(context: Context) {
    var snapshot by remember { mutableStateOf<PlazaCatalog.Snapshot?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("all") }
    var bigSel by remember { mutableStateOf<Set<String>>(emptySet()) }
    var subSel by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selected by remember { mutableStateOf<PlazaItem?>(null) }
    var selectedCollection by remember { mutableStateOf<PlazaCollection?>(null) }
    var selectedCreator by remember { mutableStateOf<PlazaCreator?>(null) }
    var tab by remember { mutableStateOf("items") }
    var showLibrary by remember { mutableStateOf(false) }
    var showCache by remember { mutableStateOf(false) }
    var favIds by remember { mutableStateOf(PlazaFavorites.ids(context)) }
    var favOnly by remember { mutableStateOf(false) }
    var libTick by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    // 打开详情算一次「感兴趣」，供猜你喜欢做种子
    LaunchedEffect(selected) {
        selected?.let { PlazaUsage.touch(context.applicationContext, it.id) }
    }
    val glass = rememberPlazaGlass()

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            // 首次进入和手动刷新都强制拉一次远端；旧版本可能缓存了空目录，
            // 不能让它继续遮住新上架的资源。
            snapshot = withContext(Dispatchers.IO) {
                PlazaCatalog.load(context, true)
            }
            snapshot?.warnings?.firstOrNull()?.let { error = it }
        } catch (t: Throwable) {
            error = t.message ?: "资源目录加载失败"
        } finally {
            loading = false
        }
    }

    val navDp by MwInsets.bottomNavDp
    val bottomPad = if (navDp > 0) navDp.dp else 96.dp
    val index = remember(snapshot) { snapshot?.let { PlazaSearchIndex(it) } }
    val categories = snapshot?.search?.categories ?: emptyList()
    // 大分类（Java 地图 / Java 模型 / 基岩地图 / 基岩模型 …），旧目录没有时回落到 type 快筛
    val bigList = if (PlazaFlags.categories()) categories.filter { it.isBig() } else emptyList()
    val bigsActive = bigList.isNotEmpty()
    val smallList = if (PlazaFlags.categories()) {
        categories.filter { c ->
            if (c.isBig()) false
            else if (bigSel.isNotEmpty()) c.parent in bigSel
            else !bigsActive // 旧目录的扁平分类继续可用
        }
    } else emptyList()
    // 多选分类后同步 type 快筛：只选到一个 type 时启用，否则回落到 all
    fun syncType() {
        val ids = if (subSel.isNotEmpty()) subSel else bigSel
        val types = ids.mapNotNull { id -> categories.firstOrNull { it.id == id }?.type }
            .filter { it.isNotBlank() && it != "all" }
            .distinct()
        type = if (types.size == 1) types[0] else "all"
    }
    val bigLabels = listOf("全部") + bigList.map { it.label }
    val bigValues = listOf("all") + bigList.map { it.id }
    val primary = listOf(
        "all" to "全部",
        "map" to "地图",
        "model" to "人物",
        "texture" to "纹理",
        "other" to "通用"
    )

    val tabs = remember(snapshot) {
        val out = mutableListOf("items" to "资源")
        if (PlazaFlags.rankings() && snapshot?.rankings?.isNotEmpty() == true) out += "rank" to "排行榜"
        if (PlazaFlags.creators() && snapshot?.creators?.isNotEmpty() == true) out += "users" to "用户"
        if (PlazaFlags.collections() && snapshot?.collections?.isNotEmpty() == true) out += "coll" to "合集"
        out
    }
    LaunchedEffect(tabs) {
        if (tabs.none { it.first == tab }) tab = "items"
    }
    val creatorCounts = remember(snapshot) {
        snapshot?.items?.groupingBy { it.creatorId }?.eachCount() ?: emptyMap()
    }
    // 首屏封面预取：数据一到就并行拉图，滚动到卡片时通常已命中缓存
    LaunchedEffect(snapshot) {
        val s = snapshot ?: return@LaunchedEffect
        s.items.sortedByDescending { it.updatedAt }.take(16).forEach {
            if (it.previewCover.isNotBlank()) {
                PlazaImages.prefetch(context.applicationContext, it.previewCover)
            }
        }
    }
    val themeCollections = remember(snapshot) {
        snapshot?.collections?.filter { !it.isCreator } ?: emptyList()
    }
    val creatorCollections = remember(snapshot) {
        snapshot?.collections?.filter { it.isCreator } ?: emptyList()
    }

    val searched = remember(snapshot, index, query, type) {
        val base = if (index != null) index.search(query, type) else snapshot?.items ?: emptyList()
        if (query.isBlank()) base.sortedByDescending { it.updatedAt } else base
    }
    val shown = searched.filter { item ->        if (!PlazaFlags.allowCloud() && item.isCloud()) false
        else {
            val subs = subSel
            val bigs = bigSel
            when {
                subs.isNotEmpty() -> subs.any { sid ->
                    if (item.subcategoryIds.isNotEmpty()) item.hasSubcategory(sid)
                    else {
                        val sc = categories.firstOrNull { it.id == sid }
                        sc != null && (sc.type == "all" || sc.type == item.type)
                                && (sc.tag.isBlank() || item.tags.contains(sc.tag))
                    }
                }
                bigs.isNotEmpty() -> bigs.any { bid ->
                    if (item.categoryIds.isNotEmpty()) item.hasCategory(bid)
                    else {
                        val bc = categories.firstOrNull { it.id == bid }
                        bc != null && (bc.type == "all" || bc.type == item.type)
                                && (bc.tag.isBlank() || item.tags.contains(bc.tag))
                    }
                }
                else -> true
            }
        }
    }
    // 收藏筛选叠加在分类/搜索之上
    val visible = if (favOnly) shown.filter { it.id in favIds } else shown
    // 可更新资源（本地记录与线上 Release 不一致）
    val updateIds = remember(snapshot, libTick) {
        val snap = snapshot
        if (!PlazaFlags.updates() || snap == null) emptySet()
        else snap.items.filter { PlazaLibrary.hasUpdate(context, it) }.map { it.id }.toSet()
    }
    // 猜你喜欢：按最近浏览/下载的标签、分类、作者与新鲜度打分，并做多样性约束
    val recommends = remember(snapshot, selected) {
        val list = index?.recommendFor(PlazaUsage.recent(context.applicationContext), 6)
            ?: emptyList()
        if (PlazaFlags.allowCloud()) list else list.filter { !it.isCloud() }
    }

    val photoVer = remember { com.mineways.cloud.CloudAssets.backgroundVersion() }
    val isDark = MwTokens.syncComposeTheme()
    val th = glass.spec.theme
    val useLightBackdrop = !isDark && th.bgImage.isEmpty() && th.bgMode == "auto"
    Box(Modifier.fillMaxSize().background(if (isDark) Color(th.bg) else MwTokens.bg)) {
        // ① 背景层：深色延续照片暗幕，浅色铺日光柔色背板，让液态玻璃卡片清晰折射。
        Box(Modifier.fillMaxSize().layerBackdrop(glass.bd)) {
            val isPhoto = th.bgMode == "image" || (th.bgMode == "auto" && glass.spec.flow)
            if (useLightBackdrop) {
                com.mineways.ui.MwLightSceneBackdrop(glass.spec, photoVer, context)
            } else if (isPhoto) {
                com.mineways.ui.MwBackdropImage(th, glass.tier, context, photoVer,
                        Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                        if (isDark) listOf(
                                Color.Black.copy(alpha = 0.35f),
                                Color.Black.copy(alpha = 0.10f),
                                Color.Black.copy(alpha = 0.45f))
                        else listOf(
                                Color(0xFFF2F6FC).copy(alpha = 0.62f),
                                Color(0xFFF7FAFF).copy(alpha = 0.46f),
                                Color(0xFFEAF0FA).copy(alpha = 0.68f)))))
            } else {
                Box(Modifier.fillMaxSize().background(com.mineways.ui.MwBackgroundBrush(
                        th, glass.spec.accent, th.bgFollowAccent)))
            }
        }
        // ② 内容层：滚动内容从玻璃下面穿过
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomPad + 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Header(
                    glass = glass,
                    count = snapshot?.items?.size ?: 0,
                    onRefresh = { reload++ },
                    onLibrary = { showLibrary = true },
                    onSubmit = {
                        try {
                            context.startActivity(
                                android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse(PlazaFlags.submitUrl())
                                )
                            )
                        } catch (_: Throwable) {
                        }
                    }
                )
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        SearchField(glass, query) { query = it }
                    }
                    Spacer(Modifier.width(8.dp))
                    HeaderAction(glass, "缓存") { showCache = true }
                }
            }
            item {
                SecondaryTabs(glass, tabs, tab) { tab = it }
            }
            if (tab == "items") {
                item {
                    if (bigsActive) {
                        ChipRow(glass, listOf("♥ 收藏") + bigLabels, listOf("fav") + bigValues,
                            (if (favOnly) setOf("fav") else emptySet()) + bigSel) { id ->
                            when (id) {
                                "fav" -> favOnly = !favOnly
                                "all" -> {
                                    bigSel = emptySet()
                                    subSel = emptySet()
                                }
                                else -> {
                                    val next = if (id in bigSel) bigSel - id else bigSel + id
                                    bigSel = next
                                    // 取消某个大分类时，连带清掉它下面的小分类
                                    subSel = subSel.filter { sid ->
                                        categories.firstOrNull { it.id == sid }?.parent in next
                                    }.toSet()
                                }
                            }
                            syncType()
                        }
                    } else {
                        ChipRow(glass,
                            listOf("♥ 收藏") + primary.map { it.second },
                            listOf("fav") + primary.map { it.first },
                            (if (favOnly) setOf("fav") else emptySet())
                                    + (if (type == "all") emptySet() else setOf(type))) { value ->
                            when (value) {
                                "fav" -> favOnly = !favOnly
                                else -> type = value
                            }
                        }
                    }
                }
                if (smallList.isNotEmpty()) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            items(smallList) { c ->
                                Chip(
                                    glass = glass,
                                    label = c.label,
                                    selected = c.id in subSel,
                                    onClick = {
                                        subSel = if (c.id in subSel) subSel - c.id else subSel + c.id
                                        syncType()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (loading && snapshot == null) {
                item { SkeletonBlock() }
            } else if (snapshot == null) {
                item { EmptyState(error) { reload++ } }
            } else {
                val snap = snapshot!!
                when (tab) {
                    "rank" -> {
                        item { SectionHeader("排行榜", "${snap.rankings.size} 个榜单 · 每周更新") }
                        if (snap.rankings.isEmpty()) {
                            item { HintBlock("这周还没有榜单") }
                        } else {
                            snap.rankings.forEach { ranking ->
                                item { RankingCard(glass, snap, ranking) { selected = it } }
                            }
                        }
                    }
                    "users" -> {
                        item { SectionHeader("创作者", "${snap.creators.size} 位") }
                        if (snap.creators.isEmpty()) {
                            item { HintBlock("还没有创作者资料") }
                        } else {
                            items(snap.creators) { creator ->
                                CreatorCard(glass, creator, creatorCounts[creator.id] ?: 0) {
                                    selectedCreator = creator
                                }
                            }
                        }
                    }
                    "coll" -> {
                        if (themeCollections.isNotEmpty()) {
                            item { SectionHeader("主题合集", "${themeCollections.size} 个") }
                            items(themeCollections) { c ->
                                CollectionCard(glass, snap, c) { selectedCollection = c }
                            }
                        }
                        if (creatorCollections.isNotEmpty()) {
                            item { SectionHeader("创作者合集", "${creatorCollections.size} 个") }
                            items(creatorCollections) { c ->
                                CollectionCard(glass, snap, c) { selectedCollection = c }
                            }
                        }
                        if (themeCollections.isEmpty() && creatorCollections.isEmpty()) {
                            item { HintBlock("还没有合集") }
                        }
                    }
                    else -> {
                        val fs = snap.featured
                        if (PlazaFlags.featured() && fs != null && query.isBlank()
                            && type == "all" && bigSel.isEmpty() && subSel.isEmpty()
                        ) {
                            val featured = fs.ids.mapNotNull { snap.byId[it] }
                                .filter { PlazaFlags.allowCloud() || !it.isCloud() }
                            if (featured.isNotEmpty()) {
                                item { SectionHeader("本周精选", fs.week) }
                                item { FeaturedRow(glass, featured) { selected = it } }
                            }
                        }
                        if (PlazaFlags.recommend() && query.isBlank() && recommends.isNotEmpty()) {
                            item { SectionHeader("猜你喜欢", "根据你的浏览与下载") }
                            item { FeaturedRow(glass, recommends) { selected = it } }
                        }
                        item {
                            SectionHeader(
                                if (query.isBlank()) "全部资源" else "搜索结果",
                                "${visible.size} 条"
                            )
                        }
                        if (visible.isEmpty()) {
                            item {
                                EmptyState(
                                    if (favOnly) "还没有收藏，点卡片右上角的 ♥ 试试"
                                    else "当前分类还没有资源"
                                ) { reload++ }
                            }
                        } else {
                            items(visible.chunked(2), key = { it.first().id }) { pair ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { item ->
                                        ResourceCard(
                                            glass, item, Modifier.weight(1f),
                                            favorite = item.id in favIds,
                                            hasUpdate = item.id in updateIds,
                                            onFavorite = {
                                                PlazaFavorites.toggle(context, item.id)
                                                favIds = PlazaFavorites.ids(context)
                                            }
                                        ) { selected = item }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (PlazaFlags.detail()) {
        selected?.let { item ->
            ModalBottomSheet(
                onDismissRequest = { selected = null },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = plazaSheetBg()
            ) {
                DetailSheet(context, glass, item, snapshot?.creatorOf(item), scope = scope,
                    onChanged = {
                        favIds = PlazaFavorites.ids(context)
                        libTick++
                    }) {
                    selected = null
                    favIds = PlazaFavorites.ids(context)
                    libTick++
                }
            }
        }
    }
    selectedCollection?.let { collection ->
        ModalBottomSheet(
            onDismissRequest = { selectedCollection = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = plazaSheetBg()
        ) {
            val list = snapshot?.collectionItems(collection) ?: emptyList()
            Column(
                Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp)
            ) {
                Text(collection.title, color = MwTokens.ink, fontSize = 21.sp,
                    fontWeight = FontWeight.Bold)
                Text((if (collection.official) "官方收录 · " else "") + "${list.size} 个资源",
                    color = plazaInk(0.66f), fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
                list.forEach { item ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { selected = item; selectedCollection = null }
                            .padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Cover(item.previewCover, Modifier.size(54.dp))
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text(item.title, color = MwTokens.ink, fontSize = 13.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${item.typeLabel()} · ${item.sizeText()}",
                                color = plazaInk(0.52f), fontSize = 10.sp)
                        }
                    }
                }
                TextButton(onClick = { selectedCollection = null }, modifier = Modifier.fillMaxWidth()) {
                    Text("关闭", color = plazaInk(0.52f), fontSize = 12.sp)
                }
            }
        }
    }
    selectedCreator?.let { creator ->
        ModalBottomSheet(
            onDismissRequest = { selectedCreator = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = plazaSheetBg()
        ) {
            CreatorSheet(
                context = context,
                creator = creator,
                items = snapshot?.items?.filter { it.creatorId == creator.id } ?: emptyList(),
                onPick = {
                    selected = it
                    selectedCreator = null
                },
                onClose = { selectedCreator = null }
            )
        }
    }
    if (showLibrary) {
        ModalBottomSheet(
            onDismissRequest = { showLibrary = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = plazaSheetBg()
        ) {
            LibrarySheet(context, snapshot?.items ?: emptyList(), onChanged = {
                favIds = PlazaFavorites.ids(context)
                libTick++
            }, onClose = { showLibrary = false })
        }
    }
    if (showCache) {
        ModalBottomSheet(
            onDismissRequest = { showCache = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = plazaSheetBg()
        ) {
            CacheSheet(context, onClose = { showCache = false })
        }
    }
}

@Composable
private fun Header(glass: PlazaGlass, count: Int, onRefresh: () -> Unit,
                   onLibrary: () -> Unit, onSubmit: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("资源广场", color = MwTokens.ink, fontSize = 26.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 0.2.sp)
                Text(
                    if (count > 0) "官方精选 · 每周更新 · $count 个资源" else "官方精选 · 每周更新",
                    color = plazaInk(0.52f), fontSize = 11.sp,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
            HeaderAction(glass, "投稿", onSubmit)
            HeaderAction(glass, "刷新", onRefresh)
            HeaderAction(glass, "管家", onLibrary)
        }
    }
}

@Composable
private fun HeaderAction(glass: PlazaGlass, label: String, onClick: () -> Unit) {
    MwGlassPanel(
        bd = glass.bd,
        spec = glass.spec,
        tier = glass.tier,
        modifier = Modifier.padding(start = 6.dp),
        quality = MwGlassQuality.FULL,
        radius = 100.dp,
        liquid = true,
        onClick = onClick
    ) {
        Text(
            text = label,
            color = plazaInk(0.90f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun SecondaryTabs(glass: PlazaGlass, tabs: List<Pair<String, String>>, selected: String,
                          onSelect: (String) -> Unit) {
    MwGlassPanel(
        bd = glass.bd,
        spec = glass.spec,
        tier = glass.tier,
        modifier = Modifier.fillMaxWidth(),
        quality = MwGlassQuality.FULL,
        radius = glass.spec.radius
    ) {
        Row(
            Modifier.fillMaxWidth().padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            tabs.forEach { pair ->
                val on = pair.first == selected
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (on) glass.spec.accent else Color.Transparent)
                        .clickable { onSelect(pair.first) }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pair.second,
                        color = if (on) MwTokens.onColorFor(glass.spec.accent) else plazaInk(0.72f),
                        fontSize = 12.sp,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchField(glass: PlazaGlass, value: String, onValue: (String) -> Unit) {
    MwGlassPanel(
        bd = glass.bd,
        spec = glass.spec,
        tier = glass.tier,
        modifier = Modifier.fillMaxWidth(),
        quality = MwGlassQuality.FULL,
        radius = glass.spec.radius,
        chromatic = true
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValue,
            singleLine = true,
            textStyle = TextStyle(color = MwTokens.ink, fontSize = 14.sp, fontFamily = MwTokens.bodyFamily ?: com.mineways.ui.MwDefaultFonts.composeFontFamily, fontFeatureSettings = com.mineways.ui.MwDefaultFonts.TABULAR_NUMS),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            decorationBox = { inner ->
                if (value.isBlank()) {
                    Text("搜标题、创作者、标签、简介", color = plazaInk(0.52f), fontSize = 13.sp)
                }
                inner()
            }
        )
    }
}

@Composable
private fun ChipRow(glass: PlazaGlass, labels: List<String>, values: List<String>,
                    selected: Set<String>, onSelect: (String) -> Unit) {
    val anySelected = selected.isNotEmpty()
    LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        items(labels.size) { i ->
            val isAll = values[i] == "all"
            val on = if (isAll) !anySelected else values[i] in selected
            Chip(glass, labels[i], on) { onSelect(values[i]) }
        }
    }
}

@Composable
private fun Chip(glass: PlazaGlass, label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) {
        Text(
            text = label,
            color = MwTokens.onColorFor(glass.spec.accent),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(glass.spec.accent)
                .clickable(onClick = onClick)
                .padding(horizontal = 13.dp, vertical = 7.dp)
        )
    } else {
        MwGlassPanel(
            bd = glass.bd,
            spec = glass.spec,
            tier = glass.tier,
            quality = MwGlassQuality.FULL,
            radius = 100.dp,
            onClick = onClick
        ) {
            Text(
                text = label,
                color = plazaInk(0.80f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, sub: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Text(title, color = MwTokens.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f))
        Text(sub, color = plazaInk(0.52f), fontSize = 10.sp)
    }
}

@Composable
private fun FeaturedRow(glass: PlazaGlass, items: List<PlazaItem>, onClick: (PlazaItem) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(items) { item ->
            MwGlassPanel(
                bd = glass.bd,
                spec = glass.spec,
                tier = glass.tier,
                modifier = Modifier.width(238.dp),
                quality = MwGlassQuality.FULL,
                radius = glass.spec.radius,
                onClick = { onClick(item) }
            ) {
                Column {
                    Cover(item.previewCover, Modifier.fillMaxWidth().height(132.dp))
                    Text(item.title, color = MwTokens.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 11.dp, end = 11.dp, top = 9.dp))
                    Text(item.author.ifBlank { "未知创作者" }, color = plazaInk(0.66f),
                        fontSize = 11.sp, modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp))
                }
            }
        }
    }
}

@Composable
private fun ResourceCard(glass: PlazaGlass, item: PlazaItem, modifier: Modifier,
                         favorite: Boolean = false, hasUpdate: Boolean = false,
                         onFavorite: () -> Unit = {}, onClick: () -> Unit) {
    MwGlassPanel(
        bd = glass.bd,
        spec = glass.spec,
        tier = glass.tier,
        modifier = modifier,
        quality = MwGlassQuality.FULL,
        radius = glass.spec.radius,
        onClick = onClick
    ) {
        Column {
            Box {
                // 封面加载失败时露出的占位图标
                Icon(
                    Icons.Filled.ImageIcon,
                    contentDescription = null,
                    tint = Color(0x24FFFFFF),
                    modifier = Modifier.align(Alignment.Center).size(30.dp)
                )
                Cover(item.previewCover, Modifier.fillMaxWidth().height(118.dp))
                if (hasUpdate) {
                    Text("可更新", color = Color(0xFF241A0C), fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.TopStart)
                            .padding(8.dp)
                            .background(Color(0xFFD7A36A), RoundedCornerShape(99.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp))
                }
                Box(
                    Modifier.align(Alignment.TopEnd)
                        .padding(7.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(0x66000000))
                        .clickable { onFavorite() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (favorite) "取消收藏" else "收藏",
                        tint = if (favorite) Color(0xFFE0679A) else Color(0xDDFFFFFF),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Text(item.title, color = MwTokens.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp))
            Text(item.author.ifBlank { "未知创作者" }, color = plazaInk(0.66f),
                fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
            Row(Modifier.padding(horizontal = 10.dp, vertical = 3.dp)) {
                Text(item.typeLabel(), color = plazaInk(0.80f), fontSize = 9.sp)
                Spacer(Modifier.width(6.dp))
                Text(item.sizeText(), color = plazaInk(0.52f), fontSize = 9.sp)
            }
            if (item.isCloud()) {
                Text(item.sourceLabel(), color = plazaGold(), fontSize = 9.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
            } else {
                Text("官方 Release", color = Color(0xFF9E9E9E), fontSize = 9.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
            }
        }
    }
}

@Composable
private fun Cover(url: String, modifier: Modifier) {
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(plazaCardBg())) {
        if (url.isNotBlank()) {
            AndroidView(
                factory = { ctx ->
                    ImageView(ctx).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
                },
                update = { image -> PlazaImages.load(url, image) },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun RankingCard(glass: PlazaGlass, snapshot: PlazaCatalog.Snapshot, ranking: PlazaRanking,
                        onClick: (PlazaItem) -> Unit) {
    MwGlassPanel(
        bd = glass.bd,
        spec = glass.spec,
        tier = glass.tier,
        modifier = Modifier.fillMaxWidth(),
        quality = MwGlassQuality.FULL,
        radius = glass.spec.radius
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 13.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(ranking.title, color = MwTokens.ink, fontSize = 15.sp,
                        fontWeight = FontWeight.Bold)
                    val sub = listOfNotNull(
                        ranking.window.ifBlank { null },
                        kindLabel(ranking.kind),
                        ranking.type.takeIf { it != "all" }?.let { typeLabelOf(it) }
                    ).joinToString(" · ")
                    if (sub.isNotBlank()) {
                        Text(sub, color = plazaInk(0.52f), fontSize = 10.sp,
                            modifier = Modifier.padding(top = 2.dp))
                    }
                }
                Text("TOP ${ranking.entries.size}", color = plazaInk(0.52f), fontSize = 10.sp)
            }
            ranking.entries.take(10).forEach { entry ->
                val item = snapshot.byId[entry.id] ?: return@forEach
                Row(
                    Modifier.fillMaxWidth().clickable { onClick(item) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RankBadge(entry.rank)
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(item.title, color = MwTokens.ink, fontSize = 12.5.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            item.author.ifBlank { "未知创作者" } + " · " + item.typeLabel(),
                            color = plazaInk(0.52f), fontSize = 10.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    if (entry.delta != 0) {
                        Text(
                            (if (entry.delta > 0) "↑" else "↓") + kotlin.math.abs(entry.delta),
                            color = if (entry.delta > 0) Color(0xFF7FD1A0) else Color(0xFFE07B7B),
                            fontSize = 10.sp,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(7.dp))
        }
    }
}

@Composable
private fun RankBadge(rank: Int) {
    val top = rank <= 3
    Box(
        Modifier.size(24.dp).clip(RoundedCornerShape(8.dp))
            .background(
                when {
                    rank == 1 -> plazaPrimaryBg()
                    top -> plazaChipBg(0.20f)
                    else -> plazaChipBg(0.08f)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "$rank",
            color = when {
                rank == 1 -> plazaPrimaryFg()
                top -> MwTokens.ink
                else -> plazaInk(0.66f)
            },
            fontSize = 11.sp, fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CreatorCard(glass: PlazaGlass, creator: PlazaCreator, count: Int, onClick: () -> Unit) {
    MwGlassPanel(
        bd = glass.bd,
        spec = glass.spec,
        tier = glass.tier,
        modifier = Modifier.fillMaxWidth(),
        quality = MwGlassQuality.FULL,
        radius = glass.spec.radius,
        onClick = onClick
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
        Avatar(creator.avatar, creator.name, 46.dp)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(creator.name, color = MwTokens.ink, fontSize = 14.sp,
                    fontWeight = FontWeight.Bold, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
                if (creator.official) {
                    Text(
                        "官方", color = Color.Black, fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFD7A36A))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
            if (creator.bio.isNotBlank()) {
                Text(creator.bio, color = plazaInk(0.58f), fontSize = 11.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp))
            }
        }
        Text("$count 个资源", color = plazaInk(0.66f), fontSize = 10.sp)
        Text("  ›", color = plazaInk(0.52f), fontSize = 14.sp)
        }
    }
}

@Composable
private fun Avatar(url: String, name: String, size: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(plazaCardBg()),
        contentAlignment = Alignment.Center
    ) {
        if (url.isNotBlank()) {
            AndroidView(
                factory = { ctx ->
                    ImageView(ctx).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
                },
                update = { PlazaImages.load(url, it) },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                name.take(1).ifBlank { "?" }, color = MwTokens.ink,
                fontSize = 18.sp, fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CollectionCard(glass: PlazaGlass, snapshot: PlazaCatalog.Snapshot, c: PlazaCollection,
                           onClick: () -> Unit) {
    val list = snapshot.collectionItems(c)
    MwGlassPanel(
        bd = glass.bd,
        spec = glass.spec,
        tier = glass.tier,
        modifier = Modifier.fillMaxWidth(),
        quality = MwGlassQuality.FULL,
        radius = glass.spec.radius,
        onClick = onClick
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
        Cover(c.cover, Modifier.size(width = 104.dp, height = 82.dp))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (c.official) {
                    Text(
                        "官方", color = Color.Black, fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(end = 6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFD7A36A))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
                Text(c.title, color = MwTokens.ink, fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            }
            if (c.summary.isNotBlank()) {
                Text(c.summary, color = plazaInk(0.58f), fontSize = 10.5.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp))
            }
            Text(
                "${list.size} 个资源" + if (c.curatedBy.isBlank()) "" else " · ${c.curatedBy}",
                color = plazaInk(0.52f), fontSize = 10.sp,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
        }
    }
}

@Composable
private fun HintBlock(text: String) {
    Text(
        text, color = plazaInk(0.52f), fontSize = 12.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatorSheet(context: Context, creator: PlazaCreator, items: List<PlazaItem>,
                         onPick: (PlazaItem) -> Unit, onClose: () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(creator.avatar, creator.name, 56.dp)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(creator.name, color = MwTokens.ink, fontSize = 20.sp,
                        fontWeight = FontWeight.Bold)
                    if (creator.official) {
                        Text(
                            "官方", color = Color.Black, fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFFD7A36A))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                Text("${items.size} 个资源", color = plazaInk(0.52f), fontSize = 11.sp,
                    modifier = Modifier.padding(top = 3.dp))
            }
        }
        if (creator.bio.isNotBlank()) {
            Text(creator.bio, color = plazaInk(0.80f), fontSize = 12.sp,
                modifier = Modifier.padding(top = 12.dp))
        }
        val link = creator.homepage.ifBlank { creator.github }
        if (link.isNotBlank()) {
            TextButton(
                onClick = {
                    try {
                        context.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(link)
                            )
                        )
                    } catch (_: Throwable) {
                    }
                },
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("创作者主页  ↗", color = plazaGold(), fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        if (items.isEmpty()) {
            HintBlock("这位创作者还没有发布资源")
        } else {
            items.take(30).forEach { item ->
                Row(
                    Modifier.fillMaxWidth()
                        .clickable { onPick(item) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Cover(item.previewCover, Modifier.size(52.dp))
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(item.title, color = MwTokens.ink, fontSize = 13.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${item.typeLabel()} · ${item.sizeText()}",
                            color = plazaInk(0.52f), fontSize = 10.sp)
                    }
                }
            }
        }
        TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
            Text("关闭", color = plazaInk(0.52f), fontSize = 12.sp)
        }
    }
}

private fun kindLabel(kind: String): String = when (kind) {
    "new" -> "最新上架"
    "downloads" -> "下载榜"
    else -> "编辑精选"
}

private fun typeLabelOf(type: String): String = when (type) {
    "map" -> "地图"
    "model" -> "人物"
    "texture" -> "纹理"
    "other" -> "通用"
    else -> "全部"
}

@Composable
private fun SkeletonBlock() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(3) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(2) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(210.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(plazaSkeletonBg())
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyState(message: String?, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 36.dp, bottom = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("暂时没有资源", color = MwTokens.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(message ?: "官方资源正在整理，稍后再来看看",
            color = plazaInk(0.52f), fontSize = 12.sp,
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = plazaPrimaryBg(), contentColor = plazaPrimaryFg())
        ) { Text("重新加载", fontSize = 12.sp) }
    }
}

@Composable
private fun ModelSpecsCard(glass: PlazaGlass, item: PlazaItem) {
    MwGlassPanel(
        bd = glass.bd,
        spec = glass.spec,
        tier = glass.tier,
        modifier = Modifier.fillMaxWidth(),
        quality = MwGlassQuality.FULL,
        radius = glass.spec.radius
    ) {
        Column(Modifier.padding(12.dp)) {
            Text("模型参数", color = plazaInk(0.66f), fontSize = 11.sp,
                fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpecCell("格式", item.modelFormat.uppercase().ifBlank { "—" }, Modifier.weight(1f))
                SpecCell("面数", countText(item.modelPolygons), Modifier.weight(1f))
            }
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpecCell("骨骼", if (item.modelBones < 0) "—" else "${item.modelBones}",
                    Modifier.weight(1f))
                SpecCell("动画", if (item.modelAnimations < 0) "—" else "${item.modelAnimations}",
                    Modifier.weight(1f))
            }
            if (item.modelSoftware.isNotBlank()) {
                Text("制作软件 · ${item.modelSoftware}", color = plazaInk(0.52f), fontSize = 10.sp,
                    modifier = Modifier.padding(top = 9.dp))
            }
        }
    }
}

@Composable
private fun SpecCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, color = plazaInk(0.52f), fontSize = 9.5.sp)
        Text(value, color = MwTokens.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 1.dp))
    }
}

@Composable
private fun ProtocolCard(glass: PlazaGlass, context: Context, item: PlazaItem) {
    MwGlassPanel(
        bd = glass.bd,
        spec = glass.spec,
        tier = glass.tier,
        modifier = Modifier.fillMaxWidth(),
        quality = MwGlassQuality.FULL,
        radius = glass.spec.radius
    ) {
        Column(Modifier.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("授权协议", color = plazaInk(0.66f), fontSize = 11.sp,
                fontWeight = FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            val id = item.modelProtocol.ifBlank { item.license }
            if (id.isNotBlank()) {
                Text(id, color = plazaInk(0.80f), fontSize = 9.5.sp,
                    modifier = Modifier.clip(RoundedCornerShape(999.dp))
                        .background(plazaChipBg(0.08f))
                        .padding(horizontal = 7.dp, vertical = 2.dp))
            }
        }
        Text(item.protocolLabel(), color = MwTokens.ink, fontSize = 14.sp,
            fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 8.dp)) {
            FlagChip(if (item.allowCommercial) "可商用" else "商用需授权",
                item.allowCommercial, Color(0xFF7FD1A0))
            FlagChip(if (item.allowModify) "可修改" else "修改需授权",
                item.allowModify, Color(0xFF7FD1A0))
            FlagChip(if (item.requireCredit) "需署名" else "无需署名",
                true, Color(0xFFD7A36A))
        }
        if (item.modelUsage.isNotBlank()) {
            Text(item.modelUsage, color = plazaInk(0.66f), fontSize = 11.sp,
                modifier = Modifier.padding(top = 9.dp))
        }
        if (item.modelProtocolUrl.isNotBlank()) {
            TextButton(
                onClick = {
                    try {
                        context.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(item.modelProtocolUrl)
                            )
                        )
                    } catch (_: Throwable) {
                    }
                },
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("查看协议全文  ↗", color = plazaGold(), fontSize = 11.sp)
            }
        }
        }
    }
}

@Composable
private fun ThirdPartyCard(glass: PlazaGlass, context: Context, item: PlazaItem) {
    MwGlassPanel(
        bd = glass.bd,
        spec = glass.spec,
        tier = glass.tier,
        modifier = Modifier.fillMaxWidth(),
        quality = MwGlassQuality.FULL,
        radius = glass.spec.radius,
        tint = Color(0x38D7A36A)
    ) {
        Column(Modifier.padding(12.dp)) {
        Text("第三方传输", color = plazaGold(), fontSize = 11.sp,
            fontWeight = FontWeight.Medium)
        Text("本资源非原作者上传，由第三方依据 ${item.licenseLabel()} 分发。",
            color = plazaInk(0.80f), fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
        if (item.attribution.isNotBlank()) {
            Text(item.attribution, color = plazaInk(0.66f), fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp))
        }
        if (item.licenseUrl.isNotBlank()) {
            TextButton(
                onClick = {
                    try {
                        context.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(item.licenseUrl)
                            )
                        )
                    } catch (_: Throwable) {
                    }
                },
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("查看许可协议  ↗", color = plazaGold(), fontSize = 11.sp)
            }
        }
        }
    }
}

@Composable
private fun FlagChip(label: String, ok: Boolean, tint: Color) {
    Text(
        label,
        color = if (ok) tint else plazaInk(0.52f),
        fontSize = 10.sp,
        modifier = Modifier.clip(RoundedCornerShape(999.dp))
            .background(if (ok) tint.copy(alpha = 0.14f) else plazaChipBg(0.07f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
private fun JsonFieldsCard(glass: PlazaGlass, item: PlazaItem) {
    MwGlassPanel(
        bd = glass.bd,
        spec = glass.spec,
        tier = glass.tier,
        modifier = Modifier.fillMaxWidth(),
        quality = MwGlassQuality.FULL,
        radius = glass.spec.radius
    ) {
        Column(Modifier.padding(12.dp)) {
            Text("JSON 字段 · model", color = plazaInk(0.66f), fontSize = 11.sp,
                fontWeight = FontWeight.Medium)
            Text(item.modelJson, color = plazaInk(0.72f), fontSize = 9.5.sp,
                fontFamily = FontFamily.Monospace, lineHeight = 14.sp,
                modifier = Modifier.padding(top = 7.dp))
        }
    }
}

private fun countText(n: Long): String =
    if (n < 0) "—" else String.format(Locale.CHINA, "%,d", n)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailSheet(context: Context, glass: PlazaGlass, item: PlazaItem, creator: PlazaCreator?,
                        scope: kotlinx.coroutines.CoroutineScope, onChanged: () -> Unit,
                        onClose: () -> Unit) {
    var progress by remember { mutableFloatStateOf(-1f) }
    var downloading by remember { mutableStateOf(false) }
    var file by remember { mutableStateOf<File?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var fav by remember(item.id) { mutableStateOf(PlazaFavorites.isFavorite(context, item.id)) }
    val needUpdate = remember(file, item.id) {
        file != null && PlazaFlags.updates() && PlazaLibrary.hasUpdate(context, item)
    }

    LaunchedEffect(item.id) {
        file = withContext(Dispatchers.IO) { PlazaDownloader.downloaded(context, item) }
    }

    Column(
        Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp)
    ) {
        Cover(item.previewCover, Modifier.fillMaxWidth().height(190.dp))
        Text(item.title, color = MwTokens.ink, fontSize = 21.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 12.dp))
        val who = creator?.name?.ifBlank { item.author } ?: item.author.ifBlank { "未知创作者" }
        Text(who, color = plazaGold(), fontSize = 12.sp,
            modifier = Modifier.padding(top = 3.dp))
        if (creator != null && creator.bio.isNotBlank()) {
            Text(creator.bio, color = plazaInk(0.66f), fontSize = 11.sp,
                modifier = Modifier.padding(top = 3.dp))
        }
        if (creator != null && creator.homepage.isNotBlank()) {
            TextButton(
                onClick = {
                    try {
                        context.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(creator.homepage)
                            )
                        )
                    } catch (_: Throwable) {
                    }
                },
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("作者主页  ↗", color = plazaGold(), fontSize = 11.sp)
            }
        }
        Text("${item.typeLabel()} · ${item.sizeText()} · ${item.version}",
            color = plazaInk(0.66f), fontSize = 11.sp, modifier = Modifier.padding(top = 5.dp))
        if (item.summary.isNotBlank()) {
            Text(item.summary, color = plazaInk(0.80f), fontSize = 13.sp,
                modifier = Modifier.padding(top = 12.dp))
        }
        if (PlazaFlags.detailSpecs() && item.hasModelInfo()) {
            Spacer(Modifier.height(14.dp))
            ModelSpecsCard(glass, item)
        }
        if (item.thirdParty && PlazaFlags.detailProtocol()) {
            Spacer(Modifier.height(10.dp))
            ThirdPartyCard(glass, context, item)
        }
        if (PlazaFlags.detailProtocol()
            && (item.modelProtocol.isNotBlank() || item.modelUsage.isNotBlank()
                    || item.license.isNotBlank())
        ) {
            Spacer(Modifier.height(10.dp))
            ProtocolCard(glass, context, item)
        }
        if (PlazaFlags.detailJson() && item.modelJson.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            JsonFieldsCard(glass, item)
        }
        if (item.isOfficial()) {
            Text("Release  ${item.releaseTag}", color = plazaInk(0.52f), fontSize = 10.sp,
                modifier = Modifier.padding(top = 10.dp))
            Text("SHA-256  ${item.sha256.take(24)}…", color = plazaInk(0.52f), fontSize = 10.sp)
        } else {
            Text(item.sourceLabel() + if (item.cloudNote.isBlank()) "" else " · ${item.cloudNote}",
                color = plazaGold(), fontSize = 11.sp,
                modifier = Modifier.padding(top = 10.dp))
        }
        message?.let {
            Text(it, color = MwTokens.danger, fontSize = 11.sp,
                modifier = Modifier.padding(top = 8.dp))
        }
        if (progress >= 0f) {
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(99.dp))
                    .background(plazaTrackBg())
            ) {
                Box(
                    Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(4.dp)
                        .background(plazaPrimaryBg())
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        if (item.isOfficial()) {
            val lowerAsset = item.assetName.lowercase()
            val isBb = lowerAsset.endsWith(".bbmodel")
            val isObjZip = lowerAsset.endsWith(".zip") && item.type == "model"
            if (isBb || isObjZip) {
                TextButton(
                    onClick = {
                        val i = if (isBb) {
                            Intent(context, BbPreviewActivity::class.java).apply {
                                putExtra(BbPreviewActivity.EXTRA_URL, item.downloadUrl())
                                putExtra(BbPreviewActivity.EXTRA_NAME, item.title)
                                putExtra(BbPreviewActivity.EXTRA_KEY, item.sha256)
                                putExtra(BbPreviewActivity.EXTRA_SIZE, item.size)
                            }
                        } else {
                            Intent(context, ObjZipPreviewActivity::class.java).apply {
                                putExtra(ObjZipPreviewActivity.EXTRA_URL, item.downloadUrl())
                                putExtra(ObjZipPreviewActivity.EXTRA_NAME, item.title)
                                putExtra(ObjZipPreviewActivity.EXTRA_KEY, item.sha256)
                                putExtra(ObjZipPreviewActivity.EXTRA_SIZE, item.size)
                            }
                        }
                        context.startActivity(i)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("在线预览（免下载）", color = plazaGold(),
                        fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
            Button(
                onClick = {
                    if (file != null && !needUpdate) {
                        openPlazaFile(context, file!!, item)
                        return@Button
                    }
                    if (downloading) return@Button
                    downloading = true
                    progress = 0f
                    message = null
                    scope.launch {
                        try {
                            val f = withContext(Dispatchers.IO) {
                                PlazaDownloader.download(context, item,
                                    Downloader.Progress { done, total ->
                                        if (total > 0) progress = done.toFloat() / total
                                    }, Downloader.NEVER)
                            }
                            PlazaLibrary.remember(context, item, f)
                            val where = withContext(Dispatchers.IO) {
                                PlazaExport.saveOnce(context, item, f)
                            }
                            val pluginItem = com.mineways.plaza.PlazaPluginInstall.isPlugin(item)
                            if (pluginItem) {
                                com.mineways.plaza.PlazaPluginInstall.afterDownload(context, item, f)
                            }
                            file = f
                            progress = -1f
                            message = if (pluginItem)
                                "下载完成，正在安装插件…"
                            else if (!where.isNullOrEmpty())
                                "下载完成，已保存到 $where"
                            else
                                "下载完成，已加入资源管家"
                            onChanged()
                        } catch (t: Throwable) {
                            progress = -1f
                            message = t.message ?: "下载失败"
                        } finally {
                            downloading = false
                        }
                    }
                },
                enabled = !downloading,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = plazaPrimaryBg(), contentColor = plazaPrimaryFg())
            ) {
                Text(
                    if (needUpdate) "更新到 v${item.version}"
                    else if (file != null) "打开资源"
                    else if (downloading) "下载中…"
                    else "下载",
                    fontSize = 13.sp, fontWeight = FontWeight.Bold
                )
            }
            TextButton(
                onClick = {
                    fav = PlazaFavorites.toggle(context, item.id)
                    onChanged()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = null,
                    tint = if (fav) Color(0xFFE0679A) else plazaInk(0.66f),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(if (fav) "已收藏" else "收藏",
                    color = if (fav) Color(0xFFE0679A) else plazaInk(0.80f), fontSize = 12.sp)
            }
            if (file != null) {
                TextButton(onClick = { sharePlazaFile(context, file!!) }, modifier = Modifier.fillMaxWidth()) {
                    Text("分享文件", color = plazaInk(0.80f), fontSize = 12.sp)
                }
            }
        } else {
            Button(
                onClick = { PlazaCloudLinks.open(context, item) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = plazaPrimaryBg(), contentColor = plazaPrimaryFg())
            ) { Text("打开云盘", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
            if (item.accessCode.isNotBlank()) {
                TextButton(
                    onClick = {
                        if (PlazaCloudLinks.copyCode(context, item)) message = "提取码已复制"
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("复制提取码 ${item.accessCode}", color = plazaInk(0.80f), fontSize = 12.sp) }
            }
        }
        TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
            Text("关闭", color = plazaInk(0.52f), fontSize = 12.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibrarySheet(context: Context, snapItems: List<PlazaItem>, onChanged: () -> Unit,
                         onClose: () -> Unit) {
    var items by remember { mutableStateOf(PlazaLibrary.list(context)) }
    var busyId by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth().padding(20.dp)) {
        Text("资源管家", color = MwTokens.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("${items.size} 个资源 · ${PlazaRepo.humanSize(PlazaLibrary.totalSize(context))}",
            color = plazaInk(0.52f), fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
        if (items.isEmpty()) {
            Text("还没有下载资源", color = plazaInk(0.52f), fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 22.dp))
        }
        items.forEach { entry ->
            val plazaItem = snapItems.firstOrNull { it.id == entry.id }
            val updatable = PlazaFlags.updates() && plazaItem != null
                    && PlazaLibrary.hasUpdate(context, plazaItem)
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(entry.title.ifBlank { entry.id }, color = MwTokens.ink, fontSize = 13.sp)
                    Text(PlazaRepo.humanSize(entry.size) + " · " + entry.releaseTag,
                        color = plazaInk(0.52f), fontSize = 10.sp)
                }
                if (updatable) {
                    TextButton(enabled = busyId != entry.id, onClick = {
                        busyId = entry.id
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    PlazaDownloader.download(context, plazaItem,
                                        Downloader.Progress { _, _ -> }, Downloader.NEVER)
                                }
                                items = PlazaLibrary.list(context)
                                onChanged()
                                Toast.makeText(context, "已更新到 ${plazaItem.version}",
                                    Toast.LENGTH_SHORT).show()
                            } catch (t: Throwable) {
                                Toast.makeText(context, "更新失败：" + (t.message ?: "未知错误"),
                                    Toast.LENGTH_SHORT).show()
                            } finally {
                                busyId = ""
                            }
                        }
                    }) {
                        Text(if (busyId == entry.id) "更新中…" else "更新",
                            color = plazaGold(), fontSize = 11.sp)
                    }
                }
                TextButton(onClick = {
                    val pi = com.mineways.plaza.PlazaCatalog.loadCached(context)?.byId?.get(entry.id)
                    openPlazaFile(context, File(entry.path), pi)
                }) {
                    Text("打开", color = MwTokens.ink, fontSize = 11.sp)
                }
                TextButton(onClick = {
                    PlazaLibrary.remove(context, entry.id)
                    items = PlazaLibrary.list(context)
                    onChanged()
                }) { Text("删除", color = MwTokens.danger, fontSize = 11.sp) }
            }
        }
        TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
            Text("关闭", color = plazaInk(0.52f), fontSize = 12.sp)
        }
    }
}

@Composable
private fun CacheSheet(context: Context, onClose: () -> Unit) {
    var stats by remember { mutableStateOf(PlazaCache.stats(context)) }
    var confirmDeleteAll by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth().padding(20.dp)) {
        Text("缓存与存储", color = MwTokens.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("合计 ${PlazaRepo.humanSize(stats.total())}", color = plazaInk(0.52f),
            fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
        CacheRow("封面图缓存", stats.cover) {
            scope.launch {
                val freed = withContext(Dispatchers.IO) { PlazaImages.clearCovers(context) }
                Toast.makeText(context, "已清理 " + PlazaRepo.humanSize(freed),
                    Toast.LENGTH_SHORT).show()
                stats = PlazaCache.stats(context)
            }
        }
        CacheRow("预览 / 解压缓存", stats.preview) {
            scope.launch {
                val freed = withContext(Dispatchers.IO) { PlazaCache.clearPreview(context) }
                Toast.makeText(context, "已清理 " + PlazaRepo.humanSize(freed),
                    Toast.LENGTH_SHORT).show()
                stats = PlazaCache.stats(context)
            }
        }
        CacheRow("已下载资源", stats.models) { confirmDeleteAll = true }
        Text("预览缓存上限由云端 plaza_cache_max_mb 控制，超出后自动淘汰最旧模型。",
            color = plazaInk(0.46f), fontSize = 10.sp,
            modifier = Modifier.padding(top = 10.dp))
        TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
            Text("关闭", color = plazaInk(0.52f), fontSize = 12.sp)
        }
    }
    if (confirmDeleteAll) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            title = { Text("删除全部已下载资源？") },
            text = { Text("会删除资源管家中的文件，已导出到 Download 目录的副本不受影响。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteAll = false
                    scope.launch {
                        val freed = withContext(Dispatchers.IO) {
                            var n = 0L
                            PlazaLibrary.list(context).forEach { e ->
                                n += e.size
                                PlazaLibrary.remove(context, e.id)
                            }
                            n
                        }
                        Toast.makeText(context, "已删除 " + PlazaRepo.humanSize(freed),
                            Toast.LENGTH_SHORT).show()
                        stats = PlazaCache.stats(context)
                    }
                }) { Text("删除", color = MwTokens.danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAll = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun CacheRow(label: String, bytes: Long, onClear: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, color = MwTokens.ink, fontSize = 13.sp)
            Text(PlazaRepo.humanSize(bytes), color = plazaInk(0.52f), fontSize = 10.sp)
        }
        TextButton(onClick = onClear, enabled = bytes > 0) {
            Text("清理", color = if (bytes > 0) Color(0xFFD7A36A) else plazaInk(0.28f),
                fontSize = 11.sp)
        }
    }
}

private fun plazaInk(alpha: Float = 1f): Color = MwTokens.ink.copy(alpha = alpha)
private fun plazaSheetBg(): Color = if (MwTokens.isDark) Color(0xFF111216) else Color(0xFFFAFBFD)
private fun plazaCardBg(): Color = if (MwTokens.isDark) Color(0xFF25282E) else Color(0xFFE6ECF5)
private fun plazaSkeletonBg(): Color = if (MwTokens.isDark) Color(0xFF17191E) else Color(0xFFE3EAF4)
private fun plazaTrackBg(): Color = if (MwTokens.isDark) Color(0xFF2A2D33) else Color(0xFFDCE4F0)
private fun plazaChipBg(alpha: Float): Color = MwTokens.ink.copy(alpha = if (MwTokens.isDark) alpha else alpha * 0.65f)
private fun plazaPrimaryBg(): Color = if (MwTokens.isDark) Color.White else Color(0xFF182230)
private fun plazaPrimaryFg(): Color = if (MwTokens.isDark) Color.Black else Color.White
private fun plazaGold(): Color = if (MwTokens.isDark) Color(0xFFD7A36A) else Color(0xFFB06D1F)

private fun openPlazaFile(context: Context, file: File, item: com.mineways.plaza.PlazaItem? = null) {
    if (!file.isFile) return
    if (item != null && com.mineways.plaza.PlazaPluginInstall.openOrInstall(context, item, file)) return
    try {
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context, context.packageName + ".fileprovider", file
        )
        val it = android.content.Intent(context, com.mineways.open.OpenWithActivity::class.java)
        it.action = android.content.Intent.ACTION_VIEW
        it.data = uri
        it.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(it)
    } catch (_: Throwable) {
    }
}

private fun sharePlazaFile(context: Context, file: File) {
    if (!file.isFile) return
    try {
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context, context.packageName + ".fileprovider", file
        )
        val it = android.content.Intent(android.content.Intent.ACTION_SEND)
        it.type = "application/octet-stream"
        it.putExtra(android.content.Intent.EXTRA_STREAM, uri)
        it.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(android.content.Intent.createChooser(it, "分享资源"))
    } catch (_: Throwable) {
    }
}
