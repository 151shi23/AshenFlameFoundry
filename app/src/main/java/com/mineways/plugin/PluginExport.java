package com.mineways.plugin;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * 导出管线切入：让插件在导出「过程中」改网格、改贴图、改内核选项，而不是只能在前后收事件。
 *
 * <p>导出流程里的三个同步切入点是：
 * <ol>
 *   <li>{@code export_options} —— 内核启动前，参数 {@code {opts, dir, min, max}}；
 *       处理函数可以返回 {@code {opts: "新的选项串"}} 覆盖交给内核的选项串。</li>
 *   <li>{@code export_grid} —— 核心导出与模组合并之后、打包之前，
 *       参数 {@code {dir, obj, mtl, tex, ok}}；插件可用 {@code AFF.readFile / AFF.writeFile}
 *       直接改写 OBJ/MTL（重排、变换、删面、追加几何…）。</li>
 *   <li>{@code export_texture} —— 与 export_grid 同一时机、专门给贴图，
 *       参数同上；插件可用 {@code AFF.writeBase64} 覆盖 tex/ 下的 PNG。</li>
 * </ol>
 * 同步事件会等所有带 script 的插件跑完（单个插件 5 秒超时）再继续导出，
 * 所以插件写入的文件一定会进入最终 ZIP。处理函数返回 {@code {changed:true, report:"…"}}
 * 时，报告里会多出一行 {@code [插件 <id>] …}。
 *
 * <p><b>文件沙箱</b>：插件脚本能读写的位置只有两处 —— 自己的插件目录、以及本次导出的
 * 导出目录（{@link #setSandbox}）。其它路径一律拒绝（返回 false / null）。
 *
 * <p><b>云控约束</b>：同步事件同样只派发给 {@link PluginManager#enabled} 为真的插件，
 * 被云控停用 / 下架的插件拿不到任何一次切入机会。
 */
public final class PluginExport {

    private static volatile String sandbox = "";

    private PluginExport() {
    }

    /** 导出开始时登记导出目录（之后插件的文件读写只允许落在这里或自己的插件目录）。 */
    public static void setSandbox(String dir) {
        sandbox = dir == null ? "" : dir;
    }

    public static void clearSandbox() {
        sandbox = "";
    }

    public static String sandbox() {
        return sandbox;
    }

    /** 路径是否落在允许的沙箱里（插件目录 / 当前导出目录）。 */
    public static boolean allow(Context c, String pluginId, String path) {
        if (c == null || pluginId == null || path == null || path.trim().isEmpty()) return false;
        try {
            File target = new File(path.trim());
            if (!target.isAbsolute()) return false;
            String tp = target.getCanonicalPath();
            // 1) 导出目录
            String sb = sandbox;
            if (sb != null && !sb.isEmpty()) {
                String root = new File(sb).getCanonicalPath();
                if (tp.equals(root) || tp.startsWith(root + File.separator)) return true;
            }
            // 2) 插件自己的目录
            PluginManager mgr = PluginManager.get(c);
            PluginPackage p = mgr.find(pluginId);
            if (p != null) {
                String root = mgr.pluginDir(p).getCanonicalPath();
                if (tp.equals(root) || tp.startsWith(root + File.separator)) return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    // ---------------------------------------------------------------- 同步派发

    /** 派发一个同步事件，返回每个插件的返回值汇总（JSON 数组字符串）。 */
    public static String dispatchSync(Context c, String event, JSONObject args) {
        try {
            return PluginScript.dispatchEventSync(c, event, args == null ? "" : args.toString());
        } catch (Throwable t) {
            return "[]";
        }
    }

    /**
     * 把同步派发结果里的处理函数返回值摊平成一个列表。
     * 每项额外带 {@code __plugin} 字段标明来自哪个插件。
     */
    public static List<JSONObject> values(String resultsJson) {
        List<JSONObject> out = new ArrayList<>();
        if (resultsJson == null || resultsJson.isEmpty()) return out;
        try {
            JSONArray arr = new JSONArray(resultsJson);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject r = arr.optJSONObject(i);
                if (r == null) continue;
                String plugin = r.optString("plugin", "");
                String s = r.optString("result", "");
                if (s == null || s.trim().isEmpty()) continue;
                s = s.trim();
                try {
                    JSONArray vals = new JSONArray(s);
                    for (int j = 0; j < vals.length(); j++) {
                        JSONObject v = vals.optJSONObject(j);
                        if (v != null) {
                            v.put("__plugin", plugin);
                            out.add(v);
                        }
                    }
                } catch (Throwable notArray) {
                    try {
                        JSONObject v = new JSONObject(s);
                        v.put("__plugin", plugin);
                        out.add(v);
                    } catch (Throwable ignored) {
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    /** export_options 返回值合并：有插件返回了 opts 就覆盖当前选项串。 */
    public static String mergeOpts(String resultsJson, String current) {
        String cur = current == null ? "" : current;
        try {
            for (JSONObject v : values(resultsJson)) {
                String o = v.optString("opts", "");
                if (!o.isEmpty()) cur = o;
            }
        } catch (Throwable ignored) {
        }
        return cur;
    }

    /** 把 export_grid / export_texture 的返回值整理成给用户看的一行行报告。 */
    public static String report(String... resultsJsons) {
        StringBuilder sb = new StringBuilder();
        if (resultsJsons == null) return "";
        for (String rj : resultsJsons) {
            for (JSONObject v : values(rj)) {
                String plugin = v.optString("__plugin", "?");
                String rep = v.optString("report", "");
                boolean changed = v.optBoolean("changed", false);
                if (!rep.isEmpty()) {
                    sb.append("[插件 ").append(plugin).append("] ").append(rep).append('\n');
                } else if (changed) {
                    sb.append("[插件 ").append(plugin).append("] 已处理导出产物\n");
                }
            }
        }
        return sb.toString();
    }
}
