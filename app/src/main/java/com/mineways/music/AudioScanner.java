package com.mineways.music;

import android.content.Context;
import android.os.Environment;
import android.text.TextUtils;

import com.mineways.ShizukuWorldImporter;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 本机音频扫描：把手机里的音频文件找出来给用户挑。
 *
 * <p><b>为什么不能只用 MediaStore</b>：KGM / KGMA / VPR 是第三方加密格式，系统媒体库
 * 根本不索引（MIME 认不出来），所以用 MediaStore 查永远查不到酷狗下载的歌 ——
 * 而这恰恰是本播放器的主要目标。
 *
 * <p>所以走三层，按可靠性从高到低：
 * <ol>
 *   <li><b>Shizuku</b>（首选）：以 shell 身份跑 {@code find}，一次扫全盘。
 *       不受 Android 11+ 分区存储限制，{@code /storage/emulated/0} 下任何目录都读得到，
 *       速度也最快（native find，不是 Java 递归）；</li>
 *   <li><b>直接递归</b>：应用自己能读的目录（Music / Download / 各 App 公开目录）直接走 File 树；</li>
 *   <li><b>MediaStore</b>：兜底，只覆盖系统认得的普通音频。</li>
 * </ol>
 *
 * <p>扫描本身只读目录项、不读文件内容，因此很快；真正读文件是在用户点了某一条之后。
 */
public final class AudioScanner {

    /** 认作音频的扩展名（含酷狗家族）。 */
    private static final String[] EXTS = {
            "kgm", "kgma", "vpr", "kgg",
            "flac", "mp3", "m4a", "aac", "wav", "ogg", "opus", "ape", "wma", "aiff", "aif", "mp2", "mka"
    };

    /** 一次扫描最多返回多少条，防极端情况下列表撑爆内存。 */
    private static final int MAX_TRACKS = 3000;

    /**
     * 扫描优先看的目录（这些命中率高，先扫完就能出结果）。
     *
     * <p>必须写相对外部存储根的完整路径，不能只写第一层 —— 酷狗把下载放在
     * {@code Download/kgmusic/download/kgmusic/} 这种<b>四层深</b>的目录里，
     * 只扫第一层 {@code Download} 的子目录列表是找不到它的（以前的 bug）。
     */
    private static final String[] HOT_DIRS = {
            // 酷狗默认下载目录（用户实测路径，放最前）
            "Download/kgmusic/download/kgmusic",
            "Download/kgmusic/download",
            "Download/kgmusic",
            "Download/KuGou", "Download/kugou", "Download/酷狗音乐",
            "kgmusic/download/kgmusic", "kgmusic/download", "kgmusic",
            "Music", "Download", "Downloads", "Documents",
            "KuGou", "kugou", "酷狗音乐",
            "netease", "cloudmusic", "网易云音乐",
            "MIUI/sound_recorder", "Recordings", "录音"
    };

    /** 一条扫描结果。 */
    public static final class Track {
        public final String path;
        public final String name;
        public final long size;
        public final String ext;
        /** 是否 KGM 家族（要解密）。 */
        public final boolean kgm;

        Track(String path, String name, long size, String ext, boolean kgm) {
            this.path = path;
            this.name = name;
            this.size = size;
            this.ext = ext;
            this.kgm = kgm;
        }

        public String sizeText() {
            if (size <= 0) {
                return "";
            }
            if (size < 1024) {
                return size + " B";
            }
            if (size < 1048576) {
                return (size / 1024) + " KB";
            }
            return String.format(Locale.ROOT, "%.1f MB", size / 1048576.0);
        }
    }

    /** 进度回调（都在后台线程，界面自己切主线程）。 */
    public interface Listener {
        /** @param note 当前在干什么，给界面显示 */
        void onProgress(String note);

        /** 扫完了。 */
        void onDone(List<Track> tracks, String note);
    }

    private AudioScanner() {
    }

    /** 外部存储根：优先用 Environment，拿不到就写死标准路径。 */
    public static String root() {
        try {
            File f = Environment.getExternalStorageDirectory();
            if (f != null) {
                return f.getAbsolutePath();
            }
        } catch (Throwable ignored) {
        }
        return "/storage/emulated/0";
    }

    /**
     * 扫描本机音频。
     *
     * <p>必须在后台线程调（内部会跑 shell / 递归）。
     */
    public static void scan(Context ctx, Listener cb) {
        Set<String> seen = new LinkedHashSet<>();
        List<Track> out = new ArrayList<>();

        // ---- 一：Shizuku find（最快最全）
        if (ShizukuWorldImporter.isReady()) {
            cb.onProgress("Shizuku 已授权，正在全盘扫描…");
            try {
                List<String> paths = shizukuFind();
                if (!paths.isEmpty()) {
                    cb.onProgress("找到 " + paths.size() + " 个候选，正在读取大小…");
                    collect(paths, seen, out, true);
                    if (!out.isEmpty()) {
                        finish(out, cb, "Shizuku 扫描");
                        return;
                    }
                }
            } catch (Throwable ignored) {
            }
        } else {
            cb.onProgress("未授权 Shizuku，改用应用可读目录扫描…");
        }

        // ---- 二：直接递归自己能读的目录（热目录已含酷狗四层深路径）
        List<File> roots = readableRoots();
        int i = 0;
        for (File r : roots) {
            if (out.size() >= MAX_TRACKS) {
                break;
            }
            i++;
            cb.onProgress("扫描 " + r.getName() + "（" + i + "/" + roots.size() + "）…");
            walk(r, seen, out, 0);
        }

        // ---- 三：MediaStore 兜底。KGM 一般不被索引，但 .kgm.flac 的 MIME 常被认成
        //      audio/flac 而进库；另外它也能覆盖前两条都失败时的普通音频。
        if (out.size() < MAX_TRACKS) {
            cb.onProgress("补查系统媒体库…");
            try {
                collectFromMediaStore(ctx, seen, out);
            } catch (Throwable ignored) {
            }
        }

        finish(out, cb, out.isEmpty()
                ? "没有找到音频文件（可长按扫描按钮看诊断）"
                : "目录 + 媒体库扫描");
    }

    /** 从 MediaStore 补齐路径。只看路径和显示名，不读文件内容。 */
    private static void collectFromMediaStore(Context ctx, Set<String> seen, List<Track> out) {
        android.content.ContentResolver cr = ctx.getContentResolver();
        android.net.Uri uri = android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        String[] projection = {
                android.provider.MediaStore.Audio.Media.DATA,
                android.provider.MediaStore.Audio.Media.DISPLAY_NAME,
                android.provider.MediaStore.Audio.Media.SIZE
        };
        android.database.Cursor c = null;
        try {
            c = cr.query(uri, projection, null, null, null);
            if (c == null) {
                return;
            }
            int iPath = c.getColumnIndex(projection[0]);
            int iName = c.getColumnIndex(projection[1]);
            int iSize = c.getColumnIndex(projection[2]);
            while (c.moveToNext() && out.size() < MAX_TRACKS) {
                String path = iPath >= 0 ? c.getString(iPath) : null;
                if (path == null || path.length() == 0) {
                    continue;
                }
                String name = iName >= 0 ? c.getString(iName) : null;
                if (name == null || name.length() == 0) {
                    name = path.substring(path.lastIndexOf('/') + 1);
                }
                long size = iSize >= 0 ? c.getLong(iSize) : 0;
                addFile(path, name, size, seen, out, false);
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) {
                try {
                    c.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static void finish(List<Track> out, Listener cb, String how) {
        Collections.sort(out, (a, b) -> {
            // KGM 排前面（本播放器的目标），其余按名字
            if (a.kgm != b.kgm) {
                return a.kgm ? -1 : 1;
            }
            return a.name.compareToIgnoreCase(b.name);
        });
        if (out.size() > MAX_TRACKS) {
            out = new ArrayList<>(out.subList(0, MAX_TRACKS));
        }
        cb.onDone(out, how + " · 共 " + out.size() + " 个音频");
    }

    // ------------------------------------------------------------ Shizuku

    /**
     * 用 Shizuku 跑一条 find，把所有音频文件路径打出来。
     *
     * <p>{@code -iname} 逐个写扩展名而不是用正则：busybox / toybox 的 find 对
     * {@code -regex} 支持不一致，{@code -iname} 到处都能跑。
     */
    private static List<String> shizukuFind() {
        StringBuilder cmd = new StringBuilder();
        cmd.append("find '").append(root()).append("' -type f \\(");
        for (int i = 0; i < EXTS.length; i++) {
            if (i > 0) {
                cmd.append(" -o ");
            }
            cmd.append("-iname '*.").append(EXTS[i]).append("'");
        }
        cmd.append("\\) 2>/dev/null");
        String out = ShizukuWorldImporter.execShell(new String[]{"/system/bin/sh", "-c", cmd.toString()});
        List<String> list = new ArrayList<>();
        if (TextUtils.isEmpty(out)) {
            return list;
        }
        for (String line : out.split("\n")) {
            String p = line.trim();
            if (p.length() > 3 && p.startsWith("/")) {
                list.add(p);
            }
        }
        return list;
    }

    // ------------------------------------------------------------ 目录递归

    /** 应用自己能读的目录：外部存储根 + 几个高频子目录 + 应用私有目录。 */
    private static List<File> readableRoots() {
        List<File> roots = new ArrayList<>();
        File ext = new File(root());

        // 热目录优先。注意：**不要先用 canRead() 过滤** —— Android 11+ 分区存储下
        // File.canRead() 对外部存储经常返回 false，即使实际 listFiles() 能拿到东西
        // （尤其是声明了 MANAGE_EXTERNAL_STORAGE 或 Shizuku 授权之后）。
        // 正确做法是直接试 listFiles()：拿得到就扫，拿不到自然返回 null。
        for (String hot : HOT_DIRS) {
            File f = new File(ext, hot);
            if (f.isDirectory() && canList(f) && !roots.contains(f)) {
                roots.add(f);
            }
        }

        // 外部存储根下的第一层目录兜底（跳过 Android/ 这个别的 App 沙箱）
        File[] kids = ext.listFiles();
        if (kids != null) {
            for (File k : kids) {
                if (k.isDirectory() && !"Android".equals(k.getName()) && !roots.contains(k)) {
                    roots.add(k);
                }
            }
        }
        return roots;
    }

    /** 真的尝试列一下目录，能不能读让 listFiles() 说话，不看 canRead() 的谎报。 */
    private static boolean canList(File dir) {
        try {
            File[] kids = dir.listFiles();
            return kids != null;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void walk(File dir, Set<String> seen, List<Track> out, int depth) {
        if (dir == null || depth > 8 || out.size() >= MAX_TRACKS) {
            return;
        }
        File[] kids;
        try {
            kids = dir.listFiles();
        } catch (Throwable t) {
            return;
        }
        if (kids == null) {
            return;
        }
        for (File k : kids) {
            if (out.size() >= MAX_TRACKS) {
                return;
            }
            try {
                if (k.isDirectory()) {
                    // Android/data 下是别的应用的沙箱，普通权限进不去，跳过省时间
                    if (!"Android".equals(k.getName())) {
                        walk(k, seen, out, depth + 1);
                    }
                } else {
                    addFile(k.getAbsolutePath(), k.getName(), k.length(), seen, out, true);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    // ------------------------------------------------------------ 公共

    private static void collect(List<String> paths, Set<String> seen, List<Track> out,
            boolean statSize) {
        for (String p : paths) {
            if (out.size() >= MAX_TRACKS) {
                return;
            }
            String name = p.substring(p.lastIndexOf('/') + 1);
            long size = 0;
            if (statSize) {
                try {
                    // 同样不看 canRead()：Shizuku 找到的路径本应用可能没权限读，
                    // 但 f.length() 常常仍能拿到；拿不到就是 0，不影响是否入列表。
                    size = new File(p).length();
                } catch (Throwable ignored) {
                }
            }
            addFile(p, name, size, seen, out, false);
        }
    }

    private static void addFile(String path, String name, long size, Set<String> seen,
            List<Track> out, boolean checkExt) {
        if (path == null || name == null) {
            return;
        }
        String lower = name.toLowerCase(Locale.ROOT);
        String ext = extOf(lower);
        if (ext.isEmpty() || !isAudioExt(ext)) {
            return;
        }
        if (!seen.add(path)) {
            return;
        }
        boolean kgm = KgmCore.looksKgmName(lower);
        out.add(new Track(path, name, size, ext, kgm));
    }

    private static String extOf(String lowerName) {
        // a.kgm.flac → kgm（KGM 家族优先）
        if (lowerName.endsWith(".kgm.flac") || lowerName.endsWith(".kgm.mp3")
                || lowerName.endsWith(".kgm.ogg") || lowerName.endsWith(".kgm.m4a")
                || lowerName.endsWith(".kgm.wav")) {
            return "kgm";
        }
        if (lowerName.endsWith(".vpr.flac") || lowerName.endsWith(".vpr.mp3")) {
            return "vpr";
        }
        int d = lowerName.lastIndexOf('.');
        return d >= 0 && d < lowerName.length() - 1 ? lowerName.substring(d + 1) : "";
    }

    private static boolean isAudioExt(String ext) {
        for (String e : EXTS) {
            if (e.equals(ext)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 保证某个路径能被本应用读到。
     *
     * <p>Shizuku 扫出来的路径可能落在别的应用沙箱里（比如酷狗自己的下载目录），
     * 普通权限打不开。这时用 Shizuku 把它复制到应用缓存再读 ——
     * <b>复制的是原始加密文件</b>，解密后的明文音频仍然只在内存里，不落盘。
     *
     * @return 可读的 File；拿不到返回 null
     */
    public static File ensureReadable(Context ctx, String path) {
        File src = new File(path);
        if (src.isFile() && src.canRead()) {
            return src;
        }
        if (!ShizukuWorldImporter.isReady()) {
            return null;
        }
        try {
            File dir = new File(ctx.getCacheDir(), "kgm_src");
            if (!dir.exists() && !dir.mkdirs()) {
                return null;
            }
            String name = src.getName();
            File dst = new File(dir, Math.abs(path.hashCode()) + "_" + name);
            if (dst.isFile() && dst.length() > 0) {
                return dst;
            }
            String cmd = "cp '" + path.replace("'", "'\\''") + "' '"
                    + dst.getAbsolutePath().replace("'", "'\\''") + "' 2>/dev/null; "
                    + "chmod 600 '" + dst.getAbsolutePath().replace("'", "'\\''") + "'";
            ShizukuWorldImporter.execShell(new String[]{"/system/bin/sh", "-c", cmd});
            return dst.isFile() && dst.length() > 0 ? dst : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /** 清掉扫描时复制到缓存的临时文件。 */
    public static void clearCache(Context ctx) {
        try {
            File dir = new File(ctx.getCacheDir(), "kgm_src");
            File[] kids = dir.listFiles();
            if (kids == null) {
                return;
            }
            for (File k : kids) {
                // 只删本类生成的（数字前缀），别动用户其它缓存
                if (k.isFile() && k.getName().matches("^-?\\d+_.*")) {
                    //noinspection ResultOfMethodCallIgnored
                    k.delete();
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** 给诊断用：当前是否走 Shizuku。 */
    public static boolean shizukuReady() {
        try {
            return ShizukuWorldImporter.isReady();
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 诊断：直接查用户给的某个具体路径能不能被扫到 / 读到。
     *
     * <p>用户报「这个目录扫不到」时，用这个把每一步的结果打出来：
     * 文件存不存在、canRead 报什么、能不能 listFiles、Shizuku 在不在、find 有没有输出。
     * 全部塞进一个字符串，界面直接显示，不用连 logcat。
     */
    public static String diagnose(Context ctx, String path) {
        StringBuilder sb = new StringBuilder();
        sb.append("路径: ").append(path).append('\n');
        sb.append("外部存储根: ").append(root()).append('\n');
        sb.append("Shizuku: ").append(shizukuReady() ? "已就绪" : "未授权").append('\n');

        File f = new File(path);
        sb.append("exists: ").append(f.exists()).append('\n');
        sb.append("isFile: ").append(f.isFile()).append('\n');
        sb.append("canRead: ").append(f.canRead()).append('\n');
        try {
            sb.append("length: ").append(f.length()).append('\n');
        } catch (Throwable t) {
            sb.append("length: ERR ").append(t.getMessage()).append('\n');
        }

        String lower = path.toLowerCase(Locale.ROOT);
        String ext = extOf(lower);
        sb.append("识别扩展名: ").append(ext).append('\n');
        sb.append("是音频: ").append(isAudioExt(ext)).append('\n');
        sb.append("是KGM: ").append(KgmCore.looksKgmName(lower)).append('\n');

        File parent = f.getParentFile();
        if (parent != null) {
            File[] kids = parent.listFiles();
            sb.append("父目录项数: ").append(kids == null ? "null(读不到)" : kids.length).append('\n');
        }

        if (shizukuReady()) {
            String out = ShizukuWorldImporter.execShell(new String[]{"/system/bin/sh", "-c",
                    "ls -l '" + path.replace("'", "'\\''") + "' 2>&1"});
            sb.append("Shizuku ls: ").append(out == null ? "null" : out).append('\n');
        }
        return sb.toString();
    }

    /** 未使用，保留给将来按目录扫描。 */
    static Set<String> newSeen() {
        return new HashSet<>();
    }
}
