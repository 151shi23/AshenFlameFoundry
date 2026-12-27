package com.mineways.komi;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Html;
import android.text.TextUtils;
import android.text.method.LinkMovementMethod;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.komicore.KomiCore;
import com.komicore.asset.AssetSelector;
import com.komicore.discovery.ReadmeFetcher;
import com.komicore.download.MultiSourceDownloader;
import com.komicore.model.Release;
import com.komicore.model.Repo;
import com.mineways.ui.MwViews;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 开源应用详情：版本解析、README（自动中文）、镜像下载与安装。 */
public class KomiDetailActivity extends Activity {

    private static final List<String> APK_EXT = Collections.singletonList(".apk");

    private final Handler ui = new Handler(Looper.getMainLooper());

    private String owner;
    private String name;
    private String htmlUrl;

    private TextView nameView;
    private TextView fullView;
    private TextView descView;
    private TextView metaView;
    private TextView downloadBtn;
    private TextView releaseStatus;
    private TextView releaseDetail;
    private LinearLayout progressBox;
    private ProgressBar progressBar;
    private TextView progressText;
    private TextView readmeToggle;
    private TextView readmeStatus;
    private TextView readmeView;

    private Release release;
    private Release.Asset asset;
    private File apkFile;
    private boolean downloading;
    private long downloadStart;

    private String mdOriginal;
    private String mdZh;
    private boolean showingZh;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (!KomiFlags.on()) {
            KomiUi.toast(this, "开源商店已被云端关闭");
            finish();
            return;
        }
        owner = safe(getIntent().getStringExtra("owner"));
        name = safe(getIntent().getStringExtra("name"));
        htmlUrl = safe(getIntent().getStringExtra("html"));
        if (name.isEmpty()) {
            KomiUi.toast(this, "缺少仓库信息");
            finish();
            return;
        }
        if (htmlUrl.isEmpty() && !owner.isEmpty()) {
            htmlUrl = "https://github.com/" + owner + "/" + name;
        }
        setContentView(buildUi());
        com.mineways.ui.MwSecondaryPageShell.install(this,
                com.mineways.ui.MwSecondaryPageShell.Kind.DETAIL,
                "开源应用详情", "查看项目说明、Release 与 APK");
        fillFromIntent();
        loadDetail();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == KomiInstall.REQ_UNKNOWN_SOURCES
                && apkFile != null && KomiInstall.canInstall(this)) {
            KomiInstall.install(this, apkFile);
        }
    }

    // ------------------------------------------------------------------ 界面

    private View buildUi() {
        LinearLayout col = KomiUi.page(this);
        col.addView(com.mineways.ui.MwSecondaryPageShell.header(this,
                com.mineways.ui.MwSecondaryPageShell.Kind.DETAIL,
                "开源应用详情", "查看项目说明、Release 与 APK"));

        LinearLayout head = KomiUi.card(this, 0);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.TOP);
        row.addView(KomiUi.monogram(this, name));

        LinearLayout names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        nlp.leftMargin = KomiUi.dp(this, 12);
        row.addView(names, nlp);

        nameView = KomiUi.text(this, name, 20f, MwViews.TEXT, true);
        names.addView(nameView);
        fullView = KomiUi.text(this, owner.isEmpty() ? "" : owner + "/" + name,
                12f, MwViews.TEXT_3, false);
        names.addView(fullView);
        head.addView(row);

        descView = KomiUi.text(this, "", 13.5f, MwViews.TEXT_2, false);
        descView.setPadding(0, KomiUi.dp(this, 12), 0, 0);
        head.addView(descView);

        metaView = KomiUi.text(this, "", 11.5f, MwViews.TEXT_3, false);
        metaView.setPadding(0, KomiUi.dp(this, 10), 0, 0);
        head.addView(metaView);

        HorizontalScrollView actions = new HorizontalScrollView(this);
        actions.setHorizontalScrollBarEnabled(false);
        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setPadding(0, KomiUi.dp(this, 16), 0, 0);

        downloadBtn = MwViews.pillButton(this,
                KomiFlags.install() ? "下载并安装" : "下载 APK", true, v -> startDownload());
        buttons.addView(downloadBtn);

        TextView browser = MwViews.pillButton(this, "浏览器打开", false, v -> openBrowser());
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.leftMargin = KomiUi.dp(this, 8);
        buttons.addView(browser, blp);

        TextView copy = MwViews.pillButton(this, "复制地址", false, v -> copyUrl());
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = KomiUi.dp(this, 8);
        buttons.addView(copy, clp);

        actions.addView(buttons, new HorizontalScrollView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        head.addView(actions);
        col.addView(head);

        LinearLayout releaseCard = KomiUi.card(this, 12);
        releaseCard.addView(KomiUi.section(this, "安装包"));
        releaseStatus = KomiUi.text(this, "正在查找最新版本…", 13f, MwViews.TEXT_2, false);
        releaseCard.addView(releaseStatus);
        releaseDetail = KomiUi.text(this, "", 11.5f, MwViews.TEXT_3, false);
        releaseDetail.setPadding(0, KomiUi.dp(this, 6), 0, 0);
        releaseCard.addView(releaseDetail);

        progressBox = new LinearLayout(this);
        progressBox.setOrientation(LinearLayout.VERTICAL);
        progressBox.setPadding(0, KomiUi.dp(this, 12), 0, 0);
        progressBox.setVisibility(View.GONE);
        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgressTintList(android.content.res.ColorStateList.valueOf(
                MwViews.style(this).accent));
        progressBox.addView(progressBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, KomiUi.dp(this, 6)));
        progressText = KomiUi.text(this, "", 11.5f, MwViews.TEXT_3, false);
        progressText.setPadding(0, KomiUi.dp(this, 6), 0, 0);
        progressBox.addView(progressText);
        releaseCard.addView(progressBox);
        col.addView(releaseCard);

        LinearLayout readmeCard = KomiUi.card(this, 12);
        LinearLayout readmeHead = new LinearLayout(this);
        readmeHead.setOrientation(LinearLayout.HORIZONTAL);
        readmeHead.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = KomiUi.text(this, "项目介绍", 12.5f, MwViews.TEXT_2, true);
        readmeHead.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        readmeToggle = KomiUi.tab(this, "看原文", false, v -> toggleReadme());
        readmeToggle.setVisibility(View.GONE);
        readmeHead.addView(readmeToggle);
        readmeCard.addView(readmeHead);

        readmeStatus = KomiUi.text(this, "正在读取项目介绍…", 12f, MwViews.TEXT_3, false);
        readmeStatus.setPadding(0, KomiUi.dp(this, 8), 0, 0);
        readmeCard.addView(readmeStatus);

        readmeView = MwViews.body(this, "", MwViews.TEXT_2, 13f);
        readmeView.setPadding(0, KomiUi.dp(this, 8), 0, 0);
        readmeView.setTextIsSelectable(true);
        readmeView.setMovementMethod(LinkMovementMethod.getInstance());
        readmeView.setLinkTextColor(MwViews.style(this).accent);
        readmeCard.addView(readmeView);
        col.addView(readmeCard);

        return KomiUi.wrap(this, col);
    }

    private void fillFromIntent() {
        if (nameView != null) {
            nameView.setText(name);
        }
        if (fullView != null && !owner.isEmpty()) {
            fullView.setText(owner + "/" + name);
        }
        String desc = safe(getIntent().getStringExtra("desc"));
        if (descView != null && !desc.isEmpty()) {
            descView.setText(desc);
        }
        long stars = getIntent().getLongExtra("stars", 0L);
        if (metaView != null && stars > 0) {
            metaView.setText("★ " + KomiEngine.stars(stars));
        }
    }

    // ------------------------------------------------------------------ 取数

    private void loadDetail() {
        KomiEngine.io().execute(() -> {
            final KomiCore core = KomiEngine.core(getApplicationContext());
            Repo repo = null;
            try {
                repo = core.repoDetail(owner, name);
            } catch (Throwable ignored) {
                // 详情可以失败，用列表页带过来的字段继续解析版本
            }
            if (repo == null) {
                repo = core.getIndex().get(owner + "/" + name);
            }
            final Repo frepo = repo;
            ui.post(() -> {
                if (gone()) {
                    return;
                }
                if (frepo != null) {
                    applyRepo(frepo);
                }
            });

            List<Release> rels = null;
            try {
                rels = core.releases(owner, name, false);
                if (rels == null || rels.isEmpty()) {
                    rels = core.releases(owner, name, true);
                }
            } catch (Throwable ignored) {
            }
            Release chosen = null;
            Release.Asset best = null;
            if (rels != null) {
                for (Release r : rels) {
                    if (r == null || r.draft) {
                        continue;
                    }
                    Release.Asset a = AssetSelector.chooseBest(r.assets,
                            KomiEngine.arch(), APK_EXT);
                    if (a != null) {
                        chosen = r;
                        best = a;
                        break;
                    }
                }
                if (chosen == null && !rels.isEmpty()) {
                    chosen = rels.get(0);
                }
            }
            final Release frel = chosen;
            final Release.Asset fasset = best;
            ui.post(() -> {
                if (gone()) {
                    return;
                }
                applyRelease(frel, fasset);
            });

            loadReadme(core);
        });
    }

    private void applyRepo(Repo r) {
        if (r == null) {
            return;
        }
        if (!TextUtils.isEmpty(r.name)) {
            nameView.setText(r.name);
        }
        String full = TextUtils.isEmpty(r.fullName) ? owner + "/" + name : r.fullName;
        fullView.setText(full);
        if (!TextUtils.isEmpty(r.description)) {
            descView.setText(r.description);
        }
        if (!TextUtils.isEmpty(r.htmlUrl)) {
            htmlUrl = r.htmlUrl;
        }
        StringBuilder meta = new StringBuilder();
        meta.append("★ ").append(KomiEngine.stars(r.stars));
        meta.append(" · Fork ").append(KomiEngine.stars(r.forks));
        if (!TextUtils.isEmpty(r.language)) {
            meta.append(" · ").append(r.language);
        }
        meta.append(" · ").append(KomiUi.license(r));
        String rel = KomiEngine.relative(r.pushedAt);
        if (!rel.isEmpty()) {
            meta.append(" · ").append(rel).append("更新");
        }
        metaView.setText(meta);
    }

    private void applyRelease(Release r, Release.Asset a) {
        release = r;
        asset = a;
        if (a != null) {
            releaseStatus.setText("最新版本 " + safe(r.tagName)
                    + (r.prerelease ? "（预发布）" : ""));
            StringBuilder d = new StringBuilder();
            d.append(a.name == null ? "APK" : a.name);
            d.append(" · ").append(KomiEngine.size(a.size));
            if (!TextUtils.isEmpty(r.publishedAt)) {
                d.append(" · ").append(date(r.publishedAt));
            }
            releaseDetail.setText(d);
            setDownloadEnabled(true);
        } else if (r != null) {
            releaseStatus.setText("最新版本 " + safe(r.tagName) + " 没有提供 APK");
            releaseDetail.setText("可以点「浏览器打开」去项目主页查看其他安装方式");
            setDownloadEnabled(false);
        } else {
            releaseStatus.setText("没有找到发布版本");
            releaseDetail.setText("这个项目可能尚未发布 Release，或只提供源码");
            setDownloadEnabled(false);
        }
    }

    private void loadReadme(final KomiCore core) {
        String md = null;
        boolean localized = false;
        try {
            ReadmeFetcher.Result r = core.readme(owner, name);
            if (r != null) {
                md = r.markdown;
                localized = r.localized;
            }
        } catch (Throwable ignored) {
        }
        final String original = cap(md);
        final boolean zhNative = localized;
        ui.post(() -> {
            if (gone()) {
                return;
            }
            if (TextUtils.isEmpty(original)) {
                readmeStatus.setText("这个项目没有 README");
                return;
            }
            mdOriginal = original;
            readmeStatus.setVisibility(View.GONE);
            showMd(original);
            if (zhNative || !KomiFlags.translate()) {
                return;
            }
            readmeStatus.setVisibility(View.VISIBLE);
            readmeStatus.setText("正在翻译成中文…");
        });
        if (TextUtils.isEmpty(original) || zhNative || !KomiFlags.translate()) {
            return;
        }
        String zh = null;
        try {
            zh = core.translateMd(original);
        } catch (Throwable ignored) {
        }
        final String fzh = zh;
        ui.post(() -> {
            if (gone()) {
                return;
            }
            if (TextUtils.isEmpty(fzh)) {
                readmeStatus.setText("翻译失败，已显示原文");
                return;
            }
            mdZh = fzh;
            showingZh = true;
            readmeStatus.setVisibility(View.GONE);
            readmeToggle.setText("看原文");
            readmeToggle.setVisibility(View.VISIBLE);
            showMd(fzh);
        });
    }

    private void showMd(String md) {
        readmeView.setText(Html.fromHtml(KomiMd.toHtml(md), Html.FROM_HTML_MODE_LEGACY));
    }

    private void toggleReadme() {
        if (mdOriginal == null) {
            return;
        }
        if (showingZh) {
            showingZh = false;
            readmeToggle.setText("看中文");
            showMd(mdOriginal);
        } else if (mdZh != null) {
            showingZh = true;
            readmeToggle.setText("看原文");
            showMd(mdZh);
        }
    }

    // ------------------------------------------------------------------ 下载

    private void startDownload() {
        if (downloading) {
            return;
        }
        if (asset == null) {
            KomiUi.toast(this, "这个版本没有可下载的 APK");
            return;
        }
        if (!KomiEngine.quotaLeft(this)) {
            KomiUi.toast(this, "下载次数已用完：" + KomiEngine.quotaText(this));
            return;
        }
        KomiEngine.markDownload(this);
        downloading = true;
        downloadStart = System.currentTimeMillis();
        downloadBtn.setEnabled(false);
        downloadBtn.setAlpha(0.5f);
        downloadBtn.setText("下载中…");
        progressBox.setVisibility(View.VISIBLE);
        progressBar.setProgress(0);
        progressText.setText("准备下载…");

        final Release.Asset a = asset;
        KomiEngine.io().execute(() -> {
            MultiSourceDownloader.DownloadResult res = null;
            String err = null;
            try {
                KomiCore core = KomiEngine.core(getApplicationContext());
                File dir = KomiEngine.downloadDir(getApplicationContext());
                res = core.downloadVia(KomiFlags.mirror(), a.browserDownloadUrl, dir, a.name,
                        (done, total, percent) -> ui.post(() -> {
                            if (gone()) {
                                return;
                            }
                            progressBar.setProgress(Math.max(0, Math.min(100, percent)));
                            long sec = Math.max(1,
                                    (System.currentTimeMillis() - downloadStart) / 1000L);
                            double speed = done / 1048576.0 / sec;
                            progressText.setText(String.format(Locale.CHINA,
                                    "%d%% · %s / %s · %.1f MB/s", percent,
                                    KomiEngine.size(done), KomiEngine.size(total), speed));
                        }));
            } catch (Throwable t) {
                err = friendly(t);
            }
            final MultiSourceDownloader.DownloadResult fres = res;
            final String ferr = err;
            ui.post(() -> {
                downloading = false;
                if (gone()) {
                    return;
                }
                downloadBtn.setEnabled(true);
                downloadBtn.setAlpha(1f);
                downloadBtn.setText("重新下载");
                progressBox.setVisibility(View.GONE);
                if (fres == null || fres.file == null || !fres.file.isFile()) {
                    KomiUi.toast(KomiDetailActivity.this, "下载失败：" + ferr);
                    return;
                }
                apkFile = fres.file;
                afterDownloaded();
            });
        });
    }

    private void afterDownloaded() {
        String msg = apkFile.getName() + "\n" + KomiEngine.size(apkFile.length());
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("下载完成");
        b.setMessage(msg);
        if (KomiFlags.install()) {
            b.setPositiveButton("安装", (d, w) -> {
                if (KomiInstall.canInstall(this)) {
                    KomiInstall.install(this, apkFile);
                } else {
                    askInstallPermission();
                }
            });
        }
        b.setNeutralButton("保存到下载", (d, w) -> {
            String p = KomiInstall.saveToDownloads(this, apkFile);
            KomiUi.toast(this, p == null ? "保存失败，文件仍在应用缓存目录" : "已保存到 " + p);
        });
        b.setNegativeButton("取消", null);
        b.show();
    }

    private void askInstallPermission() {
        new AlertDialog.Builder(this)
                .setTitle("需要安装权限")
                .setMessage("系统要求先允许本应用「安装未知应用」，授权后会自动继续安装。")
                .setPositiveButton("去设置",
                        (d, w) -> KomiInstall.openUnknownSources(this))
                .setNegativeButton("取消", null)
                .show();
    }

    // ------------------------------------------------------------------ 杂项

    private void setDownloadEnabled(boolean on) {
        downloadBtn.setEnabled(on);
        downloadBtn.setAlpha(on ? 1f : 0.45f);
    }

    private void openBrowser() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(htmlUrl)));
        } catch (Throwable t) {
            KomiUi.toast(this, "没有可用的浏览器");
        }
    }

    private void copyUrl() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("repo", htmlUrl));
                KomiUi.toast(this, "地址已复制");
            }
        } catch (Throwable ignored) {
        }
    }

    private String cap(String md) {
        if (md == null) {
            return null;
        }
        int max = KomiFlags.readmeMax();
        if (md.length() <= max) {
            return md;
        }
        return md.substring(0, max) + "\n\n（内容过长，仅显示前 " + max + " 个字符）";
    }

    private boolean gone() {
        return isFinishing() || isDestroyed();
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private static String date(String iso) {
        long t = Repo.parseIso(iso);
        if (t <= 0) {
            return "";
        }
        return new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(new Date(t));
    }

    private static String friendly(Throwable t) {
        String m = t == null ? "" : String.valueOf(t.getMessage());
        String low = m.toLowerCase(Locale.ROOT);
        if (low.contains("403") || low.contains("rate limit")) {
            return "GitHub 接口限流，请稍后再试";
        }
        if (low.contains("unable to resolve host") || low.contains("unknownhost")
                || low.contains("timed out") || low.contains("timeout")) {
            return "网络不可用或连接超时";
        }
        return TextUtils.isEmpty(m) ? "未知错误" : m;
    }
}
