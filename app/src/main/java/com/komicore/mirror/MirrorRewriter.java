package com.komicore.mirror;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mirror URL rewriter, ported from upstream MirrorRewriter
 * (core/data/network/MirrorRewriter.kt): classifies a GitHub URL into a
 * TrafficKind, decomposes raw-file URLs, and applies mirror templates.
 * Only github.com / raw.githubusercontent.com / objects.githubusercontent.com
 * are ever rewritten (whitelist); everything else passes through untouched.
 */
public final class MirrorRewriter {

    public enum Kind { RELEASE_ASSET, RAW_FILE, OTHER }

    public static class Decomposed {
        public final String owner;
        public final String repo;
        public final String ref;
        public final String path;

        Decomposed(String owner, String repo, String ref, String path) {
            this.owner = owner;
            this.repo = repo;
            this.ref = ref;
            this.path = path;
        }
    }

    private static final Pattern GITHUB_HOST = Pattern.compile("^https?://(www\\.)?github\\.com/.*$");
    private static final Pattern RAW_HOST = Pattern.compile("^https?://raw\\.githubusercontent\\.com/.*$");
    private static final Pattern OBJECTS_HOST = Pattern.compile("^https?://objects\\.githubusercontent\\.com/.*$");
    private static final Pattern ASSET_PATH = Pattern.compile("/releases/download/");

    private MirrorRewriter() {
    }

    public static Kind classify(String url) {
        if (url == null) {
            return Kind.OTHER;
        }
        String u = url;
        if (RAW_HOST.matcher(u).matches()) {
            return Kind.RAW_FILE;
        }
        if (GITHUB_HOST.matcher(u).matches() && ASSET_PATH.matcher(u).find()) {
            return Kind.RELEASE_ASSET;
        }
        if (OBJECTS_HOST.matcher(u).matches()) {
            return Kind.RELEASE_ASSET;
        }
        if (GITHUB_HOST.matcher(u).matches() && u.contains("/blob/") || u.contains("/raw/")) {
            return Kind.RAW_FILE;
        }
        return Kind.OTHER;
    }

    public static boolean shouldRewrite(String url) {
        return classify(url) != Kind.OTHER;
    }

    public static Decomposed decomposeRaw(String url) {
        if (url == null) {
            return null;
        }
        try {
            java.net.URI parsed = new java.net.URI(url);
            String host = parsed.getHost() == null ? "" : parsed.getHost().toLowerCase();
            String[] seg = parsed.getRawPath().replaceAll("^/", "").split("/");
            if (host.equals("raw.githubusercontent.com")) {
                if (seg.length < 4) {
                    return null;
                }
                return new Decomposed(seg[0], seg[1], seg[2], joinPath(seg, 3));
            }
            if (host.equals("github.com")) {
                if (seg.length < 5) {
                    return null;
                }
                String verb = seg[2];
                if (!verb.equals("raw") && !verb.equals("blob")) {
                    return null;
                }
                return new Decomposed(seg[0], seg[1], seg[3], joinPath(seg, 4));
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /** Apply a mirror template to a github URL. Returns null when the mirror can't serve this URL. */
    public static String apply(BundledMirrors.MirrorConfig mirror, String url) {
        if (mirror == null || mirror.urlTemplate == null) {
            return url;
        }
        Kind kind = classify(url);
        if (kind == Kind.OTHER) {
            return null;
        }
        boolean kindOk = kind == Kind.RELEASE_ASSET ? mirror.releaseAsset : mirror.rawFile;
        if (!kindOk) {
            return null;
        }
        if (kind == Kind.RAW_FILE) {
            Decomposed d = decomposeRaw(url);
            if (d != null && mirror.urlTemplate.contains("{owner}")) {
                return mirror.urlTemplate
                        .replace("{owner}", d.owner)
                        .replace("{repo}", d.repo)
                        .replace("{ref}", d.ref)
                        .replace("{path}", d.path);
            }
        }
        // {url} family templates
        String stripped = stripPrefix(url);
        return mirror.urlTemplate.replace("{url}", stripped);
    }

    private static String stripPrefix(String url) {
        Matcher m = Pattern.compile("^https?://(www\\.)?").matcher(url);
        return m.replaceFirst("");
    }

    private static String joinPath(String[] seg, int from) {
        StringBuilder b = new StringBuilder();
        for (int i = from; i < seg.length; i++) {
            if (b.length() > 0) {
                b.append('/');
            }
            b.append(seg[i]);
        }
        return b.toString();
    }
}
