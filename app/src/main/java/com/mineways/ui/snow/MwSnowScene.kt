package com.mineways.ui.snow

import android.content.Context
import android.graphics.RectF
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.widget.FrameLayout
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * 新年落雪场景：粒子层 + 物理雪堆层，一个 View 装完。
 *
 * <p>移植自「雪花极致 Demo v10.2」，砍掉第三层（控件积雪滤镜 `SnowMaskLayer`）：
 * 那层要把小米的 `vieweffect_snow.webp` 遮罩贴到每个控件上，既涉及版权素材，
 * 又要 API 33 的 AGSL 运行时着色器 —— 在 minSdk 26 的正式包里只会变成一堆降级分支。
 * 保留的两层才是「物理效果」的核心：
 *
 * <ol>
 *   <li>[WeatherFXView] 粒子：三层景深 + 六瓣晶体 SDF + 旋转/湍流/摆动耦合 + 三级 bloom；</li>
 *   <li>[SnowHeapLayer] 雪堆：高度场连续介质，冲击凹陷回弹、表面波纹传播、压实/雪龄、
 *       雪崩波前、有效坡度、圆角贴合、晃动抖雪。</li>
 * </ol>
 *
 * <p>与 Compose 的接法：界面是 Compose 树，没有真实 View 可以 `getLocationOnScreen`，
 * 所以落雪面由 Compose 侧算好矩形传进来（顶栏 / 搜索框 / 底栏），地面由雪堆自己注册。
 */
class MwSnowScene(context: Context) : FrameLayout(context) {

    private val heap = SnowHeapLayer(context)
    private val fx = WeatherFXView(context)

    private var sensors: SensorManager? = null
    private var listener: SensorEventListener? = null
    private var gustHandler: Handler? = null
    private val gustRnd = Random(0x61A7)
    private var gustOn = true
    private var running = true

    /** 阵风当前是否在吹（避免重入叠加）。 */
    private var gustActive = false

    init {
        // 背景透明：下面那层是页面的照片/渐变背景
        setBackgroundColor(0x00000000)
        isClickable = false
        isFocusable = false
        // 雪堆在下、粒子在上：雪粒落到雪面时被雪堆"接住"，视觉上才是从堆里长出来
        addView(heap, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(fx, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        heap.registerGround()
        // 落雪 → 入堆；雪面查询 → 雪粒飞到真实雪面才消失（不再悬空消失）
        fx.snowSink = { x, y, depth -> heap.addSnow(x, y, depth) }
        fx.surfaceQuery = { x -> heap.surfaceAt(x) }
    }

    /** 不吃触摸：雪是装饰层，点穿到下面的卡片上。 */
    override fun onTouchEvent(event: MotionEvent): Boolean = false

    /**
     * 全屏覆盖层必须彻底放弃触摸分发。
     *
     * <p>只重写 onTouchEvent 不够：FrameLayout 仍会在 dispatch 阶段把事件拦在这里，
     * Compose 的 LazyColumn 收不到 ACTION_DOWN/MOVE，表现就是「首页滑不动」。
     */
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean = false

    /** Compose 侧每帧算好的落雪面（px，相对本 View）。 */
    fun setSurfaces(rects: List<RectF>, cornerRadiusPx: Float) {
        try {
            heap.setSurfaces(rects, cornerRadiusPx)
            fx.setHitRects(rects)
        } catch (t: Throwable) {
            SnowLog.e("scene.surface", "n=" + rects.size + " failed", t)
        }
    }

    /** 雪量：1 = 默认，0.2 稀疏，2 暴雪。 */
    fun setIntensity(k: Float) = fx.setIntensity(k)

    /** 风力 0–1（0.35 是无风基线）。 */
    fun setWind(w: Float) = fx.setWind(w)

    fun setBloom(k: Float) = fx.setBloom(k)

    fun setPhysics(k: Float) = heap.setPhysics(k)

    /** 外观：雪檐长度 / 雪面闪光 / 融化速度 / 雪堆不透明度（给液态玻璃让位）。 */
    fun setLook(eave: Float, sparkle: Float, melt: Float, alpha: Float) =
            heap.setLook(eave, sparkle, melt, alpha)

    /** 导航栏不接雪：关掉屏幕底部的地面堆，只保留卡片/顶栏雪堆。 */
    fun setGroundPile(on: Boolean) {
        try {
            heap.setGroundPile(on)
            SnowLog.i("scene.ground", if (on) "on" else "off")
        } catch (t: Throwable) {
            SnowLog.e("scene.ground", "setGroundPile failed", t)
        }
    }

    /** 堆雪开关：关掉时只留飘雪，雪堆层整层不跑。 */
    fun setPile(on: Boolean) {
        try {
            heap.visibility = if (on) VISIBLE else GONE
            heap.setRunning(on && running)
            SnowLog.i("scene.pile", if (on) "on" else "off")
        } catch (t: Throwable) {
            SnowLog.e("scene.pile", "setPile failed", t)
        }
    }

    /** 阵风调度开关（每 25–40 秒一阵，吹散雪堆防无限堆高）。 */
    fun setGusts(on: Boolean) {
        gustOn = on
    }

    fun reset() = heap.reset()

    /** 页面可见性 / 主题动效开关。 */
    fun setRunning(on: Boolean) {
        try {
            running = on
            fx.setRunning(on)
            heap.setRunning(on && heap.visibility == VISIBLE)
            if (on) attachSensors() else detachSensors()
            SnowLog.i("scene.run", if (on) "start" else "stop")
        } catch (t: Throwable) {
            SnowLog.e("scene.run", "setRunning failed", t)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        fx.setRunning(running)
        heap.setRunning(running && heap.visibility == VISIBLE)
        attachSensors()
        scheduleGust()
    }

    override fun onDetachedFromWindow() {
        fx.setRunning(false)
        heap.setRunning(false)
        detachSensors()
        gustHandler?.removeCallbacksAndMessages(null)
        gustHandler = null
        super.onDetachedFromWindow()
    }

    // ---------------------------------------------------------------- 传感器

    /**
     * 陀螺仪 → 重力屏幕水平投影，驱动雪向低侧流；加速度 → 晃动抖雪。
     *
     * <p>优先 TYPE_GRAVITY：系统已经低通，手持微抖不会产生假倾斜。
     * 没有重力传感器时退到加速度计，此时额外用 `|a| - 9.8` 判晃动。
     */
    private fun attachSensors() {
        if (listener != null) return
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
        val sensor = sm.getDefaultSensor(Sensor.TYPE_GRAVITY)
                ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent?) {
                try {
                    val v = e?.values ?: return
                    if (v.size < 3) return
                    val mag = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
                    if (mag < 1f) return
                    // 手机右倾 → aX > 0 → 雪向右流；躺姿也恒正确
                    heap.setGravityX(v[0] / mag)
                    if (sensor.type == Sensor.TYPE_ACCELEROMETER) {
                        heap.setShake(mag - 9.8f)
                    }
                } catch (t: Throwable) {
                    SnowLog.e("scene.sensor", "sensor update failed", t)
                }
            }

            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_GAME)) {
            sensors = sm
            listener = l
        }
    }

    private fun detachSensors() {
        val sm = sensors
        val l = listener
        if (sm != null && l != null) {
            try {
                sm.unregisterListener(l)
            } catch (t: Throwable) {
            }
        }
        sensors = null
        listener = null
    }

    // ---------------------------------------------------------------- 阵风

    private fun scheduleGust() {
        if (gustHandler != null) return
        val h = Handler(Looper.getMainLooper())
        gustHandler = h
        val task = object : Runnable {
            override fun run() {
                if (!running || !gustOn) {
                    h.postDelayed(this, 6000)
                    return
                }
                // 矮堆不吹：给雪堆成长期，否则永远长不起来
                if (!gustActive && heap.canGust()) {
                    gustActive = true
                    val strength = 0.45f + gustRnd.nextFloat() * 0.55f
                    val dir = if (gustRnd.nextBoolean()) 1f else -1f
                    heap.setGust(strength, dir)
                    fx.setWindBoost(strength)
                    h.postDelayed({
                        heap.setGust(0f)
                        fx.setWindBoost(0f)
                        gustActive = false
                    }, (2500 + gustRnd.nextInt(1500)).toLong())
                }
                h.postDelayed(this, (25000 + gustRnd.nextInt(15000)).toLong())
            }
        }
        h.postDelayed(task, (12000 + gustRnd.nextInt(8000)).toLong())
    }
}
