package com.komicore.release;

import com.komicore.cache.CacheManager;
import com.komicore.json.MiniJson;
import com.komicore.model.Release;
import com.komicore.net.HttpUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Release-window resolver, ported from upstream GithubReleaseWindow
 * (core/data/repository/GithubReleaseWindow.kt):
 *  - drafts always dropped
 *  - publishedAt ?? createdAt sorting
 *  - pre-release decided by API flag OR tag marker (mismatch → treat as pre-release, log)
 *  - optional pre-release filtering
 * Result window is cached (TTL = RELEASES).
 */
public class ReleaseResolver {

    private static final Pattern TAG_PRE_RELEASE = Pattern.compile(
            "(?i)(^|[^a-z0-9])(alpha|beta|rc|preview|pre|dev|nightly|canary|snapshot)([^a-z0-9]|$)");

    private final HttpUtil http;
    private final CacheManager cache;
    private volatile String gitHubToken;

    public ReleaseResolver(HttpUtil http, CacheManager cache) {
        this.http = http;
        this.cache = cache;
    }

    public void setGitHubToken(String token) {
        this.gitHubToken = token;
    }

    public List<Release> releases(String owner, String repo, int perPage, boolean includePreReleases)
            throws java.io.IOException {
        String key = "releases:" + owner + "/" + repo + ":" + perPage + ":" + includePreReleases;
        String cached = cache.get(key);
        if (cached != null) {
            return deserialize(cached);
        }
        String raw = http.getJson("https://api.github.com/repos/" + owner + "/" + repo
                        + "/releases?per_page=" + perPage, authHeaders());
        List<Release> out = filterWindow(raw, includePreReleases, owner + "/" + repo);
        cache.put(key, MiniJson.write(serialize(out)), CacheManager.RELEASES);
        return out;
    }

    public Release latest(String owner, String repo, boolean includePreReleases)
            throws java.io.IOException {
        List<Release> all = releases(owner, repo, 20, includePreReleases);
        return all.isEmpty() ? null : all.get(0);
    }

    private String githubApi() {
        return "https://api.github.com";
    }

    private List<Release> filterWindow(String raw, boolean includePreReleases, String who) {
        Object parsed = MiniJson.parse(raw);
        List<Object> arr = parsed instanceof List ? (List<Object>) parsed : new ArrayList<Object>();
        List<Release> out = new ArrayList<Release>();
        for (Object o : arr) {
            @SuppressWarnings("unchecked")
            Map<String, Object> m = (Map<String, Object>) o;
            Release r = Release.from(m);
            if (r.draft) {
                continue;
            }
            boolean flagSays = r.prerelease;
            boolean tagSays = r.tagName != null && TAG_PRE_RELEASE.matcher(r.tagName).find();
            boolean effectivelyPre = flagSays || tagSays;
            if (!includePreReleases && effectivelyPre) {
                continue;
            }
            r.effectivelyPreRelease = effectivelyPre;
            out.add(r);
        }
        Collections.sort(out, new Comparator<Release>() {
            public int compare(Release a, Release b) {
                long x = RepoTs(b) - RepoTs(a);
                return x == 0 ? 0 : (x > 0 ? 1 : -1);
            }
        });
        return out;
    }

    private static long RepoTs(Release r) {
        long p = com.komicore.model.Repo.parseIso(r.publishedAt);
        return p > 0 ? p : com.komicore.model.Repo.parseIso(r.createdAt);
    }

    // ---------------------------------------------------------------- ser/de

    private static List<Map<String, Object>> serialize(List<Release> list) {
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Release r : list) {
            Map<String, Object> m = new java.util.LinkedHashMap<String, Object>();
            m.put("id", r.id);
            m.put("tag_name", r.tagName);
            m.put("name", r.name);
            m.put("body", r.body);
            m.put("draft", r.draft);
            m.put("prerelease", r.prerelease);
            m.put("effectively_pre", r.effectivelyPreRelease);
            m.put("published_at", r.publishedAt);
            m.put("created_at", r.createdAt);
            m.put("html_url", r.htmlUrl);
            List<Map<String, Object>> assets = new ArrayList<Map<String, Object>>();
            for (Release.Asset a : r.assets) {
                Map<String, Object> am = new java.util.LinkedHashMap<String, Object>();
                am.put("id", a.id);
                am.put("name", a.name);
                am.put("label", a.label);
                am.put("content_type", a.contentType);
                am.put("size", a.size);
                am.put("download_count", a.downloadCount);
                am.put("browser_download_url", a.browserDownloadUrl);
                am.put("download_url", a.downloadUrl);
                assets.add(am);
            }
            m.put("assets", assets);
            out.add(m);
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private static List<Release> deserialize(String json) {
        Object parsed = MiniJson.parse(json);
        List<Object> arr = parsed instanceof List ? (List<Object>) parsed : null;
        List<Release> out = new ArrayList<Release>();
        if (arr != null) {
            for (Object o : arr) {
                Map<String, Object> m = (Map<String, Object>) o;
                Release r = new Release();
                Long id = MiniJson.lng(m, "id");
                r.id = id == null ? 0 : id;
                r.tagName = MiniJson.str(m, "tag_name");
                r.name = MiniJson.str(m, "name");
                r.body = MiniJson.str(m, "body");
                Boolean d = MiniJson.bool(m, "draft");
                r.draft = d != null && d;
                Boolean p = MiniJson.bool(m, "prerelease");
                r.prerelease = p != null && p;
                Boolean ep = MiniJson.bool(m, "effectively_pre");
                r.effectivelyPreRelease = ep != null && ep;
                r.publishedAt = MiniJson.str(m, "published_at");
                r.createdAt = MiniJson.str(m, "created_at");
                r.htmlUrl = MiniJson.str(m, "html_url");
                List<Object> assets = MiniJson.arr(m, "assets");
                if (assets != null) {
                    for (Object ao : assets) {
                        Map<String, Object> am = (Map<String, Object>) ao;
                        Release.Asset a = new Release.Asset();
                        Long aid = MiniJson.lng(am, "id");
                        a.id = aid == null ? 0 : aid;
                        a.name = MiniJson.str(am, "name");
                        a.label = MiniJson.str(am, "label");
                        a.contentType = MiniJson.str(am, "content_type");
                        Long sz = MiniJson.lng(am, "size");
                        a.size = sz == null ? 0 : sz;
                        Long dc = MiniJson.lng(am, "download_count");
                        a.downloadCount = dc == null ? 0 : dc;
                        a.browserDownloadUrl = MiniJson.str(am, "browser_download_url");
                        a.downloadUrl = MiniJson.str(am, "download_url");
                        r.assets.add(a);
                    }
                }
                out.add(r);
            }
        }
        return out;
    }

    private Map<String, String> authHeaders() {
        java.util.HashMap<String, String> h = new java.util.HashMap<String, String>();
        h.put("Accept", "application/vnd.github+json");
        String t = gitHubToken;
        if (t != null && !t.trim().isEmpty()) {
            h.put("Authorization", "Bearer " + t.trim());
        }
        return h;
    }
}
