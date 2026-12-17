package com.example.gymlog.data

import androidx.room.withTransaction
import com.example.gymlog.data.local.ExerciseDaySettingEntity
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.GymLogDatabase
import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.WorkoutSetEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class HistoryDedupKey(
    val date: Long,
    val exerciseName: String,
    val setType: SetType,
    val weightKg: Double,
    val reps: Int,
    val done: Boolean,
)

/**
 * 历史训练记录 CSV 的恢复：只操作 workout_sets（覆盖时清空并重插），
 * 不接触 training_plans / plan_entries / plan_days / rest_days / day_titles。
 */
class HistoryBackupRepository(private val database: GymLogDatabase) {
    private val workoutDao = database.workoutDao()
    private val exerciseDao = database.exerciseDao()
    private val metaDao = database.exerciseDaySettingDao()

    suspend fun recordCount(): Int = withContext(Dispatchers.IO) {
        workoutDao.count()
    }

    suspend fun importCsv(
        records: List<HistoryRecordDraft>,
        mode: HistoryImportMode,
    ): HistoryImportSummary = withContext(Dispatchers.IO) {
        database.withTransaction {
            val existingSets = if (mode == HistoryImportMode.APPEND) workoutDao.getAll() else emptyList()
            if (mode == HistoryImportMode.OVERWRITE) {
                // 只覆盖训练记录表；动作库、训练计划、休息日、当天标题等其它表不动。
                workoutDao.deleteAll()
            }
            val remainingExisting = existingSets
                .groupingBy { it.dedupKey() }
                .eachCount()
                .toMutableMap()
            val nextOrder = mutableMapOf<Pair<Long, Long>, Int>()
            for (set in existingSets) {
                val key = set.date to set.exerciseId
                nextOrder[key] = maxOf(nextOrder[key] ?: 0, set.orderIndex + 1)
            }
            val exerciseIds = mutableMapOf<String, Long>()
            var imported = 0
            var skipped = 0
            for (record in records) {
                val dedupKey = record.dedupKey()
                if (mode == HistoryImportMode.APPEND) {
                    val count = remainingExisting[dedupKey] ?: 0
                    if (count > 0) {
                        remainingExisting[dedupKey] = count - 1
                        skipped += 1
                        continue
                    }
                }
                val name = record.exerciseName.trim()
                val nameKey = name.lowercase()
                var exerciseId = exerciseIds[nameKey]
                if (exerciseId == null) {
                    val existingExercise = exerciseDao.findByName(name)
                    exerciseId = existingExercise?.id ?: exerciseDao.insert(
                        ExerciseEntity(name = name, isCustom = true),
                    )
                    exerciseIds[nameKey] = exerciseId
                }
                val epochDay = record.date.toEpochDay()
                if (metaDao.get(epochDay, exerciseId) == null) {
                    metaDao.upsert(
                        ExerciseDaySettingEntity(
                            date = epochDay,
                            exerciseId = exerciseId,
                            orderIndex = metaDao.maxOrderIndex(epochDay) + 1,
                        ),
                    )
                }
                val orderKey = epochDay to exerciseId
                val orderIndex = nextOrder[orderKey] ?: 0
                nextOrder[orderKey] = orderIndex + 1
                workoutDao.insert(
                    WorkoutSetEntity(
                        date = epochDay,
                        exerciseId = exerciseId,
                        exerciseName = name,
                        setType = record.setType,
                        weightKg = record.weightKg,
                        reps = record.reps,
                        done = record.done,
                        orderIndex = orderIndex,
                        note = record.note,
                        rpe = record.rpe,
                    ),
                )
                imported += 1
            }
            HistoryImportSummary(
                importedCount = imported,
                skippedDuplicateCount = skipped,
                totalAfter = workoutDao.count(),
                mode = mode,
            )
        }
    }

    private fun canonicalWeight(value: Double): Double = if (value == 0.0) 0.0 else value

    private fun WorkoutSetEntity.dedupKey() = HistoryDedupKey(
        date = date,
        exerciseName = exerciseName.trim().lowercase(),
        setType = setType,
        weightKg = canonicalWeight(weightKg),
        reps = reps,
        done = done,
    )

    private fun HistoryRecordDraft.dedupKey() = HistoryDedupKey(
        date = date.toEpochDay(),
        exerciseName = exerciseName.trim().lowercase(),
        setType = setType,
        weightKg = canonicalWeight(weightKg),
        reps = reps,
        done = done,
    )
}
