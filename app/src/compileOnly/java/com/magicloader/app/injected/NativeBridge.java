package com.magicloader.app.injected;

final class NativeBridge {
    static native void clearFrost();
    static native boolean frostUsable();
    static native float[] liveNumbers();
    static native String optionSchema();
    static native String packStatus();
    static native String rendererStatus();
    static native void setFrost(float a, float b, float c, float d, float e);
    static native boolean setOption(String key, float value);
    static native void setRendererEnabled(boolean enabled);
}
