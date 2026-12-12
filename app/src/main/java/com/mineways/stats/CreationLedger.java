package com.mineways.stats;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 创作事件账本 —— 年度报告 / 成就勋章的<b>唯一数据源</b>。
 *
 * <p>每条事件是一行 JSON：{@code {"ts":毫秒,"kind":"export_model","detail":"...","est":0}}。
 * 落盘在 {@code filesDir/creation-ledger.json}，纯本地、零后端、不上传。
 * 全部写入走 {@link #record(Context, String, String)}，内部串行化，任何异常都吞掉——
 * <b>统计绝不能影响主流程</b>（导出/分享失败是灾难，统计失败无所谓）。
 *
 * <p>容量策略：原始事件最多 {@link #MAX_EVENTS} 条；超过后按“月”聚合成一条 summary，
 * 既保留逐年统计能力又不会无限膨胀。回填的估算事件带 {@code est=1}，报告里需明确标注“估算”。
 *
 * <p>事件 kind 常量见下方；新增类型直接用字符串，不需要改本类。
 */
public final class CreationLedger {

    public static final String K_EXPORT_MODEL = "export_model";     // 存档导出 OBJ/MTL
    public static final String K_EXPORT_VIDEO = "export_video";     // Mine-imator 渲染出片
    public static final String K_AI_GEN = "ai_gen";                 // AI 干活层产物落盘
    public static final String K_SHARE = "share";                   // 分享码生成
    public static final String K_PLAZA_DL = "plaza_download";       // 资源广场下载
    public static final String K_AR_SHOT = "ar_render";             // AR 渲染图
    public static final String K_FEATURE_OPEN = "feature_open";     // 功能被打开（覆盖所有功能）
    public static final String K_FEATURE_USE = "feature_use";       // 功能停留时长（ms，detail JSON）
    public static final String K_ERROR = "error";                   // 报错（统一通道）

    // 结果取值
    public static final String R_OK = "ok";
    public static final String R_FAIL = "fail";

    private static final String FILE = "creation-ledger.json";
    private static final int MAX_EVENTS = 2000;      // 超出后压缩
    private static final int KEEP_RECENT = 1200;     // 压缩时保留的最近事件数
    private static final Object LOCK = new Object();

    private CreationLedger() {
    }

    private static File file(Context c) {
        return new File(c.getApplicationContext().getFilesDir(), FILE);
    }

    /** 记一笔事件。detail 建议短（<=120 字），est=0。绝抛不出异常。 */
    public static void record(Context c, String kind, String detail) {
        record(c, kind, detail, false, 0L);
    }

    /**
     * 记一笔事件（带时间与估算标记）。
     *
     * @param estimated true 表示这是从历史文件 mtime 等推断的，不是当时真实记录
     * @param ts        事件时间戳（毫秒）；0 = 取当前时间
     */
    public static void record(Context c, String kind, String detail, boolean estimated, long ts) {
        recordFull(c, kind, detail, estimated, ts, null, null);
    }

    /**
     * 记一笔带结果（成功/失败）的事件。result 取 {@link #R_OK}/{@link #R_FAIL}。
     */
    public static void recordResult(Context c, String kind, String detail, boolean ok) {
        recordFull(c, kind, detail, false, 0L, ok ? R_OK : R_FAIL, null);
    }

    /** 报错专用：记一条 kind=error 的事件，result=fail，附简短错误摘要。 */
    public static void recordError(Context c, String where, String message) {
        String d = where + "：" + (message == null ? "" : message);
        recordFull(c, K_ERROR, d, false, 0L, R_FAIL, null);
    }

    /**
     * 完整写入：五维 = 时间(ts) + 地点(loc: 时区/地区码) + 结果(result) + kind + detail。
     * 地点只取系统时区与 Locale 国家码——<b>不碰 GPS、不申请定位权限</b>，
     * 与 AnnouncementCenter 的 region/timezone 口径一致。
     */
    private static void recordFull(Context c, String kind, String detail, boolean estimated,
                                   long ts, String result, String locOverride) {
        if (c == null || kind == null || kind.isEmpty()) return;
        synchronized (LOCK) {
            try {
                JSONArray arr = readArr(c);
                JSONObject o = new JSONObject();
                long at = ts > 0 ? ts : System.currentTimeMillis();
                o.put("ts", at);
                o.put("kind", kind);
                o.put("detail", detail == null ? "" : truncate(detail, 120));
                if (estimated) o.put("est", 1);
                if (result != null) o.put("result", result);
                // 地点：时区 + 地区码（无权限）。估算事件是历史折算，当时地点无从得知，
                // 写当前地点会误导，所以只对真实事件记录。
                if (!estimated) {
                    String loc = locOverride != null ? locOverride : locationOf(c);
                    if (loc != null && !loc.isEmpty()) o.put("loc", loc);
                }
                arr.put(o);
                if (arr.length() > MAX_EVENTS) compact(arr);
                writeArr(c, arr);
            } catch (Throwable ignored) {
                // 统计失败绝不影响主流程
            }
        }
    }

    /** 时区 ID + Locale 国家码，如 "Asia/Shanghai:CN"。异常返回空。 */
    private static String locationOf(Context c) {
        try {
            java.util.Locale loc = java.util.Locale.getDefault();
            String country = loc == null ? "" : loc.getCountry();
            String tz = java.util.TimeZone.getDefault().getID();
            return (tz == null ? "" : tz) + ":" + country;
        } catch (Throwable t) {
            return "";
        }
    }

    /** 读取全部事件（按时间从旧到新）。异常返回空数组，绝不崩。 */
    public static JSONArray all(Context c) {
        synchronized (LOCK) {
            JSONArray arr = readArr(c);
            sortByTs(arr);
            return arr;
        }
    }

    /** 按 kind 计数（含估算事件）。 */
    public static int count(Context c, String kind) {
        JSONArray arr = all(c);
        int n = 0;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && kind.equals(o.optString("kind"))) n++;
        }
        return n;
    }

    /**
     * 生成“回填种子”的便捷入口：把历史文件 mtime 变成一条估算事件。
     * 同一 (kind, ts 所在天) 只记一次，避免重复回填。
     */
    public static void backfill(Context c, String kind, String detail, long ts) {
        if (ts <= 0) return;
        synchronized (LOCK) {
            try {
                JSONArray arr = readArr(c);
                String day = dayKey(ts);
                String sig = kind + "|" + day;
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null && o.optInt("est") == 1 && sig.equals(o.optString("sig"))) return;
                }
                JSONObject o = new JSONObject();
                o.put("ts", ts);
                o.put("kind", kind);
                o.put("detail", detail == null ? "" : truncate(detail, 120));
                o.put("est", 1);
                o.put("sig", sig);
                arr.put(o);
                if (arr.length() > MAX_EVENTS) compact(arr);
                writeArr(c, arr);
            } catch (Throwable ignored) {
            }
        }
    }

    /** 是否已做过历史回填（用 pref 标记，只回填一次）。 */
    public static boolean backfillDone(Context c) {
        try {
            return c.getSharedPreferences("creation_ledger", Context.MODE_PRIVATE)
                    .getBoolean("backfilled", false);
        } catch (Throwable t) {
            return false;
        }
    }

    public static void markBackfillDone(Context c) {
        try {
            c.getSharedPreferences("creation_ledger", Context.MODE_PRIVATE)
                    .edit().putBoolean("backfilled", true).apply();
        } catch (Throwable ignored) {
        }
    }

    /** 汇总：按 kind 分组的计数 + 首次/末次时间，供报告/诊断直接消费。 */
    public static JSONObject summary(Context c) {
        JSONObject out = new JSONObject();
        JSONArray arr = all(c);
        Map<String, Integer> counts = new HashMap<>();
        Map<String, Integer> core = new HashMap<>();
        long first = 0, last = 0;
        int estimated = 0, ok = 0, fail = 0, withLoc = 0;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            String k = o.optString("kind");
            boolean est = o.optInt("est") == 1;
            String result = o.optString("result");
            counts.put(k, (counts.get(k) == null ? 0 : counts.get(k)) + 1);
            long ts = o.optLong("ts");
            if (first == 0 || ts < first) first = ts;
            if (ts > last) last = ts;
            if (est) estimated++;
            if (R_OK.equals(result)) ok++;
            if (R_FAIL.equals(result)) fail++;
            if (!o.optString("loc").isEmpty()) withLoc++;
            // 核心指标：真实的创作/功能事件，排除 error、估算种子、feature_open/use 明细
            if (!est && !K_ERROR.equals(k) && !k.startsWith("summary:")
                    && !K_FEATURE_OPEN.equals(k) && !K_FEATURE_USE.equals(k)) {
                core.put(k, (core.get(k) == null ? 0 : core.get(k)) + 1);
            }
        }
        try {
            JSONObject byKind = new JSONObject();
            for (Map.Entry<String, Integer> e : counts.entrySet()) byKind.put(e.getKey(), e.getValue());
            JSONObject coreObj = new JSONObject();
            for (Map.Entry<String, Integer> e : core.entrySet()) coreObj.put(e.getKey(), e.getValue());
            out.put("byKind", byKind);
            out.put("core", coreObj);          // 年度报告取这个
            out.put("total", arr.length());
            out.put("estimated", estimated);
            out.put("ok", ok);
            out.put("fail", fail);
            out.put("withLoc", withLoc);
            out.put("firstTs", first);
            out.put("lastTs", last);
            // 地点取最近一条带 loc 的事件（无需 Context，报告只显示统计口径的地区）
            String lastLoc = "";
            for (int i = arr.length() - 1; i >= 0; i--) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null && !o.optString("loc").isEmpty()) { lastLoc = o.optString("loc"); break; }
            }
            out.put("loc", lastLoc);
        } catch (Throwable ignored) {
        }
        return out;
    }

    // ---------------------------------------------------------------- 内部

    private static JSONArray readArr(Context c) {
        File f = file(c);
        if (!f.isFile()) return new JSONArray();
        byte[] b = readAll(f);
        if (b == null || b.length == 0) return new JSONArray();
        try {
            JSONArray arr = new JSONArray(new String(b, StandardCharsets.UTF_8));
            return arr;
        } catch (Throwable t) {
            return new JSONArray();   // 损坏就当空，绝不把主流程带崩
        }
    }

    private static void writeArr(Context c, JSONArray arr) {
        File f = file(c);
        File parent = f.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        byte[] b = arr.toString().getBytes(StandardCharsets.UTF_8);
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(f, false);
            fos.write(b);
            fos.flush();
        } catch (Throwable ignored) {
        } finally {
            if (fos != null) try { fos.close(); } catch (Throwable ignored) {}
        }
    }

    private static byte[] readAll(File f) {
        java.io.FileInputStream fis = null;
        try {
            fis = new java.io.FileInputStream(f);
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = fis.read(buf)) > 0) bos.write(buf, 0, n);
            return bos.toByteArray();
        } catch (Throwable t) {
            return null;
        } finally {
            if (fis != null) try { fis.close(); } catch (Throwable ignored) {}
        }
    }

    /** 超出上限：按天聚合老事件成一条 summary，保留最近 KEEP_RECENT 条原始事件。 */
    private static void compact(JSONArray arr) {
        if (arr.length() <= MAX_EVENTS) return;
        sortByTs(arr);
        int cut = arr.length() - KEEP_RECENT;
        Map<String, Integer> byDayKind = new HashMap<>();
        List<JSONObject> old = new ArrayList<>();
        for (int i = 0; i < cut; i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            String key = dayKey(o.optLong("ts")) + "|" + o.optString("kind");
            byDayKind.put(key, (byDayKind.get(key) == null ? 0 : byDayKind.get(key)) + 1);
            old.add(o);
        }
        JSONArray out = new JSONArray();
        // 老事件压成“按天×kind”的汇总条目
        List<String> keys = new ArrayList<>(byDayKind.keySet());
        Collections.sort(keys);
        for (String key : keys) {
            String[] p = key.split("\\|", 2);
            try {
                JSONObject s = new JSONObject();
                s.put("ts", dayStart(p[0]));
                s.put("kind", "summary:" + p[1]);
                s.put("detail", String.valueOf(byDayKind.get(key)));
                s.put("agg", 1);
                out.put(s);
            } catch (Throwable ignored) {
            }
        }
        // 最近事件原样保留
        for (int i = cut; i < arr.length(); i++) {
            Object o = arr.opt(i);
            if (o != null) out.put(o);
        }
        // 用 out 覆盖原数组内容
        while (arr.length() > 0) arr.remove(0);
        for (int i = 0; i < out.length(); i++) arr.put(out.opt(i));
    }

    /** 不依赖 java.time（minSdk 26），用 UTC 毫秒算当天起点，仅做分组键，不涉及本地时区语义。 */
    private static String dayKey(long ts) {
        long d = Math.floorDiv(ts, 86400000L);
        return String.valueOf(d);
    }

    private static long dayStart(String dayKey) {
        try {
            return Math.multiplyExact(Long.parseLong(dayKey), 86400000L);
        } catch (Throwable t) {
            return 0L;
        }
    }

    private static void sortByTs(JSONArray arr) {
        List<JSONObject> list = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) list.add(o);
        }
        Collections.sort(list, new Comparator<JSONObject>() {
            @Override public int compare(JSONObject a, JSONObject b) {
                return Long.compare(a.optLong("ts"), b.optLong("ts"));
            }
        });
        while (arr.length() > 0) arr.remove(0);
        for (JSONObject o : list) arr.put(o);
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
