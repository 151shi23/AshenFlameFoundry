package com.komicore.discovery;

import com.komicore.cache.CacheManager;
import com.komicore.index.RepoIndex;
import com.komicore.json.MiniJson;
import com.komicore.model.Repo;
import com.komicore.net.HttpUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Discovery engine. Upstream Komi Store pulls feed/explore from its private
 * backend (api.github-store.org) — that service is not part of the open-source
 * repo, so KomiCore re-implements the same capabilities directly on the GitHub
 * API: trending / recently-updated / search / repo detail, with local scoring
 * (popularity/trending/release-recency) mirroring upstream DTO fields.
 *
 * Every response flows through the CacheManager and is fed into the RepoIndex,
 * so browsing warms the offline store.
 */
public class DiscoverEngine {

    public static final String GITHUB_API = "https://api.github.com";

    private final HttpUtil http;
    private final CacheManager cache;
    private final RepoIndex index;
    private volatile String gitHubToken;

    public DiscoverEngine(HttpUtil http, CacheManager cache, RepoIndex index) {
        this.http = http;
        this.cache = cache;
        this.index = index;
    }

    public void setGitHubToken(String token) {
        this.gitHubToken = token;
    }

    /**
     * Trending approximation: popular repos pushed within the window.
     * Upstream sorts by trendingScore server-side; we sort client-side by
     * Repo.trendingScore (recency-weighted popularity).
     */
    public List<Repo> trending(int maxResults, int daysWindow) throws java.io.IOException {
        String pushed = isoDateBefore(System.currentTimeMillis(), daysWindow);
        // 只查安卓主题：全站 stars 榜前列几乎全是教程/工具站，本地再过一遍安卓相关度后
        // 只剩两三个（真机反馈「热门只有两个项目」）。topic:android 的池子足够大，
        // 也不需要客户端二次过滤。缓存键跟着换，避免继续吃旧的两条结果。
        String q = "topic:android stars:>200 pushed:>" + pushed;
        return searchInternal("trending:android:" + daysWindow,
                "/search/repositories?q=" + urlEncode(q) + "&sort=stars&order=desc&per_page="
                        + Math.min(100, maxResults),
                CacheManager.FEED, maxResults);
    }

    /** Recently updated repos (upstream: feed sorted by pushedAt). */
    public List<Repo> recentlyUpdated(int maxResults) throws java.io.IOException {
        String pushed = isoDateBefore(System.currentTimeMillis(), 7);
        String q = "topic:android pushed:>" + pushed;
        return searchInternal("recent:android:7d",
                "/search/repositories?q=" + urlEncode(q) + "&sort=updated&order=desc&per_page="
                        + Math.min(100, maxResults),
                CacheManager.FEED, maxResults);
    }

    /** Free-text repository search (upstream: backend "search" endpoint). */
    public List<Repo> search(String query, int maxResults) throws java.io.IOException {
        String q = query + " " + "in:name,description,topics";
        return searchInternal("search:" + query.toLowerCase(),
                "/search/repositories?q=" + urlEncode(q) + "&per_page=" + Math.min(100, maxResults),
                CacheManager.SEARCH_RESULTS, maxResults);
    }

    /** Repo detail (upstream: backend "repo/{owner}/{name}"). */
    public Repo repo(String owner, String name) throws java.io.IOException {
        String key = "repo:" + owner + "/" + name;
        String cached = cache.get(key);
        Map<String, Object> m;
        if (cached != null) {
            m = asMap(cached);
        } else {
            String raw = http.getJson(GITHUB_API + "/repos/" + owner + "/" + name, headers());
            cache.put(key, raw, CacheManager.REPO_DETAILS);
            m = asMap(raw);
        }
        Repo r = Repo.from(m);
        if (r != null) {
            index.put(r);
        }
        return r;
    }

    /** Force network refresh, fall back to stale cache on failure (offline-first). */
    public Repo repoWithOfflineFallback(String owner, String name) throws java.io.IOException {
        try {
            return repo(owner, name);
        } catch (java.io.IOException e) {
            String stale = cache.getStale("repo:" + owner + "/" + name);
            if (stale != null) {
                return Repo.from(asMap(stale));
            }
            Repo local = index.get(owner + "/" + name);
            if (local != null) {
                return local;
            }
            throw e;
        }
    }

    // ---------------------------------------------------------------- internals

    private List<Repo> searchInternal(String cacheKey, String pathWithQuery, long ttl, int max)
            throws java.io.IOException {
        String cached = cache.get(cacheKey);
        List<Repo> out;
        if (cached != null) {
            out = parseRepoList(cached);
        } else {
            String raw = http.getJson(GITHUB_API + pathWithQuery, headers());
            cache.put(cacheKey, raw, ttl);
            out = parseRepoList(raw);
        }
        index.putAll(out);
        return cap(out, max);
    }

    private static List<Repo> parseRepoList(String raw) {
        Map<String, Object> root = asMap(raw);
        List<Object> items = MiniJson.arr(root, "items");
        List<Repo> out = new ArrayList<Repo>();
        if (items != null) {
            for (Object o : items) {
                @SuppressWarnings("unchecked")
                Map<String, Object> m = (Map<String, Object>) o;
                Repo r = Repo.from(m);
                if (r != null) {
                    out.add(r);
                }
            }
        }
        return out;
    }

    private static List<Map<String, Object>> serialize(List<Repo> repos) {
        List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
        for (Repo r : repos) {
            items.add(r.toCacheMap());
        }
        Map<String, Object> root = new java.util.LinkedHashMap<String, Object>();
        root.put("items", items);
        List<Map<String, Object>> one = new ArrayList<Map<String, Object>>();
        one.add(root);
        return one;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(String raw) {
        return (Map<String, Object>) MiniJson.parse(raw);
    }

    private Map<String, String> headers() {
        java.util.HashMap<String, String> h = new java.util.HashMap<String, String>();
        h.put("Accept", "application/vnd.github+json");
        h.put("X-GitHub-Api-Version", "2022-11-28");
        String t = gitHubToken;
        if (t != null && !t.trim().isEmpty()) {
            h.put("Authorization", "Bearer " + t.trim());
        }
        return h;
    }

    private static List<Repo> cap(List<Repo> in, int n) {
        return in.size() <= n ? in : new ArrayList<Repo>(in.subList(0, n));
    }

    private static String isoDateBefore(long nowMs, int days) {
        java.text.SimpleDateFormat f =
                new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
        f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
        return f.format(new java.util.Date(nowMs - days * 86400000L));
    }

    private static String urlEncode(String s) {
        try {
            return java.net.URLEncoder.encode(s, "UTF-8");
        } catch (java.io.UnsupportedEncodingException e) {
            return s;
        }
    }

    public RepoIndex getIndex() {
        return index;
    }
}
