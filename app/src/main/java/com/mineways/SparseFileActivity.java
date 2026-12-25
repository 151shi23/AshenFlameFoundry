package com.mineways;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.system.ErrnoException;
import android.system.Os;
import android.system.StructStat;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.mineways.sparse.SparseFlags;
import com.mineways.ui.MwViews;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.text.DecimalFormat;
import java.util.Locale;

/**
 * 稀疏文件制作器：声明大小为用户输入的值，磁盘实际占用 0 字节。
 *
 * <p>原理：Linux 的扩展名长度只改 inode 里的 {@code size}，不分配数据块
 * （{@code ftruncate} / Java 的 {@code RandomAccessFile.setLength}）。所以
 * {@code stat} 的 {@code st_size} 是输入值、{@code st_blocks} 是 0 —— 文件管理器、
 * 解压器、上传接口看到的都是「那么大一个文件」，而分区可用空间几乎不变。
 *
 * <p>不写任何一个字节是刻意的：一旦 {@code write} 就会落块，稀疏立刻破功。
 * 文件系统不支持稀疏（exFAT / FAT32，多见于外置 SD 卡）时块会被真的分配，
 * 本页用 {@code st_blocks} 实测后如实标出来，不假装成功。
 */
public class SparseFileActivity extends Activity {

    /** 应用专属产物目录：Android/data/<pkg>/files/sparse/ */
    private static final String SUBDIR = "sparse";
    /** 下载目录里的子目录：Download/MinewaysMobile/稀疏文件/ */
    private static final String DOWNLOAD_SUB = "MinewaysMobile/稀疏文件";

    private static final String[] UNIT_NAMES = {"B", "KB", "MB", "GB", "TB"};
    private static final long[] UNIT_BYTES = {
            1L,
            1024L,
            1024L * 1024L,
            1024L * 1024L * 1024L,
            1024L * 1024L * 1024L * 1024L
    };
    /** 上限由云控 sparse_max_gb 决定（默认 2TB），防止手滑输入天文数字。 */
    private long maxBytes() {
        return SparseFlags.maxBytes();
    }

    private EditText etName;
    private EditText etExt;
    private EditText etSize;
    private TextView tvPreview;
    private TextView tvResult;
    private LinearLayout resultCard;
    private TextView btnCreate;
    private TextView btnCopy;
    private TextView btnShare;
    private TextView btnDelete;

    private final TextView[] unitChips = new TextView[UNIT_NAMES.length];
    private final TextView[] targetChips = new TextView[2];
    private int unitIndex = 2;   // 默认 MB
    private int targetIndex = 0; // 0=下载目录（可见） 1=应用目录

    private Made made;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 云端 sparse_on=0：入口已被首页隐藏，深链/历史任务也走不进来
        if (!SparseFlags.on()) {
            toast("这个功能已被云端关闭");
            finish();
            return;
        }
        setContentView(buildUi());
        refreshPreview();
    }

    // ---------------------------------------------------------------- 界面

    private View buildUi() {
        // 默认位置走云控；Android 10 以下没有可写的 MediaStore 下载目录，强制回应用目录
        targetIndex = (Build.VERSION.SDK_INT >= 29 && SparseFlags.toDownloads()) ? 0 : 1;

        final ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(MwViews.pageBackground(this));

        final LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(0, 0, 0, MwViews.dp(this, 30));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(MwViews.header(this, "本机工具", "稀疏文件制作器",
                "填大小，生成「声明大小 = 输入值、磁盘占用 0 字节」的稀疏文件。不写数据，只改文件头长度。"));

        // ---- 主卡：文件名 + 大小 + 生成
        final LinearLayout form = MwViews.card(this, 0);
        root.addView(pad(form));

        LinearLayout nameRow = new LinearLayout(this);
        nameRow.setOrientation(LinearLayout.HORIZONTAL);
        etName = MwViews.input(this, "文件名");
        etName.setSingleLine(true);
        etName.setInputType(InputType.TYPE_CLASS_TEXT);
        etName.setText("占位");
        LinearLayout.LayoutParams n1 = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 2f);
        nameRow.addView(etName, n1);
        etExt = MwViews.input(this, "后缀");
        etExt.setSingleLine(true);
        etExt.setInputType(InputType.TYPE_CLASS_TEXT);
        etExt.setText("bin");
        LinearLayout.LayoutParams n2 = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        n2.leftMargin = MwViews.dp(this, 8);
        nameRow.addView(etExt, n2);
        form.addView(nameRow, fieldLp(0));

        LinearLayout sizeRow = new LinearLayout(this);
        sizeRow.setOrientation(LinearLayout.HORIZONTAL);
        sizeRow.setGravity(Gravity.CENTER_VERTICAL);
        etSize = MwViews.input(this, "大小");
        etSize.setSingleLine(true);
        etSize.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etSize.setText("1");
        etSize.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { refreshPreview(); }
        });
        LinearLayout.LayoutParams s1 = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        sizeRow.addView(etSize, s1);
        LinearLayout units = new LinearLayout(this);
        units.setOrientation(LinearLayout.HORIZONTAL);
        units.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ulp.leftMargin = MwViews.dp(this, 8);
        units.setLayoutParams(ulp);
        for (int i = 0; i < UNIT_NAMES.length; i++) {
            final int idx = i;
            final TextView chip = MwViews.chip(this, UNIT_NAMES[i], MwViews.TEXT_2);
            chip.setSingleLine(true);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(MwViews.dp(this, 9), MwViews.dp(this, 6),
                    MwViews.dp(this, 9), MwViews.dp(this, 6));
            chip.setOnClickListener(v -> {
                unitIndex = idx;
                paintChips();
                refreshPreview();
            });
            unitChips[i] = chip;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) lp.leftMargin = MwViews.dp(this, 5);
            units.addView(chip, lp);
        }
        sizeRow.addView(units);
        form.addView(sizeRow, fieldLp(10));

        tvPreview = MwViews.body(this, "", MwViews.TEXT_3, 11.5f);
        tvPreview.setPadding(MwViews.dp(this, 4), MwViews.dp(this, 8), 0, 0);
        form.addView(tvPreview);

        btnCreate = MwViews.pillButton(this, "生成稀疏文件", true, v -> create());
        form.addView(btnCreate, fieldLp(12));

        // ---- 保存位置：默认收起
        final LinearLayout where = new LinearLayout(this);
        where.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout targets = new LinearLayout(this);
        targets.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            final TextView chip = MwViews.chip(this,
                    i == 0 ? "下载目录（可见）" : "应用目录", MwViews.TEXT_2);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(MwViews.dp(this, 10), MwViews.dp(this, 8),
                    MwViews.dp(this, 10), MwViews.dp(this, 8));
            chip.setOnClickListener(v -> {
                targetIndex = idx;
                paintChips();
            });
            targetChips[i] = chip;
            final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = MwViews.dp(this, 6);
            targets.addView(chip, lp);
        }
        where.addView(targets);
        where.addView(MwViews.body(this,
                Build.VERSION.SDK_INT >= 29
                        ? "下载目录：内部存储/Download/" + DOWNLOAD_SUB + "/\n应用目录：Android/data/" + getPackageName() + "/files/" + SUBDIR + "/"
                        : "当前系统低于 Android 10，只能写应用专属目录：\nAndroid/data/"
                        + getPackageName() + "/files/" + SUBDIR + "/",
                MwViews.TEXT_3, 11.5f), fieldLp(10));
        root.addView(MwViews.collapsible(this, "保存位置", where, false),
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---- 结果卡
        resultCard = MwViews.card(this, 14);
        resultCard.setVisibility(View.GONE);
        root.addView(pad(resultCard));

        tvResult = MwViews.body(this, "", MwViews.TEXT, 12.5f);
        tvResult.setTextIsSelectable(true);
        resultCard.addView(tvResult);

        final LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        btnCopy = MwViews.pillButton(this, "复制路径", false, v -> copyPath());
        btnShare = MwViews.pillButton(this, "分享", false, v -> share());
        btnDelete = MwViews.pillButton(this, "删除", false, v -> delete());
        final LinearLayout.LayoutParams l0 = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        final LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        l1.leftMargin = MwViews.dp(this, 6);
        final LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        l2.leftMargin = MwViews.dp(this, 6);
        actions.addView(btnCopy, l0);
        actions.addView(btnShare, l1);
        actions.addView(btnDelete, l2);
        resultCard.addView(actions, fieldLp(12));

        // ---- 说明：默认收起
        final LinearLayout tipsBody = new LinearLayout(this);
        tipsBody.setOrientation(LinearLayout.VERTICAL);
        tipsBody.addView(MwViews.body(this,
                "· 实际占用看的是磁盘块（st_blocks），不是文件头里写的长度。\n"
                        + "· 别往里面写数据：写一个字节就会真占一个块，稀疏立刻消失。\n"
                        + "· 外置 SD 卡多是 exFAT/FAT32，不支持稀疏，会真的占满磁盘，本页会照实标出。\n"
                        + "· 分享给别人后，对方一旦保存/复制，就会按声明大小展开成真实文件。",
                MwViews.TEXT_2, 12f));
        root.addView(MwViews.collapsible(this, "说明", tipsBody, false),
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        paintChips();
        return scroll;
    }

    private LinearLayout.LayoutParams fieldLp(int topDp) {
        final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = MwViews.dp(this, topDp);
        return lp;
    }

    private View pad(View v) {
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(MwViews.dp(this, 18), 0, MwViews.dp(this, 18), 0);
        box.addView(v);
        return box;
    }

    private void paintChips() {
        final int accent = MwViews.style(this).accent;
        for (int i = 0; i < unitChips.length; i++) {
            markChip(unitChips[i], i == unitIndex, accent);
        }
        for (int i = 0; i < targetChips.length; i++) {
            markChip(targetChips[i], i == targetIndex, accent);
        }
    }

    private void markChip(TextView t, boolean on, int accent) {
        final android.graphics.drawable.GradientDrawable gd =
                new android.graphics.drawable.GradientDrawable();
        gd.setCornerRadius(MwViews.dp(this, 100));
        gd.setColor(on ? MwViews.alpha(accent, 0x33) : 0x14FFFFFF);
        gd.setStroke(MwViews.dp(this, 1),
                on ? MwViews.alpha(accent, 0xB3) : MwViews.HAIRLINE);
        t.setBackground(gd);
        t.setTextColor(on ? accent : MwViews.text2(this));
    }

    // ---------------------------------------------------------------- 输入

    private void refreshPreview() {
        if (tvPreview == null) {
            return;
        }
        long bytes;
        try {
            bytes = readSize();
        } catch (IllegalArgumentException e) {
            tvPreview.setText(e.getMessage());
            tvPreview.setTextColor(MwViews.warn(this));
            return;
        }
        tvPreview.setTextColor(MwViews.text3(this));
        tvPreview.setText("= " + String.format(Locale.CHINA, "%,d", bytes) + " 字节 · 目标占用 0 字节");
    }

    private long readSize() {
        final String raw = etSize.getText().toString().trim().replace(",", "");
        if (raw.length() == 0) {
            throw new IllegalArgumentException("请输入大小");
        }
        double v;
        try {
            v = Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("大小只能是数字");
        }
        if (!(v > 0)) {
            throw new IllegalArgumentException("大小必须大于 0");
        }
        final double bytes = v * UNIT_BYTES[unitIndex];
        final long cap = maxBytes();
        if (bytes > cap) {
            throw new IllegalArgumentException("太大了，上限 " + human(cap));
        }
        final long out = Math.round(bytes);
        return out <= 0 ? 1 : out;
    }

    /** 文件名：去路径分隔符与 Windows 非法字符，保留中文。 */
    private static String cleanBase(String s) {
        if (s == null) {
            return "";
        }
        String t = s.trim().replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]", "_");
        while (t.startsWith(".")) {
            t = t.substring(1);
        }
        return t.length() > 80 ? t.substring(0, 80) : t;
    }

    /** 后缀：吃掉用户顺手打的前导点，同样过滤非法字符。 */
    private static String cleanExt(String s) {
        if (s == null) {
            return "";
        }
        String t = s.trim().replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]", "");
        while (t.startsWith(".")) {
            t = t.substring(1);
        }
        return t.length() > 16 ? t.substring(0, 16) : t;
    }

    // ---------------------------------------------------------------- 生成

    private void create() {
        final String base = cleanBase(etName.getText().toString());
        if (base.length() == 0) {
            toast("请先填文件名");
            return;
        }
        final String ext = cleanExt(etExt.getText().toString());
        final String full = ext.length() == 0 ? base : base + "." + ext;
        final long size;
        try {
            size = readSize();
        } catch (IllegalArgumentException e) {
            toast(e.getMessage());
            return;
        }

        setBusy(true);
        final boolean downloads = targetIndex == 0 && Build.VERSION.SDK_INT >= 29;
        new Thread(() -> {
            try {
                final Made m = downloads ? makeInDownloads(full, size) : makeInAppDir(full, size);
                runOnUiThread(() -> {
                    setBusy(false);
                    showResult(m);
                });
            } catch (Throwable t) {
                AppLog.e("sparse", "生成稀疏文件失败：" + full, t);
                runOnUiThread(() -> {
                    setBusy(false);
                    tvResult.setTextColor(MwViews.danger(this));
                    tvResult.setText("生成失败：" + describe(t));
                    resultCard.setVisibility(View.VISIBLE);
                });
            }
        }, "sparse-maker").start();
    }

    /** 应用专属目录：ftruncate 之后用 lstat 实测块数。 */
    private Made makeInAppDir(String name, long size) throws IOException, ErrnoException {
        File dir = getExternalFilesDir(SUBDIR);
        if (dir == null) {
            dir = new File(getFilesDir(), SUBDIR);
        }
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("建不了目录：" + dir.getAbsolutePath());
        }
        final File f = unique(dir, name);
        final RandomAccessFile raf = new RandomAccessFile(f, "rw");
        try {
            raf.setLength(size);   // ftruncate：只改 inode 长度，不分配数据块
        } finally {
            raf.close();
        }
        final StructStat st = Os.lstat(f.getAbsolutePath());
        final Made m = new Made();
        m.name = f.getName();
        m.file = f;
        m.uri = null;
        m.path = f.getAbsolutePath();
        m.pathHint = f.getAbsolutePath();
        m.logical = st.st_size;
        m.alloc = Math.max(0L, st.st_blocks) * 512L;
        try {
            m.shareUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", f);
        } catch (Throwable ignored) {
            m.shareUri = null;
        }
        return m;
    }

    /** 下载目录（MediaStore）：同样用 ftruncate 写 fd，完成后再去掉 pending 标记。 */
    private Made makeInDownloads(String name, long size) throws IOException, ErrnoException {
        final ContentValues cv = new ContentValues();
        cv.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        cv.put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream");
        cv.put(MediaStore.MediaColumns.RELATIVE_PATH,
                Environment.DIRECTORY_DOWNLOADS + "/" + DOWNLOAD_SUB);
        cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
        final Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
        if (uri == null) {
            throw new IOException("系统不允许在下载目录创建文件");
        }

        long logical = size;
        long alloc = 0;
        final ParcelFileDescriptor pfd = getContentResolver().openFileDescriptor(uri, "rw");
        if (pfd == null) {
            getContentResolver().delete(uri, null, null);
            throw new IOException("打不开刚创建的文件");
        }
        try {
            Os.ftruncate(pfd.getFileDescriptor(), size);
            final StructStat st = Os.fstat(pfd.getFileDescriptor());
            logical = st.st_size;
            alloc = Math.max(0L, st.st_blocks) * 512L;
        } finally {
            pfd.close();
        }

        cv.clear();
        cv.put(MediaStore.MediaColumns.IS_PENDING, 0);
        getContentResolver().update(uri, cv, null, null);

        final Made m = new Made();
        m.name = name;
        m.file = null;
        m.uri = uri;
        m.shareUri = uri;
        m.path = uri.toString();
        m.pathHint = "内部存储/" + Environment.DIRECTORY_DOWNLOADS + "/" + DOWNLOAD_SUB + "/" + name;
        m.logical = logical;
        m.alloc = alloc;
        return m;
    }

    private File unique(File dir, String name) {
        File f = new File(dir, name);
        if (!f.exists()) {
            return f;
        }
        final int dot = name.lastIndexOf('.');
        final String base = dot > 0 ? name.substring(0, dot) : name;
        final String ext = dot > 0 ? name.substring(dot) : "";
        for (int i = 2; i < 10000; i++) {
            f = new File(dir, base + " (" + i + ")" + ext);
            if (!f.exists()) {
                return f;
            }
        }
        return new File(dir, base + "-" + System.currentTimeMillis() + ext);
    }

    private void showResult(Made m) {
        made = m;
        resultCard.setVisibility(View.VISIBLE);
        tvResult.setTextColor(m.sparse() ? MwViews.text(this) : MwViews.warn(this));
        final StringBuilder sb = new StringBuilder();
        sb.append(m.sparse() ? "已生成 · 磁盘占用 0 字节" : "已生成 · 该存储不支持稀疏");
        sb.append('\n');
        sb.append("文件名：").append(m.name).append('\n');
        sb.append("位置：").append(m.pathHint).append('\n');
        sb.append("声明大小：").append(human(m.logical))
                .append("（").append(String.format(Locale.CHINA, "%,d", m.logical)).append(" 字节）")
                .append('\n');
        sb.append("实际占用：").append(m.alloc == 0 ? "0 字节" : human(m.alloc));
        if (m.alloc > 0) {
            sb.append("（").append(String.format(Locale.CHINA, "%,d", m.alloc)).append(" 字节）");
        }
        sb.append('\n');
        sb.append("稀疏：").append(m.sparse() ? "是 · 省下 100% 空间" : "否 · 换到支持稀疏的存储再试");
        tvResult.setText(sb.toString());
        toast(m.sparse() ? "已生成，占用 0 字节" : "已生成，但该存储真的占用了空间");
    }

    private static String human(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        final String[] u = {"KB", "MB", "GB", "TB"};
        double v = bytes;
        int i = -1;
        while (v >= 1024 && i < u.length - 1) {
            v /= 1024;
            i++;
        }
        return new DecimalFormat("#,##0.##").format(v) + " " + u[i];
    }

    // ---------------------------------------------------------------- 结果操作

    private void copyPath() {
        if (made == null) {
            return;
        }
        try {
            final ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("稀疏文件路径", made.pathHint));
                toast("路径已复制");
            }
        } catch (Throwable t) {
            toast("复制失败：" + describe(t));
        }
    }

    private void share() {
        if (made == null || made.shareUri == null) {
            toast("这个文件没法分享");
            return;
        }
        try {
            final Intent it = new Intent(Intent.ACTION_SEND)
                    .setType("application/octet-stream")
                    .putExtra(Intent.EXTRA_STREAM, made.shareUri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(it, "分享稀疏文件"));
        } catch (Throwable t) {
            toast("分享失败：" + describe(t));
        }
    }

    private void delete() {
        if (made == null) {
            return;
        }
        try {
            if (made.file != null) {
                if (!made.file.delete()) {
                    toast("删不掉，可能已被其他应用占用");
                    return;
                }
            } else if (made.uri != null) {
                getContentResolver().delete(made.uri, null, null);
            }
            made = null;
            resultCard.setVisibility(View.GONE);
            toast("已删除");
        } catch (Throwable t) {
            toast("删除失败：" + describe(t));
        }
    }

    // ---------------------------------------------------------------- 杂项

    private void setBusy(boolean busy) {
        if (btnCreate == null) {
            return;
        }
        btnCreate.setEnabled(!busy);
        btnCreate.setAlpha(busy ? 0.5f : 1f);
        btnCreate.setText(busy ? "正在生成…" : "生成稀疏文件");
    }

    private static String describe(Throwable t) {
        final String m = t.getMessage();
        if (m != null && m.length() > 0) {
            return m;
        }
        return t.getClass().getSimpleName();
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    /** 生成结果：逻辑大小 + 实测块数。sparse() = 一个数据块都没占。 */
    private static final class Made {
        String name;
        String path;
        String pathHint;
        Uri uri;
        Uri shareUri;
        File file;
        long logical;
        long alloc;

        boolean sparse() {
            return alloc == 0;
        }
    }
}
