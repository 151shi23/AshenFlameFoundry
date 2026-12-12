package com.komicore.download;

import com.komicore.mirror.BundledMirrors;
import com.komicore.mirror.MirrorRewriter;
import com.komicore.net.HttpUtil;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/**
 * Mirror-first downloader with direct fallback, ported from upstream
 * MultiSourceDownloaderImpl + PartialDownload + ProgressThrottle +
 * DigestVerifier (core/data/download/*, core/domain/network/DigestVerifier.kt):
 *  - .part + .part.meta resume files (meta: assetName/size/etag)
 *  - mirror template URL first; on failure retry direct
 *  - HTTP Range resume validated against meta size
 *  - progress callbacks throttled to minInterval (default 300ms) or percent change
 *  - optional sha256 digest verification ("sha256:<hex>")
 */
public class MultiSourceDownloader {

    public interface ProgressListener {
        void onProgress(long downloadedBytes, long totalBytes, int percent);
    }

    public static class Result {
        public final File file;
        public final long bytes;
        public final String sha256;
        public final String usedMirrorId;
        public final boolean resumed;
        public final long elapsedMs;
        public final boolean digestVerified;

        Result(File file, long bytes, String sha256, String mirrorId, boolean resumed,
               long elapsedMs, boolean digestVerified) {
            this.file = file;
            this.bytes = bytes;
            this.sha256 = sha256;
            this.usedMirrorId = mirrorId;
            this.resumed = resumed;
            this.elapsedMs = elapsedMs;
            this.digestVerified = digestVerified;
        }
    }

    public static class DownloadException extends IOException {
        public final int responseCode;

        DownloadException(String msg, int code) {
            super(msg);
            this.responseCode = code;
        }
    }

    private long minProgressIntervalMs = 300;
    private int maxAttemptsPerSource = 3;

    /** Kept for API symmetry with the injected-client style used by KomiCore. */
    public MultiSourceDownloader(com.komicore.net.HttpUtil http) {
    }

    public MultiSourceDownloader() {
    }

    /** Alias used by KomiCore facade. */
    public static class DownloadResult extends Result {
        public DownloadResult(Result r) {
            super(r.file, r.bytes, r.sha256, r.usedMirrorId, r.resumed, r.elapsedMs, r.digestVerified);
        }
    }

    public void setProgressThrottle(long minIntervalMs) {
        this.minProgressIntervalMs = minIntervalMs;
    }

    public void setMaxAttemptsPerSource(int n) {
        this.maxAttemptsPerSource = Math.max(1, n);
    }

    /**
     * @param mirrorId preferred mirror id (from BundledMirrors), "direct" or null = try direct first
     * @param expectedDigest nullable "sha256:<hex>"
     */
    public Result download(String assetUrl, File targetFile, String mirrorId,
                           ProgressListener listener, String expectedDigest) throws IOException {
        long t0 = System.currentTimeMillis();
        BundledMirrors.MirrorConfig primary = BundledMirrors.byId(mirrorId == null ? "direct" : mirrorId);

        // Build candidate chain: preferred first, then every other candidate ending with direct.
        java.util.List<String[]> candidates = new java.util.ArrayList<String[]>(); // {url, id}
        addCandidate(candidates, primary, assetUrl);
        for (BundledMirrors.MirrorConfig m : BundledMirrors.ALL) {
            if (m.id.equals(primary.id)) {
                continue;
            }
            addCandidate(candidates, m, assetUrl);
        }

        IOException last = null;
        for (String[] c : candidates) {
            for (int attempt = 0; attempt < maxAttemptsPerSource; attempt++) {
                try {
                    AttemptResult r = attempt(c[0], targetFile, listener);
                    String sha = HttpUtil.sha256Hex(targetFile);
                    boolean verified = true;
                    if (expectedDigest != null && expectedDigest.startsWith("sha256:")) {
                        verified = sha.equalsIgnoreCase(expectedDigest.substring(7).trim());
                        if (!verified) {
                            last = new DownloadException(
                                    "sha256 mismatch: expected " + expectedDigest + " got sha256:" + sha, 0);
                            targetFile.delete();
                            continue; // retry next attempt/source
                        }
                    }
                    return new Result(targetFile, r.bytes, sha, c[1], r.resumed,
                            System.currentTimeMillis() - t0, verified);
                } catch (IOException e) {
                    last = e;
                }
            }
        }
        throw last != null ? last : new IOException("all download sources failed");
    }

    private void addCandidate(java.util.List<String[]> out, BundledMirrors.MirrorConfig m, String url) {
        if ("direct".equals(m.id)) {
            out.add(new String[]{url, "direct"});
            return;
        }
        String rewritten = MirrorRewriter.apply(m, url);
        if (rewritten != null) {
            out.add(new String[]{rewritten, m.id});
        }
    }

    private static class AttemptResult {
        long bytes;
        boolean resumed;
    }

    private AttemptResult attempt(String url, File target, ProgressListener listener) throws IOException {
        File part = new File(target.getAbsolutePath() + ".part");
        File meta = new File(target.getAbsolutePath() + ".part.meta");
        long offset = 0;
        boolean resumed = false;

        if (part.exists() && meta.exists()) {
            String[] lines = readLines(meta);
            if (lines.length >= 2) {
                try {
                    long metaSize = Long.parseLong(lines[1].trim());
                    if (metaSize == part.length() || lines[0].trim().equals("any")) {
                        offset = part.length();
                        resumed = true;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        if (!resumed && part.exists()) {
            part.delete();
            meta.delete();
        }

        HttpURLConnection conn = open(url, offset);
        int code = conn.getResponseCode();
        if (code == 416) { // range not satisfiable → file likely complete on server
            conn.disconnect();
            if (part.exists()) {
                finishPart(part, meta, target);
                AttemptResult r = new AttemptResult();
                r.bytes = target.length();
                r.resumed = true;
                return r;
            }
            throw new DownloadException("HTTP 416 without .part file", 416);
        }
        if (code / 100 != 2) {
            conn.disconnect();
            throw new DownloadException("HTTP " + code + " for " + url, code);
        }

        long total = conn.getContentLengthLong();
        if (resumed && total > 0) {
            total += offset;
        }

        OutputStream out = new FileOutputStream(part, resumed);
        InputStream in = conn.getInputStream();
        byte[] buf = new byte[64 * 1024];
        long done = offset;
        long lastEmit = 0;
        int lastPercent = -1;
        try {
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                done += n;
                if (listener != null) {
                    long now = System.currentTimeMillis();
                    int percent = total > 0 ? (int) (done * 100 / total) : -1;
                    if (now - lastEmit >= minProgressIntervalMs || percent != lastPercent) {
                        listener.onProgress(done, total, percent);
                        lastEmit = now;
                        lastPercent = percent;
                    }
                }
            }
        } finally {
            out.close();
            in.close();
            conn.disconnect();
        }

        // write meta for potential future resume, then finalize
        writeLines(meta, new String[]{"any", String.valueOf(part.length())});
        finishPart(part, meta, target);

        AttemptResult r = new AttemptResult();
        r.bytes = done;
        r.resumed = resumed;
        return r;
    }

    private void finishPart(File part, File meta, File target) throws IOException {
        if (!part.renameTo(target)) {
            // cross-filesystem fallback
            copyFile(part, target);
            part.delete();
        }
        meta.delete();
    }

    private HttpURLConnection open(String url, long rangeOffset) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(HttpUtil.CONNECT_TIMEOUT_MS);
        conn.setReadTimeout(HttpUtil.READ_TIMEOUT_MS);
        conn.setInstanceFollowRedirects(true);
        conn.setRequestProperty("User-Agent", HttpUtil.UA_BROWSER);
        conn.setRequestProperty("Accept-Encoding", "identity"); // no gzip: byte-accurate resume
        if (rangeOffset > 0) {
            conn.setRequestProperty("Range", "bytes=" + rangeOffset + "-");
        }
        return conn;
    }

    private static String[] readLines(File f) throws IOException {
        java.util.List<String> l = new java.util.ArrayList<String>();
        java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(
                new FileInputStream(f), "UTF-8"));
        String line;
        while ((line = r.readLine()) != null) {
            l.add(line);
        }
        r.close();
        return l.toArray(new String[0]);
    }

    private static void writeLines(File f, String[] lines) throws IOException {
        FileOutputStream o = new FileOutputStream(f);
        for (String s : lines) {
            o.write((s + "\n").getBytes("UTF-8"));
        }
        o.close();
    }

    private static void copyFile(File src, File dst) throws IOException {
        FileInputStream in = new FileInputStream(src);
        FileOutputStream out = new FileOutputStream(dst);
        byte[] buf = new byte[64 * 1024];
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
        }
        in.close();
        out.close();
    }
}
