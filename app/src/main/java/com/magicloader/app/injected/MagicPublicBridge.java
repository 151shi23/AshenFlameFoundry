package com.magicloader.app.injected;

public final class MagicPublicBridge {
    private MagicPublicBridge() {}

    public static String optionSchema() { return NativeBridge.optionSchema(); }
    public static String rendererStatus() { return NativeBridge.rendererStatus(); }
    public static String packStatus() { return NativeBridge.packStatus(); }
    public static float[] liveNumbers() { return NativeBridge.liveNumbers(); }
    public static boolean setOption(String key, float value) { return NativeBridge.setOption(key, value); }
    public static void setRendererEnabled(boolean enabled) { NativeBridge.setRendererEnabled(enabled); }
}
