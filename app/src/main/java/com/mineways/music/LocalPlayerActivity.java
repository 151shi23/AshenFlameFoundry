package com.mineways.music;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.compose.ui.platform.ComposeView;

import com.mineways.PhoneLoginDialog;
import com.mineways.open.OpenInbox;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 本地播放器：<b>KGM 与普通音频统一播，无损，全程不落盘</b>。
 *
 * <p>两条播放路径：
 * <ul>
 *   <li><b>KGM / KGMA / VPR</b>：本机 HTTP 服务（{@link KgmStreamServer}）边解密边吐字节，
 *       明文只在内存里过一趟；</li>
 *   <li><b>普通格式</b>：直接把可读路径交给后台服务，系统解码器原生播，不转码。</li>
 * </ul>
 *
 * <p>界面是 Compose（[LocalPlayerUi]），和首页共用同一套令牌与玻璃质感；
 * 本类只负责解析、扫描、队列和与 Service 的通信。
 */
public class LocalPlayerActivity extends AppCompatActivity {

    private static final String TAG = "MwLocalPlayer";

    /** 外部打开时带进来的文件 Uri。 */
    public static final String EXTRA_URI = OpenInbox.EXTRA_OPEN_URI;
    public static final String EXTRA_NAME = OpenInbox.EXTRA_OPEN_NAME;

    private static final int REQ_PICK = 0x5A31;

    private final Handler ui = new Handler(Looper.getMainLooper());

    // 出声在 LocalPlayerService（后台播放 + 耳机控制），Activity 只管 UI 与解析。
    private AudioFx fx;
    private KgmStreamServer server;

    // ---- 界面
    private ComposeView composeView;
    private LpState uiState;
    /** 队列签名：内容没变就不重建列表，避免每秒重组整张 LazyColumn。 */
    private String queueSig = "";

    /** 接收 Service 的状态广播，同步标题/进度/播放态。 */
    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            if (!LocalPlayerService.A_STATE.equals(i.getAction())) {
                return;
            }
            boolean playing = i.getBooleanExtra(LocalPlayerService.E_PLAYING, false);
            int pos = i.getIntExtra(LocalPlayerService.E_POS, 0);
            int dur = i.getIntExtra(LocalPlayerService.E_DUR, 0);
            // 切歌/缓冲阶段 Service 会短暂报 paused，别把播放键闪回去
            if (!switching) {
                playingLocal = playing;
                applyPlayIcon();
            }
            uiState.setPosMs(pos);
            if (dur > 0) {
                uiState.setDurMs(dur);
            }
            String n = i.getStringExtra(LocalPlayerService.E_NAME);
            if (n != null && n.length() > 0) {
                uiState.setTitle(n);
            }
            String detail = i.getStringExtra("detail");
            if (detail != null && detail.length() > 0) {
                uiState.setDetail(detail);
            }
            syncQueue();
        }
    };

    /** KGM 曲目用的通道（播放期间保持打开）。 */
    private FileInputStream kChannelIn;
    private FileChannel kChannel;
    private String streamUrl;

    /** 本地播放态：点按键立刻改，不等 Service 回推（酷狗式即时反馈）。 */
    private boolean playingLocal;
    /** 切歌/缓冲中：这段时间 Service 报的 paused 不算数，避免播放键闪烁。 */
    private volatile boolean switching;

    /**
     * 状态轮询：直接读 Service 的内存快照（同进程）。
     *
     * <p>不再依赖广播 —— 广播在 targetSdk 34 上有注册标记的坑，注册失败时
     * 界面就永远停在初始值（"未选择曲目"、进度 0），而且看不出任何异常。
     */
    private final Runnable liveTicker = new Runnable() {
        @Override
        public void run() {
            pumpState();
            syncQueue();
            ui.postDelayed(this, 400);
        }
    };

    /** 把 Service 快照搬进界面状态。 */
    private void pumpState() {
        if (uiState == null) {
            return;
        }
        LocalPlayerService.Snapshot s = LocalPlayerService.snapshot;
        if (s.stamp > 0) {
            uiState.setPosMs(s.pos);
            if (s.dur > 0) {
                uiState.setDurMs(s.dur);
            }
            if (s.name != null && s.name.length() > 0) {
                uiState.setTitle(s.name);
            }
            if (s.detail != null && s.detail.length() > 0) {
                uiState.setDetail(s.detail);
            }
            if (!switching) {
                playingLocal = s.playing;
                applyPlayIcon();
            }
        }
    }

    @Override
    protected void onCreate(@Nullable Bundle b) {
        super.onCreate(b);
        // 云控门禁：只有「装了酷狗音乐 + 手机验证码登录过」才放行。
        // 判定必须在建界面之前 —— 不通过就连播放器都不建，避免绕过 UI 直接调播放路径。
        PlayerGate.Decision gate = PlayerGate.check(this);
        if (!gate.allowed) {
            setContentView(buildDenied(gate));
            return;
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setBackgroundDrawableResource(android.R.color.black);

        fx = new AudioFx(this);
        // 恢复上次的待播队列（只存路径，音频本体不落盘）
        PlayQueue.attach(this);
        uiState = new LpState();
        uiState.setRepeatMode(PlayQueue.get().repeat());
        syncFx();
        syncQueue();

        composeView = new ComposeView(this);
        // Kotlin 顶层函数在 Java 里挂在 「文件名 + Kt」 类上
        // 插件可改标题文案 / 隐藏封面卡 / 换强调色（contributes.ui，page="local-player"）
        LocalPlayerUiKt.bindLocalPlayer(composeView, uiState, callbacks,
                com.mineways.plugin.PluginUi.overrides(this, "local-player"));
        setContentView(composeView);
        com.mineways.ui.MwSecondaryPageShell.install(this,
                com.mineways.ui.MwSecondaryPageShell.Kind.DETAIL,
                "本地播放器", "扫描本机音频、管理队列并播放");

        try {
            // Android 14（targetSdk 34）起，动态注册非系统广播必须显式声明导出标记，
            // 否则直接抛 SecurityException。之前这里没带标记、异常又被 catch 吞掉，
            // 结果 receiver 压根没注册上 —— 歌在放，但标题/进度永远是初始值。
            IntentFilter f = new IntentFilter(LocalPlayerService.A_STATE);
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(stateReceiver, f, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(stateReceiver, f);
            }
            registered = true;
        } catch (Throwable t) {
            Log.w(TAG, "注册状态监听失败", t);
        }
        handleIntent(getIntent());
        askRecordAudioOnce();
    }

    /** Compose 界面的交互出口。 */
    private final LpCallbacks callbacks = new LpCallbacks() {
        @Override
        public void onBack() {
            finish();
        }

        @Override
        public void onPickFile() {
            pickFile();
        }

        @Override
        public void onScan() {
            startScan();
        }

        @Override
        public void onScanLongPress() {
            showScanDiagnostics();
        }

        @Override
        public void onPathInput() {
            showPathInput();
        }

        @Override
        public void onPrev() {
            sendToService(LocalPlayerService.A_PREV);
        }

        @Override
        public void onNext() {
            sendToService(LocalPlayerService.A_NEXT);
        }

        @Override
        public void onTogglePlay() {
            togglePlay();
        }

        @Override
        public void onSeek(int permille) {
            Intent it = new Intent(LocalPlayerActivity.this, LocalPlayerService.class)
                    .setAction(LocalPlayerService.A_SEEK)
                    .putExtra(LocalPlayerService.E_POS, permille)
                    .putExtra("percent", true);
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(it);
                else startService(it);
            } catch (Throwable ignored) {
            }
        }

        @Override
        public void onCycleRepeat() {
            int r = PlayQueue.get().cycleRepeat();
            uiState.setRepeatMode(r);
            status("播放模式：" + PlayQueue.get().repeatText());
        }

        @Override
        public void onSelectQueue(int index) {
            PlayQueue.Item it = PlayQueue.get().select(index);
            if (it == null) {
                return;
            }
            uiState.setTitle(it.name);
            uiState.setCurrentIndex(index);
            sendToService(LocalPlayerService.A_PLAY);
        }

        @Override
        public void onFxEq(boolean on) {
            if (masterGuard()) {
                return;
            }
            if (fx != null) {
                try {
                    fx.setEqPreset(fx.eqPreset());
                    fx.applyEq(on);
                } catch (Throwable ignored) {
                }
            }
            syncFx();
            sendToService(LocalPlayerService.A_FX);
            status(on ? "音效曲线已开" : "音效曲线已关");
        }

        @Override
        public void onFxEqPreset(int index) {
            if (masterGuard()) {
                return;
            }
            int i = Math.max(0, Math.min(AudioFx.PRESET_NAMES.length - 1, index));
            if (fx != null) {
                try {
                    fx.setEqPreset(i);
                    fx.applyEq(true);
                } catch (Throwable ignored) {
                }
            }
            syncFx();
            sendToService(LocalPlayerService.A_FX);
            status("音效曲线：" + AudioFx.PRESET_NAMES[i]);
        }

        @Override
        public void onFxToggle(String key, boolean on) {
            if (masterGuard()) {
                return;
            }
            if (fx != null) {
                try {
                    if (AudioFx.K_BASS_ON.equals(key)) {
                        if (!fx.applyBass(on) && on) status("低音增强：本机不支持");
                    } else if (AudioFx.K_SURR_ON.equals(key)) {
                        if (!fx.applySurround(on) && on) status("虚拟环绕：本机不支持");
                    } else if (AudioFx.K_LOUD_ON.equals(key)) {
                        if (!fx.applyLoud(on) && on) status("响度增强：本机不支持");
                    }
                } catch (Throwable ignored) {
                }
            }
            syncFx();
            sendToService(LocalPlayerService.A_FX);
        }

        @Override
        public void onFxLevel(String key, int level) {
            if (masterGuard()) {
                return;
            }
            if (fx != null) {
                try {
                    if (AudioFx.K_BASS_ON.equals(key)) {
                        fx.setBassLevel(level);
                    } else if (AudioFx.K_SURR_ON.equals(key)) {
                        fx.setSurroundLevel(level);
                    } else if (AudioFx.K_LOUD_ON.equals(key)) {
                        fx.setLoudLevel(level);
                    }
                } catch (Throwable ignored) {
                }
            }
            syncFx();
        }

        @Override
        public void onFxReset() {
            if (masterGuard()) {
                return;
            }
            if (fx != null) {
                try {
                    fx.resetAll();
                } catch (Throwable ignored) {
                }
            }
            syncFx();
            sendToService(LocalPlayerService.A_FX);
            status("音效已全部关闭");
        }

        @Override
        public void onMasterToggle(boolean on) {
            // 先落盘再交给 Service 重建管线（Service 内部读同一份 SP）
            MasterTapeStore.setEnabled(LocalPlayerActivity.this, on);
            status(on ? "母带-V 已开启：重建播放管线…"
                    : "母带-V 已关闭：恢复系统播放链");
            Intent it = new Intent(LocalPlayerActivity.this, LocalPlayerService.class)
                    .setAction(LocalPlayerService.A_MASTER)
                    .putExtra(LocalPlayerService.E_ON, on);
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(it);
                } else {
                    startService(it);
                }
            } catch (Throwable t) {
                status("切换母带-V 失败：" + t.getMessage());
            }
        }

        @Override
        public void onMasterLogs() {
            // 长按母带卡片：把最近的诊断日志复制到剪贴板（无需 adb）
            copyText(MasterTapeLog.dump());
        }
    };

    /**
     * 门禁拒绝页（原生绘制：此时播放器界面还没建，没必要为一张说明页拉起 Compose）。
     *
     * <p>不写死「酷狗」字样：云控可以用 {@code player_need_pkg} / {@code player_tip}
     * 换成别的应用和别的说法，这里只按判定结果给按钮。
     */
    private View buildDenied(PlayerGate.Decision gate) {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0A0A0C);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(28), dp(28), dp(28), dp(28));

        TextView icon = new TextView(this);
        icon.setText("♪");
        icon.setTextSize(44);
        icon.setTextColor(0x66FFFFFF);
        icon.setGravity(Gravity.CENTER);
        root.addView(icon);

        TextView title = new TextView(this);
        title.setText("这个功能需要先满足条件");
        title.setTextSize(16);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(14), 0, dp(8));
        root.addView(title);

        TextView why = new TextView(this);
        why.setText(gate.tip != null && gate.tip.length() > 0
                ? gate.tip : PlayerGate.requirementText());
        why.setTextSize(12);
        why.setTextColor(0x99FFFFFF);
        why.setGravity(Gravity.CENTER);
        why.setLineSpacing(dp(4), 1f);
        root.addView(why);

        if (gate.needInstall) {
            TextView install = new TextView(this);
            install.setText("去安装");
            install.setTextSize(14);
            install.setTextColor(0xFF8AB4FF);
            install.setGravity(Gravity.CENTER);
            install.setPadding(dp(20), dp(11), dp(20), dp(11));
            install.setBackgroundColor(0x1A8AB4FF);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(20);
            install.setOnClickListener(v -> openMarket());
            root.addView(install, lp);
        }

        if (gate.needLogin) {
            TextView login = new TextView(this);
            login.setText("用手机验证码登录");
            login.setTextSize(14);
            login.setTextColor(0xFF8AB4FF);
            login.setGravity(Gravity.CENTER);
            login.setPadding(dp(20), dp(11), dp(20), dp(11));
            login.setBackgroundColor(0x1A8AB4FF);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(20);
            login.setOnClickListener(v -> {
                try {
                    PhoneLoginDialog.show(LocalPlayerActivity.this, account -> {
                        // 登录回来重判一次：通过了就当场换成播放器界面
                        PlayerGate.Decision again = PlayerGate.check(LocalPlayerActivity.this);
                        if (again.allowed) {
                            recreate();
                        } else {
                            Toast.makeText(LocalPlayerActivity.this,
                                    again.tip, Toast.LENGTH_LONG).show();
                        }
                    });
                } catch (Throwable t) {
                    Toast.makeText(LocalPlayerActivity.this,
                            "登录入口打不开：" + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
            root.addView(login, lp);
        }

        TextView back = new TextView(this);
        back.setText("返回");
        back.setTextSize(12);
        back.setTextColor(0x99FFFFFF);
        back.setGravity(Gravity.CENTER);
        back.setPadding(dp(20), dp(12), dp(20), dp(6));
        back.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(10);
        root.addView(back, blp);

        return root;
    }

    /** 跳应用商店装酷狗音乐；没有商店就退回浏览器搜索。 */
    private void openMarket() {
        String pkg = "com.kugou.android";
        try {
            Intent it = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("market://details?id=" + pkg));
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(it);
            return;
        } catch (Throwable ignored) {
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://sj.qq.com/appdetail/" + pkg)));
        } catch (Throwable t) {
            Toast.makeText(this, "打不开应用商店", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent it) {
        if (it == null || uiState == null) {
            return;
        }
        android.net.Uri u = it.getParcelableExtra(EXTRA_URI);
        if (u == null) {
            u = it.getData();
        }
        if (u == null) {
            status("选一个音频文件开始");
            return;
        }
        String name = it.getStringExtra(EXTRA_NAME);
        if (name == null) {
            name = displayName(u);
        }
        open(u, name);
    }

    // ------------------------------------------------------------ 打开

    private void open(android.net.Uri uri, String name) {
        // 二次门禁：用户可能停在页面里，期间云控刚下发限制、或账号被登出。
        PlayerGate.Decision gate = PlayerGate.check(this);
        if (!gate.allowed) {
            setContentView(buildDenied(gate));
            return;
        }
        stopPlayback();
        uiState.setTitle(name == null ? "未知音频" : name);
        uiState.setQuality("正在读取…");
        status("正在解析格式…");

        final android.net.Uri u = uri;
        final String nm = name;
        new Thread(() -> {
            try {
                boolean kgm = KgmCore.looksKgmName(nm) || looksKgmByMagic(u);
                if (kgm) {
                    openKgm(u, nm);
                } else {
                    ui.post(() -> openPlain(u, nm));
                }
            } catch (Throwable t) {
                ui.post(() -> {
                    uiState.setQuality("解析失败");
                    status("打不开：" + t.getMessage());
                });
            }
        }, "mw-player-open").start();
    }

    /** 只看头 4 字节判魔数（SAF Uri 也能读）。 */
    private boolean looksKgmByMagic(android.net.Uri u) {
        try (InputStream in = getContentResolver().openInputStream(u)) {
            if (in == null) {
                return false;
            }
            byte[] h = new byte[28];
            int n = in.read(h);
            return n >= 4 && KgmCore.magicOk(h);
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * KGM：只把 Uri 落成可读路径，然后交给后台服务解密播放。
     * 落盘的只是<b>原始加密文件</b>，解密后明文仍在内存里。
     */
    private void openKgm(android.net.Uri uri, String name) throws Exception {
        File src = resolveToFile(uri);
        KgmCore.Info info = new KgmCore.Info();
        info.ok = true;
        info.codec = "kgm";
        ui.post(() -> {
            uiState.setQuality("KGM · 解密中");
            status("交给后台播放器…");
            startPlayer(android.net.Uri.fromFile(src), name, info);
        });
    }

    /** 普通格式：把可读路径交给后台服务，系统解码器原生播。 */
    private void openPlain(android.net.Uri uri, String name) {
        KgmCore.Info info = new KgmCore.Info();
        info.ok = true;
        info.codec = extOf(name);
        info.lossless = "flac".equals(info.codec) || "wav".equals(info.codec) || "ape".equals(info.codec);
        uiState.setQuality(info.codec.toUpperCase(Locale.ROOT) + (info.lossless ? " · 无损" : " · 有损")
                + (MasterTapeStore.enabled(this) ? " · 母带-V" : ""));
        status("交给后台播放器…");
        File src;
        try {
            src = resolveToFile(uri);
        } catch (Throwable t) {
            status("无法读取文件：" + t.getMessage());
            return;
        }
        startPlayer(android.net.Uri.fromFile(src), name, info);
    }

    // ------------------------------------------------------------ 播放

    /** 把解析好的一条交给后台服务播。 */
    private void startPlayer(android.net.Uri uri, String name, KgmCore.Info info) {
        String path = uri.getScheme() != null && "file".equals(uri.getScheme())
                ? uri.getPath() : uri.toString();
        PlayQueue.Item item = PlayQueue.Item.of(path, name, "flac".equals(info.codec));
        PlayQueue.get().add(item);
        playingLocal = true;
        applyPlayIcon();
        uiState.setTitle(name);
        status("正在缓冲…");
        syncQueue();
        sendToService(LocalPlayerService.A_PLAY);
    }

    private void togglePlay() {
        if (PlayQueue.get().size() == 0) {
            pickFile();
            return;
        }
        // 即时反馈：先切图标，Service 回推时不覆盖
        playingLocal = !playingLocal;
        applyPlayIcon();
        sendToService(LocalPlayerService.A_TOGGLE);
    }

    /** 统一改播放态（Compose 侧据此换图标、驱动频谱）。 */
    private void applyPlayIcon() {
        if (uiState != null) {
            uiState.setPlaying(playingLocal);
        }
    }

    private void sendToService(String action) {
        // 切歌/开播：立刻显示播放态，并在缓冲窗口内忽略 Service 报的 paused
        if (LocalPlayerService.A_PLAY.equals(action)
                || LocalPlayerService.A_NEXT.equals(action)
                || LocalPlayerService.A_PREV.equals(action)) {
            switching = true;
            playingLocal = true;
            applyPlayIcon();
            ui.postDelayed(() -> switching = false, 1800);
        }
        try {
            Intent it = new Intent(this, LocalPlayerService.class).setAction(action);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(it);
            } else {
                startService(it);
            }
        } catch (Throwable t) {
            status("启动后台播放失败：" + t.getMessage());
        }
    }

    private void stopPlaybackOnly() {
        prepared = false;
    }

    private void stopPlayback() {
        stopPlaybackOnly();
        if (streamUrl != null && server != null) {
            server.unregister(streamUrl);
            streamUrl = null;
        }
        closeChannel();
    }

    private void closeChannel() {
        try {
            if (kChannel != null) {
                kChannel.close();
            }
        } catch (Throwable ignored) {
        }
        try {
            if (kChannelIn != null) {
                kChannelIn.close();
            }
        } catch (Throwable ignored) {
        }
        kChannel = null;
        kChannelIn = null;
    }

    private boolean prepared;

    // ------------------------------------------------------------ 文件

    private void pickFile() {
        Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        it.addCategory(Intent.CATEGORY_OPENABLE);
        it.setType("audio/*");
        it.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "audio/*", "application/octet-stream", "*/*"
        });
        // 支持多选：一次勾好几首直接排进待播队列
        it.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        try {
            startActivityForResult(it, REQ_PICK);
        } catch (Throwable t) {
            status("打不开文件选择器：" + t.getMessage());
        }
    }

    // ------------------------------------------------------------ 扫描

    /** 直接输入完整路径播放（已知路径时最快，绕开扫描）。 */
    private void showPathInput() {
        final android.widget.EditText input = new android.widget.EditText(this);
        input.setHint("/storage/emulated/0/Download/kgmusic/…/xxx.kgm.flac");
        input.setTextSize(12);
        input.setSingleLine(true);
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("输入文件路径")
                .setMessage("直接填文件的完整路径，回车即播。KGM 会自动解密，全程不落盘。")
                .setView(input)
                .setNegativeButton("取消", null)
                .setPositiveButton("播放", (d, w) -> {
                    String p = input.getText().toString().trim();
                    if (p.length() == 0) {
                        return;
                    }
                    playPath(p, p.substring(p.lastIndexOf('/') + 1));
                })
                .show();
    }

    /** 长按扫描按钮：输入一个具体路径，把扫描链路每一步的结果摊开给用户。 */
    private void showScanDiagnostics() {
        final android.widget.EditText input = new android.widget.EditText(this);
        input.setHint("/storage/emulated/0/Download/kgmusic/download/kgmusic/xxx.kgm.flac");
        input.setTextSize(12);
        input.setSingleLine(true);
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("路径诊断")
                .setMessage("输入扫不到的文件完整路径，看看卡在哪一步：")
                .setView(input)
                .setNegativeButton("取消", null)
                .setPositiveButton("诊断", (d, w) -> {
                    String p = input.getText().toString().trim();
                    if (p.length() == 0) {
                        return;
                    }
                    final String report = AudioScanner.diagnose(this, p);
                    new androidx.appcompat.app.AlertDialog.Builder(this)
                            .setTitle("诊断结果")
                            .setMessage(report)
                            .setPositiveButton("复制", (dd, ww) -> copyText(report))
                            .setNeutralButton("直接播放", (dd, ww) -> playPath(p,
                                    p.substring(p.lastIndexOf('/') + 1)))
                            .setNegativeButton("关闭", null)
                            .show();
                })
                .show();
    }

    private void copyText(String s) {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager)
                    getSystemService(android.content.Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(android.content.ClipData.newPlainText("诊断", s));
                Toast.makeText(this, "已复制", Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable ignored) {
        }
    }

    /** 扫描本机音频。Shizuku 已授权时全盘 find，否则退回可读目录递归。 */
    private void startScan() {
        if (uiState.getScanning()) {
            status("正在扫描，请稍等…");
            return;
        }
        status(AudioScanner.shizukuReady()
                ? "Shizuku 已授权，开始全盘扫描…"
                : "未授权 Shizuku，只扫应用可读目录（可在设置里给 Shizuku 授权后重扫）");

        if (!AudioScanner.shizukuReady()) {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("授权后可扫全盘")
                    .setMessage("KGM 常存在酷狗自己的目录里，普通权限读不到。\n\n"
                            + "给 Shizuku 授权后能一次扫全盘并直接播放；不授权也可以继续，只扫应用自己能读的目录。")
                    .setNegativeButton("就这样扫", (d, w) -> runScan())
                    .setPositiveButton("去授权", (d, w) -> {
                        com.mineways.ShizukuWorldImporter.requestPermission(msg -> ui.post(() -> {
                            if (msg != null && msg.startsWith("OK")) {
                                status("Shizuku 授权已发起，稍后重新扫描");
                            } else {
                                status("授权发起失败：" + msg);
                            }
                        }));
                    })
                    .show();
            return;
        }
        runScan();
    }

    private void runScan() {
        uiState.setScanning(true);
        new Thread(() -> AudioScanner.scan(this, new AudioScanner.Listener() {
            @Override
            public void onProgress(String note) {
                ui.post(() -> status(note));
            }

            @Override
            public void onDone(List<AudioScanner.Track> tracks, String note) {
                ui.post(() -> {
                    uiState.setScanning(false);
                    if (tracks.isEmpty()) {
                        status(note + " · 可以点「选择文件」手动指定");
                        return;
                    }
                    // 扫描结果直接成为待播队列（可读路径在这里一次性备好，点条目零延迟）
                    buildQueueFromScan(tracks);
                    status(note + " · 已排入队列");
                });
            }
        }), "mw-audio-scan").start();
    }

    /** 把扫描结果整批转成待播队列。后台做 ensureReadable（Shizuku 可能需要 cp）。 */
    private void buildQueueFromScan(List<AudioScanner.Track> tracks) {
        new Thread(() -> {
            PlayQueue.get().clear();
            int added = 0;
            for (AudioScanner.Track t : tracks) {
                try {
                    File f = AudioScanner.ensureReadable(this, t.path);
                    if (f == null) {
                        continue;
                    }
                    PlayQueue.get().add(PlayQueue.Item.fromScanner(t, f.getAbsolutePath()));
                    added++;
                } catch (Throwable ignored) {
                }
            }
            final int n = added;
            ui.post(() -> {
                syncQueue();
                status("队列：" + n + " 首 · 点任意一首开播");
            });
        }, "mw-scan-queue").start();
    }

    // ------------------------------------------------------------ 状态同步

    /** 把 PlayQueue 映射成界面列表。内容没变就跳过，避免每秒重建 LazyColumn。 */
    private void syncQueue() {
        if (uiState == null) {
            return;
        }
        List<PlayQueue.Item> items = PlayQueue.get().snapshot();
        StringBuilder sig = new StringBuilder(items.size() * 24);
        List<LpTrack> list = new ArrayList<>(items.size());
        for (PlayQueue.Item it : items) {
            String d = it.detail == null ? "" : it.detail;
            sig.append(it.name).append('|').append(it.kgm).append('|').append(d).append('\n');
            list.add(new LpTrack(it.name, it.kgm, d));
        }
        int idx = PlayQueue.get().index();
        sig.append('#').append(idx);
        String s = sig.toString();
        if (!s.equals(queueSig)) {
            queueSig = s;
            uiState.setQueue(list);
            uiState.setCurrentIndex(idx);
        }
    }

    /** 从 SharedPreferences / AudioFx 回读音效开关，刷新界面上的状态。 */
    private void syncFx() {
        if (uiState == null) {
            return;
        }
        SharedPreferences sp = getShared();
        uiState.setMasterOn(MasterTapeStore.enabled(this));
        uiState.setFxEq(sp.getBoolean(AudioFx.K_EQ_ON, false));
        uiState.setFxBass(sp.getBoolean(AudioFx.K_BASS_ON, false));
        uiState.setFxSurr(sp.getBoolean(AudioFx.K_SURR_ON, false));
        uiState.setFxLoud(sp.getBoolean(AudioFx.K_LOUD_ON, false));
        if (fx != null) {
            try {
                uiState.setEqPreset(fx.eqPreset());
                uiState.setFxBassLevel(fx.bassLevel());
                uiState.setFxSurrLevel(fx.surroundLevel());
                uiState.setFxLoudLevel(fx.loudLevel());
            } catch (Throwable ignored) {
            }
        }
    }

    private SharedPreferences getShared() {
        return getSharedPreferences("mw_audio_fx", MODE_PRIVATE);
    }

    /**
     * 母带-V 接管期间挡掉所有手动音效写入：保证 mw_audio_fx 零改动，
     * 关闭母带后 AudioFx 按原值恢复。UI 灰显之外的第二道闸。
     */
    private boolean masterGuard() {
        if (MasterTapeStore.enabled(this)) {
            status("母带-V 已接管：先关闭母带-V 再调音效");
            return true;
        }
        return false;
    }

    private void status(String s) {
        if (uiState != null) {
            uiState.setStatus(s);
        }
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    /** 播放扫描出来的一条：路径可能读不到，先用 Shizuku 备一份到缓存。 */
    private void playPath(String path, String name) {
        status("正在打开 " + name + " …");
        new Thread(() -> {
            File f = AudioScanner.ensureReadable(this, path);
            if (f == null) {
                ui.post(() -> status("读不到这个文件（可在设置里给 Shizuku 授权后重试）"));
                return;
            }
            ui.post(() -> open(android.net.Uri.fromFile(f), name));
        }, "mw-player-path").start();
    }

    @Override
    protected void onActivityResult(int req, int res, @Nullable Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_PICK || res != Activity.RESULT_OK || data == null) {
            return;
        }
        // 多选回来的是 clipData；单选才是 getData()
        android.content.ClipData clip = data.getClipData();
        if (clip != null && clip.getItemCount() > 0) {
            final int n = clip.getItemCount();
            PlayQueue.get().clear();
            new Thread(() -> {
                int added = 0;
                for (int i = 0; i < n; i++) {
                    try {
                        android.net.Uri u = clip.getItemAt(i).getUri();
                        try {
                            getContentResolver().takePersistableUriPermission(u,
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        } catch (Throwable ignored) {
                        }
                        String name = displayName(u);
                        File f = resolveToFile(u);
                        boolean kgm = KgmCore.looksKgmName(name) || looksKgmByMagic(u);
                        PlayQueue.get().add(PlayQueue.Item.of(f.getAbsolutePath(), name, kgm));
                        added++;
                    } catch (Throwable ignored) {
                    }
                }
                final int count = added;
                ui.post(() -> {
                    syncQueue();
                    status("已加入队列 " + count + " 首");
                    if (count > 0) {
                        sendToService(LocalPlayerService.A_PLAY);
                    }
                });
            }, "mw-add-queue").start();
            return;
        }
        if (data.getData() != null) {
            android.net.Uri u = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(u,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Throwable ignored) {
            }
            open(u, displayName(u));
        }
    }

    private String displayName(android.net.Uri u) {
        try (Cursor c = getContentResolver().query(u, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (i >= 0) {
                    String n = c.getString(i);
                    if (!TextUtils.isEmpty(n)) {
                        return n;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        String p = u.getLastPathSegment();
        return p == null ? "音频" : p;
    }

    /**
     * 把 Uri 变成一个可开 FileChannel 的 File。
     *
     * <p>多数 provider 的 Uri 不能直接 {@code new File(path)}，所以先尝试拿真实路径；
     * 拿不到就复制到应用私有 cache —— <b>复制的是原始加密文件</b>，
     * 解密出来的明文音频仍然只在内存里，不落盘。
     */
    private File resolveToFile(android.net.Uri uri) throws Exception {
        if ("file".equals(uri.getScheme())) {
            String p = uri.getPath();
            if (p != null) {
                File f = new File(p);
                if (f.isFile()) {
                    return f;
                }
            }
        }
        File dir = new File(getCacheDir(), "kgm_src");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new Exception("无法创建缓存目录");
        }
        String name = displayName(uri);
        File out = new File(dir, Math.abs(name.hashCode()) + "_" + name);
        if (out.isFile() && out.length() > 0) {
            return out;
        }
        try (InputStream in = getContentResolver().openInputStream(uri);
             java.io.OutputStream os = new java.io.BufferedOutputStream(
                     new java.io.FileOutputStream(out), 64 * 1024)) {
            if (in == null) {
                throw new Exception("无法读取文件");
            }
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) {
                os.write(buf, 0, n);
            }
        }
        return out;
    }

    private static String extOf(String name) {
        String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
        int d = n.lastIndexOf('.');
        return d >= 0 ? n.substring(d + 1) : "audio";
    }

    // ------------------------------------------------------------ 生命周期

    @Override
    protected void onPause() {
        super.onPause();
        // 出声在 Service，退到后台不暂停 —— 这正是「后台播放」的意义。
        // 只停界面轮询，Service 自己的状态推送不受影响。
        ui.removeCallbacks(liveTicker);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 回前台主动查一次最新状态；随后每 400ms 读一次内存快照
        try {
            sendToService(LocalPlayerService.A_QUERY);
        } catch (Throwable ignored) {
        }
        pumpState();
        syncQueue();
        syncFx();
        ui.removeCallbacks(liveTicker);
        ui.post(liveTicker);
    }

    /** 真实频谱需要 RECORD_AUDIO；只问一次，拒绝就退回装饰动画。 */
    private void askRecordAudioOnce() {
        try {
            if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                    == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                return;
            }
            SharedPreferences sp = getSharedPreferences("mw_local_player", MODE_PRIVATE);
            if (sp.getBoolean("rec_asked", false)) {
                return;
            }
            sp.edit().putBoolean("rec_asked", true).apply();
            com.mineways.plugin.PluginHooks.requestPermission(this,
                    new String[]{android.Manifest.permission.RECORD_AUDIO}, 0x5A40);
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onDestroy() {
        // 不 stop Service：用户可能只是退出界面，音乐要继续在后台放。
        unregisterSafe();
        super.onDestroy();
    }

    private boolean registered;

    private void unregisterSafe() {
        if (!registered) {
            return;
        }
        try {
            unregisterReceiver(stateReceiver);
        } catch (Throwable ignored) {
        }
        registered = false;
    }
}
