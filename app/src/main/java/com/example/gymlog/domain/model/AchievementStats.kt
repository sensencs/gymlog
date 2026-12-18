package com.example.gymlog.domain.model

/**
 * 成就与本月挑战共用的唯一统计快照。
 *
 * 约定：
 * - 训练日期按 date 去重；一次训练按自然日聚合（与应用现有“一天一练”的记录模型一致）。
 * - 正式容量/正式组只统计 SetType.DEFAULT；热身、递减组不进入容量，只进入对应的存在性/最大值统计。
 * - 连续天数按去重后的日期计算；饮水达标 = 当日饮水总量 >= 当日目标（当前应用只有一个目标设置）。
 * - 个人纪录使用同一份训练最大值字段，避免两套聚合口径。
 */
data class AchievementStats(
    // 训练全局
    val totalWorkouts: Int = 0,
    val currentTrainingStreakDays: Int = 0,
    val longestTrainingStreakDays: Int = 0,
    val totalWorkingVolumeKg: Double = 0.0,
    val totalWorkingSets: Int = 0,
    val maxDailyWorkingVolumeKg: Double = 0.0,
    val maxDailyWorkingSets: Int = 0,
    val maxWarmupSetsPerWorkout: Int = 0,
    val maxDropSetsPerWorkout: Int = 0,
    val squatMaxSingleKg: Double = 0.0,
    val benchPressMaxSingleKg: Double = 0.0,
    val deadliftMaxSingleKg: Double = 0.0,
    val maxEstimatedOneRmKg: Double = 0.0,
    val maxWorkoutDaysInWeek: Int = 0,
    val maxConsecutiveQualifiedWeeks: Int = 0,

    // 习惯全局
    val totalWaterMl: Long = 0L,
    val waterGoalStreakDays: Int = 0,
    val totalWaterGoalDays: Int = 0,
    val totalDietLoggedDays: Int = 0,
    val dietLogStreakDays: Int = 0,
    val weightRecordCount: Int = 0,
    val aiSyncCount: Int = 0,
    val csvExportCount: Int = 0,
    val hasCustomExerciseOrAerobic: Boolean = false,
    val fullAttendanceDays: Int = 0,
    val totalWarmupAndDropWorkoutCount: Int = 0,

    // 趣味
    val hasLateNightWorkout: Boolean = false,
    val hasEarlyMorningWorkout: Boolean = false,

    // 当月（评估时使用当前自然月）
    val monthWorkouts: Int = 0,
    val monthWorkingVolumeKg: Double = 0.0,
    val monthWaterGoalDays: Int = 0,
    val monthDietLoggedDays: Int = 0,
    val monthWarmupDropWorkoutCount: Int = 0,
) {
    /** 个人纪录指标复用训练最大值，保证统计口径唯一。 */
    val bestSessionVolumeKg: Double get() = maxDailyWorkingVolumeKg
    val bestDailyWorkingSets: Int get() = maxDailyWorkingSets
    val bestSquatSingleKg: Double get() = squatMaxSingleKg
    val bestBenchPressSingleKg: Double get() = benchPressMaxSingleKg
    val bestDeadliftSingleKg: Double get() = deadliftMaxSingleKg
    val bestWeekStreakWeeks: Int get() = maxConsecutiveQualifiedWeeks

    val bigThreeMaxTotalKg: Double
        get() = squatMaxSingleKg + benchPressMaxSingleKg + deadliftMaxSingleKg

    val hasAtLeastTwoWarmupSets: Boolean get() = maxWarmupSetsPerWorkout >= 2
    val hasDropSet: Boolean get() = maxDropSetsPerWorkout > 0

    /** 全局成就指标读取入口；所有定义只通过此方法取值。 */
    fun valueOf(metric: AchievementMetric): Double = when (metric) {
        AchievementMetric.TOTAL_WORKOUTS -> totalWorkouts.toDouble()
        AchievementMetric.BEST_TRAINING_STREAK_DAYS -> longestTrainingStreakDays.toDouble()
        AchievementMetric.MAX_WORKOUT_DAYS_IN_WEEK -> maxWorkoutDaysInWeek.toDouble()
        AchievementMetric.CONSECUTIVE_WEEKS_WITH_3_WORKOUTS -> maxConsecutiveQualifiedWeeks.toDouble()
        AchievementMetric.WORKING_SET_VOLUME_TONS -> totalWorkingVolumeKg / 1000.0
        AchievementMetric.MAX_DAILY_WORKING_VOLUME_KG -> maxDailyWorkingVolumeKg
        AchievementMetric.MAX_DAILY_WORKING_SETS -> maxDailyWorkingSets.toDouble()
        AchievementMetric.MAX_WARMUP_SETS_PER_WORKOUT -> maxWarmupSetsPerWorkout.toDouble()
        AchievementMetric.MAX_DROP_SETS_PER_WORKOUT -> maxDropSetsPerWorkout.toDouble()
        AchievementMetric.SQUAT_MAX_SINGLE_KG -> squatMaxSingleKg
        AchievementMetric.BENCH_PRESS_MAX_SINGLE_KG -> benchPressMaxSingleKg
        AchievementMetric.DEADLIFT_MAX_SINGLE_KG -> deadliftMaxSingleKg
        AchievementMetric.BIG_THREE_MAX_TOTAL_KG -> bigThreeMaxTotalKg
        AchievementMetric.BEST_ESTIMATED_1RM_KG -> maxEstimatedOneRmKg
        AchievementMetric.WATER_GOAL_STREAK_DAYS -> waterGoalStreakDays.toDouble()
        AchievementMetric.TOTAL_WATER_LITERS -> totalWaterMl / 1000.0
        AchievementMetric.WATER_GOAL_DAYS -> totalWaterGoalDays.toDouble()
        AchievementMetric.DIET_LOG_STREAK_DAYS -> dietLogStreakDays.toDouble()
        AchievementMetric.TOTAL_DIET_LOGGED_DAYS -> totalDietLoggedDays.toDouble()
        AchievementMetric.TOTAL_WEIGHT_RECORDS -> weightRecordCount.toDouble()
        AchievementMetric.AI_PLAN_CALENDAR_SYNC_COUNT -> aiSyncCount.toDouble()
        AchievementMetric.CSV_EXPORT_COUNT -> csvExportCount.toDouble()
        AchievementMetric.FULL_ATTENDANCE_DAYS -> fullAttendanceDays.toDouble()
        AchievementMetric.LATE_NIGHT_WORKOUT_COUNT -> if (hasLateNightWorkout) 1.0 else 0.0
        AchievementMetric.EARLY_MORNING_WORKOUT_COUNT -> if (hasEarlyMorningWorkout) 1.0 else 0.0
        AchievementMetric.CUSTOM_ENTRY_COUNT -> if (hasCustomExerciseOrAerobic) 1.0 else 0.0
        AchievementMetric.PERSONAL_BEST_SESSION_VOLUME_KG -> bestSessionVolumeKg
        AchievementMetric.PERSONAL_BEST_DAILY_WORKING_SETS -> bestDailyWorkingSets.toDouble()
        AchievementMetric.PERSONAL_BEST_SQUAT_SINGLE_KG -> bestSquatSingleKg
        AchievementMetric.PERSONAL_BEST_BENCH_SINGLE_KG -> bestBenchPressSingleKg
        AchievementMetric.PERSONAL_BEST_DEADLIFT_SINGLE_KG -> bestDeadliftSingleKg
        AchievementMetric.PERSONAL_BEST_WEEK_STREAK -> bestWeekStreakWeeks.toDouble()
        AchievementMetric.WARMUP_AND_DROP_WORKOUT_COUNT -> totalWarmupAndDropWorkoutCount.toDouble()
    }

    /** 月度挑战指标读取入口：只从当月字段取值，不拿全局累计冒充本月。 */
    fun monthlyValueOf(metric: AchievementMetric): Double = when (metric) {
        AchievementMetric.TOTAL_WORKOUTS -> monthWorkouts.toDouble()
        AchievementMetric.WORKING_SET_VOLUME_TONS -> monthWorkingVolumeKg / 1000.0
        AchievementMetric.WATER_GOAL_DAYS -> monthWaterGoalDays.toDouble()
        AchievementMetric.TOTAL_DIET_LOGGED_DAYS -> monthDietLoggedDays.toDouble()
        AchievementMetric.WARMUP_AND_DROP_WORKOUT_COUNT -> monthWarmupDropWorkoutCount.toDouble()
        else -> 0.0
    }
}
