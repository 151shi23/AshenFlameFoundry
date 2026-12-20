package com.mineways.newyear;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 2027 新春主题「朱砂 · 鎏金」：12-31 起把整套界面换成新年版（强调色 / 鎏金线 / 暖幕 / 落梅 / 底图色温），
 * 01-08 自动换回；春节段（默认 02-02 ~ 02-20）再开一轮，两段共用同一套视觉。
 *
 * <p><b>三色纪律</b>：底 90%（玄黑 #0C0A0B / 宣纸 #F6F1E7）、朱砂只做「面」（按钮 / 选中 / 印章）、
 * 鎏金只做「线」（1dp 描边 / 分隔 / 角饰）。不做大面积红金渐变、不做发光红、不做彩虹描边。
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
 * FLAG key=newyear_fest_from to=12-31       # 元旦段起（MM-DD，可跨年）
 * FLAG key=newyear_fest_to   to=01-07       # 元旦段止（MM-DD）
 * FLAG key=newyear_spring_from to=02-02     # 春节段起（MM-DD）
 * FLAG key=newyear_spring_to   to=02-20     # 春节段止（MM-DD）
 * FLAG key=newyear_theme_style to=crimson   # crimson 朱砂鎏金（默认）/ blue 回退旧版蓝
 * FLAG key=newyear_theme_accent to=#D63F35  # 朱砂（暗底）
 * FLAG key=newyear_theme_accent_light to=#B83A2E # 朱砂（浅底宣纸）
 * FLAG key=newyear_theme_gilt   to=#C8A265  # 鎏金（暗底）
 * FLAG key=newyear_theme_gilt_light to=#8A6A2F # 鎏金（浅底）
 * FLAG key=newyear_theme_flow   to=#D9A45B  # 流光色（不填跟随鎏金）
 * FLAG key=newyear_theme_petal  to=10        # 落梅 / 金屑粒数 0~24，0 = 关
 * FLAG key=newyear_theme_motif  to=1         # 窗花 / 回纹 / 墨梅 / 印章 开关 0 = 关
 * FLAG key=newyear_theme_wash   to=7         # 首页底图暖压百分比 0~30
 * </pre>
 * 任何一条写坏（颜色不是 6 位十六进制、日期不是 MM-DD、数字超范围）都回落到出厂值，
 * 不会因为一条手误的配置把界面搞坏。
 */
public final class FestivalTheme {

    /** 常规主题的强调色 = 白（光本身的颜色）。 */
    public static final int ACCENT_DEFAULT = 0xFFFFFFFF;

    // ---- 朱砂 · 鎏金（2027 出厂）----
    /** 玄黑底。 */
    public static final int BG_DARK = 0xFF0C0A0B;
    /** 宣纸底。 */
    public static final int BG_LIGHT = 0xFFF6F1E7;
    /** 朱砂（暗底强调色）：白字 4.5:1、黑底 4.6:1，两边都过 AA。 */
    public static final int ACCENT_NEWYEAR = 0xFFD63F35;
    /** 朱砂（宣纸上的强调色）：压深一档，白字 5.7:1、宣纸 5.1:1。 */
    public static final int ACCENT_NEWYEAR_LIGHT = 0xFFB83A2E;
    /** 鎏金（暗底）：只做细线 / 点缀，黑底 8.8:1。 */
    public static final int GILT_DARK = 0xFFC8A265;
    /** 鎏金（浅底）：压到纸面上仍可读（4.5:1）。 */
    public static final int GILT_LIGHT = 0xFF8A6A2F;
    /** 鎏金高光（年份数字 / 印章阴刻）。 */
    public static final int GILT_HI = 0xFFE9D2A0;
    /** 暖金流光（与朱砂同源，峰值比常规低）。 */
    public static final int FLOW_NEWYEAR = 0xFFD9A45B;

    // ---- 旧版 2027 蓝（style=blue 回退）----
    public static final int ACCENT_BLUE = 0xFF2F6BFF;
    public static final int FLOW_BLUE = 0xFF2F6BFF;

    // ---- 2027 春节专属「灯会 · 金梅」（style=spring，春节段默认）----
    // 与元旦「朱砂 · 鎏金」的分别：底更深偏朱漆、金更亮更黄、强调色偏朱橘、流光更暖；
    // 图形层换一整套母题（红灯笼 / 金梅 / 福字贴 / 鞭炮），见 MwNewYearMotif.kt 的 Spring* 系列。
    public static final int BG_SPRING_DARK = 0xFF120708;
    public static final int BG_SPRING_LIGHT = 0xFFFBF0E4;
    public static final int ACCENT_SPRING = 0xFFD8352A;
    public static final int ACCENT_SPRING_LIGHT = 0xFFB3261B;
    public static final int GILT_SPRING_DARK = 0xFFE9B84E;
    public static final int GILT_SPRING_LIGHT = 0xFF84601A;
    public static final int GILT_HI_SPRING = 0xFFFFE2A0;
    public static final int FLOW_SPRING = 0xFFF0C060;

    /** 出厂窗口：元旦段 12-31 ~ 01-07；春节段 02-02 ~ 02-20。 */
    private static final int DEF_FROM_M = 12, DEF_FROM_D = 31;
    private static final int DEF_TO_M = 1, DEF_TO_D = 7;
    private static final int DEF_SPRING_FROM_M = 2, DEF_SPRING_FROM_D = 2;
    private static final int DEF_SPRING_TO_M = 2, DEF_SPRING_TO_D = 20;

    /** 出厂落梅粒数与底图暖压。 */
    public static final int DEF_PETAL = 16;
    public static final int DEF_WASH = 7;
    /** 出厂节庆强度（0~100）：决定图形层的数量与幅度（100 = 标准，65 = 含蓄，130 = 热闹）。 */
    public static final int DEF_INTENSITY = 100;

    /** 朱砂态流光强度（相对常规）。金线不该像白色流光那样亮。 */
    public static final float FLOW_SCALE_CRIMSON = 0.55f;

    private static final String PREF = "icon_switch";
    private static final String K_THEME = "theme_variant";
    /** 调试强制态的截止时间（毫秒）。跨进程保留 30 分钟，过期自动失效。 */
    private static final String K_FORCE_UNTIL = "debug_force_until";
    private static final long FORCE_TTL_MS = 30L * 60L * 1000L;

    // ---------------------------------------------------------------- 生效值（绘制热路径读这些）

    private static volatile boolean sOn = defaultInWindow();
    private static volatile boolean sBlue = false;
    /** 当前风格：crimson（元旦 · 朱砂）/ spring（春节 · 灯会金梅）/ blue（旧版回退）。 */
    private static volatile String sStyle = "crimson";
    private static volatile boolean sSpring = false;
    private static volatile int sAccent = ACCENT_NEWYEAR;
    private static volatile int sAccentLight = ACCENT_NEWYEAR_LIGHT;
    private static volatile int sGilt = GILT_DARK;
    private static volatile int sGiltLight = GILT_LIGHT;
    private static volatile int sFlow = FLOW_NEWYEAR;
    private static volatile float sFlowScale = FLOW_SCALE_CRIMSON;
    private static volatile int sPetal = DEF_PETAL;
    private static volatile boolean sMotif = true;
    private static volatile int sWash = DEF_WASH;
    private static volatile int sIntensity = DEF_INTENSITY;
    /** 每帧/每组合读取的「节庆强度」临时覆盖（插件只读视图用，不改云控值）。 */
    private static volatile int sIntensityOverride = -1;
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
            if (inRange(m, d, DEF_FROM_M, DEF_FROM_D, DEF_TO_M, DEF_TO_D)) {
                return true;
            }
            return inRange(m, d, DEF_SPRING_FROM_M, DEF_SPRING_FROM_D,
                    DEF_SPRING_TO_M, DEF_SPRING_TO_D);
        } catch (Throwable t) {
            return false;
        }
    }

    /** 是否在节日窗口内（元旦段或春节段任一命中）。窗口来自云控，缺省见上。 */
    public static boolean inWindow() {
        return inWindow(null);
    }

    public static boolean inWindow(Context c) {
        if (c == null) {
            return defaultInWindow();
        }
        return inNewYear(c) || inSpring(c);
    }

    /** 元旦段（默认 12-31 ~ 01-07）。 */
    public static boolean inNewYear(Context c) {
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
            return false;
        }
    }

    /** 春节段（默认 02-02 ~ 02-20：除夕前两天到元宵）。 */
    public static boolean inSpring(Context c) {
        try {
            java.util.Calendar cal = java.util.Calendar.getInstance();
            int m = cal.get(java.util.Calendar.MONTH) + 1;
            int d = cal.get(java.util.Calendar.DAY_OF_MONTH);
            if (c == null) {
                return inRange(m, d, DEF_SPRING_FROM_M, DEF_SPRING_FROM_D,
                        DEF_SPRING_TO_M, DEF_SPRING_TO_D);
            }
            int[] from = springFrom(c);
            int[] to = springTo(c);
            return inRange(m, d, from[0], from[1], to[0], to[1]);
        } catch (Throwable t) {
            return false;
        }
    }

    /** 元旦段起点 {月, 日}，读云控 {@code newyear_fest_from}，缺省 12-31。 */
    public static int[] windowFrom(Context c) {
        return parseMd(str(c, "newyear_fest_from", ""), DEF_FROM_M, DEF_FROM_D);
    }

    /** 元旦段终点 {月, 日}，读云控 {@code newyear_fest_to}，缺省 01-07。 */
    public static int[] windowTo(Context c) {
        return parseMd(str(c, "newyear_fest_to", ""), DEF_TO_M, DEF_TO_D);
    }

    /** 春节段起点 {月, 日}，读云控 {@code newyear_spring_from}，缺省 02-02。 */
    public static int[] springFrom(Context c) {
        return parseMd(str(c, "newyear_spring_from", ""), DEF_SPRING_FROM_M, DEF_SPRING_FROM_D);
    }

    /** 春节段终点 {月, 日}，读云控 {@code newyear_spring_to}，缺省 02-20。 */
    public static int[] springTo(Context c) {
        return parseMd(str(c, "newyear_spring_to", ""), DEF_SPRING_TO_M, DEF_SPRING_TO_D);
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

    /** 当前是不是新春主题。不读盘、不读云控，每帧调也安全。 */
    public static boolean active() {
        return sOn;
    }

    /** 当前强调色（暗底变体，ARGB）。主题没开时一律回白 —— 别让关掉的主题还染着红。 */
    public static int accent() {
        return sOn ? sAccent : ACCENT_DEFAULT;
    }

    /** 按底色深浅取强调色：玄黑用朱砂，宣纸用压深一档的朱砂。 */
    public static int accent(boolean dark) {
        if (!sOn) return ACCENT_DEFAULT;
        return dark ? sAccent : sAccentLight;
    }

    /**
     * 当前强调渐变的第二色（主题 accent2）。
     *
     * <p>朱砂态 = 鎏金（主按钮 朱砂 → 金 的短渐变，金只占末端）；
     * 蓝态沿用旧版：新年蓝朝白提亮 35%。
     */
    public static int accent2() {
        return accent2(true);
    }

    public static int accent2(boolean dark) {
        if (!sOn) return ACCENT_DEFAULT;
        if (sBlue) {
            final int r = (int) (((sAccent >> 16) & 0xFF) * 0.65f + 255 * 0.35f);
            final int g = (int) (((sAccent >> 8) & 0xFF) * 0.65f + 255 * 0.35f);
            final int b = (int) ((sAccent & 0xFF) * 0.65f + 255 * 0.35f);
            return 0xFF000000 | (r << 16) | (g << 8) | b;
        }
        return dark ? sGilt : sGiltLight;
    }

    /** 鎏金（只做细线 / 点缀）。主题没开时回白，避免误染。 */
    public static int gilt(boolean dark) {
        if (!sOn) return ACCENT_DEFAULT;
        return dark ? sGilt : sGiltLight;
    }

    /** 鎏金高光（年份数字 / 印章阴刻）。 */
    public static int giltHi() {
        if (!sOn) return ACCENT_DEFAULT;
        return sSpring ? GILT_HI_SPRING : GILT_HI;
    }

    /** 页面根底：玄黑 / 宣纸（春节态偏朱漆 / 浅杏；蓝态回退旧版纯黑 / 云白）。 */
    public static int bg(boolean dark) {
        if (!sOn || sBlue) return dark ? 0xFF000000 : 0xFFF2F5FA;
        if (sSpring) return dark ? BG_SPRING_DARK : BG_SPRING_LIGHT;
        return dark ? BG_DARK : BG_LIGHT;
    }

    /** 当前流光色（RGB，不带 alpha）。主题没开时回白。 */
    public static int flowTint() {
        if (!sOn) return 0xFFFFFF;
        return sFlow & 0xFFFFFF;
    }

    /** 流光强度倍率：朱砂态 0.55（金线比白光含蓄），蓝态 1。 */
    public static float flowScale() {
        return sOn ? sFlowScale : 1f;
    }

    /** 落梅 / 金屑粒数（0 = 关）。公开给插件读取。 */
    public static int petalCount() {
        return sPetal;
    }

    /**
     * 插件节庆覆盖（主题包 {"festival":{...}} 或 AFFPlugin.festivalSet）。
     *
     * <p>键名与云控一致（newyear_theme_*）。覆盖只压过云控的「配色 / 粒数 / 强度」这类
     * 观感键，<b>压不过云控总闸 newyear_theme=0</b> —— 云端一句话关掉时插件不能绕过。
     * 传入 null / 空表示取消覆盖。
     */
    private static volatile java.util.Map<String, String> sOverride;

    public static void applyOverride(java.util.Map<String, String> m) {
        sOverride = (m == null || m.isEmpty()) ? null : new java.util.LinkedHashMap<>(m);
    }

    public static java.util.Map<String, String> override() {
        return sOverride;
    }

    private static String ov(String key, String def) {
        java.util.Map<String, String> m = sOverride;
        if (m == null) return def;
        String v = m.get(key);
        return (v == null || v.isEmpty()) ? def : v;
    }

    private static boolean ovHas(String key) {
        java.util.Map<String, String> m = sOverride;
        return m != null && m.containsKey(key) && !m.get(key).isEmpty();
    }

    /**
     * 节庆强度（0~100~150）：决定图形层的数量与幅度。
     *
     * <p>单独一支而不再堆云控键：一个滑块就能把整套装饰从"含蓄"推到"热闹"，
     * 图形层都读它做系数。0 = 只剩静态底纹；100 = 标准；大于 100 更密更亮。
     */
    public static int intensity() {
        if (sIntensityOverride >= 0) return sIntensityOverride;
        return sIntensity;
    }

    /** 给插件/预览用的临时强度覆盖（-1 = 取消覆盖，回到云控值）。 */
    public static void setIntensityOverride(int v) {
        sIntensityOverride = v;
    }

    /** 窗花 / 回纹 / 墨梅 / 印章 开关。 */
    public static boolean motifOn() {
        return sMotif;
    }

    /** 是否旧版蓝色风格（调试 / 主题页提示用）。 */
    public static boolean blueStyle() {
        return sBlue;
    }

    /** 当前是否春节专属风格（灯会 · 金梅）。图形层据此换一整套母题。 */
    public static boolean springStyle() {
        return sSpring;
    }

    /** 当前风格名：crimson / spring / blue。 */
    public static String styleName() {
        return sStyle;
    }

    /** 首页底图暖压百分比（0~30）。 */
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
            // 插件覆盖（主题包 festival 对象 / AFFPlugin.festivalSet）优先于云控观感键
            // 风格：auto（默认，按窗口自动选：春节段 = spring，元旦段 = crimson）/ crimson / spring / blue
            String styleRaw = ov("newyear_theme_style", str(c, "newyear_theme_style", "")).trim();
            boolean blue = "blue".equalsIgnoreCase(styleRaw);
            boolean spring = "spring".equalsIgnoreCase(styleRaw);
            if (!blue && !spring && !"crimson".equalsIgnoreCase(styleRaw)) {
                // auto：进入春节段时自动切到春节专属「灯会 · 金梅」
                spring = inSpring(c);
            }
            sBlue = blue;
            sSpring = spring && !blue;
            sStyle = blue ? "blue" : (sSpring ? "spring" : "crimson");
            int accentDef = blue ? ACCENT_BLUE : (sSpring ? ACCENT_SPRING : ACCENT_NEWYEAR);
            int accentLightDef = blue ? ACCENT_BLUE : (sSpring ? ACCENT_SPRING_LIGHT : ACCENT_NEWYEAR_LIGHT);
            int giltDef = blue ? ACCENT_BLUE : (sSpring ? GILT_SPRING_DARK : GILT_DARK);
            int giltLightDef = blue ? ACCENT_BLUE : (sSpring ? GILT_SPRING_LIGHT : GILT_LIGHT);
            int flowDef = blue ? FLOW_BLUE : (sSpring ? FLOW_SPRING : FLOW_NEWYEAR);

            String accentRaw = ov("newyear_theme_accent", str(c, "newyear_theme_accent", ""));
            String accentLightRaw = ov("newyear_theme_accent_light",
                    str(c, "newyear_theme_accent_light", ""));
            String giltRaw = ov("newyear_theme_gilt", str(c, "newyear_theme_gilt", ""));
            String giltLightRaw = ov("newyear_theme_gilt_light",
                    str(c, "newyear_theme_gilt_light", ""));

            int accent = parseHex(accentRaw, accentDef);
            int accentLight = parseHex(accentLightRaw,
                    isBlank(accentRaw) ? accentLightDef : accent);
            int gilt = parseHex(giltRaw, giltDef);
            int giltLight = parseHex(giltLightRaw, isBlank(giltRaw) ? giltLightDef : gilt);
            int flow = parseHex(ov("newyear_theme_flow", str(c, "newyear_theme_flow", "")), flowDef);

            sAccent = accent;
            sAccentLight = accentLight;
            sGilt = gilt;
            sGiltLight = giltLight;
            sFlow = flow;
            sFlowScale = blue ? 1f : FLOW_SCALE_CRIMSON;
            sPetal = Math.max(0, Math.min(32, parseInt(ov("newyear_theme_petal",
                    str(c, "newyear_theme_petal", "")), num(c, "newyear_theme_petal", DEF_PETAL, 0, 32))));
            sWash = Math.max(0, Math.min(30, parseInt(ov("newyear_theme_wash",
                    str(c, "newyear_theme_wash", "")), num(c, "newyear_theme_wash", DEF_WASH, 0, 30))));
            sIntensity = Math.max(0, Math.min(150, parseInt(ov("newyear_theme_intensity",
                    str(c, "newyear_theme_intensity", "")),
                    num(c, "newyear_theme_intensity", DEF_INTENSITY, 0, 150))));

            String motifRaw = ov("newyear_theme_motif", str(c, "newyear_theme_motif", "")).trim();
            sMotif = !("0".equals(motifRaw) || "off".equalsIgnoreCase(motifRaw)
                    || "no".equalsIgnoreCase(motifRaw) || "false".equalsIgnoreCase(motifRaw));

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

    /** 调试：强制换成新春主题。30 分钟内跨进程有效，过期按云控/日期还原。 */
    public static void forceNewYear(Context c) {
        sForced = true;
        sOn = true;
        if (sAccent == ACCENT_DEFAULT) sAccent = ACCENT_NEWYEAR;
        if (sAccentLight == ACCENT_DEFAULT) sAccentLight = ACCENT_NEWYEAR_LIGHT;
        if (sFlow == 0xFFFFFF) sFlow = FLOW_NEWYEAR;
        if (sGilt == ACCENT_DEFAULT) sGilt = GILT_DARK;
        if (sGiltLight == ACCENT_DEFAULT) sGiltLight = GILT_LIGHT;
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

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static int parseInt(String raw, int def) {
        if (raw == null) return def;
        try {
            return Integer.parseInt(raw.trim());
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
