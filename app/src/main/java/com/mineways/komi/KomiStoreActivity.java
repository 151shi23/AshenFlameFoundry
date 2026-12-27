package com.mineways.komi;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.komicore.KomiCore;
import com.komicore.model.Repo;
import com.mineways.ui.MwViews;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 开源商店：GitHub 开源安卓应用的热门 / 最近更新 / 搜索 / 已浏览。
 * 引擎为纯 Java 的 KomiCore（无第三方依赖），界面沿用首页玻璃材质。
 */
public class KomiStoreActivity extends Activity {

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final AtomicInteger generation = new AtomicInteger();

    private LinearLayout chipsInner;
    private LinearLayout listBox;
    private TextView status;
    private TextView quota;
    private EditText search;
    private String tab = "hot";
    private boolean loading;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (!KomiFlags.on()) {
            KomiUi.toast(this, "开源商店已被云端关闭");
            finish();
            return;
        }
        setContentView(buildUi());
        com.mineways.ui.MwSecondaryPageShell.install(this,
                com.mineways.ui.MwSecondaryPageShell.Kind.LIST,
                "开源商店", "浏览 GitHub 开源应用，查看版本并下载");
        load("hot");
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshQuota();
    }

    // ------------------------------------------------------------------ 界面

    private View buildUi() {
        LinearLayout col = KomiUi.page(this);
        col.addView(com.mineways.ui.MwSecondaryPageShell.header(this,
                com.mineways.ui.MwSecondaryPageShell.Kind.LIST,
                "开源商店", "浏览 GitHub 开源应用，查看版本并下载"));

        LinearLayout intro = new LinearLayout(this);
        intro.setOrientation(LinearLayout.HORIZONTAL);
        intro.setGravity(Gravity.CENTER_VERTICAL);
        TextView tip = KomiUi.text(this, "发现并安装 GitHub 上的开源安卓应用", 12.5f,
                MwViews.TEXT_2, false);
        intro.addView(tip, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        quota = KomiUi.text(this, "", 11f, MwViews.TEXT_3, false);
        intro.addView(quota);
        col.addView(intro);

        if (KomiFlags.search()) {
            col.addView(buildSearchRow());
        }

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setClipToPadding(false);
        chipsInner = new LinearLayout(this);
        chipsInner.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(chipsInner, new HorizontalScrollView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = KomiUi.dp(this, 12);
        col.addView(hs, hlp);
        rebuildChips();

        status = KomiUi.text(this, "", 12.5f, MwViews.TEXT_3, false);
        status.setPadding(0, KomiUi.dp(this, 14), 0, 0);
        col.addView(status);

        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        col.addView(listBox);

        TextView footer = KomiUi.text(this,
                "数据来自 GitHub 公开 API，仅收录开源项目。安装第三方应用前请自行确认来源可信。",
                11f, MwViews.TEXT_3, false);
        footer.setPadding(0, KomiUi.dp(this, 20), 0, KomiUi.dp(this, 8));
        col.addView(footer);

        return KomiUi.wrap(this, col);
    }

    private View buildSearchRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, KomiUi.dp(this, 10), 0, 0);

        search = MwViews.input(this, "搜索开源应用，例如 termux、阅读、音乐");
        search.setSingleLine(true);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        search.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                submitSearch();
                return true;
            }
            return false;
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        slp.rightMargin = KomiUi.dp(this, 8);
        row.addView(search, slp);

        TextView go = KomiUi.tab(this, "搜索", true, v -> submitSearch());
        row.addView(go);
        return row;
    }

    private void submitSearch() {
        String q = search == null ? "" : search.getText().toString().trim();
        if (TextUtils.isEmpty(q)) {
            KomiUi.toast(this, "先输入关键词");
            return;
        }
        if (search != null) {
            search.clearFocus();
        }
        load("search");
    }

    private void rebuildChips() {
        if (chipsInner == null) {
            return;
        }
        chipsInner.removeAllViews();
        addChip("热门", "hot", KomiFlags.recent() || KomiFlags.local() || false);
        if (KomiFlags.recent()) {
            addChip("最近更新", "recent", true);
        }
        if (KomiFlags.local()) {
            addChip("已浏览", "local", true);
        }
        if ("search".equals(tab)) {
            addChip("搜索结果", "search", true);
        }
        TextView refresh = KomiUi.tab(this, "刷新", false, v -> load(tab));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = KomiUi.dp(this, 8);
        chipsInner.addView(refresh, lp);
    }

    private void addChip(String label, String key, boolean enabled) {
        boolean active = key.equals(tab);
        TextView chip = KomiUi.tab(this, label, active, enabled ? v -> load(key) : null);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = KomiUi.dp(this, 8);
        chipsInner.addView(chip, lp);
    }

    private void refreshQuota() {
        if (quota != null) {
            quota.setText(KomiEngine.quotaText(this));
        }
    }

    // ------------------------------------------------------------------ 取数

    private void load(final String which) {
        if (loading) {
            return;
        }
        tab = which;
        rebuildChips();
        final String q = search == null ? "" : search.getText().toString().trim();
        if ("search".equals(which) && TextUtils.isEmpty(q)) {
            KomiUi.toast(this, "先输入关键词");
            return;
        }
        final int gen = generation.incrementAndGet();
        loading = true;
        layoutLoading();
        KomiEngine.io().execute(() -> {
            String err = null;
            List<Repo> data = null;
            try {
                KomiCore core = KomiEngine.core(getApplicationContext());
                int n = KomiFlags.pageSize();
                int fetch = Math.min(100, n * 2);
                if ("hot".equals(which)) {
                    // 查询本身已限定 topic:android，这里只去重，不再用关键词二次过滤
                    // （search 结果里 topics 字段不一定回传，再过滤会把列表削到个位数）
                    data = KomiEngine.dedupe(core.trending(Math.max(10, fetch)));
                } else if ("recent".equals(which)) {
                    data = KomiEngine.dedupe(core.recentlyUpdated(Math.max(10, fetch)));
                } else if ("local".equals(which)) {
                    data = new ArrayList<>(KomiEngine.dedupe(core.getIndex().all()));
                    Collections.sort(data, new Comparator<Repo>() {
                        @Override
                        public int compare(Repo a, Repo b) {
                            return Long.compare(b.stars, a.stars);
                        }
                    });
                } else {
                    data = KomiEngine.androidOnly(core.search(q, Math.max(10, fetch)));
                }
                if (data != null && data.size() > n) {
                    data = new ArrayList<>(data.subList(0, n));
                }
            } catch (Throwable t) {
                err = friendly(t);
            }
            final String ferr = err;
            final List<Repo> fdata = data;
            final String fq = q;
            ui.post(() -> {
                if (isFinishing() || isDestroyed() || gen != generation.get()) {
                    return;
                }
                loading = false;
                if (ferr != null) {
                    showError(ferr);
                } else {
                    render(fdata == null ? new ArrayList<>() : fdata, fq);
                }
            });
        });
    }

    private void layoutLoading() {
        status.setVisibility(View.VISIBLE);
        status.setText("正在加载…");
        listBox.removeAllViews();
    }

    private void showError(String msg) {
        listBox.removeAllViews();
        status.setVisibility(View.VISIBLE);
        status.setText("加载失败：" + msg);
        TextView retry = KomiUi.tab(this, "重试", false, v -> load(tab));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = KomiUi.dp(this, 12);
        listBox.addView(retry, lp);
    }

    private void render(List<Repo> list, String q) {
        listBox.removeAllViews();
        if (list.isEmpty()) {
            status.setVisibility(View.VISIBLE);
            status.setText("没有找到" + ("search".equals(tab) && !TextUtils.isEmpty(q)
                    ? "「" + q + "」相关的" : "") + "开源应用");
            TextView other = KomiUi.tab(this, "看看热门", false, v -> load("hot"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = KomiUi.dp(this, 12);
            listBox.addView(other, lp);
            return;
        }
        status.setVisibility(View.GONE);
        for (Repo r : list) {
            listBox.addView(repoCard(r));
        }
    }

    private View repoCard(final Repo r) {
        LinearLayout card = KomiUi.card(this, 10);
        card.setClickable(true);
        card.setOnClickListener(v -> openDetail(r));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.TOP);
        row.addView(KomiUi.monogram(this, r.name));

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ilp.leftMargin = KomiUi.dp(this, 12);
        row.addView(info, ilp);

        TextView title = KomiUi.text(this, TextUtils.isEmpty(r.name) ? r.fullName : r.name,
                16f, MwViews.TEXT, true);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        info.addView(title);

        TextView full = KomiUi.text(this, r.fullName == null ? "" : r.fullName,
                11.5f, MwViews.TEXT_3, false);
        full.setSingleLine(true);
        info.addView(full);

        if (!TextUtils.isEmpty(r.description)) {
            TextView desc = KomiUi.text(this, r.description, 13f, MwViews.TEXT_2, false);
            desc.setMaxLines(3);
            desc.setEllipsize(TextUtils.TruncateAt.END);
            desc.setPadding(0, KomiUi.dp(this, 6), 0, 0);
            info.addView(desc);
        }

        StringBuilder meta = new StringBuilder();
        meta.append("★ ").append(KomiEngine.stars(r.stars));
        if (!TextUtils.isEmpty(r.language)) {
            meta.append(" · ").append(r.language);
        }
        meta.append(" · ").append(KomiUi.license(r));
        String rel = KomiEngine.relative(r.pushedAt);
        if (!rel.isEmpty()) {
            meta.append(" · ").append(rel).append("更新");
        }
        TextView metaView = KomiUi.text(this, meta, 11f, MwViews.TEXT_3, false);
        metaView.setPadding(0, KomiUi.dp(this, 7), 0, 0);
        info.addView(metaView);

        card.addView(row);
        return card;
    }

    private void openDetail(Repo r) {
        String owner = r.owner == null ? "" : r.owner.login;
        if (TextUtils.isEmpty(owner) && r.fullName != null && r.fullName.contains("/")) {
            owner = r.fullName.substring(0, r.fullName.indexOf('/'));
        }
        Intent i = new Intent(this, KomiDetailActivity.class);
        i.putExtra("owner", owner);
        i.putExtra("name", r.name);
        i.putExtra("fullName", r.fullName);
        i.putExtra("desc", r.description);
        i.putExtra("stars", r.stars);
        i.putExtra("html", r.htmlUrl);
        startActivity(i);
    }

    private static String friendly(Throwable t) {
        String m = t == null ? "" : String.valueOf(t.getMessage());
        String low = m.toLowerCase();
        if (low.contains("403") || low.contains("rate limit")) {
            return "GitHub 接口限流，请稍后再试";
        }
        if (low.contains("unable to resolve host") || low.contains("unknownhost")
                || low.contains("timed out") || low.contains("timeout")
                || low.contains("failed to connect")) {
            return "网络不可用或连接超时";
        }
        return TextUtils.isEmpty(m) ? t.getClass().getSimpleName() : m;
    }
}
