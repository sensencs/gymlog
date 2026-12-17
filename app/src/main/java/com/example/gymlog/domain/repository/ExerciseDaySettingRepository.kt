package com.example.gymlog.domain.repository

import com.example.gymlog.data.local.ExerciseDaySettingEntity
import kotlinx.coroutines.flow.Flow

interface ExerciseDaySettingRepository {
    val all: Flow<List<ExerciseDaySettingEntity>>

    suspend fun get(date: Long, exerciseId: Long): ExerciseDaySettingEntity?

    suspend fun upsert(setting: ExerciseDaySettingEntity)
}
