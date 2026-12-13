package com.mineways.komi;

import com.mineways.cloud.CloudFlags;

/**
 * 开源商店云控开关。全部键都以 {@code komi_} 开头，配置解析失败一律回退出厂值，
 * 云端把 {@code komi_on} 设为 0 时首页入口与页面一起隐藏。
 */
public final class KomiFlags {

    private KomiFlags() {
    }

    /** 总开关。 */
    public static boolean on() {
        return CloudFlags.bool("komi_on", true);
    }

    /** 可选 GitHub Token，用于把 60 次/时提到 5000 次/时。 */
    public static String token() {
        return CloudFlags.str("komi_github_token", "");
    }

    /** 是否自动把英文 README 翻成中文。 */
    public static boolean translate() {
        return CloudFlags.bool("komi_translate", true);
    }

    /** 是否显示搜索框。 */
    public static boolean search() {
        return CloudFlags.bool("komi_search", true);
    }

    /** 是否显示「最近更新」页。 */
    public static boolean recent() {
        return CloudFlags.bool("komi_recent", true);
    }

    /** 是否显示「已浏览」页。 */
    public static boolean local() {
        return CloudFlags.bool("komi_local", true);
    }

    /** 是否允许应用内安装。关掉后只下载、提示用户手动安装。 */
    public static boolean install() {
        return CloudFlags.bool("komi_install", true);
    }

    /** 首选下载镜像 id（见 BundledMirrors），失败会自动回退到直连。 */
    public static String mirror() {
        return CloudFlags.str("komi_mirror", "ghfast");
    }

    /** 每页数量。 */
    public static int pageSize() {
        return CloudFlags.num("komi_page", 24, 6, 60);
    }

    /** 下载次数上限（0 = 不限制）。 */
    public static int downloadLimit() {
        return CloudFlags.num("komi_dl_limit", 10, 0, 100);
    }

    /** 下载次数统计窗口（小时）。 */
    public static int downloadWindowHours() {
        return CloudFlags.num("komi_dl_window_h", 24, 1, 168);
    }

    /** README 最大处理长度，防止超长文档拖慢翻译。 */
    public static int readmeMax() {
        return CloudFlags.num("komi_readme_max", 9000, 1000, 30000);
    }
}
