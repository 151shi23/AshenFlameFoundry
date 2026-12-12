package com.mineways.magicloader;

import android.content.Context;
import android.os.Build;
import android.util.Log;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 游戏进程（:game）启动阶段的类装载探针。
 *
 * <p>用途：把「java.lang.VerifyError: Rejecting class ...HostedGameActivity that
 * attempts to sub-type erroneous class com.mojang.minecraftpe.MainActivity」这类
 * 只在 ART 内部成立、日志里又拿不到根因的失败，变成可读的一行结论。
 *
 * <p>为什么必须探针而不是靠猜：ART 把一个类标成 erroneous 只有两种原因——
 * <ol>
 *   <li>这个类自己的某个方法字节码没通过 MethodVerifier（硬失败）；</li>
 *   <li>它的父类 / 接口解析失败或本身是 erroneous，连带被标脏。</li>
 * </ol>
 * 第二种在日志里表现为「子类被拒、父类 erroneous」，完全看不到真正缺的是谁。
 * 所以这里主动按层次去装载：GameActivity → MainActivity → HostedGameActivity，
 * 谁先炸、炸在哪一层、cause 链是什么，一次全打出来。
 *
 * <p>同时把 App ClassLoader 的 dex 路径全量导出——如果游戏 APK 的 dex 根本没被
 * 加进 pathList，那 GameActivity 一定找不到，MainActivity 必然 erroneous，
 * 这和「游戏本体：未检测」是同一个根因。
 */
public final class GameClassProbe {

    private static final String TAG = "MwProbe";
    private static final String LOG_NAME = "game_class_probe.log";
    /** 每次改探针就改这个串，方便从报告里确认手机上装的是不是新包。 */
    public static final String PROBE_BUILD = "probe-2026-12-01-d";
    private static final String[] CHAIN = {
            "com.google.androidgamesdk.GameActivity",
            "com.mojang.minecraftpe.MainActivity",
            "com.magicloader.app.host.runtime.HostedGameActivity",
    };

    /**
     * 游戏 dex 里的「旁路」类型：登录链路和 PlayFab 网络层会按名字找它们。
     * 这些类不在我们手抄的 classes12.dex 里，之前也没把游戏 dex 挂进宿主
     * ClassLoader，于是 JniHelperImpl 报 ClassNotFoundException 后直接 destroy，
     * 表现就是「已经登录了，点开始游戏还是卡在查找服务器」。
     */
    private static final String[] DEPENDENCY_CLASSES = {
            "com.google.android.gms.games.PlayGames",
            "com.google.android.gms.common.api.GoogleApiClient",
            "okhttp3.WebSocketListener",
            "okhttp3.RequestBody",
            "com.android.billingclient.api.BillingClient",
            "com.google.firebase.messaging.FirebaseMessaging",
            "com.mojang.minecraftpe.R",
    };

    private GameClassProbe() {
    }

    private static String packageInfo(Context context) {
        if (context == null) return "?";
        try {
            android.content.pm.PackageInfo pi = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            return context.getPackageName() + " v" + pi.versionName
                    + " (" + pi.getLongVersionCode() + ")"
                    + " 安装于 " + new SimpleDateFormat("MM-dd HH:mm", Locale.US)
                    .format(new Date(pi.lastUpdateTime));
        } catch (Throwable t) {
            return "读取失败 " + t;
        }
    }

    private static String fileExists(Context context, String name) {
        if (context == null) return "?";
        try {
            return new File(context.getFilesDir(), name).exists() ? "有" : "无";
        } catch (Throwable t) {
            return "?";
        }
    }

    /**
     * 跑一遍探针，返回报告文本（同时写盘 + logcat）。
     *
     * <p><b>loadClasses 必须谨慎</b>：ART 对「装载失败的类」是按 ClassLoader 缓存
     * erroneous 状态的。如果在游戏 APK 的 dex 还没进 pathList 的时候就去
     * {@code Class.forName("com.mojang.minecraftpe.MainActivity")}，这个类会被永久标脏，
     * 后面即使 dex 装好了也再也不会重新校验——反而亲手制造 VerifyError。
     * 所以 attachBaseContext 阶段只导路径、不装载类。
     */
    public static String run(Context context, String stage, boolean loadClasses) {
        StringBuilder sb = new StringBuilder();
        String stamp = new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(new Date());
        sb.append("===== ").append(stage).append(" @ ").append(stamp).append(" =====\n");
        sb.append("进程：").append(processName()).append('\n');
        sb.append("API：").append(Build.VERSION.SDK_INT).append("  ABI：")
                .append(Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "?").append('\n');
        sb.append("探针版本：").append(PROBE_BUILD).append('\n');
        sb.append("包信息：").append(packageInfo(context)).append('\n');
        sb.append("开关：no_presenthook=").append(fileExists(context, "no_presenthook"))
                .append("  no_crack_injection=").append(fileExists(context, "no_crack_injection"))
                .append('\n');

        ClassLoader cl = GameClassProbe.class.getClassLoader();
        sb.append("ClassLoader：").append(cl == null ? "null" : cl.getClass().getName()).append('\n');
        dumpDexPath(sb, cl);
        dumpGameApks(sb, context);

        if (loadClasses) {
            for (String name : CHAIN) {
                probeClass(sb, cl, name);
            }
            sb.append("游戏旁路类可达性：\n");
            for (String name : DEPENDENCY_CLASSES) {
                probeDependency(sb, cl, name);
            }
            probeXalNatives(sb, cl);
        } else {
            sb.append("（本阶段只导路径，不装载类——避免把类提前标脏）\n");
        }

        String report = sb.toString();
        Log.i(TAG, report);
        appendToFile(context, report);
        return report;
    }

    private static String processName() {
        try {
            String pn = android.app.Application.getProcessName();
            if (pn != null) return pn;
        } catch (Throwable ignored) {
        }
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            Object v = at.getMethod("currentProcessName").invoke(null);
            if (v instanceof String) return (String) v;
        } catch (Throwable ignored) {
        }
        return "?";
    }

    /**
     * 把 BaseDexClassLoader.pathList.dexElements[].path 全量导出。
     * 这是判断「游戏 APK 到底有没有进 classpath」的唯一硬证据。
     */
    private static void dumpDexPath(StringBuilder sb, ClassLoader cl) {
        try {
            Field pathListField = findField(cl.getClass(), "pathList");
            if (pathListField == null) {
                sb.append("dex 路径：无法反射 pathList\n");
                return;
            }
            pathListField.setAccessible(true);
            Object pathList = pathListField.get(cl);
            if (pathList == null) {
                sb.append("dex 路径：pathList 为 null\n");
                return;
            }
            Field elementsField = findField(pathList.getClass(), "dexElements");
            if (elementsField == null) {
                sb.append("dex 路径：无法反射 dexElements\n");
                return;
            }
            elementsField.setAccessible(true);
            Object elements = elementsField.get(pathList);
            int n = elements == null ? 0 : Array.getLength(elements);
            sb.append("dex 路径：").append(n).append(" 项\n");
            for (int i = 0; i < n; i++) {
                Object element = Array.get(elements, i);
                sb.append("  [").append(i).append("] ").append(elementPath(element)).append('\n');
            }
        } catch (Throwable t) {
            sb.append("dex 路径：反射失败 ").append(t).append('\n');
        }
    }

    /**
     * 取 DexPathList.Element 对应的路径。
     *
     * <p>ART 里 Element.path 是 {@link File} 而不是 String（早期版本才是 String），
     * 之前只认 String 导致每个元素都打印成「?」，报告完全看不出游戏 dex 有没有
     * 进 pathList。这里 File / String / DexFile / toString 逐级兜底。
     */
    private static String elementPath(Object element) {
        if (element == null) return "null";
        try {
            Field f = findField(element.getClass(), "path");
            if (f != null) {
                f.setAccessible(true);
                Object v = f.get(element);
                if (v instanceof File) return ((File) v).getAbsolutePath();
                if (v instanceof String) return (String) v;
                if (v != null) return String.valueOf(v);
            }
        } catch (Throwable ignored) {
        }
        try {
            Field f = findField(element.getClass(), "dir");
            if (f != null) {
                f.setAccessible(true);
                Object v = f.get(element);
                if (v instanceof File) return ((File) v).getAbsolutePath();
                if (v instanceof String) return (String) v;
            }
        } catch (Throwable ignored) {
        }
        try {
            Field f = findField(element.getClass(), "dexFile");
            if (f != null) {
                f.setAccessible(true);
                Object v = f.get(element);
                if (v != null) return "dexFile:" + v;
            }
        } catch (Throwable ignored) {
        }
        return "?" + element.getClass().getSimpleName() + ":" + element;
    }

    /**
     * 列出 files/ 下两层目录里体积 &gt; 1MB 的文件。
     * 目的是回答「启动器到底有没有拿到游戏 APK」——没有 apk 就没有游戏 dex，
     * 也就没有 com.google.androidgamesdk.GameActivity，MainActivity 必然 erroneous。
     */
    private static void dumpGameApks(StringBuilder sb, Context context) {
        if (context == null) return;
        try {
            File files = context.getFilesDir();
            if (files == null) {
                sb.append("游戏 APK：getFilesDir 为 null\n");
                return;
            }
            sb.append("游戏 APK 候选（").append(files.getAbsolutePath()).append("，>1MB）：\n");
            int found = 0;
            File[] first = files.listFiles();
            if (first != null) {
                for (File f : first) {
                    found += emitIfBig(sb, f, 1);
                }
            }
            if (found == 0) {
                sb.append("  （无）—— 启动器还没导入游戏 APK\n");
            }
        } catch (Throwable t) {
            sb.append("游戏 APK：枚举失败 ").append(t).append('\n');
        }
    }

    private static int emitIfBig(StringBuilder sb, File f, int depth) {
        if (f == null) return 0;
        if (f.isFile()) {
            long len = f.length();
            if (len > 1024L * 1024L) {
                sb.append("  ").append(f.getAbsolutePath())
                        .append("  ").append(len / (1024 * 1024)).append("MB\n");
                return 1;
            }
            return 0;
        }
        if (depth <= 0) return 0;
        int n = 0;
        File[] kids = f.listFiles();
        if (kids != null) {
            for (File k : kids) {
                n += emitIfBig(sb, k, depth - 1);
            }
        }
        return n;
    }

    /**
     * XAL / 1DS 的 native 到底注册上没有。
     *
     * <p>「点登录 → 正在查找 Microsoft 服务器 → 卡住/闪退」的直接原因就是
     * {@code BrowserLaunchActivity.checkIsLoaded()} 这个 native 没被注册：
     * 原版 XAL 会走 "Native code not loaded" 分支重启主进程，WebView 永远不出现。
     *
     * <p>{@code checkIsLoaded()} 本身是个纯检查（不建对象、不发请求），可以直接反射调用；
     * 未注册时 {@code Method.invoke} 会包一层 InvocationTargetException，
     * cause 就是 UnsatisfiedLinkError —— 这就是最硬的证据。
     * 其余 native 只报「声明是否存在」，不调用，避免副作用。
     */
    private static void probeXalNatives(StringBuilder sb, ClassLoader cl) {
        sb.append("XAL/1DS native 注册情况：\n");
        try {
            Class<?> bla = Class.forName("com.microsoft.xal.browser.BrowserLaunchActivity",
                    false, cl);
            java.lang.reflect.Method m = bla.getDeclaredMethod("checkIsLoaded");
            m.setAccessible(true);
            try {
                m.invoke(null);
                sb.append("  已注册  BrowserLaunchActivity.checkIsLoaded()\n");
            } catch (java.lang.reflect.InvocationTargetException ite) {
                Throwable cause = ite.getCause() == null ? ite : ite.getCause();
                sb.append("  未注册  BrowserLaunchActivity.checkIsLoaded() → ")
                        .append(cause.getClass().getSimpleName());
                if (cause.getMessage() != null) {
                    sb.append(": ").append(cause.getMessage());
                }
                sb.append('\n');
            } catch (Throwable t) {
                sb.append("  调用失败 BrowserLaunchActivity.checkIsLoaded() → ").append(t).append('\n');
            }
        } catch (Throwable t) {
            sb.append("  类缺失  com.microsoft.xal.browser.BrowserLaunchActivity → ").append(t).append('\n');
        }

        String[][] declarative = {
                {"com.microsoft.xal.logging.XalLogger", "nativeLogBatch"},
                {"com.microsoft.applications.events.ILogConfiguration", "getDefaultConfiguration"},
                {"com.microsoft.applications.events.HttpClient", "createClientInstance"},
                {"com.mojang.minecraftpe.MainActivity", "nativeKeyHandler"},
        };
        for (String[] pair : declarative) {
            try {
                Class<?> c = Class.forName(pair[0], false, cl);
                boolean found = false;
                for (java.lang.reflect.Method m : c.getDeclaredMethods()) {
                    if (m.getName().equals(pair[1]) && java.lang.reflect.Modifier.isNative(m.getModifiers())) {
                        found = true;
                        break;
                    }
                }
                sb.append(found ? "  声明有  " : "  声明无  ").append(pair[0])
                        .append('#').append(pair[1]).append('\n');
            } catch (Throwable t) {
                sb.append("  类缺失  ").append(pair[0]).append(" → ").append(t).append('\n');
            }
        }
    }

    private static Field findField(Class<?> type, String name) {        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            try {
                return c.getDeclaredField(name);
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    /** 只做 Class.forName，不取成员：用于确认游戏 dex 的类型在当前 ClassLoader 可见。 */
    private static void probeDependency(StringBuilder sb, ClassLoader cl, String name) {
        try {
            Class<?> c = Class.forName(name, false, cl);
            sb.append("  OK    ").append(name)
                    .append("  ← ").append(c.getClassLoader() == null
                            ? "boot" : c.getClassLoader().getClass().getSimpleName())
                    .append('\n');
        } catch (Throwable t) {
            String msg = t.getMessage();
            sb.append("  MISS  ").append(name).append("  → ")
                    .append(t.getClass().getSimpleName());
            if (msg != null && msg.length() < 160) sb.append(": ").append(msg);
            sb.append('\n');
        }
    }

    /**
     * 装载 + 强制链接一个类（不跑 &lt;clinit&gt;）。
     * Class.forName(name, false, cl) 只做 LoadClass；紧跟的 getDeclaredMethods()
     * 会触发 LinkClass，ART 在这条路径上一定会跑 VerifyClass。所以字节码有问题会
     * 在这里就抛 VerifyError，而不是等到 framework instantiateActivity 才炸。
     * 用 initialize=false 是为了不触发游戏类的静态初始化副作用。
     */
    private static void probeClass(StringBuilder sb, ClassLoader cl, String name) {
        try {
            Class<?> c = Class.forName(name, false, cl);
            // 再摸一遍成员，确保方法区已被解析（有些 ART 版本会把 verify 推迟到这时）
            c.getDeclaredMethods();
            sb.append("OK    ").append(name)
                    .append("  ← ").append(c.getClassLoader() == null
                            ? "boot" : c.getClassLoader().getClass().getSimpleName())
                    .append('\n');
        } catch (Throwable t) {
            sb.append("FAIL  ").append(name).append('\n');
            dumpCauseChain(sb, t, "      ");
        }
    }

    private static void dumpCauseChain(StringBuilder sb, Throwable t, String indent) {
        int depth = 0;
        Throwable cur = t;
        while (cur != null && depth < 8) {
            sb.append(indent).append("· ").append(cur.getClass().getName());
            String msg = cur.getMessage();
            if (msg != null && msg.length() > 0) {
                sb.append(": ").append(msg);
            }
            sb.append('\n');
            StackTraceElement[] st = cur.getStackTrace();
            for (int i = 0; i < Math.min(3, st.length); i++) {
                sb.append(indent).append("    at ").append(st[i]).append('\n');
            }
            Throwable next = cur.getCause();
            if (next == cur) break;
            cur = next;
            depth++;
        }
        // 附加：完整栈进 logcat，便于抓底层 ART 行
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        Log.e(TAG, sw.toString());
    }

    private static synchronized void appendToFile(Context context, String report) {
        if (context == null) return;
        FileWriter w = null;
        try {
            File f = new File(context.getFilesDir(), LOG_NAME);
            // 只保留最近 64KB，避免无限增长
            if (f.length() > 64 * 1024) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            }
            w = new FileWriter(f, true);
            w.write(report);
            w.write('\n');
        } catch (Throwable ignored) {
        } finally {
            if (w != null) {
                try {
                    w.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** 给诊断面板用：取最近一次探针报告的尾部。 */
    public static String tail(Context context, int maxChars) {
        if (context == null) return "";
        try {
            File f = new File(context.getFilesDir(), LOG_NAME);
            if (!f.exists()) return "";
            java.io.RandomAccessFile raf = new java.io.RandomAccessFile(f, "r");
            try {
                long len = raf.length();
                long from = Math.max(0, len - maxChars);
                raf.seek(from);
                byte[] buf = new byte[(int) (len - from)];
                raf.readFully(buf);
                return new String(buf, "UTF-8");
            } finally {
                raf.close();
            }
        } catch (Throwable t) {
            return "";
        }
    }

    public static void clear(Context context) {
        if (context == null) return;
        try {
            //noinspection ResultOfMethodCallIgnored
            new File(context.getFilesDir(), LOG_NAME).delete();
        } catch (Throwable ignored) {
        }
    }
}
