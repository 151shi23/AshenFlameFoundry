package com.komicore.cache;

import java.io.File;

/** Persistence backend for {@link CacheManager}. Swap for Room/SQLDelight on Android if desired. */
public interface CacheStore {

    void put(String key, long expiresAtMs, String json);

    /** @return raw record or null; record contains its own expiry for stale reads. */
    Record get(String key);

    void delete(String key);

    void clear();

    /** @return number of expired rows removed. */
    int deleteExpired(long nowMs);

    class Record {
        public final String key;
        public final long expiresAtMs;
        public final String json;

        public Record(String key, long expiresAtMs, String json) {
            this.key = key;
            this.expiresAtMs = expiresAtMs;
            this.json = json;
        }

        public boolean isExpired(long nowMs) {
            return nowMs >= expiresAtMs;
        }
    }

    /** Convenience factory: file-backed store inside the given directory. */
    static CacheStore fileStore(File dir) {
        return new FileCacheStore(dir);
    }
}
