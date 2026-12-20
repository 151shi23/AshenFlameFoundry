// 卤蛋臻享母带-V DSP 离线自检（不进 APK）。
// 与 libmasterdsp.so 编同一份 dsp_core.cpp，NDK 交叉编成 arm64 可执行，
// adb push 到 /data/local/tmp 后在真机上跑，输出 T1–T5 逐项 PASS/FAIL + JSON 汇总。
//
// 构建走 CMake 目标 mdsp_selftest（见 cpp/CMakeLists.txt）。
#include "../dsp_core.h"

#include <math.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

static int g_fail = 0;

static void report(const char *item, int pass, const char *detail) {
    printf("%s %s %s\n", pass ? "PASS" : "FAIL", item, detail);
    if (!pass) g_fail++;
}

// 稳态正弦增益（dB）：喂 0.5s 信号，丢前一半取后一半 RMS。
// mode 0=左右声道均值（相关内容），1=仅左声道（纯 side 内容用）
// antiphase=1 时右声道反相（T4 用，构造纯 side 激励）
static double measure_gain_db(const MtConfig *cfg, double freq, double amp, int mode,
        int antiphase) {
    void *h = mt_create(cfg);
    if (!h) return -999.0;
    const int inN = (int) (0.5 * cfg->in_rate);
    float *in = (float *) malloc((size_t) inN * cfg->in_channels * sizeof(float));
    int outCap = (int) (0.7 * cfg->out_rate) + 4096;
    float *out = (float *) malloc((size_t) outCap * 2 * sizeof(float));
    int got = 0;
    for (int i = 0; i < inN; i++) {
        double t = (double) i / cfg->in_rate;
        float v = (float) (amp * sin(2.0 * M_PI * freq * t));
        in[(size_t) i * 2] = v;
        in[(size_t) i * 2 + 1] = antiphase ? -v : v;
    }
    int off = 0;
    while (off < inN) {
        int chunk = 1024;
        if (off + chunk > inN) chunk = inN - off;
        int n = mt_process(h, in + (size_t) off * 2, 0, chunk,
                           out + (size_t) got * 2, outCap - got);
        if (n <= 0) break;
        got += n;
        off += chunk;
    }
    // 丢前 60%（含重采样瞬态 + 限幅前视 + release 未稳段），量后 40%
    int start = got * 6 / 10;
    double sum = 0;
    for (int i = start; i < got; i++) {
        double m = mode == 1 ? out[(size_t) i * 2]
                : 0.5 * (out[(size_t) i * 2] + out[(size_t) i * 2 + 1]);
        sum += m * m;
    }
    double rms = sqrt(sum / (double) (got - start > 0 ? got - start : 1));
    double ref = amp / sqrt(2.0);
    free(in);
    free(out);
    mt_destroy(h);
    if (ref <= 0 || rms <= 0) return -999.0;
    return 20.0 * log10(rms / ref);
}

int main() {
    printf("mdsp_selftest: master-tape-V DSP core\n");

    // ---- T1 重采样平坦度（EQ 直通、width=1、44.1k→48k、-6 dBFS 输入）
    {
        const double freqs[] = {31.5, 63, 125, 250, 500, 1000, 2000, 4000,
                                8000, 12000, 16000};
        int pass = 1;
        char detail[512];
        int pos = 0;
        double worst = 0;
        for (int i = 0; i < 11; i++) {
            MtConfig c;
            memset(&c, 0, sizeof(c));
            c.in_rate = 44100; c.in_channels = 2; c.in_int16 = 0;
            c.out_rate = 48000; c.out_int16 = 0; c.dither16 = 0;
            c.width = 1.0f; c.eq_bypass = 1;
            double g = measure_gain_db(&c, freqs[i], 0.5, 0, 0);
            double dev = fabs(g);
            if (dev > worst) worst = dev;
            if (dev > 0.3) pass = 0;
            pos += snprintf(detail + pos, sizeof(detail) - pos, "%.0fHz%+.2fdB ",
                            freqs[i], g);
        }
        char extra[64];
        snprintf(extra, sizeof(extra), "worst|dev|=%.2fdB", worst);
        strcat(detail, extra);
        report("T1-resample-flat", pass, detail);
    }

    // ---- T2 全链 vs 解析 EQ 期望（EQ 开、width=1.18、44.1k→48k）
    {
        const double freqs[] = {40, 80, 230, 520, 1000, 2800, 4000, 6500,
                                10500, 14000, 16000};
        MtConfig c;
        memset(&c, 0, sizeof(c));
        c.in_rate = 44100; c.in_channels = 2; c.in_int16 = 0;
        c.out_rate = 48000; c.out_int16 = 0; c.dither16 = 0;
        c.width = 1.0f; c.eq_bypass = 0;
        int pass = 1;
        char detail[512];
        int pos = 0;
        double worst = 0;
        for (int i = 0; i < 11; i++) {
            double expect = mt_eq_response_db(&c, freqs[i]);
            double g = measure_gain_db(&c, freqs[i], 0.5, 0, 0);
            double dev = fabs(g - expect);
            if (dev > worst) worst = dev;
            if (dev > 0.6) pass = 0;
            pos += snprintf(detail + pos, sizeof(detail) - pos,
                            "%.0fHz%+.2f/exp%+.2f ", freqs[i], g, expect);
        }
        char extra[64];
        snprintf(extra, sizeof(extra), "worst|dev|=%.2fdB", worst);
        strcat(detail, extra);
        report("T2-eq-curve", pass, detail);
    }

    // ---- T3 限幅：0 dBFS 正弦入，输出峰值 ≤ ceiling + 1e-3，无 NaN
    {
        MtConfig c;
        memset(&c, 0, sizeof(c));
        c.in_rate = 44100; c.in_channels = 2; c.in_int16 = 0;
        c.out_rate = 48000; c.out_int16 = 0; c.dither16 = 0;
        c.width = 1.0f; c.eq_bypass = 0;
        void *h = mt_create(&c);
        int pass = h != NULL;
        float peak = 0;
        int nan = 0;
        if (h) {
            const int inN = (int) (1.0 * 44100);
            int outCap = (int) (1.2 * 48000) + 4096;
            float *out = (float *) malloc((size_t) outCap * 2 * sizeof(float));
            float buf[1024 * 2];
            int got = 0, off = 0;
            while (off < inN) {
                int chunk = 1024;
                if (off + chunk > inN) chunk = inN - off;
                for (int i = 0; i < chunk; i++) {
                    double t = (double) (off + i) / 44100.0;
                    float v = (float) sin(2.0 * M_PI * 1000.0 * t); // 0 dBFS
                    buf[i * 2] = v;
                    buf[i * 2 + 1] = v;
                }
                int n = mt_process(h, buf, 0, chunk, out + (size_t) got * 2,
                                   outCap - got);
                if (n <= 0) break;
                got += n;
                off += chunk;
            }
            for (int i = 0; i < got; i++) {
                float a = out[(size_t) i * 2], b = out[(size_t) i * 2 + 1];
                if (isnan(a) || isnan(b)) nan++;
                float m = fabsf(a) > fabsf(b) ? fabsf(a) : fabsf(b);
                if (m > peak) peak = m;
            }
            free(out);
            mt_destroy(h);
        }
        float ceiling = powf(10.0f, -0.5f / 20.0f);
        pass = pass && nan == 0 && peak <= ceiling + 0.001f && peak < 1.0f;
        char detail[128];
        snprintf(detail, sizeof(detail), "peak=%.5f ceiling=%.5f nan=%d",
                 peak, ceiling, nan);
        report("T3-limiter", pass, detail);
    }

    // ---- T4 声场：反相立体声（纯 S），S 分量比 = width ±5%
    {
        MtConfig c;
        memset(&c, 0, sizeof(c));
        c.in_rate = 44100; c.in_channels = 2; c.in_int16 = 0;
        c.out_rate = 48000; c.out_int16 = 0; c.dither16 = 0;
        c.width = 1.18f; c.eq_bypass = 1;
        double g = measure_gain_db(&c, 1000.0, 0.5, 1, 1);
        double ratio = pow(10.0, g / 20.0);
        int pass = fabs(ratio - 1.18) <= 1.18 * 0.05;
        char detail[128];
        snprintf(detail, sizeof(detail), "s_ratio=%.4f expect=1.180", ratio);
        report("T4-width", pass, detail);
    }

    // ---- T5 reset 幂等：同一输入块，reset 前后逐位相等（含 dither 路径）
    {
        MtConfig c;
        memset(&c, 0, sizeof(c));
        c.in_rate = 44100; c.in_channels = 2; c.in_int16 = 1;
        c.out_rate = 48000; c.out_int16 = 1; c.dither16 = 1;
        c.width = 1.18f; c.eq_bypass = 0;
        void *h = mt_create(&c);
        int pass = h != NULL;
        if (h) {
            const int inN = 4096;
            short in[(size_t) inN * 2];
            unsigned st = 12345;
            for (int i = 0; i < inN * 2; i++) {
                st = st * 1103515245u + 12345u;
                in[i] = (short) ((int) (st >> 16) % 20000);
            }
            int outCap = 8192;
            short *a = (short *) malloc((size_t) outCap * 2 * sizeof(short));
            short *b = (short *) malloc((size_t) outCap * 2 * sizeof(short));
            int na = mt_process(h, in, 0, inN, a, outCap);
            mt_reset(h);
            int nb = mt_process(h, in, 0, inN, b, outCap);
            pass = na == nb && na > 0;
            for (int i = 0; pass && i < na * 2; i++) pass = a[i] == b[i];
            char detail[128];
            snprintf(detail, sizeof(detail), "frames=%d bitwise_equal=%d",
                     na, (int) (pass));
            report("T5-reset-idempotent", pass, detail);
            free(a);
            free(b);
            mt_destroy(h);
        } else {
            report("T5-reset-idempotent", 0, "create failed");
        }
    }

    printf("{\"fail\":%d}\n", g_fail);
    return g_fail == 0 ? 0 : 1;
}
