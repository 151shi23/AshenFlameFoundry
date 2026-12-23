package com.mineways.plugin;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 宿主进程内的插件 JS 运行时（隐藏 WebView，不显示界面）。
 *
 * <p>解决"JS 只能跑在插件自己的页面里"的问题：插件可以把脚本交给宿主执行，
 * 用于主题计算（返回令牌 JSON）、事件钩子（on('export_after', fn)）与服务注册。
 *
 * <p>运行时提供全局 {@code AFF}：
 * <ul>
 *   <li>{@code AFF.on(event, fn)} / {@code AFF.off(event)} —— 订阅宿主事件</li>
 *   <li>{@code AFF.log / AFF.toast / AFF.info() / AFF.theme()}</li>
 *   <li>{@code AFF.registerService(name, fn)} / {@code AFF.callService(name, args)}</li>
 * </ul>
 * 脚本本身由清单 {@code script} 字段指定（相对插件根目录），加载后执行一次。
 *
 * <p><b>云控约束</b>：宿主在每次 eval / 事件派发前都会检查插件是否启用
 * （{@link PluginManager#enabled(PluginPackage)}）；被云控停用、下架或总开关关闭时，
 * 运行时立即销毁，不再执行任何插件脚本。
 */
public final class PluginScript {

    private static final Map<String, PluginScript> INSTANCES = new HashMap<>();
    private static final long EVAL_TIMEOUT_MS = 5000;

    private final Context app;
    private final String pluginId;
    private WebView web;
    private volatile boolean ready;
    private volatile boolean loading;

    private PluginScript(Context c, PluginPackage p) {
        this.app = c.getApplicationContext();
        this.pluginId = p.id;
    }

    public static PluginScript get(Context c, PluginPackage p) {
        synchronized (INSTANCES) {
            PluginScript s = INSTANCES.get(p.id);
            if (s == null) {
                s = new PluginScript(c, p);
                INSTANCES.put(p.id, s);
            }
            return s;
        }
    }

    /**
     * 唤醒插件脚本运行时（不执行任何具体调用）：让带 script 的插件把
     * {@code AFF.defineSetting(...)} / {@code AFF.registerService(...)} / {@code AFF.provide(...)}
     * 这些"加载时登记"的东西先登记一遍，插件设置页 / 服务调用才看得到它们。
     */
    public static void wake(Context c, PluginPackage p) {
        try {
            if (c == null || p == null || p.manifest == null) return;
            if (p.manifest.script == null || p.manifest.script.isEmpty()) return;
            PluginManager mgr = PluginManager.get(c);
            // 只要求插件存在且总开关打开：停用的插件进设置页时也允许唤醒脚本登记设置项（值仍可查看）
            if (!PluginManager.systemOn()) return;
            PluginScript s = PluginScript.get(c, p);
            if (s.ready) return;
            CountDownLatch l = new CountDownLatch(1);
            if (!s.ensure(p, l)) {
                try {
                    l.await(3, TimeUnit.SECONDS);
                } catch (InterruptedException ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** 停用/卸载/云控下架时调用：销毁运行时，之后任何调用都会被拒绝。 */
    public static void invalidate(String id) {
        PluginScript s;
        synchronized (INSTANCES) {
            s = INSTANCES.remove(id);
        }
        if (s != null) s.destroy();
    }

    private void destroy() {
        runOnMain(new Runnable() {
            @Override
            public void run() {
                ready = false;
                loading = false;
                if (web != null) {
                    try {
                        web.destroy();
                    } catch (Throwable ignored) {
                    }
                    web = null;
                }
            }
        });
    }

    private static void runOnMain(Runnable r) {
        if (Looper.myLooper() == Looper.getMainLooper()) r.run();
        else new Handler(Looper.getMainLooper()).post(r);
    }

    /** 当前插件是否仍被允许执行脚本（云控 / 本地开关 / 黑名单统一走 PluginManager.enabled）。 */
    private boolean allowed() {
        try {
            PluginManager mgr = PluginManager.get(app);
            PluginPackage p = mgr.find(pluginId);
            return p != null && mgr.enabled(p);
        } catch (Throwable t) {
            return false;
        }
    }

    /** 把插件清单里的 script 文件内容读出来（≤ 512 KB）。 */
    private String readScript(PluginPackage p, String rel) {
        try {
            File dir = PluginManager.get(app).pluginDir(p);
            File f = new File(dir, PluginManifest.cleanRel(rel));
            if (!f.exists()) return "";
            byte[] b = PluginInstaller.readEntry(new FileInputStream(f), 512 * 1024);
            return b == null ? "" : new String(b, "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    /** 懒加载：首次调用时创建隐藏 WebView、注入引导页并执行插件脚本。 */
    private boolean ensure(final PluginPackage p, final CountDownLatch latch) {
        if (ready) return true;
        if (!allowed()) return false;
        if (loading) return false;
        loading = true;
        runOnMain(new Runnable() {
            @Override
            public void run() {
                try {
                    web = new WebView(app);
                    WebSettings st = web.getSettings();
                    st.setJavaScriptEnabled(true);
                    st.setAllowFileAccess(true);
                    st.setDomStorageEnabled(false);
                    web.setWebViewClient(new WebViewClient());
                    web.addJavascriptInterface(new Host(app, pluginId), "AFFHost");
                    web.loadDataWithBaseURL("https://aff.plugin.local/", BOOTSTRAP, "text/html", "utf-8", null);
                    web.evaluateJavascript(
                            "window.addEventListener('load',function(){try{window.__affReady=true;}catch(e){}});",
                            null);
                    String js = readScript(p, p.manifest == null ? "" : p.manifest.script);
                    if (!js.isEmpty()) {
                        // 脚本包一层 try/catch，报错只写日志，不打断宿主
                        String wrapped = "(function(){try{\n" + js + "\n}catch(e){AFFHost.log('script error: '+e);}})();";
                        web.evaluateJavascript(wrapped, null);
                    }
                    ready = true;
                } catch (Throwable t) {
                    ready = false;
                } finally {
                    loading = false;
                    if (latch != null) latch.countDown();
                }
            }
        });
        return ready;
    }

    /**
     * 同步执行一段 JS，返回字符串结果（已去掉 JSON 引号）。
     * 插件被云控停用或未安装时返回 null。
     */
    public String eval(PluginPackage p, String js) {
        if (p == null || js == null) return null;
        if (!allowed()) {
            invalidate(pluginId);
            return null;
        }
        if (!ready) {
            CountDownLatch l = new CountDownLatch(1);
            boolean ok = ensure(p, l);
            if (!ok) {
                try {
                    l.await(2, TimeUnit.SECONDS);
                } catch (InterruptedException ignored) {
                }
                if (!ready) return null;
            }
        }
        final CountDownLatch done = new CountDownLatch(1);
        final AtomicReference<String> out = new AtomicReference<>(null);
        runOnMain(new Runnable() {
            @Override
            public void run() {
                try {
                    if (web != null) {
                        web.evaluateJavascript(js, new android.webkit.ValueCallback<String>() {
                            @Override
                            public void onReceiveValue(String v) {
                                out.set(v);
                                done.countDown();
                            }
                        });
                    } else {
                        done.countDown();
                    }
                } catch (Throwable t) {
                    done.countDown();
                }
            }
        });
        try {
            done.await(EVAL_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (InterruptedException ignored) {
        }
        String v = out.get();
        if (v == null) return null;
        if (v.startsWith("\"") && v.endsWith("\"") && v.length() >= 2) {
            try {
                return new org.json.JSONTokener(v).nextValue().toString();
            } catch (Throwable ignored) {
            }
        }
        return v;
    }

    /** 主题脚本：执行 theme.js，要求它返回一个令牌对象（通过 AFF.themeTokens()）。 */
    public JSONObject evalThemeTokens(PluginPackage p, String rel) {
        if (p == null) return null;
        if (!allowed()) {
            invalidate(pluginId);
            return null;
        }
        String js = readScript(p, rel);
        if (js.isEmpty()) return null;
        if (!ready) {
            CountDownLatch l = new CountDownLatch(1);
            ensure(p, l);
            try {
                l.await(2, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
            }
        }
        String code = "(function(){try{\n" + js + "\n;return JSON.stringify((typeof AFF!=='undefined'&&AFF.themeTokens)?AFF.themeTokens():{});}catch(e){return JSON.stringify({__error:String(e)});}})()";
        String r = eval(p, code);
        if (r == null || r.isEmpty()) return null;
        try {
            return new JSONObject(r);
        } catch (Throwable t) {
            return null;
        }
    }

    /** 把事件派发给所有已启用、带 script 的插件的 JS 运行时。 */
    public static void dispatchEvent(final Context c, final String event, final String args) {
        try {
            if (c == null || !PluginManager.systemOn()) return;
            final Context app = c.getApplicationContext();
            final PluginManager mgr = PluginManager.get(app);
            for (final PluginPackage p : mgr.enabledList()) {
                if (p.manifest == null || p.manifest.script == null || p.manifest.script.isEmpty()) continue;
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            PluginScript s = PluginScript.get(app, p);
                            if (!s.allowed()) {
                                invalidate(p.id);
                                return;
                            }
                            s.eval(p, "window.__affEvent && window.__affEvent(" + JSONObject.quote(event) + "," + JSONObject.quote(args == null ? "" : args) + ");");
                        } catch (Throwable ignored) {
                        }
                    }
                }, "plugin-js-event").start();
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * 同步事件派发：按插件顺序逐个执行处理函数并等它跑完，返回每个插件的返回值汇总。
     * 用于导出管线这种「插件必须跑完宿主才能继续」的时机（export_options / export_grid / export_texture）。
     *
     * @return JSON 数组字符串，每项 {@code {"plugin":"id","result":"…"}}
     */
    public static String dispatchEventSync(final Context c, final String event, final String args) {
        org.json.JSONArray out = new org.json.JSONArray();
        try {
            if (c == null || !PluginManager.systemOn()) return out.toString();
            final Context app = c.getApplicationContext();
            final PluginManager mgr = PluginManager.get(app);
            for (final PluginPackage p : mgr.enabledList()) {
                if (p.manifest == null || p.manifest.script == null || p.manifest.script.isEmpty()) continue;
                try {
                    PluginScript s = PluginScript.get(app, p);
                    if (!s.allowed()) {
                        invalidate(p.id);
                        continue;
                    }
                    String r = s.eval(p, "window.__affDispatch && window.__affDispatch("
                            + JSONObject.quote(event) + "," + JSONObject.quote(args == null ? "" : args) + ");");
                    JSONObject o = new JSONObject();
                    o.put("plugin", p.id);
                    o.put("result", r == null ? "" : r);
                    out.put(o);
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        return out.toString();
    }

    /** 给插件页/宿主用的 JS 桥：AFFHost.*。 */
    public static final class Host {
        private final Context app;
        private final String pluginId;

        Host(Context app, String pluginId) {
            this.app = app;
            this.pluginId = pluginId;
        }

        private boolean ok() {
            try {
                PluginManager mgr = PluginManager.get(app);
                PluginPackage p = mgr.find(pluginId);
                return p != null && mgr.enabled(p);
            } catch (Throwable t) {
                return false;
            }
        }

        @JavascriptInterface
        public void log(String msg) {
            try {
                android.util.Log.i("MwPlugin:" + pluginId, String.valueOf(msg));
            } catch (Throwable ignored) {
            }
        }

        @JavascriptInterface
        public void toast(final String msg) {
            if (!ok()) return;
            try {
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            android.widget.Toast.makeText(app, String.valueOf(msg), android.widget.Toast.LENGTH_SHORT).show();
                        } catch (Throwable ignored) {
                        }
                    }
                });
            } catch (Throwable ignored) {
            }
        }

        @JavascriptInterface
        public String info() {
            try {
                PluginPackage p = PluginManager.get(app).find(pluginId);
                JSONObject o = new JSONObject();
                o.put("ok", true);
                o.put("id", pluginId);
                o.put("name", p == null ? "" : p.name);
                o.put("version", p == null ? "" : p.version);
                return o.toString();
            } catch (Throwable t) {
                return "{\"ok\":false}";
            }
        }

        @JavascriptInterface
        public String theme() {
            try {
                JSONObject o = new JSONObject();
                o.put("dark", com.mineways.ui.MwTokens.INSTANCE.isDark());
                return o.toString();
            } catch (Throwable t) {
                return "{}";
            }
        }

        @JavascriptInterface
        public void provide(String point, String id, String title, String desc) {
            provide2(point, id, title, desc, null);
        }

        /** provide 的扩展版：带组件 JSON（声明式组件）与图标规格（SVG / 图片 / URL）。 */
        @JavascriptInterface
        public void provide2(String point, String id, String title, String desc, String componentJson) {
            if (!ok()) return;
            try {
                PluginExt.Entry e = new PluginExt.Entry();
                e.pluginId = pluginId;
                e.point = String.valueOf(point);
                e.id = String.valueOf(id);
                e.title = String.valueOf(title);
                e.desc = String.valueOf(desc);
                e.action = (componentJson != null && !componentJson.isEmpty()) ? "component" : "open:page";
                if (componentJson != null && !componentJson.isEmpty()) e.json = componentJson;
                PluginExt.register(e);
            } catch (Throwable ignored) {
            }
        }

        @JavascriptInterface
        public void registerService(String name) {
            if (!ok()) return;
            PluginServices.register(pluginId, name);
        }

        @JavascriptInterface
        public String callService(String name, String args) {
            if (!ok()) return "{\"ok\":false,\"code\":\"DISABLED\"}";
            return PluginServices.call(app, name, args);
        }

        // ------------------------------------------------------------ 设置项

        @JavascriptInterface
        public String getSetting(String key, String def) {
            if (!ok()) return def;
            return PluginSettings.get(app, pluginId, String.valueOf(key), def);
        }

        @JavascriptInterface
        public void setSetting(String key, String value) {
            if (!ok()) return;
            PluginSettings.set(app, pluginId, String.valueOf(key), String.valueOf(value));
        }

        @JavascriptInterface
        public void defineSetting(String json) {
            if (!ok()) return;
            PluginSettings.defineFromJs(pluginId, String.valueOf(json));
        }

        // ------------------------------------------------------------ 导出沙箱文件

        @JavascriptInterface
        public String readFile(String path) {
            if (!ok() || !PluginExport.allow(app, pluginId, path)) return null;
            try {
                File f = new File(String.valueOf(path).trim());
                if (!f.isFile() || f.length() > 16L * 1024 * 1024) return null;
                byte[] b = PluginInstaller.readEntry(new FileInputStream(f), 16 * 1024 * 1024);
                return b == null ? null : new String(b, "UTF-8");
            } catch (Throwable t) {
                return null;
            }
        }

        @JavascriptInterface
        public boolean writeFile(String path, String content) {
            if (!ok() || !PluginExport.allow(app, pluginId, path)) return false;
            try {
                File f = new File(String.valueOf(path).trim());
                File parent = f.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();
                java.io.FileOutputStream fo = new java.io.FileOutputStream(f, false);
                try {
                    fo.write((content == null ? "" : content).getBytes("UTF-8"));
                } finally {
                    try {
                        fo.close();
                    } catch (Throwable ignored) {
                    }
                }
                return true;
            } catch (Throwable t) {
                return false;
            }
        }

        @JavascriptInterface
        public boolean writeBase64(String path, String b64) {
            if (!ok() || !PluginExport.allow(app, pluginId, path)) return false;
            try {
                String s = b64 == null ? "" : b64.trim();
                int comma = s.indexOf(',');
                if (s.startsWith("data:") && comma > 0) s = s.substring(comma + 1);
                byte[] data = android.util.Base64.decode(s, android.util.Base64.DEFAULT);
                File f = new File(String.valueOf(path).trim());
                File parent = f.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();
                java.io.FileOutputStream fo = new java.io.FileOutputStream(f, false);
                try {
                    fo.write(data);
                } finally {
                    try {
                        fo.close();
                    } catch (Throwable ignored) {
                    }
                }
                return true;
            } catch (Throwable t) {
                return false;
            }
        }

        @JavascriptInterface
        public String listFiles(String path) {
            org.json.JSONArray out = new org.json.JSONArray();
            if (!ok() || !PluginExport.allow(app, pluginId, path)) return out.toString();
            try {
                File d = new File(String.valueOf(path).trim());
                File[] fs = d.listFiles();
                if (fs != null) {
                    for (File f : fs) out.put(f.getName());
                }
            } catch (Throwable ignored) {
            }
            return out.toString();
        }

        @JavascriptInterface
        public boolean exists(String path) {
            if (!ok() || !PluginExport.allow(app, pluginId, path)) return false;
            try {
                return new File(String.valueOf(path).trim()).exists();
            } catch (Throwable t) {
                return false;
            }
        }
    }

    /** 引导页：定义全局 AFF 与事件分发入口。 */
    private static final String BOOTSTRAP =
            "<!doctype html><html><head><meta charset=\"utf-8\"><script>\n"
            + "window.AFF = {\n"
            + "  _handlers: {}, _svc: {},\n"
            + "  on: function(ev, fn) { (this._handlers[ev] = this._handlers[ev] || []).push(fn); },\n"
            + "  off: function(ev) { delete this._handlers[ev]; },\n"
            + "  log: function(m) { try { AFFHost.log(String(m)); } catch (e) {} },\n"
            + "  toast: function(m) { try { AFFHost.toast(String(m)); } catch (e) {} },\n"
            + "  info: function() { try { return JSON.parse(AFFHost.info()); } catch (e) { return {}; } },\n"
            + "  theme: function() { try { return JSON.parse(AFFHost.theme()); } catch (e) { return {}; } },\n"
            + "  provide: function(point, id, title, desc) { try { AFFHost.provide(String(point), String(id), String(title || ''), String(desc || '')); } catch (e) {} },\n"
            + "  provideComponent: function(point, id, title, desc, comp) { try { AFFHost.provide2(String(point), String(id), String(title || ''), String(desc || ''), typeof comp === 'string' ? comp : JSON.stringify(comp)); } catch (e) {} },\n"
            + "  registerService: function(name, fn) { this._svc[name] = fn; try { AFFHost.registerService(String(name)); } catch (e) {} },\n"
            + "  callService: function(name, args) { try { return AFFHost.callService(String(name), args == null ? '' : String(args)); } catch (e) { return '{\"ok\":false}'; } },\n"
            + "  getSetting: function(k, d) { try { return String(AFFHost.getSetting(String(k), d == null ? '' : String(d))); } catch (e) { return d == null ? '' : String(d); } },\n"
            + "  setSetting: function(k, v) { try { AFFHost.setSetting(String(k), String(v)); } catch (e) {} },\n"
            + "  defineSetting: function(def) { try { AFFHost.defineSetting(typeof def === 'string' ? def : JSON.stringify(def)); } catch (e) {} },\n"
            + "  readFile: function(p) { try { return AFFHost.readFile(String(p)); } catch (e) { return null; } },\n"
            + "  writeFile: function(p, s) { try { return AFFHost.writeFile(String(p), String(s)) === true; } catch (e) { return false; } },\n"
            + "  writeBase64: function(p, b) { try { return AFFHost.writeBase64(String(p), String(b)) === true; } catch (e) { return false; } },\n"
            + "  listFiles: function(p) { try { return JSON.parse(AFFHost.listFiles(String(p))); } catch (e) { return []; } },\n"
            + "  exists: function(p) { try { return AFFHost.exists(String(p)) === true; } catch (e) { return false; } }\n"
            + "};\n"
            + "window.__affDispatch = function(ev, args) {\n"
            + "  var h = AFF._handlers[ev]; if (!h || !h.length) return '';\n"
            + "  var out = [];\n"
            + "  for (var i = 0; i < h.length; i++) {\n"
            + "    try { var r = h[i](args); if (r !== undefined && r !== null) out.push(r); } catch (e) { AFF.log('handler error: ' + e); }\n"
            + "  }\n"
            + "  return out.length ? JSON.stringify(out) : '';\n"
            + "};\n"
            + "window.__affEvent = function(ev, args) {\n"
            + "  var h = AFF._handlers[ev]; if (!h) return;\n"
            + "  for (var i = 0; i < h.length; i++) { try { h[i](args); } catch (e) { AFF.log('handler error: ' + e); } }\n"
            + "};\n"
            + "window.__affServiceCall = function(name, args) {\n"
            + "  var f = AFF._svc && AFF._svc[name]; if (!f) return JSON.stringify({ok:false,code:'NO_SERVICE'});\n"
            + "  try { return JSON.stringify({ok:true,value:f(args)}); } catch (e) { return JSON.stringify({ok:false,code:'ERROR',message:String(e)}); }\n"
            + "};\n"
            + "window.__affHasService = function(name) { return !!(AFF._svc && AFF._svc[name]); };\n"
            + "</script></head><body></body></html>";
}
