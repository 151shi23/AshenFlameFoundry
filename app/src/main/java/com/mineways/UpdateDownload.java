package com.mineways;

import java.net.URI;
import java.util.Locale;

final class UpdateDownload {
    private static final String REPOSITORY = "https://github.com/151shi23/AshenFlameFoundry";
    private static final String RELEASE_ASSETS = REPOSITORY + "/releases/download/";
    private static final String MIRROR = "https://gh-proxy.com/";
    private static final String BACKUP = "https://ghproxy.net/";
    private static final String VERSION_TAG = "v?[0-9]+\\.[0-9]+(?:\\.[0-9]+)?";

    private UpdateDownload() { }

    static String target(String tag, String primary, String backup, String asset, String page, boolean assetsKnown) {
        for (String candidate : new String[]{primary, backup, asset, page}) {
            String direct = direct(candidate, tag);
            if (direct != null) return direct;
        }
        // The static policy and older local caches omit the GitHub asset array.
        if (!assetsKnown && tag != null && tag.matches(VERSION_TAG)) {
            String version = tag.startsWith("v") ? tag.substring(1) : tag;
            return MIRROR + RELEASE_ASSETS + "v" + version + "/AshenFlameFoundry-" + version + ".apk";
        }
        return null;
    }

    static String direct(String candidate, String tag) {
        if (candidate == null) return null;
        String address = candidate.trim();
        if (!isApk(address)) return null;
        String original = unmirror(address);
        if (original.startsWith(RELEASE_ASSETS)) {
            String assetPath = original.substring(RELEASE_ASSETS.length());
            int separator = assetPath.indexOf('/');
            if (separator <= 0 || !sameTag(tag, assetPath.substring(0, separator))) return null;
            return original.equals(address) ? MIRROR + original : address;
        }
        if (original.startsWith("https://github.com/")) return null;
        return address;
    }

    static boolean isProjectAsset(String address) {
        return isApk(address) && unmirror(address.trim()).startsWith(RELEASE_ASSETS);
    }

    private static String unmirror(String address) {
        if (address.startsWith(MIRROR)) return address.substring(MIRROR.length());
        if (address.startsWith(BACKUP)) return address.substring(BACKUP.length());
        return address;
    }

    private static boolean sameTag(String expected, String actual) {
        if (expected == null || !expected.matches(VERSION_TAG)) return true;
        return expected.replaceFirst("^v", "").equals(actual.replaceFirst("^v", ""));
    }

    static boolean isApk(String url) {
        if (url == null) return false;
        try {
            URI address = URI.create(url.trim());
            return "https".equalsIgnoreCase(address.getScheme()) && address.getHost() != null
                    && address.getUserInfo() == null && address.getPath() != null
                    && address.getPath().toLowerCase(Locale.ROOT).endsWith(".apk");
        } catch (IllegalArgumentException error) {
            return false;
        }
    }

    static int assetRank(String name, String version) {
        String lower = name.toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".apk") || lower.contains("debug") || lower.contains("unsigned")
                || lower.contains("x86") || lower.contains("armeabi")) return 0;
        if (lower.equals("ashenflamefoundry-" + version + ".apk")) return 3;
        return lower.contains("arm64") || lower.contains("universal") ? 2 : 1;
    }

    static String alternate(String target) {
        if (target == null) return null;
        if (target.startsWith(MIRROR + RELEASE_ASSETS)) return BACKUP + target.substring(MIRROR.length());
        if (target.startsWith(BACKUP + RELEASE_ASSETS)) return MIRROR + target.substring(BACKUP.length());
        return null;
    }
}
