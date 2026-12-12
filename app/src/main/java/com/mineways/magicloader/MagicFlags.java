package com.mineways.magicloader;

import com.mineways.cloud.CloudFlags;

public final class MagicFlags {
    private MagicFlags() {}

    public static boolean on() {
        return CloudFlags.bool("magicloader_on", true);
    }

    public static boolean rendererDefault() {
        return CloudFlags.bool("magicloader_renderer", true);
    }

    public static boolean fpsDefault() {
        return CloudFlags.bool("magicloader_fps", true);
    }
}
