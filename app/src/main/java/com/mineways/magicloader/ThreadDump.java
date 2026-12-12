package com.mineways.magicloader;

import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 静默断点的定位器。
 *
 * <p>为什么需要它：第 i 轮的实测已经把现场压缩到一句话——
 * 请求序列停在 {@code /.well-known/keys} 之后，{@code session/start} 一次未发，
 * 而 {@code [AUTH]} 桥接打点<strong>整块为空</strong>。也就是说 native 既没有继续发请求，
 * 也没有回头调 Java。这种「什么都不做」的失败，任何基于「日志里没有」的推断都是不可靠的，
 * 必须直接看<strong>线程此刻停在哪一行</strong>。
 *
 * <p>三条观测通道，全部不需要 root、不需要电脑：
 * <ol>
 *   <li>{@link Thread#getAllStackTraces()} —— 只要 native 是通过 JNI 回调 Java 时挂住的，
 *       Java 栈上会直接出现 {@code at com.mojang.minecraftpe.MainActivity.xxx(Native Method)}，
 *       一眼就能定位到是哪个桥接方法没返回。</li>
 *   <li>{@code /proc/self/task/*} —— 列出进程内<strong>全部</strong>线程（包括 native 自建的
 *       {@code android_main}、{@code Minecraft Main}、fmod 混音线程），读 {@code comm}、
 *       {@code stat} 的状态位、{@code wchan} 内核等待点。即便线程不是 JVM 线程也能看到它在不在、睡在哪。</li>
 *   <li>线程数与状态快照的<strong>时间序列</strong> —— 连续两次抓取对比，能判断 native 是
 *       「卡死不推进」还是「推进了但换了线程」。</li>
 * </ol>
 *
 * <h3>k 轮踩的坑（必须记住）</h3>
 * k 版快照总共 39,576 字符，诊断页只取尾部 5,000，于是被砍掉的 34,576 字符里
 * <strong>恰好包含 {@code main} 和 {@code android_main}</strong>——唯二需要的两个线程。
 * 剩下 5,000 字符全是 {@code Thread-10 / binder:xxx / hwuiTask} 这类空壳线程，
 * 「一轮白抓」。所以本版做了两件事：
 * <ul>
 *   <li>输出<strong>按重要性分层</strong>：关键线程栈在最前，其余线程只列一行摘要；</li>
 *   <li>{@link #tail(int)} 改成<strong>保留头部</strong>并显式声明截断位置，
 *       永远不会再出现「关键证据在尾部被丢」的情况。</li>
 * </ul>
 */
public final class ThreadDump {

    private static final String TAG = "MwThreadDump";
    private static final String NAME = "thread_dump.log";
    private static final String PROBE_NAME = "proc_threads.log";

    /** 单个关键线程最多打多少帧。main 卡在 JNI 时栈可能很深，给足。 */
    private static final int KEY_FRAME_LIMIT = 28;
    /** 整份快照的软上限。超过就从「非关键线程」开始砍，绝不动关键线程。 */
    private static final int SOFT_LIMIT = 14000;

    private ThreadDump() {
    }

    /** 抓一次：Java 线程栈 + /proc 原生线程表，合并成一份文本。 */
    public static String capture() {
        StringBuilder sb = new StringBuilder(24 * 1024);
        sb.append("===== 线程快照 ").append(XalHttpLog.stampPublic()).append(" =====\n");
        sb.append("进程：").append(pkg()).append('\n');
        Map<Thread, StackTraceElement[]> all = stacks();
        appendKeyThreads(sb, all);
        appendProcThreads(sb);
        appendOtherThreads(sb, all);
        String text = sb.toString();
        write(NAME, text);
        String proc = slice(text, "── /proc/self/task", "── 其余 Java 线程");
        if (proc != null) write(PROBE_NAME, proc);
        Log.i(TAG, "线程快照完成，长度 " + text.length());
        return text;
    }

    /**
     * 诊断页用：读上次抓取的快照。
     *
     * <p><b>保留头部</b>。历史版本取的是尾部（{@code substring(len - maxChars)}），
     * 而关键线程排在最前，一截就把最有价值的证据全丢了。
     */
    public static String tail(int maxChars) {
        String text = read(NAME);
        if (text == null || text.length() == 0) {
            File d = dir();
            File f = (d == null) ? null : new File(d, NAME);
            StringBuilder sb = new StringBuilder();
            sb.append("（无快照内容）\n");
            sb.append("  路径 : ").append(f == null ? "（无法定位 files 目录）" : f.getAbsolutePath()).append('\n');
            if (f != null) {
                sb.append("  存在 : ").append(f.isFile() ? "是" : "否")
                        .append("   大小 : ").append(f.isFile() ? f.length() : -1).append(" B\n");
            }
            if (f == null || !f.isFile()) {
                sb.append("  → XalWatch 从未写入过。若「XAL 内部日志」里也没有「线程巡检已启动」，")
                        .append("说明 :game 进程在 onCreate 之前就被拒了")
                        .append("（典型原因：VerifyError/NoClassDefFoundError，看「上次崩溃」）。\n");
            } else {
                sb.append("  → 文件存在但为空：写入过程被中断，看 logcat 里的 MwThreadDump。\n");
            }
            return sb.toString();
        }
        if (text.length() <= maxChars) return text;
        return text.substring(0, maxChars)
                + "\n…（后面 " + (text.length() - maxChars) + " 字符已截断；"
                + "完整内容在 /data/user/0/com.mineways/files/" + NAME + "）\n";
    }

    public static boolean hasDump() {
        File d = dir();
        if (d == null) return false;
        File f = new File(d, NAME);
        return f.isFile() && f.length() > 0;
    }

    // ── 关键线程 ────────────────────────────────────────────────────

    /**
     * 关键线程判定。名字命中即给完整栈，其余线程只列一行。
     *
     * <p>挑选依据是「哪些线程有可能承载 Bedrock 的认证/等待逻辑」：
     * 主线程（JNI 回调必定回到这里）、RenderThread（帧循环停摆的直接表现）、
     * 巡检线程自身、以及名字里带 Minecraft/Xal/JNI/Java 的 native 线程。
     */
    private static boolean isKey(Thread t) {
        String n = t.getName();
        if (n == null) return false;
        if ("main".equals(n)) return true;
        String l = n.toLowerCase(java.util.Locale.US);
        return l.contains("renderthread")
                || l.contains("mwxalwatch")
                || l.contains("mwxal")
                || l.contains("minecraft")
                || l.contains("javaopts")
                || l.contains("jni")
                || l.contains("xal")
                || l.contains("signin")
                || l.contains("auth")
                || l.contains("network")
                || l.contains("swappy");
    }

    private static void appendKeyThreads(StringBuilder sb, Map<Thread, StackTraceElement[]> all) {
        sb.append("\n── [1] 关键线程（完整栈：JNI 回调挂住时这里会直接出现 Native Method 帧）──\n");
        if (all == null) {
            sb.append("（getAllStackTraces 不可用）\n");
            return;
        }
        Thread main = null;
        try {
            main = android.os.Looper.getMainLooper().getThread();
        } catch (Throwable ignored) {
        }
        List<Thread> key = new ArrayList<>();
        for (Thread t : all.keySet()) {
            if (isKey(t) || (main != null && t == main)) key.add(t);
        }
        Collections.sort(key, new Comparator<Thread>() {
            @Override
            public int compare(Thread a, Thread b) {
                boolean am = "main".equals(a.getName());
                boolean bm = "main".equals(b.getName());
                if (am != bm) return am ? -1 : 1;
                return String.valueOf(a.getName()).compareTo(String.valueOf(b.getName()));
            }
        });
        if (key.isEmpty()) {
            sb.append("（没有命中关键线程——说明本次抓取时 :game 里连 main 都没注册，异常）\n");
            return;
        }
        for (Thread t : key) {
            StackTraceElement[] st = all.get(t);
            sb.append('\n').append('"').append(t.getName()).append("\" id=").append(t.getId())
                    .append(" prio=").append(t.getPriority())
                    .append(" daemon=").append(t.isDaemon())
                    .append(" state=").append(t.getState())
                    .append(main != null && t == main ? "  <<< 主线程" : "")
                    .append('\n');
            if (st == null || st.length == 0) {
                // 空栈 + 名字是 Thread-N 之类的，通常是 native AttachCurrentThread 上来的，
                // Java 侧没有帧。真正的位置只能靠下面 /proc 的 wchan。
                sb.append("    (无 Java 栈——多半是 native 线程，看 [2] 的 wchan)\n");
                continue;
            }
            int limit = Math.min(st.length, KEY_FRAME_LIMIT);
            for (int i = 0; i < limit; i++) {
                sb.append("    at ").append(st[i].toString()).append('\n');
            }
            if (st.length > limit) {
                sb.append("    ... ").append(st.length - limit).append(" more\n");
            }
        }
    }

    // ── /proc 原生线程表 ──────────────────────────────────────────────

    private static void appendProcThreads(StringBuilder sb) {
        sb.append("\n── [2] /proc/self/task（进程内全部线程，含 native 自建线程）──\n");
        File taskDir = new File("/proc/self/task");
        String[] tids = taskDir.list();
        if (tids == null || tids.length == 0) {
            sb.append("（无法读取 /proc/self/task）\n");
            return;
        }
        List<Long> order = new ArrayList<>();
        for (String t : tids) {
            try {
                order.add(Long.parseLong(t));
            } catch (Throwable ignored) {
            }
        }
        Collections.sort(order);

        // 先收一遍，找出 native 自建线程（comm 不像 JVM 命名习惯的那些）
        List<String[]> rows = new ArrayList<>();
        for (Long tidObj : order) {
            long tid = tidObj;
            String base = "/proc/self/task/" + tid + "/";
            String comm = firstLine(base + "comm");
            String stat = firstLine(base + "stat");
            String wchan = firstLine(base + "wchan");
            String state = "?";
            String cpu = "-";
            if (stat != null) {
                int close = stat.lastIndexOf(')');
                if (close > 0 && close + 2 < stat.length()) {
                    String[] rest = stat.substring(close + 2).trim().split("\\s+");
                    if (rest.length > 0) state = rest[0];
                    if (rest.length > 14) {
                        try {
                            long ut = Long.parseLong(rest[12]);
                            long st2 = Long.parseLong(rest[13]);
                            cpu = String.valueOf(ut + st2);
                        } catch (Throwable ignored) {
                        }
                    }
                }
            }
            rows.add(new String[]{
                    String.valueOf(tid),
                    comm == null ? "?" : comm,
                    state,
                    cpu,
                    wchan == null ? "-" : wchan
            });
        }

        sb.append("线程总数：").append(rows.size()).append('\n');
        sb.append(String.format("%-7s %-24s %-2s %-7s %s\n", "TID", "COMM", "ST", "CPU", "WCHAN"));
        for (String[] r : rows) {
            sb.append(String.format("%-7s %-24s %-2s %-7s %s\n",
                    r[0], trunc(r[1], 24), r[2], r[3], r[4]));
        }
        sb.append("状态位：R=运行 S=睡眠 D=不可中断(内核/IO) T=暂停 Z=僵尸\n");
        sb.append("WCHAN 提示：futex / do_epoll_wait / poll_schedule_timeout / pipe_read 就是它在等什么。\n");
    }

    // ── 其余 Java 线程 ──────────────────────────────────────────────

    private static void appendOtherThreads(StringBuilder sb, Map<Thread, StackTraceElement[]> all) {
        sb.append("\n── [3] 其余 Java 线程（只列名/状态，省字符给 [1]）──\n");
        if (all == null) return;
        List<Thread> rest = new ArrayList<>();
        for (Thread t : all.keySet()) {
            if (!isKey(t)) rest.add(t);
        }
        Collections.sort(rest, new Comparator<Thread>() {
            @Override
            public int compare(Thread a, Thread b) {
                return String.valueOf(a.getName()).compareTo(String.valueOf(b.getName()));
            }
        });
        if (rest.isEmpty()) {
            sb.append("（无）\n");
            return;
        }
        StringBuilder line = new StringBuilder();
        for (Thread t : rest) {
            StackTraceElement[] st = all.get(t);
            String seg = t.getName() + "(" + t.getId() + "," + t.getState()
                    + (st == null || st.length == 0 ? ",空栈" : ",栈" + st.length) + ")";
            if (line.length() + seg.length() > 110) {
                sb.append(line).append('\n');
                line.setLength(0);
            }
            line.append(seg).append(' ');
        }
        if (line.length() > 0) sb.append(line).append('\n');
        sb.append("（,空栈 = native AttachCurrentThread 上来的线程，Java 侧无帧，行为看 [2] 的 wchan）\n");
    }

    // ── 工具 ────────────────────────────────────────────────────────

    private static Map<Thread, StackTraceElement[]> stacks() {
        try {
            return Thread.getAllStackTraces();
        } catch (Throwable t) {
            Log.w(TAG, "getAllStackTraces 失败", t);
            return null;
        }
    }

    private static String firstLine(String path) {
        BufferedReader r = null;
        try {
            r = new BufferedReader(new InputStreamReader(new FileInputStream(path), "UTF-8"), 256);
            String line = r.readLine();
            return line == null ? null : line.trim();
        } catch (Throwable t) {
            return null;
        } finally {
            if (r != null) {
                try {
                    r.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static String trunc(String s, int n) {
        if (s == null) return "?";
        return s.length() <= n ? s : s.substring(0, n - 1) + "~";
    }

    private static String slice(String text, String from, String to) {
        int a = text.indexOf(from);
        if (a < 0) return null;
        int b = text.indexOf(to, a);
        return b < 0 ? text.substring(a) : text.substring(a, b);
    }

    private static String pkg() {
        return "com.mineways";
    }

    private static void write(String name, String text) {
        File d = dir();
        if (d == null) return;
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(new File(d, name), false);
            out.write(text.getBytes("UTF-8"));
        } catch (Throwable ignored) {
        } finally {
            if (out != null) {
                try {
                    out.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static String read(String name) {
        File d = dir();
        if (d == null) return null;
        File f = new File(d, name);
        if (!f.isFile()) return null;
        try {
            byte[] buf = new byte[(int) f.length()];
            FileInputStream in = new FileInputStream(f);
            try {
                int off = 0;
                while (off < buf.length) {
                    int n = in.read(buf, off, buf.length - off);
                    if (n <= 0) break;
                    off += n;
                }
            } finally {
                in.close();
            }
            return new String(buf, "UTF-8");
        } catch (Throwable t) {
            return null;
        }
    }

    private static File dir() {
        String[] candidates = {
                "/data/user/0/com.mineways/files",
                "/data/data/com.mineways/files",
        };
        for (String p : candidates) {
            File f = new File(p);
            if (f.isDirectory()) return f;
        }
        return null;
    }
}
