package com.mineways.sparse;

import com.mineways.cloud.CloudFlags;

/**
 * 稀疏文件制作器的云控开关。
 *
 * <p>云端写法（同一份配置里任意位置，行内注释用分号）：
 * <pre>
 * FLAG key=sparse_on to=1                    ; 总闸：0 = 首页入口不生成，深链进页也被挡
 * FLAG key=sparse_max_gb to=2048             ; 单文件声明大小上限（GB），钳 1~16384
 * FLAG key=sparse_dir_download to=1          ; 默认保存位置：1 = 下载目录，0 = 应用专属目录
 * FEAT tier id=稀疏文件制作器 to=free override=builtin   ; 档位（改档会自动换页签）
 * FEAT id=稀疏文件制作器 label=占位文件制作器 icon=sparse ; 文案 / 图标
 * FEAT disable id=稀疏文件制作器 notice=正在维护           ; 入口留着，点了给提示
 * </pre>
 *
 * <p>通用 {@code FEAT} 已经覆盖档位、显隐、文案、图标、灰度、时间窗，
 * 这里只补「整块下架」和两个运行参数，不另开一套判定。
 */
public final class SparseFlags {

    private SparseFlags() {
    }

    /** 总开关。关掉后首页不生成入口，页面自己也会拒绝工作。 */
    public static boolean on() {
        return CloudFlags.bool("sparse_on", true);
    }

    /** 单文件声明大小上限（字节），默认 2TB。 */
    public static long maxBytes() {
        final int gb = CloudFlags.num("sparse_max_gb", 2048, 1, 16384);
        return gb * 1024L * 1024L * 1024L;
    }

    /** 默认保存位置：true = 下载目录（文件管理器可见），false = 应用专属目录。 */
    public static boolean toDownloads() {
        return CloudFlags.bool("sparse_dir_download", true);
    }
}
