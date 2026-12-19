package com.example.gymlog.domain.model

/** 统计分类的统一显示偏好（排序 + 显示/隐藏）；隐藏不影响任何底层数据。 */
data class StatsCategorySetting(
    val mode: StatsTrainingMode,
    val sortOrder: Int,
    val isVisible: Boolean = true,
)

internal fun normalizeStatsCategorySettings(
    rows: List<StatsCategorySetting>,
): List<StatsCategorySetting> {
    val known = LinkedHashMap<StatsTrainingMode, StatsCategorySetting>()
    for (row in rows.sortedWith(compareBy<StatsCategorySetting> { it.sortOrder }.thenBy { it.mode.ordinal })) {
        known.putIfAbsent(row.mode, row)
    }
    val result = mutableListOf<StatsCategorySetting>()
    var nextOrder = (known.values.maxOfOrNull { it.sortOrder } ?: -1) + 1
    for (mode in StatsTrainingMode.entries) {
        val existing = known[mode]
        if (existing != null) {
            result += existing
        } else {
            result += StatsCategorySetting(mode = mode, sortOrder = nextOrder++, isVisible = true)
        }
    }
    return result.sortedWith(compareBy<StatsCategorySetting> { it.sortOrder }.thenBy { it.mode.ordinal })
}

/**
 * 由分类设置解析当前应显示的可见分类顺序（排序只决定顺序，绝不决定有哪些项）：
 * - 基础顺序来自全量标准化设置：缺失的新分类由 [normalizeStatsCategorySettings] 追加到末尾并默认可见；
 * - [optimistic] 仅在恰好覆盖同一组可见分类时生效，用于保存后等 Room 回写期间避免顺序闪回；
 * - 否则始终返回持久化顺序，任何情况下都不漏项。
 */
fun resolveVisibleCategoryOrder(
    settings: List<StatsCategorySetting>,
    optimistic: List<StatsTrainingMode>? = null,
): List<StatsTrainingMode> {
    val persisted = normalizeStatsCategorySettings(settings)
        .filter { it.isVisible }
        .sortedWith(compareBy<StatsCategorySetting> { it.sortOrder }.thenBy { it.mode.ordinal })
        .map { it.mode }
    if (optimistic == null) return persisted
    val requested = optimistic.filter { it in persisted }.distinct()
    return if (requested.size == persisted.size) requested else persisted
}

internal fun reorderVisibleStatsCategories(
    settings: List<StatsCategorySetting>,
    orderedVisible: List<StatsTrainingMode>,
): List<StatsCategorySetting> {
    val normalized = normalizeStatsCategorySettings(settings)
    val visibleModes = normalized.filter { it.isVisible }.map { it.mode }
    val requested = orderedVisible.filter { it in visibleModes }.distinct()
    val complete = requested + (visibleModes.filter { it !in requested })
    var visibleIndex = 0
    return normalized.mapIndexed { index, setting ->
        if (setting.isVisible) {
            setting.copy(mode = complete[visibleIndex++], sortOrder = index)
        } else {
            setting.copy(sortOrder = index)
        }
    }.let { reordered ->
        // 保持同一 ordinal 字段的稳定排序，避免隐藏项与可见项交换后出现重复 mode。
        reordered.distinctBy { it.mode }
    }
}
