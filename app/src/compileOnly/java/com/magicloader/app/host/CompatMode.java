package com.magicloader.app.host;

import android.content.Context;

public enum CompatMode {
    MAGICLOADER,
    MBLOADER;
    public static final Companion Companion = new Companion();
    public static final class Companion {
        public CompatMode current(Context context) { return MAGICLOADER; }
        public CompatMode toggle(Context context) { return MBLOADER; }
    }
    public String getLabel() { return this == MBLOADER ? "MB 加载器" : "MagicLoader"; }
}
