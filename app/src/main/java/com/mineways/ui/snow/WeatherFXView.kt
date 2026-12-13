package com.mineways.ui.snow

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * 极致雪花层 —— 三层景深 + 六瓣晶体贴图 + 旋转/湍流风场 + 远景泛光
 *
 * 照抄保留的小米公式：
 *  ▸ particle_snow_frag_shader.glsl：双贴图景深（远景模糊贴图）+ alpha ×0.8
 *  ▸ glow.glsl：三级 bloom 权重 1.0/0.667/0.444（远景雪粒光晕）
 * .zstc 贴图加密 → 六瓣晶体 SDF 程序生成（锥形主枝+斜侧枝+端帽+柔光）
 * 仅供个人研究与测试使用，禁止商用与再分发。
 */
class WeatherFXView(context: Context) : View(context) {

    companion object {
        private const val SNOW_ALPHA_K = 0.8f      // particle_snow_frag_shader.glsl
        private const val BLOOM_DECAY = 0.667f     // glow.glsl
        private const val BLOOM_LEVELS = 3
    }

    private val rnd = Random(0x5E0F)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val crystals = mutableListOf<Bitmap>()   // 近/中景锐利晶体变体
    private var blurFlake: Bitmap? = null            // 远景模糊光斑（snow_image_blur3x3 语义）

    private class Flaky {
        var x = 0f; var y = 0f; var vy = 0f; var size = 0f
        var depth = 0f; var phase = 0f; var spin = 0f; var rot = 0f; var variant = 0
        var swayPhase = 0f; var swayFreq = 2f; var swayAmp = 0f   // 个体摆动
    }

    private val flakes = mutableListOf<Flaky>()
    private var intensity = 1f
    private var wind = 0.35f
    private var windBoost = 0f              // 阵风增强
    private var time = 0f
    private var lastFrameNs = 0L

    private val hitViews = mutableListOf<View>()
    private val hitCache = mutableListOf<Triple<View, Float, Float>>()
    /** Compose 侧的落雪面（控件没有真实 View 时用矩形近似）。 */
    private val hitRects = mutableListOf<RectF>()
    /** 主题开关：false 时停掉帧循环（省电、也避免不可见时白跑）。 */
    private var running = true
    /** 泛光强度系数（主题 snow_bloom）。 */
    private var bloomK = 1f

    /** 雪粒落到控件/地面的回调 → 高度场雪堆接手 */
    var snowSink: ((Float, Float, Float) -> Unit)? = null

    /** 雪面查询（x → 堆面 y）：雪粒落到真实雪面才消失 */
    var surfaceQuery: ((Float) -> Float)? = null

    /** 阵风：雪花横向加速（配合雪堆吹蚀） */
    fun setWindBoost(w: Float) { windBoost = w }

    init {
        blurFlake = makeRadialBitmap(96, 0.7f)
        /*
         * 晶体贴图必须后台生成。
         *
         * 每张 96×96 要跑 9216 像素 × 约 20 段 SDF，六张就是一百多万次浮点运算 ——
         * 放在 init 里等于首页第一次进新年主题时卡 200ms 以上（用户看到的是"点进去顿一下"）。
         * 先塞一张廉价的光斑占位，真实晶体生成完再替换并 invalidate；
         * 这段时间雪花照常落，只是近景晶体暂时是圆点。
         */
        crystals.add(makeRadialBitmap(64, 0.9f))
        Thread({
            val list = ArrayList<Bitmap>(5)
            // Nakaya 三形态精算晶体（枝状×2 / 薄板 / 针状）
            list.add(CrystalFactory.make(96, 7, 0))
            list.add(CrystalFactory.make(96, 23, 0))
            list.add(CrystalFactory.make(96, 51, 1))
            list.add(CrystalFactory.make(96, 13, 2))
            list.add(makeCrystal(72, 1))
            list.add(makeCrystal(52, 2))
            post {
                crystals.addAll(list)
                invalidate()
            }
        }, "mw-snow-crystal").start()
    }

    /** 雪量 0 也要能真正关掉粒子（主题里 0% 是合法值）。 */
    fun setIntensity(f: Float) { intensity = f.coerceIn(0f, 2f) }
    fun setWind(f: Float) { wind = f.coerceIn(0f, 1f) }
    fun particleCount(): Int = flakes.size

    fun setHitViews(vs: List<View>) { hitViews.clear(); hitViews.addAll(vs); hitCache.clear() }

    /** 矩形落雪面：顶栏、搜索框、底栏这类没有独立 View 的控件用它。 */
    fun setHitRects(rects: List<RectF>) {
        hitRects.clear()
        hitRects.addAll(rects)
    }

    fun setBloom(k: Float) { bloomK = k.coerceIn(0f, 2f) }

    /** 停/启帧循环。页面不可见或主题关雪时调用，避免后台白跑 60 帧。 */
    fun setRunning(on: Boolean) {
        if (running == on) return
        running = on
        if (on) {
            lastFrameNs = 0L
            postOnAnimation(frameRunnable)
        } else {
            removeCallbacks(frameRunnable)
        }
    }

    private fun windPx(): Float = (wind - 0.35f) * 220f

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        lastFrameNs = System.nanoTime()
        postOnAnimation(frameRunnable)
    }
    override fun onDetachedFromWindow() { removeCallbacks(frameRunnable); super.onDetachedFromWindow() }

    private val frameRunnable = object : Runnable {
        override fun run() {
            if (!running) return
            val now = System.nanoTime()
            var dt = if (lastFrameNs == 0L) 0.016f else (now - lastFrameNs) / 1e9f
            lastFrameNs = now
            dt = dt.coerceIn(0.008f, 0.033f)
            time += dt
            try {
                refreshHits()
                step(dt)
            } catch (t: Throwable) {
                SnowLog.e("fx.frame", "particle step failed", t)
            }
            invalidate()
            postOnAnimation(this)
        }
    }

    private var hitTopY = Float.MAX_VALUE
    private fun hitTop(x: Float): Float {
        var best = Float.MAX_VALUE
        for ((v, l, t) in hitCache) {
            if (x >= l - 4f && x <= l + v.width + 4f && t > 0f && t < best) best = t
        }
        // Compose 矩形面：顶栏 / 搜索框 / 底栏。雪粒落在这里就消失，交给雪堆接管。
        for (r in hitRects) {
            if (x >= r.left - 4f && x <= r.right + 4f && r.top > 0f && r.top < best) {
                best = r.top
            }
        }
        surfaceQuery?.invoke(x)?.let { if (it < best) best = it }   // 堆面高于控件顶 → 以雪面为准
        hitTopY = best
        return best
    }

    private fun refreshHits() {
        if (hitViews.isEmpty()) return
        val loc = IntArray(2); val root = IntArray(2)
        getLocationOnScreen(root)
        hitCache.clear()
        for (v in hitViews) {
            v.getLocationOnScreen(loc)
            hitCache.add(Triple(v, (loc[0] - root[0]).toFloat(), (loc[1] - root[1]).toFloat()))
        }
    }

    private fun step(dt: Float) {
        val wpx = windPx() + windBoost * 260f
        val target = (210 * intensity).toInt()
        if (flakes.size < target) flakes.add(makeFlake(true))
        val sway = sin(time * 0.7f) * 26f                    // 摩尔顿波纹：群体摆动
        for (f in flakes) {
            f.phase += (1.6f + f.depth * 1.4f) * dt
            // 个体摆动-旋转耦合（真实雪花之字形：摆动带动旋转起伏）
            f.swayPhase += f.swayFreq * 6.283f * dt
            val sway1 = sin(f.swayPhase) * f.swayAmp
            f.rot += f.spin * (0.8f + 0.45f * sin(f.swayPhase * 0.7f)) * dt
            val turb = sin(f.phase) * (14f + 30f * f.depth)  // 湍流
            f.y += f.vy * dt
            f.x += (wpx * (0.3f + f.depth * 0.7f) + turb + sway * f.depth + sway1 * f.depth) * dt
            val top = hitTop(f.x)
            if (f.y >= top) {                                 // 落到控件 → 高度场雪堆接手
                snowSink?.invoke(f.x, top, f.depth)
                val nf = makeFlake(false); f.x = nf.x; f.y = nf.y; f.vy = nf.vy; f.size = nf.size
                f.depth = nf.depth; f.spin = nf.spin; f.variant = nf.variant
                continue
            }
            if (f.y > height + 10f) {
                snowSink?.invoke(f.x, height - 4f, f.depth)   // 落地 → 地面雪堆
                val nf = makeFlake(false); f.x = nf.x; f.y = nf.y; f.vy = nf.vy; f.size = nf.size
                f.depth = nf.depth; f.spin = nf.spin; f.variant = nf.variant
                continue
            }
            if (f.x < -70f || f.x > width + 70f) {
                val nf = makeFlake(false); f.x = nf.x; f.y = nf.y; f.vy = nf.vy; f.size = nf.size
                f.depth = nf.depth; f.spin = nf.spin; f.variant = nf.variant
            }
        }
        windBoost = (windBoost - dt * 0.28f).coerceAtLeast(0f)
        // 调低雪量时逐帧回收，最多 3 片/帧：既有可见的「雪渐渐稀了」，
        // 也不会在 0% 时残留六十片永不消失的雪花。
        repeat((flakes.size - target).coerceAtMost(3).coerceAtLeast(0)) { flakes.removeAt(0) }
    }

    private fun makeFlake(spread: Boolean) = Flaky().apply {
        depth = rnd.nextFloat()
        size = (6f + (1f - depth) * 15f) * (0.7f + intensity * 0.3f)
        vy = (55f + (1f - depth) * 160f) * (0.7f + intensity * 0.3f)
        x = rnd.nextFloat() * width
        y = if (spread) rnd.nextFloat() * height else -20f - rnd.nextFloat() * 90f
        phase = rnd.nextFloat() * 6.28f
        rot = rnd.nextFloat() * 6.28f
        spin = if (depth > 0.55f) (rnd.nextFloat() - 0.5f) * 1.6f else (rnd.nextFloat() - 0.5f) * 0.5f
        variant = if (crystals.isEmpty()) 0 else rnd.nextInt(crystals.size)
        swayPhase = rnd.nextFloat() * 6.28f
        swayFreq = 1.4f + rnd.nextFloat() * 1.8f
        swayAmp = (26f + rnd.nextFloat() * 40f) * (0.45f + depth * 0.85f)
    }

    override fun onDraw(canvas: Canvas) {
        val blur = blurFlake!!
        for (f in flakes) {
            val a = ((0.30f + f.depth * 0.70f) * 255f * SNOW_ALPHA_K).toInt()
            if (f.depth < 0.33f) {
                // 远景：模糊贴图（particle_snow_frag_shader.glsl 双贴图语义）+ glow
                val s = f.size * 0.9f
                paint.alpha = a
                canvas.drawBitmap(blur, null, android.graphics.RectF(f.x - s, f.y - s, f.x + s, f.y + s), paint)
                bloomGlow(canvas, f.x, f.y, s * 1.1f, (a * 0.22f).toInt())
            } else {
                // 中/近景：锐利晶体 + 旋转（晶体还在后台生成时退回占位图，不越界）
                val bmp = crystals.getOrNull(f.variant) ?: crystals[0]
                val s = f.size
                canvas.save()
                canvas.rotate(f.rot * 57.3f, f.x, f.y)
                paint.alpha = a
                canvas.drawBitmap(bmp, null, android.graphics.RectF(f.x - s, f.y - s, f.x + s, f.y + s), paint)
                canvas.restore()
                if (f.depth > 0.82f) bloomGlow(canvas, f.x, f.y, s * 0.9f, (a * 0.16f).toInt())
            }
        }
        paint.alpha = 255
    }

    // --------------------------------- bloom（glow.glsl 照抄：三级 1/0.667/0.444）
    private fun bloomGlow(canvas: Canvas, x: Float, y: Float, r: Float, alpha255: Int) {
        if (bloomK <= 0f) return
        var weight = 1f
        for (i in 0 until BLOOM_LEVELS) {
            val rr = r * (1f + 0.8f * i)
            val a = (alpha255 * weight * bloomK).toInt().coerceIn(0, 255)
            paint.shader = RadialGradient(x, y, rr,
                intArrayOf(a shl 24 or 0xF4F8FF.toInt(), 0x00F4F8FF.toInt()), null, Shader.TileMode.CLAMP)
            canvas.drawCircle(x, y, rr, paint)
            weight *= BLOOM_DECAY
        }
        paint.shader = null
    }

    // --------------------------------- 贴图程序生成
    private fun makeRadialBitmap(size: Int, falloff: Float): Bitmap {
        val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val cx = size / 2f
        val g = RadialGradient(cx, cx, cx,
            intArrayOf(0xFFFFFFFF.toInt(), 0xE6FFFFFF.toInt(), 0x66FFFFFF.toInt(), 0x00FFFFFF.toInt()),
            floatArrayOf(0f, 0.25f, (0.62f / falloff).coerceAtMost(0.9f), 1f), Shader.TileMode.CLAMP)
        val bp = Paint(); bp.shader = g
        c.drawCircle(cx, cx, cx, bp)
        return b
    }

    /** 六瓣晶体 SDF：锥形主枝 ×6 + 斜侧枝 ×3对/枝 + 端帽 + 中心盘 + 柔光 */
    private fun makeCrystal(size: Int, seed: Int): Bitmap {
        val r = size / 2f - 1
        val jit = (seed % 7) * 0.05f
        class Seg(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val w: Float)
        val segs = mutableListOf<Seg>()
        val caps = mutableListOf<FloatArray>()
        for (k in 0 until 6) {
            val th = k * 1.04719755f + jit
            val ex = cos(th); val ey = sin(th)
            segs.add(Seg(0f, 0f, ex * 0.88f, ey * 0.88f, 0.13f))
            caps.add(floatArrayOf(ex * 0.88f, ey * 0.88f, 0.085f))
            val arms = arrayOf(floatArrayOf(0.38f, 0.30f, 0.055f), floatArrayOf(0.62f, 0.26f, 0.045f), floatArrayOf(0.82f, 0.16f, 0.04f))
            for (arm in arms) {
                for (sgn in intArrayOf(-1, 1)) {
                    val th2 = th + sgn * 0.62f
                    val bx = ex * arm[0]; val by = ey * arm[0]
                    segs.add(Seg(bx, by, bx + cos(th2) * arm[1], by + sin(th2) * arm[1], arm[2]))
                }
            }
        }
        val px = IntArray(size * size)
        for (y in 0 until size) for (x in 0 until size) {
            val dx = (x - size / 2f) / r
            val dy = (y - size / 2f) / r
            val rho = kotlin.math.hypot(dx, dy)
            var a = 0f
            if (rho < 1.1f) {
                for (sg in segs) {
                    val vx = sg.x2 - sg.x1; val vy = sg.y2 - sg.y1
                    val wx = dx - sg.x1; val wy = dy - sg.y1
                    val t = (wx * vx + wy * vy).coerceIn(0f, 1f) / (vx * vx + vy * vy).coerceAtLeast(1e-9f)
                    val ddx = dx - (sg.x1 + t * vx); val ddy = dy - (sg.y1 + t * vy)
                    val d = kotlin.math.hypot(ddx, ddy)
                    val w2 = sg.w * (1f - 0.5f * t.coerceIn(0f, 1f))
                    a = maxOf(a, (1f - d / w2.coerceAtLeast(0.01f)).coerceIn(0f, 1f))
                }
                for (cp in caps) {
                    a = maxOf(a, (1f - kotlin.math.hypot(dx - cp[0], dy - cp[1]) / cp[2]).coerceIn(0f, 1f))
                }
                a = maxOf(a, (1f - rho / 0.16f).coerceIn(0f, 1f))
                a = (a * 0.95f + (1f - rho).coerceIn(0f, 1f) * 0.10f).coerceAtMost(1f)
                a = a.toDouble().pow(1.1).toFloat()
            }
            px[y * size + x] = Color.argb((255 * a).toInt().coerceIn(0, 255), 255, 255, 255)
        }
        return Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888)
    }
}
