package com.mineways.music;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.audiofx.BassBoost;
import android.media.audiofx.Equalizer;
import android.media.audiofx.LoudnessEnhancer;
import android.media.audiofx.Virtualizer;
import android.os.Build;
import android.util.Log;

import org.json.JSONObject;

/**
 * 音效引擎：给 MediaPlayer 的 audioSession 挂一串 {@code android.media.audiofx} 效果器。
 *
 * <p><b>先说清楚边界</b>（接入文档 §7 + 音效文档 §0）：
 * <ul>
 *   <li><b>音源保真度</b>：KGM 解密出来就是母带原始字节（96 kHz / 24 bit / 3437 kbps 那种），
 *       位级无损，这部分由 {@link KgmCore} 保证；</li>
 *   <li><b>音效</b>：酷狗客户端那套「蝰蛇音效」= OpenAL Soft 的 4 段 EQ + 卷积 + HRTF，
 *       是<b>实时运算</b>，不在文件里。第三方播放器想有类似听感只能自己挂 DSP ——
 *       就是本类干的事。</li>
 * </ul>
 *
 * <p>用系统 audiofx 而不是自己搬 OpenAL：一是 {@code libOpenSLES} 级别的移植量巨大，
 * 二是系统效果器由厂商音频 HAL 实现（很多机型底层就是同一套 biquad），
 * 在手机上更省电、延迟更低、不会和蓝牙/耳机通路打架。
 *
 * <p>四个开关：
 * <pre>
 *   EQ        5 段均衡（60 / 230 / 910 / 3.6k / 14k），只保留一条精心设计的预设
 *   BASS      低音增强（0-1000 毫贝）
 *   SURROUND  虚拟环绕（0-1000 毫贝，耳机时最明显）
 *   LOUD      响度增益（0-1500 毫贝，补偿小音量下的等响曲线）
 * </pre>
 *
 * <p>所有设置持久化在 SharedPreferences，下次播放自动恢复；每次 {@link #attach(int)}
 * 都重新建效果器（audioSessionId 换了旧的就没用了）。
 */
public final class AudioFx {

    private static final String TAG = "MwAudioFx";
    private static final String SP = "mw_audio_fx";

    public static final String K_EQ_ON = "eq_on";
    public static final String K_EQ_PRESET = "eq_preset";
    public static final String K_BASS_ON = "bass_on";
    public static final String K_BASS_LEVEL = "bass_level";
    public static final String K_SURR_ON = "surr_on";
    public static final String K_SURR_LEVEL = "surr_level";
    public static final String K_LOUD_ON = "loud_on";
    public static final String K_LOUD_LEVEL = "loud_level";

    /**
     * 两条自研 EQ 曲线：出厂默认用的是第一条。
     *
     * <p><b>「旗舰均衡」不是拍脑袋调的</b>：数据来自 {@code kgm_unlock/docs/接入文档.md}
     * 对旗舰音效核（加密的 7507）等效实现的<b>实测频响</b>——
     * <pre>
     *   20Hz −4.85 | 49Hz +1.50 | 90Hz +1.45 | 221Hz −0.10 | 403Hz −0.93
     *   992Hz 0.00 | 1809Hz +1.34 | 4455Hz +0.87 | 8123Hz +0.51
     *   14811Hz +1.49 | 20000Hz +1.62
     * </pre>
     * 把这条曲线<b>对数插值</b>到系统 Equalizer 的 5 个中心频率（60/230/910/3600/14000 Hz），
     * 得到 60Hz +1.49 | 230Hz −0.14 | 910Hz −0.13 | 3.6kHz +1.02 | 14kHz +1.37。
     *
     * <p><b>「纯净人声」</b>是按人声听感单独设计的：60Hz 切掉低频轰鸣、230Hz 去浑浊、
     * 910Hz 抬人声厚度、3.6kHz 抬齿音前的清晰度、14kHz 只给一点点空气感（多了会刺）。
     */
    public static final String[] PRESET_NAMES = {
            "旗舰均衡",
            "纯净人声"
    };

    /** 单位毫贝（1 dB = 100 mB），顺序对应 60 / 230 / 910 / 3600 / 14000 Hz。 */
    private static final int[][] PRESET_GAINS = {
            {149, -14, -13, 102, 137},      // 旗舰均衡
            {-320, -80, 220, 260, 60}       // 纯净人声
    };

    /** 每条曲线的一句话说明，界面直接展示。 */
    public static final String[] PRESET_DESCS = {
            "实测频响反推：低频微抬、中频干净、两端通透",
            "人声贴耳：切低频轰鸣、去浑浊、抬清晰度"
    };

    /** 兼容旧调用点，等同第一条。 */
    @Deprecated
    public static final String PRESET_DESC = PRESET_DESCS[0];

    /**
     * 出厂默认就是「调好的一套」，不需要用户去拨滑块。
     * 用户手动改过（存进 SP）之后就以用户值为准，不会被默认值覆盖。
     */
    private static final boolean DEF_EQ_ON = true;
    private static final boolean DEF_BASS_ON = true;
    private static final boolean DEF_SURR_ON = true;
    private static final boolean DEF_LOUD_ON = true;
    /** 低音：只做轻微垫底，过多会糊掉人声。 */
    private static final int DEF_BASS_LEVEL = 320;
    /** 环绕：轻量展开声场，拉满会让人声发虚。 */
    private static final int DEF_SURR_LEVEL = 260;
    /** 响度：补偿小音量下的等响曲线，属于「听着更满」而不是「更响」。 */
    private static final int DEF_LOUD_LEVEL = 220;

    private final Context ctx;
    private Equalizer eq;
    private BassBoost bass;
    private Virtualizer surr;
    private LoudnessEnhancer loud;
    private int session = 0;

    public AudioFx(Context c) {
        this.ctx = c.getApplicationContext();
    }

    private SharedPreferences sp() {
        return ctx.getSharedPreferences(SP, Context.MODE_PRIVATE);
    }

    // ------------------------------------------------------------ 挂载

    /**
     * 挂到某个 audioSession。必须在 MediaPlayer 创建之后调。
     *
     * <p>任何一步失败都只记日志、不抛 —— 有些机型没有 Virtualizer（返回
     * {@code ERROR_NO_INIT}），不能让一个效果器把整个播放流程搞崩。
     */
    public void attach(int audioSessionId) {
        detach();
        if (audioSessionId == 0) {
            return;
        }
        session = audioSessionId;

        if (sp().getBoolean(K_EQ_ON, DEF_EQ_ON)) {
            applyEq(true);
        }
        if (sp().getBoolean(K_BASS_ON, DEF_BASS_ON)) {
            applyBass(true);
        }
        if (sp().getBoolean(K_SURR_ON, DEF_SURR_ON)) {
            applySurround(true);
        }
        if (sp().getBoolean(K_LOUD_ON, DEF_LOUD_ON)) {
            applyLoud(true);
        }
    }

    public void detach() {
        release(eq);
        release(bass);
        release(surr);
        release(loud);
        eq = null;
        bass = null;
        surr = null;
        loud = null;
        session = 0;
    }

    private static void release(Object fx) {
        if (fx == null) {
            return;
        }
        try {
            if (fx instanceof Equalizer) {
                ((Equalizer) fx).release();
            } else if (fx instanceof BassBoost) {
                ((BassBoost) fx).release();
            } else if (fx instanceof Virtualizer) {
                ((Virtualizer) fx).release();
            } else if (fx instanceof LoudnessEnhancer) {
                ((LoudnessEnhancer) fx).release();
            }
        } catch (Throwable ignored) {
        }
    }

    // ------------------------------------------------------------ EQ

    /** 开关均衡器。 */
    public boolean applyEq(boolean on) {
        sp().edit().putBoolean(K_EQ_ON, on).apply();
        if (!on) {
            if (eq != null) {
                try {
                    eq.setEnabled(false);
                } catch (Throwable ignored) {
                }
            }
            return true;
        }
        if (session == 0) {
            return false;
        }
        try {
            if (eq == null) {
                eq = new Equalizer(0, session);
                eq.setEnabled(true);
            }
            eq.setEnabled(true);
            applyPresetGains();
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "EQ 不可用", t);
            return false;
        }
    }

    /**
     * 当前 EQ 预设序号。
     *
     * <p>必须夹取：老版本存过 0~6，现在只留一条预设，直接拿旧值去索引数组会越界崩溃。
     */
    public int eqPreset() {
        int v = sp().getInt(K_EQ_PRESET, 0);
        if (v < 0 || v >= PRESET_NAMES.length) {
            v = 0;
            sp().edit().putInt(K_EQ_PRESET, 0).apply();
        }
        return v;
    }

    /** 切 EQ 预设。 */
    public boolean setEqPreset(int index) {
        int i = Math.max(0, Math.min(PRESET_GAINS.length - 1, index));
        sp().edit().putInt(K_EQ_PRESET, i).apply();
        if (eq == null) {
            return applyEq(true);
        }
        applyPresetGains();
        return true;
    }

    private void applyPresetGains() {
        if (eq == null) {
            return;
        }
        try {
            short bands = eq.getNumberOfBands();
            int[] gains = PRESET_GAINS[eqPreset()];
            short min = eq.getBandLevelRange()[0];
            short max = eq.getBandLevelRange()[1];
            for (short b = 0; b < bands; b++) {
                // 把 5 档预设映射到设备实际的 band 数（有的机型 5 段，有的 10 段）
                int idx = bands <= 1 ? 0 : Math.round(b * (gains.length - 1) / (float) (bands - 1));
                short g = (short) Math.max(min, Math.min(max, gains[idx]));
                eq.setBandLevel(b, g);
            }
        } catch (Throwable t) {
            Log.w(TAG, "EQ 设增益失败", t);
        }
    }

    /** EQ 频段信息（给界面画滑块用）：{中心频率Hz, 当前增益mB, 最小, 最大}。 */
    public int[][] eqBands() {
        if (eq == null) {
            return new int[0][];
        }
        try {
            short bands = eq.getNumberOfBands();
            short[] range = eq.getBandLevelRange();
            int[][] out = new int[bands][];
            for (short b = 0; b < bands; b++) {
                out[b] = new int[]{eq.getCenterFreq(b) / 1000, eq.getBandLevel(b), range[0], range[1]};
            }
            return out;
        } catch (Throwable t) {
            return new int[0][];
        }
    }

    // ------------------------------------------------------------ 低音

    public boolean applyBass(boolean on) {
        sp().edit().putBoolean(K_BASS_ON, on).apply();
        if (!on) {
            if (bass != null) {
                try {
                    bass.setEnabled(false);
                } catch (Throwable ignored) {
                }
            }
            return true;
        }
        if (session == 0) {
            return false;
        }
        try {
            if (bass == null) {
                bass = new BassBoost(0, session);
            }
            bass.setEnabled(true);
            short level = (short) Math.max(0, Math.min(1000, sp().getInt(K_BASS_LEVEL, DEF_BASS_LEVEL)));
            if (bass.getStrengthSupported()) {
                bass.setStrength(level);
            }
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "低音增强不可用", t);
            return false;
        }
    }

    public int bassLevel() {
        return sp().getInt(K_BASS_LEVEL, DEF_BASS_LEVEL);
    }

    public void setBassLevel(int level) {
        int v = Math.max(0, Math.min(1000, level));
        sp().edit().putInt(K_BASS_LEVEL, v).apply();
        if (bass != null) {
            try {
                if (bass.getStrengthSupported()) {
                    bass.setStrength((short) v);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    // ------------------------------------------------------------ 环绕

    public boolean applySurround(boolean on) {
        sp().edit().putBoolean(K_SURR_ON, on).apply();
        if (!on) {
            if (surr != null) {
                try {
                    surr.setEnabled(false);
                } catch (Throwable ignored) {
                }
            }
            return true;
        }
        if (session == 0) {
            return false;
        }
        try {
            if (surr == null) {
                surr = new Virtualizer(0, session);
            }
            surr.setEnabled(true);
            short level = (short) Math.max(0, Math.min(1000, sp().getInt(K_SURR_LEVEL, DEF_SURR_LEVEL)));
            if (surr.getStrengthSupported()) {
                surr.setStrength(level);
            }
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "虚拟环绕不可用", t);
            return false;
        }
    }

    public int surroundLevel() {
        return sp().getInt(K_SURR_LEVEL, DEF_SURR_LEVEL);
    }

    public void setSurroundLevel(int level) {
        int v = Math.max(0, Math.min(1000, level));
        sp().edit().putInt(K_SURR_LEVEL, v).apply();
        if (surr != null) {
            try {
                if (surr.getStrengthSupported()) {
                    surr.setStrength((short) v);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    // ------------------------------------------------------------ 响度

    public boolean applyLoud(boolean on) {
        sp().edit().putBoolean(K_LOUD_ON, on).apply();
        if (!on) {
            if (loud != null) {
                try {
                    loud.setEnabled(false);
                } catch (Throwable ignored) {
                }
            }
            return true;
        }
        if (session == 0) {
            return false;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.KITKAT) {
            return false;
        }
        try {
            if (loud == null) {
                loud = new LoudnessEnhancer(session);
            }
            loud.setEnabled(true);
            loud.setTargetGain(Math.max(0, Math.min(1500, sp().getInt(K_LOUD_LEVEL, DEF_LOUD_LEVEL))));
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "响度增强不可用", t);
            return false;
        }
    }

    public int loudLevel() {
        return sp().getInt(K_LOUD_LEVEL, DEF_LOUD_LEVEL);
    }

    public void setLoudLevel(int level) {
        int v = Math.max(0, Math.min(1500, level));
        sp().edit().putInt(K_LOUD_LEVEL, v).apply();
        if (loud != null) {
            try {
                loud.setTargetGain(v);
            } catch (Throwable ignored) {
            }
        }
    }

    // ------------------------------------------------------------ 状态

    /** 是否有任何音效开启（给界面画角标）。 */
    public boolean anyOn() {
        SharedPreferences p = sp();
        return p.getBoolean(K_EQ_ON, DEF_EQ_ON) || p.getBoolean(K_BASS_ON, DEF_BASS_ON)
                || p.getBoolean(K_SURR_ON, DEF_SURR_ON) || p.getBoolean(K_LOUD_ON, DEF_LOUD_ON);
    }

    /** 当前状态快照（JSON），给网页/诊断用。 */
    public String stateJson() {
        try {
            JSONObject o = new JSONObject();
            o.put("eqOn", sp().getBoolean(K_EQ_ON, false));
            o.put("eqPreset", eqPreset());
            o.put("eqPresetName", PRESET_NAMES[eqPreset()]);
            o.put("bassOn", sp().getBoolean(K_BASS_ON, false));
            o.put("bassLevel", bassLevel());
            o.put("surroundOn", sp().getBoolean(K_SURR_ON, false));
            o.put("surroundLevel", surroundLevel());
            o.put("loudOn", sp().getBoolean(K_LOUD_ON, false));
            o.put("loudLevel", loudLevel());
            o.put("attached", session != 0);
            o.put("bassAvailable", bass != null);
            o.put("surroundAvailable", surr != null);
            return o.toString();
        } catch (Throwable t) {
            return "{}";
        }
    }

    /** 全部关掉（一键还原）。 */
    public void resetAll() {
        sp().edit()
                .putBoolean(K_EQ_ON, false)
                .putBoolean(K_BASS_ON, false)
                .putBoolean(K_SURR_ON, false)
                .putBoolean(K_LOUD_ON, false)
                .apply();
        applyEq(false);
        applyBass(false);
        applySurround(false);
        applyLoud(false);
    }
}
