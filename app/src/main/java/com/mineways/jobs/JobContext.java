package com.mineways.jobs;

import java.util.concurrent.CancellationException;

/**
 * 交给 {@link JobSpec.Work} 的运行句柄：报进度、报阶段、响应取消、写结果。
 * 所有方法都可以在后台线程里调用。
 */
public final class JobContext {

    private final String jobId;

    JobContext(String jobId) {
        this.jobId = jobId;
    }

    public String id() {
        return jobId;
    }

    /** 用户是否点了取消（或任务在另一个线程被移除）。 */
    public boolean isCancelled() {
        return JobCenter.cancelRequested(jobId);
    }

    /** 取消时抛 {@link CancellationException}，让任务立刻退出；不用自己包 try/catch。 */
    public void throwIfCancelled() {
        if (isCancelled()) {
            throw new CancellationException("job canceled");
        }
    }

    /** 上报进度：{@code fraction} 0..1；NaN / 越界会被钳掉。 */
    public void progress(float fraction) {
        progress(fraction, null);
    }

    /** 上报进度并同时更新说明文字（例如「正在写 MTL」）。 */
    public void progress(float fraction, String message) {
        JobCenter.updateProgress(jobId, fraction, message);
    }

    /** 只更新阶段文字，不动进度条。 */
    public void stage(String message) {
        JobCenter.updateMessage(jobId, message);
    }

    /** 写产物路径或结果说明（完成通知里会显示）。 */
    public void result(String value) {
        JobCenter.updateResult(jobId, value);
    }
}
