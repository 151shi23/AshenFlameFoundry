package com.mineways.newyear;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import java.util.Calendar;

/**
 * 桌面图标切换：常规图标 ↔ 2027 新年图标。
 *
 * <p>清单里 {@code .IconDefault} 与 {@code .IconNewYear} 两个 activity-alias 都指向
 * {@link com.mineways.UpdateGateActivity}，各自带一套 {@code MAIN/LAUNCHER}，
 * 运行时用 {@link PackageManager#setComponentEnabledSetting} 二选一，
 * 所以同一时刻桌面上只有一个图标。
 *
 * <p>切换窗口：<b>12-31 00:00 ~ 01-07 23:59</b>（与新年祝福的弹窗窗口对齐）。
 * 窗口内启用新年图标、关掉常规图标；窗口外反过来。
 *
 * <p>触发时机三处：① {@code UpdateGateActivity.onCreate}（App 入口，最先执行）；
 * ② {@code MainActivity.onResume}；③ 12-31 00:00 的精确闹钟（不打开 App 也会换）。
 * 三者都只是调用 {@link #apply(Context)}，内部按 pref 去重，重复调用零开销。
 */
public final class IconSwitch {

    /** 常规图标别名（清单里默认 enabled）。 */
    public static final String ALIAS_DEFAULT = "com.mineways.IconDefault";
    /** 新年图标别名（清单里默认 disabled）。 */
    public static final String ALIAS_NEWYEAR = "com.mineways.IconNewYear";

    /** 换图标闹钟的动作，由 {@link NewYearReceiver} 接收。 */
    public static final String ACTION_ICON = "com.mineways.action.ICON_ROLL";
    /** 闹钟 requestCode，和祝福的 9132 错开。 */
    public static final int ALARM_REQ = 9134;

    private static final String PREF = "icon_switch";
    /** 当前生效的图标：0 常规 / 1 新年。-1 表示还没写过。 */
    private static final String K_VARIANT = "variant";
    /** 上次执行切换时的 versionCode。升级后强制重放一次，好让启动器重新读组件。 */
    private static final String K_VER = "applied_ver";
    /** 调试强制换图标截止时间：跨进程保留，重启后 apply 不再按日期把图标拨回去。 */
    private static final String K_DEBUG_UNTIL = "debug_until";
    private static final long DEBUG_TTL_MS = 30L * 60L * 1000L;

    private IconSwitch() {
    }

    // ------------------------------------------------------------------ 判定

    /** 现在是否在新年图标窗口内（窗口来自云控 {@code newyear_fest_from/to}）。 */
    public static boolean inWindow() {
        return FestivalTheme.inWindow();
    }

    /**
     * 云控总闸 {@code newyear_icon}：{@code auto}（默认，按日期）/ {@code 1} 强制开 / {@code 0} 全关。
     * 关掉之后即使日期到了也不会换图标 —— 万一某年图标资源出问题，云端一句话就能压住，不用发版。
     */
    private static boolean cloudWantsNewYear(Context c) {
        try {
            String gate = com.mineways.cloud.CloudFlags.str("newyear_icon", "");
            String g = gate == null ? "" : gate.trim().toLowerCase(java.util.Locale.ROOT);
            if ("0".equals(g) || "off".equals(g) || "no".equals(g) || "false".equals(g)) {
                return false;
            }
            if ("1".equals(g) || "on".equals(g) || "yes".equals(g) || "true".equals(g)) {
                return true;
            }
            return FestivalTheme.inWindow(c);
        } catch (Throwable t) {
            return FestivalTheme.inWindow(c);
        }
    }

    // ------------------------------------------------------------------ 执行

    /** 调试强制标记：手动切过之后，本次进程内不再按日期纠正（重启后恢复自动）。 */
    private static volatile boolean sForced = false;

    /**
     * 强制态是否仍然有效（与 {@link FestivalTheme} 同一套 TTL 语义）。
     *
     * <p>之前这里只判 {@code if (sForced) return themeChanged}，于是「调试切过一次图标」
     * 等于「本进程永久锁死」：30 分钟 TTL 早过了，新年窗口也到了，但只要进程还活着，
     * {@link #apply} 就一直早退，图标永远不会自己换。真机上表现是
     * 「测过之后到日子了图标不变，重启 App 才正常」。
     */
    private static boolean forcedStillValid(Context c) {
        if (!sForced) {
            return false;
        }
        try {
            long until = c.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                    .getLong(K_DEBUG_UNTIL, 0L);
            if (until > System.currentTimeMillis()) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        sForced = false;
        return false;
    }

    /**
     * 按云控 {@code newyear_icon} + 日期把桌面图标切到位。幂等：状态没变就直接返回，
     * 不会反复惊动启动器。
     *
     * @return 主题的开/关状态是否变了（调用方据此决定要不要通知界面重组）
     *
     * <p>先启用目标、再禁用另一个——顺序反了会有一瞬间桌面上一个图标都没有，
     * 部分国产启动器会因此把图标挪到最后一屏。
     */
    public static boolean apply(Context c) {
        if (c == null) return false;
        // 图标与主题共用同一段日期与云控刷新，一起切，避免「图标换了主题没换」的半截状态
        boolean themeChanged = false;
        try {
            themeChanged = FestivalTheme.refresh(c);
        } catch (Throwable ignored) {
        }
        /*
         * 节日快照在这里落一次，不依赖 Compose 侧的 MwTokens.spec() 被调用。
         * 冷启动直接进原生页（通知 / 桌面快捷方式 / 分享进来）时 spec() 可能一次都不执行，
         * 快照就永远存不下来，节后手上没有可回滚的「用户原主题」。
         */
        try {
            com.mineways.ui.skin.MwSkin.onFestival(c, FestivalTheme.active());
        } catch (Throwable ignored) {
        }
        if (forcedStillValid(c)) return themeChanged;
        try {
            SharedPreferences sp = c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
            // 调试强制换的新年图标：30 分钟内跨进程有效。
            // 之前只认进程内 sForced，切图标重启后 sForced 没了，apply 立刻按日期把图标
            // 又拨回常规 —— 用户看到的就是「重启后图标/主题又变了」。
            boolean debugNew = sp.getLong(K_DEBUG_UNTIL, 0L) > System.currentTimeMillis();
            boolean wantNew = debugNew || cloudWantsNewYear(c);
            int want = wantNew ? 1 : 0;
            int cur = sp.getInt(K_VARIANT, -1);
            int ver = sp.getInt(K_VER, -1);
            int nowVer = versionCode(c);
            if (cur == want && ver == nowVer) return themeChanged;

            PackageManager pm = c.getPackageManager();
            ComponentName def = new ComponentName(c.getPackageName(), ALIAS_DEFAULT);
            ComponentName ny = new ComponentName(c.getPackageName(), ALIAS_NEWYEAR);

            ComponentName on = wantNew ? ny : def;
            ComponentName off = wantNew ? def : ny;
            pm.setComponentEnabledSetting(on,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP);
            pm.setComponentEnabledSetting(off,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP);

            sp.edit().putInt(K_VARIANT, want).putInt(K_VER, nowVer).apply();
        } catch (Throwable ignored) {
        }
        return themeChanged;
    }

    /**
     * 调试用：不管日期，立刻换成新年图标。下次 {@link #apply(Context)} 会按日期自动还原，
     * 所以不会把用户永久卡在 2027 图标上。
     */
    public static void forceNewYear(Context c) {
        if (c == null) return;
        sForced = true;
        try {
            PackageManager pm = c.getPackageManager();
            ComponentName def = new ComponentName(c.getPackageName(), ALIAS_DEFAULT);
            ComponentName ny = new ComponentName(c.getPackageName(), ALIAS_NEWYEAR);
            pm.setComponentEnabledSetting(ny,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP);
            pm.setComponentEnabledSetting(def,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP);
            c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                    .putInt(K_VARIANT, 1)
                    .putLong(K_DEBUG_UNTIL, System.currentTimeMillis() + DEBUG_TTL_MS)
                    .apply();
        } catch (Throwable ignored) {
        }
    }

    /** 调试用：立刻还原成常规图标。 */
    public static void forceDefault(Context c) {
        if (c == null) return;
        sForced = true;
        try {
            PackageManager pm = c.getPackageManager();
            ComponentName def = new ComponentName(c.getPackageName(), ALIAS_DEFAULT);
            ComponentName ny = new ComponentName(c.getPackageName(), ALIAS_NEWYEAR);
            pm.setComponentEnabledSetting(def,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP);
            pm.setComponentEnabledSetting(ny,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP);
            c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                    .putInt(K_VARIANT, 0)
                    .putLong(K_DEBUG_UNTIL, System.currentTimeMillis() + DEBUG_TTL_MS)
                    .apply();
        } catch (Throwable ignored) {
        }
    }

    /** 当前桌面图标是不是新年版。给调试提示用，读不到就当常规。 */
    public static boolean isNewYearIcon(Context c) {
        try {
            return c.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt(K_VARIANT, 0) == 1;
        } catch (Throwable t) {
            return false;
        }
    }

    // ------------------------------------------------------------------ 闹钟

    /**
     * 把下一个「该换图标」的时刻设成闹钟。两个边界：窗口起点 00:00 换成新版，
     * 窗口终点次日 00:00 换回常规——只设一个的话，用户整年不开 App 就会一直挂着 2027 图标。
     *
     * <p>边界日期来自云控 {@code newyear_fest_from/to}，改窗口不用发版。
     * 精度同新年祝福：有精确闹钟权限就精确，没有就 {@code setAndAllowWhileIdle}。
     */
    public static void ensureAlarm(Context c) {
        if (c == null) return;
        try {
            if (iconGateOff(c)) return;
            Calendar at = nextBoundary(c);
            if (at == null) return;
            android.content.Intent i = new android.content.Intent(c, NewYearReceiver.class)
                    .setAction(ACTION_ICON);
            int flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) {
                flags |= android.app.PendingIntent.FLAG_IMMUTABLE;
            }
            android.app.PendingIntent pi =
                    android.app.PendingIntent.getBroadcast(c, ALARM_REQ, i, flags);
            android.app.AlarmManager am =
                    (android.app.AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            long ms = at.getTimeInMillis();
            boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
            if (exact) {
                am.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, ms, pi);
            } else {
                am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, ms, pi);
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * 今年和明年各两个边界里，取最近的、还没过的那个。
     * 边界 = 窗口起点当天 00:00（换新版）与窗口终点次日 00:00（换回常规），日期读云控。
     */
    private static Calendar nextBoundary(Context c) {
        int[] from = FestivalTheme.windowFrom(c);
        int[] to = FestivalTheme.windowTo(c);
        int[] sFrom = FestivalTheme.springFrom(c);
        int[] sTo = FestivalTheme.springTo(c);
        Calendar now = Calendar.getInstance();
        long nowMs = now.getTimeInMillis();
        Calendar best = null;
        for (int dy = 0; dy <= 1; dy++) {
            int y = now.get(Calendar.YEAR) + dy;
            // 元旦段起止 + 春节段起止：四个边界都排进闹钟，漏一个就会卡在半套主题里
            Calendar on = atMidnight(y, from[0], from[1], 0);
            Calendar off = atMidnight(y, to[0], to[1], 1);
            Calendar sOn = atMidnight(y, sFrom[0], sFrom[1], 0);
            Calendar sOff = atMidnight(y, sTo[0], sTo[1], 1);
            for (Calendar cand : new Calendar[]{on, off, sOn, sOff}) {
                if (cand == null) continue;
                long ms = cand.getTimeInMillis();
                if (ms > nowMs && (best == null || ms < best.getTimeInMillis())) {
                    best = cand;
                }
            }
        }
        return best;
    }

    /** 构造某年某月某日 00:00，再加 plusDays 天。日期非法（如 02-30）返回 null。 */
    private static Calendar atMidnight(int year, int month, int day, int plusDays) {
        try {
            Calendar cal = Calendar.getInstance();
            cal.setLenient(false);
            cal.set(year, month - 1, day, 0, 0, 0);
            cal.set(Calendar.MILLISECOND, 0);
            cal.getTimeInMillis();   // 触发严格校验，非法日期在这里抛
            if (plusDays != 0) {
                cal.setLenient(true);
                cal.add(Calendar.DAY_OF_MONTH, plusDays);
            }
            return cal;
        } catch (Throwable t) {
            return null;
        }
    }

    /** 云控是否明确关掉了图标切换（{@code newyear_icon=0}）。 */
    private static boolean iconGateOff(Context c) {
        try {
            String gate = com.mineways.cloud.CloudFlags.str("newyear_icon", "");
            String g = gate == null ? "" : gate.trim().toLowerCase(java.util.Locale.ROOT);
            return "0".equals(g) || "off".equals(g) || "no".equals(g) || "false".equals(g);
        } catch (Throwable t) {
            return false;
        }
    }

    // ------------------------------------------------------------------ 工具

    private static int versionCode(Context c) {
        try {
            return c.getPackageManager()
                    .getPackageInfo(c.getPackageName(), 0).versionCode;
        } catch (Throwable t) {
            return 0;
        }
    }
}
