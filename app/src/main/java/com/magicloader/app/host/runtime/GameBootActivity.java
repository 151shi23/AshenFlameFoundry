package com.magicloader.app.host.runtime;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.mineways.R;

import kotlin.Unit;

public final class GameBootActivity extends Activity {
    public static final String BOOT_THREAD = "MagicBoot";
    public static final String FAILED = "Minecraft could not start.";
    public static final String STARTING = "Starting Minecraft…";
    public static final String TAG = "MagicHost";

    private TextView status;
    private TextView detail;
    private ProgressBar progress;
    private LinearLayout actions;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (android.os.Build.VERSION.SDK_INT < 29) {
            finish();
            return;
        }

        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(5, 7, 10));

        ImageView artwork = new ImageView(this);
        artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);
        artwork.setImageResource(R.drawable.magicloader_launcher_hero);
        root.addView(artwork, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        View scrim = new View(this);
        scrim.setBackgroundResource(R.drawable.magicloader_hero_scrim);
        root.addView(scrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
        content.setPadding(dp(28), dp(28), dp(28), dp(52));
        FrameLayout.LayoutParams contentLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM);
        root.addView(content, contentLp);

        ImageView mark = new ImageView(this);
        mark.setImageResource(R.drawable.ic_magicloader);
        mark.setAlpha(0.92f);
        content.addView(mark, new LinearLayout.LayoutParams(dp(54), dp(54)));

        TextView title = new TextView(this);
        title.setText("Minecraft");
        title.setTextColor(Color.WHITE);
        title.setTextSize(32f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(-0.035f);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = dp(14);
        content.addView(title, titleLp);

        TextView edition = new TextView(this);
        edition.setText("基岩版 · Mineways 启动器");
        edition.setTextColor(0xCCFFFFFF);
        edition.setTextSize(12.5f);
        edition.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams editionLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        editionLp.topMargin = dp(4);
        content.addView(edition, editionLp);

        status = new TextView(this);
        status.setText("正在启动 Minecraft");
        status.setTextColor(Color.WHITE);
        status.setTextSize(15f);
        status.setTypeface(Typeface.DEFAULT_BOLD);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusLp.topMargin = dp(28);
        content.addView(status, statusLp);

        detail = new TextView(this);
        detail.setText("正在准备游戏库与渲染引擎…");
        detail.setTextColor(0x99FFFFFF);
        detail.setTextSize(11.5f);
        detail.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams detailLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        detailLp.topMargin = dp(6);
        content.addView(detail, detailLp);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setIndeterminate(true);
        progress.setIndeterminateTintList(ColorStateList.valueOf(Color.WHITE));
        progress.setProgressBackgroundTintList(ColorStateList.valueOf(0x33FFFFFF));
        LinearLayout.LayoutParams progressLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(2));
        progressLp.topMargin = dp(22);
        content.addView(progress, progressLp);

        actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER);
        actions.setVisibility(View.GONE);
        TextView retry = bootButton("重试", true);
        retry.setOnClickListener(v -> recreate());
        TextView back = bootButton("返回", false);
        back.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams retryLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        actions.addView(retry, retryLp);
        LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        backLp.leftMargin = dp(8);
        actions.addView(back, backLp);
        LinearLayout.LayoutParams actionsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionsLp.topMargin = dp(18);
        content.addView(actions, actionsLp);

        setContentView(root);

        content.setAlpha(0f);
        content.setTranslationY(dp(18));
        content.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(560)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        new Thread(this::boot, BOOT_THREAD).start();
    }

    private TextView bootButton(String label, boolean primary) {
        TextView button = new TextView(this);
        button.setText(label);
        button.setTextSize(13.5f);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(18), dp(12), dp(18), dp(12));
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(dp(100));
        if (primary) {
            background.setColor(Color.WHITE);
            button.setTextColor(Color.BLACK);
        } else {
            background.setColor(0x22FFFFFF);
            background.setStroke(dp(1), 0x44FFFFFF);
            button.setTextColor(Color.WHITE);
        }
        button.setBackground(background);
        return button;
    }

    private void boot() {
        Throwable failure = null;
        try {
            GameBoot.prepare(this, message -> {
                runOnUiThread(() -> {
                    if (detail != null) detail.setText(message);
                });
                return Unit.INSTANCE;
            });
        } catch (Throwable t) {
            failure = t;
        }

        // 关键一步：游戏 dex 现在已经进 pathList 了，这里先自己把
        // GameActivity → MainActivity → HostedGameActivity 这条继承链装一遍。
        // 目的有两个：
        //   1) 把 ART 的 VerifyError 提前到我们自己的 try/catch 里，能拿到完整 cause 链，
        //      而不是让 framework 在 Class.newInstance 里抛一个没有任何细节的
        //      "Rejecting class ... erroneous class ..."；
        //   2) 链不通时不要再 startActivity —— 那必然闪退，用户只会看到「启动不起来」。
        String probe = null;
        if (failure == null) {
            try {
                probe = com.mineways.magicloader.GameClassProbe.run(this, "post-prepare", true);
                if (probe.contains("FAIL  ")) {
                    failure = new IllegalStateException(
                            "游戏类装载失败：见下方探针报告（已写入 files/game_class_probe.log）");
                }
            } catch (Throwable t) {
                failure = t;
            }
        }

        final Throwable error = failure;
        final String report = probe;
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            if (error == null) {
                startActivity(new Intent(this, HostedGameActivity.class)
                        .setData(getIntent().getData())
                        .setAction(getIntent().getAction()));
                finish();
            } else {
                Log.e(TAG, "Minecraft host failed", error);
                progress.setVisibility(View.GONE);
                status.setText("启动失败");
                status.setTextColor(0xFFFFB4B4);
                String message = error.getMessage();
                if (report != null) {
                    // 探针报告里第一行 FAIL 往往就是根因，直接显示出来
                    String firstFail = firstFailLine(report);
                    if (firstFail != null) message = firstFail;
                }
                detail.setText(message == null ? error.getClass().getSimpleName() : message);
                detail.setTextColor(0xCCFFFFFF);
                detail.setTextSize(10.5f);
                actions.setVisibility(View.VISIBLE);
            }
        });
    }

    /** 从探针报告里挑出第一条 FAIL 及其后面三行（cause 链的头部）。 */
    private static String firstFailLine(String report) {
        String[] lines = report.split("\n");
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].startsWith("FAIL  ")) {
                StringBuilder sb = new StringBuilder();
                for (int j = i; j < Math.min(lines.length, i + 4); j++) {
                    if (sb.length() > 0) sb.append('\n');
                    sb.append(lines[j].trim());
                }
                return sb.toString();
            }
        }
        return null;
    }

    private int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }
}
