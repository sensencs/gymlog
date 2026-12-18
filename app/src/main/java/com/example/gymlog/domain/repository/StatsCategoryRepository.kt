package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.StatsCategorySetting
import com.example.gymlog.domain.model.StatsTrainingMode
import kotlinx.coroutines.flow.Flow

interface StatsCategoryRepository {
    fun observeAll(): Flow<List<StatsCategorySetting>>

    suspend fun ensureDefaults()

    suspend fun setVisible(mode: StatsTrainingMode, visible: Boolean)

    suspend fun reorderVisible(orderedVisible: List<StatsTrainingMode>)
}
