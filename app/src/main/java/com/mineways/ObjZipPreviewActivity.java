package com.mineways;

import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.mineways.blender.Downloader;
import com.mineways.plaza.PlazaDownloader;
import com.mineways.plaza.PlazaFlags;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 资源广场「在线预览」——OBJ 地图模型（zip 压缩包）。
 *
 * <p>流程：下载 zip（镜像 / 多线程加速，与资源下载同一套链路）→ 解压到缓存 →
 * 找到体积最大的 .obj → 交给现有 {@link ObjPreviewActivity}（three.js + OBJLoader）
 * 渲染，贴图按 MTL 相对路径自动加载。解压过的模型带 {@code .ok} 标记，二次预览秒开。
 */
public class ObjZipPreviewActivity extends AppCompatActivity {

    public static final String EXTRA_URL = "preview_url";
    public static final String EXTRA_NAME = "preview_name";
    public static final String EXTRA_KEY = "preview_key";
    public static final String EXTRA_SIZE = "preview_size";

    private static final String TAG = "ObjZipPreview";
    private static final long MAX_ZIP = 200L * 1024 * 1024;
    private static final long MAX_UNZIP = 600L * 1024 * 1024;
    private static final int MAX_FILES = 4000;

    private ProgressBar progress;
    private TextView status;

    private String previewUrl;
    private String cacheKey;
    private String expectedSha;
    private long expectedSize = -1L;
    private volatile boolean cancelled;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_zip_preview);

        MaterialToolbar toolbar = findViewById(R.id.zip_toolbar);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        progress = findViewById(R.id.zip_progress);
        status = findViewById(R.id.zip_status);
        findViewById(R.id.zip_cancel).setOnClickListener(v -> finish());

        previewUrl = getIntent().getStringExtra(EXTRA_URL);
        String name = getIntent().getStringExtra(EXTRA_NAME);
        toolbar.setTitle("在线预览 · " + (name == null || name.trim().isEmpty() ? "地图模型" : name.trim()));
        cacheKey = getIntent().getStringExtra(EXTRA_KEY);
        if (cacheKey != null && cacheKey.matches("[a-f0-9]{64}")) expectedSha = cacheKey;
        expectedSize = getIntent().getLongExtra(EXTRA_SIZE, -1L);

        if (previewUrl == null || previewUrl.trim().isEmpty()) {
            showError("缺少资源地址");
            return;
        }
        if (expectedSize > MAX_ZIP) {
            showError("压缩包超过 200MB，无法在线预览");
            return;
        }
        File out = new File(dir(), "model");
        String cachedObj = cachedObjName(out);
        if (cachedObj != null) {
            open(out, cachedObj);
            return;
        }
        try {
            com.mineways.plaza.PlazaQuota.acquirePreview(getApplicationContext());
        } catch (IOException e) {
            showError(e.getMessage());
            return;
        }
        downloadAndExtract();
    }

    private File dir() {
        String key = cacheKey;
        if (key == null || !key.matches("[a-f0-9]{64}")) key = sha256(previewUrl);
        File d = new File(getCacheDir(), "objzip/" + key);
        if (!d.isDirectory()) {
            //noinspection ResultOfMethodCallIgnored
            d.mkdirs();
        }
        return d;
    }

    /** 已解压且校验过 .obj 存在时返回相对路径。 */
    private String cachedObjName(File out) {
        File ok = new File(dir(), ".ok");
        File objs = new File(dir(), ".obj");
        if (!ok.isFile() || !objs.isFile() || !out.isDirectory()) return null;
        try {
            String name = readText(objs);
            File f = new File(out, name);
            return f.isFile() ? name : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private void downloadAndExtract() {
        new Thread(() -> {
            try {
                File d = dir();
                File tmp = new File(d, "pkg.zip.tmp");
                final long start = SystemClock.uptimeMillis();
                Downloader.downloadFast(candidates(previewUrl), tmp, expectedSize, expectedSha,
                        PlazaFlags.previewThreads(), (done, total) -> {
                            final long t = total > 0 ? total : expectedSize;
                            final long secs = Math.max(1L,
                                    (SystemClock.uptimeMillis() - start) / 1000L);
                            ui(() -> {
                                if (t > 0) progress.setProgress((int) Math.min(100, done * 100 / t));
                                status.setText("正在获取地图模型 " + mb(done)
                                        + (t > 0 ? (" / " + mb(t)) : "")
                                        + "　" + (done / secs / 1048576L) + " MB/s");
                            });
                        }, () -> cancelled);
                if (cancelled) return;
                if (tmp.length() > MAX_ZIP) throw new IOException("压缩包超过 200MB");

                ui(() -> {
                    progress.setIndeterminate(true);
                    status.setText("正在解压…");
                });
                File out = new File(d, "model");
                deleteTree(out);
                if (!out.mkdirs()) throw new IOException("无法创建缓存目录");
                String obj = unzip(tmp, out);
                //noinspection ResultOfMethodCallIgnored
                tmp.delete();
                writeText(new File(d, ".obj"), obj);
                //noinspection ResultOfMethodCallIgnored
                new File(d, ".ok").createNewFile();
                if (!cancelled) open(out, obj);
            } catch (Throwable t) {
                Log.w(TAG, "预览失败", t);
                if (!cancelled) {
                    String m = t.getMessage() == null ? t.toString() : t.getMessage();
                    ui(() -> showError("地图模型加载失败：" + m));
                }
            }
        }, "zip-preview").start();
    }

    /** 解压并返回体积最大的 .obj 的相对路径（顺带修正 MTL 文件名）。 */
    private static String unzip(File zip, File out) throws IOException {
        long bytes = 0;
        int files = 0;
        String best = null;
        long bestSize = -1;
        String base = out.getCanonicalPath();
        try (ZipFile zf = openZip(zip)) {
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                String name = e.getName().replace('\\', '/');
                if (name.isEmpty() || name.endsWith("/")) continue;
                if (name.startsWith("__MACOSX/") || name.contains("/__MACOSX/")) continue;
                String leaf = name.substring(name.lastIndexOf('/') + 1);
                String lowerLeaf = leaf.toLowerCase(Locale.US);
                if (lowerLeaf.equals(".ds_store") || lowerLeaf.equals("thumbs.db")
                        || lowerLeaf.equals("desktop.ini")) {
                    continue;
                }
                File f = new File(out, name);
                if (!f.getCanonicalPath().startsWith(base + File.separator)) continue;
                File parent = f.getParentFile();
                if (parent != null && !parent.isDirectory() && !parent.mkdirs()) continue;
                if (++files > MAX_FILES) throw new IOException("压缩包文件过多");
                bytes += Math.max(0, e.getSize());
                if (bytes > MAX_UNZIP) throw new IOException("解压后超过 600MB");
                try (InputStream in = zf.getInputStream(e);
                     FileOutputStream fo = new FileOutputStream(f)) {
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = in.read(buf)) > 0) fo.write(buf, 0, n);
                }
                if (name.toLowerCase(Locale.US).endsWith(".obj") && f.length() > bestSize) {
                    bestSize = f.length();
                    best = name;
                }
            }
        }
        if (best == null) {
            throw new IOException("压缩包里没有 .obj 模型（如果是 .wrl 格式，暂不支持在线预览）");
        }
        return normalizeMtl(out, best);
    }

    /**
     * Mineways 导出的 zip 里，mtl 名可能和 obj 名不一致（甚至就叫 {@code .mtl}），
     * 而查看器是按 obj 同名去找 mtl 的，所以这里统一改名为「obj 名.mtl」并改写 mtllib。
     */
    private static String normalizeMtl(File out, String objRel) throws IOException {
        File obj = new File(out, objRel);
        File dir = obj.getParentFile();
        if (dir == null) return objRel;
        String objLeaf = obj.getName();
        if (!objLeaf.toLowerCase(Locale.US).endsWith(".obj")) return objRel;
        String base = objLeaf.substring(0, objLeaf.length() - 4);

        File want = new File(dir, base + ".mtl");
        File pick = null;
        File[] kids = dir.listFiles();
        if (kids != null) {
            for (File k : kids) {
                if (!k.isFile() || !k.getName().toLowerCase(Locale.US).endsWith(".mtl")) continue;
                if (k.getName().equals(base + ".mtl")) {
                    pick = k;
                    break;
                }
                if (pick == null || k.length() > pick.length()) pick = k;
            }
        }
        if (pick == null) return objRel;

        if (!pick.equals(want)) {
            //noinspection ResultOfMethodCallIgnored
            want.delete();
            if (!pick.renameTo(want)) {
                copyFile(pick, want);
                //noinspection ResultOfMethodCallIgnored
                pick.delete();
            }
        }
        fixMtllib(obj, want.getName());
        return objRel;
    }

    /** 把 obj 里的 mtllib 改成实际 mtl 文件名；用 Latin-1 读写以保留原始字节。 */
    private static void fixMtllib(File obj, String mtlName) {
        try {
            byte[] raw;
            try (InputStream in = new java.io.FileInputStream(obj)) {
                raw = new byte[(int) Math.min(obj.length(), 8L * 1024 * 1024)];
                int off = 0;
                while (off < raw.length) {
                    int n = in.read(raw, off, raw.length - off);
                    if (n <= 0) break;
                    off += n;
                }
                if (off != raw.length) {
                    byte[] cut = new byte[off];
                    System.arraycopy(raw, 0, cut, 0, off);
                    raw = cut;
                }
            }
            String text = new String(raw, StandardCharsets.ISO_8859_1);
            String[] lines = text.split("\n", -1);
            boolean found = false;
            for (int i = 0; i < lines.length; i++) {
                if (lines[i].toLowerCase(Locale.ROOT).startsWith("mtllib ")) {
                    lines[i] = "mtllib " + mtlName;
                    found = true;
                }
            }
            if (!found) return;
            StringBuilder sb = new StringBuilder(text.length());
            for (int i = 0; i < lines.length; i++) {
                if (i > 0) sb.append('\n');
                sb.append(lines[i]);
            }
            try (FileOutputStream fo = new FileOutputStream(obj)) {
                fo.write(sb.toString().getBytes(StandardCharsets.ISO_8859_1));
            }
        } catch (Throwable ignored) {
        }
    }

    /** 中文 Windows 压缩的 zip 文件名是 GBK；先按 UTF-8 读，出现乱码时改用 GBK。 */
    private static ZipFile openZip(File f) throws IOException {
        ZipFile z;
        try {
            z = new ZipFile(f);
        } catch (IllegalArgumentException e) {
            return new ZipFile(f, java.nio.charset.Charset.forName("GBK"));
        }
        boolean broken = false;
        Enumeration<? extends ZipEntry> en = z.entries();
        while (en.hasMoreElements()) {
            if (en.nextElement().getName().indexOf('\uFFFD') >= 0) {
                broken = true;
                break;
            }
        }
        if (!broken) return z;
        z.close();
        return new ZipFile(f, java.nio.charset.Charset.forName("GBK"));
    }

    private static void copyFile(File src, File dst) throws IOException {
        try (InputStream in = new java.io.FileInputStream(src);
             FileOutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
    }

    private void open(File out, String objName) {
        final android.content.Context app = getApplicationContext();
        final long cap = PlazaFlags.cacheMaxMb() * 1024L * 1024L;
        new Thread(() -> com.mineways.plaza.PlazaCache.trimPreview(app, cap), "cache-trim").start();
        Intent i = new Intent(this, ObjPreviewActivity.class);
        i.putExtra(ObjPreviewActivity.EXTRA_MODEL_DIR, out.getAbsolutePath());
        i.putExtra(ObjPreviewActivity.EXTRA_OBJ_NAME, objName);
        i.putExtra(ObjPreviewActivity.EXTRA_LABEL, "资源广场 · 在线预览");
        startActivity(i);
        com.mineways.ui.MwSharedView.finish(this);
    }

    /** 镜像（国内加速）在前、GitHub 直连在后，downloadFast 会并行探活择优。 */
    private static String[] candidates(String url) {
        return PlazaDownloader.candidates(url);
    }

    private void showError(String msg) {
        progress.setIndeterminate(false);
        progress.setProgress(0);
        status.setText("[错误] " + msg);
    }

    private void ui(Runnable r) {
        if (cancelled || isFinishing()) return;
        runOnUiThread(() -> {
            if (!cancelled && !isFinishing()) r.run();
        });
    }

    @Override
    protected void onDestroy() {
        cancelled = true;
        super.onDestroy();
    }

    private static String mb(long bytes) {
        return String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    private static String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format(Locale.ROOT, "%02x", b));
            return sb.toString();
        } catch (Throwable t) {
            return Integer.toHexString(s.hashCode());
        }
    }

    private static String readText(File f) throws IOException {
        byte[] buf = new byte[(int) Math.min(f.length(), 4096)];
        try (InputStream in = new java.io.FileInputStream(f)) {
            int off = 0;
            while (off < buf.length) {
                int n = in.read(buf, off, buf.length - off);
                if (n <= 0) break;
                off += n;
            }
            return new String(buf, 0, off, StandardCharsets.UTF_8).trim();
        }
    }

    private static void writeText(File f, String text) throws IOException {
        try (FileOutputStream fo = new FileOutputStream(f)) {
            fo.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void deleteTree(File f) {
        if (f == null || !f.exists()) return;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteTree(k);
        //noinspection ResultOfMethodCallIgnored
        f.delete();
    }
}
