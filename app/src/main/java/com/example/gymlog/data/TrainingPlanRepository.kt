package com.example.gymlog.data

import androidx.room.withTransaction
import com.example.gymlog.data.local.ExerciseDaySettingEntity
import com.example.gymlog.data.local.ExerciseAliasMappingEntity
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.data.local.GymLogDatabase
import com.example.gymlog.data.local.PlanDayEntity
import com.example.gymlog.data.local.PlanEntryEntity
import com.example.gymlog.data.local.RestDayEntity
import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.TrainingPlanEntity
import com.example.gymlog.data.local.WorkoutSetEntity
import com.example.gymlog.data.local.shownName
import com.example.gymlog.data.plan.PlanImportMode
import com.example.gymlog.data.plan.PlanTextParsing
import com.example.gymlog.data.plan.ScheduledPlan
import com.example.gymlog.data.plan.ExerciseNameMatcher
import com.example.gymlog.data.plan.findPlanEntriesToReplace
import com.example.gymlog.data.plan.copyPlanDaysToDate
import com.example.gymlog.data.plan.copyPlanEntriesToDate
import com.example.gymlog.data.plan.AiPlanApplyMode
import com.example.gymlog.data.plan.AiPlanApplyResult
import com.example.gymlog.data.plan.AiPlanDraft
import com.example.gymlog.data.plan.mergeAiPlanDrafts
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

    suspend fun getAllExercises(): List<ExerciseEntity> = withContext(Dispatchers.IO) {
        enrichExercisesWithAliases(
            exerciseDao.getAll(),
            database.exerciseAliasDao().getAll(),
        )
    }

    suspend fun getAllAliases(): List<ExerciseAliasMappingEntity> = withContext(Dispatchers.IO) {
        planDao.getAllAliases()
    }

    suspend fun getPlanEntriesBetween(startDate: LocalDate, endDate: LocalDate): List<PlanEntryEntity> =
        withContext(Dispatchers.IO) {
            planDao.getEntriesBetween(startDate.toEpochDay(), endDate.toEpochDay())
        }

    /**
     * AI 调整后的计划同步：只在 plan_entries 上增改/删除（覆盖模式仅删除所选日期范围内未命中的计划条目），
     * 绝不触碰 workout_sets 实际训练记录、动作库、休息日或当天标题。
     */
    suspend fun applyAiPlanAdjustments(
        startDate: LocalDate,
        endDate: LocalDate,
        drafts: List<AiPlanDraft>,
        mode: AiPlanApplyMode,
    ): AiPlanApplyResult = withContext(Dispatchers.IO) {
        database.withTransaction {
            val startEpoch = startDate.toEpochDay()
            val endEpoch = endDate.toEpochDay()
            val existing = planDao.getEntriesBetween(startEpoch, endEpoch)
            val merge = mergeAiPlanDrafts(existing, drafts, mode)
            val exercises = exerciseDao.getAll()
            val aliases = planDao.getAllAliases()
            fun matchedId(name: String): Long? =
                ExerciseNameMatcher.match(name, exercises, aliases)?.exercise?.id

            for ((oldEntry, draft) in merge.updates) {
                planDao.updateEntry(
                    oldEntry.copy(
                        exerciseName = draft.exerciseName.trim(),
                        targetSets = draft.targetSets,
                        targetReps = draft.targetReps,
                        targetRepsMax = draft.targetRepsMax,
                        targetDurationSeconds = null,
                        targetDistanceMeters = null,
                        targetRaw = draft.targetRaw,
                        targetWeightText = draft.targetWeightText,
                        targetWeightKg = draft.targetWeightKg,
                        notes = draft.notes,
                        exerciseId = matchedId(draft.exerciseName) ?: oldEntry.exerciseId,
                    ),
                )
            }

            var newPlanName: String? = null
            if (merge.inserts.isNotEmpty()) {
                val planName = "AI 调整计划 ${startDate} 至 ${endDate}"
                newPlanName = planName
                val planId = planDao.insertPlan(
                    TrainingPlanEntity(
                        name = planName,
                        sourceFileName = "ai_analysis",
                        importedAt = System.currentTimeMillis(),
                        startDate = startEpoch,
                        totalWeeks = null,
                        notes = "由 AI 分析页粘贴的调整后计划生成",
                    ),
                )
                val nextOrderByDate = existing
                    .groupBy { it.workoutDate }
                    .mapValues { (_, entries) -> (entries.maxOfOrNull { it.itemOrder } ?: -1) + 1 }
                    .toMutableMap()
                val newEntries = merge.inserts.map { draft ->
                    val date = draft.date.toEpochDay()
                    val order = nextOrderByDate[date] ?: 0
                    nextOrderByDate[date] = order + 1
                    PlanEntryEntity(
                        planId = planId,
                        planName = planName,
                        workoutDate = date,
                        weekNumber = null,
                        weekday = null,
                        exerciseName = draft.exerciseName.trim(),
                        targetSets = draft.targetSets,
                        targetReps = draft.targetReps,
                        targetRepsMax = draft.targetRepsMax,
                        targetDurationSeconds = null,
                        targetDistanceMeters = null,
                        targetRaw = draft.targetRaw,
                        targetWeightText = draft.targetWeightText,
                        targetWeightKg = draft.targetWeightKg,
                        notes = draft.notes,
                        completed = false,
                        itemOrder = order,
                        exerciseId = matchedId(draft.exerciseName),
                    )
                }
                planDao.insertEntries(newEntries)
            }

            for (entry in merge.deletes) {
                planDao.deleteEntryById(entry.id)
            }
            AiPlanApplyResult(
                addedCount = merge.inserts.size,
                modifiedCount = merge.updates.size,
                removedCount = merge.deletes.size,
                newPlanName = newPlanName,
            )
        }
    }

    /**
     * 手动把计划动作名映射到某个动作库动作：持久化别名，并同步更新已导入且同名的计划条目。
     * 不改动任何已生成的实际训练记录。
     */
    suspend fun updateAliasMapping(rawName: String, exerciseId: Long) =
        withContext(Dispatchers.IO) {
            val trimmed = rawName.trim()
            val key = ExerciseNameMatcher.aliasKey(trimmed)
            if (key.isEmpty()) return@withContext
            database.withTransaction {
                planDao.upsertAlias(
                    ExerciseAliasMappingEntity(
                        aliasKey = key,
                        aliasName = trimmed,
                        exerciseId = exerciseId,
                        updatedAt = System.currentTimeMillis(),
                    ),
                )
                val entries = planDao.getAllEntries()
                for (entry in entries) {
                    if (entry.exerciseId != exerciseId &&
                        ExerciseNameMatcher.aliasKey(entry.exerciseName) == key
                    ) {
                        planDao.updateEntryExerciseId(entry.id, exerciseId)
                    }
                }
            }
        }

    /**
     * 替换动作的同步预览：找出当前日期及未来同一计划中需要改名的条目。
     * 只读取 plan_entries，不触碰 workout_sets。
     */
    suspend fun findPlanReplacementTargets(
        sourceEntry: PlanEntryEntity?,
        oldExerciseId: Long?,
    ): List<PlanEntryEntity> = withContext(Dispatchers.IO) {
        findPlanEntriesToReplace(
            entries = planDao.getAllEntries(),
            sourceEntry = sourceEntry,
            oldExerciseId = oldExerciseId,
        )
    }

    /**
     * 应用计划动作替换：仅更新传入的 plan_entries，保留组数/次数/重量/备注等全部字段，
     * 并保存旧动作名 -> 新动作 id 的映射供后续导入优先匹配。
     * 不修改任何 workout_sets 实际训练记录（实际组的迁移由 WorkoutRepository 负责）。
     */
    suspend fun applyPlanReplacement(
        entriesToUpdate: List<PlanEntryEntity>,
        targetExercise: ExerciseEntity,
        aliasSourceName: String?,
    ): Int = withContext(Dispatchers.IO) {
        database.withTransaction {
            var updated = 0
            for (entry in entriesToUpdate) {
                val replaced = entry.copy(
                    exerciseName = targetExercise.shownName,
                    exerciseId = targetExercise.id,
                )
                if (replaced != entry) {
                    planDao.updateEntry(replaced)
                    updated++
                }
            }
            val rawAlias = aliasSourceName?.trim().orEmpty()
            if (rawAlias.isNotEmpty()) {
                val key = ExerciseNameMatcher.aliasKey(rawAlias)
                if (key.isNotEmpty()) {
                    planDao.upsertAlias(
                        ExerciseAliasMappingEntity(
                            aliasKey = key,
                            aliasName = rawAlias,
                            exerciseId = targetExercise.id,
                            updatedAt = System.currentTimeMillis(),
                        ),
                    )
                }
            }
            updated
        }
    }

    /** 保存某天某一计划内的动作顺序（同计划内 itemOrder 重排为 0..n-1）。 */
    suspend fun reorderPlanEntries(
        dateEpochDay: Long,
        planId: Long,
        orderedEntryIds: List<Long>,
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val byId = planDao.getEntriesForDate(dateEpochDay)
                .filter { it.planId == planId }
                .associateBy { it.id }
            orderedEntryIds.forEachIndexed { index, entryId ->
                val entry = byId[entryId] ?: return@forEachIndexed
                if (entry.itemOrder != index) {
                    planDao.updateEntry(entry.copy(itemOrder = index))
                }
            }
        }
    }

    /** 删除当天一条计划动作条目（仅当前日期；未来同模板计划不受影响）。 */
    suspend fun deletePlanEntry(entryId: Long) = withContext(Dispatchers.IO) {
        database.withTransaction {
            planDao.deleteEntryById(entryId)
        }
    }

    /**
     * 把 source 日期整天计划复制到 target 日期（仅 plan_entries / plan_days，不触碰 workout_sets）。
     * 目标日期原有计划条目会被整组替换，已有实际训练记录保持不变。
     */
    suspend fun copyDayPlan(sourceDateEpochDay: Long, targetDateEpochDay: Long): Int =
        withContext(Dispatchers.IO) {
            if (sourceDateEpochDay == targetDateEpochDay) return@withContext 0
            database.withTransaction {
                val sourceEntries = planDao.getEntriesForDate(sourceDateEpochDay)
                if (sourceEntries.isEmpty()) return@withTransaction 0
                val sourceDays = planDao.getDaysForDate(sourceDateEpochDay)
                planDao.deleteEntriesForDate(targetDateEpochDay)
                planDao.deleteDaysForDate(targetDateEpochDay)
                planDao.insertEntries(copyPlanEntriesToDate(sourceEntries, targetDateEpochDay))
                if (sourceDays.isNotEmpty()) {
                    planDao.insertDays(copyPlanDaysToDate(sourceDays, targetDateEpochDay))
                }
                sourceEntries.size
            }
        }

    /** 删除某日期全部计划条目与计划日信息；仅影响 plan_entries / plan_days，实际训练组不动。 */
    suspend fun deleteDayPlan(dateEpochDay: Long): Int = withContext(Dispatchers.IO) {
        database.withTransaction {
            val removed = planDao.getEntriesForDate(dateEpochDay).size
            planDao.deleteEntriesForDate(dateEpochDay)
            planDao.deleteDaysForDate(dateEpochDay)
            removed
        }
    }

    /** 为旧版本已导入、但尚无动作库关联的计划条目补做自动匹配。 */
    suspend fun matchUnmatchedPlanEntries(): Int = withContext(Dispatchers.IO) {
        database.withTransaction {
            val entries = planDao.getAllEntries()
            if (entries.isEmpty()) return@withTransaction 0
            val exercises = exerciseDao.getAll()
            if (exercises.isEmpty()) return@withTransaction 0
            val aliases = planDao.getAllAliases()
            var changed = 0
            for (entry in entries) {
                val matched = ExerciseNameMatcher.match(entry.exerciseName, exercises, aliases)
                if (matched != null) {
                    if (entry.exerciseId != matched.exercise.id) {
                        planDao.updateEntryExerciseId(entry.id, matched.exercise.id)
                        changed += 1
                    }
                } else if (entry.exerciseId != null) {
                    planDao.updateEntryExerciseId(entry.id, null)
                    changed += 1
                }
            }
            changed
        }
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
                    exerciseId = draft.exerciseId,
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
            val existingSets = workoutDao.getForDate(dateEpochDay)
            val existingIds = existingSets.map { it.exerciseId }.toMutableSet()
            val existingNames = existingSets
                .map { PlanTextParsing.normalizeName(it.exerciseName) }
                .toMutableSet()
            val ordered = entries.sortedWith(compareBy<PlanEntryEntity> { it.itemOrder }.thenBy { it.id })
            for (entry in ordered) {
                val name = entry.exerciseName.trim()
                if (name.isEmpty()) continue
                val matchedExercise = entry.exerciseId?.let { exerciseDao.getById(it) }
                val existingExercise = matchedExercise ?: exerciseDao.findByName(name)
                val exerciseId = existingExercise?.id ?: exerciseDao.insert(
                    ExerciseEntity(name = name, isCustom = true),
                )
                val libraryName = existingExercise?.name ?: name
                if (exerciseId in existingIds ||
                    PlanTextParsing.normalizeName(name) in existingNames ||
                    PlanTextParsing.normalizeName(libraryName) in existingNames
                ) {
                    skippedExisting += 1
                    existingIds.add(exerciseId)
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
                        exerciseName = libraryName,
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
                existingNames.add(PlanTextParsing.normalizeName(libraryName))
                insertedExercises += 1
                insertedSets += sets.size
            }
            if (insertedSets > 0) {
                database.workoutSessionDao().touch(dateEpochDay, System.currentTimeMillis())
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
