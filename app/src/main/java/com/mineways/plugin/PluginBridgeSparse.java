package com.mineways.plugin;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.system.ErrnoException;
import android.system.Os;
import android.system.StructStat;

import androidx.core.content.FileProvider;

import com.mineways.sparse.SparseFlags;

import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.text.DecimalFormat;
import java.util.Locale;

/**
 * 稀疏文件制作器桥：与原生 SparseFileActivity 同一套生成/复制/分享/删除逻辑（ftruncate，不写数据）。
 */
final class PluginBridgeSparse {

    private static final String SUBDIR = "sparse";
    private static final String DOWNLOAD_SUB = "MinewaysMobile/稀疏文件";
    private static final String[] UNIT_NAMES = {"B", "KB", "MB", "GB", "TB"};
    private static final long[] UNIT_BYTES = {
            1L, 1024L, 1024L * 1024L, 1024L * 1024L * 1024L, 1024L * 1024L * 1024L * 1024L};

    private final Activity act;
    private Made last;

    PluginBridgeSparse(PluginBridge h) {
        this.act = h.act;
    }

    JSONObject state() {
        try {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("maxBytes", SparseFlags.maxBytes());
            o.put("defaultTarget", (Build.VERSION.SDK_INT >= 29 && SparseFlags.toDownloads()) ? 0 : 1);
            o.put("androidQ", Build.VERSION.SDK_INT >= 29);
            o.put("subDir", SUBDIR);
            o.put("downloadSub", DOWNLOAD_SUB);
            return o;
        } catch (Throwable t) {
            return new JSONObject();
        }
    }

    /** 生成稀疏文件（同步，ftruncate 本身毫秒级）。unitIndex：0..4 对应 B/KB/MB/GB/TB。 */
    JSONObject create(String name, String ext, String sizeText, int unitIndex, int targetIndex) {
        try {
            String base = cleanBase(name);
            if (base.length() == 0) return err("请先填文件名");
            String cleanExt = cleanExt(ext);
            String full = cleanExt.length() == 0 ? base : base + "." + cleanExt;
            long size = readSize(sizeText, unitIndex);
            boolean downloads = targetIndex == 0 && Build.VERSION.SDK_INT >= 29;
            Made m = downloads ? makeInDownloads(full, size) : makeInAppDir(full, size);
            last = m;
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("sparse", m.sparse());
            o.put("name", m.name);
            o.put("path", m.pathHint);
            o.put("logical", m.logical);
            o.put("alloc", m.alloc);
            o.put("text", (m.sparse() ? "已生成 · 磁盘占用 0 字节" : "已生成 · 该存储不支持稀疏") + "\n"
                    + "文件名：" + m.name + "\n位置：" + m.pathHint + "\n"
                    + "声明大小：" + human(m.logical) + "\n实际占用："
                    + (m.alloc == 0 ? "0 字节" : human(m.alloc)));
            return o;
        } catch (Throwable t) {
            return err(describe(t));
        }
    }

    String copy() {
        try {
            if (last == null) return errStr("还没有生成结果");
            ClipboardManager cm = (ClipboardManager) act.getSystemService(Activity.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("稀疏文件路径", last.pathHint));
            return okMsgStr("路径已复制");
        } catch (Throwable t) {
            return errStr(describe(t));
        }
    }

    String share() {
        try {
            if (last == null || last.shareUri == null) return errStr("这个文件没法分享");
            Intent it = new Intent(Intent.ACTION_SEND)
                    .setType("application/octet-stream")
                    .putExtra(Intent.EXTRA_STREAM, last.shareUri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            act.startActivity(Intent.createChooser(it, "分享稀疏文件"));
            return okMsgStr("已打开分享");
        } catch (Throwable t) {
            return errStr(describe(t));
        }
    }

    String delete() {
        try {
            if (last == null) return errStr("还没有生成结果");
            if (last.file != null) {
                if (!last.file.delete()) return errStr("删不掉，可能已被其他应用占用");
            } else if (last.uri != null) {
                act.getContentResolver().delete(last.uri, null, null);
            }
            last = null;
            return okMsgStr("已删除");
        } catch (Throwable t) {
            return errStr(describe(t));
        }
    }

    private long readSize(String raw, int unitIndex) throws IOException {
        String s = raw == null ? "" : raw.trim().replace(",", "");
        if (s.length() == 0) throw new IOException("请输入大小");
        double v;
        try {
            v = Double.parseDouble(s);
        } catch (NumberFormatException e) {
            throw new IOException("大小只能是数字");
        }
        if (!(v > 0)) throw new IOException("大小必须大于 0");
        int idx = unitIndex < 0 || unitIndex >= UNIT_BYTES.length ? 2 : unitIndex;
        double bytes = v * UNIT_BYTES[idx];
        long cap = SparseFlags.maxBytes();
        if (bytes > cap) throw new IOException("太大了，上限 " + human(cap));
        long out = Math.round(bytes);
        return out <= 0 ? 1 : out;
    }

    private Made makeInAppDir(String name, long size) throws IOException, ErrnoException {
        File dir = act.getExternalFilesDir(SUBDIR);
        if (dir == null) dir = new File(act.getFilesDir(), SUBDIR);
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("建不了目录：" + dir.getAbsolutePath());
        final File f = unique(dir, name);
        final RandomAccessFile raf = new RandomAccessFile(f, "rw");
        try {
            raf.setLength(size);
        } finally {
            raf.close();
        }
        final StructStat st = Os.lstat(f.getAbsolutePath());
        Made m = new Made();
        m.name = f.getName();
        m.file = f;
        m.pathHint = f.getAbsolutePath();
        m.logical = st.st_size;
        m.alloc = Math.max(0L, st.st_blocks) * 512L;
        try {
            m.shareUri = FileProvider.getUriForFile(act, act.getPackageName() + ".fileprovider", f);
        } catch (Throwable ignored) {
            m.shareUri = null;
        }
        return m;
    }

    private Made makeInDownloads(String name, long size) throws IOException, ErrnoException {
        final ContentValues cv = new ContentValues();
        cv.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        cv.put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream");
        cv.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + DOWNLOAD_SUB);
        cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
        final Uri uri = act.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
        if (uri == null) throw new IOException("系统不允许在下载目录创建文件");
        long logical = size;
        long alloc = 0;
        final android.os.ParcelFileDescriptor pfd = act.getContentResolver().openFileDescriptor(uri, "rw");
        if (pfd == null) {
            act.getContentResolver().delete(uri, null, null);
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
        act.getContentResolver().update(uri, cv, null, null);
        Made m = new Made();
        m.name = name;
        m.uri = uri;
        m.shareUri = uri;
        m.pathHint = "内部存储/" + Environment.DIRECTORY_DOWNLOADS + "/" + DOWNLOAD_SUB + "/" + name;
        m.logical = logical;
        m.alloc = alloc;
        return m;
    }

    private static File unique(File dir, String name) {
        File f = new File(dir, name);
        if (!f.exists()) return f;
        final int dot = name.lastIndexOf('.');
        final String base = dot > 0 ? name.substring(0, dot) : name;
        final String ext = dot > 0 ? name.substring(dot) : "";
        for (int i = 2; i < 10000; i++) {
            f = new File(dir, base + " (" + i + ")" + ext);
            if (!f.exists()) return f;
        }
        return new File(dir, base + "-" + System.currentTimeMillis() + ext);
    }

    private static String cleanBase(String s) {
        if (s == null) return "";
        String t = s.trim().replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]", "_");
        while (t.startsWith(".")) t = t.substring(1);
        return t.length() > 80 ? t.substring(0, 80) : t;
    }

    private static String cleanExt(String s) {
        if (s == null) return "";
        String t = s.trim().replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]", "");
        while (t.startsWith(".")) t = t.substring(1);
        return t.length() > 16 ? t.substring(0, 16) : t;
    }

    private static String human(long bytes) {
        if (bytes < 1024) return bytes + " B";
        final String[] u = {"KB", "MB", "GB", "TB"};
        double v = bytes;
        int i = -1;
        while (v >= 1024 && i < u.length - 1) {
            v /= 1024;
            i++;
        }
        return new DecimalFormat("#,##0.##").format(v) + " " + u[i];
    }

    private static String describe(Throwable t) {
        String m = t.getMessage();
        return m != null && m.length() > 0 ? m : t.getClass().getSimpleName();
    }

    private static String errStr(String m) {
        return err(m).toString();
    }

    private static String okMsgStr(String m) {
        return okMsg(m).toString();
    }

    private static JSONObject okMsg(String m) {
        JSONObject o = new JSONObject();
        try {
            o.put("ok", true);
            o.put("message", m);
        } catch (Throwable ignored) {
        }
        return o;
    }

    private static JSONObject err(String m) {
        JSONObject o = new JSONObject();
        try {
            o.put("ok", false);
            o.put("message", m == null ? "" : m);
        } catch (Throwable ignored) {
        }
        return o;
    }

    private static final class Made {
        String name;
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
