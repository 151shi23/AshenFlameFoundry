// libmasterdsp 的 JNI 薄胶水：把 com.mineways.music.MasterTapeNative 的四个
// native 方法转接到 dsp_core.h 的 C 接口。缓冲统一走 direct ByteBuffer（零拷贝）。
#include "dsp_core.h"

#include <jni.h>

extern "C"
JNIEXPORT jlong JNICALL
Java_com_mineways_music_MasterTapeNative_nativeInit(
        JNIEnv *, jclass,
        jint inRate, jint inChannels, jboolean inInt16,
        jint outRate, jboolean outInt16, jboolean dither16, jfloat width) {
    MtConfig c;
    c.in_rate = inRate;
    c.in_channels = inChannels;
    c.in_int16 = inInt16 ? 1 : 0;
    c.out_rate = outRate;
    c.out_int16 = outInt16 ? 1 : 0;
    c.dither16 = dither16 ? 1 : 0;
    c.width = width;
    c.eq_bypass = 0;
    return (jlong) (intptr_t) mt_create(&c);
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_mineways_music_MasterTapeNative_nativeProcess(
        JNIEnv *env, jclass, jlong h,
        jobject inBuf, jint inByteOffset, jint inFrames,
        jobject outBuf, jint outCapFrames) {
    if (h == 0 || inBuf == NULL || outBuf == NULL) return -1;
    void *in = env->GetDirectBufferAddress(inBuf);
    void *out = env->GetDirectBufferAddress(outBuf);
    if ((in == NULL && inFrames > 0) || out == NULL) return -1;
    return mt_process((void *) (intptr_t) h, in, inByteOffset, inFrames, out, outCapFrames);
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_mineways_music_MasterTapeNative_nativeLastInputFrames(
        JNIEnv *, jclass, jlong h) {
    return (jint) mt_last_in((void *) (intptr_t) h);
}

extern "C"
JNIEXPORT void JNICALL
Java_com_mineways_music_MasterTapeNative_nativeReset(JNIEnv *, jclass, jlong h) {
    mt_reset((void *) (intptr_t) h);
}

extern "C"
JNIEXPORT void JNICALL
Java_com_mineways_music_MasterTapeNative_nativeRelease(JNIEnv *, jclass, jlong h) {
    mt_destroy((void *) (intptr_t) h);
}

extern "C"
JNIEXPORT jdoubleArray JNICALL
Java_com_mineways_music_MasterTapeNative_nativeSelfTest(
        JNIEnv *env, jclass, jint inRate, jint outRate) {
    double ip = 0, op = 0;
    int frames = mt_selftest(inRate, outRate, &ip, &op);
    jdoubleArray arr = env->NewDoubleArray(3);
    if (arr == NULL) return NULL;
    double v[3] = {(double) frames, ip, op};
    env->SetDoubleArrayRegion(arr, 0, 3, v);
    return arr;
}

extern "C"
JNIEXPORT jdoubleArray JNICALL
Java_com_mineways_music_MasterTapeNative_nativeStats(
        JNIEnv *env, jclass, jlong h) {
    MtStats s;
    mt_get_stats((void *) (intptr_t) h, &s);
    jdoubleArray arr = env->NewDoubleArray(12);
    if (arr == NULL) return NULL;
    double v[12] = {
        (double) s.in_frames, (double) s.out_frames, s.in_peak, s.out_peak,
        s.first[0], s.first[1], s.first[2], s.first[3],
        s.first[4], s.first[5], s.first[6], s.first[7],
    };
    env->SetDoubleArrayRegion(arr, 0, 12, v);
    return arr;
}
