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
import android.util.Base64;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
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
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.webkit.WebViewAssetLoader;

import com.google.android.material.appbar.MaterialToolbar;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 角色皮肤工作室。
 *
 * <p>内核是内嵌的 <b>SkinCrafter</b>（fork 自 {@code eheikes/mc-skin-editor}，Apache-2.0）：
 * 2D 像素笔刷 + 3D 实时预览 + 直接在模型上涂色 + 图层显隐 + 镜像绘制 + 64×32 / 64×64 / 128×128。
 * 产物 {@code assets/skineditor/} 由 {@code tools/fetch_skineditor.py} 拉源码、
 * {@code npm run build}（{@code base:'./'}、去掉 PWA）后拷入。
 *
 * <p><b>为什么要原生壳</b>：WebView 里 {@code <a download>} 不会弹任何东西，
 * 网页的 Export 按钮点了等于没反应。所以前端 {@code lib/png.ts} 的
 * {@code downloadImageData()} 会在 {@code window.MwSkinHost} 存在时改调
 * {@link Host#savePng}，由本页写到「下载/MinewaysMobile/皮肤/」。
 * 同理，网页的「导入」走 {@code <input type=file}>，由
 * {@link WebChromeClient#onShowFileChooser} 拉起系统文件选择器。
 *
 * <p>反方向的通道是 {@code window.__mwImportPng(dataUrl, name)}（由前端
 * {@code SkinManagerBar.svelte} 在 onMount 时挂上）：本页从游戏皮肤目录读到 PNG
 * 后用它灌进网页，走和「选文件」完全相同的命名对话框。
 */
public class SkinStudioActivity extends AppCompatActivity {

    private static final String TAG = "SkinStudio";

    /** WebViewAssetLoader 的虚拟 https 源：ES module 在 file:// 下会被 CORS 拦，必须走这个。 */
    private static final String START_URL =
            "https://appassets.androidplatform.net/assets/skineditor/index.html";

    /** 落盘目录（MediaStore 相对路径）。 */
    private static final String PUBLIC_DIR = "Download/MinewaysMobile";

    /** 皮肤子目录。 */
    private static final String SUBDIR = "皮肤";

    /** 单张皮肤 PNG 的读取上限，防止误选 4K 大图撑爆内存。 */
    private static final long MAX_PNG = 8L * 1024 * 1024;

    /** 游戏内皮肤可能的落地目录（Bedrock 各渠道差异很大，全试一遍）。 */
    private static final String[] SKIN_ROOTS = {
            "/storage/emulated/0/Android/data/com.mojang.minecraftpe/files/games/com.mojang/skin_packs",
            "/storage/emulated/0/games/com.mojang/skin_packs",
            "/sdcard/Android/data/com.mojang.minecraftpe/files/games/com.mojang/skin_packs",
            "/sdcard/games/com.mojang/skin_packs",
            "/storage/emulated/0/Android/data/com.mojang.minecraftpe/files/games/com.mojang/minecraftpe",
    };

    private WebView web;
    private WebViewAssetLoader loader;
    private TextView loadingText;
    private View loading;

    private final Handler main = new Handler(Looper.getMainLooper());

    /** onShowFileChooser 的待回填回调（同一时刻只会有一个）。 */
    @Nullable
    private ValueCallback<Uri[]> fileCallback;

    /** 网页当前视图，由 {@link Host#setView} 汇报："library" / "editor"。 */
    private volatile String currentView = "library";

    private final ActivityResultLauncher<String[]> pickLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                ValueCallback<Uri[]> cb = fileCallback;
                fileCallback = null;
                if (cb == null) {
                    return;
                }
                cb.onReceiveValue(uri == null ? null : new Uri[]{uri});
            });

    // ------------------------------------------------------------------ 生命周期

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_skin_studio);

        MaterialToolbar bar = findViewById(R.id.skin_toolbar);
        setSupportActionBar(bar);
        bar.setTitle("角色皮肤工作室");
        bar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        bar.setNavigationOnClickListener(v -> goBack());

        web = findViewById(R.id.skin_webview);
        loading = findViewById(R.id.skin_loading);
        loadingText = findViewById(R.id.skin_loading_text);
        if (loadingText != null) {
            loadingText.setText("正在启动编辑器…");
        }

        loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        setupWebView();

        // 系统返回键：在编辑器里先回皮肤库，在库里再退出。
        // 直接 finish() 会让用户在编辑器里按返回就整个退出工作室，丢掉「刚才在看哪张」的上下文。
        getOnBackPressedDispatcher().addCallback(this,
                new androidx.activity.OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        if (isEditorVisible()) {
                            goBack();
                            return;
                        }
                        setEnabled(false);
                        getOnBackPressedDispatcher().onBackPressed();
                    }
                });
    }

    /**
     * 网页当前是否停在编辑器（而不是皮肤库）。
     *
     * <p>网页每次切视图都会调 {@link Host#setView}，这里只读一个字段 ——
     * 不去 evaluateJavascript 问，因为那边是异步的，返回键等不了。
     */
    private boolean isEditorVisible() {
        return "editor".equals(currentView);
    }

    /** 编辑器 → 皮肤库；皮肤库 → 退出工作室。 */
    private void goBack() {
        if (web != null && isEditorVisible()) {
            web.evaluateJavascript(
                    "window.__mwGoLibrary && window.__mwGoLibrary()", null);
            return;
        }
        finish();
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView() {
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        // 编辑器把所有草稿、调色板、已存皮肤放在 localStorage
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        // 3D 视口是 WebGL；老 WebView 默认可能关掉
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setTextZoom(100);

        web.addJavascriptInterface(new Host(), "MwSkinHost");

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
                // 站内资源交给 asset loader；「关于」里的外链走系统浏览器，
                // 别把 WebView 导航到 skincrafter.io 之后就回不来了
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
                try { com.mineways.plugin.PluginInjector.applyTo(view.getContext(), view, null, "web:skin"); } catch (Throwable ignored) {}
                super.onPageFinished(view, url);
                // WebGL 首帧比 onPageFinished 晚，遮罩多留一会儿避免闪一下空白
                main.postDelayed(SkinStudioActivity.this::hideLoading, 700);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request,
                                        android.webkit.WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (request.isForMainFrame() && loadingText != null) {
                    loadingText.setText("编辑器加载失败：" + error.getDescription());
                }
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                // 网页的「导入 PNG」把 <input type=file> 点了，这里接管成系统选择器
                if (fileCallback != null) {
                    fileCallback.onReceiveValue(null);
                }
                fileCallback = callback;
                try {
                    pickLauncher.launch(new String[]{"image/*"});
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
             * 网页里的 alert()/confirm() 默认是**什么都不发生**：WebChromeClient 的
             * onJsAlert / onJsConfirm 不实现就返回 false，WebView 直接静默丢弃。
             * 后果很隐蔽 —— confirm() 恒等于 false，「删除皮肤」点了没反应，
             * alert() 的错误提示也永远不出现。这里接管成原生对话框。
             */
            @Override
            public boolean onJsAlert(WebView view, String url, String message,
                                     final android.webkit.JsResult result) {
                new androidx.appcompat.app.AlertDialog.Builder(SkinStudioActivity.this)
                        .setMessage(message)
                        .setPositiveButton("知道了", (d, w) -> result.confirm())
                        .setOnCancelListener(d -> result.cancel())
                        .show();
                return true;
            }

            @Override
            public boolean onJsConfirm(WebView view, String url, String message,
                                       final android.webkit.JsResult result) {
                new androidx.appcompat.app.AlertDialog.Builder(SkinStudioActivity.this)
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
        loading.animate().alpha(0f).setDuration(220).withEndAction(() -> {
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
        // 3D 视口每帧都在渲染，退后台必须停，否则白耗电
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
                // pauseTimers() 是进程级、不随 WebView 销毁自动恢复。用户在本页按返回
                // 退出时 onPause 已经全局冻结了所有 WebView 的 JS timers；这里不解冻，
                // 后续打开的 bb / 粒子编辑器启动链上的 setTimeout 全部不跑 = 打不开。
                web.resumeTimers();
                web.removeJavascriptInterface("MwSkinHost");
                web.loadUrl("about:blank");
                web.destroy();
                web = null;
            }
        } catch (Throwable t) {
            Log.w(TAG, "销毁 WebView 失败", t);
        }
        super.onDestroy();
    }

    // ------------------------------------------------------------------ 菜单

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(Menu.NONE, 1, 1, "从游戏导入");
        menu.add(Menu.NONE, 2, 2, "保存位置");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == 1) {
            importFromGame();
            return true;
        }
        if (item.getItemId() == 2) {
            toast("皮肤存到「" + PUBLIC_DIR + "/" + SUBDIR + "/」\n"
                    + "在游戏里：设置 → 外观 → 拥有 → 从文件导入");
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ------------------------------------------------------------------ 从游戏导入

    /**
     * 扫游戏皮肤目录，挑出 PNG 让用户选一张，再灌进网页的导入流程。
     *
     * <p>Android 11+ 上 {@code Android/data} 下的目录对第三方应用不可见，扫不到时
     * 直接把用户引到「从相册选」——网页自己的导入按钮就是这条路。
     */
    private void importFromGame() {
        List<File> found = new ArrayList<>();
        for (String root : SKIN_ROOTS) {
            collectPng(new File(root), found, 0);
            if (found.size() >= 40) {
                break;
            }
        }
        if (found.isEmpty()) {
            toast("没扫到游戏里的皮肤文件（Android 11+ 会挡住 Android/data）。\n"
                    + "用编辑器里的「导入」按钮从相册或下载目录选一张就行。");
            return;
        }

        final String[] names = new String[found.size()];
        for (int i = 0; i < found.size(); i++) {
            File f = found.get(i);
            names[i] = f.getName() + "  ·  " + (f.length() / 1024) + " KB";
        }
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("从游戏导入皮肤")
                .setItems(names, (d, i) -> pushSkinToWeb(found.get(i)))
                .setNegativeButton("取消", null)
                .show();
    }

    private void collectPng(File dir, List<File> out, int depth) {
        if (dir == null || depth > 3 || out.size() >= 40) {
            return;
        }
        File[] kids;
        try {
            kids = dir.listFiles();
        } catch (Throwable t) {
            return;
        }
        if (kids == null) {
            return;
        }
        for (File f : kids) {
            if (f == null) {
                continue;
            }
            if (f.isDirectory()) {
                collectPng(f, out, depth + 1);
            } else if (f.getName().toLowerCase(Locale.US).endsWith(".png")
                    && f.length() > 0 && f.length() <= MAX_PNG) {
                out.add(f);
            }
            if (out.size() >= 40) {
                return;
            }
        }
    }

    private void pushSkinToWeb(File f) {
        new Thread(() -> {
            String dataUrl;
            try {
                byte[] raw = readAll(f);
                dataUrl = "data:image/png;base64,"
                        + Base64.encodeToString(raw, Base64.NO_WRAP);
            } catch (Throwable t) {
                Log.w(TAG, "读皮肤失败", t);
                main.post(() -> toast("读这张图失败：" + t.getMessage()));
                return;
            }
            final String url = dataUrl;
            final String name = f.getName().replaceAll("(?i)\\.png$", "");
            main.post(() -> {
                final WebView w = web;
                if (w == null) {
                    return;
                }
                String js = "window.__mwImportPng && window.__mwImportPng("
                        + jsString(url) + "," + jsString(name) + ")";
                w.evaluateJavascript(js, value -> {
                    if (!"true".equals(value)) {
                        toast("这张图的尺寸不是 64×32 / 64×64 / 128×128，用不了");
                    }
                });
            });
        }, "skin-import").start();
    }

    // ------------------------------------------------------------------ JS 桥

    /** 暴露给网页的宿主接口。所有方法都在 WebView 的 JS 线程调用，回调必须自己切主线程。 */
    private final class Host {

        /**
         * 网页点「Export」时被调用（见 {@code src/lib/png.ts} 的 {@code downloadImageData}）。
         *
         * @param dataUrl  {@code data:image/png;base64,...}
         * @param filename 网页给的默认文件名，可能不含扩展名
         */
        @JavascriptInterface
        public void savePng(String dataUrl, String filename) {
            if (dataUrl == null || dataUrl.isEmpty()) {
                return;
            }
            final String name = safeName(filename);
            new Thread(() -> {
                try {
                    int comma = dataUrl.indexOf(',');
                    String b64 = comma >= 0 ? dataUrl.substring(comma + 1) : dataUrl;
                    byte[] png = Base64.decode(b64, Base64.DEFAULT);
                    if (png.length == 0) {
                        throw new IllegalStateException("空文件");
                    }
                    String saved = writeSkin(name + ".png", png);
                    main.post(() -> toast("已保存：" + saved));
                } catch (Throwable t) {
                    Log.w(TAG, "保存皮肤失败", t);
                    main.post(() -> toast("保存失败：" + t.getMessage()));
                }
            }, "skin-save").start();
        }

        /** 网页侧想弹提示时用（目前前端未调用，留着便于以后加按钮）。 */
        @JavascriptInterface
        public void toast(String msg) {
            if (msg == null || msg.isEmpty()) {
                return;
            }
            main.post(() -> Toast.makeText(SkinStudioActivity.this, msg, Toast.LENGTH_SHORT).show());
        }

        /** 让网页知道自己在 App 里，可以走原生通道。 */
        @JavascriptInterface
        public String env() {
            return "android";
        }

        /**
         * 汇报当前视图（"library" / "editor"）。返回键靠它决定「回库」还是「退出」。
         *
         * @param view 网页侧的 appView 值
         */
        @JavascriptInterface
        public void setView(String view) {
            if (view != null && !view.isEmpty()) {
                currentView = view;
            }
        }
    }

    // ------------------------------------------------------------------ 落盘

    /**
     * 把 PNG 写进「下载/MinewaysMobile/皮肤/」。
     *
     * <p>重名自动加时间戳后缀，不覆盖用户上一次的成品。
     *
     * @return 给人看的落点描述
     */
    private String writeSkin(String filename, byte[] png) throws Exception {
        String name = filename;
        if (Build.VERSION.SDK_INT >= 29) {
            for (int i = 0; i < 20; i++) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Downloads.DISPLAY_NAME, i == 0 ? name : bump(name, i));
                cv.put(MediaStore.Downloads.MIME_TYPE, "image/png");
                cv.put(MediaStore.Downloads.RELATIVE_PATH, PUBLIC_DIR + "/" + SUBDIR);
                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri == null) {
                    continue;
                }
                try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                    if (os == null) {
                        continue;
                    }
                    os.write(png);
                }
                return PUBLIC_DIR + "/" + SUBDIR + "/" + cv.getAsString(MediaStore.Downloads.DISPLAY_NAME);
            }
            throw new IllegalStateException("MediaStore 创建失败");
        }

        File dir = new File(getExternalFilesDir(null), SUBDIR);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("建不了目录 " + dir);
        }
        File out = new File(dir, name);
        if (out.exists()) {
            out = new File(dir, bump(name, (int) (System.currentTimeMillis() % 1000)));
        }
        try (FileOutputStream fos = new FileOutputStream(out)) {
            fos.write(png);
        }
        return out.getAbsolutePath();
    }

    /** 给重名文件加后缀：{@code skin.png} → {@code skin_2.png}。 */
    private static String bump(String name, int n) {
        int dot = name.lastIndexOf('.');
        String stem = dot > 0 ? name.substring(0, dot) : name;
        String ext = dot > 0 ? name.substring(dot) : "";
        return stem + "_" + n + ext;
    }

    /** 清掉文件名里的路径分隔符与非法字符，空则用时间戳兜底。 */
    private static String safeName(String raw) {
        String s = raw == null ? "" : raw.trim();
        s = s.replaceAll("(?i)\\.png$", "");
        s = s.replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]", "_");
        if (s.isEmpty()) {
            s = "skin_" + new SimpleDateFormat("MMdd_HHmmss", Locale.US).format(new Date());
        }
        if (s.length() > 60) {
            s = s.substring(0, 60);
        }
        return s;
    }

    /** 包成 JS 字符串字面量（单引号版），转义反斜杠、引号、换行和 {@code <}。 */
    private static String jsString(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 16);
        sb.append('\'');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\': sb.append("\\\\"); break;
                case '\'': sb.append("\\'"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\u2028': sb.append("\\u2028"); break;
                case '\u2029': sb.append("\\u2029"); break;
                case '<': sb.append("\\x3c"); break;
                default: sb.append(c);
            }
        }
        sb.append('\'');
        return sb.toString();
    }

    private static byte[] readAll(File f) throws Exception {
        long len = f.length();
        if (len <= 0 || len > MAX_PNG) {
            throw new IllegalStateException("文件大小异常：" + len);
        }
        byte[] buf = new byte[(int) len];
        try (InputStream in = new java.io.FileInputStream(f)) {
            int off = 0;
            while (off < buf.length) {
                int n = in.read(buf, off, buf.length - off);
                if (n <= 0) {
                    break;
                }
                off += n;
            }
            if (off != buf.length) {
                throw new IllegalStateException("读取不完整");
            }
        }
        return buf;
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}
