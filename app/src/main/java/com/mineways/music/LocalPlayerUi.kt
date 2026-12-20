package com.mineways.music

import org.json.JSONObject
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mineways.ui.MwTokens
import com.mineways.ui.MwType
import kotlin.math.abs
import kotlin.math.sin

/**
 * 本地播放器界面（Compose）。
 *
 * 复用首页那套令牌：纯黑底 + 强调色光晕 + 细描边卡片，
 * 和 App 其它页面是同一支设计语言，不再另起一套原生控件。
 */

/** 队列里的一行。 */
data class LpTrack(
        val name: String,
        val kgm: Boolean,
        val sub: String = "",
)

/**
 * 界面状态。Java 侧（LocalPlayerActivity）只负责写字段，
 * Compose 靠 mutableStateOf 自动重组。
 */
class LpState {
    var title by mutableStateOf("未选择曲目")
    var quality by mutableStateOf("选择或扫描音频开始播放")
    var detail by mutableStateOf("")
    var status by mutableStateOf("支持 KGM / KGMA / VPR / FLAC / MP3 / M4A / WAV")

    var posMs by mutableStateOf(0)
    var durMs by mutableStateOf(0)
    var playing by mutableStateOf(false)

    var queue by mutableStateOf<List<LpTrack>>(emptyList())
    var currentIndex by mutableStateOf(-1)
    var scanning by mutableStateOf(false)
    var repeatMode by mutableStateOf(0)

    // 音效：Java 侧从 SharedPreferences / AudioFx 回读后写入
    var fxEq by mutableStateOf(false)
    var eqPreset by mutableStateOf(0)
    var fxBass by mutableStateOf(false)
    var fxSurr by mutableStateOf(false)
    var fxLoud by mutableStateOf(false)
    var fxBassLevel by mutableStateOf(400)
    var fxSurrLevel by mutableStateOf(500)
    var fxLoudLevel by mutableStateOf(300)

    // 母带-V：开启后接管整条音效链，下方手动音效全部灰显
    var masterOn by mutableStateOf(false)
}

/** Java → Compose 的交互出口。 */
interface LpCallbacks {
    fun onBack()
    fun onPickFile()
    fun onScan()
    fun onScanLongPress()
    fun onPathInput()
    fun onPrev()
    fun onNext()
    fun onTogglePlay()
    fun onSeek(permille: Int)
    fun onCycleRepeat()
    fun onSelectQueue(index: Int)
    fun onFxEq(on: Boolean)
    fun onFxEqPreset(index: Int)
    fun onFxToggle(key: String, on: Boolean)
    fun onFxLevel(key: String, level: Int)
    fun onFxReset()
    fun onMasterToggle(on: Boolean)
    fun onMasterLogs()
}

/** Java 侧入口：把 Compose 内容挂到 ComposeView 上。 */
fun bindLocalPlayer(view: ComposeView, state: LpState, callbacks: LpCallbacks) {
    bindLocalPlayer(view, state, callbacks, null)
}

/**
 * 带插件覆盖的版本。ui 来自 PluginUi.overrides(context, "local-player")：
 * 插件可以改标题文案、隐藏封面卡、换强调色，页面本身不需要知道是哪个插件。
 */
fun bindLocalPlayer(view: ComposeView, state: LpState, callbacks: LpCallbacks, ui: JSONObject?) {
    view.setContent {
        val context = LocalContext.current
        // spec() 内部会 applyTheme，页面里读到的 MwTokens.* 就是用户主题色
        val spec = remember(context) { MwTokens.spec(context) }
        LocalPlayerPage(state, callbacks, spec, ui)
    }
}

/** 插件 ui 覆盖：取文本，没配或空串都用默认值。 */
private fun pluginText(ui: JSONObject?, slot: String, key: String, def: String): String {
    val v = ui?.optJSONObject(slot)?.optString(key) ?: return def
    return v.ifBlank { def }
}

/** 插件 ui 覆盖：取颜色，解析失败当作没配（不让一个错色值把整页拖黑）。 */
private fun pluginColor(ui: JSONObject?, slot: String, key: String): Color? {
    val s = ui?.optJSONObject(slot)?.optString(key)
    if (s.isNullOrBlank()) {
        return null
    }
    return try {
        Color(android.graphics.Color.parseColor(s))
    } catch (t: Throwable) {
        null
    }
}

@Composable
private fun LocalPlayerPage(state: LpState, cb: LpCallbacks, spec: MwTokens.Spec, ui: JSONObject?) {
    val accent = pluginColor(ui, "accent", "color") ?: spec.accent
    val titleText = pluginText(ui, "title", "text", "本地播放")
    val titleSub = pluginText(ui, "title", "sub", "无损 · 内存解密")
    val coverVisible = ui?.optJSONObject("cover")?.optBoolean("visible", true) ?: true
    val top = MwTokens.textPrimary
    val sub = MwTokens.textSecondary
    val faint = MwTokens.textTertiary
    var fxOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val screenH = LocalConfiguration.current.screenHeightDp
    val coverH = (screenH * 0.26f).coerceIn(150f, 230f).dp

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        // 顶部强调色光晕：纯黑底上给一层纵深，和首页流光同源
        Box(Modifier
                .fillMaxWidth()
                .height(560.dp)
                .drawBehind {
                    drawRect(Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.20f), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.12f),
                            radius = size.height * 0.95f))
                })

        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            TopBar(top, sub, accent, cb, titleText, titleSub) { fxOpen = true }

            if (coverVisible) {
                CoverCard(state, accent, top, faint, coverH)
            }

            ProgressArea(state, accent, sub, faint, cb)

            Controls(state, accent, sub, cb)

            QueueHeader(state.queue.size, state.scanning, sub, faint)

            if (state.queue.isEmpty()) {
                QueueEmpty(Modifier.weight(1f), accent, sub, faint, cb)
            } else {
                SearchField(query, faint, accent) { query = it }
                val shown = if (query.isBlank()) state.queue
                else state.queue.filter { it.name.contains(query, ignoreCase = true) }
                if (shown.isEmpty()) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("没有匹配的曲目", style = MwType.caption.copy(color = faint))
                    }
                } else {
                    LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
                    ) {
                        itemsIndexed(shown) { i, item ->
                            val real = state.queue.indexOf(item).let { if (it < 0) i else it }
                            QueueRow(item, real == state.currentIndex, state.playing,
                                    accent, top, sub, faint) { cb.onSelectQueue(real) }
                        }
                    }
                }
            }

            BottomTools(accent, sub, cb)
            // 状态行：扫描进度 / 报错 / 播放模式这些反馈都落在这里
            Text(
                    state.status,
                    style = MwType.caption.copy(color = faint, fontSize = 10.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
            )
        }

        // 音效抽屉：遮罩 + 底部面板
        AnimatedVisibility(
                visible = fxOpen,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(140)),
        ) {
            Box(Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(indication = null, interactionSource = null) { fxOpen = false })
        }
        AnimatedVisibility(
                visible = fxOpen,
                enter = slideInVertically(tween(240)) { it },
                exit = slideOutVertically(tween(200)) { it },
                modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            FxSheet(state, accent, top, faint, cb) { fxOpen = false }
        }
    }
}

@Composable
private fun TopBar(top: Color, sub: Color, accent: Color, cb: LpCallbacks,
                   titleText: String, titleSub: String, onFx: () -> Unit) {
    Row(
            Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.07f))
                .clickable { cb.onBack() },
                contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.ChevronLeft, "返回", tint = sub, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(titleText, style = MwType.headline.copy(color = top, fontWeight = FontWeight.Bold))
            Text(titleSub, style = MwType.caption.copy(color = sub, fontSize = 10.5.sp))
        }
        Row(Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .clickable(onClick = onFx)
                .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(Icons.Rounded.Equalizer, null, tint = accent, modifier = Modifier.size(14.dp))
            Text("音效", style = MwType.caption.copy(color = top, fontSize = 11.5.sp))
        }
    }
}

@Composable
private fun CoverCard(state: LpState, accent: Color, top: Color, faint: Color, height: Dp) {
    Box(
            Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
                    .height(height)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.verticalGradient(listOf(
                            accent.copy(alpha = 0.16f),
                            Color(0xFF15181F),
                            Color(0xFF0E1015))))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(24.dp)),
    ) {
        Spectrum(state.playing, accent,
                Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 22.dp))

        Column(Modifier.align(Alignment.BottomStart)
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)) {
            Text(
                    state.title,
                    style = MwType.title.copy(color = top, fontSize = 19.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                        state.quality,
                        style = MwType.caption.copy(color = accent, fontSize = 10.5.sp),
                        modifier = Modifier
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.14f))
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                )
                if (state.detail.isNotEmpty()) {
                    Text(
                            state.detail,
                            style = MwType.caption.copy(color = faint, fontSize = 10.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * 频谱：有 Visualizer 数据时画<b>真实音频的频段</b>（跟着鼓点跳），
 * 没有（未授权录音 / 设备不支持）才退回装饰动画。
 * 暂停后振幅归零即停止重绘。
 */
@Composable
private fun Spectrum(playing: Boolean, color: Color, modifier: Modifier = Modifier) {
    var t by remember { mutableFloatStateOf(0f) }
    var liveBands by remember { mutableStateOf<FloatArray?>(null) }
    val smooth = remember { FloatArray(LocalPlayerService.AudioLevels.BANDS) }
    val amp by animateFloatAsState(if (playing) 1f else 0f, tween(520))

    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                t = (now - start) / 1_000_000_000f
                // 引用替换才会触发重组：Service 每次采集都换一个新数组
                if (LocalPlayerService.AudioLevels.live) {
                    val b = LocalPlayerService.AudioLevels.bands
                    if (b !== liveBands) liveBands = b
                } else if (liveBands != null) {
                    liveBands = null
                }
            }
        }
    }

    if (amp > 0.01f) {
        Canvas(modifier) {
            val live = liveBands
            if (live != null && live.isNotEmpty()) {
                // 真实频谱：平滑一下，避免逐帧抖动
                val n = minOf(live.size, smooth.size)
                for (i in 0 until smooth.size) {
                    val target = if (i < n) live[i] else 0f
                    smooth[i] += (target - smooth[i]) * 0.35f
                }
                val slot = size.width / smooth.size
                val w = slot * 0.36f
                for (i in smooth.indices) {
                    val level = (0.06f + smooth[i] * 0.94f).coerceIn(0f, 1f) * amp
                    val bh = (size.height * 0.06f).coerceAtLeast(level * size.height * 0.9f)
                    val x = slot * i + (slot - w) / 2f
                    drawRoundRect(
                            color = color.copy(alpha = 0.16f + 0.55f * level),
                            topLeft = Offset(x, size.height - bh),
                            size = Size(w, bh),
                            cornerRadius = CornerRadius(w / 2f, w / 2f),
                    )
                }
            } else {
                val bars = 26
                val slot = size.width / bars
                val w = slot * 0.36f
                for (i in 0 until bars) {
                    val base = abs(sin(t * 1.9f + i * 1.31f) * sin(t * 0.83f + i * 0.67f))
                    val level = (0.18f + 0.82f * base) * amp
                    val bh = (size.height * 0.08f).coerceAtLeast(level * size.height * 0.62f)
                    val x = slot * i + (slot - w) / 2f
                    drawRoundRect(
                            color = color.copy(alpha = 0.10f + 0.32f * level),
                            topLeft = Offset(x, size.height - bh),
                            size = Size(w, bh),
                            cornerRadius = CornerRadius(w / 2f, w / 2f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressArea(state: LpState, accent: Color, sub: Color, faint: Color, cb: LpCallbacks) {
    var dragging by remember { mutableStateOf(false) }
    var dragRatio by remember { mutableFloatStateOf(0f) }
    val ratio = if (dragging) dragRatio
    else if (state.durMs > 0) (state.posMs.toFloat() / state.durMs).coerceIn(0f, 1f) else 0f

    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Canvas(
                Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .pointerInput(state.durMs) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                dragging = true
                                dragRatio = (down.position.x / size.width).coerceIn(0f, 1f)
                                do {
                                    val ev = awaitPointerEvent()
                                    val p = ev.changes.firstOrNull() ?: break
                                    dragRatio = (p.position.x / size.width).coerceIn(0f, 1f)
                                    p.consume()
                                } while (ev.changes.any { it.pressed })
                                dragging = false
                                cb.onSeek((dragRatio * 1000).toInt())
                            }
                        },
        ) {
            val cy = size.height / 2f
            val th = 4.dp.toPx()
            val r = th / 2f
            drawRoundRect(
                    color = Color.White.copy(alpha = 0.12f),
                    topLeft = Offset(0f, cy - r),
                    size = Size(size.width, th),
                    cornerRadius = CornerRadius(r, r),
            )
            if (ratio > 0f) {
                drawRoundRect(
                        brush = Brush.horizontalGradient(
                                listOf(accent.copy(alpha = 0.65f), accent)),
                        topLeft = Offset(0f, cy - r),
                        size = Size(size.width * ratio, th),
                        cornerRadius = CornerRadius(r, r),
                )
            }
            val radius = (if (dragging) 7f else 4.5f).dp.toPx()
            drawCircle(accent, radius, Offset(size.width * ratio, cy))
        }
        Row(Modifier.fillMaxWidth()) {
            Text(fmt(state.posMs), style = MwType.mono.copy(color = sub, fontSize = 11.sp))
            Spacer(Modifier.weight(1f))
            Text(fmt(state.durMs), style = MwType.mono.copy(color = faint, fontSize = 11.sp))
        }
    }
}

private fun fmt(ms: Int): String {
    if (ms <= 0) return "0:00"
    val s = ms / 1000
    return String.format(java.util.Locale.ROOT, "%d:%02d", s / 60, s % 60)
}

@Composable
private fun Controls(state: LpState, accent: Color, sub: Color, cb: LpCallbacks) {
    val playing = state.playing
    val repeatIcon = when (state.repeatMode) {
        1 -> Icons.Rounded.RepeatOne
        else -> Icons.Rounded.Repeat
    }
    val btnScale by animateFloatAsState(if (playing) 0.94f else 1f, tween(160))

    Row(
            Modifier.fillMaxWidth().height(82.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
    ) {
        Box(Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable { cb.onCycleRepeat() },
                contentAlignment = Alignment.Center) {
            Icon(repeatIcon, "播放模式",
                    tint = if (state.repeatMode == 0) MwTokens.textTertiary else accent,
                    modifier = Modifier.size(20.dp))
        }

        Spacer(Modifier.width(12.dp))
        CtrlIcon(Icons.Rounded.SkipPrevious, sub, 30.dp) { cb.onPrev() }
        Spacer(Modifier.width(16.dp))

        Box(Modifier
                .size(64.dp)
                .scale(btnScale)
                .clip(CircleShape)
                .background(accent)
                .clickable { cb.onTogglePlay() },
                contentAlignment = Alignment.Center) {
            Icon(
                    if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    if (playing) "暂停" else "播放",
                    tint = Color(0xFF0B0D12),
                    modifier = Modifier
                            .size(32.dp)
                            .offset(x = if (playing) 0.dp else 1.5.dp),
            )
        }

        Spacer(Modifier.width(16.dp))
        CtrlIcon(Icons.Rounded.SkipNext, sub, 30.dp) { cb.onNext() }
        Spacer(Modifier.width(12.dp))
        Box(Modifier.size(40.dp))
    }
}

@Composable
private fun CtrlIcon(icon: ImageVector, tint: Color, size: Dp, onClick: () -> Unit) {
    Box(Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
            contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size))
    }
}

@Composable
private fun QueueHeader(count: Int, scanning: Boolean, sub: Color, faint: Color) {
    Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 14.dp, top = 4.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("队列", style = MwType.headline.copy(
                color = sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
        Spacer(Modifier.width(8.dp))
        Text("$count 首", style = MwType.caption.copy(color = faint, fontSize = 11.sp))
        Spacer(Modifier.weight(1f))
        if (scanning) {
            Text("扫描中…", style = MwType.caption.copy(color = faint, fontSize = 11.sp))
        }
    }
}

@Composable
private fun QueueEmpty(modifier: Modifier, accent: Color, sub: Color, faint: Color, cb: LpCallbacks) {
    Column(
            modifier.fillMaxWidth().padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(accent.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.MusicNote, null, tint = accent.copy(alpha = 0.8f),
                    modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text("队列还是空的", style = MwType.headline.copy(color = sub, fontSize = 14.sp))
        Spacer(Modifier.height(4.dp))
        Text("选文件、扫全盘或输入路径都能加进来",
                style = MwType.caption.copy(color = faint, fontSize = 11.sp),
                textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillAction("选择文件", accent, true) { cb.onPickFile() }
            PillAction("扫描本机", accent, false) { cb.onScan() }
        }
    }
}

@Composable
private fun PillAction(label: String, accent: Color, filled: Boolean, onClick: () -> Unit) {
    Box(
            Modifier
                    .clip(CircleShape)
                    .background(if (filled) accent else Color.White.copy(alpha = 0.08f))
                    .border(1.dp,
                            if (filled) Color.Transparent else Color.White.copy(alpha = 0.12f),
                            CircleShape)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Text(
                label,
                style = MwType.body.copy(
                        color = if (filled) Color(0xFF0B0D12) else MwTokens.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium),
        )
    }
}

@Composable
private fun SearchField(query: String, faint: Color, accent: Color, onChange: (String) -> Unit) {
    Row(
            Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = faint, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text("搜索队列", style = MwType.caption.copy(color = faint, fontSize = 12.sp))
            }
            BasicTextField(
                    value = query,
                    onValueChange = onChange,
                    singleLine = true,
                    textStyle = MwType.body.copy(color = MwTokens.textPrimary, fontSize = 12.5.sp),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun QueueRow(
        item: LpTrack,
        current: Boolean,
        playing: Boolean,
        accent: Color,
        top: Color,
        sub: Color,
        faint: Color,
        onClick: () -> Unit,
) {
    Row(
            Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (current) accent.copy(alpha = 0.12f) else Color.Transparent)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) {
            if (current && playing) {
                MiniEqualizer(accent)
            } else {
                Icon(Icons.Rounded.MusicNote, null,
                        tint = if (current) accent else faint.copy(alpha = 0.6f),
                        modifier = Modifier.size(15.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                    item.name,
                    style = MwType.body.copy(
                            color = if (current) top else sub,
                            fontSize = 13.sp,
                            fontWeight = if (current) FontWeight.Medium else FontWeight.Normal),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
            )
            if (item.sub.isNotEmpty()) {
                Text(item.sub, style = MwType.caption.copy(color = faint, fontSize = 10.sp),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (item.kgm) {
            Text(
                    "加密",
                    style = MwType.badge.copy(color = Color(0xFFFFC66D)),
                    modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x1AFFC66D))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun MiniEqualizer(accent: Color) {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now -> t = (now - start) / 1_000_000_000f }
        }
    }
    Canvas(Modifier.size(14.dp, 12.dp)) {
        val w = size.width / 5f
        for (i in 0 until 3) {
            val level = 0.3f + 0.7f * abs(sin(t * 2.6f + i * 1.4f))
            val bh = size.height * level
            drawRoundRect(
                    color = accent,
                    topLeft = Offset(i * w * 2f, size.height - bh),
                    size = Size(w, bh),
                    cornerRadius = CornerRadius(w / 2f, w / 2f),
            )
        }
    }
}

@Composable
private fun BottomTools(accent: Color, sub: Color, cb: LpCallbacks) {
    Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ToolButton("选择文件", Icons.Rounded.FolderOpen, accent, sub, Modifier.weight(1f)) {
            cb.onPickFile()
        }
        ToolButton("扫描本机", Icons.Rounded.Search, accent, sub, Modifier.weight(1f),
                onLongClick = { cb.onScanLongPress() }) {
            cb.onScan()
        }
        ToolButton("输入路径", Icons.Rounded.UploadFile, accent, sub, Modifier.weight(1f)) {
            cb.onPathInput()
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ToolButton(
        label: String,
        icon: ImageVector,
        accent: Color,
        sub: Color,
        modifier: Modifier = Modifier,
        onLongClick: (() -> Unit)? = null,
        onClick: () -> Unit,
) {
    Column(
            modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                    .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                    .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(17.dp))
        Text(label, style = MwType.caption.copy(color = sub, fontSize = 11.sp))
    }
}

@Composable
private fun FxSheet(
        state: LpState,
        accent: Color,
        top: Color,
        faint: Color,
        cb: LpCallbacks,
        onClose: () -> Unit,
) {
    Column(
            Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(Color(0xFF14171E))
                    .clickable(indication = null, interactionSource = null) {}
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("音效", style = MwType.headline.copy(color = top, fontWeight = FontWeight.Bold))
            Spacer(Modifier.weight(1f))
            Text("收起",
                    style = MwType.caption.copy(color = accent, fontSize = 12.sp),
                    modifier = Modifier.clickable(onClick = onClose).padding(6.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text("均衡 · 低音 · 环绕 · 响度 —— 开启母带-V 时由它接管",
                style = MwType.caption.copy(color = faint, fontSize = 10.5.sp))
        Spacer(Modifier.height(8.dp))

        MasterTapeCard(state, accent, top, faint, cb)
        Spacer(Modifier.height(6.dp))

        val fxEnabled = !state.masterOn
        EqPresetRow(state, accent, top, faint, cb, fxEnabled)
        FxLevelRow("低音增强", AudioFx.K_BASS_ON, state.fxBass, state.fxBassLevel, 1000,
                accent, top, faint, cb, fxEnabled)
        FxLevelRow("虚拟环绕", AudioFx.K_SURR_ON, state.fxSurr, state.fxSurrLevel, 1000,
                accent, top, faint, cb, fxEnabled)
        FxLevelRow("响度增强", AudioFx.K_LOUD_ON, state.fxLoud, state.fxLoudLevel, 1500,
                accent, top, faint, cb, fxEnabled)

        Spacer(Modifier.height(8.dp))
        Box(
                Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .clickable(enabled = fxEnabled) { cb.onFxReset() }
                        .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
        ) {
            Text("全部关闭", style = MwType.body.copy(
                    color = if (fxEnabled) accent else faint, fontSize = 12.5.sp))
        }
    }
}

/**
 * 卤蛋臻享母带-V：纯开关（档内不可调、与手动音效互斥）。
 * 描述只写真实存在的模块，不做「96k 上变频」之类名不副实的宣传。
 */
@Composable
private fun MasterTapeCard(
        state: LpState,
        accent: Color,
        top: Color,
        faint: Color,
        cb: LpCallbacks,
) {
    Column(
            Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (state.masterOn) accent.copy(alpha = 0.10f)
                    else Color.White.copy(alpha = 0.05f))
                    .border(1.dp,
                            if (state.masterOn) accent.copy(alpha = 0.45f)
                            else Color.White.copy(alpha = 0.08f),
                            RoundedCornerShape(14.dp))
                    .combinedClickable(
                            onClick = {},
                            onLongClick = { cb.onMasterLogs() })
                    .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("卤蛋臻享母带-V",
                        style = MwType.body.copy(
                                color = if (state.masterOn) accent else top,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium))
                Text("自研 DSP：高精度重采样至设备最优输出率 · 母带级精修 EQ · 低频单声道声场展开 · 防过载限幅",
                        style = MwType.caption.copy(color = faint, fontSize = 10.sp),
                        modifier = Modifier.padding(top = 3.dp))
            }
            MwSwitch(state.masterOn, accent, enabled = true) { cb.onMasterToggle(it) }
        }
        if (state.masterOn) {
            Text("母带-V 已接管：下方音效暂停，关闭后自动恢复原设置",
                    style = MwType.caption.copy(color = accent, fontSize = 10.sp),
                    modifier = Modifier.padding(top = 6.dp))
        }
        Text("长按卡片可复制最近诊断日志",
                style = MwType.caption.copy(color = faint.copy(alpha = 0.6f), fontSize = 9.5.sp),
                modifier = Modifier.padding(top = 4.dp))
    }
}

/** 音效曲线：两套出厂预设二选一，默认就用第一条，不需要用户拨参数。 */
@Composable
private fun EqPresetRow(state: LpState, accent: Color, top: Color, faint: Color,
                        cb: LpCallbacks, enabled: Boolean) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("音效曲线", style = MwType.body.copy(
                    color = if (enabled) top else faint, fontSize = 13.sp),
                    modifier = Modifier.weight(1f))
            MwSwitch(state.fxEq, accent, enabled = enabled) { cb.onFxEq(it) }
        }
        Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AudioFx.PRESET_NAMES.forEachIndexed { i, name ->
                val selected = enabled && state.fxEq && state.eqPreset == i
                Box(
                        Modifier
                                .clip(CircleShape)
                                .background(if (selected) accent.copy(alpha = 0.18f)
                                else Color.White.copy(alpha = 0.06f))
                                .border(1.dp,
                                        if (selected) accent.copy(alpha = 0.55f)
                                        else Color.White.copy(alpha = 0.08f),
                                        CircleShape)
                                .clickable(enabled = enabled) { cb.onFxEqPreset(i) }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                            name,
                            style = MwType.caption.copy(
                                    color = if (selected) accent else faint,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal),
                    )
                }
            }
        }
        val desc = AudioFx.PRESET_DESCS.getOrNull(
                state.eqPreset.coerceIn(0, AudioFx.PRESET_DESCS.size - 1)) ?: ""
        if (enabled && state.fxEq) {
            Text(desc,
                    style = MwType.caption.copy(color = faint, fontSize = 10.sp),
                    modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun FxToggleRow(label: String, on: Boolean, accent: Color, top: Color,
                        onChange: (Boolean) -> Unit) {
    Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MwType.body.copy(color = top, fontSize = 13.sp),
                modifier = Modifier.weight(1f))
        MwSwitch(on, accent, enabled = true, onChange = onChange)
    }
}

@Composable
private fun FxLevelRow(
        label: String,
        key: String,
        on: Boolean,
        level: Int,
        max: Int,
        accent: Color,
        top: Color,
        faint: Color,
        cb: LpCallbacks,
        enabled: Boolean,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MwType.body.copy(
                    color = if (enabled && on) top else faint, fontSize = 13.sp),
                    modifier = Modifier.weight(1f))
            MwSwitch(on, accent, enabled = enabled) { cb.onFxToggle(key, it) }
        }
        MwSlider(
                value = level.toFloat() / max,
                enabled = on && enabled,
                accent = accent,
                onChange = { r -> cb.onFxLevel(key, (r * max).toInt()) },
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        )
    }
}

@Composable
private fun MwSwitch(on: Boolean, accent: Color, enabled: Boolean = true,
                     onChange: (Boolean) -> Unit) {
    val p by animateFloatAsState(if (on) 1f else 0f, tween(170))
    Box(
            Modifier
                    .size(42.dp, 24.dp)
                    .clip(CircleShape)
                    .background(lerp(Color.White.copy(alpha = 0.14f), accent,
                            if (enabled) p else p * 0.3f))
                    .clickable(enabled = enabled) { onChange(!on) },
            contentAlignment = Alignment.CenterStart,
    ) {
        Box(
                Modifier
                        .padding(start = 3.dp)
                        .offset(x = (16.dp * p))
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (on) Color(0xFF0B0D12)
                        else Color.White.copy(alpha = if (enabled) 0.85f else 0.45f)),
        )
    }
}

@Composable
private fun MwSlider(
        value: Float,
        enabled: Boolean,
        accent: Color,
        onChange: (Float) -> Unit,
        modifier: Modifier = Modifier,
) {
    var drag by remember { mutableFloatStateOf(value) }
    var dragging by remember { mutableStateOf(false) }
    // 外部值变化时同步（拖动中不打断）
    LaunchedEffect(value) { if (!dragging) drag = value }
    val shown = if (dragging) drag else value

    Canvas(
            modifier
                    .height(26.dp)
                    .pointerInput(enabled) {
                        if (!enabled) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            dragging = true
                            drag = (down.position.x / size.width).coerceIn(0f, 1f)
                            onChange(drag)
                            do {
                                val ev = awaitPointerEvent()
                                val p = ev.changes.firstOrNull() ?: break
                                drag = (p.position.x / size.width).coerceIn(0f, 1f)
                                onChange(drag)
                                p.consume()
                            } while (ev.changes.any { it.pressed })
                            dragging = false
                        }
                    },
    ) {
        val cy = size.height / 2f
        val th = 3.dp.toPx()
        val r = th / 2f
        drawRoundRect(
                color = Color.White.copy(alpha = if (enabled) 0.14f else 0.07f),
                topLeft = Offset(0f, cy - r),
                size = Size(size.width, th),
                cornerRadius = CornerRadius(r, r),
        )
        if (shown > 0f) {
            drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(
                            accent.copy(alpha = if (enabled) 0.6f else 0.2f),
                            accent.copy(alpha = if (enabled) 1f else 0.3f))),
                    topLeft = Offset(0f, cy - r),
                    size = Size(size.width * shown, th),
                    cornerRadius = CornerRadius(r, r),
            )
        }
        val rad = (if (enabled) 6f else 4f).dp.toPx()
        drawCircle(
                color = if (enabled) accent else Color.White.copy(alpha = 0.25f),
                radius = rad,
                center = Offset((size.width - rad * 2f) * shown + rad, cy),
        )
    }
}
