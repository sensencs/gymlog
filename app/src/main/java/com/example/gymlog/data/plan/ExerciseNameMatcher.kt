package com.example.gymlog.data.plan

import com.example.gymlog.data.local.ExerciseAliasMappingEntity
import com.example.gymlog.data.local.ExerciseEntity
import java.util.Locale

enum class ExerciseMatchSource {
    PERSISTED_ALIAS,
    EXACT,
    NORMALIZED,
    BUILTIN_ALIAS,
}

data class ExerciseMatchResult(
    val exercise: ExerciseEntity,
    val source: ExerciseMatchSource,
)

/**
 * 计划动作名 -> 本地动作库匹配：
 * 1. 用户手动记住的别名映射；2. 原样精确匹配；3. 忽略大小写/空格/标点的标准化匹配；
 * 4. 内置中英文常见训练动作别名（例如 杠铃深蹲 -> barbell full squat）。
 * 匹配不到返回 null，由各页面显示“未匹配/更换动作”。
 */
object ExerciseNameMatcher {
    fun normalizeSimple(raw: String): String =
        raw.trim().lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }

    fun stripParentheses(raw: String): String =
        raw.replace(Regex("[（(][^）)]*[）)]"), " ")

    fun aliasKey(raw: String): String = normalizeSimple(stripParentheses(raw))

    fun match(
        rawName: String,
        exercises: List<ExerciseEntity>,
        aliases: List<ExerciseAliasMappingEntity> = emptyList(),
    ): ExerciseMatchResult? {
        val trimmed = rawName.trim()
        if (trimmed.isEmpty() || exercises.isEmpty()) return null
        val key = aliasKey(trimmed)
        val simple = normalizeSimple(trimmed)

        aliases.firstOrNull { it.aliasKey == key }?.let { mapping ->
            exercises.firstOrNull { it.id == mapping.exerciseId }?.let { exercise ->
                return ExerciseMatchResult(exercise, ExerciseMatchSource.PERSISTED_ALIAS)
            }
        }

        // 预置的 1324 动作库优先于用户自定义动作；旧版本计划填入曾创建过同名中文自定义动作，
        // 不能让它们抢在英文预置动作之前被匹配。
        val builtInExercises = exercises.filter { !it.isCustom }
        builtInExercises.firstOrNull { it.name == trimmed }?.let { exercise ->
            return ExerciseMatchResult(exercise, ExerciseMatchSource.EXACT)
        }

        builtInExercises.firstOrNull { normalizeSimple(it.name) == simple }?.let { exercise ->
            return ExerciseMatchResult(exercise, ExerciseMatchSource.NORMALIZED)
        }

        val canonical = BUILTIN_ALIASES[key] ?: BUILTIN_ALIASES[simple]
        if (canonical != null) {
            val canonicalKey = normalizeSimple(canonical)
            builtInExercises.firstOrNull {
                normalizeSimple(it.name) == canonicalKey || it.name.equals(canonical, ignoreCase = true)
            }?.let { exercise ->
                return ExerciseMatchResult(exercise, ExerciseMatchSource.BUILTIN_ALIAS)
            }
        }

        // 自动匹配只针对预置的 1324 动作库；自定义动作只能通过用户手动保存的别名映射关联。
        return null
    }

    private val BUILTIN_ALIASES: Map<String, String> = mapOf(
        // 下肢
        "杠铃深蹲" to "barbell full squat",
        "深蹲" to "barbell full squat",
        "颈前深蹲" to "barbell front squat",
        "前蹲" to "barbell front squat",
        "深蹲跳" to "jump squat",
        "臀推" to "barbell glute bridge",
        "臀桥" to "barbell glute bridge",
        // 推类
        "正常卧推" to "barbell bench press",
        "卧推" to "barbell bench press",
        "平板卧推" to "barbell bench press",
        "杠铃卧推" to "barbell bench press",
        "哑铃卧推" to "dumbbell bench press",
        "上斜卧推" to "barbell incline bench press",
        "上斜杠铃卧推" to "barbell incline bench press",
        "哑铃上斜卧推" to "dumbbell incline bench press",
        "哑铃飞鸟" to "dumbbell fly",
        "飞鸟" to "dumbbell fly",
        "俯卧撑" to "push-up",
        "哑铃侧平举" to "dumbbell lateral raise",
        "侧平举" to "dumbbell lateral raise",
        "哑铃前平举" to "dumbbell front raise",
        "前平举" to "dumbbell front raise",
        "后束飞鸟" to "dumbbell rear delt raise",
        "俯身飞鸟" to "dumbbell rear delt raise",
        "绳索侧平举" to "cable lateral raise",
        "杠铃耸肩" to "barbell shrug",
        "耸肩" to "barbell shrug",
        // 拉类
        "硬拉" to "barbell deadlift",
        "杠铃硬拉" to "barbell deadlift",
        "传统硬拉" to "barbell deadlift",
        "罗马尼亚硬拉" to "barbell romanian deadlift",
        "直腿硬拉" to "barbell romanian deadlift",
        "哑铃罗马尼亚硬拉" to "dumbbell romanian deadlift",
        "相扑硬拉" to "barbell sumo deadlift",
        "引体向上" to "pull-up",
        "引体" to "pull-up",
        "高位下拉" to "cable pulldown",
        "坐姿划船" to "cable seated row",
        "直臂下压" to "cable straight arm pulldown",
        "杠铃划船" to "barbell bent over row",
        "俯身杠铃划船" to "barbell bent over row",
        "哑铃划船" to "dumbbell bent over row",
        "单臂哑铃划船" to "dumbbell bent over row",
        // 手臂
        "杠铃弯举" to "barbell curl",
        "哑铃弯举" to "dumbbell biceps curl",
        "哑铃锤式弯举" to "dumbbell hammer curl",
        "锤式弯举" to "dumbbell hammer curl",
        "绳索弯举" to "cable curl",
        "三头下压" to "cable pushdown",
        "绳索三头下压" to "cable pushdown",
        "绳索下压" to "cable pushdown",
        "反向腕弯举" to "barbell reverse wrist curl",
        // 核心/体能
        "悬垂举腿" to "hanging leg raise",
        "悬挂举腿" to "hanging leg raise",
        "绳索卷腹" to "cable kneeling crunch",
        "农夫走" to "farmers walk",
        "农夫行走" to "farmers walk",
        "跳箱" to "box jump down with one leg stabilization",
        // 英文常见简称（标准化后无空格、小写）
        "benchpress" to "barbell bench press",
        "squat" to "barbell full squat",
        "deadlift" to "barbell deadlift",
        "romaniandeadlift" to "barbell romanian deadlift",
        "pullup" to "pull-up",
        "pushup" to "push-up",
        "latpulldown" to "cable pulldown",
        "seatedrow" to "cable seated row",
        "hammercurl" to "dumbbell hammer curl",
        "lateralraise" to "dumbbell lateral raise",
    )
}
