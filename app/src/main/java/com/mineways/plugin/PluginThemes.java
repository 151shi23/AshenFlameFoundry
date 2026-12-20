package com.mineways.plugin;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 主题包：读取插件 contributes.theme（JSON 色板/形状/字体/间距/玻璃），选择后保存。
 * 插件页通过 window.AFFPlugin.theme() 拿到当前色板并跟随；宿主全局令牌覆盖为后续扩展点。
 */
public final class PluginThemes {

    private static final String PREFS = "aff_plugins";
    private static final String K_SELECTED = "theme_selected";   // pluginId|file

    public static final class Theme {
        public String pluginId;
        public String name;
        public String file;
        public String accent = "";
        public String background = "";
        public String surface = "";
        public String textPrimary = "";
        public String textSecondary = "";
        public String textTertiary = "";
        public String radius = "";
        public String gap = "";
        public String glassStrength = "";
        public String fontFamily = "";
        public String fontSize = "";
        /** 自定义绘制背景：主题目录里的 .html / .js（空 = 不绘制）。 */
        public String backdrop = "";
        public String backdropOpacity = "";

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("pluginId", pluginId);
                o.put("name", name);
                o.put("accent", accent);
                o.put("background", background);
                o.put("surface", surface);
                o.put("textPrimary", textPrimary);
                o.put("textSecondary", textSecondary);
                o.put("textTertiary", textTertiary);
                o.put("radius", radius);
                o.put("gap", gap);
                o.put("glassStrength", glassStrength);
                o.put("fontFamily", fontFamily);
                o.put("fontSize", fontSize);
                o.put("backdrop", backdrop == null ? "" : backdrop);
                o.put("backdropOpacity", backdropOpacity == null ? "" : backdropOpacity);
            } catch (Throwable ignored) {
            }
            return o;
        }
    }

    private PluginThemes() {
    }

    public static List<Theme> listThemes(Context c) {
        List<Theme> out = new ArrayList<>();
        PluginManager mgr = PluginManager.get(c);
        for (PluginPackage p : mgr.all()) {
            if (!mgr.enabled(p) || p.manifest == null) continue;
            // 单主题：contributes.theme = {file,name}；多主题：contributes.themes = [{file,name}, …]
            // 两者可共存；同一文件只列一次（以先出现的 name 为准）。
            java.util.LinkedHashMap<String, JSONObject> entries = new java.util.LinkedHashMap<>();
            JSONObject t = p.manifest.contributes.optJSONObject("theme");
            if (t != null) {
                String rel = t.optString("file", "").trim();
                if (!rel.isEmpty()) entries.put(rel, t);
            }
            JSONArray arr = p.manifest.contributes.optJSONArray("themes");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) continue;
                    String rel = o.optString("file", "").trim();
                    if (!rel.isEmpty() && !entries.containsKey(rel)) entries.put(rel, o);
                }
            }
            for (java.util.Map.Entry<String, JSONObject> e : entries.entrySet()) {
                Theme th = readTheme(c, p, e.getKey());
                if (th == null) continue;
                th.name = e.getValue().optString("name", th.name + " · " + e.getKey());
                out.add(th);
            }
        }
        return out;
    }

    public static Theme selected(Context c) {
        try {
            String sel = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(K_SELECTED, "");
            if (sel.isEmpty()) return null;
            String[] parts = sel.split("\\|", 2);
            PluginManager mgr = PluginManager.get(c);
            PluginPackage p = mgr.find(parts[0]);
            if (p == null || p.manifest == null || parts.length < 2) return null;
            return readTheme(c, p, parts[1]);
        } catch (Throwable t) {
            return null;
        }
    }

    public static void select(Context c, Theme th) {
        String v = th == null ? "" : (th.pluginId + "|" + th.file);
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(K_SELECTED, v).apply();
        // 主题切换可能带来新的导航/功能图标：清图标缓存并让界面重建（MwSkin.bump → onResume recreate）
        try { PluginIcons.clearCache(); } catch (Throwable ignored) {}
        try { com.mineways.ui.skin.MwSkin.bump(c); } catch (Throwable ignored) {}
    }

    /** 主题文件里的 icons 对象缓存：pluginId|file|mtime -> JSONObject。 */
    private static volatile String iconKey = "";
    private static volatile JSONObject iconCache;

    /**
     * 当前选中主题包里的图标覆盖：{@code "icons": { "全部": "icons/all.svg", "免费": "https://…/free.png" }}。
     * 键可以是内置页签名（全部/免费/白名单功能/关于/资源）、内置图标名（ic_nav_all）或功能条目标题。
     * 返回 null 表示没配或读失败。
     */
    public static String themeIcon(Context c, Theme th, String key) {
        try {
            if (c == null || th == null || key == null || key.isEmpty()) return null;
            PluginManager mgr = PluginManager.get(c);
            PluginPackage p = mgr.find(th.pluginId);
            if (p == null || !mgr.enabled(p)) return null;
            File f = new File(mgr.pluginDir(p), PluginManifest.cleanRel(th.file));
            if (!f.isFile()) return null;
            String k = th.pluginId + "|" + th.file + "|" + f.lastModified() + "|" + f.length();
            JSONObject o;
            if (k.equals(iconKey) && iconCache != null) {
                o = iconCache;
            } else {
                byte[] b = PluginInstaller.readEntry(new FileInputStream(f), 512 * 1024);
                if (b == null) return null;
                JSONObject all = new JSONObject(new String(b, "UTF-8"));
                o = all.optJSONObject("icons");
                iconKey = k;
                iconCache = o;
            }
            if (o == null) return null;
            String v = o.optString(key, "");
            if (v.isEmpty()) v = o.optString(com.mineways.plugin.PluginIcons.titleForKey(key), "");
            return v.isEmpty() ? null : v;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * 读主题包里的节庆覆盖对象（{@code "festival": {…}}），没有就返回 null。
     * 支持 style / accent / accentLight / gilt / giltLight / flow / petal / wash / intensity / motif / snow。
     */
    public static JSONObject readFestival(Context c, Theme th) {
        if (c == null || th == null || th.pluginId == null) return null;
        try {
            PluginManager mgr = PluginManager.get(c);
            PluginPackage p = mgr.find(th.pluginId);
            if (p == null || p.manifest == null) return null;
            File mf = new File(mgr.pluginDir(p), PluginManifest.cleanRel(th.file));
            if (!mf.exists()) return null;
            byte[] b = PluginInstaller.readEntry(new FileInputStream(mf), 512 * 1024);
            if (b == null) return null;
            JSONObject o = new JSONObject(new String(b, "UTF-8"));
            return o.optJSONObject("festival");
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * 应用主题包自带的节庆覆盖：写入覆盖并刷新节庆状态。
     * 取消主题时传 null → 自动 {@link com.mineways.newyear.FestivalApi#clearOverride}。
     */
    public static void applyFestival(Context c, Theme th) {
        try {
            JSONObject f = readFestival(c, th);
            if (f == null) {
                com.mineways.newyear.FestivalApi.clearOverride(c);
            } else {
                com.mineways.newyear.FestivalApi.setOverride(c, th.pluginId, f);
            }
            com.mineways.newyear.FestivalApi.refresh(c);
        } catch (Throwable ignored) {
        }
    }

    private static Theme readTheme(Context c, PluginPackage p, String rel) {
        try {
            File f = new File(PluginManager.get(c).pluginDir(p), PluginManifest.cleanRel(rel));
            if (!f.exists()) return null;
            byte[] b = PluginInstaller.readEntry(new FileInputStream(f), 256 * 1024);
            if (b == null) return null;
            JSONObject o = new JSONObject(new String(b, "UTF-8"));
            // JS 主题：主题文件里写 "script": "theme.js"，由宿主 JS 运行时算出令牌再覆盖预制字段。
            // 插件被云控停用/下架时运行时直接拒绝，主题退回预制字段。
            String script = o.optString("script", "").trim();
            if (!script.isEmpty()) {
                try {
                    JSONObject dyn = PluginScript.get(c, p).evalThemeTokens(p, script);
                    if (dyn != null) {
                        java.util.Iterator<String> it = dyn.keys();
                        while (it.hasNext()) {
                            String k = it.next();
                            if ("__error".equals(k)) continue;
                            Object v = dyn.opt(k);
                            if (v != null && !"".equals(String.valueOf(v))) o.put(k, v);
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
            Theme th = new Theme();
            th.pluginId = p.id;
            th.name = p.name;
            th.file = rel;
            th.accent = o.optString("accent", "");
            th.background = o.optString("background", "");
            th.surface = o.optString("surface", "");
            th.textPrimary = o.optString("textPrimary", "");
            th.textSecondary = o.optString("textSecondary", "");
            th.textTertiary = o.optString("textTertiary", "");
            th.radius = String.valueOf(o.opt("radius") == null ? "" : o.opt("radius"));
            th.gap = String.valueOf(o.opt("gap") == null ? "" : o.opt("gap"));
            th.glassStrength = String.valueOf(o.opt("glassStrength") == null ? "" : o.opt("glassStrength"));
            th.fontFamily = o.optString("fontFamily", "");
            th.fontSize = String.valueOf(o.opt("fontSize") == null ? "" : o.opt("fontSize"));
            th.backdrop = o.optString("backdrop", "").trim();
            th.backdropOpacity = String.valueOf(o.opt("backdropOpacity") == null ? "" : o.opt("backdropOpacity"));
            return th;
        } catch (Throwable t) {
            return null;
        }
    }

    private static volatile String overlayKey = "";
    private static volatile java.util.Map<String, String> overlayCache;

    /**
     * 当前选中主题包对宿主全局令牌的覆盖表（键名与 MwTheme.toMap 一致）。
     * MwSkin.resolve 在合并用户主题与云控后调用它，使主题包全局生效（不只插件页）。
     */
    public static synchronized java.util.Map<String, String> overlayMap(Context c) {
        try {
            String sel = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(K_SELECTED, "");
            if (sel == null || sel.isEmpty()) {
                overlayKey = "";
                overlayCache = null;
                return null;
            }
            String[] parts = sel.split("\\|", 2);
            if (parts.length < 2) return null;
            PluginManager mgr = PluginManager.get(c);
            PluginPackage p = mgr.find(parts[0]);
            if (p == null || p.manifest == null || !mgr.enabled(p)) return null;
            File f = new File(mgr.pluginDir(p), PluginManifest.cleanRel(parts[1]));
            if (!f.exists()) return null;
            String key = sel + "@" + f.lastModified() + ":" + f.length();
            if (key.equals(overlayKey) && overlayCache != null) return overlayCache;
            byte[] b = PluginInstaller.readEntry(new FileInputStream(f), 512 * 1024);
            if (b == null) return null;
            JSONObject o = new JSONObject(new String(b, "UTF-8"));
            java.util.Map<String, String> m = new java.util.LinkedHashMap<>();
            putColor(m, "accent", o, "accent");
            putColor(m, "accent2", o, "accent2");
            putColor(m, "bg", o, "background");
            putColor(m, "bg", o, "bg");
            putColor(m, "bg_top", o, "bgTop");
            putColor(m, "surface", o, "surface");
            putColor(m, "hairline", o, "hairline");
            putColor(m, "text_primary", o, "textPrimary");
            putColor(m, "text_secondary", o, "textSecondary");
            putColor(m, "text_tertiary", o, "textTertiary");
            putNum(m, "radius", o, "radius", 0, 32);
            putNum(m, "card_gap", o, "gap", 4, 28);
            putNum(m, "spacing", o, "spacing", 80, 120);
            putNum(m, "card_border", o, "cardBorder", 0, 3);
            putNum(m, "grid_cols", o, "gridCols", 2, 3);
            putNum(m, "quick_cols", o, "quickCols", 3, 5);
            // glassStrength 0..1：同时决定玻璃开关与模糊/折射强度
            if (o.has("glassStrength")) {
                double g = o.optDouble("glassStrength", 0.6);
                m.put("glass", g > 0 ? "1" : "0");
                if (!o.has("blur")) m.put("blur", String.valueOf((int) Math.round(Math.max(0, Math.min(1, g)) * 16)));
                if (!o.has("refract")) m.put("refract", String.valueOf((int) Math.round(Math.max(0, Math.min(1, g)) * 32)));
            }
            putNum(m, "blur", o, "blur", 0, 24);
            putNum(m, "refract", o, "refract", 0, 48);
            if (o.has("fontSize")) {
                double fs = o.optDouble("fontSize", 14);
                int scale = fs >= 8 && fs <= 24 ? (int) Math.round(fs * 100.0 / 14.0) : (int) Math.round(fs);
                m.put("font_scale", String.valueOf(Math.max(85, Math.min(115, scale))));
            }
            putStr(m, "corner_style", o, "cornerStyle", "round", "pill", "squircle", "flat");
            putStr(m, "icon_tint", o, "iconTint", "original", "text", "accent");
            putStr(m, "glass_tint", o, "glassTint", "cool", "neutral", "warm");
            putStr(m, "card_style", o, "cardStyle", "list", "grid", "compact");
            putStr(m, "font", o, "fontFamily", "sans", "serif", "mono", "monospace", "rounded");

            // ── 全界面尺寸与布局（之前只接通了 12 个键，这里补齐 MwSkin 支持的全部 token）
            putNum(m, "ui_scale", o, "uiScale", 88, 112);
            putNum(m, "gutter", o, "gutter", 12, 28);
            putNum(m, "panel_pad", o, "panelPad", 8, 20);
            putNum(m, "spacing", o, "spacing", 80, 120);
            putNum(m, "line_scale", o, "lineScale", 90, 140);
            putNum(m, "letter_scale", o, "letterScale", -2, 6);
            putNum(m, "grad_angle", o, "gradAngle", 0, 135);
            putNum(m, "icon_radius", o, "iconRadius", 0, 24);
            putNum(m, "icon_alpha", o, "iconAlpha", 0, 30);
            putNum(m, "icon_size", o, "iconSize", 16, 30);
            putNum(m, "row_height", o, "rowHeight", 48, 96);
            putNum(m, "title_size", o, "titleSize", 120, 180);
            putNum(m, "sub_size", o, "subSize", 100, 150);
            putNum(m, "topbar_height", o, "topbarHeight", 40, 72);
            putNum(m, "topbar_title_size", o, "topbarTitleSize", 120, 200);
            putNum(m, "topbar_button_size", o, "topbarButtonSize", 28, 52);
            putNum(m, "nav_height", o, "navHeight", 56, 88);
            putNum(m, "nav_icon_size", o, "navIconSize", 16, 30);
            putNum(m, "nav_label_size", o, "navLabelSize", 90, 140);
            putNum(m, "surface_alpha", o, "surfaceAlpha", 0, 30);
            putNum(m, "press_scale", o, "pressScale", 0, 80);
            putNum(m, "anim_duration", o, "animDuration", 100, 600);
            putNum(m, "anim_stagger", o, "animStagger", 0, 90);
            putNum(m, "bg_vignette", o, "bgVignette", 0, 100);
            putNum(m, "bg_noise", o, "bgNoise", 0, 30);
            putNum(m, "glass_edge", o, "glassEdge", 0, 100);

            putStr(m, "font_weight", o, "fontWeight", "normal", "medium", "bold");
            putStr(m, "quick_style", o, "quickStyle", "grid4", "row");
            putStr(m, "topbar_style", o, "topbarStyle", "stack", "inline");
            putStr(m, "nav_labels", o, "navLabels", "labels", "icons", "text");
            putStr(m, "grad_dir", o, "gradDir", "v", "h", "d", "r");
            putStr(m, "anim_enter", o, "animEnter", "rise", "fade", "zoom");
            putStr(m, "icon_shape", o, "iconShape", "round", "circle", "squircle");
            putStr(m, "topbar_align", o, "topbarAlign", "left", "center");

            putBool(m, "gradient", o, "gradient");
            putBool(m, "motion", o, "motion");
            putBool(m, "snow_on", o, "snow");
            putBool(m, "bg_follow_accent", o, "bgFollowAccent");
            putBool(m, "show_top_bar", o, "showTopBar");
            putBool(m, "show_search", o, "showSearch");
            putBool(m, "show_ai", o, "showAi");
            putBool(m, "show_quick", o, "showQuick");
            putBool(m, "show_cats", o, "showCats");
            putBool(m, "show_intro", o, "showIntro");
            putBool(m, "show_footer", o, "showFooter");
            putBool(m, "show_story", o, "showStory");
            putBool(m, "show_video", o, "showVideo");
            // 首页区块重排 / 显隐（数组或逗号串都接受）
            putList(m, "section_order", o, "sectionOrder");
            putList(m, "section_hidden", o, "sectionHidden");
            putList(m, "section_hidden", o, "hideSections");
            // 每个页签的强调色与作用范围（对应宿主 tab_accent0..3 / scope_mode / scope_tabs）
            for (int i = 0; i < 4; i++) putColor(m, "tab_accent" + i, o, "tabAccent" + i);
            JSONArray ta = o.optJSONArray("tabAccents");
            if (ta != null) {
                for (int i = 0; i < 4 && i < ta.length(); i++) {
                    String v = ta.optString(i, "").trim();
                    if (v.startsWith("#")) m.put("tab_accent" + i, v);
                }
            }
            putStr(m, "scope_mode", o, "scopeMode", "all", "tabs");
            if (o.has("scopeTabs")) {
                Object st = o.opt("scopeTabs");
                String csv = st instanceof JSONArray ? joinArray((JSONArray) st) : String.valueOf(st);
                if (csv != null && !csv.trim().isEmpty()) m.put("scope_tabs", csv.trim());
            }
            // 外部背景图：URL 或插件包内相对路径；由 prepareBackground 在选主题时缓存到 skin/background/
            String bgSrc = o.optString("backgroundImage", o.optString("bgImage", o.optString("image", ""))).trim();
            if (!bgSrc.isEmpty()) {
                String bgName = backgroundFileName(p, bgSrc);
                File bgFile = new File(new File(c.getFilesDir(), "skin/background"), bgName);
                if (bgFile.isFile() && bgFile.length() > 0) {
                    m.put("bg_mode", "image");
                    m.put("bg_image", bgName);
                    putStr(m, "bg_fit", o, "backgroundFit", "crop", "fit", "stretch");
                    putStr(m, "bg_fit", o, "bgFit", "crop", "fit", "stretch");
                    putNum(m, "bg_blur", o, "backgroundBlur", 0, 24);
                    putNum(m, "bg_blur", o, "bgBlur", 0, 24);
                    putNum(m, "bg_dim", o, "backgroundDim", 0, 80);
                    putNum(m, "bg_dim", o, "bgDim", 0, 80);
                    putNum(m, "bg_zoom", o, "backgroundZoom", 100, 150);
                    putNum(m, "bg_zoom", o, "bgZoom", 100, 150);
                    if (o.has("backgroundParallax")) {
                        m.put("bg_parallax", o.optBoolean("backgroundParallax", true) ? "1" : "0");
                    }
                }
            }
            overlayKey = key;
            overlayCache = m;
            return m;
        } catch (Throwable t) {
            return null;
        }
    }

    private static String joinArray(JSONArray a) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < a.length(); i++) {
            String v = a.optString(i, "").trim();
            if (v.isEmpty()) continue;
            if (sb.length() > 0) sb.append(',');
            sb.append(v);
        }
        return sb.toString();
    }

    private static void putList(java.util.Map<String, String> m, String key, JSONObject o, String src) {
        if (!o.has(src)) return;
        Object v = o.opt(src);
        String csv = v instanceof JSONArray ? joinArray((JSONArray) v) : String.valueOf(v);
        if (csv != null && !csv.trim().isEmpty()) m.put(key, csv.trim());
    }

    private static String extOf(String s) {
        if (s == null) return "jpg";
        int q = s.indexOf('?');
        if (q >= 0) s = s.substring(0, q);
        int h = s.indexOf('#');
        if (h >= 0) s = s.substring(0, h);
        int dot = s.lastIndexOf('.');
        if (dot < 0) return "jpg";
        String e = s.substring(dot + 1).toLowerCase(java.util.Locale.ROOT);
        if ("jpg".equals(e) || "jpeg".equals(e) || "png".equals(e) || "webp".equals(e)) return e;
        return "jpg";
    }

    private static String backgroundFileName(PluginPackage p, String src) {
        String h = Integer.toHexString((src + "|" + src.length()).hashCode());
        if (h.startsWith("-")) h = "n" + h.substring(1);
        return "plugin_" + PluginManifest.flagId(p.id) + "_" + h + "." + extOf(src);
    }

    /**
     * 把主题包里的外部背景图准备到宿主背景目录：
     * 支持 http(s) URL（下载并缓存）与插件包内相对路径（复制）。最大 30MB，会验证图片边界。
     * 返回缓存文件名（失败返回空串）。建议在后台线程调用。
     */
    public static String prepareBackground(Context c, Theme th) {
        if (c == null || th == null || th.pluginId == null) return "";
        try {
            PluginManager mgr = PluginManager.get(c);
            PluginPackage p = mgr.find(th.pluginId);
            if (p == null || p.manifest == null) return "";
            File mf = new File(mgr.pluginDir(p), PluginManifest.cleanRel(th.file));
            if (!mf.exists()) return "";
            byte[] b = PluginInstaller.readEntry(new FileInputStream(mf), 512 * 1024);
            if (b == null) return "";
            JSONObject o = new JSONObject(new String(b, "UTF-8"));
            String src = o.optString("backgroundImage", o.optString("bgImage", o.optString("image", ""))).trim();
            if (src.isEmpty()) return "";
            String name = backgroundFileName(p, src);
            File bgDir = new File(c.getFilesDir(), "skin/background");
            if (!bgDir.exists()) bgDir.mkdirs();
            File dst = new File(bgDir, name);
            if (dst.isFile() && dst.length() > 0) return name;
            File tmp = new File(bgDir, ".bg_tmp_" + System.currentTimeMillis());
            boolean ok;
            if (src.startsWith("http://") || src.startsWith("https://")) {
                ok = downloadTo(src, tmp);
            } else {
                ok = copyPluginFile(mgr.pluginDir(p), src, tmp);
            }
            if (ok && validImage(tmp)) {
                if (dst.exists()) dst.delete();
                if (!tmp.renameTo(dst)) {
                    try {
                        PluginInstaller.safeDelete(dst);
                        java.io.FileInputStream in = new java.io.FileInputStream(tmp);
                        java.io.FileOutputStream out = new java.io.FileOutputStream(dst);
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                        in.close();
                        out.close();
                        PluginInstaller.safeDelete(tmp);
                    } catch (Throwable ignored) {
                    }
                }
                return dst.isFile() && dst.length() > 0 ? name : "";
            }
            PluginInstaller.safeDelete(tmp);
            return "";
        } catch (Throwable t) {
            return "";
        }
    }

    private static final long MAX_BG_BYTES = 30L * 1024 * 1024;

    private static boolean downloadTo(String url, File dst) {
        java.net.HttpURLConnection conn = null;
        try {
            conn = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(60000);
            conn.setInstanceFollowRedirects(true);
            int code = conn.getResponseCode();
            if (code < 200 || code >= 400) return false;
            java.io.InputStream in = conn.getInputStream();
            java.io.FileOutputStream os = new java.io.FileOutputStream(dst);
            byte[] buf = new byte[65536];
            long total = 0;
            int n;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > MAX_BG_BYTES) {
                    in.close();
                    os.close();
                    return false;
                }
                os.write(buf, 0, n);
            }
            in.close();
            os.close();
            return total > 0;
        } catch (Throwable t) {
            return false;
        } finally {
            if (conn != null) try { conn.disconnect(); } catch (Throwable ignored) {}
        }
    }

    private static boolean copyPluginFile(File pluginDir, String rel, File dst) {
        try {
            String safe = PluginManifest.cleanRel(rel);
            if (safe.isEmpty() || safe.contains("..")) return false;
            File f = new File(pluginDir, safe);
            if (!f.getCanonicalPath().startsWith(pluginDir.getCanonicalPath() + File.separator)) return false;
            if (!f.isFile() || f.length() <= 0 || f.length() > MAX_BG_BYTES) return false;
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            java.io.FileOutputStream os = new java.io.FileOutputStream(dst);
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
            in.close();
            os.close();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean validImage(File f) {
        try {
            android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            android.graphics.BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            return o.outWidth > 0 && o.outHeight > 0;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void putColor(java.util.Map<String, String> m, String key, JSONObject o, String src) {
        String v = o.optString(src, "").trim();
        if (v.startsWith("#") && (v.length() == 7 || v.length() == 9)) m.put(key, v);
    }

    private static void putBool(java.util.Map<String, String> m, String key, JSONObject o, String src) {
        if (!o.has(src)) return;
        m.put(key, o.optBoolean(src, true) ? "1" : "0");
    }

    private static void putNum(java.util.Map<String, String> m, String key, JSONObject o, String src, int min, int max) {
        if (!o.has(src)) return;
        try {
            int v = (int) Math.round(o.optDouble(src, Double.NaN));
            if (Double.isNaN(v)) return;
            m.put(key, String.valueOf(Math.max(min, Math.min(max, v))));
        } catch (Throwable ignored) {
        }
    }

    private static void putStr(java.util.Map<String, String> m, String key, JSONObject o, String src, String... allowed) {
        String v = o.optString(src, "").trim();
        if (v.isEmpty()) return;
        for (String a : allowed) {
            if (a.equalsIgnoreCase(v)) {
                m.put(key, a);
                return;
            }
        }
    }

    /** 当前生效的强调色：选了主题且合法就返回主题色，否则返回 0（用宿主默认）。 */
    public static int accentOverride(Context c) {
        try {
            Theme th = selected(c);
            if (th != null && th.accent != null && !th.accent.trim().isEmpty()) {
                return Color.parseColor(th.accent.trim());
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }
}
