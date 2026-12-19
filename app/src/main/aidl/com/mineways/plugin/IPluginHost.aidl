package com.mineways.plugin;

/** 宿主 → :plugin 进程内插件入口的调用面（插件入口类需提供 public static String invoke(String,String)）。 */
interface IPluginHost {
    String invoke(String method, String args);
}
