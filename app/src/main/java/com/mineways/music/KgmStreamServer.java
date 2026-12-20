package com.mineways.music;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 只监听 {@code 127.0.0.1} 的极简 HTTP 服务，把 KGM 当"网络音频流"喂给 MediaPlayer。
 *
 * <p><b>这是「无损播放 + 不落盘」的落点。</b>KGM 的 XOR 流密码支持随机访问
 * （{@link KgmCore#decode} 只依赖绝对偏移），所以：
 * <pre>
 *   MediaPlayer ──HTTP Range──▶ 本服务 ──seek+解密这一段──▶ 原 .kgm 文件
 *                                 │
 *                                 └─ 明文只在内存里，从不写盘
 * </pre>
 * 播放器拖进度条时发新的 {@code Range: bytes=a-b}，服务端直接 seek 到 {@code a}
 * 解这一段返回 {@code 206}，不需要从头解、不需要整文件落盘。
 *
 * <p>端口随机、只绑回环，局域网访问不到；音频数据不出本机。
 *
 * <p>端点：
 * <pre>
 *   GET /stream/&lt;id&gt;  音频流（支持 Range，206 Partial Content）
 *   GET /info/&lt;id&gt;    真实格式参数 JSON（采样率 / 位深 / 时长 / 是否无损）
 *   GET /health        {"ok":true,"tracks":N}
 * </pre>
 */
public final class KgmStreamServer {

    private static final String TAG = "KgmStream";

    /** 一次读盘/解密的块大小。太小 syscall 多，太大首字节延迟高。 */
    private static final int CHUNK = 64 * 1024;

    /** 单条连接最长空闲时间，避免播放器异常退出后线程吊死。 */
    private static final int IDLE_MS = 30_000;

    private final ServerSocket server;
    private final Thread acceptor;
    private volatile boolean running = true;

    /** id → 曲目（一个 id 对应一个已探测过的 KGM 文件）。 */
    private final Map<String, Track> tracks = new ConcurrentHashMap<>();

    private final AtomicInteger seq = new AtomicInteger();

    /** 一条曲目：文件通道 + 私钥 + 公钥前缀 + 真实参数。 */
    static final class Track {
        final String id;
        final FileChannel channel;
        final byte[] ownKey;
        final byte[] pubKey;
        final KgmCore.Info info;
        final String name;

        Track(String id, FileChannel channel, byte[] ownKey, byte[] pubKey,
                KgmCore.Info info, String name) {
            this.id = id;
            this.channel = channel;
            this.ownKey = ownKey;
            this.pubKey = pubKey;
            this.info = info;
            this.name = name;
        }
    }

    private KgmStreamServer(ServerSocket s) {
        this.server = s;
        this.acceptor = new Thread(this::acceptLoop, "kgm-stream-accept");
        this.acceptor.setDaemon(true);
    }

    /**
     * 启动服务（幂等：已经在跑就直接返回同一个实例）。
     *
     * <p>绑 {@code 127.0.0.1:0} 让系统挑空闲端口，避免和应用内其它服务撞。
     */
    public static KgmStreamServer start() throws IOException {
        ServerSocket s = new ServerSocket();
        s.setReuseAddress(true);
        s.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 32);
        KgmStreamServer sv = new KgmStreamServer(s);
        sv.acceptor.start();
        return sv;
    }

    public int port() {
        return server.getLocalPort();
    }

    /** 注册一条 KGM 曲目，返回可直接给 MediaPlayer 的 URL。 */
    public String register(FileChannel channel, byte[] ownKey, byte[] pubKey,
            KgmCore.Info info, String name) {
        String id = "t" + seq.incrementAndGet();
        tracks.put(id, new Track(id, channel, ownKey, pubKey, info, name));
        return "http://127.0.0.1:" + port() + "/stream/" + id;
    }

    /** 直接拿曲目信息（给界面显示真实音质用）。 */
    public Track track(String id) {
        return tracks.get(id);
    }

    public void unregister(String url) {
        if (url == null) {
            return;
        }
        int i = url.lastIndexOf("/stream/");
        if (i < 0) {
            return;
        }
        String id = url.substring(i + "/stream/".length());
        int q = id.indexOf('?');
        if (q >= 0) {
            id = id.substring(0, q);
        }
        tracks.remove(id);
    }

    public void stop() {
        running = false;
        try {
            server.close();
        } catch (Throwable ignored) {
        }
        tracks.clear();
    }

    // ------------------------------------------------------------ 接入循环

    private void acceptLoop() {
        while (running) {
            try {
                Socket c = server.accept();
                Thread t = new Thread(() -> handle(c), "kgm-stream-conn");
                t.setDaemon(true);
                t.start();
            } catch (Throwable t) {
                if (!running) {
                    return;
                }
            }
        }
    }

    private void handle(Socket c) {
        try {
            c.setSoTimeout(IDLE_MS);
            c.setTcpNoDelay(true);
            InputStream in = new BufferedInputStream(c.getInputStream(), 8192);
            OutputStream out = new BufferedOutputStream(c.getOutputStream(), CHUNK);

            String requestLine = readLine(in);
            if (requestLine == null || requestLine.isEmpty()) {
                return;
            }
            String[] parts = requestLine.split(" ");
            if (parts.length < 2) {
                return;
            }
            String method = parts[0];
            String path = parts[1];

            Map<String, String> headers = new LinkedHashMap<>();
            String line;
            while ((line = readLine(in)) != null && !line.isEmpty()) {
                int colon = line.indexOf(':');
                if (colon > 0) {
                    headers.put(line.substring(0, colon).trim().toLowerCase(Locale.ROOT),
                            line.substring(colon + 1).trim());
                }
            }

            if (!"GET".equals(method) && !"HEAD".equals(method)) {
                sendError(out, 405, "Method Not Allowed");
                return;
            }

            if (path.startsWith("/health")) {
                byte[] body = ("{\"ok\":true,\"tracks\":" + tracks.size() + "}")
                        .getBytes(StandardCharsets.UTF_8);
                sendBytes(out, 200, "application/json", body, null, false);
                return;
            }

            if (path.startsWith("/info/")) {
                String id = path.substring("/info/".length());
                Track t = tracks.get(id);
                if (t == null) {
                    sendError(out, 404, "Not Found");
                    return;
                }
                byte[] body = infoJson(t).getBytes(StandardCharsets.UTF_8);
                sendBytes(out, 200, "application/json; charset=utf-8", body, null, false);
                return;
            }

            if (path.startsWith("/stream/")) {
                String id = path.substring("/stream/".length());
                int q = id.indexOf('?');
                if (q >= 0) {
                    id = id.substring(0, q);
                }
                Track t = tracks.get(id);
                if (t == null) {
                    sendError(out, 404, "Not Found");
                    return;
                }
                stream(out, t, headers, "HEAD".equals(method));
                return;
            }

            sendError(out, 404, "Not Found");
        } catch (Throwable ignored) {
        } finally {
            try {
                c.close();
            } catch (Throwable ignored) {
            }
        }
    }

    // ------------------------------------------------------------ 流式响应

    private void stream(OutputStream out, Track t, Map<String, String> headers, boolean headOnly)
            throws IOException {
        long total = t.info.audioSize;
        long start = 0;
        long end = total - 1;
        boolean partial = false;

        String range = headers.get("range");
        if (range != null && range.startsWith("bytes=")) {
            String spec = range.substring("bytes=".length()).trim();
            int dash = spec.indexOf('-');
            if (dash >= 0) {
                try {
                    String a = spec.substring(0, dash).trim();
                    String b = spec.substring(dash + 1).trim();
                    if (a.isEmpty() && !b.isEmpty()) {
                        // bytes=-N：最后 N 字节
                        long n = Long.parseLong(b);
                        start = Math.max(0, total - n);
                    } else if (!a.isEmpty()) {
                        start = Long.parseLong(a);
                        if (!b.isEmpty()) {
                            end = Math.min(Long.parseLong(b), total - 1);
                        }
                    }
                    if (start < 0) {
                        start = 0;
                    }
                    if (end >= total) {
                        end = total - 1;
                    }
                    if (start > end || start >= total) {
                        sendRangeNotSatisfiable(out, total);
                        return;
                    }
                    partial = true;
                } catch (NumberFormatException e) {
                    start = 0;
                    end = total - 1;
                    partial = false;
                }
            }
        }

        long len = end - start + 1;
        StringBuilder h = new StringBuilder(256);
        h.append(partial ? "HTTP/1.1 206 Partial Content\r\n" : "HTTP/1.1 200 OK\r\n");
        h.append("Content-Type: ").append(t.info.mime).append("\r\n");
        h.append("Accept-Ranges: bytes\r\n");
        h.append("Content-Length: ").append(len).append("\r\n");
        if (partial) {
            h.append("Content-Range: bytes ").append(start).append('-').append(end)
                    .append('/').append(total).append("\r\n");
        }
        // 播放器会反复发 Range，允许复用连接省握手；但每次请求都重新开文件句柄，
        // 保证并发拖动时不会互相踩 seek 位置。
        h.append("Connection: keep-alive\r\n");
        h.append("Cache-Control: no-store\r\n");
        h.append("\r\n");
        out.write(h.toString().getBytes(StandardCharsets.US_ASCII));
        out.flush();
        if (headOnly) {
            return;
        }

        try {
            long pos = start;
            long remain = len;
            while (remain > 0 && running) {
                int want = (int) Math.min(CHUNK, remain);
                byte[] chunk = KgmCore.decodeRange(t.channel, t.ownKey, t.pubKey, pos, want);
                if (chunk.length == 0) {
                    break;
                }
                out.write(chunk, 0, chunk.length);
                out.flush();
                pos += chunk.length;
                remain -= chunk.length;
            }
        } catch (Throwable ignored) {
        }
    }

    private String infoJson(Track t) {
        KgmCore.Info i = t.info;
        StringBuilder sb = new StringBuilder(256);
        sb.append('{')
                .append("\"name\":\"").append(esc(t.name)).append("\",")
                .append("\"codec\":\"").append(esc(i.codec)).append("\",")
                .append("\"mime\":\"").append(esc(i.mime)).append("\",")
                .append("\"audioSize\":").append(i.audioSize).append(',')
                .append("\"sampleRate\":").append(i.sampleRate).append(',')
                .append("\"channels\":").append(i.channels).append(',')
                .append("\"bitsPerSample\":").append(i.bitsPerSample).append(',')
                .append("\"durationMs\":").append(i.durationMs).append(',')
                .append("\"bitrateKbps\":").append(i.bitrateKbps).append(',')
                .append("\"lossless\":").append(i.lossless)
                .append('}');
        return sb.toString();
    }

    private static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }

    // ------------------------------------------------------------ HTTP 小工具

    private void sendBytes(OutputStream out, int code, String type, byte[] body,
            String extra, boolean headOnly) throws IOException {
        StringBuilder h = new StringBuilder(160);
        h.append("HTTP/1.1 ").append(code).append(' ').append(code == 200 ? "OK" : "Error").append("\r\n");
        h.append("Content-Type: ").append(type).append("\r\n");
        h.append("Content-Length: ").append(body.length).append("\r\n");
        h.append("Cache-Control: no-store\r\n");
        if (extra != null) {
            h.append(extra);
        }
        h.append("Connection: close\r\n\r\n");
        out.write(h.toString().getBytes(StandardCharsets.US_ASCII));
        if (!headOnly) {
            out.write(body);
        }
        out.flush();
    }

    private void sendError(OutputStream out, int code, String msg) throws IOException {
        byte[] b = msg.getBytes(StandardCharsets.UTF_8);
        StringBuilder h = new StringBuilder(120);
        h.append("HTTP/1.1 ").append(code).append(' ').append(msg).append("\r\n");
        h.append("Content-Type: text/plain; charset=utf-8\r\n");
        h.append("Content-Length: ").append(b.length).append("\r\n");
        h.append("Connection: close\r\n\r\n");
        out.write(h.toString().getBytes(StandardCharsets.US_ASCII));
        out.write(b);
        out.flush();
    }

    private void sendRangeNotSatisfiable(OutputStream out, long total) throws IOException {
        String h = "HTTP/1.1 416 Range Not Satisfiable\r\n"
                + "Content-Range: bytes */" + total + "\r\n"
                + "Content-Length: 0\r\n"
                + "Connection: close\r\n\r\n";
        out.write(h.getBytes(StandardCharsets.US_ASCII));
        out.flush();
    }

    private static String readLine(InputStream in) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream(128);
        int c;
        while ((c = in.read()) >= 0) {
            if (c == '\n') {
                break;
            }
            if (c != '\r') {
                bos.write(c);
            }
            if (bos.size() > 8192) {
                break;
            }
        }
        if (c < 0 && bos.size() == 0) {
            return null;
        }
        return new String(bos.toByteArray(), StandardCharsets.ISO_8859_1);
    }

    /** URL 解码（给可能带中文的 id 用）。 */
    static String decode(String s) {
        try {
            return URLDecoder.decode(s, "UTF-8");
        } catch (Throwable t) {
            return s;
        }
    }

    /** 把曲目列表快照给诊断用。 */
    public List<String> ids() {
        return new ArrayList<>(tracks.keySet());
    }
}
