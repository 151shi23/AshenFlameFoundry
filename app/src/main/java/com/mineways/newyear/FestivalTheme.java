package com.mineways.newyear;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 2027 新年主题：12-31 起把整套界面换成 2027 版（强调色 / 流光色 / 首页落雪 / 底图色温），
 * 01-08 自动换回。
 *
 * <p><b>为什么主题不各页面单独改</b>：整套视觉只有三个出口 —— 强调色从
 * {@link com.mineways.ui.MwTokens#spec(Context)} 出（Compose 侧）与
 * {@link com.mineways.ui.MwViews#style(Context)} 出（原生 View 侧），流光色从
 * {@link com.mineways.ui.MwFlow} 出。这三处一改，二十多个工具页、首页、报告页、
 * 所有弹层一起跟随。
 *
 * <p><b>为什么状态放静态字段</b>：绘制路径（View 的 draw、Compose 的 Canvas）每帧都可能读，
 * 读盘不能进热路径。云控只在 {@link #refresh(Context)} 里解析一次，结果写进静态字段。
 *
 * <p><b>云控键</b>（全部可带 {@code if=} 条件，按机型/系统版本分别下发）：
 * <pre>
 * FLAG key=newyear_theme to=auto            # auto 按日期 / 1 强制开 / 0 全关
 * FLAG key=newyear_icon  to=auto            # 桌面图标同一套语义（见 IconSwitch）
 * FLAG key=newyear_fest_from to=12-31       # 节日窗口起（MM-DD，可跨年）
 * FLAG key=newyear_fest_to   to=01-07       # 节日窗口止（MM-DD）
 * FLAG key=newyear_theme_accent to=#2F6BFF  # 强调色
 * FLAG key=newyear_theme_flow   to=#2F6BFF  # 流光色（不填跟随强调色）
 * FLAG key=newyear_theme_snow   to=90       # 远景落雪粒数 0~120，0 = 关（近景按 1/4 取）
 * FLAG key=newyear_theme_wash   to=7        # 首页底图蓝压百分比 0~30
 * </pre>
 * 任何一条写坏（颜色不是 6 位十六进制、日期不是 MM-DD、数字超范围）都回落到出厂值，
 * 不会因为一条手误的配置把界面搞坏。
 */
public final class FestivalTheme {

    /** 常规主题的强调色 = 白（光本身的颜色）。 */
    public static final int ACCENT_DEFAULT = 0xFFFFFFFF;
    /** 2027 主题的强调色：取自新年图标上那块蓝（原图 #0050F8，提亮到 #2F6BFF 保证黑底可读）。 */
    public static final int ACCENT_NEWYEAR = 0xFF2F6BFF;
    /** 2027 主题的流光色出厂值（与强调色同源）。 */
    public static final int FLOW_NEWYEAR = 0xFF2F6BFF;

    /** 出厂窗口：12-31 ~ 01-07。 */
    private static final int DEF_FROM_M = 12, DEF_FROM_D = 31;
    private static final int DEF_TO_M = 1, DEF_TO_D = 7;
    /** 出厂落雪粒数与底图蓝压。 */
    public static final int DEF_SNOW = 90;
    public static final int DEF_WASH = 7;

    private static final String PREF = "icon_switch";
    private static final String K_THEME = "theme_variant";
    /** 调试强制态的截止时间（毫秒）。跨进程保留 30 分钟，过期自动失效。 */
    private static final String K_FORCE_UNTIL = "debug_force_until";
    private static final long FORCE_TTL_MS = 30L * 60L * 1000L;

    // ---------------------------------------------------------------- 生效值（绘制热路径读这些）

    private static volatile boolean sOn = defaultInWindow();
    private static volatile int sAccent = ACCENT_NEWYEAR;
    private static volatile int sFlow = FLOW_NEWYEAR;
    private static volatile int sSnow = DEF_SNOW;
    private static volatile int sWash = DEF_WASH;
    /** 云控总闸：true = 关（newyear_theme=0），此时即使日期到了也不换。 */
    private static volatile boolean sCloudOff = false;

    /**
     * 调试强制标记：一旦手动切过，本次进程内不再按日期/云控纠正。
     *
     * <p>不这样的话，调试触发刚切完，任何一次 onResume（比如点开报告页再返回）
     * 都会把主题按日期改回去，等于没法测。进程重启后标记归零。
     */
    private static volatile boolean sForced = false;

    private FestivalTheme() {
    }

    // ---------------------------------------------------------------- 日期

    /** 出厂窗口判定（没读云控时用，保证类一加载就有正确状态）。 */
    private static boolean defaultInWindow() {
        try {
            java.util.Calendar c = java.util.Calendar.getInstance();
            int m = c.get(java.util.Calendar.MONTH) + 1;
            int d = c.get(java.util.Calendar.DAY_OF_MONTH);
            return inRange(m, d, DEF_FROM_M, DEF_FROM_D, DEF_TO_M, DEF_TO_D);
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 是否在节日窗口内。窗口来自云控 {@code newyear_fest_from/to}，缺省 12-31 ~ 01-07。
     * 支持跨年（from > to 时按「今天 >= from 或 今天 <= to」判）。
     */
    public static boolean inWindow() {
        return inWindow(null);
    }

    public static boolean inWindow(Context c) {
        try {
            java.util.Calendar cal = java.util.Calendar.getInstance();
            int m = cal.get(java.util.Calendar.MONTH) + 1;
            int d = cal.get(java.util.Calendar.DAY_OF_MONTH);
            if (c == null) {
                return inRange(m, d, DEF_FROM_M, DEF_FROM_D, DEF_TO_M, DEF_TO_D);
            }
            int[] from = parseMd(str(c, "newyear_fest_from", ""), DEF_FROM_M, DEF_FROM_D);
            int[] to = parseMd(str(c, "newyear_fest_to", ""), DEF_TO_M, DEF_TO_D);
            return inRange(m, d, from[0], from[1], to[0], to[1]);
        } catch (Throwable t) {
            return defaultInWindow();
        }
    }

    /** 窗口起点 {月, 日}，读云控 {@code newyear_fest_from}，缺省 12-31。 */
    public static int[] windowFrom(Context c) {
        return parseMd(str(c, "newyear_fest_from", ""), DEF_FROM_M, DEF_FROM_D);
    }

    /** 窗口终点 {月, 日}，读云控 {@code newyear_fest_to}，缺省 01-07。 */
    public static int[] windowTo(Context c) {
        return parseMd(str(c, "newyear_fest_to", ""), DEF_TO_M, DEF_TO_D);
    }

    /** from <= to 时是同一年内的区间；from > to 时是跨年区间。 */
    private static boolean inRange(int m, int d, int fm, int fd, int tm, int td) {
        int today = m * 100 + d;
        int from = fm * 100 + fd;
        int to = tm * 100 + td;
        if (from <= to) {
            return today >= from && today <= to;
        }
        return today >= from || today <= to;
    }

    // ---------------------------------------------------------------- 状态（绘制热路径）

    /** 当前是不是 2027 主题。不读盘、不读云控，每帧调也安全。 */
    public static boolean active() {
        return sOn;
    }

    /** 当前强调色（ARGB）。主题没开时一律回白 —— 别让关掉的主题还染着蓝。 */
    public static int accent() {
        return sOn ? sAccent : ACCENT_DEFAULT;
    }

    /**
     * 当前强调渐变的第二色（主题 accent2）。
     *
     * <p>2026-11-27 补：主题页新增了「强调二色 / 渐变角度」之后，
     * 节日窗口里 accent 被新年蓝接管、accent2 却还留在用户配的白色，
     * 主按钮就变成「蓝 → 白」这种不属于任何一套配色的渐变。
     * 这里给出与强调色同源的第二色：把新年蓝朝白提亮 35%，
     * 既保留节日色系，又让渐变有层次。非节日一律回白（出厂）。
     */
    public static int accent2() {
        if (!sOn) return ACCENT_DEFAULT;
        final int r = (int) (((sAccent >> 16) & 0xFF) * 0.65f + 255 * 0.35f);
        final int g = (int) (((sAccent >> 8) & 0xFF) * 0.65f + 255 * 0.35f);
        final int b = (int) ((sAccent & 0xFF) * 0.65f + 255 * 0.35f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** 当前流光色（RGB，不带 alpha）。主题没开时回白。 */
    public static int flowTint() {
        return sOn ? (sFlow & 0xFFFFFF) : 0xFFFFFF;
    }

    /** 落雪粒数（0 = 关）。 */
    public static int snowCount() {
        return sSnow;
    }

    /** 首页底图蓝压百分比（0~30）。 */
    public static int washPercent() {
        return sWash;
    }

    /** 云控是否把主题关了（状态面板/调试提示用）。 */
    public static boolean cloudOff() {
        return sCloudOff;
    }

    // ---------------------------------------------------------------- 刷新

    /**
     * 强制态是否仍然有效。有效 = 本进程手动切过、且 30 分钟 TTL 还没到。
     *
     * <p><b>为什么必须判 TTL 而不是只看 {@link #sForced}</b>：之前 [refresh] 第一行就是
     * {@code if (sForced) return false}，于是「调试切过一次」等于「本进程永久锁死」——
     * 30 分钟过去、哪怕已经跨进了新年窗口，主题也再不会按日期生效，只有杀进程才恢复。
     * 真机上表现就是「测试完切回来，过几天到日子了但新年主题不出现」。
     *
     * <p>过期时顺手把 {@link #sForced} 清掉，后续 {@link #refresh} 就能正常按日期/云控重算。
     */
    private static boolean forcedStillValid(Context c) {
        if (!sForced) {
            return false;
        }
        if (c == null) {
            // 没有 Context 读不到 TTL，保守认为仍有效（调用方本来也要 Context 才能做正事）
            return true;
        }
        try {
            long until = c.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                    .getLong(K_FORCE_UNTIL, 0L);
            if (until > System.currentTimeMillis()) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        sForced = false;
        return false;
    }

    /**
     * 重新解析云控 + 日期，写进静态字段。只在生命周期点（进 App / 回前台）调，不进绘制路径。
     *
     * @return 主题开/关状态是否发生了变化（调用方据此决定要不要通知界面重组）
     *
     * <p>幂等；调试强制期间直接返回 false，不覆盖手动切的状态。
     */
    public static boolean refresh(Context c) {
        if (forcedStillValid(c)) return false;
        if (c == null) {
            boolean was0 = sOn;
            sOn = defaultInWindow();
            return was0 != sOn;
        }
        boolean was = sOn;
        try {
            SharedPreferences sp = c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
            // 调试强制态跨进程保留 30 分钟。
            // 起因：手动触发后如果 Activity 被系统重建（切桌面图标 alias 就可能触发），
            // 静态的 sForced 会丢，主题直接回退、祝福也弹不出来。
            long until = sp.getLong(K_FORCE_UNTIL, 0L);
            if (until > System.currentTimeMillis()) {
                sForced = true;
                sOn = true;
                return false;
            }
            if (until != 0L) {
                sp.edit().remove(K_FORCE_UNTIL).apply();
            }

            // 颜色先解析：即使主题关着，下次打开也不用重算
            int accentDef = ACCENT_NEWYEAR;
            int accent = parseHex(str(c, "newyear_theme_accent", ""), accentDef);
            int flow = parseHex(str(c, "newyear_theme_flow", ""), accent);
            sAccent = accent;
            sFlow = flow;
            sSnow = num(c, "newyear_theme_snow", DEF_SNOW, 0, 120);
            sWash = num(c, "newyear_theme_wash", DEF_WASH, 0, 30);

            // 总闸：auto / 1 / 0
            String gate = str(c, "newyear_theme", "");
            boolean off = "0".equals(gate) || "off".equalsIgnoreCase(gate)
                    || "no".equalsIgnoreCase(gate) || "false".equalsIgnoreCase(gate);
            boolean forceOn = "1".equals(gate) || "on".equalsIgnoreCase(gate)
                    || "yes".equalsIgnoreCase(gate) || "true".equalsIgnoreCase(gate);
            sCloudOff = off;
            sOn = !off && (forceOn || inWindow(c));

            if (sp.getInt(K_THEME, -1) != (sOn ? 1 : 0)) {
                sp.edit().putInt(K_THEME, sOn ? 1 : 0).apply();
            }
        } catch (Throwable t) {
            sOn = defaultInWindow();
        }
        return was != sOn;
    }

    /** 兼容旧调用名。 */
    public static void apply(Context c) {
        refresh(c);
    }

    /** 读 pref 里的记录，给调试提示用。 */
    public static boolean isNewYear(Context c) {
        return sOn;
    }

    // ---------------------------------------------------------------- 调试

    /** 调试：强制换成 2027 主题。30 分钟内跨进程有效，过期按云控/日期还原。 */
    public static void forceNewYear(Context c) {
        sForced = true;
        sOn = true;
        if (sSnow <= 0) sSnow = DEF_SNOW;
        if (sAccent == ACCENT_DEFAULT) sAccent = ACCENT_NEWYEAR;
        if (sFlow == 0xFFFFFF) sFlow = FLOW_NEWYEAR;
        writePref(c, 1, System.currentTimeMillis() + FORCE_TTL_MS);
    }

    /**
     * 调试：强制还原常规主题。
     *
     * <p>TTL 与 {@link #forceNewYear} 对齐，不再写 0。写 0 的后果是 Activity 一重建，
     * pref 里查不到有效截止时间，[refresh] 立刻按日期把主题推回新年态 ——
     * 「还原了，但一进页面又变回来」。
     */
    public static void forceDefault(Context c) {
        sForced = true;
        sOn = false;
        writePref(c, 0, System.currentTimeMillis() + FORCE_TTL_MS);
    }

    /** 当前是不是「调试强制开」——onResume 用它决定要不要补弹祝福。 */
    public static boolean isDebugForced(Context c) {
        if (forcedStillValid(c)) {
            return sOn;
        }
        if (c == null) {
            return false;
        }
        try {
            return c.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                    .getLong(K_FORCE_UNTIL, 0L) > System.currentTimeMillis();
        } catch (Throwable t) {
            return false;
        }
    }

    private static void writePref(Context c, int v, long forceUntil) {
        if (c == null) return;
        try {
            c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                    .putInt(K_THEME, v)
                    .putLong(K_FORCE_UNTIL, forceUntil)
                    .apply();
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- 解析

    /** `#RRGGBB` / `RRGGBB`。坏值回默认，不抛。 */
    private static int parseHex(String raw, int def) {
        if (raw == null) return def;
        String s = raw.trim();
        if (s.startsWith("#")) s = s.substring(1);
        if (s.length() != 6) return def;
        try {
            return 0xFF000000 | (int) Long.parseLong(s, 16);
        } catch (Throwable t) {
            return def;
        }
    }

    /** `MM-DD`（也认 `MM/DD`、`M-D`）。坏值回默认。 */
    private static int[] parseMd(String raw, int dm, int dd) {
        int[] def = new int[]{dm, dd};
        if (raw == null) return def;
        String s = raw.trim().replace('/', '-').replace('.', '-').replace('：', '-');
        if (s.isEmpty()) return def;
        String[] p = s.split("-");
        if (p.length != 2) return def;
        try {
            int m = Integer.parseInt(p[0].trim());
            int d = Integer.parseInt(p[1].trim());
            if (m < 1 || m > 12 || d < 1 || d > 31) return def;
            return new int[]{m, d};
        } catch (Throwable t) {
            return def;
        }
    }

    private static String str(Context c, String key, String def) {
        try {
            return com.mineways.cloud.CloudFlags.str(key, def);
        } catch (Throwable t) {
            return def;
        }
    }

    private static int num(Context c, String key, int def, int min, int max) {
        try {
            return com.mineways.cloud.CloudFlags.num(key, def, min, max);
        } catch (Throwable t) {
            return def;
        }
    }
}
