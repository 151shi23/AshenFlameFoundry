package com.magicloader.app.pack;

import android.content.Context;
import java.util.List;

public final class PackRepository {
    public PackRepository(Context context) { }
    public List<ShaderPack> all(PackType type) {
        throw new UnsupportedOperationException("compile-only stub");
    }
    public boolean activate(ShaderPack pack) {
        throw new UnsupportedOperationException("compile-only stub");
    }
    public String activeId(PackType type) {
        throw new UnsupportedOperationException("compile-only stub");
    }
    public boolean sync() {
        throw new UnsupportedOperationException("compile-only stub");
    }
}
