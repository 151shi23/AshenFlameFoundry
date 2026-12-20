// 卤蛋臻享母带-V DSP 内核实现。见 dsp_core.h 的说明。
#include "dsp_core.h"

#include <math.h>
#include <new>
#include <stdlib.h>
#include <string.h>

namespace {

// ------------------------------------------------------------ 母带 EQ 曲线

// 母带 EQ 曲线（2026-12-11 用户定版：激进旗舰派，对齐酷狗旗舰「一听就有」的力度）。
// 母带 EQ 曲线（2026-12-11 五次定版 v5：Harman「最偏好」量级）。
// v4（±3dB 保守端）在蓝牙耳机上不可闻；改用 Olive/Welti 研究的「最偏好」量级
// ——Harman 头戴耳机目标低频约 +6dB、楼氏研究支持 10kHz+ 空气感。工程纪律不变：
// 宽 Q、中频 500Hz–2kHz 仍不动、无激励、低频单声道、限幅只兜峰值：
struct EqSpec {
    int type;        // 0=highpass 1=lowshelf 2=peaking 3=highshelf 4=lowpass 5=highpass
    double f0;
    double q;        // peaking/highpass 用 Q，shelf 用斜率 S
    double gain_db;
};

const EqSpec kEq[] = {
    {0, 20.0,    0.7071, 0.0},   // 去次声隆隆
    {1, 70.0,    0.65,   5.5},   // Harman 最偏好低频重量（宽 shelf 平缓，低频单声道兜底）
    {2, 250.0,   0.7,   -1.2},   // 宽 Q 清低频抬升带来的浑浊
    {2, 3000.0,  0.8,    1.5},   // 人声存在感（蓝牙/外放频段也能感知）
    {3, 11000.0, 0.6,    2.8},   // 空气感（Knowles 研究；蓝牙滚降后仍贡献开放感）
};

const int kEqBands = (int) (sizeof(kEq) / sizeof(kEq[0]));

// RBJ TDF2 双二阶，系数归一到 a0=1。
struct Biquad {
    double b0, b1, b2, a1, a2;
    double z1, z2;
};

Biquad biquad_make(const EqSpec &s, double fs) {
    Biquad b;
    memset(&b, 0, sizeof(b));
    double w0 = 2.0 * M_PI * s.f0 / fs;
    if (w0 <= 0.0 || w0 >= M_PI) {
        b.b0 = 1.0; // 频率落在率域之外：直通
        return b;
    }
    double cw = cos(w0), sw = sin(w0);
    double a0, a1, a2;
    if (s.type == 0) { // highpass Butterworth
        double alpha = sw / (2.0 * s.q);
        b.b0 = (1.0 + cw) / 2.0;
        b.b1 = -(1.0 + cw);
        b.b2 = (1.0 + cw) / 2.0;
        a0 = 1.0 + alpha;
        a1 = -2.0 * cw;
        a2 = 1.0 - alpha;
    } else if (s.type == 4) { // lowpass（谐波激励用）
        double alpha = sw / (2.0 * s.q);
        b.b0 = (1.0 - cw) / 2.0;
        b.b1 = 1.0 - cw;
        b.b2 = (1.0 - cw) / 2.0;
        a0 = 1.0 + alpha;
        a1 = -2.0 * cw;
        a2 = 1.0 - alpha;
    } else if (s.type == 5) { // highpass（谐波激励用）
        double alpha = sw / (2.0 * s.q);
        b.b0 = (1.0 + cw) / 2.0;
        b.b1 = -(1.0 + cw);
        b.b2 = (1.0 + cw) / 2.0;
        a0 = 1.0 + alpha;
        a1 = -2.0 * cw;
        a2 = 1.0 - alpha;
    } else {
        double A = pow(10.0, s.gain_db / 40.0);
        if (s.type == 2) { // peaking
            double alpha = sw / (2.0 * s.q);
            b.b0 = 1.0 + alpha * A;
            b.b1 = -2.0 * cw;
            b.b2 = 1.0 - alpha * A;
            a0 = 1.0 + alpha / A;
            a1 = -2.0 * cw;
            a2 = 1.0 - alpha / A;
        } else { // shelf（1=low 3=high）
            double sq = sqrt((A + 1.0 / A) * (1.0 / s.q - 1.0) + 2.0) * sw / 2.0;
            if (s.type == 1) {
                b.b0 = A * ((A + 1.0) - (A - 1.0) * cw + 2.0 * sqrt(A) * sq);
                b.b1 = 2.0 * A * ((A - 1.0) - (A + 1.0) * cw);
                b.b2 = A * ((A + 1.0) - (A - 1.0) * cw - 2.0 * sqrt(A) * sq);
                a0 = (A + 1.0) + (A - 1.0) * cw + 2.0 * sqrt(A) * sq;
                a1 = -2.0 * ((A - 1.0) + (A + 1.0) * cw);
                a2 = (A + 1.0) + (A - 1.0) * cw - 2.0 * sqrt(A) * sq;
            } else {
                b.b0 = A * ((A + 1.0) + (A - 1.0) * cw + 2.0 * sqrt(A) * sq);
                b.b1 = -2.0 * A * ((A - 1.0) + (A + 1.0) * cw);
                b.b2 = A * ((A + 1.0) + (A - 1.0) * cw - 2.0 * sqrt(A) * sq);
                a0 = (A + 1.0) - (A - 1.0) * cw + 2.0 * sqrt(A) * sq;
                a1 = 2.0 * ((A - 1.0) - (A + 1.0) * cw);
                a2 = (A + 1.0) - (A - 1.0) * cw - 2.0 * sqrt(A) * sq;
            }
        }
    }
    b.b0 /= a0; b.b1 /= a0; b.b2 /= a0; a1 /= a0; a2 /= a0;
    return b;
}

// 入口卫生（2026-12-12 v28）：解码器吐出的样本先过一道闸。
// 用 !(x > -4 && x < 4) 而不是 fabsf 比较，NaN 会被一并拦下（NaN 与任何数比较皆假）。
inline float sanitizeIn(float x) {
    return (x > -4.0f && x < 4.0f) ? x : 0.0f;
}

inline float sanitizeOut(float x) {
    return (x > -2.0f && x < 2.0f) ? x : 0.0f;
}

inline void biquad_run(const Biquad &b, double &z1, double &z2, float &x) {
    double in = x;
    double y = b.b0 * in + z1;
    z1 = b.b1 * in - b.a1 * y + z2;
    z2 = b.b2 * in - b.a2 * y;
    // 发散保护：IIR 状态一旦被 Inf/NaN 污染就是永久的 —— 之后每一帧都输出 NaN，
    // 写出去被钳成 0，听感就是「整条链从此彻底静音」。所以这里一发现越界立刻
    // 钳位并清零状态，让链路一个样本之内自愈，而不是永久报废。
    if (!(y > -4.0 && y < 4.0)) {
        y = 0.0;
        z1 = 0.0;
        z2 = 0.0;
    } else if (!(z1 > -64.0 && z1 < 64.0) || !(z2 > -64.0 && z2 < 64.0)) {
        z1 = 0.0;
        z2 = 0.0;
    }
    x = (float) y;
}

// ------------------------------------------------------------ Kaiser-sinc 重采样表

const int kTaps = 64;      // 每相位 64 tap（半宽 32）
const int kPhases = 1024;  // 相位表档数，运行期相邻两档线性插值
const int kHist = 256;     // 输入历史环形缓冲帧数

double bessel_i0(double x) {
    // I0 幂级数；beta=9 时十几项收敛到 1e-12
    double sum = 1.0, term = 1.0;
    for (int i = 1; i < 60; i++) {
        term *= (x / 2.0) * (x / 2.0) / (double) (i * i);
        sum += term;
        if (term < 1e-12 * sum) break;
    }
    return sum;
}

struct Resampler {
    double step;                  // 每个输出样本对应的输入步进（in_rate/out_rate）
    double pos;                   // 下一输出样本中心（输入绝对索引，double）
    float table[kPhases + 1][kTaps];
    float histL[kHist], histR[kHist];
    long histBase;                // 环形槽 0 对应的输入绝对索引
    int histFill;                 // 自 histBase 起的连续有效帧数（≤kHist）
    bool active;                  // in_rate==out_rate 时旁路

    void build(int ir, int orr) {
        step = (double) ir / (double) orr;
        pos = 0.0;
        // 预填充 64 帧零历史（histBase 为负）：pos 从 0 起步时取数窗需要
        // [pos-31, pos+32]，流开始前的历史必须按零补齐，否则首帧就死锁不出声
        histBase = -(long) kTaps;
        histFill = kTaps;
        active = (ir != orr);
        if (!active) return;
        double fc = 0.45 * (ir < orr ? ir : orr) / (double) ir; // 归一到输入奈奎斯特
        double beta = 9.0;
        double i0b = bessel_i0(beta);
        for (int p = 0; p <= kPhases; p++) {
            double frac = (double) p / (double) kPhases;
            double sum = 0.0;
            for (int k = 0; k < kTaps; k++) {
                double t = (double) (k - (kTaps / 2 - 1)) - frac;
                double sinc = t == 0.0 ? 2.0 * fc
                        : sin(2.0 * M_PI * fc * t) / (M_PI * t);
                double r = t / (double) (kTaps / 2);
                double w = (r >= -1.0 && r <= 1.0)
                        ? bessel_i0(beta * sqrt(1.0 - r * r)) / i0b : 0.0;
                table[p][k] = (float) (sinc * w);
                sum += table[p][k];
            }
            if (sum > 0.0) {
                for (int k = 0; k < kTaps; k++) table[p][k] = (float) (table[p][k] / sum);
            }
        }
    }

    inline void push(float l, float r) {
        int slot = (int) ((histBase + histFill) & (kHist - 1));
        histL[slot] = l;
        histR[slot] = r;
        histFill++;
        if (histFill > kHist) {
            histBase += histFill - kHist;
            histFill = kHist;
        }
    }

    inline float at(int ch, long idx) const {
        int slot = (int) (idx & (kHist - 1));
        return ch == 0 ? histL[slot] : histR[slot];
    }
};

// ------------------------------------------------------------ 前视限幅器

const int kLimCap = 4096;

struct Limiter {
    float ceiling;            // 线性（0.9441 ≈ −0.5 dBFS）
    int look;                 // 前视帧数（3ms@48k = 144）
    float dL[kLimCap], dR[kLimCap]; // 延迟线（帧 n 存槽 n % cap）
    float gReq[kLimCap];      // 每帧要求的增益
    long written;             // 已写入总帧数
    float gCur;               // 当前增益
    float drop;               // 每帧最大下降倍率（attack τ=0.5ms）
    float relCoef;            // release 单极点系数（120ms）

    void init(float ceilDb, float rate) {
        ceiling = powf(10.0f, ceilDb / 20.0f);
        look = (int) (rate * 0.005f); // 5ms 前视：更稳的瞬态兜底，不做响度战争
        if (look < 8) look = 8;
        if (look > kLimCap / 4) look = kLimCap / 4;
        written = 0;
        gCur = 1.0f;
        // 下降用"每帧最多乘 drop"的限速 + 钳位到 gMin：纯单极点在快瞬态上
        // 会欠衰减（2ms τ 对 3ms 前视只走 ~78%），输出会冲破 ceiling。
        drop = expf(-1.0f / (rate * 0.0005f));
        relCoef = expf(-1.0f / (rate * 0.250f)); // release 250ms：慢恢复不泵感
        for (int i = 0; i < kLimCap; i++) { dL[i] = 0; dR[i] = 0; gReq[i] = 1.0f; }
    }
};

// ------------------------------------------------------------ 主结构

const int kMaxCh = 8;

struct Mt {
    MtConfig cfg;
    Resampler rs;
    Biquad eqL[8], eqR[8];
    // 低频单声道：side 信号 120Hz 以下压平（外放/俱乐部低频不失散，声像更紧），
    // 中高频按 cfg.width 展开。专业做法（elliptical EQ），替代被嘲的大宽度。
    Biquad sideHpf;
    Limiter lim;
    unsigned long ditherSeed;
    // 运行统计（诊断）
    long long statIn, statOut;
    double statInPeak, statOutPeak;
    double statFirst[8];
    int statFirstN;
    // 上一次 mt_process 实际吃掉的输入帧数（Java 侧必须按它推进 startFrame，
    // 不能拿返回的「输出帧数」当输入偏移 —— 重采样是 2:1，那样会重复喂同一段）。
    int lastInUsed;
};

inline float randUniform(unsigned long &seed) {
    seed ^= seed << 13;
    seed ^= seed >> 7;
    seed ^= seed << 17;
    return (float) ((double) (seed >> 11) / 9007199254740992.0);
}

inline short pcm16(float x) {
    // NaN / ±Inf 先归零：lrintf 收到 NaN 是未定义行为，实测会被钳成 INT_MIN，
    // 反而变成一记满幅负峰（听感爆音）。归零最安全。
    if (!(x > -32768.0f && x < 32768.0f)) return 0;
    if (x > 32767.0f) x = 32767.0f;
    if (x < -32768.0f) x = -32768.0f;
    return (short) lrintf(x);
}

inline short tpdf16(float x, unsigned long &seed) {
    float u1 = randUniform(seed) - 0.5f;
    float u2 = randUniform(seed) - 0.5f;
    return pcm16(x + (u1 + u2)); // ±1 LSB 三角分布
}

} // namespace

extern "C" {

void *mt_create(const MtConfig *cfg) {
    if (!cfg) return NULL;
    if (cfg->in_rate < 8000 || cfg->in_rate > 384000) return NULL;
    if (cfg->out_rate < 8000 || cfg->out_rate > 384000) return NULL;
    if (cfg->in_channels < 1 || cfg->in_channels > kMaxCh) return NULL;
    Mt *m = new (std::nothrow) Mt();
    if (!m) return NULL;
    memset(m, 0, sizeof(Mt));
    m->cfg = *cfg;
    m->ditherSeed = 0x9E3779B97F4A7C15UL;
    m->rs.build(cfg->in_rate, cfg->out_rate);
    for (int i = 0; i < kEqBands; i++) {
        m->eqL[i] = biquad_make(kEq[i], cfg->out_rate);
        m->eqR[i] = biquad_make(kEq[i], cfg->out_rate);
        if (cfg->eq_bypass) { // 自检直通：置单位响应
            m->eqL[i].b0 = 1.0; m->eqL[i].b1 = 0; m->eqL[i].b2 = 0;
            m->eqL[i].a1 = 0;   m->eqL[i].a2 = 0; m->eqL[i].z1 = 0; m->eqL[i].z2 = 0;
            m->eqR[i] = m->eqL[i];
        }
    }
    // 低频单声道的 side 高通（始终生效；T1 用相关内容 side=0 不受影响）
    {
        EqSpec hp = {5, 120.0, 0.7071, 0.0};
        m->sideHpf = biquad_make(hp, cfg->out_rate);
    }
    m->lim.init(-1.0f, (float) cfg->out_rate);
    return m;
}

// 折成双声道 float（单声道复制、>2 声道按奇偶平均下混），in_int16 时归一到 [-1,1)
inline void toStereo(const Mt *m, const void *in, int i, float &l, float &r) {
    const int ch = m->cfg.in_channels;
    float a, b;
    if (m->cfg.in_int16) {
        const short *s = (const short *) in;
        a = s[(size_t) i * ch] / 32768.0f;
        b = ch >= 2 ? s[(size_t) i * ch + 1] / 32768.0f : a;
        if (ch > 2) {
            float s2 = 0, s3 = 0;
            for (int c = 2; c < ch; c += 2) s2 += s[(size_t) i * ch + c] / 32768.0f;
            for (int c = 3; c < ch; c += 2) s3 += s[(size_t) i * ch + c] / 32768.0f;
            a = a * 0.8f + s2 * 0.5f;
            b = b * 0.8f + s3 * 0.5f;
        }
    } else {
        const float *f = (const float *) in;
        a = f[(size_t) i * ch];
        b = ch >= 2 ? f[(size_t) i * ch + 1] : a;
        if (ch > 2) {
            float s2 = 0, s3 = 0;
            for (int c = 2; c < ch; c += 2) s2 += f[(size_t) i * ch + c];
            for (int c = 3; c < ch; c += 2) s3 += f[(size_t) i * ch + c];
            a = a * 0.8f + s2 * 0.5f;
            b = b * 0.8f + s3 * 0.5f;
        }
    }
    l = sanitizeIn(a);
    r = sanitizeIn(b);
}

inline void writeOut(const Mt *m, void *out, int frame, float l, float r, unsigned long &seed) {
    if (m->cfg.out_int16) {
        short *s = (short *) out;
        if (m->cfg.dither16) {
            s[(size_t) frame * 2] = tpdf16(l * 32767.0f, seed);
            s[(size_t) frame * 2 + 1] = tpdf16(r * 32767.0f, seed);
        } else {
            s[(size_t) frame * 2] = pcm16(l * 32767.0f);
            s[(size_t) frame * 2 + 1] = pcm16(r * 32767.0f);
        }
    } else {
        float *f = (float *) out;
        f[(size_t) frame * 2] = sanitizeOut(l);
        f[(size_t) frame * 2 + 1] = sanitizeOut(r);
    }
}

// ------------------------------------------------------------ 诊断统计

inline void statIn(Mt *m, float l, float r) {
    m->statIn++;
    float p = fabsf(l) > fabsf(r) ? fabsf(l) : fabsf(r);
    if (p > m->statInPeak) m->statInPeak = p;
    if (m->statFirstN < 8) {
        m->statFirst[m->statFirstN++] = l;
        m->statFirst[m->statFirstN++] = r;
    }
}

inline void statOut(Mt *m, float l, float r) {
    m->statOut++;
    float p = fabsf(l) > fabsf(r) ? fabsf(l) : fabsf(r);
    if (p > m->statOutPeak) m->statOutPeak = p;
}

int mt_process(void *h, const void *in, int in_byte_offset, int in_frames,
        void *out, int out_cap_frames) {
    Mt *m = (Mt *) h;
    if (!m || !out || out_cap_frames <= 0) return -1;
    if (in_frames < 0 || (in_frames > 0 && !in)) return -1;
    m->lastInUsed = 0;
    if (in_frames == 0) return 0;
    // 有效输入指针（MediaCodec 的 info.offset 语义）
    in = (const char *) in + in_byte_offset;

    int emitted = 0;
    unsigned long &seed = m->ditherSeed;

    if (!m->rs.active) {
        // 等率旁路：EQ + M/S + 单帧软限幅（无前视缓存，足够防削波）
        for (int i = 0; i < in_frames && emitted < out_cap_frames; i++) {
            float l, r;
            toStereo(m, in, i, l, r);
            statIn(m, l, r);
            for (int e = 0; e < kEqBands; e++) {
                biquad_run(m->eqL[e], m->eqL[e].z1, m->eqL[e].z2, l);
                biquad_run(m->eqR[e], m->eqR[e].z1, m->eqR[e].z2, r);
            }
            float mid = (l + r) * 0.5f;
            float side = (l - r) * 0.5f;
            // 低频单声道：side 120Hz 以下压平，再按 width 展开（elliptical EQ）
            biquad_run(m->sideHpf, m->sideHpf.z1, m->sideHpf.z2, side);
            side *= m->cfg.width;
            l = mid + side; r = mid - side;
            float peak = fabsf(l) > fabsf(r) ? fabsf(l) : fabsf(r);
            float gReq = peak > m->lim.ceiling ? m->lim.ceiling / peak : 1.0f;
            if (gReq < m->lim.gCur) {
                float descend = m->lim.gCur * m->lim.drop;
                m->lim.gCur = descend < gReq ? gReq : descend;
            } else {
                m->lim.gCur += (gReq - m->lim.gCur) * (1.0f - m->lim.relCoef);
            }
            l *= m->lim.gCur; r *= m->lim.gCur;
            writeOut(m, out, emitted, l, r, seed);
            statOut(m, l, r);
            emitted++;
            m->lastInUsed = i + 1;
        }
        return emitted;
    }

    // ---- 正常路径
    Resampler &rs = m->rs;
    // 分批喂入：一次喂超过 KHIST-64 帧会冲掉 pos 还没消费到的历史（环形覆盖），
    // 令 needLo < histBase 永久成立 → 整条管线静音死锁
    int fed = 0;
    while (fed < in_frames && emitted < out_cap_frames) {
        int chunk = in_frames - fed;
        if (chunk > kHist - kTaps) chunk = kHist - kTaps;
        for (int i = 0; i < chunk; i++) {
            float l, r;
            toStereo(m, in, fed + i, l, r);
            statIn(m, l, r);
            rs.push(l, r);
        }
        fed += chunk;
        long lastIdx = rs.histBase + rs.histFill - 1;

    while (emitted < out_cap_frames) {
        long center = (long) floor(rs.pos);
        long needHi = center + (kTaps / 2);
        long needLo = center - (kTaps / 2 - 1);
        if (needHi > lastIdx || needLo < rs.histBase) break;
        double frac = rs.pos - (double) center;
        int p0 = (int) (frac * kPhases);
        if (p0 < 0) p0 = 0;
        if (p0 >= kPhases) p0 = kPhases - 1;
        double t = frac * kPhases - (double) p0;
        const float *tab0 = rs.table[p0];
        const float *tab1 = rs.table[p0 + 1];
        float l = 0, r = 0;
        long base = center - (kTaps / 2 - 1);
        for (int k = 0; k < kTaps; k++) {
            float h = tab0[k] + (float) t * (tab1[k] - tab0[k]);
            l += h * rs.at(0, base + k);
            r += h * rs.at(1, base + k);
        }
        for (int e = 0; e < kEqBands; e++) {
            biquad_run(m->eqL[e], m->eqL[e].z1, m->eqL[e].z2, l);
            biquad_run(m->eqR[e], m->eqR[e].z1, m->eqR[e].z2, r);
        }
        float mid = (l + r) * 0.5f;
        float side = (l - r) * 0.5f;
        // 低频单声道：side 120Hz 以下压平，再按 width 展开（elliptical EQ）
        biquad_run(m->sideHpf, m->sideHpf.z1, m->sideHpf.z2, side);
        side *= m->cfg.width;
        l = mid + side; r = mid - side;

        // 前视限幅：本帧推进延迟线，弹出 look 帧之前的帧，
        // 增益取弹出帧与其后 look 帧内要求的最低值（保证不超 ceiling）
        Limiter &lm = m->lim;
        long wseq = lm.written;
        int wslot = (int) (wseq % kLimCap);
        lm.dL[wslot] = l;
        lm.dR[wslot] = r;
        float peak = fabsf(l) > fabsf(r) ? fabsf(l) : fabsf(r);
        lm.gReq[wslot] = peak > lm.ceiling ? lm.ceiling / peak : 1.0f;
        lm.written++;

        long outSeq = wseq - lm.look;
        if (outSeq >= 0) {
            float gMin = 1.0f;
            for (int k = 0; k < lm.look; k++) {
                long seq = outSeq + k;
                if (seq >= lm.written) break;
                float g = lm.gReq[(int) (seq % kLimCap)];
                if (g < gMin) gMin = g;
            }
            if (gMin < lm.gCur) {
                // 限速下降，钳位不低于 gMin（保证峰值帧到位前已贴住要求增益）
                float descend = lm.gCur * lm.drop;
                lm.gCur = descend < gMin ? gMin : descend;
            } else {
                lm.gCur += (gMin - lm.gCur) * (1.0f - lm.relCoef);
            }
            int dslot = (int) (outSeq % kLimCap);
            float dl = lm.dL[dslot] * lm.gCur;
            float dr = lm.dR[dslot] * lm.gCur;
            writeOut(m, out, emitted, dl, dr, seed);
            statOut(m, dl, dr);
            emitted++;
        }
        rs.pos += rs.step;
        }
        m->lastInUsed = fed;
    }
    return emitted;
}

void mt_reset(void *h) {
    Mt *m = (Mt *) h;
    if (!m) return;
    m->lastInUsed = 0;
    m->rs.pos = 0.0;
    m->rs.histBase = -(long) kTaps;
    m->rs.histFill = kTaps;
    for (int i = 0; i < kHist; i++) { m->rs.histL[i] = 0; m->rs.histR[i] = 0; }
    for (int i = 0; i < kEqBands; i++) {
        m->eqL[i].z1 = m->eqL[i].z2 = 0.0;
        m->eqR[i].z1 = m->eqR[i].z2 = 0.0;
    }
    m->sideHpf.z1 = m->sideHpf.z2 = 0.0;
    Limiter &lm = m->lim;
    lm.written = 0;
    lm.gCur = 1.0f;
    for (int i = 0; i < kLimCap; i++) { lm.dL[i] = 0; lm.dR[i] = 0; lm.gReq[i] = 1.0f; }
    m->ditherSeed = 0x9E3779B97F4A7C15UL;
}

void mt_destroy(void *h) {
    Mt *m = (Mt *) h;
    delete m;
}

void mt_get_stats(void *h, MtStats *out) {
    if (!out) return;
    Mt *m = (Mt *) h;
    if (!m) {
        memset(out, 0, sizeof(MtStats));
        return;
    }
    out->in_frames = m->statIn;
    out->out_frames = m->statOut;
    out->in_peak = m->statInPeak;
    out->out_peak = m->statOutPeak;
    for (int i = 0; i < 8; i++) {
        out->first[i] = m->statFirst[i];
    }
}

int mt_last_in(void *h) {
    Mt *m = (Mt *) h;
    return m ? m->lastInUsed : 0;
}

// 上线自检：用一段已知的 1 kHz / −6 dB 正弦跑一遍**完整链**（重采样→EQ→M/S→限幅→int16），
// 返回输出帧数，并通过 in_peak / out_peak 回报两级峰值。
//
// 存在意义：把「DSP 会不会自己把静音放大成噪声」变成设备上的可观测事实。
// 纯看日志推断已经误导过两轮（3.27e38 那次除外），所以这里用测量代替推理：
// 自检通过（out≈in）就说明内核是线性的，问题在上游；自检不通过就是内核本身。
int mt_selftest(int in_rate, int out_rate, double *in_peak, double *out_peak) {
    if (in_rate < 8000 || in_rate > 384000 || out_rate < 8000 || out_rate > 384000) return -2;
    MtConfig c;
    memset(&c, 0, sizeof(c));
    c.in_rate = in_rate;
    c.in_channels = 2;
    c.in_int16 = 0;       // 与母带主路径一致：解码器给 float
    c.out_rate = out_rate;
    c.out_int16 = 1;      // AudioTrack 收 int16
    c.dither16 = 0;       // 自检不开抖动，否则 ±1 LSB 会污染峰值判读
    c.width = 1.15f;
    c.eq_bypass = 0;

    void *h = mt_create(&c);
    if (!h) return -3;

    const int N = 8192;
    const int CAP = 8192;
    float *in = (float *) calloc((size_t) N * 2, sizeof(float));
    short *out = (short *) calloc((size_t) CAP * 2, sizeof(short));
    if (!in || !out) {
        free(in);
        free(out);
        mt_destroy(h);
        return -4;
    }
    for (int i = 0; i < N; i++) {
        float v = (float) (0.5 * sin(2.0 * M_PI * 1000.0 * (double) i / (double) in_rate));
        in[2 * i] = v;
        in[2 * i + 1] = v;
    }

    int off = 0;
    int total = 0;
    for (int guard = 0; guard < 64 && off < N; guard++) {
        int n = mt_process(h, in, off * 8, N - off, out, CAP);
        int used = mt_last_in(h);
        if (used <= 0) break;
        off += used;
        if (n > 0) total += n;
    }
    MtStats s;
    mt_get_stats(h, &s);
    if (in_peak) *in_peak = s.in_peak;
    if (out_peak) *out_peak = s.out_peak;
    free(in);
    free(out);
    mt_destroy(h);
    return total;
}

double mt_eq_response_db(const MtConfig *cfg, double freq_hz) {    if (!cfg) return 0.0;
    double fs = cfg->out_rate;
    double mag2 = 1.0;
    for (int i = 0; i < kEqBands; i++) {
        Biquad b = biquad_make(kEq[i], fs);
        double w = 2.0 * M_PI * freq_hz / fs;
        double br = b.b0 + b.b1 * cos(w) + b.b2 * cos(2 * w);
        double bi = -(b.b1 * sin(w) + b.b2 * sin(2 * w));
        double ar = 1.0 + b.a1 * cos(w) + b.a2 * cos(2 * w);
        double ai = -(b.a1 * sin(w) + b.a2 * sin(2 * w));
        double num = br * br + bi * bi;
        double den = ar * ar + ai * ai;
        if (den <= 0.0) den = 1e-30;
        mag2 *= num / den;
    }
    return 10.0 * log10(mag2 > 1e-30 ? mag2 : 1e-30);
}

} // extern "C"
