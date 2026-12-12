package com.mineways.ui.snow

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Nakaya 枝状雪花分形生成器 —— 精算 SDF 晶体（六主枝 + 分级侧枝 + 三级分支 + 端帽 + 中心六边形盘 + 冰晶噪声边缘）
 * 三种形态：0=枝状 dendrite / 1=薄板 plate / 2=针状 needle（Nakaya 图温湿形态域）
 * 仅供个人研究与测试使用，禁止商用与再分发。
 */
object CrystalFactory {

    private class Seg(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val w0: Float, val w1: Float)

    /** 生成一张晶体贴图（size×size ARGB） */
    fun make(size: Int, seed: Int, morph: Int): Bitmap {
        val rnd = Random(seed)
        val c = size / 2f
        val rMax = size * 0.47f
        val segs = mutableListOf<Seg>()
        val hexes = mutableListOf<FloatArray>()  // cx, cy, r
        val rot0 = rnd.nextFloat() * (Math.PI.toFloat() / 6f)
        val coreR = if (morph == 2) size * 0.031f else size * 0.062f

        for (k in 0 until 6) {
            val th = k * (Math.PI.toFloat() / 3f) + rot0
            val dx = cos(th); val dy = sin(th)
            val R = rMax * (0.93f + rnd.nextFloat() * 0.07f)
            val mainW0 = size * (if (morph == 0) 0.033f else (if (morph == 1) 0.047f else 0.016f))
            segs.add(Seg(dx * size * 0.047f, dy * size * 0.047f, dx * R, dy * R, mainW0, size * 0.008f))
            when (morph) {
                0 -> {
                    val sideW = size * 0.013f
                    val triW = size * 0.007f
                    for ((tt, tl) in listOf(0.30f to 0.36f, 0.45f to 0.32f, 0.58f to 0.28f, 0.70f to 0.23f, 0.80f to 0.17f, 0.89f to 0.11f)) {
                        if (rnd.nextFloat() < 0.85f) {
                            val r0 = size * 0.047f + (R - size * 0.047f) * tt
                            val L = (R - size * 0.047f) * tl * (0.7f + rnd.nextFloat() * 0.6f)
                            for (sgn in intArrayOf(-1, 1)) {
                                val sth = th + sgn * (Math.PI.toFloat() / 3f)
                                val sx = cos(sth); val sy = sin(sth)
                                val bx = dx * r0; val by = dy * r0
                                segs.add(Seg(bx, by, bx + sx * L, by + sy * L, sideW, size * 0.0035f))
                                if (rnd.nextFloat() < 0.45f) {
                                    val mx = bx + sx * L * 0.55f; val my = by + sy * L * 0.55f
                                    for (sgn2 in intArrayOf(-1, 1)) {
                                        val t3 = sth + sgn2 * (Math.PI.toFloat() / 2.7f)
                                        val L3 = L * 0.4f
                                        segs.add(Seg(mx, my, mx + cos(t3) * L3, my + sin(t3) * L3, triW, size * 0.0023f))
                                    }
                                }
                            }
                        }
                    }
                    for (sgn in intArrayOf(-1, 1)) {
                        val sth = th + sgn * 0.42f
                        segs.add(Seg(dx * (R - size * 0.039f), dy * (R - size * 0.039f), dx * R + cos(sth) * size * 0.035f, dy * R + sin(sth) * size * 0.035f, size * 0.010f, size * 0.0035f))
                    }
                }
                1 -> {
                    for (tt in floatArrayOf(0.26f, 0.42f, 0.57f, 0.71f, 0.84f)) {
                        if (rnd.nextFloat() < 0.75f) {
                            val r0 = size * 0.047f + (R - size * 0.047f) * tt
                            hexes.add(floatArrayOf(dx * r0, dy * r0, (R - size * 0.047f) * 0.15f * (1f - tt * 0.25f)))
                        }
                    }
                }
                else -> {
                    for (tt in floatArrayOf(0.35f, 0.55f, 0.72f, 0.86f)) {
                        if (rnd.nextFloat() < 0.45f) {
                            val r0 = size * 0.047f + (R - size * 0.047f) * tt
                            for (sgn in intArrayOf(-1, 1)) {
                                val sth = th + sgn * (Math.PI.toFloat() / 2.9f)
                                val L = (R - size * 0.047f) * 0.12f
                                segs.add(Seg(dx * r0, dy * r0, dx * r0 + cos(sth) * L, dy * r0 + sin(sth) * L, size * 0.006f, size * 0.002f))
                            }
                        }
                    }
                }
            }
        }
        hexes.add(floatArrayOf(0f, 0f, coreR))

        val px = IntArray(size * size)
        val noiseK = (size * 83492791) ushr 3
        for (y in 0 until size) {
            for (x in 0 until size) {
                val fx = x + 0.5f - c
                val fy = y + 0.5f - c
                var best = -1e9f
                for (s in segs) {
                    // bbox 快筛
                    if (fx < min(s.x0, s.x1) - s.w0 - 2f || fx > max(s.x0, s.x1) + s.w0 + 2f) continue
                    if (fy < min(s.y0, s.y1) - s.w0 - 2f || fy > max(s.y0, s.y1) + s.w0 + 2f) continue
                    val vx = s.x1 - s.x0; val vy = s.y1 - s.y0
                    val l2 = vx * vx + vy * vy
                    if (l2 < 1e-6f) continue
                    var t = ((fx - s.x0) * vx + (fy - s.y0) * vy) / l2
                    t = t.coerceIn(0f, 1f)
                    val d = hypot(fx - (s.x0 + t * vx), fy - (s.y0 + t * vy))
                    val w = s.w0 + (s.w1 - s.w0) * t
                    if (w - d > best) best = w - d
                }
                for (h in hexes) {
                    val hdx = fx - h[0]; val hdy = fy - h[1]
                    val d = hypot(hdx, hdy)
                    if (d < h[2] * 1.3f && h[2] - d > best * 0f) {
                        var ang = atan2(hdy, hdx) % (Math.PI.toFloat() / 3f)
                        if (ang < 0) ang += (Math.PI.toFloat() / 3f)
                        ang = min(ang, (Math.PI.toFloat() / 3f) - ang)
                        val v = h[2] - d * cos((Math.PI.toFloat() / 6f) - ang)
                        if (v > best) best = v
                    }
                }
                // 冰晶噪声边缘
                val n = (((x * 73856093) xor (y * 19349663) xor noiseK) and 0xffff) / 32768f - 1f
                best += n * size * 0.0027f
                val al = ((best + size * 0.008f) / (size * 0.016f)).coerceIn(0f, 1f)
                val a = (255 * Math.pow(al.toDouble(), 0.7)).toInt().coerceIn(0, 255)
                px[y * size + x] = Color.argb(a, 255, 255, 255)
            }
        }
        return Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888)
    }
}
