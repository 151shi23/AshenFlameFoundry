package com.mineways.plugin;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.IBinder;

import java.io.File;
import java.lang.reflect.Method;

/**
 * :plugin 进程内宿主服务：加载带 dex/so 的原生插件并在独立进程执行。
 *
 * <p>插件入口类（manifest.native.service）需提供 {@code public static String invoke(String method, String args)}。
 * 宿主侧通过 {@link PluginNative#call} 绑定并发起调用；崩溃只影响 :plugin 进程，不拖垮主应用。
 */
public class PluginProcessService extends Service {

    public static final String EXTRA_ID = "plugin_id";
    private static final String[] DEX_NAMES = {"classes.dex", "plugin.dex"};
    private boolean loaded = false;
    private boolean extLoaded = false;

    @Override
    public IBinder onBind(Intent intent) {
        final String id = intent == null ? null : intent.getStringExtra(EXTRA_ID);
        return new IPluginHost.Stub() {
            @Override
            public String invoke(String method, String args) {
                return callPlugin(id, method, args);
            }
        };
    }

    private String callPlugin(String id, String method, String args) {
        try {
            if (id == null || id.isEmpty()) return "ERROR: missing plugin id";
            Context ctx = getApplicationContext();
            File dir = new File(new File(ctx.getFilesDir(), "plugins"), PluginManifest.flagId(id));
            File mf = new File(dir, "manifest.json");
            if (!mf.exists()) return "ERROR: plugin not installed";
            PluginManifest m = PluginManifest.parse(new String(
                    PluginInstaller.readEntry(new java.io.FileInputStream(mf), 1024 * 1024), "UTF-8"));
            if (m.nativeService == null || m.nativeService.isEmpty()) return "ERROR: not a native plugin";
            // 云控 / 本地开关硬约束：插件被停用、被云控下架或总开关关闭时，原生入口同样拒绝执行。
            try {
                PluginManager mgr = PluginManager.get(ctx);
                PluginPackage pkg = mgr.find(id);
                if (pkg == null || !mgr.enabled(pkg)) {
                    return "ERROR: DISABLED";
                }
            } catch (Throwable ignored) {
            }

            StringBuilder dexPaths = new StringBuilder();
            File[] files = dir.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (f.isFile() && f.getName().endsWith(".dex")) {
                        if (dexPaths.length() > 0) dexPaths.append(':');
                        dexPaths.append(f.getAbsolutePath());
                    }
                }
            }
            for (String dn : DEX_NAMES) {
                File d = new File(dir, dn);
                if (d.exists() && dexPaths.indexOf(d.getAbsolutePath()) < 0) {
                    if (dexPaths.length() > 0) dexPaths.append(':');
                    dexPaths.append(d.getAbsolutePath());
                }
            }
            if (dexPaths.length() == 0) return "ERROR: plugin has no dex";
            File opt = new File(ctx.getCacheDir(), "plugin_dex");
            if (!opt.exists()) opt.mkdirs();
            File libDir = new File(dir, "lib");
            PluginClassLoader cl = new PluginClassLoader(dexPaths.toString(), opt.getAbsolutePath(),
                    libDir.getAbsolutePath(), getClassLoader());
            Class<?> cls = Class.forName(m.nativeService, true, cl);
            // v2：类可提供 onProvideSlots() / onRegisterServices()，首次加载时登记扩展点与服务
            try {
                if (!extLoaded) {
                    extLoaded = true;
                    try {
                        Method ps = cls.getDeclaredMethod("onProvideSlots");
                        ps.setAccessible(true);
                        Object r = ps.invoke(null);
                        org.json.JSONArray arr = new org.json.JSONArray(String.valueOf(r == null ? "[]" : r));
                        for (int i = 0; i < arr.length(); i++) {
                            org.json.JSONObject o = arr.optJSONObject(i);
                            if (o == null) continue;
                            PluginExt.Entry e = new PluginExt.Entry();
                            e.pluginId = id;
                            e.point = o.optString("point", o.optString("slot", ""));
                            e.id = o.optString("id", "n" + i);
                            e.title = o.optString("title", m.name);
                            e.desc = o.optString("desc", "");
                            e.action = o.optString("action", "open:page");
                            e.url = o.optString("url", "");
                            PluginExt.register(e);
                        }
                    } catch (NoSuchMethodException ignored) {
                    }
                    try {
                        Method rs = cls.getDeclaredMethod("onRegisterServices");
                        rs.setAccessible(true);
                        Object r = rs.invoke(null);
                        org.json.JSONArray arr = new org.json.JSONArray(String.valueOf(r == null ? "[]" : r));
                        for (int i = 0; i < arr.length(); i++) {
                            String name = arr.optString(i, "");
                            if (!name.isEmpty()) PluginServices.register(id, name);
                        }
                    } catch (NoSuchMethodException ignored) {
                    }
                }
            } catch (Throwable ignored) {
            }
            String mth = method == null ? "" : method;
            String a = args == null ? "" : args;
            // v2 生命周期：类若提供 onEvent(String event, String args)，事件优先走它；
            // 首次加载时若提供 onLoad()，先调一次。两者都没有则退回 v1 的 invoke。
            try {
                if (!loaded) {
                    loaded = true;
                    try {
                        Method onLoad = cls.getDeclaredMethod("onLoad");
                        onLoad.setAccessible(true);
                        onLoad.invoke(null);
                    } catch (NoSuchMethodException ignored) {
                    }
                }
                if (mth.startsWith("event:")) {
                    try {
                        Method onEvent = cls.getDeclaredMethod("onEvent", String.class, String.class);
                        onEvent.setAccessible(true);
                        Object r = onEvent.invoke(null, mth.substring(6), a);
                        return r == null ? "" : String.valueOf(r);
                    } catch (NoSuchMethodException ignored) {
                    }
                }
            } catch (Throwable t) {
                return "ERROR: " + t.getClass().getSimpleName() + ": " + t.getMessage();
            }
            Method inv = cls.getDeclaredMethod("invoke", String.class, String.class);
            inv.setAccessible(true);
            Object r = inv.invoke(null, mth, a);
            return r == null ? "" : String.valueOf(r);
        } catch (Throwable t) {
            Throwable c = t.getCause() != null ? t.getCause() : t;
            return "ERROR: " + c.getClass().getSimpleName() + ": " + c.getMessage();
        }
    }
}
