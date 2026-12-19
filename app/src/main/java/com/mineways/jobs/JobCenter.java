package com.mineways.jobs;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextUtils;

import com.mineways.AppLog;
import com.mineways.cloud.CloudCatalog;

import org.json.JSONArray;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 统一后台任务调度中心（JobCenter）。
 *
 * <p>把导出 / 转换 / 渲染 / 转码这类长任务从「Activity 里的裸线程」升级成有 id、有状态、
 * 有进度、能取消、能重试、跨页面存活的作业：
 * <ul>
 *   <li>提交：{@link #submit(JobSpec)} 排队进固定并发的工作线程池（并发数由云控 {@code jobcenter_workers} 定，默认 1）；</li>
 *   <li>通知：有任务运行时按云控 {@code jobcenter_fg} 拉前台服务，状态栏一条合并进度通知；完成/失败再发一条结果通知；</li>
 *   <li>持久化：每次状态变化写 {@code files/jobs/jobs.json}；进程被杀后重新启动，原本 QUEUED/RUNNING 的
 *       任务改判为 {@link Job#INTERRUPTED}，历史仍可查看；</li>
 *   <li>重试：同进程内完成的任务不保留闭包（避免泄漏 Activity）；跨进程/历史的「重试」走
 *       {@link #register(String, Factory)} 登记的工厂，按 kind 重建任务；</li>
 *   <li>观察：{@link #addListener(Listener)} 的回调统一在主线程派发，进度类更新合并 100ms 一次。</li>
 * </ul>
 */
public final class JobCenter {

    private static final String TAG = "JobCenter";

    /** 状态变化监听（主线程回调）。 */
    public interface Listener {
        void onJobsChanged();
    }

    /** 按 kind 重建任务，用于「重试」。 */
    public interface Factory {
        JobSpec create();
    }

    private static final Object LOCK = new Object();
    private static final LinkedHashMap<String, Job> JOBS = new LinkedHashMap<>();
    /** 仅进程内：RUNNING/QUEUED 任务是闭包，不落盘也不跨进程。 */
    private static final Map<String, JobSpec> SPECS = new HashMap<>();
    private static final Map<String, Factory> FACTORIES = new HashMap<>();
    private static final Set<String> CANCELING = new HashSet<>();
    private static final CopyOnWriteArrayList<Listener> LISTENERS = new CopyOnWriteArrayList<>();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static ThreadPoolExecutor pool;
    private static Context app;
    private static boolean inited;
    private static int seq;
    private static long lastPersistAt;

    private static volatile boolean notifyScheduled;
    private static final Runnable NOTIFY_RUN = new Runnable() {
        @Override
        public void run() {
            notifyScheduled = false;
            for (Listener l : LISTENERS) {
                try {
                    l.onJobsChanged();
                } catch (Throwable t) {
                    AppLog.e(TAG, "任务监听回调异常", t);
                }
            }
        }
    };

    private JobCenter() {
    }

    // ============================================================ 初始化

    /**
     * 读回历史并建线程池。应在 Application.onCreate 里调用一次（越早越好，
     * 这样进程被杀后重启的第一次打开任务中心就能看到上次的「已中断」记录）。
     */
    public static void init(Context c) {
        if (c == null) {
            return;
        }
        synchronized (LOCK) {
            if (inited) {
                return;
            }
            app = c.getApplicationContext();
            if (app == null) {
                app = c;
            }
            inited = true;
            loadLocked();
            final int n = JobFlags.workers();
            final AtomicInteger idx = new AtomicInteger(1);
            pool = new ThreadPoolExecutor(n, n, 30L, TimeUnit.SECONDS,
                    new LinkedBlockingQueue<Runnable>(), new ThreadFactory() {
                        @Override
                        public Thread newThread(Runnable r) {
                            Thread t = new Thread(r, "job-worker-" + idx.getAndIncrement());
                            t.setDaemon(false);
                            return t;
                        }
                    });
            pool.allowCoreThreadTimeOut(true);
        }
        JobSelftest.install();
    }

    private static void ensureInit() {
        if (inited) {
            return;
        }
        try {
            Context c = CloudCatalog.app();
            if (c != null) {
                init(c);
            }
        } catch (Throwable t) {
            AppLog.e(TAG, "任务中心初始化失败", t);
        }
    }

    // ============================================================ 提交 / 取消 / 重试

    /**
     * 提交一个任务。返回任务 id；总闸关闭、参数不合法或尚未初始化时返回 null。
     * 本方法不阻塞：立刻返回，工作在线程池里执行。
     */
    public static String submit(JobSpec spec) {
        ensureInit();
        if (spec == null || spec.work == null) {
            return null;
        }
        if (!JobFlags.on()) {
            AppLog.i(TAG, "任务中心已关闭，拒绝提交：" + spec.title);
            return null;
        }
        final String id;
        final Context ctx;
        synchronized (LOCK) {
            if (!inited || pool == null) {
                return null;
            }
            id = "j" + Long.toString(System.currentTimeMillis(), 36) + "-" + (seq++);
            Job job = new Job();
            job.id = id;
            job.kind = spec.kind;
            job.title = TextUtils.isEmpty(spec.title) ? "后台任务" : spec.title;
            job.detail = spec.detail;
            job.state = Job.QUEUED;
            job.progress = -1;
            job.message = "排队中";
            job.createdAt = job.updatedAt = System.currentTimeMillis();
            job.foreground = spec.foreground && JobFlags.foreground();
            JOBS.put(id, job);
            SPECS.put(id, spec);
            trimHistoryLocked();
            persistLocked();
            ctx = app;
            pool.execute(new Runnable() {
                @Override
                public void run() {
                    execute(id);
                }
            });
        }
        AppLog.i(TAG, "提交任务 " + id + " " + spec.title);
        changed(true, ctx);
        return id;
    }

    /**
     * 取消任务：排队中的直接改判已取消；运行中的打上取消标记（并从中断线程），
     * 由工作线程在下一个 {@link JobContext#throwIfCancelled()} 或 {@link JobContext#isCancelled()} 处退出。
     *
     * @return 找到了且确实受理了取消才返回 true
     */
    public static boolean cancel(String id) {
        ensureInit();
        boolean ok = false;
        Context ctx;
        synchronized (LOCK) {
            Job j = JOBS.get(id);
            if (j == null) {
                return false;
            }
            if (Job.QUEUED.equals(j.state)) {
                j.state = Job.CANCELED;
                j.message = "已取消";
                j.finishedAt = j.updatedAt = System.currentTimeMillis();
                SPECS.remove(id);
                persistLocked();
                ok = true;
            } else if (Job.RUNNING.equals(j.state)) {
                CANCELING.add(id);
                j.message = "正在取消…";
                j.updatedAt = System.currentTimeMillis();
                ok = true;
            }
            ctx = app;
        }
        if (ok) {
            changed(true, ctx);
        }
        return ok;
    }

    /** 这个任务现在能不能重试（已结束且登记过对应 kind 的工厂）。 */
    public static boolean canRetry(String id) {
        synchronized (LOCK) {
            Job j = JOBS.get(id);
            return j != null && !j.active() && FACTORIES.containsKey(j.kind);
        }
    }

    /**
     * 重试：按 kind 找 {@link Factory} 重建一份新任务并提交，返回新任务 id；
     * 没有工厂（例如不依赖工厂就能重建的旧任务）时返回 null。
     */
    public static String retry(String id) {
        ensureInit();
        JobSpec spec = null;
        synchronized (LOCK) {
            Job old = JOBS.get(id);
            if (old == null || old.active()) {
                return null;
            }
            Factory f = FACTORIES.get(old.kind);
            if (f == null) {
                return null;
            }
            try {
                spec = f.create();
            } catch (Throwable t) {
                AppLog.e(TAG, "重建任务失败：" + old.kind, t);
            }
        }
        return spec == null ? null : submit(spec);
    }

    /** 登记某种任务的「重试工厂」。重复登记直接覆盖。 */
    public static void register(String kind, Factory factory) {
        if (kind == null || factory == null) {
            return;
        }
        synchronized (LOCK) {
            FACTORIES.put(kind, factory);
        }
    }

    // ============================================================ 查询 / 清理

    /** 当前任务快照列表：进行中在前（RUNNING → QUEUED），已结束按结束时间倒序。 */
    public static List<Job> list() {
        ensureInit();
        List<Job> out = new ArrayList<>();
        synchronized (LOCK) {
            for (Job j : JOBS.values()) {
                out.add(j.copy());
            }
        }
        Collections.sort(out, new Comparator<Job>() {
            @Override
            public int compare(Job a, Job b) {
                int ra = rank(a);
                int rb = rank(b);
                if (ra != rb) {
                    return ra - rb;
                }
                if (ra == 0) {
                    return Long.compare(a.createdAt, b.createdAt);
                }
                return Long.compare(b.finishedAt, a.finishedAt);
            }
        });
        return out;
    }

    private static int rank(Job j) {
        if (Job.RUNNING.equals(j.state)) {
            return 0;
        }
        if (Job.QUEUED.equals(j.state)) {
            return 1;
        }
        return 2;
    }

    /** 进行中 + 排队中的总数（通知与前台服务是否该留着）。 */
    public static int activeCount() {
        synchronized (LOCK) {
            int n = 0;
            for (Job j : JOBS.values()) {
                if (j.active()) {
                    n++;
                }
            }
            return n;
        }
    }

    /** 移除一条已结束的记录；进行中的不能移除（先取消）。 */
    public static boolean remove(String id) {
        ensureInit();
        boolean ok = false;
        Context ctx;
        synchronized (LOCK) {
            Job j = JOBS.get(id);
            if (j == null || j.active()) {
                return false;
            }
            JOBS.remove(id);
            SPECS.remove(id);
            CANCELING.remove(id);
            persistLocked();
            ok = true;
            ctx = app;
        }
        if (ok) {
            changed(true, ctx);
        }
        return ok;
    }

    /** 清空所有已结束的记录。 */
    public static int clearFinished() {
        ensureInit();
        int n = 0;
        Context ctx;
        synchronized (LOCK) {
            java.util.Iterator<Map.Entry<String, Job>> it = JOBS.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<String, Job> e = it.next();
                if (!e.getValue().active()) {
                    it.remove();
                    SPECS.remove(e.getKey());
                    CANCELING.remove(e.getKey());
                    n++;
                }
            }
            if (n > 0) {
                persistLocked();
            }
            ctx = app;
        }
        if (n > 0) {
            changed(true, ctx);
        }
        return n;
    }

    /** 取某个任务快照（复制）；不存在返回 null。 */
    public static Job get(String id) {
        synchronized (LOCK) {
            Job j = JOBS.get(id);
            return j == null ? null : j.copy();
        }
    }

    // ============================================================ 监听

    public static void addListener(Listener l) {
        if (l != null) {
            LISTENERS.addIfAbsent(l);
        }
    }

    public static void removeListener(Listener l) {
        if (l != null) {
            LISTENERS.remove(l);
        }
    }

    // ============================================================ 内部：执行

    private static void execute(String id) {
        final Job job;
        final JobSpec spec;
        synchronized (LOCK) {
            job = JOBS.get(id);
            spec = SPECS.get(id);
            if (job == null || spec == null) {
                return;
            }
            if (!Job.QUEUED.equals(job.state)) {
                return;
            }
            job.state = Job.RUNNING;
            job.startedAt = job.updatedAt = System.currentTimeMillis();
            job.message = "开始";
            job.progress = -1;
        }
        changed(true, app);

        boolean canceled = false;
        Throwable failure = null;
        long t0 = SystemClock.uptimeMillis();
        try {
            spec.work.run(new JobContext(id));
        } catch (CancellationException ce) {
            canceled = true;
        } catch (Throwable t) {
            if (cancelRequested(id)) {
                canceled = true;
            } else {
                failure = t;
            }
        }

        Job done = null;
        boolean finishedNow = false;
        synchronized (LOCK) {
            Job j = JOBS.get(id);
            if (j != null && Job.RUNNING.equals(j.state)) {
                j.finishedAt = j.updatedAt = System.currentTimeMillis();
                if (canceled) {
                    j.state = Job.CANCELED;
                    j.message = "已取消";
                } else if (failure != null) {
                    j.state = Job.FAILED;
                    j.error = describe(failure);
                    j.message = "失败：" + j.error;
                } else {
                    j.state = Job.DONE;
                    j.progress = 1000;
                    j.message = "完成";
                }
                SPECS.remove(id);
                CANCELING.remove(id);
                trimHistoryLocked();
                persistLocked();
                done = j.copy();
                finishedNow = true;
            }
        }
        if (!finishedNow) {
            return;
        }
        long ms = SystemClock.uptimeMillis() - t0;
        if (failure != null) {
            AppLog.e(TAG, "任务失败 " + done.title + "（" + ms + "ms）", failure);
        } else {
            AppLog.i(TAG, "任务结束 " + done.title + " → " + done.state + "（" + ms + "ms）");
        }
        changed(true, app);
        if (!Job.CANCELED.equals(done.state)) {
            JobNotify.announce(app, done);
        }
    }

    private static String describe(Throwable t) {
        String m = t == null ? null : t.getMessage();
        if (m != null && m.length() > 0) {
            return t.getClass().getSimpleName() + ": " + m;
        }
        return t == null ? "未知错误" : t.getClass().getSimpleName();
    }

    // ============================================================ 内部：工作线程上报

    static boolean cancelRequested(String id) {
        synchronized (LOCK) {
            return CANCELING.contains(id);
        }
    }

    static void updateProgress(String id, float fraction, String message) {
        boolean fire = false;
        long now = SystemClock.uptimeMillis();
        synchronized (LOCK) {
            Job j = JOBS.get(id);
            if (j == null || !Job.RUNNING.equals(j.state)) {
                return;
            }
            float f = Float.isNaN(fraction) ? 0f : Math.max(0f, Math.min(1f, fraction));
            int p = Math.round(f * 1000f);
            String m = message != null ? message : j.message;
            if (j.progress != p || !m.equals(j.message)) {
                j.progress = p;
                j.message = m;
                j.updatedAt = System.currentTimeMillis();
                if (now - lastPersistAt > 1000L) {
                    lastPersistAt = now;
                    persistLocked();
                }
                fire = true;
            }
        }
        if (fire) {
            changed(false, app);
        }
    }

    static void updateMessage(String id, String message) {
        if (message == null) {
            return;
        }
        boolean fire = false;
        synchronized (LOCK) {
            Job j = JOBS.get(id);
            if (j == null || !Job.RUNNING.equals(j.state)) {
                return;
            }
            if (!message.equals(j.message)) {
                j.message = message;
                j.updatedAt = System.currentTimeMillis();
                fire = true;
            }
        }
        if (fire) {
            changed(false, app);
        }
    }

    static void updateResult(String id, String value) {
        if (value == null) {
            return;
        }
        synchronized (LOCK) {
            Job j = JOBS.get(id);
            if (j != null) {
                j.result = value;
            }
        }
    }

    // ============================================================ 内部：变更派发 / 持久化

    /**
     * 状态变化统一出口：通知监听器 + 刷新通知/前台服务。
     * {@code immediate=false} 用于进度类高频更新，合并 100ms 派发一次。
     */
    private static void changed(boolean immediate, Context ctx) {
        if (ctx == null) {
            ctx = app;
        }
        if (immediate) {
            // 立即派发仍走主线程：工作线程也会走到这里，监听器统一在主线程回调
            MAIN.removeCallbacks(NOTIFY_RUN);
            notifyScheduled = true;
            MAIN.post(NOTIFY_RUN);
        } else if (!notifyScheduled) {
            notifyScheduled = true;
            MAIN.postDelayed(NOTIFY_RUN, 100L);
        }
        if (ctx != null) {
            JobNotify.onJobsChanged(ctx);
        }
    }

    private static void trimHistoryLocked() {
        int cap = JobFlags.history();
        int finished = 0;
        for (Job j : JOBS.values()) {
            if (!j.active()) {
                finished++;
            }
        }
        if (finished <= cap) {
            return;
        }
        // JOBS 是插入序（旧 → 新），从头删已结束的直到满足上限
        java.util.Iterator<Map.Entry<String, Job>> it = JOBS.entrySet().iterator();
        while (it.hasNext() && finished > cap) {
            Map.Entry<String, Job> e = it.next();
            if (!e.getValue().active()) {
                it.remove();
                SPECS.remove(e.getKey());
                CANCELING.remove(e.getKey());
                finished--;
            }
        }
    }

    private static File jobsFile() {
        return new File(new File(app.getFilesDir(), "jobs"), "jobs.json");
    }

    /** 写盘：先写临时文件再原子替换；失败只记日志，不影响任务本身。 */
    private static void persistLocked() {
        if (app == null) {
            return;
        }
        try {
            JSONArray arr = new JSONArray();
            for (Job j : JOBS.values()) {
                arr.put(j.toJson());
            }
            File dir = new File(app.getFilesDir(), "jobs");
            if (!dir.exists() && !dir.mkdirs()) {
                return;
            }
            File dst = new File(dir, "jobs.json");
            File tmp = new File(dir, "jobs.json.tmp");
            byte[] data = arr.toString().getBytes(StandardCharsets.UTF_8);
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                out.write(data);
                out.getFD().sync();
            }
            if (!tmp.renameTo(dst)) {
                // 个别文件系统不允许覆盖式重命名：删掉再换一次
                //noinspection ResultOfMethodCallIgnored
                dst.delete();
                if (!tmp.renameTo(dst)) {
                    AppLog.e(TAG, "任务记录替换失败", null);
                }
            }
        } catch (Throwable t) {
            AppLog.e(TAG, "任务记录落盘失败", t);
        }
    }

    private static void loadLocked() {
        if (app == null) {
            return;
        }
        try {
            File f = jobsFile();
            if (!f.isFile()) {
                return;
            }
            String s = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            JSONArray arr = new JSONArray(s);
            for (int i = 0; i < arr.length(); i++) {
                Job j = Job.fromJson(arr.optJSONObject(i));
                if (j == null) {
                    continue;
                }
                // 进程重启时还标着运行中/排队的，其实已经跟着进程死了：改判「已中断」
                if (Job.QUEUED.equals(j.state) || Job.RUNNING.equals(j.state)) {
                    j.state = Job.INTERRUPTED;
                    j.message = "进程已结束，任务被中断";
                    j.finishedAt = j.updatedAt = System.currentTimeMillis();
                }
                JOBS.put(j.id, j);
            }
        } catch (Throwable t) {
            AppLog.e(TAG, "任务记录读取失败", t);
        }
    }
}
