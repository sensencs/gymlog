package com.example.gymlog.domain.usecase

import com.example.gymlog.data.ExerciseRepository
import com.example.gymlog.data.TrainingPlanRepository
import com.example.gymlog.data.WorkoutRepository
import com.example.gymlog.data.local.PlanEntryEntity
import com.example.gymlog.data.local.PlanDayEntity
import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.WorkoutSetEntity
import com.example.gymlog.data.local.shownName
import com.example.gymlog.data.plan.PlanTextParsing
import com.example.gymlog.domain.model.UserProfile
import com.example.gymlog.domain.repository.UserProfileRepository
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.coroutines.flow.first

/** 生成可复制给外部 AI 的结构化训练/计划分析文本；只读 Repository，不写库。 */
class BuildAiAnalysisReportUseCase(
    private val workoutRepository: WorkoutRepository,
    private val trainingPlanRepository: TrainingPlanRepository,
    private val exerciseRepository: ExerciseRepository,
    private val userProfileRepository: UserProfileRepository,
) {
    suspend operator fun invoke(startDate: LocalDate, endDate: LocalDate): String {
        val start = startDate.toEpochDay()
        val end = endDate.toEpochDay()
        val profile = userProfileRepository.getProfile()
        val records = workoutRepository.getAllForExport()
            .filter { it.date in start..end }
            .sortedWith(
                compareBy<WorkoutSetEntity> { it.date }
                    .thenBy { it.exerciseId }
                    .thenBy { it.orderIndex }
                    .thenBy { it.id },
            )
        val planEntries = trainingPlanRepository.allEntries.first()
            .filter { it.workoutDate in start..end }
            .sortedWith(compareBy<PlanEntryEntity> { it.workoutDate }.thenBy { it.planId }.thenBy { it.itemOrder }.thenBy { it.id })
        val planDays = trainingPlanRepository.allDays.first().filter { it.date in start..end }.sortedBy { it.date }
        val actionNames = exerciseRepository.getAllEnriched().associate { it.id to it.shownName }
        return buildAiAnalysisReportText(
            startDate = startDate,
            endDate = endDate,
            profile = profile,
            records = records,
            planEntries = planEntries,
            planDays = planDays,
            actionNames = actionNames,
        )
    }
}

internal fun buildAiAnalysisReportText(
    startDate: LocalDate,
    endDate: LocalDate,
    profile: UserProfile?,
    records: List<WorkoutSetEntity>,
    planEntries: List<PlanEntryEntity>,
    planDays: List<PlanDayEntity>,
    actionNames: Map<Long, String>,
): String {
        val days = ChronoUnit.DAYS.between(startDate, endDate) + 1
        val out = StringBuilder()
        out.appendLine("===== GymCat AI 分析输入 =====")
        out.appendLine("分析日期范围：$startDate ~ $endDate（$days 天）")
        out.appendLine("说明：日期均为本地自然日；重量单位 kg；组类型 default=正式组、warmup=热身组、drop=递减组。")
        out.appendLine()
        out.appendLine("## 一、用户信息")
        if (profile == null || profile.isEmpty) {
            out.appendLine("未填写用户信息。")
        } else {
            out.appendLine("名字：${profile.name ?: "未填写"}")
            out.appendLine("年龄：${profile.age?.let { "$it 岁" } ?: "未填写"}")
            out.appendLine("身高：${profile.heightCm?.let { "${number(it)} cm" } ?: "未填写"}")
            out.appendLine("体重：${profile.weightKg?.let { "${number(it)} kg" } ?: "未填写"}")
        }
        out.appendLine()
        out.appendLine("## 二、训练计划（时间范围内）")
        if (planEntries.isEmpty()) {
            out.appendLine("该时间段没有训练计划条目。")
        } else {
            val planNames = planEntries.map { it.planName }.distinct()
            out.appendLine("涉及计划：${planNames.joinToString(" / ")}")
            if (planDays.isNotEmpty()) {
                out.appendLine("计划日程/重点：")
                for (day in planDays) {
                    val focus = day.focus?.takeIf { it.isNotBlank() }
                    val notes = day.notes?.takeIf { it.isNotBlank() }
                    if (focus != null || notes != null) {
                        out.appendLine("- ${LocalDate.ofEpochDay(day.date)} | 重点：${focus ?: "—"} | 备注：${notes ?: "—"}")
                    }
                }
            }
            out.appendLine("计划动作目标：")
            for (entry in planEntries) {
                val date = LocalDate.ofEpochDay(entry.workoutDate)
                val target = planEntryTarget(entry)
                val weight = entry.targetWeightText?.takeIf { it.isNotBlank() }
                    ?: entry.targetWeightKg?.let { "${number(it)} kg" }
                val actualSets = actualSetsForPlanEntry(entry, records, actionNames)
                val completedBySets = actualSets.isNotEmpty() && actualSets.all { it.done }
                out.appendLine(
                    "- $date | ${entry.exerciseName} | 目标 $target" +
                        (weight?.let { " | 重量 $it" } ?: "") +
                        " | 计划状态=${if (completedBySets) "已完成" else "未完成"}" +
                        "（实际 ${actualSets.count { it.done }}/${actualSets.size} 组）" +
                        (entry.notes?.takeIf { it.isNotBlank() }?.let { " | 备注=$it" } ?: ""),
                )
            }
        }
        out.appendLine()
        out.appendLine("## 三、实际训练记录（时间范围内）")
        if (records.isEmpty()) {
            out.appendLine("该时间段没有实际训练记录。")
        } else {
            for (set in records) {
                val date = LocalDate.ofEpochDay(set.date)
                val action = actionNames[set.exerciseId] ?: set.exerciseName
                out.appendLine(
                    "- $date | $action | 第${set.orderIndex + 1}组 | 类型=${set.setType.csvValue} | " +
                        "${number(set.weightKg)} kg × ${set.reps} 次 | 完成=${if (set.done) "是" else "否"} | " +
                        "RPE=${set.rpe?.let { number(it.toDouble()) } ?: "—"} | 备注=${set.note?.takeIf { it.isNotBlank() } ?: "—"}",
                )
            }
        }
        out.appendLine()
        out.appendLine("## 四、完成率")
        val doneSets = records.count { it.done }
        out.appendLine("实际组完成率：${percent(doneSets, records.size)}（$doneSets/${records.size} 组）")
        val donePlan = planEntries.count { entry ->
            val actualSets = actualSetsForPlanEntry(entry, records, actionNames)
            actualSets.isNotEmpty() && actualSets.all { it.done }
        }
        out.appendLine("计划动作完成率：${percent(donePlan, planEntries.size)}（$donePlan/${planEntries.size} 个动作）")
        out.appendLine()
        out.appendLine("## 五、容量统计")
        val formalSets = records.filter { it.setType == SetType.DEFAULT }
        val formalVolume = formalSets.sumOf { it.weightKg * it.reps }
        out.appendLine("正式组容量（default 组 重量×次数之和）：${number(formalVolume)} kg")
        out.appendLine("记录总组数：${records.size}；完成组数：$doneSets；正式组数：${formalSets.size}")
        if (formalSets.isNotEmpty()) {
            out.appendLine("按动作正式容量：")
            formalSets.groupBy { it.exerciseId }.map { (id, sets) ->
                val name = actionNames[id] ?: sets.first().exerciseName
                name to sets.sumOf { it.weightKg * it.reps }
            }.sortedByDescending { it.second }.forEach { (name, volume) ->
                out.appendLine("- $name：${number(volume)} kg")
            }
        }
        return out.toString().trimEnd()
}

private fun planEntryTarget(entry: PlanEntryEntity): String =
    entry.targetRaw?.takeIf { it.isNotBlank() } ?: buildString {
        entry.targetSets?.let { append("$it 组") }
        entry.targetReps?.let {
            if (isNotEmpty()) append(" × ")
            append(if (entry.targetRepsMax != null) "$it–${entry.targetRepsMax} 次" else "$it 次")
        }
        entry.targetDurationSeconds?.let { append(" $it 秒") }
        entry.targetDistanceMeters?.let { append(" $it 米") }
    }.ifBlank { "按计划" }

private fun actualSetsForPlanEntry(
    entry: PlanEntryEntity,
    records: List<WorkoutSetEntity>,
    actionNames: Map<Long, String>,
): List<WorkoutSetEntity> {
    val entryName = PlanTextParsing.normalizeName(entry.exerciseName)
    return records.filter { set ->
        if (set.date != entry.workoutDate) return@filter false
        if (entry.exerciseId != null && set.exerciseId == entry.exerciseId) return@filter true
        PlanTextParsing.normalizeName(actionNames[set.exerciseId] ?: set.exerciseName) == entryName
    }
}

private fun number(value: Double): String =
    BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

private fun percent(done: Int, total: Int): String =
    if (total <= 0) "—（无数据）" else String.format(Locale.US, "%.1f%%", done * 100.0 / total)
