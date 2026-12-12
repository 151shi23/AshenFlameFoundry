package com.magicloader.app.host.runtime;

import android.content.Context;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;

public final class GameBoot {
    public static void prepare(Context context, Function1<? super String, Unit> progress) {
        throw new UnsupportedOperationException("compile-only stub");
    }
    public static void prepareBlocking(Context context) {
        throw new UnsupportedOperationException("compile-only stub");
    }
}
