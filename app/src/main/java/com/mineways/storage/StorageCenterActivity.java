package com.mineways.storage;

import android.app.Activity;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.mineways.kit.FeedbackKit;
import com.mineways.ui.MwDefaultFonts;
import com.mineways.ui.MwViews;

import java.util.List;

/**
 * 存储中心（M）：看本机占用、清理缓存、产物一目了然。
 *
 * <p>入口由本地功能层 {@code LocalFeatures} 声明，云控 {@code storage_on=0} 整条下架；
 * 页面内再查一次门禁。所有颜色/圆角来自 {@link MwViews}，深浅色与皮肤自动适配。
 */
public class StorageCenterActivity extends Activity {

    private TextView statusLine;
    private TextView btnClear;
    private TextView btnRescan;
    private LinearLayout overviewCard;
    private LinearLayout cacheBox;
    private LinearLayout dataBox;
    private LinearLayout cacheSection;
    private LinearLayout dataSection;
    private StorageCenter.Report report;
    private boolean busy;
    /** 扫描代次：清理/重复刷新时丢弃过期结果。 */
    private int gen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!StorageFlags.on()) {
            FeedbackKit.toast(this, "这个功能已被云端关闭");
            finish();
            return;
        }
        setContentView(buildUi());
        com.mineways.ui.MwSecondaryPageShell.install(this,
                com.mineways.ui.MwSecondaryPageShell.Kind.LIST,
                "存储中心", "本机占用与缓存管理");
        rescan();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (report != null && !busy) {
            rescan();
        }
    }

    // ---------------------------------------------------------------- 界面骨架

    private View buildUi() {
        final ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(MwViews.pageBackground(this));

        final LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(0, 0, 0, MwViews.dp(this, 32));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(MwViews.header(this, "本机工具", "存储中心", null));
        root.addView(pad(MwViews.body(this,
                "看清本机占用：缓存随时可清，导出产物和下载文件一律不动。", MwViews.TEXT_2, 12.5f)));

        // 总览卡：占用条 + 三段数字
        overviewCard = MwViews.card(this, 4);
        overviewCard.setPadding(MwViews.dp(this, 16), MwViews.dp(this, 14),
                MwViews.dp(this, 16), MwViews.dp(this, 14));
        statusLine = MwViews.body(this, "正在统计…", MwViews.TEXT, 14f);
        overviewCard.addView(statusLine);
        root.addView(pad(overviewCard));

        // 操作条
        final LinearLayout ops = new LinearLayout(this);
        ops.setOrientation(LinearLayout.HORIZONTAL);
        ops.setGravity(Gravity.CENTER_VERTICAL);
        ops.setPadding(MwViews.dp(this, 16), MwViews.dp(this, 12), MwViews.dp(this, 16), 0);

        btnClear = MwViews.pillButton(this, "清理缓存", true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onClearClick();
            }
        });
        ops.addView(btnClear);

        btnRescan = MwViews.pillButton(this, "重新扫描", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                rescan();
            }
        });
        final LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.leftMargin = MwViews.dp(this, 10);
        ops.addView(btnRescan, rlp);

        // 12dp 小间距
        root.addView(ops);

        cacheSection = new LinearLayout(this);
        cacheSection.setOrientation(LinearLayout.VERTICAL);
        root.addView(cacheSection);

        cacheBox = new LinearLayout(this);
        cacheBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(cacheBox);

        dataSection = new LinearLayout(this);
        dataSection.setOrientation(LinearLayout.VERTICAL);
        root.addView(dataSection);

        dataBox = new LinearLayout(this);
        dataBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(dataBox);

        final TextView tip = MwViews.body(this,
                "清理只作用于缓存目录（随时可再生成的临时文件）。导出产物在应用专属目录与「下载/MinewaysMobile」里，不会被清理。",
                MwViews.TEXT_3, 11.5f);
        tip.setPadding(MwViews.dp(this, 16), MwViews.dp(this, 14), MwViews.dp(this, 16), 0);
        root.addView(tip);

        return scroll;
    }

    private View pad(View v) {
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(MwViews.dp(this, 16), 0, MwViews.dp(this, 16), 0);
        box.addView(v);
        return box;
    }

    // ---------------------------------------------------------------- 扫描

    private void rescan() {
        if (busy) {
            return;
        }
        busy = true;
        final int myGen = ++gen;
        setBusyUi(true);
        final android.content.Context app = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final StorageCenter.Report r;
                try {
                    r = StorageCenter.scan(app);
                } catch (Throwable t) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (myGen != gen) return;
                            busy = false;
                            setBusyUi(false);
                            statusLine.setText("统计失败，请重试");
                        }
                    });
                    return;
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (myGen != gen) return;
                        report = r;
                        busy = false;
                        render(r);
                    }
                });
            }
        }, "storage-scan").start();
    }

    private void setBusyUi(boolean scanning) {
        if (btnClear != null) {
            btnClear.setAlpha(scanning ? 0.5f : 1f);
            btnClear.setEnabled(!scanning);
        }
        if (btnRescan != null) {
            btnRescan.setAlpha(scanning ? 0.5f : 1f);
            btnRescan.setEnabled(!scanning);
        }
    }

    // ---------------------------------------------------------------- 渲染

    private void render(StorageCenter.Report r) {
        setBusyUi(false);
        statusLine.setText("本机共占用 " + StorageCenter.format(r.cacheBytes + r.dataBytes)
                + "（缓存 " + StorageCenter.format(r.cacheBytes)
                + " · 产物与数据 " + StorageCenter.format(r.dataBytes) + "）");

        // 占用条：缓存 / 产物 两段按比例分宽
        while (overviewCard.getChildCount() > 1) {
            overviewCard.removeViewAt(1);
        }
        overviewCard.addView(buildBar(r));

        final LinearLayout legend = new LinearLayout(this);
        legend.setOrientation(LinearLayout.HORIZONTAL);
        legend.setGravity(Gravity.CENTER_VERTICAL);
        final LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.topMargin = MwViews.dp(this, 10);
        legend.setLayoutParams(llp);

        legend.addView(MwViews.chip(this, "缓存 " + StorageCenter.format(r.cacheBytes), MwViews.accent(this)));
        final TextView gap = new TextView(this);
        gap.setText("   ");
        legend.addView(gap);
        legend.addView(MwViews.chip(this, "产物与数据 " + StorageCenter.format(r.dataBytes), MwViews.info(this)));
        overviewCard.addView(legend);

        final TextView free = MwViews.body(this,
                "可用空间 " + StorageCenter.format(r.freeBytes)
                        + (r.totalBytes > 0 ? " / 共 " + StorageCenter.format(r.totalBytes) : ""),
                MwViews.TEXT_3, 11.5f);
        free.setPadding(0, MwViews.dp(this, 8), 0, 0);
        overviewCard.addView(free);

        // 按钮文案：带可清理大小
        btnClear.setText(r.cacheBytes > 0 ? "清理缓存 · " + StorageCenter.format(r.cacheBytes) : "清理缓存");
        btnClear.setAlpha(r.cacheBytes > 0 ? 1f : 0.55f);

        // 缓存清单
        cacheSection.removeAllViews();
        cacheBox.removeAllViews();
        cacheSection.addView(MwViews.section(this, "缓存（可清理）"));
        if (r.cache.isEmpty()) {
            cacheBox.addView(indented(MwViews.body(this, "缓存已经很干净了。", MwViews.TEXT_3, 12.5f)));
        } else {
            cacheBox.addView(cardWithRows(r.cache));
        }

        // 产物与数据清单
        dataSection.removeAllViews();
        dataBox.removeAllViews();
        dataSection.addView(MwViews.section(this, "产物与数据（不会清理）"));
        if (r.data.isEmpty()) {
            dataBox.addView(indented(MwViews.body(this, "还没有导出或下载产物。", MwViews.TEXT_3, 12.5f)));
        } else {
            dataBox.addView(cardWithRows(r.data));
        }
    }

    private View buildBar(StorageCenter.Report r) {
        final LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        final LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, MwViews.dp(this, 8));
        blp.topMargin = MwViews.dp(this, 10);
        bar.setLayoutParams(blp);

        final long used = r.cacheBytes + r.dataBytes;
        if (used <= 0) {
            final View empty = new View(this);
            empty.setBackground(MwViews.round(this, MwViews.hairline(this), 4));
            bar.addView(empty, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            return bar;
        }
        // 最小权重保证 1 字节的段也看得见
        final int wCache = (int) Math.max(1, Math.round(1000.0 * r.cacheBytes / used));
        final int wData = (int) Math.max(1, 1000 - wCache);

        if (r.cacheBytes > 0) {
            final View c = new View(this);
            c.setBackground(MwViews.round(this, MwViews.accent(this), 4));
            final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, wCache);
            bar.addView(c, lp);
        }
        if (r.dataBytes > 0) {
            final View d = new View(this);
            d.setBackground(MwViews.round(this, MwViews.info(this), 4));
            final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, wData);
            if (r.cacheBytes > 0) {
                lp.leftMargin = MwViews.dp(this, 2);
            }
            bar.addView(d, lp);
        }
        return bar;
    }

    private View cardWithRows(List<StorageCenter.Item> items) {
        final LinearLayout holder = new LinearLayout(this);
        holder.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.leftMargin = MwViews.dp(this, 16);
        hlp.rightMargin = MwViews.dp(this, 16);
        holder.setLayoutParams(hlp);

        final LinearLayout card = MwViews.card(this);
        card.setPadding(MwViews.dp(this, 4), MwViews.dp(this, 4),
                MwViews.dp(this, 4), MwViews.dp(this, 4));
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                card.addView(MwViews.divider(this));
            }
            card.addView(buildRow(items.get(i)));
        }
        holder.addView(card);
        return holder;
    }

    private View buildRow(StorageCenter.Item it) {
        final LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(MwViews.dp(this, 12), MwViews.dp(this, 12),
                MwViews.dp(this, 12), MwViews.dp(this, 12));

        final LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        final TextView title = new TextView(this);
        title.setText(it.label);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        MwDefaultFonts.apply(title, 600, false);
        title.setTextColor(MwViews.text(this));
        title.setMaxLines(2);
        left.addView(title);

        final String sub = (it.rawName.length() > 0 ? it.rawName + " · " : "")
                + it.files + " 个文件";
        final TextView subTv = new TextView(this);
        subTv.setText(sub);
        subTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        MwDefaultFonts.apply(subTv, 400, false);
        subTv.setTextColor(MwViews.text3(this));
        subTv.setPadding(0, MwViews.dp(this, 2), 0, 0);
        left.addView(subTv);

        row.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView size = new TextView(this);
        size.setText(StorageCenter.format(it.bytes));
        size.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        MwDefaultFonts.apply(size, 700, false);
        size.setTextColor(it.cache ? MwViews.accent(this) : MwViews.info(this));
        size.setGravity(Gravity.END);
        final LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.leftMargin = MwViews.dp(this, 12);
        row.addView(size, slp);
        return row;
    }

    private View indented(View v) {
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(MwViews.dp(this, 16), 0, MwViews.dp(this, 16), MwViews.dp(this, 4));
        box.addView(v);
        return box;
    }

    // ---------------------------------------------------------------- 动作

    private void onClearClick() {
        final StorageCenter.Report r = report;
        if (r == null) {
            FeedbackKit.toast(this, "还在统计中，稍等一下");
            return;
        }
        if (r.cacheBytes <= 0 && r.cache.isEmpty()) {
            FeedbackKit.toast(this, "缓存已经很干净了");
            return;
        }
        FeedbackKit.confirm(this, "清理缓存",
                "将清空 " + StorageCenter.format(r.cacheBytes) + " 缓存（图片缓存、音频缓存、临时文件）。\n\n"
                        + "导出产物、下载文件、偏好设置都不会受影响。",
                "清理", new Runnable() {
                    @Override
                    public void run() {
                        clearAsync();
                    }
                });
    }

    private void clearAsync() {
        if (busy) {
            return;
        }
        busy = true;
        final int myGen = ++gen;
        setBusyUi(true);
        statusLine.setText("正在清理缓存…");
        final android.content.Context app = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                long freed = 0;
                try {
                    freed = StorageCenter.clearCache(app);
                } catch (Throwable ignored) {
                }
                final long freedF = freed;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (myGen != gen) return;
                        busy = false;
                        FeedbackKit.toast(StorageCenterActivity.this,
                                freedF > 0 ? "已释放 " + StorageCenter.format(freedF) : "没有可清理的缓存");
                        rescan();
                    }
                });
            }
        }, "storage-clear").start();
    }
}
