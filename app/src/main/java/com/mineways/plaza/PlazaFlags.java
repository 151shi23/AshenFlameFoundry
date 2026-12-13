package com.mineways.plaza;

import com.mineways.cloud.CloudFlags;

/** 资源广场云控开关。所有键都走统一 CloudFlags，支持 if / rollout / 时间窗 / 版本窗。 */
public final class PlazaFlags {

    private PlazaFlags() {
    }

    public static boolean on() {
        return bool("plaza_on", true);
    }

    public static boolean homeBanner() {
        return on() && bool("plaza_home_banner", true);
    }

    public static int entryOrder() {
        try {
            return CloudFlags.num("plaza_entry_order", 0, -999, 999);
        } catch (Throwable t) {
            return 0;
        }
    }

    public static boolean allowCloud() {
        return on() && bool("plaza_allow_cloud", true);
    }

    public static boolean search() {
        return on() && bool("plaza_search", true);
    }

    public static boolean recommend() {
        return on() && bool("plaza_recommend", true);
    }

    public static boolean featured() {
        return on() && bool("plaza_featured", true);
    }

    public static boolean rankings() {
        return on() && bool("plaza_rankings", true);
    }

    public static boolean collections() {
        return on() && bool("plaza_collections", true);
    }

    public static boolean creators() {
        return on() && bool("plaza_creators", true);
    }

    /** 详情页总开关；关掉后点卡片不弹详情（只保留长按收藏等）。 */
    public static boolean detail() {
        return on() && bool("plaza_detail", true);
    }

    /** 模型参数块（面数 / 骨骼 / 动画 / 格式 / 制作软件）。 */
    public static boolean detailSpecs() {
        return detail() && bool("plaza_detail_specs", true);
    }

    /** 模型授权协议块（协议名 / 可否商用 / 可否修改 / 是否需署名 / 协议全文）。 */
    public static boolean detailProtocol() {
        return detail() && bool("plaza_detail_protocol", true);
    }

    /** 详情页「JSON 字段」原文；默认关，排查数据时再在云控打开。 */
    public static boolean detailJson() {
        return detail() && bool("plaza_detail_json", false);
    }

    /** 额外主题分类（search.json.categories）；关闭后只留主类型。 */
    public static boolean categories() {
        return on() && bool("plaza_categories", true);
    }

    /** 旧版资源广场页面回退；不影响底部玻璃导航本身。 */
    public static boolean legacyUi() {
        return "legacy".equalsIgnoreCase(str("plaza_ui_version", ""))
                || bool("plaza_legacy_ui", false);
    }

    public static boolean preview3d() {
        return on() && bool("plaza_preview3d", true);
    }

    public static boolean library() {
        return on() && bool("plaza_library", true);
    }

    public static boolean updates() {
        return on() && bool("plaza_updates", true);
    }

    public static String catalogUrl() {
        return str("plaza_catalog_url", PlazaRepo.DEFAULT_CATALOG);
    }

    public static String mirrorUrl() {
        return str("plaza_mirror_url", PlazaRepo.DEFAULT_MIRROR);
    }

    public static int cacheHours() {
        try {
            return CloudFlags.num("plaza_cache_hours", 6, 1, 168);
        } catch (Throwable t) {
            return 6;
        }
    }

    public static String submitUrl() {
        return str("plaza_submit_url", PlazaRepo.DEFAULT_SUBMIT);
    }

    /** 每小时下载次数上限（设备 / IP 各算一份）；0 表示不限。 */
    public static int downloadLimit() {
        try {
            return CloudFlags.num("plaza_dl_limit", 3, 0, 999);
        } catch (Throwable t) {
            return 3;
        }
    }

    /** 下载次数统计窗口，单位分钟，默认 60。 */
    public static int downloadWindowMinutes() {
        try {
            return CloudFlags.num("plaza_dl_window_min", 60, 1, 1440);
        } catch (Throwable t) {
            return 60;
        }
    }

    /** 预览拉取次数上限（设备 / IP 各算一份），用于给 GitHub 降压；0 表示不限。 */
    public static int previewLimit() {
        try {
            return CloudFlags.num("plaza_preview_limit", 10, 0, 999);
        } catch (Throwable t) {
            return 10;
        }
    }

    /** 预览次数统计窗口，单位分钟，默认 60。 */
    public static int previewWindowMinutes() {
        try {
            return CloudFlags.num("plaza_preview_window_min", 60, 1, 1440);
        } catch (Throwable t) {
            return 60;
        }
    }

    /** 预览下载的并发连接数（比正式下载更保守），1 = 单连接。 */
    public static int previewThreads() {
        try {
            return CloudFlags.num("plaza_preview_threads", 4, 1, 8);
        } catch (Throwable t) {
            return 4;
        }
    }

    /** 预览/解压缓存总上限（MB），超出后按最旧优先淘汰。 */
    public static int cacheMaxMb() {
        try {
            return CloudFlags.num("plaza_cache_max_mb", 1536, 256, 8192);
        } catch (Throwable t) {
            return 1536;
        }
    }

    /** 查询公网 IP 的地址（用于按 IP 限次）；置空则只按设备限次。 */
    public static String ipUrl() {
        return str("plaza_ip_url", "https://api.ipify.org");
    }

    /** 下载并发连接数（Range 分段），1 = 单连接。 */
    public static int downloadThreads() {
        try {
            return CloudFlags.num("plaza_dl_threads", 8, 1, 16);
        } catch (Throwable t) {
            return 8;
        }
    }

    /**
     * 下载镜像前缀（逗号分隔，{@code {url}} 占位，例如 {@code https://ghfast.top/{url}}）。
     * 留空或填 {@code off} 则只直连 GitHub；镜像失败会自动回落到直连。
     * 旧键 {@code plaza_dl_mirror} 仍然兼容，会排在最前。
     */
    public static java.util.List<String> downloadMirrors() {
        java.util.List<String> out = new java.util.ArrayList<>();
        String legacy = str("plaza_dl_mirror", "");
        if (!legacy.isEmpty() && !off(legacy)) out.add(legacy);
        String v = str("plaza_dl_mirrors", DEFAULT_DL_MIRRORS);
        if (!off(v)) {
            for (String s : v.split(",")) {
                String t = s.trim();
                if (!t.isEmpty() && !out.contains(t)) out.add(t);
            }
        }
        return out;
    }

    private static final String DEFAULT_DL_MIRRORS =
            "https://ghfast.top/{url},https://gh-proxy.com/{url}";

    private static boolean off(String v) {
        String s = v == null ? "" : v.trim();
        return "off".equalsIgnoreCase(s) || "none".equalsIgnoreCase(s) || "0".equals(s);
    }

    private static String str(String key, String def) {
        try {
            String v = CloudFlags.str(key, def);
            return v == null || v.trim().isEmpty() ? def : v.trim();
        } catch (Throwable t) {
            return def;
        }
    }

    private static boolean bool(String key, boolean def) {
        try {
            return CloudFlags.bool(key, def);
        } catch (Throwable t) {
            return def;
        }
    }
}
