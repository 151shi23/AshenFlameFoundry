package com.komicore.index;

import com.komicore.json.MiniJson;
import com.komicore.model.Repo;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Local searchable index of every repo the engine has ever fetched.
 * Keyed by fullName; persisted as one JSON file so the store can boot with
 * content and serve offline queries before any network call.
 *
 * Upstream equivalent of the Room DAO layer (FavouriteRepoDao / SeenReposDao /
 * SearchHistoryDao) collapsed into one dependency-free structure.
 */
public class RepoIndex {

    private final Map<String, Repo> byFullName = new HashMap<String, Repo>();
    private long updatedAtMs;
    private final File persistFile;

    /** @param cacheDir directory that will hold komicore-index.json */
    public RepoIndex(File cacheDir) {
        if (cacheDir != null) {
            this.persistFile = new File(cacheDir, "komicore-index.json");
        } else {
            this.persistFile = null;
        }
    }

    public RepoIndex() {
        this.persistFile = null;
    }

    public synchronized void putAll(List<Repo> repos) {
        for (Repo r : repos) {
            byFullName.put(r.fullName, r);
        }
        updatedAtMs = System.currentTimeMillis();
    }

    public synchronized void put(Repo r) {
        byFullName.put(r.fullName, r);
        updatedAtMs = System.currentTimeMillis();
    }

    public synchronized Repo get(String fullName) {
        return byFullName.get(fullName);
    }

    public synchronized int size() {
        return byFullName.size();
    }

    public synchronized List<Repo> all() {
        return new ArrayList<Repo>(byFullName.values());
    }

    /** Unbounded alias of {@link #search(String, int)}. */
    public synchronized List<Repo> search(String query) {
        return search(query, Integer.MAX_VALUE);
    }

    /** Alias of {@link #all()} for facade symmetry. */
    public synchronized List<Repo> getAll() {
        return all();
    }

    public synchronized boolean remove(String fullName) {
        return byFullName.remove(fullName) != null;
    }

    public synchronized void clear() {
        byFullName.clear();
    }

    /** Substring search over fullName / name / description / topics. Empty query = full list. */
    public synchronized List<Repo> search(String query, int limit) {
        if (query == null || query.trim().isEmpty()) {
            List<Repo> everything = new ArrayList<Repo>(byFullName.values());
            sortByStarsDesc(everything);
            return everything;
        }
        String q = query.toLowerCase().trim();
        List<Repo> out = new ArrayList<Repo>();
        for (Repo r : byFullName.values()) {
            if (matches(r, q)) {
                out.add(r);
                if (out.size() >= limit) {
                    break;
                }
            }
        }
        sortByStarsDesc(out);
        return out;
    }

    private static boolean matches(Repo r, String q) {
        if (r.fullName != null && r.fullName.toLowerCase().contains(q)) {
            return true;
        }
        if (r.name != null && r.name.toLowerCase().contains(q)) {
            return true;
        }
        if (r.description != null && r.description.toLowerCase().contains(q)) {
            return true;
        }
        if (r.language != null && r.language.toLowerCase().contains(q)) {
            return true;
        }
        for (String t : r.topics) {
            if (t.toLowerCase().contains(q)) {
                return true;
            }
        }
        return false;
    }

    public synchronized List<Repo> topByStars(int n) {
        List<Repo> all = all();
        sortByStarsDesc(all);
        return cap(all, n);
    }

    public synchronized List<Repo> recentlyUpdated(int n) {
        List<Repo> all = all();
        Collections.sort(all, new Comparator<Repo>() {
            public int compare(Repo a, Repo b) {
                long x = Repo.parseIso(b.pushedAt) - Repo.parseIso(a.pushedAt);
                return x == 0 ? 0 : (x > 0 ? 1 : -1);
            }
        });
        return cap(all, n);
    }

    public synchronized List<Repo> withAndroidApk(int n) {
        List<Repo> out = new ArrayList<Repo>();
        for (Repo r : byFullName.values()) {
            if (r.hasAPKAssets) {
                out.add(r);
            }
        }
        sortByStarsDesc(out);
        return cap(out, n);
    }

    public synchronized List<Repo> byTopic(String topic, int n) {
        String t = topic.toLowerCase();
        List<Repo> out = new ArrayList<Repo>();
        for (Repo r : byFullName.values()) {
            for (String x : r.topics) {
                if (x.toLowerCase().equals(t)) {
                    out.add(r);
                    break;
                }
            }
        }
        sortByStarsDesc(out);
        return cap(out, n);
    }

    public synchronized List<Repo> byLanguage(String lang, int n) {
        String l = lang.toLowerCase();
        List<Repo> out = new ArrayList<Repo>();
        for (Repo r : byFullName.values()) {
            if (r.language != null && r.language.toLowerCase().equals(l)) {
                out.add(r);
            }
        }
        sortByStarsDesc(out);
        return cap(out, n);
    }

    private static void sortByStarsDesc(List<Repo> list) {
        Collections.sort(list, new Comparator<Repo>() {
            public int compare(Repo a, Repo b) {
                return Long.compare(b.stars, a.stars);
            }
        });
    }

    private static List<Repo> cap(List<Repo> in, int n) {
        return in.size() <= n ? in : new ArrayList<Repo>(in.subList(0, n));
    }

    // ---------------------------------------------------------- persistence

    /** Persist to the default file (komicore-index.json in cacheDir). */
    public synchronized void save() {
        if (persistFile == null) {
            return;
        }
        try {
            saveTo(persistFile);
        } catch (java.io.IOException e) {
            // best-effort persistence; callers can call saveTo directly for stricter handling
        }
    }

    /** Load from the default file if present. */
    public synchronized void load() {
        if (persistFile == null || !persistFile.exists()) {
            return;
        }
        try {
            loadFrom(persistFile);
        } catch (java.io.IOException e) {
            // corrupt index file: start fresh
        }
    }

    public synchronized void saveTo(File f) throws java.io.IOException {
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        for (Repo r : byFullName.values()) {
            Map<String, Object> row = new java.util.LinkedHashMap<String, Object>();
            row.put("id", r.id);
            row.put("name", r.name);
            row.put("full_name", r.fullName);
            if (r.owner != null) {
                row.put("owner_login", r.owner.login);
                row.put("owner_avatar", r.owner.avatarUrl);
            }
            row.put("description", r.description);
            row.put("default_branch", r.defaultBranch);
            row.put("html_url", r.htmlUrl);
            row.put("stars", r.stars);
            row.put("forks", r.forks);
            row.put("open_issues", r.openIssues);
            if (r.license != null) {
                row.put("license", r.license.spdxId);
            }
            row.put("language", r.language);
            row.put("topics", r.topics);
            row.put("pushed_at", r.pushedAt);
            row.put("updated_at", r.updatedAt);
            row.put("created_at", r.createdAt);
            row.put("latest_release_date", r.latestReleaseDate);
            row.put("latest_release_tag", r.latestReleaseTag);
            row.put("has_installers", r.hasInstallers);
            row.put("has_apk_assets", r.hasAPKAssets);
            rows.add(row);
        }
        Map<String, Object> root = new java.util.LinkedHashMap<String, Object>();
        root.put("updated_at_ms", updatedAtMs);
        root.put("repos", rows);
        FileOutputStream fos = new FileOutputStream(f);
        try {
            fos.write(MiniJson.write(root).getBytes("UTF-8"));
        } finally {
            fos.close();
        }
    }

    @SuppressWarnings("unchecked")
    public synchronized void loadFrom(File f) throws java.io.IOException {
        if (!f.exists()) {
            return;
        }
        FileInputStream fis = new FileInputStream(f);
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        try {
            while ((n = fis.read(buf)) > 0) {
                bo.write(buf, 0, n);
            }
        } finally {
            fis.close();
        }
        Map<String, Object> root = (Map<String, Object>) MiniJson.parse(new String(bo.toByteArray(), "UTF-8"));
        List<Object> rows = MiniJson.arr(root, "repos");
        if (rows == null) {
            return;
        }
        for (Object o : rows) {
            Map<String, Object> row = (Map<String, Object>) o;
            Repo r = new Repo();
            Long id = MiniJson.lng(row, "id");
            r.id = id == null ? 0 : id;
            r.name = MiniJson.str(row, "name");
            r.fullName = MiniJson.str(row, "full_name");
            Repo.Owner o2 = new Repo.Owner();
            o2.login = MiniJson.str(row, "owner_login");
            o2.avatarUrl = MiniJson.str(row, "owner_avatar");
            r.owner = o2.login != null ? o2 : null;
            r.description = MiniJson.str(row, "description");
            r.defaultBranch = MiniJson.str(row, "default_branch");
            r.htmlUrl = MiniJson.str(row, "html_url");
            Long s = MiniJson.lng(row, "stars");
            r.stars = s == null ? 0 : s;
            Long fk = MiniJson.lng(row, "forks");
            r.forks = fk == null ? 0 : fk;
            Long oi = MiniJson.lng(row, "open_issues");
            r.openIssues = oi == null ? 0 : oi;
            String lic = MiniJson.str(row, "license");
            if (lic != null) {
                Repo.License li = new Repo.License();
                li.spdxId = lic;
                r.license = li;
            }
            r.language = MiniJson.str(row, "language");
            List<Object> t = MiniJson.arr(row, "topics");
            if (t != null) {
                for (Object x : t) {
                    r.topics.add(x.toString());
                }
            }
            r.pushedAt = MiniJson.str(row, "pushed_at");
            r.updatedAt = MiniJson.str(row, "updated_at");
            r.createdAt = MiniJson.str(row, "created_at");
            r.latestReleaseDate = MiniJson.str(row, "latest_release_date");
            r.latestReleaseTag = MiniJson.str(row, "latest_release_tag");
            Boolean hi = MiniJson.bool(row, "has_installers");
            r.hasInstallers = hi != null && hi;
            Boolean ha = MiniJson.bool(row, "has_apk_assets");
            r.hasAPKAssets = ha != null && ha;
            r.computeScores(System.currentTimeMillis());
            byFullName.put(r.fullName, r);
        }
        Long ua = MiniJson.lng(root, "updated_at_ms");
        updatedAtMs = ua == null ? System.currentTimeMillis() : ua;
    }
}
