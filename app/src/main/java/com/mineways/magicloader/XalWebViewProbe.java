package com.mineways.magicloader;

import android.app.Activity;
import android.content.pm.PackageInfo;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.WebSettings;
import android.webkit.WebView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;

/**
 * :game 进程的 WebView 可用性探针。
 *
 * <p>为什么需要它：1.26.66 的微软登录界面不再由 XAL 的
 * {@code BrowserLaunchActivity} 承载，而是游戏自己用
 * {@code com.mojang.minecraftpe.Webview.MinecraftWebview} 在 <b>游戏进程内</b>
 * 创建一个 WebView，再用 {@code com.microsoft.xboxtcui.XboxTcuiWindowDialog}
 * 盖一层 TCUI 对话框。所以「登录页起不来」的真正前提是：
 * <b>这个进程到底能不能创建 WebView</b>。
 *
 * <p>历史上已经出现过两次同源故障：12:27 的
 * {@code Unable to start activity ... WebKitWebViewController}，
 * 以及登录时直接弹「无法连接 Microsoft 服务器」。
 * 这两者都可能是 WebView 在本进程不可用。
 *
 * <p>探针做四件事，全部落到 {@code files/webview_probe.log}：
 * <ol>
 *   <li>读系统当前 WebView 实现包（空 = 系统没装/被禁用）</li>
 *   <li>确认 {@code android.webkit.WebView} 能被解析</li>
 *   <li>真正 new 一个 WebView（这一步才会触发 Chromium 加载）</li>
 *   <li>取 UserAgent 并 loadUrl(about:blank)，验证 WebView 内核真的跑起来</li>
 * </ol>
 * 任何一步抛异常都把类型、message 和前若干帧堆栈原样记下来。
 */
public final class XalWebViewProbe {

    private static final String TAG = "MwWebView";
    private static final String LOG_NAME = "webview_probe.log";
    private static volatile boolean started = false;

    private XalWebViewProbe() {
    }

    /** 延迟到界面稳定后再探，避免拖慢首帧。只在本进程执行一次。 */
    public static void probeAsync(final Activity activity) {
        if (activity == null || started) return;
        started = true;
        try {
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    try {
                        probe(activity);
                    } catch (Throwable t) {
                        Log.w(TAG, "探针异常", t);
                    }
                }
            }, 2500L);
        } catch (Throwable t) {
            Log.w(TAG, "postDelayed 失败", t);
        }
    }

    /** 同步执行一次探针，返回可读报告（同时落盘）。 */
    public static String probe(Activity activity) {
        StringBuilder sb = new StringBuilder();
        sb.append("===== WebView 探针 ").append(now()).append(" =====\n");
        sb.append("进程：").append(currentProcess()).append('\n');
        sb.append("API：").append(Build.VERSION.SDK_INT)
                .append("  ABI：").append(Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "?")
                .append('\n');

        // 1) 系统 WebView 实现
        try {
            PackageInfo pi = WebView.getCurrentWebViewPackage();
            if (pi == null) {
                sb.append("WebView 实现：null（系统没有可用的 WebView 提供者，或被停用）\n");
            } else {
                sb.append("WebView 实现：").append(pi.packageName)
                        .append(" v").append(pi.versionName)
                        .append(" (").append(pi.versionCode).append(")\n");
            }
        } catch (Throwable t) {
            sb.append("WebView 实现查询失败：").append(describe(t)).append('\n');
        }

        // 2) 类解析
        try {
            Class.forName("android.webkit.WebView");
            sb.append("WebView 类解析：OK\n");
        } catch (Throwable t) {
            sb.append("WebView 类解析失败：").append(describe(t)).append('\n');
        }

        // 3) 真正创建
        WebView webView = null;
        try {
            webView = new WebView(activity);
            sb.append("new WebView(activity)：成功\n");
        } catch (Throwable t) {
            sb.append("new WebView(activity)：失败 → ").append(describe(t)).append('\n');
            sb.append(stackTop(t, 12)).append('\n');
        }

        // 4) 内核是否真的跑起来
        if (webView != null) {
            try {
                WebSettings settings = webView.getSettings();
                sb.append("getSettings：OK，JavaScript=").append(settings.getJavaScriptEnabled()).append('\n');
                String ua = settings.getUserAgentString();
                sb.append("UserAgent：").append(ua == null ? "null" : ua).append('\n');
            } catch (Throwable t) {
                sb.append("getSettings 失败：").append(describe(t)).append('\n');
                sb.append(stackTop(t, 10)).append('\n');
            }
            try {
                webView.loadUrl("about:blank");
                sb.append("loadUrl(about:blank)：未抛异常\n");
            } catch (Throwable t) {
                sb.append("loadUrl 失败：").append(describe(t)).append('\n');
                sb.append(stackTop(t, 10)).append('\n');
            }
            try {
                webView.destroy();
            } catch (Throwable ignored) {
            }
        }

        sb.append("===== 探针结束 =====\n\n");
        String text = sb.toString();
        write(text);
        // 摘要也进主日志，免得用户还要多找一处
        Log.i("MwXalJava", "WebView 探针：" + (text.contains("：失败") ? "存在失败项，详见 webview_probe.log" : "全部通过"));
        XalHttpLog.trace("WebView 探针完成：" + oneLine(text));
        return text;
    }

    /** 自检页用：读最近一次探针结果。 */
    public static String last() {
        File dir = dir();
        if (dir == null) return "（files 目录不可用）";
        File f = new File(dir, LOG_NAME);
        if (!f.isFile()) {
            return "（还没跑过探针。探针在游戏进程启动后约 2.5 秒自动执行，需要先启动一次游戏）";
        }
        try {
            byte[] buf = new byte[(int) f.length()];
            FileInputStream in = new FileInputStream(f);
            try {
                int off = 0;
                while (off < buf.length) {
                    int n = in.read(buf, off, buf.length - off);
                    if (n <= 0) break;
                    off += n;
                }
            } finally {
                in.close();
            }
            return new String(buf, "UTF-8");
        } catch (Throwable t) {
            return "（读取失败：" + t + "）";
        }
    }

    private static String oneLine(String text) {
        StringBuilder sb = new StringBuilder();
        for (String line : text.split("\n")) {
            if (line.startsWith("new WebView") || line.startsWith("loadUrl")
                    || line.startsWith("WebView 实现") || line.startsWith("getSettings")) {
                if (sb.length() > 0) sb.append(" | ");
                sb.append(line);
            }
        }
        return sb.toString();
    }

    private static String describe(Throwable t) {
        if (t == null) return "null";
        String msg = t.getMessage();
        return t.getClass().getName() + (msg == null ? "" : ": " + msg);
    }

    private static String stackTop(Throwable t, int frames) {
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        String[] lines = sw.toString().split("\n");
        StringBuilder sb = new StringBuilder();
        int shown = 0;
        for (String line : lines) {
            sb.append(line).append('\n');
            if (line.trim().startsWith("at ")) {
                if (++shown >= frames) break;
            }
        }
        return sb.toString();
    }

    private static void write(String text) {
        File dir = dir();
        if (dir == null) return;
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(new File(dir, LOG_NAME), false);
            out.write(text.getBytes("UTF-8"));
        } catch (Throwable ignored) {
        } finally {
            if (out != null) {
                try {
                    out.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static File dir() {
        String[] candidates = {
                "/data/user/0/com.mineways/files",
                "/data/data/com.mineways/files",
        };
        for (String path : candidates) {
            File f = new File(path);
            if (f.isDirectory()) return f;
        }
        return null;
    }

    private static String currentProcess() {
        try {
            String pn = android.app.Application.getProcessName();
            if (pn != null) return pn;
        } catch (Throwable ignored) {
        }
        return "?";
    }

    private static String now() {
        return new java.text.SimpleDateFormat("MM-dd HH:mm:ss.SSS", java.util.Locale.US)
                .format(new java.util.Date());
    }
}
