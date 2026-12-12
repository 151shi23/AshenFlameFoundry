package com.mineways.plaza;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 预览图加载：一次网络请求（不再先探边界再下第二遍）、内存 + 磁盘二级缓存、
 * 同 URL 合并并发请求。封面第二次出现基本是本地解码，列表滚动不再空窗。
 */
public final class PlazaImages {

    private static final int MAX_PIXEL = 900;
    private static final int MAX_DOWNLOAD = 8 * 1024 * 1024;

    private static final ExecutorService POOL = Executors.newFixedThreadPool(4);
    private static final Handler UI = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(32 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };
    /** 同一 URL 正在加载时排队的 ImageView，完成后一次性派发。 */
    private static final Map<String, List<ImageView>> WAITING = new HashMap<>();

    private PlazaImages() {
    }

    public static void load(String url, ImageView view) {
        if (view == null) return;
        String key = url == null ? "" : url;
        // 列表复用：标记当前 URL，回调时对不上就丢弃，避免串图
        view.setTag(key);
        if (key.isEmpty()) {
            view.setImageDrawable(null);
            return;
        }
        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            view.setImageBitmap(cached);
            return;
        }
        view.setImageDrawable(null);
        synchronized (WAITING) {
            List<ImageView> list = WAITING.get(key);
            if (list != null) {
                if (!list.contains(view)) list.add(view);
                return;
            }
            list = new ArrayList<>();
            list.add(view);
            WAITING.put(key, list);
        }
        POOL.execute(() -> {
            Bitmap bmp = loadBitmap(view.getContext(), key);
            if (bmp != null) CACHE.put(key, bmp);
            UI.post(() -> deliver(key, bmp));
        });
    }

    /** 预取：列表数据到达后先把首屏封面拉进缓存。 */
    public static void prefetch(Context ctx, String url) {
        if (ctx == null || url == null || url.isEmpty() || CACHE.get(url) != null) return;
        final Context app = ctx.getApplicationContext();
        POOL.execute(() -> {
            Bitmap bmp = loadBitmap(app, url);
            if (bmp != null) CACHE.put(url, bmp);
        });
    }

    private static void deliver(String url, Bitmap bmp) {
        List<ImageView> list;
        synchronized (WAITING) {
            list = WAITING.remove(url);
        }
        if (list == null) return;
        for (ImageView v : list) {
            if (url.equals(v.getTag())) {
                v.setImageBitmap(bmp);
            }
        }
    }

    private static Bitmap loadBitmap(Context ctx, String url) {
        File disk = diskFile(ctx, url);
        byte[] data = readAll(disk);
        if (data == null) {
            data = download(url);
            if (data != null) writeAll(disk, data);
        }
        return data == null ? null : decode(data);
    }

    private static Bitmap decode(byte[] data) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, bounds);
        int sample = 1;
        int max = Math.max(bounds.outWidth, bounds.outHeight);
        while (max / sample > MAX_PIXEL) sample *= 2;
        BitmapFactory.Options opt = new BitmapFactory.Options();
        opt.inSampleSize = sample;
        try {
            return BitmapFactory.decodeByteArray(data, 0, data.length, opt);
        } catch (Throwable t) {
            return null;
        }
    }

    private static byte[] download(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(15000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", "MinewaysPlaza/1.0");
            if (c.getResponseCode() < 200 || c.getResponseCode() >= 300) return null;
            try (InputStream in = c.getInputStream()) {
                ByteArrayOutputStream bos = new ByteArrayOutputStream(1 << 16);
                byte[] buf = new byte[1 << 15];
                long total = 0;
                int n;
                while ((n = in.read(buf)) > 0) {
                    total += n;
                    if (total > MAX_DOWNLOAD) return null;
                    bos.write(buf, 0, n);
                }
                return bos.toByteArray();
            }
        } catch (Throwable t) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    /** 金标联盟内存预警：只让出内存缓存，磁盘缓存保留，下次滚动仍可直接解码。 */
    public static void clearMemory() {
        CACHE.evictAll();
    }

    /** 只清封面图（内存 + 磁盘）。 */
    public static long clearCovers(Context ctx) {
        CACHE.evictAll();
        if (ctx == null) return 0;
        File dir = new File(ctx.getCacheDir(), "plaza-img");
        long freed = deleteTree(dir);
        return freed;
    }

    /** 封面图磁盘缓存占用。 */
    public static long size(Context ctx) {
        if (ctx == null) return 0;
        return treeSize(new File(ctx.getCacheDir(), "plaza-img"));
    }

    private static long treeSize(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long n = 0;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) n += treeSize(k);
        return n;
    }

    /** 清空封面图内存缓存与磁盘缓存，以及预览文件缓存；返回释放的字节数。 */
    public static long clearCache(Context ctx) {
        if (ctx == null) {
            CACHE.evictAll();
            return 0;
        }
        long freed = clearCovers(ctx);
        File cache = ctx.getCacheDir();
        freed += deleteTree(new File(cache, "bb-preview"));
        freed += deleteTree(new File(cache, "plaza-preview"));
        return freed;
    }

    private static long deleteTree(File f) {
        if (f == null || !f.exists()) return 0;
        long total = 0;
        File[] kids = f.listFiles();
        if (kids != null) {
            for (File k : kids) total += deleteTree(k);
        } else {
            total = f.length();
        }
        //noinspection ResultOfMethodCallIgnored
        f.delete();
        return total;
    }

    private static File diskFile(Context ctx, String url) {
        File dir = new File(ctx.getCacheDir(), "plaza-img");
        if (!dir.isDirectory() && !dir.mkdirs()) return null;
        return new File(dir, sha1(url) + ".img");
    }

    private static byte[] readAll(File f) {
        if (f == null || !f.isFile() || f.length() <= 0 || f.length() > MAX_DOWNLOAD) return null;
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] data = new byte[(int) f.length()];
            int off = 0;
            while (off < data.length) {
                int n = in.read(data, off, data.length - off);
                if (n <= 0) break;
                off += n;
            }
            return off == data.length ? data : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void writeAll(File f, byte[] data) {
        if (f == null) return;
        try (FileOutputStream out = new FileOutputStream(f)) {
            out.write(data);
        } catch (Throwable ignored) {
        }
    }

    private static String sha1(String s) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-1");
            byte[] d = md.digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder(d.length * 2);
            for (byte b : d) {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16))
                        .append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (Throwable t) {
            return Integer.toHexString(s.hashCode());
        }
    }
}
