package com.mineways.magicloader;

import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Bedrock C++ 层日志抓取。
 *
 * <p>为什么需要它：XAL 授权链的触发点在 native。Java 侧打点已经证明
 * {@code initializeLibHttpClient} / {@code initializeXboxLive} 从未被调用，
 * 也就是 native 主动跳过了整个服务的初始化。跳过原因是 C++ 判定的，
 * 只会出现在 logcat 的 {@code MinecraftPE} / {@code AppPlatform} 等 tag 里。
 *
 * <p>可行性：现代 Android 的 logd 允许进程读取<strong>同 UID</strong> 的日志，
 * {@code :game} 与主进程同属 com.mineways，所以在自检页里直接 exec
 * {@code logcat -d} 就能拿到游戏自己的原生日志，不依赖电脑、不需要 root。
 */
public final class NativeLog {

    private static final String TAG = "MwNativeLog";
    private static final String FULL_NAME = "native_full.log";
    private static final String FILTER_NAME = "native_trace.log";
    /** {@code :game} 进程自己抓自己那份。诊断页优先读它，因为它是 100% 精确的。 */
    private static final String SELF_NAME = "native_self.log";

    private NativeLog() {
    }

    /** 抓一次 logcat，全量写 FULL_NAME，聚焦过滤写 FILTER_NAME，返回过滤后的文本。 */
    public static String capture() {
        String raw = exec();
        if (raw == null) {
            return "（logcat 读取失败：系统拒绝，或设备不允许读自身日志）";
        }
        write(FULL_NAME, raw);
        String filtered = filter(raw);
        write(FILTER_NAME, filtered);
        return filtered;
    }

    /**
     * 在 {@code :game} 进程里抓<strong>本进程</strong>的日志。
     *
     * <p>为什么必须有这个：诊断页跑在主进程 {@code com.mineways}，它调 {@link #capture()}
     * 只能用 {@code --uid=<uid>}，而同一个 UID 下还活着主进程、死掉的历史进程、
     * 以及上一次崩溃的 FATAL EXCEPTION 堆栈。k 轮就是这么翻车的——保留的 418 行里
     * 有 300 多行是 12:27 的 WebKitWebViewController 和 15:02 的 VerifyError，
     * 真正属于本次启动的 {@code Minecraft:} 行被挤到几乎看不见。
     *
     * <p>{@code --pid=<self>} 把范围压到「此刻这一个进程」，历史崩溃一行都进不来。
     * 由 {@link XalWatch} 的巡检线程定时调用，落盘 {@code native_self.log}，
     * 诊断页直接读文件，连按钮都不用点。
     */
    public static String captureSelf() {
        int pid = 0;
        try {
            pid = android.os.Process.myPid();
        } catch (Throwable ignored) {
        }
        String raw = null;
        if (pid > 0) {
            raw = run(new String[]{"/system/bin/logcat", "-d", "--pid=" + pid, "-t", "8000"});
        }
        if (raw == null || raw.length() == 0) {
            // 个别 ROM 的 logcat 不认 --pid，退回 UID 级（会掺历史，总比没有强）。
            raw = execUid();
        }
        if (raw == null) return null;
        String filtered = filter(raw);
        write(SELF_NAME, filtered);
        return filtered;
    }

    /** 自检页用：直接读上次抓取的结果，不做 exec，避免每次刷新都卡。 */
    public static String lastCapture() {
        String text = read(SELF_NAME);
        if (text != null && text.length() > 0) return text;
        text = read(FILTER_NAME);
        if (text == null || text.length() == 0) {
            return "（还没抓取过原生日志：:game 里的巡检线程每 25s 自动抓一次，"
                    + "启动游戏后稍等再看；也可以点上方「抓取原生日志」手动抓一次）";
        }
        return text;
    }

    public static boolean hasCapture() {
        File d = dir();
        if (d == null) return false;
        File f = new File(d, SELF_NAME);
        if (f.isFile() && f.length() > 0) return true;
        f = new File(d, FILTER_NAME);
        return f.isFile() && f.length() > 0;
    }

    private static String exec() {
        String out = execUid();
        if (out != null && out.length() > 0) return out;
        // 兜底：个别 ROM 的 logcat 不认 --uid，退回全量再过滤。
        return execAll();
    }

    /**
     * 只抓<strong>本应用 UID</strong> 的日志。
     *
     * <p>这是本轮最关键的一处修正。原实现是 {@code logcat -d -t 30000}，
     * 拉的是<b>全系统</b>缓冲区——MIUI 这类机器上系统进程每秒刷几十行，
     * 30000 行可能只覆盖几秒，而且 {@code Minecraft} 这个 tag 的行既不含
     * 白名单关键字、又常常排不进尾巴，于是 Bedrock 自己输出的授权报错
     * <strong>从来没被记录下来过</strong>。
     *
     * <p>{@code --uid} 只保留 com.mineways（主进程 + :game）的日志，
     * 噪声直接少一个数量级，同样的行数能覆盖长得多的时间窗口。
     */
    private static String execUid() {
        int uid = 0;
        try {
            uid = android.os.Process.myUid();
        } catch (Throwable ignored) {
        }
        if (uid <= 0) return null;
        return run(new String[]{"/system/bin/logcat", "-d", "--uid=" + uid, "-t", "40000"});
    }

    private static String execAll() {
        return run(new String[]{"/system/bin/logcat", "-d", "-t", "40000"});
    }

    private static String run(String[] cmd) {
        Process process = null;
        try {
            process = new ProcessBuilder(cmd)
                    .redirectErrorStream(true)
                    .start();
            StringBuilder sb = new StringBuilder(64 * 1024);
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
            reader.close();
            process.waitFor();
            return sb.toString();
        } catch (Throwable t) {
            Log.w(TAG, "logcat 读取失败: " + cmd[cmd.length - 1], t);
            return null;
        } finally {
            if (process != null) {
                try {
                    process.destroy();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /**
     * 只保留和「Xbox Live / XAL / libHttpClient / 引擎初始化」相关的行。
     *
     * <p>上一版有两个问题，都会把关键证据滤掉：
     * <ol>
     *   <li>只按关键字匹配，{@code Minecraft} tag 的普通行（引擎自己打的进度、
     *       错误码、状态机迁移）一条都进不来；</li>
     *   <li>尾部只留 250 行，长一点的启动过程里前半段全丢。</li>
     * </ol>
     * 现在改为「<b>tag 白名单 + 关键字 + 显式屏蔽噪声</b>」三级判定，
     * 并且 Bedrock 自己那批 tag（Minecraft / libHttpClient / XAL / PlayFab /
     * Xbox / TCUI）<b>无条件全留</b>。
     */
    private static String filter(String raw) {
        String[] lines = raw.split("\n");

        // ── 第一级：tag 黑名单。命中即丢弃，优先级最高 ──────────────────
        // 上一版的致命缺陷是反过来做的：靠 "failed"/"error"/"denied"/"disconnect"
        // 这类通用词去「捞」有用的行，结果 AdrenoVK 的 2000 行
        // "Shader compilation failed / Pipeline create failed" 全部命中 "failed"，
        // 把 400 行窗口占满，真正的 Minecraft 授权行一条都进不来。
        String[] dropTags = {
                "adrenovk-0", "adreno", "bufferqueueproducer", "bufferqueueconsumer",
                "surface", "miuiinput", "chromium", "cr_awcontents", "cr_sparechildconn",
                "libc", "nativeloader", "audiostreambuilder", "audiotrack",
                "libprocessgroup", "hwui", "renderthread", "skia", "contentcatcher",
                "miresource", "webviewfactory", "forcedarkhelperstubimpl",
                "shizukuprovider", "desktopexperienceflags", "mi-prerender",
                "settingtrigger", "splineoverscroller",
                "openglrenderer", "chatty", "dalvikvm", "ziparchive",
                "inputmethodmanager", "autofillmanager", "windowmanager",
                "inputdispatcher", "inputmanager", "activitytaskmanager",
                "m.mineways", "m.mineways:game", "webviewscroll", "miui.os",
        };
        // ── 第二级：tag 白名单。命中即全留，不做任何关键字判定 ─────────
        // Bedrock / 授权栈 / 本项目的诊断 tag。凡这些 tag 的行，无论内容是什么都进来。
        String[] keepTags = {
                "minecraft", "minecraftpe", "libhttpclient", "httpclient",
                "xal", "playfab", "xboxtcui", "appplatform", "fzul",
                "mwxaljava", "mwxal", "mwsig", "mwprobe", "mwnativelog",
                "mwthreaddump", "jnihelperimpl", "magicloader", "magichost",
                "xbox", "xboxlive", "msal", "signin", "braze", "androidruntime",
                // requestIntegrityToken 的失败分支固定打 Log.e("Integrity", "Failed to retrieve
                // integrity token result: " + msg)。这条是「native 是否卡在完整性校验」的
                // 唯一直接证据，之前因为 tag 不在白名单而整条被滤掉。
                "integrity", "playcore", "playintegrity", "play games",
                // l 轮的日志里 system.err 出现了 92 次，却一条都没进「命中明细」——
                // 因为它被写在黑名单里。Java 侧的异常栈（含 native 回调抛出的、
                // PlayIntegrity 失败抛出的）全部走 System.err，这是纯 Java 层的
                // 唯一出口，把它当噪声丢掉等于主动闭眼。PlayGames 的固定噪声
                // 已经由下面的 noiseText 精确剔除，不需要整条通道关掉。
                "system.err", "system.out",
        };
        // ── 第三级：强特征关键字。只留真正有辨识度的，不要通用词 ───────
        String[] keys = {
                "xboxlive", "xsts", "xuid", "msa", "signin", "sign-in",
                "oauth", "oidc", "franchise", "minecraft-services", "minecraft.net",
                "entitlement", "siwe", "jwk", "jws", "jwt", "private_key_jwt",
                "access_token", "refresh_token", "integrity", "tcui", "titleid", "scid",
                "well-known", "session/start", "playfabapi", "netherne",
        };
        // 已知、量极大且确认无价值的具体文案（PlayGames 未初始化会刷上百行）。
        String[] noiseText = {
                "playgamessdk has not been initialized",
                "at com.google.android.gms.common.internal.preconditions",
                "at com.google.android.gms.internal.games_v2",
                "at com.google.android.gms.games.playgames",
        };

        List<String> kept = new ArrayList<>();
        java.util.LinkedHashMap<String, Integer> tagStat = new java.util.LinkedHashMap<>();
        int dropped = 0;

        for (String line : lines) {
            if (line.length() == 0) continue;
            String tag = tagOf(line);
            String statKey = tag == null ? "(续行)" : tag;
            Integer c = tagStat.get(statKey);
            tagStat.put(statKey, c == null ? 1 : c + 1);

            String lower = line.toLowerCase(Locale.US);
            boolean drop = false;
            if (tag != null) {
                for (String t : dropTags) {
                    if (tag.equals(t)) {
                        drop = true;
                        break;
                    }
                }
            }
            if (!drop) {
                for (String n : noiseText) {
                    if (lower.contains(n)) {
                        drop = true;
                        break;
                    }
                }
            }
            if (drop) {
                dropped++;
                continue;
            }

            boolean hit = false;
            if (tag != null) {
                for (String t : keepTags) {
                    if (tag.equals(t)) {
                        hit = true;
                        break;
                    }
                }
            }
            if (!hit) {
                for (String k : keys) {
                    if (lower.contains(k)) {
                        hit = true;
                        break;
                    }
                }
            }
            if (hit) kept.add(line);
        }

        // 覆盖率证明：把「原始日志里出现过哪些 tag、各多少行」摆在头部。
        // 这样下一次如果 Minecraft 相关证据仍然缺席，可以直接确认是「通道没采到」
        // 而不是「事件没发生」——第 i 轮就是栽在分不清这两者上。
        StringBuilder sb = new StringBuilder(64 * 1024);
        sb.append("原始 ").append(lines.length).append(" 行；丢弃 ").append(dropped)
                .append(" 行（黑名单 tag / 已知噪声）；保留 ").append(kept.size()).append(" 行\n");
        sb.append("── tag 覆盖（原始日志出现频次，降序前 24）──\n");
        List<java.util.Map.Entry<String, Integer>> entries = new ArrayList<>(tagStat.entrySet());
        java.util.Collections.sort(entries, new java.util.Comparator<java.util.Map.Entry<String, Integer>>() {
            @Override
            public int compare(java.util.Map.Entry<String, Integer> a, java.util.Map.Entry<String, Integer> b) {
                return b.getValue() - a.getValue();
            }
        });
        int shown = 0;
        for (java.util.Map.Entry<String, Integer> e : entries) {
            if (shown++ >= 24) break;
            sb.append("  ").append(e.getKey()).append(" × ").append(e.getValue());
            sb.append(isKeep(e.getKey(), keepTags) ? "  [保留通道]" : "");
            sb.append('\n');
        }
        sb.append("── 命中明细（本次进程 pid=").append(myPid()).append("；共 ")
                .append(kept.size()).append(" 行）──\n");

        // 历史版本只留「最后 800 行」。k 轮发现这个策略会把启动阶段的
        // Minecraft 引擎行全部挤掉（因为后面跟着一堆 GMS 噪声），
        // 而认证链的关键行恰恰都在启动阶段。改成「前段优先 + 尾部补充」。
        if (kept.size() <= 1000) {
            for (String line : kept) sb.append(line).append('\n');
        } else {
            int head = 700;
            int tail = 300;
            for (int i = 0; i < head; i++) sb.append(kept.get(i)).append('\n');
            sb.append("…（中间 ").append(kept.size() - head - tail).append(" 行已省略）\n");
            for (int i = kept.size() - tail; i < kept.size(); i++) sb.append(kept.get(i)).append('\n');
        }
        return sb.toString();
    }

    private static int myPid() {
        try {
            return android.os.Process.myPid();
        } catch (Throwable t) {
            return -1;
        }
    }

    private static boolean isKeep(String tag, String[] keepTags) {
        for (String t : keepTags) {
            if (t.equals(tag)) return true;
        }
        return false;
    }

    /**
     * 从 threadtime 格式的一行里取出 tag：
     * {@code 12-01 19:59:22.190  25061 25100 I Minecraft : msg} → {@code minecraft}。
     * 取不到返回 null（例如续行堆栈），由关键字规则兜底。
     */
    private static String tagOf(String line) {
        try {
            int i = 0;
            int n = line.length();
            // 跳过 date、time、pid、tid
            for (int field = 0; field < 4; field++) {
                while (i < n && line.charAt(i) == ' ') i++;
                while (i < n && line.charAt(i) != ' ') i++;
            }
            while (i < n && line.charAt(i) == ' ') i++;
            // 级别字母
            if (i >= n) return null;
            i++;
            while (i < n && line.charAt(i) == ' ') i++;
            int start = i;
            while (i < n && line.charAt(i) != ':' && line.charAt(i) != ' ') i++;
            if (i <= start) return null;
            return line.substring(start, i).toLowerCase(Locale.US);
        } catch (Throwable t) {
            return null;
        }
    }

    private static void write(String name, String text) {
        File dir = dir();
        if (dir == null) return;
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(new File(dir, name), false);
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
        File dir = dir();
        if (dir == null) return null;
        File f = new File(dir, name);
        if (!f.isFile()) return null;
        try {
            byte[] buf = new byte[(int) f.length()];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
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
        for (String path : candidates) {
            File f = new File(path);
            if (f.isDirectory()) return f;
        }
        return null;
    }
}
