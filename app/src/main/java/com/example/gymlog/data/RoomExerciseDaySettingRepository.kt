package com.example.gymlog.data

import com.example.gymlog.data.local.ExerciseDaySettingDao
import com.example.gymlog.data.local.ExerciseDaySettingEntity
import com.example.gymlog.domain.repository.ExerciseDaySettingRepository
import kotlinx.coroutines.flow.Flow

class RoomExerciseDaySettingRepository(
    private val dao: ExerciseDaySettingDao,
) : ExerciseDaySettingRepository {
    override val all: Flow<List<ExerciseDaySettingEntity>> = dao.observeAll()

    override suspend fun get(date: Long, exerciseId: Long): ExerciseDaySettingEntity? =
        dao.get(date, exerciseId)

    override suspend fun upsert(setting: ExerciseDaySettingEntity) = dao.upsert(setting)
}
