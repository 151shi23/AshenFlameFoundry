package com.mineways.plugin;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 底栏可配置：让主题包 / 插件重排、隐藏、改名、换图标，甚至用插件页签顶替内置页签。
 *
 * <p>以前底栏固定是内置 5 个 + 插件追加，最多 4 个；主题包只能改颜色。现在支持
 * 「微信四 tab」这类布局：主题里把「全部/关于/资源」隐藏，把「免费/白名单功能」改成
 * 「聊天/通讯录」，再让插件页签 {@code replace} 掉内置页签即可。</p>
 *
 * <p>配置来源（按优先级，后写覆盖前写）：</p>
 * <ol>
 *   <li>已启用插件的 manifest：{@code contributes.nav}（hidden / order / titles / icons）；
 *       {@code contributes.tabs[]} 每项支持 {@code replace}（要顶替的内置页签）、
 *       {@code hidden: true}、{@code order: 数字}。</li>
 *   <li>当前选中主题包 JSON：顶层或 {@code nav} 子对象里的
 *       {@code navHidden / navOrder / navTitles / navIcons}。</li>
 * </ol>
 *
 * <p>页签标识 token：内置索引 {@code 0..4}、别名 {@code all/free/whitelist/about/plaza}、
 * 内置标题（全部/免费/白名单功能/关于/资源）、插件页签标题。所有规则只影响底栏的
 * 「显示哪些、什么顺序、叫什么、用什么图标」；内部页签索引保持不变，页面栈与返回键不受影响。
 * 停用插件或云控关闭后立即恢复默认底栏。</p>
 */
public final class PluginNav {

    /** 内置页签别名（与 MainActivity.BASE_TITLES 顺序一致）。 */
    public static final String[] BASE_KEYS = {"all", "free", "whitelist", "about", "plaza"};
    private static final String[] BASE_NAMES = {"全部", "免费", "白名单功能", "关于", "资源"};

    /** 解析后的底栏计划。 */
    public static final class Plan {
        /** 可见页签的内部索引（内置 0..baseCount-1，插件 baseCount+i），按显示顺序。 */
        public final List<Integer> visible = new ArrayList<>();
        /** 内部索引 → 显示标题覆盖。 */
        public final Map<Integer, String> titles = new HashMap<>();
        /** 内部索引 → 图标 spec 覆盖（SVG / 包内图片 / URL / 内置名）。 */
        public final Map<Integer, String> icons = new HashMap<>();
        /** 被隐藏的内部索引。 */
        public final Set<Integer> hidden = new HashSet<>();
        /** 插件页签（内部索引）→ 顶替掉的内置索引。 */
        public final Map<Integer, Integer> replaced = new HashMap<>();
        /** 底栏是否交给插件自绘（contributes.nav.bar / nav.bar.mode = "plugin"）：宿主隐藏原生底栏。 */
        public boolean pluginBar = false;

        public boolean isEmpty() {
            return visible.isEmpty();
        }

        /** 内部索引在底栏中的位置；不可见返回 -1。 */
        public int navIndexOf(int internalIndex) {
            return visible.indexOf(internalIndex);
        }
    }

    private PluginNav() {
    }

    /**
     * 计算底栏计划。
     *
     * @param c          上下文
     * @param baseCount  内置页签数量（MainActivity.BASE_TAB_COUNT）
     * @param baseTitles 内置页签原始标题（用于按标题匹配；传 null 用默认 5 个）
     * @param pluginTabs 已启用插件页签（PluginTabs.list 的结果）
     */
    public static Plan resolve(Context c, int baseCount, List<String> baseTitles,
                               List<PluginTabs.Tab> pluginTabs) {
        Plan plan = new Plan();
        List<String> names = new ArrayList<>();
        for (int i = 0; i < baseCount; i++) {
            names.add(baseTitles != null && i < baseTitles.size() && baseTitles.get(i) != null
                    ? baseTitles.get(i) : (i < BASE_NAMES.length ? BASE_NAMES[i] : String.valueOf(i)));
        }
        int total = baseCount + (pluginTabs == null ? 0 : pluginTabs.size());
        try {
            if (!PluginManager.systemOn()) {
                defaultPlan(plan, baseCount, total);
                return plan;
            }
            Config cfg = new Config();
            // 1) 已启用插件的 contributes.nav + tabs[].replace/hidden/order
            PluginManager mgr = PluginManager.get(c);
            for (PluginPackage p : mgr.enabledList()) {
                if (p == null || p.manifest == null || p.manifest.contributes == null) continue;
                JSONObject ct = p.manifest.contributes;
                JSONObject nav = ct.optJSONObject("nav");
                if (nav != null) readConfig(cfg, nav, true);
                // tabs[] 的 replace/hidden/order 与 PluginTabs.list 的项按标题对应
                JSONArray tabs = ct.optJSONArray("tabs");
                if (tabs != null && pluginTabs != null) {
                    for (int i = 0; i < tabs.length(); i++) {
                        JSONObject t = tabs.optJSONObject(i);
                        if (t == null) continue;
                        String title = t.optString("title", "").trim();
                        if (title.isEmpty()) continue;
                        int pi = findPluginTab(pluginTabs, p.id, title);
                        if (pi < 0) continue;
                        int internal = baseCount + pi;
                        if (t.optBoolean("hidden", false)) cfg.hidden.add(internal);
                        if (t.has("order")) cfg.orderWeight.put(internal, t.optDouble("order", 0));
                        String rep = t.optString("replace", "").trim();
                        if (!rep.isEmpty()) {
                            int target = matchToken(rep, baseCount, names, pluginTabs, baseCount);
                            if (target >= 0 && target < baseCount) {
                                cfg.hidden.add(target);
                                cfg.replace.put(internal, target);
                            }
                        }
                    }
                }
            }
            // 2) 当前主题包 JSON（优先级最高）
            JSONObject cur = PluginThemes.currentJson(c);
            if (cur != null) {
                readConfig(cfg, cur, false);
                JSONObject nav = cur.optJSONObject("nav");
                if (nav != null) readConfig(cfg, nav, true);
                try {
                    boolean dark = !com.mineways.ui.skin.MwSkin.isLightRaw(c);
                    JSONObject sub = cur.optJSONObject(dark ? "dark" : "light");
                    if (sub != null) {
                        readConfig(cfg, sub, false);
                        JSONObject snav = sub.optJSONObject("nav");
                        if (snav != null) readConfig(cfg, snav, true);
                    }
                } catch (Throwable ignored) {
                }
            }

            plan.pluginBar = cfg.pluginBar;

            // 解析 hidden
            for (String tok : cfg.hiddenTokens) {
                int idx = matchToken(tok, baseCount, names, pluginTabs, baseCount);
                if (idx >= 0 && idx < total) cfg.hidden.add(idx);
            }
            plan.hidden.addAll(cfg.hidden);

            // 解析 titles / icons
            for (Map.Entry<String, String> e : cfg.titleTokens.entrySet()) {
                int idx = matchToken(e.getKey(), baseCount, names, pluginTabs, baseCount);
                if (idx >= 0 && idx < total) plan.titles.put(idx, e.getValue());
            }
            for (Map.Entry<String, String> e : cfg.iconTokens.entrySet()) {
                int idx = matchToken(e.getKey(), baseCount, names, pluginTabs, baseCount);
                if (idx >= 0 && idx < total) plan.icons.put(idx, e.getValue());
            }

            // 解析 order
            List<Integer> ordered = new ArrayList<>();
            for (String tok : cfg.orderTokens) {
                int idx = matchToken(tok, baseCount, names, pluginTabs, baseCount);
                if (idx >= 0 && idx < total && !ordered.contains(idx)) ordered.add(idx);
            }

            // 组装显示顺序：被 replace 的内置位置由插件页签顶替；其余按 order 优先、默认顺序兜底
            List<Integer> baseOrder = new ArrayList<>();
            for (int i = 0; i < baseCount; i++) {
                int rep = replacerOf(cfg.replace, i);
                if (rep >= 0) baseOrder.add(rep);
                else baseOrder.add(i);
            }
            List<Integer> rest = new ArrayList<>();
            for (int idx : ordered) {
                if (cfg.hidden.contains(idx)) continue;
                if (!rest.contains(idx)) rest.add(idx);
            }
            for (int i = baseCount; i < total; i++) {
                if (cfg.hidden.contains(i)) continue;
                if (cfg.replace.containsKey(i) && baseOrder.contains(i)) continue;
                if (!rest.contains(i)) rest.add(i);
            }
            // 带 order 权重的插件页签：按权重插入 rest 的尾部排序（稳定）
            rest.sort((a, b) -> {
                double wa = cfg.orderWeight.containsKey(a) ? cfg.orderWeight.get(a) : Double.MAX_VALUE;
                double wb = cfg.orderWeight.containsKey(b) ? cfg.orderWeight.get(b) : Double.MAX_VALUE;
                return Double.compare(wa, wb);
            });
            List<Integer> out = new ArrayList<>();
            for (int idx : baseOrder) {
                if (!cfg.hidden.contains(idx) && !out.contains(idx)) out.add(idx);
            }
            // 若主题 order 显式排列了项，按 order 优先：把 ordered 里的项按序提到前面
            if (!ordered.isEmpty()) {
                List<Integer> finalOrder = new ArrayList<>();
                for (int idx : ordered) {
                    if (!cfg.hidden.contains(idx) && !finalOrder.contains(idx)) finalOrder.add(idx);
                }
                for (int idx : out) {
                    if (!cfg.hidden.contains(idx) && !finalOrder.contains(idx)) finalOrder.add(idx);
                }
                out = finalOrder;
            } else {
                for (int idx : rest) {
                    if (!out.contains(idx)) out.add(idx);
                }
            }
            plan.visible.addAll(out);
            for (Map.Entry<Integer, Integer> e : cfg.replace.entrySet()) {
                if (!cfg.hidden.contains(e.getKey())) plan.replaced.put(e.getKey(), e.getValue());
            }
            if (plan.visible.isEmpty()) {
                // 防呆：全部隐藏等于没有底栏，回退默认
                plan.hidden.clear();
                plan.visible.clear();
                defaultPlan(plan, baseCount, total);
            }
        } catch (Throwable t) {
            plan.hidden.clear();
            plan.visible.clear();
            defaultPlan(plan, baseCount, total);
        }
        return plan;
    }

    private static void defaultPlan(Plan plan, int baseCount, int total) {
        for (int i = 0; i < total; i++) plan.visible.add(i);
    }

    private static int replacerOf(Map<Integer, Integer> replace, int baseIdx) {
        for (Map.Entry<Integer, Integer> e : replace.entrySet()) {
            if (e.getValue() != null && e.getValue() == baseIdx) return e.getKey();
        }
        return -1;
    }

    private static int findPluginTab(List<PluginTabs.Tab> tabs, String pluginId, String title) {
        for (int i = 0; i < tabs.size(); i++) {
            PluginTabs.Tab t = tabs.get(i);
            if (t == null) continue;
            if (title.equals(t.title) && (pluginId == null || pluginId.equals(t.pluginId))) return i;
        }
        return -1;
    }

    /** 把 token 解析成内部索引：数字 / 别名 / 内置标题 / 插件页签标题。 */
    private static int matchToken(String token, int baseCount, List<String> names,
                                  List<PluginTabs.Tab> pluginTabs, int baseCountForPlugin) {
        if (token == null) return -1;
        String s = token.trim();
        if (s.isEmpty()) return -1;
        try {
            int n = Integer.parseInt(s);
            int total = baseCount + (pluginTabs == null ? 0 : pluginTabs.size());
            return (n >= 0 && n < total) ? n : -1;
        } catch (Throwable ignored) {
        }
        String low = s.toLowerCase(java.util.Locale.ROOT);
        for (int i = 0; i < BASE_KEYS.length && i < baseCount; i++) {
            if (BASE_KEYS[i].equals(low)) return i;
        }
        for (int i = 0; i < names.size() && i < baseCount; i++) {
            if (names.get(i).equals(s)) return i;
        }
        if (pluginTabs != null) {
            for (int i = 0; i < pluginTabs.size(); i++) {
                PluginTabs.Tab t = pluginTabs.get(i);
                if (t == null) continue;
                if (s.equals(t.title)) return baseCountForPlugin + i;
                if (s.equals(t.pluginId + ":" + t.title)) return baseCountForPlugin + i;
            }
        }
        return -1;
    }

    // ---------------------------------------------------------------- 配置解析

    private static final class Config {
        final Set<String> hiddenTokens = new HashSet<>();
        final List<String> orderTokens = new ArrayList<>();
        final Map<String, String> titleTokens = new LinkedHashMap<>();
        final Map<String, String> iconTokens = new LinkedHashMap<>();
        final Set<Integer> hidden = new HashSet<>();
        final Map<Integer, Integer> replace = new HashMap<>();
        final Map<Integer, Double> orderWeight = new HashMap<>();
        boolean pluginBar = false;
    }

    private static void readConfig(Config cfg, JSONObject o, boolean navObject) {
        if (o == null) return;
        try {
            // hidden: 数组 / csv 字符串 — 字段名 navHidden / hidden（hidden 只在 nav 子对象里认）
            for (String key : navObject
                    ? new String[]{"navHidden", "nav_hidden", "hidden"}
                    : new String[]{"navHidden", "nav_hidden"}) {
                Object v = o.opt(key);
                if (v == null) continue;
                if (v instanceof JSONArray) {
                    JSONArray a = (JSONArray) v;
                    for (int i = 0; i < a.length(); i++) {
                        String s = a.optString(i, "").trim();
                        if (!s.isEmpty()) cfg.hiddenTokens.add(s);
                    }
                } else if (v instanceof String) {
                    for (String s : ((String) v).split(",")) {
                        if (!s.trim().isEmpty()) cfg.hiddenTokens.add(s.trim());
                    }
                }
            }
            for (String key : navObject
                    ? new String[]{"navOrder", "nav_order", "order"}
                    : new String[]{"navOrder", "nav_order"}) {
                Object v = o.opt(key);
                if (v instanceof JSONArray) {
                    JSONArray a = (JSONArray) v;
                    for (int i = 0; i < a.length(); i++) {
                        String s = a.optString(i, "").trim();
                        if (!s.isEmpty()) cfg.orderTokens.add(s);
                    }
                } else if (v instanceof String) {
                    for (String s : ((String) v).split(",")) {
                        if (!s.trim().isEmpty()) cfg.orderTokens.add(s.trim());
                    }
                }
            }
            // 主题包顶层有 icons（功能条目图标覆盖），不能当成 navIcons 读：只有 nav 子对象才认 icons/titles
            for (String key : navObject
                    ? new String[]{"navTitles", "nav_titles", "titles"}
                    : new String[]{"navTitles", "nav_titles"}) {
                readMap(cfg.titleTokens, o.opt(key));
            }
            for (String key : navObject
                    ? new String[]{"navIcons", "nav_icons", "icons"}
                    : new String[]{"navIcons", "nav_icons"}) {
                readMap(cfg.iconTokens, o.opt(key));
            }
            // 底栏归属（Stage 4）：bar / owner = "plugin" 或 pluginBar = true → 宿主隐藏原生底栏，由插件页自绘
            if (navObject) {
                String bar = o.optString("bar", "").trim();
                String owner = o.optString("owner", "").trim();
                String mode = o.optString("mode", "").trim();
                if ("plugin".equalsIgnoreCase(bar) || "plugin".equalsIgnoreCase(owner)
                        || "plugin".equalsIgnoreCase(mode) || o.optBoolean("pluginBar", false)) {
                    cfg.pluginBar = true;
                } else if ("host".equalsIgnoreCase(bar) || "host".equalsIgnoreCase(owner)
                        || "host".equalsIgnoreCase(mode)) {
                    cfg.pluginBar = false;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void readMap(Map<String, String> out, Object v) {
        if (v == null) return;
        try {
            if (v instanceof JSONObject) {
                JSONObject obj = (JSONObject) v;
                Iterator<String> it = obj.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    String val = obj.optString(k, "").trim();
                    if (!val.isEmpty()) out.put(k, val);
                }
            } else if (v instanceof JSONArray) {
                JSONArray a = (JSONArray) v;
                for (int i = 0; i < a.length(); i++) {
                    String s = a.optString(i, "").trim();
                    int eq = s.indexOf('=');
                    if (eq <= 0) continue;
                    out.put(s.substring(0, eq).trim(), s.substring(eq + 1).trim());
                }
            } else if (v instanceof String) {
                for (String s : ((String) v).split(",")) {
                    int eq = s.indexOf('=');
                    if (eq <= 0) continue;
                    out.put(s.substring(0, eq).trim(), s.substring(eq + 1).trim());
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** 生效配置的签名（MainActivity 用来判断是否需要重建页签）。 */
    public static String signature(Context c, int baseCount, List<String> baseTitles,
                                   List<PluginTabs.Tab> pluginTabs) {
        Plan p = resolve(c, baseCount, baseTitles, pluginTabs);
        StringBuilder sb = new StringBuilder();
        sb.append(p.visible).append('|').append(p.titles).append('|').append(p.icons)
                .append('|').append(p.replaced).append("|bar=").append(p.pluginBar);
        return sb.toString();
    }
}
