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
            // 停用/云控下架后立刻失效：以前这里漏了 enabled 检查，插件页还能读到已停用主题
            if (!mgr.enabled(p)) return null;
            return readTheme(c, p, parts[1]);
        } catch (Throwable t) {
            return null;
        }
    }

    public static void select(Context c, Theme th) {
        String v = th == null ? "" : (th.pluginId + "|" + th.file);
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(K_SELECTED, v).apply();
        // 主题切换可能带来新的导航/功能图标：清图标/文案/样式缓存并让界面重建（MwSkin.bump → onResume recreate）
        try { PluginIcons.clearCache(); } catch (Throwable ignored) {}
        try { invalidateCurrent(); } catch (Throwable ignored) {}
        try { MwStrings.invalidate(); } catch (Throwable ignored) {}
        try { PluginUi.invalidateStyles(); } catch (Throwable ignored) {}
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
            boolean dark = !com.mineways.ui.skin.MwSkin.isLightRaw(c);
            JSONObject o = effectiveThemeJson(new JSONObject(new String(b, "UTF-8")), dark);
            // JS 主题：主题文件里写 "script": "theme.js"，由宿主 JS 运行时算出令牌再覆盖预制字段。
            // 插件被云控停用/下架时运行时直接拒绝，主题退回预制字段。
            applyThemeScript(c, p, o);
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

    // ---------------------------------------------------------------- 当前主题原始 JSON（共享缓存）

    private static volatile String curJsonKey = "";
    private static volatile JSONObject curJsonCache;

    /**
     * 当前选中主题包的原始 JSON（未套 light/dark、未跑 script）。
     *
     * <p>文案引擎（{@link MwStrings}）与组件样式钩子（{@link PluginUi}）都需要读主题文件里的
     * {@code strings}/{@code styles}/{@code nav*}，以前各自读盘、各自缓存，停用/改文件后容易不同步。
     * 这里统一按「选中键 + 文件签名 + 启用状态」缓存一份，所有消费者共用。</p>
     *
     * @return 没有选中主题、插件被停用/下架、文件缺失或解析失败时返回 null
     */
    public static JSONObject currentJson(Context c) {
        try {
            String sel = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(K_SELECTED, "");
            if (sel == null || sel.isEmpty()) {
                curJsonKey = "";
                curJsonCache = null;
                return null;
            }
            String[] parts = sel.split("\\|", 2);
            if (parts.length < 2) return null;
            PluginManager mgr = PluginManager.get(c);
            PluginPackage p = mgr.find(parts[0]);
            if (p == null || p.manifest == null || !mgr.enabled(p)) {
                curJsonKey = "";
                curJsonCache = null;
                return null;
            }
            File f = new File(mgr.pluginDir(p), PluginManifest.cleanRel(parts[1]));
            if (!f.isFile()) return null;
            String key = sel + "@" + f.lastModified() + ":" + f.length() + "|" + (mgr.enabled(p) ? "1" : "0");
            if (key.equals(curJsonKey) && curJsonCache != null) return curJsonCache;
            byte[] b = PluginInstaller.readEntry(new FileInputStream(f), 512 * 1024);
            if (b == null) return null;
            JSONObject o = new JSONObject(new String(b, "UTF-8"));
            curJsonKey = key;
            curJsonCache = o;
            return o;
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * 原生页面共用的主题令牌扩展。这里沿用主题 overlayMap 与样式槽位的唯一合并结果，
     * 任何插件的 NativePage 都能取得同一套令牌；返回值只包含主题声明和宿主已验证的样式，
     * 不暴露插件文件内容或运行时凭据。
     */
    public static synchronized JSONObject nativeTokens(Context c) {
        JSONObject out = new JSONObject();
        try {
            java.util.Map<String, String> overlay = overlayMap(c);
            if (overlay != null) {
                for (java.util.Map.Entry<String, String> e : overlay.entrySet()) {
                    if (e.getKey() == null || e.getValue() == null) continue;
                    out.put(e.getKey(), e.getValue());
                }
            }
            java.util.Map<String, JSONObject> allStyles = PluginUi.styles(c);
            JSONObject styles = new JSONObject();
            for (java.util.Map.Entry<String, JSONObject> e : allStyles.entrySet()) {
                if (e.getKey() != null && e.getValue() != null) styles.put(e.getKey(), e.getValue());
            }
            out.put("styles", styles);

            // 原生插件使用更直观的 camelCase 名称，同时保留 overlayMap 的宿主键。
            alias(out, "text_primary", "textPrimary");
            alias(out, "text_secondary", "textSecondary");
            alias(out, "text_tertiary", "textTertiary");
            alias(out, "bg_top", "bgTop");
            alias(out, "card_gap", "gap");
            alias(out, "panel_pad", "panelPad");
            alias(out, "font_scale", "fontScale");
            alias(out, "topbar_height", "topbarHeight");
            alias(out, "topbar_title_size", "topbarTitleSize");
            alias(out, "topbar_button_size", "topbarButtonSize");
            alias(out, "nav_height", "navHeight");
            alias(out, "nav_icon_size", "navIconSize");
            alias(out, "nav_label_size", "navLabelSize");
            alias(out, "row_height", "rowHeight");
            alias(out, "card_radius", "cardRadius");
            alias(out, "accent_pressed", "accentPressed");
            alias(out, "surface_pressed", "surfacePressed");

            // WebView 与 NativePage 共用同一套不透明底栏背景；主题 JSON 通常只在
            // styles["nav.bar"].bg 声明它，统一在这里展开成 navBg。
            if (!out.has("navBg") || out.optString("navBg", "").trim().isEmpty()) {
                JSONObject navStyle = styles.optJSONObject("nav.bar");
                String navBg = navStyle == null ? "" : navStyle.optString("bg", "").trim();
                if (navBg.isEmpty()) navBg = out.optString("surface", "").trim();
                if (!navBg.isEmpty()) out.put("navBg", navBg);
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    private static void alias(JSONObject o, String from, String to) {
        try {
            if (o.has(from) && !o.has(to)) o.put(to, o.opt(from));
        } catch (Throwable ignored) {
        }
    }

    /** 清共享缓存（主题切换 / 插件启停 / 调试面板刷新）。 */
    public static void invalidateCurrent() {
        curJsonKey = "";
        curJsonCache = null;
    }

    private static volatile String overlayKey = "";
    private static volatile java.util.Map<String, String> overlayCache;
    /** 文件签名（mtime:length）→ 内容 CRC32；同签名复用，避免每次 spec() 都读盘算 hash。 */
    private static volatile String hashFileSig = "";
    private static volatile String hashValue = "";

    // ---------------------------------------------------------------- 令牌表（唯一映射源）

    /**
     * 主题包 JSON 字段 → 宿主令牌键 的映射表。
     *
     * <p>以前是手写的一长串 putNum/putStr：MwTheme 加字段时总要记得补一处，
     * 结果漏了 30 多个（bgMode / navHairline / cardRadius / okFree / fontFile / glassShadow…），
     * 主题包写进去也不生效，文档和实现也各说各话。现在所有字段只在这张表里声明一次：
     * overlayMap 按表映射，文档字段表与调试面板由 {@link #tokenTableJson()} 自动导出。
     *
     * <p>每个条目：key = 宿主令牌键（与 MwTheme.toMap 一致）；kind = color/num/bool/str/csv；
     * src = 主题 JSON 里可接受的字段名（第一个存在的生效，兼容旧写法/别名）。
     */
    private static final class Tok {
        final String key;
        final String kind;
        final String[] src;
        final int min;
        final int max;
        final String[] allowed;
        final int maxLen;

        Tok(String key, String kind, String[] src, int min, int max, String[] allowed, int maxLen) {
            this.key = key;
            this.kind = kind;
            this.src = src;
            this.min = min;
            this.max = max;
            this.allowed = allowed;
            this.maxLen = maxLen;
        }
    }

    private static Tok tc(String key, String... src) {
        return new Tok(key, "color", src, 0, 0, null, 0);
    }

    private static Tok tn(String key, int min, int max, String... src) {
        return new Tok(key, "num", src, min, max, null, 0);
    }

    private static Tok tb(String key, String... src) {
        return new Tok(key, "bool", src, 0, 0, null, 0);
    }

    private static Tok ts(String key, int maxLen, String[] allowed, String... src) {
        return new Tok(key, "str", src, 0, 0, allowed, maxLen);
    }

    private static Tok tlist(String key, String... src) {
        return new Tok(key, "csv", src, 0, 0, null, 0);
    }

    private static final String[] A_FONT = {"sans", "serif", "mono", "monospace", "rounded"};
    private static final String[] A_ICON_TINT = {"original", "text", "accent"};
    private static final String[] A_CARD_STYLE = {"list", "grid", "compact"};
    private static final String[] A_QUICK_STYLE = {"grid4", "row"};
    private static final String[] A_TOPBAR_STYLE = {"stack", "inline"};
    private static final String[] A_NAV_LABELS = {"labels", "icons", "text"};
    private static final String[] A_FONT_WEIGHT = {"normal", "medium", "bold"};
    private static final String[] A_ANIM_ENTER = {"rise", "fade", "zoom"};
    private static final String[] A_GRAD_DIR = {"v", "h", "d", "r"};
    private static final String[] A_GLASS_TINT = {"cool", "neutral", "warm"};
    private static final String[] A_SCOPE_MODE = {"all", "tabs"};
    private static final String[] A_CORNER = {"round", "pill", "squircle", "flat"};
    private static final String[] A_ICON_SHAPE = {"round", "circle", "squircle"};
    private static final String[] A_ALIGN = {"left", "center"};
    private static final String[] A_TITLE_WEIGHT = {"inherit", "normal", "medium", "bold"};
    private static final String[] A_BADGE = {"auto", "filled", "outline"};
    private static final String[] A_SEARCH = {"pill", "round", "flat"};
    private static final String[] A_DIVIDER = {"line", "dot", "none"};
    private static final String[] A_SECTION_BAR = {"bar", "dot", "none"};
    private static final String[] A_SIDE = {"left", "right"};
    private static final String[] A_GLASS_QUALITY = {"auto", "full", "lite"};
    private static final String[] A_EASING = {"standard", "decel", "spring"};
    private static final String[] A_NAV_INDICATOR = {"glass", "dot", "underline", "none"};
    private static final String[] A_TOPBAR_ACTIONS = {"more", "search", "both", "none"};
    private static final String[] A_CONTENT_WIDTH = {"full", "720", "840"};
    private static final String[] A_BG_MODE = {"auto", "solid", "gradient", "image"};
    private static final String[] A_BG_FIT = {"crop", "fit", "stretch"};

    /** 全量令牌表：覆盖 MwTheme 的全部字段（除 preset 外），新增字段必须在此登记。 */
    private static final Tok[] TOKEN_TABLE = {
            tc("accent", "accent"),
            tc("accent2", "accent2"),
            tb("gradient", "gradient"),
            tc("text_primary", "textPrimary", "text_primary"),
            tc("text_secondary", "textSecondary", "text_secondary"),
            tc("text_tertiary", "textTertiary", "text_tertiary"),
            tc("bg", "background", "bg"),
            tc("bg_top", "bgTop", "bg_top"),
            tc("surface", "surface"),
            tc("hairline", "hairline"),
            tb("glass", "glass"),
            tn("surface_alpha", 0, 30, "surfaceAlpha", "surface_alpha"),
            tn("radius", 0, 32, "radius"),
            tn("blur", 0, 24, "blur"),
            tn("refract", 0, 48, "refract"),
            tb("flow", "flow"),
            ts("bg_mode", 12, A_BG_MODE, "bgMode", "bg_mode"),
            tn("bg_dim", 0, 80, "bgDim", "bg_dim", "backgroundDim"),
            ts("font", 16, A_FONT, "fontFamily", "font"),
            ts("font_file", 64, null, "fontFile", "font_file"),
            tn("font_scale", 85, 115, "fontScale", "font_scale"),
            ts("font_weight", 12, A_FONT_WEIGHT, "fontWeight", "font_weight"),
            tb("motion", "motion"),
            tn("motion_scale", 50, 150, "motionScale", "motion_scale"),
            tn("ui_scale", 88, 112, "uiScale", "ui_scale"),
            ts("icon_tint", 12, A_ICON_TINT, "iconTint", "icon_tint"),
            ts("card_style", 12, A_CARD_STYLE, "cardStyle", "card_style"),
            ts("quick_style", 12, A_QUICK_STYLE, "quickStyle", "quick_style"),
            ts("topbar_style", 12, A_TOPBAR_STYLE, "topbarStyle", "topbar_style"),
            ts("nav_labels", 12, A_NAV_LABELS, "navLabels", "nav_labels"),
            tn("spacing", 80, 120, "spacing"),
            tn("gutter", 12, 28, "gutter"),
            tn("panel_pad", 8, 20, "panelPad", "panel_pad"),
            tn("line_scale", 90, 140, "lineScale", "line_scale"),
            tn("letter_scale", -2, 6, "letterScale", "letter_scale"),
            tn("grad_angle", 0, 135, "gradAngle", "grad_angle"),
            ts("glass_tint", 12, A_GLASS_TINT, "glassTint", "glass_tint"),
            tc("ok_free", "okFree", "ok_free"),
            tc("paid_blue", "paidBlue", "paid_blue"),
            tc("limit_amber", "limitAmber", "limit_amber"),
            tc("link", "link"),
            tc("danger", "danger"),
            tc("warning", "warning"),
            tc("success", "success"),
            tc("info", "info"),
            tc("accent_pressed", "accentPressed", "accent_pressed"),
            tc("surface_pressed", "surfacePressed", "surface_pressed"),
            tc("text_disabled", "textDisabled", "text_disabled"),
            tb("snow_on", "snowOn", "snow_on"),
            ts("anim_enter", 12, A_ANIM_ENTER, "animEnter", "anim_enter"),
            ts("bg_image", 128, null, "bgImage", "bg_image"),
            tn("bg_blur", 0, 24, "bgBlur", "bg_blur", "backgroundBlur"),
            ts("bg_fit", 12, A_BG_FIT, "bgFit", "bg_fit", "backgroundFit"),
            tb("bg_parallax", "bgParallax", "bg_parallax", "backgroundParallax"),
            ts("grad_dir", 4, A_GRAD_DIR, "gradDir", "grad_dir"),
            tb("bg_follow_accent", "bgFollowAccent", "bg_follow_accent"),
            tb("show_top_bar", "showTopBar", "show_top_bar"),
            tb("show_search", "showSearch", "show_search"),
            tb("show_ai", "showAi", "show_ai"),
            tb("show_quick", "showQuick", "show_quick"),
            tb("show_cats", "showCats", "show_cats"),
            tb("show_intro", "showIntro", "show_intro"),
            tb("show_footer", "showFooter", "show_footer"),
            tb("show_story", "showStory", "show_story"),
            tb("show_video", "showVideo", "show_video"),
            tn("icon_radius", 0, 24, "iconRadius", "icon_radius"),
            tn("icon_alpha", 0, 30, "iconAlpha", "icon_alpha"),
            tn("row_height", 48, 96, "rowHeight", "row_height"),
            tn("card_gap", 4, 28, "gap", "cardGap", "card_gap"),
            tn("title_size", 120, 180, "titleSize", "title_size"),
            tn("sub_size", 100, 150, "subSize", "sub_size"),
            tn("topbar_height", 40, 72, "topbarHeight", "topbar_height"),
            tn("topbar_title_size", 120, 200, "topbarTitleSize", "topbar_title_size"),
            tn("topbar_button_size", 28, 52, "topbarButtonSize", "topbar_button_size"),
            tn("nav_height", 56, 88, "navHeight", "nav_height"),
            tn("nav_icon_size", 16, 30, "navIconSize", "nav_icon_size"),
            tn("nav_label_size", 90, 140, "navLabelSize", "nav_label_size"),
            ts("scope_mode", 12, A_SCOPE_MODE, "scopeMode", "scope_mode"),
            tlist("scope_tabs", "scopeTabs", "scope_tabs"),
            tn("quick_cols", 3, 5, "quickCols", "quick_cols"),
            tn("grid_cols", 2, 3, "gridCols", "grid_cols"),
            ts("corner_style", 12, A_CORNER, "cornerStyle", "corner_style"),
            tn("card_border", 0, 3, "cardBorder", "card_border"),
            ts("icon_shape", 12, A_ICON_SHAPE, "iconShape", "icon_shape"),
            tn("icon_size", 16, 30, "iconSize", "icon_size"),
            ts("topbar_align", 8, A_ALIGN, "topbarAlign", "topbar_align"),
            tn("press_scale", 0, 80, "pressScale", "press_scale"),
            tn("anim_duration", 100, 600, "animDuration", "anim_duration"),
            tn("anim_stagger", 0, 90, "animStagger", "anim_stagger"),
            tn("bg_vignette", 0, 100, "bgVignette", "bg_vignette"),
            tn("bg_noise", 0, 30, "bgNoise", "bg_noise"),
            tn("glass_edge", 0, 100, "glassEdge", "glass_edge"),
            ts("title_font_file", 64, null, "titleFontFile", "title_font_file"),
            ts("title_weight", 12, A_TITLE_WEIGHT, "titleWeight", "title_weight"),
            tb("show_sub", "showSub", "show_sub"),
            tlist("section_order", "sectionOrder", "section_order"),
            tlist("section_hidden", "sectionHidden", "hideSections", "section_hidden"),
            tc("tab_accent0", "tabAccent0", "tab_accent0"),
            tc("tab_accent1", "tabAccent1", "tab_accent1"),
            tc("tab_accent2", "tabAccent2", "tab_accent2"),
            tc("tab_accent3", "tabAccent3", "tab_accent3"),
            tc("icon_color", "iconColor", "icon_color"),
            tn("search_height", 40, 56, "searchHeight", "search_height"),
            ts("badge_filled", 12, A_BADGE, "badgeFilled", "badge_filled"),
            tn("card_radius", 0, 28, "cardRadius", "card_radius"),
            ts("search_style", 12, A_SEARCH, "searchStyle", "search_style"),
            ts("divider_style", 12, A_DIVIDER, "dividerStyle", "divider_style"),
            ts("section_bar_style", 12, A_SECTION_BAR, "sectionBarStyle", "section_bar_style"),
            ts("card_icon_side", 8, A_SIDE, "cardIconSide", "card_icon_side"),
            tb("show_arrow", "showArrow", "show_arrow"),
            tb("show_dividers", "showDividers", "show_dividers"),
            tb("show_panel_header", "showPanelHeader", "show_panel_header"),
            tn("quick_label_lines", 1, 2, "quickLabelLines", "quick_label_lines"),
            ts("card_title_align", 8, A_ALIGN, "cardTitleAlign", "card_title_align"),
            tn("panel_gap", 4, 24, "panelGap", "panel_gap"),
            tn("topbar_fade", 0, 100, "topbarFade", "topbar_fade"),
            tn("category_cols", 1, 2, "categoryCols", "category_cols"),
            ts("glass_quality", 12, A_GLASS_QUALITY, "glassQuality", "glass_quality"),
            tb("glass_chroma", "glassChroma", "glass_chroma"),
            tn("glass_shadow", 0, 100, "glassShadow", "glass_shadow"),
            tc("panel_tint", "panelTint", "panel_tint"),
            tn("panel_tint_alpha", 0, 30, "panelTintAlpha", "panel_tint_alpha"),
            tn("flow_peak", 0, 150, "flowPeak", "flow_peak"),
            tn("gyro_strength", 0, 150, "gyroStrength", "gyro_strength"),
            tn("press_dim", 50, 100, "pressDim", "press_dim"),
            ts("anim_easing", 12, A_EASING, "animEasing", "anim_easing"),
            tn("vignette_radius", 60, 160, "vignetteRadius", "vignette_radius"),
            tn("noise_scale", 1, 4, "noiseScale", "noise_scale"),
            tn("image_max_px", 1280, 2560, "imageMaxPx", "image_max_px"),
            tn("snow_density", 0, 200, "snowDensity", "snow_density"),
            tn("snow_wind", 0, 100, "snowWind", "snow_wind"),
            tn("snow_bloom", 0, 150, "snowBloom", "snow_bloom"),
            tn("snow_physics", 0, 200, "snowPhysics", "snow_physics"),
            tb("snow_pile", "snowPile", "snow_pile"),
            tb("snow_gust", "snowGust", "snow_gust"),
            tn("snow_eave", 0, 200, "snowEave", "snow_eave"),
            tn("snow_sparkle", 0, 200, "snowSparkle", "snow_sparkle"),
            tn("snow_melt", 0, 200, "snowMelt", "snow_melt"),
            tn("snow_pile_alpha", 60, 100, "snowPileAlpha", "snow_pile_alpha"),
            tb("snow_cover_cards", "snowCoverCards", "snow_cover_cards"),
            tn("card_min_height", 88, 160, "cardMinHeight", "card_min_height"),
            tn("card_press", 0, 20, "cardPress", "card_press"),
            tn("divider_inset", 0, 96, "dividerInset", "divider_inset"),
            tn("card_sub_lines", 1, 2, "cardSubLines", "card_sub_lines"),
            tn("card_arrow_size", 8, 16, "cardArrowSize", "card_arrow_size"),
            tn("card_arrow_alpha", 20, 60, "cardArrowAlpha", "card_arrow_alpha"),
            tn("badge_scale", 80, 130, "badgeScale", "badge_scale"),
            ts("nav_indicator", 12, A_NAV_INDICATOR, "navIndicator", "nav_indicator"),
            tn("nav_dim", 30, 100, "navDim", "nav_dim"),
            tb("nav_hairline", "navHairline", "nav_hairline"),
            tn("nav_glass_blur", 0, 16, "navGlassBlur", "nav_glass_blur"),
            tn("nav_glass_lens", 0, 48, "navGlassLens", "nav_glass_lens"),
            ts("topbar_actions", 12, A_TOPBAR_ACTIONS, "topbarActions", "topbar_actions"),
            tn("topbar_bg_alpha", 40, 100, "topbarBgAlpha", "topbar_bg_alpha"),
            tb("search_icon", "searchIcon", "search_icon"),
            ts("search_hint", 24, null, "searchHint", "search_hint"),
            ts("content_width", 8, A_CONTENT_WIDTH, "contentWidth", "content_width"),
            tn("list_top_gap", 0, 32, "listTopGap", "list_top_gap"),
            tn("bg_zoom", 100, 150, "bgZoom", "bg_zoom", "backgroundZoom"),
            tb("anim_transition", "animTransition", "anim_transition"),
            tn("anim_transition_ms", 200, 600, "animTransitionMs", "anim_transition_ms"),
            tn("roll_threshold", 200, 800, "rollThreshold", "roll_threshold"),
            tn("roll_distance", 8, 40, "rollDistance", "roll_distance"),
            tn("roll_scale", 0, 60, "rollScale", "roll_scale"),
            tn("scroll_parallax", 0, 100, "scrollParallax", "scroll_parallax"),
            tb("press_highlight", "pressHighlight", "press_highlight"),
            tn("enter_overshoot", 0, 100, "enterOvershoot", "enter_overshoot"),
            tn("ambient_fps", 30, 60, "ambientFps", "ambient_fps"),
            tb("category_float", "categoryFloat", "category_float"),
            tn("enter_row_stagger", 0, 80, "enterRowStagger", "enter_row_stagger"),
    };

    /**
     * 令牌表导出（自动生成文档字段表与调试面板用）：每个令牌的键、类型、可接受的 JSON 字段、范围/枚举。
     */
    public static JSONArray tokenTableJson() {
        JSONArray arr = new JSONArray();
        for (Tok t : TOKEN_TABLE) {
            try {
                JSONObject o = new JSONObject();
                o.put("key", t.key);
                o.put("kind", t.kind);
                JSONArray src = new JSONArray();
                for (String x : t.src) src.put(x);
                o.put("sources", src);
                if ("num".equals(t.kind)) {
                    o.put("min", t.min);
                    o.put("max", t.max);
                }
                if (t.allowed != null) {
                    JSONArray a = new JSONArray();
                    for (String x : t.allowed) a.put(x);
                    o.put("allowed", a);
                }
                if (t.maxLen > 0) o.put("maxLen", t.maxLen);
                arr.put(o);
            } catch (Throwable ignored) {
            }
        }
        return arr;
    }

    /** 令牌表 Markdown 字段表（文档自动生成用）。 */
    public static String tokenTableMarkdown() {
        StringBuilder sb = new StringBuilder();
        sb.append("| 令牌键 | JSON 字段 | 类型 | 范围 / 枚举 |\n|---|---|---|---|\n");
        for (Tok t : TOKEN_TABLE) {
            sb.append("| `").append(t.key).append("` | `").append(t.src[0]).append("` | ").append(t.kind).append(" | ");
            if ("num".equals(t.kind)) {
                sb.append(t.min).append("–").append(t.max);
            } else if (t.allowed != null) {
                for (int i = 0; i < t.allowed.length; i++) {
                    if (i > 0) sb.append(" / ");
                    sb.append(t.allowed[i]);
                }
            } else if (t.maxLen > 0) {
                sb.append("≤").append(t.maxLen).append(" 字");
            } else {
                sb.append("—");
            }
            sb.append(" |\n");
        }
        return sb.toString();
    }

    private static void applyTokenTable(JSONObject o, java.util.Map<String, String> m) {
        for (Tok t : TOKEN_TABLE) {
            String hit = null;
            for (String src : t.src) {
                if (o.has(src) && !o.isNull(src)) {
                    hit = src;
                    break;
                }
            }
            if (hit == null) continue;
            try {
                switch (t.kind) {
                    case "color": {
                        String v = o.optString(hit, "").trim();
                        if (v.startsWith("#") && (v.length() == 7 || v.length() == 9)) m.put(t.key, v);
                        break;
                    }
                    case "num": {
                        double d = o.optDouble(hit, Double.NaN);
                        if (Double.isNaN(d)) {
                            String sv = o.optString(hit, "").trim();
                            if (!sv.isEmpty()) d = Double.parseDouble(sv);
                        }
                        if (Double.isNaN(d)) break;
                        int v = (int) Math.round(d);
                        m.put(t.key, String.valueOf(Math.max(t.min, Math.min(t.max, v))));
                        break;
                    }
                    case "bool": {
                        Object v = o.opt(hit);
                        boolean bv;
                        if (v instanceof Boolean) {
                            bv = (Boolean) v;
                        } else if (v instanceof Number) {
                            bv = ((Number) v).intValue() != 0;
                        } else {
                            String sv = String.valueOf(v).trim().toLowerCase(java.util.Locale.ROOT);
                            bv = !("0".equals(sv) || "false".equals(sv) || "off".equals(sv) || "no".equals(sv));
                        }
                        m.put(t.key, bv ? "1" : "0");
                        break;
                    }
                    case "str": {
                        String v = o.optString(hit, "").trim();
                        if (v.isEmpty()) break;
                        if (t.allowed != null) {
                            for (String a : t.allowed) {
                                if (a.equalsIgnoreCase(v)) {
                                    m.put(t.key, a);
                                    break;
                                }
                            }
                        } else {
                            if (t.maxLen > 0 && v.length() > t.maxLen) v = v.substring(0, t.maxLen);
                            m.put(t.key, v);
                        }
                        break;
                    }
                    case "csv": {
                        Object v = o.opt(hit);
                        String csv = v instanceof JSONArray ? joinArray((JSONArray) v) : String.valueOf(v);
                        if (csv != null && !csv.trim().isEmpty()) {
                            String s = csv.trim();
                            if (s.length() > 200) s = s.substring(0, 200);
                            m.put(t.key, s);
                        }
                        break;
                    }
                    default:
                        break;
                }
            } catch (Throwable ignored) {
            }
        }
    }

    /** 主题支持 light / dark 两个子对象：按当前深浅取一份合并后的对象（顶层字段作默认）。 */
    private static JSONObject effectiveThemeJson(JSONObject raw, boolean dark) {
        JSONObject sub = raw.optJSONObject(dark ? "dark" : "light");
        if (sub == null) return raw;
        JSONObject out = new JSONObject();
        try {
            java.util.Iterator<String> it = raw.keys();
            while (it.hasNext()) {
                String k = it.next();
                if ("light".equals(k) || "dark".equals(k)) continue;
                out.put(k, raw.opt(k));
            }
            it = sub.keys();
            while (it.hasNext()) {
                String k = it.next();
                Object v = sub.opt(k);
                if (v != null && !"".equals(String.valueOf(v))) out.put(k, v);
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    /** 执行主题里的 script（AFF.themeTokens()）并把结果覆盖到 o；停用/下架时运行时自动拒绝。 */
    private static void applyThemeScript(Context c, PluginPackage p, JSONObject o) {
        String script = o.optString("script", "").trim();
        if (script.isEmpty()) return;
        try {
            JSONObject dyn = PluginScript.get(c, p).evalThemeTokens(p, script);
            if (dyn == null) return;
            java.util.Iterator<String> it = dyn.keys();
            while (it.hasNext()) {
                String k = it.next();
                if ("__error".equals(k)) continue;
                Object v = dyn.opt(k);
                if (v != null && !"".equals(String.valueOf(v))) o.put(k, v);
            }
        } catch (Throwable ignored) {
        }
    }

    private static String crc32Hex(byte[] b) {
        try {
            java.util.zip.CRC32 crc = new java.util.zip.CRC32();
            crc.update(b);
            return Long.toHexString(crc.getValue());
        } catch (Throwable t) {
            return String.valueOf(b == null ? 0 : b.length);
        }
    }

    /**
     * 当前选中主题包对宿主全局令牌的覆盖表（键名与 MwTheme.toMap 一致）。
     * MwSkin.resolve 在合并用户主题与云控后调用它，使主题包全局生效（不只插件页）。
     *
     * <p>缓存键包含：文件内容 CRC32、当前深浅色、插件启用状态 —— 以前只有 mtime+length，
     * 同长度改写/切深浅/停用后再启用都可能命中旧缓存；同时这里也会执行主题 script。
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
            if (p == null || p.manifest == null || !mgr.enabled(p)) {
                overlayKey = "";
                overlayCache = null;
                return null;
            }
            File f = new File(mgr.pluginDir(p), PluginManifest.cleanRel(parts[1]));
            if (!f.isFile()) {
                overlayKey = "";
                overlayCache = null;
                return null;
            }
            String fsig = f.lastModified() + ":" + f.length();
            String hash;
            byte[] b = null;
            if (fsig.equals(hashFileSig) && !hashValue.isEmpty()) {
                hash = hashValue;
            } else {
                b = PluginInstaller.readEntry(new FileInputStream(f), 512 * 1024);
                if (b == null) return null;
                hash = crc32Hex(b);
                hashFileSig = fsig;
                hashValue = hash;
            }
            boolean dark = !com.mineways.ui.skin.MwSkin.isLightRaw(c);
            String key = sel + "@" + hash + "|" + (dark ? "d" : "l") + "|" + (mgr.enabled(p) ? "1" : "0");
            if (key.equals(overlayKey) && overlayCache != null) return overlayCache;
            if (b == null) {
                b = PluginInstaller.readEntry(new FileInputStream(f), 512 * 1024);
                if (b == null) return null;
            }

            JSONObject raw = new JSONObject(new String(b, "UTF-8"));
            JSONObject o = effectiveThemeJson(raw, dark);
            applyThemeScript(c, p, o);

            java.util.Map<String, String> m = new java.util.LinkedHashMap<>();
            applyTokenTable(o, m);

            // glassStrength 0..1：同时决定玻璃开关与模糊/折射强度（兼容旧写法）
            if (o.has("glassStrength")) {
                double g = o.optDouble("glassStrength", 0.6);
                if (Double.isNaN(g)) g = 0.6;
                g = Math.max(0, Math.min(1, g));
                m.put("glass", g > 0 ? "1" : "0");
                if (!o.has("blur")) m.put("blur", String.valueOf((int) Math.round(g * 16)));
                if (!o.has("refract")) m.put("refract", String.valueOf((int) Math.round(g * 32)));
            }
            // fontSize 像素值 → font_scale 百分比（兼容旧写法；fontScale 优先）
            if (!m.containsKey("font_scale") && o.has("fontSize")) {
                double fs = o.optDouble("fontSize", 14);
                int scale = fs >= 8 && fs <= 24
                        ? (int) Math.round(fs * 100.0 / 14.0) : (int) Math.round(fs);
                m.put("font_scale", String.valueOf(Math.max(85, Math.min(115, scale))));
            }
            // tabAccents 数组写法（兼容旧写法）
            JSONArray ta = o.optJSONArray("tabAccents");
            if (ta != null) {
                for (int i = 0; i < 4 && i < ta.length(); i++) {
                    String v = ta.optString(i, "").trim();
                    if (v.startsWith("#")) m.put("tab_accent" + i, v);
                }
            }
            // 外部背景图：URL 或插件包内相对路径；由 prepareBackground 在选主题时缓存到 skin/background/
            String bgSrc = o.optString("backgroundImage",
                    o.optString("bgImage", o.optString("image", ""))).trim();
            if (!bgSrc.isEmpty()) {
                String bgName = backgroundFileName(p, bgSrc);
                File bgFile = new File(new File(c.getFilesDir(), "skin/background"), bgName);
                if (bgFile.isFile() && bgFile.length() > 0) {
                    m.put("bg_image", bgName);
                    if (!o.has("bgMode") && !o.has("bg_mode")) m.put("bg_mode", "image");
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
