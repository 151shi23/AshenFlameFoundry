package com.mineways.plugin;

import android.content.Context;

import androidx.annotation.DrawableRes;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * 底部导航里的插件页签。
 *
 * <p>插件在 manifest 的 {@code contributes.tabs} 里声明，装好后重启应用就出现在底部导航
 * 内置 5 个页签的右边：</p>
 *
 * <pre>
 * "contributes": {
 *   "tabs": [
 *     { "title": "我的面板", "page": "panel.html", "icon": "ic_nav_all" }
 *   ]
 * }
 * </pre>
 *
 * <p>约束：</p>
 * <ul>
 *   <li>只读<b>已启用</b>的插件 —— 停用或云端关闭后页签立刻消失，不会留下点不动的空壳</li>
 *   <li>总量封顶 {@link #MAX_TABS}，超出的忽略（底部导航挤成一排按钮就没法用了）</li>
 *   <li>{@code icon} 只能是应用内置 drawable 名（插件自带的 PNG 没法变成资源 id），
 *       填错或不填统一退回默认图标</li>
 * </ul>
 *
 * <p><b>整页接管（{@code fullBleed}）</b>：页签项写 {@code "fullBleed": true}（或
 * {@code "chrome": "none"}）时，宿主不再画自己的「页签名 + 插件来源」标题条，
 * WebView 直接铺满整个页签，由插件页自己画顶栏 —— 配合 {@code replace} 顶替内置页签，
 * 视觉上与宿主原生页面没有接缝。页签页同样能拿到 {@code window.AFFPlugin} 桥。</p>
 */
public final class PluginTabs {

    /** 最多允许几个插件页签（内置 5 个页签全部可被插件页签顶替）。 */
    public static final int MAX_TABS = 8;

    /** 没有图标 / 图标名无效时的兜底。 */
    @DrawableRes
    private static final int DEFAULT_ICON = com.mineways.R.drawable.ic_nav_all;

    public static final class Tab {
        public final String pluginId;
        public final String pluginName;
        public final String title;
        /** 插件目录内的入口页，相对路径。 */
        public final String page;
        @DrawableRes
        public final int iconRes;
        /** 原始图标规格（SVG / 包内图片 / 外部 URL / 内置名）；空 = 用默认图标。 */
        public final String iconSpec;
        /** 整页接管：不画宿主标题条 / 来源条，WebView 铺满整个页签。 */
        public final boolean fullBleed;

        Tab(String pluginId, String pluginName, String title, String page, int iconRes, String iconSpec,
            boolean fullBleed) {
            this.pluginId = pluginId;
            this.pluginName = pluginName;
            this.title = title;
            this.page = page;
            this.iconRes = iconRes;
            this.iconSpec = iconSpec == null ? "" : iconSpec;
            this.fullBleed = fullBleed;
        }
    }

    private PluginTabs() {
    }

    /** 已启用插件声明的页签，按插件安装顺序。 */
    public static List<Tab> list(Context c) {
        List<Tab> out = new ArrayList<>();
        if (c == null) {
            return out;
        }
        try {
            if (!PluginManager.systemOn()) {
                return out;                       // 云控总开关关了，一个也不显示
            }
            PluginManager mgr = PluginManager.get(c);
            for (PluginPackage p : mgr.enabledList()) {
                if (p == null || p.manifest == null || p.manifest.contributes == null) {
                    continue;
                }
                JSONArray arr = p.manifest.contributes.optJSONArray("tabs");
                if (arr == null) {
                    continue;
                }
                for (int i = 0; i < arr.length() && out.size() < MAX_TABS; i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) {
                        continue;
                    }
                    String title = o.optString("title", "").trim();
                    if (title.isEmpty()) {
                        continue;
                    }
                    String page = o.optString("page", "").trim();
                    if (page.isEmpty()) {
                        page = p.manifest.entry;
                    }
                    if (page == null || page.isEmpty()) {
                        continue;
                    }
                    String iconSpec = o.optString("icon", "").trim();
                    boolean fullBleed = o.optBoolean("fullBleed", false)
                            || "none".equalsIgnoreCase(o.optString("chrome", "").trim());
                    out.add(new Tab(p.id, p.manifest.name, title, page,
                            icon(c, iconSpec), iconSpec, fullBleed));
                }
                if (out.size() >= MAX_TABS) {
                    break;
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    /**
     * 图标资源：只有「内置 drawable 名」才解析成资源 id；SVG / 图片路径 / URL 由
     * {@link PluginIcons} 在绘制时加载（这时返回默认图标作为占位，加载成功会被覆盖）。
     */
    @DrawableRes
    private static int icon(Context c, String name) {
        if (name == null || name.isEmpty()) {
            return DEFAULT_ICON;
        }
        if (!isBuiltinName(name)) {
            return DEFAULT_ICON;
        }
        int id = c.getResources().getIdentifier(name, "drawable", c.getPackageName());
        return id != 0 ? id : DEFAULT_ICON;
    }

    /** 是不是宿主内置 drawable 名（ic_ 开头、无路径分隔符、无协议头）。 */
    public static boolean isBuiltinName(String name) {
        if (name == null) return false;
        String s = name.trim();
        if (s.isEmpty()) return false;
        if (s.contains("/") || s.contains("\\") || s.contains(":")) return false;
        if (s.startsWith("<") || s.startsWith("data:")) return false;
        return s.matches("[a-z][a-z0-9_]*");
    }
}
