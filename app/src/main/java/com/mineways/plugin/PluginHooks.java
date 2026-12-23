package com.mineways.plugin;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 插件对宿主「管理类流程」的介入点：插件安装/卸载、崩溃处理、系统权限申请。
 *
 * <p>这些流程原本由宿主独占，现在允许插件通过 {@code script} 里注册的事件钩子参与：
 * <ul>
 *   <li>{@code install_before}：返回 {@code {allow:false,message:"…"}} 可拒绝安装；
 *       返回 {@code {force:true}} 可把本次安装按强制覆盖处理</li>
 *   <li>{@code install_after} / {@code uninstall_after}：安装/卸载完成通知</li>
 *   <li>{@code uninstall_before}：返回 {@code {allow:false}} 可阻止卸载</li>
 *   <li>{@code crash}：未捕获异常时派发（含堆栈摘要），插件可记录 / 上报</li>
 *   <li>{@code permission_before}：申请系统权限前派发，返回
 *       {@code {decision:"allow"|"deny"|"explain", message:"…"}}；
 *       {@code deny} 直接拦下不弹系统框，{@code explain} 先弹说明再申请</li>
 *   <li>{@code permission_result}：权限结果回调</li>
 * </ul>
 *
 * <p><b>安全边界</b>：插件只能「否决 / 解释 / 记录」，不能伪造系统授权结果；
 * 最终是否授予仍由系统决定。所有钩子都受 {@link PluginManager#systemOn()} 与插件启用状态约束。
 */
public final class PluginHooks {

    private PluginHooks() {
    }

    /** 解析同步派发结果里第一个非空对象（按插件顺序）。 */
    private static JSONObject firstVerdict(String resultsJson, String key) {
        try {
            for (JSONObject v : PluginExport.values(resultsJson)) {
                if (v.has(key)) return v;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    // ---------------------------------------------------------------- 安装 / 卸载

    /**
     * 安装前钩子：插件可拒绝或强制覆盖。
     *
     * @return {allow:boolean, force:boolean, message:String}
     */
    public static JSONObject installBefore(Context c, String manifestId, String version) {
        JSONObject out = new JSONObject();
        try {
            out.put("allow", true);
            out.put("force", false);
            out.put("message", "");
        } catch (Throwable ignored) {
        }
        try {
            if (c == null || !PluginManager.systemOn()) return out;
            JSONObject args = new JSONObject();
            args.put("id", manifestId == null ? "" : manifestId);
            args.put("version", version == null ? "" : version);
            String r = PluginExport.dispatchSync(c, "install_before", args);
            for (JSONObject v : PluginExport.values(r)) {
                if (v.has("allow") && !v.optBoolean("allow", true)) {
                    out.put("allow", false);
                    out.put("message", v.optString("message", "已被插件拦截"));
                    return out;
                }
                if (v.optBoolean("force", false)) out.put("force", true);
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    public static void installAfter(Context c, PluginPackage p) {
        try {
            if (c == null || p == null || !PluginManager.systemOn()) return;
            JSONObject args = new JSONObject();
            args.put("id", p.id);
            args.put("version", p.version);
            PluginManager.dispatchEvent(c, "install_after", args.toString());
        } catch (Throwable ignored) {
        }
    }

    public static JSONObject uninstallBefore(Context c, String id) {
        JSONObject out = new JSONObject();
        try {
            out.put("allow", true);
            out.put("message", "");
        } catch (Throwable ignored) {
        }
        try {
            if (c == null || !PluginManager.systemOn()) return out;
            JSONObject args = new JSONObject();
            args.put("id", id == null ? "" : id);
            String r = PluginExport.dispatchSync(c, "uninstall_before", args);
            for (JSONObject v : PluginExport.values(r)) {
                if (v.has("allow") && !v.optBoolean("allow", true)) {
                    out.put("allow", false);
                    out.put("message", v.optString("message", "已被插件拦截"));
                    return out;
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    public static void uninstallAfter(Context c, String id) {
        try {
            if (c == null || !PluginManager.systemOn()) return;
            JSONObject args = new JSONObject();
            args.put("id", id == null ? "" : id);
            PluginManager.dispatchEvent(c, "uninstall_after", args.toString());
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- 崩溃

    /**
     * 崩溃钩子：把异常摘要派发给插件（异步、尽力而为）。宿主原本的崩溃落盘 / 剪贴板 / 透传不变。
     */
    public static void crash(Context c, Throwable t, Thread thread) {
        try {
            if (c == null || t == null || !PluginManager.systemOn()) return;
            JSONObject args = new JSONObject();
            args.put("thread", thread == null ? "?" : thread.getName());
            args.put("type", t.getClass().getName());
            args.put("message", t.getMessage() == null ? "" : t.getMessage());
            StringBuilder sb = new StringBuilder();
            StackTraceElement[] st = t.getStackTrace();
            for (int i = 0; st != null && i < Math.min(st.length, 12); i++) {
                sb.append(st[i].toString()).append('\n');
            }
            args.put("stack", sb.toString());
            PluginManager.dispatchEvent(c, "crash", args.toString());
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- 系统权限

    /**
     * 权限申请前钩子。
     *
     * @return {decision:"allow"|"deny"|"explain", message:String}
     */
    public static JSONObject permissionBefore(Context c, String[] permissions) {
        JSONObject out = new JSONObject();
        try {
            out.put("decision", "allow");
            out.put("message", "");
        } catch (Throwable ignored) {
        }
        try {
            if (c == null || permissions == null || !PluginManager.systemOn()) return out;
            JSONArray arr = new JSONArray();
            for (String p : permissions) arr.put(p);
            JSONObject args = new JSONObject();
            args.put("permissions", arr);
            String r = PluginExport.dispatchSync(c, "permission_before", args);
            for (JSONObject v : PluginExport.values(r)) {
                String d = v.optString("decision", "").trim().toLowerCase();
                if ("deny".equals(d) || "explain".equals(d)) {
                    out.put("decision", d);
                    out.put("message", v.optString("message", ""));
                    return out;
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    public static void permissionResult(Context c, String[] permissions, int[] grantResults) {
        try {
            if (c == null || permissions == null || !PluginManager.systemOn()) return;
            JSONObject args = new JSONObject();
            JSONArray arr = new JSONArray();
            JSONArray res = new JSONArray();
            for (int i = 0; i < permissions.length; i++) {
                arr.put(permissions[i]);
                res.put(grantResults != null && i < grantResults.length
                        ? grantResults[i] : PackageManager.PERMISSION_DENIED);
            }
            args.put("permissions", arr);
            args.put("results", res);
            PluginManager.dispatchEvent(c, "permission_result", args.toString());
        } catch (Throwable ignored) {
        }
    }

    /**
     * 统一权限申请入口：先问插件（deny 拦下 / explain 弹说明 / allow 直接申请），再调系统。
     * 宿主各页面把 {@code requestPermissions(...)} 换成这个即可让插件参与权限流程。
     */
    public static void requestPermission(final Activity act, final String[] permissions, final int requestCode) {
        if (act == null || permissions == null || permissions.length == 0) return;
        try {
            final JSONObject v = permissionBefore(act, permissions);
            String d = v.optString("decision", "allow");
            String msg = v.optString("message", "");
            if ("deny".equals(d)) {
                if (!msg.isEmpty()) {
                    com.mineways.kit.FeedbackKit.alert(act, "权限申请已被插件拦截", msg);
                }
                return;
            }
            if ("explain".equals(d) && !msg.isEmpty()) {
                com.mineways.kit.FeedbackKit.confirm(act, "需要权限", msg, "继续申请", new Runnable() {
                    @Override
                    public void run() {
                        try {
                            act.requestPermissions(permissions, requestCode);
                        } catch (Throwable ignored) {
                        }
                    }
                });
                return;
            }
            act.requestPermissions(permissions, requestCode);
        } catch (Throwable ignored) {
        }
    }
}
