package com.mineways;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

import android.content.ClipData;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.webkit.WebViewAssetLoader;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONObject;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 内置 Blockbench 模型编辑器。
 * <p>
 * 两种模式：
 * <ul>
 *   <li>{@code online}：加载官方在线版 https://web.blockbench.net/（需网络，功能完整）；</li>
 *   <li>{@code offline}：用 WebViewAssetLoader 加载打包进 assets 的离线版（无网也能建模）。</li>
 * </ul>
 * <p>
 * 导入导出兼容：
 * <ul>
 *   <li>导入：拦截 WebView 的 <input type=file>，打开系统文件选择器，选中的文件回填给页面；</li>
 *   <li>导出：一律写入用户可见的 {@code Download/MinewaysMobile} 目录（见下方保存链路）。</li>
 * </ul>
 * <p>
 * <b>保存链路（三层兜底，前者命中即不再往后走）</b>：
 * <ol>
 *   <li>内置自研插件 {@code mineways_saver} 接管 {@code Blockbench.export()}——网页版所有
 *       编解码器与第三方插件的统一出口，能直接拿到文件名与内容；</li>
 *   <li>同一插件再兜一层 {@code HTMLAnchorElement.prototype.dispatchEvent/click}：内核用的
 *       FileSaver 会创建<b>从不插入 DOM</b> 的 {@code <a download>} 再派发合成 click，
 *       游离节点的事件到不了 document，页面级捕获钩子永远收不到——这正是
 *       “提示导出成功却没有任何文件”的根因；</li>
 *   <li>原生 {@code DownloadListener} 若还看到 {@code blob:} 下载，就反向调用
 *       {@code MMSave.rescueBlob()} 请页面写盘，不再静默丢弃。</li>
 * </ol>
 * 落盘统一走 {@link BbBridge} 的分块接口（每块 240KB，避免超大 base64 压爆内存）：
 * Android 10+ 经 MediaStore 写入 {@code Download/MinewaysMobile}（无需存储权限、文件管理器可见），
 * Android 8/9 直写公共下载目录，无权限时退回应用私有 exports 目录，保证文件不会凭空消失。
 * <p>
 * 内置插件：页面加载完成后注入脚本，按 Blockbench 官方登记流程
 * {@code new Plugin().loadFromURL(url, false)} 装载内置插件（清单见 {@code loadBundledPlugins}
 * 里的 {@code ids} 数组：官方插件索引中 Minecraft 建模相关的高热度插件 +
 * 随 App 打包的本地增强插件（Mineways 保存助手、Full Physics Ragdoll、3D Pen）；
 * 该 API 会先登记占位实例，
 * 插件源里的 {@code Plugin.register(id)} 才能匹配）。联网时优先官方 CDN，无网时用打包进 assets
 * 的本地副本；拉取失败还会由 loadFromURL 自动回退到 IndexedDB 源码缓存。依赖 THREE 的插件在无 GL 时跳过。
 * <p>
 * 商店源：注入脚本会<b>中和 CDN 镜像</b>（{@code cdn_mirror}）。镜像 {@code blckbn.ch} 的 CORS 只放行
 * {@code https://web.blockbench.net}，而离线版页面 origin 是 {@code appassets.androidplatform.net}，
 * 在离线版里镜像永远取不到数据；偏偏内核在“索引拉取失败且 navigator.onLine 为真”时会自动开启镜像
 * 并持久化（需重启生效），一旦触发市场会永久消失。因此每次打开都会把 {@code api_path} 校正回 jsDelivr、
 * 把 {@code cdn_mirror} 持久化为 false，并在本次索引确已失败时补拉一次，保证市场入口可用。
 * <p>
 * 这些插件由本加载器<b>独占</b>负责：装载成功后会把它们从内核持久化的“已安装”列表
 * （{@code StateMemory.installed_plugins}）中摘除，否则内核启动时的 {@code H4()} 会再装一遍，
 * 同一插件被执行两次（onload/补丁跑两遍）会破坏内核、导致无法进入建模界面。
 * <p>
 * 应急开关：在应用导出目录放一个 {@code bb_plugins.json}（每次打开页面重新读取，无需重装）——
 * {@code {"enabled":false}} 全部不装载、{@code {"disabled":["插件id",…]}} 停用若干、
 * {@code {"only":["插件id",…]}} 只装列出的。每次装载的逐插件结果会写到
 * {@code bb_plugin_report.txt}（同目录），便于排查。
 * <p>
 * <b>注意：{@code assets/blockbench/} 下有多处针对本应用的「源码级」改动</b>——升级内置 Blockbench
 * 若整目录覆盖会静默丢失，重跑 {@code neteasemc/tools/patch_offline_blockbench.ps1} 即可恢复
 * （脚本幂等、自动备份、并用 node 做语法校验）：
 * <ol>
 *   <li>{@code dist/bundle.js} · 补丁 A：商店列表填充条件去掉 {@code navigator.onLine}
 *       （离线 WebView 会把它误报为 false，索引取到了列表仍被丢弃、市场入口消失）；</li>
 *   <li>{@code dist/bundle.js} · 补丁 B：导出 provider 的三处下载调用与 FileSaver 的锚点点击
 *       都优先走 Android 文件桥（{@code window.MMSaveNative}），失败才回退浏览器下载
 *       —— 这是「提示导出成功却无文件」在内核层的根治；</li>
 *   <li>{@code index.html} · 补丁 C：以 {@code <script defer>} 直接引入自研插件
 *       {@code plugins/mineways_saver/mineways_saver.js}（内置保存助手，不依赖注入脚本即生效）。</li>
 * </ol>
 */
public class BlockbenchActivity extends AppCompatActivity {

    /** Intent 参数：模式（online / offline）。 */
    public static final String EXTRA_MODE = "bb_mode";
    public static final String MODE_ONLINE = "online";
    public static final String MODE_OFFLINE = "offline";

    /** Intent 参数：本次打开只为抓取当前预设（关于页 → 设置分享 → Blockbench）。 */
    public static final String EXTRA_SHARE_CAPTURE = "bb_share_capture";

    private static final String LOG_TAG = "Blockbench";
    private static final String ASSET_BASE_URL =
            "https://appassets.androidplatform.net/assets/blockbench/index.html";
    private static final String ONLINE_URL = "https://web.blockbench.net/";

    /** 系统“下载”目录下的子目录名：导出的模型都落在这里，文件管理器可见。 */
    private static final String PUBLIC_FOLDER = "MinewaysMobile";

    private WebView webView;
    private ProgressBar progressBar;
    private TextView statusView;
    private File exportDir;
    private ValueCallback<Uri[]> filePathCallback;
    private WebViewAssetLoader assetLoader;

    /** 本次是否处于「抓取预设」模式；抓完直接回到分享页。 */
    private boolean shareCapture;
    /** 预设只抓一次，防止 onPageFinished 多次回调重复回传。 */
    private boolean captureSent;
    /** 导入的预设已回灌，避免重载后再次回灌造成死循环。 */
    private boolean presetApplied;

    /** 保存结果的状态条浮在网页上，看 8 秒就自己收回去，不长期挡页面。 */
    private final Runnable hideStatus = () -> {
        if (statusView != null) statusView.setVisibility(View.GONE);
    };

    /** 关掉弹窗后系统栏会自己回来，这里重新按独占全屏收掉（返回手势仍然可用，只是栏藏起来）。 */
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            EditorImmersive.hideBars(this);
        }
    }

    /** 分块保存会话：页面按块 append，最后一次 finish 发布到下载目录。 */
    private final Map<String, SaveSession> saveSessions = new ConcurrentHashMap<>();

    // ---------- MinewaysFS 2.0：系统级文件互通（SAF / MediaStore / 系统分享）----------
    // 全部走 Android 系统能力，不依赖任何后端。JS 侧用 MinewaysFS.pickFile / saveAs /
    // shareFile / pickImage 调用；每次操作带一个自增 token，结果回灌到页面全局回调。

    /** 待处理的系统文件选择：token -> 操作类型（import / save_as / image）。 */
    private final Map<Integer, PendingFsOp> fsOps = new ConcurrentHashMap<>();
    private int fsOpSeq = 0;

    private static final class PendingFsOp {
        final int token;
        final String kind;
        final String relPath;       // save_as 的源文件（exports 相对路径）
        final String suggestedName;

        PendingFsOp(int token, String kind, String relPath, String suggestedName) {
            this.token = token;
            this.kind = kind;
            this.relPath = relPath;
            this.suggestedName = suggestedName;
        }
    }

    /**
     * SAF 通用打开/另存/选图共用同一个 launcher。结果按 token 分流回 JS。
     * ACTION_OPEN_DOCUMENT 授予临时读权限；ACTION_CREATE_DOCUMENT 授予临时写权限，
     * 两者都不需要任何存储权限（Android 4.4+），也不依赖文件管理器是否支持 SAF。
     */
    private final ActivityResultLauncher<Intent> fsLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                Intent data = result.getData();
                if (data == null || data.getExtras() == null) return;
                int token = data.getIntExtra(EXTRA_FS_TOKEN, -1);
                PendingFsOp op = fsOps.remove(token);
                if (op == null) return;
                boolean ok = result.getResultCode() == Activity.RESULT_OK;
                Uri uri = ok ? data.getData() : null;
                String outcome;
                try {
                    if (!ok || uri == null) {
                        outcome = "ERR:cancelled";
                    } else if ("save_as".equals(op.kind)) {
                        outcome = writeToUri(uri, fsResolve(exportDir, op.relPath));
                    } else {
                        // import / image：复制到 exports 下的固定子目录，返回相对路径
                        String folder = "image".equals(op.kind) ? "textures" : "imports";
                        String name = sanitize(displayNameOf(uri, op.suggestedName));
                        File target = fsUnique(new File(exportDir, folder), name);
                        copyUriToFile(uri, target);
                        outcome = folder + "/" + target.getName();
                    }
                } catch (Throwable t) {
                    outcome = "ERR:" + t.getMessage();
                }
                dispatchFsResult(token, outcome);
            });

    public static final String EXTRA_FS_TOKEN = "bb_fs_token";

    /** 把一次 FS 操作结果推回页面：回调全局 __mwFsDone(token, value)。 */
    private void dispatchFsResult(int token, String value) {
        if (webView == null) return;
        try {
            String js = "(function(){try{if(typeof window.__mwFsDone==='function')"
                    + "window.__mwFsDone(" + token + "," + JSONObject.quote(value) + ");}"
                    + "catch(e){console.warn('[MW]FS result',e);}})()";
            webView.evaluateJavascript(js, null);
        } catch (Throwable t) {
            Log.w(LOG_TAG, "dispatch FS result failed", t);
        }
    }

    /**
     * bbmodel 外部打开的专用路径：原生读 Uri 内容 → 直接调内核 {@code Codecs.project.load}。
     *
     * <p>不再走 {@code WebOpenBridge.tryAutoTrigger} 那套「遍历 input[type=file] 按 accept 猜」
     * 的老办法 —— 内核的导入输入框 accept 不一定带 bbmodel，猜不中就静默失败。
     * 这里把内容 base64 注进页面，用 Blob + FileReader 还原成 JSON 对象再 load，
     * 完全复用内核加载链路（格式 / 贴图 / 大纲器 / 撤销栈 / 导出参数都照原样恢复）。
     *
     * @return true 表示这笔 pending 已由专用路径消费掉，调用方不要再走 tryAutoTrigger
     */
    private boolean openPendingModelDirect(WebView view) {
        Uri uri = com.mineways.open.WebOpenBridge.pendingUri();
        String ext = com.mineways.open.WebOpenBridge.pendingExt();
        if (uri == null || !"bbmodel".equals(ext)) {
            return false;
        }
        try {
            byte[] bytes = readAllUri(uri, 8L * 1024 * 1024);
            final String b64 = Base64.encodeToString(bytes, Base64.NO_WRAP);
            final String name = com.mineways.open.WebOpenBridge.pendingName();
            com.mineways.open.WebOpenBridge.clear();     // 已消费，别再让文件选择器拿到
            String js = "(function(){"
                    + "try{"
                    + "var b64='" + b64 + "';"
                    + "var bin=atob(b64),u=new Uint8Array(bin.length);"
                    + "for(var i=0;i<bin.length;i++)u[i]=bin.charCodeAt(i);"
                    + "var txt=new TextDecoder('utf-8').decode(u);"
                    + "var data=JSON.parse(txt);"
                    + "if(!data||!data.meta)throw new Error('不是有效的 bbmodel');"
                    + "var path='imports/'+(" + com.mineways.open.WebOpenBridge.safeJs(name == null ? "model" : name) + ").replace(/[^A-Za-z0-9_.\\-]/g,'_')+'.bbmodel';"
                    + "Codecs.project.load(data,{path:path});"
                    + "try{if(window.Project)Project.name=" + com.mineways.open.WebOpenBridge.safeJs(name == null ? "model" : name) + ";}catch(e){}"
                    + "Blockbench.showQuickMessage('已打开 '+(" + com.mineways.open.WebOpenBridge.safeJs(name == null ? "模型" : name) + "),'success');"
                    + "}catch(e){console.error('[MW] bbmodel load fail',e);"
                    + "try{Blockbench.showQuickMessage('模型打开失败：'+e.message,'error');}catch(e2){}}"
                    + "})();";
            view.evaluateJavascript(js, null);
            return true;
        } catch (Throwable t) {
            Log.w(LOG_TAG, "open bbmodel direct failed", t);
            return false;     // 回退到老的文件选择器路径
        }
    }

    /** 从 ContentResolver 读全部字节，超过 maxBytes 直接拒绝（防超大文件把 JS 桥撑爆）。 */
    private byte[] readAllUri(Uri uri, long maxBytes) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream(64 * 1024);
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("无法读取所选文件");
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) {
                if (bos.size() + n > maxBytes) {
                    throw new IOException("模型太大（超过 8MB），请在文件管理器里打开");
                }
                bos.write(buf, 0, n);
            }
        }
        return bos.toByteArray();
    }

    /** 从 ContentResolver 读 Uri 内容（SAF 文档 / MediaStore 图片通用）。 */
    private void copyUriToFile(Uri uri, File target) throws IOException {
        File parent = target.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("无法创建目录");
        }
        try (InputStream in = getContentResolver().openInputStream(uri);
             OutputStream os = new BufferedOutputStream(new FileOutputStream(target), 64 * 1024)) {
            if (in == null) throw new IOException("无法读取所选文件");
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
        }
    }

    /** 把 exports 源文件写到用户经 SAF 选中的目标 Uri（另存为）。 */
    private String writeToUri(Uri uri, File src) throws IOException {
        try (InputStream in = new java.io.FileInputStream(src);
             OutputStream os = getContentResolver().openOutputStream(uri)) {
            if (os == null) throw new IOException("无法写入目标文件");
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
        }
        return "OK";
    }

    /** 从 Uri 读取显示名（Openable.Columns.DISPLAY_NAME），失败时用建议名。 */
    private String displayNameOf(Uri uri, String fallback) {
        String name = null;
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) name = c.getString(idx);
            }
        } catch (Throwable ignored) {
        }
        return (name != null && !name.isEmpty()) ? name
                : (fallback != null && !fallback.isEmpty() ? fallback : "imported.bin");
    }

    /** 文件选择结果（由 onShowFileChooser 发起的系统文件选择器返回）。 */
    private final ActivityResultLauncher<Intent> fileChooserLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (filePathCallback == null) return;
                        Uri[] uris = null;
                        if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                            if (result.getData().getClipData() != null) {
                                int n = result.getData().getClipData().getItemCount();
                                uris = new Uri[n];
                                for (int i = 0; i < n; i++) {
                                    uris[i] = result.getData().getClipData().getItemAt(i).getUri();
                                }
                            } else if (result.getData().getData() != null) {
                                uris = new Uri[]{result.getData().getData()};
                            }
                        }
                        filePathCallback.onReceiveValue(uris);
                        filePathCallback = null;
                    });

    /**
     * Android 8/9（API ≤ 28）把导出写进公共「下载」目录需要存储权限；
     * Android 10+ 走 MediaStore 完全不需要，所以这里仅对老系统发起申请。
     * 用户拒绝也不影响功能：文件会退回应用私有导出目录，绝不丢。
     */
    private final ActivityResultLauncher<String> legacyStoragePermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted && statusView != null) {
                    Toast.makeText(this, R.string.bb_storage_permission_hint,
                            Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_blockbench);

        String mode = getIntent().getStringExtra(EXTRA_MODE);
        boolean online = MODE_ONLINE.equals(mode);
        shareCapture = getIntent().getBooleanExtra(EXTRA_SHARE_CAPTURE, false);

        webView = findViewById(R.id.bb_webview);
        android.net.Uri openUri = com.mineways.open.OpenInbox.take(this);
        if (openUri != null) {
            com.mineways.open.WebOpenBridge.setPending(openUri,
                    com.mineways.open.OpenInbox.nameOf(this, openUri),
                    com.mineways.open.OpenInbox.mimeOf(this, openUri));
        }
        progressBar = findViewById(R.id.bb_progress);
        statusView = findViewById(R.id.bb_status);

        exportDir = new File(getExternalFilesDir(null), "exports");
        if (!exportDir.exists()) exportDir.mkdirs();

        // 离线模式用它拦截 https://appassets.androidplatform.net/assets/… 请求并返回 assets 内容；
        // 在线模式对非该域名的请求返回 null，由系统正常联网加载。
        assetLoader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        // 没有标题栏了：网页独占整块屏幕，退出只走系统返回手势/返回键。
        // 但「有未保存改动先问一句」这条保护留着 —— 手势返回照样回主界面，只是别把作品悄悄丢掉。
        EditorImmersive.hideBars(this);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                exitWithUnsavedGuard();
            }
        });

        setupWebView(online);
        requestLegacyStorageIfNeeded();

        // 每次进入离线版都提示一次：本页为「123 离线改版」，已适配兼容插件
        if (!online) showOfflineNotice();
    }

    /** Android 8/9 上按需申请写公共「下载」目录的权限（Android 10+ 无需权限，直接跳过）。 */
    private void requestLegacyStorageIfNeeded() {
        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) return;
        try {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                legacyStoragePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            }
        } catch (Throwable t) {
            Log.w(LOG_TAG, "request legacy storage failed", t);
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView(boolean online) {
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        // 解锁插件所需能力：允许本地文件/URI 访问、任意来源混合内容、图片缩放，
        // 使离线插件可读取内部存储、加载 file:// / content:// / blob: 资源。
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setAllowFileAccessFromFileURLs(true);
        s.setAllowUniversalAccessFromFileURLs(true);
        s.setLoadsImagesAutomatically(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setSupportMultipleWindows(true);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        // ── 视口与缩放：必须让 Blockbench 认为自己在手机上 ──────────────────
        // 内核的移动端判定是 `(innerWidth <= 960 || innerHeight <= 500) && 'ontouchend' in document`
        // （bundle.js 里的 isMobile）。以前开着 LoadWithOverviewMode，整页按内容宽度缩放，
        // innerWidth 被算成桌面尺寸 → 内核不给 body 加 is_mobile → 桌面三栏硬塞进手机屏，
        // 按钮小到点不中。这里只保留 useWideViewPort（让 index.html 的
        // `width=device-width` 生效），overview 一律关掉，页面 1:1 CSS 像素。
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(false);
        // WebView 默认会把双指当成「页面缩放」吃掉，3D 视口永远收不到第二个触点 ——
        // 内核 OrbitControls 的 DOLLY（双指捏合缩放）就永远不触发。全部关掉，
        // 手势直接落到 canvas 上交给内核自己处理。
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        // 系统字体缩放会把工具栏文字改大、撑破已经算好的高度
        s.setTextZoom(100);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        // 网页不校验 Origin，避免 WebViewAssetLoader 的 https 虚拟源被同源策略误伤
        s.setAllowUniversalAccessFromFileURLs(true);

        // 文件 Bridge（JavascriptInterface）：把页面导出 / 插件读写的文件内容传回并保存，
        // 并为页面提供从内部存储读写文件、目录、插件的能力，突破浏览器 Blob 限制。
        webView.addJavascriptInterface(new BbBridge(), "BBAndroid");
        // 设置分享：抓取 / 回灌 localStorage 预设（只在分享流程里被调用）
        webView.addJavascriptInterface(new ShareBridge(), "MWPreset");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view,
                                                              WebResourceRequest request) {
                WebResourceResponse response = assetLoader.shouldInterceptRequest(request.getUrl());
                if (response != null) {
                    // 在线版页面（web.blockbench.net）也会跨域取内置插件与离线资源，
                    // 而 WebViewAssetLoader 默认不带 CORS 头，会被浏览器直接拦掉。
                    // 这里统一放行，让内置插件（含保存助手）在在线版同样能加载。
                    Map<String, String> headers = new HashMap<>();
                    headers.put("Access-Control-Allow-Origin", "*");
                    response.setResponseHeaders(headers);
                }
                return response;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                try { com.mineways.plugin.PluginInjector.applyTo(view.getContext(), view, null, "web:blockbench"); } catch (Throwable ignored) {}
                super.onPageFinished(view, url);
                if (com.mineways.open.WebOpenBridge.hasPending()) {
                    // bbmodel 走专用通道：原生把 Uri 读进来直接调内核 load，
                    // 不再靠 tryAutoTrigger 遍历页面猜 input[type=file]（猜错就静默失败）。
                    if (!openPendingModelDirect(view)) {
                        view.postDelayed(() -> com.mineways.open.WebOpenBridge.tryAutoTrigger(view), 800);
                    }
                }
                injectExportHook();
                injectTouchLayer();
                injectPluginManager();
                injectPerfBatch(view);
                injectLibrary(view);
                injectTabs(view);
                injectGlLossGuard();
                forceChineseOnce(view, url);
                injectPersist();
                // 建模页是包内的桌面版网页，云端可以给它重排版面（CSS）或补交互（JS）
                AdaptInject.apply(BlockbenchActivity.this, view, url);
                if (shareCapture) {
                    if (captureSent) return;
                    captureSent = true;
                    // 稍等一下，确保内核已把设置写进 localStorage
                    view.postDelayed(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        try {
                            view.evaluateJavascript(com.mineways.share.PresetBridge.captureScript(), null);
                        } catch (Throwable t) {
                            Log.w(LOG_TAG, "capture share preset failed", t);
                        }
                    }, 500);
                } else if (!presetApplied) {
                    applyPendingPreset(view);
                }
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            /**
             * WebView 默认吞掉 JS 的 alert()，页面里「能力说明」这类纯文本提示会点了没反应。
             * 这里接管为原生对话框，整站（内置 bb / 在线 bb / 插件）的 alert 都能正常显示。
             */
            @Override
            public boolean onJsAlert(WebView view, String url, String message,
                                     final android.webkit.JsResult result) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        result.cancel();
                        return;
                    }
                    try {
                        new MaterialAlertDialogBuilder(BlockbenchActivity.this)
                                .setTitle("提示")
                                .setMessage(message)
                                .setPositiveButton(android.R.string.ok, (d, w) -> result.confirm())
                                .setOnCancelListener(d -> result.cancel())
                                .show();
                    } catch (Throwable t) {
                        result.cancel();
                    }
                });
                return true;
            }

            @Override
            public boolean onJsConfirm(WebView view, String url, String message,
                                       final android.webkit.JsResult result) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        result.cancel();
                        return;
                    }
                    try {
                        new MaterialAlertDialogBuilder(BlockbenchActivity.this)
                                .setTitle("确认")
                                .setMessage(message)
                                .setPositiveButton(android.R.string.ok, (d, w) -> result.confirm())
                                .setNegativeButton(android.R.string.cancel, (d, w) -> result.cancel())
                                .setOnCancelListener(d -> result.cancel())
                                .show();
                    } catch (Throwable t) {
                        result.cancel();
                    }
                });
                return true;
            }

            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (newProgress < 100) {
                    progressBar.setVisibility(View.VISIBLE);
                } else {
                    progressBar.setVisibility(View.GONE);
                }
            }

            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> filePath,
                                             WebChromeClient.FileChooserParams fileChooserParams) {
                if (com.mineways.open.WebOpenBridge.consume(
                        fileChooserParams == null ? null : fileChooserParams.getAcceptTypes(), filePath)) {
                    return true;
                }
                if (filePathCallback != null) {
                    filePathCallback.onReceiveValue(null);
                    filePathCallback = null;
                }
                filePathCallback = filePath;
                Intent chooser = null;
                try {
                    chooser = fileChooserParams.createIntent();
                } catch (Throwable ignored) {
                }
                if (chooser == null) {
                    chooser = new Intent(Intent.ACTION_GET_CONTENT);
                    chooser.setType("*/*");
                    chooser.addCategory(Intent.CATEGORY_OPENABLE);
                }
                try {
                    fileChooserLauncher.launch(Intent.createChooser(chooser, "选择模型 / 纹理文件"));
                } catch (Throwable t) {
                    filePathCallback.onReceiveValue(null);
                    filePathCallback = null;
                    return false;
                }
                return true;
            }
        });

        webView.setDownloadListener((url, userAgent, contentDisposition, mimetype, contentLength) -> {
            if (url != null && url.startsWith("blob:")) {
                // 正常情况已被保存助手（mineways_saver）在工作流最前端拦下，不会走到原生；
                // 一旦走到这里说明页面侧接管失败，反向请它把该 blob 写盘，避免静默丢文件。
                rescueBlobDownload(url);
                return;
            }
            Toast.makeText(this, R.string.bb_download_unsupported, Toast.LENGTH_LONG).show();
        });

        // 保持屏幕常亮，避免建模过程中熄屏
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        if (online) {
            webView.loadUrl(ONLINE_URL);
        } else {
            webView.loadUrl(ASSET_BASE_URL);
        }
    }

    /**
     * 导入预设的回灌：把待应用槽里的 localStorage 快照写回页面，然后重载一次让内核重新读设置。
     * 只做一次（{@link #presetApplied} 守卫），重载后的 onPageFinished 不会再触发。
     */
    private void applyPendingPreset(WebView view) {
        try {
            String body = com.mineways.share.PresetBridge.takePending(
                    this, com.mineways.share.PresetBridge.BLOCKBENCH);
            if (body == null) return;
            presetApplied = true;
            view.evaluateJavascript(com.mineways.share.PresetBridge.applyScript(body), value -> {
                try {
                    view.reload();
                } catch (Throwable ignored) {
                }
            });
        } catch (Throwable t) {
            Log.w(LOG_TAG, "apply share preset failed", t);
        }
    }

    /** 设置分享桥：抓取完成后带着预设回到分享页。 */
    private final class ShareBridge {
        @JavascriptInterface
        public void deliver(final String json) {
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                Intent it = new Intent(BlockbenchActivity.this, com.mineways.share.ShareActivity.class);
                it.putExtra(com.mineways.share.ShareActivity.EXTRA_MODE,
                        com.mineways.share.ShareActivity.MODE_EXPORT);
                it.putExtra(com.mineways.share.ShareActivity.EXTRA_PRESET_ID,
                        com.mineways.share.PresetBridge.BLOCKBENCH);
                it.putExtra(com.mineways.share.ShareActivity.EXTRA_PRESET_BODY,
                        json == null ? "{}" : json);
                it.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(it);
                com.mineways.ui.MwSharedView.finish(BlockbenchActivity.this);
            });
        }
    }

    /**
     * 兜底通道：页面里有 blob: 下载逃过了 JS 接管（例如插件直接调用 FileSaver），
     * 就反向调用保存助手的 {@code MMSave.rescueBlob(url)}，把内容取回并写入下载目录。
     */
    private void rescueBlobDownload(String url) {
        try {
            String js = "(function(){try{var m=window.MMSave;"
                    + "if(!m||typeof m.rescueBlob!=='function')return 'no-hook';"
                    + "return m.rescueBlob(" + JSONObject.quote(url) + ")?'ok':'no-blob';"
                    + "}catch(e){return 'err';}})()";
            webView.evaluateJavascript(js, value -> {
                if (value == null) return;
                if (value.contains("no-hook") || value.contains("no-blob")) {
                    Toast.makeText(this, R.string.bb_save_helper_missing, Toast.LENGTH_LONG).show();
                }
            });
        } catch (Throwable t) {
            Log.w(LOG_TAG, "rescue blob download failed", t);
        }
    }

    /**
     * 注入脚本，五件事：
     * <ol>
     *   <li>引入自研保存助手 {@code mineways_saver}（经典 script 标签，不受 CORS 限制，在线版也能装上）；</li>
     *   <li>中和 CDN 镜像，保证商店索引与市场入口可用；</li>
     *   <li>兜底拦截 <a href="#">blob:</a> 下载链接并写盘（正常路径已被保存助手接管）；</li>
     *   <li>暴露 AndroidFS 文件桥，供插件/页面读写应用 exports 目录；</li>
     *   <li>按官方登记流程加载内置插件（联网优先官方 CDN，无网用本地副本 + IndexedDB 缓存）。</li>
     * </ol>
     * 脚本在每次页面加载完成（onPageFinished）后执行，保证 SPA 重载后仍生效。
     */
    @SuppressLint("SetJavaScriptEnabled")
    private void injectExportHook() {
        try {
            String js =
                    "(function(){" +
                    "if(window.__bbExportLoaded)return;window.__bbExportLoaded=true;" +
                    "var bridge=window.BBAndroid;if(!bridge)return;" +
                    // 保存助手（自研插件）必须最先到位：用经典 <script> 标签引入，
                    // 经典脚本不受 CORS 限制，在线版页面里也能装上；插件源内部有二次求值保护，
                    // 稍后加载器按官方流程再装载一次（那次才真正登记插件），不会重复挂钩子。
                    "function ensureSaver(){" +
                    "  try{" +
                    "    if(window.__mmSaverLoaded)return;" +
                    "    if(document.getElementById('mineways-saver-script'))return;" +
                    "    var s=document.createElement('script');" +
                    "    s.id='mineways-saver-script';" +
                    "    s.src='https://appassets.androidplatform.net/assets/blockbench/plugins/mineways_saver/mineways_saver.js';" +
                    "    s.onerror=function(){console.warn('[BB]保存助手脚本注入失败');};" +
                    "    (document.head||document.documentElement).appendChild(s);" +
                    "  }catch(e){}" +
                    "}" +
                    "ensureSaver();" +
                    // ---- 中和“CDN 镜像”，保证离线版的商店源始终可用 ----
                    // 镜像 blckbn.ch 的 CORS 只放行 https://web.blockbench.net，而离线版页面的 origin 是
                    // https://appassets.androidplatform.net → 镜像在离线版里永远取不到数据。偏偏内核在
                    // “商店索引拉取失败且 navigator.onLine 为真”时会自动开启镜像并持久化（ta.cdn_mirror.set(true)，
                    // 需重启生效），一旦触发市场就会永久消失（正好抵消“强开市场”）。因此这里：
                    //   ① 立刻把内存中的 api_path/path 校正回 jsDelivr；
                    //   ② 改写 localStorage 的 settings，让每次打开都走 jsDelivr；
                    //   ③ 若本次索引确已失败（loading_promise 已结束且 St.json 仍为空），补拉一次，
                    //      使误开镜像后第一次打开也能看到市场（此时内核已不会再填充，不会产生重复实例）。
                    "function neutralizeStoreSource(){" +
                    "  var JSD='https://cdn.jsdelivr.net/gh/JannisX11/blockbench-plugins/plugins';" +
                    "  var P=window.Plugins;" +
                    "  try{if(P&&P.api_path&&P.api_path.indexOf('blckbn.ch')>=0){P.api_path=JSD;P.path=JSD+'/';}}catch(e){}" +
                    "  try{" +
                    "    var raw=localStorage.getItem('settings'),o=raw?JSON.parse(raw):{};" +
                    "    if(!o||typeof o!=='object')o={};" +
                    "    if(!o.cdn_mirror||o.cdn_mirror.value!==false){" +
                    "      o.cdn_mirror={value:false};localStorage.setItem('settings',JSON.stringify(o));" +
                    "    }" +
                    "  }catch(e){}" +
                    "  try{" +
                    "    var C=window.Plugin;" +
                    "    if(!P||!C||P.loading_promise||P.json instanceof Object)return;" +
                    "    var x=new XMLHttpRequest();" +
                    "    x.open('GET',P.api_path+'.json',true);x.timeout=8000;" +
                    "    x.onreadystatechange=function(){" +
                    "      if(x.readyState!==4||!(x.status>=200&&x.status<400))return;" +
                    "      try{" +
                    "        var d=JSON.parse(x.responseText);" +
                    "        if(!(d instanceof Object))return;" +
                    "        P.json=d;" +
                    "        for(var id in d){" +
                    "          try{if(!P.all.some(function(q){return q&&q.id===id;}))new C(id,d[id]);}catch(e){}" +
                    "        }" +
                    "        if(typeof P.sort==='function')P.sort();" +
                    "        console.log('[BB]商店索引已由 jsDelivr 补拉，市场入口可用');" +
                    "      }catch(e){}" +
                    "    };" +
                    "    x.send();" +
                    "  }catch(e){}" +
                    "}" +
                    "neutralizeStoreSource();" +
                    // ---- 统一导出 hooks：拦截 <a download> 与 blob URL ----
                    "function doDownload(href,name){fetch(href).then(function(r){return r.blob();}).then(function(blob){" +
                    "  blob.arrayBuffer().then(function(buf){" +
                    "    var u=new Uint8Array(buf),CH=8192,bin='';" +
                    "    for(var i=0;i<u.length;i+=CH){" +
                    "      bin+=String.fromCharCode.apply(null,u.subarray(i,i+CH));" +
                    "    }" +
                    "    var b64=btoa(bin);" +
                    "    try{bridge.onExport(name,b64,'');}catch(err){console.log(err);}" +
                    "  });" +
                    "}).catch(function(){});}" +
                    "document.addEventListener('click',function(e){" +
                    "  var a=e.target.closest?e.target.closest('a'):null;if(!a)return;" +
                    "  var href=a.href||'';" +
                    "  if(href.indexOf('blob:')===0 && a.hasAttribute('download')){" +
                    "    e.preventDefault();e.stopPropagation();" +
                    "    var raw=a.getAttribute('download')||'model';var name=raw;" +
                    "    try{name=decodeURIComponent(raw);}catch(x){}" +
                    "    doDownload(href,name);return;" +
                    "  }" +
                    "},true);" +
                    // ---- 原生文件桥：网页版插件拿不到的本地存储能力 ----
                    // 商店安装的插件和内置插件共用这一份门面。MinewaysFS 是主名字（语义清晰，
                    // 插件作者一眼知道是宿主提供的），AndroidFS 保留旧别名兼容已发的插件。
                    // 用 defineProperty 锁死，避免被页面脚本覆盖。
                    "if(!window.MinewaysFS){" +
                    "  var FS={" +
                    "    root:function(){return bridge.rootPath();}," +
                    "    writeFile:function(p,b64){return bridge.writeFile(p,b64);}," +
                    "    readFile:function(p){return bridge.readFile(p);}," +
                    "    listFiles:function(p){return bridge.listFiles(p||'');}," +
                    "    exists:function(p){return !!bridge.exists(p);}," +
                    "    mkdir:function(p){return bridge.mkdir(p);}," +
                    "    remove:function(p){return bridge.delete(p);}," +
                    "    rename:function(a,b){return bridge.rename(a,b);}," +
                    // UTF-8 文本便捷方法：内部用 TextEncoder/TextDecoder 转 base64，
                    // 插件不必自己处理中文编码（btoa 直接吃中文会抛异常）。
                    "    writeText:function(p,text){" +
                    "      var b=new TextEncoder().encode(String(text)),bin='',CH=8192;" +
                    "      for(var i=0;i<b.length;i+=CH){bin+=String.fromCharCode.apply(null,b.subarray(i,i+CH));}" +
                    "      return FS.writeFile(p,btoa(bin));" +
                    "    }," +
                    "    readText:function(p){" +
                    "      var b64=FS.readFile(p);" +
                    "      if(typeof b64!=='string'||b64.indexOf('ERR:')===0)return null;" +
                    "      try{" +
                    "        var bin=atob(b64),u=new Uint8Array(bin.length);" +
                    "        for(var i=0;i<bin.length;i++)u[i]=bin.charCodeAt(i);" +
                    "        return new TextDecoder('utf-8').decode(u);" +
                    "      }catch(e){return null;}" +
                    "    }," +
                    "    writeJSON:function(p,o){return FS.writeText(p,JSON.stringify(o,null,2));}," +
                    "    readJSON:function(p){var t=FS.readText(p);if(t==null)return null;try{return JSON.parse(t);}catch(e){return null;}}," +
                    "    clearCache:function(){bridge.clearPluginCache();}," +
                    // ---- 2.0：系统级文件互通（异步，返回 Promise<String>）----
                    // 网页版插件完全没有这些能力：随便从手机里挑文件当模型/贴图，另存到任意位置，
                    // 或甩进系统分享面板。全部由 Android SAF / MediaStore 提供，不需要后端。
                    "    _pending:{}," +
                    "    _call:function(fn,args){" +
                    "      var self=this;return new Promise(function(resolve){" +
                    "        var t=bridge[fn].apply(bridge,args);" +
                    "        self._pending[t]=resolve;" +
                    "      });" +
                    "    }," +
                    "    pickFile:function(){return FS._call('pickFile',[]);}," +
                    "    pickImage:function(){return FS._call('pickImage',[]);}," +
                    "    saveAs:function(p,name){return FS._call('saveAs',[p,name||'model']);}," +
                    "    shareFile:function(p){return FS._call('shareFile',[p]);}" +
                    "  };" +
                    // 原生结果回灌：__mwFsDone(token, value)
                    "  window.__mwFsDone=function(t,v){" +
                    "    var r=FS._pending[t];if(!r)return;delete FS._pending[t];" +
                    "    try{r(v);}catch(e){}" +
                    "  };" +
                    "  Object.defineProperty(window,'MinewaysFS',{value:FS,writable:false,configurable:false});" +
                    "  if(!window.AndroidFS)Object.defineProperty(window,'AndroidFS',{value:FS,writable:false,configurable:false});" +
                    "  console.log('[BB]本地存储桥 MinewaysFS 已就绪（商店插件可直接用）');" +
                    "}" +
                    // API 说明落盘：商店插件作者/用户看得到，网页版没有这套能力。
                    "try{" +
                    "  var doc='MinewaysFS - 本地存储 API\\n'+" +
                    "    '网页版插件做不到，内置版/商店插件都可用\\n\\n'+" +
                    "    'root()                  导出目录绝对路径\\n'+" +
                    "    'writeFile(p, b64)      写文件(相对路径,base64)\\n'+" +
                    "    'readFile(p)            读文件 -> base64 / ERR:not-found\\n'+" +
                    "    'writeText(p, s)        写 UTF-8 文本(中文安全)\\n'+" +
                    "    'readText(p)            读 UTF-8 文本 -> string / null\\n'+" +
                    "    'writeJSON(p, o)        写格式化 JSON\\n'+" +
                    "    'readJSON(p)            读 JSON -> object / null\\n'+" +
                    "    'listFiles(sub)         列目录 -> [{name,dir,size}]\\n'+" +
                    "    'exists(p)              是否存在\\n'+" +
                    "    'mkdir(p)               建目录(含父级)\\n'+" +
                    "    'remove(p)              删文件/空目录\\n'+" +
                    "    'rename(a,b)            重命名\\n'+" +
                    "    'clearCache()           清插件源码缓存\\n\\n'+" +
                    "    '--- 2.0 系统级互通（异步，返回 Promise）---\\n'+" +
                    "    'await pickFile()       从手机任意位置导入文件 -> exports/imports/xxx\\n'+" +
                    "    'await pickImage()      从相册选图 -> exports/textures/xxx\\n'+" +
                    "    'await saveAs(p,name)   另存为到用户指定位置(SAF)\\n'+" +
                    "    'await shareFile(p)     系统分享面板发送文件\\n\\n'+" +
                    "    '别名 window.AndroidFS 与 MinewaysFS 是同一个对象。\\n';" +
                    "  var u=new TextEncoder().encode(doc),bin='';" +
                    "  for(var j=0;j<u.length;j+=8192){bin+=String.fromCharCode.apply(null,u.subarray(j,j+8192));}" +
                    "  bridge.writeFile('MinewaysFS_API.txt',btoa(bin));" +
                    "}catch(e){}" +
                    // ---- 自动内置 Blockbench 官方/实用插件 ----
                    // 必须走官方登记流程 new Plugin().loadFromURL(url,false)，不能 fetch 源码后自行 eval：
                    // loadFromURL 会先 this.id=pathToName(url) 并 St.registered[this.id]=this 登记占位实例，
                    // 插件源里的 Plugin.register(id) 才能取到该实例（否则弹 load_plugin_failed）。
                    // 传 false：跳过确认框，且不触发插件的 oninstall（避免弹出 N 个欢迎框）。
                    // 另外 loadFromURL 内部在拉取失败时会自动回退 IndexedDB 源码缓存（plugin_sources）。
                    // 注意：url 的文件名必须等于插件注册 ID（本项目内置插件已逐一核对一致）。
                    "function loadBundledPlugins(){" +
                    "  if(window.__bbPluginsLoaded)return;window.__bbPluginsLoaded=true;" +
                    "  var PluginCtor=window.Plugin,St=window.Plugins;if(!PluginCtor)return;" +
                    "  var LOCAL='https://appassets.androidplatform.net/assets/blockbench/plugins/';" +
                    // 官方 CDN 基址候选：优先 bundle 内的 api_path（尊重用户的 CDN 镜像设置），再补 jsDelivr。
                    // 两者 CORS 策略不同：jsDelivr 返回 Access-Control-Allow-Origin:*（任意来源可跨域），
                    // 镜像 blckbn.ch 只放行 https://web.blockbench.net，故离线版页面需靠 jsDelivr 兜底。
                    "  var CDNS=[];" +
                    "  if(St&&St.api_path)CDNS.push(St.api_path+'/');" +
                    "  var JSD='https://cdn.jsdelivr.net/gh/JannisX11/blockbench-plugins/plugins/';" +
                    "  if(CDNS.indexOf(JSD)<0)CDNS.push(JSD);" +
                    // 依赖全局 THREE 的插件：仅当 THREE 可用时加载，避免离线报错
                    "  var hasGL=!!window.THREE;" +
                    // 清单：['插件id', 是否依赖 THREE]。第二项只在内核未暴露 window.THREE 时用于跳过，
                    // 本版内核已暴露（Object.assign(window,{...,THREE:...})），因此当前不影响加载。
                    // 新增来源：官方插件索引按下载量筛选的 Minecraft 建模相关高热度插件。
                    // 只从本地 assets 取的插件（自研 / 不对外发布，官方 CDN 上并不存在）：
                    // 即便联网也直接使用打包副本，免得白发一次注定 404 的请求。
                    "  var LOCAL_ONLY=['mineways_saver'"
                            + (RecentToolFlags.bbRagdoll() ? ",'full_physics_ragdoll'" : "")
                            + (RecentToolFlags.bbPen3d() ? ",'pen_3d'" : "") + "];" +
                    "  var ids=[" +
                    // —— 本机保存助手（自研：修复网页版“导出提示成功但磁盘无文件”）——
                    "    ['mineways_saver',0]," +
                    // —— 本地内置增强（不在官方插件索引里，仅随 App 打包）——
                    (RecentToolFlags.bbRagdoll() ? "    ['full_physics_ragdoll',1]," : "") +
                    // 3D Pen（MIT，PuddingKC）：路径建模 / 管道 / 沿路径盖印
                    (RecentToolFlags.bbPen3d() ? "    ['pen_3d',0]," : "") +
                    // —— Mojang 官方 Wizard ——
                    "    ['minecraft_block_wizard',0]," +
                    "    ['minecraft_entity_wizard',0]," +
                    "    ['minecraft_item_wizard',0]," +
                    // —— 格式支持（模组/平台） ——
                    "    ['geckolib',0]," +
                    "    ['meshy',0]," +
                    "    ['easy_model_entities',0]," +
                    "    ['emf_animation_addon',0]," +
                    "    ['structure_to_model',0]," +
                    "    ['voxel_shape_generator',0]," +
                    "    ['player_statue_generator',0]," +
                    "    ['seat_position',0]," +
                    // —— 导入/导出 ——
                    "    ['gltf_importer',1]," +
                    "    ['cem_template_loader',0]," +
                    "    ['vox_importer',0]," +
                    "    ['resourcepack_packager',0]," +
                    // —— 动画/绑定 ——
                    "    ['animated_java',1]," +
                    "    ['animation_utils',0]," +
                    "    ['animation_sliders',0]," +
                    "    ['bone_view',1]," +
                    // —— 建模辅助 ——
                    "    ['mesh_tools',1]," +
                    "    ['shape_generator',0]," +
                    "    ['outline_creator',0]," +
                    "    ['minecraft_title_generator',0]," +
                    "    ['asset_browser',0]," +
                    // —— 纹理/UV ——
                    "    ['uv_locker',1]," +
                    "    ['texture_stitcher',0]," +
                    "    ['colour_gradient_generator',0]," +
                    "    ['baked_ambient_occlusion',0]," +
                    "    ['transparency_fix',0]," +
                    "    ['plaster',0]," +
                    // —— 资源包 ——
                    "    ['resource_pack_utilities',0]" +
                    "  ];" +
                    // 可选配置 exports/bb_plugins.json（放在导出目录里，随时可改；每次打开页面重新读取）：
                    //   {"enabled":false}      全部不自动装载
                    //   {"disabled":["id",…]}  停用若干
                    //   {"only":["id",…]}      只装载列出的
                    // 某个插件导致界面异常时，写这个文件再重开 Blockbench 即可恢复，无需重新打包。
                    // 暴露给插件管理面板：内置插件 id 清单（面板据此标注来源/开关）
                    "  try{window.__mwBundledIds=ids.map(function(p){return p[0];});}catch(e){}" +
                    "  var cfg={};" +
                    "  try{var cfgRaw=bridge.readFile('bb_plugins.json');" +
                    "    if(cfgRaw&&cfgRaw.indexOf('ERR:')!==0)cfg=JSON.parse(atob(cfgRaw))||{};}catch(e){}" +
                    "  function allowed(id){" +
                    "    if(cfg.enabled===false)return false;" +
                    "    if(cfg.only instanceof Array&&cfg.only.length)return cfg.only.indexOf(id)>=0;" +
                    "    if(cfg.disabled instanceof Array&&cfg.disabled.indexOf(id)>=0)return false;" +
                    "    return true;" +
                    "  }" +
                    // 内置插件由本加载器“独占”负责，因此要先抹掉内核持久化的“已安装”记录：
                    // loadFromURL 成功时会 St.installed.push + localStorage 持久化，内核启动时 H4() 会把这些
                    // 记录再装一遍（plugin_await_loading_timeout 默认只等 2s，装载与建模界面初始化重叠），
                    // 与这里的装载叠加后同一插件会被执行两次（onload/补丁跑两遍）→ 破坏内核。
                    "  function persistInstalled(){" +
                    "    try{if(window.StateMemory&&window.StateMemory.save)window.StateMemory.save('installed_plugins');}catch(e){}" +
                    "  }" +
                    "  function forget(id){" +
                    "    try{" +
                    "      if(!St||!St.installed)return;" +
                    "      for(var k=St.installed.length-1;k>=0;k--){" +
                    "        if(St.installed[k]&&St.installed[k].id===id)St.installed.splice(k,1);" +
                    "      }" +
                    "    }catch(e){}" +
                    "  }" +
                    // 已被内核装载过（H4 抢在前面）或本次已装好的，不要再装
                    "  function alreadyLoaded(id){" +
                    "    try{return !!(St&&St.all&&St.all.some(function(q){return q&&q.id===id&&q.installed;}));}" +
                    "    catch(e){return false;}" +
                    "  }" +
                    // 已下架插件：源码和清单都删了，但旧版本可能把它写进 St.installed，
                    // 内核启动时仍会按持久化记录重新装一遍 —— 这里一并抹掉。
                    "  var RETIRED=['full_immersion_preview'];" +
                    // 尽早同步清空，让内核的 H4() 无论何时遍历都看不到这些记录
                    "  function sweepInstalled(){ids.forEach(function(p){forget(p[0]);});RETIRED.forEach(forget);persistInstalled();}" +
                    "  sweepInstalled();" +
                    // H4() 要等“插件索引”请求返回后才开始遍历，可能晚于本次注入、并把记录写回，
                    // 因此开局再补扫几次，确保旧版本残留的持久化记录被彻底清掉（之后每次启动都干净）。
                    "  [1500,3000,5000,8000].forEach(function(t){setTimeout(sweepInstalled,t);});" +
                    // 候选源：联网时官方 CDN 优先（探针命中的那个排最前，各 CDN 依次试新仓库格式 -> 旧格式），
                    // 本地内置始终兜底
                    "  function sources(id,online,preferred){" +
                    "    var l=[];" +
                    // 自研插件只有本地副本（CDN 上没有），不必做注定失败的探测
                    "    if(LOCAL_ONLY.indexOf(id)>=0)return [LOCAL+id+'/'+id+'.js'];" +
                    "    if(online){" +
                    "      var order=[];" +
                    "      if(preferred>=0&&preferred<CDNS.length)order.push(CDNS[preferred]);" +
                    "      CDNS.forEach(function(b,i){if(i!==preferred)order.push(b);});" +
                    "      order.forEach(function(b){l.push(b+id+'/'+id+'.js');l.push(b+id+'.js');});" +
                    "    }" +
                    "    l.push(LOCAL+id+'/'+id+'.js');" +
                    "    return l;" +
                    "  }" +
                    // 加载失败（且无 IndexedDB 缓存可用）时清掉半注册实例，避免残留在插件列表里
                    "  function discard(p,id){" +
                    "    try{" +
                    "      if(St&&St.all&&St.all.remove)St.all.remove(p);" +
                    "      if(St&&St.registered&&St.registered[id]===p)delete St.registered[id];" +
                    "    }catch(e){}" +
                    "    return false;" +
                    "  }" +
                    // 单个插件必须有超时。内核的 loadFromURL 在部分插件上会永不 resolve（插件内部 await
                    // 一个不会到来的事件 / 依赖渲染帧）。串行链上只要有一个挂住，后面所有插件都不再加载，
                    // 报告也永远不落盘 —— 用户看到的就是「一半插件没生效」，而且没有任何诊断信息。
                    "  var LOAD_TIMEOUT=20000;" +
                    "  function attempt(id,url){" +
                    "    var p;try{p=new PluginCtor();}catch(e){return Promise.resolve(false);}" +
                    "    var r;try{r=p.loadFromURL(url,false);}catch(e){return Promise.resolve(discard(p,id));}" +
                    "    var timer=null;" +
                    "    var guard=new Promise(function(res){timer=setTimeout(function(){res('timeout');},LOAD_TIMEOUT);});" +
                    "    var real=Promise.resolve(r).then(" +
                    "      function(){return p.installed?true:discard(p,id);}," +
                    "      function(){return discard(p,id);});" +
                    "    return Promise.race([real,guard]).then(function(v){" +
                    "      if(timer)clearTimeout(timer);" +
                    "      if(v==='timeout'){console.warn('[BB]插件加载超时('+LOAD_TIMEOUT+'ms):',id,url);discard(p,id);return 'timeout';}" +
                    "      return v;" +
                    "    });" +
                    "  }" +
                    "  function trySource(id,list,i){" +
                    "    if(i>=list.length)return Promise.resolve(false);" +
                    "    return attempt(id,list[i]).then(function(r){" +
                    // 超时不再试下一个源：多试一轮只会让总耗时翻倍，问题也不在源上
                    "      if(r==='timeout')return 'timeout';" +
                    "      return r?true:trySource(id,list,i+1);" +
                    "    });" +
                    "  }" +
                    // 网络探测：逐个 HEAD 探针各 CDN，命中第一个可达的作为首选；全部不可达则只用本地内置。
                    // 注意：不能把 navigator.onLine===false 当硬闸门 —— 本应用 WebView 里它可能误报为 false
                    // （正是离线版商店列表被它挡掉的那类问题），这里只拿它来缩短超时，探针仍会真发一次。
                    "  function probe(cb){" +
                    "    var timeout=(navigator.onLine===false)?1200:2500;" +
                    "    var i=0;" +
                    "    (function step(){" +
                    "      if(i>=CDNS.length){cb(false,-1);return;}" +
                    "      var idx=i++,base=CDNS[idx],done=false;" +
                    "      var fin=function(ok){if(done)return;done=true;ok?cb(true,idx):step();};" +
                    "      try{" +
                    "        var x=new XMLHttpRequest();" +
                    "        x.open('HEAD',base+'uv_locker/uv_locker.js',true);" +
                    "        x.timeout=timeout;" +
                    "        x.onreadystatechange=function(){if(x.readyState===4)fin(x.status>=200&&x.status<400);};" +
                    "        x.ontimeout=function(){fin(false);};" +
                    "        x.onerror=function(){fin(false);};" +
                    "        x.send();" +
                    "      }catch(e){fin(false);}" +
                    "    })();" +
                    "  }" +
                    // 启动主体：拿到源信息后按顺序装载。抽成函数是为了让离线页绕过探针
                    // 直接走本地 —— 离线页的插件全在 assets 里，探 CDN 只是白等 1.2~2.5 秒。
                    // 报告要在每个插件处理完就落盘。原来只在整链结束后写一次，一旦某个插件挂住，
                    // 文件永远不生成，排查时完全看不到进展（真机上就是「插件没生效且查不到原因」）。
                    "  var report=[],repIdx=0,repSrc='local',repDone=false;" +
                    // btoa 只吃 Latin-1，错误信息里一旦出现中文就会抛异常、整份报告静默写不出来，
                    // 所以统一按 UTF-8 编码再转 base64。
                    "  function toB64(s){" +
                    "    var b=new TextEncoder().encode(s),bin='',CH=8192;" +
                    "    for(var i=0;i<b.length;i+=CH){bin+=String.fromCharCode.apply(null,b.subarray(i,i+CH));}" +
                    "    return btoa(bin);" +
                    "  }" +
                    "  function flushReport(){" +
                    "    try{" +
                    "      var ver=(window.Blockbench&&window.Blockbench.version)||'?';" +
                    "      var head='Blockbench '+ver+' | source='+repSrc+' | '+(repDone?'done':(repIdx+'/'+ids.length))+'\\n';" +
                    "      bridge.writeFile('bb_plugin_report.txt',toB64(head+report.join('\\n')));" +
                    "    }catch(e){}" +
                    "  }" +
                    "  function start(online,preferred){" +
                    "    repSrc=online?('cdn '+CDNS[preferred]):'local';" +
                    "    console.log('[BB]内置插件源：'+repSrc+'（失败自动回退 IndexedDB 缓存）');" +
                    "    var chain=Promise.resolve();" +
                    "    ids.forEach(function(p){chain=chain.then(function(){" +
                    "      var id=p[0],t0=Date.now();" +
                    "      function rec(s){report.push(id+' '+s+' ('+(Date.now()-t0)+'ms)');repIdx++;flushReport();}" +
                    "      if(p[1]&&!hasGL){rec('skip no-gl');return;}" +
                    "      if(!allowed(id)){rec('skip config');return;}" +
                    "      if(alreadyLoaded(id)){rec('skip already-loaded');return;}" +
                    "      return trySource(id,sources(id,online,preferred),0).then(function(r){" +
                    "        if(r==='timeout'){rec('timeout');}" +
                    "        else if(r){rec('ok');console.log('[BB]内置插件已加载:',id);forget(id);persistInstalled();}" +
                    "        else{rec('fail');console.warn('[BB]内置插件加载失败:',id);}" +
                    // 每个插件之间让出一次主线程：三十多个插件合计十几 MB，连续编译会把界面卡住
                    "        return new Promise(function(cb){setTimeout(cb,50);});" +
                    "      }).catch(function(e){rec('error '+((e&&e.message)||e));console.warn('[BB]内置插件异常:',id,e);});" +
                    "    });});" +
                    "    chain.then(function(){repDone=true;sweepInstalled();flushReport();" +
                    "      console.log('[BB]内置插件处理完成:\\n'+report.join('\\n'));});" +
                    // 兜底：即使某个环节彻底卡住，90 秒后也把已有结果落盘，避免报告永远不出现
                    "    setTimeout(function(){if(!repDone){repDone=true;report.push('!! 90s 内未全部结束，已快照当前结果');flushReport();}},90000);" +
                    "  }" +
                    // 离线页（包内 assets）：插件全在本地，CDN 探针没有意义，直接开装。
                    // 在线页（web.blockbench.net）才需要探测，好把商店索引指到可达的镜像。
                    "  if(location.host==='appassets.androidplatform.net'){start(false,-1);}" +
                    "  else{probe(start);}" +
                    "}" +
                    "if(window.setup_successful||document.getElementById('work_screen')){setTimeout(loadBundledPlugins,800);}" +
                    "else{window.addEventListener('blockbench_ready',loadBundledPlugins,{once:true});}" +
                    "setTimeout(function(){if(!window.__bbPluginsLoaded){loadBundledPlugins();}},4000);" +
                    "})();";
            webView.evaluateJavascript(js, null);
        } catch (Throwable t) {
            Log.w(LOG_TAG, "inject hook failed", t);
        }
    }

    /**
     * 在线版（web.blockbench.net）的默认中文兜底。
     *
     * <p>离线版靠 {@code assets/blockbench/index.html} 里的补丁 E，在内核启动之前就把语言写进
     * localStorage；在线版是官方远程页面，改不了它的 HTML，只能在页面起来之后补一枪。
     *
     * <p>判定与离线侧一致：已经是中文就不动；这台机器做过语言迁移（{@code mw_lang_v1}）也不动，
     * 用户自己选的英文要留着。都不满足才设中文并重载一次 —— 标记保证只重载这一回。
     */
    private void forceChineseOnce(WebView view, String url) {
        if (url == null || !url.startsWith("https://web.blockbench.net")) {
            return;
        }
        String js = "(function(){" +
                "try{" +
                "  if(!window.Language||!window.settings)return 'boot';" +
                "  if(Language.code==='zh')return 'ok';" +
                "  if(localStorage.getItem('mw_lang_v1'))return 'chosen';" +
                "  localStorage.setItem('mw_lang_v1','1');" +
                "  settings.language.set('zh');" +
                "  location.reload();" +
                "  return 'reload';" +
                "}catch(e){return 'err';}" +
                "})();";
        try {
            view.evaluateJavascript(js, null);
        } catch (Throwable t) {
            Log.w(LOG_TAG, "force chinese failed", t);
        }
    }

    /**
     * 触屏层：补手机上真正缺的四件事，「一个功能都不删」。
     *
     * <p>内核本身已经有完整的触摸支持（OrbitControls 的 `touches[0].pageX` 单指旋转、
     * `touches[1]` 双指 dolly/pan，以及 is_touch / is_mobile 分支），所以这里不重做相机操作，
     * 只补桌面键盘鼠标能提供、而触屏给不了的东西：
     * <ol>
     *   <li><b>命中区</b>：桌面 24~30px 的图标手指点不中，加到 38~44px（只加内边距，视觉尺寸基本不动）；</li>
     *   <li><b>撤销 / 重做 / 保存</b>：桌面靠 Ctrl+Z / Ctrl+S，手机没键盘 —— 给一条悬浮快捷条，调的是官方 Action，不是自己实现；</li>
     *   <li><b>长按 = hover</b>：桌面的功能提示要鼠标悬停才出，触屏用长按 480ms 在触点元素上补一发 mouseover；</li>
     *   <li><b>侧栏默认收起</b>：三栏全开时视口只剩一条缝。默认折叠，点一下随时展开 —— 只是默认值，功能全在。</li>
     * </ol>
     *
     * <p>幂等：靠 {@code window.__mwTouch} 标记，页面软刷新才会重装。
     */
    private void injectTouchLayer() {
        String js = "(function(){" +
                "if(window.__mwTouch)return;window.__mwTouch=true;" +
                // 非触屏设备（模拟器 / 外接鼠标）一滴都不加，保持桌面原样
                "if(!('ontouchend' in document))return;" +
                "var head=document.head;if(!head)return;" +
                // ---------------- 样式：命中区 + 悬浮快捷条 ----------------
                "var st=document.createElement('style');st.id='mw-touch-style';" +
                "st.textContent=[" +
                "'#main_toolbar .tool{padding:6px 4px;}'" +
                ",'#main_toolbar .tool>i,#main_toolbar .tool>.icon{font-size:22px;}'" +
                // 窄屏兜底：工具栏宁可横向滑，也不能把后面的工具裁掉 —— 一个都不删
                ",'body.is_mobile #main_toolbar{overflow-x:auto;overflow-y:hidden;}'" +
                ",'body.is_mobile #main_toolbar .toolbar_wrapper{flex:none;}'" +
                ",'#panel_selector_bar .panel_selector{min-height:38px;padding:6px 8px;}'" +
                // 左下角：右侧 84px 处已经被「保存到手机」pill（mineways_saver）占了，不能叠上去
                ",'#mw-quick{position:fixed;left:10px;bottom:96px;display:flex;flex-direction:column;gap:10px;z-index:2147483001;}'" +
                ",'#mw-quick button{width:48px;height:48px;border-radius:24px;border:1px solid rgba(255,255,255,.20);" +
                "background:rgba(18,20,24,.86);color:#fff;font-size:19px;line-height:1;display:flex;" +
                "align-items:center;justify-content:center;box-shadow:0 4px 16px rgba(0,0,0,.45);}'" +
                ",'#mw-quick button:active{background:rgba(255,255,255,.22);}'" +
                "].join('');" +
                "head.appendChild(st);" +
                // ---------------- 悬浮快捷条（调官方 Action，不自造功能）----------------
                "var bar=document.createElement('div');bar.id='mw-quick';" +
                "function act(id){try{" +
                "  var a=window.BarItems&&BarItems[id];" +
                "  if(a&&typeof a.trigger==='function')return a;" +
                // 兜底：按 id 反查（内核换过 id 别名时也能命中）
                "  if(window.BarItems){for(var k in BarItems){" +
                "    var v=BarItems[k];" +
                "    if(v&&v.id===id&&typeof v.trigger==='function')return v;" +
                "  }}" +
                "}catch(e){}return null;}" +
                "function mk(d,title,fn){" +
                "  var b=document.createElement('button');b.type='button';" +
                "  b.title=title;b.setAttribute('aria-label',title);" +
                // 图标走内联 SVG：⤓ 这类 Unicode 在部分设备字体里根本没有字形，会渲染成一条竖线
                "  var NS='http://www.w3.org/2000/svg';" +
                "  var sv=document.createElementNS(NS,'svg');" +
                "  sv.setAttribute('width','20');sv.setAttribute('height','20');" +
                "  sv.setAttribute('viewBox','0 0 24 24');sv.setAttribute('fill','currentColor');" +
                "  var pa=document.createElementNS(NS,'path');pa.setAttribute('d',d);" +
                "  sv.appendChild(pa);b.appendChild(sv);" +
                "  b.addEventListener('click',function(ev){" +
                "    ev.preventDefault();ev.stopPropagation();" +
                "    try{fn();}catch(e){console.warn('[MW]',title,e);}" +
                "  });" +
                "  bar.appendChild(b);return b;}" +
                // Material 的 undo / redo / save 路径（24x24）
                "mk('M12.5 8c-2.65 0-5.05.99-6.9 2.6L2 7v9h9l-3.62-3.62c1.39-1.16 3.16-1.88 5.12-1.88 3.54 0 6.55 2.31 7.6 5.5l2.37-.78C21.08 11.03 17.15 8 12.5 8z','撤销'," +
                "  function(){var a=act('undo');if(a)a.trigger();});" +
                "mk('M18.4 10.6C16.55 8.99 14.15 8 11.5 8c-4.65 0-8.58 3.03-9.96 7.22L3.9 16c1.05-3.19 4.05-5.5 7.6-5.5 1.95 0 3.73.72 5.12 1.88L13 16h9V7l-3.6 3.6z','重做'," +
                "  function(){var a=act('redo');if(a)a.trigger();});" +
                // 保存：BarItems 里没有 save 这个 Action（实测 false），Project.prototype.save 也不存在。
                // 内核真正的中枢是 save_project 事件（bundle 里出现 141 次），Action 内部走的也是它。
                "mk('M17 3H5c-1.11 0-2 .9-2 2v14c0 1.1.89 2 2 2h14c1.1 0 2-.9 2-2V7l-4-4zm-5 16c-1.66 0-3-1.34-3-3s1.34-3 3-3 3 1.34 3 3-1.34 3-3 3zm3-10H5V5h10v4z','保存'," +
                "  function(){" +
                "    if(window.Blockbench&&typeof Blockbench.dispatchEvent==='function'){" +
                "      Blockbench.dispatchEvent('save_project',{});return;" +
                "    }" +
                "    var a=act('save');if(a)a.trigger();" +
                "  });" +
                "if(bar.children.length)document.body.appendChild(bar);" +
                // 只在工作台显示：启动屏的左下角正是「新建」列表，压上去会把菜单项盖住；
                // 而且启动屏没有项目，撤销/重做/保存本来就没有意义。
                "function syncBar(){" +
                "  try{" +
                "    var ws=document.getElementById('work_screen');" +
                "    var on=!!(ws&&!ws.hidden&&window.Project&&Project.selected);" +
                "    bar.style.display=on?'flex':'none';" +
                "  }catch(e){bar.style.display='none';}" +
                "}" +
                "syncBar();setInterval(syncBar,800);" +
                // ---------------- 长按 = hover ----------------
                "var lp=null;" +
                "function clr(){if(lp){clearTimeout(lp);lp=null;}}" +
                "document.addEventListener('touchstart',function(e){" +
                "  if(!e.touches||e.touches.length!==1)return;" +
                "  var t=e.touches[0];" +
                "  clr();" +
                "  lp=setTimeout(function(){" +
                "    lp=null;" +
                "    var el=document.elementFromPoint(t.clientX,t.clientY);" +
                "    if(!el)return;" +
                "    var target=el;" +
                "    try{if(el.closest)target=el.closest('.tool,[title],.panel_selector')||el;}catch(err){}" +
                "    var o={bubbles:true,cancelable:true,clientX:t.clientX,clientY:t.clientY,view:window};" +
                "    try{target.dispatchEvent(new MouseEvent('mouseover',o));" +
                "      target.dispatchEvent(new MouseEvent('mousemove',o));}catch(err){}" +
                "  },480);" +
                "},{passive:true});" +
                "document.addEventListener('touchend',clr,{passive:true});" +
                "document.addEventListener('touchmove',clr,{passive:true});" +
                "document.addEventListener('touchcancel',clr,{passive:true});" +
                // ---------------- 侧栏默认收起（可随时展开，不删功能）----------------
                "setTimeout(function(){" +
                "  try{" +
                "    if(!window.settings)return;" +
                "    var keys=['mobile_sidebar_left','mobile_sidebar_right'];" +
                "    for(var i=0;i<keys.length;i++){" +
                "      var s=settings[keys[i]];" +
                "      if(s&&s.value===true&&typeof s.set==='function')s.set(false);" +
                "    }" +
                "  }catch(e){}" +
                "},1200);" +
                "console.log('[MW]触屏层已安装');" +
                "})();";
        webView.evaluateJavascript(js, null);
    }

    /**
     * 插件管理：增强内核原生 {@code #plugins} 面板，不自造独立界面。
     * <p>
     * Blockbench 原生插件面板已有完整结构：{@code #plugins_list_main_bar} 工具栏、
     * 「已安装 / 可用」两个 tab、{@code #plugin_list} 列表，以及
     * {@code Plugin.toggleDisabled()}/{@code uninstall()}/{@code installUpdate()} 等能力。
     * 这里只做两件事：
     * <ol>
     *   <li>在原生工具栏注入一个「Mineways 插件管理」工具按钮，点开内核风格下拉菜单，
     *       管理内置插件开关（真源 {@code exports/bb_plugins.json}，由加载器读取）、
     *       清源码缓存、打开 MinewaysFS 说明；</li>
     *   <li>在原生插件列表里给内置插件行加「内置」标签，并在「已安装」tab 里也能看到它们。</li>
     * </ol>
     * 原生插件（商店来源）的启用/禁用/卸载完全交给内核，不重复实现。
     */
    private void injectPluginManager() {
        String js =                 "(function(){" +
                "if(window.__mwPluginMgr)return;window.__mwPluginMgr=true;" +
                "var B=window.BBAndroid;" +
                "function b64(s){var b=new TextEncoder().encode(s),bin='',CH=8192;" +
                "  for(var i=0;i<b.length;i+=CH)bin+=String.fromCharCode.apply(null,b.subarray(i,i+CH));" +
                "  return btoa(bin);}" +
                "function unb64(s){try{var bin=atob(s),u=new Uint8Array(bin.length);" +
                "  for(var i=0;i<bin.length;i++)u[i]=bin.charCodeAt(i);" +
                "  return new TextDecoder('utf-8').decode(u);}catch(e){return '';}}" +
                "function cfg(){" +
                "  try{var r=B&&B.readFile('bb_plugins.json');" +
                "    if(r&&r.indexOf('ERR:')!==0)return JSON.parse(unb64(r))||{};}catch(e){}" +
                "  return {};" +
                "}" +
                "function saveCfg(c){" +
                "  try{if(B)B.writeFile('bb_plugins.json',b64(JSON.stringify(c,null,2)));return true;}" +
                "  catch(e){return false;}" +
                "}" +
                "function bundled(){try{return window.__mwBundledIds||[];}catch(e){return [];}}" +
                "function isOn(id,c){" +
                "  if(c.enabled===false)return false;" +
                "  if(c.only instanceof Array&&c.only.length)return c.only.indexOf(id)>=0;" +
                "  if(c.disabled instanceof Array&&c.disabled.indexOf(id)>=0)return false;" +
                "  return true;" +
                "}" +
                "// 读加载报告：id ok (123ms) / fail / timeout / skip ... -> 状态圆点与诊断文字" +
                "function report(){" +
                "  var m={};try{var r=B&&B.readFile('bb_plugin_report.txt');" +
                "    if(!r||r.indexOf('ERR:')===0)return m;" +
                "    unb64(r).split('\\n').forEach(function(line){" +
                "      var x=line.match(/^(\\S+)\\s+(ok|fail|timeout|skip\\S*|error\\S*)/);" +
                "      if(x)m[x[1]]=x[2];" +
                "    });" +
                "  }catch(e){}return m;" +
                "}" +
                "// 样式：内核配色变量 + 紧凑布局" +
                "var st=document.createElement('style');st.id='mw-pm-native-style';" +
                "st.textContent=[" +
                " '#mw_pm_panel{position:fixed;z-index:2147483002;width:min(420px,94vw);max-height:76vh;display:flex;flex-direction:column;' +" +
                " '  background:var(--color-background,#232629);border:1px solid var(--color-border,#444);' +" +
                " '  border-radius:8px;box-shadow:0 12px 40px rgba(0,0,0,.55);font:12px/1.5 system-ui,sans-serif;color:var(--color-text,#eaeaea);}' ," +
                " '#mw_pm_panel .top{display:flex;align-items:center;gap:8px;padding:10px 12px;border-bottom:1px solid var(--color-border,#444);}' ," +
                " '#mw_pm_panel .top b{flex:1;font-size:13px;}' ," +
                " '#mw_pm_panel .tabs{display:flex;border-bottom:1px solid var(--color-border,#444);}' ," +
                " '#mw_pm_panel .tabs div{flex:1;text-align:center;padding:8px;cursor:pointer;color:var(--color-subtle,#999);}' ," +
                " '#mw_pm_panel .tabs div.on{color:var(--color-accent,#2f6bff);border-bottom:2px solid var(--color-accent,#2f6bff);font-weight:600;}' ," +
                " '#mw_pm_panel .search{padding:8px 12px;display:flex;gap:6px;}' ," +
                " '#mw_pm_panel .search input{flex:1;min-width:0;background:var(--color-background,#1a1c1f);border:1px solid var(--color-border,#444);border-radius:5px;color:var(--color-text,#eaeaea);padding:6px 8px;font-size:12px;}' ," +
                " '#mw_pm_panel .body{flex:1;overflow:auto;padding:2px 0;min-height:120px;}' ," +
                " '#mw_pm_panel .it{display:flex;align-items:center;gap:8px;padding:7px 12px;}' ," +
                " '#mw_pm_panel .it:hover{background:var(--color-hover,#3a3f45);}' ," +
                " '#mw_pm_panel .dot{width:7px;height:7px;border-radius:50%;background:#777;flex:none;}' ," +
                " '#mw_pm_panel .dot.ok{background:#4caf50;}' ," +
                " '#mw_pm_panel .dot.bad{background:#f44336;}' ," +
                " '#mw_pm_panel .dot.warn{background:#ff9800;}' ," +
                " '#mw_pm_panel .nm{flex:1;min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;}' ," +
                " '#mw_pm_panel .st{font-size:10px;color:var(--color-subtle,#999);flex:none;}' ," +
                " '#mw_pm_panel .sw{width:30px;height:17px;border-radius:9px;background:#666;position:relative;flex:none;cursor:pointer;}' ," +
                " '#mw_pm_panel .sw:after{content:\" \";position:absolute;top:2px;left:2px;width:13px;height:13px;border-radius:50%;background:#fff;transition:left .12s;}' ," +
                " '#mw_pm_panel .sw.on{background:var(--color-accent,#2f6bff);}' ," +
                " '#mw_pm_panel .sw.on:after{left:15px;}' ," +
                " '#mw_pm_panel .tools{padding:8px 12px;display:flex;flex-wrap:wrap;gap:6px;}' ," +
                " '#mw_pm_panel .tools button{background:var(--color-button,#3a3f45);color:var(--color-text,#eaeaea);border:1px solid var(--color-border,#444);border-radius:5px;padding:6px 10px;font-size:12px;cursor:pointer;}' ," +
                " '#mw_pm_panel .tools button:hover{background:var(--color-hover,#4a5058);}' ," +
                " '#mw_pm_panel .doc{margin:0 12px 8px;padding:8px;background:var(--color-background,#1a1c1f);border:1px solid var(--color-border,#444);border-radius:5px;max-height:240px;overflow:auto;white-space:pre-wrap;word-break:break-all;font:11px/1.5 ui-monospace,monospace;color:var(--color-text,#eaeaea);}' ," +
                " '#mw_pm_panel .foot{padding:8px 12px;border-top:1px solid var(--color-border,#444);color:var(--color-subtle,#999);font-size:11px;}' ," +
                " '#plugins_list li.plugin.mw_bundled:after{content:\"内置\";margin-left:6px;padding:1px 5px;border-radius:4px;' +" +
                " '  background:var(--color-accent,#2f6bff);color:#fff;font-size:10px;vertical-align:middle;}' " +
                "].join('');" +
                "document.head.appendChild(st);" +
                "// 面板（懒建一次，两个 tab）" +
                "var panel=null,tab='plugins',query='';" +
                "function ensurePanel(){" +
                "  if(panel)return;" +
                "  panel=document.createElement('div');panel.id='mw_pm_panel';panel.style.display='none';" +
                "  panel.innerHTML='<div class=top><b>Mineways 插件管理</b></div>' +" +
                "    '<div class=tabs><div data-tab=plugins class=on>内置插件</div><div data-tab=tools>工具与说明</div></div>' +" +
                "    '<div class=search style=\"display:none\"><input id=mw_pm_q placeholder=\"搜索插件 ID…\"></div>' +" +
                "    '<div class=body></div><div class=foot></div>';" +
                "  document.body.appendChild(panel);" +
                "  panel.querySelectorAll('.tabs div').forEach(function(t){" +
                "    t.onclick=function(){tab=t.getAttribute('data-tab');render();};" +
                "  });" +
                "  panel.querySelector('#mw_pm_q').oninput=function(e){query=(e.target.value||'').toLowerCase();renderList();};" +
                "  document.addEventListener('pointerdown',function(e){" +
                "    if(panel.style.display!=='none'&&!panel.contains(e.target)&&" +
                "       !e.target.closest('#mw_pm_tool'))panel.style.display='none';" +
                "  },true);" +
                "}" +
                "function setOn(id,on){" +
                "  var c=cfg();if(!(c.disabled instanceof Array))c.disabled=[];" +
                "  if(on){var i=c.disabled.indexOf(id);if(i>=0)c.disabled.splice(i,1);}" +
                "  else if(c.disabled.indexOf(id)<0)c.disabled.push(id);" +
                "  if(c.only instanceof Array&&c.only.length&&on)c.only.push(id);" +
                "  saveCfg(c);" +
                "}" +
                "function renderList(){" +
                "  var body=panel.querySelector('.body'),c=cfg(),m=report();" +
                "  var html='',n=0;" +
                "  bundled().forEach(function(id){" +
                "    if(query&&id.toLowerCase().indexOf(query)<0)return;" +
                "    var on=isOn(id,c),s=m[id]||'';" +
                "    var cls=s.indexOf('ok')===0?'ok':(s.indexOf('fail')>=0||s.indexOf('timeout')>=0||s.indexOf('error')>=0?'bad':(s?'warn':''));" +
                "    html+='<div class=it data-id=\"'+id+'\"><span class=\"dot '+cls+'\"></span>' +" +
                "      '<span class=nm>'+id+'</span><span class=st>'+s+'</span>' +" +
                "      '<span class=\"sw'+(on?' on':'')+'\"></span></div>';n++;" +
                "  });" +
                "  if(!n)html='<div class=foot>没有匹配的插件</div>';" +
                "  body.innerHTML=html;" +
                "  body.querySelectorAll('.it').forEach(function(el){" +
                "    el.querySelector('.sw').onclick=function(ev){" +
                "      ev.stopPropagation();var id=el.getAttribute('data-id');setOn(id,!isOn(id,cfg()));render();" +
                "    };" +
                "  });" +
                "  var rows=bundled(),onN=rows.filter(function(id){return isOn(id,cfg());}).length;" +
                "  panel.querySelector('.foot').textContent='内置 '+rows.length+' 个 · 启用 '+onN+' 个 · 开关重进生效';" +
                "}" +
                "function renderTools(){" +
                "  var body=panel.querySelector('.body');" +
                "  body.innerHTML='<div class=tools>' +" +
                "    '<button data-act=all>全部启用</button><button data-act=none>全部停用</button>' +" +
                "    '<button data-act=cache>清除源码缓存</button><button data-act=report>查看加载报告</button>' +" +
                "    '<button data-act=fs>MinewaysFS 能力</button></div><div class=doc style=\"display:none\"></div>';" +
                "  var doc=body.querySelector('.doc');" +
                "  body.querySelectorAll('button').forEach(function(btn){" +
                "    btn.onclick=function(){" +
                "      var a=btn.getAttribute('data-act');" +
                "      if(a==='all'||a==='none'){" +
                "        var c2=cfg();c2.disabled=(a==='none')?bundled().slice():[];" +
                "        delete c2.only;c2.enabled=true;saveCfg(c2);render();" +
                "      }else if(a==='cache'){" +
                "        try{B.clearPluginCache();doc.style.display='block';doc.textContent='插件源码缓存已清空';}catch(e){}" +
                "      }else if(a==='report'){" +
                "        var r=B&&B.readFile('bb_plugin_report.txt');" +
                "        doc.style.display='block';doc.textContent=(r&&r.indexOf('ERR:')!==0)?unb64(r):'报告尚未生成';" +
                "      }else if(a==='fs'){" +
                "        var t=B&&B.readFile('MinewaysFS_API.txt');" +
                "        doc.style.display='block';doc.textContent=(t&&t.indexOf('ERR:')!==0)?unb64(t):'MinewaysFS_API.txt 尚未生成';" +
                "      }" +
                "    };" +
                "  });" +
                "  panel.querySelector('.foot').textContent='全部本地完成 · 无需联网或后台';" +
                "}" +
                "function render(){" +
                "  if(!panel||panel.style.display==='none')return;" +
                "  panel.querySelectorAll('.tabs div').forEach(function(t){" +
                "    t.className=t.getAttribute('data-tab')===tab?'on':'';" +
                "  });" +
                "  panel.querySelector('.search').style.display=(tab==='plugins')?'flex':'none';" +
                "  if(tab==='plugins')renderList();else renderTools();" +
                "}" +
                "function togglePanel(anchor){" +
                "  ensurePanel();" +
                "  if(panel.style.display==='none'){" +
                "    panel.style.display='flex';render();" +
                "    var r=anchor.getBoundingClientRect();" +
                "    panel.style.top=Math.max(8,Math.min(r.top-40,innerHeight-32))+'px';" +
                "    panel.style.left=Math.max(4,Math.min(r.left-190,innerWidth-430))+'px';" +
                "  }else panel.style.display='none';" +
                "}" +
                "// 注入原生工具栏按钮" +
                "function installTool(){" +
                "  var bar=document.getElementById('plugins_list_main_bar');" +
                "  if(!bar||document.getElementById('mw_pm_tool'))return false;" +
                "  var d=document.createElement('div');d.className='tool';d.id='mw_pm_tool';" +
                "  d.innerHTML='<div class=tooltip>Mineways 插件管理<div class=tooltip_description>' +" +
                "    '内置插件开关 / 状态诊断 / 本地存储能力</div></div>' +" +
                "    '<i class=\"material-icons notranslate icon\">extension</i>';" +
                "  d.addEventListener('click',function(ev){ev.preventDefault();ev.stopPropagation();togglePanel(d);});" +
                "  bar.appendChild(d);return true;" +
                "}" +
                "function markBundled(){" +
                "  var b=bundled(),set={};b.forEach(function(id){set[id]=1;});" +
                "  document.querySelectorAll('#plugin_list li.plugin').forEach(function(li){" +
                "    var id=li.getAttribute('plugin');if(set[id])li.classList.add('mw_bundled');" +
                "  });" +
                "}" +
                "function tryInstall(){var ok=installTool();if(ok)markBundled();return ok;}" +
                "tryInstall();" +
                "setInterval(function(){" +
                "  var d=document.getElementById('plugins');" +
                "  if(d&&d.offsetParent!==null){installTool();markBundled();}" +
                "},600);" +
                "window.MWPluginManager={open:function(){" +
                "  try{BarItems.plugins_window.trigger();setTimeout(tryInstall,300);}catch(e){}" +
                "},refresh:tryInstall};" +
                "console.log('[MW]原生插件面板已增强 v2');" +
                "})();";
        webView.evaluateJavascript(js, null);
    }

    /**
     * 数据落盘：把 localStorage 全量镜像到 {@code exports/bb_state.json}。
     *
     * <p>WebView 的 localStorage 只活在应用数据目录里，一旦「清除数据」、换 WebView 内核、
     * 或数据目录变动，整块就没了 —— 语言、主题、快捷键、面板开关全部回默认。这里把这份状态
     * 同时写一份到 exports 目录（只有卸载才删），页面启动时由 index.html 的补丁 E 读回来。
     *
     * <p>触发时机：每 45 秒、切到后台（{@code visibilitychange}）、{@code pagehide}，
     * 以及原生 {@code onPause} 主动调一次 {@code window.__mwSnap()}。
     *
     * <p>空写保护：一个键都没有时不写，免得把已有的好快照覆盖成空的。
     */
    /**
     * 巨大模型移动端卡顿的底层优化：几何批处理渲染层（{@code assets/blockbench/plugins/mineways_perf/mw_batch.js}）。
     *
     * <p><b>根因</b>：Blockbench 每个 cube 是独立 {@code THREE.Mesh}，一个 cube 一次 draw call。
     * 实测 2000 cube → 2005 次 draw call、单帧 28.5ms（桌面）；移动端 GPU 的 draw call 驱动开销
     * 是桌面数倍，直接掉到个位数帧。几何合并后 10 次 draw call、单帧 5.7ms（5x）。
     *
     * <p><b>做法</b>（功能零删减）：
     * <ol>
     *   <li>按材质把静态 cube 的几何烘焙世界矩阵后合并成少量大 Mesh，负责渲染；</li>
     *   <li>原 mesh 移到 layer 30 —— 相机不渲染，但 {@code Raycaster} 照常命中，拾取/选择不受影响
     *       （Blockbench 的 raycast 只跳过 {@code visible=false}，不跳过 layers，所以这条路可行）；</li>
     *   <li>选中/编辑中的 cube 自动从合并层剔除、恢复独立渲染，保住高亮与编辑手感；</li>
     *   <li>结构变化（增删/撤销/重做）后节流重建，拖动时不会每帧重算。</li>
     * </ol>
     *
     * <p>用 {@code <script>} 标签加载而不是 evaluateJavascript：脚本几 KB，走 assets 请求能被
     * WebViewAssetLoader 正常返回，且不会与页面 CSP 冲突；重复注入由脚本内的
     * {@code window.__mwBatch} 守卫。
     */
    private void injectPerfBatch(WebView view) {
        try {
            String js = "(function(){"
                    + "if(window.__mwPerfLoaded)return;window.__mwPerfLoaded=true;"
                    + "var s=document.createElement('script');"
                    + "s.src='https://appassets.androidplatform.net/assets/blockbench/plugins/mineways_perf/mw_batch.js';"
                    + "s.onerror=function(){console.warn('[MW]性能优化脚本加载失败');};"
                    + "(document.head||document.documentElement).appendChild(s);"
                    + "})()";
            view.evaluateJavascript(js, null);
        } catch (Throwable t) {
            Log.w(LOG_TAG, "inject perf batch failed", t);
        }
    }

    /**
     * 本地作品库：快照写入 {@code exports/library/}，索引也是本地 JSON，零后端。
     * <p>
     * 保存走内核 {@code Codecs.project.compile({raw:false})}，恢复走
     * {@code Codecs.project.load(parsed,{path})}（原生加载链路，格式/贴图/大纲器全部复用），
     * 入口挂在内核 File 菜单里，不自造主界面。
     */
    /**
     * 标签页会话持久化：内核的「标签页」是 {@code ModelProject.all} 里的多个项目实例，
     * 这里把每个标签页的项目快照写到 {@code exports/tabs/}，冷启动时逐个还原并选回上次那个。
     * <p>
     * 退后台时 {@link #onPause()} 会同步调一次 {@code MWTabs.saveNow('pause')} —— 必须在
     * {@code webView.onPause()} 之前，否则脚本不再执行、会话落不下来。
     */
    private void injectTabs(WebView view) {
        try {
            String js = "(function(){"
                    + "if(window.__mwTabsLoaded)return;window.__mwTabsLoaded=true;"
                    + "var s=document.createElement('script');"
                    + "s.src='https://appassets.androidplatform.net/assets/blockbench/plugins/mineways_tabs/mw_tabs.js';"
                    + "s.onerror=function(){console.warn('[MW]标签页会话脚本加载失败');};"
                    + "(document.head||document.documentElement).appendChild(s);"
                    + "})()";
            view.evaluateJavascript(js, null);
        } catch (Throwable t) {
            Log.w(LOG_TAG, "inject tabs failed", t);
        }
    }

    private void injectLibrary(WebView view) {
        try {
            String js = "(function(){"
                    + "if(window.__mwLibLoaded)return;window.__mwLibLoaded=true;"
                    + "var s=document.createElement('script');"
                    + "s.src='https://appassets.androidplatform.net/assets/blockbench/plugins/mineways_library/mw_library.js';"
                    + "s.onerror=function(){console.warn('[MW]作品库脚本加载失败');};"
                    + "(document.head||document.documentElement).appendChild(s);"
                    + "})()";
            view.evaluateJavascript(js, null);
        } catch (Throwable t) {
            Log.w(LOG_TAG, "inject library failed", t);
        }
    }

    private void injectPersist() {
        String js = "(function(){" +
                "if(window.__mwPersist)return;window.__mwPersist=true;" +
                "var B=window.BBAndroid;if(!B||typeof B.writeFile!=='function')return;" +
                "function snap(){" +
                "  try{" +
                "    var o={},n=0,i,k,v;" +
                "    for(i=0;i<localStorage.length;i++){" +
                "      k=localStorage.key(i);v=localStorage.getItem(k);" +
                "      if(typeof v==='string'){o[k]=v;n++;}" +
                "    }" +
                "    if(!n)return;" +
                "    var body=JSON.stringify(o);" +
                // localStorage 里存的是 UTF-16 文本，btoa 只吃 latin1，先转 UTF-8 再编码
                "    B.writeFile('bb_state.json', btoa(unescape(encodeURIComponent(body))));" +
                "  }catch(e){}" +
                "}" +
                "window.__mwSnap=snap;" +
                "setInterval(snap,45000);" +
                "document.addEventListener('visibilitychange',function(){if(document.hidden)snap();});" +
                "window.addEventListener('pagehide',snap);" +
                // 装好先写一次，保证首次进入就有基线快照
                "setTimeout(snap,3000);" +
                "})();";
        try {
            webView.evaluateJavascript(js, null);
        } catch (Throwable t) {
            Log.w(LOG_TAG, "persist hook failed", t);
        }
    }

    /** 供 JS 调用的文件导出 / 读写端口。 */
    private final class BbBridge {        /**
         * 一次性导出（旧接口，保留兼容）：内容一次性传回后发布到用户可见的下载目录。
         * 新代码建议改用 {@link #beginSave}/{@link #appendSave}/{@link #finishSave} 分块写入，
         * 避免超大 base64 字符串同时占满 WebView 与原生两侧的内存。
         */
        @android.webkit.JavascriptInterface
        public void onExport(String fileName, String base64, String mimeType) {
            final String name = sanitize(fileName);
            final String data = base64;
            final String mime = (mimeType == null || mimeType.isEmpty()) ? guessMime(name) : mimeType;
            new Thread(() -> {
                File temp = null;
                try {
                    temp = newTempFile();
                    byte[] bytes = Base64.decode(data, Base64.DEFAULT);
                    try (OutputStream os = new BufferedOutputStream(new FileOutputStream(temp), 64 * 1024)) {
                        os.write(bytes);
                    }
                    notifySaved(publishToDownloads(temp, name, mime), bytes.length);
                } catch (Throwable t) {
                    notifySaveFailed(t);
                } finally {
                    if (temp != null) temp.delete();
                }
            }, "bb-export").start();
        }

        /** 开启一次分块保存，返回会话 id（失败返回 {@code ERR:原因}）。 */
        @android.webkit.JavascriptInterface
        public String beginSave(String fileName, String mimeType) {
            try {
                String name = sanitize(fileName);
                File temp = newTempFile();
                SaveSession session = new SaveSession(temp, name,
                        (mimeType == null || mimeType.isEmpty()) ? guessMime(name) : mimeType);
                session.out = new BufferedOutputStream(new FileOutputStream(temp), 64 * 1024);
                String id = Long.toHexString(System.nanoTime())
                        + Integer.toHexString((int) (Math.random() * 0xFFFFFF));
                saveSessions.put(id, session);
                return id;
            } catch (Throwable t) {
                return "ERR:" + t.getMessage();
            }
        }

        /** 追加一块 base64 内容，返回 {@code OK} 或 {@code ERR:原因}。 */
        @android.webkit.JavascriptInterface
        public String appendSave(String id, String base64) {
            SaveSession session = saveSessions.get(id);
            if (session == null) return "ERR:保存会话不存在或已结束";
            try {
                byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                session.out.write(bytes);
                session.bytes += bytes.length;
                return "OK";
            } catch (Throwable t) {
                return "ERR:" + t.getMessage();
            }
        }

        /**
         * 结束保存并发布到下载目录，返回可读路径（形如 {@code Download/MinewaysMobile/模型.bbmodel}）。
         */
        @android.webkit.JavascriptInterface
        public String finishSave(String id) {
            SaveSession session = saveSessions.remove(id);
            if (session == null) return "ERR:保存会话不存在或已结束";
            try {
                session.out.flush();
                session.out.close();
                session.out = null;
                String display = publishToDownloads(session.temp, session.name, session.mime);
                notifySaved(display, session.bytes);
                return display;
            } catch (Throwable t) {
                notifySaveFailed(t);
                return "ERR:" + t.getMessage();
            } finally {
                session.temp.delete();
            }
        }

        /**
         * 导出后的工具联动：把最近导出的文件送进预览 / 格式转换 / P3D 工具。
         *
         * <p>路径是 {@link #finishSave(String)} 返回的那个可读路径（Download/MinewaysMobile/xxx
         * 或私有目录绝对路径）。这里从 MediaStore 按文件名查出 content Uri（Android 10+），
         * 老系统直接构造 File Uri，再交给 OpenInbox 路由给目标 Activity。
         *
         * @param path finishSave 返回的路径
         * @param tool "preview" / "obj" / "p3d" / "share"
         */
        @android.webkit.JavascriptInterface
        public void openExportIn(String path, String tool) {
            if (path == null || path.isEmpty() || tool == null) return;
            final String name = new File(path).getName();
            final String ext = extOf(name);
            final String lower = ext.toLowerCase(Locale.ROOT);
            Class<?> target = null;
            if ("preview".equals(tool)) {
                target = "obj".equals(lower) ? ObjPreviewActivity.class : BbPreviewActivity.class;
            } else if ("obj".equals(tool)) {
                target = BbToObjActivity.class;
            } else if ("p3d".equals(tool)) {
                target = P3DConvertActivity.class;
            }
            if (target == null) {
                // share 交给系统分享面板
                if ("share".equals(tool)) shareExport(path, name);
                return;
            }
            try {
                Uri uri = uriOfExport(name);
                if (uri == null) return;
                Intent it = new Intent(BlockbenchActivity.this, target);
                it.putExtra(com.mineways.open.OpenInbox.EXTRA_OPEN_URI, uri);
                it.putExtra(com.mineways.open.OpenInbox.EXTRA_OPEN_NAME, name);
                it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                it.setClipData(ClipData.newRawUri("export", uri));
                startActivity(it);
            } catch (Throwable t) {
                Log.w(LOG_TAG, "openExportIn failed", t);
                runOnUiThread(() -> Toast.makeText(BlockbenchActivity.this,
                        "打不开这个工具：" + t.getMessage(), Toast.LENGTH_SHORT).show());
            }
        }

        /** 从 MediaStore（Android 10+）或私有目录解析导出文件的 Uri。 */
        private Uri uriOfExport(String name) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                try (Cursor c = getContentResolver().query(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI, null,
                        MediaStore.MediaColumns.DISPLAY_NAME + "=?", new String[]{name}, null)) {
                    if (c != null && c.moveToFirst()) {
                        int idx = c.getColumnIndex(MediaStore.MediaColumns._ID);
                        if (idx >= 0) {
                            return android.content.ContentUris.withAppendedId(
                                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, c.getLong(idx));
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
            File f = new File(exportDir, name);
            if (f.isFile()) {
                return androidx.core.content.FileProvider.getUriForFile(
                        BlockbenchActivity.this, getPackageName() + ".fileprovider", f);
            }
            File pub = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS), PUBLIC_FOLDER + "/" + name);
            return pub.isFile() ? Uri.fromFile(pub) : null;
        }

        private void shareExport(String path, String name) {
            Uri uri = uriOfExport(name);
            if (uri == null) return;
            Intent it = new Intent(Intent.ACTION_SEND);
            it.setType(guessMime(name));
            it.putExtra(Intent.EXTRA_STREAM, uri);
            it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            runOnUiThread(() -> startActivity(Intent.createChooser(it, "分享导出的文件")));
        }

        /** 放弃一次保存并删除临时文件。 */
        @android.webkit.JavascriptInterface
        public void abortSave(String id) {
            SaveSession session = saveSessions.remove(id);
            if (session == null) return;
            try {
                if (session.out != null) session.out.close();
            } catch (Throwable ignored) {
            }
            session.temp.delete();
        }

        /** 新建一个位于缓存目录的临时文件，用于接收分块内容。 */
        private File newTempFile() throws IOException {
            File dir = new File(getCacheDir(), "bb_upload");
            if (!dir.exists() && !dir.mkdirs()) throw new IOException("无法创建临时目录");
            return new File(dir, System.nanoTime() + ".part");
        }

        /**
         * 把临时文件发布到用户可见的「下载 / MinewaysMobile」目录。
         * <p>
         * Android 10+ 走 MediaStore，无需任何存储权限，文件管理器直接可见；
         * Android 8/9 直写公共下载目录，未授予存储权限时退回应用私有 exports 目录，
         * 保证文件一定落地（只是位置不同）。
         *
         * @return 可读路径：发布到下载目录时为相对路径，退回私有目录时为绝对路径
         */
        private String publishToDownloads(File src, String name, String mime) throws IOException {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentResolver cr = getContentResolver();
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, name);
                values.put(MediaStore.Downloads.MIME_TYPE, mime);
                values.put(MediaStore.Downloads.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS + "/" + PUBLIC_FOLDER);
                values.put(MediaStore.Downloads.IS_PENDING, 1);
                Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) throw new IOException("无法在“下载”目录创建文件");
                try (OutputStream os = cr.openOutputStream(uri)) {
                    if (os == null) throw new IOException("无法写入“下载”目录");
                    copy(src, os);
                } catch (Throwable t) {
                    try {
                        cr.delete(uri, null, null);
                    } catch (Throwable ignored) {
                    }
                    throw (t instanceof IOException) ? (IOException) t
                            : new IOException(String.valueOf(t.getMessage()), t);
                }
                values.clear();
                values.put(MediaStore.Downloads.IS_PENDING, 0);
                cr.update(uri, values, null, null);
                String actual = queryDisplayName(cr, uri);
                return Environment.DIRECTORY_DOWNLOADS + "/" + PUBLIC_FOLDER + "/"
                        + (actual == null ? name : actual);
            }
            try {
                File dir = new File(Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_DOWNLOADS), PUBLIC_FOLDER);
                if (!dir.exists() && !dir.mkdirs()) throw new IOException("下载目录不可写");
                File out = uniqueFile(dir, name);
                try (OutputStream os = new BufferedOutputStream(new FileOutputStream(out), 64 * 1024)) {
                    copy(src, os);
                }
                return Environment.DIRECTORY_DOWNLOADS + "/" + PUBLIC_FOLDER + "/" + out.getName();
            } catch (Throwable t) {
                File out = uniqueFile(exportDir, name);
                try (OutputStream os = new BufferedOutputStream(new FileOutputStream(out), 64 * 1024)) {
                    copy(src, os);
                }
                return out.getAbsolutePath();
            }
        }

        /** 读取 MediaStore 最终采用的文件名（重名时系统会自动改名）。 */
        private String queryDisplayName(ContentResolver cr, Uri uri) {
            try (Cursor c = cr.query(uri, new String[]{MediaStore.Downloads.DISPLAY_NAME},
                    null, null, null)) {
                if (c != null && c.moveToFirst()) return c.getString(0);
            } catch (Throwable ignored) {
            }
            return null;
        }

        /** 同目录下取一个不冲突的文件名。 */
        private File uniqueFile(File dir, String name) {
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, name);
            if (!f.exists()) return f;
            int dot = name.lastIndexOf('.');
            String base = dot > 0 ? name.substring(0, dot) : name;
            String ext = dot > 0 ? name.substring(dot) : "";
            for (int i = 1; i < 1000; i++) {
                File cand = new File(dir, base + " (" + i + ")" + ext);
                if (!cand.exists()) return cand;
            }
            return new File(dir, base + "-" + System.currentTimeMillis() + ext);
        }

        private void copy(File src, OutputStream os) throws IOException {
            try (InputStream in = new java.io.FileInputStream(src)) {
                byte[] buf = new byte[64 * 1024];
                int n;
                while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
            }
            os.flush();
        }

        private void notifySaved(String display, long bytes) {
            final String msg = getString(R.string.bb_export_saved, display, formatSize(bytes));
            runOnUiThread(() -> {
                // 状态条现在是浮在网页上的覆盖层，看一会儿就自己收起来，不长期挡页面
                statusView.setVisibility(View.VISIBLE);
                statusView.setText(msg);
                statusView.removeCallbacks(hideStatus);
                statusView.postDelayed(hideStatus, 8000);
                Toast.makeText(BlockbenchActivity.this, msg, Toast.LENGTH_LONG).show();
            });
        }

        private void notifySaveFailed(Throwable t) {
            final String msg = getString(R.string.bb_export_failed, String.valueOf(t.getMessage()));
            runOnUiThread(() -> Toast.makeText(BlockbenchActivity.this, msg, Toast.LENGTH_LONG).show());
        }

        /** 把一段 base64 内容以指定相对文件名写入应用外部 exports 目录，返回绝对路径。 */
        @android.webkit.JavascriptInterface
        public String writeFile(String relativePath, String base64Content) {
            try {
                File f = resolveSafe(exportDir, relativePath);
                byte[] bytes = Base64.decode(
                        base64Content.startsWith("data:") && base64Content.indexOf(',') > 0
                                ? base64Content.substring(base64Content.indexOf(',') + 1)
                                : base64Content,
                        Base64.DEFAULT);
                try (OutputStream os = new FileOutputStream(f)) {
                    os.write(bytes);
                }
                return f.getAbsolutePath();
            } catch (Throwable t) {
                return "ERR:" + t.getMessage();
            }
        }

        /** 以 base64 读取应用外部 exports 目录下的一个文件，供插件读取模型/纹理等。 */
        @android.webkit.JavascriptInterface
        public String readFile(String relativePath) {
            try {
                File f = resolveSafe(exportDir, relativePath);
                if (!f.isFile()) return "ERR:not-found";
                byte[] bytes = java.nio.file.Files.readAllBytes(f.toPath());
                return Base64.encodeToString(bytes, Base64.DEFAULT);
            } catch (Throwable t) {
                return "ERR:" + t.getMessage();
            }
        }

        /**
         * 列出 exports 目录（及可选子目录）下的文件名，供插件浏览文件。
         *
         * <p>空串和 null 都表示根目录 —— 原实现只对 null 做了特殊处理，传 '' 会被
         * resolveSafe 以 empty path 拒绝，JS 侧很自然会传空串。
         */
        @android.webkit.JavascriptInterface
        public String listFiles(String subPath) {
            try {
                File base = (subPath == null || subPath.isEmpty())
                        ? exportDir : resolveSafe(exportDir, subPath);
                File[] kids = base.listFiles();
                if (kids == null) return "[]";
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < kids.length; i++) {
                    if (i > 0) sb.append(",");
                    File k = kids[i];
                    sb.append("{\"name\":\"").append(escapeJson(k.getName()))
                      .append("\",\"dir\":").append(k.isDirectory())
                      .append(",\"size\":").append(k.isFile() ? k.length() : 0).append("}");
                }
                return sb.append("]").toString();
            } catch (Throwable t) {
                return "ERR:" + t.getMessage();
            }
        }

        /** 路径是否存在。商店插件用它判断缓存/输出是否已生成。 */
        @android.webkit.JavascriptInterface
        public boolean exists(String relativePath) {
            try {
                return resolveSafeQuiet(exportDir, relativePath).exists();
            } catch (Throwable t) {
                return false;
            }
        }

        /** 创建目录（含多级父目录）。 */
        @android.webkit.JavascriptInterface
        public String mkdir(String relativePath) {
            try {
                File f = resolveSafe(exportDir, relativePath);
                if (!f.exists() && !f.mkdirs()) return "ERR:mkdir failed";
                return f.getAbsolutePath();
            } catch (Throwable t) {
                return "ERR:" + t.getMessage();
            }
        }

        /** 删除一个文件或空目录；目录非空时拒绝，避免误删整棵导出树。 */
        @android.webkit.JavascriptInterface
        public String delete(String relativePath) {
            try {
                File f = resolveSafeQuiet(exportDir, relativePath);
                if (!f.exists()) return "ok:not-found";
                if (f.isDirectory()) {
                    File[] kids = f.listFiles();
                    if (kids != null && kids.length > 0) return "ERR:directory not empty";
                }
                if (!f.delete()) return "ERR:delete failed";
                return "ok";
            } catch (Throwable t) {
                return "ERR:" + t.getMessage();
            }
        }

        /** 重命名/移动，供插件做「先写临时文件再原子替换」。 */
        @android.webkit.JavascriptInterface
        public String rename(String from, String to) {
            try {
                File a = resolveSafeQuiet(exportDir, from);
                File b = resolveSafe(exportDir, to);
                if (!a.exists()) return "ERR:not-found";
                if (b.exists() && !b.delete()) return "ERR:target exists";
                if (!a.renameTo(b)) return "ERR:rename failed";
                return b.getAbsolutePath();
            } catch (Throwable t) {
                return "ERR:" + t.getMessage();
            }
        }

        /**
         * 取导出目录的绝对路径。插件拿到后可以直接拼路径显示给用户，
         * 这是网页版插件做不到的（浏览器沙箱里拿不到真实磁盘路径）。
         */
        @android.webkit.JavascriptInterface
        public String rootPath() {
            return exportDir.getAbsolutePath();
        }

        /** 内部插件缓存目录，便于重装。 */
        @android.webkit.JavascriptInterface
        public void clearPluginCache() {
            File cache = new File(getCacheDir(), "bb_plugins");
            deleteRecursiveBlockbench(cache);
        }

        // ---------------- MinewaysFS 2.0：系统级文件互通 ----------------

        /**
         * 打开系统文件选择器导入任意文件到 exports/imports/。异步：结果由 __mwFsDone(token, path) 回灌。
         * 支持所有文档类型（模型 / 贴图 / 纹理包 / 配置），不受 MIME 过滤限制。
         */
        @android.webkit.JavascriptInterface
        public int pickFile() {
            return launchFs("import", null, null, Intent.ACTION_OPEN_DOCUMENT, "*/*");
        }

        /** 从系统相册 / 图片库选图，复制到 exports/textures/，供插件当贴图用。 */
        @android.webkit.JavascriptInterface
        public int pickImage() {
            return launchFs("image", null, null, Intent.ACTION_GET_CONTENT, "image/*");
        }

        /**
         * 把 exports 下的文件另存为到用户指定的任意位置（SAF CREATE_DOCUMENT）。
         *
         * <p>建议名没带扩展名时，从 {@code relPath} 这个<b>已经落盘的真实文件</b>取后缀补上。
         * 比在 JS 侧猜 Format.id 可靠：导出走的是哪套 codec，落盘文件就是什么后缀，
         * 而「另存为」的调用方（插件 / 内核 / 页面自己）经常只传项目名不传后缀。
         * 少了这一步，SAF 存出来的文件没有扩展名，OpenWithActivity 按后缀路由就认不出来。
         *
         * @param relPath exports 相对路径
         * @param suggestedName 建议文件名
         */
        @android.webkit.JavascriptInterface
        public int saveAs(String relPath, String suggestedName) {
            String name = suggestedName == null || suggestedName.trim().isEmpty()
                    ? "model" : suggestedName.trim();
            String ext = extOf(relPath);
            if (ext.length() > 0 && !hasExtension(name)) {
                name = name + "." + ext;
            }
            return launchFs("save_as", relPath, name,
                    Intent.ACTION_CREATE_DOCUMENT, guessMime(name));
        }

        /** 文件名里是否已有扩展名（最后一段点号后 1~8 个字母数字，排除「.gitignore」这类）。 */
        private static boolean hasExtension(String name) {
            int dot = name.lastIndexOf('.');
            if (dot <= 0 || dot >= name.length() - 1 || dot == name.length() - 2) {
                return false;
            }
            for (int i = dot + 1; i < name.length(); i++) {
                char ch = name.charAt(i);
                if (!Character.isLetterOrDigit(ch) && ch != '_' && ch != '-') {
                    return false;
                }
            }
            return true;
        }

        /**
         * 系统分享面板发送 exports 下的文件（调用系统分享，用户可选微信/QQ/网盘等）。
         * 走 FileProvider，无需存储权限；结果由 __mwFsDone(token, "OK"/"ERR:…") 回灌。
         */
        @android.webkit.JavascriptInterface
        public int shareFile(String relPath) {
            final int token = nextFsToken();
            try {
                File f = fsResolve(exportDir, relPath);
                if (!f.isFile()) {
                    dispatchFsResult(token, "ERR:not-found");
                    return token;
                }
                Uri uri = androidx.core.content.FileProvider.getUriForFile(
                        BlockbenchActivity.this, getPackageName() + ".fileprovider", f);
                Intent it = new Intent(Intent.ACTION_SEND);
                it.setType(guessMime(f.getName()));
                it.putExtra(Intent.EXTRA_STREAM, uri);
                it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                runOnUiThread(() -> startActivity(Intent.createChooser(it, "分享文件")));
                new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(
                        () -> dispatchFsResult(token, "OK"), 300);
            } catch (Throwable t) {
                dispatchFsResult(token, "ERR:" + t.getMessage());
            }
            return token;
        }

        private int nextFsToken() {
            synchronized (BlockbenchActivity.this) {
                return ++fsOpSeq;
            }
        }

        private int launchFs(String kind, String relPath, String suggestedName,
                             String action, String type) {
            final int token = nextFsToken();
            try {
                fsOps.put(token, new PendingFsOp(token, kind, relPath, suggestedName));
                Intent it = new Intent(action);
                it.setType(type);
                if (Intent.ACTION_OPEN_DOCUMENT.equals(action)
                        || Intent.ACTION_CREATE_DOCUMENT.equals(action)) {
                    it.addCategory(Intent.CATEGORY_OPENABLE);
                }
                if (Intent.ACTION_CREATE_DOCUMENT.equals(action) && suggestedName != null) {
                    it.putExtra(Intent.EXTRA_TITLE, suggestedName);
                }
                // 系统文件选择器用的额外位，回传时据此找回 op（Intent extras 会原样带回来）
                it.putExtra(EXTRA_FS_TOKEN, token);
                runOnUiThread(() -> {
                    try {
                        fsLauncher.launch(it);
                    } catch (Throwable t) {
                        fsOps.remove(token);
                        dispatchFsResult(token, "ERR:" + t.getMessage());
                    }
                });
            } catch (Throwable t) {
                fsOps.remove(token);
                dispatchFsResult(token, "ERR:" + t.getMessage());
            }
            return token;
        }

        /** 不自动建父目录的解析，供 exists/delete 这类「不该有副作用」的查询用。 */
        private File resolveSafeQuiet(File base, String rel) throws IOException {
            if (rel == null || rel.isEmpty()) return base;
            File f = new File(base, rel.replace("../", ""));
            File canon = f.getCanonicalFile();
            if (!canon.getPath().equals(base.getCanonicalPath())
                    && !canon.getPath().startsWith(base.getCanonicalPath() + File.separator)) {
                throw new IOException("invalid path");
            }
            return canon;
        }

        private File resolveSafe(File base, String rel) throws IOException {
            if (rel == null || rel.isEmpty() || ".".equals(rel)) return base;
            // 仅允许相对路径，防目录穿越
            File f = new File(base, rel.replace("../", ""));
            File canon = f.getCanonicalFile();
            if (!canon.getPath().startsWith(base.getCanonicalPath() + File.separator)) {
                throw new IOException("invalid path");
            }
            File p = canon.getParentFile();
            if (p != null && !p.exists()) p.mkdirs();
            return canon;
        }

        private String escapeJson(String s) {
            if (s == null) return "";
            return s.replace("\\", "\\\\").replace("\"", "\\\"");
        }

        private void deleteRecursiveBlockbench(File f) {
            if (f == null) return;
            if (f.isDirectory()) {
                File[] kids = f.listFiles();
                if (kids != null) for (File k : kids) deleteRecursiveBlockbench(k);
            }
            f.delete();
        }
    }

    /** FS 2.0 用：把 exports 相对路径安全解析为绝对路径（防目录穿越）。 */
    private File fsResolve(File base, String rel) throws IOException {
        if (rel == null || rel.isEmpty() || ".".equals(rel)) return base;
        File f = new File(base, rel.replace("../", ""));
        File canon = f.getCanonicalFile();
        if (!canon.getPath().startsWith(base.getCanonicalPath() + File.separator)) {
            throw new IOException("invalid path");
        }
        File p = canon.getParentFile();
        if (p != null && !p.exists()) p.mkdirs();
        return canon;
    }

    /** FS 2.0 用：同目录下取不冲突的文件名。 */
    private File fsUnique(File dir, String name) {
        if (!dir.exists()) dir.mkdirs();
        File f = new File(dir, name);
        if (!f.exists()) return f;
        for (int i = 1; i < 1000; i++) {
            File cand = new File(dir, i + "_" + name);
            if (!cand.exists()) return cand;
        }
        return new File(dir, System.currentTimeMillis() + "_" + name);
    }

    private String sanitize(String name) {
        if (name == null || name.isEmpty()) return "model.dat";
        String n = name.replace("\\", "_").replace("/", "_");
        if (n.indexOf('.') < 0) n = n + ".model";
        return n;
    }

    /** 一次分块保存的会话状态（临时文件 + 目标名 + 已收字节数）。 */
    private static final class SaveSession {
        final File temp;
        final String name;
        final String mime;
        OutputStream out;
        long bytes;

        SaveSession(File temp, String name, String mime) {
            this.temp = temp;
            this.name = name;
            this.mime = mime;
        }
    }

    /** 取路径的扩展名（小写，不含点）；没有就返回空串。 */
    private static String extOf(String path) {
        String n = path == null ? "" : path.toLowerCase(Locale.ROOT);
        int dot = n.lastIndexOf('.');
        int slash = Math.max(n.lastIndexOf('/'), n.lastIndexOf('\\'));
        if (dot <= slash || dot >= n.length() - 1) {
            return "";
        }
        return n.substring(dot + 1);
    }

    /** 按扩展名推断 MIME，供 MediaStore 归类；未知类型按二进制流处理。 */
    private static String guessMime(String name) {
        String n = name == null ? "" : name.toLowerCase();
        int dot = n.lastIndexOf('.');
        String ext = dot >= 0 ? n.substring(dot + 1) : "";
        switch (ext) {
            case "png":
                return "image/png";
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "gif":
                return "image/gif";
            case "webp":
                return "image/webp";
            case "zip":
                return "application/zip";
            case "json":
            case "bbmodel":
                return "application/json";
            case "glb":
                return "model/gltf-binary";
            case "gltf":
                return "model/gltf+json";
            case "txt":
            case "obj":
            case "mtl":
                return "text/plain";
            default:
                return "application/octet-stream";
        }
    }

    /** 文件大小的人类可读形式。 */
    private static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) {
            return String.format(java.util.Locale.US, "%.1f KB", bytes / 1024.0);
        }
        if (bytes < 1024L * 1024 * 1024) {
            return String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
        }
        return String.format(java.util.Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0));
    }

    // ================= 离线版提示 / 退出保护 =================

    /**
     * 退出前探测页面的未保存状态：0=无未保存改动（可直接退出）、1=有且可自动保存、
     * 2=有但拿不到保存入口（由用户自行保存）。
     * <p/>
     * 判定用 {@code Project.saved === false}：内核只在真正发生编辑时把它置为 false
     * （{@code finished_edit} / {@code undo} / {@code redo} 等处），新建的空白项目不会误报。
     * 这里只依赖内核已显式暴露到 window 的 {@code Project} 与 {@code Format}
     * （{@code window.Format=0;window.Project=0}），不触碰任何内部实现。
     */
    private static final String JS_PROBE_UNSAVED =
            "(function(){try{"
            + "if(!(window.Project&&window.Project.saved===false))return 0;"
            + "var F=window.Format;"
            + "return (F&&F.codec&&typeof F.codec.export==='function')?1:2;"
            + "}catch(e){return 0;}})()";

    /** 走内核自身的导出/保存通道（.bbmodel 以文件下载形式发出，由本类的下载钩子落盘到导出目录）。 */
    private static final String JS_TRIGGER_SAVE =
            "(function(){try{window.Format.codec.export();return true;}catch(e){return false;}})()";

    /** 保存是否真正完成（内核在下载完成后才把 Project.saved 置为 true）。 */
    private static final String JS_IS_SAVED =
            "(function(){try{return !!(window.Project&&window.Project.saved===true);}catch(e){return false;}})()";

    /** 保存结果轮询间隔，以及最大轮询次数（约 6 秒）。 */
    private static final int SAVE_POLL_INTERVAL_MS = 300;
    private static final int SAVE_POLL_MAX = 20;

    /** 每次进入离线版都提示一次：本页为「123 离线改版」，已适配兼容插件。 */
    private void showOfflineNotice() {
        try {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.bb_offline_notice_title)
                    .setMessage(R.string.bb_offline_notice_message)
                    .setPositiveButton(R.string.bb_offline_notice_ok, null)
                    .show();
        } catch (Throwable ignored) {
            // 弹窗失败不影响使用
        }
    }

    /** 退出前询问是否保存：无未保存改动直接退出，否则弹三选一。 */
    private void exitWithUnsavedGuard() {
        if (webView == null) {
            com.mineways.ui.MwSharedView.finish(this);
            return;
        }
        webView.evaluateJavascript(JS_PROBE_UNSAVED, value -> {
            boolean unsaved = value != null && (value.indexOf('1') >= 0 || value.indexOf('2') >= 0);
            if (!unsaved) {
                // 页面未就绪 / 探测异常时一律按“无改动”处理，避免把用户困在页面里
                com.mineways.ui.MwSharedView.finish(this);
                return;
            }
            MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.bb_exit_unsaved_title)
                    .setMessage(R.string.bb_exit_unsaved_message)
                    .setNegativeButton(R.string.bb_exit_unsaved_discard, (d, w) -> finish())
                    .setNeutralButton(R.string.bb_exit_unsaved_cancel, null);
            if (value.indexOf('1') >= 0) {
                builder.setPositiveButton(R.string.bb_exit_unsaved_save, (d, w) -> saveThenFinish());
            }
            try {
                builder.show();
            } catch (Throwable t) {
                com.mineways.ui.MwSharedView.finish(this);
            }
        });
    }

    /** 触发保存并轮询确认：只有内核确认已保存（Project.saved === true）才退出。 */
    private void saveThenFinish() {
        webView.evaluateJavascript(JS_TRIGGER_SAVE, null);
        pollSaved(0);
    }

    private void pollSaved(final int attempt) {
        webView.postDelayed(() -> {
            if (isFinishing() || isDestroyed()) return;
            webView.evaluateJavascript(JS_IS_SAVED, value -> {
                if ("true".equals(value)) {
                    Toast.makeText(this, R.string.bb_exit_saved_toast, Toast.LENGTH_LONG).show();
                    com.mineways.ui.MwSharedView.finish(this);
                } else if (attempt >= SAVE_POLL_MAX) {
                    // 没确认到保存完成就不退出，避免悄悄丢掉作品
                    Toast.makeText(this, R.string.bb_exit_save_failed, Toast.LENGTH_LONG).show();
                } else {
                    pollSaved(attempt + 1);
                }
            });
        }, SAVE_POLL_INTERVAL_MS);
    }

    @Override
    protected void onPause() {
        super.onPause();
        // 先把状态镜像到文件，再暂停网页 —— webView.onPause() 之后页面脚本就不再跑了，
        // 顺序反了这次快照就落不下来。
        try {
            webView.evaluateJavascript(
                    "(function(){"
                    + "try{if(window.__mwSnap)window.__mwSnap();}catch(e){}"
                    + "try{if(window.MWTabs)window.MWTabs.saveNow('pause');}catch(e){}"
                    + "})()", null);
        } catch (Throwable ignored) {
        }
        try {
            webView.onPause();
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            webView.onResume();
            // pauseTimers() 是「进程级」的：皮肤工作室 / 蓝图中心 / 云训练退后台时会
            // 全局冻结本进程所有 WebView 的 JS timers（setTimeout / rAF / Promise 调度）。
            // webView.onResume() 只恢复它自己这一颗，不会解冻全局 —— 用户从皮肤工作室
            // 返回主界面再进 bb，启动链上大量 setTimeout 全部不跑，页面永远停在启动屏。
            // 这里必须显式全局恢复，且要在 onResume 里做（激活前解冻）。
            webView.resumeTimers();
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        // 内存紧张时先钉一份快照再让系统回收：作品库 / 标签页会话都写在
        // exports 下，重开时能捞回来。只在比较紧张的档位做，避免频繁写盘。
        if (level >= TRIM_MEMORY_RUNNING_LOW && webView != null) {
            try {
                webView.evaluateJavascript(
                        "(function(){"
                        + "try{if(window.MWTabs)window.MWTabs.saveNow('trim');}catch(e){}"
                        + "try{if(window.__mwSnap)window.__mwSnap();}catch(e){}"
                        + "})()", null);
            } catch (Throwable ignored) {
            }
        }
    }

    /**
     * WebGL 上下文丢失监听：低端机内存紧张时 WebView 会丢上下文，表现是视口全黑但
     * 工具栏还在，用户只能杀进程。这里拦下来 → 提示 → 把已落盘的作品库/标签页快照
     * 重新载入。快照在 {@link #onTrimMemory(int)} / onPause / 作品库保存时都会写，
     * 所以恢复不会丢作品（最多丢最后几十秒没落盘的编辑）。
     *
     * <p>只装一次（onPageFinished 会多次触发，包括重载之后），用 window 标记幂等。
     */
    private void injectGlLossGuard() {
        String js = "(function(){"
                + "if(window.__mwGlGuard)return;window.__mwGlGuard=true;"
                + "var fired=false;"
                + "document.addEventListener('webglcontextlost',function(e){"
                + "  if(fired)return;fired=true;"
                + "  try{e.preventDefault();}catch(err){}"
                + "  console.warn('[MW] WebGL context lost');"
                + "  try{Blockbench.showQuickMessage('图形资源不足，正在恢复…','warn');}catch(err){}"
                + "  // 先把当前会话钉住，再给 UI 一帧时间显示提示，然后重载。"
                + "  try{if(window.MWTabs)window.MWTabs.saveNow('gl_lost');}catch(err){}"
                + "  try{if(window.__mwSnap)window.__mwSnap();}catch(err){}"
                + "  setTimeout(function(){ try{location.reload();}catch(err){} },900);"
                + "},true);"
                + "})();";
        try {
            webView.evaluateJavascript(js, null);
        } catch (Throwable t) {
            Log.w(LOG_TAG, "inject gl guard failed", t);
        }
    }
}