package com.example.gymlog.domain.usecase

import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.WorkoutSessionEntity
import com.example.gymlog.data.local.WorkoutSetEntity
import com.example.gymlog.domain.model.AchievementStats
import com.example.gymlog.domain.model.WaterDailyTotal
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/**
 * 统一统计聚合的纯计算器。只运算输入快照，不访问 Room/Android。
 * 正式容量、正式组、单日最大、三大项、1RM 都只看 DEFAULT；WARMUP/DROP 单独做存在性统计。
 */
internal fun calculateAchievementStats(input: AchievementStatsInput): AchievementStats {
    val sets = input.sets
    val formalSets = sets.filter { it.setType == SetType.DEFAULT }
    val trainingDates = sets.map { it.date }.toSet()
    val currentMonth = YearMonth.from(input.today)
    val monthStart = currentMonth.atDay(1).toEpochDay()
    val monthEnd = currentMonth.atEndOfMonth().toEpochDay()

    val formalVolumeByDate = formalSets
        .groupBy { it.date }
        .mapValues { (_, daySets) -> daySets.sumOf { it.weightKg * it.reps } }
    val formalSetCountByDate = formalSets.groupBy { it.date }.mapValues { it.value.size }
    val warmupSetCountByDate = sets.filter { it.setType == SetType.WARMUP }.groupBy { it.date }.mapValues { it.value.size }
    val dropSetCountByDate = sets.filter { it.setType == SetType.DROP }.groupBy { it.date }.mapValues { it.value.size }

    val squatMax = formalSets.filter { classifyBigThreeLift(it.exerciseName) == BigThreeLift.SQUAT }
        .maxOfOrNull { it.weightKg } ?: 0.0
    val benchMax = formalSets.filter { classifyBigThreeLift(it.exerciseName) == BigThreeLift.BENCH_PRESS }
        .maxOfOrNull { it.weightKg } ?: 0.0
    val deadliftMax = formalSets.filter { classifyBigThreeLift(it.exerciseName) == BigThreeLift.DEADLIFT }
        .maxOfOrNull { it.weightKg } ?: 0.0
    val maxEstimatedOneRm = formalSets.maxOfOrNull { it.estimatedOneRepMax() } ?: 0.0

    val allWeeks = weekWorkoutCounts(trainingDates)
    val qualifiedWeeks = allWeeks.filterValues { it >= 3 }.keys
    val warmupDropDates = trainingDates.filter { date ->
        (warmupSetCountByDate[date] ?: 0) > 0 && (dropSetCountByDate[date] ?: 0) > 0
    }.toSet()

    val waterGoal = input.waterGoalMl.coerceAtLeast(0)
    // 防御性按日期归并；正常 Repository 的每日汇总已唯一，但重复输入也不破坏“按日期去重”规则。
    val waterDates = input.waterDailyTotals
        .groupBy { it.date }
        .mapValues { (_, totals) -> totals.sumOf { it.amountMl } }
        .filterValues { it > 0 }
    val waterGoalDates = if (waterGoal > 0) {
        waterDates.filterValues { it >= waterGoal }.keys
    } else {
        emptySet()
    }
    val dietDates = input.dietRecordDates.toSet()
    val fullAttendanceDates = trainingDates.intersect(dietDates).intersect(waterDates.keys)

    val todayEpoch = input.today.toEpochDay()
    val lateNight = hasWorkoutInTimeWindow(input.sessions, input.zoneId) { time ->
        !time.isBefore(LocalTime.of(22, 0)) || time.isBefore(LocalTime.of(2, 0))
    }
    val earlyMorning = hasWorkoutInTimeWindow(input.sessions, input.zoneId) { time ->
        time.isBefore(LocalTime.of(6, 0))
    }

    val monthFormalSets = formalSets.filter { it.date in monthStart..monthEnd }
    val monthTrainingDates = trainingDates.filter { it in monthStart..monthEnd }

    return AchievementStats(
        totalWorkouts = trainingDates.size,
        currentTrainingStreakDays = currentStreakDays(trainingDates, todayEpoch),
        longestTrainingStreakDays = longestStreakDays(trainingDates),
        totalWorkingVolumeKg = formalSets.sumOf { it.weightKg * it.reps },
        totalWorkingSets = formalSets.size,
        maxDailyWorkingVolumeKg = formalVolumeByDate.values.maxOrNull() ?: 0.0,
        maxDailyWorkingSets = formalSetCountByDate.values.maxOrNull() ?: 0,
        maxWarmupSetsPerWorkout = warmupSetCountByDate.values.maxOrNull() ?: 0,
        maxDropSetsPerWorkout = dropSetCountByDate.values.maxOrNull() ?: 0,
        squatMaxSingleKg = squatMax,
        benchPressMaxSingleKg = benchMax,
        deadliftMaxSingleKg = deadliftMax,
        maxEstimatedOneRmKg = maxEstimatedOneRm,
        maxWorkoutDaysInWeek = allWeeks.values.maxOrNull() ?: 0,
        maxConsecutiveQualifiedWeeks = longestConsecutiveWeeks(qualifiedWeeks),
        totalWaterMl = waterDates.values.sumOf { it.toLong() },
        waterGoalStreakDays = longestStreakDays(waterGoalDates),
        totalWaterGoalDays = waterGoalDates.size,
        totalDietLoggedDays = dietDates.size,
        dietLogStreakDays = longestStreakDays(dietDates),
        weightRecordCount = input.weightRecordCount.coerceAtLeast(0),
        aiSyncCount = input.aiSyncCount.coerceAtLeast(0),
        csvExportCount = input.csvExportCount.coerceAtLeast(0),
        hasCustomExerciseOrAerobic = input.customExerciseCount > 0 || input.customAerobicTypeCount > 0,
        fullAttendanceDays = fullAttendanceDates.size,
        totalWarmupAndDropWorkoutCount = warmupDropDates.size,
        hasLateNightWorkout = lateNight,
        hasEarlyMorningWorkout = earlyMorning,
        monthWorkouts = monthTrainingDates.size,
        monthWorkingVolumeKg = monthFormalSets.sumOf { it.weightKg * it.reps },
        monthWaterGoalDays = waterGoalDates.count { it in monthStart..monthEnd },
        monthDietLoggedDays = dietDates.count { it in monthStart..monthEnd },
        monthWarmupDropWorkoutCount = warmupDropDates.count { it in monthStart..monthEnd },
    )
}

internal enum class BigThreeLift { SQUAT, BENCH_PRESS, DEADLIFT }

/** 兼容英文规范动作名与中文自定义/导入动作名；先判卧推/硬拉，再判深蹲避免交叉命名误归类。 */
internal fun classifyBigThreeLift(exerciseName: String): BigThreeLift? {
    val name = exerciseName.trim().lowercase()
    if (name.isEmpty()) return null
    return when {
        name.contains("bench press") || name.contains("卧推") -> BigThreeLift.BENCH_PRESS
        name.contains("deadlift") || name.contains("硬拉") -> BigThreeLift.DEADLIFT
        name.contains("squat") || name.contains("深蹲") -> BigThreeLift.SQUAT
        else -> null
    }
}

/** 当前连续：今天训练则从今天向前；今天未练但昨天练了，连续仍从昨天向前计算。 */
internal fun currentStreakDays(dates: Set<Long>, todayEpochDay: Long): Int {
    val start = when {
        todayEpochDay in dates -> todayEpochDay
        (todayEpochDay - 1L) in dates -> todayEpochDay - 1L
        else -> return 0
    }
    var cursor = start
    var count = 0
    while (cursor in dates) {
        count++
        cursor -= 1L
    }
    return count
}

internal fun longestStreakDays(dates: Set<Long>): Int {
    if (dates.isEmpty()) return 0
    var best = 0
    var run = 0
    var previous: Long? = null
    for (day in dates.sorted()) {
        run = if (previous != null && day == previous + 1L) run + 1 else 1
        if (run > best) best = run
        previous = day
    }
    return best
}

private fun weekStartEpochDay(dateEpochDay: Long): Long =
    LocalDate.ofEpochDay(dateEpochDay)
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        .toEpochDay()

private fun weekWorkoutCounts(trainingDates: Set<Long>): Map<Long, Int> =
    trainingDates.groupingBy(::weekStartEpochDay).eachCount()

private fun longestConsecutiveWeeks(weekStartDays: Set<Long>): Int {
    if (weekStartDays.isEmpty()) return 0
    var best = 0
    var run = 0
    var previous: Long? = null
    for (week in weekStartDays.sorted()) {
        run = if (previous != null && week == previous + 7L) run + 1 else 1
        if (run > best) best = run
        previous = week
    }
    return best
}

private fun hasWorkoutInTimeWindow(
    sessions: List<WorkoutSessionEntity>,
    zoneId: ZoneId,
    predicate: (LocalTime) -> Boolean,
): Boolean = sessions.any { session ->
    if (session.startedAt <= 0L) return@any false
    val time = Instant.ofEpochMilli(session.startedAt).atZone(zoneId).toLocalTime()
    predicate(time)
}
