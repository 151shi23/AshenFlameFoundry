package com.komicore.asset;

/**
 * Asset platform classification, ported from upstream
 * core/domain/utils/AssetPlatform.kt verbatim (regex for word boundaries).
 */
public final class AssetPlatform {

    public enum DiscoveryPlatform { ANDROID, IOS, WINDOWS, MACOS, LINUX }

    private static final java.util.regex.Pattern ALPINE_APK_SIGNATURE = java.util.regex.Pattern.compile(
            "(^|[^a-z0-9])("
                    + "linux|amd64|386|"
                    + "armhf|armel|armv7l|armv6l|arm32|"
                    + "riscv64|riscv|s390x|ppc64le|ppc64|powerpc|mips64|mips|loong64|loongarch|sparc64|sparc"
                    + ")([^a-z0-9]|$)");

    private AssetPlatform() {
    }

    /** .apk that is NOT an Alpine Linux package. */
    public static boolean isAndroidApk(String assetName) {
        String lower = assetName.toLowerCase();
        if (!lower.endsWith(".apk")) {
            return false;
        }
        return !ALPINE_APK_SIGNATURE.matcher(lower).find();
    }

    public static DiscoveryPlatform platformOf(String assetName) {
        String lower = assetName.toLowerCase();
        if (lower.endsWith(".apk")) {
            return isAndroidApk(assetName) ? DiscoveryPlatform.ANDROID : DiscoveryPlatform.LINUX;
        }
        if (lower.endsWith(".ipa")) {
            return DiscoveryPlatform.IOS;
        }
        if (lower.endsWith(".exe") || lower.endsWith(".msi")) {
            return DiscoveryPlatform.WINDOWS;
        }
        if (lower.endsWith(".dmg") || lower.endsWith(".pkg")) {
            return DiscoveryPlatform.MACOS;
        }
        if (lower.endsWith(".deb") || lower.endsWith(".rpm") || lower.endsWith(".appimage")
                || lower.endsWith(".pkg.tar.zst") || lower.endsWith(".snap")
                || lower.endsWith(".flatpakref")) {
            return DiscoveryPlatform.LINUX;
        }
        return null;
    }
}
