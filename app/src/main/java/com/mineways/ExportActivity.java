package com.mineways;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.documentfile.provider.DocumentFile;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import com.mineways.mod.ModOutput;
import com.mineways.ui.MwViews;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import rikka.shizuku.Shizuku;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Mineways Mobile 主界面。
 * 底部导航三栏：导出 / 世界 / 关于。
 * 通过 SAF 选择 Minecraft 存档目录后复制到应用私有目录，再由 JNI 调用 C++ 核心导出 OBJ。
 */
public class ExportActivity extends AppCompatActivity {

    static {
        System.loadLibrary("mineways_core");
    }

    // ---- Native 接口 ----
    native String coreInfo();

    /** 自定义材质：把资源包贴图（texDir 下的 16×16 PNG）合成 terrainExt 图集，写出 outPng。返回贴入格子数，<0 失败。 */
    native int nativeBuildTerrain(String texDir, String outPng);
    native String probeWorld(String path);
    native String exportWorld(String worldDir, String outBaseNoExt,
                              int fileType, int minx, int miny, int minz,
                              int maxx, int maxy, int maxz,
                              int cullMode, int decimateOn, String options);

    // 当前所选世界目录（复制到私有目录后的路径）
    private File currentWorldDir;
    private File exportDir;

    // ---- 转换页状态 ----
    private ScrollView pageConvert;
    private EditText etConvertSrc;
    private AutoCompleteTextView acConvertTarget;
    private TextView tvConvertResult;
    private TextView btnConvert, btnConvertCancel;
    private ProgressBar convertBar;
    private LinearLayout convertActions;
    private File lastConvertDir;
    private File convertSourceDir;
    private String convertTargetId;
    private final AtomicBoolean convertCancelled = new AtomicBoolean(false);

    private EditText etWorldDir;
    private ScrollView pageExport, pageWorld, pageAbout, pageTools;
    private TextView tvWorldText, tvResult, tvShizukuStatus, tvToolsStatus;
    private TextView btnExport;
    private ProgressBar exportBar;

    // 当前显示的有内容页面（首页 / 关于为顶层，其余子页面按返回键回到首页）
    private ScrollView currentPage;

    // 文件类型：0 = Wavefront OBJ（绝对）
    private static final int FILE_TYPE_WAVEFRONT_ABS_OBJ = 0;

    private final ActivityResultLauncher<Uri> pickWorldLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocumentTree(),
                    uri -> {
                        if (uri == null) return;
                        try {
                            setWorkInProgress("正在读取存档目录…");
                            DocumentFile dir = DocumentFile.fromTreeUri(this, uri);
                            if (dir == null) { fail("无法读取所选目录"); return; }
                            // 复制到私有目录
                            File targetRoot = new File(getFilesDir(), "world");
                            currentWorldDir = new File(targetRoot, "world");
                            if (currentWorldDir.exists()) deleteRecursive(currentWorldDir);
                            if (!currentWorldDir.mkdirs()) { fail("无法创建工作目录"); return; }
                            int copied = copyTree(dir, currentWorldDir);
                            File lvl = new File(currentWorldDir, "level.dat");
                            if (!lvl.exists()) {
                                // 可能整个目录是 level.dat 所在，扫描一层
                                lvl = findLevelDat(currentWorldDir);
                                if (lvl == null) {
                                    // 常见错误一次说清：普通 Java 世界有 region/，基岩版有 db/（level.dat 也在根目录）
                                    File pickRoot = currentWorldDir;
                                    boolean hasRegion = new File(pickRoot, "region").isDirectory();
                                    boolean hasDb = new File(pickRoot, "db").isDirectory();
                                    String m = "这层目录里没有 level.dat（不是存档根目录）\n\n";
                                    if (hasDb && !hasRegion) {
                                        m += "检测到 db/ 目录 → 这是**基岩版**存档。\n"
                                           + "用法：先到「转换」页把它转成 Java 版，转出的世界（含 region/）再来导出。";
                                    } else if (hasRegion) {
                                        m += "已看到 region/ 目录：请把目录选到**含 level.dat 与 region/ 的那一层**。";
                                    } else {
                                        m += "请进入存档文件夹再选一次：Java 世界根目录里应有 level.dat、region/ 等；"
                                           + "基岩版则是 level.dat、db/。";
                                    }
                                    fail(m);
                                    return;
                                }
                            }
                            String path = lvl.getParentFile().getAbsolutePath();
                            etWorldDir.setText(path);
                            currentWorldDir = lvl.getParentFile();
                            tvResult.setText("世界目录已就绪，已读取 " + copied + " 个文件。");
                            setWorkDone();
                            refreshWorldInfo(path);
                            // 自动识别网易加密存档并就地解密（非网易存档原样跳过，不影响现有功能）
                            decryptNeteaseIfNeeded(lvl.getParentFile(), path);
                        } catch (Exception e) {
                            fail("选择目录失败：" + e.getMessage());
                        }
                    });

    // 转换页：选择输入存档目录（复制到独立私有目录，避免影响导出页状态）
    private final ActivityResultLauncher<Uri> pickConvertLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocumentTree(),
                    uri -> {
                        if (uri == null) return;
                        // 立即给反馈，防止用户以为没选上而重复点击
                        setConvertResult("已选择目录，正在读取存档文件…");
                        if (convertActions != null) convertActions.setVisibility(View.GONE);
                        if (convertBar != null) {
                            convertBar.setIndeterminate(true);
                            convertBar.setVisibility(View.VISIBLE);
                        }
                        final View b = findViewById(R.id.btn_pick_convert_src);
                        if (b != null) b.setEnabled(false);
                        final DocumentFile selectedDir = DocumentFile.fromTreeUri(this, uri);
                        final String originalName =
                                (selectedDir != null && selectedDir.getName() != null)
                                        ? selectedDir.getName() : "存档";
                        // 拷贝在后台线程执行，避免阻塞主线程导致界面卡顿/无响应
                        Thread copyThread = new Thread(() -> {
                            try {
                                File targetRoot = new File(getFilesDir(), "convert_src");
                                File src = new File(targetRoot, "world");
                                if (src.exists()) deleteRecursive(src);
                                if (!src.mkdirs()) {
                                    runOnUiThread(() -> {
                                        if (b != null) b.setEnabled(true);
                                        if (convertBar != null) convertBar.setVisibility(View.GONE);
                                        setConvertResult("无法创建工作目录");
                                    });
                                    return;
                                }
                                int copied = copyTree(selectedDir, src);
                                File lvl = new File(src, "level.dat");
                                if (!lvl.exists()) {
                                    lvl = findLevelDat(src);
                                    if (lvl == null) {
                                        runOnUiThread(() -> {
                                            if (b != null) b.setEnabled(true);
                                            if (convertBar != null) convertBar.setVisibility(View.GONE);
                                            setConvertResult("所选目录没有 level.dat（不是存档根）");
                                        });
                                        return;
                                    }
                                }
                                convertSourceDir = lvl.getParentFile();
                                // 自动识别网易加密存档并就地解密（非网易存档原样跳过），
                                // 再让用户看到"已载入"。解密在后台线程完成，避免卡 UI。
                                NeteaseDecryptor.Result dres = null;
                                try {
                                    dres = NeteaseDecryptor.decrypt(convertSourceDir, null);
                                } catch (Throwable ignored) {
                                }
                                final String decryptNote = (dres != null && dres.encrypted)
                                        ? (dres.success
                                            ? "（网易加密存档，已解密 " + dres.decryptedFiles + " 个文件）"
                                            : "（检测到网易加密存档，但解密未完成：" + dres.message + "）")
                                        : "";
                                runOnUiThread(() -> {
                                    if (b != null) b.setEnabled(true);
                                    if (convertBar != null) convertBar.setVisibility(View.GONE);
                                    etConvertSrc.setText(convertSourceDir.getAbsolutePath());
                                    setConvertResult("已载入存档「" + originalName + "」，共读取 " + copied + " 个文件。"
                                            + decryptNote);
                                });
                            } catch (Exception e) {
                                runOnUiThread(() -> {
                                    if (b != null) b.setEnabled(true);
                                    if (convertBar != null) convertBar.setVisibility(View.GONE);
                                    setConvertResult("选择目录失败：" + e.getMessage());
                                });
                            }
                        });
                        copyThread.setDaemon(true);
                        copyThread.start();
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        com.mineways.ui.MwSecondaryPageShell.install(this,
                com.mineways.ui.MwSecondaryPageShell.Kind.FORM,
                "存档导出", "选择世界、转换格式并导出模型");

        // 防泄密水印：纯装饰叠加层，不改布局、不拦触摸，异常全吞（见 WatermarkView）
        WatermarkView.attach(this);

        // 存档转模型 / 基岩转 Java 两页改用 MwViews 体系重建（玻璃卡、胶囊按钮、深浅色与皮肤自适应）
        rebuildModelAndConvertPages();

        exportDir = new File(getExternalFilesDir(null), "exports");
        if (!exportDir.exists()) exportDir.mkdirs();

        pageExport = findViewById(R.id.page_export);
        pageWorld = findViewById(R.id.page_world);
        pageAbout = findViewById(R.id.page_about);
        pageConvert = findViewById(R.id.page_convert);
        pageTools = findViewById(R.id.page_tools);
        tvWorldText = findViewById(R.id.tv_world_text);
        tvResult = findViewById(R.id.tv_result);
        tvShizukuStatus = findViewById(R.id.tv_shizuku_status);
        tvToolsStatus = findViewById(R.id.tv_tools_status);

        setUpConvertPage();
        setUpToolsPage();
        setUpNeteasePage();

        registerShizukuPermissionListener();
        updateShizukuStatus();

        // 老的「首页 / 关于」底部导航连同竖列首页一起删除：本界面只作为工具箱里的一件工具。
        showPage(pageWorld);     // 默认落在「选存档」：导出流程的第一步
        // 工具箱入口：允许按卡片直达某个页面（world / export / convert / tools）
        String deepPage = getIntent() != null ? getIntent().getStringExtra("page") : null;
        if ("world".equals(deepPage)) showPage(pageWorld);
        else if ("export".equals(deepPage)) showPage(pageExport);
        else if ("convert".equals(deepPage)) showPage(pageConvert);
        else if ("tools".equals(deepPage)) showPage(pageTools);
        if (deepPage != null) {
            // 返回键直接回工具箱
            getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
                @Override
                public void handleOnBackPressed() {
                    com.mineways.ui.MwSharedView.finish(ExportActivity.this);
                }
            });
        }
        registerBackHandler();

        etWorldDir = findViewById(R.id.et_world_dir);

        // 文件类型下拉
        AutoCompleteTextView acType = findViewById(R.id.ac_filetype);
        String[] types = getResources().getStringArray(R.array.file_types);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, types);
        acType.setAdapter(adapter);
        acType.setText(types[0], false);
        acType.setEnabled(true);

        // 面剔除方案下拉
        AutoCompleteTextView acCull = findViewById(R.id.ac_cullmode);
        String[] cullModes = getResources().getStringArray(R.array.cull_modes);
        ArrayAdapter<String> cullAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, cullModes);
        acCull.setAdapter(cullAdapter);
        acCull.setText(cullModes[0], false);
        acCull.setEnabled(true);

        findViewById(R.id.btn_pick_world).setOnClickListener(v ->
                pickWorldLauncher.launch(null));

        findViewById(R.id.btn_shizuku_import).setOnClickListener(v -> onShizukuImportClick());

        btnExport = findViewById(R.id.btn_export);
        btnExport.setOnClickListener(v -> doExport());

        // 机型适配：Android 8/9（API 26-28）需要该权限才能把结果写进公共「下载」；
        // 未授权也不影响使用——导出会退回应用私有目录（Android 10+ 走 MediaStore，无需权限）。
        requestLegacyStorageIfNeeded();

        // 模型预览（独立界面）：点一下先选来源——最近导出 / ZIP / 直接挑 .obj 文件
        findViewById(R.id.btn_preview_model).setOnClickListener(v -> showPreviewSourceChooser());

        // ZIP 预览：选一个压缩包（例如「下载/MinewaysMobile」里的导出包），解压后直接看
        findViewById(R.id.btn_preview_zip).setOnClickListener(v -> pickZip());

        findViewById(R.id.btn_join).setOnClickListener(v -> openJoinUrl());

        // 首次启动引导窗（强窗口：10 秒倒计时后才能关闭）
        showFirstRunIntro();
    }

    /** 首次启动引导窗：setCancelable(false) + 10 秒倒计时后按钮才可用；只显示一次。 */
    private void showFirstRunIntro() {
        try {
            final android.content.SharedPreferences sp = exportOpts();
            if (sp.getBoolean("first_run_intro_shown", false)) return;
            View content = getLayoutInflater().inflate(R.layout.dialog_first_run, null);
            final androidx.appcompat.app.AlertDialog d = new MaterialAlertDialogBuilder(this)
                    .setTitle(getString(R.string.intro_title))
                    .setView(content)
                    .setCancelable(false)
                    .setPositiveButton(getString(R.string.intro_close_wait, 10), null)
                    .create();
            d.show();
            final android.widget.Button ok = d.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE);
            ok.setEnabled(false);
            new android.os.CountDownTimer(10000, 200) {
                @Override
                public void onTick(long msUntilFinished) {
                    try {
                        ok.setText(getString(R.string.intro_close_wait,
                                (int) Math.ceil(msUntilFinished / 1000.0)));
                    } catch (Throwable ignored) {
                    }
                }

                @Override
                public void onFinish() {
                    try {
                        ok.setText(getString(R.string.intro_close));
                        ok.setEnabled(true);
                    } catch (Throwable ignored) {
                    }
                }
            }.start();
            d.setOnDismissListener(dialog -> {
                try {
                    sp.edit().putBoolean("first_run_intro_shown", true).apply();
                } catch (Throwable ignored) {
                }
            });
        } catch (Throwable ignored) {
        }
    }

    // ---- 自定义材质包（资源包 .zip / .mcpack）：导出后覆盖 tex/ 里的同名贴图 ----

    /** 选项面板里显示"当前资源包"的那一行。 */
    private TextView matPackLabel;
    private LinearLayout bodyRef;

    private final ActivityResultLauncher<String[]> pickMatPackLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    onMatPackPicked(uri);
                }
            });

    /** 选择资源包：拷进应用私有目录，之后每次导出都能用。 */
    private void pickMatPack() {
        try {
            pickMatPackLauncher.launch(new String[]{
                    "application/zip", "application/x-zip-compressed", "*/*"});
        } catch (Throwable t) {
            Toast.makeText(this, "打不开文件选择器：" + t, Toast.LENGTH_LONG).show();
        }
    }

    private void onMatPackPicked(final Uri uri) {
        Toast.makeText(this, "正在导入资源包…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                String name = "pack_" + System.currentTimeMillis() + ".zip";
                try (android.database.Cursor c = getContentResolver().query(uri, null, null, null, null)) {
                    if (c != null && c.moveToFirst()) {
                        int i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                        if (i >= 0 && c.getString(i) != null) {
                            String dn = c.getString(i);
                            String low = dn.toLowerCase(java.util.Locale.US);
                            if (low.endsWith(".zip") || low.endsWith(".mcpack")) {
                                name = dn;
                            }
                        }
                    }
                }
                File dir = new File(getExternalFilesDir(null), "texpacks");
                if (!dir.exists() && !dir.mkdirs()) {
                    throw new java.io.IOException("建不了目录：" + dir);
                }
                File out = new File(dir, name);
                java.io.InputStream in = getContentResolver().openInputStream(uri);
                if (in == null) {
                    throw new java.io.IOException("打不开这个文件");
                }
                java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    fos.write(buf, 0, n);
                }
                fos.close();
                in.close();
                exportOpts().edit()
                        .putString("matpack_path", out.getAbsolutePath())
                        .putString("matpack_name", name)
                        .putBoolean("matpack_on", true)
                        .apply();
                final String nm = name;
                runOnUiThread(() -> {
                    if (matPackLabel != null) {
                        matPackLabel.setText("当前：" + nm);
                    }
                    Toast.makeText(this, "已选择资源包：" + nm + "（导出时自动套用）", Toast.LENGTH_LONG).show();
                });
            } catch (Throwable t) {
                runOnUiThread(() -> Toast.makeText(this,
                        "导入资源包失败：" + t, Toast.LENGTH_LONG).show());
            }
        }, "matpack").start();
    }

    /** 选择 ZIP 压缩包预览：解压其中的 OBJ/MTL/贴图到缓存目录，再打开查看器。 */
    private final ActivityResultLauncher<String[]> pickZipLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;
                onZipPicked(uri);
            });

    /** 直接挑一个 .obj（任意位置）：预览界面会把它连同同目录材质一起复制到缓存再显示。 */
    private final ActivityResultLauncher<String[]> pickObjLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;
                try {
                    Intent i = new Intent(this, ObjPreviewActivity.class);
                    i.putExtra(ObjPreviewActivity.EXTRA_DOC_URI, uri.toString());
                    i.putExtra(ObjPreviewActivity.EXTRA_LABEL, "手动选择");
                    startActivity(i);
                } catch (Throwable t) {
                    Toast.makeText(this, "无法打开预览：" + t, Toast.LENGTH_LONG).show();
                }
            });

    /** 模组转换：选择一个或多个模组 jar / 资源包（多选）。 */
    private final ActivityResultLauncher<String[]> pickModLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenMultipleDocuments(), uris -> {
                if (uris == null || uris.isEmpty()) return;
                StringBuilder sb = new StringBuilder();
                for (Uri u : uris) {
                    try {
                        getContentResolver().takePersistableUriPermission(u,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (Throwable ignored) { }
                    if (sb.length() > 0) sb.append('\n');
                    sb.append(u.toString());
                }
                exportOpts().edit().putString("mod_uris", sb.toString()).apply();
                Toast.makeText(this, "已选择 " + uris.size() + " 个模组文件", Toast.LENGTH_SHORT).show();
            });

    private int modUriCount() {
        String s = exportOpts().getString("mod_uris", "");
        if (s == null || s.isEmpty()) return 0;
        return s.split("\n").length;
    }

    private java.util.List<Uri> decodeModUris(String s) {
        java.util.List<Uri> out = new java.util.ArrayList<>();
        if (s != null && !s.isEmpty()) for (String part : s.split("\n")) {
            try { out.add(Uri.parse(part)); } catch (Throwable ignored) { }
        }
        return out;
    }

    /** ZIP 选择入口（按钮与来源选择共用）。 */
    private void pickZip() {
        try {
            pickZipLauncher.launch(new String[]{
                    "application/zip", "application/x-zip-compressed", "*/*"});
        } catch (Throwable t) {
            Toast.makeText(this, R.string.preview_zip_failed, Toast.LENGTH_LONG).show();
        }
    }

    /**
     * 独立预览的来源选择。三个来源随时都能用，某个找不到（换了保存位置、删了文件）就换另一个，
     * 不用去猜"为什么预览不了"。
     */
    private void showPreviewSourceChooser() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("3D 预览 · 选择来源")
                .setItems(new String[]{
                        "最近一次导出（自动找 .obj，带贴图）",
                        "选择 ZIP 压缩包（解包后预览）",
                        "直接选择 .obj 文件（任意位置）"}, (d, which) -> {
                    if (which == 0) openObjPreview();
                    else if (which == 1) pickZip();
                    else pickObjLauncher.launch(new String[]{"*/*"});
                })
                .setNegativeButton("取消", null)
                .show();
    }

    /** 处理选中的 ZIP：后台解压 → 主线程打开预览。 */
    private void onZipPicked(final Uri uri) {
        Toast.makeText(this, R.string.preview_zip_working, Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            final File dir = extractZipToPreviewDir(uri);
            final File obj = (dir != null) ? findPreviewObj(dir) : null;
            runOnUiThread(() -> {
                if (dir == null || obj == null || !obj.isFile()) {
                    Toast.makeText(this, R.string.preview_zip_empty, Toast.LENGTH_LONG).show();
                    return;
                }
                try {
                    Intent i = new Intent(this, ObjPreviewActivity.class);
                    i.putExtra(ObjPreviewActivity.EXTRA_MODEL_DIR, dir.getAbsolutePath());
                    i.putExtra(ObjPreviewActivity.EXTRA_OBJ_NAME, obj.getName());
                    startActivity(i);
                } catch (Throwable t) {
                    Toast.makeText(this, "无法打开预览：" + t, Toast.LENGTH_LONG).show();
                }
            });
        }, "zip-preview").start();
    }

    /**
     * 解压 ZIP 里的模型文件到 {@code cache/preview/<时间戳>/}：
     * 只取 .obj/.mtl/.png/.jpg（外层目录名被压平），带总量与条目数上限，避免异常压缩包。
     * 返回目录；失败时返回 null（已有部分内容则返回部分目录，交由调用方判断有没有 .obj）。
     */
    private File extractZipToPreviewDir(Uri uri) {
        File base = new File(getCacheDir(), "preview");
        deleteRecursively(base);        // 清掉上一次的预览缓存，避免堆积
        File dir = new File(base, new SimpleDateFormat("MMdd-HHmmss", Locale.US).format(new Date()));
        if (!dir.mkdirs() && !dir.isDirectory()) return null;
        long total = 0;
        int kept = 0;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            try (java.util.zip.ZipInputStream zis = new java.util.zip.ZipInputStream(
                    new java.io.BufferedInputStream(in))) {
                byte[] buf = new byte[64 * 1024];
                java.util.zip.ZipEntry e;
                while ((e = zis.getNextEntry()) != null) {
                    if (e.isDirectory()) continue;
                    String name = e.getName();
                    if (name == null) continue;
                    String ln = name.toLowerCase(Locale.US);
                    if (!(ln.endsWith(".obj") || ln.endsWith(".mtl") || ln.endsWith(".png")
                            || ln.endsWith(".jpg") || ln.endsWith(".jpeg"))) {
                        continue;
                    }
                    String plain = name.substring(name.lastIndexOf('/') + 1);
                    if (plain.isEmpty()) continue;
                    try (OutputStream os = new FileOutputStream(new File(dir, plain))) {
                        int n;
                        while ((n = zis.read(buf)) > 0) {
                            os.write(buf, 0, n);
                            total += n;
                            if (total > 400L * 1024 * 1024) return dir;   // 安全上限
                        }
                    }
                    kept++;
                    if (kept > 4000) break;
                }
            }
            return dir;
        } catch (Throwable t) {
            return dir.isDirectory() ? dir : null;
        }
    }

    /**
     * 打开 OBJ 自动贴图预览：默认预览最近一次导出的 {@code mineways_export.obj}
     * （同目录的 .mtl 与贴图 PNG 会被查看器自动加载）。
     */
    private void openObjPreview() {
        try {
            File dir = (exportDir != null) ? exportDir : new File(getExternalFilesDir(null), "exports");
            File obj = findPreviewObj(dir);
            if (obj == null || !obj.isFile()) {
                // 失败时说清"在哪个目录、找了什么"，便于反馈（不再只报"没有模型"）
                StringBuilder names = new StringBuilder();
                File[] kids = dir.listFiles();
                if (kids != null) {
                    for (File f : kids) {
                        if (names.length() > 120) { names.append(" …"); break; }
                        if (names.length() > 0) names.append(" / ");
                        names.append(f.getName());
                    }
                }
                Toast.makeText(this,
                        "没有找到可预览的 .obj\n目录：" + dir.getAbsolutePath()
                                + (names.length() > 0 ? ("\n目录内容：" + names) : "\n（目录为空或无法读取）"),
                        Toast.LENGTH_LONG).show();
                return;
            }
            Intent i = new Intent(this, ObjPreviewActivity.class);
            i.putExtra(ObjPreviewActivity.EXTRA_MODEL_DIR, obj.getParentFile().getAbsolutePath());
            i.putExtra(ObjPreviewActivity.EXTRA_OBJ_NAME, obj.getName());
            startActivity(i);
        } catch (Throwable t) {
            Toast.makeText(this, "无法打开预览：" + t, Toast.LENGTH_LONG).show();
        }
    }

    /**
     * 找要预览的 OBJ：优先 {@code mineways_export.obj}（本应用的默认输出名），
     * 找不到就取导出目录（含一层子目录，跳过「导出报错」）里**最近修改的 .obj**。
     * 这样即使输出改名、或用了「按方块类型分割」、或用户手动放了别的 OBJ，都能预览。
     */
    private static File findPreviewObj(File dir) {
        try {
            File exact = new File(dir, "mineways_export.obj");
            if (exact.isFile()) return exact;
            File best = null;
            long bestTime = -1;
            java.util.List<File> stack = new java.util.ArrayList<>();
            stack.add(dir);
            while (!stack.isEmpty()) {
                File d = stack.remove(stack.size() - 1);
                File[] kids = d.listFiles();
                if (kids == null) continue;
                for (File f : kids) {
                    if (f.isDirectory()) {
                        if (!"导出报错".equals(f.getName())) stack.add(f);
                        continue;
                    }
                    String n = f.getName().toLowerCase(Locale.US);
                    if (!n.endsWith(".obj")) continue;
                    if (f.lastModified() > bestTime) {
                        bestTime = f.lastModified();
                        best = f;
                    }
                }
            }
            return best;
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * Android 8/9（API 26-28）申请写外部存储权限：这是"导出 ZIP 落到公共下载目录"的唯一前提，
     * Blockbench 页早已这么做，主界面此前漏了 → 在 8/9 机型上只能拿到 Android/data 里的私有副本。
     * Android 10+ 走 MediaStore 不需要权限，直接跳过。
     */
    private void requestLegacyStorageIfNeeded() {
        try {
            if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) return;
            if (checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                com.mineways.plugin.PluginHooks.requestPermission(this,
                        new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1001);
            }
        } catch (Throwable ignored) {
            // 权限流程异常不影响导出（会退回私有目录，文件不会丢）
        }
    }

    private void openJoinUrl() {
        String url = getString(R.string.about_join_url);
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Throwable t) {
            Toast.makeText(this, "无法打开链接", Toast.LENGTH_SHORT).show();
        }
    }

    // ================= 两页整体重建：存档转模型 / 基岩版转 Java（MwViews 体系） =================

    /**
     * 用 MwViews 重写 page_export 与 page_convert 两页（保留原有全部控件 id 与业务方法不动）。
     * 老 XML 里那两页标题为空、全屏 Material 默认控件、不跟主题；这里换成统一的玻璃卡 + 胶囊按钮 +
     * 步骤引导 + 进度条 + 结果卡，并顺手给工具栏补上每页标题。
     */
    private void rebuildModelAndConvertPages() {
        try {
            final android.widget.FrameLayout box = findViewById(R.id.content_container);
            if (box != null) {
                box.setBackground(MwViews.pageBackground(this));
                // 先建新页、成功后再替换旧页：build 抛异常时旧页仍在，不会留下 pageExport /
                // pageConvert 为 null，随后 showPage() 直接 NPE（真机崩溃栈 2026-12-19 / 12-20）。
                ScrollView newExp = buildExportPage();
                ScrollView newConv = buildConvertPage();
                if (newExp != null) newExp.setId(R.id.page_export);
                if (newConv != null) newConv.setId(R.id.page_convert);
                View oldExp = box.findViewById(R.id.page_export);
                if (oldExp != null) box.removeView(oldExp);
                View oldConv = box.findViewById(R.id.page_convert);
                if (oldConv != null) box.removeView(oldConv);
                if (newExp != null) {
                    pageExport = newExp;
                    box.addView(pageExport, new android.widget.FrameLayout.LayoutParams(
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT));
                }
                if (newConv != null) {
                    pageConvert = newConv;
                    box.addView(pageConvert, new android.widget.FrameLayout.LayoutParams(
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT));
                }
            }
            MaterialToolbar bar = tBar();
            bar.setBackgroundColor(MwViews.bg(this));
            bar.setTitleTextColor(MwViews.text(this));
        } catch (Throwable t) {
            com.mineways.AppLog.e("ExportActivity", "rebuild pages", t);
        }
    }

    /** 新页面外壳：流光底 ScrollView + 标题 + 说明 + 三步引导胶囊。 */
    private ScrollView newToolPage(String title, String desc, String[] steps, LinearLayout[] outCol) {
        final ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(MwViews.pageBackground(this));
        final LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, 0, 0, MwViews.dp(this, 40));
        scroll.addView(col, new ScrollView.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(MwViews.header(this, "本机工具", title, null));
        final TextView d = MwViews.body(this, desc, MwViews.TEXT_2, 12.5f);
        d.setPadding(MwViews.dp(this, 16), 0, MwViews.dp(this, 16), 0);
        col.addView(d);

        if (steps != null && steps.length > 0) {
            final LinearLayout rail = new LinearLayout(this);
            rail.setOrientation(LinearLayout.HORIZONTAL);
            rail.setPadding(MwViews.dp(this, 16), MwViews.dp(this, 12), MwViews.dp(this, 16), 0);
            for (int i = 0; i < steps.length; i++) {
                final TextView chip = MwViews.chip(this, steps[i],
                        i == 0 ? MwViews.accent(this) : MwViews.text3(this));
                final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
                if (i > 0) lp.leftMargin = MwViews.dp(this, 8);
                rail.addView(chip, lp);
            }
            col.addView(rail);
        }
        if (outCol != null) outCol[0] = col;
        return scroll;
    }

    /** 区块 + 卡片（内外边距统一）。 */
    private LinearLayout sectionCard(LinearLayout col, String section, int topDp) {
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(MwViews.dp(this, 16), MwViews.dp(this, topDp), MwViews.dp(this, 16), 0);
        if (section != null && section.length() > 0) {
            final TextView s = MwViews.section(this, section);
            s.setPadding(0, 0, 0, MwViews.dp(this, 8));
            box.addView(s);
        }
        final LinearLayout card = MwViews.card(this);
        box.addView(card);
        col.addView(box);
        return card;
    }

    private TextView formLabel(String text, int topDp) {
        final TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12f);
        com.mineways.ui.MwDefaultFonts.apply(t, 600, false);
        t.setTextColor(MwViews.text2(this));
        t.setPadding(0, MwViews.dp(this, topDp), 0, MwViews.dp(this, 6));
        return t;
    }

    private AutoCompleteTextView dropdown(int id, String hint) {
        final AutoCompleteTextView ac = new AutoCompleteTextView(this);
        ac.setId(id);
        ac.setInputType(android.text.InputType.TYPE_NULL);
        ac.setSingleLine(true);
        MwViews.styleInput(ac, MwViews.style(this));
        ac.setHint(hint);
        ac.setDropDownBackgroundDrawable(MwViews.round(this, MwViews.surfaceHigh(this), 12));
        ac.setOnClickListener(v -> {
            try {
                ac.showDropDown();
            } catch (Throwable ignored) {
            }
        });
        return ac;
    }

    private EditText coordField(int id, String hint) {
        final EditText e = MwViews.input(this, hint);
        e.setId(id);
        e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        e.setGravity(android.view.Gravity.CENTER);
        e.setSingleLine(true);
        e.setPadding(MwViews.dp(this, 6), MwViews.dp(this, 11),
                MwViews.dp(this, 6), MwViews.dp(this, 11));
        return e;
    }

    private LinearLayout.LayoutParams weightLp(float w, int leftDp) {
        final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, w);
        if (leftDp > 0) lp.leftMargin = MwViews.dp(this, leftDp);
        return lp;
    }

    private ProgressBar thinBar() {
        final ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pb.setIndeterminate(true);
        pb.setMinimumHeight(MwViews.dp(this, 5));
        MwViews.styleProgressBar(pb, MwViews.style(this));
        pb.setVisibility(View.GONE);
        return pb;
    }

    /** 坐标轴文字行（X / Y / Z）。 */
    private LinearLayout axisLabels(String[] names) {
        final LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < names.length; i++) {
            final TextView t = new TextView(this);
            t.setText(names[i]);
            t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 10.5f);
            com.mineways.ui.MwDefaultFonts.apply(t, 600, false);
            t.setTextColor(MwViews.text3(this));
            t.setGravity(android.view.Gravity.CENTER);
            row.addView(t, weightLp(1f, i == 0 ? 0 : 8));
        }
        return row;
    }

    // ---------------------------------------------------------------- 存档转模型页

    private ScrollView buildExportPage() {
        final LinearLayout[] holder = new LinearLayout[1];
        final ScrollView scroll = newToolPage("存档转模型",
                "把 Java 版 Minecraft 存档离线导出成带贴图的 OBJ / MTL 模型：选存档 → 框选范围 → 导出。全部计算在本机完成。",
                new String[]{"① 选存档", "② 范围与选项", "③ 导出"}, holder);
        final LinearLayout col = holder[0];

        // ① 存档
        LinearLayout c1 = sectionCard(col, "1 · 存档", 16);
        c1.addView(formLabel("存档目录（含 level.dat）", 0));
        etWorldDir = MwViews.input(this, "点下方「选择存档目录」载入世界");
        etWorldDir.setId(R.id.et_world_dir);
        etWorldDir.setSingleLine(false);
        etWorldDir.setMaxLines(3);
        etWorldDir.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        etWorldDir.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13f);
        c1.addView(etWorldDir);

        final LinearLayout pickRow = new LinearLayout(this);
        pickRow.setOrientation(LinearLayout.HORIZONTAL);
        pickRow.setPadding(0, MwViews.dp(this, 10), 0, 0);
        final TextView pickBtn = MwViews.pillButton(this,
                getString(R.string.btn_pick_world), true, v -> pickWorldLauncher.launch(null));
        pickBtn.setId(R.id.btn_pick_world);
        pickRow.addView(pickBtn, weightLp(1f, 0));
        final TextView toConvert = MwViews.pillButton(this, "基岩版？去转换", false,
                v -> showPage(pageConvert));
        pickRow.addView(toConvert, weightLp(1f, 10));
        c1.addView(pickRow);

        final TextView tip1 = MwViews.body(this,
                "支持 Java / 基岩（需先转 Java）/ 网易加密存档（自动解密）。选目录时请进入存档文件夹，选到含 level.dat 的那一层。",
                MwViews.TEXT_3, 11.5f);
        tip1.setPadding(0, MwViews.dp(this, 10), 0, 0);
        c1.addView(tip1);

        // ② 范围
        LinearLayout c2 = sectionCard(col, "2 · 框选范围", 8);
        final TextView tip2 = MwViews.body(this,
                "粘一坨坐标到任意一格会自动拆分填好（3 个数一组；粘 6 个数两组一起填）。留空按默认 -64 / 319 / 64 处理。",
                MwViews.TEXT_3, 11.5f);
        tip2.setPadding(0, 0, 0, MwViews.dp(this, 4));
        c2.addView(tip2);

        c2.addView(formLabel("起点（最小角）", 10));
        c2.addView(axisLabels(new String[]{"X", "Y", "Z"}));
        final LinearLayout minRow = new LinearLayout(this);
        minRow.setOrientation(LinearLayout.HORIZONTAL);
        minRow.setPadding(0, MwViews.dp(this, 4), 0, 0);
        minRow.addView(coordField(R.id.et_minx, "-64"), weightLp(1f, 0));
        minRow.addView(coordField(R.id.et_miny, "-64"), weightLp(1f, 8));
        minRow.addView(coordField(R.id.et_minz, "-64"), weightLp(1f, 8));
        c2.addView(minRow);

        c2.addView(formLabel("终点（最大角）", 12));
        c2.addView(axisLabels(new String[]{"X", "Y", "Z"}));
        final LinearLayout maxRow = new LinearLayout(this);
        maxRow.setOrientation(LinearLayout.HORIZONTAL);
        maxRow.setPadding(0, MwViews.dp(this, 4), 0, 0);
        maxRow.addView(coordField(R.id.et_maxx, "64"), weightLp(1f, 0));
        maxRow.addView(coordField(R.id.et_maxy, "319"), weightLp(1f, 8));
        maxRow.addView(coordField(R.id.et_maxz, "64"), weightLp(1f, 8));
        c2.addView(maxRow);

        // ③ 选项
        LinearLayout c3 = sectionCard(col, "3 · 输出与选项", 8);
        c3.addView(formLabel("输出格式", 0));
        c3.addView(dropdown(R.id.ac_filetype, "Wavefront OBJ（绝对坐标）"));
        c3.addView(formLabel("面剔除方案", 12));
        c3.addView(dropdown(R.id.ac_cullmode, "标准"));

        final LinearLayout swRow = new LinearLayout(this);
        swRow.setOrientation(LinearLayout.HORIZONTAL);
        swRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        swRow.setPadding(0, MwViews.dp(this, 8), 0, 0);
        final LinearLayout swText = new LinearLayout(this);
        swText.setOrientation(LinearLayout.VERTICAL);
        final TextView swTitle = new TextView(this);
        swTitle.setText("面数简化");
        swTitle.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13.5f);
        com.mineways.ui.MwDefaultFonts.apply(swTitle, 600, false);
        swTitle.setTextColor(MwViews.text(this));
        swText.addView(swTitle);
        final TextView swSub = MwViews.body(this, "合并共面，模型更小、加载更快；细节要求高时关闭。",
                MwViews.TEXT_3, 11.5f);
        swSub.setPadding(0, MwViews.dp(this, 2), 0, 0);
        swText.addView(swSub);
        swRow.addView(swText, weightLp(1f, 0));
        final MaterialSwitch sw = new MaterialSwitch(this);
        sw.setId(R.id.sw_decimate);
        sw.setThumbTintList(android.content.res.ColorStateList.valueOf(MwViews.accent(this)));
        swRow.addView(sw);
        c3.addView(swRow);
        c3.addView(MwViews.divider(this));

        final TextView more = MwViews.body(this,
                "更多选项（分组对象 / 实心树叶 / 焊接边 / 纹理模式 / 维度 / Z 向上 / 旋转 …）在「导出选项」里，改动即保存。",
                MwViews.TEXT_3, 11.5f);
        more.setPadding(0, MwViews.dp(this, 12), 0, 0);
        c3.addView(more);

        // ④ 导出
        LinearLayout c4 = sectionCard(col, "4 · 导出", 8);
        btnExport = MwViews.pillButton(this, getString(R.string.btn_export), true, v -> doExport());
        btnExport.setId(R.id.btn_export);
        btnExport.setGravity(android.view.Gravity.CENTER);
        btnExport.setLayoutParams(new LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        c4.addView(btnExport);

        final LinearLayout opRow = new LinearLayout(this);
        opRow.setOrientation(LinearLayout.HORIZONTAL);
        opRow.setPadding(0, MwViews.dp(this, 10), 0, 0);
        final TextView optBtn = MwViews.pillButton(this, getString(R.string.btn_export_options), false,
                v -> showExportOptionsDialog());
        optBtn.setId(R.id.btn_export_options);
        optBtn.setText("导出选项");
        opRow.addView(optBtn, weightLp(1f, 0));
        final TextView previewBtn = MwViews.pillButton(this, "预览模型（自动贴图）", false,
                v -> showPreviewSourceChooser());
        previewBtn.setId(R.id.btn_preview_model);
        opRow.addView(previewBtn, weightLp(1f, 10));
        c4.addView(opRow);

        final TextView zipBtn = MwViews.pillButton(this, getString(R.string.btn_preview_zip), false,
                v -> pickZip());
        zipBtn.setId(R.id.btn_preview_zip);
        zipBtn.setGravity(android.view.Gravity.CENTER);
        final LinearLayout.LayoutParams zlp = new LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        zlp.topMargin = MwViews.dp(this, 10);
        c4.addView(zipBtn, zlp);

        final TextView tip4 = MwViews.body(this,
                "长按「开始导出」也能打开导出选项。导出在后台任务里执行，切到别的应用不会中断，进度与结果可在「关于 → 快捷入口 → 任务中心」查看。",
                MwViews.TEXT_3, 11.5f);
        tip4.setPadding(0, MwViews.dp(this, 10), 0, 0);
        c4.addView(tip4);

        exportBar = thinBar();
        final LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, MwViews.dp(this, 5));
        blp.topMargin = MwViews.dp(this, 12);
        c4.addView(exportBar, blp);

        tvResult = new TextView(this);
        tvResult.setId(R.id.tv_result);
        tvResult.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12.5f);
        com.mineways.ui.MwDefaultFonts.apply(tvResult, 400, false);
        tvResult.setTextColor(MwViews.text2(this));
        tvResult.setLineSpacing(MwViews.dp(this, 3), 1.3f);
        tvResult.setTextIsSelectable(true);
        tvResult.setText("导出结果会显示在这里。");
        final LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = MwViews.dp(this, 12);
        c4.addView(tvResult, tlp);

        final LinearLayout resRow = new LinearLayout(this);
        resRow.setOrientation(LinearLayout.HORIZONTAL);
        resRow.setPadding(0, MwViews.dp(this, 10), 0, 0);
        final TextView copyRes = MwViews.link(this, "复制结果", v ->
                com.mineways.kit.ShareKit.copy(this, "导出结果", String.valueOf(tvResult.getText())));
        resRow.addView(copyRes);
        final TextView shareRes = MwViews.link(this, "分享结果", v ->
                com.mineways.kit.ShareKit.shareText(this, "分享", "存档导出结果",
                        String.valueOf(tvResult.getText())));
        final LinearLayout.LayoutParams slp2 = new LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        slp2.leftMargin = MwViews.dp(this, 8);
        resRow.addView(shareRes, slp2);
        c4.addView(resRow);

        // 必须保留老布局里的控件 id：onCreate 里用 findViewById(R.id.page_export) 取回它，
        // 缺了 id 会取到 null，随后 showPage() 直接 NPE（2026-12-20 真机崩溃栈）。
        scroll.setId(R.id.page_export);
        return scroll;
    }

    // ---------------------------------------------------------------- 存档格式转换页

    private ScrollView buildConvertPage() {
        final LinearLayout[] holder = new LinearLayout[1];
        final ScrollView scroll = newToolPage("存档格式转换",
                "Java 版 ⇄ 基岩版存档离线互转（内置 Chunker 内核）：选存档 → 选目标格式 → 转换。复制到应用目录里处理，不动原始存档。",
                new String[]{"① 选存档", "② 目标格式", "③ 转换"}, holder);
        final LinearLayout col = holder[0];

        // ① 输入
        LinearLayout c1 = sectionCard(col, "1 · 输入存档", 16);
        c1.addView(formLabel("输入存档目录（含 level.dat）", 0));
        etConvertSrc = MwViews.input(this, "点下方「选择要转换的存档目录」载入存档");
        etConvertSrc.setId(R.id.et_convert_src);
        etConvertSrc.setSingleLine(false);
        etConvertSrc.setMaxLines(3);
        etConvertSrc.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        etConvertSrc.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13f);
        c1.addView(etConvertSrc);

        final TextView pick = MwViews.pillButton(this, getString(R.string.convert_btn_pick_source), true,
                v -> pickConvertLauncher.launch(null));
        pick.setId(R.id.btn_pick_convert_src);
        pick.setGravity(android.view.Gravity.CENTER);
        final LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = MwViews.dp(this, 10);
        c1.addView(pick, plp);

        final TextView tip1 = MwViews.body(this,
                "选目录时进入存档文件夹，选到含 level.dat 与 region/（Java）或 db/（基岩）的那一层。网易加密存档会自动解密副本。",
                MwViews.TEXT_3, 11.5f);
        tip1.setPadding(0, MwViews.dp(this, 10), 0, 0);
        c1.addView(tip1);

        // ② 目标格式
        LinearLayout c2 = sectionCard(col, "2 · 目标格式", 8);
        c2.addView(formLabel("转换为", 0));
        acConvertTarget = dropdown(R.id.ac_convert_target, "目标版本");
        c2.addView(acConvertTarget);
        final TextView tip2 = MwViews.body(this,
                "基岩版存档（db/）请选 Java 版目标；Java 版存档（region/）可反向转基岩版。转换结果输出到应用目录 converted/world。",
                MwViews.TEXT_3, 11.5f);
        tip2.setPadding(0, MwViews.dp(this, 10), 0, 0);
        c2.addView(tip2);

        // ③ 转换
        LinearLayout c3 = sectionCard(col, "3 · 转换", 8);
        btnConvert = MwViews.pillButton(this, getString(R.string.convert_btn_start), true, v -> startConvert());
        btnConvert.setId(R.id.btn_convert);
        btnConvert.setGravity(android.view.Gravity.CENTER);
        btnConvert.setLayoutParams(new LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        c3.addView(btnConvert);

        btnConvertCancel = MwViews.pillButton(this, getString(R.string.convert_btn_cancel), false, v -> {
            convertCancelled.set(true);
            setConvertWorking("正在取消…");
        });
        btnConvertCancel.setId(R.id.btn_convert_cancel);
        btnConvertCancel.setGravity(android.view.Gravity.CENTER);
        btnConvertCancel.setVisibility(View.GONE);
        final LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = MwViews.dp(this, 10);
        c3.addView(btnConvertCancel, clp);

        convertBar = thinBar();
        final LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, MwViews.dp(this, 5));
        blp.topMargin = MwViews.dp(this, 12);
        c3.addView(convertBar, blp);

        tvConvertResult = new TextView(this);
        tvConvertResult.setId(R.id.tv_convert_result);
        tvConvertResult.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12.5f);
        com.mineways.ui.MwDefaultFonts.apply(tvConvertResult, 400, false);
        tvConvertResult.setTextColor(MwViews.text2(this));
        tvConvertResult.setLineSpacing(MwViews.dp(this, 3), 1.3f);
        tvConvertResult.setTextIsSelectable(true);
        tvConvertResult.setText("转换结果会显示在这里。");
        final LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = MwViews.dp(this, 12);
        c3.addView(tvConvertResult, tlp);

        convertActions = new LinearLayout(this);
        convertActions.setOrientation(LinearLayout.HORIZONTAL);
        convertActions.setPadding(0, MwViews.dp(this, 12), 0, 0);
        convertActions.setVisibility(View.GONE);
        final TextView goExport = MwViews.pillButton(this, "去导出模型", true,
                v -> gotoConvertedExport());
        convertActions.addView(goExport, weightLp(1f, 0));
        final TextView openDir = MwViews.pillButton(this, "打开输出目录", false,
                v -> openFolder(convertOutputDir()));
        convertActions.addView(openDir, weightLp(1f, 10));
        c3.addView(convertActions);

        final TextView tip3 = MwViews.body(this,
                "转换在后台运行，可随时取消；完成后可一键带回「存档转模型」继续导出 OBJ。",
                MwViews.TEXT_3, 11.5f);
        tip3.setPadding(0, MwViews.dp(this, 12), 0, 0);
        c3.addView(tip3);

        // 同 page_export：onCreate 靠 R.id.page_convert 取回本页，缺 id 会 NPE。
        scroll.setId(R.id.page_convert);
        return scroll;
    }

    private File convertOutputDir() {
        return new File(new File(getExternalFilesDir(null), "converted"), "world");
    }

    private void gotoConvertedExport() {
        final File out = convertOutputDir();
        if (!new File(out, "level.dat").exists()) {
            com.mineways.kit.FeedbackKit.toast(this, "输出世界还不存在，请先完成一次转换");
            return;
        }
        try {
            currentWorldDir = out;
            if (etWorldDir != null) etWorldDir.setText(out.getAbsolutePath());
            refreshWorldInfo(out.getAbsolutePath());
            showPage(pageExport);
            com.mineways.kit.FeedbackKit.toast(this, "已带入转换结果，可以直接导出 OBJ");
        } catch (Throwable t) {
            com.mineways.kit.FeedbackKit.toast(this, "带入失败：" + t.getMessage());
        }
    }

    private void showPage(ScrollView page) {
        // 防御：任何一页为 null（XML 缺 id / 重建失败）都不能让切页直接 NPE 崩掉
        if (page == null) page = pageWorld;
        if (pageExport != null) pageExport.setVisibility(page == pageExport ? View.VISIBLE : View.GONE);
        if (pageWorld != null) pageWorld.setVisibility(page == pageWorld ? View.VISIBLE : View.GONE);
        if (pageConvert != null) pageConvert.setVisibility(page == pageConvert ? View.VISIBLE : View.GONE);
        if (pageTools != null) pageTools.setVisibility(page == pageTools ? View.VISIBLE : View.GONE);
        if (pageAbout != null) pageAbout.setVisibility(page == pageAbout ? View.VISIBLE : View.GONE);

        // 现在没有「首页」了：所有页面都显示返回箭头（点它 = 退出这个工具，回工具箱）
        MaterialToolbar bar = tBar();
        if (bar.getNavigationIcon() == null) {
            bar.setNavigationIcon(backArrow());
        }
        try {
            bar.setTitle(page == pageExport ? "存档转模型"
                    : page == pageConvert ? "存档格式转换"
                    : page == pageWorld ? "网易存档解密"
                    : page == pageTools ? "快捷工具" : "关于");
        } catch (Throwable ignored) {
        }
        currentPage = page;
    }

    private MaterialToolbar tBar() {
        return findViewById(R.id.toolbar);
    }

    private Drawable backArrow() {
        Drawable d = AppCompatResources.getDrawable(this, R.drawable.ic_back);
        if (d != null) d.setTint(MwViews.text(this));
        return d;
    }

    /** 系统返回键 / 工具栏返回箭头：直接退出，回工具箱。 */
    private void registerBackHandler() {
        tBar().setNavigationOnClickListener(v -> finish());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
            }
        });
    }


    private void openBlockbench(String mode) {
        try {
            Intent i = new Intent(this, BlockbenchActivity.class);
            i.putExtra(BlockbenchActivity.EXTRA_MODE, mode);
            startActivity(i);
        } catch (Throwable t) {
            Toast.makeText(this, "无法打开 Blockbench：" + t.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /** 打开内置小游戏《寂零快跑》（纯静态 HTML5，完全离线，进度存本机）。 */
    private void openMiniGame() {
        try {
            startActivity(new Intent(this, MiniGameActivity.class));
        } catch (Throwable t) {
            Toast.makeText(this, "无法打开小游戏：" + t.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // ================= 快捷工具页 =================

    private void setUpToolsPage() {
        findViewById(R.id.btn_tools_open_exports)
                .setOnClickListener(v -> openFolder(exportDir));
        findViewById(R.id.btn_tools_open_converted)
                .setOnClickListener(v -> openFolder(new File(
                        new File(getExternalFilesDir(null), "converted"), "world")));
        findViewById(R.id.btn_tools_copy_world)
                .setOnClickListener(v -> copyCurrentWorldPath());
        findViewById(R.id.btn_tools_probe)
                .setOnClickListener(v -> probeCurrentWorld());
        findViewById(R.id.btn_tools_bb_docs)
                .setOnClickListener(v -> openExternalUrl("https://www.blockbench.net/wiki"));
        findViewById(R.id.btn_tools_bb_repo)
                .setOnClickListener(v -> openExternalUrl("https://github.com/JannisX11/blockbench"));
    }

    private void refreshToolsStatus() {
        if (currentWorldDir != null) {
            tvToolsStatus.setText("当前存档：" + currentWorldDir.getAbsolutePath());
        } else {
            tvToolsStatus.setText(getString(R.string.tools_no_world));
        }
    }

    private void copyCurrentWorldPath() {
        if (currentWorldDir == null) {
            tvToolsStatus.setText(getString(R.string.tools_no_world));
            return;
        }
        copyToClipboard(currentWorldDir.getAbsolutePath(), "存档路径已复制到剪贴板");
    }

    private void probeCurrentWorld() {
        if (currentWorldDir == null) {
            tvToolsStatus.setText(getString(R.string.tools_no_world));
            return;
        }
        refreshWorldInfo(currentWorldDir.getAbsolutePath());
    }

    private void openFolder(final File dir) {
        if (dir == null || !dir.exists()) {
            Toast.makeText(this, "目录不存在，请先执行一次导出或转换。", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", dir);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, DocumentsContract.Document.MIME_TYPE_DIR);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "打开： " + dir.getAbsolutePath()));
        } catch (Throwable t) {
            copyToClipboard(dir.getAbsolutePath(), "无法打开目录，路径已复制到剪贴板");
        }
    }

    private void openExternalUrl(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Throwable t) {
            Toast.makeText(this, "无法打开链接", Toast.LENGTH_SHORT).show();
        }
    }

    // ================= 转换页 =================

    private void setUpConvertPage() {
        etConvertSrc = findViewById(R.id.et_convert_src);
        acConvertTarget = findViewById(R.id.ac_convert_target);
        tvConvertResult = findViewById(R.id.tv_convert_result);
        btnConvert = findViewById(R.id.btn_convert);
        btnConvertCancel = findViewById(R.id.btn_convert_cancel);

        // 输出格式下拉
        List<ChunkerConverter.OutputFormat> formats;
        try {
            formats = ChunkerConverter.listOutputFormats();
        } catch (Throwable t) {
            setConvertResult("无法加载目标格式：" + t.getMessage());
            formats = null;
        }
        if (formats != null && !formats.isEmpty()) {
            ArrayAdapter<ChunkerConverter.OutputFormat> formatAdapter =
                    new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, formats);
            acConvertTarget.setAdapter(formatAdapter);
            acConvertTarget.setText(formatAdapter.getItem(0).label, false);
            convertTargetId = formatAdapter.getItem(0).id;
            acConvertTarget.setOnItemClickListener((parent, view, pos, id) -> {
                convertTargetId = formatAdapter.getItem(pos).id;
            });
        } else {
            acConvertTarget.setEnabled(false);
        }

        findViewById(R.id.btn_pick_convert_src).setOnClickListener(v -> pickConvertLauncher.launch(null));

        btnConvert.setOnClickListener(v -> startConvert());

        btnConvertCancel.setOnClickListener(v -> {
            convertCancelled.set(true);
            setConvertWorking("正在取消…");
        });

        installCoordinatePaste();
        installExportOptions();
    }

    // ================= 坐标框：粘贴即解析（不用手动一个个输入） =================

    /**
     * 让 6 个坐标框支持"粘贴一坨坐标"并自动分配：
     * 数字键盘的输入过滤器默认会把空格、逗号、X:、括号全部吃掉，所以这里先放宽过滤，
     * 再用【文本变化】和【长按读剪贴板】两条路解析。
     * 支持写法：`0 -60 0`、`-7,-53,-7`、`X: -7 Y: -53 Z: -7`、`(-7, -53, -7)`、
     * `/tp @s -7 -53 -7`、全角标点、`§` 颜色码、小数（向下取整）。
     * 粘 3 个数 → 填"起点"或"终点"（看粘在哪个框）；粘 6 个数 → 同时填两组；随后逐轴自动排序。
     */
    private void installCoordinatePaste() {
        EditText[] fields = {findViewById(R.id.et_minx), findViewById(R.id.et_miny), findViewById(R.id.et_minz),
                findViewById(R.id.et_maxx), findViewById(R.id.et_maxy), findViewById(R.id.et_maxz)};
        for (final EditText f : fields) {
            if (f == null) continue;

            f.setFilters(new InputFilter[]{(source, start, end, dest, dstart, dend) -> {
                StringBuilder sb = new StringBuilder(end - start);
                for (int i = start; i < end; i++) {
                    char c = source.charAt(i);
                    if (isCoordinateChar(c)) sb.append(c);
                }
                if (sb.length() == end - start) return null;   // 没问题，原样放行
                return sb.toString();                            // 丢掉用不到的字符
            }});

            f.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (applyingCoordinates || count < 3) return;   // 逐字输入不处理，避免打断手输
                    String added = s.subSequence(start, start + count).toString();
                    if (parseCoordinateTriples(added).isEmpty()) return;
                    applyPastedCoordinates(f, added);
                }
                @Override public void afterTextChanged(Editable s) { }
            });

            // 长按：直接读剪贴板解析；返回 false 让系统菜单照常弹出，不影响原来的粘贴/全选
            f.setOnLongClickListener(v -> {
                String clip = readClipboardText();
                if (clip != null && !parseCoordinateTriples(clip).isEmpty()) {
                    applyPastedCoordinates(f, clip);
                }
                return false;
            });
        }
    }

    /** 坐标可能用到的字符（数字/正负号/小数点/分隔符/XYZ 前缀/括号/颜色码）。 */
    private static boolean isCoordinateChar(char c) {
        if (c >= '0' && c <= '9') return true;
        if (c >= '０' && c <= '９') return true;
        switch (c) {
            case '+': case '-': case '.': case 'x': case 'X': case 'y': case 'Y': case 'z': case 'Z':
            case ' ': case ',': case ':': case '(': case ')': case '/':
            case '，': case '、': case '：': case '（': case '）': case '－': case '＋': case '　': case '§':
                return true;
            default:
                return false;
        }
    }

    /** 填充 6 个坐标框期间抑制解析，避免递归触发。 */
    private boolean applyingCoordinates = false;

    /** 读取剪贴板首条文本（失败返回 null）。 */
    private String readClipboardText() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm == null) return null;
            ClipData clip = cm.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) return null;
            CharSequence t = clip.getItemAt(0).getText();
            return t == null ? null : t.toString();
        } catch (Throwable t) {
            return null;
        }
    }

    /** 解析并填入坐标框。3 个数按"粘在哪个框"决定填起点还是终点，6 个数两组都填。 */
    private void applyPastedCoordinates(EditText src, String raw) {
        List<int[]> groups = parseCoordinateTriples(raw);
        if (groups.isEmpty()) return;

        EditText minx = findViewById(R.id.et_minx), miny = findViewById(R.id.et_miny), minz = findViewById(R.id.et_minz);
        EditText maxx = findViewById(R.id.et_maxx), maxy = findViewById(R.id.et_maxy), maxz = findViewById(R.id.et_maxz);
        boolean srcIsMax = src != null && (src.getId() == R.id.et_maxx || src.getId() == R.id.et_maxy || src.getId() == R.id.et_maxz);

        int[] a = null, b = null;
        if (groups.size() >= 2) {
            a = groups.get(0);
            b = groups.get(1);
        } else if (srcIsMax) {
            b = groups.get(0);
        } else {
            a = groups.get(0);
        }

        applyingCoordinates = true;
        try {
            if (a != null) {
                minx.setText(String.valueOf(a[0]));
                miny.setText(String.valueOf(a[1]));
                minz.setText(String.valueOf(a[2]));
            }
            if (b != null) {
                maxx.setText(String.valueOf(b[0]));
                maxy.setText(String.valueOf(b[1]));
                maxz.setText(String.valueOf(b[2]));
            }
            normalizeCoordinateRange(minx, miny, minz, maxx, maxy, maxz);
        } finally {
            applyingCoordinates = false;
        }

        StringBuilder msg = new StringBuilder("已填入 ");
        if (a != null) msg.append("起点(").append(a[0]).append(",").append(a[1]).append(",").append(a[2]).append(")");
        if (a != null && b != null) msg.append("  ");
        if (b != null) msg.append("终点(").append(b[0]).append(",").append(b[1]).append(",").append(b[2]).append(")");
        msg.append("；可再粘另一个角点");
        Toast.makeText(this, msg.toString(), Toast.LENGTH_SHORT).show();
    }

    /** 逐轴排序，保证每个轴的 最小 ≤ 最大（粘贴的角点顺序不定）。 */
    private void normalizeCoordinateRange(EditText minx, EditText miny, EditText minz,
                                          EditText maxx, EditText maxy, EditText maxz) {
        EditText[] mins = {minx, miny, minz};
        EditText[] maxs = {maxx, maxy, maxz};
        for (int i = 0; i < 3; i++) {
            int mn = readCoordinate(mins[i], Integer.MIN_VALUE);
            int mx = readCoordinate(maxs[i], Integer.MAX_VALUE);
            if (mn != Integer.MIN_VALUE && mx != Integer.MAX_VALUE && mn > mx) {
                mins[i].setText(String.valueOf(mx));
                maxs[i].setText(String.valueOf(mn));
            }
        }
    }

    private static int readCoordinate(EditText et, int def) {
        try {
            return Integer.parseInt(et.getText().toString().trim());
        } catch (Exception e) {
            return def;
        }
    }

    /**
     * 把任意文本里的数字按 3 个一组解析成坐标组（最多 2 组）。
     * 先去掉颜色码、全角归一、去掉 X:/Y:/Z: 前缀，再抓数字；小数向下取整。
     */
    private static List<int[]> parseCoordinateTriples(String raw) {
        List<int[]> out = new java.util.ArrayList<>();
        if (raw == null) return out;
        String s = raw.replaceAll("\u00a7.", " ");
        s = s.replace('，', ' ').replace('、', ' ').replace('；', ' ')
                .replace('：', ':').replace('（', '(').replace('）', ')')
                .replace('－', '-').replace('＋', '+').replace('　', ' ')
                .replace('．', '.');
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '０' && c <= '９') sb.append((char) ('0' + (c - '０')));
            else sb.append(c);
        }
        s = sb.toString().replaceAll("(?i)\\b[xXyYzZ]\\s*:", " ");

        List<Integer> nums = new java.util.ArrayList<>();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("[-+]?\\d+(?:\\.\\d+)?").matcher(s);
        while (m.find()) {
            try {
                nums.add((int) Math.floor(Double.parseDouble(m.group())));
            } catch (Exception ignored) {
            }
        }
        for (int i = 0; i + 2 < nums.size() && out.size() < 2; i += 3) {
            out.add(new int[]{nums.get(i), nums.get(i + 1), nums.get(i + 2)});
        }
        return out;
    }

    private void setConvertResult(String msg) {
        if (tvConvertResult != null) tvConvertResult.setText(msg);
    }

    private void setConvertWorking(String msg) {
        setConvertResult(msg);
        if (convertBar != null) {
            convertBar.setIndeterminate(true);
            convertBar.setVisibility(View.VISIBLE);
        }
        if (convertActions != null) convertActions.setVisibility(View.GONE);
        btnConvert.setEnabled(false);
        btnConvert.setVisibility(View.GONE);
        btnConvertCancel.setVisibility(View.VISIBLE);
    }

    private void setConvertIdle() {
        if (convertBar != null) convertBar.setVisibility(View.GONE);
        btnConvert.setEnabled(true);
        btnConvert.setVisibility(View.VISIBLE);
        btnConvertCancel.setVisibility(View.GONE);
    }

    private void startConvert() {
        if (convertSourceDir == null) {
            setConvertResult("请先选择要转换的存档目录。");
            return;
        }
        if (convertTargetId == null) {
            setConvertResult("请选择目标格式。");
            return;
        }
        // 后端以 convertSourceDir（选取回调里确定的目录）为准，不依赖输入框的回显文本。
        // 这样即便界面未显示路径，转换也会读取正确的存档目录。
        if (!new File(convertSourceDir, "level.dat").exists()) {
            setConvertResult("所选存档无效（缺少 level.dat）。");
            return;
        }

        convertCancelled.set(false);
        setConvertWorking("正在准备转换（首次使用会解压内置映射，稍等）…");

        File outputDir = new File(new File(getExternalFilesDir(null), "converted"), "world");
        lastConvertDir = outputDir;
        ChunkerConverter.convert(this, convertSourceDir, outputDir,
                convertTargetId,
                new ChunkerConverter.ProgressListener() {
                        @Override
                        public void onProgress(double progress) {
                            final int pct = (int) Math.max(0, Math.min(100, Math.round(progress * 100)));
                            runOnUiThread(() -> {
                                setConvertWorking(String.format("转换进度：%d%%", pct));
                                if (convertBar != null) {
                                    convertBar.setIndeterminate(false);
                                    convertBar.setMax(100);
                                    convertBar.setProgress(pct);
                                }
                            });
                        }

                        @Override
                        public void onSuccess(String message) {
                            runOnUiThread(() -> {
                                setConvertResult(message);
                                setConvertIdle();
                                if (convertActions != null) convertActions.setVisibility(View.VISIBLE);
                            });
                        }

                        @Override
                        public void onFailure(String message) {
                            runOnUiThread(() -> {
                                setConvertIdle();
                                // 转换失败同样落盘 + 复制 + 弹可选中对话框
                                reportConvertFailure(message);
                            });
                        }

                        @Override
                        public void onCancelled() {
                            runOnUiThread(() -> {
                                setConvertResult("转换已取消。");
                                setConvertIdle();
                            });
                        }
                    },
                    () -> convertCancelled.get());
    }

    private void setWorkInProgress(String msg) {
        tvResult.setText(msg);
        btnExport.setEnabled(false);
        btnExport.setAlpha(0.55f);
        if (exportBar != null) {
            exportBar.setIndeterminate(true);
            exportBar.setVisibility(View.VISIBLE);
        }
    }

    private void setWorkDone() {
        if (exportBar != null) exportBar.setVisibility(View.GONE);
        btnExport.setEnabled(true);
        btnExport.setAlpha(1f);
    }

    private void refreshWorldInfoFromCurrent() {
        if (currentWorldDir != null) refreshWorldInfo(currentWorldDir.getAbsolutePath());
    }

    private void refreshWorldInfo(String dir) {
        try {
            String info = probeWorld(dir);
            tvWorldText.setText("存档信息：\n" + info);
        } catch (Throwable t) {
            tvWorldText.setText("读取失败：" + t.getMessage());
        }
    }

    /**
     * 自动识别并就地解密网易版加密存档（SAF 导出页路径）。
     * <p/>
     * 仅在检测到网易 XOR 加密时才会改写文件；普通存档原样跳过，因此不改变现有功能。
     * 解密在后台线程执行，避免阻塞主线程；完成后刷新一次世界信息并提示用户。
     *
     * @param worldDir 存档根目录（含 level.dat）。
     * @param path     用于刷新存档信息的绝对路径（通常即 worldDir）。
     */
    private void decryptNeteaseIfNeeded(final File worldDir, final String path) {
        new Thread(() -> {
            NeteaseDecryptor.Result res;
            try {
                res = NeteaseDecryptor.decrypt(worldDir, null);
            } catch (Throwable t) {
                res = null;
            }
            final NeteaseDecryptor.Result r = res;
            runOnUiThread(() -> {
                if (r == null) return;
                if (r.encrypted && r.success) {
                    tvResult.setText("网易加密存档已解密 " + r.decryptedFiles + " 个文件，可正常使用。");
                    refreshWorldInfo(path);
                } else if (r.encrypted && !r.success) {
                    tvResult.setText("检测到网易加密存档，但解密未完成：" + r.message);
                }
                // r 非加密（普通存档）时不做任何提示，保持原有行为
            });
        }, "netease-decrypt").start();
    }

    private void doExport() {
        String dir = etWorldDir.getText().toString().trim();
        try {
            org.json.JSONObject ev = new org.json.JSONObject();
            ev.put("dir", dir == null ? "" : dir);
            com.mineways.plugin.PluginManager.dispatchEvent(this, "export_before", ev.toString());
        } catch (Throwable ignored) {
        }
        if (TextUtils.isEmpty(dir)) {
            Toast.makeText(this, "请先选择存档目录", Toast.LENGTH_SHORT).show();
            return;
        }
        File wdir = new File(dir);
        if (!new File(wdir, "level.dat").exists()) {
            Toast.makeText(this, "该目录不是有效的存档（缺少 level.dat）", Toast.LENGTH_SHORT).show();
            return;
        }
        // 常见错误提前拦下：基岩版/网易版存档同样有 level.dat，但只有 db/、没有 region/，
        // 直接导出只会得到 "world too old (<Anvil>)"。这里一次说清该走「转换」页。
        if (!new File(wdir, "region").isDirectory() && new File(wdir, "db").isDirectory()) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("这是基岩版存档，不能直接导出 OBJ")
                    .setMessage("检测到 db/ 目录（基岩版特征），且没有 region/ 目录。\n\n"
                            + "请先到「转换」页把这个存档转成 Java 版，再用转出的世界（含 region/）来导出。")
                    .setPositiveButton("去「转换」页", (d, w) -> showPage(pageConvert))
                    .setNegativeButton("取消", null)
                    .show();
            return;
        }

        int minx = parseInt(R.id.et_minx, -64);
        int miny = parseInt(R.id.et_miny, -64);
        int minz = parseInt(R.id.et_minz, -64);
        int maxx = parseInt(R.id.et_maxx, 64);
        int maxy = parseInt(R.id.et_maxy, 319);
        int maxz = parseInt(R.id.et_maxz, 64);
        if (maxx < minx || maxz < minz) {
            Toast.makeText(this, "X/Z 选区范围不正确（起点应小于等于终点）", Toast.LENGTH_SHORT).show();
            return;
        }
        // 常见手误：Y 起点/终点写反（如 Y -53..-60）。以前会静默继续，
        // 这里自动对调并明确告知，避免"导出 0 方块"的困惑。
        // 注意：导出线程的 lambda 会捕获这些值，所以必须是 final（不能改写 miny/maxy 本身）。
        final int y0 = Math.min(miny, maxy);
        final int y1 = Math.max(miny, maxy);
        if (maxy < miny) {
            Toast.makeText(this, "Y 范围写反了，已自动对调为 Y " + y0 + ".." + y1, Toast.LENGTH_LONG).show();
        }
        String fileTypeStr = ((AutoCompleteTextView) findViewById(R.id.ac_filetype))
                .getText().toString();
        int fileType = FILE_TYPE_WAVEFRONT_ABS_OBJ; // 本版本固定 OBJ

        // 面剔除方案：下拉索引 0=标准 1=全显示 2=强剔除
        String cullStr = ((AutoCompleteTextView) findViewById(R.id.ac_cullmode))
                .getText().toString();
        String[] cullModes = getResources().getStringArray(R.array.cull_modes);
        int cullMode = 1; // 默认标准
        for (int i = 0; i < cullModes.length; i++) {
            if (cullModes[i].equals(cullStr)) { cullMode = i; break; }
        }
        // cull_modes 数组：0=标准 1=全显示 2=强 → native 的 cullMode：1=标准 0=全显示 2=强
        int nativeCullMode = (cullMode == 0) ? 1 : ((cullMode == 1) ? 0 : 2);

        // 面数简化：以偏好为唯一权威（导出页开关只是它的镜像，点开关时已即时写回偏好）。
        // 注意：这里不能再把开关状态写回偏好——否则在选项面板里取消勾选后，一导出又会被打开。
        int decimateOn = exportOpts().getBoolean("decimate", false) ? 1 : 0;

        final String outBase = new File(exportDir, "mineways_export").getAbsolutePath();
        setWorkInProgress("正在导出，请稍候（大型模型可能耗时较长）…");

        com.mineways.jobs.JobCenter.submit(new com.mineways.jobs.JobSpec(
                "export_world", "存档导出 · " + wdir.getName(), job -> {
            final String r;
            job.stage("准备导出");
            job.throwIfCancelled();
            // 先清掉上一次导出的产物：否则旧的 .mtl / tex 贴图会被一起打包进 ZIP，
            // 表现为"选了不导出材质，结果还是有材质"（OBJ 本身早已没有 mtllib）。
            cleanPreviousExport(exportDir);
            // 自定义材质包：先在 App 侧把资源包贴图合成一张 terrainExt 图集，再用 terrain= 交给内核 ——
            // 这样「整幅大图（3 张马赛克）」与「单独纹理（每方块一张 PNG）」两条路都会用你的贴图。
            String optsStr = buildExportOptions();
            // 扩展点（同步）：export_options —— 插件可在内核启动前改写选项串（返回 {opts:"…"}）
            String pluginOptsReport = null;
            try {
                com.mineways.plugin.PluginExport.setSandbox(exportDir.getAbsolutePath());
                org.json.JSONObject oe = new org.json.JSONObject();
                oe.put("opts", optsStr);
                oe.put("dir", wdir.getAbsolutePath());
                oe.put("min", new org.json.JSONArray(new int[]{minx, y0, minz}));
                oe.put("max", new org.json.JSONArray(new int[]{maxx, y1, maxz}));
                String ores = com.mineways.plugin.PluginExport.dispatchSync(this, "export_options", oe);
                String merged = com.mineways.plugin.PluginExport.mergeOpts(ores, optsStr);
                if (!merged.equals(optsStr)) {
                    optsStr = merged;
                    pluginOptsReport = com.mineways.plugin.PluginExport.report(ores);
                }
            } catch (Throwable ignored) {
            }
            String packSummary = null;
            if (exportOpts().getBoolean("matpack_on", false)) {
                String packPath = exportOpts().getString("matpack_path", "");
                if (packPath == null || packPath.length() == 0) {
                    packSummary = "[自定义材质] 已开启但还没选资源包：请在「导出选项 → 材质与纹理」里点「选择资源包(.zip)」。";
                } else {
                    File pack = new File(packPath);
                    File texOut = new File(getCacheDir(), "matpack_tex");
                    int unzipped = TextureSwapper.unzipTextures(pack, texOut);
                    File atlas = new File(exportDir, "terrain_custom.png");
                    int slots = nativeBuildTerrain(texOut.getAbsolutePath(), atlas.getAbsolutePath());
                    if (slots >= 0 && atlas.isFile()) {
                        optsStr = optsStr + ";terrain=" + atlas.getAbsolutePath();
                        packSummary = "[自定义材质] 资源包「" + pack.getName() + "」：解出 " + unzipped
                                + " 张贴图，合成图集成功（自定义格子 " + slots
                                + " 个）——整幅大图 / 单独纹理都会使用它。";
                    } else {
                        packSummary = "[自定义材质] 资源包「" + pack.getName() + "」合成图集失败（返回 "
                                + slots + "），本次用原版图集导出。";
                    }
                }
            }
            try {
                r = exportWorld(wdir.getAbsolutePath(), outBase, fileType,
                        minx, y0, minz, maxx, y1, maxz,
                        nativeCullMode, decimateOn, optsStr);
                job.throwIfCancelled();
            } catch (java.util.concurrent.CancellationException ce) {
                runOnUiThread(() -> {
                    tvResult.setText("导出已取消");
                    setWorkDone();
                });
                throw ce;   // 取消不是失败，不能走报错弹窗
            } catch (Throwable t) {
                // 导出外抛异常（如选项数值类型不匹配）也走完整报错通道：
                // 本地报错文件（主通道）+ 剪贴板 + 可长按选中的对话框，并带上堆栈便于定位。
                String msg = "导出异常：" + t + "\n" + android.util.Log.getStackTraceString(t);
                runOnUiThread(() -> {
                    reportExportFailure(msg);
                    setWorkDone();
                });
                return;
            }
            // 原生首行协议：OK files=N / WARN files=N / ERR <code> <name>（后面跟诊断报告）
            // 只有 files>0 才算成功——以前只要不以 ERR 开头就报"导出成功"，
            // 于是 files=0 err=512（没有任何方块）也被显示成成功。
            final boolean coreOk = isExportSuccess(r);
            // 模组转换（默认关）：把选区内的模组方块按上传的模组文件合并进 OBJ/MTL。
            // 这里刻意不看核心是否成功：纯模组选区（一个原版方块都没有）核心会 files=0，
            // 但模组段照样要能导出，能不能落地交给 ModOutput 自己判断。
            String modReport = null;
            boolean modMerged = false;
            if (exportOpts().getBoolean("modconvert", false)) {
                try {
                    java.util.List<Uri> modUris = decodeModUris(exportOpts().getString("mod_uris", ""));
                    if (modUris.isEmpty()) {
                        modReport = "[模组转换] 已开启但未选择模组文件：请在「导出选项 → 模组转换」里点「选择模组文件」。\n";
                    } else {
                        File objF = new File(outBase + ".obj");
                        File mtlF = new File(outBase + ".mtl");
                        File texDir = new File(exportDir, exportOpts().getString("tiledir", "tex"));
                        boolean nf = new File(wdir, "dimensions").isDirectory();
                        int dimV = exportOpts().getInt("dim", 0);
                        if (dimV < 0) dimV = 0;
                        ModOutput.Result mr = ModOutput.run(this, objF, mtlF, texDir, wdir, dimV, nf,
                                minx, y0, minz, maxx, y1, maxz, modUris);
                        modReport = mr.report;
                        modMerged = mr.merged;
                    }
                } catch (Throwable t) {
                    modReport = "[模组转换] 失败：" + t + "（原版导出结果未受影响）\n";
                }
            }
            // 核心没找到任何方块、但模组段合并成功时，这次导出整体算成功——否则纯模组选区会被判"导出失败"，
            // 连 ZIP 也不会发布，用户拿不到任何东西。
            // 自定义材质包：导出完成后把资源包里的同名贴图盖到 tex/ 上（OBJ/MTL 不动，渲染即刻变样）
            String packReport = null;
            if (exportOpts().getBoolean("matpack_on", false)) {
                String packPath = exportOpts().getString("matpack_path", "");
                if (packPath == null || packPath.length() == 0) {
                    packReport = "[自定义材质] 已开启但还没选资源包：请在「导出选项 → 材质与纹理」里点「选择资源包(.zip)」。";
                } else {
                    File texDir2 = new File(exportDir, exportOpts().getString("tiledir", "tex"));
                    TextureSwapper.Result sr = TextureSwapper.apply(texDir2, new File(packPath));
                    packReport = "[自定义材质] " + sr.report();
                }
            }
            // 扩展点（同步）：export_grid / export_texture —— 核心导出与模组合并之后、打包之前，
            // 插件可读写导出目录里的 OBJ / MTL / 贴图（AFF.readFile / writeFile / writeBase64）。
            String pluginExportReport = "";
            try {
                org.json.JSONObject ge = new org.json.JSONObject();
                ge.put("dir", exportDir.getAbsolutePath());
                ge.put("obj", new File(outBase + ".obj").getAbsolutePath());
                ge.put("mtl", new File(outBase + ".mtl").getAbsolutePath());
                ge.put("tex", new File(exportDir, exportOpts().getString("tiledir", "tex")).getAbsolutePath());
                ge.put("ok", coreOk || modMerged);
                ge.put("min", new org.json.JSONArray(new int[]{minx, y0, minz}));
                ge.put("max", new org.json.JSONArray(new int[]{maxx, y1, maxz}));
                String gr = com.mineways.plugin.PluginExport.dispatchSync(this, "export_grid", ge);
                String tr = com.mineways.plugin.PluginExport.dispatchSync(this, "export_texture", ge);
                pluginExportReport = com.mineways.plugin.PluginExport.report(gr, tr);
            } catch (Throwable ignored) {
            }
            final boolean ok = coreOk || modMerged;
            // 创作账本：记一笔真实的模型导出（统计失败绝不影响导出主流程）
            if (ok) {
                com.mineways.stats.CreationLedger.recordResult(this,
                        com.mineways.stats.CreationLedger.K_EXPORT_MODEL,
                        "存档导出 " + fileType + " files>0", true);
            }
            // 成功时把结果（obj/mtl/贴图）打包成 zip 放到用户可见的「下载/MinewaysMobile/」：
            // 否则文件全在 Android/data/... 里，Android 11+ 文件管理器根本进不去，等于拿不到模型。
            final boolean wantZip = exportOpts().getBoolean("zip", true);
            job.throwIfCancelled();
            final String published = (ok && wantZip) ? publishExportZipToDownloads() : null;
            final String report = buildExportReport(r, ok, wdir, minx, y0, minz, maxx, y1, maxz,
                    cullStr, decimateOn)
                    + (modReport != null ? ("\n" + modReport) : "")
                    + (packSummary != null ? ("\n" + packSummary) : "")
                    + (packReport != null ? ("\n" + packReport) : "")
                    + (pluginOptsReport != null ? ("\n" + pluginOptsReport) : "")
                    + (pluginExportReport != null && !pluginExportReport.isEmpty()
                            ? ("\n" + pluginExportReport) : "")
                    + (published != null ? ("\n[已导出 ZIP] " + published + "\n") : "");
            try {
                com.mineways.plugin.PluginExport.clearSandbox();
            } catch (Throwable ignored) {
            }
            // 扩展点：导出完成后广播 export_after（插件可做后处理、通知、统计）
            try {
                org.json.JSONObject ev = new org.json.JSONObject();
                ev.put("ok", ok);
                ev.put("report", report == null ? "" : report);
                if (published != null) ev.put("zip", published);
                com.mineways.plugin.PluginManager.dispatchEvent(this, "export_after", ev.toString());
            } catch (Throwable ignored) {
            }
            job.result(ok ? (published != null ? ("已导出 ZIP：" + published) : "导出完成")
                    : ("导出失败：" + report));
            runOnUiThread(() -> {
                tvResult.setText(report);
                if (ok) {
                    Toast.makeText(ExportActivity.this, "导出完成", Toast.LENGTH_SHORT).show();
                } else {
                    // 失败：写入本地报错文件（主通道）+ 尝试复制剪贴板 + 弹可选中对话框
                    reportExportFailure(report);
                }
                setWorkDone();
            });
                }).detail("Mineways 原生内核 · 切后台不中断，结果可在任务中心查看"));
    }

    /** 导出是否真的产出了文件（只有 files>0 才算成功）。 */
    private static boolean isExportSuccess(String r) {
        if (r == null) return false;
        String first = r.split("\n", 2)[0].trim();
        if (first.startsWith("ERR")) return false;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("files=(\\d+)").matcher(first);
        if (m.find()) {
            try {
                return Integer.parseInt(m.group(1)) > 0;
            } catch (Exception e) {
                return false;
            }
        }
        return first.startsWith("OK") || first.startsWith("WARN");
    }

    /** 组装最终报告：环境/参数上下文 + 原生诊断报告，便于用户整段粘贴反馈。 */
    private String buildExportReport(String nativeResult, boolean ok, File worldDir,
                                     int minx, int miny, int minz, int maxx, int maxy, int maxz,
                                     String cullStr, int decimateOn) {
        StringBuilder sb = new StringBuilder();
        sb.append(ok ? "导出完成\n" : "导出失败\n");
        sb.append("—— 环境信息 ——\n");
        sb.append("[应用] Mineways Mobile ").append(appVersionName()).append('\n');
        sb.append("[系统] Android ").append(android.os.Build.VERSION.RELEASE)
                .append(" (API ").append(android.os.Build.VERSION.SDK_INT).append(")  ")
                .append(java.util.Arrays.toString(android.os.Build.SUPPORTED_ABIS)).append('\n');
        sb.append("[设备] ").append(android.os.Build.MANUFACTURER).append(' ')
                .append(android.os.Build.MODEL).append('\n');
        int dimV = exportOpts().getInt("dim", 0);
        if (dimV < 0) dimV = 0;   // "不选" → 主世界
        String dimStr = dimV == 1 ? "下界" : (dimV == 2 ? "末地" : "主世界");
        sb.append("[参数] 输出=OBJ 绝对坐标 ；框选 X ").append(minx).append("..").append(maxx)
                .append(", Y ").append(miny).append("..").append(maxy)
                .append(", Z ").append(minz).append("..").append(maxz)
                .append(" ；维度=").append(dimStr)
                .append(" ；面剔除=").append(cullStr)
                .append(" ；合并共面=").append(decimateOn != 0 ? "开" : "关").append('\n');
        if (dimV != 0) {
            sb.append("[提示] 当前维度：").append(dimStr)
              .append("。建筑若在别的维度，导出的会是\"另一张地图\"")
              .append("——到「导出选项 → 维度」改对再导。\n");
        }
        sb.append("[世界目录] ").append(worldDir == null ? "?" : worldDir.getAbsolutePath()).append('\n');
        sb.append("—— 原生核心报告 ——\n");
        sb.append(nativeResult == null ? "(空)" : nativeResult.trim()).append('\n');
        sb.append("（以上内容已保存为本地报错文件，也可整段复制粘贴反馈）\n");
        sb.append("—— 提示 ——\n");
        sb.append("点「导出选项」按钮（或长按「开始导出」）可设置：创建分组对象 / 实心树叶 / 焊接所有共享边、")
          .append("肥大块、告示牌翻倍、掏空与超中空、封闭入口、连接零件、删除浮动对象、Z 向上、旋转 0-270°、纹理模式等。\n");
        sb.append("点「预览模型（自动贴图）」可在本机查看刚导出的模型：指尖旋转、双指缩放，可切线框/贴图/自动旋转。\n");
        return sb.toString();
    }

    /** 报错上报结果：展示路径 + 可分享的私有副本。 */
    private static final class ErrorReport {
        String display = "";
        File shareFile = null;
    }

    /** 转换失败的报错上报（与导出共用：文件为主通道 + 剪贴板 + 可选中对话框）。 */
    private void reportConvertFailure(String message) {
        StringBuilder sb = new StringBuilder();
        sb.append("转换失败\n");
        sb.append("—— 环境信息 ——\n");
        sb.append("[应用] Mineways Mobile ").append(appVersionName()).append('\n');
        sb.append("[系统] Android ").append(Build.VERSION.RELEASE)
                .append(" (API ").append(Build.VERSION.SDK_INT).append(")  ")
                .append(java.util.Arrays.toString(Build.SUPPORTED_ABIS)).append('\n');
        sb.append("[设备] ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n');
        sb.append("[源存档] ").append(convertSourceDir == null ? "?" : convertSourceDir.getAbsolutePath()).append('\n');
        sb.append("[目标格式] ").append(convertTargetId == null ? "?" : convertTargetId).append('\n');
        sb.append("—— 报错 ——\n").append(message == null ? "(空)" : message).append('\n');
        sb.append("（以上内容已保存为本地报错文件，也可整段复制粘贴反馈）\n");

        String report = sb.toString();
        ErrorReport out = writeErrorReportFile(report);
        boolean copied = copyToClipboardQuiet(report);
        String shown = report + "\n—— 报错文件 ——\n" + out.display
                + "\n（剪贴板：" + (copied ? "已复制" : "复制未生效，请用上面的文件") + "）\n";
        setConvertResult(shown);
        showExportErrorDialog("转换失败", shown, report, out, copied);
    }

    /**
     * 导出失败的多通道上报：本地文件（主通道）+ 剪贴板 + 可长按选中的对话框。
     * <p>
     * 剪贴板不可靠的原因：Android 10+ 只允许处于前台焦点窗口的应用写剪贴板，
     * 导出耗时较长时用户若切走过应用，写入会静默失败；部分定制系统还会弹"已复制"却不落内容。
     * 所以把"报错文件"作为主通道，剪贴板只当作加速通道。
     */
    private void reportExportFailure(String report) {
        // 创作账本：导出失败记一笔（报错维度，年度总结只取核心指标，不展示失败明细）
        com.mineways.stats.CreationLedger.recordError(this, "存档导出",
                report == null ? "" : report.substring(0, Math.min(120, report.length())));
        ErrorReport out = writeErrorReportFile(report);
        boolean copied = copyToClipboardQuiet(report);
        // 界面只显示"短提示"（协议行 + [原因与处理]）；超长技术报告仍完整写进报错文件并可由按钮复制
        String shown = hintPart(report)
                + "\n—— 报错文件（含完整技术报告）——\n" + out.display + "\n"
                + "（\"再复制一次\"复制的是**完整报告**；" + (copied ? "已复制" : "剪贴板写入未生效") + "）\n";
        tvResult.setText(shown);
        showExportErrorDialog("导出失败", shown, report, out, copied);
    }

    /**
     * 截出"短提示"部分：从开头到完整报告标题为止（协议行 + 环境信息 + [原因与处理]）。
     * 目的：常见错误一眼能看懂该改什么，不必翻超长报告；细节仍在报错文件与复制内容里。
     */
    private static String hintPart(String nativeResult) {
        if (nativeResult == null || nativeResult.trim().isEmpty()) return "(没有收到核心返回内容)";
        String r = nativeResult.trim();
        int cut = r.indexOf("—— 导出诊断报告");
        if (cut > 0) r = r.substring(0, cut).trim();
        if (r.length() > 1400) r = r.substring(0, 1400) + "\n…（完整内容见报错文件）";
        return r;
    }

    /**
     * 把报错写进本地文件。
     * 1) 公共「下载/MinewaysMobile/导出报错/」：文件管理器可见（Android 10+ 走 MediaStore，无需权限）；
     * 2) 应用外部目录 exports/导出报错/：一定能写，且已被 FileProvider 放通，可直接分享给别人。
     */
    private ErrorReport writeErrorReportFile(String report) {
        ErrorReport result = new ErrorReport();
        String name = "报错-" + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date()) + ".log";
        byte[] data;
        try {
            data = report.getBytes(StandardCharsets.UTF_8);
        } catch (Throwable t) {
            data = report.getBytes();
        }

        // 1) 公共下载目录
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Downloads.DISPLAY_NAME, name);
                v.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
                v.put(MediaStore.Downloads.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS + "/MinewaysMobile/导出报错");
                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (uri != null) {
                    try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                        if (os != null) {
                            os.write(data);
                            result.display = "内部存储/Download/MinewaysMobile/导出报错/" + name;
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        } else {
            try {
                File dir = new File(Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_DOWNLOADS), "MinewaysMobile/导出报错");
                if (dir.exists() || dir.mkdirs()) {
                    File f = new File(dir, name);
                    try (OutputStream os = new FileOutputStream(f)) {
                        os.write(data);
                    }
                    result.display = "内部存储/Download/MinewaysMobile/导出报错/" + name;
                }
            } catch (Throwable ignored) {
            }
        }

        // 2) 应用外部目录（一定能写；该目录已在 file_paths.xml 的 exports/ 下，可被分享）
        try {
            File base = getExternalFilesDir(null);
            if (base == null) base = getFilesDir();
            File dir = new File(new File(base, "exports"), "导出报错");
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, name);
            try (OutputStream os = new FileOutputStream(f)) {
                os.write(data);
            }
            result.shareFile = f;
            if (result.display.isEmpty()) {
                result.display = f.getAbsolutePath();
            }
            // 再留一份固定名，方便反复查找
            try {
                File latest = new File(dir, "最近一次报错.log");
                try (OutputStream os = new FileOutputStream(latest)) {
                    os.write(data);
                }
                if (result.shareFile == null) result.shareFile = latest;
            } catch (Throwable ignored) {
            }
        } catch (Throwable t) {
            if (result.display.isEmpty()) result.display = "(报错文件写入失败：" + t + ")";
        }
        return result;
    }

    /** 写剪贴板并回读校验；不抛异常，返回是否确实写进去了。 */
    private boolean copyToClipboardQuiet(String text) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm == null) return false;
            cm.setPrimaryClip(ClipData.newPlainText("MinewaysMobile导出报错", text));
            try {
                ClipData back = cm.getPrimaryClip();
                if (back != null && back.getItemCount() > 0 && back.getItemAt(0).getText() != null) {
                    return back.getItemAt(0).getText().length() == text.length();
                }
            } catch (Throwable ignored) {
                // 部分系统读取剪贴板需要焦点，读不到不代表写失败
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 报错对话框：正文可长按选中，另有"再复制一次 / 分享报错文件"。 */
    private void showExportErrorDialog(final String title, final String shown, final String rawReport,
                                       final ErrorReport out, final boolean copied) {
        try {
            TextView tv = new TextView(this);
            tv.setText(shown);
            tv.setTextIsSelectable(true);
            tv.setTypeface(Typeface.MONOSPACE);
            tv.setTextSize(11f);
            int pad = (int) (14 * getResources().getDisplayMetrics().density);
            tv.setPadding(pad, pad, pad, pad);
            ScrollView sv = new ScrollView(this);
            sv.addView(tv);

            new MaterialAlertDialogBuilder(this)
                    .setTitle(title + (copied ? "（报错已复制并写入文件）" : "（报错已写入文件）"))
                    .setView(sv)
                    .setPositiveButton("再复制一次", (d, w) -> {
                        boolean ok = copyToClipboardQuiet(rawReport);
                        Toast.makeText(ExportActivity.this,
                                ok ? "已复制到剪贴板" : "复制失败，请长按选中文字手动复制",
                                Toast.LENGTH_LONG).show();
                    })
                    .setNeutralButton("分享报错文件", (d, w) -> shareErrorReport(out))
                    .setNegativeButton("关闭", null)
                    .show();
        } catch (Throwable ignored) {
            // 对话框不可用也不影响文件与剪贴板
        }
    }

    /** 把报错文件分享出去（微信/QQ/邮件等）；文件不可用时退回发送路径文本。 */
    private void shareErrorReport(ErrorReport out) {
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            File f = out.shareFile;
            boolean shared = false;
            if (f != null && f.isFile()) {
                try {
                    Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", f);
                    i.setType("text/plain");
                    i.putExtra(Intent.EXTRA_STREAM, uri);
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    shared = true;
                } catch (Throwable ignored) {
                    shared = false;
                }
            }
            if (!shared) {
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, "报错文件位置：" + out.display);
            }
            i.putExtra(Intent.EXTRA_SUBJECT, "Mineways Mobile 导出报错");
            startActivity(Intent.createChooser(i, "分享报错"));
        } catch (Throwable t) {
            Toast.makeText(this, "分享失败：" + t, Toast.LENGTH_LONG).show();
        }
    }

    /**
     * 把导出结果（.obj / .mtl / 贴图）打包成一个 zip，放到用户可见的「下载/MinewaysMobile/」。
     * Android 10+ 走 MediaStore（无需存储权限），8/9 直写公共下载目录；
     * 失败也不影响已完成的导出，只是返回 null。
     *
     * @return 可读位置说明，或 null
     */
    private String publishExportZipToDownloads() {
        File tmpZip = null;
        try {
            if (exportDir == null || !exportDir.isDirectory()) return null;
            File[] files = exportDir.listFiles();
            if (files == null || files.length == 0) return null;

            String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
            String zipName = "mineways_export-" + stamp + ".zip";
            // 先写进应用缓存（MediaStore 需要一次性写入完整文件，不能流式追加）
            tmpZip = new File(getCacheDir(), zipName);
            int entries;
            try (ZipOutputStream zos = new ZipOutputStream(
                    new BufferedOutputStream(new FileOutputStream(tmpZip)))) {
                entries = addDirToZip(zos, exportDir, "");
            }
            if (entries == 0) return null;

            if (!copyOneToDownloads(tmpZip, Environment.DIRECTORY_DOWNLOADS + "/MinewaysMobile")) return null;
            return "内部存储/Download/MinewaysMobile/" + zipName
                    + "（" + entries + " 个文件，" + formatSize(tmpZip.length()) + "）";
        } catch (Throwable t) {
            return null;
        } finally {
            if (tmpZip != null) tmpZip.delete();
        }
    }

    /** 递归把一个目录的文件写进 zip，返回写入的文件数。 */
    private static int addDirToZip(ZipOutputStream zos, File dir, String prefix) throws IOException {
        int count = 0;
        File[] kids = dir.listFiles();
        if (kids == null) return 0;
        for (File f : kids) {
            // 报错日志目录不放进模型包里（它是诊断用的，不属于导出结果）
            if (f.isDirectory() && "导出报错".equals(f.getName())) continue;
            String name = prefix + f.getName();
            if (f.isDirectory()) {
                count += addDirToZip(zos, f, name + "/");
            } else {
                ZipEntry entry = new ZipEntry(name);
                entry.setTime(f.lastModified());
                zos.putNextEntry(entry);
                try (InputStream in = new java.io.FileInputStream(f)) {
                    copyStream(in, zos);
                }
                zos.closeEntry();
                count++;
            }
        }
        return count;
    }

    /**
     * 清掉上一次导出的产物（模型文件 + 贴图目录），避免旧文件污染本次结果。
     * <p>
     * 触发过的真实困惑：先导出过一次"带材质"，再选"不导出材质"重新导出——
     * OBJ 里确实没有 mtllib 了，但旧的 mineways_export.mtl 与 tex/*.png 仍留在目录里，
     * 而打包是整目录递归压缩，于是 ZIP 里"还是有材质"。
     * 只清已知的导出产物，不动「导出报错」日志目录。
     */
    private void cleanPreviousExport(File dir) {
        try {
            if (dir == null || !dir.isDirectory()) return;
            String tile = exportOpts().getString("tiledir", "tex");
            if (tile == null || tile.trim().isEmpty()) tile = "tex";
            tile = tile.trim();
            File[] kids = dir.listFiles();
            if (kids == null) return;
            for (File f : kids) {
                String n = f.getName();
                if (f.isDirectory()) {
                    if (!"导出报错".equals(n) && (n.equals(tile) || n.equals("tex"))) {
                        deleteRecursively(f);
                    }
                    continue;
                }
                String ln = n.toLowerCase(Locale.US);
                if (n.startsWith("mineways_export")
                        || ln.endsWith(".obj") || ln.endsWith(".mtl") || ln.endsWith(".png")
                        || ln.endsWith(".jpg") || ln.endsWith(".jpeg") || ln.endsWith(".mdl")) {
                    f.delete();
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void deleteRecursively(File f) {
        try {
            if (f == null || !f.exists()) return;
            if (f.isDirectory()) {
                File[] kids = f.listFiles();
                if (kids != null) for (File k : kids) deleteRecursively(k);
            }
            f.delete();
        } catch (Throwable ignored) {
        }
    }

    /** 人类可读的体积文本。 */
    private static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    /** 复制单个文件到公共下载目录下的相对路径（MediaStore 或直写）。 */
    private boolean copyOneToDownloads(File src, String relativePath) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Downloads.DISPLAY_NAME, src.getName());
                v.put(MediaStore.Downloads.MIME_TYPE, guessExportMime(src.getName()));
                v.put(MediaStore.Downloads.RELATIVE_PATH, relativePath);
                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (uri == null) return false;
                try (InputStream in = new java.io.FileInputStream(src);
                     OutputStream os = getContentResolver().openOutputStream(uri)) {
                    if (os == null) return false;
                    copyStream(in, os);
                }
                return true;
            }
            String sub = relativePath.startsWith("Download/") ? relativePath.substring("Download/".length()) : relativePath;
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), sub);
            if (!dir.exists() && !dir.mkdirs()) return false;
            try (InputStream in = new java.io.FileInputStream(src);
                 OutputStream os = new FileOutputStream(new File(dir, src.getName()))) {
                copyStream(in, os);
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void copyStream(InputStream in, OutputStream os) throws IOException {
        byte[] buf = new byte[64 * 1024];
        int n;
        while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
        os.flush();
    }

    private static String guessExportMime(String name) {
        String n = name == null ? "" : name.toLowerCase(Locale.US);
        if (n.endsWith(".obj") || n.endsWith(".mtl")) return "text/plain";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        if (n.endsWith(".zip")) return "application/zip";
        return "application/octet-stream";
    }

    // ================= 导出选项（桌面 Mineways 导出对话框的常用项，第一批） =================

    private static final String OPT_PREFS = "export_options";

    private android.content.SharedPreferences exportOpts() {
        android.content.SharedPreferences sp = getSharedPreferences(OPT_PREFS, MODE_PRIVATE);
        normalizeOptionTypes(sp);
        fixLegacyBlockSize(sp);
        return sp;
    }

    /**
     * 1 方块 = 1000 毫米 = 1 个模型单位。给 Blockbench / Prisma3D / Blender / 引擎用的
     * 导出必须是这个尺度，否则导出的模型比默认方块还小。
     */
    private static final float DEFAULT_BLOCK_MM = 1000f;
    /** 旧版面板把桌面的 3D 打印默认值 2 毫米显示成"我们的默认"，误存过一次就小 500 倍。 */
    private static final float LEGACY_PRINT_BLOCK_MM = 2f;
    private static final String BLOCKSIZE_FIXED_KEY = "blocksize_fixed_v1";
    private static boolean sBlockSizeChecked = false;

    /**
     * 一次性纠正被旧面板默认值污染的偏好。
     * <p>
     * 面板里的数字行只在「保存」时写回偏好（见 optNumberRow），而它显示的默认是 2 毫米：
     * 用户只要打开过选项面板并点保存 —— 哪怕一个字段都没动 —— 偏好里就落下 2，
     * 之后每次导出都是 1 方块 0.002 单位。这里只把"恰好等于那个误存的 2"改回正常值，
     * 真想要 2 毫米打印尺度的人改完别的值就不再被触碰；标记位保证只判一次。
     */
    private void fixLegacyBlockSize(android.content.SharedPreferences sp) {
        if (sBlockSizeChecked || sp.getBoolean(BLOCKSIZE_FIXED_KEY, false)) return;
        sBlockSizeChecked = true;
        android.content.SharedPreferences.Editor ed = sp.edit();
        if (Math.abs(sp.getFloat("blocksize", -1f) - LEGACY_PRINT_BLOCK_MM) < 1e-4f) {
            ed.putFloat("blocksize", DEFAULT_BLOCK_MM);
        }
        ed.putBoolean(BLOCKSIZE_FIXED_KEY, true);
        ed.apply();
    }

    /**
     * 统一选项数值类型，杜绝 SharedPreferences 的 ClassCastException。
     * <p>
     * 触发过的真实崩溃：{@code floatercount}（浮动对象最小方块数）由「数字行」用 putFloat 写入，
     * 导出时却用 getInt 读取 → {@code java.lang.Float cannot be cast to java.lang.Integer}。
     * 规则：单选项（mat/rotate/scale/units/physmat）必须是 int；数字行（modelheight/blocksize/
     * cost/hollowthick/floatercount）必须是 float。每次取用前规整一次，老版本存下的数据也会被修正。
     */
    private static void normalizeOptionTypes(android.content.SharedPreferences sp) {
        final String[] intKeys = {"mat", "rotate", "scale", "units", "physmat"};
        final String[] floatKeys = {"modelheight", "blocksize", "cost", "hollowthick", "floatercount"};
        java.util.Map<String, ?> all;
        try {
            all = sp.getAll();
        } catch (Throwable t) {
            return;
        }
        android.content.SharedPreferences.Editor ed = null;
        for (String k : intKeys) {
            Object v = all.get(k);
            if (v instanceof Number && !(v instanceof Integer)) {
                if (ed == null) ed = sp.edit();
                ed.putInt(k, ((Number) v).intValue());
            } else if (v instanceof Boolean) {
                if (ed == null) ed = sp.edit();
                ed.putInt(k, ((Boolean) v) ? 1 : 0);
            }
        }
        for (String k : floatKeys) {
            Object v = all.get(k);
            if (v instanceof Number) {
                float f = ((Number) v).floatValue();
                float c = clampOptionValue(k, f);
                // 类型不对或越界（老版本可能存过 0，会让核心除零）都纠正一次
                if (!(v instanceof Float) || c != f) {
                    if (ed == null) ed = sp.edit();
                    ed.putFloat(k, c);
                }
            }
        }
        if (ed != null) ed.apply();
    }

    /** 组装传给原生核心的选项串：k=v;k=v（键名对应 jni_export.cpp 的 optInt/optRaw），默认值与旧行为一致。 */
    private String buildExportOptions() {
        android.content.SharedPreferences sp = exportOpts();
        StringBuilder sb = new StringBuilder();
        sb.append("mat=").append(radioOrDefault(sp, "mat", 4));          // 单选"不选"→用默认值
        sb.append(";texrgb=").append(sp.getBoolean("texrgb", true) ? 1 : 0);
        sb.append(";texa=").append(sp.getBoolean("texa", true) ? 1 : 0);
        sb.append(";texrgba=").append(sp.getBoolean("texrgba", true) ? 1 : 0);
        String td = sp.getString("tiledir", "tex");
        if (td != null && !td.trim().isEmpty()) sb.append(";tiledir=").append(td.trim());
        sb.append(";rotate=").append(radioOrDefault(sp, "rotate", 0));
        sb.append(";dim=").append(radioOrDefault(sp, "dim", 0));   // 0=主世界 1=下界 2=末地
        sb.append(";zup=").append(sp.getBoolean("zup", false) ? 1 : 0);
        sb.append(";center=").append(sp.getBoolean("center", false) ? 1 : 0);
        sb.append(";decimate=").append(sp.getBoolean("decimate", false) ? 1 : 0);
        sb.append(";borderfaces=").append(sp.getBoolean("borderfaces", true) ? 1 : 0);
        sb.append(";leaves=").append(sp.getBoolean("leaves", false) ? 1 : 0);
        sb.append(";septypes=").append(sp.getBoolean("septypes", true) ? 1 : 0);
        sb.append(";split=").append(sp.getBoolean("split", true) ? 1 : 0);
        sb.append(";groups=").append(sp.getBoolean("groups", true) ? 1 : 0);
        sb.append(";indiv=").append(sp.getBoolean("indiv", false) ? 1 : 0);
        sb.append(";custommtl=").append(sp.getBoolean("custommtl", true) ? 1 : 0);
        sb.append(";fam=").append(sp.getBoolean("fam", true) ? 1 : 0);
        // —— 第二批：3D 打印（默认值与 initViewExportData 逐项一致）——
        sb.append(";scale=").append(radioOrDefault(sp, "scale", 2));          // 2=每个区块毫米（旧默认）
        sb.append(";modelheight=").append(sp.getFloat("modelheight", 100f));
        sb.append(";blocksize=").append(sp.getFloat("blocksize", DEFAULT_BLOCK_MM));
        sb.append(";cost=").append(sp.getFloat("cost", 25f));
        sb.append(";units=").append(radioOrDefault(sp, "units", 0));          // 0=米（旧默认）
        sb.append(";physmat=").append(radioOrDefault(sp, "physmat", 1));      // 1=彩色砂岩（旧默认）
        sb.append(";p3d=").append(sp.getBoolean("p3d", true) ? 1 : 0);        // 1=材质适配 Prisma3D（默认开）
        sb.append(";hollow=").append(sp.getBoolean("hollow", false) ? 1 : 0);
        sb.append(";superhollow=").append(sp.getBoolean("superhollow", false) ? 1 : 0);
        sb.append(";hollowthick=").append(sp.getFloat("hollowthick", 1000f));
        sb.append(";sealentrances=").append(sp.getBoolean("sealentrances", false) ? 1 : 0);
        sb.append(";sealtunnels=").append(sp.getBoolean("sealtunnels", false) ? 1 : 0);
        sb.append(";fillbubbles=").append(sp.getBoolean("fillbubbles", false) ? 1 : 0);
        sb.append(";connectparts=").append(sp.getBoolean("connectparts", false) ? 1 : 0);
        sb.append(";connectcorners=").append(sp.getBoolean("connectcorners", false) ? 1 : 0);
        sb.append(";connectalledges=").append(sp.getBoolean("connectalledges", false) ? 1 : 0);
        sb.append(";deletefloaters=").append(sp.getBoolean("deletefloaters", false) ? 1 : 0);
        sb.append(";floatercount=").append((int) sp.getFloat("floatercount", 16f));   // 数字行存的是 Float，不能 getInt
        sb.append(";meltsnow=").append(sp.getBoolean("meltsnow", false) ? 1 : 0);
        sb.append(";compositeoverlay=").append(sp.getBoolean("compositeoverlay", false) ? 1 : 0);
        sb.append(";fatten=").append(sp.getBoolean("fatten", false) ? 1 : 0);       // 肥大块：块数/面数更少
        sb.append(";doubled=").append(sp.getBoolean("doubled", false) ? 1 : 0);     // 告示牌/花草翻倍（正反各一面）
        sb.append(";mergeflat=").append(sp.getBoolean("mergeflat", false) ? 1 : 0);  // 默认关：保持既有导出结果不变
        sb.append(";showparts=").append(sp.getBoolean("showparts", false) ? 1 : 0);
        sb.append(";showwelds=").append(sp.getBoolean("showwelds", false) ? 1 : 0);
        // 第四批：桌面对话框剩下的几项（默认值＝此前固定行为）
        sb.append(";mdl=").append(sp.getBoolean("mdl", false) ? 1 : 0);
        sb.append(";biome=").append(sp.getBoolean("biome", false) ? 1 : 0);
        sb.append(";exportall=").append(sp.getBoolean("exportall", true) ? 1 : 0);
        sb.append(";cremodel=").append(sp.getBoolean("cremodel", true) ? 1 : 0);
        sb.append(";dbggroups=").append(sp.getBoolean("dbggroups", false) ? 1 : 0);
        sb.append(";dbgwelds=").append(sp.getBoolean("dbgwelds", false) ? 1 : 0);
        return sb.toString();
    }

    /** 打开导出选项面板：显式「导出选项」按钮 + 长按「开始导出」两条入口。 */
    private void installExportOptions() {
        try {
            if (btnExport != null) {
                btnExport.setOnLongClickListener(v -> {
                    showExportOptionsDialog();
                    return true;
                });
            }
            android.view.View optBtn = findViewById(R.id.btn_export_options);
            if (optBtn != null) {
                optBtn.setOnClickListener(v -> showExportOptionsDialog());
            }

            // 「面数简化」的单一数据源修正：
            // 之前导出时会把导出页开关的状态强行写回偏好，导致"在选项面板里取消勾选后，
            // 一导出又被打开"（表现为选项打上了就取消不了）。现在改为：
            //   - 偏好是唯一权威（在选项面板里改、或点这个开关，都写同一份偏好）
            //   - 开关只是镜像：进入页面时按偏好刷新，点击时立即写偏好
            MaterialSwitch swDecimate = findViewById(R.id.sw_decimate);
            if (swDecimate != null) {
                swDecimate.setChecked(exportOpts().getBoolean("decimate", false));
                swDecimate.setOnCheckedChangeListener((v, checked) -> {
                    try {
                        exportOpts().edit().putBoolean("decimate", checked).apply();
                    } catch (Throwable ignored) {
                    }
                });
            }
        } catch (Throwable ignored) {
        }
    }

    // ======================== 导出选项弹窗（重构版） ========================
    // 设计原则：
    // 1. 参数声明式描述，逐项与旧面板一一对应，不丢任何参数与功能；
    // 2. 所有改动即时写入 SharedPreferences（开关、单选、数字、文本一致），无「保存才写回」的暗状态；
    // 3. 全选/全不选/恢复默认原地刷新当前面板内容，不 dismiss 重开、不丢输入、不闪弹窗；
    // 4. matPackLabel 仍为实例字段，供 pickMatPack 回调直接更新。

    private static final int OPT_NONE = ExportOptionSelector.NONE;
    private static final String[] OPT_RADIO_KEYS = {"mat", "rotate", "scale", "units", "physmat", "dim"};
    private static final int[] OPT_RADIO_DEFAULTS = {4, 0, 2, 0, 1, 0};
    private static final Object[][] OPT_BOOL_KEYS = {
            {"p3d", true}, {"texrgb", true}, {"texa", true}, {"texrgba", true}, {"matpack_on", false},
            {"zup", false}, {"center", false},
            {"decimate", false}, {"borderfaces", true}, {"leaves", false}, {"septypes", true},
            {"split", true}, {"groups", true}, {"indiv", false}, {"custommtl", true}, {"fam", true},
            {"fatten", false}, {"doubled", false}, {"mergeflat", false},
            {"hollow", false}, {"superhollow", false}, {"sealentrances", false}, {"sealtunnels", false},
            {"fillbubbles", false}, {"meltsnow", false}, {"connectparts", false},
            {"connectcorners", false}, {"connectalledges", false}, {"deletefloaters", false},
            {"compositeoverlay", false},
            {"dbggroups", false}, {"dbgwelds", false}, {"showparts", false}, {"showwelds", false},
            {"exportall", true}, {"mdl", false}, {"biome", false}, {"cremodel", true}, {"zip", true},
            {"modconvert", false},
    };

    private static int radioOrDefault(android.content.SharedPreferences sp, String key, int def) {
        return ExportOptionSelector.valueOrDefault(sp.getInt(key, def), def);
    }

    private static float clampOptionValue(String key, float v) {
        if (Float.isNaN(v)) return 1f;
        if ("modelheight".equals(key))  return Math.max(0.5f, Math.min(1000f, v));
        if ("blocksize".equals(key))    return Math.max(0.1f, Math.min(10000f, v));
        if ("cost".equals(key))         return Math.max(1f, Math.min(1000000f, v));
        if ("hollowthick".equals(key))  return Math.max(0.1f, Math.min(1000f, v));
        if ("floatercount".equals(key)) return Math.max(0f, Math.min(1000000f, v));
        return v;
    }

    /** 选项预设：0=全不选、1=全选、2=恢复默认（清空偏好回到出厂默认）。 */
    private void applyOptionPreset(android.content.SharedPreferences sp, int mode) {
        android.content.SharedPreferences.Editor ed = sp.edit();
        if (mode == 2) {
            ed.clear();
        } else {
            boolean on = (mode == 1);
            for (Object[] pair : OPT_BOOL_KEYS) {
                ed.putBoolean((String) pair[0], on);
            }
            for (int i = 0; i < OPT_RADIO_KEYS.length; i++) {
                ed.putInt(OPT_RADIO_KEYS[i], on ? OPT_RADIO_DEFAULTS[i] : OPT_NONE);
            }
        }
        ed.apply();
    }

    private static final int OPT_KIND_SW = 0, OPT_KIND_RADIO = 1, OPT_KIND_NUM = 2, OPT_KIND_TEXT = 3, OPT_KIND_ACT = 4;

    private static final class OptSpec {
        int kind;
        String key, label, defStr, actTag;
        boolean defBool;
        float defFloat;
        int[] values;
        String[] labels;
        int defInt;

        static OptSpec sw(String k, String l, boolean d) {
            OptSpec o = new OptSpec(); o.kind = OPT_KIND_SW; o.key = k; o.label = l; o.defBool = d; return o;
        }
        static OptSpec radio(String k, int[] v, String[] l, int d) {
            OptSpec o = new OptSpec(); o.kind = OPT_KIND_RADIO; o.key = k; o.values = v; o.labels = l; o.defInt = d; return o;
        }
        static OptSpec num(String k, String l, float d) {
            OptSpec o = new OptSpec(); o.kind = OPT_KIND_NUM; o.key = k; o.label = l; o.defFloat = d; return o;
        }
        static OptSpec text(String k, String l, String d) {
            OptSpec o = new OptSpec(); o.kind = OPT_KIND_TEXT; o.key = k; o.label = l; o.defStr = d; return o;
        }
        static OptSpec act(String tag, String l) {
            OptSpec o = new OptSpec(); o.kind = OPT_KIND_ACT; o.actTag = tag; o.label = l; return o;
        }
    }

    private static final class OptTabSpec {
        final String title;
        final java.util.List<OptSpec> items = new java.util.ArrayList<>();
        OptTabSpec(String t) { title = t; }
        OptTabSpec add(OptSpec o) { items.add(o); return this; }
    }

    /** 全部分组与参数声明：零重复、全量覆盖（含 40 布尔 / 6 单选 / 5 数字 / 目录名 / 材质包 / 模组按钮）。 */
    private java.util.List<OptTabSpec> buildExportTabs() {
        java.util.List<OptTabSpec> t = new java.util.ArrayList<>();
        t.add(new OptTabSpec("常用")
                .add(OptSpec.radio("dim", new int[]{OPT_NONE, 0, 1, 2},
                        new String[]{"不选（用默认：主世界）", "主世界（Overworld）", "下界（Nether）", "末地（The End）"}, 0))
                .add(OptSpec.radio("rotate", new int[]{OPT_NONE, 0, 90, 180, 270},
                        new String[]{"不选（用默认 0°）", "0°", "90°", "180°", "270°"}, 0))
                .add(OptSpec.sw("decimate", "简化网格（合并共面，面数大幅减少）", false))
                .add(OptSpec.sw("zip", "导出后打包 ZIP 到「下载/MinewaysMobile」", true))
                .add(OptSpec.sw("zup", "将 Z 设为向上方向（而不是 Y）", false))
                .add(OptSpec.sw("center", "围绕原点居中模型", false)));

        t.add(new OptTabSpec("材质")
                .add(OptSpec.radio("mat", new int[]{OPT_NONE, 0, 1, 2, 3, 4},
                        new String[]{"不选（用默认：整幅大图 3 张马赛克）", "不导出材质", "实体材质颜色",
                                "带颜色噪点纹理（大图）", "整幅大图（3 张马赛克）", "单独纹理（每个方块一张 PNG）"}, 4))
                .add(OptSpec.sw("p3d", "适配 Prisma3D（防过曝材质参数）", true))
                .add(OptSpec.sw("texrgb", "纹理输出 RGB", true))
                .add(OptSpec.sw("texa", "纹理输出 Alpha", true))
                .add(OptSpec.sw("texrgba", "纹理输出 RGBA", true))
                .add(OptSpec.text("tiledir", "单独纹理目录名", "tex"))
                .add(OptSpec.sw("matpack_on", "使用自定义材质包（同名贴图覆盖）", false))
                .add(OptSpec.act("matpack", "材质包文件")));

        t.add(new OptTabSpec("几何分块")
                .add(OptSpec.sw("borderfaces", "在边界处创建块面", true))
                .add(OptSpec.sw("leaves", "实心树叶（少一些多边形）", false))
                .add(OptSpec.sw("septypes", "导出不同的类型（按方块类型分开）", true))
                .add(OptSpec.sw("split", "按方块类型分割", true))
                .add(OptSpec.sw("groups", "创建分组对象", true))
                .add(OptSpec.sw("indiv", "导出单个块", false))
                .add(OptSpec.sw("custommtl", "自定义材质", true))
                .add(OptSpec.sw("fam", "每个系列的材料", true))
                .add(OptSpec.sw("fatten", "肥大块（相邻同类合并成大块）", false))
                .add(OptSpec.sw("doubled", "花草/告示牌翻倍（正反各一面）", false))
                .add(OptSpec.sw("mergeflat", "合并平面块（草径等平顶块）", false)));

        t.add(new OptTabSpec("打印·尺寸")
                .add(OptSpec.radio("scale", new int[]{OPT_NONE, 0, 1, 2, 3},
                        new String[]{"不选（用默认：每个区块毫米）", "按高度（厘米）",
                                "根据材料壁厚最小化尺寸", "每个区块（毫米）", "目标成本"}, 2))
                .add(OptSpec.num("modelheight", "模型高度（厘米）", 100f))
                .add(OptSpec.num("blocksize", "每个区块（毫米）", DEFAULT_BLOCK_MM))
                .add(OptSpec.num("cost", "目标成本", 25f))
                .add(OptSpec.radio("units", new int[]{OPT_NONE, 0, 1, 2, 3},
                        new String[]{"不选（用默认：米）", "米", "厘米", "毫米", "英寸"}, 0))
                .add(OptSpec.radio("physmat", new int[]{OPT_NONE, 0, 1, 13},
                        new String[]{"不选（用默认：彩色砂岩）", "白色强韧材料", "彩色砂岩（默认）", "自定义材料"}, 1)));

        t.add(new OptTabSpec("打印·结构")
                .add(OptSpec.sw("hollow", "掏空模型底部（省料）", false))
                .add(OptSpec.sw("superhollow", "超中空（更激进地掏空）", false))
                .add(OptSpec.num("hollowthick", "掏空壁厚（毫米）", 2f))
                .add(OptSpec.sw("sealentrances", "封闭入口", false))
                .add(OptSpec.sw("sealtunnels", "填充模型基础中孤立的隧道", false))
                .add(OptSpec.sw("fillbubbles", "填充气泡", false))
                .add(OptSpec.sw("meltsnow", "融化雪块（使结构坚固）", false))
                .add(OptSpec.sw("connectparts", "连接共享一条边的零件", false))
                .add(OptSpec.sw("connectcorners", "连接转角提示", false))
                .add(OptSpec.sw("connectalledges", "焊接所有共享边（最激进）", false))
                .add(OptSpec.sw("deletefloaters", "删除浮动对象（树和过小的块）", false))
                .add(OptSpec.num("floatercount", "浮动对象最小方块数", 16f))
                .add(OptSpec.sw("compositeoverlay", "创建复合叠加面", false)));

        t.add(new OptTabSpec("导出与调试")
                .add(OptSpec.sw("exportall", "导出较少、详细的块（小装饰方块）", true))
                .add(OptSpec.sw("mdl", "导出 MDL（额外生成 .mdl 文件）", false))
                .add(OptSpec.sw("biome", "在出口区域的中心使用生物群系", false))
                .add(OptSpec.sw("cremodel", "只创建文件本身（保留 .obj/.mtl）", true))
                .add(OptSpec.sw("modconvert", "开启模组转换（仅支持绝对坐标 OBJ）", false))
                .add(OptSpec.act("modjar", "模组文件"))
                .add(OptSpec.sw("dbggroups", "调试：不同颜色显示浮动部件", false))
                .add(OptSpec.sw("dbgwelds", "调试：明亮颜色显示焊接块", false))
                .add(OptSpec.sw("showparts", "调试：用颜色标出零件", false))
                .add(OptSpec.sw("showwelds", "调试：用颜色标出焊接块", false)));
        return t;
    }

    private static String formatOptNumber(float f) {
        if (f == Math.round(f)) return String.valueOf((long) f);
        return String.valueOf(f);
    }

    /** 顶部胶囊分段条 */
    private void renderExportTabsBar(LinearLayout bar, java.util.List<OptTabSpec> tabs, int[] sel,
                                     Runnable onSwitch, android.content.SharedPreferences sp, LinearLayout body) {
        bar.removeAllViews();
        boolean weui = "weui".equalsIgnoreCase(com.mineways.plugin.PluginUi.styleStr(this, "dialog", "style", ""));
        int accent = weui ? dlgColorToken("accent", 0xFF07C160) : com.mineways.ui.MwViews.accent(this);
        int fg = com.mineways.ui.MwViews.isDark(this) ? 0xFFDDDDDD : 0xFF333333;
        int idleBg = com.mineways.ui.MwViews.isDark(this) ? 0xFF2C2C2C : 0xFFF2F2F2;
        int padV = (int) (8 * getResources().getDisplayMetrics().density);
        int padH = (int) (14 * getResources().getDisplayMetrics().density);
        for (int i = 0; i < tabs.size(); i++) {
            final int idx = i;
            boolean on = (i == sel[0]);
            TextView tv = new TextView(this);
            tv.setText(tabs.get(i).title);
            tv.setTextSize(13);
            tv.setTypeface(on ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            tv.setGravity(android.view.Gravity.CENTER);
            tv.setTextColor(on ? android.graphics.Color.WHITE : fg);
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setColor(on ? accent : idleBg);
            g.setCornerRadius(16 * getResources().getDisplayMetrics().density);
            tv.setBackground(g);
            tv.setPadding(padH, padV, padH, padV);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = (int) (6 * getResources().getDisplayMetrics().density);
            bar.addView(tv, lp);
            tv.setOnClickListener(v -> {
                sel[0] = idx;
                renderExportTabsBar(bar, tabs, sel, onSwitch, sp, body);
                onSwitch.run();
            });
        }
    }

    private int dlgColorToken(String key, int def) {
        try {
            String s = com.mineways.plugin.PluginUi.styleStr(this, "dialog", key, "");
            return s == null || s.isEmpty() ? def : android.graphics.Color.parseColor(s);
        } catch (Throwable t) { return def; }
    }

    /** 渲染当前选中分组的内容卡片 */
    private void renderExportTabBody(LinearLayout body, OptTabSpec tab, android.content.SharedPreferences sp) {
        body.removeAllViews();
        boolean weui = "weui".equalsIgnoreCase(com.mineways.plugin.PluginUi.styleStr(this, "dialog", "style", ""));
        int fg = weui ? (com.mineways.ui.MwViews.isDark(this) ? 0xFFE5E5E5 : 0xFF191919) : com.mineways.ui.MwViews.text(this);
        int sub = weui ? (com.mineways.ui.MwViews.isDark(this) ? 0xFF9A9A9A : 0xFF808080) : com.mineways.ui.MwViews.text2(this);
        int accent = dlgColorToken("accent", 0xFF07C160);
        int padH = (int) (14 * getResources().getDisplayMetrics().density);

        LinearLayout card = com.mineways.ui.MwViews.card(this);
        card.setPadding(padH, 0, padH, 0);
        for (int i = 0; i < tab.items.size(); i++) {
            if (i > 0) {
                View line = new View(this);
                line.setBackgroundColor(com.mineways.ui.MwViews.hairline(this));
                card.addView(line, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
            }
            card.addView(buildExportOptRow(tab.items.get(i), sp, fg, sub, accent, body));
        }
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.topMargin = (int) (8 * getResources().getDisplayMetrics().density);
        body.addView(card, clp);
    }

    private View buildExportOptRow(final OptSpec item, final android.content.SharedPreferences sp,
                                   int fg, int sub, int accent, final LinearLayout body) {
        int dpV = (int) (10 * getResources().getDisplayMetrics().density);
        if (item.kind == OPT_KIND_SW) {
            final LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding(0, dpV, 0, dpV);
            TextView tv = new TextView(this);
            tv.setText(item.label);
            tv.setTextSize(14);
            tv.setTextColor(fg);
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(tv);
            final android.widget.Switch sw = new android.widget.Switch(this);
            sw.setChecked(sp.getBoolean(item.key, item.defBool));
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            slp.leftMargin = dpV;
            row.addView(sw, slp);
            sw.setOnCheckedChangeListener((v, c) -> {
                sp.edit().putBoolean(item.key, c).apply();
                if ("decimate".equals(item.key)) {
                    MaterialSwitch msw = findViewById(R.id.sw_decimate);
                    if (msw != null) msw.setChecked(c);
                }
            });
            row.setOnClickListener(v -> sw.performClick());
            return row;
        }
        if (item.kind == OPT_KIND_RADIO) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding(0, dpV, 0, dpV);
            TextView tv = new TextView(this);
            tv.setText(item.label);
            tv.setTextSize(14);
            tv.setTextColor(fg);
            row.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            final TextView valTv = new TextView(this);
            valTv.setTextSize(13);
            valTv.setTextColor(accent);
            int stored = sp.getInt(item.key, item.defInt);
            int curIdx = ExportOptionSelector.indexForStored(item.values, stored, item.defInt);
            valTv.setText(curIdx >= 0 && curIdx < item.labels.length ? item.labels[curIdx] : item.labels[0]);
            row.addView(valTv);
            TextView arrow = new TextView(this);
            arrow.setText(" ›");
            arrow.setTextSize(16);
            arrow.setTextColor(sub);
            row.addView(arrow);

            row.setClickable(true);
            row.setOnClickListener(v -> {
                // WeUI 风格单选列表：直接列出全部选项，选中即写盘
                String[] labels = item.labels;
                int checkedNow = ExportOptionSelector.indexForStored(item.values, sp.getInt(item.key, item.defInt), item.defInt);
                androidx.appcompat.app.AlertDialog pick = new MaterialAlertDialogBuilder(this)
                        .setTitle(item.label)
                        .setSingleChoiceItems(labels, Math.max(0, checkedNow), (d, which) -> {
                            if (which >= 0 && which < item.values.length) {
                                sp.edit().putInt(item.key, ExportOptionSelector.valueAt(item.values, which)).apply();
                                valTv.setText(labels[which]);
                            }
                            d.dismiss();
                        })
                        .setNegativeButton("取消", null)
                        .create();
                pick.show();
                try { com.mineways.ui.MwViews.styleDialog(pick); } catch (Throwable ignored) {}
            });
            return row;
        }
        if (item.kind == OPT_KIND_NUM || item.kind == OPT_KIND_TEXT) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding(0, dpV, 0, dpV);
            TextView tv = new TextView(this);
            tv.setText(item.label);
            tv.setTextSize(14);
            tv.setTextColor(fg);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            tlp.rightMargin = dpV;
            row.addView(tv, tlp);
            final EditText et = new EditText(this);
            et.setSingleLine(true);
            et.setTextSize(14);
            if (item.kind == OPT_KIND_NUM) {
                et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
                et.setText(formatOptNumber(sp.getFloat(item.key, item.defFloat)));
            } else {
                et.setText(sp.getString(item.key, item.defStr));
            }
            et.setSelection(et.getText().length());
            et.addTextChangedListener(new android.text.TextWatcher() {
                public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                public void onTextChanged(CharSequence s, int a, int b, int c) {}
                public void afterTextChanged(android.text.Editable e) {
                    if (item.kind == OPT_KIND_NUM) {
                        try {
                            float v = Float.parseFloat(e.toString().trim());
                            sp.edit().putFloat(item.key, clampOptionValue(item.key, v)).apply();
                        } catch (Throwable ignored) {}
                    } else {
                        sp.edit().putString(item.key, e.toString()).apply();
                    }
                }
            });
            row.addView(et, new LinearLayout.LayoutParams((int) (104 * getResources().getDisplayMetrics().density),
                    LinearLayout.LayoutParams.WRAP_CONTENT));
            return row;
        }
        if ("matpack".equals(item.actTag)) {
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(0, dpV, 0, dpV);
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(android.view.Gravity.CENTER_VERTICAL);
            matPackLabel = new TextView(this);
            String pn = sp.getString("matpack_name", "");
            matPackLabel.setText(pn.length() == 0 ? "未选择资源包" : ("当前：" + pn));
            matPackLabel.setTextSize(13);
            matPackLabel.setTextColor(sub);
            matPackLabel.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            r.addView(matPackLabel);
            android.widget.Button bp = new android.widget.Button(this);
            bp.setText("选择资源包");
            bp.setTextSize(12.5f);
            bp.setAllCaps(false);
            bp.setOnClickListener(v -> pickMatPack());
            r.addView(bp);
            box.addView(r);
            TextView hint = new TextView(this);
            hint.setText("同名贴图覆盖，对不上保持原版");
            hint.setTextSize(11.5f);
            hint.setTextColor(sub);
            box.addView(hint);
            return box;
        }
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(0, dpV, 0, dpV);
        final TextView label = new TextView(this);
        label.setText("模组文件（已选 " + modUriCount() + " 个）");
        label.setTextSize(14);
        label.setTextColor(fg);
        row.addView(label, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        android.widget.Button bm = new android.widget.Button(this);
        bm.setText("选择文件");
        bm.setTextSize(12.5f);
        bm.setAllCaps(false);
        bm.setOnClickListener(v -> {
            try { pickModLauncher.launch(new String[]{"*/*"}); }
            catch (Throwable t) { Toast.makeText(this, "打不开文件选择器：" + t, Toast.LENGTH_SHORT).show(); }
        });
        row.addView(bm);
        return row;
    }

    /** 导出选项（更多配置）弹窗：分段页签 + 紧凑卡片行 + 即时写盘，全参数保留。 */
    private void showExportOptionsDialog() {
        fixLegacyBlockSize(exportOpts());
        normalizeOptionTypes(exportOpts());
        final android.content.SharedPreferences sp = exportOpts();
        final java.util.List<OptTabSpec> tabs = buildExportTabs();
        final int[] sel = {0};

        android.widget.ScrollView tabsScroll = new android.widget.ScrollView(this);
        tabsScroll.setHorizontalScrollBarEnabled(false);
        final LinearLayout tabsBar = new LinearLayout(this);
        tabsBar.setOrientation(LinearLayout.HORIZONTAL);
        final android.widget.HorizontalScrollView hsv = new android.widget.HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.addView(tabsBar);

        LinearLayout quick = new LinearLayout(this);
        quick.setOrientation(LinearLayout.HORIZONTAL);
        quick.setGravity(android.view.Gravity.CENTER_VERTICAL);
        String[] ql = {"全不选", "全选", "恢复默认"};
        for (int i = 0; i < ql.length; i++) {
            final int mode = i;
            android.widget.Button b = new android.widget.Button(this);
            b.setText(ql[i]);
            b.setTextSize(12);
            b.setAllCaps(false);
            b.setMinHeight(0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = (int) (6 * getResources().getDisplayMetrics().density);
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> {
                applyOptionPreset(sp, mode);
                renderExportTabBody(bodyRef, tabs.get(sel[0]), sp);
                Toast.makeText(this, mode == 2 ? "已恢复默认" : (mode == 1 ? "已全选" : "已全不选"), Toast.LENGTH_SHORT).show();
            });
            quick.addView(b);
        }

        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        bodyRef = body;
        renderExportTabBody(body, tabs.get(sel[0]), sp);
        renderExportTabsBar(tabsBar, tabs, sel, () -> renderExportTabBody(body, tabs.get(sel[0]), sp), sp, body);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (10 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad / 2, pad, pad);
        hsv.setPadding(pad, 0, pad, 0);
        root.addView(hsv);
        LinearLayout qwrap = new LinearLayout(this);
        qwrap.setPadding(pad, (int) (6 * getResources().getDisplayMetrics().density), pad, 0);
        qwrap.addView(quick);
        root.addView(qwrap);
        final android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.setPadding(pad, 0, pad, 0);
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (int) (360 * getResources().getDisplayMetrics().density)));

        androidx.appcompat.app.AlertDialog d = new MaterialAlertDialogBuilder(this)
                .setTitle("导出选项")
                .setView(root)
                .setPositiveButton("完成", null)
                .setNegativeButton("恢复默认", null)
                .create();
        d.setOnShowListener(dlg -> {
            android.widget.Button ok = d.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE);
            android.widget.Button neu = d.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE);
            if (ok != null) ok.setOnClickListener(v -> {
                d.dismiss();
                Toast.makeText(this, "已保存，下次导出生效", Toast.LENGTH_SHORT).show();
            });
            if (neu != null) neu.setOnClickListener(v -> {
                applyOptionPreset(sp, 2);
                renderExportTabBody(body, tabs.get(sel[0]), sp);
                Toast.makeText(this, "已恢复默认", Toast.LENGTH_SHORT).show();
            });
        });
        d.show();
        try { com.mineways.ui.MwViews.styleDialog(d); } catch (Throwable ignored) {}
    }

    /** 应用版本号（失败返回 ?）。 */
    private String appVersionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Throwable t) {
            return "?";
        }
    }

    private int parseInt(int resId, int def) {
        EditText et = findViewById(resId);
        try { return Integer.parseInt(et.getText().toString().trim()); }
        catch (Exception e) { return def; }
    }

    private void fail(String msg) {
        tvResult.setText("出错了：" + msg);
        setWorkDone();
    }

    // 导出/转换报错时，自动把错误信息复制到系统剪贴板，便于用户直接粘贴反馈。
    // 该方法可能被后台线程调用，Toast 必须切回主线程，否则会抛
    // "Can't toast on a thread that has not called Looper.prepare()"。
    private void copyToClipboard(String msg) {
        copyToClipboard(msg, "导出报错，错误信息已复制到剪贴板");
    }

    private void copyToClipboard(final String msg, final String toastMsg) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("MinewaysExportError", msg));
            }
        } catch (Throwable ignored) {
            // 剪贴板不可用时静默失败，不影响导出流程
        }
        // Toast 只在主线程显示，避免后台线程崩溃
        runOnUiThread(() -> {
            try {
                Toast.makeText(this, toastMsg, Toast.LENGTH_LONG).show();
            } catch (Throwable ignored) {
            }
        });
    }

    // ---- 递归复制 DocumentFile 树 ----
    private int copyTree(DocumentFile dir, File toDir) throws IOException {
        int count = 0;
        DocumentFile[] kids = dir.listFiles();
        if (kids == null) return 0;
        for (DocumentFile k : kids) {
            String name = safeName(k.getName());
            if (TextUtils.isEmpty(name)) continue;
            File target = new File(toDir, name);
            if (k.isDirectory()) {
                if (!target.mkdirs()) continue;
                count += copyTree(k, target);
            } else if (k.isFile()) {
                if (copyFile(k.getUri(), target)) count++;
            }
        }
        return count;
    }

    private boolean copyFile(Uri uri, File target) {
        try (InputStream in = new BufferedInputStream(
                getContentResolver().openInputStream(uri));
             OutputStream out = new BufferedOutputStream(
                     new FileOutputStream(target))) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private String safeName(String s) {
        if (s == null) return "";
        s = s.replace("/", "_").replace("\\", "_").replace(":", "_");
        return s;
    }

    private File findLevelDat(File dir) {
        File[] kids = dir.listFiles();
        if (kids == null) return null;
        for (File k : kids) {
            if (k.isDirectory()) {
                File r = findLevelDat(k);
                if (r != null) return r;
            } else if (k.getName().equals("level.dat")) {
                return k;
            }
        }
        return null;
    }

    private void deleteRecursive(File f) {
        if (f == null) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteRecursive(k);
        }
        f.delete();
    }

    // ================= Shizuku 提权导入 =================

    private void registerShizukuPermissionListener() {
        try {
            Shizuku.addRequestPermissionResultListener((requestCode, grantResult) -> {
                runOnUiThread(() -> {
                    if (grantResult == 0) {
                        updateShizukuStatus();
                        Toast.makeText(this, "Shizuku 已授权", Toast.LENGTH_SHORT).show();
                        // 授权成功后直接列出基岩版世界
                        listBedrockWorldsAndPrompt();
                    } else {
                        tvShizukuStatus.setText("Shizuku 授权被拒绝。");
                    }
                });
            });
        } catch (Throwable t) {
            tvShizukuStatus.setText("Shizuku 不可用：" + t.getMessage());
        }
    }

    private void updateShizukuStatus() {
        boolean ready = false;
        try { ready = ShizukuWorldImporter.isReady(); }
        catch (Throwable ignored) {}
        if (tvShizukuStatus == null) return;
        if (ready) tvShizukuStatus.setText("Shizuku 已就绪，可导入基岩版存档。");
        else tvShizukuStatus.setText("Shizuku 未授权。点击按钮申请授权后，可读取 Minecraft 私有存档目录。");
    }

    private void onShizukuImportClick() {
        boolean ready;
        try { ready = ShizukuWorldImporter.isReady(); }
        catch (Throwable t) { ready = false; }
        if (ready) {
            listBedrockWorldsAndPrompt();
            return;
        }
        tvShizukuStatus.setText("正在申请 Shizuku 授权…");
        ShizukuWorldImporter.requestPermission(new ShizukuWorldImporter.Callback() {
            @Override
            public void onResult(String message) {
                runOnUiThread(() -> updateShizukuStatus());
            }
        });
    }

    private void listBedrockWorldsAndPrompt() {
        tvShizukuStatus.setText("正在列出基岩版存档…");
        new Thread(() -> {
            final List<String> worlds = ShizukuWorldImporter.listBedrockWorlds();
            runOnUiThread(() -> {
                if (worlds == null || worlds.isEmpty()) {
                    tvShizukuStatus.setText("未找到基岩版存档目录（检查 /Android/data/com.mojang.minecraftpe/）。");
                    return;
                }
                String[] items = worlds.toArray(new String[0]);
                new MaterialAlertDialogBuilder(this)
                        .setTitle("选择要导入的基岩版存档")
                        .setItems(items, (d, w) -> importBedrockWorld(items[w]))
                        .setNegativeButton("取消", null)
                        .show();
            });
        }).start();
    }

    private void importBedrockWorld(final String srcDir) {
        tvShizukuStatus.setText("正在复制存档到应用私有目录…");
        new Thread(() -> {
            ShizukuWorldImporter.importWorld(this, srcDir, new ShizukuWorldImporter.Callback() {
                @Override
                public void onResult(final String message) {
                    runOnUiThread(() -> {
                        if (message.startsWith("OK:")) {
                            String path = message.substring(3);
                            currentWorldDir = new File(path);
                            etWorldDir.setText(path);
                            tvShizukuStatus.setText("已导入：" + path);
                            tvResult.setText("已通过 Shizuku 导入存档，可开始导出。");
                            refreshWorldInfo(path);
                            showPage(pageExport);
                        } else {
                            tvShizukuStatus.setText("导入失败：" + message);
                        }
                    });
                }
            });
        }).start();
    }

    // ================= 网易版存档：扫描 → 解密 → 导出到下载目录 =================
    // 「世界信息」页的重定位实现：该页的职责就是"通过权限找到网易版存档 → 解密 → 输出到下载目录"。
    // 扫描分三层：① 直读（能读到就扫）② Shizuku 提权（Android 11+ 对 /Android/data 的强制隔离）
    // ③ 手动指定文件夹（SAF）。解密只作用于副本（Android/media 临时区），绝不改动玩家原存档。

    /** 当前选中的待导出存档（null 表示未选）。 */
    private NeteaseWorldScanner.World selectedWorld;

    /** 手动指定存档文件夹（SAF），可直接读到用户可见位置。 */
    private final ActivityResultLauncher<Uri> pickNeteaseTreeLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocumentTree(), uri -> {
                if (uri == null) return;
                try {
                    getContentResolver().takePersistableUriPermission(uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Throwable ignored) {
                }
                exportNeteaseFromTree(uri);
            });

    private void setUpNeteasePage() {
        try {
            findViewById(R.id.btn_world_scan).setOnClickListener(v -> startNeteaseScan(false));
            findViewById(R.id.btn_world_scan_shizuku).setOnClickListener(v -> startNeteaseScan(true));
            findViewById(R.id.btn_world_pick).setOnClickListener(v -> {
                try {
                    pickNeteaseTreeLauncher.launch(null);
                } catch (Throwable t) {
                    tvShizukuStatus.setText("无法打开文件选择器：" + t.getMessage());
                }
            });
            findViewById(R.id.btn_world_export).setOnClickListener(v -> exportSelectedNeteaseWorld());
            findViewById(R.id.btn_world_open_download).setOnClickListener(v -> openNeteaseDownloads());
        } catch (Throwable ignored) {
        }
        updateNeteaseButtons();
    }

    /** 扫描网易版存档；useShizuku 为真时先确保 Shizuku 已授权再扫。 */
    private void startNeteaseScan(final boolean useShizuku) {
        // Android 8~12：直读公共目录需要读权限；缺权限时先申请（拒绝也不阻断，
        // 扫描会自动跳过读不到的目录，用户仍可走 Shizuku 或手动指定）。
        try {
            if (Build.VERSION.SDK_INT <= 32
                    && checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                com.mineways.plugin.PluginHooks.requestPermission(this,
                        new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE}, 2801);
            }
        } catch (Throwable ignored) {
        }
        if (useShizuku) {
            boolean ready;
            try {
                ready = ShizukuWorldImporter.isReady();
            } catch (Throwable t) {
                ready = false;
            }
            if (!ready) {
                tvShizukuStatus.setText(R.string.shizuku_requesting);
                ShizukuWorldImporter.requestPermission(message -> runOnUiThread(() -> {
                    updateShizukuStatus();
                    startNeteaseScan(true);
                }));
                return;
            }
        }
        tvShizukuStatus.setText(R.string.world_scanning);
        new Thread(() -> {
            final List<NeteaseWorldScanner.World> worlds = NeteaseWorldScanner.scan(useShizuku,
                    msg -> runOnUiThread(() -> tvShizukuStatus.setText(msg)));
            runOnUiThread(() -> onNeteaseScanDone(worlds, useShizuku));
        }, "netease-scan").start();
    }

    private void onNeteaseScanDone(List<NeteaseWorldScanner.World> worlds, boolean usedShizuku) {
        if (worlds.isEmpty()) {
            selectedWorld = null;
            tvShizukuStatus.setText(usedShizuku ? R.string.world_none_shizuku : R.string.world_none);
            updateNeteaseButtons();
            return;
        }
        String[] items = new String[worlds.size()];
        for (int i = 0; i < worlds.size(); i++) {
            NeteaseWorldScanner.World w = worlds.get(i);
            items[i] = w.name + "\n" + w.sizeText()
                    + (w.encrypted ? " · 网易加密" : " · 未加密")
                    + (w.viaShizuku ? " · Shizuku" : "")
                    + "\n" + w.path;
        }
        tvShizukuStatus.setText("找到 " + worlds.size() + " 个存档，请选择要导出的那个。");
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.world_pick_title)
                .setItems(items, (d, which) -> {
                    selectedWorld = worlds.get(which);
                    NeteaseWorldScanner.World w = selectedWorld;
                    tvShizukuStatus.setText(getString(R.string.world_selected, w.name, w.sizeText(),
                            w.encrypted ? getString(R.string.world_enc_yes)
                                    : getString(R.string.world_enc_no)));
                    updateNeteaseButtons();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void updateNeteaseButtons() {
        try {
            MaterialButton b = findViewById(R.id.btn_world_export);
            if (b != null) b.setEnabled(selectedWorld != null);
        } catch (Throwable ignored) {
        }
    }

    private void exportSelectedNeteaseWorld() {
        final NeteaseWorldScanner.World w = selectedWorld;
        if (w == null) {
            Toast.makeText(this, "请先扫描并选择一个存档。", Toast.LENGTH_SHORT).show();
            return;
        }
        tvShizukuStatus.setText(R.string.world_exporting);
        updateNeteaseButtons();
        new Thread(() -> {
            NeteaseSaveExporter.Result r = NeteaseSaveExporter.export(this, w,
                    (msg, ratio) -> runOnUiThread(() -> tvShizukuStatus.setText(msg)));
            runOnUiThread(() -> onNeteaseExportDone(r));
        }, "netease-export").start();
    }

    private void exportNeteaseFromTree(final Uri uri) {
        tvShizukuStatus.setText(R.string.world_exporting);
        new Thread(() -> {
            NeteaseSaveExporter.Result r = NeteaseSaveExporter.exportFromTree(this, uri,
                    (msg, ratio) -> runOnUiThread(() -> tvShizukuStatus.setText(msg)));
            runOnUiThread(() -> onNeteaseExportDone(r));
        }, "netease-export-tree").start();
    }

    private void onNeteaseExportDone(NeteaseSaveExporter.Result r) {
        updateNeteaseButtons();
        if (r == null) {
            tvShizukuStatus.setText(getString(R.string.world_export_failed, "未知错误"));
            return;
        }
        if (!r.success) {
            tvShizukuStatus.setText(getString(R.string.world_export_failed, r.message));
            return;
        }
        tvShizukuStatus.setText(r.message + "\n"
                + getString(R.string.world_export_dest, r.destDir == null ? "" : r.destDir));
        // 导出结果直接挂成"当前世界"：回到「导出」页即可马上转 OBJ
        try {
            if (r.destDir != null && r.destDir.startsWith("/")) {
                File dir = new File(r.destDir);
                if (dir.isDirectory()) {
                    currentWorldDir = dir;
                    etWorldDir.setText(dir.getAbsolutePath());
                    refreshWorldInfo(dir.getAbsolutePath());
                }
            }
        } catch (Throwable ignored) {
        }
        Toast.makeText(this, "已导出到下载目录", Toast.LENGTH_LONG).show();
    }

    /** 打开下载目录：Android 10+ 打开系统「下载」位置，旧系统直接打开该子目录。 */
    private void openNeteaseDownloads() {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                Intent i = new Intent(Intent.ACTION_VIEW,
                        android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI);
                startActivity(i);
                return;
            }
        } catch (Throwable ignored) {
        }
        File dir = new File(android.os.Environment.getExternalStoragePublicDirectory(
                android.os.Environment.DIRECTORY_DOWNLOADS), "MinewaysMobile/网易存档");
        openFolder(dir);
    }
}
