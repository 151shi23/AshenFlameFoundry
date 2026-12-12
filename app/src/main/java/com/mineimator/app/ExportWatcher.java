package com.mineimator.app;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.mineways.MediaPublisher;

import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * <b>导出自动接管</b>：工作室里点「导出」后，内核（自带 FFmpeg，H.264+AAC+MP4）会把成品写到应用私有目录；
 * 这里盯着新出现/被覆盖的视频与图片，一旦写稳就自动送进系统相册并提示 —— 用户不需要再手动保存。
 *
 * <p>实现要点：进入工作室时先把已有文件登记为"已知"（避免把旧作品重复推一次）；
 * 之后每 2.5 秒扫一次，文件签名（长度 + 修改时间）连续两次一致才算写稳。同名覆盖导出也会被重新识别。
 */
public final class ExportWatcher {

    private static final long INTERVAL_MS = 2500L;

    private static final String[] MEDIA_EXT = {"mp4", "mov", "mkv", "webm", "wmv", "avi", "gif", "png", "jpg", "jpeg"};

    /** 引擎解包出来的资源树与导入源文件不算作品。 */
    private static final String[] SKIP_DIRS = {"assets", "imports", "Data", "Sprites", "Compiled"};

    private final Activity activity;
    private final java.util.List<File> roots;
    /**
     * 已处理过的媒体：path → 文件签名（长度 + 修改时间）。
     * 用签名而不是只记路径，同名覆盖导出（Movie.mp4）也能再次识别。
     */
    private final Map<String, String> known = new HashMap<>();
    /** 等待“连续两次扫描不变”的候选签名。 */
    private final Map<String, String> pending = new HashMap<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private volatile boolean running = true;
    private boolean enabled = true;

    public ExportWatcher(Activity activity, boolean enabled) {
        this.activity = activity;
        this.enabled = enabled;
        // 存储根可能被切到外部可见目录，两个根都盯着
        this.roots = ProjectStorage.allRoots(activity);
        for (File r : roots) {
            collectExisting(r, 0);
        }
        final Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                loop();
            }
        }, "mim-export-watch");
        t.setDaemon(true);
        t.start();
    }

    public void setEnabled(boolean value) {
        enabled = value;
    }

    public void stop() {
        running = false;
    }

    private void loop() {
        while (running) {
            try {
                Thread.sleep(INTERVAL_MS);
            } catch (InterruptedException e) {
                return;
            }
            if (!enabled) {
                continue;
            }
            for (File r : roots) {
                scan(r, 0);
            }
        }
    }

    /** 进入工作室时登记已有文件，只对"新出现"的文件动手。 */
    private void collectExisting(File dir, int depth) {
        if (dir == null || depth > 6) {
            return;
        }
        final File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File f : files) {
            if (f.isDirectory()) {
                if (!skip(f)) {
                    collectExisting(f, depth + 1);
                }
            } else if (isMedia(f)) {
                known.put(f.getAbsolutePath(), signature(f));
            }
        }
    }

    private void scan(File dir, int depth) {
        if (dir == null || depth > 6 || !running) {
            return;
        }
        final File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File f : files) {
            if (f.isDirectory()) {
                if (!skip(f)) {
                    scan(f, depth + 1);
                }
                continue;
            }
            if (!isMedia(f)) {
                continue;
            }
            if (f.length() <= 0) {
                continue;
            }
            final String path = f.getAbsolutePath();
            final String sig = signature(f);
            if (sig.equals(known.get(path))) {
                pending.remove(path);
                continue;
            }
            // 新文件或同名覆盖：等“连续两轮签名一致”再推，防止把半个文件送进相册。
            if (sig.equals(pending.get(path))) {
                known.put(path, sig);
                pending.remove(path);
                publish(f);
            } else {
                pending.put(path, sig);
            }
        }
    }

    /** 长度 + 修改时间；同名覆盖后修改时间会变，签名也就变了。 */
    private static String signature(File f) {
        return f.length() + ":" + f.lastModified();
    }

    private void publish(final File f) {
        final String message = MediaPublisher.publish(activity, f);
        final boolean saved = message.startsWith("已保存");
        // 创作账本：按扩展名区分视频/图片，记成功或失败（一处结算，避免双计）
        try {
            String n = f.getName().toLowerCase(java.util.Locale.US);
            boolean video = n.endsWith(".mp4") || n.endsWith(".mov") || n.endsWith(".mkv")
                    || n.endsWith(".webm") || n.endsWith(".avi");
            String kind = !saved ? com.mineways.stats.CreationLedger.K_ERROR
                    : (video ? com.mineways.stats.CreationLedger.K_EXPORT_VIDEO
                             : com.mineways.stats.CreationLedger.K_EXPORT_MODEL);
            com.mineways.stats.CreationLedger.recordResult(activity, kind,
                    (saved ? "出片入相册 " : "出片入相册失败 ") + f.getName(), saved);
        } catch (Throwable ignored) {
        }
        handler.post(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(activity,
                        saved ? "导出完成 · " + message
                                : "导出文件已生成，但入相册失败：" + message
                                + "\n可从 ☰ →「我的作品」再保存一次",
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private static boolean skip(File dir) {
        for (String s : SKIP_DIRS) {
            if (s.equals(dir.getName())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isMedia(File f) {
        final String name = f.getName();
        final int dot = name.lastIndexOf('.');
        if (dot < 0) {
            return false;
        }
        final String ext = name.substring(dot + 1).toLowerCase(Locale.ROOT);
        boolean knownExt = false;
        for (String e : MEDIA_EXT) {
            if (e.equals(ext)) {
                knownExt = true;
                break;
            }
        }
        if (!knownExt) {
            return false;
        }
        final boolean video = "mp4".equals(ext) || "mov".equals(ext) || "mkv".equals(ext)
                || "webm".equals(ext) || "wmv".equals(ext) || "avi".equals(ext)
                || "gif".equals(ext);
        // 小图多为工程贴图，不当作品自动推；视频一律管
        return video || f.length() >= 32 * 1024L;
    }
}
