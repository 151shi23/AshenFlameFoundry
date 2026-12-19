package com.mineways.jobs;

/**
 * 任务中心自检任务：模拟一段约 8 秒的后台工作，用来验证队列、进度通知、前台服务与取消。
 * 纯占位（不读写任何文件），登记成 kind = {@value #KIND} 的工厂，进程重启后也能从历史里「重试」。
 */
public final class JobSelftest {

    public static final String KIND = "selftest";
    private static final int STEPS = 10;
    private static final long STEP_MS = 800L;

    private JobSelftest() {
    }

    static void install() {
        JobCenter.register(KIND, new JobCenter.Factory() {
            @Override
            public JobSpec create() {
                return spec();
            }
        });
    }

    /** 提交一次自检任务，返回任务 id（任务中心关闭时返回 null）。 */
    public static String start() {
        return JobCenter.submit(spec());
    }

    private static JobSpec spec() {
        return new JobSpec(KIND, "自检任务", new JobSpec.Work() {
            @Override
            public void run(JobContext c) throws Exception {
                for (int i = 1; i <= STEPS; i++) {
                    c.throwIfCancelled();
                    long left = STEP_MS;
                    while (left > 0) {
                        c.throwIfCancelled();
                        long chunk = Math.min(100L, left);
                        Thread.sleep(chunk);
                        left -= chunk;
                    }
                    String msg = i < STEPS ? "第 " + i + " / " + STEPS + " 步" : "收尾";
                    c.progress(i / (float) STEPS, msg);
                }
                c.result("自检通过：队列 / 进度 / 通知 / 取消 均正常");
            }
        }).detail("模拟 " + (STEPS * STEP_MS / 1000) + " 秒的后台任务，用来验证队列、通知与取消");
    }
}
