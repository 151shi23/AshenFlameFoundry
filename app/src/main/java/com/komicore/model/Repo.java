package com.komicore.model;

import com.komicore.json.MiniJson;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Discovery entry — mirrors upstream BackendRepoResponse shape
 * (core/data/dto/BackendRepoResponse.kt) so a future backend adapter can
 * hydrate the same model. Scores are computed locally (upstream computes them
 * server-side; formulas are not open-source, so KomiCore re-derives them).
 */
public class Repo {

    public static class Owner {
        public String login;
        public String avatarUrl;

        public static Owner from(Map<String, Object> m) {
            if (m == null) {
                return null;
            }
            Owner o = new Owner();
            o.login = MiniJson.str(m, "login");
            o.avatarUrl = MiniJson.str(m, "avatar_url");
            return o;
        }
    }

    public static class License {
        public String key;
        public String name;
        public String spdxId;

        public static License from(Map<String, Object> m) {
            if (m == null) {
                return null;
            }
            License l = new License();
            l.key = MiniJson.str(m, "key");
            l.name = MiniJson.str(m, "name");
            l.spdxId = MiniJson.str(m, "spdx_id");
            return l;
        }
    }

    public long id;
    public String name;
    public String fullName;        // "owner/repo"
    public Owner owner;
    public String description;
    public String defaultBranch;
    public String htmlUrl;
    public long stars;
    public long forks;
    public long openIssues;
    public License license;
    public String language;
    public List<String> topics = new ArrayList<String>();
    public String pushedAt;        // ISO-8601
    public String updatedAt;
    public String createdAt;
    public String latestReleaseDate;
    public String latestReleaseTag;
    public boolean hasInstallers;  // upstream: hasAPKAssets / hasInstallers flags
    public boolean hasAPKAssets;

    // ---- derived scores (local computation, upstream field names kept) ----
    public double popularityScore;
    public double trendingScore;
    public long dailyStars;        // estimated on the fly (upstream backend has history)
    public long releaseRecencyDays;

    public static Repo from(Map<String, Object> m) {
        Repo r = new Repo();
        Long id = MiniJson.lng(m, "id");
        r.id = id == null ? 0L : id;
        r.name = MiniJson.str(m, "name");
        r.fullName = MiniJson.str(m, "full_name");
        if (r.fullName == null && r.owner != null && r.name != null) {
            r.fullName = r.owner.login + "/" + r.name;
        }
        r.owner = Owner.from(MiniJson.obj(m, "owner"));
        r.description = MiniJson.str(m, "description");
        r.defaultBranch = MiniJson.str(m, "default_branch");
        r.htmlUrl = MiniJson.str(m, "html_url");
        Long st = MiniJson.lng(m, "stargazers_count");
        r.stars = st == null ? 0L : st;
        Long fk = MiniJson.lng(m, "forks_count");
        r.forks = fk == null ? 0L : fk;
        Long oi = MiniJson.lng(m, "open_issues_count");
        r.openIssues = oi == null ? 0L : oi;
        r.license = License.from(MiniJson.obj(m, "license"));
        r.language = MiniJson.str(m, "language");
        List<Object> t = MiniJson.arr(m, "topics");
        if (t != null) {
            for (Object x : t) {
                if (x != null) {
                    r.topics.add(x.toString());
                }
            }
        }
        r.pushedAt = MiniJson.str(m, "pushed_at");
        r.updatedAt = MiniJson.str(m, "updated_at");
        r.createdAt = MiniJson.str(m, "created_at");
        r.latestReleaseDate = MiniJson.str(m, "latest_release_date");
        r.latestReleaseTag = MiniJson.str(m, "latest_release_tag");
        Boolean hi = MiniJson.bool(m, "has_installers");
        r.hasInstallers = hi != null && hi;
        Boolean ha = MiniJson.bool(m, "has_apk_assets");
        r.hasAPKAssets = ha != null && ha;
        r.computeScores(System.currentTimeMillis());
        return r;
    }

    /** Recompute derived score fields. Call after hydrating from any source. */
    public void computeScores(long nowMs) {
        popularityScore = Math.log10(stars + 1.0) * 10.0 + Math.log10(forks + 1.0) * 4.0;

        long pushed = parseIso(pushedAt);
        if (pushed > 0) {
            double ageDays = Math.max(0, (nowMs - pushed) / 86400000.0);
            // exponential decay, half-life 14 days (recent activity weight)
            double recency = Math.pow(0.5, ageDays / 14.0);
            trendingScore = popularityScore * (0.4 + 0.6 * recency);
        } else {
            trendingScore = popularityScore * 0.4;
        }

        long released = parseIso(latestReleaseDate);
        releaseRecencyDays = released > 0 ? Math.max(0, (nowMs - released) / 86400000L) : -1;
    }

    /** Serialization shape used by RepoIndex persistence (subset of fields). */
    public Map<String, Object> toCacheMap() {
        Map<String, Object> m = new java.util.LinkedHashMap<String, Object>();
        m.put("id", id);
        m.put("name", name);
        m.put("full_name", fullName);
        m.put("owner_login", owner == null ? null : owner.login);
        m.put("owner_avatar", owner == null ? null : owner.avatarUrl);
        m.put("description", description);
        m.put("default_branch", defaultBranch);
        m.put("html_url", htmlUrl);
        m.put("stars", stars);
        m.put("forks", forks);
        m.put("open_issues", openIssues);
        m.put("license", license == null ? null : license.spdxId);
        m.put("language", language);
        m.put("topics", topics);
        m.put("pushed_at", pushedAt);
        m.put("updated_at", updatedAt);
        m.put("created_at", createdAt);
        m.put("latest_release_date", latestReleaseDate);
        m.put("latest_release_tag", latestReleaseTag);
        m.put("has_installers", hasInstallers);
        m.put("has_apk_assets", hasAPKAssets);
        return m;
    }

    public static long parseIso(String iso) {
        if (iso == null || iso.isEmpty()) {
            return 0L;
        }
        try {
            java.text.SimpleDateFormat f =
                    new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US);
            f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            return f.parse(iso).getTime();
        } catch (Exception e) {
            try {
                java.text.SimpleDateFormat f =
                        new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US);
                f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
                return f.parse(iso).getTime();
            } catch (Exception e2) {
                return 0L;
            }
        }
    }
}
