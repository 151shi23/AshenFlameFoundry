package com.mineways.ui.skin

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.MultiFormatWriter
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * 主题二维码：分享时把 `MWSKIN1-…` 主题码画成图片，导入时再从图片里读回来。
 *
 * <p>只用 zxing core（纯 Java），不申请相机权限、不联网 —— 二维码是「给别人看的图片」，
 * 对方存图后从相册选，识别全在本机完成。
 *
 * <p>识别做了三档兜底：先原图，再缩到 55%；失败就 90/180/270 度转一遍；再失败试反色。
 * 截图、翻拍、深色底白码这类非标准来源都能认出来。
 */
object MwThemeQr {

    /** 解码前先把图缩到这条边以内，避免 4000×3000 直接开 int 数组把内存打爆。 */
    private const val MAX_EDGE = 1400

    /** 主题码 → 二维码。白底黑块是刻意的：扫码器只认对比度，不跟应用主题色走。 */
    fun encode(text: String, sizePx: Int = 720): Bitmap? {
        return try {
            val hints = HashMap<EncodeHintType, Any>()
            hints[EncodeHintType.CHARACTER_SET] = "UTF-8"
            hints[EncodeHintType.ERROR_CORRECTION] = ErrorCorrectionLevel.M
            hints[EncodeHintType.MARGIN] = 2
            val m = MultiFormatWriter().encode(text, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val px = IntArray(m.width * m.height)
            for (y in 0 until m.height) {
                val row = y * m.width
                for (x in 0 until m.width) {
                    px[row + x] = if (m.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(px, m.width, m.height, Bitmap.Config.ARGB_8888)
        } catch (t: Throwable) {
            null
        }
    }

    /** 图片 → 二维码文本；认不出来返回 null。 */
    fun decode(source: Bitmap): String? {
        val base = shrink(source, MAX_EDGE)
        try {
            for (rot in intArrayOf(0, 90, 180, 270)) {
                val rotated = if (rot == 0) base else rotate(base, rot) ?: continue
                try {
                    for (scale in floatArrayOf(1f, 0.55f)) {
                        val bmp = if (scale >= 1f) rotated else scale(rotated, scale) ?: continue
                        try {
                            val hit = tryDecode(bmp, false) ?: tryDecode(bmp, true)
                            if (!hit.isNullOrEmpty()) {
                                return hit
                            }
                        } finally {
                            if (bmp !== rotated) {
                                bmp.recycle()
                            }
                        }
                    }
                } finally {
                    if (rotated !== base) {
                        rotated.recycle()
                    }
                }
            }
            return null
        } finally {
            if (base !== source) {
                base.recycle()
            }
        }
    }

    private fun tryDecode(bmp: Bitmap, invert: Boolean): String? {
        val w = bmp.width
        val h = bmp.height
        if (w <= 0 || h <= 0) {
            return null
        }
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        if (invert) {
            for (i in px.indices) {
                px[i] = px[i] xor 0x00FFFFFF
            }
        }
        val reader = MultiFormatReader()
        return try {
            val hints = HashMap<DecodeHintType, Any>()
            hints[DecodeHintType.POSSIBLE_FORMATS] = listOf(BarcodeFormat.QR_CODE)
            hints[DecodeHintType.TRY_HARDER] = true
            hints[DecodeHintType.CHARACTER_SET] = "UTF-8"
            reader.setHints(hints)
            reader.decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(w, h, px)))).text
        } catch (t: Throwable) {
            null
        } finally {
            reader.reset()
        }
    }

    private fun shrink(src: Bitmap, maxEdge: Int): Bitmap {
        val edge = maxOf(src.width, src.height)
        if (edge <= maxEdge) {
            return src
        }
        return scale(src, maxEdge.toFloat() / edge) ?: src
    }

    private fun scale(src: Bitmap, k: Float): Bitmap? {
        return try {
            val w = maxOf(1, (src.width * k).toInt())
            val h = maxOf(1, (src.height * k).toInt())
            Bitmap.createScaledBitmap(src, w, h, true)
        } catch (t: Throwable) {
            null
        }
    }

    private fun rotate(src: Bitmap, deg: Int): Bitmap? {
        return try {
            val m = Matrix().apply { postRotate(deg.toFloat()) }
            Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
        } catch (t: Throwable) {
            null
        }
    }
}
