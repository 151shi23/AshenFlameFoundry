package com.komicore.discovery;

import com.komicore.cache.CacheManager;
import com.komicore.json.MiniJson;
import com.komicore.net.HttpUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * README fetcher with localization-first strategy (upstream
 * LanguageLinkInterceptor / SupportedLanguages behaviour): try the localized
 * variant first (README.zh-CN.md …), fall back to the default README, then
 * machine-translate upstream-style. Relative image/link paths are absolutized
 * against raw.githubusercontent.com so the rendered MD is self-contained.
 */
public class ReadmeFetcher {

    private static final String[] ZH_VARIANTS = {
            "README.zh-CN.md", "README.zh_CN.md", "README_zh-CN.md", "README_zh_CN.md",
            "README.cn.md", "README_CN.md", "README.zh.md", "README_zh.md",
    };

    private final HttpUtil http;
    private final CacheManager cache;
    private volatile String gitHubToken;

    public ReadmeFetcher(HttpUtil http, CacheManager cache) {
        this.http = http;
        this.cache = cache;
    }

    public void setGitHubToken(String token) {
        this.gitHubToken = token;
    }

    public static class Result {
        public final String markdown;
        public final String branch;
        public final boolean localized;
        public final String pathUsed;

        public Result(String markdown, String branch, boolean localized, String pathUsed) {
            this.markdown = markdown;
            this.branch = branch;
            this.localized = localized;
            this.pathUsed = pathUsed;
        }
    }

    /**
     * Fetch README for owner/repo. Uses the GitHub readme API to discover the
     * default README + default branch, then probes zh variants on raw.
     */
    public Result fetch(String owner, String repo) throws java.io.IOException {
        String key = "readme:" + owner + "/" + repo;
        String cached = cache.get(key);
        if (cached != null) {
            return decode(cached);
        }

        // 1) discover default readme + branch (single API call)
        String api = "https://api.github.com/repos/" + owner + "/" + repo + "/readme";
        java.util.HashMap<String, String> h = new java.util.HashMap<String, String>();
        h.put("Accept", "application/vnd.github+json");
        String t = gitHubToken;
        if (t != null && !t.trim().isEmpty()) {
            h.put("Authorization", "Bearer " + t.trim());
        }
        String resp;
        try {
            resp = http.get(api, h);
        } catch (java.io.FileNotFoundException e) {
            // no readme at all
            Result none = new Result(null, null, false, null);
            cache.put(key, encode(none), CacheManager.README);
            return none;
        }

        Object parsed = MiniJson.parse(resp);
        String path = null;
        String branch = "main";
        String downloadUrl = null;
        if (parsed instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> m = (Map<String, Object>) parsed;
            path = MiniJson.str(m, "path");
            branch = MiniJson.str(m, "default_branch");
            downloadUrl = MiniJson.str(m, "download_url");
            if (branch == null) {
                branch = "main";
            }
        }

        // 2) candidates: zh variants first (localized-first, upstream behaviour)
        String readmeName = path == null ? "README.md" : path.substring(path.lastIndexOf('/') + 1);
        String baseDir = path == null || !path.contains("/")
                ? "" : path.substring(0, path.lastIndexOf('/') + 1);

        List<String> candidates = new ArrayList<String>();
        for (String v : ZH_VARIANTS) {
            candidates.add(baseDir + v);
        }
        if (readmeName != null && !readmeName.equalsIgnoreCase("readme.md")) {
            candidates.add(baseDir + readmeName); // e.g. Readme.md casing variants
        }
        candidates.add(baseDir + "README.md");

        java.util.HashMap<String, String> rawAccept = new java.util.HashMap<String, String>();
        rawAccept.put("Accept", "application/vnd.github.raw");
        if (t != null && !t.trim().isEmpty()) {
            rawAccept.put("Authorization", "Bearer " + t.trim());
        }

        // 2a) contents API is the reliably reachable host; raw resets connections often
        java.util.List<String> zhSet = java.util.Arrays.asList(ZH_VARIANTS);
        for (String cand : candidates) {
            boolean isZhVariant = zhSet.contains(cand);
            try {
                String md = http.get("https://api.github.com/repos/" + owner + "/" + repo
                        + "/contents/" + cand + "?ref=" + urlEncode(branch), rawAccept);
                if (md != null && !md.trim().isEmpty()
                        && !md.trim().startsWith("{")) { // raw Accept → file body; JSON = error
                    Result r = new Result(absolute(md, owner, repo, branch, baseDir),
                            branch, isZhVariant, cand);
                    cache.put(key, encode(r), CacheManager.README);
                    return r;
                }
            } catch (java.io.FileNotFoundException ignored) {
                // probe next candidate
            } catch (java.io.IOException ignored) {
                // transient: probe next candidate
            }
        }

        // 3) fallback chain for default README: raw.githubusercontent → jsdelivr family
        String[] fallbackNames = new String[]{baseDir + readmeName, baseDir + "README.md"};
        String[] rawHosts = new String[]{
                "https://raw.githubusercontent.com/" + owner + "/" + repo + "/" + branch + "/",
                "https://gcore.jsdelivr.net/gh/" + owner + "/" + repo + "@" + branch + "/",
                "https://fastly.jsdelivr.net/gh/" + owner + "/" + repo + "@" + branch + "/",
        };
        for (String cand : fallbackNames) {
            for (String host : rawHosts) {
                try {
                    String md = http.get(host + cand, null);
                    if (md != null && !md.trim().isEmpty()
                            && !md.contains("404: Not Found")
                            && !md.trim().startsWith("{")) {
                        Result r = new Result(absolute(md, owner, repo, branch, baseDir),
                                branch, true, cand + " (mirror)");
                        cache.put(key, encode(r), CacheManager.README);
                        return r;
                    }
                } catch (java.io.FileNotFoundException ignored) {
                    break; // file truly absent → next candidate
                } catch (java.io.IOException ignored) {
                    // mirror down → next URL
                }
            }
        }

        // 3) fall back to the default README via download_url (follows redirect)
        if (downloadUrl != null) {
            String md = http.get(downloadUrl, null);
            Result r = new Result(absolute(md, owner, repo, branch, baseDir),
                    branch, false, path);
            cache.put(key, encode(r), CacheManager.README);
            return r;
        }

        Result none = new Result(null, branch, false, null);
        cache.put(key, encode(none), CacheManager.README);
        return none;
    }

    /** Rewrite relative image/link targets to absolute raw URLs. */
    static String absolute(String md, String owner, String repo, String branch, String baseDir) {
        if (md == null) {
            return null;
        }
        StringBuilder out = new StringBuilder();
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(
                "\\[[^\\]]*\\]\\(([^)\\s]+)\\)");
        java.util.regex.Matcher m = p.matcher(md);
        int last = 0;
        while (m.find()) {
            String target = m.group(1);
            boolean skip = target.startsWith("http://") || target.startsWith("https://")
                    || target.startsWith("mailto:") || target.startsWith("#")
                    || target.startsWith("data:");
            if (skip) {
                out.append(md, last, m.end());
                last = m.end();
                continue;
            }
            String clean = target.startsWith("./") ? target.substring(2) : target;
            String abs = "https://raw.githubusercontent.com/" + owner + "/" + repo
                    + "/" + branch + "/" + baseDir + clean;
            out.append(md, last, m.start());
            out.append(m.group(0), 0, m.group(0).indexOf('(') + 1)
                    .append(abs).append(')');
            last = m.end();
        }
        out.append(md.substring(last));
        return out.toString();
    }

    private static String urlEncode(String s) {
        try {
            return java.net.URLEncoder.encode(s, "UTF-8");
        } catch (java.io.UnsupportedEncodingException e) {
            return s;
        }
    }

    private static String encode(Result r) {
        Map<String, Object> m = new java.util.LinkedHashMap<String, Object>();
        m.put("md", r.markdown);
        m.put("branch", r.branch);
        m.put("loc", r.localized);
        m.put("path", r.pathUsed);
        return MiniJson.write(m);
    }

    private static Result decode(String s) {
        Object o = MiniJson.parse(s);
        @SuppressWarnings("unchecked")
        Map<String, Object> m = (Map<String, Object>) o;
        Boolean loc = MiniJson.bool(m, "loc");
        return new Result(MiniJson.str(m, "md"), MiniJson.str(m, "branch"),
                loc != null && loc, MiniJson.str(m, "path"));
    }
}
