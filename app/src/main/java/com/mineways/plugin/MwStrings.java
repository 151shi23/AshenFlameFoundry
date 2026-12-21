package com.mineways.plugin;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 统一文案覆盖引擎：View 页与 Compose 页共用同一套规则语义。
 *
 * <p>以前只有 {@link PluginUi#text(Context, String)} 的 5 个调用点、且只认精确相等；
 * View 侧（{@code applySet}）又是另一套「整段替换」。现在全部收敛到这里：</p>
 *
 * <ul>
 *   <li>来源：已启用插件的 {@code contributes.strings}、{@code contributes.ui}（find.text + set.text），
 *       以及当前选中主题包 JSON 里的 {@code strings}（优先级最高）。</li>
 *   <li>匹配：{@code match: exact | contains | regex}，默认 exact；{@code page} 限定页面
 *       （Activity 简单类名 / 别名 / {@code *}）。</li>
 *   <li>变量：{@code {0}} = 原文，{@code {1}}..{@code {9}} = 正则捕获组（exact/contains 时等同原文），
 *       {@code {key}} = 调用方传入的 key。</li>
 *   <li>冲突：同一原文命中多条规则时取优先级最高的一条（主题 &gt; 靠前的插件 &gt; 靠后的规则），
 *       被遮蔽的规则记入 {@link #report(Context)}，供插件调试面板展示。</li>
 *   <li>停用即失效：规则每次按「已启用插件 + 当前主题」重建，缓存键含启用状态与主题文件签名。</li>
 * </ul>
 */
public final class MwStrings {

    /** 单条规则。 */
    public static final class Rule {
        public final String pluginId;
        public final String page;
        public final String match;
        public final String find;
        public final String replace;
        public final boolean fromTheme;
        Pattern pattern;
        int hits;
        int shadowed;

        Rule(String pluginId, String page, String match, String find, String replace, boolean fromTheme) {
            this.pluginId = pluginId == null ? "" : pluginId;
            this.page = page == null ? "*" : page.trim();
            this.match = normalizeMatch(match);
            this.find = find == null ? "" : find;
            this.replace = replace == null ? "" : replace;
            this.fromTheme = fromTheme;
            if ("regex".equals(this.match)) {
                try {
                    this.pattern = Pattern.compile(this.find);
                } catch (Throwable ignored) {
                    this.pattern = null;
                }
            }
        }
    }

    private static final int MAX_RULES = 256;

    private static volatile String cacheKey = "";
    private static volatile List<Rule> cacheRules;

    private MwStrings() {
    }

    private static String normalizeMatch(String m) {
        String s = m == null ? "" : m.trim().toLowerCase(java.util.Locale.ROOT);
        if ("contains".equals(s) || "regex".equals(s)) return s;
        return "exact";
    }

    // ---------------------------------------------------------------- 对外入口

    /** 原文匹配（旧调用点兼容）：page 不限。 */
    public static String t(Context c, String original) {
        return t(c, null, null, original);
    }

    /** 指定页面（Activity 简单类名或别名）。 */
    public static String tPage(Context c, String page, String original) {
        return t(c, page, null, original);
    }

    /**
     * 统一入口。
     *
     * @param c        上下文（null 时原样返回）
     * @param page     当前页面（Activity 简单类名 / 别名；null = 不限制）
     * @param key      语义键（可空，仅用于 {@code {key}} 占位）
     * @param original 原文（null / 空串原样返回）
     * @return 替换后的文案；没有规则命中时返回 original
     */
    public static String t(Context c, String page, String key, String original) {
        if (c == null || original == null || original.isEmpty()) {
            return original;
        }
        try {
            if (!PluginManager.systemOn()) {
                return original;
            }
            List<Rule> rules = rules(c);
            if (rules.isEmpty()) {
                return original;
            }
            String cls = page == null ? null : PluginUi.aliasToClass(page);
            String out = original;
            boolean hit = false;
            for (Rule r : rules) {
                if (!pageMatch(r.page, cls, page)) {
                    continue;
                }
                if (hit) {
                    // 已经命中更高优先级的规则：后续只统计「被遮蔽」，不再改动文案
                    if (matchesText(r, original)) r.shadowed++;
                    continue;
                }
                String replaced = apply(r, out, key);
                if (replaced == null) {
                    continue;
                }
                out = replaced;
                hit = true;
            }
            return hit ? out : original;
        } catch (Throwable ignored) {
            return original;
        }
    }

    /** 调试报告：每条规则的命中次数与是否被遮蔽，供插件调试面板展示。 */
    public static JSONArray report(Context c) {
        JSONArray arr = new JSONArray();
        try {
            List<Rule> rules = c == null ? new ArrayList<>() : rules(c);
            for (Rule r : rules) {
                JSONObject o = new JSONObject();
                o.put("plugin", r.pluginId);
                o.put("fromTheme", r.fromTheme);
                o.put("page", r.page);
                o.put("match", r.match);
                o.put("find", r.find);
                o.put("replace", r.replace);
                o.put("hits", r.hits);
                o.put("shadowed", r.shadowed);
                arr.put(o);
            }
        } catch (Throwable ignored) {
        }
        return arr;
    }

    /** 清缓存（主题切换 / 插件状态变化时调用；平时靠签名自动失效）。 */
    public static void invalidate() {
        cacheKey = "";
        cacheRules = null;
    }

    // ---------------------------------------------------------------- 规则构建

    private static boolean pageMatch(String rulePage, String cls, String rawPage) {
        if (rulePage == null || rulePage.isEmpty() || "*".equals(rulePage)) {
            return true;
        }
        // 调用方没指定页面（旧 PluginUi.text 兼容路径）时不按页面过滤
        if (cls == null && rawPage == null) return true;
        if (cls != null && rulePage.equalsIgnoreCase(cls)) return true;
        if (rawPage != null && rulePage.equalsIgnoreCase(rawPage)) return true;
        String mapped = PluginUi.aliasToClass(rulePage);
        return mapped != null && cls != null && mapped.equalsIgnoreCase(cls);
    }

    /** 只判断是否命中（不替换、不计 hits），用于冲突报告里的 shadowed 统计。 */
    private static boolean matchesText(Rule r, String text) {
        try {
            if ("exact".equals(r.match)) return text.equals(r.find);
            if ("contains".equals(r.match)) return !r.find.isEmpty() && text.contains(r.find);
            if ("regex".equals(r.match) && r.pattern != null) return r.pattern.matcher(text).find();
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static String apply(Rule r, String text, String key) {
        String out = null;
        if ("exact".equals(r.match)) {
            if (text.equals(r.find)) out = r.replace;
        } else if ("contains".equals(r.match)) {
            if (!r.find.isEmpty() && text.contains(r.find)) {
                String rep = r.replace.replace("{0}", text).replace("{1}", r.find);
                if (key != null) rep = rep.replace("{key}", key);
                out = text.replace(r.find, rep);
            }
        } else if ("regex".equals(r.match) && r.pattern != null) {
            try {
                Matcher m = r.pattern.matcher(text);
                if (m.find()) {
                    StringBuilder sb = new StringBuilder();
                    int last = 0;
                    do {
                        sb.append(text, last, m.start());
                        sb.append(expand(r.replace, text, m, key));
                        last = m.end();
                        if (m.end() == m.start()) {
                            // 零宽匹配防死循环
                            if (m.end() < text.length()) {
                                sb.append(text.charAt(m.end()));
                                last = m.end() + 1;
                            }
                        }
                    } while (m.find());
                    sb.append(text, last, text.length());
                    out = sb.toString();
                }
            } catch (Throwable ignored) {
            }
        }
        if (out == null) return null;
        r.hits++;
        return out;
    }

    /** 变量占位：{0}=原文，{1..9}=正则捕获组，{key}=语义键。 */
    private static String expand(String tpl, String original, Matcher m, String key) {
        if (tpl.indexOf('{') < 0) return tpl;
        String s = tpl.replace("{0}", original);
        if (m != null) {
            int groups = 0;
            try {
                groups = m.groupCount();
            } catch (Throwable ignored) {
            }
            for (int i = 1; i <= 9; i++) {
                String v = original;
                if (i <= groups) {
                    try {
                        String g = m.group(i);
                        if (g != null) v = g;
                    } catch (Throwable ignored) {
                    }
                }
                s = s.replace("{" + i + "}", v);
            }
        }
        if (key != null) s = s.replace("{key}", key);
        return s;
    }

    private static String signature(Context c) {
        StringBuilder sb = new StringBuilder();
        try {
            sb.append(PluginManager.systemOn() ? "1" : "0").append('|');
            PluginManager mgr = PluginManager.get(c);
            for (PluginPackage p : mgr.enabledList()) {
                if (p == null || p.manifest == null) continue;
                sb.append(p.id).append('@').append(p.manifest.version).append(';');
            }
            sb.append('|');
            String sel = c.getSharedPreferences("aff_plugins", Context.MODE_PRIVATE)
                    .getString("theme_selected", "");
            sb.append(sel == null ? "" : sel);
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
            try {
                sb.append('|').append(com.mineways.ui.skin.MwSkin.isLightRaw(c) ? "l" : "d");
            } catch (Throwable ignored) {
            }
        } catch (Throwable ignored) {
        }
        return sb.toString();
    }

    private static synchronized List<Rule> rules(Context c) {
        try {
            String sig = signature(c);
            if (sig.equals(cacheKey) && cacheRules != null) {
                return cacheRules;
            }
            List<Rule> out = new ArrayList<>();
            // 1) 主题包 strings（优先级最高，排最前）
            try {
                JSONObject cur = PluginThemes.currentJson(c);
                if (cur != null) {
                    collectStrings(out, cur.opt("strings"), "theme", true);
                    try {
                        boolean dark = !com.mineways.ui.skin.MwSkin.isLightRaw(c);
                        JSONObject sub = cur.optJSONObject(dark ? "dark" : "light");
                        if (sub != null) collectStrings(out, sub.opt("strings"), "theme", true);
                    } catch (Throwable ignored) {
                    }
                }
            } catch (Throwable ignored) {
            }
            // 2) 已启用插件的 contributes.ui（find.text + set.text）与 contributes.strings
            try {
                PluginManager mgr = PluginManager.get(c);
                for (PluginPackage p : mgr.enabledList()) {
                    if (p == null || p.manifest == null || p.manifest.contributes == null) continue;
                    JSONObject ct = p.manifest.contributes;
                    JSONArray ui = ct.optJSONArray("ui");
                    if (ui != null) {
                        for (int i = 0; i < ui.length() && out.size() < MAX_RULES; i++) {
                            JSONObject r = ui.optJSONObject(i);
                            if (r == null) continue;
                            JSONObject find = r.optJSONObject("find");
                            JSONObject set = r.optJSONObject("set");
                            if (find == null || set == null) continue;
                            String from = find.optString("text", "");
                            String to = set.optString("text", "");
                            if (from.isEmpty() || to.isEmpty()) continue;
                            String match = find.optString("match", r.optString("match", "exact"));
                            String page = r.optString("page", find.optString("page", "*"));
                            out.add(new Rule(p.id, page, match, from, to, false));
                        }
                    }
                    collectStrings(out, ct.opt("strings"), p.id, false);
                }
            } catch (Throwable ignored) {
            }
            cacheKey = sig;
            cacheRules = out;
            return out;
        } catch (Throwable t) {
            return new ArrayList<>();
        }
    }

    /** strings 支持对象写法 {find: replace} / {find: {replace, match, page}} 与数组写法。 */
    private static void collectStrings(List<Rule> out, Object strings, String pluginId, boolean theme) {
        if (strings == null || out.size() >= MAX_RULES) return;
        try {
            if (strings instanceof JSONArray) {
                JSONArray arr = (JSONArray) strings;
                for (int i = 0; i < arr.length() && out.size() < MAX_RULES; i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) continue;
                    addStringRule(out, pluginId, o, theme);
                }
                return;
            }
            if (strings instanceof JSONObject) {
                JSONObject obj = (JSONObject) strings;
                Iterator<String> it = obj.keys();
                while (it.hasNext() && out.size() < MAX_RULES) {
                    String find = it.next();
                    Object v = obj.opt(find);
                    if (v instanceof JSONObject) {
                        JSONObject o = (JSONObject) v;
                        String rep = o.optString("replace", o.optString("text", ""));
                        if (rep.isEmpty()) continue;
                        String match = o.optString("match", "exact");
                        String page = o.optString("page", "*");
                        out.add(new Rule(pluginId, page, match, find, rep, theme));
                    } else if (v != null) {
                        String rep = String.valueOf(v);
                        if (!rep.isEmpty()) {
                            out.add(new Rule(pluginId, "*", "exact", find, rep, theme));
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void addStringRule(List<Rule> out, String pluginId, JSONObject o, boolean theme) {
        String find = o.optString("find", o.optString("text", ""));
        String rep = o.optString("replace", o.optString("to", ""));
        if (find.isEmpty() || rep.isEmpty()) return;
        out.add(new Rule(pluginId, o.optString("page", "*"), o.optString("match", "exact"),
                find, rep, theme));
    }

    /** 调试用：当前规则数。 */
    public static int ruleCount(Context c) {
        try {
            return c == null ? 0 : rules(c).size();
        } catch (Throwable t) {
            return 0;
        }
    }
}
