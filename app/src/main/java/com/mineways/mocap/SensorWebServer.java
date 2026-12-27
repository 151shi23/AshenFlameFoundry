package com.mineways.mocap;

import android.content.Context;
import android.os.SystemClock;
import android.util.Base64;
import android.util.Log;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLSocket;

/**
 * 动作捕捉「网页子传感器」内置服务：HTTPS + WebSocket，单页网页由 assets 直接提供。
 *
 * <p>为什么必须 HTTPS：浏览器的 Generic Sensor（AbsoluteOrientationSensor / Gyroscope）
 * 与移动端 DeviceOrientation 都只在安全上下文可用。这里用随包携带的自签 PKCS12
 * （assets/mocap/mocap-web.p12）起 TLS，浏览器首次访问点「高级 → 继续前往」即可。
 *
 * <p>协议（JSON over WebSocket）：
 * <pre>
 *   网页 → 主机：hello {name,caps} / s {ct,q?,e?,g?,src} / bind {bone,rev} / pong {id}
 *   主机 → 网页：welcome {id,bone,rev,hz,calibMs} / status {phase,frames} / bind {bone,rev} / ping {id}
 * </pre>
 *
 * <p>解算与合并全部委托给纯 Java 的 {@link WebSensorSession}；本类只负责传输与生命周期。
 */
public final class SensorWebServer {

    public interface Listener {
        /** 节点接入 / 断开 / 绑定变化 / 采集阶段变化（后台线程回调，UI 需自行 post 主线程）。 */
        void onChanged();
    }

    private static final String TAG = "MocapWeb";
    private static final String PASS = "mineways-mocap";
    private static final String ASSET_HTML = "mocap/sensor_web.html";
    private static final String ASSET_P12 = "mocap/mocap-web.p12";
    private static final String WS_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";
    private static final int MAX_HEADER = 32 * 1024;
    private static final int MAX_WS_TEXT = 64 * 1024;

    private final Context ctx;
    private final Listener listener;
    private final WebSensorSession session = new WebSensorSession();
    private final Map<String, Conn> conns = new ConcurrentHashMap<>();
    private final Map<Integer, Long> pingSent = new ConcurrentHashMap<>();
    private final AtomicInteger pingId = new AtomicInteger(1);
    private final AtomicLong lastChanged = new AtomicLong(0);
    private final String token;

    /** 所有 WS 写帧串行投递到后台单线程执行器：严禁在主线程直接写 SSL socket（NetworkOnMainThreadException 会误杀连接）。 */
    private final java.util.concurrent.ExecutorService outExec =
            java.util.concurrent.Executors.newSingleThreadExecutor(new java.util.concurrent.ThreadFactory() {
                @Override public Thread newThread(Runnable r) {
                    Thread t = new Thread(r, "mocap-ws-out");
                    t.setDaemon(true);
                    return t;
                }
            });
    private SSLServerSocket server;
    private Thread acceptThread;
    private Thread pingThread;
    private volatile boolean running;
    private byte[] html;
    private int port;

    public SensorWebServer(Context ctx, Listener listener) {
        this.ctx = ctx.getApplicationContext();
        this.listener = listener;
        this.token = String.format(Locale.US, "%06d", new SecureRandom().nextInt(1000000));
    }

    public WebSensorSession session() {
        return session;
    }

    public String token() {
        return token;
    }

    public int port() {
        return port;
    }

    public boolean running() {
        return running;
    }

    /** 启动服务（绑定 0.0.0.0 随机端口）。失败抛异常，由调用方显示原因。 */
    public void start() throws Exception {
        if (running) return;
        html = readAsset(ASSET_HTML);
        SSLContext ssl = buildSsl();
        SSLServerSocket ss = (SSLServerSocket) ssl.getServerSocketFactory().createServerSocket();
        ss.setReuseAddress(true);
        ss.bind(new InetSocketAddress("0.0.0.0", 0));
        try {
            ss.setEnabledProtocols(new String[]{"TLSv1.2"});
        } catch (Throwable ignored) {
        }
        server = ss;
        port = ss.getLocalPort();
        running = true;
        acceptThread = new Thread(this::acceptLoop, "mocap-web-accept");
        acceptThread.setDaemon(true);
        acceptThread.start();
        pingThread = new Thread(this::pingLoop, "mocap-web-ping");
        pingThread.setDaemon(true);
        pingThread.start();
        Log.i(TAG, "started on port " + port + " url=" + url());
    }

    public void stop() {
        running = false;
        for (Conn c : new ArrayList<>(conns.values())) c.close();
        conns.clear();
        pingSent.clear();
        try {
            if (server != null) server.close();
        } catch (Throwable ignored) {
        }
        session.reset();
        server = null;
        port = 0;
        if (pingThread != null) {
            pingThread.interrupt();
            pingThread = null;
        }
        if (acceptThread != null) {
            try {
                acceptThread.join(400);
            } catch (InterruptedException ignored) {
            }
            acceptThread = null;
        }
        try { outExec.shutdownNow(); } catch (Throwable ignored) {}
    }

    /** 当前可用的局域网 IPv4（优先 wlan / ap / wifi 接口），没有则回退 127.0.0.1。 */
    public List<String> ips() {
        List<String> wifi = new ArrayList<>();
        List<String> other = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> en = NetworkInterface.getNetworkInterfaces();
            while (en != null && en.hasMoreElements()) {
                NetworkInterface ni = en.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                String name = ni.getName() == null ? "" : ni.getName().toLowerCase(Locale.US);
                if (name.startsWith("rmnet") || name.startsWith("dummy") || name.startsWith("tun")
                        || name.startsWith("ppp") || name.startsWith("ccmni")) {
                    continue;
                }
                boolean prefer = name.startsWith("wlan") || name.startsWith("ap") || name.startsWith("swlan")
                        || name.startsWith("wifi") || name.startsWith("softap");
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress a = addrs.nextElement();
                    if (!(a instanceof Inet4Address)) continue;
                    if (a.isLoopbackAddress() || a.isLinkLocalAddress()) continue;
                    String ip = a.getHostAddress();
                    if (ip == null) continue;
                    if (a.isSiteLocalAddress()) {
                        if (prefer && !wifi.contains(ip)) wifi.add(ip);
                        else if (!other.contains(ip)) other.add(ip);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        List<String> out = new ArrayList<>();
        out.addAll(wifi);
        for (String ip : other) if (!out.contains(ip)) out.add(ip);
        if (out.isEmpty()) out.add("127.0.0.1");
        return out;
    }

    /** 主入口 URL（二维码用第一个 IP）。 */
    public String url() {
        return "https://" + ips().get(0) + ":" + port + "/?k=" + token;
    }

    /** 所有可用地址（多网卡 / 热点 / WiFi 各一份），供无法扫码时手动输入或复制。 */
    public List<String> urls() {
        List<String> out = new ArrayList<>();
        for (String ip : ips()) out.add("https://" + ip + ":" + port + "/?k=" + token);
        return out;
    }

    /** 手动接入入口（不带配对码的地址，打开后网页里输入配对码）。 */
    public String manualUrl() {
        return "https://" + ips().get(0) + ":" + port + "/";
    }

    /** 主机端修改节点绑定后，把新绑定推给对应网页。 */
    /** 向所有已连接子设备广播开始倒计时（leftSec 秒后自动校准），让子设备同步显示提示。 */
    public void broadcastCountdown(int leftSec) {
        String s = "{\"t\":\"status\",\"phase\":\"countdown\",\"left\":" + Math.max(0, leftSec) + "}";
        for (Conn c : conns.values()) sendText(c, s);
    }

    public void pushBind(WebSensorNode n) {
        if (n == null) return;
        Conn c = conns.get(n.id);
        if (c == null) return;
        sendText(c, "{\"t\":\"bind\",\"bone\":\"" + n.bone.bone + "\",\"rev\":" + n.reversed + "}");
    }

    // ------------------------------------------------------------ 服务端主循环

    private void acceptLoop() {
        while (running) {
            try {
                SSLSocket s = (SSLSocket) server.accept();
                Thread t = new Thread(() -> handle(s), "mocap-web-conn");
                t.setDaemon(true);
                t.start();
            } catch (Throwable e) {
                if (running) Log.w(TAG, "accept failed", e);
            }
        }
    }

    private void pingLoop() {
        while (running) {
            try {
                Thread.sleep(1500);
            } catch (InterruptedException e) {
                break;
            }
            if (!running) break;
            int id = pingId.getAndIncrement();
            pingSent.put(id, SystemClock.elapsedRealtime());
            String msg = "{\"t\":\"ping\",\"id\":" + id + "}";
            for (Conn c : conns.values()) sendText(c, msg);
            if (pingSent.size() > 64) pingSent.clear();
        }
    }

    private void handle(Socket sock) {
        Conn conn = new Conn(sock);
        try {
            sock.setSoTimeout(15000);
            InputStream in = new BufferedInputStream(sock.getInputStream(), 8192);
            OutputStream out = new BufferedOutputStream(sock.getOutputStream(), 8192);
            String reqLine = readLine(in);
            if (reqLine == null) return;
            String[] parts = reqLine.split(" ");
            if (parts.length < 2) {
                httpText(out, 400, "Bad Request", "text/plain; charset=utf-8",
                        "bad request".getBytes(StandardCharsets.UTF_8));
                return;
            }
            String method = parts[0].toUpperCase(Locale.US);
            String target = parts[1];
            Map<String, String> headers = new LinkedHashMap<>();
            int total = 0;
            while (true) {
                String line = readLine(in);
                if (line == null || line.isEmpty()) break;
                total += line.length();
                if (total > MAX_HEADER) {
                    httpText(out, 431, "Request Header Fields Too Large", "text/plain; charset=utf-8",
                            "header too large".getBytes(StandardCharsets.UTF_8));
                    return;
                }
                int c = line.indexOf(':');
                if (c > 0) {
                    headers.put(line.substring(0, c).trim().toLowerCase(Locale.US),
                            line.substring(c + 1).trim());
                }
            }
            String path = target;
            String query = "";
            int qi = target.indexOf('?');
            if (qi >= 0) {
                path = target.substring(0, qi);
                query = target.substring(qi + 1);
            }
            String k = queryParam(query, "k");
            boolean tokenOk = token.equals(k);
            if ("/ws".equals(path)) {
                if (!tokenOk) {
                    httpText(out, 403, "Forbidden", "text/html; charset=utf-8", forbiddenPage());
                    return;
                }
                String upgrade = headers.get("upgrade");
                String key = headers.get("sec-websocket-key");
                if (upgrade == null || !upgrade.toLowerCase(Locale.US).contains("websocket") || key == null) {
                    httpText(out, 400, "Bad Request", "text/plain; charset=utf-8",
                            "websocket upgrade required".getBytes(StandardCharsets.UTF_8));
                    return;
                }
                String accept = Base64.encodeToString(
                        MessageDigest.getInstance("SHA-1")
                                .digest((key + WS_GUID).getBytes(StandardCharsets.UTF_8)),
                        Base64.NO_WRAP);
                String resp = "HTTP/1.1 101 Switching Protocols\r\n"
                        + "Upgrade: websocket\r\n"
                        + "Connection: Upgrade\r\n"
                        + "Sec-WebSocket-Accept: " + accept + "\r\n\r\n";
                out.write(resp.getBytes(StandardCharsets.US_ASCII));
                out.flush();
                sock.setSoTimeout(0);
                conn.out = out;
                wsLoop(conn, in);
                return;
            }
            if ("GET".equals(method) || "HEAD".equals(method)) {
                if ("/".equals(path) || "/index.html".equals(path)) {
                    // 无配对码也返回页面：页面内提供「输入 6 位配对码」入口，方便无法扫码的设备
                    httpText(out, 200, "OK", "text/html; charset=utf-8",
                            "HEAD".equals(method) ? new byte[0] : html);
                    return;
                }
                if ("/favicon.ico".equals(path)) {
                    httpText(out, 204, "No Content", "image/x-icon", new byte[0]);
                    return;
                }
            }
            if (!tokenOk) {
                httpText(out, 403, "Forbidden", "text/html; charset=utf-8", forbiddenPage());
                return;
            }
            httpText(out, 404, "Not Found", "text/plain; charset=utf-8",
                    "not found".getBytes(StandardCharsets.UTF_8));
        } catch (Throwable t) {
            if (running) Log.w(TAG, "conn error", t);
        } finally {
            conn.close();
            if (conn.nodeId != null) {
                // 仅当当前登记的连接就是本连接时才标离线：重连后旧连接收尾不能把新连接误标离线
                boolean current = conns.get(conn.nodeId) == conn;
                conns.remove(conn.nodeId, conn);
                if (current) {
                    // 断线不删节点：已采数据保留，重连可 resume，生成时仍可并入
                    session.markOffline(conn.nodeId, SystemClock.elapsedRealtime());
                    changed();
                }
            }
            try {
                sock.close();
            } catch (Throwable ignored) {
            }
        }
    }

    // ------------------------------------------------------------ WebSocket

    private void wsLoop(Conn conn, InputStream in) throws IOException {
        ByteArrayOutputStream frag = new ByteArrayOutputStream();
        while (running && !conn.closed) {
            int b0 = in.read();
            if (b0 < 0) break;
            int b1 = in.read();
            if (b1 < 0) break;
            boolean fin = (b0 & 0x80) != 0;
            int opcode = b0 & 0x0F;
            boolean masked = (b1 & 0x80) != 0;
            long len = b1 & 0x7F;
            if (len == 126) {
                int h = in.read();
                int l = in.read();
                if (h < 0 || l < 0) break;
                len = ((long) h << 8) | l;
            } else if (len == 127) {
                len = 0;
                for (int i = 0; i < 8; i++) {
                    int v = in.read();
                    if (v < 0) return;
                    len = (len << 8) | v;
                }
            }
            if (len < 0 || len > MAX_WS_TEXT) { Log.w(TAG, "ws bad len=" + len + " b0=" + b0 + " b1=" + b1); break; }
            byte[] mask = new byte[4];
            if (masked) readFully(in, mask);
            byte[] payload = new byte[(int) len];
            readFully(in, payload);
            if (masked) {
                for (int i = 0; i < payload.length; i++) payload[i] ^= mask[i & 3];
            }
            if (opcode == 0x8) {
                sendFrame(conn, 0x8, new byte[]{3, (byte) 0xE8});
                break;
            } else if (opcode == 0x9) {
                sendFrame(conn, 0xA, payload);
            } else if (opcode == 0xA) {
                // 忽略客户端 pong
            } else if (opcode == 0x1 || opcode == 0x2 || opcode == 0x0) {
                if (opcode != 0x0) frag.reset();
                frag.write(payload);
                if (frag.size() > MAX_WS_TEXT) break;
                if (fin) {
                    String text = new String(frag.toByteArray(), StandardCharsets.UTF_8);
                    frag.reset();
                    try {
                        onMessage(conn, text);
                    } catch (Throwable t) {
                        Log.w(TAG, "message error", t);
                    }
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void onMessage(Conn c, String text) {
        Object parsed;
        try {
            parsed = MiniJson.parse(text);
        } catch (Throwable t) {
            return;
        }
        if (!(parsed instanceof Map)) return;
        Map<String, Object> m = (Map<String, Object>) parsed;
        String t = str(m.get("t"));
        long now = SystemClock.elapsedRealtime();
        if ("hello".equals(t)) {
            if (c.nodeId != null) return;
            Map<String, Object> caps = Collections.emptyMap();
            if (m.get("caps") instanceof Map) caps = (Map<String, Object>) m.get("caps");
            String name = str(m.get("name"));
            // 断线重连：网页带上次的节点 id，续用原节点（保留骨骼/偏移/已采数据）
            WebSensorNode n = session.resumeNode(str(m.get("resume")), now);
            if (n != null) {
                if (!name.isEmpty()) n.name = name;
                n.capAbs = bool(caps.get("abs"));
                n.capRel = bool(caps.get("rel"));
                n.capGyro = bool(caps.get("gyro"));
                n.capEuler = bool(caps.get("eo"));
            } else {
                n = session.addNode(name, now,
                        bool(caps.get("abs")), bool(caps.get("rel")),
                        bool(caps.get("gyro")), bool(caps.get("eo")));
            }
            if (n == null) {
                sendText(c, "{\"t\":\"err\",\"msg\":\"节点数量已达上限\"}");
                c.close();
                return;
            }
            c.nodeId = n.id;
            conns.put(n.id, c);
            Map<String, Object> w = new LinkedHashMap<>();
            w.put("t", "welcome");
            w.put("id", n.id);
            w.put("bone", n.bone.bone);
            w.put("rev", n.reversed);
            w.put("hz", 50);
            w.put("calibMs", WebSensorNode.CALIB_MS);
            sendJson(c, w);
            sendStatus(c, n);
            changed();
        } else if ("s".equals(t)) {
            if (c.nodeId == null) return;
            if (now - c.lastSampleMs < 2) return; // 单连接限频：>500Hz 视为异常流
            c.lastSampleMs = now;
            double[] q = arr(m.get("q"), 4);
            double[] e = arr(m.get("e"), 3);
            double[] g = arr(m.get("g"), 3);
            if (q == null && e == null) return;
            double ct = num(m.get("ct"), Double.NaN);
            session.onSample(c.nodeId, now, ct, q, e, g, str(m.get("src")));
            WebSensorNode n = session.node(c.nodeId);
            if (n != null && (n.frames <= 3 || n.frames % 10 == 0)) sendStatus(c, n);
            changedThrottled(now);
        } else if ("bind".equals(t)) {
            if (c.nodeId == null) return;
            boolean rev = bool(m.get("rev"));
            SensorMocap.Limb got = session.updateBind(c.nodeId, str(m.get("bone")), rev);
            WebSensorNode n = session.node(c.nodeId);
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("t", "bind");
            r.put("bone", got.bone);
            r.put("rev", n != null && n.reversed);
            sendJson(c, r);
            changed();
        } else if ("pong".equals(t)) {
            WebSensorNode n = session.node(c.nodeId);
            Long sentAt = pingSent.remove((int) num(m.get("id"), -1));
            if (n != null && sentAt != null) {
                long rtt = Math.max(0, now - sentAt);
                n.rttMs = rtt;
                // 心跳同时是在线判定依据：网页停止发样本（只保持连接）时也不会被误判成离线
                n.lastSeenMs = now;
                n.disconnected = false;
                // 诊断：估计「主机时钟 - 网页 performance.now()」，不参与样本时间轴
                double ct = num(m.get("ct"), Double.NaN);
                if (!Double.isNaN(ct)) {
                    double off = now - ct - rtt / 2.0;
                    if (!n.hasOffset) {
                        n.offsetMs = off;
                        n.hasOffset = true;
                    } else {
                        n.offsetMs = n.offsetMs * 0.8 + off * 0.2;
                    }
                }
            }
        } else if ("idle".equals(t)) {
            // 网页主动停止：不删除节点，只更新状态
            changed();
        }
    }

    private void sendStatus(Conn c, WebSensorNode n) {
        String phase = n.calibrating ? "calib"
                : (n.recording ? "record" : (n.calibFailed ? "failed" : "idle"));
        sendText(c, "{\"t\":\"status\",\"phase\":\"" + phase + "\",\"frames\":" + n.rv.size()
                + (n.calibUnstable ? ",\"unstable\":true" : "") + "}");
    }

    private void sendJson(Conn c, Map<String, Object> m) {
        sendText(c, MiniJson.write(m, false));
    }

    private void sendText(Conn c, String s) {
        sendFrame(c, 0x1, s.getBytes(StandardCharsets.UTF_8));
    }

    private void sendFrame(Conn c, final int opcode, byte[] payload) {
        final byte[] frame;
        try {
            ByteArrayOutputStream b = new ByteArrayOutputStream(payload.length + 10);
            b.write(0x80 | (opcode & 0x0F));
            int len = payload.length;
            if (len <= 125) {
                b.write(len);
            } else if (len <= 65535) {
                b.write(126);
                b.write((len >> 8) & 0xFF);
                b.write(len & 0xFF);
            } else {
                b.write(127);
                for (int i = 7; i >= 0; i--) b.write((int) (((long) len >> (8 * i)) & 0xFF));
            }
            b.write(payload);
            frame = b.toByteArray();
        } catch (Throwable t) {
            return;
        }
        // 关键：不在调用方线程（可能是主线程）写 socket，统一投递到后台写队列串行写
        try {
            outExec.execute(new Runnable() {
                @Override public void run() {
                    writeFrameSync(c, frame);
                }
            });
        } catch (Throwable rejected) {
            // 执行器已关闭（服务停止中）：忽略
        }
    }

    private void writeFrameSync(Conn c, byte[] frame) {
        synchronized (c) {
            if (c.closed || c.out == null) return;
            try {
                c.out.write(frame);
                c.out.flush();
            } catch (Throwable t) {
                c.closed = true;
                Log.w(TAG, "sendFrame error len=" + frame.length, t);
            }
        }
    }

    // ------------------------------------------------------------ 工具

    private SSLContext buildSsl() throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (InputStream in = ctx.getAssets().open(ASSET_P12)) {
            ks.load(in, PASS.toCharArray());
        }
        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(ks, PASS.toCharArray());
        SSLContext sc = SSLContext.getInstance("TLS");
        sc.init(kmf.getKeyManagers(), null, null);
        return sc;
    }

    private byte[] readAsset(String name) throws IOException {
        try (InputStream in = ctx.getAssets().open(name);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toByteArray();
        }
    }

    private static byte[] forbiddenPage() {
        return ("<!DOCTYPE html><html lang=\"zh-CN\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<title>配对码无效</title></head><body style=\"font-family:sans-serif;padding:24px;"
                + "background:#111214;color:#ececec\"><h3>配对码无效或已失效</h3>"
                + "<p style=\"color:#9a9da3\">请重新扫描主机屏幕上显示的二维码。</p></body></html>")
                .getBytes(StandardCharsets.UTF_8);
    }

    private static void httpText(OutputStream out, int code, String reason, String type, byte[] body)
            throws IOException {
        String head = "HTTP/1.1 " + code + " " + reason + "\r\n"
                + "Content-Type: " + type + "\r\n"
                + "Content-Length: " + body.length + "\r\n"
                + "Cache-Control: no-store\r\n"
                + "Connection: close\r\n\r\n";
        out.write(head.getBytes(StandardCharsets.US_ASCII));
        if (body.length > 0) out.write(body);
        out.flush();
    }

    private static String readLine(InputStream in) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        while (true) {
            int c = in.read();
            if (c < 0) return b.size() == 0 ? null : new String(b.toByteArray(), StandardCharsets.UTF_8);
            if (c == '\n') break;
            if (b.size() > 8192) return null;
            b.write(c);
        }
        byte[] arr = b.toByteArray();
        int len = arr.length;
        if (len > 0 && arr[len - 1] == '\r') len--;
        return new String(arr, 0, len, StandardCharsets.UTF_8);
    }

    private static void readFully(InputStream in, byte[] buf) throws IOException {
        int off = 0;
        while (off < buf.length) {
            int n = in.read(buf, off, buf.length - off);
            if (n < 0) throw new IOException("eof");
            off += n;
        }
    }

    private static String queryParam(String query, String key) {
        if (query == null || query.isEmpty()) return "";
        for (String kv : query.split("&")) {
            int eq = kv.indexOf('=');
            String k = eq >= 0 ? kv.substring(0, eq) : kv;
            if (!key.equals(k)) continue;
            String v = eq >= 0 ? kv.substring(eq + 1) : "";
            try {
                return URLDecoder.decode(v, "UTF-8");
            } catch (Throwable ignored) {
                return v;
            }
        }
        return "";
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private static boolean bool(Object o) {
        if (o instanceof Boolean) return (Boolean) o;
        if (o instanceof Number) return ((Number) o).doubleValue() != 0;
        return "true".equalsIgnoreCase(String.valueOf(o));
    }

    private static double num(Object o, double def) {
        if (o instanceof Number) return ((Number) o).doubleValue();
        try {
            return Double.parseDouble(String.valueOf(o));
        } catch (Throwable t) {
            return def;
        }
    }

    @SuppressWarnings("unchecked")
    private static double[] arr(Object o, int want) {
        if (!(o instanceof List)) return null;
        List<Object> l = (List<Object>) o;
        if (l.size() < want) return null;
        double[] out = new double[want];
        for (int i = 0; i < want; i++) {
            Object v = l.get(i);
            if (!(v instanceof Number)) return null;
            double d = ((Number) v).doubleValue();
            if (Double.isNaN(d) || Double.isInfinite(d)) return null;
            out[i] = d;
        }
        return out;
    }

    private void changed() {
        lastChanged.set(SystemClock.elapsedRealtime());
        if (listener != null) {
            try {
                listener.onChanged();
            } catch (Throwable ignored) {
            }
        }
    }

    private void changedThrottled(long now) {
        long last = lastChanged.get();
        if (now - last < 200) return;
        if (!lastChanged.compareAndSet(last, now)) return;
        if (listener != null) {
            try {
                listener.onChanged();
            } catch (Throwable ignored) {
            }
        }
    }

    private static final class Conn {
        final Socket sock;
        OutputStream out;
        volatile boolean closed;
        String nodeId;
        long lastSampleMs;

        Conn(Socket s) {
            this.sock = s;
        }

        void close() {
            closed = true;
            try {
                sock.close();
            } catch (Throwable ignored) {
            }
        }
    }
}
