package com.mineways.plugin;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.widget.SwitchCompat;

import com.mineways.kit.FeedbackKit;
import com.mineways.ui.MwViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * 插件设置页：由插件自己声明的设置项（清单 {@code contributes.settings} 或脚本
 * {@code AFF.defineSetting(...)}）渲染成开关 / 选项 / 输入框 / 滑杆 / 按钮 / 说明。
 *
 * <p>入口：插件中心里点某个插件卡片进入。页面只读该插件的设置项；值的读写仍走
 * {@link PluginSettings}（{@code aff_plugin_settings}，键 {@code <pluginId>.<key>}），
 * 插件用 {@code AFF.getSetting} 读到同一份数据。
 *
 * <p>带 {@code script} 的插件可能在脚本加载时才登记设置项，所以进页后先在后台线程
 * {@link PluginScript#wake} 一次，再刷新列表；不阻塞界面。
 */
public class PluginSettingsActivity extends Activity {

    public static final String EXTRA_ID = "plugin_id";

    private String pluginId;
    private PluginPackage pkg;
    private LinearLayout contentBox;
    private TextView statusLine;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private boolean woken;
    /** 正在重建界面时置位：避免重建过程中 SwitchCompat/EditText 回调把值写回去。 */
    private boolean refilling;
    /** 已补唤醒轮数（最多 3 轮；出现动态设置项即停）。 */
    private int wakeRounds;

    public static android.content.Intent intent(Context c, String pluginId) {
        android.content.Intent i = new android.content.Intent(c, PluginSettingsActivity.class);
        i.putExtra(EXTRA_ID, pluginId);
        return i;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pluginId = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_ID);
        PluginManager mgr = PluginManager.get(this);
        pkg = pluginId == null ? null : mgr.find(pluginId);
        if (pkg == null || pkg.manifest == null) {
            FeedbackKit.toast(this, "插件不存在或已卸载");
            finish();
            return;
        }
        setContentView(buildUi());
        refresh();
        wakeScript();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pkg != null) refresh();
    }

    /**
     * 带脚本的插件：后台唤醒一次，让 AFF.defineSetting 登记的项出现。
     *
     * <p>脚本运行在隐藏 WebView 里，首次加载要等内核就绪；这里最多补唤醒 3 轮
     * （每轮间隔 500ms），只要出现动态设置项就停。全部是后台线程，不卡界面。
     */
    private void wakeScript() {
        if (pkg == null || pkg.manifest == null) return;
        final String sc = pkg.manifest.script;
        if (sc == null || sc.isEmpty()) return;
        if (woken && wakeRounds >= 3) return;
        woken = true;
        final Context app = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    PluginScript.wake(app, pkg);
                } catch (Throwable ignored) {
                }
                for (int round = 0; round < 3; round++) {
                    try {
                        Thread.sleep(500);
                    } catch (InterruptedException ignored) {
                    }
                    final int r = round;
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            wakeRounds = Math.max(wakeRounds, r + 1);
                            refresh();
                            // 设置项已经出来（清单 + 动态），不必再等
                            if (!PluginSettings.itemsFor(PluginSettingsActivity.this, pluginId).isEmpty()) {
                                wakeRounds = 3;
                            }
                        }
                    });
                }
            }
        }, "plugin-settings-wake").start();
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

        root.addView(MwViews.header(this, "扩展 · 插件设置", pkg.name, null));

        // 插件信息卡
        LinearLayout info = MwViews.card(this, 0);
        info.setLayoutParams(margined(0));
        StringBuilder sb = new StringBuilder();
        sb.append("v").append(pkg.version == null || pkg.version.isEmpty() ? "?" : pkg.version);
        sb.append(" · ").append(pkg.author == null || pkg.author.isEmpty() ? "未知作者" : pkg.author);
        sb.append("\n").append(pkg.id);
        if (pkg.manifest.description != null && !pkg.manifest.description.isEmpty()) {
            sb.append("\n").append(pkg.manifest.description);
        }
        if (pkg.manifest.permissions != null && !pkg.manifest.permissions.isEmpty()) {
            sb.append("\n权限：").append(android.text.TextUtils.join("、", pkg.manifest.permissions));
        }
        TextView infoTv = MwViews.body(this, sb.toString(), MwViews.TEXT_2, 12.5f);
        info.addView(infoTv);
        root.addView(info);

        statusLine = MwViews.body(this, "", MwViews.TEXT_3, 11.5f);
        statusLine.setPadding(MwViews.dp(this, 16), MwViews.dp(this, 10),
                MwViews.dp(this, 16), 0);
        root.addView(statusLine);

        contentBox = new LinearLayout(this);
        contentBox.setOrientation(LinearLayout.VERTICAL);
        contentBox.setPadding(MwViews.dp(this, 16), MwViews.dp(this, 4),
                MwViews.dp(this, 16), 0);
        root.addView(contentBox);
        return scroll;
    }

    private LinearLayout.LayoutParams margined(int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = MwViews.dp(this, 16);
        lp.rightMargin = MwViews.dp(this, 16);
        lp.topMargin = MwViews.dp(this, topDp);
        return lp;
    }

    private void refresh() {
        if (contentBox == null || pkg == null) return;
        refilling = true;
        try {
            rebuildContent();
        } finally {
            refilling = false;
        }
    }

    private void rebuildContent() {
        contentBox.removeAllViews();
        PluginManager mgr = PluginManager.get(this);
        boolean enabled = mgr.enabled(pkg);
        statusLine.setText(enabled ? "设置项由插件自己声明，改动立刻保存并生效。"
                : "插件当前已停用：仍可查看与修改设置，启用后生效。");

        List<JSONObject> items = PluginSettings.itemsFor(this, pluginId);
        if (items.isEmpty()) {
            TextView empty = MwViews.body(this,
                    "这个插件没有声明自定义设置项。\n插件可通过清单 contributes.settings 或脚本 AFF.defineSetting(...) 提供开关、选项、输入框等。",
                    MwViews.TEXT_3, 12.5f);
            empty.setPadding(0, MwViews.dp(this, 12), 0, MwViews.dp(this, 8));
            contentBox.addView(empty);
        } else {
            contentBox.addView(MwViews.section(this, "自定义设置（" + items.size() + "）"));
            for (JSONObject it : items) {
                try {
                    contentBox.addView(renderItem(it));
                } catch (Throwable t) {
                    TextView err = MwViews.body(this, "设置项渲染失败：" + t.getMessage(),
                            MwViews.TEXT_3, 11.5f);
                    contentBox.addView(err);
                }
            }
        }

        // 插件声明的页面接管 / 自定义页面入口
        try {
            org.json.JSONArray pages = pkg.manifest.contributes.optJSONArray("pages");
            if (pages != null && pages.length() > 0) {
                contentBox.addView(MwViews.section(this, "页面接管（" + pages.length() + "）"));
                for (int i = 0; i < pages.length(); i++) {
                    org.json.JSONObject pg = pages.optJSONObject(i);
                    if (pg == null) continue;
                    TextView tv = MwViews.body(this,
                            "接管 " + pg.optString("target", "?") + " → " + pg.optString("entry", "")
                                    + ("enhance".equals(pg.optString("mode", "override")) ? "（仅登记）" : "（整页替换）"),
                            MwViews.TEXT_2, 12f);
                    tv.setPadding(0, MwViews.dp(this, 6), 0, 0);
                    contentBox.addView(tv);
                }
            }
        } catch (Throwable ignored) {
        }

        // 恢复默认（只有真有设置项才显示）
        if (!items.isEmpty()) {
            TextView reset = MwViews.pillButton(this, "恢复默认设置", false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    FeedbackKit.confirm(PluginSettingsActivity.this, "恢复默认设置",
                            "把 " + pkg.name + " 的全部设置项恢复为插件声明的默认值？", "恢复默认",
                            new Runnable() {
                                @Override
                                public void run() {
                                    PluginSettings.resetAll(PluginSettingsActivity.this, pluginId);
                                    refresh();
                                    FeedbackKit.toast(PluginSettingsActivity.this, "已恢复默认设置");
                                }
                            });
                }
            });
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = MwViews.dp(this, 18);
            reset.setLayoutParams(rlp);
            contentBox.addView(reset);
        }

        // 统一控件外观（SwitchCompat / SeekBar / EditText 会被这套视觉内核重写）
        try {
            MwViews.restyle(this);
        } catch (Throwable ignored) {
        }
    }

    private View renderItem(JSONObject it) {
        final String key = it.optString("key", "");
        String title = it.optString("title", key);
        String desc = it.optString("desc", "");
        String type = it.optString("type", "switch").toLowerCase();
        String value = it.optString("value", "");
        String service = it.optString("service", "");

        LinearLayout card = MwViews.card(this, 6);
        card.setLayoutParams(margined(0));

        if ("switch".equals(type)) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout textCol = new LinearLayout(this);
            textCol.setOrientation(LinearLayout.VERTICAL);
            TextView tv = MwViews.body(this, title, MwViews.TEXT, 14.5f);
            textCol.addView(tv);
            if (!desc.isEmpty()) {
                TextView dv = MwViews.body(this, desc, MwViews.TEXT_3, 11.5f);
                dv.setPadding(0, MwViews.dp(this, 3), 0, 0);
                textCol.addView(dv);
            }
            row.addView(textCol, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            final SwitchCompat sw = new SwitchCompat(this);
            sw.setChecked("true".equalsIgnoreCase(value) || "1".equals(value) || "on".equalsIgnoreCase(value));
            sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                    if (refilling) return;
                    PluginSettings.set(PluginSettingsActivity.this, pluginId, key, isChecked ? "true" : "false");
                }
            });
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.leftMargin = MwViews.dp(this, 12);
            row.addView(sw, slp);
            card.addView(row);
            return card;
        }

        // 其余类型：标题在上，控件在下
        TextView tv = MwViews.body(this, title, MwViews.TEXT, 14.5f);
        card.addView(tv);
        if (!desc.isEmpty()) {
            TextView dv = MwViews.body(this, desc, MwViews.TEXT_3, 11.5f);
            dv.setPadding(0, MwViews.dp(this, 3), 0, 0);
            card.addView(dv);
        }

        if ("choice".equals(type)) {
            List<String[]> opts = parseOptions(it);
            LinearLayout wrap = new LinearLayout(this);
            wrap.setOrientation(LinearLayout.VERTICAL);
            wrap.setPadding(0, MwViews.dp(this, 10), 0, 0);
            List<TextView> buttons = new ArrayList<>();
            LinearLayout curRow = null;
            for (int i = 0; i < opts.size(); i++) {
                final String[] o = opts.get(i);
                if (i % 3 == 0) {
                    curRow = new LinearLayout(this);
                    curRow.setOrientation(LinearLayout.HORIZONTAL);
                    LinearLayout.LayoutParams curlp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    curlp.topMargin = MwViews.dp(this, 8);
                    wrap.addView(curRow, curlp);
                }
                final boolean selected = o[0].equals(value);
                final TextView chip = MwViews.pillButton(this, o[1], selected, null);
                chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                chip.setPadding(MwViews.dp(this, 14), MwViews.dp(this, 8),
                        MwViews.dp(this, 14), MwViews.dp(this, 8));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                clp.rightMargin = MwViews.dp(this, 8);
                curRow.addView(chip, clp);
                buttons.add(chip);
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        PluginSettings.set(PluginSettingsActivity.this, pluginId, key, o[0]);
                        refresh();
                    }
                });
            }
            card.addView(wrap);
            return card;
        }

        if ("text".equals(type) || "textarea".equals(type) || "number".equals(type)) {
            final EditText et = MwViews.input(this, it.optString("placeholder", ""));
            et.setText(value);
            et.setSingleLine(!"textarea".equals(type));
            if ("number".equals(type)) {
                et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
                        | InputType.TYPE_NUMBER_FLAG_SIGNED);
            } else if ("textarea".equals(type)) {
                et.setMinLines(2);
                et.setGravity(Gravity.TOP | Gravity.START);
            }
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            elp.topMargin = MwViews.dp(this, 10);
            et.setLayoutParams(elp);
            final String[] last = new String[]{value};
            et.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    if (refilling) return;
                    String v = s == null ? "" : s.toString();
                    if (v.equals(last[0])) return;
                    last[0] = v;
                    PluginSettings.set(PluginSettingsActivity.this, pluginId, key, v);
                }
            });
            card.addView(et);
            return card;
        }

        if ("slider".equals(type)) {
            int min = it.optInt("min", 0);
            int max = it.optInt("max", 100);
            if (max <= min) max = min + 100;
            final int fmin = min;
            final int span = max - min;
            int cur = min;
            try {
                cur = Integer.parseInt(value.trim());
            } catch (Throwable ignored) {
            }
            cur = Math.max(min, Math.min(max, cur));
            final TextView valTv = MwViews.body(this, String.valueOf(cur), MwViews.TEXT, 14f);
            valTv.setGravity(Gravity.END);
            LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            vlp.topMargin = MwViews.dp(this, 8);
            card.addView(valTv, vlp);
            final SeekBar sb = new SeekBar(this);
            sb.setMax(span);
            sb.setProgress(cur - min);
            sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    if (!fromUser) return;
                    int v = fmin + progress;
                    valTv.setText(String.valueOf(v));
                    PluginSettings.set(PluginSettingsActivity.this, pluginId, key, String.valueOf(v));
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                }
            });
            card.addView(sb);
            return card;
        }

        if ("button".equals(type)) {
            final String label = it.optString("label", "执行");
            TextView btn = MwViews.pillButton(this, label, false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (service == null || service.isEmpty()) {
                        FeedbackKit.toast(PluginSettingsActivity.this, "该按钮没有绑定服务");
                        return;
                    }
                    String r = PluginServices.call(PluginSettingsActivity.this, service, "");
                    FeedbackKit.alert(PluginSettingsActivity.this, title, prettyResult(r));
                }
            });
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.topMargin = MwViews.dp(this, 10);
            btn.setLayoutParams(blp);
            card.addView(btn);
            return card;
        }

        // info：只有标题 + 说明，或者显式 value
        if ("info".equals(type) && !value.isEmpty()) {
            TextView iv = MwViews.body(this, value, MwViews.TEXT_2, 12f);
            iv.setPadding(0, MwViews.dp(this, 8), 0, 0);
            card.addView(iv);
        }
        return card;
    }

    private static List<String[]> parseOptions(JSONObject it) {
        List<String[]> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(PluginSettings.optionsJson(it));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String v = o.optString("value", "");
                out.add(new String[]{v, o.optString("label", v)});
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    private static String prettyResult(String r) {
        if (r == null || r.isEmpty()) return "已执行";
        try {
            JSONObject o = new JSONObject(r);
            if (o.has("message")) return o.optString("message", r);
            if (o.has("value")) return String.valueOf(o.opt("value"));
            if (o.has("ok") && !o.optBoolean("ok", true)) {
                return "失败：" + o.optString("code", "ERROR");
            }
        } catch (Throwable ignored) {
        }
        return r;
    }
}
