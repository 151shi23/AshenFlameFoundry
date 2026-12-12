package com.komicore.cache;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Two-level TTL cache, ported from upstream CacheManager
 * (core/data/cache/CacheManager.kt): memory ConcurrentHashMap + pluggable
 * disk store, per-domain TTL constants, stale reads as offline fallback.
 *
 * Policy notes carried over from upstream:
 *  - oversize payloads (chars &gt; MAX_DISK_CHARS) stay memory-only
 *    (upstream: Android CursorWindow 2MB row limit defense)
 *  - expired rows are swept lazily plus on {@link #cleanupExpired}
 */
public class CacheManager {

    // TTL table — exact values ported from upstream companion CacheTtl.
    public static final long HOME_REPOS = 24L * 3600_000L;
    public static final long FEED = 3L * 3600_000L;
    public static final long REPO_DETAILS = 6L * 3600_000L;
    public static final long RELEASES = 6L * 3600_000L;
    public static final long README = 12L * 3600_000L;
    public static final long USER_PROFILE = 6L * 3600_000L;
    public static final long SEARCH_RESULTS = 1L * 3600_000L;
    public static final long REPO_STATS = 6L * 3600_000L;
    public static final long TRANSLATED_MD = 30L * 60_000L; // translation cache (upstream LRU 30min)
    public static final long CLEANUP_INTERVAL_MS = 60L * 60_000L;

    /** Upstream MAX_DISK_CHARS: up to 3 UTF-8 bytes a char keeps a row under the 2MB CursorWindow. */
    public static final int MAX_DISK_CHARS = 600_000;

    private static class Entry {
        final long expiresAt;
        final String json;

        Entry(long expiresAt, String json) {
            this.expiresAt = expiresAt;
            this.json = json;
        }

        boolean expired(long now) {
            return now >= expiresAt;
        }
    }

    private final ConcurrentHashMap<String, Entry> memory = new ConcurrentHashMap<String, Entry>();
    private final CacheStore disk;
    private volatile long lastCleanupMs = 0L;
    private String namespace = "";

    public CacheManager(CacheStore disk) {
        this.disk = disk;
    }

    /** Namespace variant: keys are prefixed, allowing multiple logical caches in one store. */
    public CacheManager(CacheStore disk, String namespace) {
        this.disk = disk;
        this.namespace = (namespace == null || namespace.isEmpty()) ? "" : namespace + ":";
    }

    private String nsKey(String key) {
        return namespace + key;
    }

    /** Fresh (unexpired) hit? Memory → disk → null. Corrupted/disk failures degrade silently. */
    public String get(String key) {
        long now = System.currentTimeMillis();
        maybeCleanup(now);
        String k = nsKey(key);
        Entry e = memory.get(k);
        if (e != null) {
            if (!e.expired(now)) {
                return e.json;
            }
            memory.remove(k);
        }
        CacheStore.Record r = disk.get(k);
        if (r != null && !r.isExpired(now)) {
            if (r.json.length() <= MAX_DISK_CHARS) {
                memory.putIfAbsent(k, new Entry(r.expiresAtMs, r.json));
            }
            return r.json;
        }
        return null;
    }

    /** Offline fallback: returns value even if expired (upstream getStale semantics). */
    public String getStale(String key) {
        long now = System.currentTimeMillis();
        Entry e = memory.get(nsKey(key));
        if (e != null) {
            return e.json;
        }
        CacheStore.Record r = disk.get(nsKey(key));
        return r == null ? null : r.json;
    }

    public void put(String key, String json, long ttlMs) {
        long now = System.currentTimeMillis();
        long expiresAt = now + ttlMs;
        String k = nsKey(key);
        memory.put(k, new Entry(expiresAt, json));
        if (json.length() <= MAX_DISK_CHARS) {
            disk.put(k, expiresAt, json);
        }
    }

    public void invalidate(String key) {
        memory.remove(nsKey(key));
        disk.delete(nsKey(key));
    }

    public void clearAll() {
        memory.clear();
        disk.clear();
    }

    public int cleanupExpired() {
        return cleanupExpired(System.currentTimeMillis());
    }

    public int cleanupExpired(long nowMs) {
        lastCleanupMs = nowMs;
        int removed = 0;
        for (Map.Entry<String, Entry> e : memory.entrySet()) {
            if (e.getValue().expired(nowMs)) {
                memory.remove(e.getKey());
                removed++;
            }
        }
        removed += disk.deleteExpired(nowMs);
        return removed;
    }

    public int memorySize() {
        return memory.size();
    }

    private void maybeCleanup(long now) {
        if (now - lastCleanupMs >= CLEANUP_INTERVAL_MS) {
            synchronized (this) {
                if (now - lastCleanupMs >= CLEANUP_INTERVAL_MS) {
                    lastCleanupMs = now;
                    // sweep memory lazily; disk sweep is the heavier job, do it inline
                    disk.deleteExpired(now);
                }
            }
        }
    }

    /** Simple LRU string cache for translations (upstream: 50 entries / 30min). */
    public static class LruStringCache {
        private final int max;
        private final long ttlMs;
        private final LinkedHashMap<String, Cached> map;

        public LruStringCache(int max, long ttlMs) {
            this.max = max;
            this.ttlMs = ttlMs;
            this.map = new LinkedHashMap<String, Cached>(16, 0.75f, true);
        }

        public synchronized String get(String k) {
            Cached c = map.get(k);
            if (c == null) {
                return null;
            }
            if (System.currentTimeMillis() - c.at > ttlMs) {
                map.remove(k);
                return null;
            }
            return c.v;
        }

        public synchronized void put(String k, String v) {
            if (map.size() >= max) {
                String eldest = null;
                for (String key : map.keySet()) {
                    eldest = key;
                    break;
                }
                if (eldest != null) {
                    map.remove(eldest);
                }
            }
            map.put(k, new Cached(v, System.currentTimeMillis()));
        }

        private static class Cached {
            final String v;
            final long at;

            Cached(String v, long at) {
                this.v = v;
                this.at = at;
            }
        }
    }
}
