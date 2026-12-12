package com.mineways.plaza;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

/** 本地收藏：只保存资源 id，不上传、不跨设备同步。 */
public final class PlazaFavorites {

    private static final String PREF = "plaza_favorites";
    private static final String KEY = "ids";
    private static final int MAX = 500;

    private PlazaFavorites() {
    }

    /** 返回切换后的收藏状态：true 表示已收藏。 */
    public static boolean toggle(Context ctx, String id) {
        if (ctx == null || id == null || id.isEmpty()) return false;
        List<String> ids = ids(ctx);
        boolean on;
        if (ids.remove(id)) {
            on = false;
        } else {
            ids.add(0, id);
            while (ids.size() > MAX) ids.remove(ids.size() - 1);
            on = true;
        }
        save(ctx, ids);
        return on;
    }

    public static boolean isFavorite(Context ctx, String id) {
        return id != null && !id.isEmpty() && ids(ctx).contains(id);
    }

    public static void remove(Context ctx, String id) {
        if (ctx == null || id == null) return;
        List<String> ids = ids(ctx);
        if (ids.remove(id)) save(ctx, ids);
    }

    public static int count(Context ctx) {
        return ids(ctx).size();
    }

    /** 最近收藏的在前。 */
    public static List<String> ids(Context ctx) {
        List<String> out = new ArrayList<>();
        if (ctx == null) return out;
        try {
            SharedPreferences sp = ctx.getApplicationContext()
                    .getSharedPreferences(PREF, Context.MODE_PRIVATE);
            JSONArray arr = new JSONArray(sp.getString(KEY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                String s = arr.optString(i, "");
                if (!s.isEmpty() && !out.contains(s)) out.add(s);
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    private static void save(Context ctx, List<String> ids) {
        try {
            JSONArray arr = new JSONArray();
            for (String id : ids) arr.put(id);
            ctx.getApplicationContext()
                    .getSharedPreferences(PREF, Context.MODE_PRIVATE)
                    .edit().putString(KEY, arr.toString()).apply();
        } catch (Throwable ignored) {
        }
    }
}
