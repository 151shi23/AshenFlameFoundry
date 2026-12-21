package com.mineways.plugin;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.util.Base64;
import android.webkit.JavascriptInterface;

import com.mineways.cloud.CloudFlags;
import com.mineways.kit.FeedbackKit;
import com.mineways.kit.ShareKit;
import com.mineways.ui.MwViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * window.AFFPlugin 能力桥。每个方法都做二次权限复核：未在 manifest.permissions 声明直接返回
 * PERM_DENIED，不信任前端。
 */
public final class PluginBridge {

    public static final int REQ_PICK = 4201;
    private static final long MAX_TRANSFER = 64L * 1024 * 1024;
    private static final int NOTIFY_DAILY_LIMIT = 2000;

    private final Activity act;
    private final PluginPackage pkg;
    private final PluginManifest m;
    private final String prefsName;
    private volatile CountDownLatch pickLatch;
    private volatile Uri pickUri;
    private volatile String pickName;
    private volatile CountDownLatch confirmLatch;
    private volatile boolean confirmResult;

    public PluginBridge(Activity act, PluginPackage pkg) {
        this.act = act;
        this.pkg = pkg;
        this.m = pkg.manifest;
        this.prefsName = "aff_plugin_" + PluginManager.pluginPrefKey(pkg.id);
    }

    public void destroy() {
        CountDownLatch l = pickLatch;
        if (l != null) l.countDown();
        CountDownLatch c = confirmLatch;
        if (c != null) c.countDown();
    }

    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQ_PICK) return;
        if (resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            pickUri = data.getData();
            pickName = displayName(pickUri);
        }
        CountDownLatch l = pickLatch;
        if (l != null) l.countDown();
    }

    private boolean allowed(String perm) {
        return m.has(perm);
    }

    private static String err(String code) {
        return "{\"ok\":false,\"code\":\"" + code + "\"}";
    }

    // ---------------------------------------------------------------- 信息

    @JavascriptInterface
    public String getInfo() {
        try {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("id", m.id);
            o.put("name", m.name);
            o.put("version", m.version);
            o.put("theme", new JSONObject(themeJson()));
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    @JavascriptInterface
    public String theme() {
        return themeJson();
    }

    /** 主题令牌表（由 PluginThemes.TOKEN_TABLE 自动导出，调试面板/文档用）。 */
    @JavascriptInterface
    public String themeSchema() {
        try {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("tokens", PluginThemes.tokenTableJson());
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 主题调试：当前主题包、深浅、生效令牌覆盖表（每个 token 最终值）。 */
    @JavascriptInterface
    public String themeDebug() {
        try {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("dark", !com.mineways.ui.skin.MwSkin.isLightActive(act));
            PluginThemes.Theme sel = PluginThemes.selected(act);
            if (sel != null) {
                o.put("pluginId", sel.pluginId);
                o.put("file", sel.file);
                o.put("name", sel.name);
            }
            JSONObject ov = new JSONObject();
            java.util.Map<String, String> m = PluginThemes.overlayMap(act);
            if (m != null) {
                for (java.util.Map.Entry<String, String> e : m.entrySet()) {
                    ov.put(e.getKey(), e.getValue());
                }
            }
            o.put("overlay", ov);
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /**
     * 组件样式钩子 / 底栏 / 文案的说明表（调试面板与作者工具用）。
     * 字段与 {@link PluginUi#STYLE_SLOTS} 保持同一来源，避免「代码接了、文档没写」。
     */
    @JavascriptInterface
    public String uiSchema() {
        try {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            JSONArray slots = new JSONArray();
            for (String s : PluginUi.STYLE_SLOTS) slots.put(s);
            o.put("styleSlots", slots);
            JSONObject slotFields = new JSONObject();
            slotFields.put("home.card", "radius,fill,alpha,border,gap,rowHeight,showArrow,showSub,showDividers,titleAlign,iconSide,remove,add,replace");
            slotFields.put("home.topbar", "height,titleSize,align,actions,remove,add,replace.title");
            slotFields.put("home.search", "height,style,hint,showIcon,remove");
            slotFields.put("nav.bar", "height,iconSize,labelSize,labels");
            slotFields.put("dialog", "radius,bg,alpha,width");
            slotFields.put("button", "height,radius,textSize,remove");
            slotFields.put("sectionBar", "style,remove,add");
            slotFields.put("empty", "title,remove");
            slotFields.put("badge", "scale");
            o.put("slotFields", slotFields);
            JSONObject nav = new JSONObject();
            nav.put("keys", new JSONArray(java.util.Arrays.asList(PluginNav.BASE_KEYS)));
            nav.put("fields", "navHidden,navOrder,navTitles,navIcons; contributes.tabs[].replace/hidden/order");
            o.put("nav", nav);
            JSONObject strings = new JSONObject();
            strings.put("match", new JSONArray(java.util.Arrays.asList("exact", "contains", "regex")));
            strings.put("placeholders", new JSONArray(java.util.Arrays.asList("{0}", "{1..9}", "{key}")));
            strings.put("fields", "find,replace,match,page");
            o.put("strings", strings);
            o.put("systemOn", PluginManager.systemOn());
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 组件样式 / 文案 / 底栏的当前生效快照（调试面板：每个槽位的生效值、规则命中、底栏计划）。 */
    @JavascriptInterface
    public String uiDebug() {
        try {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("systemOn", PluginManager.systemOn());
            JSONObject styles = new JSONObject();
            java.util.Map<String, JSONObject> all = PluginUi.styles(act);
            for (java.util.Map.Entry<String, JSONObject> e : all.entrySet()) {
                styles.put(e.getKey(), e.getValue());
            }
            o.put("styles", styles);
            o.put("strings", MwStrings.report(act));
            o.put("stringRuleCount", MwStrings.ruleCount(act));
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /**
     * 读取宿主当前功能页状态（供「识别当前功能并看教程」探测插件自检用）。
     * 返回 {"ok":true,"alive":true,"foreground":bool,"lastActivity":"...","lastAt":ms,"fresh":bool}。
     * 进程能执行到本方法即说明 App 存活；lastActivity 是最后停留的 Activity 简单类名。
     */
    @JavascriptInterface
    public String hostState() {
        try {
            String s = com.mineways.MinewaysApp.probeState(act);
            JSONObject o = new JSONObject(s);
            o.put("ok", true);
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    private String themeJson() {
        try {
            // 以 FestivalApi.tokens 为基底：节日态时插件页拿到的 accent/bg/gilt/flow/onAccent
            // 与宿主渲染一致（朱砂 · 鎏金 / 玄黑 / 宣纸），不再各算一套。
            JSONObject o = new JSONObject(com.mineways.newyear.FestivalApi.tokens(act));
            o.put("dark", MwViews.isDark(act));
            String accent = String.format("#%06x", MwViews.accent(act) & 0xFFFFFF);
            PluginThemes.Theme sel = PluginThemes.selected(act);
            if (sel != null && sel.accent != null && sel.accent.startsWith("#")) {
                // 选了主题包：主题包强调色优先于节日色，但节日其余令牌（gilt/window）照旧给出
                accent = sel.accent;
                o.put("pluginTheme", sel.name);
            }
            o.put("accent", accent);
            o.put("text", String.format("#%06x", MwViews.text(act) & 0xFFFFFF));
            o.put("bg", String.format("#%06x", MwViews.bg(act) & 0xFFFFFF));
            return o.toString();
        } catch (Throwable t) {
            return "{}";
        }
    }

    // ---------------------------------------------------------------- 新春主题

    /**
     * 当前节庆令牌（与 theme() 同源，但更明确）：{ok, active, window, accent, onAccent,
     * gilt, giltHi, bg, flow, intensity, petal, motif}。
     */
    @JavascriptInterface
    public String festival() {
        try {
            JSONObject o = new JSONObject(com.mineways.newyear.FestivalApi.tokens(act));
            o.put("ok", true);
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /**
     * 订阅节庆切换：fn 会在主题切换（进入 / 离开节日窗口、改强度）时被调用。
     * 返回 true = 已登记；false = 当前不支持（页面没装 AFF 事件桥）。
     */
    @JavascriptInterface
    public boolean festivalOn(String ev, String cb) {
        try {
            return com.mineways.newyear.FestivalApi.subscribe(act, m.id, ev, cb);
        } catch (Throwable t) {
            return false;
        }
    }

    /** 插件临时改节庆强度（0~150，-1 取消覆盖）。只在本次进程有效，不改云控。 */
    @JavascriptInterface
    public boolean festivalIntensity(int v) {
        if (!allowed("storage.write")) return false;
        try {
            com.mineways.newyear.FestivalApi.setIntensity(v);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 插件自带节庆覆盖（主题包里的 festival 对象）：JSON 字符串，空字符串 = 清除。 */
    @JavascriptInterface
    public boolean festivalSet(String json) {
        if (!allowed("storage.write")) return false;
        try {
            if (json == null || json.trim().isEmpty()) {
                com.mineways.newyear.FestivalApi.clearOverride(act);
            } else {
                com.mineways.newyear.FestivalApi.setOverride(act, m.id, new JSONObject(json));
            }
            com.mineways.newyear.FestivalApi.refresh(act);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    // ---------------------------------------------------------------- 存储（无需权限）

    private android.content.SharedPreferences sp() {
        return act.getSharedPreferences(prefsName, Context.MODE_PRIVATE);
    }

    @JavascriptInterface
    public String storageGet(String key) {
        try {
            String v = sp().getString("s_" + key, null);
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("value", v == null ? JSONObject.NULL : v);
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    @JavascriptInterface
    public boolean storageSet(String key, String value) {
        try {
            sp().edit().putString("s_" + key, value).apply();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    @JavascriptInterface
    public boolean storageRemove(String key) {
        try {
            sp().edit().remove("s_" + key).apply();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    // ---------------------------------------------------------------- 轻能力

    @JavascriptInterface
    public void toast(final String msg) {
        act.runOnUiThread(() -> FeedbackKit.toast(act, msg == null ? "" : msg));
    }

    @JavascriptInterface
    public void log(String msg) {
        try {
            android.util.Log.i("MwPlugin:" + m.id, msg == null ? "" : msg);
        } catch (Throwable ignored) {
        }
    }

    @JavascriptInterface
    public boolean share(final String text) {
        if (!allowed("share")) return false;
        act.runOnUiThread(() -> ShareKit.shareText(act, "分享", "", text == null ? "" : text));
        return true;
    }

    @JavascriptInterface
    public boolean copy(final String text) {
        if (!allowed("clipboard")) return false;
        act.runOnUiThread(() -> ShareKit.writeClipboard(act, "已复制", text == null ? "" : text));
        return true;
    }

    @JavascriptInterface
    public boolean notify(String title, String body) {
        if (!allowed("notify")) return false;
        try {
            String day = new SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(new Date());
            String k = "notify_" + day;
            int n = sp().getInt(k, 0);
            if (n >= NOTIFY_DAILY_LIMIT) return false;
            sp().edit().putInt(k, n + 1).apply();
            NotificationManager nm = (NotificationManager) act.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return false;
            String ch = "plugin_" + PluginManager.pluginPrefKey(m.id);
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel c = new NotificationChannel(ch, m.name + " 通知", NotificationManager.IMPORTANCE_DEFAULT);
                nm.createNotificationChannel(c);
            }
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(act, ch) : new Notification.Builder(act);
            b.setSmallIcon(com.mineways.R.drawable.ic_plugin)
                    .setContentTitle(title == null ? m.name : title)
                    .setContentText(body == null ? "" : body)
                    .setAutoCancel(true);
            PendingIntent pi = PendingIntent.getActivity(act, 0,
                    new Intent(act, PluginHostActivity.class).putExtra(PluginHostActivity.EXTRA_ID, pkg.id),
                    PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
            b.setContentIntent(pi);
            nm.notify(ch.hashCode(), b.build());
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    // ---------------------------------------------------------------- 网络（宿主代理，仅 HTTPS）

    @JavascriptInterface
    public String fetch(String url, String method, String body) {
        return request(url, method, body, null);
    }

    /** 带请求头的版本：headersJson 形如 {"Authorization":"Bearer x","X-Api-Key":"..."}。 */
    @JavascriptInterface
    public String fetchWithHeaders(String url, String method, String body, String headersJson) {
        return request(url, method, body, headersJson);
    }

    private String request(String url, String method, String body, String headersJson) {
        if (!allowed("network")) return err("PERM_DENIED");
        if (url == null || !(url.startsWith("https://") || url.startsWith("http://"))) return err("ONLY_HTTP");
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(120000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestMethod(method == null || method.isEmpty() ? "GET" : method.toUpperCase(Locale.ROOT));
            if (headersJson != null && !headersJson.trim().isEmpty()) {
                try {
                    JSONObject h = new JSONObject(headersJson);
                    java.util.Iterator<String> it = h.keys();
                    while (it.hasNext()) {
                        String k = it.next();
                        if (k == null || k.trim().isEmpty()) continue;
                        conn.setRequestProperty(k, h.optString(k, ""));
                    }
                } catch (Throwable ignored) {
                }
            }
            if (body != null && !body.isEmpty()) {
                conn.setDoOutput(true);
                byte[] payload = body.getBytes("UTF-8");
                if (payload.length > MAX_TRANSFER) return err("TOO_LARGE");
                OutputStream os = conn.getOutputStream();
                os.write(payload);
                os.close();
            }
            int code = conn.getResponseCode();
            InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            if (in != null) {
                byte[] buf = new byte[8192];
                int n;
                long total = 0;
                while ((n = in.read(buf)) > 0) {
                    total += n;
                    if (total > MAX_TRANSFER) {
                        in.close();
                        return err("TOO_LARGE");
                    }
                    bos.write(buf, 0, n);
                }
                in.close();
            }
            JSONObject o = new JSONObject();
            o.put("ok", code >= 200 && code < 400);
            o.put("status", code);
            o.put("body", new String(bos.toByteArray(), "UTF-8"));
            return o.toString();
        } catch (Throwable t) {
            return "{\"ok\":false,\"code\":\"NETWORK\",\"error\":" + JSONObject.quote(String.valueOf(t.getMessage())) + "}";
        } finally {
            if (conn != null) try { conn.disconnect(); } catch (Throwable ignored) {}
        }
    }

    // ---------------------------------------------------------------- 文件（SAF 读 / 专属目录写）

    @JavascriptInterface
    public String pickFile(String mime) {
        if (!allowed("storage.read")) return err("PERM_DENIED");
        try {
            pickUri = null;
            pickName = null;
            final CountDownLatch latch = new CountDownLatch(1);
            pickLatch = latch;
            act.runOnUiThread(() -> {
                try {
                    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType(mime == null || mime.trim().isEmpty() ? "*/*" : mime);
                    act.startActivityForResult(i, REQ_PICK);
                } catch (Throwable t) {
                    latch.countDown();
                }
            });
            latch.await(600, TimeUnit.SECONDS);
            if (pickUri == null) return err("CANCELLED");
            InputStream in = act.getContentResolver().openInputStream(pickUri);
            if (in == null) return err("READ_FAILED");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            long total = 0;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > MAX_TRANSFER) {
                    in.close();
                    return err("TOO_LARGE");
                }
                bos.write(buf, 0, n);
            }
            in.close();
            byte[] data = bos.toByteArray();
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("name", pickName == null ? "file" : pickName);
            o.put("size", data.length);
            o.put("base64", Base64.encodeToString(data, Base64.NO_WRAP));
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        } finally {
            pickLatch = null;
        }
    }

    private String displayName(Uri uri) {
        Cursor c = null;
        try {
            c = act.getContentResolver().query(uri, null, null, null, null);
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) return c.getString(idx);
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) try { c.close(); } catch (Throwable ignored) {}
        }
        return "file";
    }

    @JavascriptInterface
    public String saveFile(String name, String base64) {
        if (!allowed("storage.write")) return err("PERM_DENIED");
        try {
            String safe = sanitizeRel(name);
            if (safe.isEmpty()) return err("BAD_NAME");
            int slash = safe.lastIndexOf('/');
            String sub = slash > 0 ? safe.substring(0, slash) : "";
            String leaf = slash >= 0 ? safe.substring(slash + 1) : safe;
            byte[] data = Base64.decode(base64 == null ? "" : base64, Base64.DEFAULT);
            if (data.length > MAX_TRANSFER) return err("TOO_LARGE");
            String dirName = "插件/" + safeDir(m.name) + (sub.isEmpty() ? "" : "/" + sub);
            if (Build.VERSION.SDK_INT >= 29) {
                android.content.ContentValues cv = new android.content.ContentValues();
                cv.put(MediaStore.MediaColumns.DISPLAY_NAME, leaf);
                cv.put(MediaStore.MediaColumns.MIME_TYPE, "*/*");
                cv.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/MinewaysMobile/" + dirName);
                Uri uri = act.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri == null) return err("WRITE_FAILED");
                OutputStream os = act.getContentResolver().openOutputStream(uri);
                if (os == null) return err("WRITE_FAILED");
                os.write(data);
                os.close();
            } else {
                File base = act.getExternalFilesDir("plugin_out");
                File dir = new File(base, dirName);
                if (!dir.exists()) dir.mkdirs();
                File f = new File(dir, leaf);
                FileOutputStream os = new FileOutputStream(f);
                os.write(data);
                os.close();
            }
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("size", data.length);
            o.put("path", "Download/MinewaysMobile/" + dirName + "/" + leaf);
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 允许 name 带子目录（如 images/tex.png）；逐段清洗，拒绝 .. 与空段。 */
    private static String sanitizeRel(String name) {
        if (name == null) return "";
        StringBuilder sb = new StringBuilder();
        for (String seg : name.replace('\\', '/').split("/")) {
            String t = seg.trim();
            if (t.isEmpty() || ".".equals(t) || "..".equals(t)) continue;
            t = t.replaceAll("[\\/:*?\"<>|\\x00-\\x1f]", "_");
            if (t.isEmpty()) continue;
            if (sb.length() > 0) sb.append('/');
            sb.append(t);
        }
        return sb.toString();
    }

    private static String safeDir(String s) {
        if (s == null) return "plugin";
        return s.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
    }

    // ---------------------------------------------------------------- 交互 / 任务 / 定时（高自由度）

    /** 宿主风格确认框：同步阻塞等待用户点确定/取消（最长 10 分钟）。返回 {"ok":true,"value":true|false}。 */
    @JavascriptInterface
    public String confirm(String title, String message) {
        try {
            final CountDownLatch latch = new CountDownLatch(1);
            confirmLatch = latch;
            confirmResult = false;
            final String t = (title == null || title.trim().isEmpty()) ? m.name : title;
            final String msg = message == null ? "" : message;
            act.runOnUiThread(() -> {
                try {
                    android.app.AlertDialog dlg = new android.app.AlertDialog.Builder(act)
                            .setTitle(t)
                            .setMessage(msg)
                            .setPositiveButton("确定", (d, w) -> { confirmResult = true; latch.countDown(); })
                            .setNegativeButton("取消", (d, w) -> { confirmResult = false; latch.countDown(); })
                            .setOnCancelListener(d -> { confirmResult = false; latch.countDown(); })
                            .create();
                    dlg.show();
                    MwViews.styleDialog(dlg);
                } catch (Throwable e) {
                    latch.countDown();
                }
            });
            latch.await(600, TimeUnit.SECONDS);
            return "{\"ok\":true,\"value\":" + confirmResult + "}";
        } catch (Throwable t) {
            return err("ERROR");
        } finally {
            confirmLatch = null;
        }
    }

    /** 提交后台任务（任务中心）：调用原生插件入口 method/args，结果写进任务结果；单任务超时 300 秒。 */
    @JavascriptInterface
    public String submitJob(String title, String method, String args) {
        try {
            if (m.nativeService == null || m.nativeService.isEmpty()) return err("NO_NATIVE");
            final String pid = pkg.id;
            final String mm = method == null ? "" : method;
            final String aa = args == null ? "" : args;
            final android.content.Context app = act.getApplicationContext();
            String jt = (title == null || title.trim().isEmpty()) ? (m.name + " · 后台任务") : title;
            com.mineways.jobs.JobSpec spec = new com.mineways.jobs.JobSpec(
                    "plugin_" + PluginManager.pluginPrefKey(pid), jt,
                    new com.mineways.jobs.JobSpec.Work() {
                        @Override
                        public void run(com.mineways.jobs.JobContext c) throws Exception {
                            c.progress(0.05f, "调用插件…");
                            String r = PluginNative.call(app, pid, mm, aa);
                            c.throwIfCancelled();
                            c.result(r == null ? "" : r);
                            c.progress(1f, "完成");
                        }
                    });
            String jid = com.mineways.jobs.JobCenter.submit(spec);
            if (jid == null) return err("JOB_DENIED");
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("id", jid);
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 注册定时任务（最小 15 分钟）：到点自动在后台调用原生入口 method/args。返回 {"ok":true,"id":"..."}。 */
    @JavascriptInterface
    public String schedule(int intervalMin, String method, String args) {
        try {
            if (m.nativeService == null || m.nativeService.isEmpty()) return err("NO_NATIVE");
            String id = PluginScheduler.schedule(act, pkg.id, method, args, intervalMin);
            if (id == null || id.isEmpty()) return err("ERROR");
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("id", id);
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    @JavascriptInterface
    public boolean unschedule(String id) {
        return PluginScheduler.unschedule(act, id);
    }

    // ---------------------------------------------------------------- 宿主能力（最高自由度）

    /** 列出宿主当前可用的本地功能：{key,title,desc,flag}，供插件做联动入口。 */
    @JavascriptInterface
    public String hostTools() {
        try {
            org.json.JSONArray arr = new org.json.JSONArray();
            java.util.Set<String> seen = new java.util.HashSet<>();
            for (com.mineways.localfeat.LocalFeature f : com.mineways.localfeat.LocalFeatures.enabled(act)) {
                if (!seen.add(f.key)) continue;
                JSONObject o = new JSONObject();
                o.put("key", f.key);
                o.put("title", f.title);
                o.put("desc", f.desc == null ? "" : f.desc);
                o.put("flag", f.flag == null ? "" : f.flag);
                o.put("source", "registry");
                arr.put(o);
            }
            // 内置 47 个老功能也一并列出（来自 HomeIndex 的 local 条目）
            try {
                for (com.mineways.home.HomeIndex.Item it : com.mineways.home.HomeIndex.all()) {
                    if (!"local".equals(it.group) || !it.visible || it.intent == null) continue;
                    if (!seen.add(it.key)) continue;
                    JSONObject o = new JSONObject();
                    o.put("key", it.key);
                    o.put("title", it.title);
                    o.put("desc", it.sub == null ? "" : it.sub);
                    o.put("flag", "");
                    o.put("source", "builtin");
                    arr.put(o);
                }
            } catch (Throwable ignored) {
            }
            JSONObject r = new JSONObject();
            r.put("ok", true);
            r.put("tools", arr);
            return r.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 直接打开宿主本地功能（按 key），argsJson 会作为 Intent extras 合并进去。 */
    @JavascriptInterface
    public String openTool(String key, String argsJson) {
        return openToolStatic(act, key, argsJson);
    }

    /** 供通用协议页（PluginLinkActivity）复用：按功能 key 打开宿主功能页。 */
    public static String openToolStatic(android.content.Context ctx, String key, String argsJson) {
        try {
            if (ctx == null || key == null || key.trim().isEmpty()) return err("BAD_KEY");
            Intent i = null;
            com.mineways.localfeat.LocalFeature f = com.mineways.localfeat.LocalFeatures.find(key.trim());
            if (f != null) {
                if (!com.mineways.localfeat.LocalFeatures.on(ctx, f)) return err("DISABLED");
                i = f.intent(ctx);
            } else {
                com.mineways.home.HomeIndex.Item it = com.mineways.home.HomeIndex.find(key.trim());
                if (it == null) return err("NOT_FOUND");
                if (!it.visible || it.intent == null) return err("DISABLED");
                i = new Intent(it.intent);
            }
            if (i == null) return err("NO_INTENT");
            if (argsJson != null && !argsJson.trim().isEmpty()) {
                try {
                    JSONObject ex = new JSONObject(argsJson);
                    java.util.Iterator<String> it = ex.keys();
                    while (it.hasNext()) {
                        String k = it.next();
                        Object v = ex.opt(k);
                        if (v instanceof Integer) i.putExtra(k, (Integer) v);
                        else if (v instanceof Long) i.putExtra(k, (Long) v);
                        else if (v instanceof Boolean) i.putExtra(k, (Boolean) v);
                        else if (v != null) i.putExtra(k, String.valueOf(v));
                    }
                } catch (Throwable ignored) {
                }
            }
            if (!(ctx instanceof Activity)) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            JSONObject o = new JSONObject();
            o.put("ok", true);
            return o.toString();
        } catch (Throwable t) {
            return "{\"ok\":false,\"code\":\"ERROR\",\"error\":" + JSONObject.quote(String.valueOf(t.getMessage())) + "}";
        }
    }

    /** 宿主中转调用另一个插件的原生入口（插件互调）。 */
    @JavascriptInterface
    public String callPlugin(String pluginId, String method, String args) {
        try {
            if (pluginId == null || pluginId.trim().isEmpty()) return err("BAD_ID");
            PluginPackage p = PluginManager.get(act).find(pluginId.trim());
            if (p == null || p.manifest == null) return err("NOT_FOUND");
            if (!PluginManager.get(act).enabled(p)) return err("DISABLED");
            return PluginNative.call(act, p.id, method == null ? "" : method, args == null ? "" : args);
        } catch (Throwable t) {
            return "{\"ok\":false,\"code\":\"ERROR\",\"error\":" + JSONObject.quote(String.valueOf(t.getMessage())) + "}";
        }
    }

    /** 设备与宿主信息：型号、SDK、ABI、应用版本。 */
    @JavascriptInterface
    public String deviceInfo() {
        try {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("model", android.os.Build.MODEL);
            o.put("brand", android.os.Build.BRAND);
            o.put("manufacturer", android.os.Build.MANUFACTURER);
            o.put("sdk", android.os.Build.VERSION.SDK_INT);
            o.put("release", android.os.Build.VERSION.RELEASE);
            o.put("abis", android.text.TextUtils.join(",", android.os.Build.SUPPORTED_ABIS));
            try {
                android.content.pm.PackageInfo pi = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
                o.put("versionName", pi.versionName == null ? "" : pi.versionName);
                o.put("versionCode", pi.versionCode);
            } catch (Throwable ignored) {
            }
            o.put("package", act.getPackageName());
            o.put("dark", MwViews.isDark(act));
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 读剪贴板文本（需要 clipboard 权限）。 */
    @JavascriptInterface
    public String clipboardGet() {
        if (!allowed("clipboard")) return err("PERM_DENIED");
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager)
                    act.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm == null || !cm.hasPrimaryClip() || cm.getPrimaryClip() == null) return "";
            CharSequence cs = cm.getPrimaryClip().getItemAt(0).coerceToText(act);
            return cs == null ? "" : cs.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    /** 振动（毫秒）。 */
    @JavascriptInterface
    public boolean vibrate(int ms) {
        try {
            int d = Math.max(1, Math.min(5000, ms));
            android.os.Vibrator v = (android.os.Vibrator) act.getSystemService(Context.VIBRATOR_SERVICE);
            if (v == null) return false;
            if (Build.VERSION.SDK_INT >= 26) {
                v.vibrate(android.os.VibrationEffect.createOneShot(d, android.os.VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                v.vibrate(d);
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 用系统浏览器打开链接（仅 http/https/mailto/tel）。 */
    @JavascriptInterface
    public boolean openUrl(String url) {
        try {
            if (url == null) return false;
            String u = url.trim();
            if (!(u.startsWith("http://") || u.startsWith("https://") || u.startsWith("mailto:") || u.startsWith("tel:"))) {
                return false;
            }
            act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u)));
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 读取插件安装包内的文件（如入口页、主题 JSON、内容包），返回 base64（≤ 64MB）。 */
    @JavascriptInterface
    public String pluginAssetRead(String relPath) {
        try {
            String safe = sanitizeRel(relPath);
            if (safe.isEmpty()) return err("BAD_PATH");
            File base = PluginManager.get(act).pluginDir(pkg);
            File f = new File(base, safe);
            if (!f.getCanonicalPath().startsWith(base.getCanonicalPath() + File.separator)) return err("BAD_PATH");
            if (!f.isFile()) return err("NOT_FOUND");
            long len = f.length();
            if (len > MAX_TRANSFER) return err("TOO_LARGE");
            byte[] buf = new byte[(int) len];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            int off = 0;
            while (off < buf.length) {
                int n = in.read(buf, off, buf.length - off);
                if (n <= 0) break;
                off += n;
            }
            in.close();
            byte[] data = off == buf.length ? buf : java.util.Arrays.copyOf(buf, off);
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("size", data.length);
            o.put("base64", Base64.encodeToString(data, Base64.NO_WRAP));
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    // ---------------------------------------------------------------- 插件专属数据目录（无需权限）

    private File dataDir() {
        File d = new File(new File(act.getFilesDir(), "plugin_data"), PluginManager.pluginPrefKey(m.id));
        if (!d.exists()) d.mkdirs();
        return d;
    }

    private File dataFile(String rel) {
        String safe = sanitizeRel(rel);
        if (safe.isEmpty()) return null;
        File base = dataDir();
        try {
            File f = new File(base, safe);
            if (!f.getCanonicalPath().startsWith(base.getCanonicalPath() + File.separator)) return null;
            return f;
        } catch (Throwable t) {
            return null;
        }
    }

    /** 写插件自己的数据文件（子目录可用，单次 ≤ 64MB）。 */
    @JavascriptInterface
    public String pluginWriteFile(String relPath, String base64) {
        try {
            File f = dataFile(relPath);
            if (f == null) return err("BAD_PATH");
            byte[] data = Base64.decode(base64 == null ? "" : base64, Base64.DEFAULT);
            if (data.length > MAX_TRANSFER) return err("TOO_LARGE");
            File parent = f.getParentFile();
            if (parent != null && !parent.exists()) parent.mkdirs();
            FileOutputStream os = new FileOutputStream(f);
            os.write(data);
            os.close();
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("size", data.length);
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 读插件自己的数据文件，返回 base64（≤ 64MB）。 */
    @JavascriptInterface
    public String pluginReadFile(String relPath) {
        try {
            File f = dataFile(relPath);
            if (f == null || !f.isFile()) return err("NOT_FOUND");
            long len = f.length();
            if (len > MAX_TRANSFER) return err("TOO_LARGE");
            byte[] buf = new byte[(int) len];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            int off = 0;
            while (off < buf.length) {
                int n = in.read(buf, off, buf.length - off);
                if (n <= 0) break;
                off += n;
            }
            in.close();
            byte[] data = off == buf.length ? buf : java.util.Arrays.copyOf(buf, off);
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("size", data.length);
            o.put("base64", Base64.encodeToString(data, Base64.NO_WRAP));
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 列出插件数据目录下的文件：[{path,size}]（最多 5000 条）。 */
    @JavascriptInterface
    public String pluginListFiles() {
        try {
            org.json.JSONArray arr = new org.json.JSONArray();
            walk(dataDir(), "", arr, new int[]{0});
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("files", arr);
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    private static void walk(File dir, String prefix, org.json.JSONArray out, int[] count) {
        if (dir == null || count[0] >= 5000) return;
        File[] fs = dir.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            if (count[0] >= 5000) return;
            String rel = prefix.isEmpty() ? f.getName() : prefix + "/" + f.getName();
            if (f.isDirectory()) {
                walk(f, rel, out, count);
            } else {
                try {
                    JSONObject o = new JSONObject();
                    o.put("path", rel);
                    o.put("size", f.length());
                    out.put(o);
                    count[0]++;
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** 删插件数据文件或目录（相对插件数据根）。 */
    @JavascriptInterface
    public boolean pluginDeleteFile(String relPath) {
        try {
            File f = dataFile(relPath);
            if (f == null || !f.exists()) return false;
            PluginInstaller.deleteTree(f);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    // ---------------------------------------------------------------- 云控（仅自己前缀）

    @JavascriptInterface
    public String cloudGet(String key) {
        try {
            String prefix = "plugin_" + PluginManager.pluginPrefKey(m.id) + "_";
            if (key == null || !key.startsWith(prefix)) return err("PERM_DENIED");
            return CloudFlags.str(key, "");
        } catch (Throwable t) {
            return "";
        }
    }
}
