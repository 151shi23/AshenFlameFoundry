package com.mineways.jobs;

/**
 * 提交给 {@link JobCenter#submit(JobSpec)} 的任务描述。
 *
 * <p>{@link Work#run(JobContext)} 在后台线程执行：进度用 {@code c.progress(...)} 上报，
 * 耗时步骤之间用 {@code c.throwIfCancelled()}（或检查 {@code c.isCancelled()}）响应取消。
 */
public final class JobSpec {

    /** 任务的真实工作。抛异常 = 失败；抛 CancellationException 或收到取消后正常返回 = 已取消。 */
    public interface Work {
        void run(JobContext c) throws Exception;
    }

    public final String kind;
    public final String title;
    public final Work work;
    public String detail = "";
    /** true = 允许在运行期间拉前台服务保活（还要看云控 jobcenter_fg）。 */
    public boolean foreground = true;

    public JobSpec(String kind, String title, Work work) {
        this.kind = kind == null ? "" : kind;
        this.title = title == null ? "" : title;
        this.work = work;
    }

    public JobSpec detail(String s) {
        this.detail = s == null ? "" : s;
        return this;
    }

    public JobSpec foreground(boolean b) {
        this.foreground = b;
        return this;
    }
}
