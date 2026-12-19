package com.mineways.kit;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.webkit.MimeTypeMap;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.mineways.AppLog;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;

/**
 * 统一分享与复制层（P ShareKit）。
 *
 * <p>以前每个页面自己写 {@code ClipboardManager.setPrimaryClip} / {@code ACTION_SEND} /
 * {@code FileProvider.getUriForFile}：27 个文件里 27 份分享代码、22 个文件里 96 处复制，
 * 各自决定 mime、各自拼 authority、失败时各自 Toast（有的直接崩）。
 * 现在只走这里：
 * <ul>
 *   <li>{@link #writeClipboard} —— 唯一剪贴板实现（写入后回读校验；国产 ROM 后台丢弃时返回 false）；</li>
 *   <li>{@link #copy} —— 复制 + 统一提示，页面里一行搞定；</li>
 *   <li>{@link #shareText} —— 纯文本分享；</li>
 *   <li>{@link #shareFile} / {@link #shareFiles} —— 文件走现有 FileProvider（authority 固定
 *       {@code <包名>.fileprovider}），自动按扩展名取 MIME；不在 FileProvider 路径内的文件自动
 *       转存到外部缓存 share/ 再分享；</li>
 *   <li>{@link #openWith} —— 用别的应用打开文件。</li>
 * </ul>
 * 所有对外方法都不会抛异常：失败统一走 {@link FeedbackKit#toast} 并记 AppLog。
 */
public final class ShareKit {

    private static final long COPY_DEDUPE_MS = 900L;

    private ShareKit() {
    }

    /**
     * 唯一剪贴板实现：写入后回读校验。必须在窗口有焦点时调用（部分国产 ROM 丢后台写入）。
     * 不弹提示，不抛异常。
     */
    public static boolean writeClipboard(Context ctx, String label, CharSequence text) {
        if (ctx == null || text == null) {
            return false;
        }
        try {
            ClipboardManager cm = (ClipboardManager) ctx.getApplicationContext()
                    .getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm == null) {
                return false;
            }
            cm.setPrimaryClip(ClipData.newPlainText(
                    label == null || label.length() == 0 ? "aff" : label, text));
            // 回读校验：能读到且有内容才算真的写进去了
            if (cm.hasPrimaryClip() && cm.getPrimaryClip() != null
                    && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence back = cm.getPrimaryClip().getItemAt(0).coerceToText(ctx);
                return back != null && back.length() > 0;
            }
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 复制文本并统一提示（成功「已复制…」，失败给可操作提示）。 */
    public static void copy(Activity act, String label, String text) {
        if (act == null || act.isFinishing()) {
            return;
        }
        if (text == null || text.length() == 0) {
            FeedbackKit.toast(act, "没有可复制的内容");
            return;
        }
        if (writeClipboard(act, label, text)) {
            FeedbackKit.toast(act, "已复制" + (label != null && label.length() > 0 ? "：" + label : ""));
        } else {
            FeedbackKit.toast(act, "复制失败，请长按内容手动复制");
        }
    }

    /** 纯文本分享（QQ / 微信 / 邮件均可接）。 */
    public static boolean shareText(Activity act, String chooserTitle, String subject, String text) {
        if (act == null || act.isFinishing() || text == null) {
            return false;
        }
        try {
            Intent it = new Intent(Intent.ACTION_SEND);
            it.setType("text/plain");
            if (subject != null && subject.length() > 0) {
                it.putExtra(Intent.EXTRA_SUBJECT, subject);
            }
            it.putExtra(Intent.EXTRA_TEXT, text);
            act.startActivity(Intent.createChooser(it, chooserTitle == null ? "分享" : chooserTitle));
            return true;
        } catch (Throwable t) {
            AppLog.e("ShareKit", "shareText", t);
            FeedbackKit.toast(act, "分享失败：" + shortError(t));
            return false;
        }
    }

    /** 分享单个文件（自动 MIME + FileProvider 授权；不在白名单路径时转存 share/ 缓存）。 */
    public static boolean shareFile(Activity act, String chooserTitle, File file) {
        if (act == null || act.isFinishing() || file == null) {
            return false;
        }
        try {
            if (!file.exists() || !file.isFile()) {
                FeedbackKit.toast(act, "文件不存在或已被清理");
                return false;
            }
            Uri uri = uriFor(act, file);
            if (uri == null) {
                FeedbackKit.toast(act, "这个文件暂时无法分享");
                return false;
            }
            Intent it = new Intent(Intent.ACTION_SEND);
            it.setType(mimeOf(file));
            it.putExtra(Intent.EXTRA_STREAM, uri);
            it.putExtra(Intent.EXTRA_SUBJECT, file.getName());
            it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            it.setClipData(ClipData.newUri(act.getContentResolver(), file.getName(), uri));
            act.startActivity(Intent.createChooser(it, chooserTitle == null ? "分享" : chooserTitle));
            return true;
        } catch (Throwable t) {
            AppLog.e("ShareKit", "shareFile", t);
            FeedbackKit.toast(act, "分享失败：" + shortError(t));
            return false;
        }
    }

    /** 分享多个文件（ACTION_SEND_MULTIPLE）。 */
    public static boolean shareFiles(Activity act, String chooserTitle, File[] files) {
        if (act == null || act.isFinishing() || files == null || files.length == 0) {
            return false;
        }
        try {
            java.util.ArrayList<Uri> uris = new java.util.ArrayList<>();
            String mime = "*/*";
            for (int i = 0; i < files.length; i++) {
                File f = files[i];
                if (f == null || !f.exists() || !f.isFile()) {
                    continue;
                }
                Uri u = uriFor(act, f);
                if (u != null) {
                    uris.add(u);
                    if (i == 0) {
                        mime = mimeOf(f);
                    }
                }
            }
            if (uris.isEmpty()) {
                FeedbackKit.toast(act, "没有可分享的文件");
                return false;
            }
            Intent it = new Intent(Intent.ACTION_SEND_MULTIPLE);
            it.setType(mime);
            it.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
            it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            act.startActivity(Intent.createChooser(it, chooserTitle == null ? "分享" : chooserTitle));
            return true;
        } catch (Throwable t) {
            AppLog.e("ShareKit", "shareFiles", t);
            FeedbackKit.toast(act, "分享失败：" + shortError(t));
            return false;
        }
    }

    /** 用别的应用打开文件（无可用应用时给出提示）。 */
    public static boolean openWith(Activity act, File file) {
        if (act == null || act.isFinishing() || file == null) {
            return false;
        }
        try {
            if (!file.exists() || !file.isFile()) {
                FeedbackKit.toast(act, "文件不存在或已被清理");
                return false;
            }
            Uri uri = uriFor(act, file);
            if (uri == null) {
                FeedbackKit.toast(act, "这个文件暂时无法打开");
                return false;
            }
            Intent it = new Intent(Intent.ACTION_VIEW);
            it.setDataAndType(uri, mimeOf(file));
            it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            act.startActivity(it);
            return true;
        } catch (ActivityNotFoundException anf) {
            FeedbackKit.toast(act, "没有能打开这种文件的应用");
            return false;
        } catch (Throwable t) {
            AppLog.e("ShareKit", "openWith", t);
            FeedbackKit.toast(act, "打开失败：" + shortError(t));
            return false;
        }
    }

    // ---------------------------------------------------------------- 内部

    /** FileProvider 授权；文件不在已配置路径里时，先复制到外部缓存 share/ 再取 URI。 */
    private static Uri uriFor(Activity act, File file) {
        String authority = act.getPackageName() + ".fileprovider";
        try {
            return FileProvider.getUriForFile(act, authority, file);
        } catch (Throwable outside) {
            try {
                File base = act.getExternalCacheDir();
                if (base == null) {
                    base = act.getCacheDir();
                }
                File dir = new File(base, "share");
                if (!dir.exists() && !dir.mkdirs()) {
                    return null;
                }
                File tmp = new File(dir, file.getName());
                copyFile(file, tmp);
                return FileProvider.getUriForFile(act, authority, tmp);
            } catch (Throwable t) {
                AppLog.e("ShareKit", "uriFor", t);
                return null;
            }
        }
    }

    public static String mimeOf(File f) {
        final String name = f == null ? "" : f.getName();
        final int dot = name.lastIndexOf('.');
        if (dot >= 0 && dot < name.length() - 1) {
            String ext = name.substring(dot + 1).toLowerCase(Locale.ROOT);
            String m = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
            if (m != null && m.length() > 0) {
                return m;
            }
            if ("obj".equals(ext)) {
                return "text/plain";
            }
            if ("mcpack".equals(ext) || "mcworld".equals(ext)) {
                return "application/zip";
            }
        }
        return "application/octet-stream";
    }

    private static void copyFile(File src, File dst) throws Exception {
        InputStream in = null;
        OutputStream out = null;
        try {
            in = new FileInputStream(src);
            out = new FileOutputStream(dst);
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            out.flush();
        } finally {
            closeQuietly(in);
            closeQuietly(out);
        }
    }

    private static void closeQuietly(java.io.Closeable c) {
        if (c != null) {
            try {
                c.close();
            } catch (Throwable ignored) {
            }
        }
    }

    private static String shortError(Throwable t) {
        String m = t == null ? null : t.getMessage();
        return m == null || m.length() == 0 ? (t == null ? "未知错误" : t.getClass().getSimpleName())
                : (m.length() > 80 ? m.substring(0, 80) : m);
    }
}
