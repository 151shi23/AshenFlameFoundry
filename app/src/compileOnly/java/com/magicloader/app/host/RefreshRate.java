package com.magicloader.app.host;

import android.content.Context;

public enum RefreshRate {
    HIGHEST,
    SYSTEM;
    public static final Companion Companion = new Companion();
    public static final class Companion {
        public RefreshRate current(Context context) { return HIGHEST; }
        public RefreshRate toggle(Context context) { return SYSTEM; }
    }
    public String getLabel() { return this == HIGHEST ? "最高" : "系统默认"; }
}
