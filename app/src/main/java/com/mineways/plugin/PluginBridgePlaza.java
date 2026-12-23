package com.mineways.plugin;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 资源广场桥（从 {@link PluginBridge} 拆出）：目录摘要 / 分类 / 列表 / 详情 / 收藏 / 下载 / 打开。
 *
 * <p>资源目录优先读磁盘缓存；插件替换原生资源页后没人再触发联网加载，
 * 因此无缓存时由 {@link #ensurePlazaAsync()} 后台拉取并通过 loading 字段让页面轮询。</p>
 */
final class PluginBridgePlaza {

    private final PluginBridge h;
    private final Activity act;

    /** 资源目录后台加载状态。 */
    private volatile boolean plazaLoading = false;
    private volatile long plazaRetryAt = 0L;

    PluginBridgePlaza(PluginBridge host) {
        this.h = host;
        this.act = host.act;
    }

    /** 资源广场目录摘要：总数 / 本周精选 / 投稿地址（目录走缓存优先，过期才联网）。 */
    public String hostPlaza() {
        try {
            boolean loading = ensurePlazaAsync();
            if (!loading) {
                String hit = h.cacheGet("plaza");
                if (hit != null) return hit;
            }
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("loading", loading);
            boolean enabled = false;
            try {
                enabled = com.mineways.plaza.PlazaFlags.on();
            } catch (Throwable ignored) {
            }
            o.put("enabled", enabled);
            String submit = "";
            try {
                submit = PluginBridge.ns(com.mineways.plaza.PlazaFlags.submitUrl());
            } catch (Throwable ignored) {
            }
            o.put("submitUrl", submit);
            int count = 0;
            String featuredTitle = "";
            JSONArray featured = new JSONArray();
            try {
                // 只读磁盘缓存：以前这里 load(act,false) 在缓存过期时会直接在桥线程里联网
                // （连接 15s + 读取 25s），把 WebView 的 JS 线程卡死；资源页自己打开原生广场时会刷新目录。
                com.mineways.plaza.PlazaCatalog.Snapshot snap =
                        com.mineways.plaza.PlazaCatalog.loadCached(act);
                if (snap != null) {
                    count = snap.items == null ? 0 : snap.items.size();
                    if (snap.featured != null && snap.featured.ids != null) {
                        featuredTitle = PluginBridge.ns(snap.featured.title);
                        for (int i = 0; i < snap.featured.ids.size() && featured.length() < 6; i++) {
                            com.mineways.plaza.PlazaItem it = snap.byId.get(snap.featured.ids.get(i));
                            if (it == null) continue;
                            JSONObject jo = new JSONObject();
                            jo.put("id", PluginBridge.ns(it.id));
                            jo.put("title", PluginBridge.ns(it.title));
                            jo.put("summary", PluginBridge.ns(it.summary));
                            jo.put("author", PluginBridge.ns(it.author));
                            jo.put("cover", PluginBridge.ns(it.previewCover));
                            jo.put("typeLabel", PluginBridge.ns(it.typeLabel()));
                            jo.put("sizeText", PluginBridge.ns(it.sizeText()));
                            featured.put(jo);
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
            o.put("count", count);
            o.put("featuredTitle", featuredTitle);
            o.put("featured", featured);
            String out = o.toString();
            if (!loading) h.cachePut("plaza", out);
            return out;
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    private com.mineways.plaza.PlazaCatalog.Snapshot plazaSnap() {
        try {
            return com.mineways.plaza.PlazaCatalog.loadCached(act);
        } catch (Throwable t) {
            return null;
        }
    }

    private JSONObject plazaItemJson(com.mineways.plaza.PlazaItem it, boolean detail) throws org.json.JSONException {
        JSONObject o = new JSONObject();
        o.put("id", PluginBridge.ns(it.id));
        o.put("title", PluginBridge.ns(it.title));
        o.put("summary", PluginBridge.ns(it.summary));
        o.put("author", PluginBridge.ns(it.author));
        o.put("cover", PluginBridge.ns(it.previewCover));
        o.put("typeLabel", PluginBridge.ns(it.typeLabel()));
        o.put("sizeText", PluginBridge.ns(it.sizeText()));
        o.put("version", PluginBridge.ns(it.version));
        o.put("category", PluginBridge.ns(it.category));
        o.put("official", it.isOfficial());
        boolean isPlugin = false;
        try {
            isPlugin = com.mineways.plaza.PlazaPluginInstall.isPlugin(it);
        } catch (Throwable ignored) {
        }
        o.put("plugin", isPlugin);
        boolean installed = false;
        if (isPlugin) {
            try {
                com.mineways.plugin.PluginManager mgr = com.mineways.plugin.PluginManager.get(act);
                if (mgr.find(it.id) != null) {
                    installed = true;
                } else {
                    for (com.mineways.plugin.PluginPackage p : mgr.all()) {
                        if (p == null) continue;
                        if (it.title != null && !it.title.isEmpty() && it.title.equals(p.name)) {
                            installed = true;
                            break;
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        o.put("installed", installed);
        if (detail) {
            o.put("license", PluginBridge.ns(it.licenseLabel()));
            o.put("updatedAt", PluginBridge.ns(it.updatedAt));
            o.put("tags", new JSONArray(it.tags));
            o.put("gallery", new JSONArray(it.gallery));
            o.put("downloadUrl", PluginBridge.ns(it.downloadUrl()));
            o.put("favorite", com.mineways.plaza.PlazaFavorites.isFavorite(act, it.id));
            o.put("downloaded", com.mineways.plaza.PlazaDownloader.downloaded(act, it) != null);
        }
        return o;
    }

    /** 资源广场分类（供插件页顶部 tab）。 */
    public String hostPlazaCats() {
        try {
            boolean loading = ensurePlazaAsync();
            JSONArray out = new JSONArray();
            com.mineways.plaza.PlazaCatalog.Snapshot snap = plazaSnap();
            if (snap != null && snap.search != null && snap.search.categories != null) {
                for (com.mineways.plaza.PlazaCategory c : snap.search.categories) {
                    if (!c.isBig()) continue;
                    JSONObject o = new JSONObject();
                    o.put("id", PluginBridge.ns(c.id));
                    o.put("label", PluginBridge.ns(c.label));
                    o.put("type", PluginBridge.ns(c.type));
                    out.put(o);
                }
            }
            JSONObject r = new JSONObject();
            r.put("ok", true);
            r.put("items", out);
            r.put("loading", loading);
            return r.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /** 资源广场列表：query 搜索，category 分类，page 从 0 起，每页 30 条。 */
    public String hostPlazaItems(String query, String category, int page) {
        try {
            boolean loading = ensurePlazaAsync();
            JSONObject r = new JSONObject();
            r.put("ok", true);
            JSONArray out = new JSONArray();
            com.mineways.plaza.PlazaCatalog.Snapshot snap = plazaSnap();
            if (snap == null || snap.items == null) {
                r.put("items", out);
                r.put("hasMore", false);
                r.put("loading", loading);
                return r.toString();
            }
            String q = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
            String cat = category == null ? "" : category.trim();
            if ("all".equals(cat)) cat = "";
            List<com.mineways.plaza.PlazaItem> matched = new ArrayList<>();
            for (com.mineways.plaza.PlazaItem it : snap.items) {
                if (!cat.isEmpty() && !cat.equals(it.category) && !it.categoryIds.contains(cat)) continue;
                if (!q.isEmpty()) {
                    String hay = (it.title + " " + it.summary + " " + it.author + " "
                            + join(it.tags, " ")).toLowerCase(java.util.Locale.ROOT);
                    if (hay.indexOf(q) < 0) continue;
                }
                matched.add(it);
            }
            int from = Math.max(0, page) * 30;
            for (int i = from; i < matched.size() && i < from + 30; i++) {
                out.put(plazaItemJson(matched.get(i), false));
            }
            r.put("items", out);
            r.put("hasMore", from + 30 < matched.size());
            r.put("total", matched.size());
            r.put("loading", loading);
            return r.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    private static String join(List<String> list, String sep) {
        if (list == null || list.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (String s : list) {
            if (sb.length() > 0) sb.append(sep);
            sb.append(s == null ? "" : s);
        }
        return sb.toString();
    }

    /** 资源详情。 */
    public String hostPlazaItem(String id) {
        try {
            boolean loading = ensurePlazaAsync();
            com.mineways.plaza.PlazaCatalog.Snapshot snap = plazaSnap();
            com.mineways.plaza.PlazaItem it = snap == null || id == null ? null : snap.byId.get(id.trim());
            if (it == null) {
                return "{\"ok\":false,\"code\":\"NOT_FOUND\",\"loading\":" + loading + "}";
            }
            JSONObject r = plazaItemJson(it, true);
            r.put("ok", true);
            r.put("loading", loading);
            return r.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /** 收藏切换。 */
    public String hostPlazaFav(String id) {
        try {
            boolean on = com.mineways.plaza.PlazaFavorites.toggle(act, id);
            JSONObject r = new JSONObject();
            r.put("ok", true);
            r.put("favorite", on);
            return r.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /** 下载资源（后台线程，立即返回 {"ok":true,"queued":true}）。 */
    public String hostPlazaDownload(final String id) {
        try {
            if (id == null || id.trim().isEmpty()) return PluginBridge.err("BAD_ID");
            final com.mineways.plaza.PlazaCatalog.Snapshot snap = plazaSnap();
            final com.mineways.plaza.PlazaItem it = snap == null ? null : snap.byId.get(id.trim());
            if (it == null) return PluginBridge.err("NOT_FOUND");
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        java.io.File f = com.mineways.plaza.PlazaDownloader.download(act, it, null, null);
                        if (com.mineways.plaza.PlazaPluginInstall.isPlugin(it)) {
                            com.mineways.plaza.PlazaPluginInstall.afterDownload(act, it, f);
                        } else {
                            act.runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    h.toast("已下载 " + it.title);
                                }
                            });
                        }
                    } catch (Throwable t) {
                        final String msg = String.valueOf(t.getMessage());
                        act.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                h.toast("下载失败：" + msg);
                            }
                        });
                    }
                }
            }, "aff-plaza-dl").start();
            JSONObject r = new JSONObject();
            r.put("ok", true);
            r.put("queued", true);
            return r.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /** 打开已下载资源。 */
    public String hostPlazaOpen(String id) {
        try {
            com.mineways.plaza.PlazaCatalog.Snapshot snap = plazaSnap();
            com.mineways.plaza.PlazaItem it = snap == null || id == null ? null : snap.byId.get(id.trim());
            if (it == null) return PluginBridge.err("NOT_FOUND");
            java.io.File f = com.mineways.plaza.PlazaDownloader.downloaded(act, it);
            if (f == null || !f.isFile()) return PluginBridge.err("NOT_DOWNLOADED");
            if (com.mineways.plaza.PlazaPluginInstall.openOrInstall(act, it, f)) {
                JSONObject r = new JSONObject();
                r.put("ok", true);
                r.put("installing", true);
                return r.toString();
            }
            Uri u = androidx.core.content.FileProvider.getUriForFile(
                    act, act.getPackageName() + ".fileprovider", f);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(u, "application/zip");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            act.startActivity(i);
            JSONObject r = new JSONObject();
            r.put("ok", true);
            return r.toString();
        } catch (Throwable t) {
            return PluginBridge.err("ERROR");
        }
    }

    /**
     * 资源目录无缓存（或刚失败）时后台拉一次网络目录；返回 true 表示正在加载 / 稍后会就绪。
     * 不阻塞 JS 桥线程：页面拿到 loading=true 后轮询 hostPlazaItems 即可。
     */
    private boolean ensurePlazaAsync() {
        try {
            if (!com.mineways.plaza.PlazaFlags.on()) return false;
            com.mineways.plaza.PlazaCatalog.Snapshot snap = com.mineways.plaza.PlazaCatalog.loadCached(act);
            if (snap != null && snap.items != null && !snap.items.isEmpty()) return false;
            long now = android.os.SystemClock.elapsedRealtime();
            synchronized (this) {
                if (plazaLoading) return true;
                if (now < plazaRetryAt) return true;
                plazaLoading = true;
            }
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        com.mineways.plaza.PlazaCatalog.load(act, true);
                    } catch (Throwable ignored) {
                    } finally {
                        plazaLoading = false;
                        plazaRetryAt = android.os.SystemClock.elapsedRealtime() + 2500L;
                        h.clearHostCache();
                    }
                }
            }, "aff-plaza-bridge").start();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
