package com.mineways.perf;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 把 {@link PerfProbe} 的采样结果整理成「基线 / 复测 / 差值」三列。
 *
 * <p>为什么要有这个类：本项目过去的性能结论都是「感觉快了」「编译过了」，
 * 没有可复核的数字。凡是改动声称提升了性能，必须在这里给出同口径对比，
 * 否则一律按未完成处理。
 *
 * <p>纯 Java，可在 JVM 基准里直接调用，也可在关于页/日志里生成文本。
 */
public final class PerfReport {

    private PerfReport() {
    }

    /**
     * 生成 Markdown 三列表。
     *
     * @param title      表格标题
     * @param baselineMs 基线：key → p95 毫秒。缺失的 key 会在表格里标「无基线」
     * @param note       表尾说明，可为空
     */
    public static String markdown(String title, Map<String, Double> baselineMs, String note) {
        Map<String, Double> base = baselineMs == null
                ? new LinkedHashMap<String, Double>() : baselineMs;
        List<PerfProbe.Snapshot> now = PerfProbe.snapshot();

        StringBuilder sb = new StringBuilder(1024);
        sb.append("### ").append(title).append("\n\n");
        sb.append("| 指标 | 基线 p95 (ms) | 复测 p95 (ms) | 差值 | 样本 |\n");
        sb.append("| --- | ---: | ---: | ---: | ---: |\n");

        java.util.Set<String> keys = new java.util.LinkedHashSet<>();
        keys.addAll(base.keySet());
        for (PerfProbe.Snapshot s : now) {
            keys.add(s.key);
        }
        for (String key : keys) {
            PerfProbe.Snapshot s = find(now, key);
            Double b = base.get(key);
            String baseCell = b == null ? "无基线" : fmt(b);
            String nowCell = s == null ? "未采集" : fmt(s.p95Ms);
            String diffCell;
            if (b == null || s == null || b <= 0) {
                diffCell = "—";
            } else {
                double pct = (s.p95Ms - b) / b * 100.0;
                diffCell = String.format(Locale.US, "%+.1f%%", pct);
            }
            String nCell = s == null ? "0" : String.valueOf(s.n);
            sb.append("| ").append(key).append(" | ").append(baseCell)
                    .append(" | ").append(nowCell)
                    .append(" | ").append(diffCell)
                    .append(" | ").append(nCell).append(" |\n");
        }

        Map<String, Long> counters = PerfProbe.counters();
        if (!counters.isEmpty()) {
            sb.append("\n| 计数指标 | 值 |\n| --- | ---: |\n");
            for (Map.Entry<String, Long> e : counters.entrySet()) {
                sb.append("| ").append(e.getKey()).append(" | ").append(e.getValue()).append(" |\n");
            }
        }

        if (note != null && !note.isEmpty()) {
            sb.append("\n> ").append(note).append("\n");
        }
        return sb.toString();
    }

    /**
     * 单行判定：当前 p95 是否达到目标（越小越好）。
     * 没有样本时返回 false —— 「没测」不能算「达标」。
     */
    public static boolean meets(String key, double targetP95Ms) {
        PerfProbe.Snapshot s = find(PerfProbe.snapshot(), key);
        return s != null && s.p95Ms <= targetP95Ms;
    }

    /** 当前 p95；没有样本返回 -1。 */
    public static double p95(String key) {
        PerfProbe.Snapshot s = find(PerfProbe.snapshot(), key);
        return s == null ? -1 : s.p95Ms;
    }

    /** 差值百分比；缺任一侧返回 {@link Double#NaN}。 */
    public static double deltaPercent(double baseline, double current) {
        if (baseline <= 0) {
            return Double.NaN;
        }
        return (current - baseline) / baseline * 100.0;
    }

    private static PerfProbe.Snapshot find(List<PerfProbe.Snapshot> list, String key) {
        for (PerfProbe.Snapshot s : list) {
            if (s.key.equals(key)) {
                return s;
            }
        }
        return null;
    }

    private static String fmt(double v) {
        return String.format(Locale.US, "%.3f", v);
    }
}
