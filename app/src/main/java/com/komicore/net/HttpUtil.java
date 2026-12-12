package com.komicore.net;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Dependency-free HTTP layer (java.net.HttpURLConnection, Android-safe).
 * Handles: gzip, timeouts, response-code mapping, streaming downloads with
 * HTTP Range resume (upstream PartialDownload semantics), retry policy is left
 * to callers.
 */
public final class HttpUtil {

    public static final String UA_BROWSER =
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36";

    public static final int CONNECT_TIMEOUT_MS = 10_000;
    public static final int READ_TIMEOUT_MS = 30_000;

    private static volatile String userAgentOverride = null;

    /** Global request counter — lets demos/tests prove cache hits (no net call). */
    public static final java.util.concurrent.atomic.AtomicLong REQUEST_COUNT =
            new java.util.concurrent.atomic.AtomicLong();

    /** Instance wrapper for callers that prefer injecting/configuring one client. */
    public HttpUtil() {
    }

    public HttpUtil(String userAgent) {
        if (userAgent != null && !userAgent.trim().isEmpty()) {
            userAgentOverride = userAgent.trim();
        }
    }

    private static String ua() {
        String o = userAgentOverride;
        return o != null ? o : UA_BROWSER;
    }

    // ---- instance-style delegates -------------------------------------------

    public String getJson(String url, Map<String, String> headers) throws IOException {
        return get(url, headers);
    }

    public String postForm(String url, String encodedForm, Map<String, String> headers,
                           boolean gzip) throws IOException {
        Map<String, String> h = (headers == null) ? new HashMap<String, String>() : headers;
        h.put("Content-Type", "application/x-www-form-urlencoded");
        HttpURLConnection conn = open(url, "POST", h);
        conn.setDoOutput(true);
        byte[] out = encodedForm.getBytes("UTF-8");
        conn.setFixedLengthStreamingMode(out.length);
        OutputStream os = conn.getOutputStream();
        os.write(out);
        os.flush();
        os.close();
        int code = conn.getResponseCode();
        String body = readBody(conn);
        conn.disconnect();
        if (code < 200 || code >= 300) {
            throw new HttpException(code, body);
        }
        return body;
    }

    public static class HttpException extends IOException {
        public final int code;
        public final String body;

        public HttpException(int code, String body) {
            super("HTTP " + code + (body == null || body.isEmpty()
                    ? "" : (": " + body.substring(0, Math.min(180, body.length())))));
            this.code = code;
            this.body = body;
        }
    }

    /** Raised on 403/429 with GitHub rate-limit evidence in headers. */
    public static class RateLimitedException extends HttpException {
        public RateLimitedException(int code, String body) {
            super(code, "rate-limited: " + body);
        }
    }

    public static HttpURLConnection open(String url, String method, Map<String, String> headers)
            throws IOException {
        REQUEST_COUNT.incrementAndGet();
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
        conn.setReadTimeout(READ_TIMEOUT_MS);
        conn.setRequestMethod(method);
        conn.setRequestProperty("Accept-Encoding", "gzip");
        conn.setRequestProperty("User-Agent", ua());
        if (headers != null) {
            for (Map.Entry<String, String> e : headers.entrySet()) {
                conn.setRequestProperty(e.getKey(), e.getValue());
            }
        }
        return conn;
    }

    /** GET returning response body as String (transparent gzip, 1 retry on transient IO errors). */
    public static String get(String url, Map<String, String> headers) throws IOException {
        IOException last = null;
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                HttpURLConnection conn = open(url, "GET", headers);
                int code;
                String body;
                try {
                    code = conn.getResponseCode();
                    body = readBody(conn);
                    String remaining = conn.getHeaderField("X-RateLimit-Remaining");
                    if ((code == 403 && "0".equals(remaining)) || code == 429) {
                        throw new RateLimitedException(code, body);
                    }
                    if (code < 200 || code >= 300) {
                        throw new HttpException(code, body);
                    }
                    return body;
                } finally {
                    conn.disconnect();
                }
            } catch (RateLimitedException e) {
                throw e; // server-decided: never retry blindly
            } catch (HttpException e) {
                throw e;
            } catch (IOException e) {
                last = e; // connection reset / handshake failure: retry once
            }
        }
        throw last != null ? last : new IOException("GET failed: " + url);
    }

    public static String postJson(String url, String jsonBody, Map<String, String> headers)
            throws IOException {
        Map<String, String> h = (headers == null) ? new HashMap<String, String>() : headers;
        if (!h.containsKey("Content-Type")) {
            h.put("Content-Type", "application/json");
        }
        HttpURLConnection conn = open(url, "POST", h);
        conn.setDoOutput(true);
        byte[] out = jsonBody.getBytes("UTF-8");
        conn.setFixedLengthStreamingMode(out.length);
        OutputStream os = conn.getOutputStream();
        os.write(out);
        os.flush();
        os.close();
        int code = conn.getResponseCode();
        String body = readBody(conn);
        conn.disconnect();
        if (code < 200 || code >= 300) {
            throw new HttpException(code, body);
        }
        return body;
    }

    /** HEAD; returns headers we care about, or null on 404. */
    public static Map<String, Long> probe(String url, Map<String, String> headers) throws IOException {
        HttpURLConnection conn = open(url, "HEAD", headers);
        int code = conn.getResponseCode();
        try {
            if (code == 404) {
                return null;
            }
            if (code < 200 || code >= 300) {
                throw new HttpException(code, "");
            }
            Map<String, Long> out = new HashMap<String, Long>();
            String len = conn.getHeaderField("Content-Length");
            if (len != null) {
                out.put("contentLength", Long.parseLong(len));
            }
            String range = conn.getHeaderField("Accept-Ranges");
            out.put("acceptRanges", "bytes".equalsIgnoreCase(range) ? 1L : 0L);
            return out;
        } finally {
            conn.disconnect();
        }
    }

    /**
     * Streaming download with optional HTTP Range resume.
     *
     * @param target      destination file
     * @param resumeFrom  byte offset to resume from (-1 = start fresh)
     * @param headers     extra headers
     * @return bytes downloaded in THIS call (excludes pre-existing offset)
     */
    public static long downloadToFile(String url, File target, long resumeFrom,
                                      Map<String, String> headers) throws IOException {
        Map<String, String> h = (headers == null) ? new HashMap<String, String>() : headers;
        if (resumeFrom > 0) {
            h.put("Range", "bytes=" + resumeFrom + "-");
        }
        HttpURLConnection conn = open(url, "GET", h);
        int code = conn.getResponseCode();
        if (resumeFrom > 0 && code == 416) {
            conn.disconnect();
            throw new HttpException(416, "range not satisfiable");
        }
        if (code == 403 || code == 429) {
            String body = readBody(conn);
            conn.disconnect();
            throw new RateLimitedException(code, body);
        }
        if (code < 200 || code >= 300) {
            String body = readBody(conn);
            conn.disconnect();
            throw new HttpException(code, body);
        }
        if (code != 206 && resumeFrom > 0) {
            // Server ignored our Range and re-sent everything; treat as full body.
            resumeFrom = 0;
        }
        InputStream in = conn.getInputStream();
        String enc = conn.getHeaderField("Content-Encoding");
        if ("gzip".equalsIgnoreCase(enc)) {
            in = new GZIPInputStream(in);
        }
        FileOutputStream fos = new FileOutputStream(target, resumeFrom > 0);
        if (resumeFrom == 0) {
            // fresh start: truncate
            fos.getChannel().truncate(0);
        }
        long total = 0;
        byte[] buf = new byte[32 * 1024];
        try {
            while (true) {
                int n = in.read(buf);
                if (n < 0) {
                    break;
                }
                fos.write(buf, 0, n);
                total += n;
            }
        } finally {
            fos.flush();
            fos.close();
            in.close();
            conn.disconnect();
        }
        return total;
    }

    public static String readBody(HttpURLConnection conn) throws IOException {
        InputStream raw = null;
        try {
            raw = conn.getErrorStream() != null ? conn.getErrorStream() : conn.getInputStream();
        } catch (IOException e) {
            return "";
        }
        if (raw == null) {
            return "";
        }
        String enc = conn.getHeaderField("Content-Encoding");
        if ("gzip".equalsIgnoreCase(enc)) {
            raw = new GZIPInputStream(raw);
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = raw.read(buf)) > 0) {
            bytes.write(buf, 0, n);
        }
        raw.close();
        return new String(bytes.toByteArray(), "UTF-8");
    }

    public static String sha256Hex(File f) throws IOException {
        java.security.MessageDigest md;
        try {
            md = java.security.MessageDigest.getInstance("SHA-256");
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException("SHA-256 unavailable", e);
        }
        InputStream in = new java.io.FileInputStream(f);
        byte[] buf = new byte[64 * 1024];
        int n;
        try {
            while ((n = in.read(buf)) > 0) {
                md.update(buf, 0, n);
            }
        } finally {
            in.close();
        }
        StringBuilder b = new StringBuilder();
        for (byte x : md.digest()) {
            b.append(String.format("%02x", x & 0xff));
        }
        return b.toString();
    }
}
