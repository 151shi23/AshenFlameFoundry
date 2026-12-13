package com.mineways.komi;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.Settings;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/** APK 安装与「保存到下载目录」：Android 8+ 的未知来源授权、FileProvider 授权。 */
public final class KomiInstall {

    public static final int REQ_UNKNOWN_SOURCES = 0x4B01;

    private KomiInstall() {
    }

    public static boolean canInstall(Context c) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return true;
        }
        try {
            return c.getPackageManager().canRequestPackageInstalls();
        } catch (Throwable t) {
            return false;
        }
    }

    public static void openUnknownSources(Activity a) {
        try {
            Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + a.getPackageName()));
            a.startActivityForResult(i, REQ_UNKNOWN_SOURCES);
        } catch (Throwable t) {
            try {
                a.startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS));
            } catch (Throwable ignored) {
                KomiUi.toast(a, "请在系统设置里允许本应用安装未知应用");
            }
        }
    }

    public static boolean install(Activity a, File apk) {
        if (apk == null || !apk.isFile()) {
            KomiUi.toast(a, "安装包不存在");
            return false;
        }
        try {
            Uri uri = FileProvider.getUriForFile(a, a.getPackageName() + ".fileprovider", apk);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
            return true;
        } catch (Throwable t) {
            KomiUi.toast(a, "拉起安装器失败：" + t.getMessage());
            return false;
        }
    }

    /**
     * 复制到公共「下载/开源商店/」。Android 10+ 走 MediaStore 不需要权限；
     * 8/9 需要写外部存储权限，未授权时返回 null（文件仍在应用私有目录里）。
     */
    public static String saveToDownloads(Context c, File apk) {
        if (apk == null || !apk.isFile()) {
            return null;
        }
        String name = apk.getName();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                ContentValues v = new ContentValues();
                v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                v.put(MediaStore.MediaColumns.MIME_TYPE, "application/vnd.android.package-archive");
                v.put(MediaStore.MediaColumns.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS + "/开源商店");
                Uri uri = c.getContentResolver()
                        .insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (uri == null) {
                    return null;
                }
                InputStream in = new FileInputStream(apk);
                OutputStream out = c.getContentResolver().openOutputStream(uri);
                copy(in, out);
                return "下载/开源商店/" + name;
            } catch (Throwable t) {
                return null;
            }
        }
        try {
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS), "开源商店");
            if (!dir.exists() && !dir.mkdirs()) {
                return null;
            }
            File target = new File(dir, name);
            copy(new FileInputStream(apk), new FileOutputStream(target));
            return "下载/开源商店/" + name;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void copy(InputStream in, OutputStream out) throws Exception {
        try {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            out.flush();
        } finally {
            try {
                in.close();
            } catch (Throwable ignored) {
            }
            try {
                out.close();
            } catch (Throwable ignored) {
            }
        }
    }
}
