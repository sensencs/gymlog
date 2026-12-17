package com.example.gymlog.data

import androidx.room.withTransaction
import com.example.gymlog.data.local.ExerciseDaySettingEntity
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.GymLogDatabase
import com.example.gymlog.data.local.PlanDayEntity
import com.example.gymlog.data.local.PlanEntryEntity
import com.example.gymlog.data.local.RestDayEntity
import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.TrainingPlanEntity
import com.example.gymlog.data.local.WorkoutSetEntity
import com.example.gymlog.data.plan.PlanImportMode
import com.example.gymlog.data.plan.PlanTextParsing
import com.example.gymlog.data.plan.ScheduledPlan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class PlanImportSummary(
    val planId: Long,
    val planName: String,
    val dayCount: Int,
    val entryCount: Int,
    val targetSetCount: Int,
)

data class PlanFillSummary(
    val insertedExercises: Int,
    val insertedSets: Int,
    val skippedExisting: Int,
)

class TrainingPlanRepository(private val database: GymLogDatabase) {
    private val planDao = database.trainingPlanDao()
    private val restDayDao = database.restDayDao()
    private val workoutDao = database.workoutDao()
    private val exerciseDao = database.exerciseDao()
    private val metaDao = database.exerciseDaySettingDao()

    val plans: Flow<List<TrainingPlanEntity>> = planDao.observeAllPlans()
    val allEntries: Flow<List<PlanEntryEntity>> = planDao.observeAllEntries()
    val allDays: Flow<List<PlanDayEntity>> = planDao.observeAllDays()
    val restDays: Flow<List<RestDayEntity>> = restDayDao.observeAll()

    suspend fun getRecordDates(): Set<Long> = withContext(Dispatchers.IO) {
        workoutDao.getDistinctDates().toSet()
    }

    suspend fun importPlan(
        planName: String,
        fileName: String,
        startDate: LocalDate,
        totalWeeks: Int?,
        notes: String?,
        scheduled: ScheduledPlan,
        mode: PlanImportMode,
    ): PlanImportSummary = withContext(Dispatchers.IO) {
        database.withTransaction {
            val startEpoch = startDate.toEpochDay()
            if (mode == PlanImportMode.OVERWRITE_FUTURE) {
                // 只删除从开始日期起的计划条目；实际训练记录 workout_sets 完全不动。
                planDao.deleteEntriesFrom(startEpoch)
                planDao.deleteDaysFrom(startEpoch)
            }
            val planId = planDao.insertPlan(
                TrainingPlanEntity(
                    name = planName,
                    sourceFileName = fileName,
                    importedAt = System.currentTimeMillis(),
                    startDate = startEpoch,
                    totalWeeks = totalWeeks,
                    notes = notes?.takeIf { it.isNotBlank() },
                ),
            )
            val entryEntities = scheduled.entries.map { draft ->
                PlanEntryEntity(
                    planId = planId,
                    planName = planName,
                    workoutDate = draft.date!!.toEpochDay(),
                    weekNumber = draft.weekNumber,
                    weekday = draft.weekday,
                    exerciseName = draft.exerciseName,
                    targetSets = draft.targetSets,
                    targetReps = draft.targetReps,
                    targetRepsMax = draft.targetRepsMax,
                    targetDurationSeconds = draft.targetDurationSeconds,
                    targetDistanceMeters = draft.targetDistanceMeters,
                    targetRaw = draft.targetRaw,
                    targetWeightText = draft.targetWeightText,
                    targetWeightKg = draft.targetWeightKg,
                    notes = draft.notes,
                    completed = false,
                    itemOrder = draft.orderIndex,
                )
            }
            if (entryEntities.isNotEmpty()) planDao.insertEntries(entryEntities)
            val dayEntities = scheduled.days.mapNotNull { draft ->
                val date = draft.date ?: return@mapNotNull null
                PlanDayEntity(
                    planId = planId,
                    planName = planName,
                    date = date.toEpochDay(),
                    weekNumber = draft.weekNumber,
                    weekday = draft.weekday,
                    focus = draft.focus?.takeIf { it.isNotBlank() },
                    notes = draft.notes?.takeIf { it.isNotBlank() },
                )
            }
            if (dayEntities.isNotEmpty()) planDao.insertDays(dayEntities)
            PlanImportSummary(
                planId = planId,
                planName = planName,
                dayCount = dayEntities.size,
                entryCount = entryEntities.size,
                targetSetCount = entryEntities.sumOf { (it.targetSets ?: 1).coerceIn(1, 50) },
            )
        }
    }

    suspend fun togglePlanEntryCompleted(entryId: Long, completed: Boolean) =
        withContext(Dispatchers.IO) {
            planDao.updateCompleted(entryId, completed)
        }

    /**
     * 把计划条目转成实际组记录。已存在同一动作实际记录时跳过，避免重复点击产生重复组；
     * 动作名不存在于本地动作库时自动创建自定义动作。
     */
    suspend fun fillPlanEntriesToWorkout(
        dateEpochDay: Long,
        entries: List<PlanEntryEntity>,
    ): PlanFillSummary = withContext(Dispatchers.IO) {
        database.withTransaction {
            var insertedExercises = 0
            var insertedSets = 0
            var skippedExisting = 0
            val existingIds = workoutDao.getForDate(dateEpochDay).map { it.exerciseId }.toMutableSet()
            val ordered = entries.sortedWith(compareBy<PlanEntryEntity> { it.itemOrder }.thenBy { it.id })
            for (entry in ordered) {
                val name = entry.exerciseName.trim()
                if (name.isEmpty()) continue
                val existingExercise = exerciseDao.findByName(name)
                val exerciseId = existingExercise?.id ?: exerciseDao.insert(
                    ExerciseEntity(name = name, isCustom = true),
                )
                if (exerciseId in existingIds) {
                    skippedExisting += 1
                    continue
                }
                if (metaDao.get(dateEpochDay, exerciseId) == null) {
                    metaDao.upsert(
                        ExerciseDaySettingEntity(
                            date = dateEpochDay,
                            exerciseId = exerciseId,
                            orderIndex = metaDao.maxOrderIndex(dateEpochDay) + 1,
                        ),
                    )
                }
                val existingForExercise = workoutDao.getSetsForExercise(dateEpochDay, exerciseId)
                val startOrder = (existingForExercise.maxOfOrNull { it.orderIndex } ?: -1) + 1
                val count = (entry.targetSets ?: 1).coerceIn(1, 50)
                val weightKg = entry.targetWeightKg
                    ?: PlanTextParsing.parseSingleWeight(entry.targetWeightText)
                    ?: 0.0
                val reps = entry.targetReps ?: 0
                val note = entry.notes?.trim()?.takeIf { it.isNotEmpty() }
                val sets = List(count) { index ->
                    WorkoutSetEntity(
                        date = dateEpochDay,
                        exerciseId = exerciseId,
                        exerciseName = name,
                        setType = SetType.DEFAULT,
                        weightKg = weightKg,
                        reps = reps,
                        done = false,
                        orderIndex = startOrder + index,
                        note = if (index == 0) note else null,
                        rpe = null,
                    )
                }
                workoutDao.insertAll(sets)
                existingIds.add(exerciseId)
                insertedExercises += 1
                insertedSets += sets.size
            }
            PlanFillSummary(insertedExercises, insertedSets, skippedExisting)
        }
    }

    suspend fun saveRestDay(date: LocalDate, reason: String, colorHex: String) =
        withContext(Dispatchers.IO) {
            restDayDao.upsert(
                RestDayEntity(
                    date = date.toEpochDay(),
                    reason = reason.trim(),
                    colorHex = normalizeColor(colorHex),
                    createdAt = System.currentTimeMillis(),
                ),
            )
        }

    suspend fun deleteRestDay(date: LocalDate) = withContext(Dispatchers.IO) {
        restDayDao.delete(date.toEpochDay())
    }

    private fun normalizeColor(raw: String): String {
        val cleaned = raw.trim().trimStart('#').uppercase()
        return if (Regex("[0-9A-F]{6}").matches(cleaned)) "#$cleaned" else DEFAULT_REST_COLOR
    }

    companion object {
        const val DEFAULT_REST_COLOR = "#51782B"
    }
}
