package com.komicore.cache;

import com.komicore.json.MiniJson;
import com.komicore.net.HttpUtil;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * File-backed CacheStore: one JSON record per cache key, filename = md5(key).
 *
 * Row-size defense is inherited from upstream CacheManager.MAX_DISK_CHARS
 * (Android CursorWindow 2MB limit): oversized payloads are NOT rejected here —
 * the decision belongs to CacheManager, which owns the policy.
 */
public class FileCacheStore implements CacheStore {

    private final File dir;

    public FileCacheStore(File dir) {
        if (!dir.exists()) {
            dir.mkdirs();
        }
        this.dir = dir;
    }

    @Override
    public void put(String key, long expiresAtMs, String json) {
        File f = fileFor(key);
        Map<String, Object> rec = new java.util.LinkedHashMap<String, Object>();
        rec.put("k", key);
        rec.put("x", expiresAtMs);
        rec.put("d", json);
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(f);
            fos.write(MiniJson.write(rec).getBytes("UTF-8"));
        } catch (IOException ignored) {
            // cache must never crash the app
        } finally {
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    @Override
    public Record get(String key) {
        File f = fileFor(key);
        if (!f.exists()) {
            return null;
        }
        FileInputStream fis = null;
        try {
            fis = new FileInputStream(f);
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = fis.read(buf)) > 0) {
                bo.write(buf, 0, n);
            }
            String raw = new String(bo.toByteArray(), "UTF-8");
            @SuppressWarnings("unchecked")
            Map<String, Object> rec = (Map<String, Object>) MiniJson.parse(raw);
            String k = MiniJson.str(rec, "k");
            Long x = MiniJson.lng(rec, "x");
            String d = MiniJson.str(rec, "d");
            if (k == null || x == null || d == null) {
                f.delete(); // corrupted row → drop (upstream readRow defense)
                return null;
            }
            return new Record(k, x, d);
        } catch (Exception e) {
            try {
                f.delete();
            } catch (Exception ignored) {
            }
            return null;
        } finally {
            if (fis != null) {
                try {
                    fis.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    @Override
    public void delete(String key) {
        fileFor(key).delete();
    }

    @Override
    public void clear() {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File f : files) {
            if (f.getName().endsWith(".cache.json")) {
                f.delete();
            }
        }
    }

    @Override
    public int deleteExpired(long nowMs) {
        int removed = 0;
        File[] files = dir.listFiles();
        if (files == null) {
            return 0;
        }
        for (File f : files) {
            if (!f.getName().endsWith(".cache.json")) {
                continue;
            }
            Record r = null;
            try {
                String name = f.getName();
                String key = name.substring(0, name.length() - ".cache.json".length());
                r = get(key);
            } catch (Exception ignored) {
            }
            if (r != null && r.isExpired(nowMs)) {
                f.delete();
                removed++;
            }
        }
        return removed;
    }

    private File fileFor(String key) {
        String name = md5Hex(key) + ".cache.json";
        return new File(dir, name);
    }

    public static String md5Hex(String s) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
            byte[] d = md.digest(s.getBytes("UTF-8"));
            StringBuilder b = new StringBuilder();
            for (byte x : d) {
                b.append(String.format("%02x", x & 0xff));
            }
            return b.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        } catch (java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
