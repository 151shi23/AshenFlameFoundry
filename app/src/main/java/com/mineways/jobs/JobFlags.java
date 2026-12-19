package com.mineways.jobs;

import com.mineways.cloud.CloudFlags;

/**
 * 任务中心的云控开关。
 *
 * <p>云端写法（同一份配置里任意位置，行内注释用分号）：
 * <pre>
 * FLAG key=jobcenter_on to=1          ; 总闸：0 = 首页入口不生成，页面与提交口都拒绝
 * FLAG key=jobcenter_fg to=1          ; 是否允许用前台服务保活（个别 ROM 可单独灰度关掉）
 * FLAG key=jobcenter_workers to=1     ; 同时运行的任务数，钳 1~4（默认 1，避免两个重任务抢内存）
 * FLAG key=jobcenter_history to=50    ; 历史保留条数，钳 10~200
 * FEAT tier id=任务中心 to=free override=builtin
 * </pre>
 */
public final class JobFlags {

    private JobFlags() {
    }

    /** 总开关。关掉后首页不生成入口，任务中心页拒绝工作，新的提交也被丢弃。 */
    public static boolean on() {
        return CloudFlags.bool("jobcenter_on", true);
    }

    /** 是否允许拉前台服务。关掉后任务仍在进程内跑，只是没有常驻通知与后台保活。 */
    public static boolean foreground() {
        return CloudFlags.bool("jobcenter_fg", true);
    }

    /** 同时运行的任务数。 */
    public static int workers() {
        return CloudFlags.num("jobcenter_workers", 1, 1, 4);
    }

    /** 历史记录上限。 */
    public static int history() {
        return CloudFlags.num("jobcenter_history", 50, 10, 200);
    }
}
