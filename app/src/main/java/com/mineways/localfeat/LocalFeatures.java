package com.mineways.localfeat;

import android.content.Context;
import android.content.SharedPreferences;

import com.mineways.R;
import com.mineways.athumbnail.ThumbnailActivity;
import com.mineways.cloud.CloudFlags;
import com.mineways.home.HomeIndex;
import com.mineways.storage.StorageCenterActivity;
import com.mineways.workflow.WorkflowActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 本地功能注册表（本地功能层唯一入口）。
 *
 * <p>新增本地功能：写 Activity + 在下面 {@code static {}} 里加一行 {@code add(...)}。
 * 快捷入口、图标、点击 Intent、云控门禁、本地开关、计数自动生效；用 {@code homepage()}
 * 声明在首页工具列表中展示。不需要再动
 * {@code MainActivity.LOCAL_TOOLS} / {@code HomeIndex.iconFor} / {@code HomeIndex.target}。
 *
 * <p>下架本地功能：
 * <ul>
 *   <li>临时：云控 {@code FLAG key=<flag> to=0}，或运行时 {@link #setEnabled(Context, String, boolean)}；</li>
 *   <li>永久：删掉声明行（实现类可留可删）。</li>
 * </ul>
 *
 * <p>老的 47 条仍在 {@code MainActivity.LOCAL_TOOLS} 里，由同一套 {@link HomeIndex} 合并展示；
 * 新功能一律走本注册表，老的后续可逐个迁过来。
 */
public final class LocalFeatures {

    private static final String PREFS = "aff_local_features";
    private static final String KEY = "on_";

    private static final Map<String, LocalFeature> ALL = new LinkedHashMap<>();

    static {
        // ── 本地功能声明区：新增 = 一行 ──────────────────────────────────────
        add(new LocalFeature.Builder("storage", "存储中心",
                "看本机占用：缓存、导出产物各占多少；一键清理缓存，不碰已导出的文件", R.drawable.ic_storage,
                StorageCenterActivity.class)
                .flag("storage_on", true)
                .build());
        add(new LocalFeature.Builder("workflow", "工作流中心",
                "把文件筛选、图片与模型转换串成流程，后台批量处理并打包", R.drawable.ic_workflow,
                WorkflowActivity.class)
                .flag("workflow_on", true)
                .homepage()
                .build());
        add(new LocalFeature.Builder("athumbnail", "封面编辑 · AThumbNail",
                "本机制作 Minecraft 封面：2D 画布、3D 布景、工程导入和图片导出", R.drawable.ic_athumbnail,
                ThumbnailActivity.class)
                .flag("athumbnail_on", true)
                .homepage()
                .build());
    }

    private LocalFeatures() {
    }

    /** 声明一个本地功能；重复 key 以后者为准（方便热改）。 */
    public static synchronized void add(LocalFeature f) {
        if (f == null) {
            return;
        }
        ALL.remove(f.key);
        ALL.put(f.key, f);
    }

    public static synchronized List<LocalFeature> all() {
        return Collections.unmodifiableList(new ArrayList<>(ALL.values()));
    }

    public static synchronized LocalFeature find(String key) {
        if (key == null) {
            return null;
        }
        LocalFeature direct = ALL.get(key);
        if (direct != null) {
            return direct;
        }
        String k = key.trim().toLowerCase(java.util.Locale.ROOT);
        return ALL.get(k);
    }

    /** 注册表声明总数（关于页「内置 N 个本机功能」计数用）。 */
    public static synchronized int size() {
        return ALL.size();
    }

    /** 当前是否上架：出厂开关 ∧ 本地开关 ∧ 云控布尔 ∧ 自定义门禁。 */
    public static boolean on(Context c, LocalFeature f) {
        if (f == null || !f.enabled) {
            return false;
        }
        if (c != null && !localOn(c, f.key)) {
            return false;
        }
        try {
            if (f.flag != null && f.flag.length() > 0 && c != null
                    && !CloudFlags.bool(f.flag, f.flagDefault)) {
                return false;
            }
            if (f.gate != null && c != null && !f.gate.open(c)) {
                return false;
            }
        } catch (Throwable t) {
            // 云控读取异常按默认值放行，不能因为开关解析失败把功能弄丢
            return f.flagDefault;
        }
        return true;
    }

    public static boolean on(Context c, String key) {
        LocalFeature f = find(key);
        return f != null && on(c, f);
    }

    /** 本地开关（不联网即可下架/恢复；默认开）。 */
    public static boolean localOn(Context c, String key) {
        if (c == null) {
            return true;
        }
        try {
            SharedPreferences sp = c.getApplicationContext()
                    .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            return sp.getBoolean(KEY + key, true);
        } catch (Throwable t) {
            return true;
        }
    }

    /** 运行时下架 / 恢复一个本地功能（立即生效在下次取列表时）。 */
    public static void setEnabled(Context c, String key, boolean enabled) {
        if (c == null || key == null) {
            return;
        }
        try {
            c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putBoolean(KEY + key, enabled).apply();
            invalidate();
        } catch (Throwable ignored) {
        }
    }

    /** 移除某前缀的本地功能（插件投影每次重建前清掉上一次的条目）。 */
    public static synchronized void removeByPrefix(String prefix) {
        if (prefix == null || prefix.isEmpty()) {
            return;
        }
        java.util.Iterator<String> it = ALL.keySet().iterator();
        while (it.hasNext()) {
            if (it.next().startsWith(prefix)) {
                it.remove();
            }
        }
    }

    /**
     * 覆盖一条本地功能的标题/描述（插件 contributes.overrides 用；图标保持原样或传 0）。
     * 目标不存在时静默忽略；每次投影重建前内置条目会回到原值，再按当前启用插件重新覆盖。
     */
    public static synchronized void override(String key, String title, String desc, int iconRes) {
        LocalFeature f = find(key);
        if (f == null) {
            return;
        }
        String t = (title == null || title.trim().isEmpty()) ? f.title : title.trim();
        String d = (desc == null || desc.trim().isEmpty()) ? f.desc : desc.trim();
        LocalFeature.Builder b = new LocalFeature.Builder(f.key, t, d == null ? "" : d,
                iconRes > 0 ? iconRes : f.iconRes, f.target);
        if (f.paid) b.paid();
        if (f.homepage) b.homepage();
        if (f.intentFactory != null) b.intent(f.intentFactory);
        if (f.flag != null) b.flag(f.flag, f.flagDefault);
        if (f.gate != null) b.gate(f.gate);
        if (!f.enabled) b.disabledByDefault();
        add(b.build());
    }

    /** 让首页/关于页缓存的条目下次重建。 */
    public static void invalidate() {
        try {
            HomeIndex.invalidate();
        } catch (Throwable ignored) {
        }
    }

    /** 当前上架的本地功能。 */
    public static List<LocalFeature> enabled(Context c) {
        List<LocalFeature> out = new ArrayList<>();
        for (LocalFeature f : all()) {
            if (on(c, f)) {
                out.add(f);
            }
        }
        return out;
    }

    public static List<LocalFeature> enabled(Context c, boolean homepage) {
        List<LocalFeature> features = enabled(c);
        features.removeIf(feature -> feature.homepage != homepage);
        return features;
    }
}
