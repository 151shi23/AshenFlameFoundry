package com.mineways.plugin;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 原生界面全开放改写：任意页面、任意控件、任意图片。
 *
 * <p>插件（含主题包）在 manifest 里写 {@code contributes.ui}，宿主在页面 resume 时
 * 自动套用 —— 不需要页面自己配合，也不需要插件写一行 Java。</p>
 *
 * <pre>
 * "contributes": {
 *   "ui": [
 *     // 1) 按控件 tag 改（页面内部打了 slot:xxx）
 *     { "page": "*", "find": { "tag": "slot:title" },
 *       "set": { "text": "我的播放器", "textColor": "#FF3366" } },
 *
 *     // 2) 按现有文字找（不用页面打点）
 *     { "page": "*", "find": { "text": "本地播放" },
 *       "set": { "text": "由主题接管", "textSize": 18 } },
 *
 *     // 3) 换图片 / 悬浮贴图（插件目录内的 PNG）
 *     { "page": "*", "find": { "text": "真实世界生成" },
 *       "icon": "images/real.png" },
 *     { "page": "MainActivity",
 *       "image": { "src": "images/banner.png", "x": 16, "y": 120, "w": 320, "h": 90 } },
 *
 *     // 4) 功能图标按条目名替换
 *     { "page": "*", "icons": { "真实世界生成": "images/icon_real.png" } }
 *   ]
 * }
 * </pre>
 *
 * <p><b>find 支持的定位方式</b>（写一个即可）：{@code tag}（前缀匹配）、{@code text}
 * （包含匹配）、{@code id}（资源名）、{@code cls}（类名包含）。</p>
 *
 * <p><b>set 支持</b>：text / textColor / bgColor / visible / enabled / alpha /
 * textSize / padding / width / height / corner / tint / rotation / scale / elevation。</p>
 *
 * <p><b>云控边界</b>：本类只读已启用插件。插件被停用或被云端下架时，规则立刻失效、
 * 界面回到原生样子 —— 插件可以自己选择不去读云控参数，但改不了「停用即失效」这条。</p>
 */
public final class PluginUi {

    /** 页面别名：旧文档里用的短名 → Activity 简单类名。 */
    private static final Map<String, String> ALIAS = new HashMap<>();

    static {
        ALIAS.put("local-player", "LocalPlayerActivity");
        ALIAS.put("music", "MusicActivity");
        ALIAS.put("plaza", "PlazaActivity");
        ALIAS.put("plugin-center", "PluginCenterActivity");
        ALIAS.put("main", "MainActivity");
        ALIAS.put("export", "ExportActivity");
        ALIAS.put("fourd", "FourDGenActivity");
        ALIAS.put("opencut", "OpenCutActivity");
        ALIAS.put("brand-scrub", "BrandScrubActivity");
    }

    private PluginUi() {
    }

    // ---------------------------------------------------------------- 对外入口

    /**
     * 页面回到前台时自动套用：Activity 的整棵 View 树 + 需要悬浮的图片。
     * 挂一次即可对所有页面生效，页面本身不需要写任何代码。
     */
    public static void applyToActivity(Activity a) {
        if (a == null) {
            return;
        }
        try {
            if (!PluginManager.systemOn()) {
                PluginOverlay.removeFrom(a);
                return;
            }
            View decor = a.getWindow().getDecorView();
            String cls = a.getClass().getSimpleName();
            List<JSONObject> rs = rules(a);
            // 先清掉上一轮的悬浮图，避免每次 resume 叠一层
            PluginOverlay.removeFrom(a);
            boolean any = false;
            for (JSONObject r : rs) {
                if (!pageMatch(r.optString("page", ""), cls, a)) {
                    continue;
                }
                any = true;
                applyFind(decor, r);
                applyImage(a, r);
            }
            if (!any) {
                PluginOverlay.removeFrom(a);
            }
            // 弹层（Dialog / PopupWindow）有独立 Window，不在 Activity 的 decorView 树里：
            // 立刻扫一次 + 延迟扫一次（刚弹出的对话框可能还没 attach）
            applyToAllDialogs(a);
            try {
                decor.postDelayed(() -> applyToAllDialogs(a), 300);
            } catch (Throwable ignored) {
            }
        } catch (Throwable ignored) {
        }
    }

    /** 手动套用某个页面（给希望精确控制时机的页面用）。 */
    public static void apply(Context c, String page, View root) {
        if (c == null || root == null) {
            return;
        }
        try {
            if (!PluginManager.systemOn()) {
                return;
            }
            String cls = aliasToClass(page);
            for (JSONObject r : rules(c)) {
                if (!pageMatch(r.optString("page", ""), cls, c)) {
                    continue;
                }
                applyFind(root, r);
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * 旧接口：{@code {slot: {props}}}。给 Compose 页读文案用（Compose 里没有 View 可遍历）。
     * 只认带 {@code slot} 的旧写法，新写法请用 {@link #applyToActivity}。
     */
    public static JSONObject overrides(Context c, String page) {
        JSONObject out = new JSONObject();
        if (c == null) {
            return out;
        }
        try {
            if (!PluginManager.systemOn()) {
                return out;
            }
            String cls = aliasToClass(page);
            for (JSONObject r : rules(c)) {
                if (!pageMatch(r.optString("page", ""), cls, c)) {
                    continue;
                }
                String slot = r.optString("slot", "").trim();
                if (slot.isEmpty() || out.has(slot)) {
                    continue;
                }
                out.put(slot, new JSONObject(r.toString()));
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    /**
     * 文案覆盖：Compose 页面没有 View 树可遍历，只能由页面在渲染前主动问一次。
     *
     * <p>按 <code>{"find":{"text":"原文"},"set":{"text":"新文案"}}</code> 做<b>精确匹配</b>，
     * 命中就换掉。主题包靠它改底部页签名、首页大标题、卡片标题。</p>
     */
    public static String text(Context c, String original) {
        if (c == null || original == null || original.isEmpty()) {
            return original;
        }
        // 统一走 MwStrings：exact / contains / regex、scope.page、{0}/{n} 占位、冲突报告
        return MwStrings.t(c, null, null, original);
    }

    /** 指定页面的文案覆盖（Compose 页 / View 页共用同一语义）。 */
    public static String text(Context c, String page, String original) {
        if (c == null || original == null || original.isEmpty()) {
            return original;
        }
        return MwStrings.t(c, page, null, original);
    }

    /** 取单个字符串属性（Compose 页用）。 */
    public static String str(JSONObject ui, String slot, String key, String def) {
        if (ui == null) {
            return def;
        }
        JSONObject r = ui.optJSONObject(slot);
        if (r == null) {
            return def;
        }
        String v = r.optString(key, "");
        return v.isEmpty() ? def : v;
    }

    /** 取单个布尔属性。 */
    public static boolean bool(JSONObject ui, String slot, String key, boolean def) {
        if (ui == null) {
            return def;
        }
        JSONObject r = ui.optJSONObject(slot);
        return r == null ? def : r.optBoolean(key, def);
    }

    /**
     * 功能图标：条目标题 → 插件提供的图片。
     *
     * <p>插件写 {@code {"icons": {"真实世界生成": "images/icon_real.png"}}} 就能把列表里
     * 那一项的图标换掉，不用管图标原本是哪个 drawable。</p>
     */
    /**
     * 功能图标文件路径：条目标题 → 插件提供的图片绝对路径，没有返回 null。
     *
     * <p>返回路径而不是 Drawable，是因为新版首页是 Compose 列表 —— 那边只能吃 Bitmap/ImageBitmap，
     * 拿不到资源 id，给路径最省事。</p>
     */
    public static String iconPath(Context c, String title) {
        if (c == null || TextUtils.isEmpty(title)) {
            return null;
        }
        try {
            if (!PluginManager.systemOn()) {
                return null;
            }
            // SVG / 包内图片 / 外部 URL / 主题包 icons：统一由 PluginIcons 解析并落成 PNG 路径
            String png = PluginIcons.pngPathFor(c, title);
            if (png != null && !png.isEmpty()) {
                return png;
            }
            PluginManager mgr = PluginManager.get(c);
            for (PluginPackage p : mgr.enabledList()) {
                if (p == null || p.manifest == null || p.manifest.contributes == null) {
                    continue;
                }
                JSONObject icons = p.manifest.contributes.optJSONObject("icons");
                if (icons == null) {
                    continue;
                }
                String rel = icons.optString(title, "");
                if (rel.isEmpty()) {
                    continue;
                }
                File f = new File(mgr.pluginDir(p), rel);
                if (f.exists() && f.isFile()) {
                    return f.getAbsolutePath();
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    /** 条目图标：有插件图就用插件的，没有就返回 null（调用方保持原图标）。 */
    public static Drawable drawableFor(Context c, String title) {
        if (c == null || TextUtils.isEmpty(title)) {
            return null;
        }
        Drawable cached = IconCache.get(title);
        if (cached != null) {
            return cached;
        }
        try {
            if (!PluginManager.systemOn()) {
                return null;
            }
            // 先走 PluginIcons（SVG / 包内图片 / 外部 URL / 主题包 icons）
            android.graphics.Bitmap pb = PluginIcons.bitmapFor(c, title);
            if (pb != null) {
                Drawable d = new BitmapDrawable(c.getResources(), pb);
                IconCache.put(title, d);
                return d;
            }
            PluginManager mgr = PluginManager.get(c);
            for (PluginPackage p : mgr.enabledList()) {
                if (p == null || p.manifest == null || p.manifest.contributes == null) {
                    continue;
                }
                JSONObject icons = p.manifest.contributes.optJSONObject("icons");
                if (icons == null) {
                    continue;
                }
                String rel = icons.optString(title, "");
                if (rel.isEmpty()) {
                    continue;
                }
                Bitmap bmp = bitmap(c, p, rel);
                if (bmp != null) {
                    BitmapDrawable d = new BitmapDrawable(c.getResources(), bmp);
                    IconCache.put(title, d);
                    return d;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    // ---------------------------------------------------------------- 组件样式钩子（Compose / 弹层）

    /**
     * 可被样式钩子控制的组件槽位（文档与调试面板用）。
     *
     * <p>主题包 JSON 或插件 manifest 的 {@code styles} 里按槽位写覆盖参数：</p>
     * <pre>
     * "styles": {
     *   "home.card":   { "radius": 22, "fill": "#FFFFFF", "alpha": 86, "border": 1, "gap": 10,
     *                    "rowHeight": 58, "showArrow": false, "showSub": true, "showDividers": false },
     *   "home.topbar": { "height": 52, "titleSize": 18, "align": "center", "actions": "both" },
     *   "home.search": { "height": 44, "style": "round", "hint": "搜索", "showIcon": true },
     *   "nav.bar":     { "height": 64, "iconSize": 22, "labelSize": 100, "labels": "labels" },
     *   "dialog":      { "radius": 20, "bg": "#FFFFFF", "alpha": 96, "width": 320 },
     *   "button":      { "radius": 16, "height": 44, "textSize": 14 },
     *   "sectionBar":  { "style": "dot" },
     *   "empty":       { "title": "什么都没有" },
     *   "badge":       { "scale": 100 }
     * }
     * </pre>
     * <p>每个槽位还支持受控子键：{@code remove: true}（隐藏该组件）、{@code replace: {…}}（换文案/标题）、
     * {@code add: [{ "text": "徽标" }]}（在组件固定位置追加一个文本徽标）。</p>
     */
    public static final String[] STYLE_SLOTS = {
            "home.card", "home.topbar", "home.search", "nav.bar", "dialog",
            "button", "sectionBar", "empty", "badge"
    };

    private static volatile String styleKey = "";
    private static volatile Map<String, JSONObject> styleCache;

    /**
     * 合并后的组件样式表：先按插件顺序合并各插件 {@code contributes.styles}，
     * 再叠加当前主题包 JSON 的 {@code styles}（主题优先；light/dark 子对象里的 styles 也合并）。
     * 停用插件或云控关闭后立即失效（缓存键含启用状态）。
     */
    public static synchronized Map<String, JSONObject> styles(Context c) {
        Map<String, JSONObject> empty = new java.util.LinkedHashMap<>();
        if (c == null) return empty;
        try {
            if (!PluginManager.systemOn()) {
                styleKey = "";
                styleCache = null;
                return empty;
            }
            String sig = styleSignature(c);
            if (sig.equals(styleKey) && styleCache != null) return styleCache;
            Map<String, JSONObject> out = new java.util.LinkedHashMap<>();
            PluginManager mgr = PluginManager.get(c);
            for (PluginPackage p : mgr.enabledList()) {
                if (p == null || p.manifest == null || p.manifest.contributes == null) continue;
                mergeStyles(out, p.manifest.contributes.optJSONObject("styles"));
            }
            JSONObject cur = PluginThemes.currentJson(c);
            if (cur != null) {
                mergeStyles(out, cur.optJSONObject("styles"));
                try {
                    boolean dark = !com.mineways.ui.skin.MwSkin.isLightRaw(c);
                    JSONObject sub = cur.optJSONObject(dark ? "dark" : "light");
                    if (sub != null) mergeStyles(out, sub.optJSONObject("styles"));
                } catch (Throwable ignored) {
                }
            }
            styleKey = sig;
            styleCache = out;
            return out;
        } catch (Throwable t) {
            return empty;
        }
    }

    /**
     * 是否有已启用插件要求隐藏宿主背景水印（Stage 5：manifest {@code hideWatermark: true} 或
     * {@code contributes.hideWatermark: true}）。停用插件 / 云控关闭插件系统后立即失效。
     */
    public static boolean hideWatermark(Context c) {
        if (c == null) return false;
        try {
            if (!PluginManager.systemOn()) return false;
            for (PluginPackage p : PluginManager.get(c).enabledList()) {
                if (p != null && p.manifest != null && p.manifest.hideWatermark) return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    /** 清样式缓存（主题切换 / 插件启停 / 调试面板刷新）。 */
    public static void invalidateStyles() {
        styleKey = "";
        styleCache = null;
    }

    private static String styleSignature(Context c) {
        StringBuilder sb = new StringBuilder();
        try {
            PluginManager mgr = PluginManager.get(c);
            for (PluginPackage p : mgr.enabledList()) {
                if (p == null || p.manifest == null) continue;
                sb.append(p.id).append('@').append(p.manifest.version).append(';');
            }
            String sel = c.getSharedPreferences("aff_plugins", Context.MODE_PRIVATE)
                    .getString("theme_selected", "");
            sb.append('|').append(sel == null ? "" : sel);
            if (sel != null && !sel.isEmpty()) {
                String[] parts = sel.split("\\|", 2);
                if (parts.length == 2) {
                    PluginPackage p = mgr.find(parts[0]);
                    if (p != null) {
                        File f = new File(mgr.pluginDir(p), PluginManifest.cleanRel(parts[1]));
                        sb.append('@').append(f.lastModified()).append(':').append(f.length());
                    }
                }
            }
            sb.append('|').append(com.mineways.ui.skin.MwSkin.isLightRaw(c) ? "l" : "d");
        } catch (Throwable ignored) {
        }
        return sb.toString();
    }

    private static void mergeStyles(Map<String, JSONObject> out, JSONObject src) {
        if (src == null) return;
        try {
            java.util.Iterator<String> it = src.keys();
            while (it.hasNext()) {
                String slot = it.next();
                JSONObject val = src.optJSONObject(slot);
                if (val == null) continue;
                JSONObject base = out.get(slot);
                JSONObject merged = new JSONObject();
                if (base != null) {
                    java.util.Iterator<String> bi = base.keys();
                    while (bi.hasNext()) {
                        String k = bi.next();
                        merged.put(k, base.opt(k));
                    }
                }
                java.util.Iterator<String> vi = val.keys();
                while (vi.hasNext()) {
                    String k = vi.next();
                    Object v = val.opt(k);
                    if (v != null) merged.put(k, v);
                }
                out.put(slot, merged);
            }
        } catch (Throwable ignored) {
        }
    }

    /** 取某槽位的样式对象（没有返回 null；返回的是缓存对象，调用方只读）。 */
    public static JSONObject style(Context c, String slot) {
        if (slot == null || slot.isEmpty()) return null;
        Map<String, JSONObject> all = styles(c);
        JSONObject o = all.get(slot);
        if (o == null) return null;
        // remove=true 视为整槽位隐藏，调用方用 styleBool(...,"remove",false) 判断
        return o;
    }

    /** 某槽位样式表的不可变快照（Compose CompositionLocal 用）。 */
    public static Map<String, JSONObject> composeStyles(Context c) {
        return new java.util.LinkedHashMap<>(styles(c));
    }

    public static int styleInt(Context c, String slot, String key, int def) {
        JSONObject o = style(c, slot);
        if (o == null || !o.has(key)) return def;
        try {
            double d = o.optDouble(key, Double.NaN);
            if (Double.isNaN(d)) {
                String s = o.optString(key, "").trim();
                if (s.isEmpty()) return def;
                d = Double.parseDouble(s);
            }
            return (int) Math.round(d);
        } catch (Throwable t) {
            return def;
        }
    }

    public static float styleFloat(Context c, String slot, String key, float def) {
        JSONObject o = style(c, slot);
        if (o == null || !o.has(key)) return def;
        try {
            return (float) o.optDouble(key, def);
        } catch (Throwable t) {
            return def;
        }
    }

    public static boolean styleBool(Context c, String slot, String key, boolean def) {
        JSONObject o = style(c, slot);
        if (o == null || !o.has(key)) return def;
        Object v = o.opt(key);
        if (v instanceof Boolean) return (Boolean) v;
        if (v instanceof Number) return ((Number) v).intValue() != 0;
        String s = String.valueOf(v).trim().toLowerCase(java.util.Locale.ROOT);
        return !("0".equals(s) || "false".equals(s) || "off".equals(s) || "no".equals(s));
    }

    public static String styleStr(Context c, String slot, String key, String def) {
        JSONObject o = style(c, slot);
        if (o == null || !o.has(key)) return def;
        String v = o.optString(key, "");
        return v.isEmpty() ? def : v;
    }

    /** 颜色：支持 #RRGGBB / #AARRGGBB；解析失败返回 def。 */
    public static int styleColor(Context c, String slot, String key, int def) {
        JSONObject o = style(c, slot);
        if (o == null || !o.has(key)) return def;
        try {
            String v = o.optString(key, "").trim();
            if (v.startsWith("#") && (v.length() == 7 || v.length() == 9)) {
                return Color.parseColor(v);
            }
        } catch (Throwable ignored) {
        }
        return def;
    }

    /** add 子键的文本列表（受控：只取 text 字段）。 */
    public static List<String> styleTexts(Context c, String slot) {
        List<String> out = new ArrayList<>();
        JSONObject o = style(c, slot);
        if (o == null) return out;
        try {
            Object add = o.opt("add");
            if (add instanceof JSONObject) {
                String t = ((JSONObject) add).optString("text", "").trim();
                if (!t.isEmpty()) out.add(t);
            } else if (add instanceof JSONArray) {
                JSONArray arr = (JSONArray) add;
                for (int i = 0; i < arr.length() && out.size() < 3; i++) {
                    Object it = arr.opt(i);
                    if (it instanceof JSONObject) {
                        String t = ((JSONObject) it).optString("text", "").trim();
                        if (!t.isEmpty()) out.add(t);
                    } else if (it != null) {
                        String t = String.valueOf(it).trim();
                        if (!t.isEmpty()) out.add(t);
                    }
                }
            } else if (add != null) {
                String t = String.valueOf(add).trim();
                if (!t.isEmpty()) out.add(t);
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    /** replace 子键的文本（受控：只认 text / title）。 */
    public static String styleReplaceText(Context c, String slot, String key, String def) {
        JSONObject o = style(c, slot);
        if (o == null) return def;
        try {
            JSONObject rep = o.optJSONObject("replace");
            if (rep == null) return def;
            String v = rep.optString(key, "");
            if (v.isEmpty()) v = rep.optString("text", "");
            return v.isEmpty() ? def : v;
        } catch (Throwable ignored) {
            return def;
        }
    }

    // ---------------------------------------------------------------- 弹层覆盖（Dialog / Popup / Window）

    /**
     * 对任意 Window（Dialog、PopupWindow、自定义浮层）套用 ui 规则。
     *
     * @param w        目标 Window
     * @param page     Activity 简单类名或别名；null = 只按 dialog / * 规则匹配
     * @param isDialog 是否按弹层规则（page="dialog"）匹配
     */
    public static void applyToWindow(android.view.Window w, String page, boolean isDialog) {
        if (w == null) return;
        try {
            if (!PluginManager.systemOn()) return;
            View decor = w.getDecorView();
            if (decor == null) return;
            Context c = decor.getContext();
            String cls = page == null ? "" : aliasToClass(page);
            for (JSONObject r : rules(c)) {
                if (!pageMatch(r.optString("page", ""), cls, c, isDialog)) continue;
                applyFind(decor, r);
            }
        } catch (Throwable ignored) {
        }
    }

    /** 对一个 Dialog 套用 ui 规则（page 同时匹配宿主 Activity 类名与 "dialog"）。 */
    public static void applyToDialog(android.app.Dialog d) {
        if (d == null) return;
        try {
            android.view.Window w = d.getWindow();
            if (w == null) return;
            String host = "";
            Context ctx = w.getContext();
            while (ctx instanceof android.content.ContextWrapper && !(ctx instanceof Activity)) {
                ctx = ((android.content.ContextWrapper) ctx).getBaseContext();
            }
            if (ctx instanceof Activity) {
                host = ctx.getClass().getSimpleName();
            }
            applyToWindow(w, host, true);
        } catch (Throwable ignored) {
        }
    }

    /**
     * 对所有正在显示的弹层套用 ui 规则。
     *
     * <p>AlertDialog / Dialog 有独立的 Window，不在 Activity 的 decorView 树里，
     * {@link #applyToActivity(Activity)} 遍历不到；项目里 100+ 处弹窗各建各的，
     * 不可能逐处改。这里通过 WindowManagerGlobal 的根视图表找到非 Activity 根视图
     * （Dialog / PopupWindow 的 DecorView），统一套用同一套规则。反射失败时静默跳过，
     * 不影响任何业务；需要精确控制时仍可显式调用 {@link #applyToDialog(android.app.Dialog)}。</p>
     */
    public static void applyToAllDialogs(Context c) {
        if (c == null) return;
        try {
            if (!PluginManager.systemOn()) return;
            Class<?> wmg = Class.forName("android.view.WindowManagerGlobal");
            Object inst = wmg.getMethod("getInstance").invoke(null);
            java.lang.reflect.Field f = wmg.getDeclaredField("mViews");
            f.setAccessible(true);
            Object raw = f.get(inst);
            if (!(raw instanceof java.util.List)) return;
            java.util.List<?> views;
            synchronized (raw) {
                views = new ArrayList<>((java.util.List<?>) raw);
            }
            for (Object o : views) {
                if (!(o instanceof View)) continue;
                View root = (View) o;
                if (root.getContext() instanceof Activity) continue; // Activity 自己的 decorView 已由 applyToActivity 处理
                if (!root.isAttachedToWindow()) continue;
                // 弹层宿主 Activity 的类名（Dialog 的 context 是包着 Activity 的 ContextThemeWrapper）
                String host = "";
                try {
                    Context rc = root.getContext();
                    while (rc instanceof android.content.ContextWrapper && !(rc instanceof Activity)) {
                        rc = ((android.content.ContextWrapper) rc).getBaseContext();
                    }
                    if (rc instanceof Activity) host = rc.getClass().getSimpleName();
                } catch (Throwable ignored) {
                }
                for (JSONObject r : rules(c)) {
                    if (!pageMatch(r.optString("page", ""), host, c, true)) continue;
                    applyFind(root, r);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- 规则收集

    /** 所有已启用插件声明的 ui 规则，按插件顺序打平。 */
    private static List<JSONObject> rules(Context c) {
        List<JSONObject> out = new ArrayList<>();
        try {
            PluginManager mgr = PluginManager.get(c);
            for (PluginPackage p : mgr.enabledList()) {
                if (p == null || p.manifest == null || p.manifest.contributes == null) {
                    continue;
                }
                JSONArray arr = p.manifest.contributes.optJSONArray("ui");
                if (arr == null) {
                    continue;
                }
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject r = arr.optJSONObject(i);
                    if (r == null) {
                        continue;
                    }
                    r.put("__plugin", p.id);   // 后面取图片要用
                    out.add(r);
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    // ---------------------------------------------------------------- 匹配与应用

    private static boolean pageMatch(String rulePage, String cls, Context c) {
        return pageMatch(rulePage, cls, c, false);
    }

    private static boolean pageMatch(String rulePage, String cls, Context c, boolean isDialog) {
        if (TextUtils.isEmpty(rulePage) || "*".equals(rulePage)) {
            return true;
        }
        if ("dialog".equalsIgnoreCase(rulePage)) {
            return isDialog;
        }
        if (rulePage.equalsIgnoreCase(cls)) {
            return true;
        }
        String mapped = ALIAS.get(rulePage.toLowerCase());
        return mapped != null && mapped.equalsIgnoreCase(cls);
    }

    private static void applyFind(View root, JSONObject rule) {
        JSONObject find = rule.optJSONObject("find");
        JSONObject set = rule.optJSONObject("set");
        String icon = rule.optString("icon", "");
        if (find == null || find.length() == 0) {
            return;
        }
        // 旧写法兼容：{"slot":"title","text":"..."} → find.tag = slot:title
        walk(root, find, set, icon, rule, 0);
    }

    /** 从匹配控件向上找最近的可改序父容器（跳过 ScrollView 这类单子容器）。 */
    private static ViewGroup movableParent(View v) {
        if (v == null) return null;
        android.view.ViewParent p = v.getParent();
        if (p instanceof ViewGroup) return (ViewGroup) p;
        return null;
    }

    private static void walk(View v, JSONObject find, JSONObject set, String icon,
                             JSONObject rule, int depth) {
        if (depth > 60 || v.getTag(com.mineways.R.id.native_page_holder) != null) {
            return;
        }
        if (matches(v, find)) {
            if (set != null) {
                applySet(v, set);
            }
            if (!icon.isEmpty() && v instanceof ImageView) {
                Context c = v.getContext();
                Drawable d = drawableForPlugin(c, rule.optString("__plugin"), icon);
                if (d != null) {
                    ((ImageView) v).setImageDrawable(d);
                }
            }
            applyAddRule(v, rule.opt("add"), rule.optString("__plugin"));
            // remove：把命中的控件从父容器摘掉
            if (rule.optBoolean("remove", false)) {
                try {
                    ViewGroup p = movableParent(v);
                    if (p != null) p.removeView(v);
                } catch (Throwable ignored) {
                }
                return;
            }
            // replace：用新控件替换命中的控件（字段同 add）
            JSONObject rep = rule.optJSONObject("replace");
            if (rep != null) {
                try {
                    ViewGroup p = movableParent(v);
                    if (p != null) {
                        int idx = p.indexOfChild(v);
                        TextView nv = buildInserted(v.getContext(), rep, rule.optString("__plugin"));
                        if (nv != null) {
                            ViewGroup.LayoutParams lp = v.getLayoutParams();
                            p.removeViewAt(idx);
                            p.addView(nv, idx, lp != null ? lp : new ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                        }
                    }
                } catch (Throwable ignored) {
                }
                return;
            }
            // move：up / down / first / last / before:<text> / after:<text>
            String mv = rule.optString("move", "").trim();
            if (!mv.isEmpty()) {
                try {
                    ViewGroup p = movableParent(v);
                    if (p != null) moveView(p, v, mv);
                } catch (Throwable ignored) {
                }
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                walk(g.getChildAt(i), find, set, icon, rule, depth + 1);
            }
        }
    }

    private static boolean matches(View v, JSONObject find) {
        try {
            String tag = find.optString("tag", "");
            if (!tag.isEmpty()) {
                Object t = v.getTag();
                if (t instanceof String && ((String) t).startsWith(tag)) {
                    return true;
                }
                // 也支持旧写法 slot:xxx 直接匹配 "slot:xxx"
                return t instanceof String && ("slot:" + tag).equals(t);
            }
            String text = find.optString("text", "");
            if (!text.isEmpty()) {
                if (v instanceof TextView) {
                    CharSequence cs = ((TextView) v).getText();
                    if (cs == null) return false;
                    String s = cs.toString();
                    // 与 MwStrings 统一：exact / contains / regex
                    String match = find.optString("match", "exact").toLowerCase(java.util.Locale.ROOT);
                    if ("contains".equals(match)) return s.contains(text);
                    if ("regex".equals(match)) {
                        try {
                            return java.util.regex.Pattern.compile(text).matcher(s).find();
                        } catch (Throwable t) {
                            return false;
                        }
                    }
                    return s.equals(text);
                }
                return false;
            }
            String cls = find.optString("cls", "");
            if (!cls.isEmpty()) {
                return v.getClass().getName().contains(cls);
            }
            String idName = find.optString("id", "");
            if (!idName.isEmpty()) {
                int id = v.getResources().getIdentifier(idName, "id", v.getContext().getPackageName());
                return id != 0 && v.getId() == id;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    /** add 既可以是单个对象，也可以是数组（一次插多个控件）。 */
    private static void applyAddRule(View v, Object add, String pluginId) {
        if (add == null) return;
        if (add instanceof JSONObject) {
            applyAdd(v, (JSONObject) add, pluginId);
            return;
        }
        if (add instanceof JSONArray) {
            JSONArray arr = (JSONArray) add;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null) applyAdd(v, o, pluginId);
            }
        }
    }

    /**
     * 在命中的控件旁边插入一个新控件 —— 让插件能"加按钮 / 加卡片"，不只是改已有控件。
     *
     * <p>支持字段：text / textSize / textColor / bgColor / corner / padding / bold /
     * where（append=加进命中容器末尾｜prepend=容器开头｜before=插在命中控件前面｜after=后面）/
     * click（url:… ｜ service:… ｜ close）。
     * 同一规则重复套用（每次 resume）不会叠出一堆按钮：插入的控件带固定 tag，已存在就跳过。
     */
    private static void applyAdd(View v, JSONObject add, String pluginId) {
        try {
            Context c = v.getContext();
            String tag = "aff_add:" + (pluginId == null ? "" : pluginId) + ":"
                    + Integer.toHexString(add.toString().hashCode());
            ViewGroup parent = null;
            if (v instanceof ViewGroup) {
                parent = (ViewGroup) v;
            } else if (v.getParent() instanceof ViewGroup) {
                parent = (ViewGroup) v.getParent();
            }
            if (parent == null) return;
            if (parent.findViewWithTag(tag) != null || v.findViewWithTag(tag) != null) return;

            TextView tv = new TextView(c);
            tv.setTag(tag);
            tv.setText(add.optString("text", "插件"));
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, (float) add.optDouble("textSize", 13));
            tv.setTextColor(Color.parseColor(add.optString("textColor", "#2F6BFF")));
            if (add.optBoolean("bold", false)) {
                tv.setTypeface(tv.getTypeface(), android.graphics.Typeface.BOLD);
            }
            int p = (int) dp(c, add.optDouble("padding", 10));
            tv.setPadding(p, p, p, p);
            if (add.has("bgColor") || add.has("corner")) {
                GradientDrawable gd = new GradientDrawable();
                gd.setCornerRadius(dp(c, add.optDouble("corner", 0)));
                gd.setColor(add.has("bgColor")
                        ? Color.parseColor(add.optString("bgColor"))
                        : Color.parseColor("#142F6BFF"));
                tv.setBackground(gd);
            }
            if (add.has("click")) {
                bindClick(tv, add.optString("click", ""));
            }
            String where = add.optString("where", "").trim().toLowerCase();
            if (where.isEmpty()) where = (v instanceof ViewGroup) ? "append" : "after";
            if (v instanceof ViewGroup && ("append".equals(where) || "prepend".equals(where))) {
                parent.addView(tv, "prepend".equals(where) ? 0 : -1);
                return;
            }
            int idx = parent.indexOfChild(v);
            if ("before".equals(where) && idx >= 0) {
                parent.addView(tv, idx);
            } else if ("after".equals(where) && idx >= 0) {
                parent.addView(tv, idx + 1);
            } else {
                parent.addView(tv);
            }
        } catch (Throwable ignored) {
        }
    }

    /** 构造一个可插入的新控件（add / replace 共用）。 */
    private static TextView buildInserted(Context c, JSONObject add, String pluginId) {
        try {
            String tag = "aff_add:" + (pluginId == null ? "" : pluginId) + ":"
                    + Integer.toHexString(add.toString().hashCode());
            TextView tv = new TextView(c);
            tv.setTag(tag);
            tv.setText(add.optString("text", "插件"));
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, (float) add.optDouble("textSize", 13));
            tv.setTextColor(Color.parseColor(add.optString("textColor", "#2F6BFF")));
            if (add.optBoolean("bold", false)) {
                tv.setTypeface(tv.getTypeface(), android.graphics.Typeface.BOLD);
            }
            int p = (int) dp(c, add.optDouble("padding", 10));
            tv.setPadding(p, p, p, p);
            if (add.has("bgColor") || add.has("corner")) {
                GradientDrawable gd = new GradientDrawable();
                gd.setCornerRadius(dp(c, add.optDouble("corner", 0)));
                gd.setColor(add.has("bgColor")
                        ? Color.parseColor(add.optString("bgColor"))
                        : Color.parseColor("#142F6BFF"));
                tv.setBackground(gd);
            }
            if (add.has("click")) {
                bindClick(tv, add.optString("click", ""));
            }
            return tv;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 在同级容器里移动控件：up / down / first / last / before:<text> / after:<text>。 */
    private static void moveView(ViewGroup p, View v, String how) {
        try {
            int n = p.getChildCount();
            int cur = p.indexOfChild(v);
            if (cur < 0 || n <= 1) return;
            String h = how.toLowerCase(java.util.Locale.ROOT);
            int target = cur;
            if ("up".equals(h)) target = Math.max(0, cur - 1);
            else if ("down".equals(h)) target = Math.min(n - 1, cur + 1);
            else if ("first".equals(h) || "top".equals(h)) target = 0;
            else if ("last".equals(h) || "bottom".equals(h)) target = n - 1;
            else if (h.startsWith("before:") || h.startsWith("after:")) {
                boolean after = h.startsWith("after:");
                String needle = how.substring(h.indexOf(':') + 1);
                int found = -1;
                for (int i = 0; i < n; i++) {
                    View c = p.getChildAt(i);
                    if (c == v) continue;
                    if (c instanceof TextView && ((TextView) c).getText() != null
                            && ((TextView) c).getText().toString().contains(needle)) {
                        found = i;
                        break;
                    }
                }
                if (found < 0) return;
                target = after ? Math.min(n - 1, found + (cur < found ? 0 : 1)) : Math.max(0, found - (cur < found ? 1 : 0));
                if (cur < found) target = after ? found : found - 1;
                else target = after ? found + 1 : found;
            }
            if (target == cur) return;
            p.removeViewAt(cur);
            int insertAt = Math.max(0, Math.min(p.getChildCount(), target));
            p.addView(v, insertAt);
        } catch (Throwable ignored) {
        }
    }

    private static void bindClick(final View v, final String ck) {
        if (ck == null || ck.trim().isEmpty()) return;
        final String spec = ck.trim();
        v.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                try {
                    if (spec.startsWith("url:")) {
                        android.content.Intent i = new android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(spec.substring(4)));
                        i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                        view.getContext().startActivity(i);
                    } else if (spec.startsWith("service:")) {
                        PluginServices.call(view.getContext(), spec.substring(8), "");
                    } else if ("close".equals(spec)) {
                        if (view.getContext() instanceof Activity) {
                            ((Activity) view.getContext()).finish();
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        });
    }

    private static void applySet(View v, JSONObject s) {
        try {
            Context c = v.getContext();
            if (s.has("text") && v instanceof TextView) {
                ((TextView) v).setText(s.optString("text", ""));
            }
            if (s.has("textColor") && v instanceof TextView) {
                ((TextView) v).setTextColor(Color.parseColor(s.optString("textColor")));
            }
            if (s.has("textSize") && v instanceof TextView) {
                ((TextView) v).setTextSize(TypedValue.COMPLEX_UNIT_SP,
                        (float) s.optDouble("textSize", 14));
            }
            if (s.has("bgColor")) {
                v.setBackgroundColor(Color.parseColor(s.optString("bgColor")));
            }
            if (s.has("corner")) {
                GradientDrawable gd = new GradientDrawable();
                gd.setCornerRadius(dp(c, s.optDouble("corner", 0)));
                if (s.has("bgColor")) {
                    gd.setColor(Color.parseColor(s.optString("bgColor")));
                }
                v.setBackground(gd);
            }
            if (s.has("visible")) {
                v.setVisibility(s.optBoolean("visible", true) ? View.VISIBLE : View.GONE);
            }
            if (s.has("enabled")) {
                v.setEnabled(s.optBoolean("enabled", true));
            }
            if (s.has("alpha")) {
                v.setAlpha((float) s.optDouble("alpha", 1.0));
            }
            if (s.has("tint") && v instanceof ImageView) {
                ((ImageView) v).setColorFilter(Color.parseColor(s.optString("tint")));
            }
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            if (lp != null && s.has("width")) {
                lp.width = s.optInt("width", lp.width) > 0
                        ? (int) dp(c, s.optDouble("width", 0)) : lp.width;
                v.setLayoutParams(lp);
            }
            if (lp != null && s.has("height")) {
                lp.height = s.optInt("height", lp.height) > 0
                        ? (int) dp(c, s.optDouble("height", 0)) : lp.height;
                v.setLayoutParams(lp);
            }
            if (s.has("padding") && v instanceof View) {
                int p = (int) dp(c, s.optDouble("padding", 0));
                v.setPadding(p, p, p, p);
            }
            if (s.has("rotation")) {
                v.setRotation((float) s.optDouble("rotation", 0));
            }
            if (s.has("scale")) {
                float sc = (float) s.optDouble("scale", 1.0);
                v.setScaleX(sc);
                v.setScaleY(sc);
            }
            if (s.has("elevation")) {
                v.setElevation((float) dp(c, s.optDouble("elevation", 0)));
            }
            if (s.has("click")) {
                bindClick(v, s.optString("click", ""));
            }
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- 悬浮图片

    private static void applyImage(Activity a, JSONObject rule) {
        JSONObject img = rule.optJSONObject("image");
        if (img == null) {
            return;
        }
        try {
            String src = img.optString("src", "");
            if (src.isEmpty()) {
                return;
            }
            PluginPackage pkg = PluginManager.get(a).find(rule.optString("__plugin"));
            Bitmap bmp = bitmap(a, pkg, src);
            if (bmp == null) {
                return;
            }
            int x = (int) dp(a, img.optDouble("x", 0));
            int y = (int) dp(a, img.optDouble("y", 0));
            int w = (int) dp(a, img.optDouble("w", 0));
            int h = (int) dp(a, img.optDouble("h", 0));
            String gravity = img.optString("gravity", "top|start");
            PluginOverlay.add(a, bmp, x, y, w, h, gravity);
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- 图片加载

    private static Drawable drawableForPlugin(Context c, String pluginId, String rel) {
        try {
            PluginPackage pkg = PluginManager.get(c).find(pluginId);
            // SVG / 图片 / URL 统一走 PluginIcons（按强调色着色），位图兜底老路径
            Bitmap bmp = PluginIcons.loadSpec(c, PluginManager.get(c), pkg, rel);
            if (bmp == null) bmp = bitmap(c, pkg, rel);
            return bmp == null ? null : new BitmapDrawable(c.getResources(), bmp);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Bitmap bitmap(Context c, PluginPackage pkg, String rel) {
        try {
            if (pkg == null || rel == null || rel.isEmpty()) {
                return null;
            }
            File f = new File(PluginManager.get(c).pluginDir(pkg), rel);
            if (!f.exists() || !f.isFile()) {
                return null;
            }
            return BitmapFactory.decodeFile(f.getAbsolutePath());
        } catch (Throwable ignored) {
            return null;
        }
    }

    static String aliasToClass(String page) {
        if (page == null) {
            return "";
        }
        String m = ALIAS.get(page.toLowerCase());
        return m != null ? m : page;
    }

    private static float dp(Context c, double v) {
        return (float) v * c.getResources().getDisplayMetrics().density;
    }

    /** 图标解码结果按标题缓存，避免列表滚动时反复读盘。 */
    private static final class IconCache {
        private static final Map<String, Drawable> CACHE = new HashMap<>();

        static Drawable get(String k) {
            return CACHE.get(k);
        }

        static void put(String k, Drawable d) {
            CACHE.put(k, d);
        }
    }
}
