package com.mineways.plaza;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * 下载限次：同一设备、同一公网 IP 在窗口期内各自最多 N 次。
 * 计数只落在本机；IP 仅用于本机合并统计，不随任何请求上传。
 */
public final class PlazaQuota {

    private static final String PREFS = "plaza_download_quota";
    private static final String PREFS_PREVIEW = "plaza_preview_quota";
    private static final String K_LOG = "log";
    private static final String K_IP = "ip";
    private static final String K_IP_AT = "ip_at";
    private static final String K_DEVICE = "device";
    private static final long IP_TTL = 10 * 60 * 1000L;

    private PlazaQuota() {
    }

    /** 允许本次下载则记账，否则抛 IOException（文案直接展示给用户）。 */
    public static void acquire(Context ctx) throws IOException {
        acquire(ctx, PREFS, PlazaFlags.downloadLimit(),
                PlazaFlags.downloadWindowMinutes(), "下载");
    }

    /** 预览拉取限次：独立计数，避免频繁预览给 GitHub 造成压力。 */
    public static void acquirePreview(Context ctx) throws IOException {
        acquire(ctx, PREFS_PREVIEW, PlazaFlags.previewLimit(),
                PlazaFlags.previewWindowMinutes(), "预览");
    }

    private static void acquire(Context ctx, String prefs, int limit, int minutes,
                                String kind) throws IOException {
        if (limit <= 0) return;
        long window = minutes * 60000L;
        long now = System.currentTimeMillis();
        synchronized (PlazaQuota.class) {
            SharedPreferences sp = ctx.getSharedPreferences(prefs, Context.MODE_PRIVATE);
            String ip = currentIp(sp, now);
            if (count(sp, K_DEVICE, window, now) >= limit) throw blocked(limit, minutes, kind);
            if (ip != null && count(sp, "ip:" + ip, window, now) >= limit) {
                throw blocked(limit, minutes, kind);
            }
            record(sp, K_DEVICE, now, window);
            if (ip != null) record(sp, "ip:" + ip, now, window);
        }
    }

    private static IOException blocked(int limit, int minutes, String kind) {
        return new IOException(kind + "次数已达上限（每 " + minutes
                + " 分钟 " + limit + " 次），请稍后再试");
    }

    private static int count(SharedPreferences sp, String key, long window, long now) {
        JSONArray arr = log(sp).optJSONArray(key);
        if (arr == null) return 0;
        long floor = now - window;
        int n = 0;
        for (int i = 0; i < arr.length(); i++) {
            if (arr.optLong(i, 0L) > floor) n++;
        }
        return n;
    }

    private static void record(SharedPreferences sp, String key, long now, long window) {
        JSONObject all = log(sp);
        try {
            long floor = now - window;
            JSONArray keep = new JSONArray();
            JSONArray old = all.optJSONArray(key);
            if (old != null) {
                for (int i = 0; i < old.length(); i++) {
                    long t = old.optLong(i, 0L);
                    if (t > floor) keep.put(t);
                }
            }
            keep.put(now);
            all.put(key, keep);
            sp.edit().putString(K_LOG, all.toString()).apply();
        } catch (Throwable ignored) {
        }
    }

    private static JSONObject log(SharedPreferences sp) {
        try {
            return new JSONObject(sp.getString(K_LOG, "{}"));
        } catch (Throwable t) {
            return new JSONObject();
        }
    }

    /** 有缓存用缓存（10 分钟），否则联网查一次；失败返回 null 表示只按设备限次。 */
    private static String currentIp(SharedPreferences sp, long now) {
        String ip = sp.getString(K_IP, null);
        long at = sp.getLong(K_IP_AT, 0L);
        if (ip != null && !ip.isEmpty() && now - at < IP_TTL) return ip;
        String fetch = fetchIp();
        if (fetch != null) {
            sp.edit().putString(K_IP, fetch).putLong(K_IP_AT, now).apply();
            return fetch;
        }
        return ip;
    }

    private static String fetchIp() {
        String endpoint = PlazaFlags.ipUrl();
        if (endpoint == null || endpoint.trim().isEmpty()) return null;
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(endpoint).openConnection();
            c.setConnectTimeout(1500);
            c.setReadTimeout(1500);
            c.setInstanceFollowRedirects(true);
            if (c.getResponseCode() < 200 || c.getResponseCode() >= 300) return null;
            try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()))) {
                String line = r.readLine();
                if (line == null) return null;
                line = line.trim();
                return line.matches("[0-9a-fA-F:.]{3,45}") ? line : null;
            }
        } catch (Throwable t) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }
}
