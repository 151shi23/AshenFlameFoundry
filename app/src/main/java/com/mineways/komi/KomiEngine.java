package com.mineways.komi;

import android.content.Context;
import android.os.Build;

import com.komicore.KomiCore;
import com.komicore.asset.AssetSelector;
import com.komicore.model.Repo;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * KomiCore 在本工程里的唯一入口：缓存目录、GitHub Token、设备架构、
 * 安卓相关度过滤与每日下载配额。所有网络调用都在工作线程里执行。
 */
public final class KomiEngine {

    private static final String PREF = "komi_store";

    private static volatile KomiCore core;

    /** 页面销毁后下载/翻译仍能跑完（回调里再判断页面是否还在）。 */
    private static final ExecutorService IO = Executors.newFixedThreadPool(3, r -> {
        Thread t = new Thread(r, "komi-io");
        t.setDaemon(true);
        return t;
    });

    private KomiEngine() {
    }

    public static ExecutorService io() {
        return IO;
    }

    public static KomiCore core(Context c) {
        KomiCore k = core;
        if (k == null) {
            synchronized (KomiEngine.class) {
                k = core;
                if (k == null) {
                    k = new KomiCore(new File(c.getCacheDir(), "komi"));
                    String token = KomiFlags.token();
                    if (!token.isEmpty()) {
                        k.setGitHubToken(token);
                    }
                    core = k;
                }
            }
        }
        return k;
    }

    /** 下载产物目录：应用外部专属目录 komi/，安装时通过 FileProvider 授权给系统安装器。 */
    public static File downloadDir(Context c) {
        File base = c.getExternalFilesDir(null);
        if (base == null) {
            base = c.getFilesDir();
        }
        File d = new File(base, "komi");
        if (!d.exists()) {
            //noinspection ResultOfMethodCallIgnored
            d.mkdirs();
        }
        return d;
    }

    /** 由本机 ABI 推出首选安装包架构（KomiCore 会再按通用包/回退包排序）。 */
    public static AssetSelector.DeviceArch arch() {
        String[] abis = Build.SUPPORTED_ABIS;
        if (abis != null) {
            for (String abi : abis) {
                if (abi == null) {
                    continue;
                }
                if (abi.startsWith("arm64")) {
                    return AssetSelector.DeviceArch.ARM64;
                }
                if (abi.startsWith("x86_64")) {
                    return AssetSelector.DeviceArch.X86_64;
                }
                if (abi.startsWith("x86")) {
                    return AssetSelector.DeviceArch.X86;
                }
                if (abi.startsWith("armeabi")) {
                    return AssetSelector.DeviceArch.ARM;
                }
            }
        }
        return AssetSelector.DeviceArch.ARM64;
    }

    // ------------------------------------------------------------ 安卓相关度

    private static final String[] ANDROID_HINTS = {
            "android", "apk", "f-droid", "fdroid", "magisk", "xposed", "termux",
            "shizuku", "kotlin", "jetpack", "compose"
    };

    public static boolean androidRelated(Repo r) {
        if (r == null) {
            return false;
        }
        String bag = (blank(r.name) + " " + blank(r.description) + " "
                + (r.topics == null ? "" : join(r.topics))).toLowerCase(Locale.ROOT);
        for (String hint : ANDROID_HINTS) {
            if (bag.contains(hint)) {
                return true;
            }
        }
        String lang = r.language == null ? "" : r.language.toLowerCase(Locale.ROOT);
        return ("kotlin".equals(lang) || "java".equals(lang)) && bag.contains("app");
    }

    /** 过滤 + 去重；过滤后为空时保留原始列表，避免热门页整页空白。 */
    public static List<Repo> androidOnly(List<Repo> in) {
        if (in == null) {
            return new ArrayList<>();
        }
        List<Repo> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Repo r : in) {
            if (r == null || r.fullName == null) {
                continue;
            }
            if (!androidRelated(r)) {
                continue;
            }
            if (seen.add(r.fullName)) {
                out.add(r);
            }
        }
        return out.isEmpty() ? dedupe(in) : out;
    }

    public static List<Repo> dedupe(List<Repo> in) {
        List<Repo> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        if (in == null) {
            return out;
        }
        for (Repo r : in) {
            if (r == null || r.fullName == null) {
                continue;
            }
            if (seen.add(r.fullName)) {
                out.add(r);
            }
        }
        return out;
    }

    // ------------------------------------------------------------ 下载配额

    public static boolean quotaLeft(Context c) {
        int limit = KomiFlags.downloadLimit();
        if (limit <= 0) {
            return true;
        }
        android.content.SharedPreferences p = c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        long start = p.getLong("dl_start", 0L);
        long windowMs = KomiFlags.downloadWindowHours() * 3600_000L;
        if (start <= 0L || System.currentTimeMillis() - start > windowMs) {
            return true;
        }
        return p.getInt("dl_count", 0) < limit;
    }

    public static void markDownload(Context c) {
        int limit = KomiFlags.downloadLimit();
        if (limit <= 0) {
            return;
        }
        android.content.SharedPreferences p = c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        long start = p.getLong("dl_start", 0L);
        long windowMs = KomiFlags.downloadWindowHours() * 3600_000L;
        long now = System.currentTimeMillis();
        if (start <= 0L || now - start > windowMs) {
            p.edit().putLong("dl_start", now).putInt("dl_count", 1).apply();
        } else {
            p.edit().putInt("dl_count", p.getInt("dl_count", 0) + 1).apply();
        }
    }

    public static String quotaText(Context c) {
        int limit = KomiFlags.downloadLimit();
        if (limit <= 0) {
            return "不限次数";
        }
        android.content.SharedPreferences p = c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        long start = p.getLong("dl_start", 0L);
        long windowMs = KomiFlags.downloadWindowHours() * 3600_000L;
        int used = (start > 0L && System.currentTimeMillis() - start <= windowMs)
                ? p.getInt("dl_count", 0) : 0;
        return "今日剩余 " + Math.max(0, limit - used) + " 次";
    }

    // ------------------------------------------------------------ 文本格式

    public static String stars(long n) {
        if (n >= 10000) {
            return String.format(Locale.CHINA, "%.1f万", n / 10000.0);
        }
        return String.valueOf(n);
    }

    public static String size(long bytes) {
        if (bytes <= 0) {
            return "未知大小";
        }
        double mb = bytes / 1048576.0;
        if (mb >= 1) {
            return String.format(Locale.CHINA, "%.1f MB", mb);
        }
        return String.format(Locale.CHINA, "%.0f KB", bytes / 1024.0);
    }

    public static String relative(String iso) {
        long t = Repo.parseIso(iso);
        if (t <= 0) {
            return "";
        }
        long days = Math.max(0, (System.currentTimeMillis() - t) / 86400000L);
        if (days == 0) {
            return "今天";
        }
        if (days == 1) {
            return "昨天";
        }
        if (days < 30) {
            return days + " 天前";
        }
        if (days < 365) {
            return (days / 30) + " 个月前";
        }
        return (days / 365) + " 年前";
    }

    private static String blank(String s) {
        return s == null ? "" : s;
    }

    private static String join(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (String s : list) {
            if (s != null) {
                sb.append(s).append(' ');
            }
        }
        return sb.toString();
    }
}
