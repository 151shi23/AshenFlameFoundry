package com.mineways.plugin;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.mineways.kit.FeedbackKit;
import com.mineways.ui.MwViews;

import java.util.List;

/**
 * 插件中心：导入 zip、查看权限、启停、卸载、云端下架记录。
 * 入口由本地功能层 {@code plugin_center} 声明（关于页快捷入口）。
 */
public class PluginCenterActivity extends Activity {

    private static final int REQ_IMPORT = 4202;

    private LinearLayout listBox;
    private LinearLayout themeBox;
    private TextView statusLine;
    private boolean busy;
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!PluginManager.centerOn()) {
            FeedbackKit.toast(this, "插件中心已被云端关闭");
            finish();
            return;
        }
        setContentView(buildUi());
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private View buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(MwViews.pageBackground(this));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(0, 0, 0, MwViews.dp(this, 32));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(MwViews.header(this, "扩展", "插件中心", null));

        TextView desc = MwViews.body(this,
                "导入第三方 zip 包，给工具箱加网页功能、站点合集、主题与内容包。插件由你自行选择安装，请只装可信来源的包。"
                        + "\n插件可声明页面接管（contributes.pages）、声明式组件（contributes.slots）与安装/崩溃/权限钩子；停用或卸载后立即回落原生界面。",
                MwViews.TEXT_2, 12.5f);
        desc.setPadding(MwViews.dp(this, 16), 0, MwViews.dp(this, 16), MwViews.dp(this, 8));
        root.addView(desc);

        statusLine = MwViews.body(this, "正在读取…", MwViews.TEXT_2, 12.5f);
        statusLine.setPadding(MwViews.dp(this, 16), 0, MwViews.dp(this, 16), MwViews.dp(this, 12));
        root.addView(statusLine);

        LinearLayout ops = new LinearLayout(this);
        ops.setOrientation(LinearLayout.HORIZONTAL);
        ops.setPadding(MwViews.dp(this, 16), 0, MwViews.dp(this, 16), MwViews.dp(this, 8));
        TextView imp = MwViews.pillButton(this, "导入插件（.zip）", true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickZip();
            }
        });
        ops.addView(imp);
        root.addView(ops);

        themeBox = new LinearLayout(this);
        themeBox.setOrientation(LinearLayout.VERTICAL);
        themeBox.setPadding(MwViews.dp(this, 16), MwViews.dp(this, 10), MwViews.dp(this, 16), 0);
        root.addView(themeBox);

        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        listBox.setPadding(MwViews.dp(this, 16), MwViews.dp(this, 8), MwViews.dp(this, 16), 0);
        root.addView(listBox);
        return scroll;
    }

    private void pickZip() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, REQ_IMPORT);
        } catch (Throwable t) {
            FeedbackKit.toast(this, "无法打开文件选择器：" + t.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_IMPORT || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        if (busy) {
            FeedbackKit.toast(this, "正在安装上一个插件，请稍候");
            return;
        }
        busy = true;
        statusLine.setText("正在安装…");
        final android.content.Context app = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final PluginInstaller.Result r = PluginManager.get(app).install(app, uri, false);
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        if (isFinishing()) return;
                        FeedbackKit.alert(PluginCenterActivity.this, r.ok ? "安装成功" : "安装失败", r.message);
                        refresh();
                    }
                });
            }
        }, "plugin-install").start();
    }

    private void refreshThemes() {
        themeBox.removeAllViews();
        final List<PluginThemes.Theme> themes = PluginThemes.listThemes(this);
        if (themes.isEmpty()) return;
        themeBox.addView(MwViews.section(this, "主题包"));
        final PluginThemes.Theme cur = PluginThemes.selected(this);
        for (int i = 0; i < themes.size(); i++) {
            final PluginThemes.Theme th = themes.get(i);
            boolean active = cur != null && cur.pluginId.equals(th.pluginId) && cur.file.equals(th.file);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            TextView name = MwViews.body(this, th.name + " · " + th.pluginId + (active ? "（使用中）" : ""),
                    MwViews.TEXT, 13f);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            row.addView(name, nlp);
            TextView btn = MwViews.pillButton(this, active ? "取消" : "使用", false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (active) {
                        PluginThemes.select(PluginCenterActivity.this, null);
                        // 取消主题包：同时撤掉它的节庆覆盖，并把界面刷新一遍（首页 onResume 会重建）
                        PluginThemes.applyFestival(PluginCenterActivity.this, null);
                        refresh();
                        return;
                    }
                    // 外部背景图（URL / 包内图片）先在后台线程缓存到宿主背景目录，再启用主题
                    new Thread(new Runnable() {
                        @Override
                        public void run() {
                            PluginThemes.prepareBackground(getApplicationContext(), th);
                            ui.post(new Runnable() {
                                @Override
                                public void run() {
                                    if (isFinishing()) return;
                                    PluginThemes.select(PluginCenterActivity.this, th);
                                    // 主题包自带 festival：一并接管节庆配色/强度
                                    PluginThemes.applyFestival(PluginCenterActivity.this, th);
                                    refresh();
                                }
                            });
                        }
                    }, "plugin-theme-prepare").start();
                }
            });
            row.addView(btn);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = MwViews.dp(this, 8);
            themeBox.addView(row, rlp);
            // 主题包自带新春节庆覆盖（"festival": {…}）时给一行提示：选它 = 同时接管节日配色
            org.json.JSONObject fest = PluginThemes.readFestival(this, th);
            if (fest != null) {
                TextView f = MwViews.body(this, "  含新春节庆覆盖："
                        + (fest.has("style") ? fest.optString("style") : "crimson")
                        + (fest.has("intensity") ? " · 强度 " + fest.optInt("intensity", 100) : "")
                        + "（选中后生效，取消即恢复）", MwViews.TEXT_3, 11f);
                LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                flp.bottomMargin = MwViews.dp(this, 10);
                themeBox.addView(f, flp);
            }
        }
    }

    private void refresh() {
        PluginManager mgr = PluginManager.get(this);
        List<PluginPackage> all = mgr.all();
        int ovCount = 0;
        try { ovCount = com.mineways.plugin.PluginPages.rules(this).size(); } catch (Throwable ignored) {}
        statusLine.setText("已安装 " + all.size() + " / " + PluginManager.MAX_PLUGINS
                + " 个插件" + (ovCount > 0 ? " · 页面接管 " + ovCount + " 条" : "")
                + (PluginManager.systemOn() ? "" : " · 插件系统已被云端关闭"));
        listBox.removeAllViews();
        refreshThemes();
        if (all.isEmpty()) {
            TextView empty = MwViews.body(this, "还没有安装插件。点上面的「导入插件（.zip）」选择插件包。", MwViews.TEXT_3, 13f);
            empty.setPadding(0, MwViews.dp(this, 8), 0, MwViews.dp(this, 8));
            listBox.addView(empty);
        }
        for (final PluginPackage p : all) {
            listBox.addView(pluginCard(p));
        }
        List<String> removed = mgr.cloudRemovedNotes();
        if (!removed.isEmpty()) {
            TextView t = MwViews.body(this, "已被云端下架：\n· " + android.text.TextUtils.join("\n· ", removed), MwViews.TEXT_3, 12f);
            t.setPadding(0, MwViews.dp(this, 12), 0, 0);
            listBox.addView(t);
        }
        List<String> blocked = mgr.blockedIds();
        if (!blocked.isEmpty()) {
            TextView t = MwViews.body(this, "黑名单（已被云端下架，恢复后需重新导入或联系开发者解除）：\n· "
                    + android.text.TextUtils.join("\n· ", blocked), MwViews.TEXT_3, 12f);
            t.setPadding(0, MwViews.dp(this, 8), 0, 0);
            listBox.addView(t);
        }
    }

    /** 进入插件设置页（设置项由插件自己声明，见 PluginSettingsActivity）。 */
    private void openSettings(PluginPackage p) {
        try {
            startActivity(PluginSettingsActivity.intent(this, p.id));
        } catch (Throwable t) {
            FeedbackKit.toast(this, "打不开插件设置：" + t.getMessage());
        }
    }

    private View pluginCard(final PluginPackage p) {
        PluginManager mgr = PluginManager.get(this);
        LinearLayout card = MwViews.card(this, 6);
        card.setPadding(MwViews.dp(this, 16), MwViews.dp(this, 14), MwViews.dp(this, 16), MwViews.dp(this, 14));
        // 整张卡片可点：进入该插件的设置页（设置项由插件自己声明）
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSettings(p);
            }
        });

        String title = p.name + "  v" + p.version;
        TextView tvTitle = MwViews.body(this, title, MwViews.TEXT, 15f);
        card.addView(tvTitle);

        StringBuilder sub = new StringBuilder();
        sub.append("作者：").append(p.author == null || p.author.isEmpty() ? "未知" : p.author).append(" · ").append(p.id);
        if (p.manifest != null && !p.manifest.permissions.isEmpty()) {
            sub.append("\n权限：").append(android.text.TextUtils.join("、", p.manifest.permissions));
        }
        if (p.manifest != null && p.manifest.nativeService != null && !p.manifest.nativeService.isEmpty()) {
            sub.append("\n原生：").append(p.manifest.nativeService);
        }
        if (p.autoDisabled) {
            sub.append("\n状态：反复崩溃已自动停用（5 分钟内 ").append(mgr.crashCount(p.id)).append(" 次）");
        } else if (!mgr.enabled(p)) {
            sub.append("\n状态：").append(PluginManager.systemOn() ? "已停用" : "插件系统已被云端关闭");
        } else {
            sub.append("\n状态：已启用");
        }
        int setCount = 0;
        try { setCount = PluginSettings.itemsFor(this, p.id).size(); } catch (Throwable ignored) {}
        if (setCount > 0) {
            sub.append("\n自定义设置：").append(setCount).append(" 项（点卡片进入设置）");
        } else {
            sub.append("\n自定义设置：暂无（点卡片查看）");
        }
        TextView tvSub = MwViews.body(this, sub.toString(), MwViews.TEXT_2, 12.5f);
        tvSub.setPadding(0, MwViews.dp(this, 6), 0, MwViews.dp(this, 8));
        card.addView(tvSub);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        final boolean on = p.enabled && !p.autoDisabled;
        TextView settingsBtn = MwViews.pillButton(this, "设置", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSettings(p);
            }
        });
        row.addView(settingsBtn);
        TextView toggle = MwViews.pillButton(this, on ? "停用" : "启用", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                PluginManager.get(PluginCenterActivity.this).setEnabled(p.id, !on);
                refresh();
            }
        });
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = MwViews.dp(this, 10);
        row.addView(toggle, tlp);
        TextView del = MwViews.pillButton(this, p.builtin ? "内置" : "卸载", false,
                p.builtin ? null : new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                FeedbackKit.confirm(PluginCenterActivity.this, "卸载插件",
                        "确定卸载 " + p.name + "？默认同时删除该插件保存的数据。", "卸载并删除数据", new Runnable() {
                            @Override
                            public void run() {
                                PluginManager.get(PluginCenterActivity.this).uninstall(p.id, true);
                                refresh();
                            }
                        });
            }
        });
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.leftMargin = MwViews.dp(this, 10);
        row.addView(del, dlp);
        card.addView(row);
        return card;
    }
}
