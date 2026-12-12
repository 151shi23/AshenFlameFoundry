package com.mineways.blender;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.GZIPInputStream;

/**
 * 断点续传下载器（HttpURLConnection，工程里没有 OkHttp）。
 * 用法：先 {@link #sizeOf} 拿总长做进度，再 {@link #download}；
 * 中断后重试会用 HTTP Range 从已有长度接着下。
 *
 * <p>资源广场的下载走 {@link #downloadFast}：先并行探活多个候选地址（镜像 / 直连），
 * 选最快的那个，再用多条 Range 连接分段同时下载，最后统一做 SHA-256 校验。
 * 服务器不支持 Range 时自动退回单连接。</p>
 */
public final class Downloader {

    public interface Progress {
        void onProgress(long done, long total);
    }

    public interface Cancel {
        boolean isCancelled();
    }

    public static final Cancel NEVER = new Cancel() {
        @Override
        public boolean isCancelled() {
            return false;
        }
    };

    private static final int CONNECT_TIMEOUT = 15_000;
    /** 国内到 GitHub 经常「连上但不出数据」，读超时短一点，尽快断线续传。 */
    private static final int READ_TIMEOUT = 20_000;
    private static final String UA = "Mozilla/5.0 (Linux; Android) MinewaysBlender/1.0";
    private static final int MAX_RETRY = 4;
    /** 单个分块最多重试次数（每次都会从断点续，不从头上重来）。 */
    private static final int CHUNK_TRIES = 10;
    /** 分块大小：小块能让慢连接只拖累自己，不会让整个文件卡在 50%。 */
    private static final long CHUNK_BYTES = 1L << 20;
    /** 小于这个大小不值得开多连接（握手开销比收益大）。 */
    private static final long PARALLEL_MIN_BYTES = 1L << 20;

    private Downloader() {
    }

    public static long sizeOf(String url) {
        try {
            HttpURLConnection c = open(url, "HEAD");
            c.connect();
            try {
                long len = c.getContentLengthLong();
                if (len < 0) len = c.getHeaderFieldLong("Content-Length", -1);
                return len;
            } finally {
                c.disconnect();
            }
        } catch (Throwable t) {
            return -1L;
        }
    }

    /**
     * 下载到 {@code dst}（已存在则续传）。
     *
     * @param sha256 期望的 SHA-256（null/空 = 不校验；校验失败会删掉半成品并抛异常）
     * @return 文件路径
     */
    public static File download(String url, File dst, String sha256, Progress pr, Cancel cancel) throws IOException {
        if (!dst.getParentFile().isDirectory() && !dst.getParentFile().mkdirs()) {
            throw new IOException("无法创建目录：" + dst.getParent());
        }
        long have = dst.isFile() ? dst.length() : 0L;
        IOException last = null;

        for (int attempt = 1; attempt <= MAX_RETRY; attempt++) {
            if (cancel.isCancelled()) throw new IOException("已取消");
            try {
                have = once(url, dst, have, pr, cancel);
                if (sha256 == null || sha256.trim().isEmpty()) {
                    return dst;
                }
                String real = FileUtil.sha256(dst);
                if (real.equalsIgnoreCase(sha256.trim())) {
                    return dst;
                }
                //noinspection ResultOfMethodCallIgnored
                dst.delete();
                throw new IOException("SHA-256 不匹配（期望 " + shortSha(sha256)
                        + "，实际 " + shortSha(real) + "），已删除重下");
            } catch (IOException e) {
                last = e;
                have = dst.isFile() ? dst.length() : 0L;
                try {
                    Thread.sleep(600L * attempt);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IOException("已取消");
                }
            }
        }
        throw last == null ? new IOException("下载失败：" + url) : last;
    }

    /**
     * 多地址 + 多连接分段下载（资源广场专用）。
     *
     * <p>候选地址会被并行探活（Range 请求 1 字节），按「长度匹配 &gt; 支持 Range &gt; 延迟低」
     * 排序；然后优先从最快的地址开 {@code threads} 条连接并发下载。任一地址失败会自动换下一个，
     * 全部失败才抛异常。成功后会做 SHA-256 校验。</p>
     *
     * @param urls         候选下载地址（镜像在前、直连在后均可）
     * @param expectedSize 期望字节数（&gt;0 时用于挑选地址；未知传 -1）
     * @param threads      并发连接数（1 = 单连接）
     */
    public static File downloadFast(String[] urls, File dst, long expectedSize, String sha256,
                                    int threads, Progress pr, Cancel cancel) throws IOException {
        if (urls == null || urls.length == 0) throw new IOException("下载地址为空");
        if (!dst.getParentFile().isDirectory() && !dst.getParentFile().mkdirs()) {
            throw new IOException("无法创建目录：" + dst.getParent());
        }
        if (cancel.isCancelled()) throw new IOException("已取消");

        int n = Math.max(1, Math.min(8, threads));
        List<Probe> probes = probeAll(urls);
        if (probes.isEmpty()) {
            // 探活全失败（有些网络环境不允许 Range 探测）：退回普通顺序下载
            return download(urls[urls.length - 1], dst, sha256, pr, cancel);
        }
        order(probes, expectedSize);
        List<String> urlsBySpeed = new ArrayList<>(probes.size());
        for (Probe q : probes) urlsBySpeed.add(q.url);

        IOException last = null;
        for (Probe p : probes) {
            if (cancel.isCancelled()) throw new IOException("已取消");
            discard(dst);
            try {
                boolean parallel = p.ranges && p.total > PARALLEL_MIN_BYTES && n > 1;
                if (parallel) {
                    // 把首选地址排到最前，其余镜像按探活速度跟在后面轮换
                    List<String> cand = new ArrayList<>(urlsBySpeed.size());
                    cand.add(p.url);
                    for (String u : urlsBySpeed) if (!u.equals(p.url)) cand.add(u);
                    try {
                        segmented(cand, p, dst, 0, n, pr, cancel);
                    } catch (UnsupportedRange e) {
                        discard(dst);
                        onceRetry(p.url, dst, pr, cancel);
                    }
                } else {
                    onceRetry(p.url, dst, pr, cancel);
                }
                if (sha256 != null && !sha256.trim().isEmpty()) {
                    String real = FileUtil.sha256(dst);
                    if (!real.equalsIgnoreCase(sha256.trim())) {
                        discard(dst);
                        last = new IOException("SHA-256 不匹配（期望 " + shortSha(sha256)
                                + "，实际 " + shortSha(real) + "）");
                        continue;
                    }
                }
                if (pr != null) pr.onProgress(dst.length(), dst.length());
                return dst;
            } catch (IOException e) {
                last = e;
                discard(dst);
            }
        }
        throw last == null ? new IOException("下载失败：" + urls[0]) : last;
    }

    // ── 探活 ────────────────────────────────────────────────────────────────

    private static final class Probe {
        final String url;
        final long total;
        final boolean ranges;
        long millis;

        Probe(String url, long total, boolean ranges, long millis) {
            this.url = url;
            this.total = total;
            this.ranges = ranges;
            this.millis = millis;
        }
    }

    /** 并行探测所有候选：拿总长度、是否支持 Range、响应耗时。 */
    private static List<Probe> probeAll(String[] urls) {
        List<Probe> out = new ArrayList<>();
        ExecutorService ex = Executors.newFixedThreadPool(Math.min(urls.length, 4));
        try {
            List<Future<Probe>> futures = new ArrayList<>();
            for (String u : urls) {
                futures.add(ex.submit(() -> probe(u)));
            }
            long deadline = System.currentTimeMillis() + 7000L;
            for (Future<Probe> f : futures) {
                long left = deadline - System.currentTimeMillis();
                if (left <= 0) break;
                try {
                    Probe p = f.get(left, TimeUnit.MILLISECONDS);
                    if (p != null) out.add(p);
                } catch (Exception ignored) {
                }
            }
        } finally {
            ex.shutdownNow();
        }
        return out;
    }

    private static Probe probe(String url) {
        HttpURLConnection c = null;
        long t0 = System.nanoTime();
        try {
            c = open(url, "GET");
            c.setConnectTimeout(4000);
            c.setReadTimeout(5000);
            c.setRequestProperty("Range", "bytes=0-0");
            c.setRequestProperty("Accept-Encoding", "identity");
            c.connect();
            int code = c.getResponseCode();
            long ms = (System.nanoTime() - t0) / 1_000_000L;
            if (code == 206) {
                long total = parseTotal(c.getHeaderField("Content-Range"));
                return total > 0 ? new Probe(url, total, true, ms) : null;
            }
            if (code == 200) {
                long len = c.getContentLengthLong();
                if (len < 0) len = c.getHeaderFieldLong("Content-Length", -1);
                return len > 0 ? new Probe(url, len, false, ms) : null;
            }
            return null;
        } catch (Throwable t) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    /** Content-Range: bytes 0-0/123456 → 123456 */
    private static long parseTotal(String header) {
        if (header == null) return -1;
        int slash = header.lastIndexOf('/');
        if (slash < 0 || slash == header.length() - 1) return -1;
        try {
            return Long.parseLong(header.substring(slash + 1).trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** 长度对得上的优先，其次支持 Range 的，最后比延迟。 */
    private static void order(List<Probe> ps, long expected) {
        ps.sort((a, b) -> {
            int am = expected > 0 && a.total == expected ? 0 : (a.total > 0 ? 1 : 2);
            int bm = expected > 0 && b.total == expected ? 0 : (b.total > 0 ? 1 : 2);
            if (am != bm) return am - bm;
            if (a.ranges != b.ranges) return a.ranges ? -1 : 1;
            return Long.compare(a.millis, b.millis);
        });
    }

    // ── 多连接分段 ──────────────────────────────────────────────────────────

    private static final class UnsupportedRange extends IOException {
        UnsupportedRange(String msg) {
            super(msg);
        }
    }

    /**
     * 分块并发下载：把文件切成 1MB 小块排队，谁空闲谁领下一块。
     *
     * <p>和「每线程一大段」相比：某个连接卡死只会卡住当前 1MB，其他连接继续推进；
     * 单块失败会从断点续传并在候选地址间轮换，最多重试 {@link #CHUNK_TRIES} 次。
     * 这样弱网下进度不会停在 50% 不动，也不会因为一条连接失败就整包重来。</p>
     */
    private static void segmented(List<String> urls, Probe p, File dst, long prefix, int threads,
                                  Progress pr, Cancel cancel) throws IOException {
        final long total = p.total;
        if (total - prefix <= 0) return;
        final long chunk = chunkFor(total - prefix, threads);
        final AtomicLong nextStart = new AtomicLong(prefix);
        final AtomicLong done = new AtomicLong(prefix);
        final Object lock = new Object();
        final long[] lastReport = {0L};
        final List<IOException> errors = new CopyOnWriteArrayList<>();

        RandomAccessFile raf = new RandomAccessFile(dst, "rw");
        try {
            raf.setLength(total);
            FileChannel ch = raf.getChannel();
            List<Thread> workers = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                Thread t = new Thread(() -> {
                    try {
                        while (true) {
                            if (cancel.isCancelled()) throw new IOException("已取消");
                            long s = nextStart.getAndAdd(chunk);
                            if (s >= total) return;
                            long e = Math.min(total - 1, s + chunk - 1);
                            fetchRange(urls, ch, s, e, total, done, pr, cancel, lock, lastReport);
                        }
                    } catch (IOException e) {
                        errors.add(e);
                    }
                }, "plaza-dl-" + i);
                t.start();
                workers.add(t);
            }
            for (Thread t : workers) {
                try {
                    t.join();
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IOException("已取消");
                }
            }
        } finally {
            try {
                raf.close();
            } catch (IOException ignored) {
            }
        }

        if (!errors.isEmpty()) {
            for (IOException e : errors) {
                if (e instanceof UnsupportedRange) throw e;
            }
            throw errors.get(0);
        }
        if (dst.length() != total) {
            throw new IOException("文件长度不符（" + dst.length() + " / " + total + "）");
        }
        if (pr != null) pr.onProgress(total, total);
    }

    /** 小文件少切几块，大文件多切，但单块不超过 1MB。 */
    private static long chunkFor(long remaining, int threads) {
        long want = Math.max(256L * 1024, remaining / (threads * 6L));
        return Math.min(CHUNK_BYTES, Math.max(256L * 1024, want));
    }

    /** 下载 [start, end] 这一段；失败从当前位置续传，并在候选地址之间轮换。 */
    private static void fetchRange(List<String> urls, FileChannel ch, long start, long end, long total,
                                   AtomicLong done, Progress pr, Cancel cancel,
                                   Object lock, long[] lastReport) throws IOException {
        long pos = start;
        int fail = 0;
        while (pos <= end) {
            if (cancel.isCancelled()) throw new IOException("已取消");
            String url = urls.get(fail % urls.size());
            HttpURLConnection c = null;
            try {
                c = open(url, "GET");
                c.setRequestProperty("Range", "bytes=" + pos + "-" + end);
                c.setRequestProperty("Accept-Encoding", "identity");
                c.setRequestProperty("Connection", "close");
                c.connect();
                int code = c.getResponseCode();
                if (code == 200) throw new UnsupportedRange("服务器不支持 Range 分段");
                if (code != 206) throw new IOException("HTTP " + code);
                try (InputStream in = c.getInputStream()) {
                    final byte[] buf = new byte[1 << 16];
                    int n;
                    while (pos <= end && (n = in.read(buf)) > 0) {
                        int w = (int) Math.min((long) n, end - pos + 1);
                        int off = 0;
                        long at = pos;
                        while (off < w) {
                            ByteBuffer bb = ByteBuffer.wrap(buf, off, w - off);
                            int wrote = ch.write(bb, at);
                            off += wrote;
                            at += wrote;
                        }
                        pos += w;
                        long d = done.addAndGet(w);
                        report(pr, d, total, lock, lastReport);
                        if (cancel.isCancelled()) throw new IOException("已取消");
                    }
                }
                if (pos <= end) throw new IOException("连接提前结束");
                return;
            } catch (IOException e) {
                if (e instanceof UnsupportedRange) throw e;
                if (cancel.isCancelled()) throw e;
                if (++fail >= CHUNK_TRIES) {
                    throw new IOException("分块重试 " + CHUNK_TRIES + " 次仍失败（"
                            + (pos - start) + "/" + (end - start + 1) + " 字节已下载）：" + e);
                }
                try {
                    Thread.sleep(Math.min(2500L, 300L * fail));
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IOException("已取消");
                }
            } finally {
                if (c != null) c.disconnect();
            }
        }
    }

    // ── 单连接 ──────────────────────────────────────────────────────────────

    /** 单连接 + 断点续传重试：弱网下断开后从已有长度接着下，不从头来。 */
    private static void onceRetry(String url, File dst, Progress pr, Cancel cancel) throws IOException {
        long have = dst.isFile() ? dst.length() : 0L;
        IOException last = null;
        for (int attempt = 1; attempt <= 6; attempt++) {
            if (cancel.isCancelled()) throw new IOException("已取消");
            try {
                once(url, dst, have, pr, cancel);
                return;
            } catch (IOException e) {
                last = e;
                have = dst.isFile() ? dst.length() : 0L;
                try {
                    Thread.sleep(Math.min(2500L, 400L * attempt));
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IOException("已取消");
                }
            }
        }
        throw last == null ? new IOException("下载失败：" + url) : last;
    }

    private static long once(String url, File dst, long have, Progress pr, Cancel cancel) throws IOException {
        HttpURLConnection c = open(url, "GET");
        if (have > 0) {
            c.setRequestProperty("Range", "bytes=" + have + "-");
        }
        c.setRequestProperty("Accept-Encoding", "identity");
        c.connect();
        final int code = c.getResponseCode();
        boolean append = false;
        if (code == 206) {
            append = true;
        } else if (code != 200) {
            c.disconnect();
            throw new IOException("HTTP " + code + "：" + url);
        } else {
            // 服务器不支持续传（或第一次下载）：从头写
            have = 0L;
        }
        final long header = c.getContentLengthLong();
        final long total = header >= 0 ? have + header : -1L;

        try (RandomAccessFile raf = new RandomAccessFile(dst, "rw");
             InputStream in = c.getInputStream()) {
            raf.setLength(have);
            raf.seek(have);
            if (append) {
                // 续传：内容从文件尾接着写
            }
            final byte[] buf = new byte[1 << 18];
            long done = have;
            int n;
            long tick = 0;
            while ((n = in.read(buf)) > 0) {
                raf.write(buf, 0, n);
                done += n;
                if (pr != null && ++tick % 4 == 0) {
                    pr.onProgress(done, total);
                }
                if (cancel.isCancelled()) {
                    throw new IOException("已取消");
                }
            }
        } finally {
            c.disconnect();
        }
        long written = dst.length();
        if (total > 0 && written < total) {
            // 服务器半路断开时 InputStream 可能只是「正常结束」，这里必须显式判定，
            // 否则会留下一个看起来成功、实际只有一半的文件。
            throw new IOException("连接提前结束（" + written + "/" + total + " 字节）");
        }
        if (pr != null) pr.onProgress(written, total > 0 ? total : written);
        return written;
    }

    private static HttpURLConnection open(String url, String method) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setInstanceFollowRedirects(true);
        c.setConnectTimeout(CONNECT_TIMEOUT);
        c.setReadTimeout(READ_TIMEOUT);
        c.setRequestProperty("User-Agent", UA);
        c.setRequestProperty("Accept", "*/*");
        if ("HEAD".equals(method)) {
            c.setRequestMethod("HEAD");
        } else {
            c.setRequestMethod("GET");
        }
        return c;
    }

    /** 下载一个小文本文件（会顺带处理 gzip 编码）。 */
    public static String text(String url, int maxBytes) throws IOException {
        return text(url, maxBytes, UA);
    }

    /** 同上，但可指定 User-Agent（某些 API 要求可识别的 UA）。 */
    public static String text(String url, int maxBytes, String userAgent) throws IOException {
        HttpURLConnection c = open(url, "GET");
        if (userAgent != null && !userAgent.isEmpty()) {
            c.setRequestProperty("User-Agent", userAgent);
        }
        c.connect();
        try (InputStream raw = c.getInputStream()) {
            InputStream in = raw;
            String enc = c.getContentEncoding();
            if (enc != null && enc.toLowerCase(Locale.ROOT).contains("gzip")) {
                in = new GZIPInputStream(raw);
            }
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            final byte[] buf = new byte[1 << 16];
            int n;
            while (bos.size() < maxBytes && (n = in.read(buf)) > 0) {
                bos.write(buf, 0, Math.min(n, maxBytes - bos.size()));
            }
            return bos.toString("UTF-8");
        } finally {
            c.disconnect();
        }
    }

    /** 把下载中的临时文件删掉（失败不抛）。 */
    public static void discard(File f) {
        if (f != null) {
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
    }

    private static void report(Progress pr, long done, long total, Object lock, long[] last) {
        if (pr == null) return;
        long now = System.currentTimeMillis();
        synchronized (lock) {
            if (now - last[0] < 120L) return;
            last[0] = now;
        }
        pr.onProgress(done, total);
    }

    private static String shortSha(String s) {
        if (s == null) return "";
        return s.substring(0, Math.min(12, s.length())) + "…";
    }

    static void closeQuietly(java.io.Closeable c) {
        FileUtil.closeQuietly(c);
    }

    static void copyAndClose(InputStream in, File dst) throws IOException {
        try (FileOutputStream out = new FileOutputStream(dst)) {
            final byte[] buf = new byte[1 << 16];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
        }
    }
}
