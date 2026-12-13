package com.komicore.model;

import com.komicore.json.MiniJson;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * GitHub Release + Asset models (subset used by the store engine).
 * Upstream equivalent: core/domain/model/account/github/GithubRelease.
 */
public class Release {

    public static class Asset {
        public long id;
        public String name;
        public String label;
        public String contentType;
        public long size;
        public long downloadCount;
        public String browserDownloadUrl;  // github.com/.../releases/download/...
        public String downloadUrl;         // api.github.com/.../assets/... (redirects)

        public static Asset from(Map<String, Object> m) {
            Asset a = new Asset();
            Long id = MiniJson.lng(m, "id");
            a.id = id == null ? 0L : id;
            a.name = MiniJson.str(m, "name");
            a.label = MiniJson.str(m, "label");
            a.contentType = MiniJson.str(m, "content_type");
            Long sz = MiniJson.lng(m, "size");
            a.size = sz == null ? 0L : sz;
            Long dc = MiniJson.lng(m, "download_count");
            a.downloadCount = dc == null ? 0L : dc;
            a.browserDownloadUrl = MiniJson.str(m, "browser_download_url");
            a.downloadUrl = MiniJson.str(m, "url");
            return a;
        }
    }

    public long id;
    public String tagName;
    public String name;
    public String body;              // release notes markdown
    public boolean draft;
    public boolean prerelease;
    /** flag OR tag-marker decided pre-release (upstream mismatch policy). */
    public boolean effectivelyPreRelease;
    public String publishedAt;
    public String createdAt;
    public List<Asset> assets = new ArrayList<Asset>();
    public String htmlUrl;

    public static Release from(Map<String, Object> m) {
        Release r = new Release();
        Long id = MiniJson.lng(m, "id");
        r.id = id == null ? 0L : id;
        r.tagName = MiniJson.str(m, "tag_name");
        r.name = MiniJson.str(m, "name");
        r.body = MiniJson.str(m, "body");
        Boolean d = MiniJson.bool(m, "draft");
        r.draft = d != null && d;
        Boolean p = MiniJson.bool(m, "prerelease");
        r.prerelease = p != null && p;
        r.publishedAt = MiniJson.str(m, "published_at");
        r.createdAt = MiniJson.str(m, "created_at");
        r.htmlUrl = MiniJson.str(m, "html_url");
        List<Object> arr = MiniJson.arr(m, "assets");
        if (arr != null) {
            for (Object o : arr) {
                @SuppressWarnings("unchecked")
                Map<String, Object> am = (Map<String, Object>) o;
                r.assets.add(Asset.from(am));
            }
        }
        return r;
    }
}
