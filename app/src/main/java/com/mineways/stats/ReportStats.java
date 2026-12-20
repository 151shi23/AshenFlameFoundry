package com.mineways.stats;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 创作足迹（年度报告）的<b>统计聚合层</b>：把 {@link CreationLedger} 的原始事件与设备上
 * 已有的本地数据，汇总成报告界面直接消费的一份 {@link Result}。
 *
 * <p><b>为什么单开一个类</b>：报告界面从"四屏叙事"扩成"多屏数据看板"后，指标从 6 个涨到
 * 30+ 个（年度 / 月度 / 星期 / 时段分布、连续打卡、最长单日、功能排行、事件明细、
 * 峰值日、年份对比…）。这些全是纯计算，放进 Composable 既难测又容易在重组时重复算。
 * 这里算一次、给 Composable 读。
 *
 * <p><b>数据来源（全部本机，不上传）</b>：
 * <ol>
 *   <li>{@link CreationLedger#all(Context)} 全量事件（核心创作 / 功能停留 / 报错）；</li>
 *   <li>{@code aff_notice}：首次启动时间、启动次数、最近启动时间；</li>
 *   <li>设备上已有的历史文件：广场库条目数、分享历史条数、AI 聊天条数、各导出目录文件数；</li>
 *   <li>功能清单（{@link FeatureCatalog}，可选注入）：功能打开次数 → 名称映射。</li>
 * </ol>
 *
 * <p>口径与旧版一致：核心创作只数「非估算、非报错、非 summary、非 feature_open/use/install」；
 * 活跃只数「真实、非 feature_open」的事件；旧版「按年切换」时优先取所选年份的数据，
 * 选「全部」时给全历史。
 */
public final class ReportStats {

    private ReportStats() {
    }

    /** 单条事件（轻量副本，供界面展示"最近动态"）。 */
    public static final class Ev {
        public final long ts;
        public final String kind;
        public final String detail;

        Ev(long ts, String kind, String detail) {
            this.ts = ts;
            this.kind = kind;
            this.detail = detail;
        }
    }

    /** 功能排行一项。 */
    public static final class Feat {
        public final String name;
        public final int opens;
        public final long ms;

        Feat(String name, int opens, long ms) {
            this.name = name;
            this.opens = opens;
            this.ms = ms;
        }
    }

    /** 勋章。 */
    public static final class Badge {
        public final String name;
        public final String icon;
        public final boolean unlocked;
        /** 进度 0~100（未解锁时显示进度条）。 */
        public final int pct;
        public final String hint;

        Badge(String name, String icon, boolean unlocked, int pct, String hint) {
            this.name = name;
            this.icon = icon;
            this.unlocked = unlocked;
            this.pct = pct;
            this.hint = hint;
        }
    }

    /** 聚合结果。 */
    public static final class Result {
        // ---- 总览 ----
        public long firstTs;
        public long lastTs;
        public long days;             // 相伴天数
        public int launches;          // 启动次数
        public int totalEvents;       // 账本事件总数
        public int estimated;         // 其中估算事件
        public int okCount;
        public int failCount;
        public String loc = "";

        // ---- 核心创作 ----
        public Map<String, Integer> core = new HashMap<>();
        public int coreTotal;

        // ---- 活跃与时间 ----
        public int activeDays;        // 真实活跃天数
        public int streakCur;         // 当前连续打卡
        public int streakMax;         // 最长连续打卡
        public int[] hour24 = new int[24];      // 24 小时分布（真实事件）
        public int[] hour24Use = new int[24];   // 24 小时停留分布（feature_use 次数）
        public int[] weekday = new int[7];      // 周一..周日（真实事件）
        public int[] month12 = new int[12];     // 1..12 月（真实事件）
        public int[] yearList = new int[0];     // 出现过的年份（升序）
        public int[][] yearMonth;               // [年份下标][12]：按月核心创作
        public int[] yearCore;                  // [年份下标]：该年核心创作合计
        public int busiestHour = -1;            // 峰值时段
        public int busiestWeekday = -1;         // 峰值星期
        public long busiestDayTs;               // 峰值单日
        public int busiestDayCount;             // 峰值单日事件数
        public int dailyMax;                    // 单日最大事件数（用于日历热力图）

        // ---- 使用时长 ----
        public long usageMs;
        public int usageSessions;
        public List<Feat> topFeatures = new ArrayList<>();   // 按停留时长降序
        public List<Feat> topOpens = new ArrayList<>();      // 按打开次数降序

        // ---- 日历热力图（近 52 周 × 7 天，按周对齐；下标 [周][周几]；0 = 空） ----
        public int[][] heat;                 // 52 行 × 7 列
        public int heatMax;

        // ---- 最近动态 ----
        public List<Ev> recent = new ArrayList<>();

        // ---- 勋章 ----
        public List<Badge> badges = new ArrayList<>();
        public int badgeUnlocked;

        // ---- 设备 / 账本侧写 ----
        public String appVersion = "";
        public int versionCode;
        public int plazaEntries;
        public int shareCount;
        public int aiChats;
        public int modelFiles;
        public int videoFiles;
        public String trap = "";        // 一句"年度画像"（给封面 / 分享图用）

        // ---- 选中范围（"全部" 或 某一年） ----
        public int scopeYear = 0;       // 0 = 全部
        public String scopeName = "全部";
        /** 基础数据副本：按年切换时用它重算，不用重读盘。 */
        public Raw raw;
    }

    /** 原始事件的中性缓存：切年份时只重算派生指标，不重读文件。 */
    public static final class Raw {
        public final List<long[]> tsKind = new ArrayList<>();   // [ts, kindIdx]
        public final List<String> kinds = new ArrayList<>();
        public final List<String> details = new ArrayList<>();
        public final List<Boolean> est = new ArrayList<>();
        public final List<String> results = new ArrayList<>();
    }

    // ---------------------------------------------------------------- 入口

    /**
     * 算一份全量数据。
     *
     * @param catalog 功能 id → 标题（可为 null；null 时从 feature_open 的 detail 里解析）
     */
    public static Result compute(Context c, Map<String, String> catalog) {
        Result r = new Result();
        try {
            Raw raw = loadRaw(c);
            r.raw = raw;
            fillStatic(c, r);
            fillDerived(r, 0, catalog);
        } catch (Throwable ignored) {
        }
        return r;
    }

    /** 切换年份：复用 raw 重算派生指标（scopeYear = 0 表示全部）。 */
    public static void applyScope(Result r, int year, Map<String, String> catalog) {
        if (r == null || r.raw == null) return;
        try {
            fillDerived(r, year, catalog);
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- 读盘

    private static Raw loadRaw(Context c) {
        Raw raw = new Raw();
        JSONArray arr = CreationLedger.all(c);
        Map<String, Integer> kidx = new HashMap<>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            String kind = o.optString("kind", "");
            Integer k = kidx.get(kind);
            if (k == null) {
                k = raw.kinds.size();
                kidx.put(kind, k);
                raw.kinds.add(kind);
            }
            raw.tsKind.add(new long[]{o.optLong("ts"), k});
            raw.details.add(o.optString("detail", ""));
            raw.est.add(o.optInt("est") == 1);
            raw.results.add(o.optString("result", ""));
        }
        return raw;
    }

    /** 与年份无关的静态部分：启动次数、设备侧统计、版本。 */
    private static void fillStatic(Context c, Result r) {
        try {
            r.loc = CreationLedger.summary(c).optString("loc", "");
        } catch (Throwable ignored) {
        }
        try {
            SharedPreferences p = c.getSharedPreferences("aff_notice", Context.MODE_PRIVATE);
            r.launches = p.getInt("launches", 0);
            long first = p.getLong("first_at", 0L);
            if (r.firstTs == 0 && first > 0) r.firstTs = first;
        } catch (Throwable ignored) {
        }
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            r.appVersion = pi.versionName == null ? "" : pi.versionName;
            r.versionCode = pi.versionCode;
        } catch (Throwable ignored) {
        }
        // 已有的本地数据（只数，不改）：广场库 / 分享历史 / AI 对话 / 导出目录
        try {
            r.plazaEntries = countObjArray(c, "plaza/library.json", "entries");
        } catch (Throwable ignored) {
        }
        try {
            r.shareCount = countObjArray(c, null, "history");
        } catch (Throwable ignored) {
        }
        try {
            File chat = new File(c.getFilesDir(), "ai/chat.json");
            if (chat.isFile()) r.aiChats = countAssistant(chat);
        } catch (Throwable ignored) {
        }
        try {
            r.modelFiles = countFiles(c, new String[]{"exports", "MinewaysMobile", "models"}, ".obj");
            r.videoFiles = countFiles(c, new String[]{"exports", "MineImatorWorks", "MinewaysMobile"}, ".mp4");
        } catch (Throwable ignored) {
        }
    }

    private static int countObjArray(Context c, String relPath, String key) {
        try {
            String s;
            if (relPath == null) {
                s = c.getSharedPreferences("share_box", Context.MODE_PRIVATE).getString(key, "[]");
            } else {
                File f = new File(c.getFilesDir(), relPath);
                if (!f.isFile()) return 0;
                s = readText(f);
            }
            if (s == null || s.isEmpty()) return 0;
            JSONArray a = new JSONArray(s);
            int n = 0;
            for (int i = 0; i < a.length(); i++) {
                if (a.opt(i) != null) n++;
            }
            return n;
        } catch (Throwable t) {
            return 0;
        }
    }

    private static int countAssistant(File f) {
        try {
            String s = readText(f);
            if (s == null || s.isEmpty()) return 0;
            JSONArray a = new JSONArray(s);
            int n = 0;
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o != null && "assistant".equals(o.optString("role", ""))) n++;
            }
            return n;
        } catch (Throwable t) {
            return 0;
        }
    }

    private static int countFiles(Context c, String[] roots, String ext) {
        Set<String> seen = new HashSet<>();
        int n = 0;
        try {
            // 外部 files 目录（exports / MinewaysMobile）与内部 filesDir 都看一眼，限制递归深度
            List<File> base = new ArrayList<>();
            File ext0 = c.getExternalFilesDir(null);
            if (ext0 != null) base.add(ext0);
            base.add(c.getFilesDir());
            for (File b : base) {
                for (String root : roots) {
                    scan(new File(b, root), ext, 0, seen);
                }
            }
            n = seen.size();
        } catch (Throwable ignored) {
        }
        return n;
    }

    private static void scan(File dir, String ext, int depth, Set<String> seen) {
        if (dir == null || depth > 3 || !dir.isDirectory()) return;
        File[] fs = dir.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            if (f.isDirectory()) {
                scan(f, ext, depth + 1, seen);
            } else if (f.getName().toLowerCase(Locale.ROOT).endsWith(ext)) {
                seen.add(f.getAbsolutePath());
            }
        }
    }

    private static String readText(File f) {
        java.io.FileInputStream in = null;
        try {
            in = new java.io.FileInputStream(f);
            byte[] b = new byte[(int) Math.min(f.length(), 4L * 1024 * 1024)];
            int off = 0, n;
            while (off < b.length && (n = in.read(b, off, b.length - off)) > 0) off += n;
            return new String(b, 0, off, "UTF-8");
        } catch (Throwable t) {
            return null;
        } finally {
            if (in != null) try { in.close(); } catch (Throwable ignored) {}
        }
    }

    // ---------------------------------------------------------------- 派生指标

    private static void fillDerived(Result r, int scopeYear, Map<String, String> catalog) {
        Raw raw = r.raw;
        r.scopeYear = scopeYear;
        r.scopeName = scopeYear <= 0 ? "全部" : String.valueOf(scopeYear);

        // 重置派生字段
        r.core = new HashMap<>();
        r.coreTotal = 0;
        r.totalEvents = 0;
        r.estimated = 0;
        r.okCount = 0;
        r.failCount = 0;
        r.activeDays = 0;
        r.streakCur = 0;
        r.streakMax = 0;
        r.hour24 = new int[24];
        r.hour24Use = new int[24];
        r.weekday = new int[7];
        r.month12 = new int[12];
        r.usageMs = 0;
        r.usageSessions = 0;
        r.busiestHour = -1;
        r.busiestWeekday = -1;
        r.busiestDayTs = 0;
        r.busiestDayCount = 0;
        r.dailyMax = 0;
        r.recent = new ArrayList<>();
        r.topFeatures = new ArrayList<>();
        r.topOpens = new ArrayList<>();
        r.badgeUnlocked = 0;

        // ---- 第一遍：扫全部事件 ----
        Map<Integer, Integer> yearSet = new HashMap<>();   // year -> index
        List<Integer> years = new ArrayList<>();
        // 每天事件数（用于峰值日 + 热力图）：key = 本地日序号（y*10000 + m*100 + d）
        Map<Integer, Integer> perDay = new HashMap<>();
        Map<String, Integer> openCount = new HashMap<>();
        Map<String, String> featNames = new HashMap<>();
        Set<Integer> activeDaySet = new HashSet<>();

        Calendar cal = Calendar.getInstance();
        List<Ev> tmpRecent = new ArrayList<>();
        for (int i = 0; i < raw.tsKind.size(); i++) {
            long ts = raw.tsKind.get(i)[0];
            String kind = raw.kinds.get((int) raw.tsKind.get(i)[1]);
            String detail = raw.details.get(i);
            boolean est = raw.est.get(i);
            String result = raw.results.get(i);
            if (ts <= 0) continue;
            cal.setTimeInMillis(ts);
            int y = cal.get(Calendar.YEAR);
            // 年份池（只收真实事件所在年；估算事件也收，否则早期年份会消失）
            if (!yearSet.containsKey(y)) {
                yearSet.put(y, years.size());
                years.add(y);
            }
            if (scopeYear > 0 && y != scopeYear) continue;

            r.totalEvents++;
            if (est) r.estimated++;
            if (CreationLedger.R_OK.equals(result)) r.okCount++;
            if (CreationLedger.R_FAIL.equals(result)) r.failCount++;

            boolean real = !est;
            int hour = cal.get(Calendar.HOUR_OF_DAY);
            int dow = cal.get(Calendar.DAY_OF_WEEK) - 1;   // 0 = 周日
            int wd = (dow + 6) % 7;                        // 0 = 周一
            int mon = cal.get(Calendar.MONTH);             // 0..11
            int dayKey = y * 10000 + mon * 100 + cal.get(Calendar.DAY_OF_MONTH);

            boolean isSum = kind.startsWith("summary:");
            boolean featOpen = CreationLedger.K_FEATURE_OPEN.equals(kind);
            boolean featUse = CreationLedger.K_FEATURE_USE.equals(kind);
            boolean isError = CreationLedger.K_ERROR.equals(kind);
            boolean isInstall = "install".equals(kind);

            // 活跃（真实事件，排除 feature_open 与 summary；error 也排除，报错不算"干活"）
            if (real && !featOpen && !isSum && !isError && !isInstall) {
                r.hour24[hour]++;
                r.weekday[wd]++;
                r.month12[mon]++;
                activeDaySet.add(dayKey);
                perDay.put(dayKey, (perDay.get(dayKey) == null ? 0 : perDay.get(dayKey)) + 1);
            } else if (real && featOpen) {
                // 打开也计入热力图（更接近"来过"），但不计入活跃曲线
                perDay.put(dayKey, (perDay.get(dayKey) == null ? 0 : perDay.get(dayKey)) + 1);
            }

            // 核心创作
            if (real && !isError && !isSum && !featOpen && !featUse && !isInstall) {
                r.core.put(kind, (r.core.get(kind) == null ? 0 : r.core.get(kind)) + 1);
                r.coreTotal++;
            }

            // 功能使用
            if (featUse) {
                try {
                    JSONObject o = new JSONObject(detail);
                    String fid = o.optString("feature", "");
                    String name = o.optString("name", "");
                    long ms = o.optLong("ms", 0L);
                    if (fid.isEmpty()) fid = name;
                    if (name.isEmpty()) name = fid;
                    if (fid.isEmpty()) fid = "?";
                    featNames.put(fid, name);
                    r.usageMs += ms;
                    r.usageSessions++;
                    Integer cur = openCount.get("use:" + fid);
                    openCount.put("use:" + fid, cur == null ? 1 : cur + 1);
                    r.hour24Use[hour]++;
                    // 功能停留发生的日子也算"来过"
                    if (real) perDay.put(dayKey, (perDay.get(dayKey) == null ? 0 : perDay.get(dayKey)) + 1);
                } catch (Throwable ignored) {
                }
            }
            if (featOpen) {
                String fid = parseFeatureId(detail);
                String name = parseFeatureName(detail);
                if (!fid.isEmpty()) {
                    if (!name.isEmpty()) featNames.put(fid, name);
                    Integer cur = openCount.get("open:" + fid);
                    openCount.put("open:" + fid, cur == null ? 1 : cur + 1);
                }
            }

            // 最近动态（只收真实、非 summary、非 feature_use/open 的"有意义"事件）
            if (real && !isSum && !featOpen && !featUse && !isError) {
                tmpRecent.add(new Ev(ts, kind, detail));
            }
        }

        // 年份列表 + 每年核心 / 每月
        Collections.sort(years);
        r.yearList = new int[years.size()];
        r.yearMonth = new int[years.size()][12];
        r.yearCore = new int[years.size()];
        for (int i = 0; i < years.size(); i++) r.yearList[i] = years.get(i);
        for (int i = 0; i < raw.tsKind.size(); i++) {
            long ts = raw.tsKind.get(i)[0];
            String kind = raw.kinds.get((int) raw.tsKind.get(i)[1]);
            if (raw.est.get(i) || ts <= 0) continue;
            if (kind.startsWith("summary:") || CreationLedger.K_ERROR.equals(kind)
                    || CreationLedger.K_FEATURE_OPEN.equals(kind)
                    || CreationLedger.K_FEATURE_USE.equals(kind) || "install".equals(kind)) continue;
            cal.setTimeInMillis(ts);
            Integer yi = yearSet.get(cal.get(Calendar.YEAR));
            if (yi == null) continue;
            r.yearMonth[yi][cal.get(Calendar.MONTH)]++;
            r.yearCore[yi]++;
        }

        // 首末时间（真实事件优先；没有就取全部）
        r.firstTs = 0;
        r.lastTs = 0;
        for (int i = 0; i < raw.tsKind.size(); i++) {
            long ts = raw.tsKind.get(i)[0];
            if (ts <= 0) continue;
            if (scopeYear > 0) {
                cal.setTimeInMillis(ts);
                if (cal.get(Calendar.YEAR) != scopeYear) continue;
            }
            if (raw.est.get(i)) continue;
            if (r.firstTs == 0 || ts < r.firstTs) r.firstTs = ts;
            if (ts > r.lastTs) r.lastTs = ts;
        }
        if (r.firstTs == 0) {
            // 没有真实事件：退到全部事件
            for (int i = 0; i < raw.tsKind.size(); i++) {
                long ts = raw.tsKind.get(i)[0];
                if (ts <= 0) continue;
                if (r.firstTs == 0 || ts < r.firstTs) r.firstTs = ts;
                if (ts > r.lastTs) r.lastTs = ts;
            }
        }
        // 相伴天数：从账本最早真实事件到今天（或选中年份的 12-31）
        long now = System.currentTimeMillis();
        long end = scopeYear > 0 ? yearEnd(scopeYear) : now;
        r.days = r.firstTs > 0 ? Math.max(1L, (end - r.firstTs) / 86400000L + 1) : 1L;

        // ---- 活跃天数 / 连续打卡 / 峰值日 ----
        r.activeDays = activeDaySet.size();
        r.dailyMax = 0;
        int maxDayCount = 0;
        for (Map.Entry<Integer, Integer> e : perDay.entrySet()) {
            if (e.getValue() > r.dailyMax) r.dailyMax = e.getValue();
            if (e.getValue() > maxDayCount) {
                maxDayCount = e.getValue();
                r.busiestDayTs = dayKeyToTs(e.getKey());
                r.busiestDayCount = e.getValue();
            }
        }
        // 连续打卡（按本地日序号连续）
        List<Integer> dayList = new ArrayList<>(activeDaySet);
        Collections.sort(dayList);
        Calendar dc = Calendar.getInstance();
        int run = 0, prev = -1, best = 0;
        for (int i = 0; i < dayList.size(); i++) {
            int key = dayList.get(i);
            if (i > 0 && dayKeyDiff(prev, key) == 1) {
                run++;
            } else {
                run = 1;
            }
            if (run > best) best = run;
            prev = key;
        }
        r.streakMax = best;
        // 当前连续：从今天（或年份末）往回数，连续出现
        int streak = 0;
        dc.setTimeInMillis(end);
        for (int guard = 0; guard < 800; guard++) {
            int key = dc.get(Calendar.YEAR) * 10000 + dc.get(Calendar.MONTH) * 100
                    + dc.get(Calendar.DAY_OF_MONTH);
            if (!activeDaySet.contains(key)) {
                // 今天还没干活不算断：往昨天看一次
                if (guard == 0) {
                    dc.add(Calendar.DAY_OF_MONTH, -1);
                    continue;
                }
                break;
            }
            streak++;
            dc.add(Calendar.DAY_OF_MONTH, -1);
        }
        r.streakCur = streak;

        // 峰值时段 / 星期
        int mh = 0;
        for (int i = 0; i < 24; i++) if (r.hour24[i] > r.hour24[mh]) mh = i;
        r.busiestHour = r.hour24[mh] > 0 ? mh : -1;
        int mw = 0;
        for (int i = 0; i < 7; i++) if (r.weekday[i] > r.weekday[mw]) mw = i;
        r.busiestWeekday = r.weekday[mw] > 0 ? mw : -1;

        // ---- 功能排行 ----
        Map<String, Integer> useMs = new HashMap<>();
        Map<String, Integer> useCnt = new HashMap<>();
        Map<String, Integer> openCnt = new HashMap<>();
        for (Map.Entry<String, Integer> e : openCount.entrySet()) {
            String k = e.getKey();
            if (k.startsWith("use:")) useCnt.put(k.substring(4), e.getValue());
            else if (k.startsWith("open:")) openCnt.put(k.substring(4), e.getValue());
        }
        List<Feat> feats = new ArrayList<>();
        Set<String> allFid = new HashSet<>();
        allFid.addAll(openCnt.keySet());
        allFid.addAll(useCnt.keySet());
        for (String fid : allFid) {
            String nm = featNames.get(fid);
            if (nm == null || nm.isEmpty()) nm = (catalog != null ? catalog.get(fid) : null);
            if (nm == null || nm.isEmpty()) nm = fid;
            int opens = openCnt.get(fid) == null ? 0 : openCnt.get(fid);
            int uses = useCnt.get(fid) == null ? 0 : useCnt.get(fid);
            feats.add(new Feat(nm, opens, (long) uses));   // ms 下面单独汇总
        }
        // 第二遍补 ms（按 fid→name 归并）
        Map<String, Long> msByName = new HashMap<>();
        for (int i = 0; i < raw.tsKind.size(); i++) {
            if (!CreationLedger.K_FEATURE_USE.equals(raw.kinds.get((int) raw.tsKind.get(i)[1]))) continue;
            long ts = raw.tsKind.get(i)[0];
            if (ts <= 0) continue;
            if (scopeYear > 0) {
                cal.setTimeInMillis(ts);
                if (cal.get(Calendar.YEAR) != scopeYear) continue;
            }
            try {
                JSONObject o = new JSONObject(raw.details.get(i));
                String fid = o.optString("feature", "");
                String name = o.optString("name", "");
                if (fid.isEmpty()) fid = name;
                if (name.isEmpty()) name = featNames.get(fid);
                if (name == null || name.isEmpty()) name = fid;
                long ms = o.optLong("ms", 0L);
                Long cur = msByName.get(name);
                msByName.put(name, (cur == null ? 0L : cur) + ms);
            } catch (Throwable ignored) {
            }
        }
        List<Feat> withMs = new ArrayList<>();
        for (Feat f : feats) {
            Long ms = msByName.get(f.name);
            withMs.add(new Feat(f.name, f.opens, ms == null ? 0L : ms));
        }
        r.topFeatures = withMs;
        Collections.sort(r.topFeatures, new Comparator<Feat>() {
            @Override public int compare(Feat a, Feat b) {
                return Long.compare(b.ms, a.ms);
            }
        });
        r.topOpens = new ArrayList<>(withMs);
        Collections.sort(r.topOpens, new Comparator<Feat>() {
            @Override public int compare(Feat a, Feat b) {
                if (b.opens != a.opens) return b.opens - a.opens;
                return Long.compare(b.ms, a.ms);
            }
        });

        // ---- 最近动态：最新 12 条，倒序 ----
        Collections.sort(tmpRecent, new Comparator<Ev>() {
            @Override public int compare(Ev a, Ev b) { return Long.compare(b.ts, a.ts); }
        });
        int lim = Math.min(12, tmpRecent.size());
        for (int i = 0; i < lim; i++) r.recent.add(tmpRecent.get(i));

        // ---- 热力图（近 52 周，对齐到周一） ----
        buildHeat(r, perDay, scopeYear);

        // ---- 勋章 ----
        buildBadges(r);

        // ---- 年度画像 ----
        r.trap = trap(r);

        // 汇总总数（不用 scope 影响"总事件数"语义：这里按 scope 记）
        // totalEvents/estimated/ok/fail 已在第一遍按 scope 计。
    }

    private static long yearEnd(int year) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, Calendar.DECEMBER, 31, 23, 59, 59);
        return c.getTimeInMillis();
    }

    private static long dayKeyToTs(int key) {
        try {
            int y = key / 10000;
            int m = (key / 100) % 100;
            int d = key % 100;
            Calendar c = Calendar.getInstance();
            c.clear();
            c.set(y, m, d, 12, 0, 0);
            return c.getTimeInMillis();
        } catch (Throwable t) {
            return 0L;
        }
    }

    /** 两个 y*10000+m*100+d 键之间差几天（用真实日历，不是差值除 100）。 */
    private static long dayKeyDiff(int a, int b) {
        try {
            long ta = dayKeyToTs(a), tb = dayKeyToTs(b);
            if (ta <= 0 || tb <= 0) return 999;
            return Math.round((tb - ta) / 86400000.0);
        } catch (Throwable t) {
            return 999;
        }
    }

    private static void buildHeat(Result r, Map<Integer, Integer> perDay, int scopeYear) {
        int weeks = 52;
        int[][] heat = new int[weeks][7];
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 12);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);
        long end = scopeYear > 0 ? yearEnd(scopeYear) : today.getTimeInMillis();
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(end);
        // 定位到本周一
        int dow = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7;   // 0 = 周一
        c.add(Calendar.DAY_OF_MONTH, -dow);
        c.set(Calendar.HOUR_OF_DAY, 12);
        int max = 0;
        for (int w = weeks - 1; w >= 0; w--) {
            for (int d = 6; d >= 0; d--) {
                int key = c.get(Calendar.YEAR) * 10000 + c.get(Calendar.MONTH) * 100
                        + c.get(Calendar.DAY_OF_MONTH);
                Integer v = perDay.get(key);
                int n = v == null ? 0 : v;
                heat[w][d] = n;
                if (n > max) max = n;
                c.add(Calendar.DAY_OF_MONTH, -1);
            }
        }
        r.heat = heat;
        r.heatMax = max;
    }

    private static void buildBadges(Result r) {
        List<Badge> b = new ArrayList<>();
        int model = r.core.get(CreationLedger.K_EXPORT_MODEL) == null ? 0 : r.core.get(CreationLedger.K_EXPORT_MODEL);
        int video = r.core.get(CreationLedger.K_EXPORT_VIDEO) == null ? 0 : r.core.get(CreationLedger.K_EXPORT_VIDEO);
        int ai = r.core.get(CreationLedger.K_AI_GEN) == null ? 0 : r.core.get(CreationLedger.K_AI_GEN);
        int dl = r.core.get(CreationLedger.K_PLAZA_DL) == null ? 0 : r.core.get(CreationLedger.K_PLAZA_DL);
        int ar = r.core.get(CreationLedger.K_AR_SHOT) == null ? 0 : r.core.get(CreationLedger.K_AR_SHOT);
        int sh = r.core.get(CreationLedger.K_SHARE) == null ? 0 : r.core.get(CreationLedger.K_SHARE);
        b.add(badge("初来乍到", "badge_star.png", r.launches, 1, "打开 AFF 一次"));
        b.add(badge("第一次搬运", "badge_box.png", model, 1, "导出 1 个模型"));
        b.add(badge("导演梦", "badge_clap.png", video, 1, "出片 1 段视频"));
        b.add(badge("量产大师", "badge_blocks.png", model, 50, "累计导出 50 个模型"));
        b.add(badge("AI 搭档", "badge_robot.png", ai, 20, "AI 产出 20 件作品"));
        b.add(badge("收藏家", "badge_book.png", dl, 30, "广场下载 30 个资源"));
        b.add(badge("夜猫子", "badge_moon.png", nightOwl(r), 1, "深夜 0–5 点还在创作"));
        b.add(badge("全勤创作", "badge_calendar.png", r.activeDays, 7, "活跃 7 天"));
        b.add(badge("实景魔法师", "badge_camera.png", ar, 5, "AR 渲染 5 张"));
        b.add(badge("分享达人", "badge_star.png", sh, 10, "生成分享码 10 次"));
        b.add(badge("坚持一月", "badge_trophy.png", r.streakMax, 30, "最长连续打卡 30 天"));
        b.add(badge("终极成就", "badge_trophy.png", r.coreTotal, 100, "累计创作 100 次"));
        r.badges = b;
        int u = 0;
        for (Badge x : b) if (x.unlocked) u++;
        r.badgeUnlocked = u;
    }

    private static Badge badge(String name, String icon, int value, int target, String hint) {
        boolean ok = value >= target;
        int pct = (int) Math.max(0, Math.min(100, Math.round(value * 100.0 / Math.max(1, target))));
        return new Badge(name, icon, ok, pct, hint);
    }

    /** 夜猫子：0–5 点真实事件 ≥ 3 次。 */
    private static int nightOwl(Result r) {
        int n = 0;
        for (int h = 0; h < 6; h++) n += r.hour24[h];
        return n >= 3 ? 1 : 0;
    }

    /** 年度画像：一句话概括这一年。 */
    private static String trap(Result r) {
        String c = r.core.isEmpty() ? "" : Collections.max(r.core.entrySet(),
                new Comparator<Map.Entry<String, Integer>>() {
                    @Override public int compare(Map.Entry<String, Integer> a, Map.Entry<String, Integer> b) {
                        return a.getValue() - b.getValue();
                    }
                }).getKey();
        String top = c == null ? "" : c;
        switch (top) {
            case CreationLedger.K_EXPORT_MODEL: return "世界搬运工";
            case CreationLedger.K_EXPORT_VIDEO: return "动画导演";
            case CreationLedger.K_AI_GEN: return "AI 玩家";
            case CreationLedger.K_PLAZA_DL: return "资源收藏家";
            case CreationLedger.K_SHARE: return "分享达人";
            case CreationLedger.K_AR_SHOT: return "实景魔法师";
            default: return r.activeDays > 0 ? "探索者" : "刚启程";
        }
    }

    private static String parseFeatureId(String detail) {
        try {
            int a = detail.lastIndexOf('[');
            int b = detail.lastIndexOf(']');
            if (a >= 0 && b > a + 1) return detail.substring(a + 1, b);
        } catch (Throwable ignored) {
        }
        return "";
    }

    private static String parseFeatureName(String detail) {
        try {
            int a = detail.lastIndexOf('[');
            if (a > 0) return detail.substring(0, a).trim();
        } catch (Throwable ignored) {
        }
        return detail;
    }

}
