package com.mineways.ui.skin

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/** 一级页面主题编辑。保存后回首页，onResume 消费 dirty 重建一次。 */
class SkinActivity : AppCompatActivity() {

    private var fontCb: ((Uri?) -> Unit)? = null

    // 字体选择器挂在 Activity 上：项目没接 activity-compose，用系统 launcher 最稳。
    private val fontPicker = registerForActivityResult(
            ActivityResultContracts.GetContent()) { uri ->
        fontCb?.invoke(uri)
        fontCb = null
    }

    fun pickFont(cb: (Uri?) -> Unit) {
        fontCb = cb
        fontPicker.launch("*/*")
    }

    private var bgCb: ((Uri?) -> Unit)? = null
    private val bgPicker = registerForActivityResult(
            ActivityResultContracts.GetContent()) { uri ->
        bgCb?.invoke(uri)
        bgCb = null
    }

    fun pickBackground(cb: (Uri?) -> Unit) {
        bgCb = cb
        bgPicker.launch("image/*")
    }

    // 二维码图片选择：和字体/背景同一套 GetContent，不申请任何权限。
    private var qrCb: ((Uri?) -> Unit)? = null
    private val qrPicker = registerForActivityResult(
            ActivityResultContracts.GetContent()) { uri ->
        qrCb?.invoke(uri)
        qrCb = null
    }

    fun pickImage(cb: (Uri?) -> Unit) {
        qrCb = cb
        qrPicker.launch("image/*")
    }

    /** 选中的图片在后台解码；回主线程时 theme 为 null 则 reason 说明卡在哪一步。 */
    fun importQr(uri: Uri?, cb: (MwTheme?, String) -> Unit) {
        if (uri == null) {
            return
        }
        Thread({
            var bmp: Bitmap? = null
            var text: String? = null
            try {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                var sample = 1
                val edge = maxOf(opts.outWidth, opts.outHeight)
                while (edge > 0 && edge / sample > 2000) {
                    sample *= 2
                }
                opts.inJustDecodeBounds = false
                opts.inSampleSize = sample
                bmp = contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
                text = bmp?.let { MwThemeQr.decode(it) }
            } catch (t: Throwable) {
                text = null
            } finally {
                try {
                    bmp?.recycle()
                } catch (t: Throwable) {
                }
            }
            val result = if (text == null) {
                MwSkin.ImportResult(null, "图片里没认出二维码")
            } else {
                MwSkin.importCodeEx(text)
            }
            runOnUiThread { cb(result.theme, result.reason) }
        }, "skin-qr-decode").start()
    }

    /** 分享二维码 PNG：写文件 → FileProvider → 系统分享面板。 */
    fun shareQr(bmp: Bitmap?) {
        if (bmp == null) {
            return
        }
        try {
            val f = qrFile()
            FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(this, packageName + ".fileprovider", f)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(send, "分享主题二维码"))
        } catch (t: Throwable) {
            Toast.makeText(this, "分享失败：" + (t.message ?: t.javaClass.simpleName),
                    Toast.LENGTH_LONG).show()
        }
    }

    /** 保存二维码到相册（Android 10+ 走 MediaStore，旧系统落到应用外部目录）。 */
    fun saveQr(bmp: Bitmap?) {
        if (bmp == null) {
            return
        }
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                val cv = ContentValues()
                cv.put(MediaStore.Images.Media.DISPLAY_NAME,
                        "mineways-theme-" + System.currentTimeMillis() + ".png")
                cv.put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                cv.put(MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/MinewaysMobile")
                cv.put(MediaStore.Images.Media.IS_PENDING, 1)
                val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv)
                if (uri != null) {
                    contentResolver.openOutputStream(uri)?.use {
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                    cv.clear()
                    cv.put(MediaStore.Images.Media.IS_PENDING, 0)
                    contentResolver.update(uri, cv, null, null)
                    Toast.makeText(this, "已保存到 相册/MinewaysMobile", Toast.LENGTH_SHORT).show()
                    return
                }
            }
            val f = qrFile()
            FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            Toast.makeText(this, "已保存到 " + f.absolutePath, Toast.LENGTH_LONG).show()
        } catch (t: Throwable) {
            Toast.makeText(this, "保存失败：" + (t.message ?: t.javaClass.simpleName),
                    Toast.LENGTH_LONG).show()
        }
    }

    private fun qrFile(): File {
        val dir = getExternalFilesDir("skin") ?: File(filesDir, "skin")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return File(dir, "theme_qr.png")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "个性化"
        // 和 MwHost 同一条路：ComposeView 挂在 Activity 的视图树里，不额外造 owner。
        val view = ComposeView(this)
        view.setContent {
            SkinScreen(this, MwSkin.load(this))
        }
        setContentView(view)
    }
}

/** 设置页里的一个插件设置项（由 PluginSettings.items 的 JSONObject 转成稳定数据类给 Compose 用）。 */
private data class PluginSettingRow(
        val pluginId: String,
        val pluginName: String,
        val key: String,
        val title: String,
        val desc: String,
        val type: String,
        val value: String,
        val options: List<Pair<String, String>>,
        val service: String
)

private val LocalSkinInk = androidx.compose.runtime.compositionLocalOf { Color.White }


@Composable
private fun SkinScreen(act: Activity, initial: MwTheme) {
    var theme by remember { mutableStateOf(initial) }
    // 二维码弹窗：bitmap 单独存，关窗后还留着，再点「主题二维码」不用重算。
    var showQr by remember { mutableStateOf(false) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val fg = Color(theme.textPrimary)
    val sub = Color(theme.textSecondary)
    val line = Color(theme.hairline)
    // 出厂值：所有「长按恢复该项」都回落到它，而不是回落到"刚打开这一页时的值"
    val fac = MwSkin.factory()

    fun save() {
        MwSkin.save(act, theme)
        /*
         * 节日窗口里强调色被新年蓝接管，用户改完保存后界面不会立刻变色。
         * 不解释一句，用户会以为「保存失败 / 改了没用」。
         * 这里明确告诉他：值已经存进 theme_v1，窗口一结束就生效。
         */
        val festival = try {
            com.mineways.ui.MwFestival.active
        } catch (t: Throwable) {
            false
        }
        Toast.makeText(act,
                if (festival) "主题已保存 · 节日主题结束后自动应用" else "主题已保存",
                Toast.LENGTH_SHORT).show()
        act.finish()
    }

    fun toast(s: String) = Toast.makeText(act, s, Toast.LENGTH_SHORT).show()

    // ---- 自定义字体：导入 / 切换 / 删除 ----
    var fontVersion by remember { mutableStateOf(0) }
    fun importFont() {
        (act as? SkinActivity)?.pickFont { uri ->
            if (uri == null) {
                return@pickFont
            }
            val saved = MwFonts.import(act, { act.contentResolver.openInputStream(uri) },
                    queryDisplayName(act, uri))
            if (saved == null) {
                toast("导入失败：只支持 ttf / otf / ttc，且不超过 40MB")
            } else {
                theme = theme.copy(fontFile = saved, font = "custom")
                fontVersion++
                toast("字体已导入，点右上角保存生效")
            }
        }
    }

    /** 标题字体单独导入：和正文字体分开存，才能做到"标题一支、正文另一支"。 */
    fun importTitleFont() {
        (act as? SkinActivity)?.pickFont { uri ->
            if (uri == null) {
                return@pickFont
            }
            val saved = MwFonts.import(act, { act.contentResolver.openInputStream(uri) },
                    queryDisplayName(act, uri))
            if (saved == null) {
                toast("导入失败：只支持 ttf / otf / ttc，且不超过 40MB")
            } else {
                theme = theme.copy(titleFontFile = saved)
                fontVersion++
                toast("标题字体已导入，点右上角保存生效")
            }
        }
    }

    // ---- 本地背景图：导入 / 切换 / 删除 ----
    var bgVersion by remember { mutableStateOf(0) }
    fun importBackground() {
        (act as? SkinActivity)?.pickBackground { uri ->
            if (uri == null) {
                return@pickBackground
            }
            val saved = MwBackground.import(act, { act.contentResolver.openInputStream(uri) },
                    queryDisplayName(act, uri))
            if (saved == null) {
                toast("导入失败：只支持 jpg / png / webp，且不超过 30MB")
            } else {
                theme = theme.copy(bgMode = "image", bgImage = saved)
                bgVersion++
                toast("背景图已导入，点右上角保存生效")
            }
        }
    }

    // ---- 主题存档：三个槽，点=载入（空槽则存入），长按=覆盖 ----
    var slotVersion by remember { mutableStateOf(0) }
    fun storeSlot(i: Int, label: String) {
        MwThemeSlot.save(act, i, theme, label)
        slotVersion++
        toast("已存入「" + label + "」")
    }
    fun loadSlot(i: Int) {
        val t = MwThemeSlot.load(act, i)
        if (t == null) {
            toast("这个槽读不出来（主题码损坏），已清空")
            MwThemeSlot.clear(act, i)
            slotVersion++
        } else {
            theme = t
            toast("已载入，点右上角保存生效")
        }
    }

    // 分组锚点：主题页现在近百项，靠"往下滑"找某一组太慢。
    val pageScroll = rememberScrollState()
    val anchors = remember { HashMap<String, Int>() }
    val jumpScope = rememberCoroutineScope()
    fun Modifier.markAnchor(key: String): Modifier = this.onGloballyPositioned { c ->
        anchors[key] = c.positionInParent().y.toInt()
    }
    // 顺序必须与页面上的实际顺序一致，否则索引比内容还乱。
    val groups = listOf("预设", "强调色", "背景", "背景氛围", "玻璃与材质", "间距与留白",
            "玻璃色调", "首页区块", "工具卡细节", "工具卡", "快捷入口", "顶栏",
            "界面细节", "字体", "标题字体（与正文分开）", "文字排版", "语义色（档位徽标）",
            "动效", "底部导航", "导航标签", "每页签强调色", "生效范围", "高级",
            "主题存档（3 套）", "插件设置")

    androidx.compose.runtime.CompositionLocalProvider(LocalSkinInk provides fg) {
    Column(Modifier.fillMaxSize().background(Color(theme.bg)).verticalScroll(
            pageScroll).padding(horizontal = 18.dp, vertical = 18.dp)) {

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("‹", color = fg, fontSize = 30.sp,
                    modifier = Modifier.clickable { act.finish() }.padding(end = 14.dp))
            Text("个性化", color = fg, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text("保存", color = Color(theme.accent), fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { save() })
        }

        // 走 MwFestival.active 而不是 FestivalTheme.active()：前者读 Compose State，
        // 主题切换时这一页会跟着重组，提示与色块不会停在切换前那一帧。
        // 窗口外一个字都不露 —— 不能提前把节日皮肤泄给所有用户。
        val festivalOn = try {
            com.mineways.ui.MwFestival.active
        } catch (t: Throwable) {
            false
        }
        if (festivalOn) {
            Column(Modifier.fillMaxWidth().padding(top = 10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(LocalSkinInk.current.copy(alpha = 0.05f))
                    .border(1.dp, line, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 9.dp)) {
                Text("节日主题生效中 · 你的自定义主题已保存，窗口结束后自动恢复",
                        color = sub, fontSize = 11.sp)
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("当前生效", color = LocalSkinInk.current.copy(alpha = 0.52f), fontSize = 10.5.sp)
                    // 这两块是「实际渲染用的」颜色，不是用户正在编辑的颜色 ——
                    // 节日期间 accent/accent2 被接管，得让人一眼看到最终效果。
                    for (c in listOf(
                            com.mineways.newyear.FestivalTheme.accent(),
                            com.mineways.newyear.FestivalTheme.accent2())) {
                        Box(Modifier.size(16.dp).clip(RoundedCornerShape(8.dp))
                                .background(Color(c))
                                .border(1.dp, line, RoundedCornerShape(8.dp)))
                    }
                    Text("新年强调色 → 渐变二色", color = sub, fontSize = 10.5.sp)
                }
            }
        }

        Text("长按任意控件的标签 / 色块 / 开关，可把该项单独恢复出厂值",
                color = LocalSkinInk.current.copy(alpha = 0.42f), fontSize = 10.5.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp))

        // 分组跳转条：点一下滚到那一组。分组多到二十来个，没有索引等于让人瞎翻。
        Row(Modifier.fillMaxWidth().padding(top = 10.dp)
                .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (g in groups) {
                Text(g, color = LocalSkinInk.current.copy(alpha = 0.72f), fontSize = 11.sp,
                        modifier = Modifier.clip(RoundedCornerShape(9.dp))
                                .background(LocalSkinInk.current.copy(alpha = 0.05f))
                                .border(1.dp, line, RoundedCornerShape(9.dp))
                                .clickable {
                                    jumpScope.launch {
                                        // 留 40px 余量：滚到位时标题上方还有一口气，不贴边。
                                        pageScroll.animateScrollTo(
                                                ((anchors[g] ?: 0) - 40).coerceAtLeast(0))
                                    }
                                }
                                .padding(horizontal = 9.dp, vertical = 6.dp))
            }
        }

        // ============================================================ 预设
        Spacer(Modifier.height(20.dp))
        Label("预设", sub, Modifier.markAnchor("预设"))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (p in MwSkin.presets()) {
                val on = theme.preset == p.id
                val isLightPreset = p.id == "daylight"
                val dotColor = if (isLightPreset) Color(p.bg) else Color(p.accent)
                val activeTint = if (isLightPreset) Color(p.bg) else Color(p.accent)
                val chipShape = com.kyant.shapes.RoundedRectangle(16.dp, com.kyant.shapes.RoundedCornerStyle.Continuous)
                Column(Modifier.width(80.dp)
                        .clip(chipShape)
                        .background(if (on) activeTint.copy(alpha = 0.22f)
                        else LocalSkinInk.current.copy(alpha = 0.05f))
                        .border(1.dp, if (on) activeTint else line, chipShape)
                        .clickable { theme = MwSkin.preset(p.id) }
                        .padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val dotShape = androidx.compose.foundation.shape.CircleShape
                    Box(Modifier.size(24.dp).clip(dotShape)
                            .background(dotColor)
                            .then(if (isLightPreset) Modifier.border(1.dp, Color(0x330F172A), dotShape) else Modifier))
                    Spacer(Modifier.height(8.dp))
                    Text(p.name, color = fg, fontSize = 11.sp)
                }
            }
        }

        // ============================================================ 强调色 / 渐变
        Spacer(Modifier.height(20.dp))
        Label("强调色", sub, Modifier.markAnchor("强调色"))
        // 强调色也可以自定义了：预设 + HSV + 十六进制。
        ColorField("强调色", theme.accent, sub, MwPresetColors,
                reset = { theme = theme.copy(accent = fac.accent, preset = fac.preset) }) {
            theme = theme.copy(accent = it, preset = "custom")
        }
        ColorRow("强调二色", theme.accent2, sub,
                reset = { theme = theme.copy(accent2 = fac.accent2) }) {
            theme = theme.copy(accent2 = it, preset = "custom")
        }
        // 渐变条：直接拿真 Brush 画，改角度/第二色时这一条立刻能看出差别。
        Box(Modifier.fillMaxWidth().padding(top = 10.dp).height(28.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accentBrushPreview(theme)))
        Chips(listOf("0" to "→", "45" to "↘", "90" to "↓", "135" to "↙"),
                theme.gradAngle.toString(), fg, line,
                reset = { theme = theme.copy(gradAngle = fac.gradAngle) }) {
            theme = theme.copy(gradAngle = it.toIntOrNull() ?: 90)
        }

        // ============================================================ 背景
        Spacer(Modifier.height(20.dp))
        Label("背景", sub, Modifier.markAnchor("背景"))
        Chips(
                listOf("auto" to "照片", "image" to "本地图",
                        "solid" to "纯色", "gradient" to "渐变"),
                theme.bgMode, fg, line,
                reset = { theme = theme.copy(bgMode = fac.bgMode) }
        ) { theme = theme.copy(bgMode = it) }

        // 每一档有自己的参数，切换档位时只显示这一档真正生效的选项 ——
        // 之前四档共用三个滑块，用户看到"有选项"却不知道哪些对自己这档有用。
        when (theme.bgMode) {
            "auto" -> {
                Text("云端下发的背景图；没有时用包内星空图。", color = sub, fontSize = 10.5.sp,
                        modifier = Modifier.padding(top = 8.dp))
                PhotoParams(theme, fg, line,
                        onDim = { theme = theme.copy(bgDim = it) },
                        onBlur = { theme = theme.copy(bgBlur = it) },
                        onFit = { theme = theme.copy(bgFit = it) },
                        onParallax = { theme = theme.copy(bgParallax = it) })
            }
            "image" -> {
                val images = remember(bgVersion) { MwBackground.list(act) }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                    Text(
                            if (theme.bgImage.isEmpty()) "还没选图"
                            else MwBackground.safeName(theme.bgImage),
                            color = fg, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    SmallButton("导入图片", fg, line) { importBackground() }
                    if (theme.bgImage.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        SmallButton("移除", fg, line) {
                            MwBackground.delete(act, theme.bgImage)
                            theme = theme.copy(bgImage = "")
                            bgVersion++
                        }
                    }
                }
                if (images.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp)
                            .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (f in images) {
                            val on = f.name == theme.bgImage
                            Text(MwBackground.safeName(f.name),
                                    color = if (on) com.mineways.ui.MwTokens.onColorFor(fg) else fg, fontSize = 11.sp,
                                    modifier = Modifier.clip(RoundedCornerShape(10.dp))
                                            .background(if (on) fg else LocalSkinInk.current.copy(alpha = 0.05f))
                                            .border(1.dp, if (on) fg else line, RoundedCornerShape(10.dp))
                                            .clickable { theme = theme.copy(bgImage = f.name) }
                                            .padding(horizontal = 10.dp, vertical = 7.dp))
                        }
                    }
                } else {
                    Text("从相册导入 jpg / png / webp（≤30MB），最多留 6 张",
                            color = sub, fontSize = 10.5.sp,
                            modifier = Modifier.padding(top = 8.dp))
                }
                PhotoParams(theme, fg, line,
                        onDim = { theme = theme.copy(bgDim = it) },
                        onBlur = { theme = theme.copy(bgBlur = it) },
                        onFit = { theme = theme.copy(bgFit = it) },
                        onParallax = { theme = theme.copy(bgParallax = it) })
            }
            "solid" -> {
                SwitchRow("底色跟随强调色", theme.bgFollowAccent,
                        reset = { theme = theme.copy(bgFollowAccent = fac.bgFollowAccent) }) {
                    theme = theme.copy(bgFollowAccent = it)
                }
                if (!theme.bgFollowAccent) {
                    HsvColorRow("纯色", theme.bg) { theme = theme.copy(bg = it, preset = "custom") }
                }
                SwitchRow("底色渐变", theme.gradient,
                        reset = { theme = theme.copy(gradient = fac.gradient) }) {
                    theme = theme.copy(gradient = it)
                }
                if (theme.gradient) {
                    HsvColorRow("顶部色", theme.bgTop) {
                        theme = theme.copy(bgTop = it, preset = "custom")
                    }
                    Text("渐变方向", color = sub, fontSize = 11.sp,
                            modifier = Modifier.padding(top = 10.dp))
                    Chips(listOf("v" to "纵向", "h" to "横向", "d" to "斜向", "r" to "径向"),
                            theme.gradDir, fg, line,
                            reset = { theme = theme.copy(gradDir = fac.gradDir) }) {
                        theme = theme.copy(gradDir = it)
                    }
                }
            }
            "gradient" -> {
                HsvColorRow("起始色", theme.bgTop) {
                    theme = theme.copy(bgTop = it, preset = "custom")
                }
                HsvColorRow("结束色", theme.bg) {
                    theme = theme.copy(bg = it, preset = "custom")
                }
                Text("渐变方向", color = sub, fontSize = 11.sp,
                        modifier = Modifier.padding(top = 10.dp))
                Chips(listOf("v" to "纵向", "h" to "横向", "d" to "斜向", "r" to "径向"),
                        theme.gradDir, fg, line,
                        reset = { theme = theme.copy(gradDir = fac.gradDir) }) {
                    theme = theme.copy(gradDir = it)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Label("背景氛围", sub, Modifier.markAnchor("背景氛围"))
        Text("暗角压暗四周、颗粒加一点胶片感，四档背景都吃这两项。",
                color = LocalSkinInk.current.copy(alpha = 0.42f), fontSize = 10.5.sp,
                modifier = Modifier.padding(bottom = 2.dp))
        SliderRow("暗角 ${theme.bgVignette}%", theme.bgVignette.toFloat(), 0f, 100f,
                reset = { theme = theme.copy(bgVignette = fac.bgVignette) }) {
            theme = theme.copy(bgVignette = it.toInt())
        }
        SliderRow("颗粒 ${theme.bgNoise}%", theme.bgNoise.toFloat(), 0f, 30f,
                reset = { theme = theme.copy(bgNoise = fac.bgNoise) }) {
            theme = theme.copy(bgNoise = it.toInt())
        }

        Spacer(Modifier.height(18.dp))
        Label("玻璃与材质", sub, Modifier.markAnchor("玻璃与材质"))
        SliderRow("玻璃浓度 ${theme.surfaceAlpha}", theme.surfaceAlpha.toFloat(), 0f, 30f,
                reset = { theme = theme.copy(surfaceAlpha = fac.surfaceAlpha) }) {
            theme = theme.copy(surfaceAlpha = it.toInt())
        }
        SwitchRow("玻璃材质", theme.glass,
                reset = { theme = theme.copy(glass = fac.glass) }) {
            theme = theme.copy(glass = it)
        }
        SwitchRow("动效（按压/入场）", theme.motion,
                reset = { theme = theme.copy(motion = fac.motion) }) {
            theme = theme.copy(motion = it)
        }
        SwitchRow("页面流光", theme.flow,
                reset = { theme = theme.copy(flow = fac.flow) }) {
            theme = theme.copy(flow = it)
        }
        SliderRow("卡片表面 ${alphaOf(theme.surface)}%",
                alphaOf(theme.surface).toFloat(), 0f, 40f,
                reset = { theme = theme.copy(surface = fac.surface) }) {
            theme = theme.copy(surface = withAlpha(0xFFFFFF, it.toInt()))
        }
        SliderRow("分隔线 ${alphaOf(theme.hairline)}%",
                alphaOf(theme.hairline).toFloat(), 0f, 40f,
                reset = { theme = theme.copy(hairline = fac.hairline) }) {
            theme = theme.copy(hairline = withAlpha(0xFFFFFF, it.toInt()))
        }
        SliderRow("卡片描边 ${theme.cardBorder}dp", theme.cardBorder.toFloat(), 0f, 3f,
                reset = { theme = theme.copy(cardBorder = fac.cardBorder) }) {
            theme = theme.copy(cardBorder = it.toInt())
        }
        SliderRow("边缘亮度 ${theme.glassEdge}%", theme.glassEdge.toFloat(), 0f, 100f,
                reset = { theme = theme.copy(glassEdge = fac.glassEdge) }) {
            theme = theme.copy(glassEdge = it.toInt())
        }

        // ============================================================ 间距与留白
        Spacer(Modifier.height(20.dp))
        Label("间距与留白", sub, Modifier.markAnchor("间距与留白"))
        SliderRow("圆角 ${theme.radius}dp", theme.radius.toFloat(), 0f, 32f,
                reset = { theme = theme.copy(radius = fac.radius) }) {
            theme = theme.copy(radius = it.toInt())
        }
        Chips(listOf("round" to "常规", "pill" to "胶囊",
                "squircle" to "连续曲率", "flat" to "近直角"),
                theme.cornerStyle, fg, line,
                reset = { theme = theme.copy(cornerStyle = fac.cornerStyle) }) {
            theme = theme.copy(cornerStyle = it)
        }
        SliderRow("左右留白 ${theme.gutter}dp", theme.gutter.toFloat(), 12f, 28f,
                reset = { theme = theme.copy(gutter = fac.gutter) }) {
            theme = theme.copy(gutter = it.toInt())
        }
        SliderRow("间距密度 ${theme.spacing}%", theme.spacing.toFloat(), 80f, 120f,
                reset = { theme = theme.copy(spacing = fac.spacing) }) {
            theme = theme.copy(spacing = it.toInt())
        }
        SliderRow("面板内边距 ${theme.panelPad}dp", theme.panelPad.toFloat(), 8f, 20f,
                reset = { theme = theme.copy(panelPad = fac.panelPad) }) {
            theme = theme.copy(panelPad = it.toInt())
        }

        // ============================================================ 玻璃色调
        Spacer(Modifier.height(18.dp))
        Label("玻璃色调", sub, Modifier.markAnchor("玻璃色调"))
        Chips(listOf("cool" to "冷", "neutral" to "中性", "warm" to "暖"),
                theme.glassTint, fg, line,
                reset = { theme = theme.copy(glassTint = fac.glassTint) }) {
            theme = theme.copy(glassTint = it)
        }

        // ============================================================ 首页区块显隐
        Spacer(Modifier.height(20.dp))
        Label("首页区块", sub, Modifier.markAnchor("首页区块"))
        Text("云控仍可强制关闭；这里只能再关掉，不能越过云控打开。",
                color = LocalSkinInk.current.copy(alpha = 0.42f), fontSize = 10.5.sp,
                modifier = Modifier.padding(bottom = 4.dp))
        SwitchRow("顶部栏", theme.showTopBar,
                reset = { theme = theme.copy(showTopBar = fac.showTopBar) }) {
            theme = theme.copy(showTopBar = it)
        }
        SwitchRow("搜索框", theme.showSearch,
                reset = { theme = theme.copy(showSearch = fac.showSearch) }) {
            theme = theme.copy(showSearch = it)
        }
        SwitchRow("AI 入口", theme.showAi,
                reset = { theme = theme.copy(showAi = fac.showAi) }) {
            theme = theme.copy(showAi = it)
        }
        SwitchRow("开场介绍", theme.showIntro,
                reset = { theme = theme.copy(showIntro = fac.showIntro) }) {
            theme = theme.copy(showIntro = it)
        }
        SwitchRow("故事墙", theme.showStory,
                reset = { theme = theme.copy(showStory = fac.showStory) }) {
            theme = theme.copy(showStory = it)
        }
        SwitchRow("视频面板", theme.showVideo,
                reset = { theme = theme.copy(showVideo = fac.showVideo) }) {
            theme = theme.copy(showVideo = it)
        }
        SwitchRow("快捷入口", theme.showQuick,
                reset = { theme = theme.copy(showQuick = fac.showQuick) }) {
            theme = theme.copy(showQuick = it)
        }
        SwitchRow("分类导轨", theme.showCats,
                reset = { theme = theme.copy(showCats = fac.showCats) }) {
            theme = theme.copy(showCats = it)
        }
        SwitchRow("页脚说明", theme.showFooter,
                reset = { theme = theme.copy(showFooter = fac.showFooter) }) {
            theme = theme.copy(showFooter = it)
        }

        // ============================================================ 卡片 / 快捷 / 顶栏
        Spacer(Modifier.height(20.dp))
        Label("工具卡细节", sub, Modifier.markAnchor("工具卡细节"))
        Chips(listOf("round" to "圆角方", "circle" to "圆形", "squircle" to "连续曲率"),
                theme.iconShape, fg, line,
                reset = { theme = theme.copy(iconShape = fac.iconShape) }) {
            theme = theme.copy(iconShape = it)
        }
        SliderRow("图标圆角 ${theme.iconRadius}dp", theme.iconRadius.toFloat(), 0f, 24f,
                reset = { theme = theme.copy(iconRadius = fac.iconRadius) }) {
            theme = theme.copy(iconRadius = it.toInt())
        }
        SliderRow("图标尺寸 ${theme.iconSize}dp", theme.iconSize.toFloat(), 16f, 30f,
                reset = { theme = theme.copy(iconSize = fac.iconSize) }) {
            theme = theme.copy(iconSize = it.toInt())
        }
        SliderRow("图标底托 ${theme.iconAlpha}%", theme.iconAlpha.toFloat(), 0f, 30f,
                reset = { theme = theme.copy(iconAlpha = fac.iconAlpha) }) {
            theme = theme.copy(iconAlpha = it.toInt())
        }
        SliderRow("行高 ${theme.rowHeight}dp", theme.rowHeight.toFloat(), 48f, 96f,
                reset = { theme = theme.copy(rowHeight = fac.rowHeight) }) {
            theme = theme.copy(rowHeight = it.toInt())
        }
        SliderRow("卡片间距 ${theme.cardGap}dp", theme.cardGap.toFloat(), 4f, 28f,
                reset = { theme = theme.copy(cardGap = fac.cardGap) }) {
            theme = theme.copy(cardGap = it.toInt())
        }
        SliderRow("标题字号 ${theme.titleSize / 10f}sp", theme.titleSize.toFloat(), 120f, 180f,
                reset = { theme = theme.copy(titleSize = fac.titleSize) }) {
            theme = theme.copy(titleSize = it.toInt())
        }
        SliderRow("副标题字号 ${theme.subSize / 10f}sp", theme.subSize.toFloat(), 100f, 150f,
                reset = { theme = theme.copy(subSize = fac.subSize) }) {
            theme = theme.copy(subSize = it.toInt())
        }
        SliderRow("卡片圆角 ${theme.cardRadius}dp", theme.cardRadius.toFloat(), 0f, 28f,
                reset = { theme = theme.copy(cardRadius = fac.cardRadius) }) {
            theme = theme.copy(cardRadius = it.toInt())
        }
        SwitchRow("显示副标题", theme.showSub,
                reset = { theme = theme.copy(showSub = fac.showSub) }) {
            theme = theme.copy(showSub = it)
        }
        Text("徽标样式", color = sub, fontSize = 11.sp,
                modifier = Modifier.padding(top = 10.dp))
        Chips(listOf("auto" to "自动", "filled" to "实心", "outline" to "描边"),
                theme.badgeFilled, fg, line,
                reset = { theme = theme.copy(badgeFilled = fac.badgeFilled) }) {
            theme = theme.copy(badgeFilled = it)
        }
        SliderRow("徽标大小 ${theme.badgeScale}%", theme.badgeScale.toFloat(), 80f, 130f,
                reset = { theme = theme.copy(badgeScale = fac.badgeScale) }) {
            theme = theme.copy(badgeScale = it.toInt())
        }
        SliderRow("卡片最小高 ${theme.cardMinHeight}dp",
                theme.cardMinHeight.toFloat(), 88f, 160f,
                reset = { theme = theme.copy(cardMinHeight = fac.cardMinHeight) }) {
            theme = theme.copy(cardMinHeight = it.toInt())
        }
        SliderRow("按下反馈 ${theme.cardPress}%", theme.cardPress.toFloat(), 0f, 20f,
                reset = { theme = theme.copy(cardPress = fac.cardPress) }) {
            theme = theme.copy(cardPress = it.toInt())
        }
        SliderRow("分割线缩进 ${theme.dividerInset}dp",
                theme.dividerInset.toFloat(), 0f, 96f,
                reset = { theme = theme.copy(dividerInset = fac.dividerInset) }) {
            theme = theme.copy(dividerInset = it.toInt())
        }
        Chips(listOf("1" to "副标题 1 行", "2" to "2 行"),
                theme.cardSubLines.toString(), fg, line,
                reset = { theme = theme.copy(cardSubLines = fac.cardSubLines) }) {
            theme = theme.copy(cardSubLines = it.toIntOrNull() ?: 1)
        }
        SliderRow("箭头尺寸 ${theme.cardArrowSize}dp",
                theme.cardArrowSize.toFloat(), 8f, 16f,
                reset = { theme = theme.copy(cardArrowSize = fac.cardArrowSize) }) {
            theme = theme.copy(cardArrowSize = it.toInt())
        }
        SliderRow("箭头透明度 ${theme.cardArrowAlpha}%",
                theme.cardArrowAlpha.toFloat(), 20f, 60f,
                reset = { theme = theme.copy(cardArrowAlpha = fac.cardArrowAlpha) }) {
            theme = theme.copy(cardArrowAlpha = it.toInt())
        }

        Spacer(Modifier.height(18.dp))
        Label("工具卡", sub, Modifier.markAnchor("工具卡"))
        Chips(
                listOf("list" to "列表", "grid" to "双列", "compact" to "紧凑"),
                theme.cardStyle, fg, line,
                reset = { theme = theme.copy(cardStyle = fac.cardStyle) }
        ) { theme = theme.copy(cardStyle = it) }
        if (theme.cardStyle == "grid") {
            Chips(listOf("2" to "两列", "3" to "三列"), theme.gridCols.toString(),
                    fg, line, reset = { theme = theme.copy(gridCols = fac.gridCols) }) {
                theme = theme.copy(gridCols = it.toIntOrNull() ?: 2)
            }
        }

        Spacer(Modifier.height(16.dp))
        Label("快捷入口", sub, Modifier.markAnchor("快捷入口"))
        Chips(
                listOf("grid4" to "四列", "row" to "单行"),
                theme.quickStyle, fg, line,
                reset = { theme = theme.copy(quickStyle = fac.quickStyle) }
        ) { theme = theme.copy(quickStyle = it) }
        if (theme.quickStyle != "row") {
            Chips(listOf("3" to "三列", "4" to "四列", "5" to "五列"),
                    theme.quickCols.toString(), fg, line,
                    reset = { theme = theme.copy(quickCols = fac.quickCols) }) {
                theme = theme.copy(quickCols = it.toIntOrNull() ?: 4)
            }
        }

        Spacer(Modifier.height(16.dp))
        Label("顶栏", sub, Modifier.markAnchor("顶栏"))
        Chips(
                listOf("stack" to "标题在上", "inline" to "标题同行"),
                theme.topbarStyle, fg, line,
                reset = { theme = theme.copy(topbarStyle = fac.topbarStyle) }
        ) { theme = theme.copy(topbarStyle = it) }
        Chips(listOf("left" to "靠左", "center" to "居中"),
                theme.topbarAlign, fg, line,
                reset = { theme = theme.copy(topbarAlign = fac.topbarAlign) }) {
            theme = theme.copy(topbarAlign = it)
        }
        SliderRow("顶栏高度 ${theme.topbarHeight}dp", theme.topbarHeight.toFloat(), 40f, 72f,
                reset = { theme = theme.copy(topbarHeight = fac.topbarHeight) }) {
            theme = theme.copy(topbarHeight = it.toInt())
        }
        SliderRow("标题字号 ${theme.topbarTitleSize / 10f}sp",
                theme.topbarTitleSize.toFloat(), 120f, 200f,
                reset = { theme = theme.copy(topbarTitleSize = fac.topbarTitleSize) }) {
            theme = theme.copy(topbarTitleSize = it.toInt())
        }
        SliderRow("按钮尺寸 ${theme.topbarButtonSize}dp",
                theme.topbarButtonSize.toFloat(), 28f, 52f,
                reset = { theme = theme.copy(topbarButtonSize = fac.topbarButtonSize) }) {
            theme = theme.copy(topbarButtonSize = it.toInt())
        }
        SliderRow("搜索框高度 ${theme.searchHeight}dp",
                theme.searchHeight.toFloat(), 40f, 56f,
                reset = { theme = theme.copy(searchHeight = fac.searchHeight) }) {
            theme = theme.copy(searchHeight = it.toInt())
        }
        Text("右侧按钮", color = sub, fontSize = 11.sp,
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        Chips(listOf("more" to "更多", "search" to "搜索", "both" to "搜索+更多", "none" to "不显示"),
                theme.topbarActions, fg, line,
                reset = { theme = theme.copy(topbarActions = fac.topbarActions) }) {
            theme = theme.copy(topbarActions = it)
        }
        SliderRow("顶栏底色 ${theme.topbarBgAlpha}%",
                theme.topbarBgAlpha.toFloat(), 40f, 100f,
                reset = { theme = theme.copy(topbarBgAlpha = fac.topbarBgAlpha) }) {
            theme = theme.copy(topbarBgAlpha = it.toInt())
        }
        SwitchRow("搜索框显示图标", theme.searchIcon,
                reset = { theme = theme.copy(searchIcon = fac.searchIcon) }) {
            theme = theme.copy(searchIcon = it)
        }
        TextInputRow("搜索框占位文案（空 = 默认）", theme.searchHint) {
            theme = theme.copy(searchHint = it)
        }

        // ============================================================ 界面细节（普通）
        Spacer(Modifier.height(20.dp))
        Label("界面细节", sub, Modifier.markAnchor("界面细节"))
        Text("搜索框形状", color = sub, fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 4.dp))
        Chips(listOf("pill" to "胶囊", "round" to "圆角方", "flat" to "近直角"),
                theme.searchStyle, fg, line,
                reset = { theme = theme.copy(searchStyle = fac.searchStyle) }) {
            theme = theme.copy(searchStyle = it)
        }
        Text("分隔线样式", color = sub, fontSize = 11.sp,
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        Chips(listOf("line" to "细线", "dot" to "虚点", "none" to "不画"),
                theme.dividerStyle, fg, line,
                reset = { theme = theme.copy(dividerStyle = fac.dividerStyle) }) {
            theme = theme.copy(dividerStyle = it)
        }
        Text("分组标记", color = sub, fontSize = 11.sp,
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        Chips(listOf("bar" to "竖条", "dot" to "圆点", "none" to "不画"),
                theme.sectionBarStyle, fg, line,
                reset = { theme = theme.copy(sectionBarStyle = fac.sectionBarStyle) }) {
            theme = theme.copy(sectionBarStyle = it)
        }
        Text("分类导轨列数", color = sub, fontSize = 11.sp,
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        Chips(listOf("1" to "单列", "2" to "双列"),
                theme.categoryCols.toString(), fg, line,
                reset = { theme = theme.copy(categoryCols = fac.categoryCols) }) {
            theme = theme.copy(categoryCols = it.toIntOrNull() ?: 2)
        }
        Text("快捷入口文字行数", color = sub, fontSize = 11.sp,
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        Chips(listOf("1" to "一行", "2" to "两行"),
                theme.quickLabelLines.toString(), fg, line,
                reset = { theme = theme.copy(quickLabelLines = fac.quickLabelLines) }) {
            theme = theme.copy(quickLabelLines = it.toIntOrNull() ?: 1)
        }
        Text("卡片标题对齐", color = sub, fontSize = 11.sp,
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        Chips(listOf("left" to "靠左", "center" to "居中"),
                theme.cardTitleAlign, fg, line,
                reset = { theme = theme.copy(cardTitleAlign = fac.cardTitleAlign) }) {
            theme = theme.copy(cardTitleAlign = it)
        }
        Text("工具行图标位置", color = sub, fontSize = 11.sp,
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        Chips(listOf("left" to "左侧", "right" to "右侧"),
                theme.cardIconSide, fg, line,
                reset = { theme = theme.copy(cardIconSide = fac.cardIconSide) }) {
            theme = theme.copy(cardIconSide = it)
        }
        SwitchRow("右侧箭头", theme.showArrow,
                reset = { theme = theme.copy(showArrow = fac.showArrow) }) {
            theme = theme.copy(showArrow = it)
        }
        SwitchRow("工具行分隔线", theme.showDividers,
                reset = { theme = theme.copy(showDividers = fac.showDividers) }) {
            theme = theme.copy(showDividers = it)
        }
        SwitchRow("分组标题", theme.showPanelHeader,
                reset = { theme = theme.copy(showPanelHeader = fac.showPanelHeader) }) {
            theme = theme.copy(showPanelHeader = it)
        }
        SliderRow("区块间距 ${theme.panelGap}dp", theme.panelGap.toFloat(), 4f, 24f,
                reset = { theme = theme.copy(panelGap = fac.panelGap) }) {
            theme = theme.copy(panelGap = it.toInt())
        }
        SliderRow("顶栏淡出 ${theme.topbarFade}%", theme.topbarFade.toFloat(), 0f, 100f,
                reset = { theme = theme.copy(topbarFade = fac.topbarFade) }) {
            theme = theme.copy(topbarFade = it.toInt())
        }

        // ============================================================ 字体
        Spacer(Modifier.height(18.dp))
        Label("字体", sub, Modifier.markAnchor("字体"))
        val fonts = remember(fontVersion) { MwFonts.list(act) }
        val currentFont = theme.fontFile
        // 系统字族：导入外部字体之前先有一档能选的底，否则 font 这个字段永远是死的。
        Chips(
                listOf("sans" to "无衬线", "serif" to "衬线", "mono" to "等宽",
                        "cursive" to "手写"),
                theme.font, fg, line,
                reset = { theme = theme.copy(font = fac.font, fontFile = "") }
        ) { theme = theme.copy(font = it, fontFile = "") }
        Row(Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically) {
            Text(
                    if (currentFont.isEmpty()) "系统字体（" + familyLabel(theme.font) + "）"
                    else MwFonts.displayName(java.io.File(currentFont)),
                    color = fg, fontSize = 12.sp, modifier = Modifier.weight(1f))
            SmallButton("导入字体", fg, line) { importFont() }
        }
        if (fonts.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp)
                    .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (f in fonts) {
                    val on = f.name == currentFont
                    Text(MwFonts.displayName(f), color = if (on) com.mineways.ui.MwTokens.onColorFor(fg) else fg,
                            fontSize = 11.sp,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp))
                                    .background(if (on) fg else LocalSkinInk.current.copy(alpha = 0.05f))
                                    .border(1.dp, if (on) fg else line, RoundedCornerShape(10.dp))
                                    .clickable { theme = theme.copy(fontFile = f.name) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallButton("恢复系统字体", fg, line) {
                theme = theme.copy(fontFile = "", font = "sans")
            }
            if (currentFont.isNotEmpty()) {
                SmallButton("删除这个字体", fg, line) {
                    if (MwFonts.delete(act, currentFont)) {
                        theme = theme.copy(fontFile = "", font = "sans")
                        fontVersion++
                        toast("已删除")
                    } else {
                        toast("删除失败")
                    }
                }
            }
        }
        // 用真实字体渲染一行，换字体时立刻能看出差别。
        Text("字体预览 Aa Bb 汉字 1234",
                color = fg, fontSize = 15.sp,
                fontFamily = MwFonts.family(act, currentFont),
                modifier = Modifier.padding(top = 10.dp))

        // ---- 标题字体：与正文分开 ----
        Spacer(Modifier.height(16.dp))
        Label("标题字体（与正文分开）", sub, Modifier.markAnchor("标题字体（与正文分开）"))
        Text("留空 = 标题跟正文同一支。这里选的只作用于标题 / 分组头 / 顶栏。",
                color = LocalSkinInk.current.copy(alpha = 0.42f), fontSize = 10.5.sp,
                modifier = Modifier.padding(bottom = 4.dp))
        Chips(listOf("inherit" to "跟随", "normal" to "常规",
                "medium" to "中等", "bold" to "粗体"),
                theme.titleWeight, fg, line,
                reset = { theme = theme.copy(titleWeight = fac.titleWeight) }) {
            theme = theme.copy(titleWeight = it)
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
            Text(
                    if (theme.titleFontFile.isEmpty()) "跟正文同一支"
                    else MwFonts.displayName(java.io.File(theme.titleFontFile)),
                    color = fg, fontSize = 12.sp, modifier = Modifier.weight(1f))
            SmallButton("导入标题字体", fg, line) { importTitleFont() }
        }
        if (fonts.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp)
                    .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (f in fonts) {
                    val on = f.name == theme.titleFontFile
                    Text(MwFonts.displayName(f), color = if (on) com.mineways.ui.MwTokens.onColorFor(fg) else fg,
                            fontSize = 11.sp,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp))
                                    .background(if (on) fg else LocalSkinInk.current.copy(alpha = 0.05f))
                                    .border(1.dp, if (on) fg else line, RoundedCornerShape(10.dp))
                                    .clickable { theme = theme.copy(titleFontFile = f.name) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp))
                }
            }
        }
        if (theme.titleFontFile.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                SmallButton("标题跟正文", fg, line) { theme = theme.copy(titleFontFile = "") }
            }
        }
        Text("标题预览 Aa 标题标题",
                color = fg, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                fontFamily = MwFonts.family(act, theme.titleFontFile)
                        ?: MwFonts.family(act, currentFont),
                modifier = Modifier.padding(top = 10.dp))

        // ============================================================ 文字排版
        Spacer(Modifier.height(18.dp))
        Label("文字排版", sub, Modifier.markAnchor("文字排版"))
        SliderRow("字号 ${theme.fontScale}%", theme.fontScale.toFloat(), 85f, 115f,
                reset = { theme = theme.copy(fontScale = fac.fontScale) }) {
            theme = theme.copy(fontScale = it.toInt())
        }
        SliderRow("界面缩放 ${theme.uiScale}%", theme.uiScale.toFloat(), 88f, 112f,
                reset = { theme = theme.copy(uiScale = fac.uiScale) }) {
            theme = theme.copy(uiScale = it.toInt())
        }
        SliderRow("行高 ${theme.lineScale}%", theme.lineScale.toFloat(), 90f, 140f,
                reset = { theme = theme.copy(lineScale = fac.lineScale) }) {
            theme = theme.copy(lineScale = it.toInt())
        }
        SliderRow("字间距 ${letterText(theme.letterScale)}",
                theme.letterScale.toFloat(), -2f, 6f,
                reset = { theme = theme.copy(letterScale = fac.letterScale) }) {
            theme = theme.copy(letterScale = it.toInt())
        }
        Chips(
                listOf("normal" to "常规", "medium" to "中等", "bold" to "粗体"),
                theme.fontWeight, fg, line,
                reset = { theme = theme.copy(fontWeight = fac.fontWeight) }
        ) { theme = theme.copy(fontWeight = it) }
        Chips(
                listOf("original" to "原色图标", "text" to "跟随文字", "accent" to "强调色"),
                theme.iconTint, fg, line,
                reset = { theme = theme.copy(iconTint = fac.iconTint) }
        ) { theme = theme.copy(iconTint = it) }
        // 自选图标色：设了就压过上面那三档策略，整站图标一个色。
        TabAccentRow("图标色", theme.iconColor, sub, theme.accent,
                reset = { theme = theme.copy(iconColor = 0) }) {
            theme = theme.copy(iconColor = it, preset = "custom")
        }
        ColorRow("文字主色", theme.textPrimary, sub,
                reset = { theme = theme.copy(textPrimary = fac.textPrimary) }) {
            theme = theme.copy(textPrimary = it)
        }
        ColorRow("文字次色", theme.textSecondary, sub,
                reset = { theme = theme.copy(textSecondary = fac.textSecondary) }) {
            theme = theme.copy(textSecondary = it)
        }
        ColorRow("三级文字", theme.textTertiary, sub,
                reset = { theme = theme.copy(textTertiary = fac.textTertiary) }) {
            theme = theme.copy(textTertiary = it)
        }

        // ============================================================ 语义色
        Spacer(Modifier.height(18.dp))
        Label("语义色（档位徽标）", sub, Modifier.markAnchor("语义色（档位徽标）"))
        ColorRow("免费", theme.okFree, sub,
                reset = { theme = theme.copy(okFree = fac.okFree) }) {
            theme = theme.copy(okFree = it)
        }
        ColorRow("白名单", theme.paidBlue, sub,
                reset = { theme = theme.copy(paidBlue = fac.paidBlue) }) {
            theme = theme.copy(paidBlue = it)
        }
        ColorRow("限制", theme.limitAmber, sub,
                reset = { theme = theme.copy(limitAmber = fac.limitAmber) }) {
            theme = theme.copy(limitAmber = it)
        }

        // ============================================================ 动效
        Spacer(Modifier.height(18.dp))
        Label("动效", sub, Modifier.markAnchor("动效"))
        SliderRow("动效幅度 ${theme.motionScale}%", theme.motionScale.toFloat(), 50f, 150f,
                reset = { theme = theme.copy(motionScale = fac.motionScale) }) {
            theme = theme.copy(motionScale = it.toInt())
        }
        SliderRow("入场弹性 ${theme.enterOvershoot}%",
                theme.enterOvershoot.toFloat(), 0f, 100f,
                reset = { theme = theme.copy(enterOvershoot = fac.enterOvershoot) }) {
            theme = theme.copy(enterOvershoot = it.toInt())
        }
        SliderRow("组内错峰 ${theme.enterRowStagger}ms",
                theme.enterRowStagger.toFloat(), 0f, 80f,
                reset = { theme = theme.copy(enterRowStagger = fac.enterRowStagger) }) {
            theme = theme.copy(enterRowStagger = it.toInt())
        }
        SliderRow("滚动起点 ${theme.rollThreshold}px",
                theme.rollThreshold.toFloat(), 200f, 800f,
                reset = { theme = theme.copy(rollThreshold = fac.rollThreshold) }) {
            theme = theme.copy(rollThreshold = it.toInt())
        }
        SliderRow("顶栏上移 ${theme.rollDistance}px",
                theme.rollDistance.toFloat(), 8f, 40f,
                reset = { theme = theme.copy(rollDistance = fac.rollDistance) }) {
            theme = theme.copy(rollDistance = it.toInt())
        }
        SliderRow("顶栏收缩 ${theme.rollScale}‰",
                theme.rollScale.toFloat(), 0f, 60f,
                reset = { theme = theme.copy(rollScale = fac.rollScale) }) {
            theme = theme.copy(rollScale = it.toInt())
        }
        SliderRow("背景视差 ${theme.scrollParallax}%",
                theme.scrollParallax.toFloat(), 0f, 100f,
                reset = { theme = theme.copy(scrollParallax = fac.scrollParallax) }) {
            theme = theme.copy(scrollParallax = it.toInt())
        }
        SwitchRow("跟手高光", theme.pressHighlight,
                reset = { theme = theme.copy(pressHighlight = fac.pressHighlight) }) {
            theme = theme.copy(pressHighlight = it)
        }
        Text("环境帧率", color = sub, fontSize = 11.sp,
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        Chips(listOf("60" to "60fps 顺滑", "30" to "30fps 省电"),
                theme.ambientFps.toString(), fg, line,
                reset = { theme = theme.copy(ambientFps = fac.ambientFps) }) {
            theme = theme.copy(ambientFps = it.toIntOrNull() ?: 60)
        }
        SwitchRow("分类栏浮动感", theme.categoryFloat,
                reset = { theme = theme.copy(categoryFloat = fac.categoryFloat) }) {
            theme = theme.copy(categoryFloat = it)
        }
        Chips(
                listOf("rise" to "上浮", "fade" to "淡入", "zoom" to "缩放"),
                theme.animEnter, fg, line,
                reset = { theme = theme.copy(animEnter = fac.animEnter) }
        ) { theme = theme.copy(animEnter = it) }
        SliderRow("入场时长 ${theme.animDuration}ms",
                theme.animDuration.toFloat(), 100f, 600f,
                reset = { theme = theme.copy(animDuration = fac.animDuration) }) {
            theme = theme.copy(animDuration = it.toInt())
        }
        SliderRow("错峰间隔 ${theme.animStagger}ms",
                theme.animStagger.toFloat(), 0f, 90f,
                reset = { theme = theme.copy(animStagger = fac.animStagger) }) {
            theme = theme.copy(animStagger = it.toInt())
        }
        SliderRow("按压力度 ${theme.pressScale / 10f}%",
                theme.pressScale.toFloat(), 0f, 80f,
                reset = { theme = theme.copy(pressScale = fac.pressScale) }) {
            theme = theme.copy(pressScale = it.toInt())
        }
        SwitchRow("节日落雪", theme.snowOn,
                reset = { theme = theme.copy(snowOn = fac.snowOn) }) {
            theme = theme.copy(snowOn = it)
        }
        // 落雪的物理参数：只在开雪时出现，否则六个滑块全是死的。
        if (theme.snowOn) {
            SliderRow("雪量 ${theme.snowDensity}%", theme.snowDensity.toFloat(), 0f, 200f,
                    reset = { theme = theme.copy(snowDensity = fac.snowDensity) }) {
                theme = theme.copy(snowDensity = it.toInt())
            }
            SliderRow("风力 ${theme.snowWind}%", theme.snowWind.toFloat(), 0f, 100f,
                    reset = { theme = theme.copy(snowWind = fac.snowWind) }) {
                theme = theme.copy(snowWind = it.toInt())
            }
            SliderRow("雪花泛光 ${theme.snowBloom}%",
                    theme.snowBloom.toFloat(), 0f, 150f,
                    reset = { theme = theme.copy(snowBloom = fac.snowBloom) }) {
                theme = theme.copy(snowBloom = it.toInt())
            }
            SliderRow("物理强度 ${theme.snowPhysics}%",
                    theme.snowPhysics.toFloat(), 0f, 200f,
                    reset = { theme = theme.copy(snowPhysics = fac.snowPhysics) }) {
                theme = theme.copy(snowPhysics = it.toInt())
            }
            SwitchRow("积雪堆积", theme.snowPile,
                    reset = { theme = theme.copy(snowPile = fac.snowPile) }) {
                theme = theme.copy(snowPile = it)
            }
            SwitchRow("随机阵风", theme.snowGust,
                    reset = { theme = theme.copy(snowGust = fac.snowGust) }) {
                theme = theme.copy(snowGust = it)
            }
            SwitchRow("卡片也接雪", theme.snowCoverCards,
                    reset = { theme = theme.copy(snowCoverCards = fac.snowCoverCards) }) {
                theme = theme.copy(snowCoverCards = it)
            }
            SliderRow("雪檐长度 ${theme.snowEave}%",
                    theme.snowEave.toFloat(), 0f, 200f,
                    reset = { theme = theme.copy(snowEave = fac.snowEave) }) {
                theme = theme.copy(snowEave = it.toInt())
            }
            SliderRow("雪面闪光 ${theme.snowSparkle}%",
                    theme.snowSparkle.toFloat(), 0f, 200f,
                    reset = { theme = theme.copy(snowSparkle = fac.snowSparkle) }) {
                theme = theme.copy(snowSparkle = it.toInt())
            }
            SliderRow("融化速度 ${theme.snowMelt}%",
                    theme.snowMelt.toFloat(), 0f, 200f,
                    reset = { theme = theme.copy(snowMelt = fac.snowMelt) }) {
                theme = theme.copy(snowMelt = it.toInt())
            }
            SliderRow("雪堆不透明 ${theme.snowPileAlpha}%",
                    theme.snowPileAlpha.toFloat(), 60f, 100f,
                    reset = { theme = theme.copy(snowPileAlpha = fac.snowPileAlpha) }) {
                theme = theme.copy(snowPileAlpha = it.toInt())
            }
            Text("物理强度控制落雪冲击凹陷、表面波纹、溅射与雪崩；雪堆不透明调到 90 左右能让玻璃边缘高光透出来。",
                    color = LocalSkinInk.current.copy(alpha = 0.42f), fontSize = 10.5.sp,
                    modifier = Modifier.padding(top = 6.dp))
        }

        // ============================================================ 导航 / 范围
        Spacer(Modifier.height(18.dp))
        Label("底部导航", sub, Modifier.markAnchor("底部导航"))
        SliderRow("栏高 ${theme.navHeight}dp", theme.navHeight.toFloat(), 56f, 88f,
                reset = { theme = theme.copy(navHeight = fac.navHeight) }) {
            theme = theme.copy(navHeight = it.toInt())
        }
        SliderRow("图标尺寸 ${theme.navIconSize}dp", theme.navIconSize.toFloat(), 16f, 30f,
                reset = { theme = theme.copy(navIconSize = fac.navIconSize) }) {
            theme = theme.copy(navIconSize = it.toInt())
        }
        SliderRow("标签字号 ${theme.navLabelSize / 10f}sp", theme.navLabelSize.toFloat(), 90f, 140f,
                reset = { theme = theme.copy(navLabelSize = fac.navLabelSize) }) {
            theme = theme.copy(navLabelSize = it.toInt())
        }
        Text("选中指示器", color = sub, fontSize = 11.sp,
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        Chips(listOf("glass" to "玻璃胶囊", "dot" to "圆点", "underline" to "下划线", "none" to "无"),
                theme.navIndicator, fg, line,
                reset = { theme = theme.copy(navIndicator = fac.navIndicator) }) {
            theme = theme.copy(navIndicator = it)
        }
        SliderRow("未选中透明度 ${theme.navDim}%",
                theme.navDim.toFloat(), 30f, 100f,
                reset = { theme = theme.copy(navDim = fac.navDim) }) {
            theme = theme.copy(navDim = it.toInt())
        }
        SwitchRow("顶部分割线", theme.navHairline,
                reset = { theme = theme.copy(navHairline = fac.navHairline) }) {
            theme = theme.copy(navHairline = it)
        }
        SliderRow("玻璃模糊 ${theme.navGlassBlur}dp",
                theme.navGlassBlur.toFloat(), 0f, 16f,
                reset = { theme = theme.copy(navGlassBlur = fac.navGlassBlur) }) {
            theme = theme.copy(navGlassBlur = it.toInt())
        }
        SliderRow("玻璃折射 ${theme.navGlassLens}dp",
                theme.navGlassLens.toFloat(), 0f, 48f,
                reset = { theme = theme.copy(navGlassLens = fac.navGlassLens) }) {
            theme = theme.copy(navGlassLens = it.toInt())
        }
        Text("改完点右上角保存；页面底距会跟着栏高自动调整。",
                color = LocalSkinInk.current.copy(alpha = 0.42f), fontSize = 10.5.sp,
                modifier = Modifier.padding(top = 4.dp))

        // ============================================================ 布局与转场
        Spacer(Modifier.height(18.dp))
        Label("布局与转场", sub, Modifier.markAnchor("布局与转场"))
        Text("内容最大宽度（平板 / 横屏）", color = sub, fontSize = 11.sp,
                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp))
        Chips(listOf("full" to "全宽", "720" to "720dp", "840" to "840dp"),
                theme.contentWidth, fg, line,
                reset = { theme = theme.copy(contentWidth = fac.contentWidth) }) {
            theme = theme.copy(contentWidth = it)
        }
        SliderRow("列表顶部留白 ${theme.listTopGap}dp",
                theme.listTopGap.toFloat(), 0f, 32f,
                reset = { theme = theme.copy(listTopGap = fac.listTopGap) }) {
            theme = theme.copy(listTopGap = it.toInt())
        }
        SliderRow("背景图缩放 ${theme.bgZoom}%",
                theme.bgZoom.toFloat(), 100f, 150f,
                reset = { theme = theme.copy(bgZoom = fac.bgZoom) }) {
            theme = theme.copy(bgZoom = it.toInt())
        }
        SwitchRow("页面转场（一镜到底）", theme.animTransition,
                reset = { theme = theme.copy(animTransition = fac.animTransition) }) {
            theme = theme.copy(animTransition = it)
        }
        SliderRow("转场时长 ${theme.animTransitionMs}ms",
                theme.animTransitionMs.toFloat(), 200f, 600f,
                reset = { theme = theme.copy(animTransitionMs = fac.animTransitionMs) }) {
            theme = theme.copy(animTransitionMs = it.toInt())
        }

        Spacer(Modifier.height(16.dp))
        Label("导航标签", sub, Modifier.markAnchor("导航标签"))
        Chips(
                listOf("labels" to "图标+文字", "icons" to "仅图标", "text" to "仅文字"),
                theme.navLabels, fg, line,
                reset = { theme = theme.copy(navLabels = fac.navLabels) }
        ) { theme = theme.copy(navLabels = it) }

        // ============================================================ 每页签强调色
        Spacer(Modifier.height(18.dp))
        Label("每页签强调色", sub, Modifier.markAnchor("每页签强调色"))
        Text("每个页签可以各带一支色；留空（关闭）= 跟随主强调色。",
                color = LocalSkinInk.current.copy(alpha = 0.42f), fontSize = 10.5.sp,
                modifier = Modifier.padding(bottom = 2.dp))
        TabAccentRow("全部", theme.tabAccent0, sub, theme.accent,
                reset = { theme = theme.copy(tabAccent0 = 0) }) {
            theme = theme.copy(tabAccent0 = it, preset = "custom")
        }
        TabAccentRow("免费", theme.tabAccent1, sub, theme.accent,
                reset = { theme = theme.copy(tabAccent1 = 0) }) {
            theme = theme.copy(tabAccent1 = it, preset = "custom")
        }
        TabAccentRow("白名单", theme.tabAccent2, sub, theme.accent,
                reset = { theme = theme.copy(tabAccent2 = 0) }) {
            theme = theme.copy(tabAccent2 = it, preset = "custom")
        }
        TabAccentRow("限制", theme.tabAccent3, sub, theme.accent,
                reset = { theme = theme.copy(tabAccent3 = 0) }) {
            theme = theme.copy(tabAccent3 = it, preset = "custom")
        }

        Spacer(Modifier.height(18.dp))
        Label("生效范围", sub, Modifier.markAnchor("生效范围"))
        Chips(
                listOf("all" to "全部界面", "tabs" to "指定页签"),
                theme.scopeMode, fg, line,
                reset = { theme = theme.copy(scopeMode = fac.scopeMode) }
        ) { theme = theme.copy(scopeMode = it) }
        if (theme.scopeMode == "tabs") {
            val picked = theme.scopeTabs.split(',').mapNotNull { it.trim().toIntOrNull() }.toSet()
            Row(Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((id, name) in listOf(0 to "全部", 1 to "免费", 2 to "白名单", 3 to "限制")) {
                    val on = picked.contains(id)
                    Text(name, color = if (on) com.mineways.ui.MwTokens.onColorFor(fg) else fg, fontSize = 11.sp,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                    .background(if (on) fg else LocalSkinInk.current.copy(alpha = 0.05f))
                                    .border(1.dp, if (on) fg else line, RoundedCornerShape(8.dp))
                                    .clickable {
                                        val next = if (on) picked - id else picked + id
                                        theme = theme.copy(scopeTabs = next.sorted()
                                                .joinToString(","))
                                    }.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
        }

        // ============================================================ 高级
        Spacer(Modifier.height(18.dp))
        Label("高级", sub, Modifier.markAnchor("高级"))
        SliderRow("模糊 ${theme.blur}dp", theme.blur.toFloat(), 0f, 24f,
                reset = { theme = theme.copy(blur = fac.blur) }) {
            theme = theme.copy(blur = it.toInt())
        }
        SliderRow("折射 ${theme.refract}dp", theme.refract.toFloat(), 0f, 48f,
                reset = { theme = theme.copy(refract = fac.refract) }) {
            theme = theme.copy(refract = it.toInt())
        }
        Text("玻璃质量", color = sub, fontSize = 11.sp,
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        Chips(listOf("auto" to "按档位", "full" to "全效果", "lite" to "省合成"),
                theme.glassQuality, fg, line,
                reset = { theme = theme.copy(glassQuality = fac.glassQuality) }) {
            theme = theme.copy(glassQuality = it)
        }
        SwitchRow("玻璃色散（彩边）", theme.glassChroma,
                reset = { theme = theme.copy(glassChroma = fac.glassChroma) }) {
            theme = theme.copy(glassChroma = it)
        }
        SliderRow("玻璃投影 ${theme.glassShadow}%",
                theme.glassShadow.toFloat(), 0f, 100f,
                reset = { theme = theme.copy(glassShadow = fac.glassShadow) }) {
            theme = theme.copy(glassShadow = it.toInt())
        }
        TabAccentRow("玻璃染色", theme.panelTint, sub, theme.accent,
                reset = { theme = theme.copy(panelTint = 0, panelTintAlpha = 0) }) {
            theme = theme.copy(panelTint = it, panelTintAlpha = if (theme.panelTintAlpha == 0) 12
                    else theme.panelTintAlpha)
        }
        SliderRow("染色强度 ${theme.panelTintAlpha}%",
                theme.panelTintAlpha.toFloat(), 0f, 30f,
                reset = { theme = theme.copy(panelTintAlpha = fac.panelTintAlpha) }) {
            theme = theme.copy(panelTintAlpha = it.toInt())
        }
        SliderRow("流光强度 ${theme.flowPeak}%", theme.flowPeak.toFloat(), 0f, 150f,
                reset = { theme = theme.copy(flowPeak = fac.flowPeak) }) {
            theme = theme.copy(flowPeak = it.toInt())
        }
        SliderRow("陀螺仪光晕 ${theme.gyroStrength}%",
                theme.gyroStrength.toFloat(), 0f, 150f,
                reset = { theme = theme.copy(gyroStrength = fac.gyroStrength) }) {
            theme = theme.copy(gyroStrength = it.toInt())
        }
        SliderRow("按压变暗 ${theme.pressDim}%", theme.pressDim.toFloat(), 50f, 100f,
                reset = { theme = theme.copy(pressDim = fac.pressDim) }) {
            theme = theme.copy(pressDim = it.toInt())
        }
        Text("入场曲线", color = sub, fontSize = 11.sp,
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        Chips(listOf("standard" to "标准", "decel" to "强减速", "spring" to "弹性"),
                theme.animEasing, fg, line,
                reset = { theme = theme.copy(animEasing = fac.animEasing) }) {
            theme = theme.copy(animEasing = it)
        }
        SliderRow("暗角范围 ${theme.vignetteRadius}%",
                theme.vignetteRadius.toFloat(), 60f, 160f,
                reset = { theme = theme.copy(vignetteRadius = fac.vignetteRadius) }) {
            theme = theme.copy(vignetteRadius = it.toInt())
        }
        SliderRow("颗粒大小 ${theme.noiseScale}", theme.noiseScale.toFloat(), 1f, 4f,
                reset = { theme = theme.copy(noiseScale = fac.noiseScale) }) {
            theme = theme.copy(noiseScale = it.toInt())
        }
        Text("背景图解码上限", color = sub, fontSize = 11.sp,
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        Chips(listOf("1280" to "1280（省内存）", "1920" to "1920", "2560" to "2560（最清晰）"),
                theme.imageMaxPx.toString(), fg, line,
                reset = { theme = theme.copy(imageMaxPx = fac.imageMaxPx) }) {
            theme = theme.copy(imageMaxPx = it.toIntOrNull() ?: 2560)
        }
        // 雪量统一在「动效 / 落雪」分组里调，这里不再重复放一个滑块。

        // ============================================================ 主题存档
        Spacer(Modifier.height(20.dp))
        Label("主题存档（3 套）", sub, Modifier.markAnchor("主题存档（3 套）"))
        Row(Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in 0 until MwThemeSlot.COUNT) {
                // slotVersion 是重算键：存/取/删之后靠它把三个槽重画一遍
                val has = remember(slotVersion) { MwThemeSlot.has(act, i) }
                val name = remember(slotVersion) { MwThemeSlot.label(act, i) }
                val time = remember(slotVersion) { MwThemeSlot.timeText(act, i) }
                Column(Modifier.weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LocalSkinInk.current.copy(alpha = if (has) 0.08f else 0.04f))
                        .border(1.dp, if (has) Color(theme.accent).copy(alpha = 0.5f) else line,
                                RoundedCornerShape(12.dp))
                        .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { if (has) loadSlot(i) else storeSlot(i, "存档 " + (i + 1)) },
                                onLongClick = { storeSlot(i, "存档 " + (i + 1)) })
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(name, color = fg, fontSize = 11.5.sp,
                            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    Spacer(Modifier.height(3.dp))
                    Text(if (has) time else "点击存入", color = sub, fontSize = 10.sp,
                            maxLines = 1)
                    if (has) {
                        Spacer(Modifier.height(6.dp))
                        Text("清空", color = LocalSkinInk.current.copy(alpha = 0.55f), fontSize = 10.sp,
                                modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(LocalSkinInk.current.copy(alpha = 0.06f))
                                        .clickable {
                                            MwThemeSlot.clear(act, i)
                                            slotVersion++
                                            toast("已清空槽 " + (i + 1))
                                        }
                                        .padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }
        }
        Text("点空槽存入当前主题；点已存槽载入；长按覆盖",
                color = LocalSkinInk.current.copy(alpha = 0.42f), fontSize = 10.5.sp,
                modifier = Modifier.padding(top = 6.dp))

        // ============================================================ 插件设置
        // 插件通过清单 contributes.settings 或 JS AFF.defineSetting 登记的项，
        // 以及 AFF.provide('slot:settings.extra', …) 的入口，全部挂在设置页这里。
        val hasPlugSettings = remember {
            try {
                com.mineways.plugin.PluginSettings.items(act).isNotEmpty() ||
                        com.mineways.plugin.PluginExt.entries(act, "slot:settings.extra").isNotEmpty()
            } catch (t: Throwable) {
                false
            }
        }
        if (hasPlugSettings) {
            Spacer(Modifier.height(20.dp).markAnchor("插件设置"))
            PluginSettingsSection(act, fg, sub, line) { toast(it) }
        }

        // ============================================================ 预览
        Spacer(Modifier.height(22.dp))
        Preview(theme)

        // ============================================================ 恢复 / 二维码
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SmallButton("恢复出厂", fg, line) {
                MwSkin.clear(act)
                theme = MwSkin.factory()
            }
            SmallButton("主题二维码", fg, line) {
                val bmp = MwThemeQr.encode(MwSkin.exportCode(theme))
                qrBitmap = bmp
                if (bmp == null) {
                    toast("二维码生成失败，可以改用「复制码」")
                } else {
                    showQr = true
                }
            }
            SmallButton("复制码", fg, line) {
                val cm = act.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText(
                        "Mineways 主题码", MwSkin.exportCode(theme)))
                toast("主题码已复制")
            }
        }
        Text("分享时把二维码图片发给对方，对方用下面「图片导入」选这张图即可复刻同一套配色",
                color = LocalSkinInk.current.copy(alpha = 0.42f), fontSize = 10.5.sp,
                modifier = Modifier.padding(top = 6.dp))

        // ============================================================ 导入
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SmallButton("粘贴导入", fg, line) {
                val cm = act.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val text = cm.primaryClip?.getItemAt(0)?.coerceToText(act)?.toString().orEmpty()
                val r = MwSkin.importCodeEx(text)
                val t = r.theme
                if (t == null) {
                    toast("导入失败：" + r.reason)
                } else {
                    theme = t
                    toast("已载入，点保存生效")
                }
            }
            SmallButton("图片导入", fg, line) {
                (act as? SkinActivity)?.pickImage { uri ->
                    (act as? SkinActivity)?.importQr(uri) { t, why ->
                        if (t == null) {
                            toast("导入失败：" + why)
                        } else {
                            theme = t
                            toast("已载入，点保存生效")
                        }
                    }
                }
            }
        }

        if (showQr) {
            val bmp = qrBitmap
            Dialog(onDismissRequest = { showQr = false }) {
                Column(
                        Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (com.mineways.ui.MwTokens.onColorFor(Color(theme.bg)) == Color.Black) Color(0xFFFFFFFF) else Color(0xFF121212))
                                .border(1.dp, line, RoundedCornerShape(18.dp))
                                .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("主题二维码", color = fg, fontSize = 15.sp,
                            fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    if (bmp != null) {
                        Image(bitmap = bmp.asImageBitmap(), contentDescription = "主题二维码",
                                modifier = Modifier.size(232.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White))
                    } else {
                        Text("生成失败，请改用「复制码」",
                                color = Color(0xFFE07B7B), fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("对方用「图片导入」选这张图即可套用同一套配色",
                            color = sub, fontSize = 11.sp)
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallButton("分享图片", fg, line) {
                            (act as? SkinActivity)?.shareQr(bmp)
                        }
                        SmallButton("保存相册", fg, line) {
                            (act as? SkinActivity)?.saveQr(bmp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    SmallButton("关闭", fg, line) { showQr = false }
                }
            }
        }

        // 新年主题只在节日窗口（12-31 ~ 01-07）由系统自动接管。
        // 窗口外不提供任何「预览/强制切换」入口，避免非节日时间看到半成品节日皮肤。
        if (festivalOn) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallButton("回到我的主题", fg, line) {
                    // 优先还原节日开始前快照；没有快照才保存当前编辑值。
                    if (!MwSkin.restoreFestivalSnapshot(act)) {
                        MwSkin.save(act, theme)
                    }
                    try {
                        com.mineways.newyear.FestivalTheme.forceDefault(act)
                        com.mineways.ui.MwFestival.bump()
                    } catch (t: Throwable) {
                    }
                    toast("已回到你的自定义主题（窗口结束后会自动恢复）")
                    act.finish()
                }
            }
        }

        Spacer(Modifier.height(40.dp))
    }
    }
}

/** 主题里 grad_angle 与 accent2 的真渐变，给「强调二色」下面那条预览条用。 */
@Composable
private fun accentBrushPreview(theme: MwTheme): androidx.compose.ui.graphics.Brush {
    val a = Math.toRadians(theme.gradAngle.toDouble())
    val dx = (Math.cos(a) * 0.5f).toFloat()
    val dy = (Math.sin(a) * 0.5f).toFloat()
    return androidx.compose.ui.graphics.Brush.linearGradient(
            colors = listOf(Color(theme.accent), Color(theme.accent2)),
            start = androidx.compose.ui.geometry.Offset(0.5f - dx, 0.5f - dy),
            end = androidx.compose.ui.geometry.Offset(0.5f + dx, 0.5f + dy))
}

/**
 * 照片 / 本地图两档共用的参数组。
 *
 * <p>压暗、模糊、填充、视差这四项只对"有图"的背景生效；
 * 纯色和渐变档不该看到它们（看到了也不知道跟自己有没有关系）。
 */
@Composable
private fun PhotoParams(
        theme: MwTheme,
        fg: Color,
        line: Color,
        onDim: (Int) -> Unit,
        onBlur: (Int) -> Unit,
        onFit: (String) -> Unit,
        onParallax: (Boolean) -> Unit,
) {
    val fac = MwSkin.factory()
    SliderRow("背景压暗 ${theme.bgDim}%", theme.bgDim.toFloat(), 0f, 80f,
            reset = { onDim(fac.bgDim) }) { onDim(it.toInt()) }
    SliderRow("背景模糊 ${theme.bgBlur}dp", theme.bgBlur.toFloat(), 0f, 24f,
            reset = { onBlur(fac.bgBlur) }) { onBlur(it.toInt()) }
    Text("填充方式", color = LocalSkinInk.current.copy(alpha = 0.45f), fontSize = 10.5.sp,
            modifier = Modifier.padding(top = 10.dp))
    Chips(listOf("crop" to "铺满裁切", "fit" to "完整显示", "stretch" to "拉伸铺满"),
            theme.bgFit, fg, line,
            reset = { onFit(fac.bgFit) }) { onFit(it) }
    SwitchRow("陀螺仪视差", theme.bgParallax,
            reset = { onParallax(fac.bgParallax) }) { onParallax(it) }
}

/**
 * 任意颜色选择器：点色块展开，HSV 三滑块 + 十六进制显示。
 *
 * <p>原来的 ColorRow 只有七个预设色，选不出"我要的那一支蓝"。
 * 背景色是整屏面积最大的颜色，必须能精确调。
 * HSV 而不是 RGB：调色相时饱和度和明度不会被带跑。
 */
@Composable
private fun HsvColorRow(label: String, color: Int, onPick: (Int) -> Unit) {
    // 背景档位不挂预设色块：整屏面积最大的颜色，预设只会诱导所有人用同一支。
    ColorField(label, color, LocalSkinInk.current.copy(alpha = 0.72f), emptyList(), null, onPick)
}

/** 「字间距 +0.3sp」这种人话，比裸数字好读。 */
private fun letterText(v: Int): String {
    val f = v / 10f
    return if (f >= 0f) String.format(java.util.Locale.US, "+%.1fsp", f)
    else String.format(java.util.Locale.US, "%.1fsp", f)
}

@Composable
private fun Label(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.Medium,
            modifier = modifier)
    Spacer(Modifier.height(8.dp))
}

/**
 * 长按标签 = 该项恢复出厂值。
 *
 * <p>为什么挂在标签上而不是整行：滑块本身要拖、开关本身要点，
 * 整行挂长按会把这两种手势吃掉。标签是唯一的"无手势区"，放这里不会打架。
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun longPressReset(reset: (() -> Unit)?): Modifier =
        if (reset == null) {
            Modifier
        } else {
            Modifier.combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                    onLongClick = reset)
        }

@Composable
private fun SliderRow(label: String, value: Float, from: Float, to: Float,
        reset: (() -> Unit)? = null, onChange: (Float) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = LocalSkinInk.current.copy(alpha = 0.72f), fontSize = 12.sp,
                modifier = Modifier.width(118.dp).then(longPressReset(reset)))
        Slider(value = value, onValueChange = onChange, valueRange = from..to,
                modifier = Modifier.weight(1f))
    }
}

@Composable
private fun SwitchRow(label: String, on: Boolean,
        reset: (() -> Unit)? = null, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = LocalSkinInk.current.copy(alpha = 0.72f), fontSize = 13.sp,
                modifier = Modifier.weight(1f).then(longPressReset(reset)))
        Switch(checked = on, onCheckedChange = onChange)
    }
}

@Composable
private fun Chips(items: List<Pair<String, String>>, selected: String,
        fg: Color, line: Color, reset: (() -> Unit)? = null, onPick: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
        for ((id, name) in items) {
            val on = id == selected
            Text(name, color = if (on) com.mineways.ui.MwTokens.onColorFor(fg) else fg, fontSize = 12.sp,
                    modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (on) fg else LocalSkinInk.current.copy(alpha = 0.05f))
                            .border(1.dp, if (on) fg else line, RoundedCornerShape(10.dp))
                            .clickable { onPick(id) }
                            .padding(horizontal = 12.dp, vertical = 7.dp))
        }
        // 一排 chip 没有"标签"可以长按，所以补一个显式的复位按钮（只有这一项可恢复时才出现）
        if (reset != null) {
            Text("↺", color = LocalSkinInk.current.copy(alpha = 0.5f), fontSize = 12.sp,
                    modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, line, RoundedCornerShape(10.dp))
                            .clickable(onClick = reset)
                            .padding(horizontal = 8.dp, vertical = 7.dp))
        }
    }
}

/**
 * 页签强调色一行：色块 + 名称 + 关闭。
 *
 * <p>0 表示「跟随主强调色」，所以不能直接用 ColorRow（那会把 0 显示成黑色）。
 * 关闭时色块画成虚线感（低透明度 + 主强调色描边），一眼能看出是"没设"。
 */
@Composable
private fun TabAccentRow(label: String, value: Int, sub: Color, fallback: Int,
        reset: (() -> Unit)? = null, onPick: (Int) -> Unit) {
    var hsv by remember(value) {
        mutableStateOf(
                if (value == 0) {
                    floatArrayOf(0f, 0f, 1f)
                } else {
                    FloatArray(3).also { android.graphics.Color.colorToHSV(value, it) }
                })
    }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = LocalSkinInk.current.copy(alpha = 0.72f), fontSize = 12.sp,
                modifier = Modifier.width(72.dp).then(longPressReset(reset)))
        Box(Modifier.size(30.dp).clip(RoundedCornerShape(15.dp))
                .background(if (value == 0) LocalSkinInk.current.copy(alpha = 0.06f) else Color(value))
                .border(if (value == 0) 1.dp else 2.dp,
                        if (value == 0) LocalSkinInk.current.copy(alpha = 0.22f) else LocalSkinInk.current,
                        RoundedCornerShape(15.dp)))
        Spacer(Modifier.width(10.dp))
        Slider(value = hsv[0], onValueChange = {
            hsv = floatArrayOf(it, hsv[1], hsv[2])
            onPick(android.graphics.Color.HSVToColor(floatArrayOf(it, hsv[1], hsv[2])))
        }, valueRange = 0f..360f, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(if (value == 0) "跟随" else "改",
                color = if (value == 0) LocalSkinInk.current.copy(alpha = 0.42f) else Color(fallback),
                fontSize = 11.sp,
                modifier = Modifier.clickable { reset?.invoke() })
    }
}

/** 全站通用的预设色：白 / 灰 / 蓝 / 橙 / 紫 / 绿 / 红 / 米 / 黑。 */
private val MwPresetColors = listOf(
        0xFFFFFFFF.toInt(), 0xFFE8E8E8.toInt(), 0xFF9AA0AE.toInt(),
        0xFF4FA8FF.toInt(), 0xFFD9603A.toInt(), 0xFF9B7BFF.toInt(),
        0xFF6FBF8B.toInt(), 0xFFE07B7B.toInt(), 0xFFE8DCC8.toInt(),
        0xFF000000.toInt())

/**
 * 颜色控件（全站唯一一套）。
 *
 * <p>以前这里只有七个预设色块 —— 选不出"我要的那一支蓝"。现在三层：
 * 预设色块（快选）、HSV 三滑块（连续调）、十六进制手输（精确值，从设计稿抄）。
 * 三层都写同一个 ARGB，alpha 沿用原值（surface/hairline 这类半透明色不会被洗成不透明）。
 *
 * <p>[presets] 传空表就只留 HSV 与 hex（背景那几档用，颜色太花反而干扰）。
 */
@Composable
private fun ColorField(label: String, value: Int, labelColor: Color,
        presets: List<Int>, reset: (() -> Unit)? = null, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val rgb = value and 0xFFFFFF
    val alpha = if ((value ushr 24) == 0) 0xFF else (value ushr 24)
    val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(value, it) }
    var hex by remember(value) {
        mutableStateOf(String.format(java.util.Locale.US, "%06X", rgb))
    }
    fun emit(h: Float = hsv[0], s: Float = hsv[1], v: Float = hsv[2]) {
        onPick((alpha shl 24) or
                (android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)) and 0xFFFFFF))
    }
    Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = labelColor, fontSize = 11.sp,
                    modifier = Modifier.width(64.dp).then(longPressReset(reset)))
            Box(Modifier.size(26.dp).clip(RoundedCornerShape(13.dp))
                    .background(Color(value))
                    .border(1.dp, LocalSkinInk.current.copy(alpha = 0.35f), RoundedCornerShape(13.dp))
                    .clickable { open = !open })
            Spacer(Modifier.width(8.dp))
            if (presets.isNotEmpty()) {
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                    for (c in presets) {
                        val on = (c and 0xFFFFFF) == rgb
                        Box(Modifier.size(22.dp).clip(RoundedCornerShape(11.dp))
                                .background(Color(c))
                                .border(if (on) 2.dp else 1.dp,
                                        if (on) LocalSkinInk.current else LocalSkinInk.current.copy(alpha = 0.22f),
                                        RoundedCornerShape(11.dp))
                                .clickable { onPick(c) })
                    }
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
            Text(if (open) "收起" else "自定义",
                    color = LocalSkinInk.current.copy(alpha = 0.55f), fontSize = 11.sp,
                    modifier = Modifier.clickable { open = !open }.padding(start = 8.dp))
        }
        if (open) {
            SliderRow("色相 ${hsv[0].toInt()}°", hsv[0], 0f, 360f) { emit(h = it) }
            SliderRow("饱和度 ${(hsv[1] * 100).toInt()}%", hsv[1], 0f, 1f) { emit(s = it) }
            SliderRow("明度 ${(hsv[2] * 100).toInt()}%", hsv[2], 0f, 1f) { emit(v = it) }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                Text("十六进制", color = LocalSkinInk.current.copy(alpha = 0.72f), fontSize = 12.sp,
                        modifier = Modifier.width(118.dp))
                androidx.compose.foundation.text.BasicTextField(
                        value = hex,
                        onValueChange = { t ->
                            hex = t.filter { ch -> ch.isLetterOrDigit() }.take(6).uppercase()
                            if (hex.length == 6) {
                                hex.toLongOrNull(16)?.let {
                                    onPick((alpha shl 24) or (it.toInt() and 0xFFFFFF))
                                }
                            }
                        },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(
                                color = LocalSkinInk.current, fontSize = 13.sp),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(LocalSkinInk.current),
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                                .background(LocalSkinInk.current.copy(alpha = 0.06f))
                                .border(1.dp, LocalSkinInk.current.copy(alpha = 0.18f),
                                        RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp))
                if (reset != null) {
                    Spacer(Modifier.width(8.dp))
                    Text("↺", color = LocalSkinInk.current.copy(alpha = 0.5f), fontSize = 12.sp,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, LocalSkinInk.current.copy(alpha = 0.2f),
                                            RoundedCornerShape(10.dp))
                                    .clickable(onClick = reset)
                                    .padding(horizontal = 8.dp, vertical = 7.dp))
                }
            }
        }
    }
}

@Composable
private fun ColorRow(label: String, value: Int, sub: Color,
        reset: (() -> Unit)? = null, onPick: (Int) -> Unit) {
    ColorField(label, value, sub, MwPresetColors, reset, onPick)
}

/** 单行文本输入（搜索占位文案这类短字符串）：没有花哨行内样式，和周围滑块同一套底色。 */
@Composable
private fun TextInputRow(label: String, value: String, onChange: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Text(label, color = LocalSkinInk.current.copy(alpha = 0.62f), fontSize = 11.sp)
        androidx.compose.foundation.text.BasicTextField(
                value = value,
                onValueChange = { onChange(it.take(24)) },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(
                        color = LocalSkinInk.current, fontSize = 13.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(LocalSkinInk.current),
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(LocalSkinInk.current.copy(alpha = 0.06f))
                        .border(1.dp, LocalSkinInk.current.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun SmallButton(text: String, fg: Color, line: Color, onClick: () -> Unit) {
    Text(text, color = fg, fontSize = 12.sp,
            modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(LocalSkinInk.current.copy(alpha = 0.05f))
                    .border(1.dp, line, RoundedCornerShape(10.dp))
                    .clickable(onClick = onClick)
                    .padding(horizontal = 12.dp, vertical = 9.dp))
}

/** 取 ARGB 的 alpha 百分比，给「卡片表面 / 分隔线」两个半透明滑块用。 */
private fun familyLabel(id: String): String = when (id) {
    "serif" -> "衬线"
    "mono" -> "等宽"
    "cursive" -> "手写"
    else -> "无衬线"
}

private fun alphaOf(color: Int): Int = ((color ushr 24) and 0xFF) * 100 / 255

private fun withAlpha(rgb: Int, percent: Int): Int {
    val a = (percent.coerceIn(0, 100) * 255 / 100) and 0xFF
    return (a shl 24) or (rgb and 0xFFFFFF)
}

/** 从 content:// 里取真实文件名（含扩展名），决定是不是 ttf/otf/ttc。 */
private fun queryDisplayName(act: Activity, uri: Uri): String {
    try {
        act.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) {
                        val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (i >= 0) {
                            val n = c.getString(i)
                            if (!n.isNullOrBlank()) {
                                return n
                            }
                        }
                    }
                }
    } catch (t: Throwable) {
    }
    return uri.lastPathSegment ?: ""
}

@Composable
private fun Preview(theme: MwTheme) {
    // 面板内边距走主题（panelPad），间距也按 density 缩放 —— 预览要能反映这两支滑块
    val pad = (theme.panelPad * theme.spacing / 100f).dp
    val track = (theme.letterScale / 10f).sp
    val lh = (16f * theme.lineScale / 100f).sp
    Column(Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(theme.radius.dp))
            .background(Color(theme.surface))
            .border(1.dp, Color(theme.hairline), RoundedCornerShape(theme.radius.dp))
            .padding(pad)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp))
                    .background(accentBrushPreview(theme)))
            Spacer(Modifier.width(10.dp))
            Column {
                Text("预览", color = Color(theme.textPrimary), fontSize = 13.sp,
                        fontWeight = FontWeight.Medium, letterSpacing = track, lineHeight = lh)
                Text("强调色 · 圆角 · 间距 · 文字层级 · 语义色",
                        color = Color(theme.textSecondary), fontSize = 11.sp,
                        letterSpacing = track)
            }
        }
        Spacer(Modifier.height(10.dp))
        // 强调渐变条：角度与第二色改完，这一条立刻变
        Box(Modifier.fillMaxWidth().height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(accentBrushPreview(theme)))
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(theme.hairline)))
        Spacer(Modifier.height(10.dp))
        // 语义色三颗点：免费 / 白名单 / 限制，改完立刻能看出配得搭不搭
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically) {
            for (c in listOf(theme.okFree, theme.paidBlue, theme.limitAmber)) {
                Box(Modifier.size(9.dp).clip(RoundedCornerShape(5.dp))
                        .background(Color(c)))
            }
            Spacer(Modifier.width(4.dp))
            Text("免费 / 白名单 / 限制", color = Color(theme.textTertiary), fontSize = 10.sp)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (t in listOf("列表", "双列", "紧凑")) {
                Text(t, color = Color(theme.textTertiary), fontSize = 10.sp,
                        letterSpacing = track,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                .background(Color(theme.surface))
                                .border(1.dp, Color(theme.hairline), RoundedCornerShape(8.dp))
                                .padding(horizontal = 9.dp, vertical = 5.dp))
            }
        }
    }
}

/**
 * 设置页的「插件设置」区块：把已启用插件登记的项目渲染成开关 / 选项 / 输入框 / 按钮。
 * 每一项的改动立刻写入 PluginSettings（SharedPreferences），插件通过 AFF.getSetting 读到。
 */
@Composable
private fun PluginSettingsSection(act: Activity, fg: Color, sub: Color, line: Color,
        toast: (String) -> Unit) {
    var plugTick by remember { mutableStateOf(0) }
    val plugItems = remember(plugTick) {
        com.mineways.plugin.PluginSettings.items(act).map { o ->
            val opts = ArrayList<Pair<String, String>>()
            try {
                val arr = org.json.JSONArray(com.mineways.plugin.PluginSettings.optionsJson(o))
                for (i in 0 until arr.length()) {
                    val x = arr.optJSONObject(i) ?: continue
                    val v = x.optString("value", "")
                    opts.add(v to x.optString("label", v))
                }
            } catch (t: Throwable) {
            }
            PluginSettingRow(
                    pluginId = o.optString("pluginId", ""),
                    pluginName = o.optString("pluginName", ""),
                    key = o.optString("key", ""),
                    title = o.optString("title", o.optString("key", "")),
                    desc = o.optString("desc", ""),
                    type = o.optString("type", "switch"),
                    value = o.optString("value", ""),
                    options = opts,
                    service = o.optString("service", ""))
        }
    }
    val plugEntries = remember(plugTick) {
        com.mineways.plugin.PluginExt.entries(act, "slot:settings.extra")
    }
    Label("插件设置", sub)
    for (it in plugItems) {
        val owner = if (it.pluginName.isNotEmpty() && it.pluginName != it.pluginId)
            it.title + "  ·  " + it.pluginName else it.title
        when (it.type) {
            "switch" -> {
                SwitchRow(owner, it.value.equals("true", true) || it.value == "1") { on ->
                    com.mineways.plugin.PluginSettings.set(act, it.pluginId, it.key,
                            if (on) "true" else "false")
                    plugTick++
                }
            }
            "choice" -> {
                Text(owner, color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp,
                        modifier = Modifier.padding(top = 12.dp))
                Spacer(Modifier.height(6.dp))
                Chips(it.options, it.value, fg, line) { v ->
                    com.mineways.plugin.PluginSettings.set(act, it.pluginId, it.key, v)
                    plugTick++
                }
            }
            "text" -> {
                TextInputRow(owner, it.value) { v ->
                    com.mineways.plugin.PluginSettings.set(act, it.pluginId, it.key, v)
                }
            }
            "button" -> {
                Row(Modifier.fillMaxWidth().padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                    Text(owner, color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp,
                            modifier = Modifier.weight(1f))
                    SmallButton("执行", fg, line) {
                        val r = com.mineways.plugin.PluginServices.call(act, it.service, "")
                        toast(r)
                    }
                }
            }
            else -> {
                Text(owner, color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp,
                        modifier = Modifier.padding(top = 10.dp))
            }
        }
        if (it.desc.isNotEmpty()) {
            Text(it.desc, color = Color.White.copy(alpha = 0.42f), fontSize = 10.5.sp,
                    modifier = Modifier.padding(top = 3.dp))
        }
    }
    for (e in plugEntries) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
            Text(if (e.title.isNullOrEmpty()) e.id else e.title,
                    color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp,
                    modifier = Modifier.weight(1f))
            SmallButton("打开", fg, line) {
                try {
                    if (!e.url.isNullOrEmpty()) {
                        act.startActivity(android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(e.url)))
                    } else if (e.action != null && e.action.startsWith("service:")) {
                        toast(com.mineways.plugin.PluginServices.call(act,
                                e.action.substring(8), ""))
                    }
                } catch (t: Throwable) {
                    toast("无法打开：" + t)
                }
            }
        }
    }
    Text("以上项目由已启用插件提供；插件停用或被云端下架时自动消失",
            color = Color.White.copy(alpha = 0.42f), fontSize = 10.5.sp,
            modifier = Modifier.padding(top = 6.dp))
}
