package com.example.gymlog.domain.model

/** 主页可排序磁贴的稳定标识；顺序持久化在 Room 的 home_tile_order 配置表。 */
enum class HomeTile {
    TODAY_WORKOUT,
    MONTHLY_CHALLENGE,
    ACHIEVEMENT_SUMMARY,
    DIET,
    AEROBIC,
    WEIGHT,
    ;

    companion object {
        val DEFAULT_ORDER: List<HomeTile> = entries.toList()
    }
}

/**
 * 标准化持久化的顺序：
 * - 已知磁贴去重并保持原相对顺序；
 * - 未知磁贴忽略（兼容后续删除）；
 * - 尚未出现在保存顺序中的新磁贴追加到末尾（兼容后续新增）。
 */
fun normalizeHomeTileOrder(saved: List<HomeTile>): List<HomeTile> {
    val known = saved.distinct().filter { it in HomeTile.entries }
    val missing = HomeTile.entries.filter { it !in known }
    return known + missing
}

/**
 * 把 from 磁贴移动到 target 磁贴的位置。
 * 向下拖动时落在 target 之后，向上拖动时落在 target 之前；无效/同位置返回标准化后的原顺序。
 */
fun moveHomeTile(order: List<HomeTile>, from: HomeTile, target: HomeTile): List<HomeTile> {
    val normalized = normalizeHomeTileOrder(order)
    if (from == target) return normalized
    val sourceIndex = normalized.indexOf(from)
    val targetIndex = normalized.indexOf(target)
    if (sourceIndex < 0 || targetIndex < 0) return normalized
    val moved = normalized.toMutableList()
    moved.removeAt(sourceIndex)
    moved.add(targetIndex, from)
    return moved
}
