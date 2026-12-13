package com.magicloader.app.pack;

public enum PackType {
    SHADER,
    OPTIMIZATION;
    public String getDefaultId() { return this == SHADER ? "magicvanilla" : "balanced"; }
}
