package com.mineways.plaza;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

/** 本地使用记录：只保存资源 id，不上传，用于「猜你喜欢」。 */
public final class PlazaUsage {

    private static final String PREF = "plaza_usage";
    private static final String KEY_RECENT = "recent_ids";
    private static final int MAX = 24;

    private PlazaUsage() {
    }

    /** 记录一次浏览 / 下载，最近的在最前。 */
    public static void touch(Context ctx, String id) {
        if (ctx == null || id == null || id.isEmpty()) return;
        SharedPreferences sp = ctx.getApplicationContext()
                .getSharedPreferences(PREF, Context.MODE_PRIVATE);
        List<String> ids = read(sp);
        ids.remove(id);
        ids.add(0, id);
        while (ids.size() > MAX) ids.remove(ids.size() - 1);
        sp.edit().putString(KEY_RECENT, toJson(ids)).apply();
    }

    public static List<String> recent(Context ctx) {
        if (ctx == null) return new ArrayList<>();
        return read(ctx.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE));
    }

    private static List<String> read(SharedPreferences sp) {
        List<String> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp.getString(KEY_RECENT, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                String s = arr.optString(i, "");
                if (!s.isEmpty() && !out.contains(s)) out.add(s);
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    private static String toJson(List<String> ids) {
        JSONArray arr = new JSONArray();
        for (String id : ids) arr.put(id);
        return arr.toString();
    }
}
