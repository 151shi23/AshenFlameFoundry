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
import java.util.ArrayList;
import java.util.List;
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
    /** 插件中心页「导入插件 zip」：等待系统文件选择器 + 后台安装结果（Stage 6）。 */
    private static final int REQ_PLUGIN_IMPORT = 4203;
    private volatile CountDownLatch pluginImportLatch;
    private volatile String pluginImportResult;
    /** 存储中心页：扫描结果缓存 / 扫描中 / 清理中（Stage 6）。 */
    private volatile JSONObject storageReport;
    private volatile long storageReportAt;
    private volatile boolean storageScanning;
    private volatile boolean storageClearing;

    public PluginBridge(Activity act, PluginPackage pkg) {
        this.act = act;
        this.pkg = pkg;
        this.m = pkg.manifest;
        this.prefsName = "aff_plugin_" + PluginManager.pluginPrefKey(pkg.id);
    }

    /** 当前页签顶替的内置页签索引（-1 = 不是内置页签 / 未设置）与页签标题；供 hostTab() 给插件页认领身份。 */
    private int tabBase = -1;
    private String tabTitle = "";

    /**
     * 宿主数据缓存（Stage 4）：hostHome / hostAbout / hostPlaza 的 JSON 结果。
     * 以前每次切分类 / 回前台都要在主线程重算一遍 blocksFiltered（含 HomeIndex 过滤），
     * 连续点击时页面等主线程同步返回就发卡；缓存后同一页签内重复取数直接命中，
     * 回前台 / 执行动作 / 切页时由宿主清空。
     */
    private final java.util.HashMap<String, String> hostCache = new java.util.HashMap<>();

    public void clearHostCache() {
        synchronized (hostCache) {
            hostCache.clear();
        }
    }

    private String cacheGet(String key) {
        synchronized (hostCache) {
            return hostCache.get(key);
        }
    }

    private void cachePut(String key, String value) {
        if (key == null || value == null) return;
        synchronized (hostCache) {
            hostCache.put(key, value);
        }
    }

    /** PluginTabView 构造后调用：告诉桥这块页面是哪个页签。 */
    public void setTabInfo(int baseIndex, String title) {
        this.tabBase = baseIndex;
        this.tabTitle = title == null ? "" : title;
    }

    /** 底栏状态：给插件自绘 tabbar（替换宿主原生底栏）用，数据全来自宿主当前页签计划。 */
    @JavascriptInterface
    public String hostNav() {
        try {
            String r = onUiSync(new Callable<String>() {
                @Override
                public String call() throws Throwable {
                    if (!(act instanceof com.mineways.ui.MwUiHost)) return null;
                    return ((com.mineways.ui.MwUiHost) act).navState();
                }
            }, null);
            if (r == null || r.isEmpty()) return err("NO_HOST");
            return r;
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 切换页签（插件自绘 tabbar 点击）：异步投递到主线程，立即返回，不阻塞 WebView 的 JS 线程。 */
    @JavascriptInterface
    public String hostSelectTab(final int index) {
        try {
            act.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    try {
                        clearHostCache();
                        if (act instanceof com.mineways.ui.MwUiHost) {
                            ((com.mineways.ui.MwUiHost) act).navSelect(index);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
            return "{\"ok\":true,\"queued\":true}";
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /**
     * 页签身份：{@code {"ok":true,"tab":0..4,"title":"全部"}}。
     * 多个页签共用一个页面模板时（微信主题的首页三档），页面靠它决定取哪一档数据；
     * 不是页签（PluginHostActivity 打开的普通插件页）返回 tab=-1。
     */
    @JavascriptInterface
    public String hostTab() {
        try {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("tab", tabBase);
            o.put("title", tabTitle);
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    public void destroy() {
        CountDownLatch l = pickLatch;
        if (l != null) l.countDown();
        CountDownLatch c = confirmLatch;
        if (c != null) c.countDown();
        CountDownLatch pi = pluginImportLatch;
        if (pi != null) pi.countDown();
    }

    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_PLUGIN_IMPORT) {
            if (resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
                final Uri uri = data.getData();
                final Context app = act.getApplicationContext();
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        String res;
                        try {
                            PluginInstaller.Result r = PluginManager.get(app).install(app, uri, false);
                            JSONObject o = new JSONObject();
                            o.put("ok", r.ok);
                            o.put("message", r.message == null ? "" : r.message);
                            if (r.pkg != null) {
                                o.put("id", ns(r.pkg.id));
                                o.put("name", ns(r.pkg.name));
                                o.put("version", ns(r.pkg.version));
                            }
                            res = o.toString();
                        } catch (Throwable t) {
                            res = err("INSTALL_FAILED");
                        }
                        pluginImportResult = res;
                        CountDownLatch l = pluginImportLatch;
                        if (l != null) l.countDown();
                    }
                }, "aff-plugin-import").start();
            } else {
                pluginImportResult = err("CANCELLED");
                CountDownLatch l = pluginImportLatch;
                if (l != null) l.countDown();
            }
            return;
        }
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
            // Stage 5：节庆（新年主题）原始强调色单存一份 —— 下面主题包 accent 会覆盖 accent，
            // 插件页要兼容新年主题时用 festivalAccent（朱砂/春节红），不被主题包的微信绿盖掉。
            o.put("festivalAccent", o.optString("accent", ""));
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
            // WebView 与 NativePage 共用同一份已合并令牌，主题包的 surface / 字阶 / 组件样式
            // 不再只在宿主原生页生效。没有选中主题时 nativeTokens 只返回安全默认样式。
            JSONObject ext = PluginThemes.nativeTokens(act);
            java.util.Iterator<String> it = ext.keys();
            while (it.hasNext()) {
                String key = it.next();
                Object value = ext.opt(key);
                if (value != null) o.put(key, value);
            }
            if (!o.has("navBg") || o.optString("navBg", "").trim().isEmpty()) {
                JSONObject styles = o.optJSONObject("styles");
                JSONObject navStyle = styles == null ? null : styles.optJSONObject("nav.bar");
                String navBg = navStyle == null ? "" : navStyle.optString("bg", "").trim();
                if (navBg.isEmpty()) navBg = o.optString("surface", "").trim();
                if (!navBg.isEmpty()) o.put("navBg", navBg);
            }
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

    /** 打开资源广场原生活动（资源广场不是 HomeIndex 条目，key 固定为 plaza / 资源广场）。 */
    private static boolean openPlaza(Context ctx) {
        try {
            if (ctx == null) return false;
            if (!com.mineways.plaza.PlazaFlags.on()) return false;
            Class<?> cls = com.mineways.plaza.PlazaFlags.legacyUi()
                    ? com.mineways.plaza.PlazaLegacyActivity.class
                    : com.mineways.plaza.PlazaActivity.class;
            Intent i = new Intent(ctx, cls);
            if (!(ctx instanceof Activity)) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean isPlazaKey(String key) {
        if (key == null) return false;
        String k = key.trim();
        return "plaza".equalsIgnoreCase(k) || "资源广场".equals(k);
    }

    /** 供通用协议页（PluginLinkActivity）复用：按功能 key 打开宿主功能页。 */
    public static String openToolStatic(android.content.Context ctx, String key, String argsJson) {
        try {
            if (ctx == null || key == null || key.trim().isEmpty()) return err("BAD_KEY");
            if (isPlazaKey(key)) {
                return openPlaza(ctx) ? "{\"ok\":true}" : err("DISABLED");
            }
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

    // ---------------------------------------------------------------- 全页接管数据桥（Stage 3）
    //
    // 插件页签（contributes.tabs + replace）要整页顶替内置页签时用：
    //   hostHome(tab, cat)  首页三档列表的完整数据（已过档位 / 云控 / 登录门禁，界面不判档）
    //   hostAbout()         关于页的身份卡 / 四大分区 / 全部分组（文案与动作号原样给）
    //   hostRun(action,..)  把点击原样交回 MwUiHost.run —— 与原生页走同一条放行次序
    //   hostAi(text)        打开 AI 面板并预填（受 AiAccess 放行）
    //   hostApp()           应用名 / 版本（关于页身份卡）
    //   hostPlaza()         资源广场目录摘要（数量 / 精选 / 投稿地址）
    // 这些接口只读「界面本来就展示的数据」，点击一律回宿主 run() 放行，不新增权限。

    private interface Callable<T> {
        T call() throws Throwable;
    }

    /** 在 UI 线程同步执行（JS 桥跑在后台线程；宿主数据与动作都要求主线程）。 */
    private <T> T onUiSync(final Callable<T> fn, T fallback) {
        try {
            if (fn == null) return fallback;
            if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
                return fn.call();
            }
            final Object[] box = new Object[1];
            final CountDownLatch latch = new CountDownLatch(1);
            act.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    try {
                        box[0] = fn.call();
                    } catch (Throwable ignored) {
                    } finally {
                        latch.countDown();
                    }
                }
            });
            if (!latch.await(4, TimeUnit.SECONDS)) return fallback;
            if (box[0] == null) return fallback;
            @SuppressWarnings("unchecked")
            T v = (T) box[0];
            return v;
        } catch (Throwable t) {
            return fallback;
        }
    }

    private static String ns(String s) {
        return s == null ? "" : s;
    }

    private static String argbHex(int color) {
        return String.format("#%06X", color & 0xFFFFFF);
    }

    /** 首页某个页签（0 全部 / 1 免费 / 2 白名单功能）的元信息 + 分组（已按档位与云控过滤）。 */
    @JavascriptInterface
    public String hostHome(final int tabIndex, final int categoryIndex) {
        try {
            if (tabIndex < 0 || tabIndex > 2) return err("BAD_TAB");
            final String ck = "home:" + tabIndex + ":" + categoryIndex;
            String hit = cacheGet(ck);
            if (hit != null) return hit;
            String r = onUiSync(new Callable<String>() {
                @Override
                public String call() throws Throwable {
                    return hostHomeUi(tabIndex, categoryIndex);
                }
            }, null);
            if (r != null) cachePut(ck, r);
            return r != null ? r : err("NO_HOST");
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    private String hostHomeUi(int tabIndex, int categoryIndex) throws Throwable {
        if (!(act instanceof com.mineways.ui.MwUiHost)) return err("NO_HOST");
        com.mineways.ui.MwUiHost host = (com.mineways.ui.MwUiHost) act;
        com.mineways.ui.MwTabMeta meta = host.tabMeta(tabIndex);
        int cat = Math.max(0, categoryIndex);
        int catCount = meta.categories == null ? 0 : meta.categories.size();
        if (catCount <= 0) cat = 0;
        else if (cat >= catCount) cat = catCount - 1;
        JSONObject o = new JSONObject();
        o.put("ok", true);
        JSONObject tj = new JSONObject();
        tj.put("index", tabIndex);
        tj.put("title", ns(meta.title));
        tj.put("heroTitle", ns(meta.heroTitle));
        tj.put("hint", ns(meta.hint));
        tj.put("stats", ns(meta.stats));
        tj.put("searchHint", ns(meta.searchHint));
        JSONArray cats = new JSONArray();
        if (meta.categories != null) {
            for (String cname : meta.categories) cats.put(ns(cname));
        }
        tj.put("categories", cats);
        o.put("tab", tj);
        o.put("blocks", blocksJson(host.blocksFiltered(tabIndex, cat)));
        JSONObject labels = new JSONObject();
        labels.put("allTools", MwStrings.tPage(act, "MainActivity", "全部工具"));
        labels.put("searchResults", MwStrings.tPage(act, "MainActivity", "搜索结果"));
        labels.put("clear", MwStrings.tPage(act, "MainActivity", "清除"));
        labels.put("empty", MwStrings.tPage(act, "MainActivity", "这一页还没有功能"));
        labels.put("emptySearch", MwStrings.tPage(act, "MainActivity", "没有找到「%s」"));
        labels.put("askAi", MwStrings.tPage(act, "MainActivity", "让 AI 帮我找"));
        labels.put("search", MwStrings.tPage(act, "MainActivity", "搜索"));
        o.put("labels", labels);
        // AI 入口是否放行（与 MwHomeScreen 的 aiVisible 同一套判定：账号放行 + 云控 ui_show_ai）
        boolean aiOk = false;
        try {
            aiOk = com.mineways.AiAccess.allowed(act) && host.spec().getShowAi();
        } catch (Throwable ignored) {
        }
        o.put("ai", aiOk);
        o.put("aiSearch", aiOk && com.mineways.AiPolicy.entryAllowed(
                com.mineways.AiTools.FLAGS, com.mineways.AiPolicy.E_SEARCH));
        o.put("aiCard", aiOk && com.mineways.AiPolicy.entryAllowed(
                com.mineways.AiTools.FLAGS, com.mineways.AiPolicy.E_CARD));
        boolean hasUpdate = false;
        try {
            hasUpdate = com.mineways.ui.MwUpdateBus.available.getValue();
        } catch (Throwable ignored) {
        }
        o.put("update", hasUpdate);
        return o.toString();
    }

    /** 关于页：身份卡文案 + 四大分区 + 全部分组（每块带 section 0..3，与原生关于页一致）。 */
    @JavascriptInterface
    public String hostAbout() {
        try {
            String hit = cacheGet("about");
            if (hit != null) return hit;
            String r = onUiSync(new Callable<String>() {
                @Override
                public String call() throws Throwable {
                    return hostAboutUi();
                }
            }, null);
            if (r != null) cachePut("about", r);
            return r != null ? r : err("NO_HOST");
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    private String hostAboutUi() throws Throwable {
        if (!(act instanceof com.mineways.ui.MwUiHost)) return err("NO_HOST");
        com.mineways.ui.MwUiHost host = (com.mineways.ui.MwUiHost) act;
        com.mineways.ui.MwTabMeta meta = host.aboutMeta();
        java.util.List<com.mineways.ui.MwBlock> blocks = host.aboutBlocks();
        JSONObject o = new JSONObject();
        o.put("ok", true);
        JSONObject mj = new JSONObject();
        mj.put("title", ns(meta.title));
        mj.put("hint", ns(meta.hint));
        mj.put("stats", ns(meta.stats));
        o.put("meta", mj);
        JSONArray secs = new JSONArray();
        String[] names = {"概览", "社区", "诊断", "鸣谢"};
        for (String n : names) secs.put(MwStrings.tPage(act, "MainActivity", n));
        o.put("sections", secs);
        JSONArray arr = blocksJson(blocks);
        if (blocks != null) {
            for (int i = 0; i < arr.length() && i < blocks.size(); i++) {
                JSONObject bo = arr.optJSONObject(i);
                if (bo != null) bo.put("section", aboutSectionOf(blocks.get(i) == null ? "" : blocks.get(i).title));
            }
        }
        o.put("blocks", arr);
        return o.toString();
    }

    /** 与 MwScreens.aboutSectionOf 同一套分组（概览 / 社区 / 诊断 / 鸣谢）。 */
    private static int aboutSectionOf(String title) {
        String t = title == null ? "" : title;
        if ("关于本应用".equals(t) || "快捷入口".equals(t) || "设置分享".equals(t)
                || "登录与身份".equals(t) || "个性化".equals(t)) return 0;
        if ("说明与社区".equals(t) || "开发者".equals(t) || "贡献者".equals(t) || "友链".equals(t)) return 1;
        if ("诊断与日志".equals(t) || "云端配置".equals(t)) return 2;
        return 3;
    }

    private static JSONArray blocksJson(java.util.List<com.mineways.ui.MwBlock> blocks) throws Exception {
        JSONArray arr = new JSONArray();
        if (blocks == null) return arr;
        for (com.mineways.ui.MwBlock b : blocks) {
            if (b == null) continue;
            JSONObject bo = new JSONObject();
            bo.put("title", ns(b.title));
            bo.put("subtitle", ns(b.subtitle));
            bo.put("trailing", ns(b.trailing));
            bo.put("grid", b.grid);
            bo.put("expandable", b.expandable);
            JSONArray cells = new JSONArray();
            if (b.cells != null) {
                for (com.mineways.ui.MwCell c : b.cells) {
                    if (c != null) cells.put(cellJson(c));
                }
            }
            bo.put("cells", cells);
            arr.put(bo);
        }
        return arr;
    }

    private static JSONObject cellJson(com.mineways.ui.MwCell c) throws Exception {
        JSONObject o = new JSONObject();
        o.put("title", ns(c.title));
        o.put("sub", ns(c.sub));
        o.put("badge", ns(c.badge));
        o.put("badgeColor", argbHex(c.badgeArgb));
        o.put("value", ns(c.value));
        o.put("paragraph", ns(c.paragraph));
        o.put("note", ns(c.note));
        o.put("noteColor", argbHex(c.noteArgb));
        o.put("actionLabel", ns(c.actionLabel));
        o.put("primary", c.primary);
        o.put("action", c.action);
        o.put("url", ns(c.url));
        o.put("key", c.item != null ? ns(c.item.key) : "");
        o.put("index", c.index);
        o.put("icon", ns(c.iconPath));
        o.put("tint", argbHex(c.tintArgb));
        o.put("row", c.iconRes != 0);
        return o;
    }

    /**
     * 执行宿主动作：把点击原样交回 {@link com.mineways.ui.MwUiHost#run}。
     * action=1（打开条目）时用 key 解析 HomeIndex 条目；其余动作直接把 url 透传。
     */
    @JavascriptInterface
    public String hostRun(final int action, final String key, final String url) {
        try {
            if (action <= 0) return err("BAD_ACTION");
            Boolean ok = onUiSync(new Callable<Boolean>() {
                @Override
                public Boolean call() throws Throwable {
                    if (!(act instanceof com.mineways.ui.MwUiHost)) return Boolean.FALSE;
                    com.mineways.ui.MwUiHost host = (com.mineways.ui.MwUiHost) act;
                    com.mineways.home.HomeIndex.Item item = null;
                    if (action == com.mineways.ui.MwUiHost.ACTION_OPEN_ITEM) {
                        if (key == null || key.trim().isEmpty()) return Boolean.FALSE;
                        item = com.mineways.home.HomeIndex.find(key.trim());
                        if (item == null) {
                            if (isPlazaKey(key) && openPlaza(act)) {
                                clearHostCache();
                                return Boolean.TRUE;
                            }
                            return Boolean.FALSE;
                        }
                    }
                    host.run(action, item, url);
                    clearHostCache();
                    return Boolean.TRUE;
                }
            }, Boolean.FALSE);
            if (ok == null || !ok) {
                return err(action == com.mineways.ui.MwUiHost.ACTION_OPEN_ITEM ? "NOT_FOUND" : "NO_HOST");
            }
            JSONObject o = new JSONObject();
            o.put("ok", true);
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /**
     * 异步执行宿主动作（Stage 4）：投递到主线程后立即返回 {"ok":true,"queued":true}。
     * 插件页点击一律用它 —— 不再让 WebView 的 JS 线程等主线程跑完 host.run()（打开活动 / 弹登录 /
     * 重建列表），点击立刻有反馈；同步版 hostRun 保留给需要立刻知道 NOT_FOUND 的老页面。
     */
    @JavascriptInterface
    public String hostRunAsync(final int action, final String key, final String url) {
        try {
            if (action <= 0) return err("BAD_ACTION");
            act.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    try {
                        clearHostCache();
                        if (!(act instanceof com.mineways.ui.MwUiHost)) return;
                        com.mineways.ui.MwUiHost host = (com.mineways.ui.MwUiHost) act;
                        com.mineways.home.HomeIndex.Item item = null;
                        if (action == com.mineways.ui.MwUiHost.ACTION_OPEN_ITEM) {
                            if (key == null || key.trim().isEmpty()) return;
                            item = com.mineways.home.HomeIndex.find(key.trim());
                            if (item == null) {
                                if (isPlazaKey(key)) openPlaza(act);
                                return;
                            }
                        }
                        host.run(action, item, url);
                    } catch (Throwable ignored) {
                    }
                }
            });
            return "{\"ok\":true,\"queued\":true}";
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 打开 AI 面板并预填文字（受 AiAccess 放行；不通过返回 AI_LOCKED）。 */
    @JavascriptInterface
    public String hostAi(final String text) {
        try {
            Boolean ok = onUiSync(new Callable<Boolean>() {
                @Override
                public Boolean call() throws Throwable {
                    if (!com.mineways.AiAccess.allowed(act)) return Boolean.FALSE;
                    com.mineways.ui.MwAiBus.prefill.setValue(text == null ? "" : text);
                    com.mineways.ui.MwAiBus.open.setValue(true);
                    return Boolean.TRUE;
                }
            }, Boolean.FALSE);
            if (ok == null || !ok) return "{\"ok\":false,\"code\":\"AI_LOCKED\"}";
            JSONObject o = new JSONObject();
            o.put("ok", true);
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 应用名 / 版本 / 深浅色（关于页身份卡用；与 deviceInfo 的区别是带应用显示名）。 */
    @JavascriptInterface
    public String hostApp() {
        try {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            String label = "";
            try {
                android.content.pm.ApplicationInfo ai = act.getApplicationInfo();
                label = String.valueOf(act.getPackageManager().getApplicationLabel(ai));
            } catch (Throwable ignored) {
            }
            o.put("name", label);
            String ver = "";
            long code = 0;
            try {
                android.content.pm.PackageInfo pi = act.getPackageManager()
                        .getPackageInfo(act.getPackageName(), 0);
                ver = pi.versionName == null ? "" : pi.versionName;
                code = android.os.Build.VERSION.SDK_INT >= 28 ? pi.getLongVersionCode() : pi.versionCode;
            } catch (Throwable ignored) {
            }
            o.put("version", ver);
            o.put("versionCode", code);
            o.put("dark", MwViews.isDark(act));
            o.put("accent", String.format("#%06x", MwViews.accent(act) & 0xFFFFFF));
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    private static volatile boolean plazaRefreshing = false;
    private static volatile long plazaRefreshedAt = 0L;
    private static volatile String plazaRefreshError = "";

    /** 资源广场目录摘要与元数据：总数 / 分类 / 精选 / 排行榜 / 创作者 / 合集 / 推荐 / 收藏 / 可更新。 */
    @JavascriptInterface
    public String hostPlaza() {
        try {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            boolean enabled = false;
            boolean allowCloud = false;
            try {
                enabled = com.mineways.plaza.PlazaFlags.on();
                allowCloud = com.mineways.plaza.PlazaFlags.allowCloud();
            } catch (Throwable ignored) {
            }
            o.put("enabled", enabled);
            o.put("allowCloud", allowCloud);
            String submit = "";
            try {
                submit = ns(com.mineways.plaza.PlazaFlags.submitUrl());
            } catch (Throwable ignored) {
            }
            o.put("submitUrl", submit);
            o.put("refreshing", plazaRefreshing);
            o.put("refreshedAt", plazaRefreshedAt);
            o.put("refreshError", ns(plazaRefreshError));
            JSONObject flags = new JSONObject();
            try {
                flags.put("featured", com.mineways.plaza.PlazaFlags.featured());
                flags.put("recommend", com.mineways.plaza.PlazaFlags.recommend());
                flags.put("rankings", com.mineways.plaza.PlazaFlags.rankings());
                flags.put("collections", com.mineways.plaza.PlazaFlags.collections());
                flags.put("creators", com.mineways.plaza.PlazaFlags.creators());
                flags.put("categories", com.mineways.plaza.PlazaFlags.categories());
                flags.put("library", com.mineways.plaza.PlazaFlags.library());
                flags.put("updates", com.mineways.plaza.PlazaFlags.updates());
                flags.put("detail", com.mineways.plaza.PlazaFlags.detail());
                flags.put("detailSpecs", com.mineways.plaza.PlazaFlags.detailSpecs());
                flags.put("detailProtocol", com.mineways.plaza.PlazaFlags.detailProtocol());
            } catch (Throwable ignored) {
            }
            o.put("flags", flags);

            JSONArray categories = new JSONArray();
            JSONArray featured = new JSONArray();
            JSONArray rankings = new JSONArray();
            JSONArray creators = new JSONArray();
            JSONArray collections = new JSONArray();
            JSONArray recommends = new JSONArray();
            JSONArray favoriteIds = new JSONArray();
            JSONArray updateIds = new JSONArray();
            try {
                for (String fid : com.mineways.plaza.PlazaFavorites.ids(act)) favoriteIds.put(fid);
            } catch (Throwable ignored) {
            }
            String featuredTitle = "";
            int count = 0;
            com.mineways.plaza.PlazaCatalog.Snapshot snap = plazaSnap();
            if (snap != null) {
                o.put("version", ns(snap.version));
                o.put("updatedAt", ns(snap.updatedAt));
                if (snap.items != null) count = snap.items.size();
                if (snap.featured != null && snap.featured.ids != null) {
                    featuredTitle = ns(snap.featured.title);
                    o.put("featuredWeek", ns(snap.featured.week));
                    for (int i = 0; i < snap.featured.ids.size() && featured.length() < 9; i++) {
                        com.mineways.plaza.PlazaItem it = snap.byId.get(snap.featured.ids.get(i));
                        if (it == null) continue;
                        if (!allowCloud && it.isCloud()) continue;
                        featured.put(plazaItemJson(it, false));
                    }
                }
                if (snap.search != null && snap.search.categories != null) {
                    for (com.mineways.plaza.PlazaCategory c : snap.search.categories) {
                        JSONObject co = new JSONObject();
                        co.put("id", ns(c.id));
                        co.put("label", ns(c.label));
                        co.put("type", ns(c.type));
                        co.put("tag", ns(c.tag));
                        co.put("level", ns(c.level));
                        co.put("parent", ns(c.parent));
                        categories.put(co);
                    }
                }
                if (snap.rankings != null) {
                    for (com.mineways.plaza.PlazaRanking rk : snap.rankings) {
                        JSONObject ro = new JSONObject();
                        ro.put("id", ns(rk.id));
                        ro.put("title", ns(rk.title));
                        ro.put("kind", ns(rk.kind));
                        ro.put("window", ns(rk.window));
                        JSONArray ents = new JSONArray();
                        for (com.mineways.plaza.PlazaRanking.Entry en : rk.entries) {
                            if (en == null) continue;
                            com.mineways.plaza.PlazaItem it = snap.byId.get(en.id);
                            if (it == null) continue;
                            if (!allowCloud && it.isCloud()) continue;
                            JSONObject eo = plazaItemJson(it, false);
                            eo.put("rank", en.rank);
                            eo.put("delta", en.delta);
                            ents.put(eo);
                        }
                        ro.put("entries", ents);
                        rankings.put(ro);
                    }
                }
                if (snap.creators != null) {
                    for (com.mineways.plaza.PlazaCreator cr : snap.creators) {
                        JSONObject co = new JSONObject();
                        co.put("id", ns(cr.id));
                        co.put("name", ns(cr.name));
                        co.put("avatar", ns(cr.avatar));
                        co.put("bio", ns(cr.bio));
                        co.put("github", ns(cr.github));
                        co.put("homepage", ns(cr.homepage));
                        co.put("official", cr.official);
                        int cc = 0;
                        if (snap.items != null) {
                            for (com.mineways.plaza.PlazaItem it : snap.items) {
                                if (cr.id.equals(it.creatorId)) cc++;
                            }
                        }
                        co.put("count", cc);
                        creators.put(co);
                    }
                }
                if (snap.collections != null) {
                    for (com.mineways.plaza.PlazaCollection cl : snap.collections) {
                        JSONObject co = new JSONObject();
                        co.put("id", ns(cl.id));
                        co.put("title", ns(cl.title));
                        co.put("summary", ns(cl.summary));
                        co.put("kind", ns(cl.kind));
                        co.put("creatorId", ns(cl.creatorId));
                        co.put("cover", ns(cl.cover));
                        co.put("official", cl.official);
                        co.put("isCreator", cl.isCreator());
                        co.put("count", cl.items == null ? 0 : cl.items.size());
                        collections.put(co);
                    }
                }
                try {
                    if (com.mineways.plaza.PlazaFlags.recommend()) {
                        List<com.mineways.plaza.PlazaItem> rec = new com.mineways.plaza.PlazaSearchIndex(snap)
                                .recommendFor(com.mineways.plaza.PlazaUsage.recent(act), 6);
                        if (rec != null) {
                            for (com.mineways.plaza.PlazaItem it : rec) {
                                if (it == null) continue;
                                if (!allowCloud && it.isCloud()) continue;
                                recommends.put(plazaItemJson(it, false));
                            }
                        }
                    }
                } catch (Throwable ignored) {
                }
                try {
                    if (com.mineways.plaza.PlazaFlags.updates() && snap.items != null) {
                        for (com.mineways.plaza.PlazaItem it : snap.items) {
                            if (com.mineways.plaza.PlazaLibrary.hasUpdate(act, it)) updateIds.put(ns(it.id));
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
            o.put("count", count);
            o.put("featuredTitle", featuredTitle);
            o.put("featured", featured);
            o.put("categories", categories);
            o.put("rankings", rankings);
            o.put("creators", creators);
            o.put("collections", collections);
            o.put("recommends", recommends);
            o.put("favoriteIds", favoriteIds);
            o.put("updateIds", updateIds);
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    private com.mineways.plaza.PlazaCatalog.Snapshot plazaSnap() {
        try {
            return com.mineways.plaza.PlazaCatalog.loadCached(act);
        } catch (Throwable t) {
            return null;
        }
    }

    private JSONObject plazaItemJson(com.mineways.plaza.PlazaItem it, boolean detail) throws org.json.JSONException {
        JSONObject o = new JSONObject();
        o.put("id", ns(it.id));
        o.put("title", ns(it.title));
        o.put("summary", ns(it.summary));
        o.put("author", ns(it.author));
        o.put("creatorId", ns(it.creatorId));
        o.put("cover", ns(it.previewCover));
        o.put("type", ns(it.type));
        o.put("typeLabel", ns(it.typeLabel()));
        o.put("sizeText", ns(it.sizeText()));
        o.put("version", ns(it.version));
        o.put("category", ns(it.category));
        o.put("updatedAt", ns(it.updatedAt));
        o.put("official", it.isOfficial());
        o.put("favorite", com.mineways.plaza.PlazaFavorites.isFavorite(act, it.id));
        if (detail) {
            o.put("license", ns(it.licenseLabel()));
            o.put("licenseName", ns(it.licenseName));
            o.put("licenseUrl", ns(it.licenseUrl));
            o.put("attribution", ns(it.attribution));
            o.put("thirdParty", it.thirdParty);
            o.put("tags", new JSONArray(it.tags));
            o.put("gallery", new JSONArray(it.gallery));
            o.put("downloadUrl", ns(it.downloadUrl()));
            o.put("downloaded", com.mineways.plaza.PlazaDownloader.downloaded(act, it) != null);
            o.put("hasUpdate", com.mineways.plaza.PlazaFlags.updates()
                    && com.mineways.plaza.PlazaLibrary.hasUpdate(act, it));
            o.put("protocolName", ns(it.modelProtocolName));
            o.put("protocolUrl", ns(it.modelProtocolUrl));
            o.put("usage", ns(it.modelUsage));
            o.put("format", ns(it.modelFormat));
            o.put("software", ns(it.modelSoftware));
            o.put("polygons", it.modelPolygons);
            o.put("bones", it.modelBones);
            o.put("animations", it.modelAnimations);
            o.put("allowCommercial", it.allowCommercial);
            o.put("allowModify", it.allowModify);
            o.put("requireCredit", it.requireCredit);
            o.put("provider", ns(it.provider));
            o.put("source", ns(it.source));
            o.put("cloudNote", ns(it.cloudNote));
            o.put("releaseTag", ns(it.releaseTag));
        }
        return o;
    }

    /** 目录同步状态：插件页轮询它判断强制刷新是否结束。 */
    @JavascriptInterface
    public String hostPlazaState() {
        try {
            JSONObject r = new JSONObject();
            r.put("ok", true);
            r.put("refreshing", plazaRefreshing);
            r.put("refreshedAt", plazaRefreshedAt);
            r.put("error", ns(plazaRefreshError));
            com.mineways.plaza.PlazaCatalog.Snapshot snap = plazaSnap();
            r.put("count", snap == null || snap.items == null ? 0 : snap.items.size());
            r.put("version", snap == null ? "" : ns(snap.version));
            r.put("updatedAt", snap == null ? "" : ns(snap.updatedAt));
            return r.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 资源广场强制联网刷新目录缓存（后台执行，完成后列表/详情接口即可读到最新目录）。 */
    @JavascriptInterface
    public String hostPlazaRefresh() {
        try {
            JSONObject r = new JSONObject();
            r.put("ok", true);
            r.put("queued", true);
            if (plazaRefreshing) {
                r.put("already", true);
                return r.toString();
            }
            plazaRefreshing = true;
            plazaRefreshError = "";
            synchronized (hostCache) {
                hostCache.remove("plaza");
            }
            final Context app = act.getApplicationContext();
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        com.mineways.plaza.PlazaCatalog.load(app, true);
                        plazaRefreshedAt = System.currentTimeMillis();
                        plazaRefreshError = "";
                    } catch (Throwable t) {
                        plazaRefreshError = String.valueOf(t.getMessage());
                    } finally {
                        plazaRefreshing = false;
                    }
                }
            }, "aff-plaza-refresh").start();
            return r.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 资源广场分类（供插件页顶部 tab）。 */
    @JavascriptInterface
    public String hostPlazaCats() {
        try {
            JSONArray out = new JSONArray();
            com.mineways.plaza.PlazaCatalog.Snapshot snap = plazaSnap();
            if (snap != null && snap.search != null && snap.search.categories != null) {
                for (com.mineways.plaza.PlazaCategory c : snap.search.categories) {
                    if (!c.isBig()) continue;
                    JSONObject o = new JSONObject();
                    o.put("id", ns(c.id));
                    o.put("label", ns(c.label));
                    o.put("type", ns(c.type));
                    out.put(o);
                }
            }
            JSONObject r = new JSONObject();
            r.put("ok", true);
            r.put("items", out);
            return r.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    private static boolean plazaMatchesCat(com.mineways.plaza.PlazaItem it,
                                           com.mineways.plaza.PlazaCatalog.Snapshot snap, String cid) {
        if (cid == null || cid.isEmpty()) return true;
        if (it.hasCategory(cid) || it.hasSubcategory(cid)) return true;
        if (snap.search == null || snap.search.categories == null) return false;
        for (com.mineways.plaza.PlazaCategory c : snap.search.categories) {
            if (!cid.equals(c.id)) continue;
            boolean typeOk = c.type == null || c.type.isEmpty() || "all".equals(c.type) || c.type.equals(it.type);
            boolean tagOk = c.tag == null || c.tag.isEmpty() || (it.tags != null && it.tags.contains(c.tag));
            return typeOk && tagOk;
        }
        return false;
    }

    /** 资源广场列表（分类多选 / 类型 / 收藏过滤，30 条一页）。 */
    @JavascriptInterface
    public String hostPlazaList(String query, String catsCsv, String type, boolean favOnly, int page) {
        try {
            JSONObject r = new JSONObject();
            r.put("ok", true);
            JSONArray out = new JSONArray();
            com.mineways.plaza.PlazaCatalog.Snapshot snap = plazaSnap();
            if (snap == null || snap.items == null) {
                r.put("items", out);
                r.put("hasMore", false);
                r.put("total", 0);
                return r.toString();
            }
            boolean allowCloud = com.mineways.plaza.PlazaFlags.allowCloud();
            String q = query == null ? "" : query.trim();
            String tp = type == null || type.isEmpty() ? "all" : type.trim();
            List<String> cats = new ArrayList<>();
            if (catsCsv != null && !catsCsv.trim().isEmpty()) {
                for (String c : catsCsv.split(",")) {
                    String t = c == null ? "" : c.trim();
                    if (!t.isEmpty()) cats.add(t);
                }
            }
            List<com.mineways.plaza.PlazaItem> base;
            if (!q.isEmpty()) {
                base = new com.mineways.plaza.PlazaSearchIndex(snap).search(q, tp);
            } else {
                base = new ArrayList<>();
                base.addAll(snap.items);
            }
            List<com.mineways.plaza.PlazaItem> matched = new ArrayList<>();
            for (com.mineways.plaza.PlazaItem it : base) {
                if (it == null) continue;
                if (!allowCloud && it.isCloud()) continue;
                if (!"all".equals(tp) && !tp.equals(it.type)) continue;
                if (!cats.isEmpty()) {
                    boolean ok = false;
                    for (String cid : cats) {
                        if (plazaMatchesCat(it, snap, cid)) { ok = true; break; }
                    }
                    if (!ok) continue;
                }
                if (favOnly && !com.mineways.plaza.PlazaFavorites.isFavorite(act, it.id)) continue;
                matched.add(it);
            }
            if (q.isEmpty()) {
                java.util.Collections.sort(matched, new java.util.Comparator<com.mineways.plaza.PlazaItem>() {
                    @Override
                    public int compare(com.mineways.plaza.PlazaItem a, com.mineways.plaza.PlazaItem b) {
                        String x = a.updatedAt == null ? "" : a.updatedAt;
                        String y = b.updatedAt == null ? "" : b.updatedAt;
                        return y.compareTo(x);
                    }
                });
            }
            int from = Math.max(0, page) * 30;
            for (int i = from; i < matched.size() && i < from + 30; i++) {
                out.put(plazaItemJson(matched.get(i), false));
            }
            r.put("items", out);
            r.put("hasMore", from + 30 < matched.size());
            r.put("total", matched.size());
            return r.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 资源广场列表（旧接口：query 搜索，category 分类，page 从 0 起，每页 30 条）。 */
    @JavascriptInterface
    public String hostPlazaItems(String query, String category, int page) {
        return hostPlazaList(query, category == null ? "" : category, "all", false, page);
    }

    /** 资源详情。 */
    @JavascriptInterface
    public String hostPlazaItem(String id) {
        try {
            com.mineways.plaza.PlazaCatalog.Snapshot snap = plazaSnap();
            com.mineways.plaza.PlazaItem it = snap == null || id == null ? null : snap.byId.get(id.trim());
            if (it == null) return err("NOT_FOUND");
            JSONObject r = plazaItemJson(it, true);
            r.put("ok", true);
            return r.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 收藏切换。 */
    @JavascriptInterface
    public String hostPlazaFav(String id) {
        try {
            boolean on = com.mineways.plaza.PlazaFavorites.toggle(act, id);
            JSONObject r = new JSONObject();
            r.put("ok", true);
            r.put("favorite", on);
            return r.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 下载资源（后台线程，立即返回 {"ok":true,"queued":true}）。 */
    @JavascriptInterface
    public String hostPlazaDownload(final String id) {
        try {
            if (id == null || id.trim().isEmpty()) return err("BAD_ID");
            final com.mineways.plaza.PlazaCatalog.Snapshot snap = plazaSnap();
            final com.mineways.plaza.PlazaItem it = snap == null ? null : snap.byId.get(id.trim());
            if (it == null) return err("NOT_FOUND");
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        java.io.File f = com.mineways.plaza.PlazaDownloader.download(act, it, null, null);
                        if (com.mineways.plaza.PlazaPluginInstall.isPlugin(it)) {
                            com.mineways.plaza.PlazaPluginInstall.afterDownload(act, it, f);
                        } else {
                            act.runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    toast("已下载 " + it.title);
                                }
                            });
                        }
                    } catch (Throwable t) {
                        final String msg = String.valueOf(t.getMessage());
                        act.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                toast("下载失败：" + msg);
                            }
                        });
                    }
                }
            }, "aff-plaza-dl").start();
            JSONObject r = new JSONObject();
            r.put("ok", true);
            r.put("queued", true);
            return r.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 打开已下载资源。 */
    @JavascriptInterface
    public String hostPlazaOpen(String id) {
        try {
            com.mineways.plaza.PlazaCatalog.Snapshot snap = plazaSnap();
            com.mineways.plaza.PlazaItem it = snap == null || id == null ? null : snap.byId.get(id.trim());
            if (it == null) return err("NOT_FOUND");
            java.io.File f = com.mineways.plaza.PlazaDownloader.downloaded(act, it);
            if (f == null || !f.isFile()) return err("NOT_DOWNLOADED");
            if (com.mineways.plaza.PlazaPluginInstall.openOrInstall(act, it, f)) {
                JSONObject r = new JSONObject();
                r.put("ok", true);
                r.put("installing", true);
                return r.toString();
            }
            Uri u = androidx.core.content.FileProvider.getUriForFile(
                    act, act.getPackageName() + ".fileprovider", f);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(u, "application/zip");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            act.startActivity(i);
            JSONObject r = new JSONObject();
            r.put("ok", true);
            return r.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 合集详情（标题 / 简介 / 资源列表）。 */
    @JavascriptInterface
    public String hostPlazaCollection(String id) {
        try {
            com.mineways.plaza.PlazaCatalog.Snapshot snap = plazaSnap();
            com.mineways.plaza.PlazaCollection col = null;
            if (snap != null && snap.collections != null && id != null) {
                for (com.mineways.plaza.PlazaCollection c : snap.collections) {
                    if (id.trim().equals(c.id)) { col = c; break; }
                }
            }
            if (col == null) return err("NOT_FOUND");
            boolean allowCloud = com.mineways.plaza.PlazaFlags.allowCloud();
            JSONObject r = new JSONObject();
            r.put("ok", true);
            r.put("id", ns(col.id));
            r.put("title", ns(col.title));
            r.put("summary", ns(col.summary));
            r.put("official", col.official);
            JSONArray arr = new JSONArray();
            for (com.mineways.plaza.PlazaItem it : snap.collectionItems(col)) {
                if (it == null) continue;
                if (!allowCloud && it.isCloud()) continue;
                arr.put(plazaItemJson(it, false));
            }
            r.put("items", arr);
            return r.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 创作者详情（资料 + 名下资源）。 */
    @JavascriptInterface
    public String hostPlazaCreator(String id) {
        try {
            com.mineways.plaza.PlazaCatalog.Snapshot snap = plazaSnap();
            com.mineways.plaza.PlazaCreator cr = null;
            if (snap != null && snap.creators != null && id != null) {
                for (com.mineways.plaza.PlazaCreator c : snap.creators) {
                    if (id.trim().equals(c.id)) { cr = c; break; }
                }
            }
            if (cr == null) return err("NOT_FOUND");
            boolean allowCloud = com.mineways.plaza.PlazaFlags.allowCloud();
            JSONObject r = new JSONObject();
            r.put("ok", true);
            JSONObject co = new JSONObject();
            co.put("id", ns(cr.id));
            co.put("name", ns(cr.name));
            co.put("avatar", ns(cr.avatar));
            co.put("bio", ns(cr.bio));
            co.put("github", ns(cr.github));
            co.put("homepage", ns(cr.homepage));
            co.put("official", cr.official);
            r.put("creator", co);
            JSONArray arr = new JSONArray();
            if (snap.items != null) {
                for (com.mineways.plaza.PlazaItem it : snap.items) {
                    if (it == null || !cr.id.equals(it.creatorId)) continue;
                    if (!allowCloud && it.isCloud()) continue;
                    arr.put(plazaItemJson(it, false));
                }
            }
            r.put("items", arr);
            return r.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 资源管家：已下载资源列表与可更新标记。 */
    @JavascriptInterface
    public String hostPlazaLibrary() {
        try {
            com.mineways.plaza.PlazaCatalog.Snapshot snap = plazaSnap();
            JSONArray out = new JSONArray();
            long total = 0;
            for (com.mineways.plaza.PlazaLibrary.Entry e : com.mineways.plaza.PlazaLibrary.list(act)) {
                JSONObject o = new JSONObject();
                com.mineways.plaza.PlazaItem it = snap == null ? null : snap.byId.get(e.id);
                o.put("id", ns(e.id));
                o.put("title", ns(e.title));
                o.put("type", ns(e.type));
                o.put("size", e.size);
                o.put("sizeText", com.mineways.plaza.PlazaRepo.humanSize(e.size));
                o.put("releaseTag", ns(e.releaseTag));
                o.put("path", ns(e.path));
                o.put("downloadedAt", e.downloadedAt);
                if (it != null) {
                    o.put("version", ns(it.version));
                    o.put("cover", ns(it.previewCover));
                    o.put("typeLabel", ns(it.typeLabel()));
                    o.put("hasUpdate", com.mineways.plaza.PlazaFlags.updates()
                            && com.mineways.plaza.PlazaLibrary.hasUpdate(act, it));
                }
                total += Math.max(0, e.size);
                out.put(o);
            }
            JSONObject r = new JSONObject();
            r.put("ok", true);
            r.put("items", out);
            r.put("totalSize", total);
            r.put("sizeText", com.mineways.plaza.PlazaRepo.humanSize(total));
            return r.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 从资源管家删除已下载资源。 */
    @JavascriptInterface
    public String hostPlazaRemove(String id) {
        try {
            if (id == null || id.trim().isEmpty()) return err("BAD_ID");
            com.mineways.plaza.PlazaLibrary.remove(act, id.trim());
            JSONObject r = new JSONObject();
            r.put("ok", true);
            return r.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 广场缓存占用统计。 */
    @JavascriptInterface
    public String hostPlazaCacheStats() {
        try {
            com.mineways.plaza.PlazaCache.Stats st = com.mineways.plaza.PlazaCache.stats(act);
            JSONObject r = new JSONObject();
            r.put("ok", true);
            r.put("cover", st.cover);
            r.put("preview", st.preview);
            r.put("models", st.models);
            r.put("total", st.total());
            r.put("totalText", com.mineways.plaza.PlazaRepo.humanSize(st.total()));
            r.put("coverText", com.mineways.plaza.PlazaRepo.humanSize(st.cover));
            r.put("previewText", com.mineways.plaza.PlazaRepo.humanSize(st.preview));
            r.put("modelsText", com.mineways.plaza.PlazaRepo.humanSize(st.models));
            return r.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 清理广场缓存：scope = preview / library / all。 */
    @JavascriptInterface
    public String hostPlazaCacheClear(String scope) {
        try {
            String s = scope == null ? "" : scope.trim();
            long freed = 0;
            if ("preview".equals(s) || "all".equals(s)) {
                freed += com.mineways.plaza.PlazaCache.clearPreview(act);
            }
            if ("library".equals(s) || "all".equals(s)) {
                long before = com.mineways.plaza.PlazaLibrary.totalSize(act);
                for (com.mineways.plaza.PlazaLibrary.Entry e : com.mineways.plaza.PlazaLibrary.list(act)) {
                    com.mineways.plaza.PlazaLibrary.remove(act, e.id);
                }
                freed += before;
            }
            JSONObject r = new JSONObject();
            r.put("ok", true);
            r.put("freed", freed);
            r.put("freedText", com.mineways.plaza.PlazaRepo.humanSize(freed));
            return r.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    // ---------------------------------------------------------------- 页面接管：任务 / 消息 / 插件 / 存储（Stage 6）

    private static JSONObject jobJson(com.mineways.jobs.Job j) {
        JSONObject o = new JSONObject();
        try {
            o.put("id", ns(j.id));
            o.put("kind", ns(j.kind));
            o.put("title", ns(j.title));
            o.put("detail", ns(j.detail));
            o.put("state", ns(j.state));
            o.put("stateLabel", ns(j.stateLabel()));
            o.put("message", ns(j.message));
            o.put("result", ns(j.result));
            o.put("error", ns(j.error));
            o.put("percent", j.percent());
            o.put("active", j.active());
            o.put("createdAt", j.createdAt);
            o.put("updatedAt", j.updatedAt);
            o.put("startedAt", j.startedAt);
            o.put("finishedAt", j.finishedAt);
            boolean retry = false;
            try { retry = com.mineways.jobs.JobCenter.canRetry(j.id); } catch (Throwable ignored) {}
            o.put("canRetry", retry);
        } catch (Throwable ignored) {
        }
        return o;
    }

    /** 关闭当前插件页 / 返回上一级（微信风格导航栏返回键）。 */
    @JavascriptInterface
    public String hostBack() {
        try {
            if (act instanceof PluginHostActivity) {
                ((PluginHostActivity) act).hostBack();
            } else {
                act.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        act.finish();
                    }
                });
            }
            JSONObject o = new JSONObject();
            o.put("ok", true);
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 直接关闭当前插件页。 */
    @JavascriptInterface
    public String hostFinish() {
        try {
            act.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    act.finish();
                }
            });
            JSONObject o = new JSONObject();
            o.put("ok", true);
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 打开原生页面（绕过页面接管）：jobs / inbox / plugins / storage。 */
    @JavascriptInterface
    public String hostOpenNative(String target) {
        try {
            boolean ok = PluginHostActivity.openNative(act, target);
            if (ok && act instanceof PluginHostActivity) {
                // 插件页切到原生页后关闭自己：返回键直接回上一级，不再回到被替换的插件页
                final Activity a = act;
                a.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        try { a.finish(); } catch (Throwable ignored) {}
                    }
                });
            }
            JSONObject o = new JSONObject();
            o.put("ok", ok);
            if (!ok) o.put("code", "UNKNOWN_TARGET");
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    // ---- 任务中心

    /** 任务中心：任务列表（进行中 + 历史）与计数。 */
    @JavascriptInterface
    public String hostJobs() {
        if (!allowed("jobs.read")) return err("PERM_DENIED");
        try {
            JSONObject r = new JSONObject();
            r.put("ok", true);
            boolean enabled = false;
            try { enabled = com.mineways.jobs.JobFlags.on(); } catch (Throwable ignored) {}
            r.put("enabled", enabled);
            JSONArray arr = new JSONArray();
            int running = 0, queued = 0, history = 0;
            if (enabled) {
                List<com.mineways.jobs.Job> all = com.mineways.jobs.JobCenter.list();
                for (int i = 0; i < all.size(); i++) {
                    com.mineways.jobs.Job j = all.get(i);
                    if (j == null) continue;
                    if (com.mineways.jobs.Job.RUNNING.equals(j.state)) running++;
                    else if (com.mineways.jobs.Job.QUEUED.equals(j.state)) queued++;
                    else history++;
                    arr.put(jobJson(j));
                }
            }
            r.put("jobs", arr);
            r.put("running", running);
            r.put("queued", queued);
            r.put("history", history);
            return r.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 取消进行中的任务。 */
    @JavascriptInterface
    public String hostJobCancel(String id) {
        if (!allowed("jobs.write")) return err("PERM_DENIED");
        try {
            boolean ok = com.mineways.jobs.JobCenter.cancel(id == null ? "" : id.trim());
            JSONObject o = new JSONObject();
            o.put("ok", ok);
            if (!ok) o.put("code", "FAILED");
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 重试可重试的历史任务。 */
    @JavascriptInterface
    public String hostJobRetry(String id) {
        if (!allowed("jobs.write")) return err("PERM_DENIED");
        try {
            String nid = com.mineways.jobs.JobCenter.retry(id == null ? "" : id.trim());
            JSONObject o = new JSONObject();
            o.put("ok", nid != null);
            o.put("id", nid == null ? "" : nid);
            if (nid == null) o.put("code", "NOT_RETRYABLE");
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 移除一条历史任务。 */
    @JavascriptInterface
    public String hostJobRemove(String id) {
        if (!allowed("jobs.write")) return err("PERM_DENIED");
        try {
            boolean ok = com.mineways.jobs.JobCenter.remove(id == null ? "" : id.trim());
            JSONObject o = new JSONObject();
            o.put("ok", ok);
            if (!ok) o.put("code", "FAILED");
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 清空全部已完成 / 已结束的历史任务。 */
    @JavascriptInterface
    public String hostJobClear() {
        if (!allowed("jobs.write")) return err("PERM_DENIED");
        try {
            int n = com.mineways.jobs.JobCenter.clearFinished();
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("cleared", n);
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 提交一个自检任务（只走队列 / 进度 / 通知 / 取消，不改动任何文件）。 */
    @JavascriptInterface
    public String hostJobSelftest() {
        if (!allowed("jobs.write")) return err("PERM_DENIED");
        try {
            String id = com.mineways.jobs.JobSelftest.start();
            JSONObject o = new JSONObject();
            o.put("ok", id != null);
            o.put("id", id == null ? "" : id);
            if (id == null) o.put("code", "DISABLED");
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    // ---- 消息中心

    /** 消息中心：公告（含已读状态）+ 最近任务动态 + 更新闸门状态。只读，不改已读标记。 */
    @JavascriptInterface
    public String hostInbox() {
        if (!allowed("inbox.read")) return err("PERM_DENIED");
        try {
            JSONObject r = new JSONObject();
            r.put("ok", true);
            boolean enabled = false;
            try { enabled = com.mineways.InboxFlags.on(); } catch (Throwable ignored) {}
            r.put("enabled", enabled);
            if (!enabled) return r.toString();
            JSONObject data = com.mineways.InboxData.build(act);
            java.util.Iterator<String> it = data.keys();
            while (it.hasNext()) {
                String k = it.next();
                r.put(k, data.opt(k));
            }
            return r.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    // ---- 插件中心

    /** 插件中心：已安装插件 / 主题包 / 页面接管条数 / 云端下架与黑名单。 */
    @JavascriptInterface
    public String hostPlugins() {
        if (!allowed("plugins.read")) return err("PERM_DENIED");
        try {
            JSONObject r = new JSONObject();
            r.put("ok", true);
            boolean systemOn = false, centerOn = false;
            try { systemOn = PluginManager.systemOn(); } catch (Throwable ignored) {}
            try { centerOn = PluginManager.centerOn(); } catch (Throwable ignored) {}
            r.put("systemOn", systemOn);
            r.put("centerOn", centerOn);
            r.put("max", PluginManager.MAX_PLUGINS);
            PluginManager mgr = PluginManager.get(act);
            List<PluginPackage> all = mgr.all();
            JSONArray arr = new JSONArray();
            for (int i = 0; i < all.size(); i++) {
                PluginPackage p = all.get(i);
                if (p == null) continue;
                JSONObject o = new JSONObject();
                o.put("id", ns(p.id));
                o.put("name", ns(p.name));
                o.put("version", ns(p.version));
                o.put("builtin", p.builtin);
                o.put("enabled", p.enabled);
                o.put("autoDisabled", p.autoDisabled);
                boolean active = false;
                try { active = mgr.enabled(p); } catch (Throwable ignored) {}
                o.put("active", active);
                o.put("self", m != null && m.id.equals(p.id));
                int crashes = 0;
                try { crashes = mgr.crashCount(p.id); } catch (Throwable ignored) {}
                o.put("crashes", crashes);
                String desc = "";
                String author = p.author == null ? "" : p.author;
                JSONArray perms = new JSONArray();
                if (p.manifest != null) {
                    desc = p.manifest.description == null ? "" : p.manifest.description;
                    if (p.manifest.authorName != null && !p.manifest.authorName.isEmpty()) {
                        author = p.manifest.authorName;
                    }
                    for (int k = 0; k < p.manifest.permissions.size(); k++) {
                        perms.put(ns(p.manifest.permissions.get(k)));
                    }
                }
                o.put("desc", ns(desc));
                o.put("author", ns(author));
                o.put("permissions", perms);
                int settingsCount = 0;
                try { settingsCount = PluginSettings.itemsFor(act, p.id).size(); } catch (Throwable ignored) {}
                o.put("settingsCount", settingsCount);
                o.put("hasSettings", settingsCount > 0);
                arr.put(o);
            }
            r.put("plugins", arr);
            r.put("installed", all.size());
            // 主题包
            JSONArray themes = new JSONArray();
            PluginThemes.Theme cur = null;
            try { cur = PluginThemes.selected(act); } catch (Throwable ignored) {}
            List<PluginThemes.Theme> tl = PluginThemes.listThemes(act);
            for (int i = 0; i < tl.size(); i++) {
                PluginThemes.Theme th = tl.get(i);
                if (th == null) continue;
                JSONObject o = new JSONObject();
                o.put("pluginId", ns(th.pluginId));
                String pname = "";
                try {
                    PluginPackage pp = mgr.find(th.pluginId);
                    if (pp != null) pname = ns(pp.name);
                } catch (Throwable ignored) {}
                o.put("pluginName", pname);
                o.put("name", ns(th.name));
                o.put("file", ns(th.file));
                boolean active = cur != null && cur.pluginId != null && cur.pluginId.equals(th.pluginId)
                        && cur.file != null && cur.file.equals(th.file);
                o.put("active", active);
                JSONObject fest = null;
                try { fest = PluginThemes.readFestival(act, th); } catch (Throwable ignored) {}
                o.put("hasFestival", fest != null);
                String ft = "";
                if (fest != null) {
                    ft = fest.has("style") ? fest.optString("style") : "crimson";
                    if (fest.has("intensity")) ft += " · 强度 " + fest.optInt("intensity", 100);
                }
                o.put("festivalText", ft);
                themes.put(o);
            }
            r.put("themes", themes);
            int ov = 0;
            try { ov = PluginPages.rules(act).size(); } catch (Throwable ignored) {}
            r.put("overrideCount", ov);
            JSONArray removed = new JSONArray();
            try { removed = new JSONArray(mgr.cloudRemovedNotes()); } catch (Throwable ignored) {}
            r.put("cloudRemoved", removed);
            JSONArray blocked = new JSONArray();
            try { blocked = new JSONArray(mgr.blockedIds()); } catch (Throwable ignored) {}
            r.put("blocked", blocked);
            return r.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 启用 / 停用插件；停用的是当前插件自身时，立刻关闭当前页并回落原生插件中心。 */
    @JavascriptInterface
    public String hostPluginToggle(String id, boolean on) {
        if (!allowed("plugins.manage")) return err("PERM_DENIED");
        try {
            String pid = id == null ? "" : id.trim();
            if (pid.isEmpty()) return err("BAD_ID");
            final PluginManager mgr = PluginManager.get(act);
            PluginPackage p = mgr.find(pid);
            if (p == null) return err("NOT_FOUND");
            final boolean self = m != null && pid.equals(m.id);
            mgr.setEnabled(pid, on);
            clearHostCache();
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("enabled", on);
            o.put("self", self);
            String out = o.toString();
            if (self && !on) {
                act.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            if (act instanceof PluginHostActivity) {
                                ((PluginHostActivity) act).fallbackToNativeCenter();
                            } else {
                                PluginHostActivity.openNative(act, "PluginCenterActivity");
                                act.finish();
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }
            return out;
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 卸载插件（内置插件不可卸载）；卸载的是当前插件自身时回落原生插件中心。 */
    @JavascriptInterface
    public String hostPluginUninstall(String id) {
        if (!allowed("plugins.manage")) return err("PERM_DENIED");
        try {
            String pid = id == null ? "" : id.trim();
            if (pid.isEmpty()) return err("BAD_ID");
            final PluginManager mgr = PluginManager.get(act);
            PluginPackage p = mgr.find(pid);
            if (p == null) return err("NOT_FOUND");
            if (p.builtin) return err("BUILTIN");
            final boolean self = m != null && pid.equals(m.id);
            boolean ok = mgr.uninstall(pid, true);
            clearHostCache();
            JSONObject o = new JSONObject();
            o.put("ok", ok);
            o.put("self", self);
            if (!ok) o.put("code", "FAILED");
            String out = o.toString();
            if (ok && self) {
                act.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            if (act instanceof PluginHostActivity) {
                                ((PluginHostActivity) act).fallbackToNativeCenter();
                            } else {
                                PluginHostActivity.openNative(act, "PluginCenterActivity");
                                act.finish();
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }
            return out;
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 打开某个插件的设置页（原生 PluginSettingsActivity，不在接管名单内）。 */
    @JavascriptInterface
    public String hostPluginSettings(String id) {
        if (!allowed("plugins.manage")) return err("PERM_DENIED");
        try {
            String pid = id == null ? "" : id.trim();
            if (pid.isEmpty()) return err("BAD_ID");
            final PluginPackage p = PluginManager.get(act).find(pid);
            if (p == null) return err("NOT_FOUND");
            act.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    try {
                        act.startActivity(PluginSettingsActivity.intent(act, p.id));
                    } catch (Throwable ignored) {
                    }
                }
            });
            JSONObject o = new JSONObject();
            o.put("ok", true);
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 打开系统文件选择器导入插件 zip，并等待安装结果（阻塞桥线程，最长 600s）。 */
    @JavascriptInterface
    public String hostPluginImport() {
        if (!allowed("plugins.manage")) return err("PERM_DENIED");
        try {
            pluginImportResult = null;
            final CountDownLatch latch = new CountDownLatch(1);
            pluginImportLatch = latch;
            act.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                        i.addCategory(Intent.CATEGORY_OPENABLE);
                        i.setType("*/*");
                        act.startActivityForResult(i, REQ_PLUGIN_IMPORT);
                    } catch (Throwable t) {
                        pluginImportResult = err("PICK_FAILED");
                        latch.countDown();
                    }
                }
            });
            boolean done = latch.await(600, TimeUnit.SECONDS);
            if (!done) return err("TIMEOUT");
            String res = pluginImportResult;
            return res == null ? err("CANCELLED") : res;
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 原生页导入插件 zip：直接按已授权的 content Uri 安装（无需 onActivityResult 转发；请在子线程调用）。 */
    @JavascriptInterface
    public String importPluginUri(String uriString) {
        if (!allowed("plugins.manage")) return err("PERM_DENIED");
        try {
            if (uriString == null || uriString.trim().isEmpty()) return err("NO_URI");
            final Uri uri = Uri.parse(uriString.trim());
            final Context app = act.getApplicationContext();
            PluginInstaller.Result r = PluginManager.get(app).install(app, uri, false);
            JSONObject o = new JSONObject();
            o.put("ok", r.ok);
            o.put("message", r.message == null ? "" : r.message);
            if (r.pkg != null) {
                o.put("id", ns(r.pkg.id));
                o.put("name", ns(r.pkg.name));
                o.put("version", ns(r.pkg.version));
            }
            return o.toString();
        } catch (Throwable t) {
            return err("INSTALL_FAILED");
        }
    }

    /** 切换主题包（准备背景图 → 选择 → 节庆覆盖 → 立刻把新令牌推给当前插件页）。 */
    @JavascriptInterface
    public String hostThemeSelect(String pluginId, String file) {
        if (!allowed("plugins.manage")) return err("PERM_DENIED");
        try {
            String pid = pluginId == null ? "" : pluginId.trim();
            String f = file == null ? "" : file.trim();
            PluginThemes.Theme th = null;
            List<PluginThemes.Theme> tl = PluginThemes.listThemes(act);
            for (int i = 0; i < tl.size(); i++) {
                PluginThemes.Theme t = tl.get(i);
                if (t != null && pid.equals(t.pluginId) && f.equals(t.file)) {
                    th = t;
                    break;
                }
            }
            if (th == null) return err("NOT_FOUND");
            try {
                PluginThemes.prepareBackground(act.getApplicationContext(), th);
            } catch (Throwable ignored) {
            }
            final PluginThemes.Theme sel = th;
            Boolean ok = onUiSync(new Callable<Boolean>() {
                @Override
                public Boolean call() throws Throwable {
                    PluginThemes.select(act, sel);
                    PluginThemes.applyFestival(act, sel);
                    if (act instanceof PluginHostActivity) {
                        ((PluginHostActivity) act).pushThemeNow();
                    }
                    return Boolean.TRUE;
                }
            }, Boolean.FALSE);
            if (ok == null || !ok) return err("FAILED");
            clearHostCache();
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("name", ns(th.name));
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 取消当前主题包（回到默认 / 节庆主题），并把新令牌推给当前插件页。 */
    @JavascriptInterface
    public String hostThemeClear() {
        if (!allowed("plugins.manage")) return err("PERM_DENIED");
        try {
            Boolean ok = onUiSync(new Callable<Boolean>() {
                @Override
                public Boolean call() throws Throwable {
                    PluginThemes.select(act, null);
                    PluginThemes.applyFestival(act, null);
                    if (act instanceof PluginHostActivity) {
                        ((PluginHostActivity) act).pushThemeNow();
                    }
                    return Boolean.TRUE;
                }
            }, Boolean.FALSE);
            if (ok == null || !ok) return err("FAILED");
            clearHostCache();
            JSONObject o = new JSONObject();
            o.put("ok", true);
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    // ---- 存储中心

    private static JSONObject storageItemJson(com.mineways.storage.StorageCenter.Item it) {
        JSONObject o = new JSONObject();
        try {
            o.put("label", ns(it.label));
            o.put("rawName", ns(it.rawName));
            o.put("bytes", it.bytes);
            o.put("bytesText", com.mineways.storage.StorageCenter.format(it.bytes));
            o.put("files", it.files);
            o.put("cache", it.cache);
        } catch (Throwable ignored) {
        }
        return o;
    }

    private static JSONObject storageReportJson(com.mineways.storage.StorageCenter.Report sr) {
        JSONObject o = new JSONObject();
        try {
            o.put("cacheBytes", sr.cacheBytes);
            o.put("dataBytes", sr.dataBytes);
            o.put("freeBytes", sr.freeBytes);
            o.put("totalBytes", sr.totalBytes);
            o.put("cacheText", com.mineways.storage.StorageCenter.format(sr.cacheBytes));
            o.put("dataText", com.mineways.storage.StorageCenter.format(sr.dataBytes));
            o.put("freeText", com.mineways.storage.StorageCenter.format(sr.freeBytes));
            o.put("totalText", com.mineways.storage.StorageCenter.format(sr.totalBytes));
            JSONArray ca = new JSONArray();
            if (sr.cache != null) {
                for (int i = 0; i < sr.cache.size(); i++) {
                    ca.put(storageItemJson(sr.cache.get(i)));
                }
            }
            JSONArray da = new JSONArray();
            if (sr.data != null) {
                for (int i = 0; i < sr.data.size(); i++) {
                    da.put(storageItemJson(sr.data.get(i)));
                }
            }
            o.put("cache", ca);
            o.put("data", da);
            o.put("scannedAt", sr.scannedAt);
        } catch (Throwable ignored) {
        }
        return o;
    }

    /**
     * 存储中心：首次 / 过期 / 清理后返回 scanning=true 并在后台扫描，页面轮询到 ready=true。
     * 结果缓存 15 秒，避免每次轮询都重扫磁盘。
     */
    @JavascriptInterface
    public String hostStorage() {
        if (!allowed("storage.read")) return err("PERM_DENIED");
        try {
            JSONObject r = new JSONObject();
            r.put("ok", true);
            boolean enabled = false;
            try { enabled = com.mineways.storage.StorageFlags.on(); } catch (Throwable ignored) {}
            r.put("enabled", enabled);
            if (!enabled) return r.toString();
            long now = System.currentTimeMillis();
            boolean scanning = storageScanning;
            JSONObject rep = storageReport;
            if (!scanning && !storageClearing && (rep == null || now - storageReportAt > 15000L)) {
                storageScanning = true;
                scanning = true;
                final Context app = act.getApplicationContext();
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            com.mineways.storage.StorageCenter.Report sr =
                                    com.mineways.storage.StorageCenter.scan(app);
                            storageReport = storageReportJson(sr);
                            storageReportAt = System.currentTimeMillis();
                        } catch (Throwable t) {
                            storageReport = null;
                        } finally {
                            storageScanning = false;
                        }
                    }
                }, "aff-storage-scan").start();
            }
            r.put("clearing", storageClearing);
            r.put("scanning", scanning || storageClearing);
            if (rep != null && !storageClearing) {
                r.put("ready", true);
                java.util.Iterator<String> it = rep.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    r.put(k, rep.opt(k));
                }
            } else {
                r.put("ready", false);
            }
            return r.toString();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 强制重新扫描存储占用（清掉 15 秒缓存后立即返回 scanning=true，页面继续轮询 hostStorage）。 */
    @JavascriptInterface
    public String hostStorageRescan() {
        if (!allowed("storage.read")) return err("PERM_DENIED");
        try {
            storageReport = null;
            storageReportAt = 0L;
            return hostStorage();
        } catch (Throwable t) {
            return err("ERROR");
        }
    }

    /** 清理缓存（后台线程；完成后清掉扫描缓存，页面下次 hostStorage() 会自动重扫）。 */
    @JavascriptInterface
    public String hostStorageClear() {
        if (!allowed("storage.write")) return err("PERM_DENIED");
        try {
            JSONObject o = new JSONObject();
            if (storageClearing) {
                o.put("ok", true);
                o.put("busy", true);
                return o.toString();
            }
            storageClearing = true;
            final Context app = act.getApplicationContext();
            new Thread(new Runnable() {
                @Override
                public void run() {
                    long freed = 0;
                    try {
                        freed = com.mineways.storage.StorageCenter.clearCache(app);
                    } catch (Throwable ignored) {
                    }
                    storageReport = null;
                    storageReportAt = 0L;
                    storageClearing = false;
                    final long f = freed;
                    act.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                toast(f > 0 ? "已释放 " + com.mineways.storage.StorageCenter.format(f)
                                        : "没有可清理的缓存");
                            } catch (Throwable ignored) {
                            }
                        }
                    });
                }
            }, "aff-storage-clear").start();
            o.put("ok", true);
            o.put("queued", true);
            return o.toString();
        } catch (Throwable t) {
            return err("ERROR");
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
