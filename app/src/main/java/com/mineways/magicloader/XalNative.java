package com.mineways.magicloader;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.List;

/**
 * XAL 原生库兜底加载器。
 *
 * <p>背景：{@code com.microsoft.xal.browser.BrowserLaunchActivity} 的
 * {@code checkIsLoaded()} 是 native 方法，必须由 {@code libXAL} 在
 * <b>本 classloader</b> 下注册才能解析。
 *
 * <p>宿主用 {@code System.load(绝对路径)} 按 {@code DT_NEEDED} 闭包加载游戏 so，
 * 但 XAL 原生库是运行时 {@code dlopen} 的，不在闭包里，因此登录页一创建就
 * {@code UnsatisfiedLinkError}，原版 XAL 逻辑随即走
 * "Native code not loaded, restarting main app" 分支 —— 表现就是点登录后
 * 游戏闪一下重启、WebView 从不出现、最终弹 Mushroom。
 *
 * <p>本类在检测失败后按符号名反查暂存目录里的 .so，用宿主 classloader 主动
 * {@code System.load}，把 JNI 注册补上。按符号扫描而不是按文件名，是为了不依赖
 * 具体版本把 XAL 编进哪个库（libXAL.so / libminecraftpe.so / 合并进主库都能命中）。
 */
public final class XalNative {

    private static final String TAG = "MwXal";

    /** XAL 登录页的 JNI 入口符号，.dynstr 里是明文字节，直接扫即可。 */
    private static final String SYMBOL =
            "Java_com_microsoft_xal_browser_BrowserLaunchActivity_checkIsLoaded";

    /**
     * RegisterNatives 用的特征串：libminecraftpe.so 里 XAL 的 checkIsLoaded
     * 不是导出符号，而是 JNI_OnLoad/RegisterNatives 动态注册的，
     * 因此在 .rodata 里只留下类名和短名两个明文串。
     */
    private static final String XAL_CLASS =
            "com/microsoft/xal/browser/BrowserLaunchActivity";

    private static final String XAL_METHOD = "checkIsLoaded";

    /** 1DS telemetry 原生库的 JNI 入口符号。 */
    private static final String ONE_DS_SYMBOL =
            "Java_com_microsoft_applications_events_HttpClient_createClientInstance";

    private static final int CHUNK = 4 * 1024 * 1024;
    private static final int OVERLAP = 256;

    private static volatile Boolean resolved;

    private XalNative() {
    }

    /** 返回 true 表示至少成功 load 了一个带 XAL 符号的库（不代表 checkIsLoaded 一定通）。 */
    public static boolean ensure(Context context) {
        if (Boolean.TRUE.equals(resolved)) {
            return true;
        }
        if (context == null) {
            Log.w(TAG, "ensure: context 为空，跳过");
            return false;
        }

        List<File> dirs = candidateDirs(context);
        StringBuilder report = new StringBuilder();
        boolean any = false;

        for (File dir : dirs) {
            if (dir == null || !dir.isDirectory()) {
                continue;
            }
            List<File> libs = new ArrayList<>();
            collect(dir, libs, 0);
            report.append("[").append(dir.getAbsolutePath()).append("] ").append(libs.size()).append(" 个 so；");
            for (File lib : libs) {
                String name = lib.getName();
                // 三种命中方式，缺一不可（之前只判第 2 种，所以永远命不中）：
                //   1) 主库：现代版本的 XAL native 就编在 libminecraftpe.so 里，
                //      由 JNI_OnLoad 的 RegisterNatives 注册，so 里**没有**
                //      Java_*_checkIsLoaded 导出符号，只能按库名认。
                //   2) 独立 XAL 库：导出 Java_*_checkIsLoaded。
                //   3) 其它小库：按 RegisterNatives 留下的两个明文串认。
                boolean mainCarrier = name.startsWith("libminecraftpe")
                        || name.startsWith("libxal") || name.startsWith("libXAL")
                        || name.equals("libXAL.so");
                boolean hit = mainCarrier
                        || containsSymbol(lib, SYMBOL)
                        || containsAll(lib, XAL_CLASS, XAL_METHOD);
                if (!hit) {
                    continue;
                }
                try {
                    System.load(lib.getAbsolutePath());
                    Log.i(TAG, "已加载 XAL 原生库：" + lib.getAbsolutePath()
                            + (mainCarrier ? "（主库，JNI_OnLoad 注册）" : ""));
                    any = true;
                } catch (UnsatisfiedLinkError e) {
                    // 已被其它 classloader 打开时 ART 会抛这个，说明注册已绑在别处，无法补救
                    Log.w(TAG, "加载失败 " + lib.getName() + "：" + e.getMessage());
                } catch (Throwable t) {
                    Log.w(TAG, "加载异常 " + lib.getName() + "：" + t);
                }
            }
        }

        Log.i(TAG, "扫描结果：" + report);

        if (!any) {
            // 符号扫描没命中时，再按常见库名走一次 loadLibrary（走应用 lib 目录搜索）
            String[] names = {"XAL", "xal", "minecraftpe", "HttpClient"};
            for (String name : names) {
                try {
                    System.loadLibrary(name);
                    Log.i(TAG, "已通过 loadLibrary 加载：" + name);
                    any = true;
                } catch (Throwable ignored) {
                }
            }
        }

        if (any) {
            resolved = Boolean.TRUE;
        }
        return any;
    }

    /** 自检页用：报告暂存目录里哪些 so 带 XAL 的 JNI 符号。 */
    /**
     * 在游戏进程里自证「XAL native 到底能不能用」。
     *
     * <p>动机：实测发现 {@code initializeXboxLive} 从未被 native 调用，而登录页
     * {@code BrowserLaunchActivity} 也从未创建。要么 native 判定 XAL 不可用直接跳过，
     * 要么调用点根本在别处。这里在 {@code :game} 进程的 onCreate 里主动做两件事：
     * <ol>
     *   <li>跑一次 {@link #ensure(Context)}，看宿主兜底加载能不能成功；</li>
     *   <li>反射调用 {@code BrowserLaunchActivity.checkIsLoaded()}，这个 native 方法
     *       在原版里就是「XAL 原生库是否已注册」的判定点，抛 UnsatisfiedLinkError 即未注册。</li>
     * </ol>
     * 两条结果都写进 xal_java.log（[TRACE] 前缀），不依赖任何猜测。
     */
    public static void diagnose(Context context) {
        try {
            XalHttpLog.trace("XAL diagnose: ensure() = " + ensure(context));
        } catch (Throwable t) {
            XalHttpLog.trace("XAL diagnose: ensure() 异常 " + t.getClass().getSimpleName());
        }
        try {
            Class<?> cls = Class.forName("com.microsoft.xal.browser.BrowserLaunchActivity");
            java.lang.reflect.Method m = cls.getDeclaredMethod("checkIsLoaded");
            m.setAccessible(true);
            m.invoke(null);
            XalHttpLog.trace("XAL diagnose: checkIsLoaded() 调用成功 → XAL native 已注册");
        } catch (java.lang.reflect.InvocationTargetException e) {
            Throwable cause = e.getCause();
            XalHttpLog.trace("XAL diagnose: checkIsLoaded() 抛出 "
                    + (cause == null ? "未知" : cause.getClass().getSimpleName() + ": " + cause.getMessage()));
        } catch (Throwable t) {
            XalHttpLog.trace("XAL diagnose: checkIsLoaded() 不可调用 " + t.getClass().getSimpleName());
        }
    }

    public static String describe(Context context) {
        if (context == null) {
            return "XAL 原生库：无上下文";
        }
        int total = 0;
        StringBuilder hits = new StringBuilder();
        for (File dir : candidateDirs(context)) {
            if (dir == null || !dir.isDirectory()) {
                continue;
            }
            List<File> libs = new ArrayList<>();
            collect(dir, libs, 0);
            total += libs.size();
            for (File lib : libs) {
                // 主库一律按名字判定：XAL native 由 JNI_OnLoad 的 RegisterNatives
                // 注册，so 里没有 Java_*_checkIsLoaded 导出符号，做内容扫描只会误判成
                // 「未找到」。之前用 >80MB 当门槛，新版主库降到 80MB 以下就漏了。
                String name = lib.getName();
                boolean bigMainLib = name.startsWith("libminecraftpe");
                if (bigMainLib) {
                    if (hits.length() > 0) {
                        hits.append('、');
                    }
                    hits.append(name).append("（内置 XAL native）");
                    continue;
                }
                // 小库才做内容扫描：XAL 的 checkIsLoaded 是 RegisterNatives 动态注册的，
                // so 里只有类名和短名两个字符串，没有 Java_xxx_checkIsLoaded 导出符号。
                // 两个特征串同时出现才算命中，单次读取同时判定。
                if (!containsAll(lib, XAL_CLASS, XAL_METHOD)) {
                    continue;
                }
                if (hits.length() > 0) {
                    hits.append('、');
                }
                hits.append(name);
            }
        }
        if (hits.length() == 0) {
            return "XAL 原生库：未找到（已扫 " + total + " 个 so）";
        }
        return "XAL 原生库：" + hits + "（RegisterNatives）";
    }

    /**
     * 1DS telemetry（MAESDK）原生库兜底加载。
     *
     * <p>原版 {@code XalInitTelemetry.initOneDS} 的第一步就是
     * {@code System.loadLibrary(<1DS 库名>)}（库名在游戏里被混淆成常量表，
     * 每个版本都会变），第二步 {@code new HttpClient(context)}。宿主把整个方法
     * 挖成了空实现，于是 XAL 初始化拿不到 telemetry 客户端，登录在进入 Java
     * 层之前就失败（表现为秒弹 Mushroom、XalLogger 零输出）。
     *
     * <p>这里不猜库名，直接按 JNI 符号反查：哪个 so 导出了
     * {@code Java_com_microsoft_applications_events_HttpClient_createClientInstance}
     * 就是 1DS 库。
     */
    public static boolean ensureOneDs(Context context) {
        return ensureBySymbol(context, ONE_DS_SYMBOL, "1DS");
    }

    private static boolean ensureBySymbol(Context context, String symbol, String label) {
        if (context == null) {
            return false;
        }
        for (File dir : candidateDirs(context)) {
            if (dir == null || !dir.isDirectory()) {
                continue;
            }
            List<File> libs = new ArrayList<>();
            collect(dir, libs, 0);
            for (File lib : libs) {
                if (!containsSymbol(lib, symbol)) {
                    continue;
                }
                try {
                    System.load(lib.getAbsolutePath());
                    Log.i(TAG, label + " 原生库已加载：" + lib.getName());
                    return true;
                } catch (UnsatisfiedLinkError e) {
                    Log.w(TAG, label + " 加载失败 " + lib.getName() + "：" + e.getMessage());
                } catch (Throwable t) {
                    Log.w(TAG, label + " 加载异常 " + lib.getName() + "：" + t);
                }
            }
        }
        Log.w(TAG, label + " 原生库未找到");
        return false;
    }

    private static List<File> candidateDirs(Context context) {
        List<File> dirs = new ArrayList<>();
        try {
            String nativeDir = context.getApplicationInfo().nativeLibraryDir;
            if (nativeDir != null) {
                dirs.add(new File(nativeDir));
            }
        } catch (Throwable ignored) {
        }
        try {
            // 游戏本体的 so 实际是从 com.mojang.minecraftpe 的安装目录被
            // GameLibraries 直接 System.load 的（logcat 里 caller 是 base.apk!classes12.dex），
            // 并不会先落到 code_cache/game-libs。只扫宿主自己的 nativeLibraryDir
            // 会永远报「未找到（已扫 24 个 so）」，把人往库没解压的死胡同带。
            android.content.pm.ApplicationInfo ai = context.getPackageManager()
                    .getApplicationInfo("com.mojang.minecraftpe", 0);
            if (ai != null && ai.nativeLibraryDir != null) {
                dirs.add(new File(ai.nativeLibraryDir));
            }
        } catch (Throwable ignored) {
        }
        try {
            // 关键：LibraryStage 的暂存根是 getCodeCacheDir()/game-libs/<version>/<timestamp>/，
            // 不是 filesDir/game-libs。之前只扫 filesDir 所以只看到宿主自己的 24 个 so。
            dirs.add(new File(context.getCodeCacheDir(), "game-libs"));
            File files = context.getFilesDir();
            dirs.add(new File(files, "game-libs"));
            dirs.add(new File(files, "magic"));
            dirs.add(files);
        } catch (Throwable ignored) {
        }
        return dirs;
    }

    private static void collect(File dir, List<File> out, int depth) {
        if (depth > 4) {
            return;
        }
        File[] children = dir.listFiles();
        if (children == null) {
            return;
        }
        for (File f : children) {
            if (f.isDirectory()) {
                collect(f, out, depth + 1);
            } else if (f.getName().endsWith(".so")) {
                out.add(f);
            }
        }
    }

    /** 分块扫描 ELF，避免把 200MB 的 libminecraftpe.so 整个读进内存。 */
    /** 单次顺序读取，同时判定多个特征串是否全部出现（命中即提前退出）。 */
    private static boolean containsAll(File file, String... needles) {
        if (file.length() < 4096) {
            return false;
        }
        byte[][] pats = new byte[needles.length][];
        boolean[] found = new boolean[needles.length];
        int remaining = needles.length;
        for (int i = 0; i < needles.length; i++) {
            pats[i] = needles[i].getBytes();
        }
        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile(file, "r");
            byte[] buf = new byte[CHUNK + OVERLAP];
            long offset = 0;
            int carry = 0;
            while (true) {
                raf.seek(offset);
                int read = raf.read(buf, carry, CHUNK);
                if (read <= 0) {
                    return remaining == 0;
                }
                int total = carry + read;
                for (int i = 0; i < pats.length; i++) {
                    if (!found[i] && indexOf(buf, total, pats[i]) >= 0) {
                        found[i] = true;
                        remaining--;
                    }
                }
                if (remaining == 0) {
                    return true;
                }
                int keep = Math.min(OVERLAP, total);
                System.arraycopy(buf, total - keep, buf, 0, keep);
                carry = keep;
                offset += read;
            }
        } catch (Throwable t) {
            return false;
        } finally {
            if (raf != null) {
                try {
                    raf.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static boolean containsSymbol(File file, String symbol) {
        if (file.length() < 4096) {
            return false;
        }
        byte[] needle = symbol.getBytes();
        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile(file, "r");
            byte[] buf = new byte[CHUNK + OVERLAP];
            long offset = 0;
            int carry = 0;
            while (true) {
                raf.seek(offset);
                int read = raf.read(buf, carry, CHUNK);
                if (read <= 0) {
                    return false;
                }
                int total = carry + read;
                if (indexOf(buf, total, needle) >= 0) {
                    return true;
                }
                // 尾部 OVERLAP 字节留到下一轮，避免符号被块边界切断
                int keep = Math.min(OVERLAP, total);
                System.arraycopy(buf, total - keep, buf, 0, keep);
                carry = keep;
                offset += read;
            }
        } catch (Throwable t) {
            return false;
        } finally {
            if (raf != null) {
                try {
                    raf.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static int indexOf(byte[] hay, int len, byte[] needle) {
        int last = len - needle.length;
        outer:
        for (int i = 0; i <= last; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (hay[i + j] != needle[j]) {
                    continue outer;
                }
            }
            return i;
        }
        return -1;
    }
}
