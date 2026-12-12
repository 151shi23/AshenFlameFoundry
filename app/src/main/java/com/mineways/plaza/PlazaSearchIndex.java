package com.mineways.plaza;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** 本地搜索与推荐；不采集用户数据。 */
public final class PlazaSearchIndex {

    private final PlazaCatalog.Snapshot snapshot;
    private final Map<String, List<String>> aliases = new HashMap<>();
    private final Map<String, List<String>> synonyms = new HashMap<>();
    private final List<String> hot;

    public PlazaSearchIndex(PlazaCatalog.Snapshot s) {
        snapshot = s;
        if (s != null && s.search != null) {
            aliases.putAll(s.search.aliases);
            synonyms.putAll(s.search.synonyms);
            hot = s.search.hot;
        } else {
            hot = Collections.emptyList();
        }
    }

    public List<String> hotWords() {
        return hot;
    }

    public List<PlazaItem> search(String query, String type) {
        if (snapshot == null) return new ArrayList<>();
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            // itemsOf() 返回的是快照里的只读列表，必须先拷一份再排序，
            // 否则 Collections$UnmodifiableList.sort 会抛 UnsupportedOperationException。
            List<PlazaItem> out = new ArrayList<>(snapshot.itemsOf(type));
            out.sort((a, b) -> b.updatedAt.compareTo(a.updatedAt));
            return out;
        }
        Set<String> terms = expand(q);
        List<Score> scored = new ArrayList<>();
        for (PlazaItem it : snapshot.itemsOf(type)) {
            int score = score(it, q, terms);
            if (score > 0) scored.add(new Score(it, score));
        }
        scored.sort((a, b) -> {
            if (a.score != b.score) return Integer.compare(b.score, a.score);
            return b.item.updatedAt.compareTo(a.item.updatedAt);
        });
        List<PlazaItem> out = new ArrayList<>();
        for (Score s : scored) out.add(s.item);
        return out;
    }

    public List<PlazaItem> recommend(PlazaItem seed, int limit) {
        if (snapshot == null || seed == null) return new ArrayList<>();
        Set<String> seedTags = new HashSet<>(seed.tags);
        List<Score> scored = new ArrayList<>();
        for (PlazaItem it : snapshot.items) {
            if (it.id.equals(seed.id)) continue;
            int score = 0;
            if (!it.creatorId.isEmpty() && it.creatorId.equals(seed.creatorId)) score += 80;
            for (String t : it.tags) if (seedTags.contains(t)) score += 30;
            if (it.type.equals(seed.type)) score += 10;
            if (score > 0) scored.add(new Score(it, score));
        }
        scored.sort((a, b) -> Integer.compare(b.score, a.score));
        List<PlazaItem> out = new ArrayList<>();
        for (int i = 0; i < scored.size() && out.size() < limit; i++) out.add(scored.get(i).item);
        return out;
    }

    /**
     * 「猜你喜欢」：以最近浏览/下载的资源为种子，按标签稀有度、分类、作者、新鲜度打分，
     * 再做多样性约束（同小分类最多 2 条、同作者最多 2 条）。无历史时用精选 + 最新做冷启动。
     */
    public List<PlazaItem> recommendFor(List<String> recentIds, int limit) {
        if (snapshot == null || limit <= 0 || snapshot.items.isEmpty()) return new ArrayList<>();
        int total = snapshot.items.size();
        Map<String, Integer> freq = new HashMap<>();
        for (PlazaItem it : snapshot.items) {
            for (String t : it.tags) freq.merge(norm(t), 1, Integer::sum);
        }

        List<PlazaItem> seeds = new ArrayList<>();
        Set<String> seedIds = new HashSet<>();
        if (recentIds != null) {
            for (String id : recentIds) {
                PlazaItem it = snapshot.byId.get(id);
                if (it != null && seedIds.add(id)) seeds.add(it);
                if (seeds.size() >= 8) break;
            }
        }
        if (seeds.isEmpty()) {
            if (snapshot.featured != null) {
                for (String id : snapshot.featured.ids) {
                    PlazaItem it = snapshot.byId.get(id);
                    if (it != null && seedIds.add(id)) seeds.add(it);
                    if (seeds.size() >= 4) break;
                }
            }
            if (seeds.isEmpty()) {
                List<PlazaItem> newest = new ArrayList<>(snapshot.items);
                newest.sort((a, b) -> b.updatedAt.compareTo(a.updatedAt));
                for (int i = 0; i < newest.size() && seeds.size() < 3; i++) {
                    PlazaItem it = newest.get(i);
                    if (seedIds.add(it.id)) seeds.add(it);
                }
            }
        }

        Map<String, Double> weights = new HashMap<>();
        Set<String> seedCats = new HashSet<>();
        Set<String> seedSubs = new HashSet<>();
        Set<String> seedCreators = new HashSet<>();
        for (PlazaItem s : seeds) {
            for (String t : s.tags) {
                String k = norm(t);
                if (k.isEmpty()) continue;
                double w = 1.0 + Math.log((total + 1.0) / (freq.getOrDefault(k, 1) + 0.5));
                Double old = weights.get(k);
                if (old == null || w > old) weights.put(k, w);
            }
            seedCats.addAll(s.categoryIds);
            seedSubs.addAll(s.subcategoryIds);
            if (!s.creatorId.isEmpty()) seedCreators.add(s.creatorId);
        }

        Set<String> featuredIds = new HashSet<>();
        if (snapshot.featured != null) featuredIds.addAll(snapshot.featured.ids);

        long now = System.currentTimeMillis();
        List<DScore> scored = new ArrayList<>();
        for (PlazaItem it : snapshot.items) {
            if (seedIds.contains(it.id)) continue;
            double score = 0;
            for (String t : it.tags) {
                Double w = weights.get(norm(t));
                if (w != null) score += 6.0 * w;
            }
            for (String c : it.subcategoryIds) {
                if (seedSubs.contains(c)) { score += 22; break; }
            }
            for (String c : it.categoryIds) {
                if (seedCats.contains(c)) { score += 12; break; }
            }
            if (!it.creatorId.isEmpty() && seedCreators.contains(it.creatorId)) score += 4;
            long days = daysSince(it.updatedAt, now);
            if (days >= 0) score += Math.max(0, 30 - days) * 0.4;
            if (featuredIds.contains(it.id)) score += 10;
            if (score > 0) scored.add(new DScore(it, score));
        }
        scored.sort((a, b) -> Double.compare(b.score, a.score));

        List<PlazaItem> out = new ArrayList<>();
        Map<String, Integer> subCount = new HashMap<>();
        Map<String, Integer> creatorCount = new HashMap<>();
        for (DScore s : scored) {
            String sub = s.item.subcategoryIds.isEmpty() ? "" : s.item.subcategoryIds.get(0);
            if (!sub.isEmpty() && subCount.getOrDefault(sub, 0) >= 2) continue;
            String cr = s.item.creatorId;
            if (!cr.isEmpty() && creatorCount.getOrDefault(cr, 0) >= 2) continue;
            out.add(s.item);
            if (!sub.isEmpty()) subCount.merge(sub, 1, Integer::sum);
            if (!cr.isEmpty()) creatorCount.merge(cr, 1, Integer::sum);
            if (out.size() >= limit) break;
        }
        if (out.size() < limit) {
            for (PlazaItem it : picks(limit * 3)) {
                if (out.size() >= limit) break;
                if (!out.contains(it)) out.add(it);
            }
        }
        return out;
    }

    private static long daysSince(String date, long now) {
        try {
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
            java.util.Date d = f.parse(date);
            if (d == null) return -1;
            long diff = now - d.getTime();
            return diff < 0 ? 0 : diff / (24L * 60 * 60 * 1000);
        } catch (Throwable t) {
            return -1;
        }
    }

    /** 首页/空搜索的“猜你喜欢”：优先官方、精选、近期。 */
    public List<PlazaItem> picks(int limit) {
        if (snapshot == null) return new ArrayList<>();
        List<PlazaItem> out = new ArrayList<>();
        if (snapshot.featured != null) {
            for (String id : snapshot.featured.ids) {
                PlazaItem it = snapshot.byId.get(id);
                if (it != null) out.add(it);
                if (out.size() >= limit) return out;
            }
        }
        List<PlazaItem> rest = new ArrayList<>(snapshot.items);
        rest.sort((a, b) -> b.updatedAt.compareTo(a.updatedAt));
        for (PlazaItem it : rest) {
            if (!out.contains(it)) out.add(it);
            if (out.size() >= limit) break;
        }
        return out;
    }

    private int score(PlazaItem it, String q, Set<String> terms) {
        String title = norm(it.title);
        String author = norm(it.author);
        String creator = norm(it.creatorId);
        String summary = norm(it.summary);
        int score = 0;
        if (title.equals(q)) score += 1000;
        else if (title.startsWith(q)) score += 700;
        else if (title.contains(q)) score += 450;
        for (String t : it.tags) {
            String tag = norm(t);
            if (tag.equals(q)) score += 350;
            else if (tag.contains(q)) score += 180;
        }
        for (String a : aliases.getOrDefault(it.id, Collections.emptyList())) {
            if (norm(a).contains(q)) score += 260;
        }
        if (author.contains(q)) score += 160;
        if (creator.contains(q)) score += 150;
        if (summary.contains(q)) score += 70;
        for (String term : terms) {
            if (term.equals(q)) continue;
            if (title.contains(term)) score += 80;
            if (summary.contains(term)) score += 25;
        }
        return score;
    }

    private Set<String> expand(String q) {
        Set<String> out = new HashSet<>();
        out.add(q);
        for (Map.Entry<String, List<String>> e : synonyms.entrySet()) {
            String k = norm(e.getKey());
            if (q.contains(k) || k.contains(q)) out.addAll(e.getValue());
        }
        return out;
    }

    private static String norm(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT).trim();
    }

    private static final class DScore {
        final PlazaItem item;
        final double score;

        DScore(PlazaItem item, double score) {
            this.item = item;
            this.score = score;
        }
    }

    private static final class Score {
        final PlazaItem item;
        final int score;

        Score(PlazaItem item, int score) {
            this.item = item;
            this.score = score;
        }
    }
}
