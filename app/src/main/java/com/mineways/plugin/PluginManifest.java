package com.mineways.plugin;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 插件清单（manifest.json）的模型与校验。
 *
 * <p>只做静态字段解析与合法性检查，不碰文件系统；文件存在性/zip slip 由
 * {@link PluginInstaller} 校验。校验失败抛 IllegalArgumentException，消息直接展示给用户。
 */
public final class PluginManifest {

    public static final int API_VERSION = 1;
    private static final Pattern ID = Pattern.compile("^[a-z0-9]+(\\.[a-z0-9_-]+)+$");
    private static final Pattern VER = Pattern.compile("^[0-9]+(\\.[0-9]+){0,3}$");

    public final String id;
    public final String name;
    public final String version;
    public final int apiVersion;
    public final int minAppVersion;
    public final String entry;
    /** 宿主 JS 运行时的入口脚本（相对插件根目录）；空 = 不用宿主 JS 运行时。 */
    public final String script;
    public final String icon;
    public final String description;
    public final String authorName;
    public final String authorHomepage;
    public final List<String> permissions = new ArrayList<>();
    public final String nativeService;
    public final List<String> nativeLibs = new ArrayList<>();
    public final String screenOrientation;
    public final boolean hideSourceBar;
    /**
     * 隐藏宿主界面背景水印（Stage 5）：{@code "hideWatermark": true} 或
     * {@code contributes.hideWatermark: true}。任一已启用插件声明即隐藏，停用插件即恢复。
     */
    public final boolean hideWatermark;
    public final JSONObject contributes;
    public final JSONObject raw;

    private PluginManifest(JSONObject o) {
        this.raw = o;
        this.id = o.optString("id", "").trim();
        this.name = o.optString("name", "").trim();
        this.version = o.optString("version", "").trim();
        this.apiVersion = o.optInt("apiVersion", 1);
        this.minAppVersion = o.optInt("minAppVersion", 0);
        this.entry = cleanRel(o.optString("entry", "assets/index.html"));
        this.script = cleanRel(o.optString("script", ""));
        this.icon = cleanRel(o.optString("icon", ""));
        this.description = o.optString("description", "").trim();
        JSONObject a = o.optJSONObject("author");
        this.authorName = a == null ? "" : a.optString("name", "").trim();
        this.authorHomepage = a == null ? "" : a.optString("homepage", "").trim();
        JSONArray perms = o.optJSONArray("permissions");
        if (perms != null) {
            for (int i = 0; i < perms.length(); i++) {
                String p = perms.optString(i, "").trim();
                if (p.length() > 0) permissions.add(p);
            }
        }
        JSONObject nat = o.optJSONObject("native");
        this.nativeService = nat == null ? "" : nat.optString("service", "").trim();
        if (nat != null) {
            JSONArray libs = nat.optJSONArray("libs");
            if (libs != null) {
                for (int i = 0; i < libs.length(); i++) {
                    String l = cleanRel(libs.optString(i, ""));
                    if (l.length() > 0) nativeLibs.add(l);
                }
            }
        }
        this.screenOrientation = o.optString("screenOrientation", "auto").trim();
        this.hideSourceBar = o.optBoolean("hideSourceBar", false);
        JSONObject c = o.optJSONObject("contributes");
        this.contributes = c == null ? new JSONObject() : c;
        this.hideWatermark = o.optBoolean("hideWatermark", false)
                || this.contributes.optBoolean("hideWatermark", false);
    }

    public static PluginManifest parse(String json) {
        if (json == null || json.trim().isEmpty()) {
            throw new IllegalArgumentException("清单为空");
        }
        JSONObject o;
        try {
            o = new JSONObject(json);
        } catch (Throwable t) {
            throw new IllegalArgumentException("清单不是合法 JSON：" + t.getMessage());
        }
        PluginManifest m = new PluginManifest(o);
        m.validate();
        return m;
    }

    private void validate() {
        if (!ID.matcher(id).matches()) {
            throw new IllegalArgumentException("id 不合法（要求小写字母/数字/点，例如 com.example.skinhelper）：" + id);
        }
        if (id.startsWith("plugin_") || id.startsWith("plugin.")) {
            throw new IllegalArgumentException("id 不能以 plugin_ 开头");
        }
        if (name.length() == 0) {
            throw new IllegalArgumentException("缺少 name");
        }
        if (!VER.matcher(version).matches()) {
            throw new IllegalArgumentException("version 必须是 1.0 / 1.0.0 这类数字版本号");
        }
        if (apiVersion > API_VERSION) {
            throw new IllegalArgumentException("apiVersion " + apiVersion + " 高于本应用支持的 " + API_VERSION + "，请升级应用");
        }
        if (entry.length() == 0 || entry.contains("..") || entry.startsWith("/")) {
            throw new IllegalArgumentException("entry 路径不合法");
        }
        if (nativeService.length() > 0) {
            if (nativeService.startsWith("com.mineways.")) {
                throw new IllegalArgumentException("native.service 不能指向宿主类");
            }
            // 最高自由度：ABI 声明不设白名单，由插件自带 so 与设备实际 ABI 决定能否加载
        }
    }

    /** 规范化相对路径（拒绝绝对路径与 ..）。 */
    static String cleanRel(String p) {
        if (p == null) return "";
        String s = p.replace('\\', '/').trim();
        while (s.startsWith("./")) s = s.substring(2);
        if (s.startsWith("/")) s = s.substring(1);
        return s;
    }

    public boolean has(String permission) {
        return permissions.contains(permission);
    }

    /** 语义化版本比较：1.2.10 > 1.2.9。返回 <0 / 0 / >0。 */
    public static int compareVersion(String a, String b) {
        String[] x = (a == null ? "0" : a).split("\\.");
        String[] y = (b == null ? "0" : b).split("\\.");
        int n = Math.max(x.length, y.length);
        for (int i = 0; i < n; i++) {
            int xa = i < x.length ? parseIntSafe(x[i]) : 0;
            int ya = i < y.length ? parseIntSafe(y[i]) : 0;
            if (xa != ya) return xa < ya ? -1 : 1;
        }
        return 0;
    }

    private static int parseIntSafe(String s) {
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (Throwable t) {
            return 0;
        }
    }

    /** 云控/本地开关用的 id 归一化：com.example.skinhelper -> com_example_skinhelper。 */
    public static String flagId(String id) {
        return id == null ? "" : id.replaceAll("[^a-zA-Z0-9]", "_").toLowerCase(java.util.Locale.ROOT);
    }
}
