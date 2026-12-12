package com.mineways.ui.skin

import android.content.Context
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * 自定义字体：导入、列出、删除、加载。
 *
 * <p>只收 ttf / otf / ttc 三种真实字体容器。文件落在 files/skin/fonts/，
 * 主题里只存文件名（[MwTheme.fontFile]），换机/清数据后自动回落到系统字体。
 *
 * <p>加载结果按「文件名 + 修改时间」缓存：换字体不必重启，同一文件不重复解析。
 */
object MwFonts {

    private const val DIR = "skin/fonts"
    private const val MAX_BYTES = 40L * 1024 * 1024
    private val EXTS = setOf("ttf", "otf", "ttc")

    private val cache = ConcurrentHashMap<String, FontFamily>()

    fun dir(ctx: Context): File = File(ctx.filesDir, DIR).apply { mkdirs() }

    /** 已导入的字体文件，按文件名排序。 */
    fun list(ctx: Context): List<File> =
            dir(ctx).listFiles()
                    ?.filter { it.isFile && it.length() > 0 && ext(it.name) in EXTS }
                    ?.sortedBy { it.name.lowercase() }
                    ?: emptyList()

    fun exists(ctx: Context, name: String): Boolean {
        if (name.isEmpty()) {
            return false
        }
        val f = File(dir(ctx), name)
        return f.isFile && f.length() > 0
    }

    /** 去掉路径与非法字符，只留一个安全文件名。 */
    fun safeName(raw: String?): String {
        val s = raw?.trim() ?: return ""
        if (s.isEmpty() || s.contains("..") || s.contains('/') || s.contains('\\')) {
            return ""
        }
        return s.take(80)
    }

    /**
     * 把用户选中的字体复制进来。
     *
     * @return 落盘后的文件名；格式不支持、超过 40MB、读写失败都返回 null。
     */
    fun import(ctx: Context, open: () -> java.io.InputStream?, displayName: String): String? {
        val e = ext(displayName)
        if (e !in EXTS) {
            return null
        }
        return try {
            val target = File(dir(ctx), "font_" + System.currentTimeMillis() + "." + e)
            open()?.use { input ->
                target.outputStream().use { out ->
                    var total = 0L
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) {
                            break
                        }
                        total += n
                        if (total > MAX_BYTES) {
                            out.close()
                            target.delete()
                            return null
                        }
                        out.write(buf, 0, n)
                    }
                }
            } ?: return null
            // 空文件或不是字体：读一遍校验，失败就删掉，别把坏文件留在列表里。
            if (target.length() <= 0 || runCatching { Font(target) }.isFailure) {
                target.delete()
                return null
            }
            target.name
        } catch (t: Throwable) {
            null
        }
    }

    fun delete(ctx: Context, name: String): Boolean {
        val safe = safeName(name)
        if (safe.isEmpty()) {
            return false
        }
        cache.remove(safe)
        return try {
            val f = File(dir(ctx), safe)
            !f.exists() || f.delete()
        } catch (t: Throwable) {
            false
        }
    }

    /** 字体族；文件缺失或解析失败返回 null，调用方回落到系统字体。 */
    fun family(ctx: Context, name: String): FontFamily? {
        val safe = safeName(name)
        if (safe.isEmpty()) {
            return null
        }
        val f = File(dir(ctx), safe)
        if (!f.isFile || f.length() <= 0) {
            cache.remove(safe)
            return null
        }
        val key = safe + "@" + f.lastModified() + ":" + f.length()
        cache[key]?.let { return it }
        return try {
            val family = FontFamily(Font(f))
            cache[key] = family
            family
        } catch (t: Throwable) {
            null
        }
    }

    /** 人类可读的名字：去掉前缀和时间戳，只留扩展名前的部分。 */
    fun displayName(file: File): String {
        val n = file.nameWithoutExtension
        val cut = n.substringAfter("font_", n)
        return cut.ifEmpty { n }
    }

    private fun ext(name: String): String =
            name.substringAfterLast('.', "").lowercase()
}
