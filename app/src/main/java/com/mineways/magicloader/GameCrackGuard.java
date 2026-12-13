package com.mineways.magicloader;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.util.Log;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 游戏本体破解状态守卫。
 *
 * <p>用途：当用户设备上安装的 {@code com.mojang.minecraftpe} 本身已经是破解版
 * （例如集成了 MagicLoader / ApkSignatureKillerEx 的改包，或者已经带着别人的登录态），
 * 宿主不能再往里面注入我们自己的破解：两套签名桥接 competing、两份 XAL 组件、
 * 两轮 native 钩子叠加，结果就是 Mushroom / 崩溃。
 *
 * <p>判定方式：直接扫游戏 APK 的 classes*.dex 与 lib/*.so，找只属于破解包的标记。
 * 原版基岩版不可能包含这些字符串：
 * <ul>
 *   <li>{@code Lme/nnfyls;} —— ApkSignatureKillerEx 签名桥接</li>
 *   <li>{@code Lcom/magicloader/app/} —— MagicLoader 宿主</li>
 *   <li>{@code libmagicloader_host.so} —— MagicLoader native</li>
 * </ul>
 *
 * <p>命中任意一项即视为"游戏已破解"，调用方应跳过本宿主的破解注入，
 * 让那个游戏自己处理授权。
 */
public final class GameCrackGuard {

    private static final String TAG = "MwCrackGuard";

    private static final String GAME_PACKAGE = "com.mojang.minecraftpe";

    /**
     * DEX 里只属于破解包的标记。
     *
     * 注意：绝不能把 com.microsoft.xal.* 当标记 —— 原版基岩版 g_classes3.dex
     * 自带 BrowserLaunchActivity，误判会让所有原版游戏被跳过注入、启动失败。
     */
    private static final String[] DEX_MARKERS = {
            "Lme/nnfyls;",            // ApkSignatureKillerEx 签名桥接
            "Lcom/magicloader/app/",  // MagicLoader 宿主注入
    };

    /** so 文件名标记。 */
    private static final String[] SO_MARKERS = {
            "libmagicloader_host.so",
    };

    private static volatile Boolean cached;
    private static volatile String cachedReason;

    private GameCrackGuard() {
    }

    /**
     * 返回 true 表示游戏本体已破解，宿主应跳过注入。
     */
    public static boolean gameAlreadyCracked(Context context) {
        Boolean c = cached;
        if (c != null) return c;

        boolean hit = false;
        StringBuilder reason = new StringBuilder();
        try {
            PackageManager pm = context.getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(GAME_PACKAGE, 0);
            List<String> paths = new ArrayList<>();
            if (ai.sourceDir != null) paths.add(ai.sourceDir);
            if (ai.splitSourceDirs != null) {
                for (String s : ai.splitSourceDirs) if (s != null) paths.add(s);
            }

            for (String path : paths) {
                File f = new File(path);
                if (!f.isFile()) continue;
                try {
                    ZipFile zf = new ZipFile(f);
                    try {
                        java.util.Enumeration<? extends ZipEntry> en = zf.entries();
                        while (en.hasMoreElements()) {
                            ZipEntry e = en.nextElement();
                            String name = e.getName();
                            if (name.startsWith("lib/") && name.endsWith(".so")) {
                                String base = name.substring(name.lastIndexOf('/') + 1);
                                for (String m : SO_MARKERS) {
                                    if (base.equals(m)) {
                                        hit = true;
                                        if (reason.length() > 0) reason.append('、');
                                        reason.append(base);
                                    }
                                }
                            } else if (name.startsWith("classes") && name.endsWith(".dex")) {
                                String[] marks = scanDex(zf, e, name);
                                for (String m : marks) {
                                    hit = true;
                                    if (reason.length() > 0) reason.append('、');
                                    reason.append(m);
                                }
                            }
                        }
                    } finally {
                        zf.close();
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "读取游戏 APK 失败：" + path, t);
                }
            }
        } catch (PackageManager.NameNotFoundException e) {
            Log.i(TAG, "未安装 " + GAME_PACKAGE + "，按未破解处理");
        } catch (Throwable t) {
            Log.w(TAG, "破解检测异常，按未破解处理", t);
        }

        cached = hit;
        cachedReason = reason.toString();
        Log.i(TAG, "游戏破解检测：" + (hit ? "已破解，跳过注入（" + cachedReason + "）" : "原版，执行注入"));
        return hit;
    }

    /** 供自检页显示：只读缓存，不在 UI 线程扫游戏 APK。 */
    public static String describe(Context context) {
        Boolean c = cached;
        if (c == null) {
            return "游戏本体：未检测（启动一次游戏后更新）";
        }
        return "游戏本体：" + (c ? "已破解（跳过注入 · " + cachedReason + "）" : "原版（执行注入）");
    }

    /**  gast 扫描 dex 里是否含破解标记。 */
    private static String[] scanDex(ZipFile zf, ZipEntry entry, String name) {
        List<String> found = new ArrayList<>();
        try {
            long size = entry.getSize();
            if (size <= 0 || size > 64L * 1024 * 1024) {
                // 大 dex 用分块读，避免一次性解压到内存
                return scanDexStreaming(zf, entry);
            }
            byte[] buf = new byte[(int) size];
            java.io.InputStream in = zf.getInputStream(entry);
            int off = 0;
            while (off < buf.length) {
                int n = in.read(buf, off, buf.length - off);
                if (n < 0) break;
                off += n;
            }
            in.close();
            for (String mark : DEX_MARKERS) {
                if (indexOf(buf, mark.getBytes("UTF-8")) >= 0) found.add(mark);
            }
        } catch (Throwable t) {
            Log.w(TAG, "扫描 " + name + " 失败", t);
        }
        return found.toArray(new String[0]);
    }

    /** 分块扫描 dex，块间保留 overlap 防止标记被切断。 */
    private static String[] scanDexStreaming(ZipFile zf, ZipEntry entry) {
        List<String> found = new ArrayList<>();
        final int chunk = 4 * 1024 * 1024;
        final int overlap = 256;
        try {
            java.io.InputStream in = zf.getInputStream(entry);
            byte[][] needles = new byte[DEX_MARKERS.length][];
            for (int i = 0; i < DEX_MARKERS.length; i++) {
                needles[i] = DEX_MARKERS[i].getBytes("UTF-8");
            }
            byte[] buf = new byte[chunk + overlap];
            int carry = 0;
            while (true) {
                int n = in.read(buf, carry, chunk);
                if (n <= 0) break;
                int len = carry + n;
                for (int i = 0; i < DEX_MARKERS.length; i++) {
                    if (indexOf(buf, len, needles[i]) >= 0 && !found.contains(DEX_MARKERS[i])) {
                        found.add(DEX_MARKERS[i]);
                    }
                }
                int keep = Math.min(overlap, len);
                System.arraycopy(buf, len - keep, buf, 0, keep);
                carry = keep;
            }
            in.close();
        } catch (Throwable t) {
            Log.w(TAG, "流式扫描失败", t);
        }
        return found.toArray(new String[0]);
    }

    private static int indexOf(byte[] hay, byte[] needle) {
        return indexOf(hay, hay.length, needle);
    }

    private static int indexOf(byte[] hay, int len, byte[] needle) {
        int last = len - needle.length;
        outer:
        for (int i = 0; i <= last; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (hay[i + j] != needle[j]) continue outer;
            }
            return i;
        }
        return -1;
    }
}
