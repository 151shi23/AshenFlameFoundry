package com.mineways.plugin;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 内容包只读索引：列出已启用插件 contributes.content 的条目（{key,title,file}），
 * 以及数据文件文本。第一版供插件中心/插件页读取，全局搜索接入为后续扩展点。
 */
public final class PluginContent {

    public static final class Entry {
        public String pluginId;
        public String pluginName;
        public String key;
        public String title;
        public String file;
        public String text;
    }

    private PluginContent() {
    }

    public static List<Entry> list(Context c) {
        List<Entry> out = new ArrayList<>();
        PluginManager mgr = PluginManager.get(c);
        for (PluginPackage p : mgr.all()) {
            if (!mgr.enabled(p) || p.manifest == null) continue;
            JSONArray arr = p.manifest.contributes.optJSONArray("content");
            if (arr == null) continue;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String rel = o.optString("file", "").trim();
                if (rel.isEmpty()) continue;
                try {
                    File f = new File(mgr.pluginDir(p), PluginManifest.cleanRel(rel));
                    if (!f.exists()) continue;
                    byte[] b = PluginInstaller.readEntry(new FileInputStream(f), 2 * 1024 * 1024);
                    if (b == null) continue;
                    Entry e = new Entry();
                    e.pluginId = p.id;
                    e.pluginName = p.name;
                    e.key = o.optString("key", "content" + i);
                    e.title = o.optString("title", "内容" + (i + 1));
                    e.file = rel;
                    e.text = new String(b, "UTF-8");
                    out.add(e);
                } catch (Throwable ignored) {
                }
            }
        }
        return out;
    }
}
