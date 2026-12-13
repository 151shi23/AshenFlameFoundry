package com.komicore.asset;

import com.komicore.model.Release;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Installable-asset picker, ported from upstream AssetSelector
 * (core/domain/utils/AssetSelector.kt): a strict multi-tier comparator —
 * extension priority &gt; flavor (stable&gt;prerelease&gt;unstable&gt;debug)
 * &gt; arch (exact 3 / universal 2 / fallback 1 / incompatible 0)
 * &gt; device variant (mobile&gt;default&gt;leanback) &gt; size &gt; name.
 */
public final class AssetSelector {

    private static final int ARCH_EXACT = 3;
    private static final int ARCH_UNIVERSAL = 2;
    private static final int ARCH_FALLBACK = 1;
    private static final int ARCH_INCOMPATIBLE = 0;

    private static final int FLAVOR_STABLE = 3;
    private static final int FLAVOR_PRERELEASE = 2;
    private static final int FLAVOR_UNSTABLE = 1;
    private static final int FLAVOR_DEBUG = 0;

    private static final int VARIANT_MOBILE = 2;
    private static final int VARIANT_DEFAULT = 1;
    private static final int VARIANT_LEANBACK = 0;

    private static Pattern boundary(String... tokens) {
        StringBuilder sb = new StringBuilder("(^|[^a-z0-9])(");
        for (int i = 0; i < tokens.length; i++) {
            if (i > 0) {
                sb.append('|');
            }
            sb.append(tokens[i]);
        }
        sb.append(")([^a-z0-9]|$)");
        return Pattern.compile(sb.toString());
    }

    private static final Pattern DEBUG = boundary("debug");
    private static final Pattern UNSTABLE = boundary("nightly", "canary", "snapshot");
    private static final Pattern PRERELEASE = Pattern.compile(
            "(^|[^a-z0-9])(alpha|beta|rc|preview|pre)([^a-z0-9]|$)");
    private static final Pattern MOBILE = boundary("mobile", "phone");
    private static final Pattern LEANBACK = boundary("leanback", "tv");

    private AssetSelector() {
    }

    /** Facade-facing alias of {@link AssetArchitectureMatcher.Arch}. */
    public enum DeviceArch { X86_64, ARM64, X86, ARM }

    /** KomiCore facade entry: pick best installable asset for the device. */
    public static Release.Asset chooseBest(List<Release.Asset> assets,
                                           DeviceArch deviceArch,
                                           List<String> extensionPriority) {
        AssetArchitectureMatcher.Arch a;
        switch (deviceArch) {
            case X86_64:
                a = AssetArchitectureMatcher.Arch.X86_64;
                break;
            case X86:
                a = AssetArchitectureMatcher.Arch.X86;
                break;
            case ARM:
                a = AssetArchitectureMatcher.Arch.ARM;
                break;
            default:
                a = AssetArchitectureMatcher.Arch.ARM64;
        }
        return choose(assets, a, extensionPriority);
    }

    /** Default Android selection: .apk first then .aab, arm64 device. */
    public static List<String> defaultExtensionPriority() {
        return Arrays.asList(".apk", ".aab");
    }

    public static Release.Asset chooseApk(List<Release.Asset> assets) {
        return choose(assets, AssetArchitectureMatcher.Arch.ARM64, defaultExtensionPriority());
    }

    public static Release.Asset choose(List<Release.Asset> assets,
                                       final AssetArchitectureMatcher.Arch deviceArch,
                                       final List<String> extensionPriority) {
        if (assets == null || assets.isEmpty()) {
            return null;
        }
        List<Release.Asset> candidates = new java.util.ArrayList<Release.Asset>();
        for (Release.Asset a : assets) {
            if (extensionRank(a.name, extensionPriority) > 0) {
                candidates.add(a);
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        Comparator<Release.Asset> cmp = new Comparator<Release.Asset>() {
            public int compare(Release.Asset a, Release.Asset b) {
                int d = Integer.compare(extensionRank(b.name, extensionPriority),
                        extensionRank(a.name, extensionPriority));
                if (d != 0) {
                    return d;
                }
                d = Integer.compare(flavorRank(b.name), flavorRank(a.name));
                if (d != 0) {
                    return d;
                }
                d = Integer.compare(archRank(b.name, deviceArch), archRank(a.name, deviceArch));
                if (d != 0) {
                    return d;
                }
                d = Integer.compare(variantRank(b.name), variantRank(a.name));
                if (d != 0) {
                    return d;
                }
                d = Long.compare(b.size, a.size); // larger build preferred within same tier
                if (d != 0) {
                    return d;
                }
                return a.name.compareToIgnoreCase(b.name);
            }
        };
        java.util.Collections.sort(candidates, cmp);
        return candidates.get(0);
    }

    static int extensionRank(String assetName, List<String> priority) {
        if (priority.isEmpty()) {
            return 0;
        }
        String name = assetName.toLowerCase();
        int idx = -1;
        for (int i = 0; i < priority.size(); i++) {
            if (name.endsWith(priority.get(i))) {
                idx = i;
                break;
            }
        }
        return idx == -1 ? -1 : priority.size() - idx;
    }

    static int flavorRank(String assetName) {
        String name = assetName.toLowerCase();
        if (DEBUG.matcher(name).find()) {
            return FLAVOR_DEBUG;
        }
        if (UNSTABLE.matcher(name).find()) {
            return FLAVOR_UNSTABLE;
        }
        if (PRERELEASE.matcher(name).find()) {
            return FLAVOR_PRERELEASE;
        }
        return FLAVOR_STABLE;
    }

    static int archRank(String assetName, AssetArchitectureMatcher.Arch deviceArch) {
        switch (AssetArchitectureMatcher.classify(assetName, deviceArch)) {
            case KNOWN:
                return ARCH_EXACT;
            case UNIVERSAL:
                return ARCH_UNIVERSAL;
            case FOREIGN:
                return ARCH_INCOMPATIBLE;
            default:
                return ARCH_FALLBACK;
        }
    }

    static int variantRank(String assetName) {
        String name = assetName.toLowerCase();
        if (!name.endsWith(".apk")) {
            return VARIANT_DEFAULT;
        }
        if (MOBILE.matcher(name).find()) {
            return VARIANT_MOBILE;
        }
        if (LEANBACK.matcher(name).find()) {
            return VARIANT_LEANBACK;
        }
        return VARIANT_DEFAULT;
    }
}
