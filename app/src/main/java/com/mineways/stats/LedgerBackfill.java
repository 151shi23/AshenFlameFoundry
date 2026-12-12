package com.mineways.stats;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;

/**
 * 一次性历史回填：把 App 里已经存在的“行为留痕”折算成 {@link CreationLedger} 的估算事件。
 *
 * <p><b>诚实原则</b>：这些都不是当时真实记录的创作事件，只是从文件时间戳/prompt 推断的种子，
 * 全部以 {@code est=1} 写入，报告 UI 必须标注“估算”。核心指标（模型数/视频数）历史上没有计数，
 * 无法回填，只能从接入本版本起真实累计。
 *
 * <p>只在 {@link #runOnce(Context)} 被调用时执行一次，用 pref 标记防重复。
 * 建议放 App 启动（{@code MinewaysApp.onCreate}）里后台线程调用。
 */
public final class LedgerBackfill {

    private LedgerBackfill() {
    }

    /** 幂等：已回填过直接返回。整个流程吞异常，绝不影响启动。 */
    public static void runOnce(final Context c) {
        if (c == null) return;
        new Thread(() -> {
            try {
                if (CreationLedger.backfillDone(c)) return;
                try { backfillLaunches(c); } catch (Throwable ignored) {}
                try { backfillAiChat(c); } catch (Throwable ignored) {}
                try { backfillPlaza(c); } catch (Throwable ignored) {}
                try { backfillShare(c); } catch (Throwable ignored) {}
                try { backfillWorks(c); } catch (Throwable ignored) {}
                CreationLedger.markBackfillDone(c);
            } catch (Throwable ignored) {
            }
        }, "ledger-backfill").start();
    }

    /** 启动次数 → 一条 install 种子（first_at 作为时间），launches 写进 detail。 */
    private static void backfillLaunches(Context c) {
        android.content.SharedPreferences p =
                c.getSharedPreferences("aff_notice", Context.MODE_PRIVATE);
        long first = p.getLong("first_at", 0);
        int launches = p.getInt("launches", 0);
        if (launches > 0 && first > 0) {
            CreationLedger.record(c, "install", "历史启动 " + launches + " 次（估算起点）",
                    true, first);
        }
    }

    /** AI 聊天带时间戳：每条 assistant 的产出算一次 ai_gen 估算。 */
    private static void backfillAiChat(Context c) {
        File f = new File(c.getApplicationContext().getFilesDir(), "ai/chat.json");
        if (!f.isFile()) return;
        String s = read(f);
        if (s == null || s.isEmpty()) return;
        try {
            JSONArray arr = new JSONArray(s);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                long at = o.optLong("at", 0);
                String role = o.optString("role", "");
                if (at > 0 && "assistant".equals(role)) {
                    CreationLedger.record(c, CreationLedger.K_AI_GEN,
                            "历史 AI 产出（估算）", true, at);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** 广场下载记录（library.json 带 downloaded_at，无上限）。 */
    private static void backfillPlaza(Context c) {
        File f = new File(c.getApplicationContext().getFilesDir(), "plaza/library.json");
        if (!f.isFile()) return;
        String s = read(f);
        if (s == null || s.isEmpty()) return;
        try {
            JSONArray arr = new JSONArray(s);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                long at = o.optLong("downloaded_at", 0);
                if (at > 0) {
                    CreationLedger.record(c, CreationLedger.K_PLAZA_DL,
                            "历史资源：" + o.optString("title", ""), true, at);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** 分享码历史（share_box.history，KEEP=20，ts 为秒）。 */
    private static void backfillShare(Context c) {
        android.content.SharedPreferences p =
                c.getSharedPreferences("share_box", Context.MODE_PRIVATE);
        String raw = p.getString("history", "[]");
        if (raw == null || raw.isEmpty()) return;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                long ts = o.optLong("ts", 0) * 1000L;
                if (ts > 0 && "gen".equals(o.optString("kind"))) {
                    CreationLedger.record(c, CreationLedger.K_SHARE,
                            "历史分享码（估算）", true, ts);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * 作品文件 mtime：扫描已知的导出/作品目录，把文件最后修改时间当导出时间。
     * 只做“按天×kind”的去重（backfill 内部保证），避免一个目录几百个文件刷爆账本。
     */
    private static void backfillWorks(Context c) {
        File root = c.getApplicationContext().getExternalFilesDir(null);
        if (root == null) return;
        scanDir(c, new File(root, "Mineways"), CreationLedger.K_EXPORT_MODEL, 200);
        scanDir(c, new File(root, "export"), CreationLedger.K_EXPORT_MODEL, 200);
        scanDir(c, new File(root, "MineImatorWorks"), CreationLedger.K_EXPORT_VIDEO, 100);
    }

    private static void scanDir(Context c, File dir, String kind, int limit) {
        if (dir == null || !dir.isDirectory()) return;
        File[] fs = dir.listFiles();
        if (fs == null) return;
        java.util.Arrays.sort(fs, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        int n = 0;
        for (File f : fs) {
            if (n++ >= limit) break;
            long mt = f.lastModified();
            if (mt > 0) {
                CreationLedger.backfill(c, kind,
                        "历史作品文件：" + f.getName(), mt);
            }
        }
    }

    private static String read(File f) {
        java.io.FileInputStream fis = null;
        try {
            fis = new java.io.FileInputStream(f);
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = fis.read(buf)) > 0) bos.write(buf, 0, n);
            return new String(bos.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Throwable t) {
            return null;
        } finally {
            if (fis != null) try { fis.close(); } catch (Throwable ignored) {}
        }
    }
}
