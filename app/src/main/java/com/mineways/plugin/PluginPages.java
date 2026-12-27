package com.mineways.plugin;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * 页面接管（page override）：让插件把某个内置界面换成自己的页面。
 *
 * <p>插件在清单里声明：
 * <pre>
 * "contributes": {
 *   "pages": [
 *     { "target": "ExportActivity", "entry": "pages/export.html", "mode": "override", "priority": 10 }
 *   ]
 * }
 * </pre>
 * <ul>
 *   <li>{@code target}：内置 Activity 的简单类名（如 ExportActivity）或全类名，也认别名（main / export / music …）</li>
 *   <li>{@code entry}：插件包内的 HTML 入口，相对插件根目录</li>
 *   <li>{@code mode}：{@code override} 整页接管（默认）；{@code enhance} 只登记不接管（给宿主留查询）</li>
 *   <li>{@code priority}：多个插件声明同一目标时取最大者</li>
 * </ul>
 *
 * <p><b>红线与回退</b>：插件被停用、卸载、云控下架、页面加载失败时，宿主立刻回落到原生页 ——
 * 这是「替换界面」而不是「破坏功能」的底线。判定类页面（更新闸门 / 云控闸门 / 协议 / 登录）不在可接管名单内。
 */
public final class PluginPages {

    /**
     * 不允许被插件接管的页面（判定类 / 安全类 / 插件宿主自身）。
     *
     * <p>5.72：{@code PluginCenterActivity} 移出保护名单 —— 插件中心允许被主题包接管（如微信主题
     * 把插件中心画成 WeUI 风格）。兜底链条：插件被停用 / 卸载 / 云控下架 / 页面加载失败 / 入口文件缺失
     * 时立即回落原生插件中心；插件页里也保留「原生插件中心」入口。{@code PluginHostActivity} 仍在名单内，
     * 防止插件页接管宿主自身造成递归。
     */
    private static final String[] PROTECTED = {
            "UpdateGateActivity", "CloudGateActivity", "LegalActivity", "LegalConsentActivity",
            "LoginActivity", "PluginHostActivity", "PluginSettingsActivity",
            "PluginLinkActivity", "PluginProbeActivity", "GuardConfirmActivity",
            "MagicLoader", "GameActivity", "MainActivity",
    };

    private static final String[] ALIAS_TARGETS = {
            "export", "music", "localplayer", "opencut", "rhinelab", "cloudtrain", "minigame",
            "skin", "snowstorm", "blueprint", "fourdgen", "arplace", "bbpreview", "bbtoobj",
    };

    /** 目标页面别名 → Activity 简单类名（rules 的 target 与 overrideFor 的入参都按它归一化）。 */
    private static final String[][] TARGET_ALIASES = {
            {"jobs", "JobCenterActivity"},
            {"job", "JobCenterActivity"},
            {"jobcenter", "JobCenterActivity"},
            {"job-center", "JobCenterActivity"},
            {"job_center", "JobCenterActivity"},
            {"inbox", "InboxActivity"},
            {"message", "InboxActivity"},
            {"messages", "InboxActivity"},
            {"messagecenter", "InboxActivity"},
            {"message-center", "InboxActivity"},
            {"plugin", "PluginCenterActivity"},
            {"plugins", "PluginCenterActivity"},
            {"plugincenter", "PluginCenterActivity"},
            {"plugin-center", "PluginCenterActivity"},
            {"plugin_center", "PluginCenterActivity"},
            {"storage", "StorageCenterActivity"},
            {"storagecenter", "StorageCenterActivity"},
            {"storage-center", "StorageCenterActivity"},
            {"storage_center", "StorageCenterActivity"},
    };

    /** 把一个目标名（全类名 / 简单类名 / 别名）归一化成小写的简单类名。 */
    private static String canonicalTarget(String target) {
        if (target == null) return "";
        String s = target.trim();
        if (s.isEmpty()) return "";
        int dot = s.lastIndexOf('.');
        if (dot >= 0) s = s.substring(dot + 1);
        String low = s.toLowerCase(java.util.Locale.ROOT);
        for (String[] a : TARGET_ALIASES) {
            if (a[0].equals(low)) return a[1].toLowerCase(java.util.Locale.ROOT);
        }
        if (low.endsWith("activity") && low.length() > 8) {
            low = low.substring(0, low.length() - 8);
        }
        return low;
    }

    private PluginPages() {
    }

    /** 一条页面接管声明。 */
    public static final class Rule {
        public String pluginId;
        public String pluginName;
        public String target;
        public String entry;
        public String mode = "override";
        public int priority = 0;
        /** "web"（HTML WebView 接管，默认）或 "native"（插件 dex 原生 View 原位替换）。 */
        public String type = "web";
        /** type=native 时的插件入口类全名（需继承 aff.api.NativePage 且有公开无参构造）。 */
        public String className = "";
        /** type=native 时 dex 文件在插件目录内的相对路径，默认 classes.dex。 */
        public String dex = "classes.dex";

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("pluginId", pluginId);
                o.put("pluginName", pluginName);
                o.put("target", target);
                o.put("entry", entry);
                o.put("mode", mode);
                o.put("priority", priority);
                o.put("type", type);
                if (className != null && !className.isEmpty()) o.put("class", className);
                if (dex != null && !dex.isEmpty()) o.put("dex", dex);
            } catch (Throwable ignored) {
            }
            return o;
        }
    }

    private static boolean isProtected(String target) {
        if (target == null) return true;
        String t = target.trim();
        String canon = canonicalTarget(t);
        for (String p : PROTECTED) {
            if (p.equalsIgnoreCase(t) || t.endsWith("." + p)) return true;
            if (canonicalTarget(p).equals(canon)) return true;
        }
        return false;
    }

    /** 目标是否属于不允许插件接管的保护页面（供原生接管器与 openNative 校验）。 */
    public static boolean isProtectedTarget(String target) {
        return isProtected(target);
    }

    /** 全部启用插件声明的页面接管规则，按 priority 降序。 */
    public static List<Rule> rules(Context c) {
        List<Rule> out = new ArrayList<>();
        try {
            if (c == null || !PluginManager.systemOn()) return out;
            PluginManager mgr = PluginManager.get(c);
            for (PluginPackage p : mgr.enabledList()) {
                if (p == null || p.manifest == null || p.manifest.contributes == null) continue;
                JSONArray arr = p.manifest.contributes.optJSONArray("pages");
                if (arr == null) continue;
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) continue;
                    String target = o.optString("target", "").trim();
                    String entry = o.optString("entry", "").trim();
                    String type = o.optString("type", "").trim().toLowerCase(java.util.Locale.ROOT);
                    String clsName = o.optString("class", o.optString("nativeClass", "")).trim();
                    if (type.isEmpty()) type = clsName.isEmpty() ? "web" : "native";
                    if (target.isEmpty()) continue;
                    if ("native".equals(type)) {
                        if (clsName.isEmpty()) continue;
                    } else {
                        type = "web";
                        if (entry.isEmpty()) continue;
                    }
                    if (isProtected(target)) continue;
                    Rule r = new Rule();
                    r.pluginId = p.id;
                    r.pluginName = p.name;
                    r.target = target;
                    r.entry = entry;
                    r.type = type;
                    r.className = clsName;
                    String dexRel = PluginManifest.cleanRel(o.optString("dex", "classes.dex").trim());
                    if (dexRel.isEmpty() || dexRel.contains("..")) dexRel = "classes.dex";
                    r.dex = dexRel;
                    r.mode = o.optString("mode", "override").trim().toLowerCase();
                    r.priority = o.optInt("priority", 0);
                    out.add(r);
                }
            }
            out.sort((a, b) -> Integer.compare(b.priority, a.priority));
        } catch (Throwable ignored) {
        }
        return out;
    }

    /** 目标页面（Activity 简单类名 / 全类名 / 别名）命中的最高优先级 override 规则；没有返回 null。 */
    public static Rule overrideFor(Context c, String target) {
        if (target == null || target.isEmpty()) return null;
        String want = canonicalTarget(target);
        if (want.isEmpty()) return null;
        for (Rule r : rules(c)) {
            if (!"override".equals(r.mode)) continue;
            if (!"web".equals(r.type)) continue;
            if (r.target == null) continue;
            if (canonicalTarget(r.target).equals(want)) {
                return r;
            }
        }
        return null;
    }

    /** 目标页面命中的最高优先级原生 Java 接管规则（type=native）；没有返回 null。 */
    public static Rule nativeOverrideFor(Context c, String target) {
        if (target == null || target.isEmpty()) return null;
        String want = canonicalTarget(target);
        if (want.isEmpty()) return null;
        for (Rule r : rules(c)) {
            if (!"override".equals(r.mode) || !"native".equals(r.type)) continue;
            if (r.target == null) continue;
            if (isProtected(r.target)) continue;
            if (canonicalTarget(r.target).equals(want)) {
                return r;
            }
        }
        return null;
    }

    /** 给 intent 的目标页面找接管规则：用 intent 的 component 类名查。 */
    public static Rule overrideForIntent(Context c, Intent intent) {
        try {
            if (intent == null || intent.getComponent() == null) return null;
            String cls = intent.getComponent().getClassName();
            return overrideFor(c, cls);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * 构造接管页面的 Intent：命中规则返回指向 {@link PluginHostActivity} 的 Intent（带 page 入口），
     * 没有命中或插件已停用返回 null，调用方保持原 Intent。
     */
    public static Intent overrideIntent(Context c, Intent original) {
        try {
            Rule r = overrideForIntent(c, original);
            if (r == null) return null;
            PluginManager mgr = PluginManager.get(c);
            PluginPackage p = mgr.find(r.pluginId);
            if (p == null || !mgr.enabled(p)) return null;
            File entry = new File(mgr.pluginDir(p), PluginManifest.cleanRel(r.entry));
            if (!entry.isFile()) return null;
            Intent i = PluginHostActivity.intent(c, r.pluginId, r.entry);
            i.putExtra(PluginHostActivity.EXTRA_OVERRIDE, original.getComponent().getClassName());
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            return i;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 诊断用：当前所有接管规则。 */
    public static String dump(Context c) {
        JSONArray arr = new JSONArray();
        try {
            for (Rule r : rules(c)) arr.put(r.toJson());
        } catch (Throwable ignored) {
        }
        return arr.toString();
    }
}
