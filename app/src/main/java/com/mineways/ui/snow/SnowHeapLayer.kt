package com.mineways.ui.snow

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.random.Random

/**
 * 全动态雪堆 v7 —— 高度场连续介质 + 三大真实物理系统
 *
 *  1. 冲击动力学：落雪撞击 → 凹陷回弹 + 表面波纹传播（衰减正弦，雪面颤动）+ 溅射粒子
 *  2. 压实/雪龄：新雪蓬松亮白 → 时间+雪重压实 → 沉降+变硬变蓝（真实积雪演化）
 *  3. 雪崩事件：坡度超限 → 波前传播式整体下滑 + 雪尘飞溅
 *  （圆角贴合 / 陀螺仪倾斜 / 晃动抖雪 / sparkle 沿用 v6.2/6.3）
 * 仅供个人研究与测试使用，禁止商用与再分发。
 */
class SnowHeapLayer(context: Context) : View(context) {

    companion object {
        private const val COL_W = 4f
        private const val REST_ANGLE = 2.4f       // 安息角（列高差 px，≈31°）
        private const val FLOW = 0.35f
        private const val MELT_PER_SEC = 0.030f
        private const val PASSIVE_WIND_PER_SEC = 0.75f
        private const val MAX_H = 54f
        private const val AVG_CAP = 26f           // 全堆平均高度预算（薄雪帽，不盖住控件内容）
        private const val MELT_WET = 0.008f       // 湿雪缓塌（温和：湿堆慢慢矮下去而不是化掉）
        private const val GRAVITY = 780f
        private const val AVALANCHE_SLOPE = 4.6f  // 雪崩触发坡度（≈49°）
        private const val PACK_BASE = 0.010f      // 基础压实率
    }

    private class Heap(val view: View?, val ground: Boolean, var cornerR: Float = 0f) {
        /** Compose 侧给的矩形面（没有真实 View 时用）。 */
        var rect: RectF? = null
        /** 是否已经放置过（首帧直接到位，之后才平滑追赶）。 */
        var placed = false
        val noiseSeed = Random(System.nanoTime().toInt() + (view?.id ?: 0)).nextInt(0xffff)
        var cols = FloatArray(0)
        var packed = FloatArray(0)   // 压实度 0(蓬松新雪)~1(硬壳老雪)
        var wet = FloatArray(0)      // 含水量 0(干雪)~1(饱和湿雪)
        // 渲染缓冲：按列复用，避免 60fps 下每帧每堆新建 FloatArray/Path 造成 GC 抖动。
        var surfBuf = FloatArray(0)
        var hiPath = Path()
        var bodyPath = Path()
        var left = 0f
        var top = 0f
        var w = 0f
        fun init(w: Float) {
            val n = (w / COL_W).toInt() + 1
            if (cols.size != n) {
                cols = FloatArray(n)
                packed = FloatArray(n)
                wet = FloatArray(n)
                surfBuf = FloatArray(n)
            }
            this.w = w
        }
        fun offAt(xLocal: Float): Float {
            val R = cornerR
            if (R <= 0f) return 0f
            val d = if (xLocal < w / 2) xLocal else w - xLocal
            if (d >= R) return 0f
            return R - sqrt((R * R - (R - d).coerceAtLeast(0f)).toDouble()).toFloat()
        }
    }

    /** 表面波纹（落雪冲击/雪崩传播） */
    private class Wave(val heapIdx: Int, val centerCol: Int, var amp: Float, val born: Float)

    private val heaps = mutableListOf<Heap>()
    private var ground: Heap? = null
    /** 底栏不接雪时关掉地面堆，避免导航栏底部出现雪线。 */
    private var groundPile = true
    private val rnd = Random(0x51F1)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    /** 画晶体/雪花时复用的目标矩形：每帧每粒子 new RectF 会让 60fps 下 GC 抖动。 */
    private val dst = RectF()
    private val crystals = mutableListOf<Bitmap>()
    private var time = 0f
    private var lastNs = 0L
    private val sparkles = mutableListOf<FloatArray>()   // heapIdx, col, phase, born
    private val waves = mutableListOf<Wave>()
    private val bounced = mutableListOf<FloatArray>()    // x, y, vx, vy（弹起/溅射通用）

    private var gravityX = 0f        // 重力屏幕内水平投影（归一 -1~1）：方向恒正确
    private var dispGX = 0f          // 平滑后显示用重力（防传感器噪声导致渲染闪烁）
    private var shakeEnergy = 0f
    private var gustTarget = 0f
    private var gustLevel = 0f
    private var gustDir = 1f
    private var spawnBudget = 8f             // 弹雪粒子每秒配额（防正反馈爆炸）
    private var physicsK = 1f                // 物理强度（主题 snow_physics）
    private var running = true
    // ---- 外观与手感（主题可调）----
    private var eaveK = 1f                   // 雪檐长度系数
    private var sparkleK = 1f                // 雪面闪光强度
    private var meltK = 1f                   // 融化速度
    private var pileAlpha = 1f               // 雪堆整体不透明度（和玻璃共存时压低一点）
    private var surfaceK = 0.35f             // 矩形面跟随速度（动画期间平滑追赶）
    private var avalancheUntil = 0f                      // 雪崩活跃窗口
    private var avalancheCenter = -1f

    /** 统一的堆下标：地面堆排在可见堆之后。粒子/波纹必须用它，否则地面雪花永远查不到。 */
    private fun heapIdxOf(hp: Heap): Int = if (hp.ground) heaps.size else heaps.indexOf(hp)

    /**
     * 波纹全局上限。阵风时每堆每帧都可能加一条，1.4 秒寿命内能堆到几百条；
     * waveOffset 是「每条波纹 × 每列」的开销，不封顶会让 60fps 直接掉帧。
     */
    private fun addWave(w: Wave) {
        if (waves.size >= 48) waves.removeAt(0)
        waves.add(w)
    }

    init {
        crystals.add(makeCrystal(16, 1))
        crystals.add(makeCrystal(12, 4))
        crystals.add(makeCrystal(20, 2))
    }

    fun registerSurface(view: View, cornerRadiusPx: Float = 0f) {
        if (heaps.any { it.view === view }) return
        heaps.add(Heap(view, false, cornerRadiusPx))
    }
    fun registerGround() { if (ground == null) ground = Heap(null, true) }

    /** 关掉地面堆：导航栏区域不再接雪，也不会在底栏顶边留下一条雪线。 */
    fun setGroundPile(on: Boolean) {
        groundPile = on
        if (!on) {
            ground?.let {
                it.cols.fill(0f)
                it.packed.fill(0f)
                it.wet.fill(0f)
            }
        }
    }

    /**
     * Compose 侧直接给矩形面（顶栏 / 搜索框 / 底栏这类没有独立 View 的控件）。
     *
     * <p>按索引复用已有高度场：Compose 每次重组都会调它，如果重建 Heap，
     * 已经堆起来的雪会一帧清零 —— 用户看到的就是「雪一直在堆、一直在消失」。
     */
    fun setSurfaces(rects: List<RectF>, cornerRadiusPx: Float = 0f) {
        // 不要按索引复用：滚动时可见卡片的顺序/数量会变，索引一换高度场就换到另一张卡上，
        // 表现就是雪堆一闪一闪。这里按矩形中心距离找最接近的旧堆，尽量让同一张卡继续用同一份雪。
        val old = heaps.toList()
        val used = BooleanArray(old.size)
        val next = ArrayList<Heap>(rects.size)
        for (rect in rects) {
            var best = -1
            var bestD = Float.MAX_VALUE
            val cx = rect.centerX()
            val cy = rect.centerY()
            for (i in old.indices) {
                if (used[i]) continue
                val r = old[i].rect ?: continue
                val d = kotlin.math.abs(r.centerX() - cx) + kotlin.math.abs(r.centerY() - cy)
                if (d < bestD) {
                    bestD = d
                    best = i
                }
            }
            val hp = if (best >= 0 && bestD < 360f) {
                used[best] = true
                old[best]
            } else {
                Heap(null, false, cornerRadiusPx)
            }
            hp.rect = RectF(rect)
            hp.cornerR = cornerRadiusPx
            next.add(hp)
        }
        heaps.clear()
        heaps.addAll(next)
    }

    /** 堆雪总高（诊断/状态面板用）。 */
    fun totalHeight(): Float {
        var sum = 0f
        for (hp in heaps + listOfNotNull(ground)) {
            for (v in hp.cols) sum += v
        }
        return sum
    }

    /** 物理强度系数：0 = 只有静态堆积（省电），1 = 完整冲击/波纹/雪崩。 */
    fun setPhysics(k: Float) { physicsK = k.coerceIn(0f, 2f) }

    /**
     * 外观与手感。
     *
     * <p>[alpha] 是给液态玻璃让位的：雪堆整层压到 90% 左右，玻璃边缘那道高光能透出来，
     * 雪不会变成一块死白把玻璃糊住。[eave] 控制雪从控件边缘垂下的长度，
     * [sparkle] 是雪面晶体反光，[melt] 是融化速度（想留住积雪就调低）。
     */
    fun setLook(eave: Float, sparkle: Float, melt: Float, alpha: Float) {
        eaveK = eave.coerceIn(0f, 2f)
        sparkleK = sparkle.coerceIn(0f, 2f)
        meltK = melt.coerceIn(0f, 2f)
        pileAlpha = alpha.coerceIn(0.3f, 1f)
    }

    /** 停/启帧循环。 */
    fun setRunning(on: Boolean) {
        if (running == on) return
        running = on
        if (on) {
            lastNs = 0L
            postOnAnimation(frameRunnable)
        } else {
            removeCallbacks(frameRunnable)
        }
    }
    /** 雪面查询：x → 堆面 y（无雪返回 MAX_VALUE）—— 雪粒飞到堆面才消失，不再悬空消失 */
    fun surfaceAt(x: Float): Float {
        var best = Float.MAX_VALUE
        val all = heaps + listOfNotNull(ground)
        for (hp in all) {
            if (hp.w <= 0f || x < hp.left || x > hp.left + hp.w) continue
            val ci = ((x - hp.left) / COL_W).toInt().coerceIn(0, hp.cols.size - 1)
            if (hp.cols[ci] > 1f) {
                // 粒子落点要跟渲染出来的雪面一致（波纹是渲染扰动，不进高度场）
                val sy = hp.top + hp.offAt(ci * COL_W) - hp.cols[ci]
                        - waveOffset(heapIdxOf(hp), ci)
                if (sy < best) best = sy
            }
        }
        return best
    }

    fun reset() {
        for (hp in heaps) { hp.cols.fill(0f); hp.packed.fill(0f); hp.wet.fill(0f) }
        ground?.let { it.cols.fill(0f); it.packed.fill(0f); it.wet.fill(0f) }
        sparkles.clear(); waves.clear(); bounced.clear()
        shakeEnergy = 0f; gustTarget = 0f; gustLevel = 0f
        avalancheUntil = 0f; avalancheCenter = -1f
    }
    private var gxRaw = 0f
    /** 重力屏幕水平投影 aX/g（手机右倾为正 → 雪向右流；躺姿永不错向） */
    fun setGravityX(nx: Float) {
        gxRaw = gxRaw + (nx.coerceIn(-1f, 1f) - gxRaw) * 0.10f
        gravityX = if (abs(gxRaw) < 0.06f) 0f else gxRaw   // 3.4° 死区
    }
    private val tilt get() = gravityX

    /** 雪堆是否够高（avg>8px）——阵风只吹高堆，给矮堆成长期 */
    fun canGust(): Boolean {
        val all = heaps + listOfNotNull(ground)
        var sum = 0f; var n = 0
        for (hp in all) { sum += hp.cols.sum(); n += hp.cols.size }
        return n > 0 && sum / n > 8f
    }

    /** 阵风入口（0~1，内部平滑起风/停风） */
    fun setGust(level: Float, dir: Float = 1f) {
        gustTarget = level.coerceIn(0f, 1f)
        gustDir = if (dir >= 0f) 1f else -1f
    }

    fun setShake(raw: Float) {
        if (raw <= 1.8f || physicsK <= 0f) return
        val strength = raw * physicsK
        shakeEnergy = (shakeEnergy + strength * 0.25f).coerceIn(0f, 30f)
        val all = heaps + listOfNotNull(ground)
        for (hp in all) {
            val c = hp.cols
            if (c.isEmpty()) continue
            repeat((strength / 3f).toInt().coerceIn(1, 5)) {
                val i = rnd.nextInt(c.size)
                if (c[i] > 3f) {
                    c[i] -= 2f + rnd.nextFloat() * 5f
                    if (c[i] < 0f) c[i] = 0f
                    // 抖落也激起波纹
                    if (rnd.nextFloat() < 0.3f) addWave(Wave(all.indexOf(hp), i, 1.2f, time))
                }
            }
        }
        repeat((strength / 2.5f).toInt().coerceIn(2, 9)) {
            val hp = all[rnd.nextInt(all.size)]
            if (hp.cols.isNotEmpty()) {
                val i = rnd.nextInt(hp.cols.size)
                if (hp.cols[i] > 2f) spawnBounce(hp, i, (rnd.nextFloat() - 0.5f) * 220f, -(90f + rnd.nextFloat() * 200f))
            }
        }
    }

    /** 弹雪统一入口：每秒配额限制（防雪崩→弹雪→落回加高→更雪崩的正反馈爆炸） */
    private fun spawnBounce(hp: Heap, i: Int, vx: Float, vyNeg: Float) {
        if (spawnBudget < 1f) return
        spawnBudget -= 1f
        // 起点抬离雪面 3px，保证起飞（不在表面立即落回）
        bounced.add(floatArrayOf(hp.left + i * COL_W, hp.top - hp.cols[i] - 3f, vx, vyNeg))
    }

    /** 落雪入堆：冲击动力学入口 */
    fun addSnow(x: Float, y: Float, depth: Float) {
        val amt = (2.6f + rnd.nextFloat() * 1.8f) * (0.55f + depth * 0.75f) *
                (0.6f + 0.4f * physicsK)
        var target: Heap? = null
        for (hp in heaps) {
            if (hp.w <= 0f) continue
            if (x >= hp.left && x <= hp.left + hp.w && y >= hp.top - MAX_H - 20f && y <= hp.top + 20f) { target = hp; break }
        }
        if (target == null) {
            if (!groundPile) return
            val g = ground ?: return
            if (x < 0f || x > g.w || y < g.top - MAX_H - 20f) return
            target = g
        }
        val ci = ((x - target.left) / COL_W).toInt().coerceIn(0, target.cols.size - 1)
        if (target.cols[ci] < MAX_H) target.cols[ci] += amt
        // 新雪稀释压实度（表层重归蓬松）
        target.packed[ci] = (target.packed[ci] * 0.6f).coerceIn(0f, 1f)
        if (rnd.nextFloat() < 0.06f) sparkles.add(floatArrayOf(heapIdxOf(target).toFloat(), ci.toFloat(), rnd.nextFloat() * 6.28f, time))
        // 冲击波纹（限流：同堆最多 6 个 FIFO，防叠加抖动）
        if (rnd.nextFloat() < 0.40f && amt > 1.5f) {
            val hIdx = heapIdxOf(target)
            val cnt = waves.count { it.heapIdx == hIdx }
            if (cnt >= 6) waves.removeAt(waves.indexOfFirst { it.heapIdx == hIdx })
            addWave(Wave(hIdx, ci, (1.6f * depth + 0.8f) * 0.7f * physicsK, time))
            // 溅射：1 粒小雪弹起再落回（收敛，防雪尘泛滥）
            if (physicsK > 0f && rnd.nextFloat() < 0.30f * physicsK) {
                bounced.add(floatArrayOf(x, target.top - target.cols[ci],
                    (rnd.nextFloat() - 0.5f) * 80f, -(30f + rnd.nextFloat() * 55f)))
            }
        }
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); lastNs = 0L; postOnAnimation(frameRunnable) }
    override fun onDetachedFromWindow() { removeCallbacks(frameRunnable); super.onDetachedFromWindow() }

    private val frameRunnable = object : Runnable {
        override fun run() {
            if (!running) return
            val now = System.nanoTime()
            val dt = if (lastNs == 0L) 0.016f else ((now - lastNs) / 1e9f).coerceIn(0.008f, 0.033f)
            lastNs = now
            time += dt
            try {
                step(dt)
            } catch (t: Exception) {
                SnowLog.e("heap.frame", "step failed", t)
            }
            invalidate()
            postOnAnimation(this)
        }
    }

    private fun syncHeaps() {
        val loc = IntArray(2); val root = IntArray(2)
        getLocationOnScreen(root)
        for (hp in heaps) {
            val v = hp.view
            if (v != null) {
                v.getLocationOnScreen(loc)
                hp.left = (loc[0] - root[0]).toFloat()
                hp.top = (loc[1] - root[1]).toFloat()
                hp.init(v.width.toFloat())
            } else {
                val r = hp.rect ?: continue
                /*
                 * 平滑追赶而不是直接赋值：卡片有入场动画（上浮 14dp）和滚动位移，
                 * 矩形每帧都在动。直接赋值会让雪堆"跳"，平滑追一段看起来才是雪跟着卡片走。
                 * 首次放置直接到位，否则会从 (0,0) 滑过来。
                 */
                if (!hp.placed) {
                    hp.left = r.left
                    hp.top = r.top
                    hp.placed = true
                } else {
                    val k = surfaceK.coerceIn(0.05f, 1f)
                    hp.left += (r.left - hp.left) * k
                    hp.top += (r.top - hp.top) * k
                }
                hp.init(r.width())
            }
        }
        ground?.let { g -> g.left = 0f; g.top = height.toFloat(); g.init(width.toFloat()) }
    }

    private fun step(dt: Float) {
        syncHeaps()
        val all = if (groundPile) heaps + listOfNotNull(ground) else heaps
        // 物理强度是真系数，不只是「落雪冲击」：0 = 只堆不流（静态雪，省电），
        // 1 = 基准，2 = 低黏度雪（流得快、雪崩早）。滑动时用 min 限住每列可转移量，
        // 免得把高度场减成负数列。
        val dyn = physicsK.coerceIn(0f, 2f)
        val bias = tan(tilt) * COL_W * dyn
        val smooth = (0.07f * dyn).coerceAtMost(0.18f)
        var avalancheHot = false
        var avSpent = 0f                  // 本帧雪崩能量预算
        for (hpi in all.indices) {
            val hp = all[hpi]
            val c = hp.cols; val pk = hp.packed; val wt = hp.wet; val n = c.size
            if (n < 3) continue
            // 空堆直接跳过整套物理：卡片多时，零雪的控件没必要每帧跑流动/压实/融水，
            // 这是「雪堆把导航栏拖到卡死」的主要来源。
            var pileSum = 0f
            for (v in c) pileSum += v
            if (pileSum < 0.5f) continue
            for (k in 0 until 2) {
                var i = 0
                while (i < n - 1) {
                    val xl = i * COL_W
                    val xr = (i + 1) * COL_W
                    val offL = hp.offAt(xl); val offR = hp.offAt(xr)
                    val capL = (1f - offL / hp.cornerR.coerceAtLeast(1f)) * MAX_H
                    val capR = (1f - offR / hp.cornerR.coerceAtLeast(1f)) * MAX_H
                    if (hp.cornerR > 0f) {
                        if (c[i] > capL) { val ov = (c[i] - capL) * 0.5f; c[i] -= ov; if (i > 0) c[i - 1] += ov else c[i + 1] += ov }
                        if (c[i + 1] > capR) { val ov = (c[i + 1] - capR) * 0.5f; c[i + 1] -= ov; if (i + 2 < n) c[i + 2] += ov else c[i] += ov }
                    }
                    val slope = (c[i] - c[i + 1]) + bias
                    // 雪崩检测：坡度远超安息角 → 快速大流动 + 雪尘
                    val isAv = slope > AVALANCHE_SLOPE || slope < -AVALANCHE_SLOPE
                    if (isAv) {
                        avalancheHot = true
                        if (avalancheCenter < 0f) avalancheCenter = i.toFloat()
                        // 能量预算：每帧雪崩总转移 ≤12px（指数爆炸断路）
                        // 压实度差异：新雪蓬松快流、老雪硬壳慢且成块崩落（碎裂粒子）
                        val pkMid = (hp.packed[i] + hp.packed[i + 1]) * 0.5f
                        val mobility = 1.25f - pkMid * 0.55f
                        val f0 = (((abs(slope) - REST_ANGLE) * FLOW * 3f * dt * 60f).coerceAtMost(300f * dt)) * mobility * dyn
                        val f = f0.coerceAtMost((12f - avSpent).coerceAtLeast(0f))
                                .coerceAtMost(if (slope > 0) c[i] else c[i + 1])
                        if (pkMid > 0.65f && rnd.nextFloat() < 0.06f && f > 0.3f) spawnBounce(hp, i, (rnd.nextFloat() - 0.5f) * 90f, -(20f + rnd.nextFloat() * 60f))
                        if (f > 0f) {
                            avSpent += f
                            if (slope > 0) { c[i] -= f; c[i + 1] += f } else { c[i] += f; c[i + 1] -= f }
                            if (rnd.nextFloat() < 0.03f && c[i] > 4f) spawnBounce(hp, i, (rnd.nextFloat() - 0.5f) * 160f, -(30f + rnd.nextFloat() * 120f))
                        }
                    } else if (slope > REST_ANGLE) {
                        val f = ((slope - REST_ANGLE) * FLOW * dt * 60f)
                                .coerceAtMost(1.4f * dt * 60f * dyn).coerceAtMost(c[i])
                        c[i] -= f; c[i + 1] += f
                    } else if (slope < -REST_ANGLE) {
                        val f = ((-slope - REST_ANGLE) * FLOW * dt * 60f)
                                .coerceAtMost(1.4f * dt * 60f * dyn).coerceAtMost(c[i + 1])
                        c[i] += f; c[i + 1] -= f
                    }
                    i++
                }
            }
            // 平滑 pass：通量形式（相邻列等量转移，严格质量守恒——原 avg 形式在边界列持续漏雪）
            for (i in 0 until n - 1) {
                val d = (c[i + 1] - c[i]) * smooth
                c[i] += d; c[i + 1] -= d
            }
            if (n > 2) { c[0] = c[1]; c[n - 1] = c[n - 2] }
            // 压实演化：雪越深压越快 → 沉降 + 变硬
            for (i in 0 until n) {
                if (c[i] > 0.5f) {
                    val packRate = PACK_BASE + c[i] * 0.0006f
                    pk[i] = (pk[i] + packRate * dt).coerceIn(0f, 1f)
                    c[i] -= c[i] * pk[i] * 0.004f * dt       // 压实沉降
                }
            }
            // 融水机制：含水量生成（深列快）→ 湿雪沉降加速 + 润滑滑动 → 饱和排水（水流失）
            for (i in 0 until n) {
                if (c[i] > 0.5f) wt[i] = (wt[i] + (0.002f + c[i] * 0.0003f) * dt).coerceIn(0f, 1f)
                if (wt[i] > 0.5f && c[i] > 0.5f) c[i] -= c[i] * wt[i] * MELT_WET * dt
                if (wt[i] >= 0.98f && c[i] > 1f) {           // 饱和 → 排水流失
                    c[i] -= min(c[i] * 0.02f, 0.5f)
                    wt[i] *= 0.85f
                }
            }
            // 高堆收腰：峰顶（>30px 且高于两侧 10px）向两侧额外滚落——大堆自然塌圆
            for (i in 1 until n - 1) {
                if (c[i] > 30f && c[i] > c[i - 1] + 10f && c[i] > c[i + 1] + 10f) {
                    val f2 = min(c[i] * 0.010f * dt * 60f * dyn, 1.2f * dyn)
                            .coerceAtMost(c[i] * 0.5f)
                    c[i] -= f2 * 2f; c[i - 1] += f2; c[i + 1] += f2
                }
            }
            // 湿雪润滑：含水列间滑动阈值降低（融水加速崩塌）
            for (i in 0 until n - 1) {
                val wt2 = max(wt[i], wt[i + 1])
                if (wt2 > 0.5f) {
                    val d = c[i] - c[i + 1]
                    val thr = REST_ANGLE * (1f - wt2 * 0.5f)
                    if (d > thr) {
                        val f = ((d - thr) * 0.3f * dt * 60f * dyn).coerceAtMost(c[i])
                        c[i] -= f; c[i + 1] += f
                    } else if (d < -thr) {
                        val f = ((-d - thr) * 0.3f * dt * 60f * dyn).coerceAtMost(c[i + 1])
                        c[i] += f; c[i + 1] -= f
                    }
                }
            }
            // 数值稳定：单列尖峰限幅（相邻两列的均值 + 安息角）。落雪点集中时会出现
            // 一根针状高列，光靠安息角流动要很多帧才摊平，渲染上就是一根突兀的白刺。
            // 这里把超出部分按 50/50 分给两侧，严格保质量。
            if (n > 2 && dyn > 0f) {
                for (i in 1 until n - 1) {
                    val ridge = c[i] - (c[i - 1] + c[i + 1]) * 0.5f
                    val lim = REST_ANGLE * 1.6f
                    if (ridge > lim) {
                        val f = min((ridge - lim) * 0.25f * dyn, c[i] * 0.45f)
                        c[i] -= f; c[i - 1] += f * 0.5f; c[i + 1] += f * 0.5f
                    }
                }
            }
        }
        // 阵风吹蚀-沉积 v9.1：波前扫过 + 暴露度形态（迎风坡顶吹最狠）+ 雪尘羽流贴地飞行
        if (gustLevel > 0.25f) {
            for (hpi in all.indices) {
                val hp = all[hpi]
                val c = hp.cols; val n = c.size
                if (n < 3) continue
                val avg = (c.sum() / n).coerceAtLeast(2f)
                // 迎风端先起风（波前）：从迎风侧扫到背风侧
                val frontCol = if (gustDir > 0) 0 else n - 1
                for (i in 0 until n) {
                    if (c[i] < 1.5f) continue
                    val dist = abs(i - frontCol) * 0.02f
                    val reach = gustLevel * 1.2f          // 风已扫过的距离（随强度推进）
                    if (dist > reach) continue             // 波前未到：这列还没被吹
                    val sweep = ((reach - dist) / 0.4f).coerceIn(0.35f, 1f)   // 波前扫过瞬间最强
                    // 暴露度：越突出的雪（高于堆平均）吹蚀越狠 → 风蚀台阶
                    val expo = (c[i] / avg).coerceIn(0.3f, 1.8f)
                    val crust = if (hp.packed[i] > 0.6f) 1.35f else 1f   // 硬壳被吹碎更狠
                    // 阵风跟随物理强度，但留 0.4 的底：物理 0 时也只是「弱风」，不变成完全死堆
                    val er = min(gustLevel * sweep * 0.06f * expo * crust * (0.4f + 0.6f * dyn), c[i] * 0.12f)
                    val j = i + (gustDir * (2 + (i * 7) % 6)).toInt()
                    c[i] -= er
                    if (j in 0 until n) c[j] += er * 0.6f  // 60% 背风沉积成"雪鼻"，40% 吹出堆
                    // 雪尘羽流：低角度贴地飞行（真实吹雪）
                    if (rnd.nextFloat() < 0.10f * gustLevel) spawnBounce(hp, i, gustDir * (200f + rnd.nextFloat() * 300f), -(18f + rnd.nextFloat() * 55f))
                }
                // 风浪：雪面沿风向起浪
                if (rnd.nextFloat() < 0.14f * gustLevel) {
                    val ci = if (gustDir > 0) rnd.nextInt(n / 3) else n - 1 - rnd.nextInt(n / 3)
                    if (c[ci] > 2f) addWave(Wave(hpi, ci, 1.9f * gustLevel, time))
                }
            }
        }
        // 边缘跌落：控件堆（非地面）边缘列积雪超阈值 → 化为掉落雪尘坠向地面（雪滑出控件就该掉下去）
        val g0 = ground
        if (g0 != null && g0.w > 0f) {
            for (hp in heaps) {
                val c = hp.cols; val n = c.size
                if (n < 2 || hp.w <= 0f) continue
                // 左边缘
                if (c[0] > 4.5f) {
                    val drop = (c[0] - 4.5f) * 0.7f
                    c[0] -= drop
                    repeat(2) { if (rnd.nextFloat() < 0.65f) spawnBounce(hp, 0, -(30f + rnd.nextFloat() * 90f), -(10f + rnd.nextFloat() * 40f)) }
                }
                // 右边缘
                if (c[n - 1] > 4.5f) {
                    val drop = (c[n - 1] - 4.5f) * 0.7f
                    c[n - 1] -= drop
                    repeat(2) { if (rnd.nextFloat() < 0.65f) spawnBounce(hp, n - 1, 30f + rnd.nextFloat() * 90f, -(10f + rnd.nextFloat() * 40f)) }
                }
            }
        }
        // 总雪量硬预算：超限按比例融化排走（防冲天的最终防线）
        for (hp in all) {
            val total = hp.cols.sum()
            val cap = hp.cols.size * AVG_CAP
            if (total > cap) {
                val r = cap / total
                for (i in hp.cols.indices) hp.cols[i] *= r
                for (i in hp.cols.indices) hp.wet[i] = kotlin.math.min(hp.wet[i] / kotlin.math.max(r, 0.01f), 1f)
            }
        }
        if (avalancheHot) avalancheUntil = time + 0.5f else if (time > avalancheUntil) avalancheCenter = -1f

        // 常驻风蚀：没有阵风时也沿当前风向慢慢刮走。
        // 65% 吹出堆外真正减量，35% 落到下风列形成雪鼻；阵风期间按 gustLevel 加速。
        val passive = PASSIVE_WIND_PER_SEC * dt *
                (0.35f + physicsK * 0.65f) *
                (1f + gustLevel * 2.2f)
        for (hp in heaps) {
            val c = hp.cols
            if (c.size < 2) continue
            val dir = if (gustDir >= 0f) 1 else -1
            for (i in c.indices) {
                if (c[i] <= 0f) continue
                val er = min(c[i], passive * (0.35f + c[i] / AVG_CAP))
                c[i] -= er
                val j = i + dir
                if (j in c.indices) c[j] += er * 0.35f
            }
        }

        // 融化：主题 snow_melt 越低越慢；常驻微量，不会把雪堆瞬间清空。
        val melt = MELT_PER_SEC * dt * (0.45f + meltK * 1.55f)
        for (hp in all) for (i in hp.cols.indices) if (hp.cols[i] > 0f) hp.cols[i] -= melt
        // 波纹寿命
        val wit = waves.iterator()
        while (wit.hasNext()) { val w = wit.next(); if (time - w.born > 1.4f) wit.remove() }
        // 弹起/溅射粒子：抛物线 + 落回入堆
        val it2 = bounced.iterator()
        while (it2.hasNext()) {
            val b = it2.next()
            b[3] += GRAVITY * dt
            b[0] += b[2] * dt
            b[1] += b[3] * dt
            val x = b[0]
            for (hp in all) {
                if (hp.w <= 0f || x < hp.left || x > hp.left + hp.w) continue
                val ci = ((x - hp.left) / COL_W).toInt().coerceIn(0, hp.cols.size - 1)
                val sy = hp.top - hp.cols[ci]
                if (b[1] >= sy) { addSnowQuiet(hp, ci); it2.remove(); break }
            }
            if (b[1] > height + 40f) it2.remove()
        }
        shakeEnergy = (shakeEnergy - dt * 12f).coerceAtLeast(0f)
        if (sparkles.size > 70) sparkles.removeAt(0)
        if (bounced.size > 40) bounced.removeAt(0)
    }

    /** 溅射/弹起落回：静默入堆（上限检查——正反馈断路器） */
    private fun addSnowQuiet(hp: Heap, ci: Int) {
        if (hp.cols[ci] < MAX_H) hp.cols[ci] += 1.4f + rnd.nextFloat()
        hp.packed[ci] *= 0.7f
    }

    override fun onDraw(canvas: Canvas) {
        // 只有用户把「雪堆不透明度」调低时才开离屏层；100% 时零成本。
        val a = (pileAlpha * 255f).toInt().coerceIn(0, 255)
        val layered = a < 250
        if (layered) {
            canvas.saveLayerAlpha(0f, 0f, width.toFloat(), height.toFloat(), a)
        }
        for (i in heaps.indices) {
            try {
                drawHeap(canvas, i, heaps[i])
            } catch (t: Exception) {
                SnowLog.e("heap.draw", "heap " + i + " failed", t)
            } finally {
                resetPaint()
            }
        }
        try {
            // 底栏（导航栏）不再有任何雪堆：关掉地面雪堆时连绘制一起跳过，
            // 否则窗口底边仍会画出一条"压在导航栏上"的雪坝。
            if (groundPile) ground?.let { drawHeap(canvas, heaps.size, it) }
        } catch (t: Exception) {
            SnowLog.e("heap.draw.ground", "ground failed", t)
        } finally {
            resetPaint()
        }
        if (layered) {
            canvas.restore()
        }
        // 溅射粒子不跟着降透明度：雪粒本来就该是实心亮点
        try { drawParticles(canvas) } catch (_: Exception) {}
    }

    /** 波纹扰动：渲染时叠加（不改真实 h） */
    private fun waveOffset(heapIdx: Int, col: Int): Float {
        var off = 0f
        for (w in waves) {
            if (w.heapIdx != heapIdx) continue
            val dist = abs(col - w.centerCol)
            val age = time - w.born
            if (age > 1.4f || dist > 40) continue
            off += w.amp * exp(-dist * 0.08f) * sin(dist * 0.5f - age * 16f) * exp(-age * 2.6f)
        }
        return off
    }

    /** Paint 是复用的可变对象；任何一个堆画到一半抛异常，都不能把脏状态留给下一堆。 */
    private fun resetPaint() {
        paint.shader = null
        paint.alpha = 255
        paint.color = 0xFFFFFFFF.toInt()
        paint.style = Paint.Style.FILL
        paint.strokeWidth = 1f
    }

    private fun drawHeap(canvas: Canvas, heapIdx: Int, hp: Heap) {
        val c = hp.cols
        if (c.isEmpty() || hp.w <= 0f) return
        var any = false
        for (v in c) if (v > 1f) { any = true; break }
        if (!any) return
        resetPaint()
        val n = c.size
        // 压实度+含水量 → 雪色（新雪纯白 / 老雪微蓝 / 湿雪灰蓝）
        // 先算：表面粗糙度也吃压实度 —— 新雪蓬松有细小起伏，老雪壳被压平。
        var pkAvg = 0f; var wtAvg = 0f; var pkN = 0
        for (i in 0 until n) if (c[i] > 1f) { pkAvg += hp.packed[i]; wtAvg += hp.wet[i]; pkN++ }
        pkAvg = if (pkN > 0) pkAvg / pkN else 0f
        wtAvg = if (pkN > 0) wtAvg / pkN else 0f
        if (hp.surfBuf.size != n) hp.surfBuf = FloatArray(n)
        val surf = hp.surfBuf
        var maxTop = Float.MAX_VALUE
        val rough = 0.3f + 1.0f * (1f - pkAvg * 0.65f)
        for (i in 0 until n) {
            // 雪面微噪声（真实雪面 1-2px 起伏，静态 hash；不随帧闪烁）
            val nz = ((((i * 374761393) xor (hp.noiseSeed * 668265263)) and 0xffff) / 32768f - 1f) * rough
            surf[i] = hp.top + hp.offAt(i * COL_W) - c[i] + nz - waveOffset(heapIdx, i)
            if (surf[i] < maxTop) maxTop = surf[i]
        }
        val shadeR = (0xFF - pkAvg * 26 - wtAvg * 30).toInt().coerceIn(0, 255)
        val shadeG = (0xF6 - pkAvg * 12 - wtAvg * 22).toInt().coerceIn(0, 255)
        val shadeB = (0xFD - pkAvg * 0).toInt().coerceIn(0, 255)
        // 雪壳路径：底部沿控件圆角轮廓走 + 左右垂檐（长短不一：端部雪量 × 各端随机相位）
        val eaveBase = (hp.cornerR * 0.28f + 1.5f) * eaveK
        val phL = (((hp.noiseSeed * 31 + 7) and 0xff)) / 255f
        val phR = (((hp.noiseSeed * 57 + 19) and 0xff)) / 255f
        val snowL = (c[0] / 18f).coerceIn(0f, 1f)
        val snowR = (c[n - 1] / 18f).coerceIn(0f, 1f)
        // 垂檐长度只由相位×雪量决定（上限 1.9×基础弧 ≈ 深入控件侧面半高）——雪多且相位大的一端深入垂下，雪少的一端贴边
        // eaveK=0 时 eaveBase=0；coerceIn(min>max) 会抛异常，整堆就画不出来了 —— 必须显式短路。
        val eaveMax = (eaveBase * 1.4f).coerceAtLeast(1.5f)
        val eaveL = if (eaveBase <= 0.05f) 0f else
            (eaveBase * (0.30f + phL * 1.5f) * (0.45f + snowL)).coerceIn(1.5f, eaveMax)
        val eaveR = if (eaveBase <= 0.05f) 0f else
            (eaveBase * (0.30f + phR * 1.5f) * (0.45f + snowR)).coerceIn(1.5f, eaveMax)
        val path = hp.bodyPath
        path.reset()
        path.moveTo(hp.left - 1f, hp.top + eaveL)
        for (i in 0 until n) path.lineTo(hp.left + i * COL_W, surf[i])
        path.lineTo(hp.left + hp.w + 1f, hp.top + eaveR)
        if (hp.cornerR > 0f) {
            val r = hp.cornerR
            path.quadTo(hp.left + hp.w + r * 0.15f, hp.top - r * 0.2f, hp.left + hp.w - r * 0.5f, hp.top + r * 0.25f)
            path.lineTo(hp.left + r * 0.5f, hp.top + r * 0.25f)
            path.quadTo(hp.left - r * 0.15f, hp.top - r * 0.2f, hp.left - 1f, hp.top + eaveL)
        } else {
            path.lineTo(hp.left + hp.w, hp.top)
            path.lineTo(hp.left, hp.top)
        }
        path.close()
        // 控件顶面薄霜：雪没盖到的顶面结薄霜（alpha 渐变融入）
        paint.shader = LinearGradient(0f, hp.top - 10f, 0f, hp.top + 2f,
            intArrayOf(0x00FFFFFF, 0x1FFFFFFF), null, Shader.TileMode.CLAMP)
        if (hp.view != null || hp.rect != null) {
            canvas.drawRect(hp.left, hp.top - 10f, hp.left + hp.w, hp.top + 2f, paint)
        }
        // 两端不能相等，否则 LinearGradient 直接抛 IllegalArgumentException 把整堆画没
        val gradBottom = maxOf(maxTop + 1f, hp.top + 6f)
        paint.shader = LinearGradient(0f, maxTop, 0f, gradBottom,
            intArrayOf(0xFFFFFFFF.toInt(), (0xFF shl 24) or (shadeR shl 16) or (shadeG shl 8) or shadeB, 0xD8E4F6FF.toInt()),
            floatArrayOf(0f, 0.4f, 1f), Shader.TileMode.CLAMP)
        canvas.drawPath(path, paint)
        paint.shader = null
        // 方向性光照：强度随平滑倾角连续缩放（无开关跳变——防闪烁）
        val k = min(abs(dispGX) * 1.6f, 1f)
        if (k > 0.04f) {
            val lightSh = if (dispGX > 0f) {
                LinearGradient(hp.left, 0f, hp.left + hp.w, 0f,
                    intArrayOf(0x26FFFFFF, 0x00000000, 0x18000000), null, Shader.TileMode.CLAMP)
            } else {
                LinearGradient(hp.left, 0f, hp.left + hp.w, 0f,
                    intArrayOf(0x18000000, 0x00000000, 0x26FFFFFF), null, Shader.TileMode.CLAMP)
            }
            paint.shader = lightSh
            paint.alpha = (k * 255f).toInt()
            canvas.drawPath(path, paint)
            paint.alpha = 255
            paint.shader = null
        }
        // 垂檐投影：长檐下方的控件侧面被雪檐遮暗（真实遮挡）
        if (eaveL > 9f) {
            paint.shader = LinearGradient(hp.left, 0f, hp.left + eaveL * 1.5f, 0f,
                intArrayOf(0x3C000000, 0x00000000), null, Shader.TileMode.CLAMP)
            canvas.drawRect(hp.left, hp.top + 2f, hp.left + eaveL * 1.5f, hp.top + eaveL * 1.25f, paint)
            paint.shader = null
        }
        if (eaveR > 9f) {
            paint.shader = LinearGradient(hp.left + hp.w, 0f, hp.left + hp.w - eaveR * 1.5f, 0f,
                intArrayOf(0x3C000000, 0x00000000), null, Shader.TileMode.CLAMP)
            canvas.drawRect(hp.left + hp.w - eaveR * 1.5f, hp.top + 2f, hp.left + hp.w, hp.top + eaveR * 1.25f, paint)
            paint.shader = null
        }
        // 接触阴影：分 3 段长短深浅不一（有的深压、有的轻贴）
        val segW = hp.w / 3f
        for (seg in 0 until 3) {
            val sha = (((hp.noiseSeed * (17 + seg * 13) + seg * 91) and 0x3f)) / 255f * 0.26f + 0.05f
            paint.color = Color.argb((sha * 255).toInt().coerceIn(14, 78), 0, 0, 0)
            val x0 = hp.left + seg * segW + (seg * 7 % 9) - 4f
            val x1 = hp.left + (seg + 1) * segW - ((seg * 5) % 11) + 2f
            canvas.drawRect(x0, hp.top - 1.2f - seg % 2 * 0.8f, x1, hp.top + 1.4f + seg % 2, paint)
        }
        paint.color = 0xFFFFFFFF.toInt()
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.2f
        // 脊线高光用竖向渐变：越高的雪脊越亮，压低的地方自然淡出，
        // 比整条纯白描边更像真实雪面，且不会随波纹一闪一闪。
        paint.shader = LinearGradient(0f, maxTop - 2f, 0f, maxTop + 14f,
            intArrayOf(0xFFFFFFFF.toInt(), 0x9FFFFFFF.toInt(), 0x00FFFFFF), null, Shader.TileMode.CLAMP)
        val hi = hp.hiPath
        hi.reset()
        hi.moveTo(hp.left, surf[0])
        for (i in 1 until n) hi.lineTo(hp.left + i * COL_W, surf[i])
        canvas.drawPath(hi, paint)
        paint.shader = null
        paint.style = Paint.Style.FILL
        // 雪面颗粒：凸起白点/凹陷暗点（hash 决定，细碎质感）
        for (i in 0 until n step 4) {
            if (c[i] < 6f) continue
            val hsh = ((i * 2654435761L + hp.noiseSeed) ushr 13) and 0xffL
            val gx = hp.left + i * COL_W + 2f
            val gy = surf[i]
            if (hsh < 58L) {
                paint.color = 0xFFFFFFFF.toInt()
                canvas.drawCircle(gx, gy - 0.6f, 1.1f, paint)
            } else if (hsh in 70L..110L) {
                paint.color = 0x2A6E88B0.toInt()
                canvas.drawCircle(gx, gy + 1.3f, 0.9f, paint)
            }
        }
        // 表面晶体毯：雪面上散布微晶体（随雪面移动，静态 seed 决定位置）
        paint.shader = null
        val step = 9
        for (i in 0 until n step step) {
            if (c[i] < 2.5f) continue
            val ph = (((i * 2654435761L) xor (hp.noiseSeed * 40503L)) and 0xffff) / 65535f * 6.28f
            val tw = 0.62f + 0.38f * sin(time * 2.2f + ph)
            val bmp = crystals[(ph.toInt().mod(crystals.size)).coerceAtLeast(0)]
            val sz = 4.5f + (ph % 1f) * 4.5f
            val cx2 = hp.left + i * COL_W
            val cy2 = surf[i]
            paint.alpha = (150 * tw * sparkleK).toInt().coerceIn(0, 255)
            dst.set(cx2 - sz, cy2 - sz, cx2 + sz, cy2 + sz)
            canvas.drawBitmap(bmp, null, dst, paint)
        }
        resetPaint()
    }

    private fun drawParticles(canvas: Canvas) {
        paint.shader = null
        for (b in bounced) {
            val bmp = crystals[(abs(b[2]).toInt()) % crystals.size]
            val s = 6f
            paint.alpha = 170
            dst.set(b[0] - s, b[1] - s, b[0] + s, b[1] + s)
            canvas.drawBitmap(bmp, null, dst, paint)
        }
        val allHeaps = heaps + listOfNotNull(ground)
        val spIter = sparkles.iterator()
        while (spIter.hasNext()) {
            val sp = spIter.next()
            val age = time - sp[3]
            if (age > 0.9f) { spIter.remove(); continue }        // 单次短闪光（不再 3.2s 循环闪）
            val hp = allHeaps.getOrNull(sp[0].toInt()) ?: continue
            val ci = sp[1].toInt()
            if (ci >= hp.cols.size || hp.cols[ci] < 1.5f) { spIter.remove(); continue }
            val cy = hp.top + hp.offAt(ci * COL_W) - hp.cols[ci]
            val cx = hp.left + ci * COL_W
            val fade = (1f - age / 0.9f) * (1f - exp(-age * 6f))  // 快速亮起 → 单调淡出（无脉冲）
            val bmp = crystals[(sp[2].toInt().mod(crystals.size)).coerceAtLeast(0)]
            val sz = 3.5f + (sp[2] % 1f) * 2f                      // 4~6px 小亮点（不再 30px 大晶体）
            paint.alpha = (95 * fade).toInt()
            dst.set(cx - sz, cy - sz, cx + sz, cy + sz)
            canvas.drawBitmap(bmp, null, dst, paint)
        }
        paint.alpha = 255
    }

    private fun makeCrystal(size: Int, seed: Int): Bitmap {
        val r = size / 2f - 0.5f
        val jit = (seed % 7) * 0.06f
        val px = IntArray(size * size)
        for (y in 0 until size) for (x in 0 until size) {
            val dx = (x - size / 2f) / r
            val dy = (y - size / 2f) / r
            val rho = hypot(dx, dy)
            var a = 0f
            if (rho < 1.05f) {
                for (k in 0 until 6) {
                    val th = k * 1.04719755f + jit
                    val ex = kotlin.math.cos(th); val ey = kotlin.math.sin(th)
                    val vx = ex * 0.9f; val vy = ey * 0.9f
                    val t = (dx * vx + dy * vy).coerceIn(0f, 1f)
                    val ddx = dx - t * vx; val ddy = dy - t * vy
                    a = maxOf(a, (1f - hypot(ddx, ddy) / (0.20f * (1f - 0.5f * t))).coerceIn(0f, 1f))
                }
                a = maxOf(a, (1f - rho / 0.3f).coerceIn(0f, 1f))
            }
            px[y * size + x] = Color.argb((255 * a).toInt().coerceIn(0, 255), 255, 255, 255)
        }
        return Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888)
    }
}
