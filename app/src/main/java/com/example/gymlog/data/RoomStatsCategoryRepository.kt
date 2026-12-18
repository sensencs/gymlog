package com.example.gymlog.data

import com.example.gymlog.data.local.StatsCategorySettingDao
import com.example.gymlog.data.local.StatsCategorySettingEntity
import com.example.gymlog.domain.model.StatsCategorySetting
import com.example.gymlog.domain.model.StatsTrainingMode
import com.example.gymlog.domain.model.normalizeStatsCategorySettings
import com.example.gymlog.domain.model.reorderVisibleStatsCategories
import com.example.gymlog.domain.repository.StatsCategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomStatsCategoryRepository(
    private val dao: StatsCategorySettingDao,
) : StatsCategoryRepository {
    override fun observeAll(): Flow<List<StatsCategorySetting>> =
        dao.observeAll().map { rows -> normalizeStatsCategorySettings(rows.mapNotNull { it.toDomain() }) }

    override suspend fun ensureDefaults() {
        val existing = dao.getAll().mapNotNull { it.toDomain() }
        val normalized = normalizeStatsCategorySettings(existing)
        if (normalized.size != existing.size || existing.map { it.mode } != normalized.map { it.mode }) {
            dao.upsertAll(normalized.map { it.toEntity() })
        }
    }

    override suspend fun setVisible(mode: StatsTrainingMode, visible: Boolean) {
        val settings = loadNormalized()
        dao.upsertAll(
            settings.map { setting ->
                setting.copy(isVisible = if (setting.mode == mode) visible else setting.isVisible).toEntity()
            },
        )
    }

    override suspend fun reorderVisible(orderedVisible: List<StatsTrainingMode>) {
        val settings = loadNormalized()
        val reordered = reorderVisibleStatsCategories(settings, orderedVisible)
        dao.upsertAll(reordered.map { it.toEntity() })
    }

    private suspend fun loadNormalized(): List<StatsCategorySetting> {
        val existing = dao.getAll().mapNotNull { it.toDomain() }
        val normalized = normalizeStatsCategorySettings(existing)
        if (existing.map { it.mode to it.sortOrder to it.isVisible } !=
            normalized.map { it.mode to it.sortOrder to it.isVisible }
        ) {
            dao.upsertAll(normalized.map { it.toEntity() })
        }
        return normalized
    }
}

private fun StatsCategorySettingEntity.toDomain(): StatsCategorySetting? {
    val mode = runCatching { StatsTrainingMode.valueOf(mode) }.getOrNull() ?: return null
    return StatsCategorySetting(mode = mode, sortOrder = sortOrder, isVisible = isVisible)
}

private fun StatsCategorySetting.toEntity(): StatsCategorySettingEntity =
    StatsCategorySettingEntity(mode = mode.name, sortOrder = sortOrder, isVisible = isVisible)
