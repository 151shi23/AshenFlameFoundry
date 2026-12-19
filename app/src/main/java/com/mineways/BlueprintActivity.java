package com.mineways;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.webkit.WebViewAssetLoader;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 蓝图中心 —— 建筑结构文件的导入与三维预览。
 *
 * <p>内核是内嵌的 Web 前端（{@code assets/blueprint/}，Vite + Svelte 5 + three.js）：
 * 自己解码 {@code .schematic} / {@code .schem} / {@code .litematic} / {@code .mcstructure}，
 * 用面剔除 + 顶点色的体素渲染出三维预览，并给出尺寸、方块构成与「是否需要按 64×64 切片」。
 *
 * <p><b>为什么选 Web 而不是原生</b>：解码是纯字节操作，前端一次性做完比在 Java 和 JS 之间
 * 来回传几十万个体素便宜得多；而且渲染管线与「角色皮肤工作室」共用同一套 three.js 经验，
 * 出问题时能在浏览器里直接调试，不用每次重打 APK。
 *
 * <p><b>为什么不再需要一个字节传输通道</b>：文件选择走 {@code <input type=file}>，
 * WebView 自己把 URI 内容交给 JS 的 File 对象，几十 MB 的蓝图也不用经过 base64
 * 或者 {@code evaluateJavascript}（那条路会被字符串长度和内存拷贝拖死）。
 *
 * <p>反方向只有两个接口：{@link Host#toast} 和 {@link Host#saveText}（转换报告落盘用），
 * 以及 {@link Host#setView} 用于让返回键知道该回列表还是直接退出。
 */
public class BlueprintActivity extends AppCompatActivity {

    private static final String TAG = "Blueprint";

    /** WebViewAssetLoader 的虚拟 https 源：ES module 在 file:// 下会被 CORS 拦，必须走这个。 */
    private static final String START_URL =
            "https://appassets.androidplatform.net/assets/blueprint/index.html";

    /** 转换报告等文本产物的落盘目录（MediaStore 相对路径）。 */
    private static final String PUBLIC_DIR = "Download/MinewaysMobile";

    private static final String SUBDIR = "蓝图";

    private WebView web;
    private WebViewAssetLoader loader;
    private TextView loadingText;
    private View loading;

    private final Handler main = new Handler(Looper.getMainLooper());

    /** onShowFileChooser 的待回填回调（同一时刻只会有一个）。 */
    private ValueCallback<Uri[]> fileCallback;

    /** 网页当前视图，由 {@link Host#setView} 汇报："library" / "detail"。 */
    private volatile String currentView = "library";

    private final ActivityResultLauncher<String[]> pickLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenMultipleDocuments(), uris -> {
                ValueCallback<Uri[]> cb = fileCallback;
                fileCallback = null;
                if (cb == null) {
                    return;
                }
                if (uris == null || uris.isEmpty()) {
                    cb.onReceiveValue(null);
                    return;
                }
                cb.onReceiveValue(uris.toArray(new Uri[0]));
            });

    // ------------------------------------------------------------------ 生命周期

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_blueprint);

        web = findViewById(R.id.blueprint_webview);
        loading = findViewById(R.id.blueprint_loading);
        loadingText = findViewById(R.id.blueprint_loading_text);
        if (loadingText != null) {
            loadingText.setText("正在启动蓝图中心…");
        }

        loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        setupWebView();

        // 系统返回键：详情页先回列表，列表页再退出。
        // 直接 finish() 会让用户在详情里按返回就整个退出，丢掉「刚在看哪个蓝图」。
        getOnBackPressedDispatcher().addCallback(this,
                new androidx.activity.OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        if (isDetailVisible() && goLibrary()) {
                            return;
                        }
                        setEnabled(false);
                        getOnBackPressedDispatcher().onBackPressed();
                    }
                });
    }

    private boolean isDetailVisible() {
        return "detail".equals(currentView);
    }

    /** @return true 表示已经把「回列表」的指令发给网页。 */
    private boolean goLibrary() {
        WebView w = web;
        if (w == null) {
            return false;
        }
        w.evaluateJavascript("window.__mwGoLibrary && window.__mwGoLibrary()", null);
        return true;
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView() {
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        // 蓝图库用 IndexedDB 存源文件字节，必须开 DOM Storage 与数据库
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        // 三维预览是 WebGL
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setTextZoom(100);

        /*
         * 手机端三件套：
         *   · 关掉 WebView 自带的缩放控件。默认在双指捏合后会浮出一个丑陋的 +/- 面板，
         *     和纯黑工作台完全不搭，而且 rAF/WebGL 画面在有缩放面板时会被挤小。
         *   · 滚动条关掉。页面内部已经有自己的滚动区，再叠一条系统滚动条压在最右边
         *     会盖住卡片右上角的删除按钮。
         *   · 过卷改成 OVER_SCROLL_NEVER。默认到底会有蓝色/灰色辉光，配纯黑背景像漏光。
         */
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        web.setVerticalScrollBarEnabled(false);
        web.setHorizontalScrollBarEnabled(false);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);

        web.addJavascriptInterface(new Host(), "MwBlueprintHost");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                WebResourceResponse response = loader.shouldInterceptRequest(request.getUrl());
                if (response != null) {
                    Map<String, String> headers = new HashMap<>();
                    headers.put("Access-Control-Allow-Origin", "*");
                    response.setResponseHeaders(headers);
                }
                return response;
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request == null ? null : request.getUrl();
                if (u == null) {
                    return false;
                }
                if ("appassets.androidplatform.net".equals(u.getHost())) {
                    return false;
                }
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, u));
                } catch (Throwable t) {
                    Log.w(TAG, "外链没有可用应用", t);
                }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                try { com.mineways.plugin.PluginInjector.applyTo(view.getContext(), view, null, "web:blueprint"); } catch (Throwable ignored) {}
                super.onPageFinished(view, url);
                // WebGL 首帧比 onPageFinished 晚，遮罩多留一会儿避免闪一下黑屏
                main.postDelayed(BlueprintActivity.this::hideLoading, 620);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request,
                                        android.webkit.WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (request.isForMainFrame() && loadingText != null) {
                    loadingText.setText("蓝图中心加载失败：" + error.getDescription());
                }
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (fileCallback != null) {
                    fileCallback.onReceiveValue(null);
                }
                fileCallback = callback;
                try {
                    /*
                     * 必须传 * / * ：`.schematic` / `.litematic` / `.mcstructure` 都没有
                     * 注册过的 MIME 类型，系统会给它们 application/octet-stream 甚至 null，
                     * 按扩展名或 image/* 过滤会让文件在选择器里直接变成不可选（灰掉）。
                     */
                    pickLauncher.launch(new String[]{"*/*"});
                    return true;
                } catch (Throwable t) {
                    Log.w(TAG, "拉起文件选择器失败", t);
                    fileCallback = null;
                    return false;
                }
            }

            @Override
            public boolean onConsoleMessage(android.webkit.ConsoleMessage m) {
                if (m != null) {
                    Log.i(TAG, "console[" + m.messageLevel() + "] " + m.message());
                }
                return true;
            }

            /*
             * 网页里的 alert()/confirm() 默认什么都不发生：不实现 onJsAlert / onJsConfirm
             * 就返回 false，WebView 静默丢弃。后果很隐蔽 —— confirm() 恒等于 false，
             * 「删除蓝图」点了没反应，解析失败的提示也永远不出现。
             */
            @Override
            public boolean onJsAlert(WebView view, String url, String message,
                                     final android.webkit.JsResult result) {
                new androidx.appcompat.app.AlertDialog.Builder(BlueprintActivity.this)
                        .setMessage(message)
                        .setPositiveButton("知道了", (d, w) -> result.confirm())
                        .setOnCancelListener(d -> result.cancel())
                        .show();
                return true;
            }

            @Override
            public boolean onJsConfirm(WebView view, String url, String message,
                                       final android.webkit.JsResult result) {
                new androidx.appcompat.app.AlertDialog.Builder(BlueprintActivity.this)
                        .setMessage(message)
                        .setPositiveButton("确定", (d, w) -> result.confirm())
                        .setNegativeButton("取消", (d, w) -> result.cancel())
                        .setOnCancelListener(d -> result.cancel())
                        .show();
                return true;
            }
        });

        web.loadUrl(START_URL);
    }

    private void hideLoading() {
        if (loading == null || loading.getVisibility() != View.VISIBLE) {
            return;
        }
        loading.animate().alpha(0f).setDuration(200).withEndAction(() -> {
            if (loading != null) {
                loading.setVisibility(View.GONE);
            }
        }).start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) {
            web.onResume();
            web.resumeTimers();
        }
    }

    @Override
    protected void onPause() {
        // 三维视口在渲染时占用 GPU，退后台必须停
        if (web != null) {
            web.onPause();
            web.pauseTimers();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        try {
            if (web != null) {
                // pauseTimers() 进程级，本页退出时要全局解冻，否则后续 WebView 页面停摆
                web.resumeTimers();
                web.removeJavascriptInterface("MwBlueprintHost");
                web.loadUrl("about:blank");
                web.destroy();
                web = null;
            }
        } catch (Throwable t) {
            Log.w(TAG, "销毁 WebView 失败", t);
        }
        super.onDestroy();
    }

    // ------------------------------------------------------------------ JS 桥

    /** 暴露给网页的宿主接口。所有方法都在 WebView 的 JS 线程调用，回调必须自己切主线程。 */
    private final class Host {

        @JavascriptInterface
        public void toast(String msg) {
            if (msg == null || msg.isEmpty()) {
                return;
            }
            main.post(() -> Toast.makeText(BlueprintActivity.this, msg, Toast.LENGTH_SHORT).show());
        }

        @JavascriptInterface
        public String env() {
            return "android";
        }

        /**
         * 汇报当前视图（"library" / "detail"）。返回键靠它决定「回列表」还是「退出」。
         *
         * <p>不用 evaluateJavascript 反查，因为那边是异步的，返回键等不了。
         */
        @JavascriptInterface
        public void setView(String view) {
            if (view != null && !view.isEmpty()) {
                currentView = view;
            }
        }

        /**
         * 把文本（转换报告）写到「下载/MinewaysMobile/蓝图/」。
         *
         * @param filename 不含扩展名，统一按 .txt 落盘
         * @param text     文本内容
         */
        @JavascriptInterface
        public void saveText(String filename, String text) {
            if (text == null) {
                return;
            }
            final String name = safeName(filename) + ".txt";
            final byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
            new Thread(() -> writeAsync(name, "text/plain", bytes, "报告"), "blueprint-save").start();
        }

        /**
         * 保存二进制产物：单个 {@code .mcstructure} 或者打包好的 {@code .zip}。
         *
         * <p>为什么用 base64 过桥而不是传字节数组：{@code addJavascriptInterface} 只支持
         * 基本类型和 String，byte[] 传过来会变成一堆 undefined。分片文件本身不大
         * （单片压完通常几十到几百 KB），一次传完最简单。
         *
         * @param filename 带扩展名的完整文件名
         * @param base64   Base64 编码的文件内容
         */
        @JavascriptInterface
        public void saveBinary(String filename, String base64) {
            if (filename == null || filename.isEmpty() || base64 == null) {
                return;
            }
            final String name = safeFileName(filename);
            final String mime = name.toLowerCase(Locale.US).endsWith(".zip")
                    ? "application/zip"
                    : "application/octet-stream";
            final byte[] bytes;
            try {
                bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT);
            } catch (Throwable t) {
                Log.w(TAG, "base64 解码失败", t);
                main.post(() -> Toast.makeText(BlueprintActivity.this,
                        "文件内容损坏，导出失败", Toast.LENGTH_SHORT).show());
                return;
            }
            new Thread(() -> writeAsync(name, mime, bytes, "结构文件"), "blueprint-save").start();
        }

        /** 写文件 + 统一 toast。两个 save* 共用，避免提示文案不一致。 */
        private void writeAsync(String fileName, String mime, byte[] bytes, String what) {
            try {
                String saved = writeDownload(fileName, mime, bytes);
                main.post(() -> Toast.makeText(BlueprintActivity.this,
                        "已保存：" + saved, Toast.LENGTH_LONG).show());
            } catch (Throwable t) {
                Log.w(TAG, "保存" + what + "失败", t);
                String msg = t.getMessage() == null ? what + "写入失败" : t.getMessage();
                main.post(() -> Toast.makeText(BlueprintActivity.this, msg, Toast.LENGTH_SHORT).show());
            }
        }
    }

    // ------------------------------------------------------------------ 落盘

    private String writeDownload(String fileName, String mime, byte[] bytes) throws Exception {
        if (Build.VERSION.SDK_INT >= 29) {
            for (int i = 0; i < 20; i++) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Downloads.DISPLAY_NAME, i == 0 ? fileName : bump(fileName, i));
                cv.put(MediaStore.Downloads.MIME_TYPE, mime);
                cv.put(MediaStore.Downloads.RELATIVE_PATH, PUBLIC_DIR + "/" + SUBDIR);
                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri == null) {
                    continue;
                }
                try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                    if (os == null) {
                        continue;
                    }
                    os.write(bytes);
                }
                return PUBLIC_DIR + "/" + SUBDIR + "/" + cv.getAsString(MediaStore.Downloads.DISPLAY_NAME);
            }
            throw new IllegalStateException("MediaStore 创建失败");
        }

        java.io.File dir = new java.io.File(getExternalFilesDir(null), SUBDIR);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("建不了目录 " + dir);
        }
        java.io.File out = new java.io.File(dir, fileName);
        try (java.io.FileOutputStream fos = new java.io.FileOutputStream(out)) {
            fos.write(bytes);
        }
        return out.getAbsolutePath();
    }

    private static String bump(String name, int n) {
        int dot = name.lastIndexOf('.');
        String stem = dot > 0 ? name.substring(0, dot) : name;
        String ext = dot > 0 ? name.substring(dot) : "";
        return stem + "_" + n + ext;
    }

    private static String safeName(String raw) {
        String s = raw == null ? "" : raw.trim();
        s = s.replaceAll("(?i)\\.txt$", "");
        s = s.replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]", "_");
        if (s.isEmpty()) {
            s = "blueprint_" + new SimpleDateFormat("MMdd_HHmmss", Locale.US).format(new Date());
        }
        if (s.length() > 60) {
            s = s.substring(0, 60);
        }
        return s;
    }

    /**
     * 二进制文件名清洗：**保留扩展名**。
     *
     * <p>不能复用 {@link #safeName} —— 那个会把长度截到 60 且剥掉 .txt，
     * 用在 {@code xxx_9片_20261203.zip} 上会把 .zip 一起截掉，系统按未知类型处理。
     * 这里超长时只截主名，扩展名原样保留。
     */
    private static String safeFileName(String raw) {
        String s = raw == null ? "" : raw.trim();
        s = s.replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]", "_");
        if (s.isEmpty()) {
            return "blueprint_" + new SimpleDateFormat("MMdd_HHmmss", Locale.US).format(new Date()) + ".bin";
        }
        int dot = s.lastIndexOf('.');
        String stem = dot > 0 ? s.substring(0, dot) : s;
        String ext = dot > 0 ? s.substring(dot) : "";
        if (stem.length() > 60) {
            stem = stem.substring(0, 60);
        }
        return stem + ext;
    }
}
