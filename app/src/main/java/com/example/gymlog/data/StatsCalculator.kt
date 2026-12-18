package com.example.gymlog.data

import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.WorkoutSetEntity
import com.example.gymlog.data.local.WorkoutSessionEntity
import com.example.gymlog.data.local.shownName
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

enum class StatsPeriod {
    WEEK,
    MONTH,
    QUARTER,
    YEAR,
    RECENT,
    CUSTOM,
}

data class DateRange(val start: LocalDate, val end: LocalDate) {
    val days: Int
        get() = if (end.isBefore(start)) 0 else (ChronoUnit.DAYS.between(start, end) + 1).toInt()

    operator fun contains(date: LocalDate): Boolean =
        !date.isBefore(start) && !date.isAfter(end)
}

data class DailyVolumePoint(val date: LocalDate, val volume: Double)

data class ExercisePerformance(
    val exerciseId: Long,
    val name: String,
    val estimatedOneRm: Double,
    val maxWeightKg: Double,
    val formalSets: Int,
    val bestOneRmSet: ExerciseSetHighlight? = null,
    val heaviestSet: ExerciseSetHighlight? = null,
)

data class ExerciseSetHighlight(
    val weightKg: Double,
    val reps: Int,
    val date: LocalDate,
)

data class MuscleGroupCount(
    val label: String,
    val sets: Int,
    val volumeKg: Double = 0.0,
    val exerciseNames: List<String> = emptyList(),
)

data class PeriodAggregate(
    val totalVolume: Double = 0.0,
    val trainingDays: Int = 0,
    val formalSets: Int = 0,
    val completedFormalSets: Int = 0,
    val dailyVolumes: List<DailyVolumePoint> = emptyList(),
    val exercises: List<ExercisePerformance> = emptyList(),
    val muscleGroups: List<MuscleGroupCount> = emptyList(),
    val trainingDurationMillis: Long = 0L,
    val dailyAverageVolume: Double = 0.0,
    val assistanceMuscleGroups: List<MuscleGroupCount> = emptyList(),
    val trainingSessions: Int = 0,
)

object StatsCalculator {
    private const val UNKNOWN_MUSCLE = "未分类"

    /** 周从周一开始；月/季/年使用自然日历周期。 */
    fun rangeFor(
        period: StatsPeriod,
        today: LocalDate,
        customRange: DateRange? = null,
    ): DateRange = when (period) {
        StatsPeriod.WEEK -> {
            val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            DateRange(start, start.plusDays(6))
        }

        StatsPeriod.MONTH -> {
            val start = today.withDayOfMonth(1)
            DateRange(start, start.plusMonths(1).minusDays(1))
        }

        StatsPeriod.QUARTER -> {
            val startMonth = ((today.monthValue - 1) / 3) * 3 + 1
            val start = LocalDate.of(today.year, startMonth, 1)
            DateRange(start, start.plusMonths(3).minusDays(1))
        }

        StatsPeriod.YEAR -> DateRange(
            LocalDate.of(today.year, 1, 1),
            LocalDate.of(today.year, 12, 31),
        )

        StatsPeriod.RECENT -> DateRange(today.minusDays(29), today)

        StatsPeriod.CUSTOM -> customRange ?: rangeFor(StatsPeriod.WEEK, today)
    }

    /**
     * 上一周期：周/月/季/年是紧邻的上一个自然周期；
     * 自定义范围则取之前等长的紧邻区间。
     */
    fun previousRange(period: StatsPeriod, range: DateRange): DateRange = when (period) {
        StatsPeriod.CUSTOM, StatsPeriod.RECENT -> {
            val length = range.days.coerceAtLeast(1)
            val previousEnd = range.start.minusDays(1)
            DateRange(previousEnd.minusDays((length - 1).toLong()), previousEnd)
        }

        else -> {
            val previousStart = when (period) {
                StatsPeriod.WEEK -> range.start.minusWeeks(1)
                StatsPeriod.MONTH -> range.start.minusMonths(1)
                StatsPeriod.QUARTER -> range.start.minusMonths(3)
                StatsPeriod.YEAR -> range.start.minusYears(1)
                StatsPeriod.RECENT, StatsPeriod.CUSTOM -> range.start
            }
            DateRange(previousStart, range.start.minusDays(1))
        }
    }

    /** 返回 null 表示上期为 0，无法计算百分比。 */
    fun percentChange(current: Double, previous: Double): Double? =
        if (previous == 0.0) null else (current - previous) / previous * 100.0

    fun calculate(
        records: List<WorkoutSetEntity>,
        exercises: List<ExerciseEntity>,
        range: DateRange,
        sessions: List<WorkoutSessionEntity> = emptyList(),
    ): PeriodAggregate {
        val days = if (range.days <= 0) {
            emptyList()
        } else {
            List(range.days) { offset -> range.start.plusDays(offset.toLong()) }
        }
        val setsInRange = records.filter { LocalDate.ofEpochDay(it.date) in range }
        val formalSets = setsInRange.filter { it.setType == SetType.DEFAULT }

        val volumeByDay = formalSets
            .groupBy { LocalDate.ofEpochDay(it.date) }
            .mapValues { (_, daySets) -> daySets.sumOf { it.weightKg * it.reps } }
        val dailyVolumes = days.map { date ->
            DailyVolumePoint(date, volumeByDay[date] ?: 0.0)
        }

        val exercisesById = exercises.associateBy { it.id }
        val performance = setsInRange
            .groupBy { it.exerciseId }
            .map { (exerciseId, setsForExercise) ->
                val formal = setsForExercise.filter { it.setType == SetType.DEFAULT }
                val bestSet = formal.maxWithOrNull(
                    compareBy<WorkoutSetEntity> { it.estimatedOneRepMax() }
                        .thenBy { it.weightKg }
                        .thenBy { it.reps },
                )
                val heaviest = formal.maxWithOrNull(
                    compareBy<WorkoutSetEntity> { it.weightKg }
                        .thenBy { it.estimatedOneRepMax() }
                        .thenBy { it.reps },
                )
                ExercisePerformance(
                    exerciseId = exerciseId,
                    name = formal.firstOrNull()?.exerciseName ?: setsForExercise.first().exerciseName,
                    estimatedOneRm = formal.maxOfOrNull { it.estimatedOneRepMax() } ?: 0.0,
                    maxWeightKg = formal.maxOfOrNull { it.weightKg } ?: 0.0,
                    formalSets = formal.size,
                    bestOneRmSet = bestSet?.toSetHighlight(),
                    heaviestSet = heaviest?.toSetHighlight(),
                )
            }
            .sortedWith(
                compareByDescending<ExercisePerformance> { it.estimatedOneRm }
                    .thenByDescending { it.maxWeightKg }
                    .thenBy { it.name },
            )

        val muscleCounts = aggregateMuscleGroups(formalSets, exercisesById) { set ->
                val exercise = exercisesById[set.exerciseId]
                val target = exercise?.target?.takeIf { it.isNotBlank() }
                val bodyPart = exercise?.bodyPart?.takeIf { it.isNotBlank() }
                when {
                    target != null -> ExerciseLabels.target(target)
                    bodyPart != null -> ExerciseLabels.bodyPart(bodyPart)
                    else -> UNKNOWN_MUSCLE
                }
            }

        val assistanceCounts = aggregateMuscleGroups(formalSets, exercisesById) { set ->
                val bodyPart = exercisesById[set.exerciseId]?.bodyPart?.takeIf { it.isNotBlank() }
                if (bodyPart != null) ExerciseLabels.bodyPart(bodyPart) else UNKNOWN_MUSCLE
            }

        val totalVolume = formalSets.sumOf { it.weightKg * it.reps }
        val trainingDays = setsInRange.map { it.date }.distinct().toSet()
        val sessionDays = sessions.filter { it.date in trainingDays }.map { it.date }.toSet()
        val trainingDurationMillis = sessions
            .filter { it.date in trainingDays }
            .sumOf { (it.lastActivityAt - it.startedAt).coerceAtLeast(0L) }
        return PeriodAggregate(
            totalVolume = totalVolume,
            trainingDays = setsInRange.map { it.date }.distinct().size,
            formalSets = formalSets.size,
            completedFormalSets = formalSets.count { it.done },
            dailyVolumes = dailyVolumes,
            exercises = performance,
            muscleGroups = muscleCounts,
            trainingDurationMillis = trainingDurationMillis,
            dailyAverageVolume = if (range.days > 0) totalVolume / range.days else 0.0,
            assistanceMuscleGroups = assistanceCounts,
            trainingSessions = if (sessionDays.isNotEmpty()) sessionDays.size else trainingDays.size,
        )
    }
}

private class MuscleAggregateBucket(
    var sets: Int = 0,
    var volumeKg: Double = 0.0,
    val exerciseNames: LinkedHashSet<String> = linkedSetOf(),
)

private fun aggregateMuscleGroups(
    formalSets: List<WorkoutSetEntity>,
    exercisesById: Map<Long, ExerciseEntity>,
    labelSelector: (WorkoutSetEntity) -> String,
): List<MuscleGroupCount> {
    val buckets = linkedMapOf<String, MuscleAggregateBucket>()
    for (set in formalSets) {
        val bucket = buckets.getOrPut(labelSelector(set)) { MuscleAggregateBucket() }
        bucket.sets++
        bucket.volumeKg += set.weightKg * set.reps
        val exerciseName = exercisesById[set.exerciseId]?.shownName ?: set.exerciseName
        if (exerciseName.isNotBlank()) bucket.exerciseNames += exerciseName
    }
    return buckets.map { (label, bucket) ->
        MuscleGroupCount(
            label = label,
            sets = bucket.sets,
            volumeKg = bucket.volumeKg,
            exerciseNames = bucket.exerciseNames.toList(),
        )
    }.sortedWith(
        compareByDescending<MuscleGroupCount> { it.sets }.thenBy { it.label },
    )
}

private fun WorkoutSetEntity.toSetHighlight(): ExerciseSetHighlight = ExerciseSetHighlight(
    weightKg = weightKg,
    reps = reps,
    date = LocalDate.ofEpochDay(date),
)
