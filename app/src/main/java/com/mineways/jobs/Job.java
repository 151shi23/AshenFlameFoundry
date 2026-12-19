package com.mineways.jobs;

import org.json.JSONObject;

/**
 * 一个后台任务的记录（可序列化到 files/jobs/jobs.json）。
 *
 * <p>字段都是可读的公开成员：UI 与通知直接取用；跨线程传递一律用 {@link #copy()} 的快照，
 * 不把内部可变对象漏出去。
 */
public final class Job {

    public static final String QUEUED = "QUEUED";
    public static final String RUNNING = "RUNNING";
    public static final String DONE = "DONE";
    public static final String FAILED = "FAILED";
    public static final String CANCELED = "CANCELED";
    /** 进程被杀时还标着 QUEUED/RUNNING 的任务，下次启动改判成这个状态。 */
    public static final String INTERRUPTED = "INTERRUPTED";

    public String id = "";
    public String kind = "";
    public String title = "";
    public String detail = "";
    public String state = QUEUED;
    /** 0..1000 的千分比；-1 = 进度未知（转圈）。 */
    public int progress = -1;
    public String message = "";
    /** 产物路径/结果说明，由任务自己通过 {@link JobContext#result(String)} 写。 */
    public String result = "";
    public String error = "";
    public long createdAt;
    public long updatedAt;
    public long startedAt;
    public long finishedAt;
    public boolean foreground = true;

    public Job() {
    }

    public Job copy() {
        Job j = new Job();
        j.id = id;
        j.kind = kind;
        j.title = title;
        j.detail = detail;
        j.state = state;
        j.progress = progress;
        j.message = message;
        j.result = result;
        j.error = error;
        j.createdAt = createdAt;
        j.updatedAt = updatedAt;
        j.startedAt = startedAt;
        j.finishedAt = finishedAt;
        j.foreground = foreground;
        return j;
    }

    public boolean active() {
        return QUEUED.equals(state) || RUNNING.equals(state);
    }

    /** 0..100 的整数百分比；-1 表示进度未知。 */
    public int percent() {
        if (progress < 0) {
            return -1;
        }
        return Math.max(0, Math.min(100, Math.round(progress / 10f)));
    }

    public String stateLabel() {
        if (QUEUED.equals(state)) {
            return "排队中";
        }
        if (RUNNING.equals(state)) {
            return "进行中";
        }
        if (DONE.equals(state)) {
            return "已完成";
        }
        if (FAILED.equals(state)) {
            return "失败";
        }
        if (CANCELED.equals(state)) {
            return "已取消";
        }
        if (INTERRUPTED.equals(state)) {
            return "已中断";
        }
        return state == null ? "" : state;
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("kind", kind);
            o.put("title", title);
            o.put("detail", detail);
            o.put("state", state);
            o.put("progress", progress);
            o.put("message", message);
            o.put("result", result);
            o.put("error", error);
            o.put("createdAt", createdAt);
            o.put("updatedAt", updatedAt);
            o.put("startedAt", startedAt);
            o.put("finishedAt", finishedAt);
            o.put("foreground", foreground);
        } catch (Throwable ignored) {
        }
        return o;
    }

    /** 宽容解析：缺字段给默认值，单条坏了返回 null 由调用方跳过。 */
    public static Job fromJson(JSONObject o) {
        if (o == null) {
            return null;
        }
        Job j = new Job();
        j.id = o.optString("id", "");
        if (j.id.isEmpty()) {
            return null;
        }
        j.kind = o.optString("kind", "");
        j.title = o.optString("title", "");
        j.detail = o.optString("detail", "");
        j.state = o.optString("state", QUEUED);
        j.progress = o.optInt("progress", -1);
        j.message = o.optString("message", "");
        j.result = o.optString("result", "");
        j.error = o.optString("error", "");
        j.createdAt = o.optLong("createdAt", 0L);
        j.updatedAt = o.optLong("updatedAt", j.createdAt);
        j.startedAt = o.optLong("startedAt", 0L);
        j.finishedAt = o.optLong("finishedAt", 0L);
        j.foreground = o.optBoolean("foreground", true);
        return j;
    }
}
