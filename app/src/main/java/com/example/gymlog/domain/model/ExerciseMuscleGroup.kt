package com.example.gymlog.domain.model

import com.example.gymlog.data.local.ExerciseEntity

/** 动作库统一使用的中文标准肌肉分类；新字段 muscleGroup 存枚举名。 */
enum class ExerciseMuscleGroup(val displayName: String) {
    CHEST("胸"),
    BACK("背"),
    LEGS("腿"),
    GLUTES("臀"),
    SHOULDERS("肩"),
    ARMS("手臂"),
    CORE("核心"),
    CARDIO("有氧"),
    FULL_BODY("全身"),
    OTHER("其他"),
    ;

    companion object {
        fun fromStored(value: String?): ExerciseMuscleGroup? {
            val raw = value?.trim().orEmpty()
            if (raw.isEmpty()) return null
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
        }
    }
}

/** 优先新字段；旧数据字段为空时从 bodyPart/target 兜底；无法归类归“其他”。 */
fun ExerciseEntity.resolvedMuscleGroup(): ExerciseMuscleGroup =
    ExerciseMuscleGroup.fromStored(muscleGroup)
        ?: resolveExerciseMuscleGroup(bodyPart, target)

/**
 * 将现有动作库 body_part / target 映射到标准中文分类。
 * 现有库 body_part 主要靠 upper legs + target(glutes) 区分“臀”，其余 upper/lower legs 归“腿”。
 */
fun resolveExerciseMuscleGroup(
    bodyPart: String?,
    target: String?,
): ExerciseMuscleGroup {
    val body = normalizeMuscleValue(bodyPart)
    val targetValue = normalizeMuscleValue(target)
    val targetGroup = targetMuscleValue(targetValue)
    return when (body) {
        "cardio", "有氧" -> ExerciseMuscleGroup.CARDIO
        "full body", "fullbody", "全身" -> ExerciseMuscleGroup.FULL_BODY
        "upper legs", "大腿" -> if (targetValue in GLUTE_TARGETS) ExerciseMuscleGroup.GLUTES else ExerciseMuscleGroup.LEGS
        "lower legs", "小腿" -> ExerciseMuscleGroup.LEGS
        "legs", "leg", "腿部", "腿" -> if (targetValue in GLUTE_TARGETS) ExerciseMuscleGroup.GLUTES else ExerciseMuscleGroup.LEGS
        "glutes", "臀部", "臀" -> ExerciseMuscleGroup.GLUTES
        "chest", "胸部", "胸" -> ExerciseMuscleGroup.CHEST
        "back", "背部", "背" -> ExerciseMuscleGroup.BACK
        "shoulders", "肩部", "肩" -> ExerciseMuscleGroup.SHOULDERS
        "upper arms", "lower arms", "手臂", "上臂", "前臂" -> ExerciseMuscleGroup.ARMS
        "waist", "腰部", "腰", "核心" -> ExerciseMuscleGroup.CORE
        "neck", "颈部" -> ExerciseMuscleGroup.OTHER
        else -> targetGroup ?: ExerciseMuscleGroup.OTHER
    }
}

private val GLUTE_TARGETS = setOf(
    "glutes",
    "gluteus maximus",
    "gluteus medius",
    "gluteus minimus",
    "臀",
    "臀部",
    "臀肌",
    "臀大肌",
    "臀中肌",
)

private fun normalizeMuscleValue(raw: String?): String =
    raw?.trim()?.lowercase()?.replace('_', ' ').orEmpty()

private fun targetMuscleValue(target: String): ExerciseMuscleGroup? = when (target) {
    in setOf("pectorals", "chest", "pectoralis major", "胸", "胸部", "胸肌") -> ExerciseMuscleGroup.CHEST
    in setOf(
        "lats",
        "upper back",
        "spine",
        "traps",
        "back",
        "背",
        "背部",
        "背阔肌",
        "上背",
        "脊柱",
        "斜方肌",
    ) -> ExerciseMuscleGroup.BACK
    in GLUTE_TARGETS -> ExerciseMuscleGroup.GLUTES
    in setOf(
        "quads",
        "quadriceps",
        "hamstrings",
        "calves",
        "adductors",
        "abductors",
        "legs",
        "leg",
        "股四头肌",
        "腘绳肌",
        "小腿肌",
        "内收肌",
        "外展肌",
        "腿",
        "腿部",
        "大腿",
        "小腿",
    ) -> ExerciseMuscleGroup.LEGS
    in setOf("delts", "deltoids", "shoulders", "肩", "肩部", "三角肌") -> ExerciseMuscleGroup.SHOULDERS
    in setOf(
        "biceps",
        "triceps",
        "forearms",
        "arms",
        "肱二头肌",
        "肱三头肌",
        "前臂肌",
        "手臂",
        "上臂",
        "前臂",
    ) -> ExerciseMuscleGroup.ARMS
    in setOf("abs", "waist", "core", "abdominals", "腹", "腹部", "腹肌", "核心", "腰", "腰部") ->
        ExerciseMuscleGroup.CORE
    in setOf("cardiovascular system", "cardio", "心血管系统", "有氧") -> ExerciseMuscleGroup.CARDIO
    in setOf("full body", "fullbody", "全身") -> ExerciseMuscleGroup.FULL_BODY
    else -> null
}

fun filterExercisesByMuscleGroup(
    exercises: List<ExerciseEntity>,
    group: ExerciseMuscleGroup?,
): List<ExerciseEntity> =
    if (group == null) exercises else exercises.filter { it.resolvedMuscleGroup() == group }

/** 所有 10 个标准分类都出现在结果中（无动作的分类计数为 0），供分类筛选 UI 直接展示。 */
fun countExercisesByMuscleGroup(
    exercises: List<ExerciseEntity>,
): Map<ExerciseMuscleGroup, Int> {
    val counts = ExerciseMuscleGroup.entries.associateWith { 0 }.toMutableMap()
    exercises.forEach { exercise ->
        val group = exercise.resolvedMuscleGroup()
        counts[group] = (counts[group] ?: 0) + 1
    }
    return counts
}
