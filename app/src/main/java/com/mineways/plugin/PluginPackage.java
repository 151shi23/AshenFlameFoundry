package com.mineways.plugin;

import org.json.JSONObject;

import java.io.File;

/** 一个已安装插件的记录（registry.json 里的一行）。 */
public final class PluginPackage {

    public String id;
    public String name;
    public String version;
    public String author;
    public String dir;          // 插件目录（相对 files/plugins 的目录名，等于 id）
    public String sha256;
    public long installedAt;
    public boolean enabled = true;      // 用户启停
    public boolean autoDisabled;        // 反复崩溃自动停用
    public boolean builtin;             // 内置插件：随 APK 分发，可停用/云控下架但不可卸载
    public String lastError = "";

    public PluginManifest manifest;

    public PluginPackage() {
    }

    public File rootDir(File pluginsRoot) {
        return new File(pluginsRoot, dir == null || dir.isEmpty() ? id : dir);
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("name", name);
            o.put("version", version);
            o.put("author", author == null ? "" : author);
            o.put("dir", dir);
            o.put("sha256", sha256);
            o.put("installedAt", installedAt);
            o.put("enabled", enabled);
            o.put("autoDisabled", autoDisabled);
            o.put("builtin", builtin);
            o.put("lastError", lastError == null ? "" : lastError);
        } catch (Throwable ignored) {
        }
        return o;
    }

    public static PluginPackage fromJson(JSONObject o) {
        PluginPackage p = new PluginPackage();
        p.id = o.optString("id", "");
        p.name = o.optString("name", p.id);
        p.version = o.optString("version", "");
        p.author = o.optString("author", "");
        p.dir = o.optString("dir", p.id);
        p.sha256 = o.optString("sha256", "");
        p.installedAt = o.optLong("installedAt", 0);
        p.enabled = o.optBoolean("enabled", true);
        p.autoDisabled = o.optBoolean("autoDisabled", false);
        p.builtin = o.optBoolean("builtin", false);
        p.lastError = o.optString("lastError", "");
        return p;
    }
}
