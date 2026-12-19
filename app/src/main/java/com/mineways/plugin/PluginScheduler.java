package com.mineways.plugin;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 插件定时任务：最小间隔 15 分钟，由 AlarmManager 触发 {@link PluginScheduleReceiver}，
 * 到点在后台调用插件原生入口 {@code invoke(method, args)}。
 *
 * <p>调度表存在 {@code aff_plugins} 的 {@code schedules} 键里；重启后由
 * {@link PluginScheduleReceiver} 的 BOOT_COMPLETED 重新排程。
 */
public final class PluginScheduler {

    private static final String PREFS = "aff_plugins";
    private static final String K_SCHED = "schedules";
    public static final int MIN_INTERVAL_MIN = 15;
    public static final String ACTION_RUN = "com.mineways.plugin.SCHEDULE_RUN";
    public static final String EXTRA_SCHED_ID = "schedule_id";

    private PluginScheduler() {
    }

    private static JSONArray read(SharedPreferences sp) {
        try {
            return new JSONArray(sp.getString(K_SCHED, "[]"));
        } catch (Throwable t) {
            return new JSONArray();
        }
    }

    private static PendingIntent pending(Context c, String id) {
        Intent i = new Intent(c, PluginScheduleReceiver.class);
        i.setAction(ACTION_RUN);
        i.putExtra(EXTRA_SCHED_ID, id);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c.getApplicationContext(), id.hashCode(), i, flags);
    }

    private static void arm(Context c, String id, int intervalMin) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            int m = Math.max(MIN_INTERVAL_MIN, intervalMin);
            long at = System.currentTimeMillis() + m * 60_000L;
            PendingIntent pi = pending(c, id);
            if (Build.VERSION.SDK_INT >= 23) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else {
                am.set(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void cancelArm(Context c, String id) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.cancel(pending(c, id));
        } catch (Throwable ignored) {
        }
    }

    /** 注册一个定时任务，返回任务 id（空串表示失败）。 */
    public static synchronized String schedule(Context c, String pluginId, String method, String args, int intervalMin) {
        try {
            Context app = c.getApplicationContext();
            SharedPreferences sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray a = read(sp);
            int m = Math.max(MIN_INTERVAL_MIN, intervalMin);
            String id = "s" + Long.toString(System.currentTimeMillis(), 36) + "_" + a.length();
            JSONObject o = new JSONObject();
            o.put("id", id);
            o.put("pluginId", pluginId == null ? "" : pluginId);
            o.put("method", method == null ? "" : method);
            o.put("args", args == null ? "" : args);
            o.put("intervalMin", m);
            a.put(o);
            sp.edit().putString(K_SCHED, a.toString()).apply();
            arm(app, id, m);
            return id;
        } catch (Throwable t) {
            return "";
        }
    }

    public static synchronized boolean unschedule(Context c, String id) {
        try {
            Context app = c.getApplicationContext();
            SharedPreferences sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray a = read(sp);
            JSONArray keep = new JSONArray();
            boolean removed = false;
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                if (id != null && id.equals(o.optString("id"))) {
                    removed = true;
                    cancelArm(app, id);
                } else {
                    keep.put(o);
                }
            }
            sp.edit().putString(K_SCHED, keep.toString()).apply();
            return removed;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 卸载插件时清掉它的全部定时任务。 */
    public static synchronized void forgetPlugin(Context c, String pluginId) {
        try {
            Context app = c.getApplicationContext();
            SharedPreferences sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray a = read(sp);
            JSONArray keep = new JSONArray();
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                if (pluginId != null && pluginId.equals(o.optString("pluginId"))) {
                    cancelArm(app, o.optString("id"));
                } else {
                    keep.put(o);
                }
            }
            sp.edit().putString(K_SCHED, keep.toString()).apply();
        } catch (Throwable ignored) {
        }
    }

    /** 开机后按原间隔重新排程（已过期的从头算一个完整间隔）。 */
    public static synchronized void rescheduleAll(Context c) {
        try {
            Context app = c.getApplicationContext();
            SharedPreferences sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray a = read(sp);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                arm(app, o.optString("id"), o.optInt("intervalMin", MIN_INTERVAL_MIN));
            }
        } catch (Throwable ignored) {
        }
    }

    /** 到点执行一次，并排下一次。 */
    public static void fire(Context c, String id) {
        try {
            Context app = c.getApplicationContext();
            SharedPreferences sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray a = read(sp);
            JSONObject hit = null;
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o != null && id != null && id.equals(o.optString("id"))) {
                    hit = o;
                    break;
                }
            }
            if (hit == null) return;
            String pluginId = hit.optString("pluginId", "");
            int interval = Math.max(MIN_INTERVAL_MIN, hit.optInt("intervalMin", MIN_INTERVAL_MIN));
            PluginManager mgr = PluginManager.get(app);
            PluginPackage p = mgr.find(pluginId);
            if (p == null || !mgr.enabled(p) || p.manifest == null
                    || p.manifest.nativeService == null || p.manifest.nativeService.isEmpty()) {
                // 插件已卸载/停用：移除该调度
                unschedule(app, id);
                return;
            }
            PluginNative.call(app, pluginId, hit.optString("method", ""), hit.optString("args", ""));
            arm(app, id, interval);
        } catch (Throwable ignored) {
        }
    }
}
