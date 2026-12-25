package com.mineways.uniextract;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import ue.Extractor;
import ue.PreviewService;

/**
 * 通用资源提取（本地离线）：扫描 APK / 压缩包 / PSD / GLB / BBModel / PMX / OBJ 等容器，
 * 列出内部资源，支持先预览再按条目导出到「下载/通用资源提取」。
 *
 * <p>解算全部在 {@code ue} 包里完成（纯 Java），这里只做文件选择、清单、预览图和导出落盘。</p>
 */
public class UniversalExtractActivity extends AppCompatActivity {

    private static final int REQ_PICK = 21;
    /** 清单一次最多渲染多少行（搜索/筛选可缩小范围），避免超大容器把界面拖死。 */
    private static final int MAX_ROWS = 500;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private LinearLayout root;
    private LinearLayout listBox;
    private LinearLayout catBar;
    private TextView fileInfo;
    private TextView summary;
    private TextView previewInfo;
    private TextView resultText;
    private TextView selCount;
    private TextView cacheText;
    private ProgressBar progress;
    private ImageView previewImage;
    private ImageView previewImage2;
    private EditText searchBox;
    private TextView exportBtn;
    private TextView previewBtn;
    private Button cacheBtn;

    private File currentFile;
    private Extractor.ScanResult scan;
    /** 勾选状态独立于列表可见性：筛选/搜索时不会丢已选条目。 */
    private final Set<String> selected = new LinkedHashSet<>();
    /** 当前筛选后可见的条目。 */
    private final List<Extractor.ScanItem> shown = new ArrayList<>();
    private final Map<String, CheckBox> checks = new LinkedHashMap<>();
    private String filterCat = "";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (!UeFlags.on()) {
            toast("该功能已关闭");
            finish();
            return;
        }
        buildUi();
        Intent in = getIntent();
        if (in != null && in.getData() != null) {
            acceptUri(in.getData());
        }
    }

    // ------------------------------------------------------------------ UI

    private void buildUi() {
        ScrollView sc = new ScrollView(this);
        sc.setFillViewport(true);
        sc.setBackground(com.mineways.ui.MwViews.pageBackground(this));
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(0, 0, 0, dp(28));
        sc.addView(root, new ScrollView.LayoutParams(-1, -2));

        root.addView(com.mineways.ui.MwViews.header(this, "本机工具", "通用资源提取",
                "APK、压缩包、PSD、GLB、BBModel、PMX、OBJ……先扫描清单，再挑条目预览、导出。全程离线。"));
        String notice = UeFlags.notice();
        if (!notice.isEmpty()) {
            TextView n = com.mineways.ui.MwViews.body(this, "公告：" + notice,
                    com.mineways.ui.MwViews.warn(this), 12f);
            n.setPadding(dp(16), dp(6), dp(16), dp(6));
            root.addView(n);
        }

        // 选择文件（主操作）
        LinearLayout pick = panel();
        pick.addView(com.mineways.ui.MwViews.section(this, "选择文件"));
        TextView choose = com.mineways.ui.MwViews.pillButton(this, "选择文件（APK / ZIP / PSD / 模型…）", true, v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, REQ_PICK);
        });
        pick.addView(choose, matchWrap());
        fileInfo = com.mineways.ui.MwViews.body(this, "", com.mineways.ui.MwViews.TEXT_2, 12f);
        fileInfo.setPadding(0, dp(10), 0, dp(2));
        pick.addView(fileInfo);
        progress = new ProgressBar(this);
        progress.setVisibility(View.GONE);
        pick.addView(progress, new LinearLayout.LayoutParams(-2, -2));
        // 本机路径：默认收起
        LinearLayout pathBox = new LinearLayout(this);
        pathBox.setOrientation(LinearLayout.VERTICAL);
        EditText path = new EditText(this);
        path.setHint("填本机路径（/storage/emulated/0/Download/xxx.zip）");
        path.setTextColor(com.mineways.ui.MwViews.text(this));
        path.setHintTextColor(com.mineways.ui.MwViews.text3(this));
        path.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        pathBox.addView(path);
        TextView open = com.mineways.ui.MwViews.pillButton(this, "打开这个路径", false, v -> {
            String p = path.getText().toString().trim();
            if (p.isEmpty()) {
                toast("先填路径");
                return;
            }
            File f = new File(p);
            if (!f.isFile()) {
                toast("路径不是文件：" + p);
                return;
            }
            scanFile(f);
        });
        pathBox.addView(open, matchWrapTop(8));
        pick.addView(com.mineways.ui.MwViews.collapsible(this, "或直接填本机路径", pathBox, false),
                matchWrapTop(10));
        root.addView(pick);

        // 扫描结果
        LinearLayout sum = panel();
        sum.addView(com.mineways.ui.MwViews.section(this, "扫描结果"));
        summary = com.mineways.ui.MwViews.body(this, "还没有选择文件。", com.mineways.ui.MwViews.TEXT_2, 12f);
        summary.setTextIsSelectable(true);
        sum.addView(summary);
        root.addView(sum);

        // 资源清单
        LinearLayout items = panel();
        items.addView(com.mineways.ui.MwViews.section(this, "资源清单"));
        if (UeFlags.search()) {
            searchBox = new EditText(this);
            searchBox.setHint("搜索条目：名称 / 分类 / 格式");
            searchBox.setTextColor(com.mineways.ui.MwViews.text(this));
            searchBox.setHintTextColor(com.mineways.ui.MwViews.text3(this));
            searchBox.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            searchBox.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }
                @Override public void onTextChanged(CharSequence s, int st, int b, int c) { }
                @Override public void afterTextChanged(Editable e) { renderItems(); }
            });
            items.addView(searchBox);
            catBar = new LinearLayout(this);
            catBar.setOrientation(LinearLayout.HORIZONTAL);
            HorizontalScrollView hs = new HorizontalScrollView(this);
            hs.setHorizontalScrollBarEnabled(false);
            hs.addView(catBar);
            items.addView(hs);
        }
        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        Button all = button("全选");
        all.setOnClickListener(v -> setAll(true));
        Button none = button("全不选");
        none.setOnClickListener(v -> setAll(false));
        tools.addView(all);
        tools.addView(none);
        selCount = note("");
        LinearLayout.LayoutParams selLp = new LinearLayout.LayoutParams(0, -2, 1f);
        tools.addView(selCount, selLp);
        items.addView(tools);
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        items.addView(listBox);
        root.addView(items);

        // 预览
        LinearLayout pv = panel();
        pv.addView(com.mineways.ui.MwViews.section(this, "预览"));
        previewBtn = com.mineways.ui.MwViews.pillButton(this, "预览第一个勾选条目", false, v -> doPreview());
        pv.addView(previewBtn, matchWrap());
        previewImage = new ImageView(this);
        previewImage.setAdjustViewBounds(true);
        previewImage.setVisibility(View.GONE);
        pv.addView(previewImage, new LinearLayout.LayoutParams(-1, -2));
        previewImage2 = new ImageView(this);
        previewImage2.setAdjustViewBounds(true);
        previewImage2.setVisibility(View.GONE);
        pv.addView(previewImage2, new LinearLayout.LayoutParams(-1, -2));
        previewInfo = note("");
        pv.addView(previewInfo);
        if (!UeFlags.preview()) pv.setVisibility(View.GONE);
        root.addView(pv);

        // 导出
        LinearLayout ex = panel();
        ex.addView(com.mineways.ui.MwViews.section(this, "导出"));
        exportBtn = com.mineways.ui.MwViews.pillButton(this, "导出勾选条目", true, v -> doExport());
        ex.addView(exportBtn, matchWrap());
        ex.addView(com.mineways.ui.MwViews.body(this,
                "导出到「下载/" + UeFlags.folder() + "/容器名」；只导出勾选的条目。",
                com.mineways.ui.MwViews.TEXT_3, 11.5f));
        resultText = note("");
        ex.addView(resultText);
        cacheBtn = button("清理临时缓存");
        cacheBtn.setOnClickListener(v -> clearCache());
        ex.addView(cacheBtn, matchWrapTop(10));
        cacheText = note("");
        ex.addView(cacheText);
        updateCacheText();
        root.addView(ex);

        setContentView(sc);
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private LinearLayout.LayoutParams matchWrapTop(int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(topDp);
        return lp;
    }

    // ------------------------------------------------------------------ 选文件 / 扫描

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_PICK && res == Activity.RESULT_OK && data != null && data.getData() != null) {
            acceptUri(data.getData());
        }
    }

    private void acceptUri(Uri uri) {
        String name = displayName(uri);
        String safe = safeName(name);
        File dst = new File(getCacheDir(), "uniextract/" + safe);
        File dir = dst.getParentFile();
        if (dir != null) dir.mkdirs();
        fileInfo.setText("正在复制：" + name);
        busy(true);
        new Thread(() -> {
            String err = null;
            try (InputStream in = getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(dst)) {
                if (in == null) throw new IllegalStateException("无法打开文件");
                byte[] buf = new byte[128 * 1024];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            } catch (Throwable e) {
                err = e.toString();
            }
            final String e = err;
            ui.post(() -> {
                if (e != null) {
                    busy(false);
                    fileInfo.setText("复制失败：" + e);
                    return;
                }
                scanFile(dst);
            });
        }, "ue-copy").start();
    }

    private void scanFile(File f) {
        currentFile = f;
        scan = null;
        selected.clear();
        shown.clear();
        checks.clear();
        filterCat = "";
        if (searchBox != null) searchBox.setText("");
        listBox.removeAllViews();
        previewImage.setVisibility(View.GONE);
        previewImage2.setVisibility(View.GONE);
        previewInfo.setText("");
        summary.setText("正在扫描…");
        fileInfo.setText(f.getName() + " · " + human(f.length()));
        updateCount();
        busy(true);
        new Thread(() -> {
            Object out;
            try {
                out = Extractor.scan(f.toPath(), opt());
            } catch (Throwable t) {
                out = t;
            }
            final Object r = out;
            ui.post(() -> {
                busy(false);
                if (r instanceof Throwable) {
                    summary.setText("扫描失败：" + r);
                    return;
                }
                scan = (Extractor.ScanResult) r;
                renderScan();
            });
        }, "ue-scan").start();
    }

    private void renderScan() {
        Extractor.ScanResult r = scan;
        StringBuilder sb = new StringBuilder();
        sb.append("识别：").append(r.detectedType).append(" · 分类：").append(r.category)
                .append(" · 大小：").append(human(r.sourceSize))
                .append(" · 条目：").append(r.items.size());
        if (!r.nested.isEmpty()) sb.append("\n嵌套容器：").append(TextUtils.join("、", r.nested));
        if (!r.warnings.isEmpty()) {
            sb.append("\n提示：");
            for (int i = 0; i < Math.min(6, r.warnings.size()); i++) {
                if (i > 0) sb.append("；");
                sb.append(r.warnings.get(i));
            }
        }
        summary.setText(sb.toString());

        Map<String, Integer> byCat = new LinkedHashMap<>();
        for (Extractor.ScanItem it : r.items) {
            byCat.put(it.category, byCat.containsKey(it.category) ? byCat.get(it.category) + 1 : 1);
        }
        StringBuilder cats = new StringBuilder("分类：");
        for (Map.Entry<String, Integer> e : byCat.entrySet()) {
            cats.append(e.getKey()).append("×").append(e.getValue()).append("  ");
        }
        if (!byCat.isEmpty()) summary.append("\n" + cats);

        // 默认勾选：可用条目（受云控 ue_autoselect 控制）
        selected.clear();
        if (UeFlags.autoSelect()) {
            for (Extractor.ScanItem it : r.items) {
                if (it.available != false) selected.add(it.id);
            }
        }
        renderCatBar();
        renderItems();
    }

    /** 分类筛选条：全部 + 各分类（带数量），当前项高亮。 */
    private void renderCatBar() {
        if (catBar == null || scan == null) return;
        catBar.removeAllViews();
        Map<String, Integer> byCat = new LinkedHashMap<>();
        for (Extractor.ScanItem it : scan.items) {
            byCat.put(it.category, byCat.containsKey(it.category) ? byCat.get(it.category) + 1 : 1);
        }
        addCatChip("全部", "");
        for (Map.Entry<String, Integer> e : byCat.entrySet()) {
            addCatChip(e.getKey() + "×" + e.getValue(), e.getKey());
        }
    }

    private void addCatChip(String label, String cat) {
        Button b = button(label);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        b.setTextColor(cat.equals(filterCat) ? com.mineways.ui.MwViews.warn(this) : com.mineways.ui.MwViews.text(this));
        b.setOnClickListener(v -> {
            filterCat = cat;
            renderCatBar();
            renderItems();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.rightMargin = dp(6);
        catBar.addView(b, lp);
    }

    /** 按当前搜索词 + 分类筛选重建清单（勾选状态存 separate 的 selected，不受筛选影响）。 */
    private void renderItems() {
        if (listBox == null) return;
        listBox.removeAllViews();
        checks.clear();
        shown.clear();
        if (scan == null) {
            updateCount();
            return;
        }
        String q = searchBox == null ? "" : searchBox.getText().toString().trim().toLowerCase(Locale.US);
        for (Extractor.ScanItem it : scan.items) {
            if (!filterCat.isEmpty() && !filterCat.equals(it.category)) continue;
            if (!q.isEmpty()) {
                String hay = (it.display + " " + it.id + " " + it.category + " " + it.format).toLowerCase(Locale.US);
                if (!hay.contains(q)) continue;
            }
            shown.add(it);
        }
        int limit = Math.min(shown.size(), MAX_ROWS);
        for (int i = 0; i < limit; i++) {
            final Extractor.ScanItem it = shown.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            CheckBox c = new CheckBox(this);
            c.setText(itemLabel(it));
            c.setTextColor(com.mineways.ui.MwViews.text(this));
            c.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            c.setChecked(selected.contains(it.id));
            c.setOnCheckedChangeListener((v, on) -> {
                if (on) selected.add(it.id);
                else selected.remove(it.id);
                updateCount();
            });
            checks.put(it.id, c);
            row.addView(c, new LinearLayout.LayoutParams(0, -2, 1f));
            if (UeFlags.preview() && !"none".equals(it.preview)) {
                Button pv = button("预览");
                pv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                pv.setOnClickListener(v -> doPreview(it.id));
                row.addView(pv, new LinearLayout.LayoutParams(dp(76), -2));
            }
            listBox.addView(row);
        }
        if (shown.isEmpty()) {
            listBox.addView(note(scan.items.isEmpty() ? "没有可提取的条目。" : "没有匹配的条目，换个关键词或分类试试。"));
        } else if (shown.size() > limit) {
            listBox.addView(note("仅显示前 " + limit + " 条（共 " + shown.size() + " 条），用搜索或分类缩小范围。"));
        }
        exportBtn.setEnabled(!scan.items.isEmpty());
        previewBtn.setEnabled(UeFlags.preview() && !scan.items.isEmpty());
        updateCount();
    }

    private String itemLabel(Extractor.ScanItem it) {
        StringBuilder t = new StringBuilder();
        t.append("[").append(it.category).append("] ").append(it.display);
        if (it.size > 0) t.append(" · ").append(human(it.size));
        if (!"none".equals(it.preview)) t.append(" · 可预览");
        if (it.available == false) t.append(" · 引用缺失");
        return t.toString();
    }

    private void updateCount() {
        if (selCount == null) return;
        int total = scan == null ? 0 : scan.items.size();
        selCount.setText("已选 " + selected.size() + " / " + total + " · 显示 " + shown.size());
    }

    private void setAll(boolean on) {
        for (Extractor.ScanItem it : shown) {
            CheckBox c = checks.get(it.id);
            if (c != null) c.setChecked(on);
            if (on) selected.add(it.id);
            else selected.remove(it.id);
        }
        updateCount();
    }

    private List<String> selectedIds() {
        List<String> ids = new ArrayList<>();
        if (scan == null) return ids;
        for (Extractor.ScanItem it : scan.items) {
            if (selected.contains(it.id)) ids.add(it.id);
        }
        return ids;
    }

    /** 统一的解算参数：层数 / 条目上限 / data 上限全部走云控。 */
    private Extractor.Opt opt() {
        Extractor.Opt opt = new Extractor.Opt();
        opt.maxDepth = UeFlags.maxDepth();
        opt.maxEntries = UeFlags.maxEntries();
        opt.maxDataBytes = UeFlags.maxDataMb() * 1024L * 1024;
        return opt;
    }

    // ------------------------------------------------------------------ 预览

    private void doPreview() {
        if (currentFile == null || scan == null) {
            toast("先选择文件");
            return;
        }
        List<String> ids = selectedIds();
        if (ids.isEmpty()) {
            toast("先勾选一个条目");
            return;
        }
        doPreview(ids.get(0));
    }

    private void doPreview(String id) {
        if (currentFile == null || scan == null) {
            toast("先选择文件");
            return;
        }
        previewInfo.setText("正在预览：" + id);
        busy(true);
        new Thread(() -> {
            Object out;
            try {
                out = Extractor.preview(currentFile.toPath(), id, opt());
            } catch (Throwable t) {
                out = t;
            }
            final Object r = out;
            ui.post(() -> {
                busy(false);
                if (r instanceof Throwable) {
                    previewInfo.setText("预览失败：" + r);
                    return;
                }
                showPreview((PreviewService.Out) r);
            });
        }, "ue-preview").start();
    }

    private void showPreview(PreviewService.Out o) {
        previewImage.setVisibility(View.GONE);
        previewImage2.setVisibility(View.GONE);
        if (o.png != null) {
            Bitmap bm = BitmapFactory.decodeByteArray(o.png, 0, o.png.length);
            if (bm != null) {
                previewImage.setImageBitmap(bm);
                previewImage.setVisibility(View.VISIBLE);
            }
        }
        if (o.png2 != null) {
            Bitmap bm = BitmapFactory.decodeByteArray(o.png2, 0, o.png2.length);
            if (bm != null) {
                previewImage2.setImageBitmap(bm);
                previewImage2.setVisibility(View.VISIBLE);
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append("类型：").append(o.kind);
        if (o.w > 0) sb.append(" · ").append(o.w).append("×").append(o.h);
        if (o.skin) sb.append(" · MC 皮肤");
        if (o.skinModel != null && !o.skinModel.isEmpty()) sb.append("（").append(o.skinModel).append("）");
        for (Map.Entry<String, String> e : o.info.entrySet()) {
            sb.append("\n").append(e.getKey()).append("：").append(e.getValue());
        }
        if (o.png == null && o.png2 == null) {
            sb.append("\n（这类资源没有可直接显示的缩略图，导出后可到电脑上打开）");
        }
        previewInfo.setText(sb.toString());
    }

    // ------------------------------------------------------------------ 导出

    private void doExport() {
        if (currentFile == null || scan == null) {
            toast("先选择文件");
            return;
        }
        List<String> ids = selectedIds();
        if (ids.isEmpty()) {
            toast("先勾选要导出的条目");
            return;
        }
        final String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        final String base = stripExt(currentFile.getName()) + "_" + stamp;
        final File work = new File(getExternalFilesDir(null), "uniextract/" + base);
        resultText.setText("正在导出 " + ids.size() + " 个条目…");
        busy(true);
        new Thread(() -> {
            String msg;
            try {
                Extractor.Opt opt = opt();
                opt.outRoot = work.toPath();
                File produced = Extractor.export(currentFile.toPath(), ids, opt).toFile();
                int files = countFiles(produced);
                String where = publish(produced, UeFlags.folder() + "/" + base);
                msg = "导出完成：" + files + " 个文件\n" + where;
            } catch (Throwable t) {
                msg = "导出失败：" + t;
            }
            final String m = msg;
            ui.post(() -> {
                busy(false);
                resultText.setText(m);
                updateCacheText();
                toast(m.contains("失败") ? "导出失败" : "已导出到下载目录");
            });
        }, "ue-export").start();
    }

    /** 把工作目录里的文件发布到公共下载目录（Android 10+ 走 MediaStore）。 */
    private String publish(File dir, String folder) throws Exception {
        List<File> all = new ArrayList<>();
        collect(dir, all);
        if (Build.VERSION.SDK_INT >= 29) {
            int n = 0;
            for (File f : all) {
                String rel = dir.toPath().relativize(f.toPath()).toString().replace('\\', '/');
                int slash = rel.lastIndexOf('/');
                String parent = slash > 0 ? rel.substring(0, slash) : "";
                ContentValues v = new ContentValues();
                v.put(MediaStore.Downloads.DISPLAY_NAME, f.getName());
                v.put(MediaStore.Downloads.MIME_TYPE, mimeOf(f.getName()));
                v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + folder
                        + (parent.isEmpty() ? "" : "/" + parent));
                v.put(MediaStore.Downloads.IS_PENDING, 1);
                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (uri == null) continue;
                try (InputStream in = Files.newInputStream(f.toPath());
                     java.io.OutputStream out = getContentResolver().openOutputStream(uri)) {
                    if (out == null) throw new IllegalStateException("无法写入 " + f.getName());
                    byte[] buf = new byte[128 * 1024];
                    int k;
                    while ((k = in.read(buf)) > 0) out.write(buf, 0, k);
                }
                v.clear();
                v.put(MediaStore.Downloads.IS_PENDING, 0);
                getContentResolver().update(uri, v, null, null);
                n++;
            }
            return "位置：Download/" + folder + "（" + n + " 个文件）";
        }
        File pub = new File(Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS), folder);
        copyTree(dir, pub);
        return "位置：" + pub.getAbsolutePath();
    }

    private void copyTree(File from, File to) throws Exception {
        if (!to.exists() && !to.mkdirs()) throw new IllegalStateException("无法创建目录 " + to);
        File[] fs = from.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            File t = new File(to, f.getName());
            if (f.isDirectory()) {
                copyTree(f, t);
            } else {
                Files.copy(f.toPath(), t.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    private void collect(File dir, List<File> out) {
        File[] fs = dir.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            if (f.isDirectory()) collect(f, out);
            else out.add(f);
        }
    }

    private int countFiles(File dir) {
        List<File> all = new ArrayList<>();
        collect(dir, all);
        return all.size();
    }

    // ------------------------------------------------------------------ 缓存

    /** 临时缓存 = 选择文件时复制到 cacheDir 的源副本 + 上次导出留在外部私有目录的工作目录。 */
    private void clearCache() {
        long freed = 0;
        File c = new File(getCacheDir(), "uniextract");
        freed += sizeOf(c);
        deleteTree(c);
        File ext = getExternalFilesDir(null);
        File w = ext == null ? null : new File(ext, "uniextract");
        freed += sizeOf(w);
        deleteTree(w);
        updateCacheText();
        toast("已清理 " + human(freed));
    }

    private void updateCacheText() {
        if (cacheText == null) return;
        File ext = getExternalFilesDir(null);
        long s = sizeOf(new File(getCacheDir(), "uniextract"))
                + (ext == null ? 0 : sizeOf(new File(ext, "uniextract")));
        cacheText.setText(s <= 0 ? "临时文件已清空。"
                : "临时缓存：" + human(s) + "（源文件副本 + 上次导出工作目录）");
    }

    private long sizeOf(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        File[] fs = f.listFiles();
        if (fs == null) return 0;
        long s = 0;
        for (File x : fs) s += sizeOf(x);
        return s;
    }

    private void deleteTree(File f) {
        if (f == null || !f.exists()) return;
        File[] fs = f.listFiles();
        if (fs != null) for (File x : fs) deleteTree(x);
        //noinspection ResultOfMethodCallIgnored
        f.delete();
    }

    // ------------------------------------------------------------------ 小工具

    private void busy(boolean on) {
        progress.setVisibility(on ? View.VISIBLE : View.GONE);
        exportBtn.setEnabled(!on);
        previewBtn.setEnabled(!on && UeFlags.preview() && scan != null && !scan.items.isEmpty());
        if (cacheBtn != null) cacheBtn.setEnabled(!on);
    }

    private String displayName(Uri uri) {
        String name = null;
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (i >= 0) name = c.getString(i);
            }
        } catch (Throwable ignored) {
        }
        if (name == null) name = uri.getLastPathSegment();
        return name == null ? "input.bin" : name;
    }

    private static String safeName(String name) {
        String s = name.replaceAll("[\\\\/:*?\"<>|]", "_");
        return s.length() > 90 ? s.substring(s.length() - 90) : s;
    }

    private static String stripExt(String name) {
        int i = name.lastIndexOf('.');
        return i > 0 ? name.substring(0, i) : name;
    }

    private static String mimeOf(String name) {
        String n = name.toLowerCase(Locale.US);
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        if (n.endsWith(".webp")) return "image/webp";
        if (n.endsWith(".gif")) return "image/gif";
        if (n.endsWith(".json")) return "application/json";
        if (n.endsWith(".ogg")) return "audio/ogg";
        if (n.endsWith(".mp3")) return "audio/mpeg";
        if (n.endsWith(".wav")) return "audio/wav";
        if (n.endsWith(".mp4")) return "video/mp4";
        if (n.endsWith(".zip")) return "application/zip";
        return "application/octet-stream";
    }

    private static String human(long b) {
        if (b < 1024) return b + " B";
        if (b < 1024 * 1024) return String.format(Locale.US, "%.1f KB", b / 1024.0);
        if (b < 1024L * 1024 * 1024) return String.format(Locale.US, "%.1f MB", b / 1048576.0);
        return String.format(Locale.US, "%.2f GB", b / 1073741824.0);
    }

    private LinearLayout panel() {
        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(dp(14), dp(12), dp(14), dp(12));
        p.setBackground(com.mineways.ui.MwViews.round(this,
                com.mineways.ui.MwViews.surface(this), 14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(10);
        p.setLayoutParams(lp);
        return p;
    }

    private TextView title(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        t.setTextColor(com.mineways.ui.MwViews.text(this));
        t.setPadding(0, 0, 0, dp(6));
        return t;
    }

    private TextView title2(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        t.setTextColor(com.mineways.ui.MwViews.text(this));
        t.setPadding(0, 0, 0, dp(6));
        return t;
    }

    private TextView note(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        t.setTextColor(com.mineways.ui.MwViews.text2(this));
        t.setPadding(0, dp(4), 0, dp(4));
        t.setTextIsSelectable(true);
        return t;
    }

    private Button button(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        b.setTextColor(com.mineways.ui.MwViews.text(this));
        b.setBackground(com.mineways.ui.MwViews.outline(this, 100,
                com.mineways.ui.MwViews.hairline(this)));
        b.setPadding(dp(14), dp(10), dp(14), dp(10));
        return b;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
