package com.magicloader.app.host;

import android.content.Context;

public enum HostTrust {
    OFFICIAL,
    UNOFFICIAL;
    public static final Companion Companion = new Companion();
    public static final class Companion {
        public HostTrust current(Context context) { return OFFICIAL; }
        public HostTrust toggle(Context context) { return UNOFFICIAL; }
    }
    public boolean getAllowsUnofficial() { return this == UNOFFICIAL; }
    public String getLabel() { return this == UNOFFICIAL ? "允许非官方版" : "仅官方版"; }
}
