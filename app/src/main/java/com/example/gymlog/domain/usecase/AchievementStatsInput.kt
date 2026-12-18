package com.example.gymlog.domain.usecase

import com.example.gymlog.data.local.WorkoutSessionEntity
import com.example.gymlog.data.local.WorkoutSetEntity
import com.example.gymlog.domain.model.WaterDailyTotal
import java.time.LocalDate
import java.time.ZoneId

/** BuildAchievementStatsUseCase 从现有 Repository 取出的原始输入；无 DAO 依赖，可直接单元测试。 */
data class AchievementStatsInput(
    val sets: List<WorkoutSetEntity> = emptyList(),
    val sessions: List<WorkoutSessionEntity> = emptyList(),
    val waterDailyTotals: List<WaterDailyTotal> = emptyList(),
    val waterGoalMl: Int = 1700,
    val dietRecordDates: List<Long> = emptyList(),
    val weightRecordCount: Int = 0,
    val customExerciseCount: Int = 0,
    val customAerobicTypeCount: Int = 0,
    val aiSyncCount: Int = 0,
    val csvExportCount: Int = 0,
    val today: LocalDate = LocalDate.now(),
    val zoneId: ZoneId = ZoneId.systemDefault(),
)
