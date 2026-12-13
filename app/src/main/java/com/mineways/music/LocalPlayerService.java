package com.mineways.music;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;

import androidx.core.app.NotificationCompat;

/**
 * 本地播放器的<b>后台播放服务</b>。
 *
 * <p>把 MediaPlayer / KGM 解密流 / 音效 / 队列都放在服务里，Activity 退到后台、
 * 锁屏都不断。耳机控制走 {@link MediaSession} —— 系统把线控 / 蓝牙耳机的
 * PLAY/PAUSE/NEXT/PREV 按键转成 MediaSession 回调，不需要自己监听广播。
 *
 * <p>命令通过广播进来（见常量），状态通过广播出去（{@link #E_STATE}），
 * Activity 注册同一个监听器即可同步 UI。
 */
public class LocalPlayerService extends Service {

    private static final String TAG = "MwLocalSvc";

    public static final String A_PLAY = "com.mineways.local.PLAY";
    public static final String A_PAUSE = "com.mineways.local.PAUSE";
    public static final String A_TOGGLE = "com.mineways.local.TOGGLE";
    public static final String A_NEXT = "com.mineways.local.NEXT";
    public static final String A_PREV = "com.mineways.local.PREV";
    public static final String A_SEEK = "com.mineways.local.SEEK";
    public static final String A_FX = "com.mineways.local.FX";
    /** 母带-V 开关切换（extra {@link #E_ON}：新状态）。在播时立即重建管线、断点续播。 */
    public static final String A_MASTER = "com.mineways.local.MASTER";
    /** 界面回前台时查询最新状态，Service 回推 A_STATE。 */
    public static final String A_QUERY = "com.mineways.local.QUERY";
    public static final String A_STATE = "com.mineways.local.STATE";
    public static final String E_POS = "pos";
    public static final String E_DUR = "dur";
    public static final String E_PLAYING = "playing";
    public static final String E_NAME = "name";
    public static final String E_ON = "on";

    /**
     * 播放状态的<b>内存快照</b>：Service 与 Activity 同进程，界面直接读这块内存就够了。
     *
     * <p>为什么不用广播：targetSdk 34 上动态注册接收器有导出标记限制，
     * 一旦注册失败（异常还会被吞掉），界面就永远收不到状态 —— 实测出现过
     * 「歌在放但标题/进度全是初始值」。内存读不存在链路问题。
     */
    public static final class Snapshot {
        public volatile boolean playing;
        public volatile int pos;
        public volatile int dur;
        public volatile String name = "本地播放器";
        public volatile String detail = "";
        /** 母带-V 是否在接管本条播放。 */
        public volatile boolean masterOn;
        /** 0 表示 Service 还没推过状态。 */
        public volatile long stamp;
    }

    public static final Snapshot snapshot = new Snapshot();

    /** Visualizer 采到的真实频谱（26 段，0..1）。没有权限/设备不支持时 live=false。 */
    public static final class AudioLevels {
        public static final int BANDS = 26;
        public static volatile float[] bands = new float[BANDS];
        public static volatile boolean live;
    }

    private android.media.audiofx.Visualizer viz;

    private static final String CHANNEL = "mw_local_player";
    private static final int NOTIFY_ID = 0x4C50;

    private final Handler ui = new Handler(Looper.getMainLooper());

    private MediaPlayer player;
    private AudioFx fx;
    private KgmStreamServer streamServer;
    private java.nio.channels.FileChannel channel;
    private java.io.FileInputStream channelIn;
    private String streamUrl;

    // 母带-V：开启时 master 接管出声，player 保持 null
    private MasterTapeEngine master;
    private boolean masterMode;
    private int pendingSeekMs;
    /** 本轮已回退过一次（失败可见：Toast 提示后走 MediaPlayer，不再反复重建母带管线）。 */
    private volatile boolean masterFallbackOnce;

    private MediaSession session;
    private AudioManager audio;
    private AudioFocusRequest focusRequest;
    private PowerManager.WakeLock wakeLock;

    private boolean prepared;
    private boolean running;

    /** 拔耳机 / 蓝牙断开时暂停。 */
    private final BroadcastReceiver noisy = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            if (AudioManager.ACTION_AUDIO_BECOMING_NOISY.equals(i.getAction())) {
                pause();
            }
        }
    };

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (running) {
                pushState();
                ui.postDelayed(this, 1000);
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        // 后台也要能拿到已保存的队列（通知栏上一首/下一首依赖它）
        PlayQueue.attach(this);
        running = true;
        audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        fx = new AudioFx(this);
        registerReceiver(noisy, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
        initSession();
        try {
            streamServer = KgmStreamServer.start();
        } catch (Throwable t) {
            Log.w(TAG, "stream server", t);
        }
        startForeground(NOTIFY_ID, notification("本地播放器", "准备就绪", false));
        ui.post(ticker);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            String a = intent.getAction();
            if (A_PLAY.equals(a)) {
                playCurrent();
            } else if (A_PAUSE.equals(a)) {
                pause();
            } else if (A_TOGGLE.equals(a)) {
                toggle();
            } else if (A_NEXT.equals(a)) {
                playQueue(PlayQueue.get().next());
            } else if (A_PREV.equals(a)) {
                playQueue(PlayQueue.get().prev());
            } else if (A_SEEK.equals(a)) {
                int v = intent.getIntExtra(E_POS, 0);
                if (intent.getBooleanExtra("percent", false)) {
                    int dur = currentDur();
                    v = (int) (dur * (v / 1000.0));
                }
                seek(v);
            } else if (A_MASTER.equals(a)) {
                boolean on = intent.getBooleanExtra(E_ON, true);
                MasterTapeLog.log("开关切换 on=" + on + " prepared=" + prepared
                        + " masterEngine=" + (master != null));
                MasterTapeStore.setEnabled(this, on);
                if (prepared || master != null) {
                    // 断点重建：记住当前位置，整条管线换轨后从原进度续播
                    pendingSeekMs = currentPos();
                    stopPlaybackOnly();
                    playCurrent();
                }
                pushState();
            } else if (A_FX.equals(a)) {
                // 音效从界面改了：重新挂到当前 audioSession（母带接管时 player 为空，自然无操作）
                if (player != null) {
                    fx.attach(player.getAudioSessionId());
                }
            } else if (A_QUERY.equals(a)) {
                // 用户可能刚授予录音权限：补挂一次频谱采集
                if (prepared && player != null && viz == null) {
                    attachVisualizer(player.getAudioSessionId());
                }
                if (masterMode && master != null && viz == null) {
                    attachVisualizer(master.sessionId());
                }
                pushState();
            }
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        ui.removeCallbacks(ticker);
        stopPlaybackOnly();
        if (streamServer != null) {
            streamServer.stop();
            streamServer = null;
        }
        if (session != null) {
            session.setActive(false);
            session.release();
            session = null;
        }
        try {
            unregisterReceiver(noisy);
        } catch (Throwable ignored) {
        }
        abandonFocus();
        releaseWake();
        KugouKeyStore.trim();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    // ------------------------------------------------------------ 播放

    /** 播队列当前项。 */
    private void playCurrent() {
        playQueue(PlayQueue.get().current());
    }

    private void playQueue(PlayQueue.Item item) {
        if (item == null) {
            return;
        }
        MasterTapeLog.log("playQueue：" + item.name + " kgm=" + item.kgm
                + " 母带开关=" + MasterTapeStore.enabled(this)
                + " 已回退过=" + masterFallbackOnce);
        ui.removeCallbacks(ticker);
        stopPlaybackOnly();
        requestFocus();
        updateNotification(item.name, "正在解析…", false);

        final PlayQueue.Item it = item;
        new Thread(() -> {
            try {
                if (it.kgm) {
                    openKgm(it);
                } else {
                    // 普通格式：探测到本地魔数，拿到真实采样率/位深
                    long flacDur = 0;
                    try (java.io.RandomAccessFile r = new java.io.RandomAccessFile(it.path, "r")) {
                        int n = (int) Math.min(65536, r.length());
                        byte[] head = new byte[n];
                        r.readFully(head);
                        String[] fmt = KgmCore.sniff(head);
                        KgmCore.Info pi = new KgmCore.Info();
                        pi.ok = true;
                        pi.codec = fmt[0];
                        if ("flac".equals(fmt[0])) {
                            KgmCore.probePlainInfo(head, pi);
                        }
                        long size = new java.io.File(it.path).length();
                        it.detail = KgmCore.describe(pi) + " · " + (size / 1048576.0) + " MB";
                        flacDur = pi.durationMs;
                    } catch (Throwable ignored) {
                        it.detail = it.name.substring(Math.max(0, it.name.lastIndexOf('.') + 1)).toUpperCase();
                    }
                    final long durMs = flacDur;
                    final boolean masterWanted = MasterTapeStore.enabled(this)
                            && !masterFallbackOnce;
                    ui.post(() -> {
                        if (masterWanted) {
                            openMasterPlain(it, it.path, durMs);
                        } else {
                            openPlayer(Uri.parse("file://" + it.path), it.name);
                        }
                    });
                }
            } catch (Throwable t) {
                ui.post(() -> {
                    updateNotification(it.name, "打开失败：" + t.getMessage(), false);
                    pushState();
                });
            }
        }, "mw-svc-open").start();
    }

    private void openKgm(PlayQueue.Item it) throws Exception {
        File file = new File(it.path);
        FileInputStream in = new FileInputStream(file);
        java.nio.channels.FileChannel ch = in.getChannel();
        long audioSize = ch.size() - KgmCore.HEADER_LEN;
        byte[] pub = KugouKeyStore.forAudio(this, audioSize);
        byte[] head = KgmCore.readAt(ch, 0, KgmCore.HEADER_LEN);
        if (!KgmCore.magicOk(head)) {
            ch.close();
            in.close();
            throw new Exception("魔数不匹配");
        }
        byte[] own = KgmCore.ownKeyOf(head);
        KgmCore.Info info = KgmCore.probe(ch, pub);
        if (!info.ok) {
            ch.close();
            in.close();
            throw new Exception(info.message);
        }
        it.detail = KgmCore.describe(info);
        if (MasterTapeStore.enabled(this) && !masterFallbackOnce) {
            // 母带路径：不经 HTTP，解密流以 MediaDataSource 直喂 MediaExtractor。
            // 探测用的通道在这里结束使命；引擎内 KgmMediaDataSource 自开自管。
            final KgmCore.Info fi = info;
            MasterTapeLog.log("KGM 母带路由：" + info.codec + " " + info.sampleRate + "Hz/"
                    + info.channels + "ch " + info.bitsPerSample + "bit audioSize=" + info.audioSize);
            try {
                ch.close();
                in.close();
            } catch (Throwable ignored) {
            }
            ui.post(() -> {
                try {
                    KgmMediaDataSource src = KgmMediaDataSource.open(file, own, pub);
                    openMaster(it, src, fi.durationMs, fi.codec);
                } catch (Throwable t) {
                    masterFallbackOnce = true;
                    masterFallbackToast("KGM 解密流建立失败：" + t.getMessage());
                    playCurrent();
                }
            });
            return;
        }
        if (streamServer == null) {
            streamServer = KgmStreamServer.start();
        }
        final String url = streamServer.register(ch, own, pub, info, it.name);
        channel = ch;
        channelIn = in;
        streamUrl = url;
        ui.post(() -> {
            updateNotification(it.name, it.detail, true);
            openPlayer(Uri.parse(url), it.name);
        });
    }

    // ------------------------------------------------------------ 母带-V 管线

    private volatile MasterTapeEngine.Listener masterListener;

    /** KGM 解密流进母带管线（dataSource 归引擎所有）。codec 是明文真实编码的提示。 */
    private void openMaster(PlayQueue.Item it, KgmMediaDataSource src, long durMs, String codec) {
        MasterTapeEngine.Listener l = buildMasterListener();
        masterListener = l;
        master = new MasterTapeEngine(this, src, durMs, l, codec);
        startMasterCommon(it);
    }

    /** 普通文件进母带管线。 */
    private void openMasterPlain(PlayQueue.Item it, String path, long durMs) {
        MasterTapeEngine.Listener l = buildMasterListener();
        masterListener = l;
        master = new MasterTapeEngine(this, path, durMs, l);
        startMasterCommon(it);
    }

    private void startMasterCommon(PlayQueue.Item it) {
        masterMode = false; // 引擎 onReady 后才算接管
        String detail = it.detail == null ? "" : it.detail;
        MasterTapeLog.log("母带引擎启动：" + it.name + " detail=" + detail);
        updateNotification(it.name, detail + " · 母带-V", true);
        master.start();
    }

    /**
     * 母带引擎回调。回调返回时引擎可能已被 stop 换新，用 masterListener 身份比对，
     * 旧引擎的迟到回调一律丢弃。
     */
    private MasterTapeEngine.Listener buildMasterListener() {
        return new MasterTapeEngine.Listener() {
            @Override
            public void onReady(int sessionId, long duration) {
                ui.post(() -> {
                    if (masterListener != this || master == null) {
                        return;
                    }
                    prepared = true;
                    masterMode = true;
                    MasterTapeLog.log("onReady：sessionId=" + sessionId
                            + " duration=" + duration + " pendingSeekMs=" + pendingSeekMs);
                    if (pendingSeekMs > 0) {
                        master.seekTo(pendingSeekMs * 1000L);
                        pendingSeekMs = 0;
                    }
                    master.play();
                    attachVisualizer(sessionId);
                    acquireWake();
                    updateNotification(currentName(), "播放中 · 母带-V", true);
                    pushSession();
                    pushState();
                    ui.removeCallbacks(ticker);
                    ui.post(ticker);
                });
            }

            @Override
            public void onError(String reason) {
                ui.post(() -> {
                    if (masterListener != this) {
                        return;
                    }
                    masterFallbackOnce = true;
                    try {
                        if (master != null) {
                            master.release();
                        }
                    } catch (Throwable ignored) {
                    }
                    master = null;
                    masterMode = false;
                    prepared = false;
                    releaseVisualizer();
                    masterFallbackToast(reason);
                    playCurrent(); // 本轮走 MediaPlayer（masterFallbackOnce 已拦住母带）
                });
            }

            @Override
            public void onCompletion() {
                ui.post(() -> {
                    if (masterListener != this) {
                        return;
                    }
                    PlayQueue.Item next = PlayQueue.get().next();
                    if (next != null) {
                        playQueue(next);
                    } else {
                        updateNotification(currentName(), "播放结束", false);
                        pushState();
                    }
                });
            }
        };
    }

    /** 失败可见：Toast 必须点名失败原因，绝不静默回退。 */
    private void masterFallbackToast(String reason) {
        MasterTapeLog.log("回退系统播放器：" + reason);
        try {
            android.widget.Toast.makeText(this,
                    "母带-V 初始化失败：" + reason + "，已切回系统播放器",
                    android.widget.Toast.LENGTH_LONG).show();
        } catch (Throwable ignored) {
        }
        updateNotification(currentName(), "母带-V 失败，系统播放器接管", false);
    }

    private void openPlayer(Uri uri, String name) {
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            player.setOnPreparedListener(mp -> {
                prepared = true;
                try {
                    fx.attach(mp.getAudioSessionId());
                } catch (Throwable ignored) {
                }
                // 真实频谱：挂在同一个 session 上，界面就能跟着音乐的鼓点跳
                attachVisualizer(mp.getAudioSessionId());
                try {
                    mp.start();
                } catch (Throwable ignored) {
                }
                acquireWake();
                updateNotification(name, "播放中", true);
                pushSession();
                pushState();
                ui.removeCallbacks(ticker);
                ui.post(ticker);
            });
            player.setOnCompletionListener(mp -> {
                PlayQueue.Item next = PlayQueue.get().next();
                if (next != null) {
                    playQueue(next);
                } else {
                    updateNotification(name, "播放结束", false);
                    pushState();
                }
            });
            player.setOnErrorListener((mp, what, extra) -> {
                updateNotification(name, "播放失败（" + what + "/" + extra + "）", false);
                return true;
            });
            player.setDataSource(this, uri);
            player.prepareAsync();
        } catch (Throwable t) {
            updateNotification(name, "无法播放：" + t.getMessage(), false);
        }
    }

    private void toggle() {
        if ((player == null && !masterMode) || !prepared) {
            playCurrent();
            return;
        }
        if (masterMode && master != null) {
            try {
                if (master.isPlaying()) {
                    pause();
                } else {
                    requestFocus();
                    master.play();
                    acquireWake();
                    updateNotification(currentName(), "播放中 · 母带-V", true);
                    pushSession();
                    pushState();
                }
            } catch (Throwable t) {
                Log.w(TAG, "toggle", t);
            }
            return;
        }
        try {
            if (player.isPlaying()) {
                pause();
            } else {
                requestFocus();
                player.start();
                acquireWake();
                updateNotification(currentName(), "播放中", true);
                pushSession();
                pushState();
            }
        } catch (Throwable t) {
            Log.w(TAG, "toggle", t);
        }
    }

    private void pause() {
        if (masterMode && master != null) {
            master.pause();
        } else if (player != null && prepared) {
            try {
                player.pause();
            } catch (Throwable ignored) {
            }
        }
        releaseWake();
        updateNotification(currentName(), masterMode ? "已暂停 · 母带-V" : "已暂停", false);
        pushSession();
        pushState();
    }

    private void seek(int ms) {
        if (masterMode && master != null) {
            try {
                master.seekTo(Math.max(0, ms) * 1000L);
                pushState();
            } catch (Throwable ignored) {
            }
            return;
        }
        if (player != null && prepared) {
            try {
                player.seekTo(Math.max(0, ms));
                pushState();
            } catch (Throwable ignored) {
            }
        }
    }

    private void stopPlaybackOnly() {
        prepared = false;
        masterMode = false;
        if (master != null) {
            try {
                master.release();
            } catch (Throwable ignored) {
            }
            master = null;
        }
        releaseVisualizer();
        if (player != null) {
            try {
                player.stop();
            } catch (Throwable ignored) {
            }
            try {
                player.release();
            } catch (Throwable ignored) {
            }
            player = null;
        }
        if (fx != null) {
            fx.detach();
        }
        if (streamUrl != null && streamServer != null) {
            streamServer.unregister(streamUrl);
            streamUrl = null;
        }
        try {
            if (channel != null) {
                channel.close();
            }
        } catch (Throwable ignored) {
        }
        try {
            if (channelIn != null) {
                channelIn.close();
            }
        } catch (Throwable ignored) {
        }
        channel = null;
        channelIn = null;
    }

    private String currentName() {
        PlayQueue.Item it = PlayQueue.get().current();
        return it == null ? "本地播放器" : it.name;
    }

    // ------------------------------------------------------------ 真实频谱

    /**
     * 把 Visualizer 挂到当前播放器的 audioSession 上，直接读 FFT。
     *
     * <p>需要 RECORD_AUDIO：拿不到就 live=false，界面退回装饰动画，播放不受影响。
     */
    private void attachVisualizer(int sessionId) {
        releaseVisualizer();
        if (sessionId == 0) {
            return;
        }
        try {
            if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                AudioLevels.live = false;
                return;
            }
            viz = new android.media.audiofx.Visualizer(sessionId);
            int[] range = android.media.audiofx.Visualizer.getCaptureSizeRange();
            int size = Math.max(range[0], Math.min(range[1], 1024));
            viz.setCaptureSize(size);
            viz.setDataCaptureListener(new android.media.audiofx.Visualizer.OnDataCaptureListener() {
                @Override
                public void onWaveFormDataCapture(android.media.audiofx.Visualizer v,
                                                  byte[] waveform, int samplingRate) {
                }

                @Override
                public void onFftDataCapture(android.media.audiofx.Visualizer v,
                                             byte[] fft, int samplingRate) {
                    AudioLevels.bands = toBands(fft);
                }
            }, android.media.audiofx.Visualizer.getMaxCaptureRate() * 3 / 4, false, true);
            viz.setEnabled(true);
            AudioLevels.live = true;
        } catch (Throwable t) {
            Log.w(TAG, "Visualizer 不可用，频谱退回装饰动画", t);
            AudioLevels.live = false;
            releaseVisualizer();
        }
    }

    private void releaseVisualizer() {
        AudioLevels.live = false;
        try {
            if (viz != null) {
                viz.setEnabled(false);
                viz.release();
            }
        } catch (Throwable ignored) {
        }
        viz = null;
    }

    /**
     * FFT → 26 段。低频用更窄的段宽（对数分组），否则整条频谱都被底鼓挤在左边一两格。
     * 幅度做 log 压缩，小音量也看得见起伏。
     */
    private static float[] toBands(byte[] fft) {
        int bands = AudioLevels.BANDS;
        float[] out = new float[bands];
        if (fft == null || fft.length < 4) {
            return out;
        }
        int bins = fft.length / 2;
        for (int i = 0; i < bands; i++) {
            int lo = (int) (Math.pow((double) i / bands, 1.7) * bins);
            int hi = (int) (Math.pow((double) (i + 1) / bands, 1.7) * bins);
            hi = Math.max(hi, lo + 1);
            hi = Math.min(hi, bins);
            float sum = 0f;
            int cnt = 0;
            for (int k = lo; k < hi; k++) {
                double re = fft[2 * k];
                double im = fft[2 * k + 1];
                sum += (float) Math.hypot(re, im);
                cnt++;
            }
            float mag = cnt > 0 ? sum / cnt : 0f;
            out[i] = (float) Math.min(1.0, Math.log1p(mag) / 5.5);
        }
        return out;
    }

    // ------------------------------------------------------------ 通知 / 会话

    private void initSession() {
        session = new MediaSession(this, "mineways-local");
        session.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS
                | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        session.setCallback(new MediaSession.Callback() {
            @Override
            public void onPlay() {
                toggle();
            }

            @Override
            public void onPause() {
                pause();
            }

            @Override
            public void onSkipToNext() {
                playQueue(PlayQueue.get().next());
            }

            @Override
            public void onSkipToPrevious() {
                playQueue(PlayQueue.get().prev());
            }

            @Override
            public void onSeekTo(long pos) {
                seek((int) pos);
            }

            @Override
            public void onStop() {
                pause();
            }
        });
        session.setActive(true);
    }

    private void pushSession() {
        if (session == null) {
            return;
        }
        try {
            int pos = currentPos();
            int dur = currentDur();
            boolean playing = currentPlaying();
            session.setPlaybackState(new PlaybackState.Builder()
                    .setState(playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED,
                            pos, 1.0f)
                    .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
                            | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SKIP_TO_NEXT
                            | PlaybackState.ACTION_SKIP_TO_PREVIOUS | PlaybackState.ACTION_SEEK_TO)
                    .build());
            android.media.MediaMetadata.Builder md = new android.media.MediaMetadata.Builder()
                    .putString(android.media.MediaMetadata.METADATA_KEY_TITLE, currentName())
                    .putLong(android.media.MediaMetadata.METADATA_KEY_DURATION, dur);
            session.setMetadata(md.build());
        } catch (Throwable ignored) {
        }
    }

    /** 统一的位置/时长/播放态读取：母带模式读引擎，普通模式读 MediaPlayer。 */
    private int currentPos() {
        if (masterMode && master != null) {
            return (int) Math.min(Integer.MAX_VALUE, master.posMs());
        }
        return player != null && prepared ? player.getCurrentPosition() : 0;
    }

    private int currentDur() {
        if (masterMode && master != null) {
            return (int) Math.min(Integer.MAX_VALUE, master.durationMs());
        }
        return player != null && prepared ? player.getDuration() : 0;
    }

    private boolean currentPlaying() {
        if (masterMode && master != null) {
            return master.isPlaying();
        }
        return player != null && prepared && player.isPlaying();
    }

    private void pushState() {
        boolean playing = currentPlaying();
        int pos = currentPos();
        int dur = currentDur();
        String name = currentName();
        PlayQueue.Item cur = PlayQueue.get().current();
        String detail = cur == null ? "" : (cur.detail == null ? "" : cur.detail);
        if (masterMode) {
            detail = (detail.length() > 0 ? detail + " · " : "") + "母带-V";
        }

        // 1) 内存快照：界面直接读，不依赖广播
        Snapshot s = snapshot;
        s.playing = playing;
        s.pos = pos;
        s.dur = dur;
        s.name = name;
        s.detail = detail;
        s.masterOn = masterMode;
        s.stamp = android.os.SystemClock.uptimeMillis();

        // 2) 广播：保留给未来可能的跨进程消费方
        Intent it = new Intent(A_STATE);
        it.putExtra(E_PLAYING, playing);
        it.putExtra(E_POS, pos);
        it.putExtra(E_DUR, dur);
        it.putExtra(E_NAME, name);
        it.putExtra("detail", detail);
        // 隐式广播在 Android 14+ 的发送侧也最好显式限定包名
        it.setPackage(getPackageName());
        sendBroadcast(it);
        pushSession();
    }

    private Notification notification(String title, String sub, boolean playing) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel(CHANNEL) == null) {
                nm.createNotificationChannel(new NotificationChannel(
                        CHANNEL, "本地播放器", NotificationManager.IMPORTANCE_LOW));
            }
        }
        Intent open = new Intent(this, LocalPlayerActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        return new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle(title)
                .setContentText(sub)
                .setContentIntent(pi)
                .setOngoing(playing)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .addAction(android.R.drawable.ic_media_previous, "上一首", action(A_PREV))
                .addAction(playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
                        playing ? "暂停" : "播放", action(A_TOGGLE))
                .addAction(android.R.drawable.ic_media_next, "下一首", action(A_NEXT))
                .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
                .build();
    }

    private PendingIntent action(String a) {
        Intent it = new Intent(this, LocalPlayerService.class).setAction(a);
        return PendingIntent.getService(this, a.hashCode(), it,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private void updateNotification(String title, String sub, boolean playing) {
        try {
            startForeground(NOTIFY_ID, notification(title, sub, playing));
        } catch (Throwable t) {
            Log.w(TAG, "notify", t);
        }
    }

    // ------------------------------------------------------------ 焦点 / 唤醒锁

    private void requestFocus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (focusRequest == null) {
                    focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                            .setAudioAttributes(new AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                    .build())
                            .setOnAudioFocusChangeListener(change -> {
                                if (change == AudioManager.AUDIOFOCUS_LOSS) {
                                    pause();
                                } else if (change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                                        || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
                                    pause();
                                }
                            })
                            .build();
                }
                audio.requestAudioFocus(focusRequest);
            } else {
                //noinspection deprecation
                audio.requestAudioFocus(null, AudioManager.STREAM_MUSIC,
                        AudioManager.AUDIOFOCUS_GAIN);
            }
        } catch (Throwable ignored) {
        }
    }

    private void abandonFocus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
                audio.abandonAudioFocusRequest(focusRequest);
            } else {
                //noinspection deprecation
                audio.abandonAudioFocus(null);
            }
        } catch (Throwable ignored) {
        }
    }

    private void acquireWake() {
        try {
            if (wakeLock == null) {
                PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
                if (pm != null) {
                    wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mw:localplayer");
                }
            }
            if (wakeLock != null && !wakeLock.isHeld()) {
                wakeLock.acquire(10 * 60 * 1000L);
            }
        } catch (Throwable ignored) {
        }
    }

    private void releaseWake() {
        try {
            if (wakeLock != null && wakeLock.isHeld()) {
                wakeLock.release();
            }
        } catch (Throwable ignored) {
        }
    }
}
