package com.mineways.ui.skin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * 本地背景图：导入、列出、删除、解码。
 *
 * <p>只收 jpg / jpeg / png / webp；文件落在 files/skin/background/，
 * 主题里只存文件名（[MwTheme.bgImage]）。解码按「文件名 + 修改时间」缓存，
 * 并按目标像素上限做 inSampleSize 降采样 —— 直接 decode 一张 8000×6000 的
 * 相册原图会把低端机堆直接打死。
 *
 * <p>最多保留 6 张：超了按修改时间删最旧的（不删当前正在用的那张）。
 */
object MwBackground {

    private const val DIR = "skin/background"
    private const val MAX_BYTES = 30L * 1024 * 1024
    private const val MAX_KEEP = 6
    private val EXTS = setOf("jpg", "jpeg", "png", "webp")

    private data class CacheKey(val name: String, val modified: Long)
    private val cache = ConcurrentHashMap<CacheKey, Bitmap>()

    fun dir(ctx: Context): File = File(ctx.filesDir, DIR).apply { mkdirs() }

    fun list(ctx: Context): List<File> =
            dir(ctx).listFiles()
                    ?.filter { it.isFile && it.length() > 0 && ext(it.name) in EXTS }
                    ?.sortedByDescending { it.lastModified() }
                    ?: emptyList()

    fun exists(ctx: Context, name: String): Boolean {
        if (name.isEmpty() || name.contains('/') || name.contains('\\')) {
            return false
        }
        val f = File(dir(ctx), name)
        return f.isFile && f.length() > 0
    }

    fun safeName(raw: String?): String {
        val s = raw?.trim() ?: return ""
        if (s.isEmpty() || s.contains("..") || s.contains('/') || s.contains('\\')) {
            return ""
        }
        return s.take(80)
    }

    /**
     * 导入相册图。
     *
     * @return 落盘后的文件名；格式不支持 / 超 30MB / 不是真图片 / 读写失败都返回 null。
     */
    fun import(ctx: Context, open: () -> java.io.InputStream?, displayName: String): String? {
        val e = ext(displayName)
        if (e !in EXTS) {
            return null
        }
        return try {
            val target = File(dir(ctx), "bg_" + System.currentTimeMillis() + "." + e)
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
                            throw java.io.IOException("too large")
                        }
                        out.write(buf, 0, n)
                    }
                    out.flush()
                }
            } ?: return null

            // 验真：只读边界，不解码整张图
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(target.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                target.delete()
                return null
            }
            trim(ctx, keepName = target.name)
            target.name
        } catch (t: Throwable) {
            null
        }
    }

    /** 最多留 MAX_KEEP 张，删最旧的，但绝不删当前选中的那张。 */
    private fun trim(ctx: Context, keepName: String) {
        val all = list(ctx).sortedBy { it.lastModified() }
        var excess = all.size - MAX_KEEP
        for (f in all) {
            if (excess <= 0) {
                break
            }
            if (f.name == keepName) {
                continue
            }
            f.delete()
            cache.keys.removeAll { it.name == f.name }
            excess--
        }
    }

    fun delete(ctx: Context, name: String): Boolean {
        if (!exists(ctx, name)) {
            return false
        }
        val f = File(dir(ctx), name)
        cache.keys.removeAll { it.name == name }
        return f.delete()
    }

    /** 解码一张背景图；maxPx 是长边像素上限（一般传 2560）。 */
    fun bitmap(ctx: Context, name: String, maxPx: Int = 2560): Bitmap? {
        if (!exists(ctx, name)) {
            return null
        }
        val f = File(dir(ctx), name)
        val key = CacheKey(name, f.lastModified())
        cache[key]?.let { return it }

        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.absolutePath, bounds)
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            var sample = 1
            while (longest / sample / 2 >= maxPx) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = BitmapFactory.decodeFile(f.absolutePath, opts) ?: return null
            cache[key] = bmp
            // 只留最近几张，避免缓存住的 Bitmap 把内存吃光
            if (cache.size > 8) {
                cache.keys.take(cache.size - 8).forEach { cache.remove(it) }
            }
            bmp
        } catch (t: Throwable) {
            null
        }
    }

    private fun ext(name: String): String =
            name.substringAfterLast('.', "").lowercase()
}
