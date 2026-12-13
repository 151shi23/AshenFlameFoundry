package com.komicore.translate;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Translation source chain with failover, ported from upstream
 * TranslationRepositoryImpl source-switching (GOOGLE/YOUDAO/LIBRE/DEEPL/MICROSOFT)
 * re-anchored on mainland sources: TransSmart (default, key-free) → Youdao →
 * Baidu (both optional, key-gated). Adds an LRU cache (50 entries / 30 min),
 * same as upstream.
 */
public class TranslateChain {

    private static final int LRU_MAX = 50;
    private static final long LRU_TTL_MS = 30 * 60 * 1000L;

    private final List<Translator> sources = new ArrayList<Translator>();

    public static class LruCache {
        private final java.util.LinkedHashMap<String, long[]> order =
                new java.util.LinkedHashMap<String, long[]>(16, 0.75f, true);
        private final java.util.HashMap<String, String> values = new java.util.HashMap<String, String>();

        public synchronized String get(String k) {
            long[] at = order.get(k);
            if (at == null) {
                return null;
            }
            if (System.currentTimeMillis() - at[0] > LRU_TTL_MS) {
                order.remove(k);
                values.remove(k);
                return null;
            }
            return values.get(k);
        }

        public synchronized void put(String k, String v) {
            while (order.size() >= LRU_MAX) {
                String eldest = null;
                for (String key : order.keySet()) {
                    eldest = key;
                    break;
                }
                if (eldest == null) {
                    break;
                }
                order.remove(eldest);
                values.remove(eldest);
            }
            order.put(k, new long[]{System.currentTimeMillis()});
            values.put(k, v);
        }
    }

    public final LruCache cache = new LruCache();
    /**
     * Optional persistent translation cache (survives restarts, so the second
     * run of the same document costs ZERO network requests). Key = hash(text+langs).
     * Backed by FileCacheStore; TTL = 90 days (translations are effectively static).
     */
    private final com.komicore.cache.CacheManager diskCache;

    public TranslateChain(HttpUtilHolder h, String youdaoKey, String youdaoSecret,
                          String baiduAppId, String baiduSecret) {
        this(h, youdaoKey, youdaoSecret, baiduAppId, baiduSecret, null);
    }

    public TranslateChain(HttpUtilHolder h, String youdaoKey, String youdaoSecret,
                          String baiduAppId, String baiduSecret,
                          com.komicore.cache.CacheManager persistentCache) {
        this.diskCache = persistentCache;
        sources.add(new TransSmartTranslator(h.http));
        if (youdaoKey != null && !youdaoKey.trim().isEmpty()) {
            sources.add(new YoudaoTranslator(h.http, youdaoKey, youdaoSecret));
        }
        if (baiduAppId != null && !baiduAppId.trim().isEmpty()) {
            sources.add(new BaiduTranslator(h.http, baiduAppId, baiduSecret));
        }
    }

    /** Try sources in order; first success wins. Memory → disk → network. */
    public String translate(String text, String from, String to) throws IOException {
        String key = from + ">" + to + "|" + text;
        String cached = cache.get(key);
        if (cached != null) {
            lastHitFromCache = true;
            return cached;
        }
        if (diskCache != null) {
            String disk = diskCache.get("tr:" + diskKey(key));
            if (disk != null) {
                cache.put(key, disk);
                lastHitFromCache = true;
                return disk;
            }
        }
        lastHitFromCache = false;
        IOException last = null;
        for (Translator t : sources) {
            if (!t.isConfigured()) {
                continue;
            }
            try {
                String out = t.translate(text, from, to);
                if (out != null && !out.trim().isEmpty()) {
                    cache.put(key, out);
                    if (diskCache != null) {
                        diskCache.put("tr:" + diskKey(key), out, DISK_TTL_MS);
                    }
                    return out;
                }
            } catch (IOException e) {
                last = e;
            }
        }
        throw last != null ? last : new IOException("no translation source configured");
    }

    /** @return true when served from either cache layer (no network). */
    public boolean wasLastHitFromCache() {
        return lastHitFromCache;
    }

    private volatile boolean lastHitFromCache = false;

    private static String diskKey(String key) {
        return com.komicore.cache.FileCacheStore.md5Hex(key);
    }

    public static final long DISK_TTL_MS = 90L * 24 * 3600_000L;

    /** @return ids of sources actually configured (diagnostics). */
    public List<String> activeSourceIds() {
        List<String> out = new ArrayList<String>();
        for (Translator t : sources) {
            if (t.isConfigured()) {
                out.add(t.id());
            }
        }
        return out;
    }

    /** Minimal holder to avoid constructor dependency cycles. */
    public static class HttpUtilHolder {
        public final com.komicore.net.HttpUtil http;

        public HttpUtilHolder(com.komicore.net.HttpUtil http) {
            this.http = http;
        }
    }
}
