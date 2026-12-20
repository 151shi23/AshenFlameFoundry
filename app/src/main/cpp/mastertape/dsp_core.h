// 卤蛋臻享母带-V 自研 DSP 内核（纯可移植 C++，无 JNI / Android 依赖）。
//
// 五级链：Kaiser-sinc 重采样 → 7 段母带 EQ(biquad) → M/S 声场 → 前视限幅 → TPDF dither。
// 全程 32-bit float。算法参考公开数学（RBJ Audio EQ Cookbook、Kaiser 窗、AES TPDF），
// 实现为本工程自有代码，未复制任何开源项目源码。
//
// 同一份 dsp_core.cpp 同时编进 libmasterdsp.so（JNI 胶水在 masterdsp_jni.cpp）
// 和 mdsp_selftest 离线自检工具（tools/selftest_main.cpp）。
#ifndef MASTER_TAPE_DSP_CORE_H
#define MASTER_TAPE_DSP_CORE_H

#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

/** 管线配置。in_* 描述解码器吐出的 PCM，out_* 描述 AudioTrack 收下的 PCM。 */
typedef struct MtConfig {
    int in_rate;        // 内容采样率（如 44100 / 48000 / 96000）
    int in_channels;    // 1..8（内部统一折成双声道处理）
    int in_int16;       // 1=输入是 int16 交错，0=输入是 float 交错
    int out_rate;       // 设备混音率（通常 48000）
    int out_int16;      // 1=输出 int16（此时 dither16 才有意义），0=float
    int dither16;       // 1=输出 int16 时加 TPDF dither
    float width;        // 声场系数，1.0=不动，1.18=母带档默认
    int eq_bypass;      // 1=EQ 直通（离线自检隔离重采样器用；播放侧恒为 0）
} MtConfig;

/** 创建管线。返回句柄；失败返回 NULL（参数非法 / 内存不足）。 */
void *mt_create(const MtConfig *cfg);

/**
 * 处理一块输入。
 *   in            交错 PCM 缓冲基址（按 cfg.in_int16 解释为 float* 或 int16_t*）
 *   in_byte_offset 本块数据在 in 里的字节偏移（MediaCodec 输出 info.offset 语义）
 *   in_frames     输入帧数（每帧 in_channels 个样本，自 in_byte_offset 起）
 *   out           输出缓冲，交错立体声（float 或 int16_t，按 cfg.out_int16）
 *   out_cap_frames 输出缓冲容量（帧；每帧 2 声道）
 * 返回写出的帧数（≥0）；h 非法返回 -1。
 * 注意：重采样允许内部缓存少量输入（半窗 look-ahead），所以返回 0 不代表结束。
 */
int mt_process(void *h, const void *in, int in_byte_offset, int in_frames,
        void *out, int out_cap_frames);

/**
 * 上一次 mt_process 实际消费掉的输入帧数。
 *
 * <p>必须用它推进 Java 侧的输入偏移：返回值是「输出帧数」，重采样 2:1 时两者差一倍，
 * 拿输出帧数当输入步进会把同一段输入重复喂两遍（听感是拖慢/结巴，且越到后面越明显）。
 */
int mt_last_in(void *h);

/**
 * 上线自检：用 1 kHz / −6 dB 正弦跑一遍完整链，回报输入/输出峰值。
 *
 * <p>返回输出帧数（≥0），失败返回负数。自检与播放用的是同一份代码，所以
 * {@code out_peak ≈ 0.5} 就说明内核是线性的；明显偏大就是内核自身有增益/发散。
 */
int mt_selftest(int in_rate, int out_rate, double *in_peak, double *out_peak);

/** 复位全部状态（seek 后调用）：清重采样相位/历史、EQ、限幅包络、dither 种子。 */
void mt_reset(void *h);

void mt_destroy(void *h);

/** 运行统计（Java 侧诊断用）。first[] = 最初 8 个输入样本（2ch×4 帧，判断解码器吐零/NaN）。 */
typedef struct MtStats {
    long long in_frames;   // 累计喂入帧数
    long long out_frames;  // 累计产出帧数
    double in_peak;        // 见过的输入样本最大绝对值
    double out_peak;       // 见过的输出样本最大绝对值
    double first[8];       // 最初 8 个输入样本原值
} MtStats;

void mt_get_stats(void *h, MtStats *out);

/** EQ 级联在输出率下的解析幅频（dB，参考 0 dB=1.0），给自检工具对照实测曲线。 */
double mt_eq_response_db(const MtConfig *cfg, double freq_hz);

#ifdef __cplusplus
}
#endif

#endif // MASTER_TAPE_DSP_CORE_H
