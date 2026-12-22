package com.mineways;

import android.content.Context;

import com.mineways.cloud.CloudCatalog;
import com.mineways.jobs.Job;
import com.mineways.jobs.JobCenter;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

/**
 * 消息中心数据聚合：公告（本机缓存）、任务动态（最近 12 条）、更新闸门状态。
 *
 * <p>与 {@link InboxActivity} 读同一批本机数据，只读、不改已读状态；供插件页面接管（微信主题
 * pages/inbox.html）通过 {@code AFFPlugin.hostInbox()} 取用。放在 com.mineways 包是因为
 * {@code AnnouncementCenter.Notice} 的字段是包级可见，插件桥在 com.mineways.plugin 包读不到。
 */
public final class InboxData {

    public static final String RELEASES =
            "https://github.com/151shi23/AshenFlameFoundry/releases";

    private InboxData() {
    }

    public static JSONObject build(Context c) {
        JSONObject r = new JSONObject();
        try {
            r.put("ok", true);
            // 公告
            JSONArray notices = new JSONArray();
            int unread = 0;
            List<AnnouncementCenter.Notice> list = AnnouncementCenter.cachedNotices(c);
            for (int i = 0; i < list.size(); i++) {
                AnnouncementCenter.Notice n = list.get(i);
                if (n == null) continue;
                String key = n.key();
                boolean seen = AnnouncementCenter.isSeen(c,
                        n.id != null && n.id.length() > 0 ? n.id : key);
                if (!seen) unread++;
                JSONObject o = new JSONObject();
                o.put("id", n.id == null ? "" : n.id);
                o.put("key", key == null ? "" : key);
                o.put("title", n.title == null ? "" : n.title);
                o.put("body", n.body == null ? "" : n.body.toString().trim());
                o.put("url", n.url == null ? "" : n.url);
                o.put("level", n.level == null ? "info" : n.level);
                o.put("seen", seen);
                notices.put(o);
            }
            r.put("notices", notices);
            r.put("unread", unread);
            // 任务动态
            JSONArray jobs = new JSONArray();
            List<Job> jl = JobCenter.list();
            for (int i = 0; i < jl.size() && i < 12; i++) {
                Job j = jl.get(i);
                if (j == null) continue;
                JSONObject o = j.toJson();
                o.put("stateLabel", j.stateLabel());
                o.put("percent", j.percent());
                o.put("active", j.active());
                o.put("canRetry", JobCenter.canRetry(j.id));
                jobs.put(o);
            }
            r.put("jobs", jobs);
            r.put("jobCount", jl.size());
            // 更新闸门状态（只读展示，不在这里触发拦截）
            JSONObject up = new JSONObject();
            String state = UpdateState.state(c);
            String target = UpdateState.target(c);
            long at = UpdateState.at(c);
            String stateCn;
            if (UpdateState.NOTIFY.equals(state)) {
                stateCn = "有新版本，只提示不强制";
            } else if (UpdateState.FORCE.equals(state) || UpdateState.HOLD.equals(state)) {
                stateCn = "需要处理后才能进主界面";
            } else if (UpdateState.OFF.equals(state) || UpdateState.QUIET.equals(state)) {
                stateCn = "检查已关闭或静音";
            } else {
                stateCn = "没有新版本";
            }
            up.put("state", state == null ? "" : state);
            up.put("stateLabel", stateCn);
            up.put("target", target == null ? "" : target);
            up.put("at", at);
            String cloud = "";
            try { cloud = CloudCatalog.status(); } catch (Throwable ignored) {}
            up.put("cloud", cloud == null ? "" : cloud);
            up.put("releasesUrl", RELEASES);
            r.put("update", up);
        } catch (Throwable t) {
            try { r.put("ok", false); } catch (Throwable ignored) {}
        }
        return r;
    }
}
