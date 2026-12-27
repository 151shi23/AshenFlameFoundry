package com.mineways;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.mineways.jobs.Job;
import com.mineways.jobs.JobCenter;
import com.mineways.ui.MwViews;

import java.util.List;

/**
 * 消息中心：把散在三处的消息并到一页 —— 公告（ovo.txt 的本地缓存）、后台任务结果、
 * 更新闸门状态。只读展示，不改任何已读标记；公告已读状态由 {@link AnnouncementCenter} 的弹窗流程维护。
 *
 * <p>数据全部来自本机：不联网、不重复拉取，断网也能看历史。
 */
public class InboxActivity extends Activity implements JobCenter.Listener {

    private static final String RELEASES =
            "https://github.com/151shi23/AshenFlameFoundry/releases";

    private TextView summaryLine;
    private LinearLayout taskBox;
    private LinearLayout noticeBox;
    private LinearLayout updateBox;
    private boolean resumed;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!InboxFlags.on()) {
            toast("这个功能已被云端关闭");
            finish();
            return;
        }
        setContentView(buildUi());
        com.mineways.ui.MwSecondaryPageShell.install(this,
                com.mineways.ui.MwSecondaryPageShell.Kind.LIST,
                "消息中心", "公告、任务与更新提示");
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        JobCenter.addListener(this);
        refresh();
    }

    @Override
    protected void onPause() {
        resumed = false;
        JobCenter.removeListener(this);
        super.onPause();
    }

    @Override
    public void onJobsChanged() {
        if (resumed) {
            refresh();
        }
    }

    // ---------------------------------------------------------------- 界面

    private View buildUi() {
        final ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(MwViews.pageBackground(this));

        final LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(0, 0, 0, MwViews.dp(this, 30));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(MwViews.header(this, "本机工具", "消息中心", null));
        root.addView(pad(MwViews.body(this,
                "公告、后台任务结果、更新提示聚合在一处；全部读本机缓存，断网也能看。",
                MwViews.TEXT_2, 12.5f)));

        final LinearLayout st = MwViews.card(this, 4);
        summaryLine = MwViews.body(this, "加载中…", MwViews.TEXT, 13.5f);
        st.addView(summaryLine);
        root.addView(pad(st));

        root.addView(MwViews.section(this, "更新"));
        updateBox = new LinearLayout(this);
        updateBox.setOrientation(LinearLayout.VERTICAL);
        updateBox.setPadding(MwViews.dp(this, 16), 0, MwViews.dp(this, 16), 0);
        root.addView(updateBox);

        root.addView(MwViews.section(this, "任务动态"));
        taskBox = new LinearLayout(this);
        taskBox.setOrientation(LinearLayout.VERTICAL);
        taskBox.setPadding(MwViews.dp(this, 16), 0, MwViews.dp(this, 16), 0);
        root.addView(taskBox);

        root.addView(MwViews.section(this, "公告"));
        noticeBox = new LinearLayout(this);
        noticeBox.setOrientation(LinearLayout.VERTICAL);
        noticeBox.setPadding(MwViews.dp(this, 16), 0, MwViews.dp(this, 16), 0);
        root.addView(noticeBox);
        return scroll;
    }

    private View pad(View v) {
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(MwViews.dp(this, 18), 0, MwViews.dp(this, 18), 0);
        box.addView(v);
        return box;
    }

    private LinearLayout.LayoutParams rowLp(int topDp) {
        final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = MwViews.dp(this, topDp);
        return lp;
    }

    // ---------------------------------------------------------------- 渲染

    private void refresh() {
        final List<Job> jobs = JobCenter.list();
        final List<AnnouncementCenter.Notice> notices = AnnouncementCenter.cachedNotices(this);
        int unread = 0;
        for (int i = 0; i < notices.size(); i++) {
            final AnnouncementCenter.Notice n = notices.get(i);
            if (!AnnouncementCenter.isSeen(this, n.id)) {
                unread++;
            }
        }
        summaryLine.setText("公告 " + notices.size() + " 条（未读 " + unread + "）　·　任务记录 "
                + jobs.size() + " 条");

        // 更新闸门：只展示本机状态，不在这里触发拦截（闸门是唯一入口，不能反向拦截）
        updateBox.removeAllViews();
        final String state = UpdateState.state(this);
        final String target = UpdateState.target(this);
        final long at = UpdateState.at(this);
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
        final StringBuilder u = new StringBuilder();
        u.append(stateCn);
        if (target != null && target.length() > 0) {
            u.append(" · 目标 ").append(target);
        }
        if (at > 0) {
            u.append("\n上次检查：").append(DateFormat.format("MM-dd HH:mm", at));
        }
        u.append("\n").append(com.mineways.cloud.CloudCatalog.status());
        final LinearLayout uc = MwViews.card(this, 0);
        uc.addView(MwViews.body(this, u.toString(), MwViews.TEXT_2, 12f));
        final TextView more = MwViews.link(this, "查看发布页", v -> open(RELEASES));
        uc.addView(more);
        updateBox.addView(uc);

        // 任务动态：只展示最近 12 条，进行中的排在最前（JobCenter.list 已排好）
        taskBox.removeAllViews();
        final int taskN = Math.min(12, jobs.size());
        if (taskN == 0) {
            taskBox.addView(MwViews.body(this, "还没有任务记录。", MwViews.TEXT_3, 12.5f));
        }
        for (int i = 0; i < taskN; i++) {
            taskBox.addView(jobRow(jobs.get(i)), rowLp(i == 0 ? 0 : 8));
        }

        // 公告：最近 12 条，已读/未读直接可见
        noticeBox.removeAllViews();
        final int noticeN = Math.min(12, notices.size());
        if (noticeN == 0) {
            noticeBox.addView(MwViews.body(this, "本机没有公告缓存。", MwViews.TEXT_3, 12.5f));
        }
        for (int i = 0; i < noticeN; i++) {
            noticeBox.addView(noticeRow(notices.get(i)), rowLp(i == 0 ? 0 : 8));
        }
    }

    private View jobRow(final Job j) {
        final LinearLayout c = MwViews.card(this, 0);
        c.addView(head(j.title, j.stateLabel(), stateColor(j.state)));
        final StringBuilder line = new StringBuilder();
        if (j.finishedAt > 0) {
            line.append(DateFormat.format("MM-dd HH:mm", j.finishedAt));
        } else if (j.createdAt > 0) {
            line.append(DateFormat.format("MM-dd HH:mm", j.createdAt));
        }
        String extra = j.stateLabel();
        if (Job.FAILED.equals(j.state) && j.error != null && j.error.length() > 0) {
            extra = j.error;
        } else if (Job.DONE.equals(j.state) && j.result != null && j.result.length() > 0) {
            extra = j.result;
        } else if (j.message != null && j.message.length() > 0) {
            extra = j.message;
        }
        line.append(" · ").append(extra);
        c.addView(MwViews.body(this, clip(line.toString(), 180), MwViews.TEXT_2, 12f));
        return c;
    }

    private View noticeRow(final AnnouncementCenter.Notice n) {
        final LinearLayout c = MwViews.card(this, 0);
        final boolean seen = AnnouncementCenter.isSeen(this, n.id);
        c.addView(head(clip(n.title, 60), seen ? "已读" : "未读",
                seen ? MwViews.text2(this) : MwViews.INFO));
        final String body = n.body == null ? "" : n.body.toString().trim();
        c.addView(MwViews.body(this, clip(body.length() > 0 ? body : "（无正文）", 200),
                MwViews.TEXT_2, 12f));
        if (n.url != null && n.url.length() > 0) {
            c.addView(MwViews.link(this, "打开原文", v -> open(n.url)));
        }
        return c;
    }

    private View head(String title, String badge, int color) {
        final LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.setGravity(Gravity.CENTER_VERTICAL);
        final TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        t.setTextColor(MwViews.text(this));
        com.mineways.ui.MwDefaultFonts.apply(t, 700, false);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        h.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView b = MwViews.chip(this, badge, color);
        final LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.leftMargin = MwViews.dp(this, 8);
        h.addView(b, blp);
        return h;
    }

    private int stateColor(String state) {
        if (Job.RUNNING.equals(state)) {
            return MwViews.INFO;
        }
        if (Job.DONE.equals(state)) {
            return MwViews.OK;
        }
        if (Job.FAILED.equals(state)) {
            return MwViews.DANGER;
        }
        if (Job.INTERRUPTED.equals(state)) {
            return MwViews.WARN;
        }
        return MwViews.text2(this);
    }

    private static String clip(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }

    private void open(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Throwable t) {
            toast("打不开链接");
        }
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
