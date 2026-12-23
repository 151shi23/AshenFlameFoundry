package com.mineways.ui

import android.app.Activity
import android.app.ActivityOptions
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.view.View
import com.itgsa.animation.sharedview.ViewAnimationConfig
import com.itgsa.animation.sharedview.ViewAnimationExtras
import com.itgsa.animation.sharedview.ViewAnimationListener
import com.itgsa.animation.sharedview.ViewAnimationManager
import com.itgsa.animation.sharedview.ViewAnimationType
import java.lang.ref.WeakReference

/**
 * 一镜到底 / 无缝动画。
 *
 * 主路线是「原生共享元素」（B 站客户端的做法，反编译确认它没接金标 Kit）：
 * - 源：首页每张卡片的透明代理 ImageView，点击瞬间塞入卡片截图并置为可见；
 * - 目标：目标页 `android.R.id.content` 根布局，由 [com.mineways.ui.MwChrome] 设成同名；
 * - 转场曲线在主题里（`@transition/mw_shared`），不写那四条 theme item 框架会跳过元素动画。
 *
 * 金标联盟 SharedView Kit 作为后备保留（ROM 声明支持才走，Bitmap 源优先）。
 *
 * 传入/返回约定（照官方 Demo，别自己加判断）：
 * - 能力检测只看 [ViewAnimationManager.isViewAnimationSupported] 的返回值；
 * - `makeViewAnimationOptions` 返回 null 时回退普通 startActivity；
 * - Kit 会话要在 `finish()` **之前** 调 override 刷新落点。
 */
object MwSharedView {

    /** 每次点击生成唯一名字，避免多张卡片共用名字导致返回时收错格子。 */
    const val TRANSITION_NAME = "mw_shared_card"
    const val EXTRA_SHARED_NAME = "mw_shared_name"

    /** 首页底色：Kit 返回收尾的 mask 颜色，必须等于落点页底色，否则会有一圈色差。 */
    private val HOME_BG: Int = 0xFF05070C.toInt()

    private var sourceView: View? = null
    /**
     * 首页所有卡片共用的一枚转场代理 View（挂在 DecorView 上，平时 alpha=0）。
     *
     * <p>以前每行/每格/故事横幅各自用 AndroidView 挂一个 ImageView 代理：50 多个原生 View 常驻
     * Compose 树里，滚动时每帧都要参与测量/布局与 onGloballyPositioned 回调，是首页滑动卡顿的主因。
     * 现在列表里不再内嵌任何原生 View —— 点击时按坐标把这一枚代理挪到卡片位置即可，视觉不变。
     */
    private var proxyView: WeakReference<android.widget.ImageView>? = null
    @Volatile
    private var sourceActivity: WeakReference<Activity>? = null
    private var sourceGen = 0
    private var sharedName = TRANSITION_NAME
    private var pendingBitmap: Bitmap? = null

    /** 目标页上的整页缩略图：进入时由系统从卡片位置放大到全屏，返回时再缩回卡片。 */
    private var targetOverlay: WeakReference<android.widget.ImageView>? = null
    private var targetAct: WeakReference<Activity>? = null

    /** 缩略图下面那层真实页面：进入时先透明再淡入，返回时先藏起来，缩略图才像「整页」。 */
    private var targetRoot: WeakReference<View>? = null

    /** 本次跳转是不是走金标 Kit：只有 Kit 才需要手动刷新返回落点。 */
    @Volatile
    private var kitActive = false

    /** 返回落点只刷新一次，finish() 和 onActivityPaused 会各触发一次。 */
    @Volatile
    private var kitOverrideDone = false

    /** 本次点击是否真的带转场启动了。没有启动就不能让卡片截图一直盖在首页上。 */
    @Volatile
    private var started = false

    /** 卡片已备好截图、还没被任何一次跳转消费掉。 */
    @Volatile
    private var armed = false

    @JvmStatic
    fun hasArmedSource(): Boolean = armed && sourceView != null

    /** 上一次跳转到底走到了哪一步，调试面板直接显示。 */
    @Volatile
    private var lastResult = "未触发"

    /** 上一次卡片截图结果。 */
    @Volatile
    private var lastBitmapNote = "未截图"

    @JvmStatic
    fun lastResult(): String = lastResult

    @JvmStatic
    fun lastBitmapNote(): String = lastBitmapNote

    @JvmStatic
    fun currentSharedName(): String = sharedName

    /**
     * 由入口卡片在点击时设置。
     *
     * <p>代理必须是 ImageView 且带卡片截图：透明 View 系统拿不到绘制内容，
     * 会「等一会儿」再硬切，看起来就是卡 2~3 秒没动画。
     */
    @JvmStatic
    fun setSourceView(v: View?, bitmap: Bitmap? = null) {
        log("arm: view=" + v?.javaClass?.simpleName + " bmp=" + bitmap?.width + "x" + bitmap?.height)
        if (bitmap == null) {
            // 新一次点击先把上一张清掉，PixelCopy 失败时不能拿上一张冒充
            pendingBitmap = null
        }
        val old = sourceView
        if (old != null && old !== v) {
            // 上一次的代理复位，别让旧截图一直盖在列表上
            resetSourceView(old)
        }
        sourceView = v
        sourceGen++
        started = false
        sharedName = TRANSITION_NAME + "_" + System.nanoTime()
        if (v != null) {
            v.transitionName = sharedName
            // 没走 start() 的点击（登录门禁弹窗、ActivityNotFound、直接 startActivity）
            // 也要能在首页恢复后复位，不能把截图永久留在那一行上
            (v.context as? Activity)?.let { sourceActivity = WeakReference(it) }
        }
        if (v is android.widget.ImageView && bitmap != null && !bitmap.isRecycled) {
            // 关键：目标页要靠这张图做整页缩略图，以前漏了这一步，PixelCopy 成功也等于白抓
            pendingBitmap = bitmap
            v.setImageBitmap(bitmap)
            v.alpha = 1f
            armed = true
            val gen = sourceGen
            v.postDelayed({
                if (gen == sourceGen && !started) {
                    armed = false
                    resetSourceView()
                }
            }, animMs.toLong() + 300L)
        }
    }

    private fun resetSourceView(v: View) {
        v.alpha = 0f
        (v as? android.widget.ImageView)?.setImageDrawable(null)
    }

    private fun resetSourceView() {
        pendingBitmap = null
        val v = sourceView ?: return
        resetSourceView(v)
    }

    /**
     * 点击瞬间截下这张卡片。
     *
     * <p>截图只留在本进程：源侧共享元素（幽灵视图）和 Kit 后备要用。
     * 不再往 Intent 里塞 Bitmap —— 1080p 下一行就有 800KB 左右，
     * 2K 屏/大卡片超过 Binder 1MB 上限会直接 TransactionTooLargeException。
     */
    @JvmStatic
    fun prepareBitmap(activity: Activity, windowRect: Rect): Bitmap? {
        try {
            val bmp = capture(activity, windowRect)
            val old = pendingBitmap
            if (old != null && old !== bmp && !old.isRecycled) {
                // 上一张可能还挂在源代理 ImageView 上：先摘掉再回收，避免绘制到已回收位图
                val v = sourceView
                if (v is android.widget.ImageView) {
                    val d = v.drawable
                    if (d is android.graphics.drawable.BitmapDrawable && d.bitmap === old) {
                        v.setImageDrawable(null)
                    }
                }
                old.recycle()
            }
            pendingBitmap = bmp
            lastBitmapNote = if (bmp == null) {
                "截图失败"
            } else {
                "截图成功 " + bmp.width + "×" + bmp.height
            }
            return bmp
        } catch (t: Throwable) {
            pendingBitmap = null
            lastBitmapNote = "截图异常 " + t.javaClass.simpleName
            return null
        }
    }

    private fun capture(activity: Activity, windowRect: Rect): Bitmap? {
        val decor = activity.window?.decorView ?: return null
        val w = decor.width
        val h = decor.height
        if (w <= 0 || h <= 0) {
            return null
        }
        val r = Rect(windowRect)
        r.intersect(0, 0, w, h)
        if (r.isEmpty) {
            return null
        }
        // 只开卡片大小的位图再平移画整棵树：整屏位图在 2K 屏要 15MB+，
        // 点击那一下分配/回收会顶掉一帧，转场刚好卡在起手。
        val out = Bitmap.createBitmap(r.width(), r.height(), Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        canvas.translate(-r.left.toFloat(), -r.top.toFloat())
        return try {
            decor.draw(canvas)
            out
        } catch (t: Throwable) {
            // 首页玻璃是 AGSL RuntimeShader，软件画布会抛；交给 PixelCopy 兜底
            out.recycle()
            null
        }
    }

    /**
     * 点击瞬间把共用代理挪到卡片位置并设为本次共享源。
     *
     * <p>只摆位置 + 登记源，不做任何截图：真正的卡片截图由 [start] 里的 PixelCopy 异步抓，
     * 点击路径上没有软件绘制整棵视图树的同步开销（以前 prepareBitmap 的 decor.draw 就是点击延迟的来源）。
     *
     * @param windowRect 卡片在窗口坐标系里的矩形（LayoutCoordinates.positionInWindow + size）
     * @return true 表示代理已就位
     */
    @JvmStatic
    fun armSource(act: Activity, windowRect: Rect): Boolean {
        if (act.isFinishing || act.isDestroyed) {
            return false
        }
        return try {
            val decor = act.window?.decorView as? android.view.ViewGroup ?: return false
            val loc = IntArray(2)
            decor.getLocationInWindow(loc)
            val w = windowRect.width().coerceAtLeast(1)
            val h = windowRect.height().coerceAtLeast(1)
            var iv = proxyView?.get()
            if (iv == null || iv.parent !== decor) {
                try {
                    (iv?.parent as? android.view.ViewGroup)?.removeView(iv)
                } catch (t: Throwable) {
                }
                iv = android.widget.ImageView(act).apply {
                    scaleType = android.widget.ImageView.ScaleType.FIT_XY
                    alpha = 0f
                    isClickable = false
                    isFocusable = false
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    transitionName = TRANSITION_NAME
                }
                decor.addView(iv, android.widget.FrameLayout.LayoutParams(w, h))
                proxyView = WeakReference(iv)
            }
            val left = windowRect.left - loc[0]
            val top = windowRect.top - loc[1]
            val lp = iv.layoutParams as? android.widget.FrameLayout.LayoutParams
            if (lp != null) {
                lp.width = w
                lp.height = h
                lp.leftMargin = left
                lp.topMargin = top
                iv.layoutParams = lp
            }
            // 关键：同步 measure/layout 到本次卡片的位置与尺寸，不等下一帧。
            // 点击后同一帧里 start() 要读 view 的 width/height 与 getLocationInWindow：
            // 新加进 DecorView 或刚改过 margins 的 View 此刻还是旧值/0，会被判成「不可用代理」，
            // 掉进系统共享元素/缩放兜底（源 View 透明且 0 尺寸）→ 动画卡死、用户点了像没反应。
            try {
                iv.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
                iv.layout(left, top, left + w, top + h)
            } catch (t: Throwable) {
            }
            iv.x = 0f
            iv.y = 0f
            iv.alpha = 0f
            iv.scaleX = 1f
            iv.scaleY = 1f
            iv.translationX = 0f
            iv.translationY = 0f
            setSourceView(iv, null)
            true
        } catch (t: Throwable) {
            log("armSource 失败: " + t.javaClass.simpleName)
            false
        }
    }

    /** 设备是否声明支持；顺便拿到协议版本。 */
    @JvmStatic
    fun protocolVersion(): Int {
        return try {
            ViewAnimationManager.isViewAnimationSupported()
        } catch (t: Throwable) {
            0
        }
    }

    @JvmStatic
    fun supported(): Boolean = protocolVersion() > 0

    private fun hasVisibleSource(v: View?): Boolean {
        if (v !is android.widget.ImageView) {
            return false
        }
        return v.isAttachedToWindow && v.width > 0 && v.height > 0 &&
                v.alpha > 0f && v.drawable != null
    }

    /**
     * 从源卡片展开到目标页。
     *
     * @param radiusDp 源卡片圆角（dp），只给 Kit 用（框架要 px）
     * @return true = 已经带转场启动；false = 调用方必须自己 startActivity
     */
    @JvmStatic
    fun start(activity: Activity, intent: Intent, radiusDp: Float): Boolean {
        readCloud()
        // 用户主题的「页面转场」：关掉就不做一镜到底（直接 startActivity），
        // 时长在云端没显式下发 ui_onetake_ms 时用主题的 anim_transition_ms。
        try {
            val th = com.mineways.ui.skin.MwSkin.load(activity)
            if (!th.animTransition) {
                return false
            }
            easeMode = th.animEasing
            if (com.mineways.cloud.CloudFlags.str("ui_onetake_ms", "").trim().isEmpty()) {
                animMs = th.animTransitionMs.coerceIn(200, 600)
            }
        } catch (t: Throwable) {
        }
        // 全局动效关掉时，一镜到底也跟着关（以前整条转场路径不看 ui_motion）
        if (com.mineways.cloud.CloudFlags.str("ui_motion", "1").trim() == "0") {
            return false
        }
        // native 资源 mw_shared.xml 写死 380ms，这里按主题时长/曲线覆盖，三路统一。
        try {
            activity.window.sharedElementEnterTransition?.let {
                it.duration = animMs.toLong()
                it.interpolator = transitionInterpolator()
            }
            activity.window.sharedElementExitTransition?.let {
                it.duration = (animMs * 0.85f).toLong()
                it.interpolator = transitionInterpolator()
            }
        } catch (t: Throwable) {
        }
        log("start: allow=" + cloudAllows(activity) + " name=" + sharedName
                + " sv=" + (sourceView?.javaClass?.simpleName)
                + " attached=" + (sourceView?.isAttachedToWindow)
                + " size=" + sourceView?.width + "x" + sourceView?.height
                + " bmp=" + pendingBitmap?.width + "x" + pendingBitmap?.height
                + " armed=" + armed + " intent=" + intent.component?.shortClassName)
        if (!cloudAllows(activity)) {
            // 云控 ui_onetake=0 或系统把动画关干净了：按普通跳转走，别硬塞一场动画
            log("start: 云控/系统关闭动画 -> 普通跳转")
            return false
        }
        // 目标页在 onCreate 之前就要知道这次的元素名（MwChrome 在 onCreate 之后设到 content 根）
        intent.putExtra(EXTRA_SHARED_NAME, currentSharedName())
        sourceActivity = WeakReference(activity)
        kitOverrideDone = false
        started = false
        armed = false

        val sv = sourceView
        val usable = sv != null && sv.isAttachedToWindow && sv.width > 0 && sv.height > 0

        // 0) 手动一镜到底：目标页用卡片截图自己放大/缩回，不依赖系统 ActivityOptions。
        //    截图必须走 PixelCopy：首页有 AGSL 液态玻璃，软件 Canvas 画不了 RuntimeShader，
        //    decor.draw(bitmap) 会直接抛异常 —— 这正是以前一直静默退化成「缩放展开」的根因。
        //
        // 以前这里失败后会继续落到「原生共享元素 / 金标 Kit / 缩放展开」三条备选：
        // 源 View 是透明且可能 0 尺寸的代理，系统转场会一直等一张画不出来的源图/尺寸，
        // 表现就是点了没反应或卡半秒黑屏。现在不走那些路径：拿不到截图就直接返回 false，
        // 由调用方用普通 startActivity 打开 —— 宁可没转场，也绝不把「打开功能」弄没。
        if (!usable) {
            log("start: 源 view 不可用 usable=" + usable)
            resetSourceView()
            return false
        }
        val loc = IntArray(2)
        sv!!.getLocationInWindow(loc)
        val r = Rect(loc[0], loc[1], loc[0] + sv.width, loc[1] + sv.height)
        if (r.isEmpty) {
            log("start: 卡片矩形为空")
            resetSourceView()
            return false
        }
        log("start: 手动路径 rect=" + r)
        if (hasVisibleSource(sv)) {
            launchManual(activity, intent, r)
            return true
        }
        if (captureAndLaunch(activity, intent, sv, r)) {
            return true
        }
        log("start: PixelCopy 无法发起，退回普通跳转")
        resetSourceView()
        return false

        // 1) 原生共享元素：源=卡片截图代理，目标=目标页 content 根。
        //    B 站客户端走的就是这条（反编译里只有 makeSceneTransitionAnimation，没有金标 Kit）。
        if (hasVisibleSource(sv)) {
            try {
                val opts = ActivityOptions.makeSceneTransitionAnimation(
                        activity, sv!!, currentSharedName())
                kitActive = false
                started = true
                activity.startActivity(intent, opts.toBundle())
                lastResult = "原生共享元素"
                return true
            } catch (t: Throwable) {
                lastResult = "原生异常 " + t.javaClass.simpleName
            }
        }

        // 2) 后备一：金标 SharedView Kit（ROM 声明支持才走）。Bitmap 源优先，坐标按设备声明取。
        if (supported() && sv != null) {
            try {
                val density = activity.resources.displayMetrics.density
                val radiusPx = radiusDp * density
                val config = ViewAnimationConfig()
                        .setRadius(radiusPx)
                        .setColor(HOME_BG)
                val listener = object : ViewAnimationListener {
                    override fun onAnimationStart(animMode: Int) {}
                    override fun onAnimationEnd(animMode: Int) {}
                    override fun onAnimationCancel(animMode: Int) {}
                }
                val bundle = config.toBundle()
                val bmp = pendingBitmap
                val options = if (bmp != null && !bmp.isRecycled) {
                    ViewAnimationManager.makeViewAnimationOptions(
                            bmp, sourceRect(sv), radiusPx, bundle, listener)
                } else {
                    ViewAnimationManager.makeViewAnimationOptions(sv, bundle, listener)
                }
                if (options != null) {
                    kitActive = true
                    started = true
                    lastResult = lastResult + " → Kit v" + protocolVersion()
                    activity.startActivity(intent, options.toBundle())
                    return true
                }
                lastResult = lastResult + " → Kit options=null"
            } catch (t: Throwable) {
                lastResult = lastResult + " → Kit 异常 " + t.javaClass.simpleName
            }
        } else {
            lastResult = lastResult + " → Kit 不支持"
        }

        // 3) 后备二：截图和 Kit 都没接住时，从卡片位置把目标页放大（不要求源 View 有内容）
        if (usable) {
            try {
                val opts = ActivityOptions.makeScaleUpAnimation(
                        sv!!, 0, 0, sv.width, sv.height)
                kitActive = false
                started = true
                activity.startActivity(intent, opts.toBundle())
                lastResult = "缩放展开（无截图）"
                return true
            } catch (t: Throwable) {
                lastResult = "缩放异常 " + t.javaClass.simpleName
            }
        }
        kitActive = false
        // 一条转场都没起来：立刻撤掉源截图，别让首页那一行被截图卡住
        resetSourceView()
        return false
    }

    /** 真正启动目标页：不带 ActivityOptions，动画全部由目标页自己画。 */
    private fun launchManual(act: Activity, intent: Intent, r: Rect) {
        log("launchManual: name=" + currentSharedName() + " rect=" + r)
        pendingRect.set(r)
        // setSourceView 会换新的元素名，extra 必须在这里重写一次
        intent.putExtra(EXTRA_SHARED_NAME, currentSharedName())
        sourceActivity = WeakReference(act)
        kitActive = false
        started = true
        armed = false
        act.startActivity(intent)
        act.overridePendingTransition(0, 0)
        lastResult = "手动一镜到底（PixelCopy）"
    }

    /**
     * 用 PixelCopy 抓卡片区域再启动。
     *
     * <p>不能用 decor.draw(softwareCanvas)：首页玻璃是 AGSL RuntimeShader，软件画布不支持，
     * 整个截图会抛异常 → 以前一直静默落到 makeScaleUpAnimation（没缩略图、没返回动画）。
     */
    private fun captureAndLaunch(act: Activity, intent: Intent, sv: View, r: Rect): Boolean {
        return try {
            val bmp = Bitmap.createBitmap(r.width(), r.height(), Bitmap.Config.ARGB_8888)
            log("pixelcopy request rect=" + r + " bmp=" + bmp.width + "x" + bmp.height)
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            val launched = booleanArrayOf(false)
            // 兜底：PixelCopy 在个别 ROM / 窗口未就绪时可能迟迟不回调。超时就直接普通跳转，
            // 绝不让一次点击因为转场截图石沉大海而毫无反应。
            val fallback = Runnable {
                if (!launched[0]) {
                    launched[0] = true
                    log("pixelcopy timeout -> normal start")
                    armed = false
                    resetSourceView()
                    lastResult = "PixelCopy 超时"
                    try {
                        act.startActivity(intent)
                        act.overridePendingTransition(0, 0)
                    } catch (t: Throwable) {
                    }
                }
            }
            handler.postDelayed(fallback, 420L)
            android.view.PixelCopy.request(act.window, r, bmp, { result ->
                log("pixelcopy result=" + result)
                if (launched[0]) {
                    return@request
                }
                launched[0] = true
                handler.removeCallbacks(fallback)
                if (result == android.view.PixelCopy.SUCCESS) {
                    setSourceView(sv, bmp)
                    launchManual(act, intent, r)
                } else {
                    bmp.recycle()
                    armed = false
                    resetSourceView()
                    lastResult = "PixelCopy 失败 " + result
                    act.startActivity(intent)
                    act.overridePendingTransition(0, 0)
                }
            }, handler)
            true
        } catch (t: Throwable) {
            lastResult = "PixelCopy 异常 " + t.javaClass.simpleName
            false
        }
    }

    private fun log(msg: String) {
        try {
            android.util.Log.i("MwOneTake", msg)
        } catch (t: Throwable) {
        }
    }

    /** 设备声明的 bounds 坐标系：只有明确写了 WINDOW 才用窗口坐标（第二段 token 优先）。 */
    private fun boundsUsesWindow(): Boolean {
        return try {
            val meta = ViewAnimationManager.getViewAnimationExtras()
                    ?.get(ViewAnimationExtras.EXTRA_BOUNDS)
            if (meta == null) {
                return false
            }
            val parts = meta.split("|")
            if (parts.size >= 2) {
                val token = parts[1].trim().uppercase()
                if (token == "SCREEN" || token == "WINDOW") {
                    return token == "WINDOW"
                }
            }
            meta.uppercase().contains("WINDOW")
        } catch (t: Throwable) {
            false
        }
    }

    private fun sourceRect(v: View): Rect {
        val loc = IntArray(2)
        if (boundsUsesWindow()) {
            v.getLocationInWindow(loc)
        } else {
            v.getLocationOnScreen(loc)
        }
        return Rect(loc[0], loc[1], loc[0] + v.width, loc[1] + v.height)
    }

    /**
     * Kit 返回落点。必须在 `finish()` 之前调用。
     *
     * <p>原生共享元素不需要：目标页 finish 时系统自己反向播放。
     */
    @JvmStatic
    fun overrideOnPause(activity: Activity) {
        if (!kitActive || kitOverrideDone || !supported()) {
            return
        }
        kitOverrideDone = true
        try {
            // 官方 Demo 的 onFinish 只传 backAnimType，bounds 由启动会话带过来
            val config = ViewAnimationConfig().setBackAnimType(ViewAnimationType.VIEW_ANIM_DEFAULT)
            ViewAnimationManager.overrideViewAnimationTransition(activity, config.toBundle())
        } catch (t: Throwable) {
        }
    }

    /**
     * 页面主动关闭（按钮、保存后退出）走这个。
     *
     * <p>必须用 `finishAfterTransition()`：`finish()` 不会反向播放共享元素，
     * 用户看到的就是硬切/普通窗口动画（官方文档明确要求前者）。
     */
    @JvmStatic
    fun finish(activity: Activity) {
        overrideOnPause(activity)
        if (kitActive) {
            // Kit 会话：返回动画已经交给 ROM，官方 Demo 就是 override 之后直接 finish；
            // 再走 finishAfterTransition 会和 Kit 的窗口动画抢同一场转场。
            activity.finish()
            return
        }
        // 手动缩略图：缩回卡片后再 finish，任何 ROM 都能看到反向动画
        if (playReturn(activity)) {
            return
        }
        activity.finish()
        activity.overridePendingTransition(0, 0)
    }

    /** 点击时卡片在窗口里的位置，目标页用它把缩略图放回原位。 */
    private val pendingRect = android.graphics.Rect()

    /** 云端 ui_onetake_ms：一场动画的时长（目标页读同一个值）。 */
    @Volatile
    private var animMs = 380

    /** 入场曲线来自主题 anim_easing：spring 用轻微回弹，其余用标准减速。 */
    @Volatile
    private var easeMode = "standard"

    private fun transitionInterpolator(): android.view.animation.Interpolator =
            if (easeMode == "spring") {
                android.view.animation.OvershootInterpolator(1.1f)
            } else {
                android.view.animation.DecelerateInterpolator(1.5f)
            }

    private fun readCloud() {
        animMs = try {
            (com.mineways.cloud.CloudFlags.str("ui_onetake_ms", "380").toIntOrNull() ?: 380)
                    .coerceIn(120, 800)
        } catch (t: Throwable) {
            380
        }
    }

    /** 云端开关 + 系统动画缩放都为真才做；关了就退回普通跳转。 */
    private fun cloudAllows(activity: Activity): Boolean {
        return try {
            if (com.mineways.cloud.CloudFlags.str("ui_onetake", "1") == "0") {
                return false
            }
            android.provider.Settings.Global.getFloat(activity.contentResolver,
                    android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        } catch (t: Throwable) {
            true
        }
    }

    /**
     * 目标页：把点击时的卡片截图做成整页缩略图。
     *
     * <p>不用系统 ActivityOptions：国产 ROM 对 app 的 activity transition 有各种拦截/改写，
     * 一旦不认就直接硬切，源码里还看不出原因。这里自己从卡片矩形缩放到全屏、页面同时淡入，
     * 返回再原路缩回去 —— 和 B 站那种「封面长大」是同一种视觉，但不依赖 ROM。
     */
    @JvmStatic
    fun attachTarget(act: Activity, name: String): Boolean {
        log("attachTarget: act=" + act.javaClass.simpleName + " name=" + name
                + " mine=" + sharedName + " bmp=" + pendingBitmap?.width + "x" + pendingBitmap?.height
                + " rect=" + pendingRect)
        if (name.isEmpty() || name != sharedName) {
            log("attachTarget: 名字不匹配")
            return false
        }
        val bmp = pendingBitmap
        if (bmp == null || bmp.isRecycled) {
            log("attachTarget: 没有截图")
            return false
        }
        val existing = targetOverlay?.get()
        if (existing != null && existing.isAttachedToWindow) {
            return true
        }
        if (targetAct?.get() === act) {
            // 同一个页面 onCreated/onResumed 各调一次，别叠两张缩略图
            return true
        }
        val rect = android.graphics.Rect(pendingRect)
        if (rect.isEmpty) {
            log("attachTarget: 矩形为空")
            return false
        }
        val content = act.findViewById<View>(android.R.id.content) as? android.view.ViewGroup
                ?: return false
        // 必须挂到 DecorView：content 的父容器是 ActionBarOverlayLayout，
        // 它只 measure content/actionBar 两个子 view，额外加进去的 ImageView 会是 0×0（不可见）。
        val host = act.window?.decorView as? android.view.ViewGroup ?: return false
        val iv = android.widget.ImageView(act)
        iv.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
        iv.setImageBitmap(bmp)
        iv.isClickable = false
        iv.isFocusable = false
        iv.alpha = 0f
        // 先按卡片原尺寸、原位置摆好：起手和卡片像素级对齐，再等比放大。
        // 以前是整屏 ImageView 配 scaleX/scaleY 两套比例，横向和纵向缩放不一样，画面被拉扁。
        val lp = android.widget.FrameLayout.LayoutParams(rect.width(), rect.height())
        lp.leftMargin = rect.left
        lp.topMargin = rect.top
        host.addView(iv, lp)
        targetOverlay = WeakReference(iv)
        targetRoot = WeakReference(content)
        targetAct = WeakReference(act)
        content.alpha = 0f
        // 兜底：万一预绘制没来（页面立刻被关掉等），页面不能一直是透明的
        iv.postDelayed({ if (content.alpha < 1f) content.alpha = 1f }, 900L)
        // 等页面完成第一次布局再起动画，否则拿不到 host 尺寸
        iv.viewTreeObserver.addOnPreDrawListener(object : android.view.ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                iv.viewTreeObserver.removeOnPreDrawListener(this)
                val hw = host.width.toFloat()
                val hh = host.height.toFloat()
                if (hw <= 0f || hh <= 0f || rect.width() <= 0 || rect.height() <= 0) {
                    log("attachTarget: preDraw host 尺寸为 0，放弃动画")
                    content.alpha = 1f
                    return true
                }
                val loc = IntArray(2)
                host.getLocationInWindow(loc)
                val startX = rect.left - loc[0]
                val startY = rect.top - loc[1]
                // 等比放大到铺满屏幕（取横竖较大倍率），不做非等比拉伸
                val s = Math.max(hw / rect.width(), hh / rect.height())
                val tx = (hw / 2f - (startX + rect.width() / 2f))
                val ty = (hh / 2f - (startY + rect.height() / 2f))
                log("attachTarget: preDraw host=" + hw + "x" + hh + " rect=" + rect + " scale=" + s + " t=" + tx + "," + ty)
                iv.alpha = 1f
                iv.animate()
                        .scaleX(s).scaleY(s).translationX(tx).translationY(ty)
                        .setDuration(animMs.toLong())
                        .setInterpolator(transitionInterpolator())
                        .withLayer()
                        .start()
                // 页面早一点开始淡入，避免大片黑底；卡片放大到尾段再让位
                content.animate().alpha(1f).setDuration(animMs.toLong())
                        .setInterpolator(transitionInterpolator()).start()
                iv.postDelayed({
                    if (iv.alpha > 0f) {
                        iv.animate().alpha(0f).setDuration(180L).start()
                    }
                }, animMs.toLong() - 40L)
                return true
            }
        })
        installBack(act)
        return true
    }

    /** 返回：缩略图原路缩回卡片，动画结束后再 finish，避免页面先消失。 */
    private fun playReturn(act: Activity): Boolean {
        log("playReturn: act=" + act.javaClass.simpleName + " overlay=" + (targetOverlay?.get() != null))
        val iv = targetOverlay?.get() ?: return false
        if (!iv.isAttachedToWindow) {
            return false
        }
        // 缩略图位图可能已被回收（内存预警 / 新一次截图替换）：放弃反向动画直接 finish，
        // 否则 ViewPropertyAnimator 起动画时会画到 recycled bitmap 直接崩。
        val dr = iv.drawable
        if (dr is android.graphics.drawable.BitmapDrawable) {
            val bm = dr.bitmap
            if (bm != null && bm.isRecycled) {
                return false
            }
        }
        val host = iv.parent as? android.view.ViewGroup ?: return false
        val rect = android.graphics.Rect(pendingRect)
        if (rect.isEmpty || host.width == 0 || host.height == 0) {
            return false
        }
        targetRoot?.get()?.let {
            it.animate().cancel()
            it.alpha = 0f
        }
        iv.animate().cancel()
        iv.alpha = 1f
        // 缩略图本来就是卡片尺寸/卡片位置，等比缩回 1 倍、位移归零即回到卡片
        iv.animate()
                .scaleX(1f)
                .scaleY(1f)
                .translationX(0f)
                .translationY(0f)
                .setDuration((animMs * 0.85f).toLong())
                .setInterpolator(transitionInterpolator())
                .withLayer()
                .withEndAction {
                    if (!act.isFinishing) {
                        act.finish()
                    }
                    act.overridePendingTransition(0, 0)
                }
                .start()
        return true
    }

    /** 目标页的返回键统一走反向动画；页面自己的返回回调（后注册）仍然优先。 */
    private fun installBack(act: Activity) {
        if (act is androidx.activity.ComponentActivity) {
            act.onBackPressedDispatcher.addCallback(act,
                    object : androidx.activity.OnBackPressedCallback(true) {
                        override fun handleOnBackPressed() {
                            if (playReturn(act)) {
                                return
                            }
                            isEnabled = false
                            act.onBackPressedDispatcher.onBackPressed()
                        }
                    })
        }
        // 很多工具页直接 extends Activity（不是 ComponentActivity），没有 dispatcher。
        // 在窗口回调上拦 BACK 键，按键/三键返回都能反向播放。
        val win = act.window ?: return
        val cb = win.callback ?: return
        if (cb is BackHook) {
            return
        }
        win.callback = BackHook(cb, act)
    }

    /** 窗口回调包装：拦截返回键，先播反向动画再放行。 */
    private class BackHook(
            private val inner: android.view.Window.Callback,
            private val act: Activity
    ) : android.view.Window.Callback by inner {
        override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
            if (event.keyCode == android.view.KeyEvent.KEYCODE_BACK
                    && event.action == android.view.KeyEvent.ACTION_UP
                    && playReturn(act)) {
                return true
            }
            return inner.dispatchKeyEvent(event)
        }
    }

    /**
     * 源页重新可见（从工具页返回）：转场结束后把代理复位，
     * 免得旧截图一直盖在列表行上，后续按压/换肤/云控改标题时对不上。
     */
    @JvmStatic
    fun onSourceResumed(activity: Activity) {
        val ref = sourceActivity?.get()
        if (ref == null || ref !== activity) {
            return
        }
        val v = sourceView ?: return
        val gen = sourceGen
        v.postDelayed({
            if (gen == sourceGen && sourceActivity?.get() === activity) {
                resetSourceView(v)
            }
        }, 520L)
    }

    /**
     * 金标联盟内存预警：让出转场用的卡片截图与目标页缩略图。
     *
     * <p>截图不做 recycle —— 它同时是首页代理卡片的绘制源，回收会让正在显示的行变黑；
     * 这里只断开引用，交给 GC 在无人引用时自然回收。代理卡片按常规路径复位。
     */
    @JvmStatic
    fun releaseMemory() {
        pendingBitmap = null
        armed = false
        started = false
        kitOverrideDone = false
        val overlay = targetOverlay?.get()
        val root = targetRoot?.get()
        val src = sourceView
        val proxy = proxyView?.get()
        targetOverlay = null
        targetRoot = null
        targetAct = null
        sourceView = null
        sourceActivity = null
        proxyView = null
        // 视图操作必须回主线程：预警广播是在独立线程上收到的
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            try {
                (overlay?.parent as? android.view.ViewGroup)?.removeView(overlay)
            } catch (t: Throwable) {
            }
            try {
                root?.alpha = 1f
            } catch (t: Throwable) {
            }
            try {
                src?.let { resetSourceView(it) }
            } catch (t: Throwable) {
            }
            try {
                (proxy?.parent as? android.view.ViewGroup)?.removeView(proxy)
            } catch (t: Throwable) {
            }
        }
    }

    /** 退出应用、切换根任务时强制收掉还没演完的动画。 */
    @JvmStatic
    fun cancel() {
        try {
            ViewAnimationManager.cancelCurrentViewAnimation()
        } catch (t: Throwable) {
        }
    }

    /** 默认回退动画。 */
    @JvmStatic
    fun fadeOutType(): Int = ViewAnimationType.VIEW_ANIM_FADE_OUT
}
