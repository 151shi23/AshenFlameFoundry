package com.mineways.plaza;

import android.content.Context;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 广场缓存统计与治理：封面、预览模型（bbmodel / objzip 解压）、已下载资源。 */
public final class PlazaCache {

    public static final class Stats {
        public long cover;
        public long preview;
        public long models;

        public long total() {
            return cover + preview + models;
        }
    }

    private PlazaCache() {
    }

    public static Stats stats(Context ctx) {
        Stats s = new Stats();
        if (ctx == null) return s;
        s.cover = PlazaImages.size(ctx);
        File cache = ctx.getCacheDir();
        s.preview = treeSize(new File(cache, "bb-preview"))
                + treeSize(new File(cache, "objzip"))
                + treeSize(new File(cache, "plaza-preview"));
        s.models = PlazaLibrary.totalSize(ctx);
        return s;
    }

    /** 超过上限时按最后修改时间从旧到新删除预览缓存。 */
    public static void trimPreview(Context ctx, long maxBytes) {
        if (ctx == null || maxBytes <= 0) return;
        try {
            File cache = ctx.getCacheDir();
            List<File> dirs = new ArrayList<>();
            addChildren(dirs, new File(cache, "bb-preview"));
            addChildren(dirs, new File(cache, "objzip"));
            long total = 0;
            for (File d : dirs) total += treeSize(d);
            if (total <= maxBytes) return;
            dirs.sort(Comparator.comparingLong(File::lastModified));
            for (File d : dirs) {
                if (total <= maxBytes) break;
                long n = treeSize(d);
                deleteTree(d);
                total -= n;
            }
        } catch (Throwable ignored) {
        }
    }

    /** 清预览缓存，返回释放字节数。 */
    public static long clearPreview(Context ctx) {
        if (ctx == null) return 0;
        File cache = ctx.getCacheDir();
        long freed = 0;
        for (String dir : new String[]{"bb-preview", "objzip", "plaza-preview"}) {
            File f = new File(cache, dir);
            freed += treeSize(f);
            deleteTree(f);
        }
        return freed;
    }

    private static void addChildren(List<File> out, File dir) {
        File[] kids = dir.listFiles();
        if (kids == null) return;
        for (File k : kids) {
            if (k.exists()) out.add(k);
        }
    }

    public static long treeSize(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long n = 0;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) n += treeSize(k);
        return n;
    }

    public static void deleteTree(File f) {
        if (f == null || !f.exists()) return;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteTree(k);
        //noinspection ResultOfMethodCallIgnored
        f.delete();
    }
}
