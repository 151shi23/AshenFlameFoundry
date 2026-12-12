package com.mineways.perf;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * 统一性能打点。
 *
 * <p>这个类刻意做成<b>纯 Java、零 Android 依赖</b>：同一份代码既能在 App 里计时，
 * 也能被 JVM 单测/基准直接调用 —— 这个项目的历史教训是「手机上测不了的东西，
 * 就等于没测」，所以测量工具本身必须先能被无设备环境验证。
 *
 * <p>设计约束：
 * <ul>
 *   <li><b>关掉时零开销</b>：{@link #setEnabled(boolean)} 为 false 时，
 *       {@code begin/end/count} 只读一个 volatile 布尔就返回，不建对象、不拿锁。</li>
 *   <li><b>环形缓冲</b>：每个 key 只留最近 {@value #CAPACITY} 个样本，
 *       防止「跑一整天把内存吃光」。统计只看这段窗口，正好用于调优与回归。</li>
 *   <li><b>线程安全但不做全局锁</b>：每个 key 一把自己的锁，绘制线程打点不会拖住后台线程。</li>
 *   <li><b>可嵌套</b>：同一个 key 允许递归 {@code begin/end}，用线程内栈配对；
 *       {@code end} 从栈顶往下找最近一个同名帧，找不到就静默忽略（打点绝不抛异常）。</li>
 * </ul>
 *
 * <p>开关来源（优先级从高到低）：
 * <ol>
 *   <li>{@link #setEnabled(boolean)} —— App 内由调试菜单/云控打开；</li>
 *   <li>JVM 系统属性 {@code -Dmw.perf=true} —— 桌面基准用；</li>
 *   <li>默认关闭。</li>
 * </ol>
 *
 * <p>典型用法：
 * <pre>
 * PerfProbe.setEnabled(true);
 * PerfProbe.begin("export.obj");
 * ... 工作 ...
 * PerfProbe.end("export.obj");
 * PerfProbe.count("export.blocks", blocks);
 * String json = PerfProbe.snapshotJson();
 * </pre>
 */
public final class PerfProbe {

    /** 每个 key 保留的样本数。512 足够算 p95，又不会让常驻内存超过几十 KB。 */
    public static final int CAPACITY = 512;

    private static volatile boolean enabled = Boolean.getBoolean("mw.perf");

    private static final ConcurrentHashMap<String, Series> SERIES = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, LongAdder> COUNTERS = new ConcurrentHashMap<>();

    private PerfProbe() {
    }

    /** 打开/关闭打点。关闭时所有方法立即返回，已有的统计不会被清空。 */
    public static void setEnabled(boolean on) {
        enabled = on;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    /** 开始一段计时。与 {@link #end(String)} 必须成对；未配对时 end 会被忽略。 */
    public static void begin(String key) {
        if (!enabled || key == null) {
            return;
        }
        try {
            frames().push(new Frame(key, System.nanoTime()));
        } catch (Throwable ignored) {
            // 打点工具绝不影响业务
        }
    }

    /** 结束一段计时，把耗时记进环形缓冲。 */
    public static void end(String key) {
        if (!enabled || key == null) {
            return;
        }
        try {
            ArrayDeque<Frame> stack = frames();
            Iterator<Frame> it = stack.iterator();
            Frame hit = null;
            while (it.hasNext()) {
                Frame f = it.next();
                if (key.equals(f.key)) {
                    hit = f;
                    it.remove();
                    break;
                }
            }
            if (hit == null) {
                return;
            }
            long elapsed = System.nanoTime() - hit.startNs;
            if (elapsed >= 0) {
                series(key).record(elapsed);
            }
        } catch (Throwable ignored) {
        }
    }

    /** 计数型指标：像素数、方块数、绘制次数、对象分配次数等。 */
    public static void count(String key, long value) {
        if (!enabled || key == null) {
            return;
        }
        try {
            COUNTERS.computeIfAbsent(key, k -> new LongAdder()).add(value);
        } catch (Throwable ignored) {
        }
    }

    /** 当前计数。未开启或从未记录时返回 0。 */
    public static long counter(String key) {
        LongAdder adder = COUNTERS.get(key);
        return adder == null ? 0L : adder.sum();
    }

    /** 取所有计时序列的快照，按 key 字典序。 */
    public static List<Snapshot> snapshot() {
        List<Snapshot> out = new ArrayList<>(SERIES.size());
        for (Map.Entry<String, Series> e : SERIES.entrySet()) {
            Snapshot s = e.getValue().snapshot(e.getKey());
            if (s != null) {
                out.add(s);
            }
        }
        Collections.sort(out, new Comparator<Snapshot>() {
            @Override
            public int compare(Snapshot a, Snapshot b) {
                return a.key.compareTo(b.key);
            }
        });
        return out;
    }

    /** 取所有计数的快照（只读视图）。 */
    public static Map<String, Long> counters() {
        Map<String, Long> out = new java.util.LinkedHashMap<>();
        List<String> keys = new ArrayList<>(COUNTERS.keySet());
        Collections.sort(keys);
        for (String k : keys) {
            out.put(k, COUNTERS.get(k).sum());
        }
        return out;
    }

    /**
     * 导出 JSON，供日志、关于页与 ADB 抓取使用。
     * 手写序列化：不依赖 org.json，JVM 侧才能直接跑；字段名固定，便于脚本解析。
     */
    public static String snapshotJson() {
        StringBuilder sb = new StringBuilder(512);
        sb.append("{\"enabled\":").append(enabled).append(",\"timings\":[");
        List<Snapshot> list = snapshot();
        for (int i = 0; i < list.size(); i++) {
            Snapshot s = list.get(i);
            if (i > 0) {
                sb.append(',');
            }
            sb.append("{\"key\":\"").append(escape(s.key)).append('"')
                    .append(",\"n\":").append(s.n)
                    .append(",\"p50Ms\":").append(fmt(s.p50Ms))
                    .append(",\"p95Ms\":").append(fmt(s.p95Ms))
                    .append(",\"maxMs\":").append(fmt(s.maxMs))
                    .append(",\"meanMs\":").append(fmt(s.meanMs))
                    .append('}');
        }
        sb.append("],\"counters\":{");
        Map<String, Long> c = counters();
        boolean first = true;
        for (Map.Entry<String, Long> e : c.entrySet()) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            sb.append('"').append(escape(e.getKey())).append("\":").append(e.getValue());
        }
        sb.append("}}");
        return sb.toString();
    }

    /** 人类可读的一行摘要，用于 logcat / 关于页。 */
    public static String summaryLine() {
        List<Snapshot> list = snapshot();
        if (list.isEmpty() && COUNTERS.isEmpty()) {
            return "perf: (no samples)";
        }
        StringBuilder sb = new StringBuilder("perf:");
        for (Snapshot s : list) {
            sb.append(' ').append(s.key).append(" p95=").append(fmt(s.p95Ms)).append("ms");
        }
        for (Map.Entry<String, Long> e : counters().entrySet()) {
            sb.append(' ').append(e.getKey()).append('=').append(e.getValue());
        }
        return sb.toString();
    }

    /** 清空所有计时与计数。用于基线复测前归零。 */
    public static void reset() {
        SERIES.clear();
        COUNTERS.clear();
        STACKS.remove();
    }

    // ------------------------------------------------------------------ 内部实现

    private static final ThreadLocal<ArrayDeque<Frame>> STACKS =
            new ThreadLocal<ArrayDeque<Frame>>() {
                @Override
                protected ArrayDeque<Frame> initialValue() {
                    return new ArrayDeque<>();
                }
            };

    private static ArrayDeque<Frame> frames() {
        return STACKS.get();
    }

    private static Series series(String key) {
        Series s = SERIES.get(key);
        if (s != null) {
            return s;
        }
        Series created = new Series();
        Series prev = SERIES.putIfAbsent(key, created);
        return prev != null ? prev : created;
    }

    private static final class Frame {
        final String key;
        final long startNs;

        Frame(String key, long startNs) {
            this.key = key;
            this.startNs = startNs;
        }
    }

    private static final class Series {
        private final long[] ring = new long[CAPACITY];
        private int size;
        private int next;

        synchronized void record(long ns) {
            ring[next] = ns;
            next = (next + 1) % CAPACITY;
            if (size < CAPACITY) {
                size++;
            }
        }

        synchronized Snapshot snapshot(String key) {
            if (size == 0) {
                return null;
            }
            long[] copy = new long[size];
            System.arraycopy(ring, 0, copy, 0, size);
            java.util.Arrays.sort(copy);
            double mean = 0;
            for (long v : copy) {
                mean += v;
            }
            mean /= copy.length;
            return new Snapshot(key, copy.length,
                    toMs(percentile(copy, 0.50)),
                    toMs(percentile(copy, 0.95)),
                    toMs(copy[copy.length - 1]),
                    toMs(mean));
        }
    }

    private static double percentile(long[] sorted, double p) {
        int idx = (int) Math.floor(p * (sorted.length - 1));
        if (idx < 0) {
            idx = 0;
        }
        if (idx >= sorted.length) {
            idx = sorted.length - 1;
        }
        return sorted[idx];
    }

    private static double toMs(double ns) {
        return ns / 1_000_000.0;
    }

    private static String fmt(double v) {
        return String.format(Locale.US, "%.3f", v);
    }

    private static String escape(String s) {
        StringBuilder b = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': b.append("\\\""); break;
                case '\\': b.append("\\\\"); break;
                case '\n': b.append("\\n"); break;
                case '\r': b.append("\\r"); break;
                case '\t': b.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        b.append(String.format(Locale.US, "\\u%04x", (int) c));
                    } else {
                        b.append(c);
                    }
            }
        }
        return b.toString();
    }

    /** 单条计时序列的统计结果（单位毫秒）。 */
    public static final class Snapshot {
        public final String key;
        public final int n;
        public final double p50Ms;
        public final double p95Ms;
        public final double maxMs;
        public final double meanMs;

        Snapshot(String key, int n, double p50Ms, double p95Ms, double maxMs, double meanMs) {
            this.key = key;
            this.n = n;
            this.p50Ms = p50Ms;
            this.p95Ms = p95Ms;
            this.maxMs = maxMs;
            this.meanMs = meanMs;
        }

        @Override
        public String toString() {
            return String.format(Locale.US, "%s n=%d p50=%.3f p95=%.3f max=%.3f mean=%.3f",
                    key, n, p50Ms, p95Ms, maxMs, meanMs);
        }
    }
}
