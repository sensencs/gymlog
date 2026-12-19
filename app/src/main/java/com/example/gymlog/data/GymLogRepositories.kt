package com.example.gymlog.data

import android.content.Context
import com.example.gymlog.data.local.GymLogDatabase
import com.example.gymlog.domain.repository.DayTitleRepository
import com.example.gymlog.domain.repository.DietGoalRepository
import com.example.gymlog.domain.repository.DietRepository
import com.example.gymlog.domain.repository.ExerciseAliasRepository
import com.example.gymlog.domain.repository.ExerciseDaySettingRepository
import com.example.gymlog.domain.repository.FoodNutritionRepository
import com.example.gymlog.domain.repository.UserProfileRepository
import com.example.gymlog.domain.repository.AiConfigRepository
import com.example.gymlog.domain.repository.AiChatRepository
import com.example.gymlog.domain.repository.ThemeRepository
import com.example.gymlog.domain.repository.StatsFocusRepository
import com.example.gymlog.domain.repository.WeightRepository
import com.example.gymlog.domain.repository.AerobicRepository
import com.example.gymlog.domain.repository.AerobicTypeRepository
import com.example.gymlog.domain.repository.StatsCategoryRepository
import com.example.gymlog.domain.repository.WaterRepository
import com.example.gymlog.domain.repository.AchievementRepository
import com.example.gymlog.domain.repository.MonthlyChallengeRepository
import com.example.gymlog.domain.repository.AchievementEventRepository
import com.example.gymlog.domain.repository.HomeTileOrderRepository
import com.example.gymlog.domain.usecase.AchievementEventBus

/**
 * 应用内 Repository 组合入口。ViewModel 通过这里获取仓库，不直接接触 Room/DAO。
 */
object GymLogRepositories {
    /** 成就提示事件总线：评估 UseCase 发布，后续 UI 订阅；无 Android/DAO 依赖。 */
    val achievementEventBus: AchievementEventBus = AchievementEventBus()

    fun workout(context: Context): WorkoutRepository =
        WorkoutRepository(database(context))

    fun workoutSessions(context: Context): WorkoutSessionRepository =
        WorkoutSessionRepository(database(context))

    fun trainingSessions(context: Context): TrainingSessionRepository =
        TrainingSessionRepository(database(context))

    fun aerobic(context: Context): AerobicRepository =
        RoomAerobicRepository(database(context).aerobicRecordDao())

    fun aerobicTypes(context: Context): AerobicTypeRepository =
        RoomAerobicTypeRepository(database(context).aerobicTypeDao())

    fun statsCategories(context: Context): StatsCategoryRepository =
        RoomStatsCategoryRepository(database(context).statsCategorySettingDao())

    fun exercise(context: Context): ExerciseRepository =
        ExerciseRepository(
            context.applicationContext,
            database(context).exerciseDao(),
            database(context).exerciseAliasDao(),
        )

    fun trainingPlan(context: Context): TrainingPlanRepository =
        TrainingPlanRepository(database(context))

    fun historyBackup(context: Context): HistoryBackupRepository =
        HistoryBackupRepository(database(context))

    fun dayTitle(context: Context): DayTitleRepository =
        RoomDayTitleRepository(database(context).dayTitleDao())

    fun exerciseDaySettings(context: Context): ExerciseDaySettingRepository =
        RoomExerciseDaySettingRepository(database(context).exerciseDaySettingDao())

    fun diet(context: Context): DietRepository =
        RoomDietRepository(database(context).dietRecordDao())

    fun dietGoals(context: Context): DietGoalRepository =
        SharedPreferencesDietGoalRepository(context.applicationContext)

    fun water(context: Context): WaterRepository =
        RoomWaterRepository(database(context).waterRecordDao())

    fun achievements(context: Context): AchievementRepository =
        RoomAchievementRepository(database(context).unlockedAchievementDao())

    fun monthlyChallenges(context: Context): MonthlyChallengeRepository =
        RoomMonthlyChallengeRepository(database(context).monthlyChallengeDao())

    fun achievementEvents(context: Context): AchievementEventRepository =
        RoomAchievementEventRepository(database(context).achievementEventDao())

    fun homeTileOrder(context: Context): HomeTileOrderRepository =
        RoomHomeTileOrderRepository(database(context).homeTileOrderDao())

    fun foodNutrition(context: Context): FoodNutritionRepository =
        LocalFoodNutritionRepository(context.applicationContext)

    fun userProfile(context: Context): UserProfileRepository =
        RoomUserProfileRepository(database(context))

    fun aiConfig(context: Context): AiConfigRepository =
        RoomAiConfigRepository(database(context).aiConfigDao())

    fun aiChat(): AiChatRepository = OpenAiCompatibleChatRepository()

    fun theme(context: Context): ThemeRepository = SharedPreferencesThemeRepository(context)

    fun statsFocus(context: Context): StatsFocusRepository =
        RoomStatsFocusRepository(database(context))

    fun weight(context: Context): WeightRepository =
        RoomWeightRepository(database(context).weightRecordDao())

    fun exerciseAliases(context: Context): ExerciseAliasRepository =
        RoomExerciseAliasRepository(context.applicationContext, database(context))

    private fun database(context: Context): GymLogDatabase =
        GymLogDatabase.getInstance(context.applicationContext)
}
