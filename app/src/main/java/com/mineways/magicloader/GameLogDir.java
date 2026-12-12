package com.mineways.magicloader;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Bedrock（C++ 层）日志目录的兜底创建 + 回报。
 *
 * <p>为什么需要它：k 轮的 logcat 里反复出现
 * {@code Minecraft: NO LOG FILE! - AppPlatform_android::setStorageDirectory ...}。
 * 这句话是 Bedrock 自己的 {@code Log::openFile} 打的——它意味着<strong>文件日志从来没开成功</strong>，
 * 于是所有 INFO 级 DAL 输出（XAL 认证状态机、HTTP 重试、OIDC 各阶段）<strong>没有任何落地</strong>，
 * 只剩下零星几条走 {@code __android_log_print} 的 WARN。
 *
 * <p><b>l 轮暴露的两个自身缺陷（m 轮修掉）：</b>
 * <ol>
 *   <li>{@code ensure()} 跑在 {@code :game} 进程，{@code report()} 跑在主进程，
 *       中间只靠一个 static 字段传递 —— 跨进程不共享，于是诊断页永远显示
 *       「目录状态：（尚未初始化）」。现在改成落盘 {@code files/mw_logdir.txt}。</li>
 *   <li>{@code report()} 会把候选目录里的<em>任意</em>文件当日志贴尾部，
 *       结果贴出来的是启动器自己的 {@code app.log}（GuardLink 那一行），
 *       真正要找的 {@code client-*.log} 是否存在反而看不出来。现在只认
 *       {@code client-*}，其余只列名字和大小。</li>
 * </ol>
 */
public final class GameLogDir {

    private static final String TAG = "MwGameLogDir";
    /** 落盘文件，跨进程传递 ensure() 的实测结果。 */
    private static final String REPORT_NAME = "mw_logdir.txt";

    private static volatile String lastReport = "（本进程尚未执行 ensure）";

    private GameLogDir() {
    }

    /** 幂等。在 {@code HostedGameActivity.onCreate} 里、{@code super.onCreate} 之前调用。 */
    public static void ensure(Context ctx) {
        if (ctx == null) {
            lastReport = "（context 为 null，跳过）";
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (File logs : candidates(ctx)) {
            sb.append(logs.getAbsolutePath()).append(" → ").append(stateOf(logs)).append('\n');
        }
        lastReport = sb.toString();
        Log.i(TAG, "Bedrock 日志目录检查：\n" + lastReport);
        XalHttpLog.trace("Bedrock 日志目录：" + oneLine(lastReport));
        writeReport(ctx, lastReport);
    }

    /**
     * 诊断页用：列出 Bedrock 实际写出来的日志文件，并把最新的那份尾部贴几条。
     *
     * <p>判读：<b>只要这里出现 {@code client-*.log} 并且大小 &gt; 0</b>，
     * 就说明 {@code NO LOG FILE!} 真的被修掉了，下一轮就能拿到完整的认证状态机日志。
     * 若候选目录全都在、可写、却始终没有 {@code client-*}，
     * 那就不是「目录没建」的问题，而是 Bedrock 根本没用这个路径（或者文件日志被编译开关关掉了），
     * 必须换方向——去 {@code libminecraftpe.so} 里反查 {@code NO LOG FILE!} 的调用点。
     */
    public static String report(Context ctx) {
        StringBuilder sb = new StringBuilder();

        // ① :game 进程实测的目录状态（跨进程靠落盘文件传递）
        String persisted = readReport(ctx);
        sb.append("目录状态（由 :game 进程实测后落盘）：\n");
        if (persisted != null && persisted.length() > 0) {
            sb.append(persisted);
        } else {
            sb.append("  （:game 还没跑起来过，或写盘失败）本进程静态值：").append(lastReport).append('\n');
        }

        // ② 逐目录列真实内容
        List<File> clients = new ArrayList<>();
        List<File> others = new ArrayList<>();
        sb.append("实测目录内容：\n");
        for (File logs : candidates(ctx)) {
            File[] fs = logs.listFiles();
            if (fs == null) {
                sb.append("  · ").append(logs.getAbsolutePath()).append("  → 不存在 / 不可读\n");
                continue;
            }
            sb.append("  · ").append(logs.getAbsolutePath())
                    .append("  → ").append(fs.length).append(" 项\n");
            for (File f : fs) {
                if (!f.isFile()) continue;
                if (f.getName().startsWith("client-")) {
                    clients.add(f);
                } else {
                    others.add(f);
                }
            }
        }
        if (!others.isEmpty()) {
            sb.append("  （非 client-* 的文件，不是 Bedrock 日志，只列名不贴内容）：\n");
            Collections.sort(others, byTimeDesc());
            for (int i = 0; i < others.size() && i < 10; i++) {
                File f = others.get(i);
                sb.append("    ").append(f.getName()).append("  ").append(f.length()).append(" B\n");
            }
        }

        if (clients.isEmpty()) {
            sb.append("client-*.log：（无）\n");
            sb.append("  → 目录都建好且可写，但 Bedrock 一个文件都没写。\n");
            sb.append("    结论：NO LOG FILE! 不是「目录不存在」造成的。下一步只能反查 .so 里\n");
            sb.append("    Log::openFile 的调用点，看它到底拼的什么路径 / 被哪个开关短路。\n");
            return sb.toString();
        }

        Collections.sort(clients, byTimeDesc());
        sb.append("client-*.log（按修改时间倒序，共 ").append(clients.size()).append(" 个）：\n");
        for (int i = 0; i < clients.size() && i < 6; i++) {
            File f = clients.get(i);
            sb.append("  ").append(f.getName()).append("  ").append(f.length()).append(" B  ")
                    .append(f.getParent()).append('\n');
        }
        File newest = clients.get(0);
        sb.append("── 最新那份的尾部（").append(newest.getName()).append("）──\n");
        for (String line : tailLines(newest, 160, 8000)) {
            sb.append(line).append('\n');
        }
        return sb.toString();
    }

    /** 诊断页「一键清空并重建」用：返回人类可读的结果。 */
    public static String reset(Context ctx) {
        ensure(ctx);
        return report(ctx);
    }

    // ── 内部 ────────────────────────────────────────────────────────

    private static String stateOf(File logs) {
        try {
            if (logs.isDirectory()) {
                return logs.canWrite() ? "已存在·可写" : "已存在·不可写";
            }
            if (logs.mkdirs()) return "已创建·可写";
            // mkdirs 返回 false 也可能是因为刚被别人建出来了，复查一次
            if (logs.isDirectory() && logs.canWrite()) return "已存在（并发创建）·可写";
            return "创建失败";
        } catch (Throwable t) {
            return "异常：" + t.getClass().getSimpleName();
        }
    }

    /**
     * 候选目录。第四个是 l 轮新增的：
     * Bedrock 日志里出现过 {@code using AppData dir - CurrentFileStoragePath is now
     * '/data/user/0/com.mineways'}（注意：<b>没有</b> {@code /files} 后缀），
     * 说明它算的是应用数据根目录，之前只建 {@code files/logs} 可能整个建错地方。
     */
    private static List<File> candidates(Context ctx) {
        List<File> out = new ArrayList<>();
        try {
            File f = ctx.getFilesDir();
            if (f != null) {
                out.add(new File(f, "logs"));
                File root = f.getParentFile();               // /data/user/0/com.mineways/files -> .../com.mineways
                if (root != null) out.add(new File(root, "logs"));
            }
        } catch (Throwable ignored) {
        }
        try {
            File f = ctx.getExternalFilesDir(null);
            if (f != null) out.add(new File(f, "logs"));
        } catch (Throwable ignored) {
        }
        // 固定路径兜底：即使某个 ROM 的 getExternalFilesDir 返回 null，
        // 这几条也能命中（Bedrock 自己拼的就是绝对路径）。
        String[] fixed = {
                "/storage/emulated/0/Android/data/com.mineways/files/logs",
                "/sdcard/Android/data/com.mineways/files/logs",
        };
        for (String p : fixed) {
            File f = new File(p);
            boolean dup = false;
            for (File e : out) {
                if (e.getAbsolutePath().equals(f.getAbsolutePath())) {
                    dup = true;
                    break;
                }
            }
            if (!dup) out.add(f);
        }
        return out;
    }

    private static Comparator<File> byTimeDesc() {
        return new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return Long.compare(b.lastModified(), a.lastModified());
            }
        };
    }

    private static void writeReport(Context ctx, String text) {
        try {
            File f = new File(ctx.getFilesDir(), REPORT_NAME);
            FileOutputStream os = new FileOutputStream(f, false);
            OutputStreamWriter w = new OutputStreamWriter(os, "UTF-8");
            w.write(text);
            w.close();
        } catch (Throwable t) {
            Log.w(TAG, "目录状态落盘失败", t);
        }
    }

    private static String readReport(Context ctx) {
        FileInputStream in = null;
        try {
            File f = new File(ctx.getFilesDir(), REPORT_NAME);
            if (!f.isFile() || f.length() <= 0) return null;
            byte[] buf = new byte[(int) f.length()];
            in = new FileInputStream(f);
            int n = 0;
            while (n < buf.length) {
                int r = in.read(buf, n, buf.length - n);
                if (r < 0) break;
                n += r;
            }
            return new String(buf, 0, n, "UTF-8");
        } catch (Throwable t) {
            return null;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** 读文件最后 {@code lines} 行，且总量不超过 {@code maxChars}。 */
    private static List<String> tailLines(File f, int lines, int maxChars) {
        List<String> out = new ArrayList<>();
        RandomAccessFile raf = null;
        try {
            long len = f.length();
            int window = (int) Math.min(len, 128 * 1024L);
            if (window <= 0) return out;
            raf = new RandomAccessFile(f, "r");
            raf.seek(len - window);
            byte[] buf = new byte[window];
            raf.readFully(buf);
            String text = new String(buf, "UTF-8");
            String[] arr = text.split("\n");
            int from = Math.max(0, arr.length - lines);
            int total = 0;
            List<String> picked = new ArrayList<>();
            for (int i = arr.length - 1; i >= from; i--) {
                String s = arr[i];
                if (total + s.length() > maxChars) break;
                picked.add(s);
                total += s.length() + 1;
            }
            Collections.reverse(picked);
            out.addAll(picked);
        } catch (Throwable ignored) {
        } finally {
            if (raf != null) {
                try {
                    raf.close();
                } catch (Throwable ignored) {
                }
            }
        }
        return out;
    }

    private static String oneLine(String s) {
        if (s == null) return "";
        String r = s.replace('\n', '；').trim();
        return r.endsWith("；") ? r.substring(0, r.length() - 1) : r;
    }
}
