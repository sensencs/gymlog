package com.example.gymlog.domain.usecase

import com.example.gymlog.data.ExerciseRepository
import com.example.gymlog.data.WorkoutRepository
import com.example.gymlog.data.WorkoutSessionRepository
import com.example.gymlog.domain.model.AchievementEventType
import com.example.gymlog.domain.model.AchievementStats
import com.example.gymlog.domain.repository.AchievementEventRepository
import com.example.gymlog.domain.repository.AerobicTypeRepository
import com.example.gymlog.domain.repository.DietRepository
import com.example.gymlog.domain.repository.WaterRepository
import com.example.gymlog.domain.repository.WeightRepository
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first

/**
 * 成就/挑战统一统计取数入口：
 * 只复用现有 Repository 的 Flow/查询方法取原始记录，再由纯计算器 [calculateAchievementStats] 汇总。
 * 不新增/复制任何 DAO 查询；事件计数从 AchievementEventRepository 读取。
 */
class BuildAchievementStatsUseCase(
    private val workoutRepository: WorkoutRepository,
    private val workoutSessionRepository: WorkoutSessionRepository,
    private val dietRepository: DietRepository,
    private val waterRepository: WaterRepository,
    private val weightRepository: WeightRepository,
    private val exerciseRepository: ExerciseRepository,
    private val aerobicTypeRepository: AerobicTypeRepository,
    private val achievementEventRepository: AchievementEventRepository,
    private val waterGoalProvider: () -> Int,
) {
    suspend operator fun invoke(
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): AchievementStats {
        val sets = workoutRepository.records.first()
        val sessions = workoutSessionRepository.sessions.first()
        val dietDates = dietRepository.observeAll().first().map { it.date }
        val waterTotals = waterRepository.observeDailyTotals(0L, today.toEpochDay()).first()
        val weights = weightRepository.observeAll().first()
        val exercises = exerciseRepository.getAllEnriched()
        val aerobicTypes = aerobicTypeRepository.getAll()
        val eventCounts = achievementEventRepository.getAllCounts()

        return calculateAchievementStats(
            AchievementStatsInput(
                sets = sets,
                sessions = sessions,
                waterDailyTotals = waterTotals,
                waterGoalMl = waterGoalProvider(),
                dietRecordDates = dietDates,
                weightRecordCount = weights.size,
                customExerciseCount = exercises.count { it.isCustom },
                customAerobicTypeCount = aerobicTypes.size,
                aiSyncCount = eventCounts[AchievementEventType.AI_PLAN_SYNC] ?: 0,
                csvExportCount = eventCounts[AchievementEventType.CSV_EXPORT] ?: 0,
                today = today,
                zoneId = zoneId,
            ),
        )
    }
}
