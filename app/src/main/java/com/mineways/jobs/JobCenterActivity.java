package com.mineways.jobs;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.mineways.ui.MwViews;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 任务中心页：进行中 + 历史。
 *
 * <p>结构变化（任务增删 / 状态切换 / 可重试性变化）时整表重建；纯进度更新只改行内文字与进度条，
 * 不会闪屏。监听来自 {@link JobCenter}（主线程派发）。
 */
public class JobCenterActivity extends Activity implements JobCenter.Listener {

    private LinearLayout activeBox;
    private LinearLayout historyBox;
    private TextView statusLine;
    private TextView btnClear;
    private final Map<String, Row> rows = new LinkedHashMap<>();
    private String sig = "";
    private boolean resumed;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!JobFlags.on()) {
            toast("这个功能已被云端关闭");
            finish();
            return;
        }
        setContentView(buildUi());
        com.mineways.ui.MwSecondaryPageShell.install(this,
                com.mineways.ui.MwSecondaryPageShell.Kind.LIST,
                "任务中心", "进行中与历史任务");
        askNotification();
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

        root.addView(MwViews.header(this, "本机工具", "任务中心", null));
        root.addView(pad(MwViews.body(this,
                "导出、转换、渲染这类长任务统一在这里排队：有进度、能取消、能重试，切到后台也不丢。",
                MwViews.TEXT_2, 12.5f)));

        // 状态卡
        final LinearLayout st = MwViews.card(this, 4);
        statusLine = MwViews.body(this, "加载中…", MwViews.TEXT, 13.5f);
        st.addView(statusLine);
        root.addView(pad(st));

        // 操作条：自检任务 + 清空已完成
        final LinearLayout ops = new LinearLayout(this);
        ops.setOrientation(LinearLayout.HORIZONTAL);
        ops.setGravity(Gravity.CENTER_VERTICAL);
        ops.setPadding(MwViews.dp(this, 16), MwViews.dp(this, 12), MwViews.dp(this, 16), 0);

        final TextView btnTest = MwViews.pillButton(this, "运行自检任务", true,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        onSelfTest();
                    }
                });
        ops.addView(btnTest);

        btnClear = MwViews.pillButton(this, "清空已完成", false,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        onClear();
                    }
                });
        final LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = MwViews.dp(this, 10);
        ops.addView(btnClear, clp);
        root.addView(ops);

        final TextView tip = MwViews.body(this,
                "自检任务是占位工作，只走一遍队列 / 进度条 / 通知 / 取消，不改动任何文件。",
                MwViews.TEXT_3, 11.5f);
        tip.setPadding(MwViews.dp(this, 16), MwViews.dp(this, 6), MwViews.dp(this, 16), 0);
        root.addView(tip);

        root.addView(MwViews.section(this, "进行中"));
        activeBox = new LinearLayout(this);
        activeBox.setOrientation(LinearLayout.VERTICAL);
        activeBox.setPadding(MwViews.dp(this, 16), 0, MwViews.dp(this, 16), 0);
        root.addView(activeBox);

        root.addView(MwViews.section(this, "历史"));
        historyBox = new LinearLayout(this);
        historyBox.setOrientation(LinearLayout.VERTICAL);
        historyBox.setPadding(MwViews.dp(this, 16), 0, MwViews.dp(this, 16), 0);
        root.addView(historyBox);

        return scroll;
    }

    private View pad(View v) {
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(MwViews.dp(this, 18), 0, MwViews.dp(this, 18), 0);
        box.addView(v);
        return box;
    }

    // ---------------------------------------------------------------- 渲染

    private void refresh() {
        final List<Job> all = JobCenter.list();
        int running = 0;
        int queued = 0;
        int done = 0;
        final StringBuilder sb = new StringBuilder();
        for (int i = 0; i < all.size(); i++) {
            final Job j = all.get(i);
            if (Job.RUNNING.equals(j.state)) {
                running++;
            } else if (Job.QUEUED.equals(j.state)) {
                queued++;
            } else {
                done++;
            }
            sb.append(j.id).append(j.state).append(JobCenter.canRetry(j.id) ? 'r' : '-').append('|');
        }

        // 状态卡
        String st;
        if (all.isEmpty()) {
            st = "还没有任务。提交一个长任务后，会在这里出现并自动排队。";
        } else if (running + queued == 0) {
            st = "当前没有运行中的任务 · 历史 " + done + " 条";
        } else {
            st = running + " 个进行中 · " + queued + " 个排队"
                    + (done > 0 ? " · 历史 " + done + " 条" : "");
        }
        statusLine.setText(st);
        btnClear.setVisibility(done > 0 ? View.VISIBLE : View.GONE);

        final String s = sb.toString();
        if (!s.equals(sig)) {
            sig = s;
            rebuild(all);
        } else {
            for (int i = 0; i < all.size(); i++) {
                final Job j = all.get(i);
                final Row r = rows.get(j.id);
                if (r != null) {
                    r.apply(j);
                }
            }
        }
    }

    private void rebuild(List<Job> all) {
        rows.clear();
        activeBox.removeAllViews();
        historyBox.removeAllViews();
        int activeN = 0;
        int historyN = 0;
        for (int i = 0; i < all.size(); i++) {
            final Job j = all.get(i);
            final Row r = buildRow(j);
            rows.put(j.id, r);
            if (j.active()) {
                activeBox.addView(r.card, rowLp(activeN == 0 ? 0 : 8));
                activeN++;
            } else {
                historyBox.addView(r.card, rowLp(historyN == 0 ? 0 : 8));
                historyN++;
            }
        }
        if (activeN == 0) {
            activeBox.addView(MwViews.body(this, "没有进行中的任务。", MwViews.TEXT_3, 12.5f));
        }
        if (historyN == 0) {
            historyBox.addView(MwViews.body(this, "还没有历史记录。", MwViews.TEXT_3, 12.5f));
        }
    }

    private LinearLayout.LayoutParams rowLp(int topDp) {
        final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = MwViews.dp(this, topDp);
        return lp;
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
        if (Job.QUEUED.equals(state)) {
            return MwViews.text2(this);
        }
        return MwViews.text3(this);
    }

    private Row buildRow(final Job job) {
        final Row r = new Row();
        r.id = job.id;
        r.card = MwViews.card(this, 0);

        // 标题行：标题 + 状态 chip
        final LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        r.title = new TextView(this);
        r.title.setText(job.title);
        r.title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        r.title.setTextColor(MwViews.text(this));
        com.mineways.ui.MwDefaultFonts.apply(r.title, 700, false);
        r.title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        r.title.setSingleLine(true);
        head.addView(r.title, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.chip = MwViews.chip(this, job.stateLabel(), stateColor(job.state));
        final LinearLayout.LayoutParams chlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chlp.leftMargin = MwViews.dp(this, 8);
        head.addView(r.chip, chlp);
        r.card.addView(head);

        if (job.detail != null && job.detail.length() > 0) {
            final TextView d = MwViews.body(this, job.detail, MwViews.TEXT_3, 12f);
            d.setPadding(0, MwViews.dp(this, 4), 0, 0);
            r.card.addView(d);
        }

        // 进度条（只在排队/进行中出现）
        if (job.active()) {
            r.bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            r.bar.setMax(100);
            r.bar.setMinimumHeight(MwViews.dp(this, 6));
            final int pct = job.percent();
            r.bar.setIndeterminate(false);
            r.bar.setProgress(Math.max(0, pct));
            MwViews.styleProgressBar(r.bar, MwViews.style(this));
            final LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, MwViews.dp(this, 6));
            blp.topMargin = MwViews.dp(this, 10);
            r.card.addView(r.bar, blp);
        }

        // 进度文字 / 结果 / 错误
        r.msg = MwViews.body(this, "", MwViews.TEXT_2, 12.5f);
        r.msg.setPadding(0, MwViews.dp(this, job.active() ? 6 : 8), 0, 0);
        r.card.addView(r.msg);

        r.extra = MwViews.body(this, "", MwViews.TEXT_2, 12f);
        r.extra.setPadding(0, MwViews.dp(this, 4), 0, 0);
        r.extra.setVisibility(View.GONE);
        r.card.addView(r.extra);

        // 操作按钮
        final LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setPadding(0, MwViews.dp(this, 10), 0, 0);
        int btnN = 0;

        if (job.active()) {
            final TextView cancel = MwViews.link(this, "取消", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (JobCenter.cancel(job.id)) {
                        toast("已取消：" + job.title);
                    }
                }
            });
            actions.addView(cancel, btnLp(btnN++));
        } else {
            if (JobCenter.canRetry(job.id)) {
                final TextView retry = MwViews.link(this, "重试", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        final String nid = JobCenter.retry(job.id);
                        toast(nid == null ? "这个任务没法重试，请重新发起" : "已重新提交：" + job.title);
                    }
                });
                actions.addView(retry, btnLp(btnN++));
            }
            final TextView remove = MwViews.link(this, "移除", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    JobCenter.remove(job.id);
                }
            });
            actions.addView(remove, btnLp(btnN++));
        }
        r.card.addView(actions);

        r.apply(job);
        return r;
    }

    private LinearLayout.LayoutParams btnLp(int index) {
        final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (index > 0) {
            lp.leftMargin = MwViews.dp(this, 8);
        }
        return lp;
    }

    // ---------------------------------------------------------------- 动作

    private void onSelfTest() {
        final String id = JobSelftest.start();
        if (id == null) {
            toast("任务中心已被云端关闭，提交不了");
            return;
        }
        toast("已提交自检任务，可以切到别的应用看看通知");
    }

    private void onClear() {
        final int n = JobCenter.clearFinished();
        toast(n > 0 ? "已清空 " + n + " 条历史记录" : "没有可清空的记录");
    }

    private void askNotification() {
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
                    com.mineways.plugin.PluginHooks.requestPermission(JobCenterActivity.this,
                            new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 91);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    // ---------------------------------------------------------------- 行持有者

    private static final class Row {
        String id;
        LinearLayout card;
        TextView title;
        TextView chip;
        ProgressBar bar;
        TextView msg;
        TextView extra;

        void apply(Job j) {
            title.setText(j.title);
            if (j.active() && bar != null) {
                final int pct = j.percent();
                if (pct >= 0) {
                    bar.setProgress(pct);
                }
            }
            final StringBuilder line = new StringBuilder();
            if (j.active() && j.percent() >= 0) {
                line.append(j.percent()).append("%");
            }
            if (j.message != null && j.message.length() > 0) {
                if (line.length() > 0) {
                    line.append(" · ");
                }
                line.append(j.message);
            }
            if (!j.active() && j.finishedAt > 0) {
                if (line.length() > 0) {
                    line.append(" · ");
                }
                line.append(DateFormat.format("MM-dd HH:mm", j.finishedAt));
            }
            msg.setText(line.toString());

            String ex = "";
            boolean danger = false;
            if (Job.DONE.equals(j.state) && j.result != null && j.result.length() > 0) {
                ex = "结果：" + j.result;
            } else if (Job.FAILED.equals(j.state) && j.error != null && j.error.length() > 0) {
                ex = "错误：" + j.error;
                danger = true;
            } else if (Job.INTERRUPTED.equals(j.state)) {
                ex = "进程被系统回收时任务还没跑完。可以点重试重新发起。";
            }
            if (ex.length() > 0) {
                extra.setVisibility(View.VISIBLE);
                extra.setText(ex);
                extra.setTextColor(danger ? MwViews.danger(extra.getContext()) : MwViews.text2(extra.getContext()));
            } else {
                extra.setVisibility(View.GONE);
            }
        }
    }
}
