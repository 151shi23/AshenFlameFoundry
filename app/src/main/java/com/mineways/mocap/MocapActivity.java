package com.mineways.mocap;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.view.PreviewView;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 动作捕捉 → MC 五骨骼 {@code .animation.json}。
 *
 * <p>这一页只是壳：采集交给原包的 {@link PoseCaptureBridge}（已按官方 API 去注释适配），
 * 解算与写文件交给原包的 {@code Main.pipeline} —— 一行核心算法都没有重写。
 *
 * <p>两条入口：
 * <ul>
 *   <li><b>实时采集</b>：相机 → MediaPipe Pose（heavy 优先）→ 33 点（归一化）→ 内存帧 + CSV；</li>
 *   <li><b>从 CSV 生成</b>：把外面已有的 {@code mocap4mc-poses v1} CSV 直接解算成动画。</li>
 * </ul>
 */
public class MocapActivity extends AppCompatActivity {

    private static final String TAG = "mocap4mc";
    private static final int REQ_CAM = 11;
    private static final int REQ_CSV = 12;
    private static final int REQ_JSON = 13;
    private static final int REQ_PREVIEW = 14;
    private static final int REQ_VIDEO = 15;
    private static final int REQ_RIG = 16;
    private static final int REQ_ADD = 17;
    private static final int REQ_BBMODEL = 18;
    /** 生成选项持久化（SharedPreferences，重启后保留）。 */
    private static final String PREFS = "mocap_ui";
    private static final String K_JUMP = "opt_jump", K_FINGER = "opt_finger", K_ULTRA = "opt_ultra";
    /** Blockbench 动画字段选项（见 AnimSpec）：平滑 / 覆盖前序 / 保持末帧。 */
    private static final String K_SMOOTH = "opt_smooth", K_OVERRIDE = "opt_override", K_HOLD = "opt_hold";
    /** 增强选项持久化：躯干主动 / 脚部 / 三节指骨 / 表情 / 倒计时 / 前摄 / 分辨率 / 模型档位。 */
    private static final String K_TORSO = "opt_torso", K_FEET = "opt_feet", K_FINGER3 = "opt_finger3";
    private static final String K_EXPR = "opt_expr", K_COUNTDOWN = "opt_countdown";
    private static final String K_CAM = "cam_front", K_RES = "cam_res", K_MODEL = "cam_model";
    /** RDP 抽帧容差：0.5° = 原包验证过的保真上限（E5：max 0.493°）。 */
    private static final double TOL_DEG = 0.5;

    private LinearLayout root;
    private TextView status;
    private TextView result;
    private EditText animName;
    private CheckBox loop;
    /** 生成选项：跳跃根位移 / 手指细分 / 超高精度。 */
    private CheckBox cbRoot, cbFingers, cbUltra;
    /** 动画字段选项：平滑插值 / 覆盖前序动画 / 保持末帧。 */
    private CheckBox cbSmooth, cbOverride, cbHold;
    /** Blender 用的 6 骨骼 BVH，和 Bedrock JSON 一起导出。 */
    private CheckBox cbBvh;
    /** 单设备传感器动捕：绑在四肢之一，全部传感器采集 → JSON。 */
    private SensorCapture sensorCapture;
    private TextView sensorStatus;
    private Button sensorBtn;
    private CheckBox sensorReverse;
    private boolean sensorRunning;
    private SensorMocap.Limb sensorLimb = SensorMocap.Limb.LEFT_ARM;
    /** 针对性玩法模式（出剑 / 攻击 / 持枪 / 换弹 / 物品…）。 */
    private final List<CaptureMode> modeList = CaptureMode.all();
    private CaptureMode captureMode = CaptureMode.free();
    private Spinner modeSpin;
    private TextView modeHint;
    private RadioGroup sensorLimbs;

    // ---- 网页子传感器（多设备）：其它手机/手表浏览器打开网页接入，绑不同肢体并行采集 ----
    private SensorWebServer webServer;
    private LinearLayout webBox;
    private LinearLayout webNodesBox;
    private LinearLayout webShareBox;
    private TextView webStatus;
    private TextView webResult;
    private TextView webEmpty;
    private ImageView webQr;
    private Button webStartBtn;
    private Button webCollectBtn;
    private boolean webCollecting;
    private boolean webGenerating;
    private boolean webAutoStarted;
    /** 设备接入后的 3 秒开始倒计时（主机与子设备同步显示，避免静默开始校准导致用户没准备好）。 */
    private boolean webCountdownRunning;
    private long webCountdownStart;
    private int webCountdownLeft;
    private String webUrl;
    private String webNodeSig = "";
    private final java.util.Map<String, WebNodeRow> webRows = new java.util.LinkedHashMap<>();
    private final Runnable webTick = new Runnable() {
        @Override
        public void run() {
            if (webServer == null || isFinishing() || isDestroyed()) return;
            refreshWebUi();
        }
    };

    /** 节点行缓存：节点集合不变时只更新文字，不重建按钮（重建会让正在点的按钮丢失点击）。 */
    private static final class WebNodeRow {
        final WebSensorNode node;
        final TextView head;
        final Button boneBtn;
        final Button revBtn;

        WebNodeRow(WebSensorNode node, TextView head, Button boneBtn, Button revBtn) {
            this.node = node;
            this.head = head;
            this.boneBtn = boneBtn;
            this.revBtn = revBtn;
        }
    }

    private PoseCaptureBridge bridge;
    private PreviewView preview;
    private Button recordBtn;
    private final Handler ui = new Handler(Looper.getMainLooper());

    /** 正在编辑的动画（JSON 数值空间）。 */
    private AnimJson.Clip editClip;
    /** 编辑页里那块实时概要（导出后就地更新，不重建整页）。 */
    private TextView editInfo;
    /** 可视化编辑：预览与时间轴。 */
    private AnimPreviewView previewView;
    private TimelineView timelineView;
    private boolean playing;
    private double playT;
    private final Runnable playTick = new Runnable() {
        @Override
        public void run() {
            if (!playing || editClip == null || previewView == null) return;
            playT += 0.033;
            if (playT > editClip.length) playT = 0;
            if (timelineView != null) timelineView.setPlayhead(playT);
            previewView.setSnapshot(AnimPose.at(editClip, playT));
            ui.postDelayed(this, 33);
        }
    };
    /** 导出后那颗「分享」按钮：重复导出时先摘掉旧的，避免越叠越多。 */
    private View shareBtn;
    private View bvhShareBtn;
    /** 生成后那颗「编辑这个动画」按钮，同样只保留一个。 */
    private View genEditBtn;

    // ---- 采集增强：前后摄 / 分辨率 / 模型档位 / 倒计时 / 暂停 / 时长上限 / 实时读数 / 回放 ----
    private boolean cameraFront = true;
    private int resW = 960, resH = 720;
    private String modelPref = "";
    private boolean countdownOn = true;
    private int countdownSec = 3;
    private boolean pausedUi = false;
    private boolean autoGenDone = false;
    private int tickGen = 0;
    private static final long MAX_RECORD_MS = 120000L;
    private CheckBox cbCountdown;
    private TextView liveStatus;
    private Button pauseBtn, playbackBtn;

    // ---- 生成增强：躯干主动 / 脚部 / 三节指骨 / 表情 / 自定义骨架 / 身高比例 ----
    private CheckBox cbTorso, cbFeet, cbFingers3, cbExpression;
    private EditText heightScaleField;
    private RigConfig customRig;
    private TextView rigInfo;

    // ---- 编辑器增强：撤销重做 / 关键帧 / 复制粘贴 / 叠加 / 裁剪 / 根位移 ----
    private final UndoStack undoStack = new UndoStack(40);
    private List<KeyframeDecimator.Sample> copiedBone;
    private String copiedBoneName;
    private EditText addWeightField;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        root = buildHome();
        ScrollView sc = new ScrollView(this);
        sc.addView(root);
        setContentView(sc);
        com.mineways.ui.MwSecondaryPageShell.install(this,
                com.mineways.ui.MwSecondaryPageShell.Kind.TOOL,
                "动作捕捉", "采集动作、编辑时间轴并导出动画");
        Uri open = com.mineways.open.OpenInbox.take(this);
        if (open != null) {
            acceptIncoming(open);
        }
    }

    /** 外部「打开方式」：csv 走解算，json / animation.json 走编辑器。 */
    private void acceptIncoming(Uri uri) {
        String name = com.mineways.open.OpenInbox.nameOf(this, uri);
        String ext = com.mineways.open.OpenInbox.extOf(name);
        boolean json = "json".equals(ext) || "animation.json".equals(ext);
        try {
            File cache = new File(getCacheDir(), json ? "mocap_edit_in.json" : "mocap_in.csv");
            try (InputStream in = getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(cache)) {
                byte[] buf = new byte[64 * 1024];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
            }
            if (json) {
                editClip = AnimJson.read(cache.getAbsolutePath());
                showEditor(null, true);
                return;
            }
            MocapIO.Clip clip = MocapIO.readCsv(cache.getAbsolutePath());
            status.setText("读到 CSV：" + clip.frames.size() + " 帧 " + clip.imgW + "x" + clip.imgH);
            generate(clip.frames, "外部", clip.imgW, clip.imgH);
        } catch (Throwable e) {
            status.setText((json ? "JSON 读取失败：" : "CSV 读取失败：") + e);
        }
    }

    // ------------------------------------------------------------------ 首页

    private LinearLayout buildHome() {
        cameraFront = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(K_CAM, true);
        String res = getSharedPreferences(PREFS, MODE_PRIVATE).getString(K_RES, "960x720");
        try {
            String[] wh = res.split("x");
            resW = Integer.parseInt(wh[0]);
            resH = Integer.parseInt(wh[1]);
        } catch (Throwable ignored) {
            resW = 960;
            resH = 720;
        }
        modelPref = getSharedPreferences(PREFS, MODE_PRIVATE).getString(K_MODEL, "");
        LinearLayout box = column();
        box.addView(com.mineways.ui.MwSecondaryPageShell.header(this,
                com.mineways.ui.MwSecondaryPageShell.Kind.TOOL,
                "动作捕捉", "把手机画面里的人，直接变成 Blockbench / 基岩版动画。"));
        box.addView(note("全身入画、距离 1.5~2.5 米、光线均匀，效果最好。"));

        // 1. 主入口：只留三件事，其余收进折叠区。
        LinearLayout liveCard = panel();
        liveCard.addView(title("实时采集"));
        liveCard.addView(note("相机 33 关节点 → 五骨骼 JSON"));
        Button live = button("开始实时采集");
        live.setOnClickListener(v -> requestCamera());
        liveCard.addView(live);
        box.addView(liveCard);

        LinearLayout fileCard = panel();
        fileCard.addView(title("已有文件"));
        fileCard.addView(note("CSV / 视频离线解算，或直接编辑/预览 .animation.json"));
        Button csv = button("从 CSV 生成");
        csv.setOnClickListener(v -> pickCsv());
        fileCard.addView(csv);
        Button video = button("从视频文件导入（离线逐帧识别）");
        video.setOnClickListener(v -> pickVideo());
        fileCard.addView(video);
        LinearLayout fileRow = new LinearLayout(this);
        fileRow.setOrientation(LinearLayout.HORIZONTAL);
        Button edit = button("编辑动画");
        edit.setOnClickListener(v -> pickJson(false));
        fileRow.addView(edit, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button preview = button("预览 JSON");
        preview.setOnClickListener(v -> pickJson(true));
        fileRow.addView(preview, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        fileCard.addView(fileRow);
        box.addView(fileCard);

        // 2. 单设备传感器：默认收起，避免一进页面就是一整屏说明。
        LinearLayout sensorCard = panel();
        sensorCard.addView(title("单设备传感器"));
        sensorCard.addView(note("手机模拟角色手里的武器 / 物品：像握着它一样做动作，先静止 2 秒校准。"));
        LinearLayout sensorBox = new LinearLayout(this);
        sensorBox.setOrientation(LinearLayout.VERTICAL);
        sensorBox.setVisibility(View.GONE);

        modeSpin = new Spinner(this);
        String[] modeLabels = new String[modeList.size()];
        for (int i = 0; i < modeList.size(); i++) modeLabels[i] = modeList.get(i).title();
        ArrayAdapter<String> modeAdapter = new ArrayAdapter<String>(this,
                android.R.layout.simple_spinner_item, modeLabels);
        modeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        modeSpin.setAdapter(modeAdapter);
        modeHint = note(modeList.get(0).hint);
        modeSpin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (pos < 0 || pos >= modeList.size()) return;
                captureMode = modeList.get(pos);
                modeHint.setText(captureMode.hint);
                if (sensorLimbs != null) {
                    sensorLimbs.setVisibility(captureMode.map == CaptureMode.Map.LIMB
                            ? View.VISIBLE : View.GONE);
                }
                if (animName != null) animName.setText(captureMode.animName);
                if (loop != null) loop.setChecked(captureMode.loop);
                if (cbHold != null) cbHold.setChecked(captureMode.hold);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        sensorBox.addView(modeSpin);
        sensorBox.addView(modeHint);

        sensorLimbs = new RadioGroup(this);
        sensorLimbs.setOrientation(RadioGroup.HORIZONTAL);
        for (SensorMocap.Limb l : SensorMocap.Limb.values()) {
            RadioButton rb = new RadioButton(this);
            rb.setText(l.label);
            rb.setTag(l);
            rb.setId(View.generateViewId());
            sensorLimbs.addView(rb);
        }
        if (sensorLimbs.getChildCount() > 0) sensorLimbs.check(sensorLimbs.getChildAt(0).getId());
        sensorLimbs.setOnCheckedChangeListener((g, id) -> {
            View v = g.findViewById(id);
            if (v != null && v.getTag() instanceof SensorMocap.Limb) {
                sensorLimb = (SensorMocap.Limb) v.getTag();
            }
        });
        sensorBox.addView(sensorLimbs);
        sensorReverse = check("手机倒装（顶端朝肩 / 髋）", false);
        sensorBox.addView(sensorReverse);
        sensorStatus = note("传感器：未开始");
        sensorBox.addView(sensorStatus);
        sensorBtn = button("开始校准 + 采集");
        sensorBtn.setOnClickListener(v -> {
            if (sensorRunning) stopSensorAndGenerate();
            else startSensor();
        });
        sensorBox.addView(sensorBtn);
        Button sensorToggle = button("展开传感器采集");
        sensorToggle.setOnClickListener(v -> {
            boolean show = sensorBox.getVisibility() != View.VISIBLE;
            sensorBox.setVisibility(show ? View.VISIBLE : View.GONE);
            sensorToggle.setText(show ? "收起传感器采集" : "展开传感器采集");
        });
        sensorCard.addView(sensorToggle);
        sensorCard.addView(sensorBox);
        box.addView(sensorCard);

        // 2b. 网页子传感器（多设备）：保留上面的单设备链路，这里新增浏览器节点聚合
        LinearLayout webCard = panel();
        webCard.addView(title("网页子传感器（多设备）"));
        webCard.addView(note("其它手机 / 手表连同一 WiFi 或主机热点，浏览器打开网页即可接入，每台设备绑一根肢体。"
                + "设备接入后自动校准并开始采集，做完动作点「停止并生成动画」。"));
        webBox = new LinearLayout(this);
        webBox.setOrientation(LinearLayout.VERTICAL);
        webBox.setVisibility(View.GONE);
        webStartBtn = button("开启网页采集");
        webStartBtn.setOnClickListener(v -> {
            if (webServer == null) startWebServer();
            else stopWebServer();
        });
        webBox.addView(webStartBtn);
        webQr = new ImageView(this);
        webQr.setVisibility(View.GONE);
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(dp(200), dp(200));
        qlp.gravity = Gravity.CENTER_HORIZONTAL;
        qlp.topMargin = dp(8);
        webBox.addView(webQr, qlp);
        // 无法扫码的设备：复制地址 / 复制「手动接入地址 + 配对码」
        LinearLayout copyRow = new LinearLayout(this);
        copyRow.setOrientation(LinearLayout.HORIZONTAL);
        Button copyUrl = button("复制地址");
        copyUrl.setOnClickListener(v -> copyText("mocap-web", webUrl == null ? "" : webUrl, "已复制网页地址"));
        Button copyManual = button("复制手动接入");
        copyManual.setOnClickListener(v -> {
            if (webServer != null) {
                copyText("mocap-web", webServer.manualUrl() + "  配对码 " + webServer.token(),
                        "已复制手动接入信息（地址 + 配对码）");
            }
        });
        copyRow.addView(copyUrl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        copyRow.addView(copyManual, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        webBox.addView(copyRow);
        webStatus = note("未开启");
        webBox.addView(webStatus);
        webEmpty = note("还没有设备接入：子设备浏览器打开上面地址（或扫二维码，首次证书警告点「高级 → 继续前往」），"
                + "输入配对码即可。设备上线后 3 秒倒计时自动校准（保持静止 2 秒），之后做动作，点「停止并生成动画」。");
        webBox.addView(webEmpty);
        webNodesBox = new LinearLayout(this);
        webNodesBox.setOrientation(LinearLayout.VERTICAL);
        webBox.addView(webNodesBox);
        webResult = note("");
        webBox.addView(webResult);
        webShareBox = new LinearLayout(this);
        webShareBox.setOrientation(LinearLayout.VERTICAL);
        webBox.addView(webShareBox);
        webCollectBtn = button("开始采集（自动校准）");
        webCollectBtn.setEnabled(false);
        webCollectBtn.setOnClickListener(v -> toggleWebCollect());
        webBox.addView(webCollectBtn);
        Button webToggle = button("展开网页子传感器");
        webToggle.setOnClickListener(v -> {
            boolean show = webBox.getVisibility() != View.VISIBLE;
            webBox.setVisibility(show ? View.VISIBLE : View.GONE);
            webToggle.setText(show ? "收起网页子传感器" : "展开网页子传感器");
            if (show && webServer == null) startWebServer();
        });
        webCard.addView(webToggle);
        webCard.addView(webBox);
        box.addView(webCard);

        // 3. 生成设置：默认收起。
        LinearLayout settingsCard = panel();
        settingsCard.addView(title("生成设置"));
        LinearLayout settingsBox = new LinearLayout(this);
        settingsBox.setOrientation(LinearLayout.VERTICAL);
        settingsBox.setVisibility(View.GONE);
        cbRoot = check("跳跃位移写进 body.position", pref(K_JUMP, true));
        cbFingers = check("手指细分（手掌 + 五指）", pref(K_FINGER, true));
        cbUltra = check("超高精度（逐帧 / 3 位小数）", pref(K_ULTRA, true));
        cbRoot.setOnCheckedChangeListener((b, on) -> savePref(K_JUMP, on));
        cbFingers.setOnCheckedChangeListener((b, on) -> savePref(K_FINGER, on));
        cbUltra.setOnCheckedChangeListener((b, on) -> savePref(K_ULTRA, on));
        settingsBox.addView(cbRoot);
        settingsBox.addView(cbFingers);
        settingsBox.addView(cbUltra);
        cbSmooth = check("平滑插值（catmullrom）", pref(K_SMOOTH, true));
        cbOverride = check("覆盖前序动画", pref(K_OVERRIDE, true));
        cbHold = check("不循环时保持末帧", pref(K_HOLD, true));
        cbSmooth.setOnCheckedChangeListener((b, on) -> savePref(K_SMOOTH, on));
        cbOverride.setOnCheckedChangeListener((b, on) -> savePref(K_OVERRIDE, on));
        cbHold.setOnCheckedChangeListener((b, on) -> savePref(K_HOLD, on));
        cbBvh = check("同时导出 Blender BVH（6 骨骼）", true);
        settingsBox.addView(cbSmooth);
        settingsBox.addView(cbOverride);
        settingsBox.addView(cbHold);
        settingsBox.addView(cbBvh);

        // 增强选项：躯干主动 / 脚部 / 三节指骨 / 表情 / 身高比例 / 自定义骨架
        cbTorso = check("躯干旋转 + 根位移全轴（body 主动）", pref(K_TORSO, true));
        cbFeet = check("脚部 / 脚趾 + 滑步抑制", pref(K_FEET, true));
        cbFingers3 = check("手指三节（每指 3 骨，替代单节）", pref(K_FINGER3, true));
        cbExpression = check("程序化表情（眨眼 / 嘴型）", pref(K_EXPR, false));
        cbTorso.setOnCheckedChangeListener((b, on) -> savePref(K_TORSO, on));
        cbFeet.setOnCheckedChangeListener((b, on) -> savePref(K_FEET, on));
        cbFingers3.setOnCheckedChangeListener((b, on) -> savePref(K_FINGER3, on));
        cbExpression.setOnCheckedChangeListener((b, on) -> savePref(K_EXPR, on));
        settingsBox.addView(cbTorso);
        settingsBox.addView(cbFeet);
        settingsBox.addView(cbFingers3);
        settingsBox.addView(cbExpression);

        heightScaleField = numField("身高比例标定（0.5~2.0，1=标准人模）", "1.0");
        settingsBox.addView(heightScaleField);
        Button importRig = button("导入自定义骨架 JSON");
        importRig.setOnClickListener(v -> pickRig());
        settingsBox.addView(importRig);
        Button resetRig = button("恢复默认骨架");
        resetRig.setOnClickListener(v -> {
            customRig = null;
            if (rigInfo != null) rigInfo.setText("骨架：默认（原版人模）");
        });
        settingsBox.addView(resetRig);
        rigInfo = note("骨架：默认（原版人模）");
        settingsBox.addView(rigInfo);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        animName = new EditText(this);
        animName.setHint("动画名，例如 walk");
        animName.setText("walk");
        animName.setSingleLine(true);
        animName.setInputType(InputType.TYPE_CLASS_TEXT);
        row.addView(animName, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        loop = new CheckBox(this);
        loop.setText("循环");
        loop.setChecked(true);
        row.addView(loop);
        settingsBox.addView(row);
        Button settingsToggle = button("展开生成设置");
        settingsToggle.setOnClickListener(v -> {
            boolean show = settingsBox.getVisibility() != View.VISIBLE;
            settingsBox.setVisibility(show ? View.VISIBLE : View.GONE);
            settingsToggle.setText(show ? "收起生成设置" : "展开生成设置");
        });
        settingsCard.addView(settingsToggle);
        settingsCard.addView(settingsBox);
        box.addView(settingsCard);

        Button selfTest = button("模型自检（不用相机）");
        selfTest.setOnClickListener(v -> {
            status.setText("自检中（加载模型 + 一次推理）…");
            new Thread(() -> {
                String r = new PoseCaptureBridge().selfTest(this);
                ui.post(() -> status.setText(r));
            }, "mocap-selftest").start();
        });
        box.addView(selfTest);
        Button open = button("打开输出目录");
        open.setOnClickListener(v -> openOutputDir());
        box.addView(open);

        status = note("就绪");
        result = note("");
        box.addView(status);
        box.addView(result);
        return box;
    }

    private LinearLayout panel() {
        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(dp(14), dp(12), dp(14), dp(12));
        p.setBackgroundColor(0x14FFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(10);
        p.setLayoutParams(lp);
        return p;
    }

    // ------------------------------------------------------------------ 网页子传感器（多设备）

    private void startWebServer() {
        if (webServer != null) return;
        try {
            SensorWebServer srv = new SensorWebServer(this, () -> {
                if (isFinishing() || isDestroyed()) return;
                ui.post(this::refreshWebUi);
            });
            srv.start();
            webServer = srv;
            webCollecting = false;
            webGenerating = false;
            webAutoStarted = false;
            webCountdownRunning = false;
            webCountdownLeft = 0;
            webNodeSig = "";
            webRows.clear();
            webUrl = srv.url();
            showWebQr(webUrl);
            if (webStartBtn != null) webStartBtn.setText("关闭网页采集");
            if (webResult != null) webResult.setText("");
            if (webShareBox != null) webShareBox.removeAllViews();
            refreshWebUi();
        } catch (Throwable e) {
            if (webStatus != null) webStatus.setText("网页采集启动失败：" + e);
        }
    }

    private void showWebQr(String url) {
        if (webQr == null) return;
        try {
            Bitmap qr = com.mineways.ui.skin.MwThemeQr.INSTANCE.encode(url, dp(200));
            if (qr != null) {
                webQr.setImageBitmap(qr);
                webQr.setVisibility(View.VISIBLE);
            }
        } catch (Throwable ignored) {
        }
    }

    private void stopWebServer() {
        ui.removeCallbacks(webTick);
        if (webServer != null) {
            try {
                webServer.stop();
            } catch (Throwable ignored) {
            }
            webServer = null;
        }
        webCollecting = false;
        webGenerating = false;
        webAutoStarted = false;
        webCountdownRunning = false;
        webCountdownLeft = 0;
        webNodeSig = "";
        webRows.clear();
        webUrl = null;
        if (webQr != null) {
            webQr.setImageBitmap(null);
            webQr.setVisibility(View.GONE);
        }
        if (webStartBtn != null) webStartBtn.setText("开启网页采集");
        if (webNodesBox != null) webNodesBox.removeAllViews();
        if (webShareBox != null) webShareBox.removeAllViews();
        if (webStatus != null) webStatus.setText("未开启");
        if (webEmpty != null) webEmpty.setVisibility(View.GONE);
        if (webResult != null) webResult.setText("");
        if (webCollectBtn != null) {
            webCollectBtn.setText("开始采集（自动校准）");
            webCollectBtn.setEnabled(false);
        }
    }

    /** 定时 / 节点变化时刷新：状态、节点列表（行缓存，不重建按钮）、按钮文案与自动开始逻辑。 */
    private void refreshWebUi() {
        SensorWebServer srv = webServer;
        if (srv == null || isFinishing() || isDestroyed()) return;
        final WebSensorSession session = srv.session();
        long now = SystemClock.elapsedRealtime();
        // 定时兜底：收尾长时间卡在校准态的节点，推进会话阶段
        session.tick(now);

        // 网络切换（先开服务后连热点 / WiFi）时 IP 会变：URL 与二维码跟着刷新
        String curUrl = srv.url();
        if (!curUrl.equals(webUrl)) {
            webUrl = curUrl;
            showWebQr(webUrl);
        }

        WebSensorSession.Phase ph = session.phase();
        // 阶段与 UI 状态对齐：会话已经回到 IDLE 但界面还以为在采集 → 收尾，避免卡在「采集中」
        if (webCollecting && ph == WebSensorSession.Phase.IDLE) {
            webCollecting = false;
            if (session.totalSamples() > 0 && !webGenerating) {
                finishWebCollect(srv);
            }
        }
        // 有设备在线且还没有任何本轮数据 → 3 秒倒计时（主机与子设备同步提示）后再自动校准 + 采集；
        // 只自动一次，失败后由用户点按钮重试，避免静默开始校准导致动作/姿态没准备好。
        if (!webAutoStarted && !webCollecting && !webGenerating
                && ph == WebSensorSession.Phase.IDLE
                && session.totalSamples() == 0 && session.onlineCount(now) > 0) {
            if (!webCountdownRunning) {
                webCountdownRunning = true;
                webCountdownStart = now;
                webCountdownLeft = 3;
                if (webResult != null) webResult.setText("");
                if (webShareBox != null) webShareBox.removeAllViews();
                srv.broadcastCountdown(3);
            }
            long elapsed = now - webCountdownStart;
            int left = 3 - (int) (elapsed / 1000L);
            if (left != webCountdownLeft) {
                webCountdownLeft = left;
                srv.broadcastCountdown(Math.max(0, left));
            }
            if (elapsed >= 3000L) {
                webCountdownRunning = false;
                if (session.startCollect(now)) {
                    webAutoStarted = true;
                    webCollecting = true;
                }
            }
        } else if (webCountdownRunning && (webCollecting || webGenerating || session.onlineCount(now) == 0)) {
            webCountdownRunning = false;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("已开启 · 配对码 ").append(srv.token())
                .append(" · 端口 ").append(srv.port()).append("\n")
                .append("地址 ").append(curUrl).append("\n")
                .append("无法扫码：子设备浏览器打开 ").append(srv.manualUrl()).append(" 后输入配对码");
        if (webGenerating) {
            sb.append("\n状态：解算中…");
        } else if (webCountdownRunning) {
            sb.append("\n状态：").append(Math.max(1, webCountdownLeft))
                    .append(" 秒后开始校准，请让所有设备保持静止…");
        } else if (webCollecting) {
            sb.append("\n状态：");
            if (ph == WebSensorSession.Phase.CALIBRATING) sb.append("校准中：让所有设备保持静止 2 秒…");
            else if (ph == WebSensorSession.Phase.RECORDING) sb.append("采集中：可以开始做动作");
            else sb.append("等待设备发来样本（确认子设备网页已开始采集）");
            sb.append(" · 已收 ").append(session.totalFrames()).append(" 帧");
        } else if (session.totalSamples() > 0) {
            sb.append("\n状态：已停止 · 上一轮 ").append(session.totalSamples())
                    .append(" 个样本（点「重新采集」清空重来）");
        } else {
            sb.append("\n状态：等待设备接入");
        }
        webStatus.setText(sb.toString());

        // 节点列表：只在节点集合变化时重建行，其余只更新文字
        List<WebSensorNode> nodes = session.nodes();
        StringBuilder sig = new StringBuilder();
        for (WebSensorNode n : nodes) sig.append(n.id).append(',');
        if (!sig.toString().equals(webNodeSig)) {
            webNodeSig = sig.toString();
            webNodesBox.removeAllViews();
            webRows.clear();
            for (final WebSensorNode n : nodes) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.VERTICAL);
                row.setPadding(0, dp(8), 0, dp(8));
                TextView head = new TextView(this);
                head.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                head.setTextColor(0xFFFFFFFF);
                row.addView(head);
                LinearLayout btns = new LinearLayout(this);
                btns.setOrientation(LinearLayout.HORIZONTAL);
                Button bBone = button("肢体");
                bBone.setOnClickListener(v -> pickWebBone(n));
                Button bRev = button("倒装");
                bRev.setOnClickListener(v -> {
                    if (webServer == null) return;
                    n.reversed = !n.reversed;
                    webServer.pushBind(n);
                    refreshWebUi();
                });
                btns.addView(bBone, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                btns.addView(bRev, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(btns);
                webNodesBox.addView(row);
                webRows.put(n.id, new WebNodeRow(n, head, bBone, bRev));
            }
        }
        if (webEmpty != null) webEmpty.setVisibility(nodes.isEmpty() ? View.VISIBLE : View.GONE);
        for (WebNodeRow r : webRows.values()) {
            WebSensorNode n = r.node;
            String state;
            if (!n.online(now)) state = n.disconnected ? "已断开（保留 " + n.rv.size() + " 样本）" : "离线";
            else if (n.calibrating) state = "校准中";
            else if (n.calibFailed) state = "校准失败（没收到样本）";
            else if (n.recording) state = "采集中";
            else state = "已连接";
            String rtt = n.rttMs >= 0 ? (" · 延迟 " + Math.round(n.rttMs) + "ms") : "";
            String extra = "";
            if (n.calibUnstable) extra += " · 校准晃动 " + Math.round(n.calibJitterDeg) + "°";
            if (n.dupFrames > 0) extra += " · 重复帧 " + n.dupFrames;
            if (n.badFrames > 0) extra += " · 无效帧 " + n.badFrames;
            r.head.setText(n.name + "（" + n.id + "） · " + state + " · 帧 " + n.frames + rtt + extra
                    + "\n" + n.capsText());
            r.boneBtn.setText("肢体：" + n.bone.label);
            r.revBtn.setText(n.reversed ? "倒装：是" : "倒装：否");
        }

        // 主按钮：一个按钮走完「开始 → 停止并生成 → 重新采集」
        if (webCollectBtn != null) {
            if (webGenerating) {
                webCollectBtn.setText("解算中…");
                webCollectBtn.setEnabled(false);
            } else if (webCountdownRunning) {
                webCollectBtn.setText("即将开始校准（倒计时 " + Math.max(1, webCountdownLeft) + " 秒）…");
                webCollectBtn.setEnabled(false);
            } else if (webCollecting) {
                webCollectBtn.setText("停止并生成动画");
                webCollectBtn.setEnabled(true);
            } else if (session.totalSamples() > 0) {
                webCollectBtn.setText("重新采集（清空上一轮）");
                webCollectBtn.setEnabled(session.onlineCount(now) > 0);
            } else {
                webCollectBtn.setText("开始采集（自动校准）");
                webCollectBtn.setEnabled(session.onlineCount(now) > 0);
            }
        }
        ui.removeCallbacks(webTick);
        ui.postDelayed(webTick, 600);
    }

    /** 骨骼选择弹窗：直接点选 4 根肢体之一（占用中的标出占用者）。 */
    private void pickWebBone(final WebSensorNode self) {
        final SensorWebServer srv = webServer;
        if (srv == null) return;
        final SensorMocap.Limb[] all = {SensorMocap.Limb.RIGHT_ARM, SensorMocap.Limb.LEFT_ARM,
                SensorMocap.Limb.LEFT_LEG, SensorMocap.Limb.RIGHT_LEG};
        String[] labels = new String[all.length];
        for (int i = 0; i < all.length; i++) {
            String owner = null;
            for (WebSensorNode x : srv.session().nodes()) {
                if (!x.id.equals(self.id) && x.bone == all[i]) {
                    owner = x.name;
                    break;
                }
            }
            labels[i] = all[i].label
                    + (all[i] == self.bone ? "（当前）" : (owner != null ? "（" + owner + " 占用）" : ""));
        }
        new AlertDialog.Builder(this)
                .setTitle(self.name + " 绑定哪根肢体？")
                .setItems(labels, (d, which) -> {
                    if (webServer == null) return;
                    SensorMocap.Limb want = all[which];
                    String owner = null;
                    for (WebSensorNode x : webServer.session().nodes()) {
                        if (!x.id.equals(self.id) && x.bone == want) { owner = x.name + "（" + x.id + "）"; break; }
                    }
                    SensorMocap.Limb got = webServer.session().assignBone(self.id, want);
                    webServer.pushBind(self);
                    if (got != want) {
                        if (got == self.bone) {
                            toast(want.label + " 已被 " + (owner == null ? "其它节点" : owner)
                                    + " 占用，四根肢体已满，未修改");
                        } else {
                            toast(want.label + " 已被 " + (owner == null ? "其它节点" : owner)
                                    + " 占用，已改为 " + got.label);
                        }
                    }
                    refreshWebUi();
                })
                .show();
    }

    private void copyText(String label, String text, String okMsg) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm == null) {
                toast("剪贴板不可用");
                return;
            }
            cm.setPrimaryClip(ClipData.newPlainText(label, text));
            toast(okMsg);
        } catch (Throwable e) {
            toast("复制失败：" + e.getMessage());
        }
    }

    /** 网页子传感器主按钮：开始 / 停止并生成 / 重新采集。 */
    private void toggleWebCollect() {
        final SensorWebServer srv = webServer;
        if (srv == null || webGenerating) return;
        WebSensorSession session = srv.session();
        if (!webCollecting) {
            webCountdownRunning = false;
            if (session.startCollect(SystemClock.elapsedRealtime())) {
                webCollecting = true;
                webAutoStarted = true;
                if (webResult != null) webResult.setText("");
                if (webShareBox != null) webShareBox.removeAllViews();
                refreshWebUi();
            } else {
                toast("还没有在线的子设备：先让子设备浏览器打开网页接入");
            }
        } else {
            webCollecting = false;
            webCountdownRunning = false;
            session.stopCollect();   // 停止所有节点记录（保留已采样本，不再追加）
            refreshWebUi();
            finishWebCollect(srv);
        }
    }

    /** 网页子传感器：逐节点解算 → 按骨合并 → 写 .animation.json（+BVH）→ 自检 → 分享。 */
    private void finishWebCollect(final SensorWebServer srv) {
        if (webGenerating) return;
        webGenerating = true;
        final CaptureMode mode = captureMode;
        final boolean ultra = cbUltra == null || cbUltra.isChecked();
        final String name = TextUtils.isEmpty(animName.getText())
                ? "webmocap" : animName.getText().toString().trim();
        final boolean loopOn = loop != null && loop.isChecked();
        final boolean holdOn = cbHold == null || cbHold.isChecked();
        final boolean overrideOn = cbOverride == null || cbOverride.isChecked();
        final boolean smoothOn = cbSmooth == null || cbSmooth.isChecked();
        final boolean bvhOn = cbBvh != null && cbBvh.isChecked();
        if (webResult != null) webResult.setText("解算中…");
        if (webShareBox != null) webShareBox.removeAllViews();
        refreshWebUi();
        new Thread(() -> {
            String msg;
            File out = null;
            File bvh = null;
            try {
                WebSensorSession.Result r = srv.session().build(mode, ultra ? 0.02 : TOL_DEG, 50);
                File dir = outDir();
                String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
                String base = "mocap_web_" + stamp;
                out = new File(dir, base + ".animation.json");

                AnimationWriter.Settings st = new AnimationWriter.Settings();
                st.loop = loopOn;
                st.holdLastFrame = holdOn;
                st.overridePreviousAnimation = overrideOn;
                st.smooth = smoothOn;
                st.decimals = ultra ? 3 : 2;
                st.rotations = r.curves;
                st.positions = r.positions;
                st.scales = r.scales;
                AnimationWriter.write(out.getAbsolutePath(), name, st, r.durationSec);
                if (bvhOn) {
                    bvh = new File(dir, base + ".bvh");
                    BvhWriter.write(bvh, r.curves, r.positions, r.durationSec);
                }
                AnimCheck.Result chk = AnimCheck.check(out.getAbsolutePath(), name);
                int kf = 0;
                for (List<KeyframeDecimator.Sample> l : r.curves.values()) kf += l.size();
                if (r.positions != null) for (List<KeyframeDecimator.Sample> l : r.positions.values()) kf += l.size();
                if (r.scales != null) for (List<KeyframeDecimator.Sample> l : r.scales.values()) kf += l.size();
                StringBuilder sb = new StringBuilder();
                sb.append("完成（网页子传感器 · ").append(mode.title()).append("）\n")
                        .append("骨骼 ").append(r.curves.size()).append(" 根（").append(r.bonesText())
                        .append("）· 关键帧 ").append(kf).append(" · 时长 ")
                        .append(String.format(Locale.US, "%.2f", r.durationSec)).append(" 秒\n");
                for (WebSensorSession.NodeReport rep : r.reports) {
                    sb.append(rep.summary()).append("\n");
                }
                sb.append(bvh == null ? "" : "Blender BVH：" + bvh.getAbsolutePath() + "\n")
                        .append(chk.message).append("\n").append(out.getAbsolutePath());
                if (!chk.ok) sb.insert(0, "⚠ 生成成功但规范自检未通过，别直接用：\n");
                msg = sb.toString();
            } catch (Throwable e) {
                android.util.Log.w(TAG, "web build failed", e);
                msg = "网页子传感器生成失败：" + e;
                out = null;
            }
            final String fm = msg;
            final File fo = out;
            final File fb = bvh;
            ui.post(() -> {
                webGenerating = false;
                if (isFinishing() || isDestroyed()) return;
                if (webResult != null) webResult.setText(fm);
                if (webShareBox != null) {
                    webShareBox.removeAllViews();
                    if (fo != null) webShareBox.addView(webShareButton(fo, "分享 / 导出动画 JSON", "application/json"));
                    if (fb != null) webShareBox.addView(webShareButton(fb, "分享 Blender BVH", "text/plain"));
                }
                refreshWebUi();
            });
        }, "web-sensor-solve").start();
    }

    private Button webShareButton(final File f, String label, final String mime) {
        Button share = button(label);
        share.setOnClickListener(v -> {
            try {
                Uri u = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", f);
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType(mime);
                i.putExtra(Intent.EXTRA_STREAM, u);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(Intent.createChooser(i, "导出 " + f.getName()));
            } catch (Throwable e) {
                toast("分享失败：" + e.getMessage());
            }
        });
        return share;
    }

    // ------------------------------------------------------------------ 单设备传感器动捕

    private void startSensor() {
        if (sensorRunning) return;
        final SensorCapture cap = new SensorCapture();
        if (!cap.available(this)) {
            sensorStatus.setText("这台设备没有旋转矢量传感器，无法做单设备动捕");
            return;
        }
        try {
            cap.start(this, (phase, frames, gyroFrames) -> ui.post(() -> {
                if (!sensorRunning) return;
                sensorStatus.setText(phase + "\n姿态帧 " + frames + " · 陀螺帧 " + gyroFrames);
            }));
        } catch (Throwable e) {
            sensorStatus.setText("传感器启动失败：" + e.getMessage());
            return;
        }
        sensorCapture = cap;
        sensorRunning = true;
        sensorBtn.setText("停止并生成 JSON");
        sensorStatus.setText("校准中：保持静止 2 秒…");
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    /** 离开页面 / 销毁时静默放弃这次采集。 */
    private void cancelSensor(String why) {
        if (!sensorRunning) return;
        sensorRunning = false;
        if (sensorCapture != null) {
            try {
                sensorCapture.stop();
            } catch (Throwable ignored) {
            }
            sensorCapture = null;
        }
        if (sensorBtn != null) sensorBtn.setText("开始校准 + 采集（单设备传感器）");
        if (sensorStatus != null) sensorStatus.setText(why);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private void stopSensorAndGenerate() {
        if (!sensorRunning || sensorCapture == null) return;
        sensorRunning = false;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        SensorCapture.Capture c = sensorCapture.stop();
        sensorCapture = null;
        sensorBtn.setText("开始校准 + 采集（单设备传感器）");
        if (c.rv.size() < 2) {
            sensorStatus.setText("没有采到姿态：校准期间保持静止，校准结束后再做动作。\n" + c.health.text());
            return;
        }
        final SensorMocap.Limb limb = sensorLimb;
        final CaptureMode mode = captureMode;
        final boolean reversed = sensorReverse != null && sensorReverse.isChecked();
        final boolean ultra = cbUltra != null && cbUltra.isChecked();
        sensorStatus.setText("解算中（" + c.rv.size() + " 帧 · " + mode.label + "）…");
        new Thread(() -> {
            String msg;
            File out = null;
            File bvh = null;
            try {
                TargetedMocap.Result r = TargetedMocap.build(mode, limb, reversed, c.q0,
                        c.rv, c.gyro, ultra ? 0.02 : TOL_DEG, 50);
                File dir = outDir();
                String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
                String name = TextUtils.isEmpty(animName.getText())
                        ? mode.animName : animName.getText().toString().trim();
                String base = mode.map == CaptureMode.Map.LIMB
                        ? "mocap_sensor_" + limb.bone + "_" + stamp
                        : "mocap_" + mode.key + "_" + stamp;
                out = new File(dir, base + ".animation.json");

                AnimationWriter.Settings st = new AnimationWriter.Settings();
                st.loop = loop.isChecked();
                st.holdLastFrame = cbHold == null || cbHold.isChecked();
                st.overridePreviousAnimation = cbOverride == null || cbOverride.isChecked();
                st.smooth = cbSmooth == null || cbSmooth.isChecked();
                st.decimals = ultra ? 3 : 2;
                st.rotations = r.curves;
                st.positions = r.positions;
                st.scales = r.scales;
                AnimationWriter.write(out.getAbsolutePath(), name, st, r.durationSec);
                if (cbBvh != null && cbBvh.isChecked()) {
                    bvh = new File(dir, base + ".bvh");
                    BvhWriter.write(bvh, r.curves, r.positions, r.durationSec);
                }

                AnimCheck.Result chk = AnimCheck.check(out.getAbsolutePath(), name);
                int kf = 0;
                for (List<KeyframeDecimator.Sample> l : r.curves.values()) kf += l.size();
                if (r.positions != null) for (List<KeyframeDecimator.Sample> l : r.positions.values()) kf += l.size();
                if (r.scales != null) for (List<KeyframeDecimator.Sample> l : r.scales.values()) kf += l.size();
                msg = "完成（" + mode.title() + " · " + r.bone
                        + (reversed ? " · 倒装" : "") + "）\n"
                        + "关键帧 " + kf + " · 时长 " + String.format(Locale.US, "%.2f", r.durationSec)
                        + " 秒 · " + String.format(Locale.US, "%.0f", r.hz) + "Hz 重采样\n"
                        + "最大角速度 " + Math.round(r.maxRateDegPerSec) + "°/s · 断档 " + r.gaps + " 次\n"
                        + c.health.text() + "\n"
                        + "标定样本 " + c.calibSamples + "\n"
                        + (bvh == null ? "" : "Blender BVH：" + bvh.getAbsolutePath() + "\n")
                        + chk.message + "\n" + out.getAbsolutePath();
                if (!chk.ok) {
                    msg = "⚠ 生成成功但规范自检未通过：\n" + chk.message + "\n" + out.getAbsolutePath();
                }
            } catch (Throwable e) {
                msg = "传感器解算失败：" + e;
                out = null;
            }
            final String fm = msg;
            final File fo = out;
            final File fbvh = bvh;
            ui.post(() -> {
                sensorStatus.setText(fm);
                if (fo != null) {
                    showShare(fo);
                }
                if (fbvh != null) {
                    showBvhShare(fbvh);
                }
            });
        }, "sensor-solve").start();
    }

    // ------------------------------------------------------------------ 实时采集

    private void requestCamera() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            com.mineways.plugin.PluginHooks.requestPermission(this,
                    new String[]{Manifest.permission.CAMERA}, REQ_CAM);
            return;
        }
        showCapture();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        super.onRequestPermissionsResult(code, p, r);
        if (code == REQ_CAM) {
            if (r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) {
                showCapture();
            } else {
                toast("没有相机权限，无法实时采集");
            }
        }
    }

    private void showCapture() {
        // 模型不随 APK 分发：首次进入先下载到 filesDir/assets/mocap-models/。
        com.mineways.assets.NativePacks.ensure(this, "mocap-models",
                "pose_landmarker_heavy.task", "动捕模型", this::showCaptureNow);
    }

    private void showCaptureNow() {
        LinearLayout box = column();
        box.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        box.addView(title("实时采集"));
        box.addView(note("对准全身，人占画面高 60% 以上。先看骨架与实时读数，再开始录制。"));

        // 采集选项一行：前后摄 / 分辨率 / 模型档位（改完重启相机生效）
        LinearLayout camRow = new LinearLayout(this);
        camRow.setOrientation(LinearLayout.HORIZONTAL);
        Button camBtn = button(cameraFront ? "镜头：前摄" : "镜头：后摄");
        camBtn.setOnClickListener(v -> {
            cameraFront = !cameraFront;
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(K_CAM, cameraFront).apply();
            restartCapture();
        });
        Button resBtn = button("分辨率：" + resW + "×" + resH);
        resBtn.setOnClickListener(v -> {
            if (resW == 640) { resW = 960; resH = 720; }
            else if (resW == 960) { resW = 1280; resH = 720; }
            else { resW = 640; resH = 480; }
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putString(K_RES, resW + "x" + resH).apply();
            restartCapture();
        });
        Button modelBtn = button("模型：" + (modelPref.isEmpty() ? "自动" : modelPref));
        modelBtn.setOnClickListener(v -> {
            if (modelPref.isEmpty()) modelPref = "heavy";
            else if ("heavy".equals(modelPref)) modelPref = "full";
            else if ("full".equals(modelPref)) modelPref = "lite";
            else modelPref = "";
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(K_MODEL, modelPref).apply();
            restartCapture();
        });
        camRow.addView(camBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        camRow.addView(resBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        camRow.addView(modelBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(camRow);

        cbCountdown = check("倒计时 3 秒后开始录制", pref(K_COUNTDOWN, true));
        cbCountdown.setOnCheckedChangeListener((b, on) -> savePref(K_COUNTDOWN, on));
        box.addView(cbCountdown);

        FrameLayout stage = new FrameLayout(this);
        preview = new PreviewView(this);
        // FIT_CENTER：完整画面进框（默认 FILL_CENTER 会裁掉两边，"录制区域少"就是它）
        preview.setScaleType(PreviewView.ScaleType.FIT_CENTER);
        stage.addView(preview, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        // 取景区吃满剩余空间（weight=1），不再是写死的高度
        box.addView(stage, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        status = note("相机启动中…");
        box.addView(status);
        liveStatus = note("");
        box.addView(liveStatus);

        bridge = new PoseCaptureBridge();
        bridge.setFrontCamera(cameraFront);
        bridge.setTargetResolution(resW, resH);
        bridge.setModelPreference(modelPref);
        bridge.setMaxDurationMs(MAX_RECORD_MS);
        bridge.setHandsEnabled(cbFingers == null || cbFingers.isChecked());
        try {
            bridge.start(this, this, preview);
            View overlay = bridge.overlayView();
            if (overlay != null) {
                stage.addView(overlay, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            }
            // 相机已经起来；模型在后台加载，状态由 tickStats 常驻刷新（帧计数就是诊断）
            final int gen = ++tickGen;
            tickStats(gen);
        } catch (Throwable e) {
            // 完整堆栈给到屏幕上：模型/相机失败必须能定位（不再只说一句"失败"）
            status.setText("相机/模型启动失败：\n" + android.util.Log.getStackTraceString(e));
            Button back0 = button("返回");
            back0.setOnClickListener(v -> {
                stopBridge();
                recreate();
            });
            box.addView(back0);
            setContentView(box);
            return;
        }

        recordBtn = button("开始录制");
        recordBtn.setOnClickListener(v -> {
            if (!bridge.isRecording()) {
                if (cbCountdown != null && cbCountdown.isChecked()) startCountdown();
                else startRecNow();
            } else {
                recordBtn.setEnabled(false);
                recordBtn.setText("生成中…");
                List<Pose33> frames = bridge.stopRecording();
                generate(frames, "实时采集", bridge.imgWidth(), bridge.imgHeight());
            }
        });
        box.addView(recordBtn);

        pauseBtn = button("暂停录制");
        pauseBtn.setVisibility(View.GONE);
        pauseBtn.setOnClickListener(v -> {
            if (bridge == null) return;
            if (bridge.isPaused()) {
                bridge.resumeRecording();
                pauseBtn.setText("暂停录制");
                pausedUi = false;
            } else {
                bridge.pauseRecording();
                pauseBtn.setText("继续录制");
                pausedUi = true;
            }
        });
        box.addView(pauseBtn);

        playbackBtn = button("回放本段（重录前检查）");
        playbackBtn.setOnClickListener(v -> {
            if (bridge == null) return;
            List<Pose33> f = bridge.previewFrames();
            if (f.isEmpty()) {
                toast("还没有录到帧");
                return;
            }
            showPlaybackDialog(f, bridge.imgWidth(), bridge.imgHeight());
        });
        box.addView(playbackBtn);

        Button back = button("返回");
        back.setOnClickListener(v -> {
            stopBridge();
            recreate();
        });
        box.addView(back);

        // 不再用 ScrollView：取景区要靠 weight 吃满屏，外面再套一层滚动会把它压回去
        setContentView(box);
    }

    private void restartCapture() {
        stopBridge();
        showCaptureNow();
    }

    private void startRecNow() {
        if (bridge == null || recordBtn == null) return;
        bridge.startRecording();
        pausedUi = false;
        autoGenDone = false;
        recordBtn.setEnabled(true);
        recordBtn.setText("停止并生成动画");
        if (pauseBtn != null) {
            pauseBtn.setVisibility(View.VISIBLE);
            pauseBtn.setText("暂停录制");
        }
    }

    private void startCountdown() {
        if (recordBtn == null) return;
        final int[] left = {countdownSec};
        recordBtn.setEnabled(false);
        recordBtn.setText("倒计时 " + left[0] + " 秒…");
        final Runnable step = new Runnable() {
            @Override
            public void run() {
                if (bridge == null || recordBtn == null) return;
                left[0]--;
                if (left[0] > 0) {
                    recordBtn.setText("倒计时 " + left[0] + " 秒…");
                    ui.postDelayed(this, 1000);
                } else {
                    startRecNow();
                }
            }
        };
        ui.postDelayed(step, 1000);
    }

    /** 重录前回放：把刚录到的 Pose33 帧序列按时间戳播放，可暂停/关闭。 */
    private void showPlaybackDialog(List<Pose33> frames, int w, int h) {
        if (frames == null || frames.isEmpty()) return;
        final PosePlaybackView pv = new PosePlaybackView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(pv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(340)));
        final TextView info = note("");
        col.addView(info);
        final AlertDialog[] holder = new AlertDialog[1];
        final boolean[] playing = {true};
        final int[] idx = {0};
        final Runnable tick = new Runnable() {
            @Override
            public void run() {
                if (!playing[0] || holder[0] == null || !holder[0].isShowing()) return;
                if (idx[0] >= frames.size()) idx[0] = 0;
                Pose33 p = frames.get(idx[0]);
                pv.setFrame(p, w, h);
                info.setText(String.format(Locale.US, "回放 %.2f 秒 · 第 %d/%d 帧",
                        p.tMs / 1000.0, idx[0] + 1, frames.size()));
                idx[0]++;
                ui.postDelayed(this, 33);
            }
        };
        Button pp = button("播放 / 暂停");
        pp.setOnClickListener(v -> {
            playing[0] = !playing[0];
            if (playing[0]) ui.post(tick);
        });
        col.addView(pp);
        holder[0] = new AlertDialog.Builder(this)
                .setTitle("本段回放")
                .setView(col)
                .setPositiveButton("关闭", (d, which) -> playing[0] = false)
                .setOnDismissListener(d -> playing[0] = false)
                .create();
        holder[0].show();
        ui.post(tick);
    }

    /**
     * 常驻状态：相机帧 / 检测帧 / 模型状态 / 已录帧 / 实时角度与可见度。
     */
    private void tickStats(final int gen) {
        if (gen != tickGen || bridge == null) {
            return;
        }
        StringBuilder s = new StringBuilder();
        s.append("相机帧：").append(bridge.inFrames())
                .append(" · 送入检测：").append(bridge.detectedFrames())
                .append(" · 模型回调：").append(bridge.resultFrames());
        if (bridge.handsEnabled()) {
            s.append("\n手部：回调 ").append(bridge.handResultFrames())
                    .append(" · 检出 ").append(bridge.handsDetected()).append(" 手次");
            if (bridge.handModelError() != null) {
                s.append("\n手部模型失败（手指细分不可用）：\n").append(bridge.handModelError());
            }
        }
        if (bridge.modelReady()) {
            s.append(" · 模型：").append(bridge.modelAsset());
        } else if (bridge.modelError() != null) {
            s.append("\n模型加载失败：\n").append(bridge.modelError());
        } else {
            s.append(" · 模型加载中…（heavy 29MB，一般 2~6 秒）");
        }
        if (bridge.frameError() != null) {
            s.append("\n帧转换错误：\n").append(bridge.frameError());
        }
        if (bridge.poseError() != null) {
            s.append("\n推理错误：\n").append(bridge.poseError());
        }
        if (bridge.isRecording()) {
            long ms = bridge.recordedMs();
            s.append("\n已录：").append(bridge.frameCount()).append(" 帧（约 ")
                    .append(String.format(Locale.US, "%.1f", ms / 1000.0)).append(" 秒 / 上限 ")
                    .append(MAX_RECORD_MS / 1000).append(" 秒）");
            if (bridge.isPaused()) s.append(" · 已暂停");
            else if (ms > MAX_RECORD_MS - 10000) s.append(" · 即将到达时长上限");
        } else if (bridge.maxReached()) {
            s.append("\n已达录制时长上限（").append(MAX_RECORD_MS / 1000).append(" 秒），自动停止并生成");
        }
        status.setText(s.toString());
        if (liveStatus != null) liveStatus.setText(bridge.liveText());
        if (playbackBtn != null) playbackBtn.setEnabled(bridge.frameCount() > 0 || bridge.isRecording());
        // 到达时长上限：自动走生成（只触发一次）
        if (bridge.maxReached() && !autoGenDone && !bridge.isRecording()) {
            autoGenDone = true;
            if (recordBtn != null) {
                recordBtn.setEnabled(false);
                recordBtn.setText("生成中…");
            }
            List<Pose33> frames = bridge.stopRecording();
            generate(frames, "实时采集（时长上限）", bridge.imgWidth(), bridge.imgHeight());
            return;
        }
        ui.postDelayed(() -> tickStats(gen), 300);
    }

    private void stopBridge() {
        if (bridge != null) {
            try {
                bridge.stop();
            } catch (Throwable ignored) {
            }
            bridge = null;
        }
    }

    /** 离开页面时若相机/MediaPipe 还在跑，回来要自动重新拉起采集界面。 */
    private boolean resumeCapture = false;

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorRunning) {
            cancelSensor("已停止传感器采集（离开页面）");
        }
        // 网页子传感器服务在切后台时保持（子设备连接/采集不断），只在离开页面销毁时关闭；
        // 刷新定时器停掉，回前台 onResume 再恢复。
        ui.removeCallbacks(webTick);
        // 切后台/锁屏/被别的页面盖住时必须停掉相机与 MediaPipe：
        // 以前只在 onDestroy 停，按 Home 或切走时桥还活着，相机帧 + 模型推理一直在后台跑，
        // 整机发烫变卡，回主界面后点本地功能也慢得像打不开。
        if (bridge != null) {
            stopBridge();
            resumeCapture = !isFinishing();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (resumeCapture && !isFinishing()) {
            resumeCapture = false;
            if (bridge == null) {
                showCaptureNow();
            }
        }
        if (webServer != null && !isFinishing()) {
            refreshWebUi();
        }
    }

    @Override
    protected void onDestroy() {
        playing = false;
        ui.removeCallbacks(playTick);
        if (sensorRunning) {
            cancelSensor("已停止传感器采集（页面关闭）");
        }
        if (webServer != null) {
            stopWebServer();
        }
        stopBridge();
        super.onDestroy();
    }

    // ------------------------------------------------------------------ 从 CSV

    private void pickCsv() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try {
            startActivityForResult(i, REQ_CSV);
        } catch (Throwable e) {
            toast("没有可用的文件选择器");
        }
    }

    private void pickVideo() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("video/*");
        try {
            startActivityForResult(i, REQ_VIDEO);
        } catch (Throwable e) {
            toast("没有可用的文件选择器");
        }
    }

    private void pickRig() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try {
            startActivityForResult(i, REQ_RIG);
        } catch (Throwable e) {
            toast("没有可用的文件选择器");
        }
    }

    private void pickAdd() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try {
            startActivityForResult(i, REQ_ADD);
        } catch (Throwable e) {
            toast("没有可用的文件选择器");
        }
    }

    private void pickBbmodel() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try {
            startActivityForResult(i, REQ_BBMODEL);
        } catch (Throwable e) {
            toast("没有可用的文件选择器");
        }
    }

    private String readTextUri(Uri uri) throws Exception {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            return bo.toString("UTF-8");
        }
    }

    private File copyUriTo(Uri uri, String name) throws Exception {
        File cache = new File(getCacheDir(), name);
        try (InputStream in = getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(cache)) {
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
        return cache;
    }

    /** 选一份已经生成好的 .animation.json：编辑或只读预览。 */
    private void pickJson(boolean previewOnly) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try {
            startActivityForResult(i, previewOnly ? REQ_PREVIEW : REQ_JSON);
        } catch (Throwable e) {
            toast("没有可用的文件选择器");
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            if (req == REQ_VIDEO) {
                final File cache = copyUriTo(uri, "mocap_in_video.mp4");
                status.setText("视频导入中：逐帧抽帧 + 姿态识别…");
                new Thread(() -> {
                    try {
                        VideoPoseImporter.Result r = VideoPoseImporter.importVideo(
                                this, cache, 15, (f, t) -> ui.post(() ->
                                        status.setText("视频导入 " + f + "/" + t + " 帧…")));
                        ui.post(() -> {
                            status.setText("视频导入完成：" + r.poseHits + "/" + r.totalFrames
                                    + " 帧检测到姿态 · " + r.note);
                            generate(r.frames, "视频导入", r.imgW, r.imgH);
                        });
                    } catch (Throwable e) {
                        ui.post(() -> status.setText("视频导入失败：" + e));
                    }
                }, "mocap-video").start();
                return;
            }
            if (req == REQ_RIG) {
                RigConfig rc = RigConfig.fromJson(readTextUri(uri));
                customRig = rc;
                if (rigInfo != null) {
                    rigInfo.setText("自定义骨架：" + rc.rigName + " · " + rc.bones.size() + " 骨");
                }
                toast("已载入自定义骨架：" + rc.rigName);
                return;
            }
            if (req == REQ_ADD) {
                if (editClip == null) {
                    toast("先打开要叠加的动画");
                    return;
                }
                AnimJson.Clip add = AnimJson.read(copyUriTo(uri, "mocap_add.json").getAbsolutePath());
                double w = 1.0;
                if (addWeightField != null) {
                    try {
                        w = Double.parseDouble(addWeightField.getText().toString().trim());
                    } catch (Throwable ignored) {
                    }
                }
                pushUndo();
                editClip = AdditiveComposer.composeClips(editClip, add, w);
                showEditor("已叠加：" + add.name + " × " + w, true);
                return;
            }
            if (req == REQ_BBMODEL) {
                if (editClip == null) {
                    toast("先打开要应用的动画");
                    return;
                }
                String model = readTextUri(uri);
                String outJson = BbmodelExporter.applyToModel(model, editClip, editClip.name);
                String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
                String base = editClip.name == null || editClip.name.trim().isEmpty()
                        ? "mocap" : editClip.name.trim().replaceAll("[^A-Za-z0-9._-]", "_");
                File out = new File(outDir(), "mocap_" + base + "_applied_" + stamp + ".bbmodel");
                try (FileOutputStream fo = new FileOutputStream(out)) {
                    fo.write(outJson.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                }
                if (editInfo != null) editInfo.setText(describe(editClip) + "\n已应用到本地模型 →\n" + out.getAbsolutePath());
                if (editInfo != null && editInfo.getParent() instanceof ViewGroup) {
                    shareAny((ViewGroup) editInfo.getParent(), out, "application/octet-stream");
                }
                toast("已应用到本地模型（另存为 _applied.bbmodel）");
                return;
            }
            boolean json = req == REQ_JSON || req == REQ_PREVIEW;
            if (req != REQ_CSV && req != REQ_JSON && req != REQ_PREVIEW) return;
            File cache = new File(getCacheDir(), json ? "mocap_edit_in.json" : "mocap_in.csv");
            try (InputStream in = getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(cache)) {
                byte[] buf = new byte[64 * 1024];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
            }
            if (json) {
                editClip = AnimJson.read(cache.getAbsolutePath());
                undoStack.clear();
                showEditor(null, req == REQ_JSON);
                return;
            }
            MocapIO.Clip clip = MocapIO.readCsv(cache.getAbsolutePath());
            status.setText("读到 CSV：" + clip.frames.size() + " 帧 " + clip.imgW + "x" + clip.imgH);
            generate(clip.frames, "CSV", clip.imgW, clip.imgH);
        } catch (Throwable e) {
            status.setText((req == REQ_JSON || req == REQ_PREVIEW ? "JSON 读取失败：" : "读取失败：") + e);
            if (req == REQ_JSON || req == REQ_PREVIEW) {
                toast("不是 Blockbench/基岩动画文件：" + e.getMessage());
                recreate();
            }
        }
    }

    // ------------------------------------------------------------------ 编辑已录动画

    /** 编辑/预览页：可视化拖骨骼（编辑）、区间裁剪、变速、静音、导出。 */
    private void showEditor(String flash, boolean editable) {
        if (editClip == null) {
            recreate();
            return;
        }
        LinearLayout box = column();
        box.addView(title(editable ? "编辑动画" : "预览动画"));
        editInfo = note(describe(editClip));
        box.addView(editInfo);
        TextView tip = note(flash != null ? flash : editable
                ? "拖动预览里的骨头可直接改这一帧的姿态（自动在当前时间打关键帧）；"
                + "拖时间轴换帧。改完点最下面的「导出 JSON」，不会改原文件。"
                : "只读预览：拖时间轴看每一帧、可播放；不会改动文件。");
        tip.setTextColor(0xFFFFC24B);
        box.addView(tip);

        if (editable) {
            LinearLayout ur = new LinearLayout(this);
            ur.setOrientation(LinearLayout.HORIZONTAL);
            Button undoBtn = button("撤销");
            Button redoBtn = button("重做");
            undoBtn.setEnabled(undoStack.canUndo());
            redoBtn.setEnabled(undoStack.canRedo());
            undoBtn.setOnClickListener(v -> doUndo());
            redoBtn.setOnClickListener(v -> doRedo());
            ur.addView(undoBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            ur.addView(redoBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            box.addView(ur);
        }

        final EditText start = editable ? numField("起（秒）", "0") : null;
        final EditText end = editable
                ? numField("止（秒）", String.format(Locale.US, "%.2f", editClip.length)) : null;
        if (editable) {
            box.addView(start);
            box.addView(end);
        }

        // ---- 可视化：实时姿势预览 + 可拖时间轴（选区就是「保留/删除」的输入）
        playing = false;
        ui.removeCallbacks(playTick);
        previewView = new AnimPreviewView(this);
        previewView.setSnapshot(AnimPose.at(editClip, 0));
        box.addView(previewView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(260)));
        if (editable) {
            previewView.setBoneDragListener((bone, dx, dy) -> {
                if (editClip == null) return;
                playing = false;
                ui.removeCallbacks(playTick);
                pushUndo();
                if (AnimJson.drag(editClip, bone, playT, dx, dy) != null) {
                    previewView.setSnapshot(AnimPose.at(editClip, playT));
                    if (timelineView != null) timelineView.setPlayhead(playT);
                    if (editInfo != null) editInfo.setText(describe(editClip));
                }
            });
        }
        timelineView = new TimelineView(this);
        timelineView.setData(editClip.length, keyTimes(editClip));
        timelineView.setListener(new TimelineView.Listener() {
            @Override
            public void onScrub(double t) {
                playT = t;
                if (previewView != null && editClip != null) {
                    previewView.setSnapshot(AnimPose.at(editClip, t));
                }
            }

            @Override
            public void onRange(double a, double b) {
                if (start == null || end == null) return;
                start.setText(String.format(Locale.US, "%.2f", a));
                end.setText(String.format(Locale.US, "%.2f", b));
            }
        });
        box.addView(timelineView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(74)));
        Button play = button("播放 / 暂停（拖动时间轴可逐帧看姿势）");
        box.addView(play);
        play.setOnClickListener(v -> {
            if (playing) {
                playing = false;
                ui.removeCallbacks(playTick);
                return;
            }
            playing = true;
            playT = 0;
            ui.post(playTick);
        });

        if (!editable) {
            Button back = button("返回");
            back.setOnClickListener(v -> recreate());
            box.addView(back);
            ScrollView sc = new ScrollView(this);
            sc.addView(box);
            setContentView(sc);
            com.mineways.ui.MwSecondaryPageShell.install(this,
                    com.mineways.ui.MwSecondaryPageShell.Kind.DETAIL,
                    "预览动画", "查看动作时间轴和骨骼姿态");
            return;
        }

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button keep = button("保留区间");
        Button cut = button("删除区间");
        row.addView(keep, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(cut, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(row);
        keep.setOnClickListener(v -> applyRange(true, start, end));
        cut.setOnClickListener(v -> applyRange(false, start, end));

        EditText factor = numField("变速倍率（>1 变慢）", "1.0");
        box.addView(factor);
        Button doScale = button("整体变速");
        box.addView(doScale);
        doScale.setOnClickListener(v -> {
            try {
                double f = Double.parseDouble(factor.getText().toString().trim());
                pushUndo();
                AnimJson.scale(editClip, f);
                showEditor(String.format(Locale.US, "已变速 ×%.2f → %.2f 秒", f, editClip.length), true);
            } catch (Throwable e) {
                showEditor("变速失败：" + e.getMessage(), true);
            }
        });

        // ---- TrimEditor：按「保留区间」精确裁剪（纯删键+平移，不重采样）
        box.addView(note("精确裁剪（TrimEditor）：保留区间，例 0-1.2, 2.0-3.5"));
        final EditText trimSpec = textField("保留区间（如 0-1.2,2-3）", "0-" + String.format(Locale.US, "%.2f", editClip.length));
        box.addView(trimSpec);
        Button doTrim = button("按保留区间裁剪（TrimEditor）");
        box.addView(doTrim);
        doTrim.setOnClickListener(v -> {
            try {
                double[][] rs = TrimEditor.parseRanges(trimSpec.getText().toString().trim(), editClip.length);
                if (rs.length == 0) throw new IllegalArgumentException("区间为空");
                pushUndo();
                TrimEditor.Plan plan = TrimEditor.trimClip(editClip, rs);
                showEditor(String.format(Locale.US, "已裁剪：保留 %d 键 / 丢弃 %d 键 → %.2f 秒",
                        plan.kept, plan.dropped, editClip.length), true);
            } catch (Throwable e) {
                showEditor("裁剪失败：" + e.getMessage(), true);
            }
        });

        // ---- 关键帧列表：按骨骼增 / 改 / 删关键帧
        box.addView(note("关键帧列表：按骨骼增 / 改 / 删关键帧（时间单位秒）"));
        String firstBone = "";
        if (!editClip.bones.isEmpty()) firstBone = editClip.bones.keySet().iterator().next();
        else if (!editClip.positions.isEmpty()) firstBone = editClip.positions.keySet().iterator().next();
        final EditText keyBone = textField("骨骼名（如 head）", firstBone);
        final EditText keyT = numField("时间（秒）", String.format(Locale.US, "%.2f", playT));
        final EditText keyX = numField("X 角", "0");
        final EditText keyY = numField("Y 角", "0");
        final EditText keyZ = numField("Z 角", "0");
        box.addView(keyBone);
        box.addView(keyT);
        LinearLayout xyz = new LinearLayout(this);
        xyz.setOrientation(LinearLayout.HORIZONTAL);
        xyz.addView(keyX, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        xyz.addView(keyY, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        xyz.addView(keyZ, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(xyz);
        LinearLayout kfRow = new LinearLayout(this);
        kfRow.setOrientation(LinearLayout.HORIZONTAL);
        Button kfJump = button("跳到该帧");
        Button kfSet = button("写入 / 修改关键帧");
        Button kfDel = button("删除关键帧");
        kfRow.addView(kfJump, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        kfRow.addView(kfSet, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        kfRow.addView(kfDel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(kfRow);
        TextView kfInfo = note(keyframeSummary(keyBone.getText().toString().trim()));
        box.addView(kfInfo);
        kfJump.setOnClickListener(v -> {
            try {
                double t = Double.parseDouble(keyT.getText().toString().trim());
                playT = Math.max(0, Math.min(editClip.length, t));
                if (previewView != null) previewView.setSnapshot(AnimPose.at(editClip, playT));
                if (timelineView != null) timelineView.setPlayhead(playT);
                double[] cur = AnimJson.valueAt(AnimJson.keyList(editClip, keyBone.getText().toString().trim()), playT);
                if (cur != null) {
                    keyX.setText(String.format(Locale.US, "%.2f", cur[0]));
                    keyY.setText(String.format(Locale.US, "%.2f", cur[1]));
                    keyZ.setText(String.format(Locale.US, "%.2f", cur[2]));
                }
            } catch (Throwable e) {
                toast("时间格式不对");
            }
        });
        kfSet.setOnClickListener(v -> {
            try {
                String bone = keyBone.getText().toString().trim();
                if (bone.isEmpty()) throw new IllegalArgumentException("先填骨骼名");
                double t = Double.parseDouble(keyT.getText().toString().trim());
                double[] e = {Double.parseDouble(keyX.getText().toString().trim()),
                        Double.parseDouble(keyY.getText().toString().trim()),
                        Double.parseDouble(keyZ.getText().toString().trim())};
                pushUndo();
                AnimJson.setKey(editClip, bone, t, e);
                showEditor(String.format(Locale.US, "已写入 %s @ %.2fs", bone, t), true);
            } catch (Throwable e) {
                showEditor("写关键帧失败：" + e.getMessage(), true);
            }
        });
        kfDel.setOnClickListener(v -> {
            try {
                String bone = keyBone.getText().toString().trim();
                double t = Double.parseDouble(keyT.getText().toString().trim());
                pushUndo();
                boolean ok = AnimJson.deleteKey(editClip, bone, t, 0.03);
                showEditor(ok ? "已删除关键帧" : "没找到该时间附近的关键帧", true);
            } catch (Throwable e) {
                showEditor("删关键帧失败：" + e.getMessage(), true);
            }
        });

        // ---- 复制 / 粘贴 / 左右镜像
        box.addView(note("复制 / 粘贴 / 镜像：复制一根骨，在当前播放头粘贴；镜像整段左右互换"));
        LinearLayout cpm = new LinearLayout(this);
        cpm.setOrientation(LinearLayout.HORIZONTAL);
        Button doCopy = button("复制当前骨骼");
        Button doPaste = button("粘贴到当前时间");
        Button doMirror = button("左右镜像");
        cpm.addView(doCopy, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        cpm.addView(doPaste, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        cpm.addView(doMirror, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(cpm);
        doCopy.setOnClickListener(v -> {
            String bone = keyBone.getText().toString().trim();
            List<KeyframeDecimator.Sample> src = AnimJson.copyBone(editClip, bone);
            if (src == null || src.isEmpty()) {
                toast("这根骨没有旋转关键帧");
                return;
            }
            copiedBone = src;
            copiedBoneName = bone;
            toast("已复制 " + bone + "（" + src.size() + " 键）");
        });
        doPaste.setOnClickListener(v -> {
            if (copiedBone == null) {
                toast("先复制一根骨");
                return;
            }
            String bone = keyBone.getText().toString().trim();
            if (bone.isEmpty()) bone = copiedBoneName;
            pushUndo();
            int n = AnimJson.pasteBone(editClip, bone, copiedBone, playT, false);
            showEditor("已粘贴 " + n + " 键到 " + bone + "（起点 " + String.format(Locale.US, "%.2f", playT) + "s）", true);
        });
        doMirror.setOnClickListener(v -> {
            pushUndo();
            editClip = AnimJson.mirror(editClip);
            showEditor("已左右镜像", true);
        });

        // ---- 多动画叠加
        box.addView(note("多动画叠加：选另一份 .animation.json 按权重加到当前动画上"));
        addWeightField = numField("叠加权重", "1.0");
        box.addView(addWeightField);
        Button doAdd = button("叠加另一个动画…");
        box.addView(doAdd);
        doAdd.setOnClickListener(v -> pickAdd());

        // ---- 循环端点对齐 / 根位移编辑
        box.addView(note("循环与根位移：首尾对齐 / 根位移清零 / 缩放 / 平移"));
        LinearLayout loopRow = new LinearLayout(this);
        loopRow.setOrientation(LinearLayout.HORIZONTAL);
        Button doLoop = button("循环端点对齐");
        Button doRootClear = button("根位移清零");
        loopRow.addView(doLoop, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        loopRow.addView(doRootClear, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(loopRow);
        doLoop.setOnClickListener(v -> {
            pushUndo();
            int n = AnimJson.loopAlign(editClip);
            showEditor("已做循环端点对齐：" + n + " 条通道在末尾补了首帧值", true);
        });
        doRootClear.setOnClickListener(v -> {
            pushUndo();
            boolean ok = AnimJson.clearRoot(editClip);
            showEditor(ok ? "已清零 body 根位移（删除 position 通道）" : "当前没有 body 根位移", true);
        });
        LinearLayout rootRow = new LinearLayout(this);
        rootRow.setOrientation(LinearLayout.HORIZONTAL);
        Button doRootScale = button("根位移 ×倍率");
        Button doRootOff = button("根位移上移 1px");
        rootRow.addView(doRootScale, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        rootRow.addView(doRootOff, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(rootRow);
        doRootScale.setOnClickListener(v -> {
            try {
                double f = Double.parseDouble(factor.getText().toString().trim());
                pushUndo();
                AnimJson.scaleRoot(editClip, f);
                showEditor("根位移已缩放 ×" + f, true);
            } catch (Throwable e) {
                showEditor("根位移缩放失败：" + e.getMessage(), true);
            }
        });
        doRootOff.setOnClickListener(v -> {
            pushUndo();
            AnimJson.offsetRoot(editClip, 0, 1, 0);
            showEditor("根位移已上移 1px", true);
        });

        box.addView(note("骨骼（取消勾选 = 导出时删掉这根骨的所有通道）："));
        final Map<String, CheckBox> boxes = new LinkedHashMap<String, CheckBox>();
        java.util.Set<String> boneNames = new java.util.LinkedHashSet<String>();
        boneNames.addAll(editClip.bones.keySet());
        boneNames.addAll(editClip.positions.keySet());
        boneNames.addAll(editClip.scales.keySet());
        boneNames.addAll(editClip.opaque.keySet());
        for (String bone : boneNames) {
            CheckBox cb = new CheckBox(this);
            int n = 0;
            if (editClip.bones.get(bone) != null) n += editClip.bones.get(bone).size();
            if (editClip.positions.get(bone) != null) n += editClip.positions.get(bone).size();
            if (editClip.scales.get(bone) != null) n += editClip.scales.get(bone).size();
            boolean opaque = editClip.opaque.get(bone) != null;
            cb.setText(bone + "（" + (opaque ? "原样保留的表达式通道" : n + " 键") + "）");
            cb.setChecked(true);
            cb.setTextColor(Color.WHITE);
            boxes.put(bone, cb);
            box.addView(cb);
        }

        Button export = button("导出编辑后的 JSON");
        box.addView(export);
        export.setOnClickListener(v -> exportEdited(boxes));

        // ---- 其它导出：.bbmodel / 应用到本地模型 / GIF / MP4 / BVH 预览
        box.addView(note("更多导出：.bbmodel 内嵌动画 / 应用到本地模型 / GIF / MP4 / BVH 预览"));
        Button doBb = button("导出 .bbmodel（内嵌当前动画）");
        box.addView(doBb);
        doBb.setOnClickListener(v -> exportBbmodel());
        Button doApply = button("应用到本地模型 .bbmodel…");
        box.addView(doApply);
        doApply.setOnClickListener(v -> pickBbmodel());
        LinearLayout prevRow = new LinearLayout(this);
        prevRow.setOrientation(LinearLayout.HORIZONTAL);
        Button doGif = button("导出 GIF 预览");
        Button doMp4 = button("导出 MP4 预览");
        prevRow.addView(doGif, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        prevRow.addView(doMp4, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(prevRow);
        doGif.setOnClickListener(v -> exportPreview(false));
        doMp4.setOnClickListener(v -> exportPreview(true));
        Button doBvhPrev = button("BVH 预览（当前动画 → BVH → 预览）");
        box.addView(doBvhPrev);
        doBvhPrev.setOnClickListener(v -> previewBvh());
        Button reload = button("放弃修改，重新载入原文件");
        box.addView(reload);
        reload.setOnClickListener(v -> {
            try {
                editClip = AnimJson.read(cacheJson());
                showEditor("已重新载入原文件", true);
            } catch (Throwable e) {
                showEditor("重新载入失败：" + e, true);
            }
        });
        Button back = button("返回");
        back.setOnClickListener(v -> recreate());
        box.addView(back);

        ScrollView sc = new ScrollView(this);
        sc.addView(box);
        setContentView(sc);
        com.mineways.ui.MwSecondaryPageShell.install(this,
                com.mineways.ui.MwSecondaryPageShell.Kind.DETAIL,
                "编辑动画", "调整时间轴、姿态和导出设置");
    }

    private String cacheJson() {
        return new File(getCacheDir(), "mocap_edit_in.json").getAbsolutePath();
    }

    // ------------------------------------------------------------------ 编辑器增强辅助

    private void pushUndo() {
        if (editClip != null) undoStack.push(AnimJson.toJson(editClip));
    }

    private void doUndo() {
        if (editClip == null) return;
        String prev = undoStack.undo(AnimJson.toJson(editClip));
        if (prev == null) {
            toast("没有可撤销的操作");
            return;
        }
        try {
            editClip = AnimJson.readJson(prev);
            showEditor("已撤销", true);
        } catch (Throwable e) {
            toast("撤销失败：" + e.getMessage());
        }
    }

    private void doRedo() {
        if (editClip == null) return;
        String next = undoStack.redo(AnimJson.toJson(editClip));
        if (next == null) {
            toast("没有可重做的操作");
            return;
        }
        try {
            editClip = AnimJson.readJson(next);
            showEditor("已重做", true);
        } catch (Throwable e) {
            toast("重做失败：" + e.getMessage());
        }
    }

    private String keyframeSummary(String bone) {
        List<KeyframeDecimator.Sample> l = AnimJson.keyList(editClip, bone);
        if (l.isEmpty()) return "关键帧：" + bone + " 没有旋转关键帧";
        StringBuilder b = new StringBuilder("关键帧：" + bone + " 共 " + l.size() + " 键（前 10 个）\n");
        for (int i = 0; i < Math.min(10, l.size()); i++) {
            KeyframeDecimator.Sample k = l.get(i);
            b.append(String.format(Locale.US, "  %.2fs  [%.1f, %.1f, %.1f]\n",
                    k.t, k.e[0], k.e[1], k.e[2]));
        }
        return b.toString().trim();
    }

    private EditText textField(String hint, String value) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_TEXT);
        return e;
    }

    private double parseHeightScale() {
        if (heightScaleField == null) return 1.0;
        try {
            double v = Double.parseDouble(heightScaleField.getText().toString().trim());
            if (v < 0.5 || v > 2.0) return 1.0;
            return v;
        } catch (Throwable e) {
            return 1.0;
        }
    }

    /** 当前生成用的骨架：自定义优先；否则按增强开关拼。 */
    private RigConfig currentRig() {
        boolean torso = cbTorso != null && cbTorso.isChecked();
        boolean feet = cbFeet != null && cbFeet.isChecked();
        boolean fingers = cbFingers == null || cbFingers.isChecked();
        boolean f3 = cbFingers3 != null && cbFingers3.isChecked();
        boolean face = cbExpression != null && cbExpression.isChecked();
        RigConfig rig = customRig != null ? customRig.copy()
                : RigDefaults.full(torso, feet, fingers, fingers && f3, face);
        if (torso) {
            RigConfig.Bone b = rig.byKind("body");
            if (b != null) b.animated = true;
        }
        return rig;
    }

    private void shareAny(ViewGroup parent, File f, String mime) {
        Button share = button("分享 / 导出 " + f.getName());
        share.setOnClickListener(v -> {
            try {
                Uri u = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", f);
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType(mime);
                i.putExtra(Intent.EXTRA_STREAM, u);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(Intent.createChooser(i, "导出 " + f.getName()));
            } catch (Throwable e) {
                toast("分享失败：" + e.getMessage());
            }
        });
        parent.addView(share);
    }

    private String baseName() {
        String base = editClip == null || editClip.name == null || editClip.name.trim().isEmpty()
                ? "mocap" : editClip.name.trim();
        return base.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private void exportBbmodel() {
        if (editClip == null) return;
        try {
            String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            File f = new File(outDir(), "mocap_" + baseName() + "_" + stamp + ".bbmodel");
            String json = BbmodelExporter.export(editClip, currentRig(), baseName());
            try (FileOutputStream fo = new FileOutputStream(f)) {
                fo.write(json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
            if (editInfo != null) editInfo.setText(describe(editClip) + "\n.bbmodel 已导出（内嵌动画）\n" + f.getAbsolutePath());
            if (editInfo != null && editInfo.getParent() instanceof ViewGroup) {
                shareAny((ViewGroup) editInfo.getParent(), f, "application/octet-stream");
            }
            toast("已导出 .bbmodel");
        } catch (Throwable e) {
            toast("导出 .bbmodel 失败：" + e);
        }
    }

    private void exportPreview(final boolean mp4) {
        if (editClip == null) return;
        final AnimJson.Clip clip = AnimJson.copy(editClip);
        final String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        final String name = "mocap_" + baseName() + "_" + stamp + (mp4 ? ".mp4" : ".gif");
        toast(mp4 ? "MP4 导出中…" : "GIF 导出中…");
        new Thread(() -> {
            try {
                File f = new File(outDir(), name);
                if (mp4) PreviewExporter.exportMp4(f, clip, 320, 400, 24);
                else PreviewExporter.exportGif(f, clip, 240, 300, 15);
                ui.post(() -> {
                    if (editInfo != null) {
                        editInfo.setText(describe(editClip) + "\n预览已导出：\n" + f.getAbsolutePath());
                        if (editInfo.getParent() instanceof ViewGroup) {
                            shareAny((ViewGroup) editInfo.getParent(), f, mp4 ? "video/mp4" : "image/gif");
                        }
                    }
                    toast("预览已导出：" + f.getName());
                });
            } catch (Throwable e) {
                ui.post(() -> toast((mp4 ? "MP4" : "GIF") + " 导出失败：" + e));
            }
        }, "mocap-preview").start();
    }

    private void previewBvh() {
        if (editClip == null) return;
        try {
            String bvh = BvhReader.writeText(editClip);
            AnimJson.Clip bc = BvhReader.read(bvh);
            editClip = bc;
            showEditor(BvhReader.summary(bc) + "（预览的是 BVH 解析结果，不写回原文件）", true);
        } catch (Throwable e) {
            toast("BVH 预览失败：" + e);
        }
    }

    private void applyRange(boolean keep, EditText start, EditText end) {
        try {
            double a = Double.parseDouble(start.getText().toString().trim());
            double b = Double.parseDouble(end.getText().toString().trim());
            if (b <= a) throw new IllegalArgumentException("止要大于起");
            pushUndo();
            if (keep) {
                AnimJson.keep(editClip, a, b);
            } else {
                AnimJson.cut(editClip, a, b);
            }
            showEditor(String.format(Locale.US, "已%s %.2f~%.2f 秒 → 现在 %.2f 秒",
                    keep ? "保留" : "删除", a, b, editClip.length), true);
        } catch (Throwable e) {
            showEditor("区间操作失败：" + e.getMessage(), true);
        }
    }

    private void exportEdited(Map<String, CheckBox> boxes) {
        AnimJson.Clip out = AnimJson.copy(editClip);
        for (Map.Entry<String, CheckBox> e : boxes.entrySet()) {
            if (!e.getValue().isChecked()) {
                AnimJson.mute(out, e.getKey());
            }
        }
        boolean any = false;
        for (String bone : boxes.keySet()) any |= out.hasBone(bone);
        if (!any) {
            toast("所有骨骼都被静音了，导出会没有任何动画");
            return;
        }
        try {
            String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            String base = out.name == null || out.name.trim().isEmpty() ? "mocap" : out.name.trim();
            File f = new File(outDir(), "mocap_" + base.replaceAll("[^A-Za-z0-9._-]", "_")
                    + "_edit_" + stamp + ".animation.json");
            AnimJson.write(out, f.getAbsolutePath());
            AnimCheck.Result chk = AnimCheck.check(f.getAbsolutePath(), out.name, true);
            if (editInfo != null) {
                editInfo.setText(describe(out) + "\n" + chk.message + "\n" + f.getAbsolutePath());
            }
            if (editInfo != null && editInfo.getParent() instanceof ViewGroup) {
                showShareIn((ViewGroup) editInfo.getParent(), f);
            }
        } catch (Throwable e) {
            toast("导出失败：" + e);
        }
    }

    private static float[] keyTimes(AnimJson.Clip c) {
        java.util.TreeSet<Float> set = new java.util.TreeSet<Float>();
        for (List<KeyframeDecimator.Sample> l : c.bones.values()) {
            for (KeyframeDecimator.Sample s : l) set.add((float) s.t);
        }
        for (List<KeyframeDecimator.Sample> l : c.positions.values()) {
            for (KeyframeDecimator.Sample s : l) set.add((float) s.t);
        }
        for (List<KeyframeDecimator.Sample> l : c.scales.values()) {
            for (KeyframeDecimator.Sample s : l) set.add((float) s.t);
        }
        float[] out = new float[set.size()];
        int i = 0;
        for (Float f : set) out[i++] = f;
        return out;
    }

    private static double maxPos(Map<String, List<KeyframeDecimator.Sample>> pos) {
        double mx = 0;
        for (List<KeyframeDecimator.Sample> l : pos.values()) {
            for (KeyframeDecimator.Sample s : l) mx = Math.max(mx, Math.abs(s.e[1]));
        }
        return mx;
    }

    private String describe(AnimJson.Clip c) {
        StringBuilder b = new StringBuilder();
        java.util.Set<String> bones = new java.util.LinkedHashSet<String>();
        bones.addAll(c.bones.keySet());
        bones.addAll(c.positions.keySet());
        bones.addAll(c.scales.keySet());
        bones.addAll(c.opaque.keySet());
        b.append("动画 ").append(c.name).append(" · ").append(String.format(Locale.US, "%.2f", c.length))
                .append(" 秒 · ").append(bones.size()).append(" 骨骼 · ")
                .append(c.keyCount()).append(" 键 · ").append(c.loopLabel());
        if (!c.extras.isEmpty()) b.append(" · 保留字段 ").append(c.extras.keySet());
        if (!c.otherAnimations.isEmpty()) b.append(" · 同文件动画 ").append(c.otherAnimations.keySet());
        for (String bone : bones) {
            List<KeyframeDecimator.Sample> l = c.bones.get(bone);
            if (l == null) l = c.positions.get(bone);
            b.append("\n  ").append(bone).append("：")
                    .append(l == null ? "不透明通道（原样保留）" :
                            (l.size() + " 键" + (l.isEmpty() ? ""
                                    : String.format(Locale.US, "  %.2f~%.2f s", l.get(0).t, l.get(l.size() - 1).t))));
        }
        return b.toString();
    }

    private EditText numField(String hint, String value) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
                | InputType.TYPE_NUMBER_FLAG_SIGNED);
        return e;
    }

    /** 把「分享 / 导出」按钮挂到指定容器（旧的先摘掉，重复导出不会叠）。 */
    private void showShareIn(ViewGroup parent, File f) {
        if (shareBtn != null && shareBtn.getParent() instanceof ViewGroup) {
            ((ViewGroup) shareBtn.getParent()).removeView(shareBtn);
        }
        Button share = button("分享 / 导出这个动画");
        shareBtn = share;
        share.setOnClickListener(v -> {
            try {
                Uri u = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", f);
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("application/json");
                i.putExtra(Intent.EXTRA_STREAM, u);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(Intent.createChooser(i, "导出动画"));
            } catch (Throwable e) {
                toast("分享失败：" + e.getMessage());
            }
        });
        parent.addView(share);
    }

    // ------------------------------------------------------------------ 解算 + 写文件

    /** 帧 → 动画。跑在原包的 Main.pipeline 上（解算/抽帧/写 JSON 全是它的实现）。 */
    private void generate(List<Pose33> frames, String from, int w, int h) {
        if (frames == null || frames.size() < 8) {
            status.setText("帧数太少（" + (frames == null ? 0 : frames.size()) + "），至少录 8 帧再生成");
            resetRecordBtn();
            return;
        }
        status.setText("解算中…（" + frames.size() + " 帧）");
        new Thread(() -> {
            String msg;
            File out = null;
            File bvh = null;
            try {
                MocapIO.Clip clip = new MocapIO.Clip();
                clip.frames.addAll(normalized(frames));
                clip.fps = estimateFps(frames);
                // 分辨率决定解算器的像素尺度：竖屏是 720x1280，横屏是 1280x720。
                // 这里必须用采集时的真实尺寸，写死会让 x/y 各向异性（角度被拉偏）。
                clip.imgW = w > 0 ? w : 720;
                clip.imgH = h > 0 ? h : 1280;

                File dir = outDir();
                String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
                String name = TextUtils.isEmpty(animName.getText()) ? "mocap" : animName.getText().toString().trim();
                out = new File(dir, "mocap_" + name + "_" + stamp + ".animation.json");

                Main.Options opt = new Main.Options();
                opt.rootMotion = cbRoot == null || cbRoot.isChecked();
                opt.fingers = cbFingers == null || cbFingers.isChecked();
                opt.ultra = cbUltra == null || cbUltra.isChecked();
                opt.smooth = cbSmooth == null || cbSmooth.isChecked();
                opt.overridePose = cbOverride == null || cbOverride.isChecked();
                opt.holdLastFrame = cbHold == null || cbHold.isChecked();
                opt.torso = cbTorso != null && cbTorso.isChecked();
                opt.feet = cbFeet != null && cbFeet.isChecked();
                opt.fingers3 = opt.fingers && cbFingers3 != null && cbFingers3.isChecked();
                opt.expression = cbExpression != null && cbExpression.isChecked();
                opt.heightScale = parseHeightScale();
                RigConfig rig = currentRig();
                Main.PipelineOut po = Main.pipeline(clip, rig, name,
                        loop.isChecked(), out.getAbsolutePath(), null,
                        opt.ultra ? 0.02 : TOL_DEG, opt);
                if (cbBvh != null && cbBvh.isChecked()) {
                    bvh = new File(dir, "mocap_" + name + "_" + stamp + ".bvh");
                    BvhWriter.write(bvh, po.rawFrames, po.positions, po.durSec);
                }
                int kf = 0;
                for (Map.Entry<String, List<KeyframeDecimator.Sample>> e : po.keyframes.entrySet()) {
                    kf += e.getValue().size();
                }
                AnimCheck.Result chk = AnimCheck.check(out.getAbsolutePath(), name);
                // 关节没入画 / 方向异常时生成的文件依旧"规范"，但动作是猜的 —— 这两句必须排在自检前面
                String q = Main.qualityLine(po);
                String o = Main.orientationLine(po);
                StringBuilder extra = new StringBuilder();
                if (opt.rootMotion) {
                    extra.append(po.positions == null
                            ? "跳跃位移：这段录制里没有明显的离地动作（未写 position）\n"
                            : "跳跃位移：已写入 body.position（最高 " 
                              + String.format(Locale.US, "%.1f", maxPos(po.positions)) + " 像素）\n");
                }
                if (opt.fingers) {
                    extra.append(po.handFrames == 0
                            ? "手指：这段录制没有检测到手（保持关闭状态即可）\n"
                            : "手指：有手的帧 " + po.handFrames + " · 左手 " + po.leftHands
                              + " 帧 · 右手 " + po.rightHands + " 帧"
                              + (opt.fingers3 ? " · 三节指骨" : " · 单节指骨") + "\n");
                }
                if (opt.torso) extra.append("躯干：body 旋转 + 根位移 x/y/z（身高比例 ")
                        .append(String.format(Locale.US, "%.2f", opt.heightScale)).append("）\n");
                if (opt.feet) extra.append("脚部：脚底朝向 + 脚趾俯仰 + 滑步抑制\n");
                if (opt.expression) extra.append("表情：眨眼 + 嘴型（scale 通道）\n");
                if (po.inferredFrames > 0) extra.append("遮挡补全：").append(po.inferredFrames).append(" 帧\n");
                StringBuilder form = new StringBuilder("动画形式：");
                form.append(opt.smooth ? "Catmull-Rom 平滑（lerp_mode）" : "线性");
                if (opt.overridePose) form.append(" · 覆盖前序动画");
                form.append(loop.isChecked() ? " · 循环"
                        : (opt.holdLastFrame ? " · 保持末帧" : " · 单次"));
                msg = "完成（" + from + "）\n骨骼 " + po.keyframes.size() + " 根 · 关键帧 " + kf
                        + " · 时长 " + String.format(Locale.US, "%.2f", po.durSec) + " 秒\n"
                        + form + "\n"
                        + extra
                        + (bvh == null ? "" : "Blender BVH：" + bvh.getAbsolutePath() + "\n")
                        + (q == null ? "" : q + "\n")
                        + (o == null ? "" : o + "\n")
                        + chk.message + "\n" + out.getAbsolutePath();
                if (!chk.ok) {
                    msg = "⚠ 生成成功但规范自检未通过，别直接用：\n" + chk.message
                            + "\n" + out.getAbsolutePath();
                }
            } catch (Throwable e) {
                android.util.Log.w(TAG, "generate failed", e);
                msg = "生成失败：" + e;
                out = null;
            }
            final String fmsg = msg;
            final File fout = out;
            final File fbvh = bvh;
            ui.post(() -> {
                status.setText(fmsg);
                resetRecordBtn();
                if (fout != null) {
                    showShare(fout);
                }
                if (fbvh != null) {
                    showBvhShare(fbvh);
                }
            });
        }, "mocap-solve").start();
    }

    private void resetRecordBtn() {
        if (recordBtn != null) {
            recordBtn.setEnabled(true);
            recordBtn.setText("开始录制");
        }
    }

    /** Blender BVH 单独一颗按钮，避免和 Blockbench JSON 的分享按钮混在一起。 */
    private void showBvhShare(File f) {
        View anchor = status != null && status.getParent() instanceof ViewGroup
                ? status : sensorStatus;
        if (anchor == null || !(anchor.getParent() instanceof ViewGroup)) return;
        ViewGroup parent = (ViewGroup) anchor.getParent();
        if (bvhShareBtn != null && bvhShareBtn.getParent() instanceof ViewGroup) {
            ((ViewGroup) bvhShareBtn.getParent()).removeView(bvhShareBtn);
        }
        Button share = button("分享 Blender BVH");
        bvhShareBtn = share;
        share.setOnClickListener(v -> {
            try {
                Uri u = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", f);
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_STREAM, u);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(Intent.createChooser(i, "导出 Blender BVH"));
            } catch (Throwable e) {
                toast("分享失败：" + e.getMessage());
            }
        });
        parent.addView(share);
    }

    private void showShare(File f) {
        if (!(status.getParent() instanceof ViewGroup)) {
            return;
        }
        ViewGroup parent = (ViewGroup) status.getParent();
        if (genEditBtn != null && genEditBtn.getParent() instanceof ViewGroup) {
            ((ViewGroup) genEditBtn.getParent()).removeView(genEditBtn);
        }
        Button edit = button("编辑这个动画（裁剪 / 变速 / 静音骨骼）");
        genEditBtn = edit;
        edit.setOnClickListener(v -> {
            try {
                editClip = AnimJson.read(f.getAbsolutePath());
                showEditor(null, true);
            } catch (Throwable e) {
                toast("读取失败：" + e.getMessage());
            }
        });
        parent.addView(edit);
        showShareIn(parent, f);
    }

    /**
     * 时间轴归零：不管帧来自新采集、旧版采集还是外部 CSV，都从 0 毫秒开始。
     *
     * <p>早期采集用的是 `System.currentTimeMillis()` 的绝对时间，解算器照单全收，导出的
     * `animation_length` 是 17 亿秒（≈57 年）—— BB 里时间轴拖到底也看不到动作。
     */
    private static List<Pose33> normalized(List<Pose33> frames) {
        double min = Double.MAX_VALUE;
        for (Pose33 p : frames) {
            if (p.tMs < min) {
                min = p.tMs;
            }
        }
        if (min == Double.MAX_VALUE || min == 0.0) {
            return frames;
        }
        java.util.List<Pose33> out = new java.util.ArrayList<Pose33>(frames.size());
        for (Pose33 p : frames) {
            Pose33 q = new Pose33();
            q.tMs = p.tMs - min;
            System.arraycopy(p.x, 0, q.x, 0, 33);
            System.arraycopy(p.y, 0, q.y, 0, 33);
            System.arraycopy(p.z, 0, q.z, 0, 33);
            System.arraycopy(p.vis, 0, q.vis, 0, 33);
            out.add(q);
        }
        return out;
    }

    private static double estimateFps(List<Pose33> frames) {
        double span = (frames.get(frames.size() - 1).tMs - frames.get(0).tMs) / 1000.0;
        double fps = span > 0.1 ? (frames.size() - 1) / span : 30.0;
        return Math.max(10.0, Math.min(60.0, fps));
    }

    private File outDir() {
        File dir = getExternalFilesDir("mocap");
        if (dir == null) {
            dir = new File(getFilesDir(), "mocap");
        }
        if (!dir.isDirectory()) {
            dir.mkdirs();
        }
        return dir;
    }

    private void openOutputDir() {
        File dir = outDir();
        toast(dir.getAbsolutePath());
    }

    // ------------------------------------------------------------------ 小工具

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(16), dp(16), dp(24));
        return l;
    }

    private TextView title(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        t.setTextColor(Color.WHITE);
        t.setPadding(0, 0, 0, dp(8));
        return t;
    }

    private TextView note(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        t.setTextColor(0xFFB0B0B0);
        t.setPadding(0, dp(6), 0, dp(6));
        t.setTextIsSelectable(true);
        return t;
    }

    private Button button(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        return b;
    }

    private CheckBox check(String s, boolean on) {
        CheckBox c = new CheckBox(this);
        c.setText(s);
        c.setChecked(on);
        c.setTextColor(0xFFB0B0B0);
        return c;
    }

    private boolean pref(String key, boolean def) {
        return getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(key, def);
    }

    private void savePref(String key, boolean value) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(key, value).apply();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }
}
