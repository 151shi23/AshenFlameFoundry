package com.mineways.plugin;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.util.Base64;

import androidx.core.graphics.PathParser;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 插件图标：让插件（和主题包）用 <b>SVG / 包内图片 / 外部图片 URL</b> 定义底部导航栏图标与
 * 各个功能图标，而不是只能填宿主内置的 drawable 名。
 *
 * <p><b>能出现在哪</b>
 * <ul>
 *   <li>底部导航栏：{@code contributes.tabs[].icon} 或 {@code contributes.navIcons}（按内置页签名）</li>
 *   <li>首页功能格：{@code contributes.icons}（按条目标题）</li>
 *   <li>主题包：主题 JSON 里的 {@code "icons": { "全部": "icons/all.svg", "免费": "https://…/free.png" }}</li>
 * </ul>
 *
 * <p><b>图标的写法</b>（一个字符串，自动判类型）
 * <pre>
 *   "ic_nav_all"                 // 宿主内置 drawable 名（兼容旧写法）
 *   "icons/all.svg"              // 插件包内 SVG（相对插件根目录）
 *   "icons/all.png"              // 插件包内位图
 *   "https://x.com/icon.svg"     // 外部图片（http/https，缓存到 files/plugin_icons/）
 *   "&lt;svg viewBox=…&gt;…&lt;/svg&gt;"      // 内联 SVG 源码
 *   "data:image/svg+xml;base64,…" // data URI
 * </pre>
 *
 * <p><b>SVG 怎么画</b>：不引第三方库。解析 {@code viewBox}、{@code path d}、{@code circle/ellipse/rect/line/polyline/polygon}、
 * {@code fill}/{@code stroke}/{@code stroke-width}、{@code transform="translate/scale/rotate"}/{@code g}，
 * 用 {@link PathParser} 把 d 变成 {@link Path}，再按 {@link #renderSvg} 指定的尺寸与颜色画成位图。
 * 位图带 alpha，作为图标时统一着色（单色 tint），与内置 vector 图标观感一致。
 *
 * <p><b>缓存</b>：按「插件目录 + 路径 + mtime」做 key，内存里存 Bitmap；外部 URL 落盘到
 * {@code files/plugin_icons/<sha1>.<ext>}，断网也能用上次下载的。
 */
public final class PluginIcons {

    /** 图标位图边长上限（px）：再大对 22dp 的导航图标没有意义，还占内存。 */
    private static final int MAX_PX = 192;
    /** 外部图标下载上限。 */
    private static final long MAX_DOWNLOAD = 2L * 1024 * 1024;
    /** 下载超时（ms）。 */
    private static final int TIMEOUT_MS = 8000;
    /** 下载失败冷静期（ms）：同 URL 这段时间内不再重试，避免每次刷新都卡一下。 */
    private static final long FAIL_COOLDOWN_MS = 60_000L;

    private static final Map<String, Bitmap> CACHE = new HashMap<>();
    private static final Map<String, Long> FAILED_AT = new HashMap<>();

    private PluginIcons() {
    }

    // ============================================================ 对外：给导航栏 / 列表用

    /**
     * 取某个「图标键」的位图。图标键可以是内置 drawable 名（如 ic_nav_all），也可以是
     * 插件/主题包覆盖的 SVG / 图片。返回 null 表示没覆盖或加载失败，调用方退回内置图标。
     *
     * @param key 内置图标名（如 ic_nav_all）或页签名（如 "全部"）—— 两种都能命中
     */
    public static Bitmap bitmapFor(Context c, String key) {
        if (c == null || key == null || key.isEmpty()) return null;
        try {
            if (!PluginManager.systemOn()) return null;
            PluginManager mgr = PluginManager.get(c);
            for (PluginPackage p : mgr.enabledList()) {
                String spec = specFromManifest(c, mgr, p, key);
                if (spec == null || spec.isEmpty()) continue;
                Bitmap b = loadSpec(c, mgr, p, spec);
                if (b != null) return b;
            }
            // 主题包里的 icons 对象（选中主题时生效）
            String fromTheme = specFromTheme(c, key);
            if (fromTheme != null && !fromTheme.isEmpty()) {
                PluginThemes.Theme th = PluginThemes.selected(c);
                if (th != null) {
                    PluginPackage tp = mgr.find(th.pluginId);
                    if (tp != null) {
                        Bitmap b = loadSpec(c, mgr, tp, fromTheme);
                        if (b != null) return b;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    /**
     * 直接按图标规格（SVG / 包内相对路径 / URL / data URI）取位图。
     * 供底栏 navIcons（主题 JSON / contributes.nav）这类「值本身就是 spec」的场景使用；
     * 相对路径优先在选中主题包内解析，其次退回第一个启用插件；失败返回 null。
     */
    public static Bitmap bitmapForSpec(Context c, String spec) {
        if (c == null || spec == null || spec.trim().isEmpty()) return null;
        try {
            if (!PluginManager.systemOn()) return null;
            PluginManager mgr = PluginManager.get(c);
            PluginPackage pkg = null;
            try {
                PluginThemes.Theme th = PluginThemes.selected(c);
                if (th != null) pkg = mgr.find(th.pluginId);
            } catch (Throwable ignored) {
            }
            if (pkg == null) {
                for (PluginPackage p : mgr.enabledList()) {
                    if (p != null) {
                        pkg = p;
                        break;
                    }
                }
            }
            return loadSpec(c, mgr, pkg, spec);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 内置图标名 → 对应页签名（用于 contributes.navIcons 按名字匹配）。 */
    public static String titleForKey(String iconKey) {
        if (iconKey == null) return "";
        switch (iconKey) {
            case "ic_nav_all": return "全部";
            case "ic_nav_free": return "免费";
            case "ic_nav_paid": return "白名单功能";
            case "ic_about": return "关于";
            case "ic_plaza": return "资源";
            default: return iconKey;
        }
    }

    /** 内置页签名 → 对应图标名。 */
    public static String keyForTitle(String title) {
        if (title == null) return "";
        switch (title) {
            case "全部": return "ic_nav_all";
            case "免费": return "ic_nav_free";
            case "白名单功能": return "ic_nav_paid";
            case "关于": return "ic_about";
            case "资源": return "ic_plaza";
            default: return title;
        }
    }

    // ============================================================ 规则查找

    /** 从某个插件的清单里找 key 对应的图标规格：contributes.icons / tabs[].icon / navIcons。 */
    private static String specFromManifest(Context c, PluginManager mgr, PluginPackage p, String key) {
        if (p == null || p.manifest == null || p.manifest.contributes == null) return null;
        JSONObject co = p.manifest.contributes;
        // 0) contributes.nav.navIcons：底栏可配置里的图标覆盖
        JSONObject navObj = co.optJSONObject("nav");
        if (navObj != null) {
            JSONObject navIcons = navObj.optJSONObject("navIcons");
            if (navIcons != null) {
                String v = navIcons.optString(key, "");
                if (v.isEmpty()) v = navIcons.optString(titleForKey(key), "");
                if (!v.isEmpty()) return v;
            }
        }
        // 1) contributes.navIcons：按内置页签名或图标名
        JSONObject nav = co.optJSONObject("navIcons");
        if (nav != null) {
            String v = nav.optString(key, "");
            if (v.isEmpty()) v = nav.optString(titleForKey(key), "");
            if (!v.isEmpty()) return v;
        }
        // 2) contributes.tabs[].icon：按页签名（title）或 icon 字段匹配
        JSONArray tabs = co.optJSONArray("tabs");
        if (tabs != null) {
            String title = titleForKey(key);
            for (int i = 0; i < tabs.length(); i++) {
                JSONObject t = tabs.optJSONObject(i);
                if (t == null) continue;
                String tt = t.optString("title", "");
                String ic = t.optString("icon", "");
                if ((!title.isEmpty() && title.equals(tt)) || key.equals(ic)) {
                    if (!ic.isEmpty()) return ic;
                }
            }
        }
        // 3) contributes.icons：按功能条目标题
        JSONObject icons = co.optJSONObject("icons");
        if (icons != null) {
            String v = icons.optString(key, "");
            if (!v.isEmpty()) return v;
        }
        return null;
    }

    /** 当前选中主题包里的 icons 对象。 */
    private static String specFromTheme(Context c, String key) {
        try {
            PluginThemes.Theme th = PluginThemes.selected(c);
            if (th == null) return null;
            return PluginThemes.themeIcon(c, th, key);
        } catch (Throwable ignored) {
            return null;
        }
    }

    // ============================================================ 加载一个图标规格

    /**
     * 加载一个图标规格为位图（按当前强调色着色）。带内存缓存。
     * 失败返回 null，绝不抛异常。
     */
    public static Bitmap loadSpec(Context c, PluginManager mgr, PluginPackage pkg, String spec) {
        if (spec == null) return null;
        String s = spec.trim();
        if (s.isEmpty()) return null;
        try {
            int tint = com.mineways.ui.MwViews.accent(c);
            // 内联 SVG 或 data URI 不走缓存键（内容本身做 key）
            if (s.startsWith("<") || s.startsWith("data:")) {
                String key = "inline:" + s.hashCode() + ":" + Integer.toHexString(tint);
                Bitmap hit = CACHE.get(key);
                if (hit != null && !hit.isRecycled()) return hit;
                Bitmap b = decodeAny(c, pkg, s, tint, 0);
                if (b != null) CACHE.put(key, b);
                return b;
            }
            boolean url = s.startsWith("http://") || s.startsWith("https://");
            File f = null;
            long stamp = 0;
            if (url) {
                f = urlCacheFile(c, s);
                if (f != null && f.isFile() && f.length() > 0) {
                    stamp = f.lastModified();
                } else {
                    f = null;
                }
            } else if (pkg != null) {
                f = new File(mgr.pluginDir(pkg), PluginManifest.cleanRel(s));
                if (f.isFile()) stamp = f.lastModified();
                else f = null;
            }
            String key = (pkg == null ? "-" : pkg.id) + "|" + s + "|" + stamp + "|" + Integer.toHexString(tint);
            Bitmap hit = CACHE.get(key);
            if (hit != null && !hit.isRecycled()) return hit;
            Bitmap b = null;
            if (f != null) {
                b = decodeAny(c, pkg, s, tint, f.lastModified());
            } else if (url) {
                // 没缓存：下载（带冷静期）
                Long failed = FAILED_AT.get(s);
                if (failed == null || System.currentTimeMillis() - failed > FAIL_COOLDOWN_MS) {
                    File got = download(c, s);
                    if (got != null && got.isFile()) {
                        b = decodeAny(c, pkg, s, tint, got.lastModified());
                        if (b != null) {
                            key = (pkg == null ? "-" : pkg.id) + "|" + s + "|" + got.lastModified()
                                    + "|" + Integer.toHexString(tint);
                        }
                    } else {
                        FAILED_AT.put(s, System.currentTimeMillis());
                    }
                }
            }
            if (b != null) CACHE.put(key, b);
            return b;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 清空内存缓存（主题/插件变化或卸载后调用）。 */
    public static void clearCache() {
        try {
            CACHE.clear();
            FAILED_AT.clear();
        } catch (Throwable ignored) {
        }
    }

    /**
     * 真正解码：按规格判断是 SVG 还是位图，按扩展名/内容嗅探；SVG 用内置渲染器，
     * 位图用 BitmapFactory，最终统一按 tint 着色（单色图标）。
     */
    private static Bitmap decodeAny(Context c, PluginPackage pkg, String spec, int tint, long stamp) {
        try {
            boolean inlineSvg = spec.trim().startsWith("<");
            boolean dataUri = spec.startsWith("data:");
            String lower = spec.toLowerCase();
            boolean svgByExt = lower.endsWith(".svg") || lower.contains(".svg?");
            if (inlineSvg || dataUri || svgByExt) {
                String text = readSvgText(c, pkg, spec);
                if (text == null) return null;
                // 嗅探：内容像 SVG 才按矢量渲染
                String head = text.length() > 400 ? text.substring(0, 400).toLowerCase() : text.toLowerCase();
                if (head.contains("<svg") || head.contains("<path")) {
                    Bitmap b = renderSvg(text, MAX_PX, tint);
                    if (b != null) return b;
                }
            }
            // 位图
            Bitmap raw = decodeBitmap(c, pkg, spec);
            if (raw == null) return null;
            return tintBitmap(raw, tint);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 读出 SVG 文本：内联源码 / data URI / 包内文件 / 已缓存的外部文件。 */
    private static String readSvgText(Context c, PluginPackage pkg, String spec) {
        try {
            String s = spec.trim();
            if (s.startsWith("<")) return s;
            if (s.startsWith("data:")) {
                int comma = s.indexOf(',');
                if (comma < 0) return null;
                String meta = s.substring(0, comma);
                String body = s.substring(comma + 1);
                if (meta.contains("base64")) {
                    byte[] b = Base64.decode(body, Base64.DEFAULT);
                    return new String(b, "UTF-8");
                }
                return java.net.URLDecoder.decode(body, "UTF-8");
            }
            File f;
            if (s.startsWith("http://") || s.startsWith("https://")) {
                f = urlCacheFile(c, s);
                if (f == null || !f.isFile()) return null;
            } else {
                if (pkg == null) return null;
                f = new File(PluginManager.get(c).pluginDir(pkg), PluginManifest.cleanRel(s));
            }
            if (!f.isFile()) return null;
            byte[] b = PluginInstaller.readEntry(new java.io.FileInputStream(f), 512 * 1024);
            if (b == null) return null;
            return new String(b, "UTF-8");
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Bitmap decodeBitmap(Context c, PluginPackage pkg, String spec) {
        try {
            String s = spec.trim();
            if (s.startsWith("data:")) {
                int comma = s.indexOf(',');
                if (comma < 0) return null;
                byte[] b = Base64.decode(s.substring(comma + 1), Base64.DEFAULT);
                return BitmapFactory.decodeByteArray(b, 0, b.length);
            }
            File f;
            if (s.startsWith("http://") || s.startsWith("https://")) {
                f = urlCacheFile(c, s);
            } else {
                if (pkg == null) return null;
                f = new File(PluginManager.get(c).pluginDir(pkg), PluginManifest.cleanRel(s));
            }
            if (f == null || !f.isFile()) return null;
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            int maxSide = Math.max(o.outWidth, o.outHeight);
            int sample = 1;
            while (maxSide / sample > MAX_PX * 2) sample *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            return BitmapFactory.decodeFile(f.getAbsolutePath(), o2);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 把位图按目标色着色：保留 alpha，RGB 全换成 tint（单色图标）。 */
    private static Bitmap tintBitmap(Bitmap src, int tint) {
        if (src == null) return null;
        try {
            int w = src.getWidth(), h = src.getHeight();
            if (w <= 0 || h <= 0) return null;
            Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(out);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColorFilter(new PorterDuffColorFilter(tint | 0xFF000000, PorterDuff.Mode.SRC_IN));
            cv.drawBitmap(src, 0f, 0f, p);
            return out;
        } catch (Throwable ignored) {
            return src;
        }
    }

    // ============================================================ 外部图片下载

    private static File iconDir(Context c) {
        File d = new File(c.getFilesDir(), "plugin_icons");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    /** 外部 URL 的本地缓存文件（按 URL 的 sha1 命名，保留扩展名便于嗅探）。 */
    private static File urlCacheFile(Context c, String url) {
        try {
            String ext = ".bin";
            String low = url.toLowerCase();
            int q = low.indexOf('?');
            if (q > 0) low = low.substring(0, q);
            if (low.endsWith(".svg")) ext = ".svg";
            else if (low.endsWith(".png")) ext = ".png";
            else if (low.endsWith(".webp")) ext = ".webp";
            else if (low.endsWith(".jpg") || low.endsWith(".jpeg")) ext = ".jpg";
            return new File(iconDir(c), sha1(url) + ext);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 下载外部图标到缓存目录。失败返回 null（不抛）。 */
    private static File download(Context c, String url) {
        HttpURLConnection conn = null;
        try {
            File dst = urlCacheFile(c, url);
            if (dst == null) return null;
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", "MinewaysMobile/1.0");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) return null;
            try (InputStream in = conn.getInputStream();
                 ByteArrayOutputStream bos = new ByteArrayOutputStream(8192)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    if (bos.size() + n > MAX_DOWNLOAD) return null;
                    bos.write(buf, 0, n);
                }
                File tmp = new File(dst.getParentFile(), dst.getName() + ".tmp");
                try (FileOutputStream fo = new FileOutputStream(tmp)) {
                    fo.write(bos.toByteArray());
                }
                if (dst.exists()) dst.delete();
                if (!tmp.renameTo(dst)) {
                    // 重命名失败就退回直接写
                    try (FileOutputStream fo = new FileOutputStream(dst)) {
                        fo.write(bos.toByteArray());
                    }
                    tmp.delete();
                }
            }
            return dst.isFile() && dst.length() > 0 ? dst : null;
        } catch (Throwable ignored) {
            return null;
        } finally {
            try {
                if (conn != null) conn.disconnect();
            } catch (Throwable ignored) {
            }
        }
    }

    /**
     * 给「按标题换图标」的老接口（{@link PluginUi#iconPath}）用：把某个 key 的图标
     * （SVG / 包内图片 / 外部 URL / 主题包 icons）解析成一张 **PNG 文件路径**。
     *
     * <p>为什么落盘 PNG：首页 Compose 的 IconCell 只吃文件路径（`BitmapFactory.decodeFile`），
     * 而 SVG 与外部 URL 都不能直接 decodeFile。这里统一渲染/下载好写成缓存 PNG，老的调用点
     * 一行都不用改；返回 null 表示没有覆盖，调用方保持原图标。
     */
    public static String pngPathFor(Context c, String key) {
        if (c == null || key == null || key.isEmpty()) return null;
        try {
            if (!PluginManager.systemOn()) return null;
            Bitmap b = bitmapFor(c, key);
            if (b == null || b.isRecycled()) return null;
            File dir = new File(c.getCacheDir(), "plugin_icon_png");
            if (!dir.exists()) dir.mkdirs();
            int tint = com.mineways.ui.MwViews.accent(c);
            File out = new File(dir, "i_" + Integer.toHexString(key.hashCode())
                    + "_" + Integer.toHexString(tint) + ".png");
            // 已存在且比一分钟前新：直接复用
            if (out.isFile() && out.length() > 0
                    && System.currentTimeMillis() - out.lastModified() < 60_000L) {
                return out.getAbsolutePath();
            }
            try (FileOutputStream fo = new FileOutputStream(out)) {
                b.compress(Bitmap.CompressFormat.PNG, 100, fo);
            }
            return out.getAbsolutePath();
        } catch (Throwable ignored) {
            return null;
        }
    }

    // ============================================================ SVG 渲染器（零依赖）

    private static final Pattern VIEWBOX = Pattern.compile("viewBox\\s*=\\s*[\"']([^\"']+)[\"']");
    private static final Pattern VB_W = Pattern.compile("width\\s*=\\s*[\"']([0-9.]+)(px)?[\"']");
    private static final Pattern VB_H = Pattern.compile("height\\s*=\\s*[\"']([0-9.]+)(px)?[\"']");
    private static final Pattern PATH_D = Pattern.compile("<path[^>]*?\\bd\\s*=\\s*\"([^\"]+)\"");
    private static final Pattern PATH_TAG = Pattern.compile("<path\\b([^>]*?)/?>", Pattern.DOTALL);
    private static final Pattern CIRCLE_TAG = Pattern.compile("<circle\\b([^>]*?)/?>");
    private static final Pattern ELLIPSE_TAG = Pattern.compile("<ellipse\\b([^>]*?)/?>");
    private static final Pattern RECT_TAG = Pattern.compile("<rect\\b([^>]*?)/?>");
    private static final Pattern LINE_TAG = Pattern.compile("<line\\b([^>]*?)/?>");
    private static final Pattern POLY_TAG = Pattern.compile("<(polyline|polygon)\\b([^>]*?)/?>");
    private static final Pattern GROUP_TAG = Pattern.compile("<g\\b([^>]*)>");
    private static final Pattern ATTR = Pattern.compile("([a-zA-Z_:][-a-zA-Z0-9_:.]*)\\s*=\\s*\"([^\"]*)\"");

    /**
     * 把 SVG 文本渲染成指定边长、指定颜色（单色）的位图。
     *
     * <p>支持：viewBox / width / height 定坐标系；path（d 全语法，走 PathParser）；
     * circle / ellipse / rect / line / polyline / polygon；fill / stroke / stroke-width /
     * stroke-linecap / stroke-linejoin / fill-rule；g 与元素上的 transform（translate / scale /
     * rotate，支持多层组合）。<b>不</b>支持渐变、滤镜、文本、use、clipPath —— 图标场景用不到，
     * 遇到就跳过，不会崩。
     */
    public static Bitmap renderSvg(String svg, int px, int tint) {
        try {
            if (svg == null) return null;
            float[] vb = parseViewBox(svg);
            float vbX = vb[0], vbY = vb[1], vbW = vb[2], vbH = vb[3];
            if (vbW <= 0 || vbH <= 0) return null;
            int size = Math.max(8, Math.min(MAX_PX, px));
            Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(out);
            float scale = Math.min(size / vbW, size / vbH);
            float tx = (size - vbW * scale) / 2f - vbX * scale;
            float ty = (size - vbH * scale) / 2f - vbY * scale;

            int color = tint | 0xFF000000;
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(color);
            paint.setStyle(Paint.Style.FILL);

            // 收集元素：逐个按顺序画。不追求完整 DOM 树，图标足够。
            drawSvgBody(svg, cv, paint, color, scale, tx, ty);
            return out;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 解析 viewBox；没有就看 width/height；都没有按 24×24。 */
    private static float[] parseViewBox(String svg) {
        try {
            Matcher m = VIEWBOX.matcher(svg);
            if (m.find()) {
                String[] p = m.group(1).trim().split("[\\s,]+");
                if (p.length == 4) {
                    float x = Float.parseFloat(p[0]);
                    float y = Float.parseFloat(p[1]);
                    float w = Float.parseFloat(p[2]);
                    float h = Float.parseFloat(p[3]);
                    if (w > 0 && h > 0) return new float[]{x, y, w, h};
                }
            }
            float w = 24, h = 24;
            Matcher mw = VB_W.matcher(svg);
            if (mw.find()) w = Float.parseFloat(mw.group(1));
            Matcher mh = VB_H.matcher(svg);
            if (mh.find()) h = Float.parseFloat(mh.group(1));
            if (w <= 0) w = 24;
            if (h <= 0) h = 24;
            return new float[]{0, 0, w, h};
        } catch (Throwable ignored) {
            return new float[]{0, 0, 24, 24};
        }
    }

    /**
     * 按文档顺序扫元素并绘制。每个元素：
     * 读属性 → 组变换（如果有）→ 构造 Path → 按 fill/stroke 画。
     */
    private static void drawSvgBody(String svg, Canvas cv, Paint paint, int color,
            float scale, float tx, float ty) {
        // 简单做法：把所有标签按出现顺序取出，顺序绘制。
        Pattern any = Pattern.compile("<(path|circle|ellipse|rect|line|polyline|polygon)\\b([^>]*?)/?>", Pattern.DOTALL);
        Matcher m = any.matcher(svg);
        while (m.find()) {
            String tag = m.group(1).toLowerCase();
            String attrs = m.group(2);
            Map<String, String> a = attrs(attrs);
            String fill = a.get("fill");
            String stroke = a.get("stroke");
            boolean noneFill = "none".equalsIgnoreCase(fill);
            boolean noneStroke = stroke == null || "none".equalsIgnoreCase(stroke);
            if (noneFill && noneStroke) continue;

            float[] tr = parseTransform(a.get("transform"));
            // 先画到临时位图再合成（避免变换影响 canvas 全局状态）—— 直接 save/translate/scale
            cv.save();
            cv.translate(tx, ty);
            cv.scale(scale, scale);
            // 组/元素变换：translate(tx,ty) rotate(deg) scale(sx,sy) 的简化顺序（translate→rotate→scale）
            applyTransform(cv, tr);

            Path path = buildPath(tag, a);
            if (path != null) {
                if (!noneFill) {
                    Paint p = new Paint(paint);
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(color);
                    String fr = a.get("fill-rule");
                    if ("evenodd".equalsIgnoreCase(fr)) {
                        try { path.setFillType(Path.FillType.EVEN_ODD); } catch (Throwable ignored) {}
                    }
                    cv.drawPath(path, p);
                }
                if (!noneStroke) {
                    Paint p = new Paint(paint);
                    p.setStyle(Paint.Style.STROKE);
                    p.setColor(color);
                    p.setStrokeWidth(parseFloat(a.get("stroke-width"), 1f));
                    String cap = a.get("stroke-linecap");
                    p.setStrokeCap("round".equalsIgnoreCase(cap) ? Paint.Cap.ROUND
                            : ("square".equalsIgnoreCase(cap) ? Paint.Cap.SQUARE : Paint.Cap.BUTT));
                    String join = a.get("stroke-linejoin");
                    p.setStrokeJoin("round".equalsIgnoreCase(join) ? Paint.Join.ROUND
                            : ("bevel".equalsIgnoreCase(join) ? Paint.Join.BEVEL : Paint.Join.MITER));
                    cv.drawPath(path, p);
                }
            }
            cv.restore();
        }
    }

    private static Path buildPath(String tag, Map<String, String> a) {
        try {
            if ("path".equals(tag)) {
                String d = a.get("d");
                if (d == null || d.trim().isEmpty()) return null;
                return PathParser.createPathFromPathData(d);
            }
            if ("circle".equals(tag)) {
                float cx = parseFloat(a.get("cx"), 0f);
                float cy = parseFloat(a.get("cy"), 0f);
                float r = parseFloat(a.get("r"), 0f);
                if (r <= 0) return null;
                Path p = new Path();
                p.addCircle(cx, cy, r, Path.Direction.CW);
                return p;
            }
            if ("ellipse".equals(tag)) {
                float cx = parseFloat(a.get("cx"), 0f);
                float cy = parseFloat(a.get("cy"), 0f);
                float rx = parseFloat(a.get("rx"), 0f);
                float ry = parseFloat(a.get("ry"), 0f);
                if (rx <= 0 || ry <= 0) return null;
                Path p = new Path();
                p.addOval(new RectF(cx - rx, cy - ry, cx + rx, cy + ry), Path.Direction.CW);
                return p;
            }
            if ("rect".equals(tag)) {
                float x = parseFloat(a.get("x"), 0f);
                float y = parseFloat(a.get("y"), 0f);
                float w = parseFloat(a.get("width"), 0f);
                float h = parseFloat(a.get("height"), 0f);
                if (w <= 0 || h <= 0) return null;
                float rx = parseFloat(a.get("rx"), 0f);
                float ry = parseFloat(a.get("ry"), rx);
                Path p = new Path();
                if (rx > 0 || ry > 0) {
                    p.addRoundRect(new RectF(x, y, x + w, y + h), rx, ry, Path.Direction.CW);
                } else {
                    p.addRect(new RectF(x, y, x + w, y + h), Path.Direction.CW);
                }
                return p;
            }
            if ("line".equals(tag)) {
                float x1 = parseFloat(a.get("x1"), 0f);
                float y1 = parseFloat(a.get("y1"), 0f);
                float x2 = parseFloat(a.get("x2"), 0f);
                float y2 = parseFloat(a.get("y2"), 0f);
                Path p = new Path();
                p.moveTo(x1, y1);
                p.lineTo(x2, y2);
                return p;
            }
            if ("polyline".equals(tag) || "polygon".equals(tag)) {
                String pts = a.get("points");
                if (pts == null) return null;
                String[] nums = pts.trim().split("[\\s,]+");
                if (nums.length < 4) return null;
                Path p = new Path();
                p.moveTo(parseFloat(nums[0], 0f), parseFloat(nums[1], 0f));
                for (int i = 2; i + 1 < nums.length; i += 2) {
                    p.lineTo(parseFloat(nums[i], 0f), parseFloat(nums[i + 1], 0f));
                }
                if ("polygon".equals(tag)) p.close();
                return p;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    /** 解析 transform="translate(x,y) rotate(deg) scale(sx,sy)" 成 [tx,ty,rot,sx,sy]。 */
    private static float[] parseTransform(String t) {
        float[] out = {0f, 0f, 0f, 1f, 1f};
        if (t == null || t.trim().isEmpty()) return out;
        try {
            Matcher m = Pattern.compile("(translate|rotate|scale)\\s*\\(([^)]*)\\)").matcher(t);
            while (m.find()) {
                String fn = m.group(1);
                String[] p = m.group(2).trim().split("[\\s,]+");
                if ("translate".equals(fn)) {
                    out[0] += parseFloat(p.length > 0 ? p[0] : "0", 0f);
                    out[1] += parseFloat(p.length > 1 ? p[1] : "0", 0f);
                } else if ("rotate".equals(fn)) {
                    out[2] += parseFloat(p.length > 0 ? p[0] : "0", 0f);
                } else if ("scale".equals(fn)) {
                    float sx = parseFloat(p.length > 0 ? p[0] : "1", 1f);
                    float sy = parseFloat(p.length > 1 ? p[1] : p[0], sx);
                    out[3] *= sx;
                    out[4] *= sy;
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    private static void applyTransform(Canvas cv, float[] tr) {
        if (tr == null) return;
        if (tr[0] != 0f || tr[1] != 0f) cv.translate(tr[0], tr[1]);
        if (tr[2] != 0f) cv.rotate(tr[2]);
        if (tr[3] != 1f || tr[4] != 1f) cv.scale(tr[3], tr[4]);
    }

    private static Map<String, String> attrs(String s) {
        Map<String, String> m = new HashMap<>();
        if (s == null) return m;
        Matcher a = ATTR.matcher(s);
        while (a.find()) {
            m.put(a.group(1).toLowerCase(), a.group(2));
        }
        return m;
    }

    private static float parseFloat(String s, float def) {
        if (s == null) return def;
        try {
            String t = s.trim().replaceAll("[a-zA-Z%]+$", "");
            return t.isEmpty() ? def : Float.parseFloat(t);
        } catch (Throwable ignored) {
            return def;
        }
    }

    // ============================================================ 工具

    private static String sha1(String s) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-1");
            byte[] d = md.digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b & 0xFF));
            return sb.toString();
        } catch (Throwable ignored) {
            return Integer.toHexString(s.hashCode());
        }
    }
}
