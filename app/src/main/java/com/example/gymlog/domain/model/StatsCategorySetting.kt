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
