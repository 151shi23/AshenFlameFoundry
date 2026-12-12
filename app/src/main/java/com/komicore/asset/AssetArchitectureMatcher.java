package com.komicore.asset;

/**
 * CPU-architecture matcher, ported from upstream
 * core/domain/utils/AssetArchitectureMatcher.kt (regex token boundaries).
 */
public final class AssetArchitectureMatcher {

    public enum Match { KNOWN, UNIVERSAL, FOREIGN }

    public enum Arch { X86_64, ARM64, X86, ARM }

    private static java.util.regex.Pattern boundary(String[] tokens) {
        StringBuilder sb = new StringBuilder("(^|[^a-z0-9])(");
        for (int i = 0; i < tokens.length; i++) {
            if (i > 0) {
                sb.append('|');
            }
            sb.append(tokens[i]);
        }
        sb.append(")([^a-z0-9]|$)");
        return java.util.regex.Pattern.compile(sb.toString());
    }

    private static final java.util.regex.Pattern UNIVERSAL =
            boundary(new String[]{"universal", "noarch", "all-arch", "fat"});
    private static final java.util.regex.Pattern X86_64 =
            boundary(new String[]{"x86[_-]64", "amd64", "win64", "x64"});
    private static final java.util.regex.Pattern ARM64 =
            boundary(new String[]{"aarch64", "arm64", "arm64-v8a", "armv8a", "armv8l", "armv8", "arm-v8", "v8a"});
    private static final java.util.regex.Pattern X86 =
            boundary(new String[]{"i386", "i586", "i686", "ia32", "win32", "x86", "386"});
    private static final java.util.regex.Pattern ARM =
            boundary(new String[]{"armeabi-v7a", "armeabi", "armv7l", "armv7a", "armv7", "armv6l",
                    "armv6", "armhf", "armel", "arm-v7", "arm32"});
    private static final java.util.regex.Pattern FOREIGN = java.util.regex.Pattern.compile(
            "(^|[^a-z0-9])(riscv64|riscv|s390x|ppc64le|ppc64|powerpc|mips64|mips|loong64|loongarch|sparc64|sparc)([^a-z0-9]|$)");

    private AssetArchitectureMatcher() {
    }

    public static Match classify(String assetName, Arch deviceArch) {
        String name = assetName.toLowerCase();
        if (UNIVERSAL.matcher(name).find()) {
            return Match.UNIVERSAL;
        }
        if (FOREIGN.matcher(name).find()) {
            return Match.FOREIGN;
        }
        switch (deviceArch) {
            case ARM64:
                if (ARM64.matcher(name).find()) {
                    return Match.KNOWN;
                }
                if (ARM.matcher(name).find()) {
                    return Match.KNOWN; // arm binary runs on arm64 device (fallback tier)
                }
                break;
            case ARM:
                if (ARM.matcher(name).find()) {
                    return Match.KNOWN;
                }
                break;
            case X86_64:
                if (X86_64.matcher(name).find()) {
                    return Match.KNOWN;
                }
                if (X86.matcher(name).find()) {
                    return Match.KNOWN;
                }
                break;
            case X86:
                if (X86.matcher(name).find()) {
                    return Match.KNOWN;
                }
                break;
            default:
                break;
        }
        // opposite-bit arch is foreign (x86_64 asset on arm device etc.)
        boolean namesX86 = X86_64.matcher(name).find() || X86.matcher(name).find();
        boolean namesArm = ARM64.matcher(name).find() || ARM.matcher(name).find();
        boolean deviceX86 = deviceArch == Arch.X86_64 || deviceArch == Arch.X86;
        if (namesX86 && namesArm) {
            return Match.UNIVERSAL; // fat binary naming both
        }
        if (namesX86 && deviceX86) {
            return Match.KNOWN;
        }
        if (namesArm && !deviceX86) {
            return Match.KNOWN;
        }
        if (namesX86 && !deviceX86) {
            return Match.FOREIGN;
        }
        if (namesArm && deviceX86) {
            return Match.FOREIGN;
        }
        // no arch hint at all → treat as universal fallback (upstream: arch-unmatched = Fallback tier)
        return Match.UNIVERSAL;
    }
}
