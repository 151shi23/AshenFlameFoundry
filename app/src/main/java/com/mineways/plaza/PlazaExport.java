package com.mineways.plaza;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;

/**
 * 把下载完成的资源复制一份到公共「下载」目录：
 * {@code Download/Mineways资源/<分类>/<标题>-<版本>.<扩展名>}。
 *
 * <p>Android 10+ 走 MediaStore（不需要存储权限）；Android 8/9 写公共下载目录，
 * 未授权时返回 null（下载本身仍然成功，文件保留在应用私有目录）。</p>
 */
public final class PlazaExport {

    public static final String ROOT = "Download/Mineways资源";
    private static final String PREFS = "plaza_export";

    private PlazaExport() {
    }

    /**
     * 只导出一次；重复调用直接返回上次的位置。
     *
     * @return 可展示的落盘位置；失败返回 null
     */
    public static String saveOnce(Context ctx, PlazaItem item, File src) {
        if (ctx == null || item == null || src == null || !src.isFile()) return null;
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String key = item.id + "|" + item.releaseTag;
        String old = sp.getString(key, null);
        if (old != null && !old.isEmpty()) return old;
        String where = save(ctx, item, src);
        if (where != null) sp.edit().putString(key, where).apply();
        return where;
    }

    /** 强制再导出一份（用户重复点击下载时仍可用）。 */
    public static String save(Context ctx, PlazaItem item, File src) {
        if (ctx == null || item == null || src == null || !src.isFile()) return null;
        String folder = folder(item);
        String name = fileName(item);
        String relative = "Mineways资源/" + folder;
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Downloads.DISPLAY_NAME, name);
                cv.put(MediaStore.Downloads.MIME_TYPE, mime(item));
                cv.put(MediaStore.Downloads.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS + "/" + relative);
                cv.put(MediaStore.Downloads.IS_PENDING, 1);
                Uri uri = ctx.getContentResolver()
                        .insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri == null) return null;
                try (InputStream in = new FileInputStream(src);
                     OutputStream out = ctx.getContentResolver().openOutputStream(uri)) {
                    if (out == null) throw new IllegalStateException("openOutputStream 返回 null");
                    copy(in, out);
                }
                ContentValues done = new ContentValues();
                done.put(MediaStore.Downloads.IS_PENDING, 0);
                ctx.getContentResolver().update(uri, done, null, null);
                return ROOT + "/" + folder + "/" + name;
            }
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS), relative);
            if (!dir.isDirectory() && !dir.mkdirs()) return null;
            File out = unique(dir, name);
            try (InputStream in = new FileInputStream(src);
                 FileOutputStream fo = new FileOutputStream(out)) {
                copy(in, fo);
            }
            return ROOT + "/" + folder + "/" + out.getName();
        } catch (Throwable t) {
            return null;
        }
    }

    private static void copy(InputStream in, OutputStream out) throws Exception {
        byte[] buf = new byte[1 << 16];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        out.flush();
    }

    private static String folder(PlazaItem item) {
        if ("map".equals(item.type)) return "地图";
        if ("model".equals(item.type)) return "模型";
        if ("texture".equals(item.type)) return "纹理包";
        return "资源";
    }

    private static String ext(PlazaItem item) {
        String n = item.assetName.isEmpty() ? item.downloadName() : item.assetName;
        int dot = n.lastIndexOf('.');
        if (dot < 0 || dot == n.length() - 1) return "bin";
        String e = n.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!e.matches("[a-z0-9]{1,8}")) return "bin";
        return e;
    }

    private static String fileName(PlazaItem item) {
        String base = clean(item.title);
        if (base.isEmpty()) base = clean(item.id);
        if (base.isEmpty()) base = "resource";
        String v = clean(item.version);
        if (!v.isEmpty()) base = base + "-" + v;
        if (base.length() > 80) base = base.substring(0, 80);
        return base + "." + ext(item);
    }

    private static String mime(PlazaItem item) {
        if (item.mime != null && !item.mime.trim().isEmpty()) return item.mime.trim();
        String e = ext(item);
        if ("zip".equals(e)) return "application/zip";
        if ("bbmodel".equals(e)) return "application/json";
        if ("png".equals(e)) return "image/png";
        if ("jpg".equals(e) || "jpeg".equals(e)) return "image/jpeg";
        if ("obj".equals(e) || "pmx".equals(e) || "glb".equals(e) || "gltf".equals(e)) {
            return "application/octet-stream";
        }
        return "application/octet-stream";
    }

    private static String clean(String s) {
        if (s == null) return "";
        String out = s.replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]", "_").trim();
        while (out.startsWith(".")) out = out.substring(1).trim();
        return out;
    }

    private static File unique(File dir, String name) {
        File f = new File(dir, name);
        if (!f.exists()) return f;
        int dot = name.lastIndexOf('.');
        String base = dot < 0 ? name : name.substring(0, dot);
        String suffix = dot < 0 ? "" : name.substring(dot);
        for (int i = 2; i < 1000; i++) {
            File g = new File(dir, base + "-" + i + suffix);
            if (!g.exists()) return g;
        }
        return f;
    }
}
