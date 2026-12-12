package com.mineways.ui.skin

/**
 * 经典首页的区块标识。
 *
 * <p>只描述「首页由哪几块组成」，不再承载任何用户排序/显隐解析 ——
 * 可视化排版（拖拽排序、自定义画布、布局码导入导出）已整体移除，
 * 首页顺序固定为 [DEFAULT_ORDER]，是否显示只由云端 spec 决定。
 */
enum class MwSection(val key: String, val label: String, val animOrder: Int) {
    INTRO("intro", "说明条", 0),
    STORY("story", "故事墙", 5),
    VIDEO("video", "视频展示", 1),
    QUICK("quick", "快捷访问", 2),
    CATS("cats", "分类", 3),
    TOOLS("tools", "工具列表", 4),
    FOOTER("footer", "页脚", 6),
}

object MwLayout {

    /** 出厂顺序：和 MwHome 的渲染顺序一致。 */
    val DEFAULT_ORDER: List<MwSection> = listOf(
            MwSection.INTRO,
            MwSection.STORY,
            MwSection.VIDEO,
            MwSection.QUICK,
            MwSection.CATS,
            MwSection.TOOLS,
            MwSection.FOOTER,
    )
}
