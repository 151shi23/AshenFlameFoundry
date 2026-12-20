package com.mineways.storage;

import android.content.Context;
import android.os.Environment;
import android.os.StatFs;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * 存储扫描与缓存清理内核（M 存储中心）。
 *
 * <p>只做两件安全的事：
 * <ul>
 *   <li>{@link #scan} —— 统计「缓存目录」（{@code getCacheDir()} / {@code getExternalCacheDir()}，
 *       随时可清）与「产物与数据」（应用专属外部目录、内部 files 子目录、公共「下载/MinewaysMobile」）
 *       各占多少、多少文件；</li>
 *   <li>{@link #clearCache} —— <b>只清缓存目录</b>（先核对 canonical 路径确实在缓存根之下才删），
 *       绝不碰导出产物、存档、下载、偏好设置。</li>
 * </ul>
 * 纯 Java + Android 文件 API，不联网、不申请额外权限；读不到的目录直接跳过。
 */
public final class StorageCenter {

    public static final class Item {
        public final File dir;
        /** 中文用途名。 */
        public final String label;
        /** 原始目录名（缓存根散文件等场景为空）。 */
        public final String rawName;
        public final long bytes;
        public final int files;
        public final boolean cache;

        Item(File dir, String label, String rawName, long bytes, int files, boolean cache) {
            this.dir = dir;
            this.label = label;
            this.rawName = rawName == null ? "" : rawName;
            this.bytes = bytes;
            this.files = files;
            this.cache = cache;
        }
    }

    public static final class Report {
        public final List<Item> cache;
        public final List<Item> data;
        public final long cacheBytes;
        public final long dataBytes;
        public final long freeBytes;
        public final long totalBytes;
        public final long scannedAt;

        Report(List<Item> cache, List<Item> data, long cacheBytes, long dataBytes,
                long freeBytes, long totalBytes, long scannedAt) {
            this.cache = cache;
            this.data = data;
            this.cacheBytes = cacheBytes;
            this.dataBytes = dataBytes;
            this.freeBytes = freeBytes;
            this.totalBytes = totalBytes;
            this.scannedAt = scannedAt;
        }
    }

    private static final String DOWNLOAD_DIR = "MinewaysMobile";

    private StorageCenter() {
    }

    /** 扫描全部目录。会遍历文件树，请在后台线程调用。 */
    public static Report scan(Context c) {
        Context app = c.getApplicationContext();
        List<Item> cache = new ArrayList<>();
        List<Item> data = new ArrayList<>();

        // ── 缓存：内部 cache + 外部 cache（全部可清）
        scanCacheRoot(app.getCacheDir(), "内部缓存", cache, data);
        scanCacheRoot(app.getExternalCacheDir(), "外部缓存", cache, data);

        // ── 产物与数据：应用专属外部目录
        File ext = app.getExternalFilesDir(null);
        if (ext != null) {
            scanDataRoot(ext, data);
        }
        // ── 内部 files 子目录（日志、转换临时产物等）
        scanDataRoot(app.getFilesDir(), data);
        // ── 公共下载目录里的产物（只读统计，永不清理）
        try {
            File dl = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS), DOWNLOAD_DIR);
            if (dl.exists() && dl.isDirectory()) {
                long[] sz = sizeOf(dl);
                if (sz[1] > 0) {
                    data.add(new Item(dl, "下载目录产物（导出包 / 图片 / 地图）",
                            "Download/" + DOWNLOAD_DIR, sz[0], (int) Math.min(Integer.MAX_VALUE, sz[1]), false));
                }
            }
        } catch (Throwable ignored) {
        }

        sort(cache);
        sort(data);
        long cb = sum(cache);
        long db = sum(data);

        long free = 0;
        long total = 0;
        try {
            StatFs fs = new StatFs(ext != null ? ext.getAbsolutePath() : app.getFilesDir().getAbsolutePath());
            free = fs.getAvailableBytes();
            total = fs.getTotalBytes();
        } catch (Throwable ignored) {
        }
        return new Report(cache, data, cb, db, free, total, System.currentTimeMillis());
    }

    /**
     * 清空缓存目录（内部 + 外部缓存）；返回释放的字节数。
     * 只删缓存根下的内容，任何不在缓存根下的路径都会被跳过。
     */
    public static long clearCache(Context c) {
        Context app = c.getApplicationContext();
        long before = sizeOfList(app);
        deleteChildren(app.getCacheDir());
        deleteChildren(app.getExternalCacheDir());
        long after = sizeOfList(app);
        long freed = before - after;
        return freed > 0 ? freed : 0;
    }

    private static long sizeOfList(Context app) {
        long n = 0;
        n += sizeOf(app.getCacheDir())[0];
        n += sizeOf(app.getExternalCacheDir())[0];
        return n;
    }

    // ---------------------------------------------------------------- 扫描目录

    private static void scanCacheRoot(File root, String rootLabel, List<Item> cache, List<Item> data) {
        if (root == null || !root.exists() || !root.isDirectory()) {
            return;
        }
        File[] kids = root.listFiles();
        if (kids == null) {
            return;
        }
        long looseBytes = 0;
        int looseFiles = 0;
        for (File k : kids) {
            if (k == null) {
                continue;
            }
            if (k.isDirectory()) {
                long[] sz = sizeOf(k);
                if (sz[1] > 0) {
                    cache.add(new Item(k, cacheLabel(k.getName()), k.getName(), sz[0], (int) Math.min(Integer.MAX_VALUE, sz[1]), true));
                }
            } else {
                long[] sz = sizeOf(k);
                looseBytes += sz[0];
                looseFiles++;
            }
        }
        if (looseFiles > 0) {
            cache.add(new Item(root, rootLabel + "根目录", "", looseBytes, looseFiles, true));
        }
    }

    private static void scanDataRoot(File root, List<Item> data) {
        if (root == null || !root.exists() || !root.isDirectory()) {
            return;
        }
        File[] kids = root.listFiles();
        if (kids == null) {
            return;
        }
        long looseBytes = 0;
        int looseFiles = 0;
        for (File k : kids) {
            if (k == null) {
                continue;
            }
            if (k.isDirectory()) {
                long[] sz = sizeOf(k);
                if (sz[1] > 0) {
                    data.add(new Item(k, dataLabel(k.getName()), k.getName(), sz[0], (int) Math.min(Integer.MAX_VALUE, sz[1]), false));
                }
            } else {
                long[] sz = sizeOf(k);
                looseBytes += sz[0];
                looseFiles++;
            }
        }
        if (looseFiles > 0) {
            data.add(new Item(root, "其它文件（" + shortDir(root) + "）", "", looseBytes, looseFiles, false));
        }
    }

    private static String shortDir(File root) {
        String p = root == null ? "" : root.getAbsolutePath();
        int i = p.lastIndexOf("/files");
        return i >= 0 ? p.substring(Math.max(0, i + 1)) : (root == null ? "" : root.getName());
    }

    private static void sort(List<Item> list) {
        Collections.sort(list, new Comparator<Item>() {
            @Override
            public int compare(Item a, Item b) {
                return Long.compare(b.bytes, a.bytes);
            }
        });
    }

    private static long sum(List<Item> list) {
        long n = 0;
        for (Item i : list) {
            n += i.bytes;
        }
        return n;
    }

    // ---------------------------------------------------------------- 递归统计 / 删除

    /** @return {字节数, 文件数} */
    static long[] sizeOf(File f) {
        long bytes = 0;
        long files = 0;
        if (f == null) {
            return new long[]{0, 0};
        }
        try {
            if (f.isDirectory()) {
                File[] kids = f.listFiles();
                if (kids != null) {
                    for (File k : kids) {
                        if (k == null) {
                            continue;
                        }
                        if (k.isDirectory() && !isSymlink(k)) {
                            long[] sz = sizeOf(k);
                            bytes += sz[0];
                            files += sz[1];
                        } else if (k.isFile()) {
                            bytes += k.length();
                            files++;
                        }
                    }
                }
            } else if (f.isFile()) {
                bytes = f.length();
                files = 1;
            }
        } catch (Throwable ignored) {
        }
        return new long[]{bytes, files};
    }

    private static boolean isSymlink(File f) {
        try {
            File canonical = f.getCanonicalFile();
            return !canonical.getParentFile().getName().equals(f.getParentFile().getName());
        } catch (Throwable t) {
            return true;
        }
    }

    /** 删除目录下所有内容（保留目录本身）；只接受位于缓存根内的目标。 */
    private static void deleteChildren(File root) {
        if (root == null || !root.exists() || !root.isDirectory()) {
            return;
        }
        final String prefix;
        try {
            prefix = root.getCanonicalPath() + File.separator;
        } catch (Throwable t) {
            return;
        }
        File[] kids = root.listFiles();
        if (kids == null) {
            return;
        }
        for (File k : kids) {
            if (k == null) {
                continue;
            }
            try {
                String path = k.getCanonicalPath();
                if (!path.startsWith(prefix)) {
                    continue;   // 越界（符号链接等）一律跳过
                }
                deleteTree(k, prefix);
            } catch (Throwable ignored) {
            }
        }
    }

    private static void deleteTree(File f, String prefix) {
        if (f == null) {
            return;
        }
        try {
            if (!f.getCanonicalPath().startsWith(prefix)) {
                return;
            }
            if (f.isDirectory() && !isSymlink(f)) {
                File[] kids = f.listFiles();
                if (kids != null) {
                    for (File k : kids) {
                        deleteTree(k, prefix);
                    }
                }
            }
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- 名称 / 格式化

    static String cacheLabel(String name) {
        if ("plaza-img".equals(name)) return "资源广场图片缓存";
        if ("kgm_src".equals(name)) return "KGM 音频缓存";
        if ("aiops".equals(name)) return "AI 运算缓存";
        if ("uniextract".equals(name)) return "资源提取缓存";
        if ("packconv_tmp".equals(name)) return "材质包转换临时文件";
        if ("packconv_out".equals(name)) return "材质包转换缓存";
        if ("packconv".equals(name)) return "材质包转换缓存";
        if ("preview".equals(name)) return "模型预览缓存";
        if ("preview_import".equals(name)) return "预览导入缓存";
        if ("vault-in".equals(name)) return "保险箱临时缓存";
        if ("unz_".equals(name)) return "解压临时缓存";
        if ("magic".equals(name)) return "渲染器缓存";
        if ("covers".equals(name) || "img".equals(name) || "images".equals(name)) return "图片缓存";
        if ("webview".equals(name) || "WebView".equals(name)) return "网页内核缓存";
        return "缓存 · " + name;
    }

    static String dataLabel(String name) {
        if ("exports".equals(name)) return "存档 / 模型导出产物";
        if ("convert".equals(name)) return "格式转换产物";
        if ("repair".equals(name)) return "文件修复产物";
        if ("sparse".equals(name)) return "稀疏文件";
        if ("plaza".equals(name)) return "资源广场下载";
        if ("mocap".equals(name)) return "动作捕捉数据";
        if ("ysm".equals(name)) return "YSM 解密产物";
        if ("skin".equals(name)) return "皮肤 / 主题图片";
        if ("logan".equals(name)) return "日志诊断报告";
        if ("guardlink".equals(name)) return "安全守护数据";
        if ("komi".equals(name)) return "开源商店下载";
        if ("scrub".equals(name)) return "剪辑标识清除产物";
        if ("magic".equals(name)) return "渲染器与光影包";
        if ("lost+found".equals(name)) return "文件系统目录";
        if ("logs".equals(name)) return "运行日志";
        return "数据 · " + name;
    }

    /** 人类可读大小：B / KB / MB / GB。 */
    public static String format(long bytes) {
        if (bytes < 0) {
            bytes = 0;
        }
        if (bytes < 1024L) {
            return bytes + " B";
        }
        double kb = bytes / 1024.0;
        if (kb < 1024.0) {
            return String.format(Locale.US, "%.1f KB", kb);
        }
        double mb = kb / 1024.0;
        if (mb < 1024.0) {
            return String.format(Locale.US, "%.1f MB", mb);
        }
        double gb = mb / 1024.0;
        return String.format(Locale.US, "%.2f GB", gb);
    }
}
