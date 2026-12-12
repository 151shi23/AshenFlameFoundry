package com.mineways.magicloader;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.RandomAccessFile;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * XAL / libHttpClient 的网络失败留证。
 *
 * <p>「无法连接 Microsoft 服务器」是 XAL 把所有 IOException 归一后的文案，
 * 单看界面分不清是 DNS、TLS 握手、超时还是服务端 4xx。这里在 okhttp 回调里
 * 把原始异常、完整堆栈和网络摘要落盘，自检页直接可读。
 *
 * <p>只记录异常类型和堆栈，不写 URL / header / body，避免把 token 落盘。
 */
public final class XalHttpLog {

    private static final String TAG = "MwXalHttp";
    private static final String PKG = "com.mineways";
    private static final String LOG_NAME = "xal_http_fail.log";
    private static final String SEQ_NAME = "xal_http_seq.log";
    private static final String BODY_NAME = "xal_http_body.log";
    private static final String INTENT_NAME = "xal_intent.log";
    private static final Object LOCK = new Object();

    private XalHttpLog() {
    }

    /** okhttp onFailure：IOException 是这里唯一的信息源。 */
    public static void failure(long requestId, Throwable error, String networkSummary) {
        StringBuilder sb = new StringBuilder();
        sb.append("===== ").append(stamp()).append(" requestId=").append(requestId).append(" =====\n");
        sb.append("异常：").append(error == null ? "null" : error.getClass().getName());
        if (error != null && error.getMessage() != null) {
            sb.append(" : ").append(error.getMessage());
        }
        sb.append('\n');
        if (error != null) {
            StringWriter sw = new StringWriter();
            error.printStackTrace(new PrintWriter(sw));
            sb.append(sw.toString());
        }
        sb.append("网络：\n").append(networkSummary == null ? "(无)" : networkSummary).append('\n');
        Log.e(TAG, sb.toString());
        append(LOG_NAME, sb.toString());
    }

    /**
     * 通用追踪打点：XAL 授权链的每个 Java 入口都调它，记录「流程走到哪一步」。
     * 与 xalLog 写同一个文件，但用 [TRACE] 前缀区分。
     */
    public static void trace(String message) {
        if (message == null || message.length() == 0) return;
        String line = stamp() + " [TRACE] " + message;
        Log.i("MwXalJava", message);
        append("xal_java.log", line + '\n');
    }

    /**
     * 记录一个 long 型实参/返回值，原样输出。
     *
     * <p>历史版本在这里额外拼了 {@code (value == 0 ? "（成功）" : "（失败）")}，
     * 于是 {@code runNativeCallbackOnUiThread taskId = 531593834624} 被渲染成
     * 「taskId = 531593834624（失败）」——taskId 只是个任务标识，非 0 天经地义，
     * 这个「失败」纯属伪造出来的误导，k 轮差点据此误判 native 回调通道坏了。
     * 数值就用数值表达，成功与否由 {@link #traceStep} 之类的显式调用说清楚。
     */
    public static void traceValue(String tag, long value) {
        trace(tag + " = " + value);
    }

    /** 需要表达「这一步成了/没成」时用这个，不要靠数值猜。 */
    public static void traceStep(String what, boolean ok) {
        trace(what + (ok ? " → 成功" : " → 失败"));
    }

    /**
     * 记录一次被 catch 吞掉的异常。
     *
     * <p>用途：{@code MainActivity.runNativeCallbackOnUiThread(J)} 原始实现是
     * {@code FutureTask.get()} 外面套一个空 catch，异常被静默丢弃。而这条通道
     * 正是 native 投递 UI 任务的唯一入口——它要是抛了 {@code ExecutionException}，
     * 等于 native 想让 Java 干活但活没干成，且现场什么都不留。有了这个打点，
     * 「native 投了任务但执行失败」和「native 根本没投任务」才分得开。
     */
    public static void traceThrow(String what, Throwable t) {
        if (t == null) {
            trace(what + " → 抛出 null");
            return;
        }
        String msg = t.getMessage();
        trace(what + " → 抛出 " + t.getClass().getName()
                + (msg == null ? "" : "：" + msg));
    }

    /** XalLogger.Log 的旁路：XAL Java 层所有日志（含 native 上报的错误）落盘 + logcat。 */
    public static void xalLog(String message) {
        if (message == null || message.length() == 0) return;
        String line = stamp() + " [XAL] " + message;
        // 同时打 logcat：即使 files 目录不可写，adb logcat -s MwXalJava 也能抓到，
        // 不会再出现「自检页空、也不知道 XAL 到底报了什么」的盲区。
        Log.i("MwXalJava", message);
        append("xal_java.log", line + '\n');
    }

    /**
     * 请求<strong>发起</strong>记录。
     *
     * <p>原来的日志只有 {@code onResponse} 和 {@code onFailure} 两个出口，
     * 于是存在一个致命盲区：请求发出去了，但既没响应也没抛异常（一直挂着、
     * 或 native 自己先放弃了），日志里就是一片空白——和「根本没发请求」
     * 完全无法区分。授权链卡在 OIDC 元数据之后就是这个状态。
     *
     * <p>这里在 {@code doRequestAsync} 把 Request 交给 okhttp 之前记一行，
     * 于是序列日志变成「→ 发起 / ← 响应」成对出现，缺哪一半一目了然。
     * 只记 method + scheme://host/path，query 和 body 一律不落盘。
     */
    public static void requestIssued(Object request) {
        if (request == null) return;
        try {
            Class<?> rc = request.getClass();
            Object method = rc.getMethod("method").invoke(request);
            Object httpUrl = rc.getMethod("url").invoke(request);
            String line = stamp() + " → " + method + " " + hostOf(String.valueOf(httpUrl));
            Log.i(TAG, line);
            append(SEQ_NAME, line + '\n');
        } catch (Throwable ignored) {
        }
    }

    /**
     * 高信号进度标记，写 {@code xal_java.log} 的 {@code [AUTH]} 前缀。
     *
     * <p>和 {@link #trace} 的区别：trace 用在「我们自己的代码路径」上，
     * auth 专门用在<strong>native 回调进 Java 的授权桥接方法</strong>上
     * （getAccessToken / setLoginInformation / requestIntegrityToken …）。
     * 这些方法一旦被调用，就说明 native 已经走到那一步，于是可以精确定位
     * 「授权链在 native 里到底停在哪一次 Java 回调之前」。
     */
    public static void auth(String message) {
        if (message == null || message.length() == 0) return;
        // 去抖：这些 getter 有可能被 native 在渲染循环里反复调用，
        // 1 秒内同一条消息只记一次，避免把 128KB 的日志刷爆后整份被轮转删除。
        synchronized (LOCK) {
            long now = System.currentTimeMillis();
            if (message.equals(lastAuthMsg) && now - lastAuthAt < 1000L) return;
            lastAuthMsg = message;
            lastAuthAt = now;
        }
        String line = stamp() + " [AUTH] " + message;
        Log.i("MwXalJava", line);
        append("xal_java.log", line + '\n');
    }

    private static String lastAuthMsg;
    private static long lastAuthAt;

    /**
     * native → Java 桥接打点，写 {@code xal_java.log} 的 {@code [BRIDGE]} 前缀。
     *
     * <p>为什么需要它：第 i 轮的 {@code [AUTH]} 只覆盖了 10 个「授权相关」方法，
     * 结果整块为空，只证明了「native 没走这 10 个方法」，证明不了它到底走没走别的。
     * 而 Bedrock 1.26.66 的 OIDC 设备会话引导真正依赖的是一批<strong>从来没被观测过</strong>
     * 的桥接：{@code getSecureStorageKey}（设备私钥存取）、{@code createUUID}、
     * {@code deviceIdCorrelationStart}、{@code displayDialog}（错误弹窗）、
     * {@code runNativeCallbackOnUiThread}（native 投 UI 任务的唯一通道）。
     *
     * <p>去抖 250ms／同标签：{@code createUUID} 这类方法可能被渲染循环反复调用，
     * 不去抖会把 128KB 的日志瞬间刷满轮转掉，反而丢掉真正的断点证据。
     */
    public static void bridge(String tag) {
        if (tag == null || tag.length() == 0) return;
        record("", tag);
    }

    /** 同上，附带一个值的摘要（长度 / 前若干字符），用于返回值观测。 */
    public static void bridgeValue(String tag, String value) {
        if (tag == null || tag.length() == 0) return;
        record(" = " + summarize(value), tag);
    }

    private static void record(String suffix, String tag) {
        synchronized (LOCK) {
            long now = System.currentTimeMillis();
            Long last = bridgeSeenAt.get(tag);
            if (last != null && now - last < 250L) return;
            bridgeSeenAt.put(tag, now);
        }
        String line = stamp() + " [BRIDGE] " + tag + suffix;
        Log.i("MwXalJava", line);
        append("xal_java.log", line + '\n');
    }

    /**
     * 一次性事件专用：<b>不去抖</b>、<b>不截到 24 字符</b>、换行压成 ⏎。
     *
     * <p>{@link #bridgeValue} 为了防渲染循环刷屏做了 250ms 同标签去抖，
     * 但 {@code launchUri} / {@code throwRuntimeExceptionFromNative} 这类
     * 「只出现一次、出现就必须完整看清」的事件不能被去抖吃掉，
     * 也不能把错误正文截在前 24 个字符——上一轮 {@code https://aka.ms/mcerrorco…}
     * 就是被截断的，只剩 27 字符却能靠长度反推，纯属运气。
     */
    public static void bridgeRaw(String tag, String value) {
        if (tag == null || tag.length() == 0) return;
        String v = value == null ? "null" : value.replace('\n', '⏎').replace('\r', ' ');
        if (v.length() > 400) {
            v = v.substring(0, 400) + "…(共 " + value.length() + " 字符)";
        }
        String line = stamp() + " [BRIDGE] " + tag + " = " + v;
        Log.i("MwXalJava", line);
        append("xal_java.log", line + '\n');
    }

    /** int 参数打点（{@code displayDialog} 的 dialog id 之类）。 */
    public static void bridgeInt(String tag, int value) {
        bridgeRaw(tag, String.valueOf(value));
    }

    /**
     * {@code launchUri} 专用：记完整 URL，并把<b>谁调用的</b>一并记下来。
     *
     * <p>两条路必须分得开：
     * <ul>
     *   <li>native 经 JNI 直接调 → 栈里没有任何 Java 帧，记 {@code native/JNI}；</li>
     *   <li>{@code MinecraftWebViewClient.shouldOverrideUrlLoading} 转发 → 栈里会直接出现该类。</li>
     * </ul>
     * 前者意味着 Bedrock 的 C++ 自己决定跳出浏览器（多半是出错弹窗的「了解详情」），
     * 后者意味着它先开了 WebView、页面自己跳到外部链接。这两种结论完全相反，
     * 上一轮因为只记了 URL，分不出来。
     */
    public static void bridgeUri(String uri) {
        String caller = "native/JNI（栈里无 Java 帧）";
        StackTraceElement[] st = new Throwable().getStackTrace();
        for (StackTraceElement e : st) {
            String c = e.getClassName();
            if (c == null) continue;
            if (c.equals("com.mojang.minecraftpe.MainActivity")) continue;
            if (c.startsWith("com.mineways.")) continue;
            caller = c + "." + e.getMethodName() + ":" + e.getLineNumber();
            break;
        }
        bridgeRaw("launchUri ← " + caller, uri);
    }

    /**
     * 诊断期开关：{@code aka.ms} 错误码帮助页<b>不真的拉浏览器</b>。
     *
     * <p>它会抢前台，把游戏的 graphics context 打掉（l 轮日志里
     * {@code [Graphics] The graphics context was lost} 就发生在 Intent 之后 750ms），
     * 于是「弹出错误页之后游戏还做了什么」被这个副作用盖住了。
     * 拦掉之后游戏留在前台，能看清后续动作。其它 URL 一律照常放行。
     */
    public static boolean allowLaunch(String uri) {
        if (uri == null) return true;
        String u = uri.toLowerCase(Locale.US);
        if (u.contains("aka.ms/")
                || u.contains("support.xbox.com")
                || u.contains("account.microsoft.com/errors")
                || u.contains("xbox.com/link")) {
            bridgeRaw("launchUri 已拦截（帮助/错误页，不拉浏览器，保持游戏前台）", uri);
            return false;
        }
        return true;
    }

    /** 只记长度和头部，绝不落盘完整密钥/令牌。 */
    private static String summarize(String v) {
        if (v == null) return "null";
        if (v.length() == 0) return "空串(len=0)";
        String head = v.length() <= 24 ? v : v.substring(0, 24) + "…";
        return "len=" + v.length() + " \"" + head.replace('\n', ' ') + "\"";
    }

    private static final java.util.HashMap<String, Long> bridgeSeenAt = new java.util.HashMap<>();

    /** 给 {@code ThreadDump} 用的公开时间戳。 */
    public static String stampPublic() {
        return stamp();
    }

    /** okhttp onResponse：非 2xx 同样会让 XAL 判定「无法连接服务器」。 */
    public static void response(long requestId, int code) {
        response(requestId, code, null, null);
    }

    /**
     * okhttp onResponse（带请求信息）。
     *
     * <p>401 有两种完全不同的含义，必须靠这两项区分：
     * <ul>
     *   <li>请求根本没带 {@code Authorization} → token 没拿到，XAL 还没登录成功；</li>
     *   <li>带了但被拒 → token 无效、titleId/scid 不匹配，或被服务端风控。</li>
     * </ul>
     * 域名同样关键：{@code *.events.data.microsoft.com}（1DS 遥测）返回 401 是常态噪声，
     * {@code *.xboxlive.com} / {@code *.playfabapi.com} 返回 401 才是致命的那一次。
     *
     * <p>只记 host + path，丢掉 query 和 fragment；Authorization 只记 scheme 和长度，
     * 绝不落盘 token。
     */
    public static void response(long requestId, int code, String url, String authHeader) {
        String host = hostOf(url);
        String auth = authSummary(authHeader);
        // 所有响应都进序列日志：只留失败记录时看不到「前面哪一步成功过」，
        // 而登录失败往往是一条链上某一步被拒。
        append(SEQ_NAME, stamp() + " " + code + "  " + host + "  auth=" + auth + '\n');
        if (code >= 200 && code < 300) return;
        String text = stamp() + " requestId=" + requestId + " HTTP " + code
                + "  " + host + "  auth=" + auth + '\n';
        Log.w(TAG, text.trim());
        append(LOG_NAME, text);
    }

    /** 只保留 scheme://host/path，去掉 query/fragment。 */
    private static String hostOf(String url) {
        if (url == null || url.length() == 0) return "url=未知";
        String s = url;
        int q = s.indexOf('?');
        if (q >= 0) s = s.substring(0, q);
        int f = s.indexOf('#');
        if (f >= 0) s = s.substring(0, f);
        // 超长路径（含 base64 / 长 id）截断，保证一行看得完。
        if (s.length() > 160) s = s.substring(0, 160) + "…";
        return s;
    }

    /** Authorization 只记 scheme 与长度；没有则明确写「缺失」。 */
    private static String authSummary(String header) {
        if (header == null || header.length() == 0) return "缺失";
        int space = header.indexOf(' ');
        String scheme = space > 0 ? header.substring(0, space) : header;
        if (scheme.length() > 24) scheme = scheme.substring(0, 24) + "…";
        return scheme + "(len=" + header.length() + ")";
    }

    private static String stamp() {
        return new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(new Date());
    }

    private static void append(String name, String text) {
        synchronized (LOCK) {
            FileWriter writer = null;
            try {
                File dir = logDir();
                if (dir == null) return;
                File f = new File(dir, name);
                if (f.length() > 128 * 1024) {
                    //noinspection ResultOfMethodCallIgnored
                    f.delete();
                }
                writer = new FileWriter(f, true);
                writer.write(text);
                writer.write('\n');
            } catch (Throwable ignored) {
            } finally {
                if (writer != null) {
                    try {
                        writer.close();
                    } catch (Throwable ignored) {
                    }
                }
            }
        }
    }

    private static File logDir() {
        // 正确路径：/data/user/0/<pkg>/files
        // 旧实现遍历 /data/user/0 的每个「用户 id 目录」(0/10/...) 后再拼
        // "com.mineways/files"，得到 /data/user/0/0/com.mineways/files —— 不存在，
        // 导致 append() 每次静默失败：日志从来没写过，自检页也永远读不到。
        // 用候选路径直接判定，任何一个存在即可，不依赖 Application 是否已 attach。
        String[] candidates = {
                "/data/user/0/" + PKG + "/files",
                "/data/data/" + PKG + "/files",
        };
        for (String path : candidates) {
            try {
                File f = new File(path);
                if (f.isDirectory()) return f;
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    /** 自检页用：读 XAL Java 日志最近 maxChars 个字符。 */
    public static String tailXal(int maxChars) {
        return tail("xal_java.log", maxChars);
    }

    /** 自检页用：读 libHttpClient 全部请求序列（含 2xx）。 */
    public static String tailSeq(int maxChars) {
        return tail(SEQ_NAME, maxChars);
    }

    /** 自检页用：读 OIDC 元数据 / 发现文档的响应体（定位下一步该发哪个请求）。 */
    public static String tailBody(int maxChars) {
        return tail(BODY_NAME, maxChars);
    }

    /** 自检页用：读游戏拉起的每一个 Intent（登录页/浏览器/TCUI 到底有没有被拉起）。 */
    public static String tailIntent(int maxChars) {
        return tail(INTENT_NAME, maxChars);
    }

    /**
     * 自检页用：只取 {@code [AUTH]} 进度标记。
     *
     * <p>这是整份诊断里信息密度最高的一块：它按时间顺序列出 native
     * 每一次回调 Java 授权桥接的动作。读法：
     * <ul>
     *   <li>只有 {@code requestIntegrityToken} → native 进了完整性校验，卡在之后的 token 交换；</li>
     *   <li>有 {@code 索取 accessToken/profileId} → native 认为已登录，开始取账号；</li>
     *   <li>有 {@code 回写 refreshToken/sessionID} → native 真的拿到令牌了，登录成功；</li>
     *   <li>一条都没有 → native 连第一次 Java 回调都没走，停在自己内部的判据上。</li>
     * </ul>
     */
    public static String tailAuth(int maxChars) {
        String all = tail("xal_java.log", 256 * 1024);
        if (all == null || all.length() == 0) return "";
        StringBuilder sb = new StringBuilder();
        for (String line : all.split("\n")) {
            if (line.contains("[AUTH]")) sb.append(line).append('\n');
        }
        String out = sb.toString();
        if (out.length() > maxChars) out = out.substring(out.length() - maxChars);
        return out;
    }

    /**
     * 读取 {@code [BRIDGE]} 打点。
     *
     * <p>和 {@link #tailAuth} 的区别：{@code [AUTH]} 只覆盖 10 个「授权相关」方法，
     * 而第 i 轮实测证明那 10 个方法在原始 1.26.66 里<strong>根本不存在</strong>
     * （{@code initializeLibHttpClient} / {@code initializeXboxLive} 是旧版移植残留），
     * 所以它永远为空，什么也证明不了。
     *
     * <p>{@code [BRIDGE]} 打在原始 1.26.66 <strong>确实存在</strong>的桥接方法上：
     * {@code getSecureStorageKey}（设备私钥存取）、{@code createUUID}、
     * {@code deviceIdCorrelationStart}、{@code launchUri}、
     * {@code runNativeCallbackOnUiThread}、{@code checkLicense}、{@code quit}、
     * {@code onDialogCompleted/Canceled}。这些一旦出现，就能确定 native 推进到了哪一步。
     */
    public static String tailBridge(int maxChars) {
        String all = tail("xal_java.log", 256 * 1024);
        if (all == null || all.length() == 0) return "";
        StringBuilder sb = new StringBuilder();
        for (String line : all.split("\n")) {
            if (line.contains("[BRIDGE]")) sb.append(line).append('\n');
        }
        String out = sb.toString();
        if (out.length() > maxChars) out = out.substring(out.length() - maxChars);
        return out;
    }

    /**
     * 记录游戏侧发起的 Intent。
     *
     * <p>为什么需要：1.26 的登录 UI 不再走 XAL 的 {@code BrowserLaunchActivity}，
     * 而是游戏自带的 {@code com.mojang.minecraftpe.Webview.MinecraftWebview}
     * 与 {@code com.microsoft.xboxtcui.XboxTcuiWindowDialog}。这两个是不是真的被拉起，
     * 只能从 {@code startActivity} 的参数看出来。只记组件/action/URL 的
     * scheme+host+path，不记 query（里面可能带 authorization_code）。
     */
    public static void intent(String from, android.content.Intent intent) {
        StringBuilder sb = new StringBuilder();
        sb.append(stamp()).append(" [INTENT] ").append(from).append(" : ");
        try {
            if (intent == null) {
                sb.append("null");
            } else {
                if (intent.getComponent() != null) {
                    sb.append(intent.getComponent().flattenToShortString());
                } else if (intent.getPackage() != null) {
                    sb.append("pkg=").append(intent.getPackage());
                } else {
                    sb.append("(隐式)");
                }
                sb.append(" action=").append(intent.getAction());
                android.net.Uri data = intent.getData();
                if (data != null) {
                    sb.append(" data=").append(shortUri(data.toString()));
                }
                if (intent.getExtras() != null) {
                    sb.append(" extras=").append(intent.getExtras().keySet());
                }
                if (intent.getFlags() != 0) {
                    sb.append(" flags=0x").append(Integer.toHexString(intent.getFlags()));
                }
            }
        } catch (Throwable t) {
            sb.append("(解析异常 ").append(t).append(')');
        }
        String line = sb.toString();
        Log.i("MwXalJava", line);
        append(INTENT_NAME, line + '\n');
    }

    /**
     * 抓 OIDC 元数据响应体。
     *
     * <p>参数用 {@link Object} 而不是 {@code okhttp3.Response}：宿主 app 模块的编译
     * classpath 里没有 okhttp，写死类型会编译不过；反射调用只发生在
     * well-known / discovery / openid 这几条元数据请求上，开销可以忽略。
     *
     * <p>只对元数据端点抓 body：这些是公开文档（issuer、各 endpoint、JWKS），
     * 不含账号信息；token 端点不抓，避免把凭据落盘。
     */
    public static void responseDetail(long requestId, Object response) {
        if (response == null) return;
        try {
            Class<?> rc = response.getClass();
            int code = (Integer) rc.getMethod("code").invoke(response);
            Object request = rc.getMethod("request").invoke(response);
            if (request == null) return;
            Object httpUrl = request.getClass().getMethod("url").invoke(request);
            String url = String.valueOf(httpUrl);
            String lower = url.toLowerCase(Locale.US);
            boolean metadata = lower.contains("well-known")
                    || lower.contains("openid")
                    || lower.contains("discovery")
                    || lower.contains("/keys");
            if (!metadata) return;
            String body;
            try {
                Object respBody = rc.getMethod("peekBody", long.class).invoke(response, 6000L);
                body = (String) respBody.getClass().getMethod("string").invoke(respBody);
            } catch (Throwable t) {
                body = "(读取 body 失败：" + t + ")";
            }
            String text = "===== " + stamp() + " HTTP " + code + " " + hostOf(url)
                    + " requestId=" + requestId + " =====\n"
                    + String.valueOf(body).replace('\n', ' ').replace('\r', ' ') + "\n\n";
            Log.i(TAG, "BODY " + hostOf(url) + " len=" + (body == null ? 0 : body.length()));
            append(BODY_NAME, text);
        } catch (Throwable t) {
            Log.w(TAG, "responseDetail 失败", t);
        }
    }

    /** URL 只留 scheme://host/path，丢掉 query / fragment，并截断超长路径。 */
    private static String shortUri(String raw) {
        if (raw == null) return "";
        String out = raw;
        try {
            android.net.Uri u = android.net.Uri.parse(raw);
            String path = u.getPath();
            out = u.getScheme() + "://" + u.getHost() + (path == null ? "" : path);
        } catch (Throwable ignored) {
        }
        if (out.length() > 300) out = out.substring(0, 300) + "…";
        return out;
    }

    /**
     * 自检页用：把日志存储的真实状态如实报出来。
     *
     * <p>之前反复出现「诊断区空，但到底是没日志还是日志写不进去」无法区分。
     * 这里直接列出候选目录的 exists / 可写性、目标文件的长度和 mtime，
     * 让「文件根本不存在」和「文件存在但内容为空」变成两个可判读的状态。
     */
    public static String storageReport() {
        StringBuilder sb = new StringBuilder();
        String[] candidates = {
                "/data/user/0/" + PKG + "/files",
                "/data/data/" + PKG + "/files",
        };
        sb.append("日志目录候选：\n");
        for (String path : candidates) {
            File d = new File(path);
            sb.append("  ").append(path)
                    .append("  exists=").append(d.exists())
                    .append(" dir=").append(d.isDirectory())
                    .append(" write=").append(d.canWrite())
                    .append('\n');
        }
        File dir = logDir();
        sb.append("选定目录：").append(dir == null ? "（null，日志无法落盘）" : dir.getAbsolutePath()).append('\n');
        if (dir != null) {
            for (String name : new String[]{"xal_java.log", LOG_NAME, SEQ_NAME, BODY_NAME, INTENT_NAME}) {
                File f = new File(dir, name);
                sb.append("  ").append(name)
                        .append("  exists=").append(f.exists())
                        .append(" len=").append(f.exists() ? f.length() : -1)
                        .append(" mtime=").append(f.exists() ? f.lastModified() : 0)
                        .append('\n');
            }
        }
        return sb.toString();
    }

    /** 自检页用：主动写一条并回读，用来证明「写→读」链路本身是通的。 */
    public static boolean selfTest() {
        String marker = "SELFTEST-" + System.currentTimeMillis();
        trace("诊断自检 " + marker);
        String got = tailXal(8192);
        return got.contains(marker);
    }

    /** 自检页用：读最近 maxChars 个字符。 */
    public static String tail(int maxChars) {
        return tail(LOG_NAME, maxChars);
    }

    private static String tail(String name, int maxChars) {
        try {
            File dir = logDir();
            if (dir == null) return "";
            File f = new File(dir, name);
            if (!f.exists()) return "";
            RandomAccessFile raf = new RandomAccessFile(f, "r");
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
        try {
            File dir = logDir();
            if (dir != null) {
                for (String name : new String[]{LOG_NAME, SEQ_NAME, BODY_NAME, INTENT_NAME, "xal_java.log"}) {
                    //noinspection ResultOfMethodCallIgnored
                    new File(dir, name).delete();
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
