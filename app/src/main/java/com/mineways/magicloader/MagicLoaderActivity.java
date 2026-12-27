package com.mineways.magicloader;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.magicloader.app.host.CompatMode;
import com.magicloader.app.host.HostLauncherKt;
import com.magicloader.app.host.HostTrust;
import com.magicloader.app.host.RefreshRate;
import com.magicloader.app.injected.MagicPublicBridge;
import com.magicloader.app.launch.LaunchChecksKt;
import com.magicloader.app.launch.LaunchStatus;
import com.magicloader.app.pack.ImportResult;
import com.magicloader.app.pack.PackImporter;
import com.magicloader.app.pack.PackRepository;
import com.magicloader.app.pack.PackType;
import com.magicloader.app.pack.ShaderFolder;
import com.magicloader.app.pack.ShaderPack;
import com.mineways.R;
import com.mineways.ui.MwViews;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

public class MagicLoaderActivity extends Activity {
    private static final int REQ_PICK = 71;

    /** 诊断标记：每次为排查出新包就改这个值，用它确认手机装的确实是这个包。 */
    private static final String DIAG_BUILD = "diag-2026-12-02-o（修复：getSecureStorageKey 不再返回空串，自动生成并持久化 AES 密钥；Ecdsa.restoreKeyAndId 不再返回 null，改为主动生成 secp256r1 并持久化；launchUri 扩展拦截 aka.ms 全部帮助页）";

    private ScrollView scroll;
    private LinearLayout homeContent;
    private LinearLayout packContent;
    private LinearLayout settingsContent;
    private TextView tabHome;
    private TextView tabPacks;
    private TextView tabSettings;
    private LinearLayout packBox;
    private LinearLayout settingsBox;
    private TextView packSummary;
    private TextView statusChip;
    private TextView statusTitleView;
    private TextView statusDetailView;
    private TextView launchButton;
    private TextView crackButtonView;

    /**
     * 破解注入开关。关闭时仍走 HostedGameActivity（保留渲染注入和调试菜单），
     * 但不装签名桥接 / 许可绕过 —— 游戏按官方身份走自己的 XAL 登录。
     */
    private boolean crackInjection = true;

    private TextView activePackName;
    private TextView activePackDescription;
    private TextView activePackChip;
    private TextView configRenderer;
    private TextView configRefresh;
    private TextView configCompat;
    private TextView diagnosticView;
    private TextView packFeedback;
    private PackRepository repository;
    private boolean rendererEnabled = true;
    private boolean launching;

    /** 光影包效果等级：用于把「真有光影」和「只是占位/优化」直观区分开。 */
    private static final class Effect {
        final String label;
        final String hint;
        final int color;
        final int rank; // 2=真光影, 1=优化/加速, 0=无画面效果
        Effect(String label, String hint, int color, int rank) {
            this.label = label;
            this.hint = hint;
            this.color = color;
            this.rank = rank;
        }
    }

    /**
     * 判定一个包实际会做什么。内置包按 id 精确识别（见 assets/packs 下各包 pack.ini 的 pass 数与 post），
     * 导入包从名字/描述做保守推断，宁可标「未知」也不误报成有光影。
     */
    private Effect effectOf(ShaderPack pack) {
        String id = pack.getId() == null ? "" : pack.getId().toLowerCase();
        String name = pack.getName() == null ? "" : pack.getName().toLowerCase();
        if (id.equals("magicrt") || name.contains("magicrt")) {
            return new Effect("完整光影", "内置 55 个渲染通道：光追、反射、体积光、PBR", MwViews.OK, 2);
        }
        if (id.equals("vanillart") || name.contains("vanillart")) {
            return new Effect("光追增强", "在原版画面上叠加光追，需要设备支持硬件光追", MwViews.INFO, 2);
        }
        if (id.equals("magicvanilla")) {
            return new Effect("原版外观", "不启用任何光影通道，画面与原版一致（仅加速绘制）", MwViews.TEXT_3, 0);
        }
        if (id.equals("balanced") || id.equals("performance") || id.equals("quality")) {
            return new Effect("性能优化", "动态调整分辨率/阴影保帧率，不改变画面风格", MwViews.WARN, 1);
        }
        if (pack.getType() == PackType.OPTIMIZATION) {
            return new Effect("性能优化", "优化类包，不提供额外光影效果", MwViews.WARN, 1);
        }
        // 导入包：描述里明确写了通道才算有光影，避免误判
        String desc = pack.getDescription() == null ? "" : pack.getDescription().toLowerCase();
        if (desc.contains("光影") || desc.contains("shader") || desc.contains("composite") || desc.contains("pass")) {
            return new Effect("自定义光影", "导入的光影包，效果以包内 composite 为准", MwViews.OK, 2);
        }
        return new Effect("未知效果", "导入包，无法自动判定效果；请查看包内 pack.ini", MwViews.TEXT_3, 0);
    }

    private void packFeedback(String text, int color) {
        if (packFeedback == null) return;
        packFeedback.setText(text);
        packFeedback.setTextColor(MwViews.resolveTextColor(this, color));
    }

    /**
     * 把启动器的「渲染注入」开关同步到游戏进程真正读取的 SharedPreferences。
     *
     * 背景：启动器 UI 用 files/no_presenthook 文件表示开关，而游戏进程里的
     * InjectedEntry.onActivityResumed() 读的是偏好文件 magicloader_menu 中的
     * renderer_enabled（默认 false），再传给 NativeBridge.setRendererEnabled()。
     * 两套开关原本互不相通：UI 显示「开启」只代表 no_presenthook 不存在，
     * native 却仍收到 false，于是渲染注入在游戏里不生效。
     * 这里以 no_presenthook 为准，把值写进 native 读取的同一份偏好，
     * 使两侧一致。写入用 commit()，保证跨进程立即可见。
     */
    private void syncRendererToNative(boolean enabled) {
        try {
            SharedPreferences prefs = getSharedPreferences("magicloader_menu", MODE_PRIVATE);
            if (prefs.getBoolean("renderer_enabled", false) != enabled) {
                prefs.edit().putBoolean("renderer_enabled", enabled).commit();
            }
        } catch (Throwable t) {
            // 同步失败不阻断启动器；真机上若仍不生效可从游戏内 Magic 菜单直接切换。
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!MagicFlags.on()) {
            toast("基岩版启动器已被云端关闭");
            finish();
            return;
        }
        if (Build.VERSION.SDK_INT < 29) {
            toast("基岩版启动器需要 Android 10 或更高版本");
            finish();
            return;
        }
        repository = new PackRepository(this);
        rendererEnabled = !new File(getFilesDir(), "no_presenthook").exists();
        syncRendererToNative(rendererEnabled);
        crackInjection = getSharedPreferences("magicloader_menu", MODE_PRIVATE)
                .getBoolean("crack_injection", true);
        // 偏好与文件标记可能被清理工具单独删掉，启动时对齐一次，
        // 保证 :game 进程读到的状态和界面显示一致。
        syncCrackFlag(crackInjection);
        setContentView(buildUi());
        com.mineways.ui.MwSecondaryPageShell.install(this,
                com.mineways.ui.MwSecondaryPageShell.Kind.DETAIL,
                "基岩版启动器", "管理资源包、注入开关与启动诊断");
        refreshSettings();
        refreshDiagnostics();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (repository == null) return;
        rendererEnabled = !new File(getFilesDir(), "no_presenthook").exists();
        syncRendererToNative(rendererEnabled);
        refreshStatus();
        refreshPacks();
        refreshSettings();
        refreshDiagnostics();
    }

    private View buildUi() {
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setBackground(MwViews.pageBackground(this));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(0, 0, 0, MwViews.dp(this, 32));
        scroll.addView(page, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        page.addView(buildHero());
        page.addView(buildTabs());

        homeContent = new LinearLayout(this);
        homeContent.setOrientation(LinearLayout.VERTICAL);
        buildHome(homeContent);
        page.addView(homeContent);

        packContent = new LinearLayout(this);
        packContent.setOrientation(LinearLayout.VERTICAL);
        buildPacks(packContent);
        page.addView(packContent);

        settingsContent = new LinearLayout(this);
        settingsContent.setOrientation(LinearLayout.VERTICAL);
        buildSettings(settingsContent);
        page.addView(settingsContent);

        selectTab(0, false);
        return scroll;
    }

    private View buildHero() {
        FrameLayout hero = new FrameLayout(this);
        hero.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, MwViews.dp(this, 286)));

        ImageView artwork = new ImageView(this);
        artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);
        artwork.setImageResource(R.drawable.magicloader_launcher_hero);
        artwork.setContentDescription("基岩版启动器世界景观");
        hero.addView(artwork, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        View scrim = new View(this);
        scrim.setBackgroundResource(R.drawable.magicloader_hero_scrim);
        hero.addView(scrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout heroText = new LinearLayout(this);
        heroText.setOrientation(LinearLayout.VERTICAL);
        heroText.setGravity(Gravity.BOTTOM);
        heroText.setPadding(MwViews.dp(this, 20), MwViews.dp(this, 20),
                MwViews.dp(this, 20), MwViews.dp(this, 48));
        FrameLayout.LayoutParams heroTextLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM);
        heroText.setLayoutParams(heroTextLp);

        TextView edition = MwViews.chip(this, "基岩版", MwViews.OK);
        heroText.addView(edition, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = MwViews.body(this, "Minecraft", MwViews.TEXT, 36f);
        title.setTypeface(Typeface.create(title.getTypeface(), Typeface.BOLD));
        title.setLetterSpacing(-0.035f);
        heroText.addView(title, verticalMargin(8));

        TextView subtitle = MwViews.body(this, "Mineways 启动器 · 独立游戏进程", MwViews.TEXT_2, 12.5f);
        heroText.addView(subtitle, verticalMargin(4));
        hero.addView(heroText);
        return hero;
    }

    private View buildTabs() {
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setPadding(MwViews.dp(this, 5), MwViews.dp(this, 5),
                MwViews.dp(this, 5), MwViews.dp(this, 5));
        tabs.setBackground(MwViews.round(this, MwViews.SURFACE_HIGH, 100));
        LinearLayout.LayoutParams tabsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tabsLp.leftMargin = MwViews.dp(this, 16);
        tabsLp.rightMargin = MwViews.dp(this, 16);
        tabsLp.topMargin = -MwViews.dp(this, 24);
        tabs.setLayoutParams(tabsLp);

        tabHome = buildTab("首页", v -> selectTab(0, true));
        tabPacks = buildTab("光影", v -> selectTab(1, true));
        tabSettings = buildTab("设置", v -> selectTab(2, true));
        tabs.addView(tabHome, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tabs.addView(tabPacks, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tabs.addView(tabSettings, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return tabs;
    }

    private TextView buildTab(String label, View.OnClickListener action) {
        TextView tab = new TextView(this);
        tab.setText(label);
        tab.setTextSize(13.5f);
        tab.setTypeface(Typeface.DEFAULT_BOLD);
        tab.setGravity(Gravity.CENTER);
        tab.setPadding(0, MwViews.dp(this, 10), 0, MwViews.dp(this, 10));
        tab.setOnClickListener(action);
        return tab;
    }

    private void buildHome(LinearLayout parent) {
        LinearLayout launchPanel = MwViews.card(this, 18);
        LinearLayout statusHead = new LinearLayout(this);
        statusHead.setOrientation(LinearLayout.HORIZONTAL);
        statusHead.setGravity(Gravity.CENTER_VERTICAL);
        statusTitleView = MwViews.body(this, "正在检查宿主", MwViews.TEXT, 16f);
        statusTitleView.setTypeface(Typeface.create(statusTitleView.getTypeface(), Typeface.BOLD));
        statusHead.addView(statusTitleView, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        statusChip = MwViews.chip(this, "检查中", MwViews.INFO);
        statusHead.addView(statusChip);
        launchPanel.addView(statusHead);

        statusDetailView = MwViews.body(this, "正在读取已安装游戏信息…", MwViews.TEXT_2, 12f);
        statusDetailView.setTextIsSelectable(true);
        launchPanel.addView(statusDetailView, verticalMargin(8));

        launchButton = MwViews.pillButton(this, "启动游戏", true, v -> launch());
        launchButton.setTextSize(16f);
        launchButton.setMinHeight(MwViews.dp(this, 58));
        launchButton.setEnabled(false);
        launchButton.setAlpha(0.45f);
        launchPanel.addView(launchButton, verticalMargin(16));

        // 快速切换：破解注入开 / 关。关闭时仍走 HostedGameActivity，
        // 光影与调试菜单照常注入，只是不装签名桥接和许可绕过。
        crackButtonView = MwViews.pillButton(this, crackLabel(), false,
                v -> toggleCrackInjection());
        crackButtonView.setTextSize(14f);
        launchPanel.addView(crackButtonView, verticalMargin(4));

        LinearLayout statusActions = new LinearLayout(this);
        statusActions.setOrientation(LinearLayout.HORIZONTAL);
        TextView recheck = MwViews.pillButton(this, "重新检查", false, v -> refreshStatus());
        TextView openSettings = MwViews.pillButton(this, "启动设置", false, v -> selectTab(2, true));
        statusActions.addView(recheck, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams settingsLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        settingsLp.leftMargin = MwViews.dp(this, 8);
        statusActions.addView(openSettings, settingsLp);
        launchPanel.addView(statusActions, verticalMargin(8));
        parent.addView(launchPanel, margin(10));

        parent.addView(MwViews.section(this, "当前配置"));
        LinearLayout configCard = MwViews.card(this, 2);
        LinearLayout configRow = new LinearLayout(this);
        configRow.setOrientation(LinearLayout.HORIZONTAL);
        configRow.setGravity(Gravity.CENTER_VERTICAL);
        configRenderer = configCell(configRow, "渲染注入", "开启");
        configRow.addView(columnDivider(), verticalMargin(0));
        configRefresh = configCell(configRow, "刷新率", "读取中");
        configRow.addView(columnDivider(), verticalMargin(0));
        configCompat = configCell(configRow, "兼容模式", "读取中");
        configCard.addView(configRow);
        parent.addView(configCard, margin(10));

        parent.addView(MwViews.section(this, "当前光影"));
        LinearLayout activePackCard = MwViews.card(this, 2);
        LinearLayout activeHead = new LinearLayout(this);
        activeHead.setOrientation(LinearLayout.HORIZONTAL);
        activeHead.setGravity(Gravity.CENTER_VERTICAL);
        activePackName = MwViews.body(this, "未启用光影", MwViews.TEXT, 15f);
        activePackName.setTypeface(Typeface.create(activePackName.getTypeface(), Typeface.BOLD));
        activeHead.addView(activePackName, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        activePackChip = MwViews.chip(this, "未启用", MwViews.TEXT_3);
        activeHead.addView(activePackChip);
        activePackCard.addView(activeHead);
        activePackDescription = MwViews.body(this,
                "前往光影页选择内置包，或导入自己的 ZIP 光影包。",
                MwViews.TEXT_3, 11.5f);
        activePackCard.addView(activePackDescription, verticalMargin(7));
        activePackCard.addView(MwViews.pillButton(this, "更换光影", false, v -> selectTab(1, true)), verticalMargin(12));
        parent.addView(activePackCard, margin(10));
    }

    private TextView configCell(LinearLayout row, String label, String value) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        cell.setPadding(MwViews.dp(this, 4), MwViews.dp(this, 6),
                MwViews.dp(this, 4), MwViews.dp(this, 6));
        TextView labelView = MwViews.body(this, label, MwViews.TEXT_3, 10.5f);
        labelView.setGravity(Gravity.CENTER);
        cell.addView(labelView);
        TextView valueView = MwViews.body(this, value, MwViews.TEXT, 13f);
        valueView.setTypeface(Typeface.DEFAULT_BOLD);
        valueView.setGravity(Gravity.CENTER);
        cell.addView(valueView, verticalMargin(4));
        row.addView(cell, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return valueView;
    }

    private View columnDivider() {
        View divider = new View(this);
        divider.setBackgroundColor(MwViews.HAIRLINE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                MwViews.dp(this, 1), MwViews.dp(this, 34));
        lp.leftMargin = MwViews.dp(this, 4);
        lp.rightMargin = MwViews.dp(this, 4);
        divider.setLayoutParams(lp);
        return divider;
    }

    private void buildPacks(LinearLayout parent) {
        parent.addView(MwViews.section(this, "光影包"));
        LinearLayout packCard = MwViews.card(this, 2);
        packSummary = MwViews.body(this, "正在读取…", MwViews.TEXT_3, 11.5f);
        packCard.addView(packSummary);
        packFeedback = MwViews.body(this,
                "选择后下一次启动游戏生效。带「完整光影 / 光追增强」标签的包才会改变画面。",
                MwViews.TEXT_3, 11.5f);
        packFeedback.setTextIsSelectable(true);
        packCard.addView(packFeedback, verticalMargin(8));

        LinearLayout packActions = new LinearLayout(this);
        packActions.setOrientation(LinearLayout.HORIZONTAL);
        TextView importButton = MwViews.pillButton(this, "导入 ZIP", true, v -> pickZip());
        TextView refreshButton = MwViews.pillButton(this, "刷新外部目录", false, v -> refreshExternal());
        packActions.addView(importButton, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams refreshLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        refreshLp.leftMargin = MwViews.dp(this, 8);
        packActions.addView(refreshButton, refreshLp);
        packCard.addView(packActions, verticalMargin(12));

        packBox = new LinearLayout(this);
        packBox.setOrientation(LinearLayout.VERTICAL);
        packCard.addView(packBox, verticalMargin(4));
        parent.addView(packCard, margin(10));
    }

    private void buildSettings(LinearLayout parent) {
        parent.addView(MwViews.section(this, "启动设置"));
        settingsBox = MwViews.card(this, 2);
        parent.addView(settingsBox, margin(10));

        parent.addView(MwViews.section(this, "诊断"));
        LinearLayout diagCard = MwViews.card(this, 2);
        diagCard.addView(MwViews.body(this,
                "native 渲染状态会在游戏进程启动后加载。",
                MwViews.TEXT_3, 11.5f));
        diagnosticView = MwViews.body(this, "", MwViews.TEXT_2, 11.5f);
        diagnosticView.setTextIsSelectable(true);
        diagCard.addView(diagnosticView, verticalMargin(10));
        LinearLayout diagActions = new LinearLayout(this);
        diagActions.setOrientation(LinearLayout.HORIZONTAL);
        TextView refresh = MwViews.pillButton(this, "刷新诊断", false, v -> refreshDiagnostics());
        TextView copy = MwViews.pillButton(this, "复制诊断", false, v -> copyDiagnostics());
        diagActions.addView(refresh, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams copyLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        copyLp.leftMargin = MwViews.dp(this, 8);
        diagActions.addView(copy, copyLp);
        diagCard.addView(diagActions, verticalMargin(12));
        // 原生层日志必须单独一个按钮：抓 logcat 要 fork 进程，不能挂在「刷新诊断」里，
        // 否则每次刷新都要等一次 exec。Java 打点已证明 XAL 从未被初始化，
        // 跳过原因是 C++ 判定的，只能从 Bedrock 自己的日志里读。
        TextView nativeLog = MwViews.pillButton(this, "抓取原生日志（Bedrock C++）", false, v -> captureNativeLog());
        diagCard.addView(nativeLog, verticalMargin(0));
        // 游戏原生库导出：本机一直没有 libminecraftpe.so，所有 native 侧分析
        // （字符串表、认证状态机、session/start 的前置判据、以及最终的 patch 点）
        // 全部做不了，只能靠 Java 侧打点反推。这个按钮把已安装游戏里的
        // lib/arm64/libminecraftpe.so 复制到外部 files 目录，方便拷回电脑。
        TextView exportSo = MwViews.pillButton(this, "导出游戏原生库（libminecraftpe.so）", false,
                v -> exportGameNativeLibs());
        diagCard.addView(exportSo, verticalMargin(8));
        parent.addView(diagCard, margin(10));
    }

    /** 把已安装的 com.mojang.minecraftpe 里的 libminecraftpe.so 复制到外部 files 目录。 */
    private void exportGameNativeLibs() {
        toast("正在导出游戏原生库…");
        new Thread(() -> {
            StringBuilder sb = new StringBuilder();
            try {
                android.content.pm.PackageInfo pi = getPackageManager()
                        .getPackageInfo("com.mojang.minecraftpe", 0);
                String libDir = pi.applicationInfo.nativeLibraryDir;
                sb.append("游戏库目录：").append(libDir).append('\n');
                File src = new File(libDir, "libminecraftpe.so");
                File outDir = new File(getExternalFilesDir(null), "so-export");
                if (!outDir.isDirectory() && !outDir.mkdirs()) {
                    throw new java.io.IOException("建目录失败：" + outDir);
                }
                if (!src.isFile()) {
                    sb.append("找不到 ").append(src.getAbsolutePath()).append('\n')
                            .append("该目录下的文件：\n");
                    String[] names = new File(libDir).list();
                    if (names != null) {
                        for (String n : names) sb.append("  ").append(n).append('\n');
                    }
                    throw new java.io.IOException("libminecraftpe.so 不存在");
                }
                File dst = new File(outDir, "libminecraftpe.so");
                long total = copyFile(src, dst);
                sb.append("已导出：").append(dst.getAbsolutePath()).append('\n')
                        .append("大小：").append(total).append(" B（源 ").append(src.length()).append(" B）\n")
                        .append("把这个文件拷回电脑，放到工作区根目录即可开始 native 侧分析。\n");
            } catch (Throwable t) {
                sb.append("\n导出失败：").append(t.getClass().getSimpleName())
                        .append(t.getMessage() == null ? "" : " : " + t.getMessage());
            }
            final String msg = sb.toString();
            Log.i("MagicLoader", "导出游戏原生库：\n" + msg);
            runOnUiThread(() -> {
                try {
                    new android.app.AlertDialog.Builder(MagicLoaderActivity.this)
                            .setTitle("导出游戏原生库")
                            .setMessage(msg)
                            .setPositiveButton("好", null)
                            .show();
                } catch (Throwable t) {
                    toast(msg);
                }
            });
        }, "mw-export-so").start();
    }

    private static long copyFile(File src, File dst) throws java.io.IOException {
        java.io.FileInputStream in = new java.io.FileInputStream(src);
        java.io.FileOutputStream out = new java.io.FileOutputStream(dst, false);
        try {
            byte[] buf = new byte[1024 * 1024];
            long total = 0;
            while (true) {
                int n = in.read(buf);
                if (n < 0) break;
                out.write(buf, 0, n);
                total += n;
            }
            out.flush();
            return total;
        } finally {
            try {
                in.close();
            } catch (Throwable ignored) {
            }
            try {
                out.close();
            } catch (Throwable ignored) {
            }
        }
    }

    private void selectTab(int index, boolean animate) {
        homeContent.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        packContent.setVisibility(index == 1 ? View.VISIBLE : View.GONE);
        settingsContent.setVisibility(index == 2 ? View.VISIBLE : View.GONE);
        styleTab(tabHome, index == 0);
        styleTab(tabPacks, index == 1);
        styleTab(tabSettings, index == 2);
        if (animate && scroll != null) scroll.smoothScrollTo(0, 0);
    }

    private void styleTab(TextView tab, boolean selected) {
        tab.setBackground(selected
                ? MwViews.accentFill(this, 100, false)
                : new ColorDrawable(Color.TRANSPARENT));
        tab.setTextColor(selected ? MwViews.onAccent(this) : MwViews.text2(this));
    }

    private void refreshStatus() {
        if (statusTitleView == null) return;
        try {
            LaunchStatus status = LaunchChecksKt.checkLaunchStatus(this);
            if (status instanceof LaunchStatus.Ready) {
                String version = ((LaunchStatus.Ready) status).getGameVersion();
                setStatus("可以启动", MwViews.OK, "已准备就绪",
                        "Minecraft " + version + " · 点击下方按钮进入游戏", true);
            } else if (status instanceof LaunchStatus.GameMissing) {
                setStatus("缺少游戏", MwViews.WARN, "未检测到 Minecraft",
                        "请先安装 com.mojang.minecraftpe，再返回这里检查。", false);
            } else if (status instanceof LaunchStatus.Refused) {
                setStatus("暂不可启动", MwViews.WARN, "当前配置不允许启动",
                        ((LaunchStatus.Refused) status).getReason(), false);
            } else {
                setStatus("检查中", MwViews.INFO, "正在检查宿主", "请稍候…", false);
            }
        } catch (Throwable t) {
            setStatus("检查失败", MwViews.DANGER, "宿主状态读取失败",
                    t.getClass().getSimpleName() + ": " + t.getMessage(), false);
        }
    }

    private void setStatus(String chipText, int chipColor, String title, String detail, boolean ready) {
        statusChip = replaceChip(statusChip, chipText, chipColor);
        statusTitleView.setText(title);
        statusDetailView.setText(detail);
        launchButton.setEnabled(ready && !launching);
        launchButton.setAlpha(ready && !launching ? 1f : 0.45f);
        launchButton.setText(launching ? "正在准备…" : ready ? "启动游戏" : "暂时无法启动");
    }

    private TextView replaceChip(TextView current, String text, int color) {
        ViewGroup parent = (ViewGroup) current.getParent();
        int index = parent.indexOfChild(current);
        parent.removeView(current);
        TextView replacement = MwViews.chip(this, text, color);
        parent.addView(replacement, index);
        return replacement;
    }

    private void refreshPacks() {
        if (packBox == null) return;
        packBox.removeAllViews();
        try {
            List<ShaderPack> all = new ArrayList<>();
            all.addAll(repository.all(PackType.SHADER));
            all.addAll(repository.all(PackType.OPTIMIZATION));
            ShaderPack activeShader = null;
            for (ShaderPack pack : all) {
                if (pack.getType() == PackType.SHADER
                        && pack.getId().equals(repository.activeId(PackType.SHADER))) {
                    activeShader = pack;
                    break;
                }
            }
            updateActivePack(activeShader);

            if (all.isEmpty()) {
                packSummary.setText("还没有可用光影包");
                packBox.addView(MwViews.body(this,
                        "导入 ZIP，或刷新外部目录以发现已安装的光影包。",
                        MwViews.TEXT_3, 12f), verticalMargin(12));
                return;
            }

            int activeCount = 0;
            for (ShaderPack pack : all) {
                if (pack.getId().equals(repository.activeId(pack.getType()))) activeCount++;
            }
            int shaderCount = 0, optimizationCount = 0, realShaderCount = 0;
            for (ShaderPack pack : all) {
                if (pack.getType() == PackType.SHADER) {
                    shaderCount++;
                    if (effectOf(pack).rank == 2) realShaderCount++;
                } else {
                    optimizationCount++;
                }
            }
            packSummary.setText("光影包 " + shaderCount + " 个（其中 " + realShaderCount
                    + " 个有实际画面效果）· 优化包 " + optimizationCount + " 个 · 已启用 " + activeCount + " 个");

            // 按效果分组：真正有光影的排前面，无画面效果的排后面，优化类单独一组
            List<ShaderPack> withEffect = new ArrayList<>();
            List<ShaderPack> noEffect = new ArrayList<>();
            List<ShaderPack> optimization = new ArrayList<>();
            for (ShaderPack pack : all) {
                if (pack.getType() == PackType.OPTIMIZATION) {
                    optimization.add(pack);
                } else if (effectOf(pack).rank == 2) {
                    withEffect.add(pack);
                } else {
                    noEffect.add(pack);
                }
            }
            addPackGroup("有实际光影效果", withEffect);
            addPackGroup("原版外观 / 无画面效果", noEffect);
            addPackGroup("性能优化（不改变画面风格）", optimization);
        } catch (Throwable t) {
            packSummary.setText("光影包读取失败");
            packBox.addView(MwViews.body(this,
                    t.getClass().getSimpleName() + ": " + t.getMessage(),
                    MwViews.TEXT_2, 12f), verticalMargin(12));
        }
    }

    /** 按分组标题渲染一组光影包；组内把已启用的排到最前。 */
    private void addPackGroup(String title, List<ShaderPack> packs) {
        if (packs == null || packs.isEmpty()) return;
        packBox.addView(MwViews.body(this, title + " · " + packs.size(), MwViews.TEXT_2, 12.5f),
                verticalMargin(14));
        List<ShaderPack> ordered = new ArrayList<>();
        for (ShaderPack pack : packs) {
            if (pack.getId().equals(repository.activeId(pack.getType()))) ordered.add(pack);
        }
        for (ShaderPack pack : packs) {
            if (!pack.getId().equals(repository.activeId(pack.getType()))) ordered.add(pack);
        }
        for (int i = 0; i < ordered.size(); i++) {
            packBox.addView(packRow(ordered.get(i)));
        }
    }

    private void updateActivePack(ShaderPack pack) {
        if (pack == null) {
            activePackName.setText("未启用光影");
            activePackDescription.setText("前往光影页选择内置包，或导入自己的 ZIP 光影包。");
            activePackChip = replaceChip(activePackChip, "未启用", MwViews.TEXT_3);
            return;
        }
        Effect effect = effectOf(pack);
        activePackName.setText(pack.getName());
        if (effect.rank == 2) {
            activePackDescription.setText(effect.label + " · " + effect.hint + "（下次启动生效）");
        } else {
            activePackDescription.setText("⚠ " + effect.label + " · " + effect.hint
                    + "。若要看到光影效果，请到光影页启用带「完整光影」标签的包。");
        }
        activePackDescription.setTextColor(effect.rank == 2 ? MwViews.text3(this) : MwViews.warn(this));
        activePackChip = replaceChip(activePackChip, effect.label, effect.color);
    }

    private View packRow(ShaderPack pack) {
        boolean active = pack.getId().equals(repository.activeId(pack.getType()));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, MwViews.dp(this, 12), 0, 0);

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = MwViews.body(this, pack.getName(), active ? MwViews.TEXT : MwViews.TEXT_2, 13.5f);
        title.setTypeface(Typeface.create(title.getTypeface(), Typeface.BOLD));
        titleRow.addView(title, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        titleRow.addView(MwViews.chip(this, active ? "使用中" : pack.getImported() ? "导入" : "内置",
                active ? MwViews.OK : pack.getImported() ? MwViews.INFO : MwViews.TEXT_3));
        row.addView(titleRow);

        Effect effect = effectOf(pack);
        LinearLayout effectRow = new LinearLayout(this);
        effectRow.setOrientation(LinearLayout.HORIZONTAL);
        effectRow.setGravity(Gravity.CENTER_VERTICAL);
        effectRow.addView(MwViews.chip(this, effect.label, effect.color));
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        hintLp.leftMargin = MwViews.dp(this, 8);
        effectRow.addView(MwViews.body(this, effect.hint, MwViews.TEXT_3, 11f), hintLp);
        row.addView(effectRow, verticalMargin(6));

        if (pack.getDescription() != null && pack.getDescription().trim().length() > 0
                && !pack.getDescription().equals(effect.hint)) {
            row.addView(MwViews.body(this, pack.getDescription(), MwViews.TEXT_3, 11f), verticalMargin(4));
        }

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        TextView activate = MwViews.pillButton(this, active ? "使用中 · 点击重装" : "启用此包", !active,
                v -> activate(pack));
        actions.addView(activate, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (pack.getImported()) {
            TextView delete = MwViews.link(this, "删除", v -> deletePack(pack));
            LinearLayout.LayoutParams deleteLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            deleteLp.leftMargin = MwViews.dp(this, 8);
            actions.addView(delete, deleteLp);
        }
        row.addView(actions, verticalMargin(10));
        return row;
    }

    private void refreshSettings() {
        if (settingsBox == null) return;
        settingsBox.removeAllViews();
        settingsBox.addView(MwViews.body(this,
                "以下设置会在下一次启动游戏时生效。",
                MwViews.TEXT_3, 11.5f));
        settingsBox.addView(settingRow("破解注入", crackInjection ? "开启" : "关闭", v -> toggleCrackInjection()));
        settingsBox.addView(MwViews.body(this,
                "关闭破解注入后，仍会进入我们的游戏进程并注入光影与调试菜单，"
                        + "但不做签名伪装/许可绕过，游戏按官方身份登录。"
                        + "下一次启动游戏生效。",
                MwViews.TEXT_3, 11f));
        settingsBox.addView(settingRow("渲染注入", rendererEnabled ? "开启" : "关闭", v -> {
            boolean next = !rendererEnabled;
            File flag = new File(getFilesDir(), "no_presenthook");
            try {
                if (!next) {
                    if (!flag.exists()) new FileOutputStream(flag).close();
                } else if (flag.exists() && !flag.delete()) {
                    throw new IllegalStateException("无法删除关闭标记");
                }
                rendererEnabled = next;
                syncRendererToNative(rendererEnabled);
                toast(rendererEnabled ? "渲染注入已开启" : "渲染注入已关闭");
                refreshSettings();
                refreshDiagnostics();
            } catch (Throwable t) {
                toast("写入开关失败：" + t.getMessage());
            }
        }));
        settingsBox.addView(MwViews.divider(this), verticalMargin(10));
        settingsBox.addView(settingRow("宿主签名策略",
                HostTrust.Companion.current(this).getLabel(), v -> {
                    HostTrust.Companion.toggle(this);
                    refreshSettings();
                    refreshStatus();
                }));
        settingsBox.addView(MwViews.divider(this), verticalMargin(10));
        settingsBox.addView(settingRow("兼容模式",
                CompatMode.Companion.current(this).getLabel(), v -> {
                    CompatMode.Companion.toggle(this);
                    refreshSettings();
                }));
        settingsBox.addView(MwViews.divider(this), verticalMargin(10));
        settingsBox.addView(settingRow("刷新率",
                RefreshRate.Companion.current(this).getLabel(), v -> {
                    RefreshRate.Companion.toggle(this);
                    refreshSettings();
                }));

        configRenderer.setText(rendererEnabled ? "开启" : "关闭");
        configRenderer.setTextColor(rendererEnabled ? MwViews.ok(this) : MwViews.warn(this));
        configRefresh.setText(RefreshRate.Companion.current(this).getLabel());
        configCompat.setText(CompatMode.Companion.current(this).getLabel());
    }

    private LinearLayout settingRow(String title, String value, View.OnClickListener action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, MwViews.dp(this, 10), 0, 0);

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        TextView titleView = MwViews.body(this, title, MwViews.TEXT, 13f);
        titleView.setTypeface(Typeface.create(titleView.getTypeface(), Typeface.BOLD));
        labels.addView(titleView);
        labels.addView(MwViews.body(this, value, MwViews.TEXT_3, 11.5f), verticalMargin(3));
        row.addView(labels, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(MwViews.pillButton(this, "切换", false, action));
        return row;
    }

    private void activate(ShaderPack pack) {
        try {
            boolean ok = repository.activate(pack);
            Effect effect = effectOf(pack);
            if (ok) {
                String msg = "已启用「" + pack.getName() + "」（" + effect.label
                        + "）。下一次启动游戏生效；"
                        + (effect.rank == 2 ? "进入世界即可看到效果。"
                                            : "此包不改变画面光影，仅影响性能/外观显示。");
                packFeedback(msg, effect.rank == 2 ? MwViews.OK : MwViews.WARN);
                toast("已启用 " + pack.getName());
            } else {
                packFeedback("启用失败，请检查包文件是否完整。", MwViews.DANGER);
                toast("启用失败");
            }
            refreshPacks();
        } catch (Throwable t) {
            packFeedback("启用失败：" + t.getMessage(), MwViews.DANGER);
            toast("启用失败：" + t.getMessage());
        }
    }

    private void deletePack(ShaderPack pack) {
        try {
            File imported = new File(getFilesDir(), PackImporter.IMPORTED_DIR + "/" + pack.getId());
            File installed = new File(getFilesDir(), "magic/packs/" + pack.getId());
            deleteRecursively(imported);
            deleteRecursively(installed);
            toast("已删除 " + pack.getName());
            refreshPacks();
        } catch (Throwable t) {
            toast("删除失败：" + t.getMessage());
        }
    }

    private void pickZip() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQ_PICK);
        } catch (Throwable t) {
            toast("没有可用的文件选择器：" + t.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PICK || resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        new Thread(() -> importZip(uri), "MagicPackImport").start();
    }

    private void importZip(Uri uri) {
        try {
            PackImporter importer = new PackImporter(this);
            ImportResult checked = importer.check(uri);
            if (!(checked instanceof ImportResult.Imported)) {
                throw new IllegalStateException(((ImportResult.Failed) checked).getReason());
            }
            ImportResult.Imported imported = (ImportResult.Imported) checked;
            File cache = new File(getCacheDir(), "magic_import.zip");
            try (InputStream in = getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(cache)) {
                if (in == null) throw new IllegalStateException("无法读取所选文件");
                byte[] buffer = new byte[8192];
                int n;
                while ((n = in.read(buffer)) >= 0) out.write(buffer, 0, n);
            }
            File target = new File(getFilesDir(), PackImporter.IMPORTED_DIR + "/" + imported.getId());
            String error = importer.unpack(cache, target);
            if (error != null) throw new IllegalStateException(error);
            runOnUiThread(() -> {
                toast("已导入 " + imported.getName());
                refreshPacks();
            });
        } catch (Throwable t) {
            runOnUiThread(() -> toast("导入失败：" + t.getMessage()));
        }
    }

    private void refreshExternal() {
        new Thread(() -> {
            try {
                boolean ok = new ShaderFolder(this).refresh();
                runOnUiThread(() -> {
                    toast(ok ? "外部光影目录已刷新" : "外部目录刷新失败");
                    refreshPacks();
                });
            } catch (Throwable t) {
                runOnUiThread(() -> toast("刷新失败：" + t.getMessage()));
            }
        }, "MagicPackRefresh").start();
    }

    private void launch() {
        if (launching) return;
        try {
            LaunchStatus status = LaunchChecksKt.checkLaunchStatus(this);
            if (!(status instanceof LaunchStatus.Ready)) {
                toast("当前不能启动，请先检查宿主状态");
                refreshStatus();
                return;
            }
        } catch (Throwable t) {
            toast("宿主检查失败：" + t.getMessage());
            refreshStatus();
            return;
        }

        launching = true;
        launchButton.setEnabled(false);
        launchButton.setAlpha(0.45f);
        launchButton.setText("正在准备…");
        new Thread(() -> {
            try {
                if (!repository.sync()) throw new IllegalStateException("同步光影包失败");
                runOnUiThread(() -> {
                    try {
                        HostLauncherKt.launchHostedGame(this);
                    } catch (Throwable t) {
                        launchFailed(t);
                    } finally {
                        launching = false;
                        refreshStatus();
                    }
                });
            } catch (Throwable t) {
                runOnUiThread(() -> launchFailed(t));
            }
        }, "MagicLaunch").start();
    }

    /**
     * 切换破解注入开关。写入 SharedPreferences 供 :game 进程读取；
     * 光影渲染与调试菜单不受影响，只有签名桥接/许可绕过会跳过。
     */
    private String crackLabel() {
        return crackInjection ? "破解注入：开（点击切换）" : "破解注入：关（仅光影/菜单）";
    }

    private void toggleCrackInjection() {
        crackInjection = !crackInjection;
        if (crackButtonView != null) crackButtonView.setText(crackLabel());
        getSharedPreferences("magicloader_menu", MODE_PRIVATE)
                .edit().putBoolean("crack_injection", crackInjection).commit();
        if (!syncCrackFlag(crackInjection)) {
            return;
        }
        toast(crackInjection ? "破解注入：开（含签名伪装）" : "破解注入：关（仅光影/菜单）");
        refreshSettings();
        refreshStatus();
    }

    /**
     * 同步 files/no_crack_injection 标记文件。
     *
     * <p>:game 进程在 {@code Application.attachBaseContext} 阶段读它（那时
     * SharedPreferences 还不可用），存在即跳过 me.nnfyls 签名桥接。
     *
     * @return 写入是否成功；失败会 toast 提示。
     */
    private boolean syncCrackFlag(boolean crackEnabled) {
        File flag = new File(getFilesDir(), "no_crack_injection");
        try {
            if (!crackEnabled) {
                if (!flag.exists()) new FileOutputStream(flag).close();
            } else if (flag.exists() && !flag.delete()) {
                throw new IllegalStateException("无法删除破解关闭标记");
            }
            return true;
        } catch (Throwable t) {
            toast("写入启动标记失败：" + t.getMessage());
            return false;
        }
    }

    private void launchFailed(Throwable t) {
        launching = false;
        toast("启动失败：" + t.getMessage());
        refreshStatus();
    }

    /**
     * 抓一次 Bedrock C++ 层日志。
     *
     * <p>fork logcat 会阻塞，放后台线程；抓完刷新诊断页。
     */
    private void captureNativeLog() {
        toast("正在抓取原生日志…");
        new Thread(() -> {
            final String result;
            try {
                String captured = com.mineways.magicloader.NativeLog.capture();
                result = captured == null ? "抓取失败" : "已抓取 " + captured.length() + " 字";
            } catch (Throwable t) {
                Log.w("MagicLoader", "抓取原生日志失败", t);
                android.os.Handler main = new android.os.Handler(getMainLooper());
                main.post(() -> {
                    toast("抓取失败：" + t.getClass().getSimpleName());
                    refreshDiagnostics();
                });
                return;
            }
            android.os.Handler main = new android.os.Handler(getMainLooper());
            main.post(() -> {
                toast("原生日志：" + result);
                refreshDiagnostics();
            });
        }, "native-log-capture").start();
    }

    private void refreshDiagnostics() {
        if (diagnosticView == null) return;
        StringBuilder text = new StringBuilder();

        // ── 登录失败原因置顶 ──────────────────────────────────────────────
        // Mooshroom / 「无法连接 Microsoft 服务器」是 XAL 把底层异常归一后的文案，
        // 界面上看不出是 DNS / TLS / 超时 / 4xx / WebView 层。XAL 内部日志是唯一
        // 的原始证据，放在诊断卡最前面，点一次「刷新诊断」就能直接看到，不用
        // 连电脑 pull 文件、也不用在一大段 ABI/渲染状态里翻。
        // 每次刷新都做一次「写→读」自检：如果自检失败，说明日志链路本身坏了，
        // 此时「日志区空」不能作为「XAL 没日志」的证据。这一条把两种可能彻底分开。
        String selfTest;
        try {
            selfTest = com.mineways.magicloader.XalHttpLog.selfTest() ? "通（写入后已回读成功）" : "失败（写进去读不出来）";
        } catch (Throwable t) {
            selfTest = "异常 " + t.getClass().getSimpleName();
        }
        String xalLog = com.mineways.magicloader.XalHttpLog.tailXal(6000);
        String httpFail = com.mineways.magicloader.XalHttpLog.tail(4000);
        text.append("════ 登录失败原因（XAL 原始日志）════\n");
        text.append("诊断标记：").append(DIAG_BUILD).append('\n');
        text.append("日志链路自检：").append(selfTest).append('\n');

        // ── 身份链自检（签名伪造是否生效）─────────────────────────────────
        // 移植 MagicLoader 的全部授权机制里，只有 Parcel 层签名伪造是「静默失效」的：
        // 字段改名、hidden API 收紧、PackageInfo 缓存策略变化，任一条都会让它悄悄失效，
        // 而且不抛任何异常。失效后 native 侧算出的签名哈希与 -916593546 对不上，
        // 于是 XAL 初始化被直接跳过——表现就是「点登录没反应 / 卡在无法连接服务器」。
        // 所以这一段必须排在最前面：它一旦是「否」，后面的 DNS/TLS/WebView 全部免谈。
        text.append("── 身份链自检（签名伪造是否生效）──\n");
        String sig;
        try {
            sig = com.mineways.magicloader.SigProbe.readAll(this).trim();
        } catch (Throwable t) {
            sig = "";
        }
        if (sig.length() > 0) {
            text.append(sig).append('\n');
        } else {
            text.append("（空：:game 进程还没执行过自检。先启动一次游戏，再回到这里刷新）\n");
        }
        if (xalLog.length() > 0) {
            text.append("── XAL 内部日志 ──\n").append(xalLog).append('\n');
        } else {
            text.append("── XAL 内部日志 ──\n（空：XAL 未调用 Java 层 Log，或还没启动过游戏）\n");
        }

        // ── 授权进度标记（native → Java 桥接的调用轨迹）──────────────────
        // 这是判断「授权链停在 native 哪一步」唯一的直接证据：这些方法全部由
        // native 回调进来，每出现一条就说明 native 已经推进到那一步。
        // 一条都不出现 = native 连第一次 Java 回调都没走，停在自己内部判据上。
        text.append("── 桥接打点（native→Java 全量回调轨迹）──\n");
        String bridgeTrace = com.mineways.magicloader.XalHttpLog.tailBridge(9000);
        if (bridgeTrace.length() > 0) {
            text.append(bridgeTrace).append('\n');
        } else {
            text.append("（空：getSecureStorageKey / createUUID / deviceIdCorrelationStart / ")
                    .append("launchUri / runNativeCallbackOnUiThread / checkLicense / quit / ")
                    .append("onDialogCompleted 一次都没被 native 调到——说明 native 在用到这些之前就停了）\n");
        }
        text.append("\n");

        // ── 登录 UI 入口（m 轮新增，回答「它到底有没有试过弹登录界面」）──────
        text.append("── 登录 UI 入口（XAL 浏览器 / TCUI 初始化）──\n");
        text.append("   判读依据：\n")
                .append("   · 出现 \"XAL BrowserLaunchActivity.showUrl START_URL\" → native 真的想弹登录浏览器，\n")
                .append("     那就看它带的 URL 是什么、后面为什么没起来；\n")
                .append("   · 出现 \"XboxTcuiSdk.sdkInitialize\" → TCUI（Xbox 帐号 UI）被初始化过；\n")
                .append("   · 两条都没有 → native 连「尝试弹登录界面」这一步都没做，问题在它更上游的判据上\n")
                .append("     （存储密钥、完整性、构建类型、地区策略等），与 UI 无关。\n");
        text.append("\n");

        // ── 线程快照 ─────────────────────────────────────────────────────
        // 整条链的证据都指向「native 内部静默停住」，而任何基于「日志里没有」的推断
        // 都已经被证明不可靠。线程栈是唯一能回答「此刻卡在哪一行」的通道：
        // 只要 native 是在 JNI 回调 Java 时挂住，主线程栈上会直接出现
        // "at com.mojang.minecraftpe.MainActivity.xxx(Native Method)"。
        text.append("── 线程快照（:game 每 25s 自动采集，关键线程排最前）──\n");
        try {
            // 保留头部而不是尾部：k 版快照 39,576 字符，取尾 5,000 恰好把 main
            // 和 android_main 切掉了，剩下全是空壳线程。现在关键线程在最前，
            // 取头部一定拿到；总量也压到了 14K 以内。
            text.append(com.mineways.magicloader.ThreadDump.tail(14000)).append('\n');
        } catch (Throwable t) {
            text.append("读取失败：").append(t.getClass().getSimpleName()).append('\n');
        }
        text.append("\n");

        // 注意：这个区块里的方法全部是「原始 1.26.66 真实存在」的 Java 方法（access PUBLIC，
        // 无 NATIVE 标志），native 通过 GetMethodID + CallObjectMethod 回调。
        // 它们为空 = 真的没被调，不是「打点打在不存在的契约上」。
        // 只有 initializeLibHttpClient / initializeXboxLive / startPlayIntegrityCheck 是 0.1.4 残留。
        text.append("── 凭据 / 完整性桥接（原始 1.26.66 真实存在的 native→Java 回调）──\n");
        text.append("   覆盖 9 个：getAccessToken / getClientId / getProfileId / getProfileName /\n")
                .append("             setSession / setRefreshToken / setLoginInformation / clearLoginInformation /\n")
                .append("             requestIntegrityToken\n");
        String authTrace = com.mineways.magicloader.XalHttpLog.tailAuth(4000);
        if (authTrace.length() > 0) {
            text.append(authTrace).append('\n');
        } else {
            text.append("（空 = 上面 9 个方法一次都没被 native 调用。\n")
                    .append("  它们在原始 1.26.66 dex 中全部存在、均为 PUBLIC Java 方法，不是 0.1.4 残留。\n")
                    .append("  含义：native 没走到「取凭据 / 取完整性 token」这一步——登录流程在更前面就断了。\n")
                    .append("  l 轮的证据已经把断点钉死：keys(200) 之后 359ms，native 自己调 launchUri 打开了\n")
                    .append("  https://aka.ms/mcerrorcodes（Minecraft 错误码帮助页）——这是它认定「登录失败」\n")
                    .append("  之后给出的「了解详情」链接，不是 UI 被驳回。所以现在要看的不是这 9 个，\n")
                    .append("  而是上方「登录 UI 入口」：native 到底有没有尝试弹 showUrl。\n")
                    .append("  真正的 0.1.4 残留只有 initializeLibHttpClient / initializeXboxLive /\n")
                    .append("  startPlayIntegrityCheck，它们不在上面 9 个里。）\n");
        }
        text.append("\n");
        if (httpFail.length() > 0) {
            text.append("── XAL 网络失败 ──\n").append(httpFail).append('\n');
        } else {
            text.append("── XAL 网络失败 ──\n（空：okhttp 未触发失败回调——请求可能没发出）\n");
        }
        String seq = com.mineways.magicloader.XalHttpLog.tailSeq(3500);
        if (seq.length() > 0) {
            text.append("── libHttpClient 请求序列（含成功）──\n").append(seq).append('\n');
        } else {
            text.append("── libHttpClient 请求序列（含成功）──\n（空：libHttpClient 没有发出过任何请求）\n");
        }
        text.append("\n");

        // ── WebView 可用性（1.26 的登录 UI 载体）─────────────────────────────
        // 1.26.66 不再用 XAL 的 BrowserLaunchActivity，而是游戏自带的
        // MinecraftWebview + XboxTcuiWindowDialog，两者都在 :game 进程内建 WebView。
        // 所以「登录页起不来」的第一前提是这个进程能不能创建 WebView。
        text.append("── WebView 可用性（本进程，:game）──\n");
        try {
            text.append(com.mineways.magicloader.XalWebViewProbe.last().trim()).append('\n');
        } catch (Throwable t) {
            text.append("读取失败：").append(t.getClass().getSimpleName()).append('\n');
        }
        text.append("\n");

        // ── 拉起记录 ──────────────────────────────────────────────────────
        text.append("── 登录 UI 拉起记录（Intent，:game 侧 startActivity）──\n");
        String intents = com.mineways.magicloader.XalHttpLog.tailIntent(3000);
        if (intents.length() > 0) {
            text.append(intents).append('\n');
        } else {
            text.append("（空：游戏从未通过 startActivity 拉起任何界面——说明登录 UI 连「打开」这一步都没走到）\n");
        }
        text.append("\n");

        // ── OIDC 元数据响应体 ─────────────────────────────────────────────
        // discovery / well-known / keys 全是公开文档，不含凭据；它们决定了下一步
        // 该打哪个 endpoint。拿到这份就能判断流程是「没走到」还是「走了但被拒」。
        text.append("── OIDC 元数据响应体（discovery / well-known / keys）──\n");
        String body = com.mineways.magicloader.XalHttpLog.tailBody(4000);
        if (body.length() > 0) {
            text.append(body).append('\n');
        } else {
            text.append("（空：没抓到元数据响应体）\n");
        }
        text.append("\n");

        // ── Bedrock 自己的日志文件 ────────────────────────────────────────
        // k 轮 logcat 里反复出现 "Minecraft: NO LOG FILE!"，说明 Bedrock 的文件日志
        // 从来没开成功。它的 INFO 级输出（XAL 状态机、HTTP 重试、OIDC 各阶段）
        // 全部走文件而不是 logcat，于是「native 在想什么」始终是黑的。
        // l 版开始由 HostedGameActivity.onCreate 预先建好 logs 目录，这里回报结果。
        text.append("── Bedrock 日志文件（C++ 自己的 client-*.log）──\n");
        try {
            text.append(com.mineways.magicloader.GameLogDir.report(this));
        } catch (Throwable t) {
            text.append("读取失败：").append(t.getClass().getSimpleName()).append('\n');
        }
        text.append("\n");

        // ── 原生层日志 ────────────────────────────────────────────────────
        // Java 打点已证明 initializeLibHttpClient / initializeXboxLive 从未被调用，
        // 也就是 native 主动跳过了 XAL 初始化。跳过原因是 C++ 判定的，只写在这里。
        // l 版起这份日志由 :game 巡检线程用 --pid 自抓，不再掺历史崩溃。
        text.append("── 原生层日志（:game 自抓，--pid 精确到本次进程）──\n");
        try {
            text.append(com.mineways.magicloader.NativeLog.lastCapture().trim()).append('\n');
        } catch (Throwable t) {
            text.append("读取失败：").append(t.getClass().getSimpleName()).append('\n');
        }
        text.append("\n");
        try {
            text.append(com.mineways.magicloader.XalHttpLog.storageReport());
        } catch (Throwable t) {
            text.append("日志存储状态读取失败：").append(t.getClass().getSimpleName()).append('\n');
        }
        text.append("\n");
        text.append("ABI：").append(Build.SUPPORTED_ABIS[0]).append('\n');
        text.append("API：").append(Build.VERSION.SDK_INT).append('\n');
        text.append("渲染注入：").append(rendererEnabled ? "开启" : "关闭").append('\n');
        text.append("游戏库目录：").append(new File(getCodeCacheDir(), "game-libs")).append('\n');
        try {
            text.append("渲染器：").append(MagicPublicBridge.rendererStatus()).append('\n');
        } catch (UnsatisfiedLinkError e) {
            text.append("渲染器：游戏启动后加载\n");
        } catch (Throwable t) {
            text.append("渲染器：读取失败（").append(t.getClass().getSimpleName()).append("）\n");
        }
        try {
            text.append("光影包：").append(MagicPublicBridge.packStatus()).append('\n');
        } catch (UnsatisfiedLinkError e) {
            text.append("光影包：游戏启动后加载\n");
        } catch (Throwable t) {
            text.append("光影包：读取失败（").append(t.getClass().getSimpleName()).append("）\n");
        }
        try {
            float[] numbers = MagicPublicBridge.liveNumbers();
            if (numbers == null || numbers.length == 0) {
                text.append("实时数据：暂无\n");
            } else {
                for (int i = 0; i < numbers.length; i++) {
                    text.append("实时数据[").append(i).append("]：").append(numbers[i]).append('\n');
                }
            }
        } catch (UnsatisfiedLinkError e) {
            text.append("实时数据：游戏启动后加载\n");
        } catch (Throwable t) {
            text.append("实时数据：读取失败（").append(t.getClass().getSimpleName()).append("）\n");
        }
        text.append(loginDiagnostics());
        // 游戏进程的类装载探针（:game 每次启动都会写一份）
        String probe = GameClassProbe.tail(this, 2600);
        if (probe.length() > 0) {
            text.append("—— 游戏进程类装载探针 ——\n").append(probe).append('\n');
        } else {
            text.append("—— 游戏进程类装载探针 ——\n（还没有记录，启动一次游戏后更新）\n");
        }
        diagnosticView.setText(text.toString());
    }

    /** Mojang 官方 APK 签名证书的 SHA-256，与 smali 里 SIGNATURE_HASH_KEY 同源。 */
    private static final String MOJANG_SIGNER_SHA256 =
            "31be40096f931cd7f11d5e262d2b2c437c44385fb4ecbc1013d95a7435816f9c";

    /**
     * 微软登录链路自检。
     * <p>
     * 三个检查点分别对应登录失败时最常见的三种原因：
     * <ol>
     *   <li>XAL 类缺失 —— 宿主 DEX 没合并 com.microsoft.*，表现为 NoClassDefFoundError；</li>
     *   <li>登录页未注册 —— Manifest 没补声明，表现为 ActivityNotFoundException（点登录没反应）；</li>
     *   <li>签名未伪装 —— PackageInfo 仍是本应用签名，表现为登录页能开但账号校验不过。</li>
     * </ol>
     */
    private String loginDiagnostics() {
        StringBuilder sb = new StringBuilder();

        String[] classes = {
                "com.microsoft.xal.browser.BrowserLaunchActivity",
                "com.microsoft.xal.browser.WebKitWebViewController",
                "com.microsoft.xbox.idp.interop.Interop",
                "com.microsoft.applications.events.Constants",
        };
        int loaded = 0;
        StringBuilder missing = new StringBuilder();
        for (String name : classes) {
            try {
                Class.forName(name);
                loaded++;
            } catch (Throwable t) {
                if (missing.length() > 0) missing.append('、');
                missing.append(name.substring(name.lastIndexOf('.') + 1));
            }
        }
        sb.append("登录组件：").append(loaded).append('/').append(classes.length);
        if (missing.length() > 0) sb.append("（缺 ").append(missing).append('）');
        sb.append('\n');

        try {
            ComponentName cn = new ComponentName(this,
                    "com.microsoft.xal.browser.WebKitWebViewController");
            ActivityInfo info = getPackageManager().getActivityInfo(cn, 0);
            sb.append("登录页进程：").append(info.processName).append('\n');
        } catch (Throwable t) {
            sb.append("登录页进程：未声明（").append(t.getClass().getSimpleName()).append("）\n");
        }

        sb.append("破解注入：")
                .append(crackInjection ? "开（签名伪装 + 许可绕过）" : "关（仅光影/菜单，官方身份登录）")
                .append('\n');
        sb.append("游戏签名：").append(gameSignatureState()).append('\n');
        sb.append(XalNative.describe(this)).append('\n');
        sb.append(GameCrackGuard.describe(this)).append('\n');
        appendLastCrash(sb);
        // XAL 原始日志已在 refreshDiagnostics() 里置顶展示，这里不再重复。
        return sb.toString();
    }

    /** 把 :game 进程最近一次崩溃的堆栈摘要附到自检文本（没有就跳过）。 */
    private void appendLastCrash(StringBuilder sb) {
        try {
            java.io.File f = com.mineways.MinewaysApp.crashFile(this);
            if (f == null || !f.exists()) return;
            byte[] raw = new byte[(int) Math.min(f.length(), 4096)];
            try (java.io.FileInputStream in = new java.io.FileInputStream(f)) {
                int off = 0;
                while (off < raw.length) {
                    int n = in.read(raw, off, raw.length - off);
                    if (n <= 0) break;
                    off += n;
                }
            }
            String text = new String(raw, "UTF-8").trim();
            if (text.isEmpty()) return;
            String[] lines = text.split("\n");
            int keep = Math.min(lines.length, 8);
            sb.append("上次崩溃：\n");
            for (int i = 0; i < keep; i++) {
                sb.append("  ").append(lines[i].trim()).append('\n');
            }
        } catch (Throwable ignored) {
        }
    }

    private String gameSignatureState() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(
                    "com.mojang.minecraftpe", PackageManager.GET_SIGNING_CERTIFICATES);
            Signature[] signers = info.signatures;
            if ((signers == null || signers.length == 0) && info.signingInfo != null) {
                signers = info.signingInfo.getApkContentsSigners();
            }
            if (signers == null || signers.length == 0) return "读不到签名";
            String sha256 = sha256Hex(signers[0].toByteArray());
            if (MOJANG_SIGNER_SHA256.equalsIgnoreCase(sha256)) {
                return "已伪装为 Mojang 官方";
            }
            return sha256.substring(0, 16) + "…（未伪装）";
        } catch (PackageManager.NameNotFoundException e) {
            return "未安装基岩版，无法校验";
        } catch (Throwable t) {
            return "读取失败（" + t.getClass().getSimpleName() + "）";
        }
    }

    private static String sha256Hex(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(data);
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                int v = b & 0xFF;
                if (v < 0x10) hex.append('0');
                hex.append(Integer.toHexString(v));
            }
            return hex.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    private void copyDiagnostics() {
        refreshDiagnostics();
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("MagicLoader 诊断", diagnosticView.getText()));
            toast("诊断已复制");
        }
    }

    private LinearLayout.LayoutParams margin(int dp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = MwViews.dp(this, dp);
        return lp;
    }

    private LinearLayout.LayoutParams verticalMargin(int dp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = MwViews.dp(this, dp);
        return lp;
    }

    private void deleteRecursively(File file) {
        if (file == null || !file.exists()) return;
        File[] children = file.listFiles();
        if (children != null) for (File child : children) deleteRecursively(child);
        file.delete();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
