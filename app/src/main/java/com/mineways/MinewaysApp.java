package com.mineways;

import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.Writer;

/**
 * 全局应用入口。
 * <p/>
 * 负责安装全局未捕获异常处理器：无论哪个功能（导出 / 世界信息 / Shizuku 导入 / Chunker 转换……）
 * 在哪个线程上出错，只要线程没有自己的异常处理器，都会被这里捕获，并把完整的错误堆栈
 * 自动复制到系统剪贴板，方便用户直接粘贴反馈。随后继续交给系统默认处理器处理，
 * 不吞掉崩溃本身，保留原有行为。
 */
/**
 * 注意：这里刻意<b>不</b>使用 RFIX 的 @ApplicationProxy 注解。
 *
 * <p>原版 MagicLoader 的 Application 是 me.nnfyls，没有代理层。RFIX 生成的
 * MinewaysProxyApplication 会在 attachBaseContext 里替换 ClassLoader，
 * 导致 :game 进程里 XAL native 的 JNI FindClass 从被替换的 ClassLoader
 * 解析不到 BrowserLaunchActivity 的方法 —— 签名桥接装在原 ClassLoader 上，
 * 补丁在线程里失配，登录在进入 Java 层之前就失败（Mushroom）。
 *
 * <p>去掉注解后 Manifest 直接指向本类，ClassLoader 与原版一致。
 * 代价是 RFIX 自动代理不再生效；热修复的增量能力让位于授权链路。
 */
public class MinewaysApp extends Application {

    // ── 插件「识别当前功能并看教程」用：记录最后停留的功能页与前后台状态 ─────────
    /** 最后 resume 的 Activity 简单类名（如 ExportActivity）。 */
    public static volatile String lastActivity = "";
    /** 主进程是否有 Activity 处于 resumed（前台）。 */
    public static volatile boolean foreground = false;
    /** 状态写入时间（毫秒），用于判断是否为「刚离开」的有效状态。 */
    public static volatile long lastActivityAt = 0L;
    private static final String PROBE_PREFS = "aff_probe_state";
    private static final String K_LAST_ACTIVITY = "last_activity";
    private static final String K_LAST_AT = "last_at";

    /** 供插件桥读取：当前功能页状态（进程存活即 true，last 为最后停留页）。 */
    public static String probeState(android.content.Context c) {
        String last = lastActivity;
        long at = lastActivityAt;
        if (last.isEmpty() && c != null) {
            android.content.SharedPreferences sp =
                    c.getSharedPreferences(PROBE_PREFS, MODE_PRIVATE);
            last = sp.getString(K_LAST_ACTIVITY, "");
            at = sp.getLong(K_LAST_AT, 0L);
        }
        org.json.JSONObject o = new org.json.JSONObject();
        try {
            o.put("alive", true);            // 能调到这里说明进程活着
            o.put("foreground", foreground);
            o.put("lastActivity", last == null ? "" : last);
            o.put("lastAt", at);
            o.put("fresh", at > 0 && System.currentTimeMillis() - at < 30L * 60L * 1000L);
        } catch (Throwable ignored) {
        }
        return o.toString();
    }

    /**
     * 是否游戏进程（:game）。
     *
     * <p>原版 MagicLoader 的 Application 就是 {@code me.nnfyls}（签名伪装类本身），
     * :game 进程里除了签名桥接之外没有任何宿主初始化。宿主这边挂的是
     * MinewaysProxyApplication，会在 Application 生命周期里跑云控 / 内存守卫 /
     * 日志 / WebView 代理 / ActivityLifecycleCallbacks 等一整套东西，这些都可能
     * 干扰 XAL 的 JNI 初始化和登录页（Mushroom）。因此 :game 进程严格按原版行为：
     * 只装签名桥接，其余全部跳过。
     */
    private static boolean isGameProcess() {
        try {
            String pn = android.app.Application.getProcessName(); // API 28+
            if (pn != null && pn.endsWith(":game")) return true;
        } catch (Throwable ignored) {
        }
        try {
            // API 26/27 兼容：ActivityThread.currentProcessName()
            Class<?> at = Class.forName("android.app.ActivityThread");
            String pn = (String) at.getMethod("currentProcessName").invoke(null);
            if (pn != null && pn.endsWith(":game")) return true;
        } catch (Throwable ignored) {
        }
        return false;
    }

    @Override
    protected void attachBaseContext(Context base) {
        // ── :game 进程的 WebView 数据目录后缀（必须在任何 WebView 使用之前）────────
        // 宿主主进程在大量界面里用 WebView（Blockbench / AR / 公告 / 预览…），
        // 而 XAL 的登录页也在 :game 进程里创建 WebView。两个进程共用同一个
        // WebView 数据目录时，Android 会直接抛：
        //   RuntimeException: Using WebView from more than one process at once
        //   with the same data directory is not supported
        // 表现就是点登录 →「正在查找 Microsoft 服务器」→ 进程闪退。
        // 原版 MagicLoader 只有 :game 一个进程用 WebView，所以不需要这一步。
        if (isGameProcess()) {
            try {
                if (Build.VERSION.SDK_INT >= 28) {
                    android.webkit.WebView.setDataDirectorySuffix("game");
                }
                Log.i("MwXal", ":game 进程：WebView 数据目录后缀已设为 game");
            } catch (Throwable t) {
                Log.w("MwXal", ":game 进程设置 WebView 数据目录后缀失败", t);
            }
            // 基线探针：此刻游戏 APK 的 dex 还没进 pathList，只导路径不装载类。
            // 用来对比「装载前后」dex 路径有没有真的加上游戏那一项。
            try {
                com.mineways.magicloader.GameClassProbe.run(base, "attach", false);
            } catch (Throwable t) {
                Log.w("MwProbe", ":game 基线探针失败", t);
            }
        }

        // 破解注入开关：files/no_crack_injection 存在时，只走光影/菜单注入，
        // 不装 me.nnfyls 签名桥接 —— 游戏以官方身份走自己的 XAL 登录。
        // 用文件而不是 SharedPreferences：此刻 Application 还没 attach，
        // 偏好读不到，但 getFilesDir() 可用。
        boolean skipCrack = false;
        try {
            skipCrack = new java.io.File(base.getFilesDir(), "no_crack_injection").exists();
        } catch (Throwable t) {
            Log.w("MinewaysGlobalError", "读取破解注入标记失败，按开启处理", t);
        }
        if (!skipCrack) {
            // 身份对齐（GC）桥接必须在任何组件创建前、且在所有 Android 版本上完成。
            // me.nnfyls 的 static{} -> killPM() 依赖 Parcelable.Creator 替换 + 反射清缓存，
            // 这些机制在 API 21+ 全部可用；原先的 SDK_INT>=29 门槛会让 Android 9 及以下
            // 完全跳过签名伪装，导致授权链路能打开登录页但账号校验不通过。
            try {
                Class.forName("me.nnfyls");
            } catch (Throwable t) {
                Log.w("MinewaysGlobalError", "MagicLoader signature bridge init failed", t);
            }
        } else {
            Log.i("MwXal", "破解注入已关闭：跳过 me.nnfyls 签名桥接（保留光影/菜单）");
        }
        super.attachBaseContext(base);
        if (isGameProcess()) {
            Log.i("MwXal", ":game 进程：仅装载签名桥接，跳过宿主 Application 初始化");
            return;
        }
        // 已移除 @ApplicationProxy，代理层不存在，RFIX 的补丁加载不能在这里走。
        // 保留调用但它内部会因缺少代理而安全跳过；用 try 包住避免影响启动。
        try {
            com.mineways.hotfix.ShiplyHotfix.init(this);
        } catch (Throwable t) {
            Log.w("MinewaysGlobalError", "RFIX init skipped (no proxy)", t);
        }
    }

    private static final String TAG = "MinewaysGlobalError";
    private static final String CLIP_LABEL = "MinewaysError";

    /** 前台 Activity 计数：到 0 表示用户已经离开软件。 */
    private int started;

    /** 离开软件时按「有权限就开」的约定挂系统悬浮条；回前台立刻收起。 */
    private void overlayOnBackground() {
        try {
            if (!com.mineways.music.MusicCtl.active()) return;
            if (!com.mineways.music.MusicSources.overlayOn(this)) return;
            if (!com.mineways.music.MusicSources.backgroundAllowed(this)) return;
            if (Build.VERSION.SDK_INT >= 23
                    && !android.provider.Settings.canDrawOverlays(this)) {
                return;   // 没给「显示在其他应用上层」就不打扰
            }
            com.mineways.music.MusicOverlay.start(this);
        } catch (Throwable t) {
            Log.w(TAG, "overlay start failed", t);
        }
    }

    /** 本进程是否已经拾取过待展示的错误日志（只弹一次）。 */
    private boolean pickedUp = false;

    @Override
    public void onCreate() {
        super.onCreate();

        // :game 进程对齐原版：原版 Application=me.nnfyls，没有任何宿主初始化。
        // 云控 / 内存守卫 / 日志 / WebView 代理 / 生命周期回调在这里全部不装。
        if (isGameProcess()) {
            // 崩溃栈落盘：:game 进程不装宿主那一整套初始化，但异常必须留下证据，
            // 否则登录闪退只能靠猜。写到 files/blender/last_crash.txt，
            // 启动器的「查看上次崩溃」读的就是这个文件。
            installCrashRecorder();
            Log.i("MwXal", ":game 进程：跳过宿主 onCreate 初始化（与原版 MagicLoader 一致）");
            return;
        }

        // 金标联盟（ITGSA）公平运行内存机制：系统 TRIM / KILL 广播，越早注册越不会漏
        com.mineways.ItgsaMemoryGuard.install(this);

        // 跟随系统深浅色模式（若用户在「界面与主题」中显式选择了皮肤底色，仍优先尊重用户皮肤）
        try {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
            com.mineways.ui.MwTokens.syncSystemDark(this);
        } catch (Throwable ignored) {
        }

        // 创作账本历史回填：把已有的启动次数/聊天时间戳/广场下载等折算成估算种子（只跑一次，后台线程）
        try { com.mineways.stats.LedgerBackfill.runOnce(this); } catch (Throwable ignored) {}

        /*
         * 先把功能清单登记进门面，再启动云端配置。顺序反过来的话，解析器面对一张空清单，
         * 每一条 id= 都会报「找不到功能」，那些假错误会留在关于页面板上，看起来像配置写坏了。
         */
        // 机型/包名云控条件要用的包列表：在任何界面/配置求值之前注入。
        // 安装/卸载后立刻失效缓存并重建界面，ui_hide_*_pkgs 不必等重启。
        com.mineways.cloud.PkgProbe.init(this);
        try {
            IntentFilter pkgFilter = new IntentFilter();
            pkgFilter.addAction(Intent.ACTION_PACKAGE_ADDED);
            pkgFilter.addAction(Intent.ACTION_PACKAGE_REMOVED);
            pkgFilter.addAction(Intent.ACTION_PACKAGE_REPLACED);
            pkgFilter.addAction(Intent.ACTION_PACKAGE_CHANGED);
            pkgFilter.addDataScheme("package");
            ContextCompat.registerReceiver(this, new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    com.mineways.cloud.CloudCatalog.onPackagesChanged();
                }
            }, pkgFilter, ContextCompat.RECEIVER_NOT_EXPORTED);
        } catch (Throwable ignored) {
        }
        com.mineways.home.HomeIndex.register(MainActivity.rows(this), MainActivity.catRows());
        // 棱镜玩机的功能表也登记进门面：云端才能用 FEAT hide/disable/label/pin 统一控制，
        // 而不是只认 prism_<id> 这种私有键。同样必须早于 CloudCatalog.init。
        com.mineways.prism.PrismFeatures.registerCloud();

        /*
         * 云端功能目录在这里启动：Application 先于所有 Activity，任何入口（更新门槛页、
         * 云控门槛页、工具箱）都绕不过它。之前挂在 MainActivity.onCreate 上，
         * 出现过"提示和效果都没有"的真机现象，挪到这里最稳。
         */
        com.mineways.cloud.CloudCatalog.init(this);

        /*
         * 统一后台任务调度中心：读回上次的任务记录（被杀时还标着进行中的改判「已中断」）并建工作线程池。
         * 必须在云控初始化之后：并发数、前台开关都从云控旗标读。
         */
        com.mineways.jobs.JobCenter.init(this);

        // 插件系统：读回注册表、清理中断残留、执行云控 plugin_block 强制下架，并投影到 LocalFeatures
        try {
            com.mineways.plugin.PluginManager.get(this).init();
        } catch (Throwable ignored) {
        }
        try {
            com.mineways.plugin.PluginManager.dispatchEvent(this, "app_start", "");
        } catch (Throwable ignored) {
        }

        /*
         * 统一视觉内核挂在 Application 的生命周期上，而不是每个 Activity 里各调一次：
         * 二十多个工具页各自手搓样式，逐个接线一定会漏，漏掉的页面就还是「一眼安卓」。
         * 必须在 CloudCatalog.init 之后注册——重写要读云控的 ui_* 参数。
         */
        com.mineways.ui.MwChrome.install(this);

        /*
         * 日志只有一个出口：files/logs（app.log 流水 + last-error.txt 最近一次错误）。
         * 装兜底处理器 + 绑定 application context，所有模块都往这里写、都用 AppLog 的复制实现。
         * 必须在任何可能出错的东西之前（CloudCatalog/MwChrome 之后、界面之前）。
         */
        com.mineways.AppLog.bind(this);
        com.mineways.AppLog.init(this);

        registerActivityLifecycleCallbacks(new android.app.Application.ActivityLifecycleCallbacks() {
            @Override
            public void onActivityResumed(android.app.Activity activity) {
                // 插件「识别当前功能」状态：记录最后停留页与前后台
                try {
                    // 记全类名：不同包可能有同名 Activity（如 com.mineways.MainActivity 与
                    // com.mineimator.app.MainActivity），simpleName 会误判。插件侧兼容取最后一段。
                    String name = activity.getClass().getName();
                    lastActivity = name;
                    lastActivityAt = System.currentTimeMillis();
                    foreground = true;
                    getSharedPreferences(PROBE_PREFS, MODE_PRIVATE).edit()
                            .putString(K_LAST_ACTIVITY, name)
                            .putLong(K_LAST_AT, lastActivityAt).apply();
                } catch (Throwable ignored) {
                }
                /*
                 * 任何入口（更新门槛页/云控页/首页/工具页）第一次回到前台时，
                 * 把上一轮没看过的错误日志弹出来并自动复制 —— 不依赖具体哪个 Activity。
                 */
                if (!pickedUp) {
                    pickedUp = true;
                    com.mineways.AppLog.pickup(activity);
                }
                com.mineways.cloud.CloudCatalog.setUi(activity);
                /*
                 * 网页工具的稳定访问：把本进程 WebView 的流量接到本机代理（自带 HTTPDNS）。
                 * 放在每次 resume 上，是为了让云控的 net_proxy_off 能中途生效，不用重启 App。
                 */
                com.mineways.net.WebViewProxy.sync(activity);
                /*
                 * 插件 / 主题包对原生界面的改写：整棵 View 树 + 悬浮贴图。
                 * 挂在这里是为了「任意页面都能改」—— 页面自己不用写一行代码。
                 */
                com.mineways.plugin.PluginUi.applyToActivity(activity);
                // 全界面插槽条：slot:global.bottom / slot:<Activity>.bottom
                com.mineways.plugin.PluginSlotOverlay.attach(activity);
                // 主题自定义绘制层：主题 JSON / JS 令牌里的 backdrop（HTML 或 JS，自绘背景与动画）
                com.mineways.plugin.PluginBackdrop.attach(activity);
                // 原生 Java 页接管（contributes.pages type=native）：插件以原生 View 树原位替换目标页
                com.mineways.plugin.NativePageHost.onHostResumed(activity);
            }

            @Override
            public void onActivityCreated(android.app.Activity activity, android.os.Bundle saved) {
                try { com.mineways.plugin.NativePageHost.onHostCreated(activity); } catch (Throwable ignored) {}
            }

            @Override
            public void onActivityStarted(android.app.Activity activity) {
                started++;
                if (started == 1) {
                    // 回到软件里：系统条收起，改用应用内那条
                    com.mineways.music.MusicOverlay.stop(MinewaysApp.this);
                }
            }

            @Override
            public void onActivityPaused(android.app.Activity activity) {
                foreground = false;
                try { com.mineways.plugin.NativePageHost.onHostPaused(activity); } catch (Throwable ignored) {}
            }

            @Override
            public void onActivityStopped(android.app.Activity activity) {
                started = Math.max(0, started - 1);
                if (started == 0) {
                    overlayOnBackground();
                }
            }

            @Override
            public void onActivitySaveInstanceState(android.app.Activity activity, android.os.Bundle out) {
            }

            @Override
            public void onActivityDestroyed(android.app.Activity activity) {
                com.mineways.plugin.PluginBackdrop.remove(activity);
                try { com.mineways.plugin.NativePageHost.onHostDestroyed(activity); } catch (Throwable ignored) {}
            }
        });

        final Thread.UncaughtExceptionHandler defaultHandler =
                Thread.getDefaultUncaughtExceptionHandler();

        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            // 0) 插件崩溃钩子：先给插件一次记录 / 上报的机会（异步、尽力而为，不阻断原流程）
            try { com.mineways.plugin.PluginHooks.crash(this, throwable, thread); } catch (Throwable ignored) {}
            // 0) 落盘：闪退后用户还能在应用里看到堆栈（剪贴板会被别的东西覆盖）
            writeCrashToFile(throwable, thread);

            // 1) 无论什么功能、什么线程出错，都复制到剪贴板
            copyErrorToClipboard(throwable);

            // 2) 通知用户错误已复制
            notifyErrorCopied(this);

            // 3) 尽量透传系统默认处理器，保留崩溃对话框与原有行为
            if (defaultHandler != null) {
                defaultHandler.uncaughtException(thread, throwable);
            } else {
                // 兜底：兜不住也至少记入日志
                Log.e(TAG, "Uncaught exception on " + thread.getName(), throwable);
                throwable.printStackTrace();
            }
        });
    }

    /**
     * :game 进程专用的崩溃记录器。
     *
     * <p>只落盘，不弹 Toast / 不写剪贴板（游戏进程弹提示会盖在游戏画面上），
     * 其余行为原样透传给系统默认处理器，保持崩溃对话框与进程退出不变。
     */
    private void installCrashRecorder() {
        final Thread.UncaughtExceptionHandler def =
                Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            writeCrashToFile(throwable, thread);
            if (def != null) {
                def.uncaughtException(thread, throwable);
            }
        });
    }

    /** 闪退日志落盘位置（Blender 页有「查看上次崩溃」按钮读它）。 */
    public static java.io.File crashFile(Context c) {        final java.io.File dir = new java.io.File(c.getFilesDir(), "blender");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        return new java.io.File(dir, "last_crash.txt");
    }

    /** 把异常堆栈写到私有目录（失败不抛）。 */
    private void writeCrashToFile(Throwable throwable, Thread thread) {
        try {
            Writer writer = new StringWriter();
            PrintWriter pw = new PrintWriter(writer);
            pw.println("时间：" + new java.util.Date());
            pw.println("线程：" + (thread == null ? "?" : thread.getName()));
            pw.println("版本：" + getPackageManager().getPackageInfo(getPackageName(), 0).versionName);
            pw.println();
            throwable.printStackTrace(pw);
            pw.flush();
            final byte[] bytes = writer.toString().getBytes("UTF-8");
            try (java.io.FileOutputStream out = new java.io.FileOutputStream(crashFile(this), false)) {
                out.write(bytes);
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        try {
            com.mineways.ui.MwTokens.syncSystemDark(this);
        } catch (Throwable ignored) {
        }
    }

    /** 把异常的完整堆栈写入系统剪贴板。 */
    private void copyErrorToClipboard(Throwable throwable) {
        try {
            Writer writer = new StringWriter();
            PrintWriter pw = new PrintWriter(writer);
            throwable.printStackTrace(pw);
            pw.flush();
            String text = writer.toString();

            ClipboardManager cm =
                    (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText(CLIP_LABEL, text));
            }
        } catch (Throwable ignored) {
            // 剪贴板不可用时静默失败，不影响崩溃原始行为
        }
    }

    /** 在主线程上提示用户错误已复制到剪贴板。 */
    private void notifyErrorCopied(Context context) {
        try {
            new Handler(Looper.getMainLooper()).post(() ->
                    Toast.makeText(context, "出错了，错误信息已自动复制到剪贴板", Toast.LENGTH_LONG).show());
        } catch (Throwable ignored) {
            // Toast 失败不影响剪贴板复制
        }
    }
}