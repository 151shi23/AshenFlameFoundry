package com.mineways.plugin;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import com.mineways.cloud.CloudFlags;
import com.mineways.home.HomeIndex;
import com.mineways.localfeat.LocalFeatures;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 插件管理单例：安装 / 卸载 / 启停 / 列表 / 云控黑名单 / 崩溃计数。
 *
 * <p>数据落在 {@code files/plugins/registry.json}；插件目录 {@code files/plugins/<id>/}。
 * 云控键：{@code plugin_on}（总开关，默认开）、{@code plugin_<id>_on}（单插件）、
 * {@code plugin_center_on}（管理入口）、{@code plugin_block}（远程强制下架，逗号分隔 id）。
 */
public final class PluginManager {

    public static final int MAX_PLUGINS = 500;
    private static final String PREFS = "aff_plugins";
    private static final String K_BLOCKED = "blocked";
    private static final String K_CLOUD_REMOVED = "cloud_removed";
    private static final String K_CRASH = "crash_";
    private static final long CRASH_WINDOW_MS = 5L * 60 * 1000;

    private static volatile PluginManager INSTANCE;

    private final Context app;
    private final File root;
    private final Map<String, PluginPackage> map = new LinkedHashMap<>();

    private PluginManager(Context c) {
        this.app = c.getApplicationContext();
        this.root = new File(app.getFilesDir(), "plugins");
    }

    public static PluginManager get(Context c) {
        if (INSTANCE == null) {
            synchronized (PluginManager.class) {
                if (INSTANCE == null) INSTANCE = new PluginManager(c);
            }
        }
        return INSTANCE;
    }

    public File rootDir() {
        return root;
    }

    public File pluginDir(PluginPackage p) {
        return new File(root, p.dir == null || p.dir.isEmpty() ? PluginManifest.flagId(p.id) : p.dir);
    }

    // ---------------------------------------------------------------- 云控

    /** 插件系统总开关（默认开）。 */
    public static boolean systemOn() {
        try {
            return CloudFlags.bool("plugin_on", true);
        } catch (Throwable t) {
            return true;
        }
    }

    /** 管理入口是否显示。 */
    public static boolean centerOn() {
        return systemOn() && safeBool("plugin_center_on", true);
    }

    private static boolean safeBool(String key, boolean def) {
        try {
            return CloudFlags.bool(key, def);
        } catch (Throwable t) {
            return def;
        }
    }

    public String flagKey(PluginPackage p) {
        return "plugin_" + PluginManifest.flagId(p.id) + "_on";
    }

    public boolean enabled(PluginPackage p) {
        if (p == null) return false;
        if (!systemOn()) return false;
        if (!p.enabled || p.autoDisabled) return false;
        if (localBlocked().contains(p.id)) return false;
        if (cloudBlockList().contains(p.id)) return false;
        return safeBool(flagKey(p), true);
    }

    // ---------------------------------------------------------------- 注册表读写

    private File registryFile() {
        return new File(root, "registry.json");
    }

    public synchronized void init() {
        try {
            if (!root.exists()) root.mkdirs();
            cleanupTmp();
            installBuiltins();
            load();
            markBuiltins();   // 迁移：老 registry 里已安装的内置插件补打 builtin 标记
            enforceCloudBlock();
        } catch (Throwable ignored) {
        }
        try {
            for (PluginPackage p : enabledList()) PluginExt.loadFromManifest(p);
        } catch (Throwable ignored) {
        }
        project();
    }

    /**
     * 安装/更新 APK 内置插件：assets/builtin_plugins/&lt;dir&gt;/ 下的插件目录。
     *
     * <p>内置插件随 APK 分发，首次启动或版本升级时自动复制到 files/plugins/ 并注册；
     * 用户仍可停用、云端仍可下架（遵守插件宪法），但不可卸载。版本不降级、不覆盖用户数据目录。
     */
    private void installBuiltins() {
        try {
            String[] dirs = app.getAssets().list("builtin_plugins");
            if (dirs == null || dirs.length == 0) return;
            for (String dir : dirs) {
                try {
                    String base = "builtin_plugins/" + dir;
                    String[] files = app.getAssets().list(base);
                    if (files == null || files.length == 0) continue;
                    // 读内置清单
                    byte[] mb = readAsset(app, base + "/manifest.json");
                    if (mb == null || mb.length > 1024 * 1024) continue;
                    PluginManifest pm = PluginManifest.parse(new String(mb, "UTF-8"));
                    if (pm == null || pm.id.isEmpty()) continue;

                    File target = new File(root, pm.id);
                    File mf = new File(target, "manifest.json");
                    // 已安装且版本 >= 内置版本 → 跳过（不降级、不覆盖用户配置）
                    if (mf.isFile()) {
                        byte[] ob = PluginInstaller.readEntry(new FileInputStream(mf), 1024 * 1024);
                        PluginManifest om = ob == null ? null
                                : PluginManifest.parse(new String(ob, "UTF-8"));
                        if (om != null && compareVer(om.version, pm.version) >= 0) continue;
                    }
                    // 复制内置文件到目标目录（覆盖旧版本文件，保留 plugin_data 用户数据）
                    copyAssetTree(app, base, target);
                    // 注册到注册表（新包或更新版本）
                    PluginPackage p = map.get(pm.id);
                    if (p == null) {
                        p = new PluginPackage();
                        p.id = pm.id;
                        p.dir = pm.id;
                        p.installedAt = System.currentTimeMillis();
                    }
                    p.name = pm.name;
                    p.version = pm.version;
                    p.author = pm.authorName;
                    p.builtin = true;
                    map.put(pm.id, p);
                    save();
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static byte[] readAsset(Context c, String path) {
        java.io.InputStream in = null;
        try {
            in = c.getAssets().open(path);
            return PluginInstaller.readEntry(in, 4 * 1024 * 1024);
        } catch (Throwable t) {
            return null;
        } finally {
            if (in != null) try { in.close(); } catch (Throwable ignored) {}
        }
    }

    private static void copyAssetTree(Context c, String assetBase, File target) {
        try {
            String[] files = c.getAssets().list(assetBase);
            if (files == null) return;
            if (!target.exists()) target.mkdirs();
            for (String f : files) {
                String rel = assetBase + "/" + f;
                String[] children = c.getAssets().list(rel);
                if (children != null && children.length > 0) {
                    copyAssetTree(c, rel, new File(target, f));
                } else {
                    byte[] data = readAsset(c, rel);
                    if (data == null) continue;
                    File out = new File(target, f);
                    File parent = out.getParentFile();
                    if (parent != null && !parent.exists()) parent.mkdirs();
                    java.io.FileOutputStream os = new java.io.FileOutputStream(out);
                    os.write(data);
                    os.flush();
                    os.close();
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** 迁移：把 assets 里存在的内置插件在已加载注册表里补打 builtin 标记（老版本 registry 无此字段）。 */
    private void markBuiltins() {
        try {
            String[] dirs = app.getAssets().list("builtin_plugins");
            if (dirs == null || dirs.length == 0) return;
            boolean changed = false;
            for (String dir : dirs) {
                try {
                    byte[] mb = readAsset(app, "builtin_plugins/" + dir + "/manifest.json");
                    if (mb == null) continue;
                    PluginManifest pm = PluginManifest.parse(new String(mb, "UTF-8"));
                    if (pm == null || pm.id.isEmpty()) continue;
                    PluginPackage p = map.get(pm.id);
                    if (p != null && !p.builtin) { p.builtin = true; changed = true; }
                } catch (Throwable ignored) {}
            }
            if (changed) save();
        } catch (Throwable ignored) {}
    }

    /** 版本比较：a > b 返回正数，相等 0，a < b 返回负数。 */
    private static int compareVer(String a, String b) {
        try {
            String[] x = a.split("\\."), y = b.split("\\.");
            int n = Math.max(x.length, y.length);
            for (int i = 0; i < n; i++) {
                int xi = i < x.length ? Integer.parseInt(x[i]) : 0;
                int yi = i < y.length ? Integer.parseInt(y[i]) : 0;
                if (xi != yi) return xi - yi;
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    private void cleanupTmp() {
        try {
            File[] fs = root.listFiles();
            if (fs == null) return;
            for (File f : fs) {
                if (f.getName().startsWith(".tmp_")) PluginInstaller.deleteTree(f);
            }
        } catch (Throwable ignored) {
        }
    }

    private void load() {
        map.clear();
        try {
            File f = registryFile();
            if (!f.exists()) return;
            byte[] b = PluginInstaller.readEntry(new FileInputStream(f), 4 * 1024 * 1024);
            if (b == null) return;
            JSONObject o = new JSONObject(new String(b, "UTF-8"));
            JSONArray arr = o.optJSONArray("plugins");
            if (arr == null) return;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject po = arr.optJSONObject(i);
                if (po == null) continue;
                PluginPackage p = PluginPackage.fromJson(po);
                if (p.id.isEmpty()) continue;
                // 目录不存在（被手动删/云端清理）→ 视为未安装
                if (!pluginDir(p).isDirectory()) continue;
                p.manifest = readManifest(p);
                if (p.manifest == null) continue;
                map.put(p.id, p);
            }
        } catch (Throwable ignored) {
        }
    }

    public PluginManifest readManifest(PluginPackage p) {
        try {
            File mf = new File(pluginDir(p), "manifest.json");
            if (!mf.exists()) return null;
            byte[] b = PluginInstaller.readEntry(new FileInputStream(mf), 1024 * 1024);
            if (b == null) return null;
            return PluginManifest.parse(new String(b, "UTF-8"));
        } catch (Throwable t) {
            return null;
        }
    }

    private void save() {
        try {
            if (!root.exists()) root.mkdirs();
            JSONArray arr = new JSONArray();
            for (PluginPackage p : map.values()) arr.put(p.toJson());
            JSONObject o = new JSONObject();
            o.put("plugins", arr);
            File tmp = new File(root, "registry.json.tmp");
            java.io.FileOutputStream os = new java.io.FileOutputStream(tmp);
            os.write(o.toString().getBytes("UTF-8"));
            os.flush();
            try { os.getFD().sync(); } catch (Throwable ignored) {}
            os.close();
            File dst = registryFile();
            if (dst.exists()) dst.delete();
            tmp.renameTo(dst);
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- 查询

    public synchronized List<PluginPackage> all() {
        return new ArrayList<>(map.values());
    }

    public synchronized PluginPackage find(String id) {
        return id == null ? null : map.get(id);
    }

    public synchronized List<PluginPackage> enabledList() {
        List<PluginPackage> out = new ArrayList<>();
        for (PluginPackage p : map.values()) {
            if (enabled(p)) out.add(p);
        }
        return out;
    }

    // ---------------------------------------------------------------- 安装 / 卸载 / 启停

    public synchronized PluginInstaller.Result install(Context ctx, Uri uri, boolean force) {
        if (!systemOn()) {
            return new PluginInstaller.Result(false, "插件系统已被云端关闭", null);
        }
        // 插件安装前钩子：可拒绝安装或强制覆盖（由已启用插件通过 script 注册）
        try {
            org.json.JSONObject pre = PluginHooks.installBefore(ctx, "", "");
            if (!pre.optBoolean("allow", true)) {
                return new PluginInstaller.Result(false,
                        pre.optString("message", "安装已被插件拦截"), null);
            }
            if (pre.optBoolean("force", false)) force = true;
        } catch (Throwable ignored) {
        }
        // 先按未知 id 解包（需要在包内读 id）→ 已有同 id 时交给 installer 做版本判断
        PluginInstaller.Result probe = PluginInstaller.install(ctx, uri, root, null, force);
        if (!probe.ok) {
            // 可能是降级：只有已有插件时报降级提示
            return probe;
        }
        PluginPackage old = find(probe.pkg.id);
        if (old != null && !force
                && PluginManifest.compareVersion(probe.pkg.version, old.version) < 0) {
            return new PluginInstaller.Result(false, "已有更高版本 " + old.version + "，降级安装需要强制覆盖", null);
        }
        if (old == null && map.size() >= MAX_PLUGINS) {
            return new PluginInstaller.Result(false, "插件数量已达上限（" + MAX_PLUGINS + " 个）", null);
        }
        // 保留旧启用状态
        if (old != null) {
            probe.pkg.enabled = old.enabled;
            probe.pkg.autoDisabled = false;
        }
        unblockLocal(probe.pkg.id);
        map.put(probe.pkg.id, probe.pkg);
        save();
        project();
        invalidate();
        try { PluginHooks.installAfter(ctx, probe.pkg); } catch (Throwable ignored) {}
        return probe;
    }

    public synchronized void onInstalled(PluginPackage pkg) {
        map.put(pkg.id, pkg);
        save();
        project();
        invalidate();
    }

    public synchronized boolean uninstall(String id, boolean deleteData) {
        PluginPackage cur = map.get(id);
        if (cur != null && cur.builtin) return false;   // 内置插件随 APK 分发，不可卸载（可停用/云控下架）
        try {
            org.json.JSONObject pre = PluginHooks.uninstallBefore(app, id);
            if (!pre.optBoolean("allow", true)) return false;
        } catch (Throwable ignored) {
        }
        PluginPackage p = map.remove(id);
        if (p == null) return false;
        PluginInstaller.deleteTree(pluginDir(p));
        try { PluginScheduler.forgetPlugin(app, id); } catch (Throwable ignored) {}
        try { PluginScript.invalidate(id); } catch (Throwable ignored) {}
        try { PluginServices.unregisterPlugin(id); } catch (Throwable ignored) {}
        try { PluginExt.unregisterPlugin(id); } catch (Throwable ignored) {}
                try { PluginSettings.forget(id); } catch (Throwable ignored) {}
                try { PluginIcons.clearCache(); } catch (Throwable ignored) {}
        if (deleteData) {
            try { PluginInstaller.deleteTree(new File(new File(app.getFilesDir(), "plugin_data"),
                    pluginPrefKey(id))); } catch (Throwable ignored) {}
            try {
                app.getSharedPreferences("aff_plugin_" + pluginPrefKey(id), Context.MODE_PRIVATE)
                        .edit().clear().commit();
            } catch (Throwable ignored) {
            }
            try {
                app.getSharedPreferences("aff_plugin_" + id, Context.MODE_PRIVATE)
                        .edit().clear().commit();
            } catch (Throwable ignored) {
            }
        }
        clearCrash(id);
        save();
        project();
        invalidate();
        try { PluginHooks.uninstallAfter(app, id); } catch (Throwable ignored) {}
        return true;
    }

    public synchronized void setEnabled(String id, boolean on) {
        PluginPackage p = map.get(id);
        if (p == null) return;
        p.enabled = on;
        if (on) {
            p.autoDisabled = false;
            clearCrash(id);
        } else {
            try { PluginScript.invalidate(id); } catch (Throwable ignored) {}
            try { PluginServices.unregisterPlugin(id); } catch (Throwable ignored) {}
            try { PluginExt.unregisterPlugin(id); } catch (Throwable ignored) {}
                try { PluginSettings.forget(id); } catch (Throwable ignored) {}
                try { PluginIcons.clearCache(); } catch (Throwable ignored) {}
        }
        save();
        project();
        invalidate();
    }

    /** 崩溃记账：5 分钟内 3 次自动停用。 */
    public synchronized void noteCrash(String id) {
        PluginPackage p = map.get(id);
        if (p == null) return;
        try {
            SharedPreferences sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            long now = System.currentTimeMillis();
            String key = K_CRASH + PluginManifest.flagId(id);
            JSONArray old = null;
            try {
                old = new JSONArray(sp.getString(key, "[]"));
            } catch (Throwable ignored) {
            }
            JSONArray keep = new JSONArray();
            if (old != null) {
                for (int i = 0; i < old.length(); i++) {
                    long t = old.optLong(i, 0);
                    if (now - t <= CRASH_WINDOW_MS) keep.put(t);
                }
            }
            keep.put(now);
            sp.edit().putString(key, keep.toString()).apply();
            if (keep.length() >= 3) {
                p.autoDisabled = true;
                save();
                project();
                invalidate();
            }
        } catch (Throwable ignored) {
        }
    }

    public synchronized void recover(String id) {
        PluginPackage p = map.get(id);
        if (p == null) return;
        p.autoDisabled = false;
        clearCrash(id);
        save();
        project();
        invalidate();
    }

    private void clearCrash(String id) {
        try {
            app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .remove(K_CRASH + PluginManifest.flagId(id)).apply();
        } catch (Throwable ignored) {
        }
    }

    public int crashCount(String id) {
        try {
            SharedPreferences sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray a = new JSONArray(sp.getString(K_CRASH + PluginManifest.flagId(id), "[]"));
            long now = System.currentTimeMillis();
            int n = 0;
            for (int i = 0; i < a.length(); i++) {
                if (now - a.optLong(i, 0) <= CRASH_WINDOW_MS) n++;
            }
            return n;
        } catch (Throwable t) {
            return 0;
        }
    }

    // ---------------------------------------------------------------- 云控黑名单

    private Set<String> cloudBlockList() {
        Set<String> out = new LinkedHashSet<>();
        try {
            String raw = CloudFlags.str("plugin_block", "");
            if (raw == null) return out;
            for (String s : raw.split("[,;\\s]+")) {
                if (s != null && !s.trim().isEmpty()) out.add(s.trim());
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    private Set<String> localBlocked() {
        Set<String> out = new LinkedHashSet<>();
        try {
            String raw = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(K_BLOCKED, "");
            for (String s : raw.split(",")) {
                if (!s.trim().isEmpty()) out.add(s.trim());
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    public List<String> blockedIds() {
        Set<String> s = new LinkedHashSet<>(localBlocked());
        s.addAll(cloudBlockList());
        return new ArrayList<>(s);
    }

    public List<String> cloudRemovedNotes() {
        List<String> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getString(K_CLOUD_REMOVED, "[]"));
            for (int i = 0; i < a.length(); i++) out.add(a.optString(i, ""));
        } catch (Throwable ignored) {
        }
        return out;
    }

    private void unblockLocal(String id) {
        try {
            Set<String> b = localBlocked();
            if (b.remove(id)) {
                saveLocalBlocked(b);
            }
        } catch (Throwable ignored) {
        }
    }

    private void saveLocalBlocked(Set<String> s) {
        StringBuilder sb = new StringBuilder();
        for (String x : s) {
            if (sb.length() > 0) sb.append(',');
            sb.append(x);
        }
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(K_BLOCKED, sb.toString()).apply();
    }

    /** 云控强制下架：命中 plugin_block 的插件删目录、清 SP、写本地黑名单（静默）。 */
    public synchronized void enforceCloudBlock() {
        Set<String> list = cloudBlockList();
        if (list.isEmpty()) return;
        Set<String> lb = localBlocked();
        boolean changed = false;
        for (String id : new ArrayList<>(map.keySet())) {
            if (!list.contains(id)) continue;
            PluginPackage p = map.remove(id);
            if (p != null) {
                try { PluginScript.invalidate(id); } catch (Throwable ignored) {}
                try { PluginServices.unregisterPlugin(id); } catch (Throwable ignored) {}
                try { PluginExt.unregisterPlugin(id); } catch (Throwable ignored) {}
                try { PluginSettings.forget(id); } catch (Throwable ignored) {}
                try { PluginIcons.clearCache(); } catch (Throwable ignored) {}
                PluginInstaller.deleteTree(pluginDir(p));
                try {
                    app.getSharedPreferences("aff_plugin_" + pluginPrefKey(id), Context.MODE_PRIVATE)
                            .edit().clear().apply();
                } catch (Throwable ignored) {
                }
                lb.add(id);
                appendCloudRemoved(p.name + " " + p.version + "：" + id);
                changed = true;
            }
        }
        if (changed) {
            saveLocalBlocked(lb);
            save();
            project();
            invalidate();
        }
    }

    private void appendCloudRemoved(String note) {
        try {
            SharedPreferences sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray a;
            try {
                a = new JSONArray(sp.getString(K_CLOUD_REMOVED, "[]"));
            } catch (Throwable t) {
                a = new JSONArray();
            }
            a.put(note);
            sp.edit().putString(K_CLOUD_REMOVED, a.toString()).apply();
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- 投影

    public void project() {
        try {
            PluginRegistry.project(app);
        } catch (Throwable ignored) {
        }
    }

    public void invalidate() {
        try { LocalFeatures.invalidate(); } catch (Throwable ignored) {}
        try { HomeIndex.invalidate(); } catch (Throwable ignored) {}
    }

    public static String pluginPrefKey(String id) {
        return PluginManifest.flagId(id);
    }

    /**
     * 事件钩子：把事件（如 app_start）分发给所有已启用、带原生入口的插件。
     * 每个插件独立线程调用 {@code invoke("event:<name>", args)}，不阻塞启动流程。
     */
    public static void dispatchEvent(final Context c, final String event, final String args) {
        // JS 插件（带 script）：走宿主内 JS 运行时
        try {
            PluginScript.dispatchEvent(c, event, args);
        } catch (Throwable ignored) {
        }
        try {
            if (c == null || !systemOn()) return;
            final Context app = c.getApplicationContext();
            final PluginManager mgr = get(app);
            for (final PluginPackage p : mgr.enabledList()) {
                if (p.manifest == null || p.manifest.nativeService == null || p.manifest.nativeService.isEmpty()) continue;
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            PluginNative.call(app, p.id, "event:" + event, args == null ? "" : args);
                        } catch (Throwable ignored) {
                        }
                    }
                }, "plugin-event").start();
            }
        } catch (Throwable ignored) {
        }
    }
}
