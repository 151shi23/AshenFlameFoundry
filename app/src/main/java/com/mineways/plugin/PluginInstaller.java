package com.mineways.plugin;

import android.content.Context;
import android.net.Uri;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 插件安装流水线：选包 → sha256 → 静态扫描 → 解压（防 zip slip / 限额）→ 清单校验 → 落盘。
 */
public final class PluginInstaller {

    public static final long MAX_PACKAGE_BYTES = 2L * 1024 * 1024 * 1024;
    public static final long MAX_EXTRACT_BYTES = 4L * 1024 * 1024 * 1024;
    public static final int MAX_ENTRIES = 200000;
    private static final String MANIFEST = "manifest.json";

    public static final class Result {
        public final boolean ok;
        public final String message;
        public final PluginPackage pkg;

        Result(boolean ok, String message, PluginPackage pkg) {
            this.ok = ok;
            this.message = message;
            this.pkg = pkg;
        }

        static Result fail(String m) {
            return new Result(false, m, null);
        }
    }

    private PluginInstaller() {
    }

    public static Result install(Context ctx, Uri uri, File pluginsRoot, PluginPackage existing, boolean force) {
        if (uri == null) return Result.fail("没有选择安装包");
        ctx = ctx.getApplicationContext();
        File importDir = new File(ctx.getCacheDir(), "plugin_import");
        if (!importDir.exists()) importDir.mkdirs();
        File zip = new File(importDir, "import-" + System.currentTimeMillis() + ".zip");
        try {
            // 1. 拷入缓存并限制体积
            long copied = copyUri(ctx, uri, zip, MAX_PACKAGE_BYTES);
            if (copied < 0) {
                safeDelete(zip);
                return Result.fail("安装包超过 2GB 上限或读取失败");
            }
            if (copied == 0) {
                safeDelete(zip);
                return Result.fail("安装包是空文件");
            }
            String sha = sha256(zip);

            // 2. 静态扫描（命中直接拒装）
            List<String> hits = PluginScanner.scanZip(zip);
            if (!hits.isEmpty()) {
                safeDelete(zip);
                StringBuilder sb = new StringBuilder("含敏感调用，已拒装：\n");
                for (int i = 0; i < Math.min(hits.size(), 6); i++) {
                    sb.append("· ").append(hits.get(i)).append('\n');
                }
                return Result.fail(sb.toString().trim());
            }

            // 3. 读清单
            ZipFile zf = null;
            PluginManifest m;
            try {
                zf = new ZipFile(zip);
                ZipEntry me = zf.getEntry(MANIFEST);
                if (me == null) me = zf.getEntry("./" + MANIFEST);
                if (me == null) return Result.fail("安装包根目录缺少 manifest.json");
                byte[] mb = readEntry(zf.getInputStream(me), 1024 * 1024);
                if (mb == null) return Result.fail("manifest.json 过大");
                m = PluginManifest.parse(new String(mb, "UTF-8"));
            } catch (IllegalArgumentException e) {
                return Result.fail(e.getMessage());
            } catch (Throwable t) {
                return Result.fail("读取清单失败：" + t.getMessage());
            } finally {
                if (zf != null) try { zf.close(); } catch (Throwable ignored) {}
            }

            // 4. 版本与冲突检查
            if (com.mineways.localfeat.LocalFeatures.find(m.id) != null) {
                return Result.fail("插件 id 与内置功能冲突：" + m.id);
            }
            // 已有同 id 的旧目录：降级要强制（在解压前检查，避免把旧版本覆盖掉）
            File oldDir = new File(pluginsRoot, PluginManifest.flagId(m.id));
            String oldVer = null;
            if (oldDir.isDirectory()) {
                try {
                    File omf = new File(oldDir, MANIFEST);
                    if (omf.exists()) {
                        byte[] ob = PluginInstaller.readEntry(new java.io.FileInputStream(omf), 1024 * 1024);
                        if (ob != null) oldVer = PluginManifest.parse(new String(ob, "UTF-8")).version;
                    }
                } catch (Throwable ignored) {
                }
            }
            if (oldVer != null && !force) {
                int cmp = PluginManifest.compareVersion(m.version, oldVer);
                if (cmp < 0) {
                    return Result.fail("已有更高版本 " + oldVer + "，降级安装需要强制覆盖");
                }
            }
            List<PluginPackage> all = PluginManager.get(ctx).all();
            if (oldVer == null && all.size() >= PluginManager.MAX_PLUGINS) {
                return Result.fail("插件数量已达上限（" + PluginManager.MAX_PLUGINS + " 个）");
            }

            // 5. 解压到临时目录（zip slip / 限额 / 引用文件存在）
            File tmp = new File(pluginsRoot, ".tmp_" + PluginManifest.flagId(m.id) + "_" + System.currentTimeMillis());
            if (!tmp.mkdirs()) return Result.fail("无法创建插件目录");
            String err = extract(zip, tmp, m);
            if (err != null) {
                deleteTree(tmp);
                return Result.fail(err);
            }

            // 6. 原子落位：删旧目录 → 改名（所有插件共用，不针对任何特定插件）
            File target = new File(pluginsRoot, PluginManifest.flagId(m.id));
            if (target.exists()) {
                deleteTree(target);
                if (target.exists()) {
                    deleteTree(tmp);
                    return Result.fail("旧插件目录无法清除，请检查目录权限：" + target.getName());
                }
            }
            if (!tmp.renameTo(target)) {
                // 跨卷/被占用兜底：复制再删
                if (!copyTree(tmp, target)) {
                    deleteTree(tmp);
                    return Result.fail("插件落位失败");
                }
                deleteTree(tmp);
            }
            safeDelete(zip);

            // 7. 记录
            PluginPackage pkg = new PluginPackage();
            pkg.id = m.id;
            pkg.name = m.name;
            pkg.version = m.version;
            pkg.author = m.authorName;
            pkg.dir = target.getName();
            pkg.sha256 = sha;
            pkg.installedAt = System.currentTimeMillis();
            pkg.enabled = true;
            pkg.autoDisabled = false;
            pkg.manifest = m;
            return new Result(true, "已安装 " + m.name + " " + m.version, pkg);
        } catch (Throwable t) {
            safeDelete(zip);
            return Result.fail("安装失败：" + t.getMessage());
        }
    }

    /** 解压并校验所有条目；返回 null 表示成功。 */
    private static String extract(File zip, File tmp, PluginManifest m) {
        ZipFile zf = null;
        try {
            zf = new ZipFile(zip);
            Enumeration<? extends ZipEntry> en = zf.entries();
            int count = 0;
            long total = 0;
            boolean hasEntry = false;
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                count++;
                if (count > MAX_ENTRIES) return "安装包文件数超过 " + MAX_ENTRIES + " 上限";
                String raw = e.getName().replace('\\', '/');
                String name = PluginManifest.cleanRel(raw);
                if (name.isEmpty()) continue;
                // zip slip：拒绝 .. 与绝对路径
                if (raw.startsWith("/") || raw.contains("..") || name.contains("/../") || name.startsWith("../")) {
                    return "安装包含非法路径（zip slip）：" + raw;
                }
                File out = new File(tmp, name);
                String canonical = out.getCanonicalPath();
                if (!canonical.startsWith(tmp.getCanonicalPath() + File.separator)) {
                    return "安装包含非法路径：" + raw;
                }
                if (e.isDirectory()) {
                    out.mkdirs();
                    continue;
                }
                total += Math.max(0, e.getSize());
                if (total > MAX_EXTRACT_BYTES) return "解压后体积超过 4GB 上限";
                File parent = out.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();
                InputStream in = null;
                OutputStream os = null;
                try {
                    in = zf.getInputStream(e);
                    os = new FileOutputStream(out);
                    byte[] buf = new byte[8192];
                    int n;
                    long written = 0;
                    while ((n = in.read(buf)) > 0) {
                        written += n;
                        if (written + total > MAX_EXTRACT_BYTES + 8192) return "解压超过体积上限";
                        os.write(buf, 0, n);
                    }
                } finally {
                    try { if (in != null) in.close(); } catch (Throwable ignored) {}
                    try { if (os != null) os.close(); } catch (Throwable ignored) {}
                }
                if (name.equals(m.entry)) hasEntry = true;
            }
            if (!hasEntry) return "安装包缺少入口文件：" + m.entry;
            if (m.icon.length() > 0 && !new File(tmp, m.icon).exists()) {
                return "清单里的 icon 不存在：" + m.icon;
            }
            for (String lib : m.nativeLibs) {
                if (!new File(tmp, lib).exists()) return "清单里的 native.libs 不存在：" + lib;
            }
            return null;
        } catch (Throwable t) {
            return "解压失败：" + t.getMessage();
        } finally {
            if (zf != null) try { zf.close(); } catch (Throwable ignored) {}
        }
    }

    // ---------------------------------------------------------------- 工具

    private static long copyUri(Context ctx, Uri uri, File dst, long max) throws Exception {
        InputStream in = ctx.getContentResolver().openInputStream(uri);
        if (in == null) return -1;
        OutputStream os = new FileOutputStream(dst);
        try {
            byte[] buf = new byte[8192];
            long total = 0;
            int n;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > max) return -1;
                os.write(buf, 0, n);
            }
            return total;
        } finally {
            try { in.close(); } catch (Throwable ignored) {}
            try { os.close(); } catch (Throwable ignored) {}
        }
    }

    static String sha256(File f) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            InputStream in = new java.io.FileInputStream(f);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            in.close();
            byte[] d = md.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    public static byte[] readEntry(InputStream in, long max) {
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            long total = 0;
            int n;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > max) return null;
                bos.write(buf, 0, n);
            }
            return bos.toByteArray();
        } catch (Throwable t) {
            return null;
        } finally {
            try { in.close(); } catch (Throwable ignored) {}
        }
    }

    public static void safeDelete(File f) {
        try { if (f != null && f.exists()) f.delete(); } catch (Throwable ignored) {}
    }

    public static void deleteTree(File f) {
        if (f == null || !f.exists()) return;
        // 目录缺 x 位时 listFiles()/delete() 会静默失败，先补齐 rwx（对任意插件目录通用自愈）
        try {
            f.setWritable(true, false);
            f.setReadable(true, false);
            f.setExecutable(true, false);
        } catch (Throwable ignored) {}
        File[] cs = f.listFiles();
        if (cs != null) {
            for (File c : cs) deleteTree(c);
        }
        try { f.delete(); } catch (Throwable ignored) {}
    }

    private static boolean copyTree(File src, File dst) {
        try {
            if (src.isDirectory()) {
                if (!dst.mkdirs() && !dst.isDirectory()) return false;
                try {
                    dst.setWritable(true, false);
                    dst.setReadable(true, false);
                    dst.setExecutable(true, false);
                } catch (Throwable ignored) {}
                File[] cs = src.listFiles();
                if (cs != null) {
                    for (File c : cs) {
                        if (!copyTree(c, new File(dst, c.getName()))) return false;
                    }
                }
                return true;
            }
            InputStream in = new java.io.FileInputStream(src);
            OutputStream os = new FileOutputStream(dst);
            try {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
            } finally {
                try { in.close(); } catch (Throwable ignored) {}
                try { os.close(); } catch (Throwable ignored) {}
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
