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

    /** 主题 / 插件下发的区块顺序（逗号分隔 key）；非法项忽略，去重。 */
    fun parseOrder(raw: String?): List<MwSection> {
        if (raw.isNullOrBlank()) return emptyList()
        val out = ArrayList<MwSection>()
        for (part in raw.split(',')) {
            val k = part.trim().lowercase()
            if (k.isEmpty()) continue
            val s = MwSection.values().firstOrNull { it.key == k } ?: continue
            if (!out.contains(s)) out.add(s)
        }
        return out
    }

    /** 最终顺序：自定义顺序在前（只保留合法的），未列出的区块按出厂顺序补在后面。 */
    fun orderFor(raw: String?): List<MwSection> {
        val custom = parseOrder(raw)
        if (custom.isEmpty()) return DEFAULT_ORDER
        val out = ArrayList<MwSection>(custom)
        for (s in DEFAULT_ORDER) if (!out.contains(s)) out.add(s)
        return out
    }
}
