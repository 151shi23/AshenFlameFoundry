package com.mineways.plugin;

import aff.api.NativeBridge;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.util.Log;
import android.webkit.JavascriptInterface;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.mineways.ui.MwViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * {@link NativeBridge} 的宿主实现：把原生插件页的调用转发到 {@link PluginBridge} 的公开 @JavascriptInterface 方法。
 *
 * <p>安全：只允许调用带 {@link JavascriptInterface} 注解的公开方法，方法内部仍按 manifest.permissions
 * 做权限复核（未声明返回 PERM_DENIED）。这样宿主后续给 WebView 插件桥新增的方法会自动对原生页开放，无需改本类。
 */
public final class NativeHostBridge extends NativeBridge {

    private static final String TAG = "NativeHostBridge";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService POOL = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "aff-native-bridge");
        t.setDaemon(true);
        return t;
    });

    private static final Map<String, List<Method>> METHOD_CACHE = new HashMap<>();

    private final Activity act;
    private final PluginPackage pkg;
    private final PluginBridge bridge;
    private volatile ActivityResultLauncher<String> pickLauncher;
    private volatile Callback pendingPick;
    private volatile boolean destroyed;

    public NativeHostBridge(Activity act, PluginPackage pkg) {
        this.act = act;
        this.pkg = pkg;
        this.bridge = new PluginBridge(act, pkg);
    }

    @Override
    public Context context() {
        return act;
    }

    @Override
    public String pluginId() {
        return pkg == null ? "" : pkg.id;
    }

    private static synchronized Method findMethod(String name, int argc) {
        List<Method> list = METHOD_CACHE.get(name);
        if (list == null) {
            list = new ArrayList<>();
            for (Method m : PluginBridge.class.getMethods()) {
                if (m.getName().equals(name) && m.isAnnotationPresent(JavascriptInterface.class)) {
                    list.add(m);
                }
            }
            METHOD_CACHE.put(name, list);
        }
        for (Method m : list) {
            if (m.getParameterTypes().length == argc) return m;
        }
        return null;
    }

    private static Object[] convertArgs(Method m, JSONArray arr) throws Exception {
        Class<?>[] types = m.getParameterTypes();
        Object[] out = new Object[types.length];
        for (int i = 0; i < types.length; i++) {
            Class<?> t = types[i];
            if (t == String.class) {
                Object v = arr.isNull(i) ? "" : arr.opt(i);
                out[i] = v == null ? "" : (v instanceof String ? (String) v : String.valueOf(v));
            } else if (t == boolean.class || t == Boolean.class) {
                out[i] = arr.optBoolean(i, false);
            } else if (t == int.class || t == Integer.class) {
                out[i] = arr.optInt(i, 0);
            } else if (t == long.class || t == Long.class) {
                out[i] = arr.optLong(i, 0L);
            } else if (t == float.class || t == Float.class) {
                out[i] = (float) arr.optDouble(i, 0);
            } else if (t == double.class || t == Double.class) {
                out[i] = arr.optDouble(i, 0);
            } else {
                throw new IllegalArgumentException("unsupported bridge param type: " + t.getSimpleName());
            }
        }
        return out;
    }

    @Override
    public String call(String method, String argsJson) {
        if (method == null || method.trim().isEmpty()) return errJson("NO_METHOD", "method 为空");
        try {
            String json = (argsJson == null || argsJson.trim().isEmpty()) ? "[]" : argsJson.trim();
            JSONArray arr = new JSONArray(json);
            Method m = findMethod(method.trim(), arr.length());
            if (m == null) return errJson("NO_METHOD", "宿主桥无此方法/参数个数不符：" + method);
            Object r = m.invoke(bridge, convertArgs(m, arr));
            return r == null ? "{\"ok\":true}" : String.valueOf(r);
        } catch (InvocationTargetException e) {
            Throwable c = e.getCause() == null ? e : e.getCause();
            return errJson("BRIDGE_ERROR", String.valueOf(c.getMessage()));
        } catch (Throwable t) {
            return errJson("BAD_ARGS", String.valueOf(t.getMessage()));
        }
    }

    @Override
    public void callAsync(final String method, final String argsJson, final Callback cb) {
        POOL.execute(new Runnable() {
            @Override
            public void run() {
                final String out = call(method, argsJson);
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        if (cb == null || destroyed) return;
                        try {
                            cb.onResult(out);
                        } catch (Throwable t) {
                            Log.w(TAG, "async callback error", t);
                        }
                    }
                });
            }
        });
    }

    private static String errJson(String code, String msg) {
        try {
            JSONObject o = new JSONObject();
            o.put("ok", false);
            o.put("code", code);
            o.put("message", msg == null ? "" : msg);
            return o.toString();
        } catch (Throwable t) {
            return "{\"ok\":false,\"code\":\"" + code + "\"}";
        }
    }

    private static String hex(int c) {
        return String.format("#%08X", c & 0xFFFFFFFFL);
    }

    @Override
    public String themeTokens() {
        try {
            JSONObject o = new JSONObject();
            o.put("bg", hex(MwViews.bg(act)));
            o.put("surface", hex(MwViews.surface(act)));
            o.put("surfaceHigh", hex(MwViews.surfaceHigh(act)));
            o.put("text", hex(MwViews.text(act)));
            o.put("text2", hex(MwViews.text2(act)));
            o.put("text3", hex(MwViews.text3(act)));
            o.put("accent", hex(MwViews.accent(act)));
            o.put("onAccent", hex(MwViews.onAccent(act)));
            o.put("hairline", hex(MwViews.hairline(act)));
            o.put("ok", hex(MwViews.ok(act)));
            o.put("warn", hex(MwViews.warn(act)));
            o.put("danger", hex(MwViews.danger(act)));
            o.put("info", hex(MwViews.info(act)));
            o.put("dark", MwViews.isDark(act));
            int sb = 24;
            try {
                int id = act.getResources().getIdentifier("status_bar_height", "dimen", "android");
                if (id > 0) sb = act.getResources().getDimensionPixelSize(id);
            } catch (Throwable ignored) {
            }
            o.put("statusBarPx", sb);
            // 主题包 overlay 与样式槽位对所有 NativePage 统一开放；基础字段仍由宿主提供，
            // 因此没有选中主题包时也能得到完整安全默认值。
            JSONObject ext = PluginThemes.nativeTokens(act);
            java.util.Iterator<String> it = ext.keys();
            while (it.hasNext()) {
                String key = it.next();
                Object value = ext.opt(key);
                if (value != null) o.put(key, value);
            }
            // 导航栏优先使用 styles.nav.bar.bg；没有样式时再退回 surface，避免把宿主的
            // 半透明 surfaceHigh 误当成 WeUI 的不透明 tabbar 背景。
            if (!o.has("navBg") || o.optString("navBg", "").isEmpty()) {
                String navBg = "";
                JSONObject styles = o.optJSONObject("styles");
                JSONObject navStyle = styles == null ? null : styles.optJSONObject("nav.bar");
                if (navStyle != null) navBg = navStyle.optString("bg", "").trim();
                if (navBg.isEmpty()) navBg = o.optString("surface", "");
                if (!navBg.isEmpty()) o.put("navBg", navBg);
            }
            return o.toString();
        } catch (Throwable t) {
            return "{}";
        }
    }

    @Override
    public void toast(final String msg) {
        if (msg == null) return;
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                try {
                    Toast.makeText(act, msg, Toast.LENGTH_SHORT).show();
                } catch (Throwable ignored) {
                }
            }
        });
    }

    @Override
    public void closePage() {
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                try {
                    act.finish();
                } catch (Throwable ignored) {
                }
            }
        });
    }

    @Override
    public void back() {
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                try {
                    act.onBackPressed();
                } catch (Throwable ignored) {
                }
            }
        });
    }

    @Override
    public void openNative(final String target) {
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                try {
                    Class<?> cls = resolveNativeClass(target);
                    if (cls == null || PluginPages.isProtectedTarget(cls.getName())) {
                        toast("该原生页面不存在或受保护");
                        return;
                    }
                    Intent i = new Intent(act, cls);
                    i.putExtra(NativePageHost.EXTRA_BYPASS, true);
                    act.startActivity(i);
                } catch (Throwable t) {
                    toast("打开原生页失败：" + t.getMessage());
                }
            }
        });
    }

    /** 把 target（中心别名 / 简单类名 / 全类名）解析为宿主内受信任 Activity 类。 */
    private Class<?> resolveNativeClass(String target) {
        if (target == null) return null;
        String t = target.trim();
        if (t.isEmpty()) return null;
        String low = t.toLowerCase(java.util.Locale.ROOT);
        String direct = null;
        if (low.equals("jobs") || low.equals("job")) direct = "com.mineways.jobs.JobCenterActivity";
        else if (low.equals("inbox") || low.equals("message")) direct = "com.mineways.InboxActivity";
        else if (low.equals("plugins") || low.equals("plugin")) direct = "com.mineways.plugin.PluginCenterActivity";
        else if (low.equals("storage")) direct = "com.mineways.storage.StorageCenterActivity";
        else if (low.equals("skin")) direct = "com.mineways.ui.skin.SkinActivity";
        if (direct != null) {
            try { return Class.forName(direct); } catch (Throwable ignored) {}
        }
        try {
            if (t.startsWith("com.mineways.") || t.indexOf('.') < 0) {
                String fqcn = t.indexOf('.') >= 0 ? t : "com.mineways." + t;
                PackageInfo pi = act.getPackageManager().getPackageInfo(
                        act.getPackageName(), PackageManager.GET_ACTIVITIES);
                if (pi != null && pi.activities != null) {
                    for (android.content.pm.ActivityInfo ai : pi.activities) {
                        if (ai == null || ai.name == null) continue;
                        if (ai.name.equals(fqcn)
                                || (ai.name.substring(ai.name.lastIndexOf('.') + 1).equalsIgnoreCase(t))) {
                            try { return Class.forName(ai.name); } catch (Throwable ignored) {}
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    @Override
    public void pickDocument(final String mime, final Callback cb) {
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                if (destroyed) return;
                if (!(act instanceof ComponentActivity)) {
                    // 通用兜底：被接管的原生页不都是 ComponentActivity（四个中心 / 部分本地功能页是 Activity）。
                    // 用无界面 Fragment 走 startActivityForResult 并接收结果，任何 Activity 都能调起系统选择器。
                    try {
                        android.app.FragmentManager fm = act.getFragmentManager();
                        PickFragment frag = (PickFragment) fm.findFragmentByTag(TAG_PICK);
                        if (frag == null) {
                            frag = new PickFragment();
                            fm.beginTransaction().add(frag, TAG_PICK).commitAllowingStateLoss();
                            fm.executePendingTransactions();
                        }
                        frag.request(mime, cb);
                    } catch (Throwable t) {
                        Log.w(TAG, "pickDocument(fragment) failed", t);
                        if (cb != null) cb.onResult("{\"ok\":false,\"code\":\"LAUNCH_FAILED\"}");
                    }
                    return;
                }
                try {
                    final Callback previous = pendingPick;
                    pendingPick = cb;
                    if (previous != null) {
                        try { previous.onResult("{\"ok\":false,\"code\":\"REPLACED\"}"); } catch (Throwable ignored) {}
                    }
                    if (pickLauncher == null) {
                        ComponentActivity ca = (ComponentActivity) act;
                        pickLauncher = ca.getActivityResultRegistry().register(
                                "aff.native.pick." + (pkg == null ? "p" : pkg.id) + "." + System.identityHashCode(NativeHostBridge.this),
                                new ActivityResultContracts.GetContent(),
                                new androidx.activity.result.ActivityResultCallback<Uri>() {
                                    @Override
                                    public void onActivityResult(Uri result) {
                                        Callback cur = pendingPick;
                                        pendingPick = null;
                                        if (cur == null) return;
                                        try {
                                            if (result == null) {
                                                cur.onResult("{\"ok\":false,\"code\":\"CANCELLED\"}");
                                            } else {
                                                JSONObject o = new JSONObject();
                                                o.put("ok", true);
                                                o.put("uri", result.toString());
                                                o.put("name", queryDisplayName(act, result));
                                                cur.onResult(o.toString());
                                            }
                                        } catch (Throwable t) {
                                            cur.onResult("{\"ok\":false,\"code\":\"RESULT_ERROR\"}");
                                        }
                                    }
                                });
                    }
                    String mt = (mime == null || mime.trim().isEmpty()) ? "*/*" : mime.trim();
                    pickLauncher.launch(mt);
                } catch (Throwable t) {
                    Log.w(TAG, "pickDocument failed", t);
                    if (cb != null) cb.onResult("{\"ok\":false,\"code\":\"PICK_FAILED\"}");
                }
            }
        });
    }

    private static String queryDisplayName(Activity act, Uri uri) {
        Cursor c = null;
        try {
            c = act.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    String s = c.getString(idx);
                    if (s != null && !s.isEmpty()) return s;
                }
            }
        } catch (Throwable ignored) {
        } finally {
            try { if (c != null) c.close(); } catch (Throwable ignored) {}
        }
        String seg = uri.getLastPathSegment();
        return seg == null ? "文件" : seg;
    }

    @Override
    public String uiSnapshot() {
        return NativeViewProbe.snapshot(act);
    }

    @Override
    public String uiSnapshotAll() {
        return NativeViewProbe.snapshotAll(act);
    }

    @Override
    public String uiImageBase64(String selector) {
        return NativeViewProbe.imageBase64(act, selector);
    }

    @Override
    public boolean uiClick(String selector) {
        return NativeViewProbe.click(act, selector);
    }

    @Override
    public boolean uiLongClick(String selector, int holdMs) {
        return NativeViewProbe.longClick(act, selector, holdMs);
    }

    @Override
    public boolean uiSetText(String selector, String text) {
        return NativeViewProbe.setText(act, selector, text);
    }

    @Override
    public boolean uiSetChecked(String selector, boolean checked) {
        return NativeViewProbe.setChecked(act, selector, checked);
    }

    @Override
    public boolean uiSetProgress(String selector, int progress) {
        return NativeViewProbe.setProgress(act, selector, progress);
    }

    @Override
    public String uiOptions(String selector) {
        return NativeViewProbe.options(act, selector);
    }

    @Override
    public boolean uiSelect(String selector, String value) {
        return NativeViewProbe.select(act, selector, value);
    }

    @Override
    public android.view.View borrowOriginal(String selector) {
        return NativePageHost.borrowOriginal(act, selector);
    }

    @Override
    public boolean returnOriginal(android.view.View view) {
        return NativePageHost.returnOriginal(act, view);
    }

    @Override
    public void returnAllOriginals() {
        NativePageHost.returnAllOriginals(act);
    }

    @Override
    public boolean uiInvoke(String methodName, String arg) {
        return NativeViewProbe.invoke(act, methodName, arg);
    }

    @Override
    public String targetName() {
        return act == null ? "" : act.getClass().getSimpleName();
    }

    public void destroy() {
        destroyed = true;
        pendingPick = null;
        try { bridge.destroy(); } catch (Throwable ignored) {}
        try {
            ActivityResultLauncher<String> l = pickLauncher;
            if (l != null) l.unregister();
        } catch (Throwable ignored) {
        }
        pickLauncher = null;
    }

    private static final String TAG_PICK = "aff.native.pick.fragment";

    /** 无界面 Fragment：给非 ComponentActivity 的被接管页面提供系统文件选择器（通用，不挑 Activity 基类）。 */
    public static final class PickFragment extends android.app.Fragment {
        private static final int REQ = 0x9A31;
        private Callback cb;

        void request(String mime, Callback callback) {
            cb = callback;
            try {
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType((mime == null || mime.trim().isEmpty()) ? "*/*" : mime.trim());
                startActivityForResult(i, REQ);
            } catch (Throwable t) {
                Callback c = cb;
                cb = null;
                if (c != null) c.onResult("{\"ok\":false,\"code\":\"LAUNCH_FAILED\"}");
            }
        }

        @Override
        public void onActivityResult(int requestCode, int resultCode, Intent data) {
            if (requestCode != REQ) {
                super.onActivityResult(requestCode, resultCode, data);
                return;
            }
            Callback c = cb;
            cb = null;
            if (c == null) return;
            try {
                Uri u = (data == null || resultCode != Activity.RESULT_OK) ? null : data.getData();
                if (u == null) {
                    c.onResult("{\"ok\":false,\"code\":\"CANCELLED\"}");
                } else {
                    JSONObject o = new JSONObject();
                    o.put("ok", true);
                    o.put("uri", u.toString());
                    o.put("name", queryDisplayName(getActivity(), u));
                    c.onResult(o.toString());
                }
            } catch (Throwable t) {
                c.onResult("{\"ok\":false,\"code\":\"RESULT_ERROR\"}");
            }
        }
    }
}
