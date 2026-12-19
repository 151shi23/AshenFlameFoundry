package com.mineways;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.mineways.blender.Downloader;
import com.mineways.plaza.PlazaDownloader;
import com.mineways.plaza.PlazaFlags;
import com.mineways.plaza.PlazaQuota;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 资源广场「在线预览」：直接加载 .bbmodel（Blockbench 工程 JSON），
 * 用 three.js 在网页里按立方体 + 面 UV 渲染，贴图取自模型内嵌的 base64。
 * 不再经过 OBJ/MTL 转换，也就不存在贴图路径对不上的问题。
 */
public class BbPreviewActivity extends AppCompatActivity {

    public static final String EXTRA_URL = "preview_url";
    public static final String EXTRA_NAME = "preview_name";
    public static final String EXTRA_KEY = "preview_key";
    public static final String EXTRA_SIZE = "preview_size";

    private static final String TAG = "BbPreview";
    private static final String HOST = "https://appassets.androidplatform.net";
    private static final long MAX_BYTES = 48L * 1024 * 1024;

    private WebView webView;
    private View overlay;
    private ProgressBar spinner;
    private TextView status;

    private String previewUrl;
    private String title = "模型";
    private String cacheKey;
    private String expectedSha;
    private long expectedSize = -1L;
    private volatile boolean cancelled;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bb_preview);

        MaterialToolbar toolbar = findViewById(R.id.bb_toolbar);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        webView = findViewById(R.id.bb_webview);
        overlay = findViewById(R.id.bb_overlay);
        spinner = findViewById(R.id.bb_spinner);
        status = findViewById(R.id.bb_status);

        previewUrl = getIntent().getStringExtra(EXTRA_URL);
        String name = getIntent().getStringExtra(EXTRA_NAME);
        if (name != null && !name.trim().isEmpty()) title = name.trim();
        cacheKey = getIntent().getStringExtra(EXTRA_KEY);
        if (cacheKey != null && cacheKey.matches("[a-f0-9]{64}")) expectedSha = cacheKey;
        expectedSize = getIntent().getLongExtra(EXTRA_SIZE, -1L);
        toolbar.setTitle("在线预览 · " + title);

        setupWebView();

        if (previewUrl == null || previewUrl.trim().isEmpty()) {
            showError("缺少模型地址");
            return;
        }
        if (expectedSize > MAX_BYTES) {
            showError("模型超过 48MB，无法在线预览");
            return;
        }
        File cached = new File(previewDir(), "model.bbmodel");
        if (cached.isFile() && cached.length() > 0) {
            loadViewer();
            return;
        }
        try {
            PlazaQuota.acquirePreview(getApplicationContext());
        } catch (IOException e) {
            showError(e.getMessage());
            return;
        }
        download();
    }

    private File previewDir() {
        String key = cacheKey;
        if (key == null || !key.matches("[a-f0-9]{64}")) {
            key = sha256(previewUrl);
        }
        File dir = new File(getCacheDir(), "bb-preview/" + key);
        if (!dir.isDirectory()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return dir;
    }

    private void download() {
        new Thread(() -> {
            try {
                File dir = previewDir();
                File tmp = new File(dir, "model.bbmodel.tmp");
                final long start = android.os.SystemClock.uptimeMillis();
                Downloader.downloadFast(candidates(previewUrl), tmp, expectedSize, expectedSha,
                        PlazaFlags.previewThreads(), (done, total) -> {
                            final long t = total > 0 ? total : expectedSize;
                            final long secs = Math.max(1L,
                                    (android.os.SystemClock.uptimeMillis() - start) / 1000L);
                            runOnUiThread(() -> {
                                if (cancelled) return;
                                status.setText("正在获取模型 " + mb(done)
                                        + (t > 0 ? (" / " + mb(t)) : "")
                                        + "　" + (done / secs / 1048576L) + " MB/s");
                            });
                        }, () -> cancelled);
                if (tmp.length() > MAX_BYTES) {
                    //noinspection ResultOfMethodCallIgnored
                    tmp.delete();
                    throw new IOException("模型超过 48MB");
                }
                File dst = new File(dir, "model.bbmodel");
                //noinspection ResultOfMethodCallIgnored
                dst.delete();
                if (!tmp.renameTo(dst)) throw new IOException("保存模型失败");
                runOnUiThread(this::loadViewer);
            } catch (Throwable t) {
                Log.w(TAG, "下载失败", t);
                final String m = t.getMessage() == null ? t.toString() : t.getMessage();
                runOnUiThread(() -> showError("模型下载失败：" + m));
            }
        }, "bb-preview-download").start();
    }

    /** 镜像（国内加速）在前、GitHub 直连在后，由 downloadFast 自动择优。 */
    private static String[] candidates(String url) {
        return PlazaDownloader.candidates(url);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView() {
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setSupportZoom(false);
        webView.setBackgroundColor(0xFF12141A);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                try { com.mineways.plugin.PluginInjector.applyTo(view.getContext(), view, null, "web:bbpreview"); } catch (Throwable ignored) {}
                overlay.setVisibility(View.GONE);
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                try {
                    String url = request.getUrl().toString();
                    if (!url.startsWith(HOST)) return null;
                    String path = url.substring(HOST.length());
                    int q = path.indexOf('?');
                    if (q >= 0) path = path.substring(0, q);
                    if (path.startsWith("/bbviewer/")) {
                        return ok(mimeOf(path), getAssets().open("bbviewer/" + path.substring("/bbviewer/".length())));
                    }
                    if (path.startsWith("/objviewer/")) {
                        return ok(mimeOf(path), getAssets().open("objviewer/" + path.substring("/objviewer/".length())));
                    }
                    if (path.startsWith("/model/")) {
                        String name = path.substring("/model/".length());
                        File f = new File(previewDir(), name);
                        if (!f.isFile()) {
                            return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found",
                                    new HashMap<String, String>(), null);
                        }
                        return ok(mimeOf(name), new FileInputStream(f));
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "拦截请求失败", t);
                }
                return null;
            }
        });
    }

    private void loadViewer() {
        overlay.setVisibility(View.GONE);
        webView.loadUrl(HOST + "/bbviewer/index.html");
        final android.content.Context app = getApplicationContext();
        final long cap = PlazaFlags.cacheMaxMb() * 1024L * 1024L;
        new Thread(() -> com.mineways.plaza.PlazaCache.trimPreview(app, cap), "cache-trim").start();
    }

    private void showError(String text) {
        overlay.setVisibility(View.VISIBLE);
        spinner.setVisibility(View.GONE);
        status.setTextColor(0xFFFF9B9B);
        status.setText(text + "\n点返回可退出");
    }

    @Override
    protected void onDestroy() {
        cancelled = true;
        if (webView != null) {
            webView.loadUrl("about:blank");
            webView.destroy();
        }
        super.onDestroy();
    }

    private static WebResourceResponse ok(String mime, InputStream in) {
        Map<String, String> h = new HashMap<>();
        h.put("Cache-Control", "no-store");
        h.put("Access-Control-Allow-Origin", "*");
        return new WebResourceResponse(mime, "utf-8", 200, "OK", h, in);
    }

    private static String mimeOf(String name) {
        String n = name.toLowerCase(Locale.US);
        if (n.endsWith(".html")) return "text/html";
        if (n.endsWith(".js")) return "application/javascript";
        if (n.endsWith(".json") || n.endsWith(".bbmodel")) return "application/json";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        return "application/octet-stream";
    }

    private static String mb(long bytes) {
        return String.format(Locale.US, "%.1f MB", bytes / 1048576.0);
    }

    private static String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder(d.length * 2);
            for (byte b : d) {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16))
                        .append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (Throwable t) {
            return Integer.toHexString(String.valueOf(s).hashCode());
        }
    }
}
