package com.mineways.athumbnail;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.webkit.WebViewAssetLoader;

import com.mineways.kit.FeedbackKit;
import com.mineways.localfeat.LocalFeatures;
import com.mineways.ui.MwViews;

import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.Collections;
import java.util.Locale;

public final class ThumbnailActivity extends Activity {
    private static final String DOMAIN = "athumbnail.mineways.invalid";
    private static final String PATH = "/assets/athumbnail/";
    private static final String URL = "https://" + DOMAIN + PATH + "index.html";
    private static final String SOURCE = "https://github.com/Goatamos-oss/AThumbNail/tree/v0.6.13";
    private static final String LICENSE = "https://github.com/Goatamos-oss/AThumbNail/blob/v0.6.13/LICENSE";
    private static final int IMPORT = 1;
    private static final int EXPORT = 2;
    private static final long MAX_EXPORT = 128L * 1024 * 1024;

    private final ExportBridge bridge = new ExportBridge();
    private WebView editor;
    private ValueCallback<Uri[]> fileCallback;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!checkEnabled()) return;
        if (state != null) bridge.recover(state);
        editor = new WebView(this);
        editor.setBackgroundColor(MwViews.bg(this));
        editor.getSettings().setJavaScriptEnabled(true);
        editor.getSettings().setDomStorageEnabled(true);
        editor.getSettings().setAllowFileAccess(false);
        editor.getSettings().setAllowContentAccess(false);
        editor.setWebViewClient(new EditorClient());
        editor.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                    FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                try {
                    startActivityForResult(params.createIntent(), IMPORT);
                } catch (ActivityNotFoundException error) {
                    fileCallback = null;
                    callback.onReceiveValue(null);
                    FeedbackKit.toast(ThumbnailActivity.this, "找不到系统文件选择器");
                }
                return true;
            }
        });
        editor.addJavascriptInterface(bridge, "AThumbNailAndroid");
        setContentView(editor);
        editor.loadUrl(URL);
    }

    @Override protected void onResume() {
        super.onResume();
        if (editor != null) checkEnabled();
    }

    private boolean checkEnabled() {
        if (LocalFeatures.on(this, LocalFeatures.find("athumbnail"))) return true;
        FeedbackKit.toast(this, "AThumbNail 未启用");
        finish();
        return false;
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == IMPORT && fileCallback != null) {
            ValueCallback<Uri[]> callback = fileCallback;
            fileCallback = null;
            callback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result, data));
        }
        if (request == EXPORT) {
            Uri destination = result == RESULT_OK && data != null ? data.getData() : null;
            bridge.save(destination);
        }
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        bridge.remember(state);
        super.onSaveInstanceState(state);
    }

    @Override protected void onDestroy() {
        if (fileCallback != null) fileCallback.onReceiveValue(null);
        bridge.dispose(isChangingConfigurations());
        if (editor != null) {
            editor.removeJavascriptInterface("AThumbNailAndroid");
            if (editor.getParent() instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) editor.getParent()).removeView(editor);
            }
            editor.destroy();
            editor = null;
        }
        super.onDestroy();
    }

    private final class EditorClient extends WebViewClient {
        private final WebViewAssetLoader loader = new WebViewAssetLoader.Builder().setDomain(DOMAIN)
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(ThumbnailActivity.this)).build();

        @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            return true;
        }

        @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            String path = uri.getPath();
            if ("https".equals(uri.getScheme()) && DOMAIN.equals(uri.getAuthority()) && path != null
                    && path.startsWith(PATH) && !path.contains("/../") && !path.endsWith("/..")
                    && path.indexOf('\\') < 0) {
                WebResourceResponse response = loader.shouldInterceptRequest(uri);
                if (response != null) return response;
            }
            if (!request.isForMainFrame() && "https".equals(uri.getScheme())) {
                String host = uri.getAuthority();
                if ("piston-data.mojang.com".equals(host) || "textures.minecraft.net".equals(host)
                        || "playerdb.co".equals(host) || "vzge.me".equals(host)) return null;
            }
            return new WebResourceResponse("text/plain", "UTF-8", 403, "Blocked", Collections.emptyMap(),
                    new ByteArrayInputStream(new byte[0]));
        }
    }

    private final class ExportBridge {
        private File pending;
        private OutputStream stream;
        private String fileName;
        private long expected;
        private long received;

        @JavascriptInterface public void close() { runOnUiThread(ThumbnailActivity.this::finish); }

        @JavascriptInterface public void about() {
            runOnUiThread(() -> FeedbackKit.choose(ThumbnailActivity.this,
                    "AThumbNail v0.6.13 · Goatamos-oss（安卓适配版）",
                    new String[]{"上游项目", "MIT 许可"}, index -> {
                        try {
                            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(index == 0 ? SOURCE : LICENSE)));
                        } catch (ActivityNotFoundException error) {
                            FeedbackKit.toast(ThumbnailActivity.this, "没有可用的浏览器");
                        }
                    }));
        }

        @JavascriptInterface public synchronized boolean begin(String name, long size) {
            if (pending != null || size <= 0 || size > MAX_EXPORT || name == null || mime(name) == null) {
                FeedbackKit.toast(ThumbnailActivity.this, pending != null ? "请先完成当前保存" : "导出文件格式或大小不受支持");
                return false;
            }
            try {
                pending = File.createTempFile("athumbnail-", ".export", getCacheDir());
                stream = new BufferedOutputStream(new FileOutputStream(pending));
                fileName = name;
                expected = size;
                received = 0;
                return true;
            } catch (IOException error) {
                dispose(false);
                FeedbackKit.toast(ThumbnailActivity.this, "无法创建导出文件");
                return false;
            }
        }

        @JavascriptInterface public synchronized boolean chunk(String encoded) {
            if (stream == null || encoded == null || encoded.length() > 65536) return false;
            try {
                byte[] data = Base64.decode(encoded, Base64.NO_WRAP);
                if (data.length == 0 || data.length > expected - received) return false;
                stream.write(data);
                received += data.length;
                return true;
            } catch (IOException | IllegalArgumentException error) {
                return false;
            }
        }

        @JavascriptInterface public synchronized boolean finish() {
            if (stream == null || received != expected) return false;
            try {
                stream.close();
            } catch (IOException error) {
                return false;
            }
            stream = null;
            String name = fileName;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                try {
                    startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                            .setType(mime(name)).putExtra(Intent.EXTRA_TITLE, name), EXPORT);
                } catch (ActivityNotFoundException error) {
                    dispose(false);
                    FeedbackKit.toast(ThumbnailActivity.this, "找不到系统文件保存界面");
                }
            });
            return true;
        }

        @JavascriptInterface public synchronized void abort() { dispose(false); }

        synchronized void save(Uri uri) {
            File source = pending;
            pending = null;
            if (source == null) return;
            if (uri == null) {
                source.delete();
                return;
            }
            Context app = getApplicationContext();
            new Thread(() -> {
                try (InputStream in = Files.newInputStream(source.toPath());
                     OutputStream out = app.getContentResolver().openOutputStream(uri, "wt")) {
                    if (out == null) throw new IOException("无法打开保存位置");
                    byte[] buffer = new byte[65536];
                    int count;
                    while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
                } catch (IOException | SecurityException error) {
                    FeedbackKit.toast(app, "保存失败，请重新导出");
                    return;
                } finally {
                    source.delete();
                }
                FeedbackKit.toast(app, "已保存到所选位置");
            }, "athumbnail-export").start();
        }

        synchronized void remember(Bundle state) {
            if (pending != null && stream == null) state.putString("export", pending.getName());
        }

        synchronized void recover(Bundle state) {
            String cached = state.getString("export", "");
            if (cached.matches("athumbnail--?[0-9]+\\.export")) {
                File file = new File(getCacheDir(), cached);
                if (file.isFile()) pending = file;
            }
        }

        synchronized void dispose(boolean keepComplete) {
            if (keepComplete && stream == null) return;
            if (stream != null) {
                try { stream.close(); } catch (IOException ignored) { }
                stream = null;
            }
            if (pending != null) pending.delete();
            pending = null;
        }
    }

    private static String mime(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".athumb")) return "application/octet-stream";
        if (lower.endsWith(".zip")) return "application/zip";
        if (lower.endsWith(".json")) return "application/json";
        return null;
    }
}
