package com.mineways.hotfix;

import android.app.Application;
import android.os.Build;
import android.util.Log;

import com.mineways.BuildConfig;
import com.tencent.rfix.entry.DefaultRFixApplicationLike;
import com.tencent.rfix.entry.RFixApplicationLike;
import com.tencent.rfix.lib.RFix;
import com.tencent.rfix.lib.RFixInitializer;
import com.tencent.rfix.lib.RFixListener;
import com.tencent.rfix.lib.RFixParams;
import com.tencent.rfix.lib.config.PatchConfig;
import com.tencent.rfix.lib.entity.RFixPatchResult;
import com.tencent.rfix.loader.entity.RFixLoadResult;
import com.tencent.rfix.loader.log.IRFixLog;
import com.tencent.rfix.loader.log.RFixLog;

/**
 * Shiply（腾讯 RFix）热修复初始化。
 * <p/>
 * appId / appKey 来自 local.properties 的 RFIX_APP_ID / RFIX_APP_KEY（构建时写进 BuildConfig）。
 * 没填时直接跳过，App 行为不受影响 —— 这样代码可以先合入，凭证后补。
 * <p/>
 * 约束：
 * 1. 只在主进程初始化。Tinker 的补丁只对主进程生效，:studio 独立进程不做处理。
 * 2. 在 Application.attachBaseContext 里调用（官方推荐时机）。代理类此时已完成补丁加载，
 *    并把加载结果回填给 DefaultRFixApplicationLike；初始化后 SDK 会自动拉取/安装补丁。
 * 3. 已安装的旧版本无法被补丁“回填”：每次发版都要归档该版本的 APK/mapping/R.txt。
 */
public final class ShiplyHotfix {

    private static final String TAG = "ShiplyHotfix";
    private static boolean inited;
    private static volatile RFixLoadResult sLoadResult;
    private static volatile String sLastInstall = "未请求";
    /** 初始化被跳过/失败的原因；null 表示正常走到了 initialize。供关于页诊断用。 */
    private static volatile String sSkipReason;

    private static final IRFixLog LOG_IMPL = new IRFixLog() {
        @Override
        public void v(String tag, String msg) {
            Log.v("RFix", tag + ": " + msg);
        }

        @Override
        public void d(String tag, String msg) {
            Log.d("RFix", tag + ": " + msg);
        }

        @Override
        public void i(String tag, String msg) {
            Log.i("RFix", tag + ": " + msg);
        }

        @Override
        public void w(String tag, String msg) {
            Log.w("RFix", tag + ": " + msg);
        }

        @Override
        public void w(String tag, String msg, Throwable t) {
            Log.w("RFix", tag + ": " + msg, t);
        }

        @Override
        public void e(String tag, String msg) {
            Log.e("RFix", tag + ": " + msg);
        }

        @Override
        public void e(String tag, String msg, Throwable t) {
            Log.e("RFix", tag + ": " + msg, t);
        }
    };

    private ShiplyHotfix() {
    }

    /** 在 Application.attachBaseContext 里调用（官方推荐时机）。 */
    public static void init(Application app) {
        if (inited) return;
        inited = true;

        String appId = BuildConfig.RFIX_APP_ID == null ? "" : BuildConfig.RFIX_APP_ID.trim();
        String appKey = BuildConfig.RFIX_APP_KEY == null ? "" : BuildConfig.RFIX_APP_KEY.trim();
        if (appId.isEmpty() || appKey.isEmpty()) {
            sSkipReason = "凭证未配置（RFIX_APP_ID / RFIX_APP_KEY 为空）";
            Log.i(TAG, "RFIX_APP_ID / RFIX_APP_KEY 未配置，跳过热修复初始化");
            return;
        }
        if (!isMainProcess(app)) {
            // 次进程（:studio）加载不了补丁，初始化只会白白联网，直接跳过
            sSkipReason = "非主进程（:studio），补丁只对主进程生效";
            Log.i(TAG, "非主进程，跳过热修复初始化");
            return;
        }

        try {
            // 把 SDK 内部日志接到 Logcat（tag=RFix），排查“补丁没下来/没装上”时直接看这里
            RFixLog.setLogImpl(LOG_IMPL);
            RFixParams params = new RFixParams(appId, appKey)
                    .setDeviceManufacturer(Build.MANUFACTURER)
                    .setDeviceModel(Build.MODEL);
            RFixApplicationLike like = DefaultRFixApplicationLike.createApplicationLike(app);
            if (like == null) {
                // 代理类还没回填加载结果（通常意味着本身就不是代理启动，或补丁加载器初始化失败）
                sSkipReason = "补丁加载结果不可用（代理类未回填，可能非代理启动）";
                Log.w(TAG, "补丁加载结果不可用，跳过热修复初始化");
                return;
            }
            RFixInitializer.initialize(like, params, new RFixListener() {
                @Override
                public void onConfig(boolean success, int code, PatchConfig config) {
                    Log.i(TAG, "补丁配置 success=" + success + " code=" + code);
                }

                @Override
                public void onDownload(boolean success, int code, PatchConfig config, String path) {
                    Log.i(TAG, "补丁下载 success=" + success + " code=" + code + " path=" + path);
                }

                @Override
                public void onInstall(boolean success, int code, RFixPatchResult result) {
                    sLastInstall = (success ? "成功" : "失败") + "(" + code + ")";
                    Log.i(TAG, "补丁安装 success=" + success + " code=" + code
                            + " msg=" + (result == null ? "null" : result.toString()));
                }
            });

            // 记录本次启动时补丁的加载结果：首次安装通常为“无补丁”，下发并重启后应为成功
            RFix rfix = RFix.getInstance();
            if (rfix != null) {
                sLoadResult = rfix.getLoadResult();
                Log.i(TAG, "补丁加载结果 " + sLoadResult);
            }
        } catch (Throwable t) {
            sSkipReason = "初始化异常：" + t.getClass().getSimpleName()
                    + (t.getMessage() == null ? "" : "（" + t.getMessage() + "）");
            Log.w(TAG, "Shiply 热修复初始化失败", t);
        }
    }

    /** 供诊断页/日志使用：最近一次补丁加载是否成功。 */
    public static boolean isPatchLoaded() {
        RFixLoadResult r = sLoadResult;
        return r != null && r.isLoaderSuccess();
    }

    /** 供诊断页/日志使用：最近一次安装回调的可读状态。 */
    public static String installStatus() {
        return sLastInstall;
    }

    /**
     * 关于页「热修复」一行的完整诊断文本。把「为什么没生效」直接摊在手机上，
     * 排查"补丁没下来 / 没装上"时不用连电脑抓 log。
     */
    public static String statusLine() {
        if (sSkipReason != null) {
            return "已跳过 · " + sSkipReason + " · 安装：" + sLastInstall;
        }
        RFixLoadResult r = sLoadResult;
        if (r == null) {
            return "初始化中或未返回结果 · 安装：" + sLastInstall;
        }
        String load = r.isLoaderSuccess() ? "补丁已加载" : "补丁未加载（当前运行基线包）";
        return load + " · 安装：" + sLastInstall + " · " + r;
    }

    private static boolean isMainProcess(Application app) {
        try (java.io.BufferedReader reader =
                     new java.io.BufferedReader(new java.io.FileReader("/proc/self/cmdline"))) {
            String line = reader.readLine();
            if (line == null) return true;
            int end = line.indexOf('\0');
            String name = end >= 0 ? line.substring(0, end) : line;
            return name.isEmpty() || name.equals(app.getPackageName());
        } catch (Throwable t) {
            return true;
        }
    }
}
