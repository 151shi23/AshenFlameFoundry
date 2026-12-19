package com.mineways;

import com.mineways.cloud.CloudFlags;

/** 消息中心的云控总闸：{@code FLAG key=inbox_on to=1}（默认开，关掉后入口与页面一起下架）。 */
public final class InboxFlags {

    private InboxFlags() {
    }

    public static boolean on() {
        return CloudFlags.bool("inbox_on", true);
    }
}
