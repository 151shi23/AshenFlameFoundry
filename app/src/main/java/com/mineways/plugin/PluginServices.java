package com.mineways.plugin;

import android.content.Context;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/**
 * 插件服务注册表：插件把自己的能力注册成具名服务，其它插件或宿主可以按名字调用。
 *
 * <p>这是"扩展点"三件套（事件 / 服务 / 插槽）里的服务层：
 * 宿主功能不需要知道是哪个插件提供的，只按服务名消费。
 *
 * <p>服务名建议带命名空间，如 {@code export.postprocess}、{@code myplugin.stats}。
 * 同一服务名后注册的覆盖先注册的。调用前会校验提供者插件是否仍启用（云控停用即失效）。
 */
public final class PluginServices {

    private static final Map<String, String> OWNER = new HashMap<>();

    private PluginServices() {
    }

    /** 由插件 JS 运行时（AFF.registerService）调用：登记服务名 -> 提供者插件。 */
    public static void register(String pluginId, String name) {
        if (pluginId == null || name == null || name.isEmpty()) return;
        synchronized (OWNER) {
            OWNER.put(name, pluginId);
        }
    }

    /** 插件被停用/卸载/云控下架时清掉它的所有服务。 */
    public static void unregisterPlugin(String pluginId) {
        if (pluginId == null) return;
        synchronized (OWNER) {
            OWNER.entrySet().removeIf(e -> pluginId.equals(e.getValue()));
        }
    }

    public static String ownerOf(String name) {
        synchronized (OWNER) {
            return OWNER.get(name);
        }
    }

    /**
     * 调用一个服务：找到提供者插件，按其形态（JS / 原生）转发调用。
     *
     * @return JSON 字符串；失败返回 {@code {"ok":false,"code":"..."}}
     */
    public static String call(Context c, String name, String args) {
        try {
            if (c == null || name == null || name.isEmpty()) return "{\"ok\":false,\"code\":\"BAD_ARGS\"}";
            if (!PluginManager.systemOn()) return "{\"ok\":false,\"code\":\"DISABLED\"}";
            String owner = ownerOf(name);
            if (owner == null) {
                // 懒加载兜底：脚本插件可能还没被唤醒（服务在脚本顶层注册），逐个查一次。
                try {
                    PluginManager mgr0 = PluginManager.get(c);
                    for (PluginPackage q : mgr0.enabledList()) {
                        if (q.manifest == null || q.manifest.script == null || q.manifest.script.isEmpty()) continue;
                        try {
                            String has = PluginScript.get(c, q).eval(q,
                                    "window.__affHasService ? window.__affHasService("
                                            + JSONObject.quote(name) + ") : false;");
                            if ("true".equals(has)) {
                                owner = q.id;
                                break;
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
            if (owner == null) return "{\"ok\":false,\"code\":\"NO_SERVICE\"}";
            PluginManager mgr = PluginManager.get(c);
            PluginPackage p = mgr.find(owner);
            if (p == null || !mgr.enabled(p)) return "{\"ok\":false,\"code\":\"DISABLED\"}";
            if (p.manifest != null && p.manifest.nativeService != null && !p.manifest.nativeService.isEmpty()) {
                return PluginNative.call(c, p.id, "service:" + name, args == null ? "" : args);
            }
            PluginScript s = PluginScript.get(c, p);
            String r = s.eval(p, "window.__affServiceCall && window.__affServiceCall("
                    + JSONObject.quote(name) + "," + JSONObject.quote(args == null ? "" : args) + ");");
            return r == null ? "{\"ok\":false,\"code\":\"NO_RUNTIME\"}" : r;
        } catch (Throwable t) {
            return "{\"ok\":false,\"code\":\"ERROR\",\"message\":" + JSONObject.quote(String.valueOf(t.getMessage())) + "}";
        }
    }
}
