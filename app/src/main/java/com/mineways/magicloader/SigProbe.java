package com.mineways.magicloader;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import android.os.Parcelable;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.Map;

/**
 * 身份链自检（只读，不改任何状态）。
 *
 * <p>移植 MagicLoader 时最容易「看起来装上了、实际没生效」的一环是
 * {@code me.nnfyls} 的 Parcel 层签名伪造。它有三段式条件：
 * <ul>
 *   <li>① {@code PackageInfo.CREATOR} 被换成 {@code me.nnfyls$l}；</li>
 *   <li>② {@code PackageManager.sPackageInfoCache} 被清空（否则命中缓存，
 *       根本不走 Parcel 反序列化，CREATOR 永远不被调用）；</li>
 *   <li>③ {@code Parcel.mCreators} / {@code sPairedCreators} 被清空
 *       （否则 Parcel 里已缓存的旧 Creator 生效，替换无效）。</li>
 * </ul>
 *
 * <p>任何一段在特定 Android 版本上失效（AOSP 改字段名、hidden API 收紧、
 * 缓存策略变化），最终表现都相同：{@code getPackageInfo} 返回的真实签名
 * 仍是宿主自己的证书，native 侧算出的签名哈希与硬编码常量对不上，于是
 * <b>XAL 初始化被 native 静默跳过</b>——Java 层看不到任何异常，只有
 * 「登录按钮点了没反应 / 卡在无法连接 Microsoft 服务器」。
 *
 * <p>本探针把上述三段逐条实测出来，并把「游戏包实际返回的签名 SHA-256」
 * 与「native 侧走的 {@code getSignaturesHashCode()} 常量」并列展示。
 * 只要签名 SHA-256 不是 Mojang 那张（31be4009…），就说明伪造没生效，
 * 后续所有 DNS / TLS / WebView 方向的排查都不必再做。
 *
 * <p>全程不抛异常、不写系统状态，失败也只记录原因。
 */
public final class SigProbe {

    private static final String TAG = "MwSig";
    private static final String LOG_NAME = "sig_probe.log";

    /** 被冒充的对象。 */
    private static final String GAME_PKG = "com.mojang.minecraftpe";

    /** Mojang 官方签名证书 DER 的 SHA-256（与 HostDecisionKt.MOJANG_SIGNER_SHA256 一致）。 */
    private static final String MOJANG_SHA256 =
            "31be40096f931cd7f11d5e262d2b2c437c44385fb4ecbc1013d95a7435816f9c";

    /** 每个进程只跑一次，避免 onResume 之类重复调用刷屏。 */
    private static volatile boolean done;

    private SigProbe() {
    }

    /** 采集并落盘。任意时刻调用都不会抛异常。 */
    public static void run(Context ctx) {
        if (done) return;
        done = true;
        if (ctx == null) return;

        StringBuilder sb = new StringBuilder(2048);
        sb.append("==== 身份链自检 ").append(new java.util.Date()).append(" ====\n");

        line(sb, "进程", processName());
        line(sb, "SDK_INT", String.valueOf(Build.VERSION.SDK_INT));
        line(sb, "RELEASE", Build.VERSION.RELEASE);
        line(sb, "本包名", safePkgName(ctx));

        // ── 0. 破解注入开关 ────────────────────────────────────────────
        boolean skip = false;
        try {
            skip = new File(ctx.getFilesDir(), "no_crack_injection").exists();
        } catch (Throwable t) {
            line(sb, "读取 no_crack_injection", "异常 " + t.getClass().getSimpleName());
        }
        line(sb, "no_crack_injection 存在", skip ? "是 → 签名桥接被跳过（这是关闭状态）" : "否 → 签名桥接应已装载");

        // ── 1. PackageInfo.CREATOR 是否被替换 ──────────────────────────
        String creatorClass = "未知";
        try {
            Field f = PackageInfo.class.getDeclaredField("CREATOR");
            f.setAccessible(true);
            Object creator = f.get(null);
            creatorClass = creator == null ? "null" : creator.getClass().getName();
        } catch (Throwable t) {
            creatorClass = "反射失败 " + t.getClass().getSimpleName();
        }
        boolean creatorSpoofed = creatorClass.startsWith("me.nnfyls");
        line(sb, "PackageInfo.CREATOR", creatorClass + (creatorSpoofed ? "  [已替换]" : "  [未替换 ← 伪造没装上]"));

        // ── 2. 缓存清理是否可行（决定 CREATOR 会不会被调用）────────────
        String cacheField = "不存在";
        try {
            Field f = PackageManager.class.getDeclaredField("sPackageInfoCache");
            f.setAccessible(true);
            Object cache = f.get(null);
            cacheField = cache == null ? "字段存在但为 null" : "字段存在（" + cache.getClass().getName() + "）";
        } catch (Throwable t) {
            cacheField = "字段不存在 ← killPM 第③步在这台机器上无效";
        }
        line(sb, "PackageManager.sPackageInfoCache", cacheField);

        String parcelMaps = "";
        try {
            Field fc = Parcel.classGetField("mCreators");
            Object m1 = fc == null ? null : fc.get(null);
            parcelMaps = "mCreators=" + (m1 instanceof Map ? ((Map<?, ?>) m1).size() : -1);
        } catch (Throwable ignored) {
        }
        try {
            Field fp = Parcel.classGetField("sPairedCreators");
            Object m2 = fp == null ? null : fp.get(null);
            parcelMaps += "  sPairedCreators=" + (m2 instanceof Map ? ((Map<?, ?>) m2).size() : -1);
        } catch (Throwable ignored) {
        }
        if (parcelMaps.length() > 0) line(sb, "Parcel CREATOR 缓存", parcelMaps);

        // ── 3. 游戏包是否存在 + 实际返回的签名 ─────────────────────────
        PackageManager pm = null;
        try {
            pm = ctx.getPackageManager();
        } catch (Throwable t) {
            line(sb, "getPackageManager", "异常 " + t.getClass().getSimpleName());
        }

        if (pm == null) {
            line(sb, "游戏包", "无法取得 PackageManager，后续签名检查跳过");
        } else {
            PackageInfo gamePi = null;
            String err = null;
            // Android 13+ 优先 SIGNING_CERTIFICATES，失败再退回 GET_SIGNATURES
            int[] flags = Build.VERSION.SDK_INT >= 33
                    ? new int[]{PackageManager.GET_SIGNING_CERTIFICATES, PackageManager.GET_SIGNATURES}
                    : new int[]{PackageManager.GET_SIGNATURES};
            for (int flag : flags) {
                try {
                    gamePi = pm.getPackageInfo(GAME_PKG, flag);
                    break;
                } catch (PackageManager.NameNotFoundException e) {
                    err = "NameNotFoundException ← 系统里没有这个包，CREATOR 劫持无从触发";
                    break;
                } catch (Throwable t) {
                    err = t.getClass().getSimpleName() + ": " + t.getMessage();
                }
            }
            if (gamePi == null) {
                line(sb, "游戏包 " + GAME_PKG, err == null ? "查询失败（原因未知）" : err);
            } else {
                line(sb, "游戏包 " + GAME_PKG, "存在");
                String sigHex = signatureSha256(gamePi);
                boolean isMojang = MOJANG_SHA256.equalsIgnoreCase(sigHex);
                line(sb, "游戏包签名 SHA-256", sigHex == null ? "读不到" : sigHex);
                line(sb, "是否 Mojang 官方证书", isMojang
                        ? "是 → 签名闸门通过"
                        : "否 ← 签名闸门未通过，native 侧会判定客户端非法");
                try {
                    if (gamePi.applicationInfo != null) {
                        line(sb, "sourceDir", String.valueOf(gamePi.applicationInfo.sourceDir));
                        line(sb, "nativeLibraryDir", String.valueOf(gamePi.applicationInfo.nativeLibraryDir));
                    }
                } catch (Throwable ignored) {
                }
            }
        }

        // ── 4. native 侧拿到的签名哈希（走 JNI 回调的独立通道）────────
        try {
            Class<?> hi = Class.forName("com.mojang.minecraftpe.HardwareInformation");
            // 必须用 getDeclaredConstructor：宿主这份 smali 的 <init>(Context) 没有 public
            // 修饰符（原版 1.26.66 是 public）。JNI 的 GetMethodID 不受访问控制影响，
            // native 照样能实例化；只有 Java 反射的 getConstructor 会漏掉它。
            java.lang.reflect.Constructor<?> ctor = hi.getDeclaredConstructor(Context.class);
            ctor.setAccessible(true);
            Object inst = ctor.newInstance(ctx);
            Method m = hi.getMethod("getSignaturesHashCode");
            Object v = m.invoke(inst);
            int code = v instanceof Integer ? (Integer) v : 0;
            line(sb, "HardwareInformation.getSignaturesHashCode()",
                    code + " (0x" + Integer.toHexString(code) + ")"
                            + (code == -916593546 ? "  [= Mojang 常量，正确]" : "  [≠ -916593546 ← 常量不对]"));
            try {
                Method root = hi.getMethod("getIsRooted");
                line(sb, "getIsRooted()", String.valueOf(root.invoke(inst)));
            } catch (Throwable ignored) {
            }
            try {
                Method inst2 = hi.getMethod("getInstallerPackageName");
                line(sb, "getInstallerPackageName()", String.valueOf(inst2.invoke(inst)));
            } catch (Throwable ignored) {
            }
        } catch (Throwable t) {
            line(sb, "HardwareInformation", "不可用：" + t.getClass().getSimpleName()
                    + (t.getMessage() == null ? "" : " / " + t.getMessage()));
        }

        // ── 5. 宿主自身签名（用于和游戏包签名对照）────────────────────
        try {
            if (pm != null) {
                PackageInfo self = pm.getPackageInfo(safePkgName(ctx), PackageManager.GET_SIGNING_CERTIFICATES);
                line(sb, "宿主自身签名 SHA-256", signatureSha256(self));
            }
        } catch (Throwable t) {
            line(sb, "宿主自身签名", "读取失败 " + t.getClass().getSimpleName());
        }

        sb.append("==== 自检结束 ====\n");

        String text = sb.toString();
        Log.i(TAG, text);
        write(ctx, text);
    }

    /** 读回自检全文，给诊断页展示；无内容返回空串。 */
    public static String readAll(Context ctx) {
        try {
            File f = new File(ctx.getFilesDir(), LOG_NAME);
            if (!f.isFile()) return "";
            int cap = (int) Math.min(f.length(), 8192);
            if (cap <= 0) return "";
            byte[] buf = new byte[cap];
            try (java.io.FileInputStream in = new java.io.FileInputStream(f)) {
                int n = in.read(buf);
                return n <= 0 ? "" : new String(buf, 0, n, "UTF-8");
            }
        } catch (Throwable t) {
            return "";
        }
    }

    // ── 内部工具 ─────────────────────────────────────────────────────

    /** 反射取 Parcel 的静态字段；不存在返回 null（不抛）。 */
    private static final class Parcel {
        static Field classGetField(String name) {
            try {
                Field f = android.os.Parcel.class.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (Throwable t) {
                return null;
            }
        }
    }

    private static void line(StringBuilder sb, String k, String v) {
        sb.append("  ").append(k).append(" : ").append(v).append('\n');
    }

    private static String processName() {
        try {
            return android.app.Application.getProcessName();
        } catch (Throwable ignored) {
        }
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            Object v = at.getMethod("currentProcessName").invoke(null);
            return v == null ? "?" : v.toString();
        } catch (Throwable ignored) {
        }
        return "?";
    }

    private static String safePkgName(Context ctx) {
        try {
            return ctx.getPackageName();
        } catch (Throwable t) {
            return "?";
        }
    }

    /** 取 PackageInfo 的首个签名并算 SHA-256；API 28+ 优先 signingInfo。 */
    private static String signatureSha256(PackageInfo pi) {
        if (pi == null) return null;
        Signature[] sigs = null;
        try {
            if (Build.VERSION.SDK_INT >= 28 && pi.signingInfo != null) {
                sigs = pi.signingInfo.getApkContentsSigners();
            }
        } catch (Throwable ignored) {
        }
        if (sigs == null || sigs.length == 0) {
            //noinspection deprecation
            sigs = pi.signatures;
        }
        if (sigs == null || sigs.length == 0) return null;
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(sigs[0].toByteArray());
            StringBuilder hex = new StringBuilder(d.length * 2);
            for (byte b : d) {
                String h = Integer.toHexString(b & 0xff);
                if (h.length() == 1) hex.append('0');
                hex.append(h);
            }
            return hex.toString();
        } catch (Throwable t) {
            return null;
        }
    }

    /** 落盘到 files/sig_probe.log（覆盖写，失败静默）。 */
    private static void write(Context ctx, String text) {
        try {
            File f = new File(ctx.getFilesDir(), LOG_NAME);
            try (FileOutputStream out = new FileOutputStream(f, false)) {
                out.write(text.getBytes("UTF-8"));
            }
        } catch (Throwable t) {
            Log.w(TAG, "写 " + LOG_NAME + " 失败", t);
        }
    }
}
