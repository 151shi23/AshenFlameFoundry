package com.mineways.plugin;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * 页面接管桥（Stage 6，从 {@link PluginBridge} 拆出）：任务中心 / 消息中心 / 插件中心 / 存储中心
 * 的读写接口，以及返回 / 关闭 / 打开原生页的通用方法。
 */
final class PluginBridgeCenters {

    private final PluginBridge h;
    private final Activity act;
    private final PluginManifest m;

    /** 存储中心页：扫描结果缓存 / 扫描中 / 清理中。 */
    private volatile JSONObject storageReport;
    private volatile long storageReportAt;
    private volatile boolean storageScanning;
    private volatile boolean storageClearing;

    PluginBridgeCenters(PluginBridge host) {
        this.h = host;
        this.act = host.act;
        this.m = host.m;
    }

    // ---------------------------------------------------------------- 页面接管：任务 / 消息 / 插件 / 存储（Stage 6）

    private static JSONObject jobJson(com.mineways.jobs.Job j) {
        JSONObject o = new JSONObject();
        try {
            o.put("id", PluginBridge.ns(j.id));
            o.put("kind", PluginBridge.ns(j.kind));
            o.put("title", PluginBridge.ns(j.title));
            o.put("detail", PluginBridge.ns(j.detail));
            o.put("state", PluginBridge.ns(j.state));
            o.put("stateLabel", PluginBridge.ns(j.stateLabel()));
            o.put("message", PluginBridge.ns(j.message));
            o.put("result", PluginBridge.ns(j.result));
            o.put("error", PluginBridge.ns(j.error));
            o.put("percent", j.percent());
            o.put("active", j.active());
            o.put("createdAt", j.createdAt);
            o.put("updatedAt", j.updatedAt);
            o.put("startedAt", j.startedAt);
            o.put("finishedAt", j.finishedAt);
            boolean retry = false;
            try { retry = com.mineways.jobs.JobCenter.canRetry(j.id); } catch (Throwable ignored) {}
            o.put("canRetry", retry);
        } catch (Throwable ignored) {
        }
        return o;
    }

    /** 关闭当前插件页 / 返回上一级（微信风格导航栏返回键）。 */
    public String hostBack() {
        try {
            if (act instanceof PluginHostActivity) {
                ((PluginHostActivity) act).hostBack();
            } else {
                act.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        act.finish();
                    }
                });
            }
            JSONObject o = new JSONObject();
            o.put("ok", true);
            return o.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /** 直接关闭当前插件页。 */
    public String hostFinish() {
        try {
            act.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    act.finish();
                }
            });
            JSONObject o = new JSONObject();
            o.put("ok", true);
            return o.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /** 打开原生页面（绕过页面接管）：jobs / inbox / plugins / storage。 */
    public String hostOpenNative(String target) {
        try {
            boolean ok = PluginHostActivity.openNative(act, target);
            if (ok && act instanceof PluginHostActivity) {
                // 插件页切到原生页后关闭自己：返回键直接回上一级，不再回到被替换的插件页
                final Activity a = act;
                a.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        try { a.finish(); } catch (Throwable ignored) {}
                    }
                });
            }
            JSONObject o = new JSONObject();
            o.put("ok", ok);
            if (!ok) o.put("code", "UNKNOWN_TARGET");
            return o.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    // ---- 任务中心

    /** 任务中心：任务列表（进行中 + 历史）与计数。 */
    public String hostJobs() {
        if (!h.allowed("jobs.read")) return PluginBridge.err("PERM_DENIED");
        try {
            JSONObject r = new JSONObject();
            r.put("ok", true);
            boolean enabled = false;
            try { enabled = com.mineways.jobs.JobFlags.on(); } catch (Throwable ignored) {}
            r.put("enabled", enabled);
            JSONArray arr = new JSONArray();
            int running = 0, queued = 0, history = 0;
            if (enabled) {
                List<com.mineways.jobs.Job> all = com.mineways.jobs.JobCenter.list();
                for (int i = 0; i < all.size(); i++) {
                    com.mineways.jobs.Job j = all.get(i);
                    if (j == null) continue;
                    if (com.mineways.jobs.Job.RUNNING.equals(j.state)) running++;
                    else if (com.mineways.jobs.Job.QUEUED.equals(j.state)) queued++;
                    else history++;
                    arr.put(jobJson(j));
                }
            }
            r.put("jobs", arr);
            r.put("running", running);
            r.put("queued", queued);
            r.put("history", history);
            return r.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /** 取消进行中的任务。 */
    public String hostJobCancel(String id) {
        if (!h.allowed("jobs.write")) return PluginBridge.err("PERM_DENIED");
        try {
            boolean ok = com.mineways.jobs.JobCenter.cancel(id == null ? "" : id.trim());
            JSONObject o = new JSONObject();
            o.put("ok", ok);
            if (!ok) o.put("code", "FAILED");
            return o.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /** 重试可重试的历史任务。 */
    public String hostJobRetry(String id) {
        if (!h.allowed("jobs.write")) return PluginBridge.err("PERM_DENIED");
        try {
            String nid = com.mineways.jobs.JobCenter.retry(id == null ? "" : id.trim());
            JSONObject o = new JSONObject();
            o.put("ok", nid != null);
            o.put("id", nid == null ? "" : nid);
            if (nid == null) o.put("code", "NOT_RETRYABLE");
            return o.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /** 移除一条历史任务。 */
    public String hostJobRemove(String id) {
        if (!h.allowed("jobs.write")) return PluginBridge.err("PERM_DENIED");
        try {
            boolean ok = com.mineways.jobs.JobCenter.remove(id == null ? "" : id.trim());
            JSONObject o = new JSONObject();
            o.put("ok", ok);
            if (!ok) o.put("code", "FAILED");
            return o.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /** 清空全部已完成 / 已结束的历史任务。 */
    public String hostJobClear() {
        if (!h.allowed("jobs.write")) return PluginBridge.err("PERM_DENIED");
        try {
            int n = com.mineways.jobs.JobCenter.clearFinished();
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("cleared", n);
            return o.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /** 提交一个自检任务（只走队列 / 进度 / 通知 / 取消，不改动任何文件）。 */
    public String hostJobSelftest() {
        if (!h.allowed("jobs.write")) return PluginBridge.err("PERM_DENIED");
        try {
            String id = com.mineways.jobs.JobSelftest.start();
            JSONObject o = new JSONObject();
            o.put("ok", id != null);
            o.put("id", id == null ? "" : id);
            if (id == null) o.put("code", "DISABLED");
            return o.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    // ---- 消息中心

    /** 消息中心：公告（含已读状态）+ 最近任务动态 + 更新闸门状态。只读，不改已读标记。 */
    public String hostInbox() {
        if (!h.allowed("inbox.read")) return PluginBridge.err("PERM_DENIED");
        try {
            JSONObject r = new JSONObject();
            r.put("ok", true);
            boolean enabled = false;
            try { enabled = com.mineways.InboxFlags.on(); } catch (Throwable ignored) {}
            r.put("enabled", enabled);
            if (!enabled) return r.toString();
            JSONObject data = com.mineways.InboxData.build(act);
            java.util.Iterator<String> it = data.keys();
            while (it.hasNext()) {
                String k = it.next();
                r.put(k, data.opt(k));
            }
            return r.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    // ---- 插件中心

    /** 插件中心：已安装插件 / 主题包 / 页面接管条数 / 云端下架与黑名单。 */
    public String hostPlugins() {
        if (!h.allowed("plugins.read")) return PluginBridge.err("PERM_DENIED");
        try {
            JSONObject r = new JSONObject();
            r.put("ok", true);
            boolean systemOn = false, centerOn = false;
            try { systemOn = PluginManager.systemOn(); } catch (Throwable ignored) {}
            try { centerOn = PluginManager.centerOn(); } catch (Throwable ignored) {}
            r.put("systemOn", systemOn);
            r.put("centerOn", centerOn);
            r.put("max", PluginManager.MAX_PLUGINS);
            PluginManager mgr = PluginManager.get(act);
            List<PluginPackage> all = mgr.all();
            JSONArray arr = new JSONArray();
            for (int i = 0; i < all.size(); i++) {
                PluginPackage p = all.get(i);
                if (p == null) continue;
                JSONObject o = new JSONObject();
                o.put("id", PluginBridge.ns(p.id));
                o.put("name", PluginBridge.ns(p.name));
                o.put("version", PluginBridge.ns(p.version));
                o.put("builtin", p.builtin);
                o.put("enabled", p.enabled);
                o.put("autoDisabled", p.autoDisabled);
                boolean active = false;
                try { active = mgr.enabled(p); } catch (Throwable ignored) {}
                o.put("active", active);
                o.put("self", m != null && m.id.equals(p.id));
                int crashes = 0;
                try { crashes = mgr.crashCount(p.id); } catch (Throwable ignored) {}
                o.put("crashes", crashes);
                String desc = "";
                String author = p.author == null ? "" : p.author;
                JSONArray perms = new JSONArray();
                if (p.manifest != null) {
                    desc = p.manifest.description == null ? "" : p.manifest.description;
                    if (p.manifest.authorName != null && !p.manifest.authorName.isEmpty()) {
                        author = p.manifest.authorName;
                    }
                    for (int k = 0; k < p.manifest.permissions.size(); k++) {
                        perms.put(PluginBridge.ns(p.manifest.permissions.get(k)));
                    }
                }
                o.put("desc", PluginBridge.ns(desc));
                o.put("author", PluginBridge.ns(author));
                o.put("permissions", perms);
                int settingsCount = 0;
                try { settingsCount = PluginSettings.itemsFor(act, p.id).size(); } catch (Throwable ignored) {}
                o.put("settingsCount", settingsCount);
                o.put("hasSettings", settingsCount > 0);
                arr.put(o);
            }
            r.put("plugins", arr);
            r.put("installed", all.size());
            // 主题包
            JSONArray themes = new JSONArray();
            PluginThemes.Theme cur = null;
            try { cur = PluginThemes.selected(act); } catch (Throwable ignored) {}
            List<PluginThemes.Theme> tl = PluginThemes.listThemes(act);
            for (int i = 0; i < tl.size(); i++) {
                PluginThemes.Theme th = tl.get(i);
                if (th == null) continue;
                JSONObject o = new JSONObject();
                o.put("pluginId", PluginBridge.ns(th.pluginId));
                String pname = "";
                try {
                    PluginPackage pp = mgr.find(th.pluginId);
                    if (pp != null) pname = PluginBridge.ns(pp.name);
                } catch (Throwable ignored) {}
                o.put("pluginName", pname);
                o.put("name", PluginBridge.ns(th.name));
                o.put("file", PluginBridge.ns(th.file));
                boolean active = cur != null && cur.pluginId != null && cur.pluginId.equals(th.pluginId)
                        && cur.file != null && cur.file.equals(th.file);
                o.put("active", active);
                JSONObject fest = null;
                try { fest = PluginThemes.readFestival(act, th); } catch (Throwable ignored) {}
                o.put("hasFestival", fest != null);
                String ft = "";
                if (fest != null) {
                    ft = fest.has("style") ? fest.optString("style") : "crimson";
                    if (fest.has("intensity")) ft += " · 强度 " + fest.optInt("intensity", 100);
                }
                o.put("festivalText", ft);
                themes.put(o);
            }
            r.put("themes", themes);
            int ov = 0;
            try { ov = PluginPages.rules(act).size(); } catch (Throwable ignored) {}
            r.put("overrideCount", ov);
            JSONArray removed = new JSONArray();
            try { removed = new JSONArray(mgr.cloudRemovedNotes()); } catch (Throwable ignored) {}
            r.put("cloudRemoved", removed);
            JSONArray blocked = new JSONArray();
            try { blocked = new JSONArray(mgr.blockedIds()); } catch (Throwable ignored) {}
            r.put("blocked", blocked);
            return r.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /** 启用 / 停用插件；停用的是当前插件自身时，立刻关闭当前页并回落原生插件中心。 */
    public String hostPluginToggle(String id, boolean on) {
        if (!h.allowed("plugins.manage")) return PluginBridge.err("PERM_DENIED");
        try {
            String pid = id == null ? "" : id.trim();
            if (pid.isEmpty()) return PluginBridge.err("BAD_ID");
            final PluginManager mgr = PluginManager.get(act);
            PluginPackage p = mgr.find(pid);
            if (p == null) return PluginBridge.err("NOT_FOUND");
            final boolean self = m != null && pid.equals(m.id);
            mgr.setEnabled(pid, on);
            h.clearHostCache();
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("enabled", on);
            o.put("self", self);
            String out = o.toString();
            if (self && !on) {
                act.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            if (act instanceof PluginHostActivity) {
                                ((PluginHostActivity) act).fallbackToNativeCenter();
                            } else {
                                PluginHostActivity.openNative(act, "PluginCenterActivity");
                                act.finish();
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }
            return out;
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /** 卸载插件（内置插件不可卸载）；卸载的是当前插件自身时回落原生插件中心。 */
    public String hostPluginUninstall(String id) {
        if (!h.allowed("plugins.manage")) return PluginBridge.err("PERM_DENIED");
        try {
            String pid = id == null ? "" : id.trim();
            if (pid.isEmpty()) return PluginBridge.err("BAD_ID");
            final PluginManager mgr = PluginManager.get(act);
            PluginPackage p = mgr.find(pid);
            if (p == null) return PluginBridge.err("NOT_FOUND");
            if (p.builtin) return PluginBridge.err("BUILTIN");
            final boolean self = m != null && pid.equals(m.id);
            boolean ok = mgr.uninstall(pid, true);
            h.clearHostCache();
            JSONObject o = new JSONObject();
            o.put("ok", ok);
            o.put("self", self);
            if (!ok) o.put("code", "FAILED");
            String out = o.toString();
            if (ok && self) {
                act.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            if (act instanceof PluginHostActivity) {
                                ((PluginHostActivity) act).fallbackToNativeCenter();
                            } else {
                                PluginHostActivity.openNative(act, "PluginCenterActivity");
                                act.finish();
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }
            return out;
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /** 打开某个插件的设置页（原生 PluginSettingsActivity，不在接管名单内）。 */
    public String hostPluginSettings(String id) {
        if (!h.allowed("plugins.manage")) return PluginBridge.err("PERM_DENIED");
        try {
            String pid = id == null ? "" : id.trim();
            if (pid.isEmpty()) return PluginBridge.err("BAD_ID");
            final PluginPackage p = PluginManager.get(act).find(pid);
            if (p == null) return PluginBridge.err("NOT_FOUND");
            act.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    try {
                        act.startActivity(PluginSettingsActivity.intent(act, p.id));
                    } catch (Throwable ignored) {
                    }
                }
            });
            JSONObject o = new JSONObject();
            o.put("ok", true);
            return o.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /** 打开系统文件选择器导入插件 zip，并等待安装结果（阻塞桥线程，最长 600s）。 */
    public String hostPluginImport() {
        if (!h.allowed("plugins.manage")) return PluginBridge.err("PERM_DENIED");
        try {
            h.pluginImportResult = null;
            final CountDownLatch latch = new CountDownLatch(1);
            h.pluginImportLatch = latch;
            act.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                        i.addCategory(Intent.CATEGORY_OPENABLE);
                        i.setType("*/*");
                        act.startActivityForResult(i, PluginBridge.REQ_PLUGIN_IMPORT);
                    } catch (Throwable t) {
                        h.pluginImportResult = PluginBridge.err("PICK_FAILED");
                        latch.countDown();
                    }
                }
            });
            boolean done = latch.await(600, TimeUnit.SECONDS);
            if (!done) return PluginBridge.err("TIMEOUT");
            String res = h.pluginImportResult;
            return res == null ? PluginBridge.err("CANCELLED") : res;
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /** 切换主题包（准备背景图 → 选择 → 节庆覆盖 → 立刻把新令牌推给当前插件页）。 */
    public String hostThemeSelect(String pluginId, String file) {
        if (!h.allowed("plugins.manage")) return PluginBridge.err("PERM_DENIED");
        try {
            String pid = pluginId == null ? "" : pluginId.trim();
            String f = file == null ? "" : file.trim();
            PluginThemes.Theme th = null;
            List<PluginThemes.Theme> tl = PluginThemes.listThemes(act);
            for (int i = 0; i < tl.size(); i++) {
                PluginThemes.Theme t = tl.get(i);
                if (t != null && pid.equals(t.pluginId) && f.equals(t.file)) {
                    th = t;
                    break;
                }
            }
            if (th == null) return PluginBridge.err("NOT_FOUND");
            try {
                PluginThemes.prepareBackground(act.getApplicationContext(), th);
            } catch (Throwable ignored) {
            }
            final PluginThemes.Theme sel = th;
            Boolean ok = h.onUiSync(new PluginBridge.Callable<Boolean>() {
                @Override
                public Boolean call() throws Throwable {
                    PluginThemes.select(act, sel);
                    PluginThemes.applyFestival(act, sel);
                    if (act instanceof PluginHostActivity) {
                        ((PluginHostActivity) act).pushThemeNow();
                    }
                    return Boolean.TRUE;
                }
            }, Boolean.FALSE);
            if (ok == null || !ok) return PluginBridge.err("FAILED");
            h.clearHostCache();
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("name", PluginBridge.ns(th.name));
            return o.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /** 取消当前主题包（回到默认 / 节庆主题），并把新令牌推给当前插件页。 */
    public String hostThemeClear() {
        if (!h.allowed("plugins.manage")) return PluginBridge.err("PERM_DENIED");
        try {
            Boolean ok = h.onUiSync(new PluginBridge.Callable<Boolean>() {
                @Override
                public Boolean call() throws Throwable {
                    PluginThemes.select(act, null);
                    PluginThemes.applyFestival(act, null);
                    if (act instanceof PluginHostActivity) {
                        ((PluginHostActivity) act).pushThemeNow();
                    }
                    return Boolean.TRUE;
                }
            }, Boolean.FALSE);
            if (ok == null || !ok) return PluginBridge.err("FAILED");
            h.clearHostCache();
            JSONObject o = new JSONObject();
            o.put("ok", true);
            return o.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    // ---- 存储中心

    private static JSONObject storageItemJson(com.mineways.storage.StorageCenter.Item it) {
        JSONObject o = new JSONObject();
        try {
            o.put("label", PluginBridge.ns(it.label));
            o.put("rawName", PluginBridge.ns(it.rawName));
            o.put("bytes", it.bytes);
            o.put("bytesText", com.mineways.storage.StorageCenter.format(it.bytes));
            o.put("files", it.files);
            o.put("cache", it.cache);
        } catch (Throwable ignored) {
        }
        return o;
    }

    private static JSONObject storageReportJson(com.mineways.storage.StorageCenter.Report sr) {
        JSONObject o = new JSONObject();
        try {
            o.put("cacheBytes", sr.cacheBytes);
            o.put("dataBytes", sr.dataBytes);
            o.put("freeBytes", sr.freeBytes);
            o.put("totalBytes", sr.totalBytes);
            o.put("cacheText", com.mineways.storage.StorageCenter.format(sr.cacheBytes));
            o.put("dataText", com.mineways.storage.StorageCenter.format(sr.dataBytes));
            o.put("freeText", com.mineways.storage.StorageCenter.format(sr.freeBytes));
            o.put("totalText", com.mineways.storage.StorageCenter.format(sr.totalBytes));
            JSONArray ca = new JSONArray();
            if (sr.cache != null) {
                for (int i = 0; i < sr.cache.size(); i++) {
                    ca.put(storageItemJson(sr.cache.get(i)));
                }
            }
            JSONArray da = new JSONArray();
            if (sr.data != null) {
                for (int i = 0; i < sr.data.size(); i++) {
                    da.put(storageItemJson(sr.data.get(i)));
                }
            }
            o.put("cache", ca);
            o.put("data", da);
            o.put("scannedAt", sr.scannedAt);
        } catch (Throwable ignored) {
        }
        return o;
    }

    /**
     * 存储中心：首次 / 过期 / 清理后返回 scanning=true 并在后台扫描，页面轮询到 ready=true。
     * 结果缓存 15 秒，避免每次轮询都重扫磁盘。
     */
    public String hostStorage() {
        if (!h.allowed("storage.read")) return PluginBridge.err("PERM_DENIED");
        try {
            JSONObject r = new JSONObject();
            r.put("ok", true);
            boolean enabled = false;
            try { enabled = com.mineways.storage.StorageFlags.on(); } catch (Throwable ignored) {}
            r.put("enabled", enabled);
            if (!enabled) return r.toString();
            long now = System.currentTimeMillis();
            boolean scanning = storageScanning;
            JSONObject rep = storageReport;
            if (!scanning && !storageClearing && (rep == null || now - storageReportAt > 15000L)) {
                storageScanning = true;
                scanning = true;
                final Context app = act.getApplicationContext();
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            com.mineways.storage.StorageCenter.Report sr =
                                    com.mineways.storage.StorageCenter.scan(app);
                            storageReport = storageReportJson(sr);
                            storageReportAt = System.currentTimeMillis();
                        } catch (Throwable t) {
                            storageReport = null;
                        } finally {
                            storageScanning = false;
                        }
                    }
                }, "aff-storage-scan").start();
            }
            r.put("clearing", storageClearing);
            r.put("scanning", scanning || storageClearing);
            if (rep != null && !storageClearing) {
                r.put("ready", true);
                java.util.Iterator<String> it = rep.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    r.put(k, rep.opt(k));
                }
            } else {
                r.put("ready", false);
            }
            return r.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /** 强制重新扫描存储占用（清掉 15 秒缓存后立即返回 scanning=true，页面继续轮询 hostStorage）。 */
    public String hostStorageRescan() {
        if (!h.allowed("storage.read")) return PluginBridge.err("PERM_DENIED");
        try {
            storageReport = null;
            storageReportAt = 0L;
            return hostStorage();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /** 清理缓存（后台线程；完成后清掉扫描缓存，页面下次 hostStorage() 会自动重扫）。 */
    public String hostStorageClear() {
        if (!h.allowed("storage.write")) return PluginBridge.err("PERM_DENIED");
        try {
            JSONObject o = new JSONObject();
            if (storageClearing) {
                o.put("ok", true);
                o.put("busy", true);
                return o.toString();
            }
            storageClearing = true;
            final Context app = act.getApplicationContext();
            new Thread(new Runnable() {
                @Override
                public void run() {
                    long freed = 0;
                    try {
                        freed = com.mineways.storage.StorageCenter.clearCache(app);
                    } catch (Throwable ignored) {
                    }
                    storageReport = null;
                    storageReportAt = 0L;
                    storageClearing = false;
                    final long f = freed;
                    act.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                h.toast(f > 0 ? "已释放 " + com.mineways.storage.StorageCenter.format(f)
                                        : "没有可清理的缓存");
                            } catch (Throwable ignored) {
                            }
                        }
                    });
                }
            }, "aff-storage-clear").start();
            o.put("ok", true);
            o.put("queued", true);
            return o.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }
}
