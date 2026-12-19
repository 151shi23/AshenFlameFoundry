package com.mineways.storage;

import com.mineways.cloud.CloudFlags;

/**
 * 存储中心云控开关：{@code storage_on}（默认开）。
 * 置 0 时入口整条隐藏 + 页面拒绝工作。
 */
public final class StorageFlags {

    private StorageFlags() {
    }

    public static boolean on() {
        return CloudFlags.bool("storage_on", true);
    }
}
