package com.example.gymlog.data

/** 当期训练评价文案：只依赖当前/上一周期聚合结果，便于单元测试与复用。 */
object StatsInsightBuilder {
    fun build(current: PeriodAggregate, previous: PeriodAggregate): String {
        if (current.totalVolume <= 0.0 && current.trainingDays == 0) {
            return "本周期还没有训练记录，先完成一次训练吧"
        }
        val volumeChange = StatsCalculator.percentChange(current.totalVolume, previous.totalVolume)
        val dailyAverageChange = StatsCalculator.percentChange(
            current.dailyAverageVolume,
            previous.dailyAverageVolume,
        )
        val daysDelta = current.trainingDays - previous.trainingDays
        return when {
            previous.totalVolume <= 0.0 -> "训练节奏正在建立，容量开始积累"
            dailyAverageChange != null && dailyAverageChange >= 8.0 ->
                "日均容量高于上期，训练强度在稳步提升"
            daysDelta > 0 && (volumeChange ?: 0.0) > 0.0 ->
                "训练节奏比上期更密集，容量在持续积累"
            (volumeChange ?: 0.0) > 0.0 -> "训练容量在积累，保持当前节奏"
            (volumeChange ?: 0.0) < -15.0 -> "训练容量较上期有所回落，注意恢复与连续性"
            else -> "训练节奏保持稳定，继续扎实完成每组"
        }
    }
}

/** 将肌群标签拆成大肌群/小肌群展示；未知或未分类标签归入小肌群。 */
object StatsMuscleClassifier {
    private val largeLabels = setOf(
        "胸肌", "胸部", "背阔肌", "上背", "背部", "斜方肌", "脊柱",
        "三角肌", "肩部", "股四头肌", "腘绳肌", "臀肌", "大腿", "核心",
    )

    fun isLarge(label: String): Boolean = label in largeLabels

    fun splitLargeSmall(
        groups: List<MuscleGroupCount>,
    ): Pair<List<MuscleGroupCount>, List<MuscleGroupCount>> =
        groups.partition { isLarge(it.label) }

    fun regionFor(label: String): StatsMuscleRegion? = when (label) {
        "胸肌", "胸部" -> StatsMuscleRegion.CHEST
        "背阔肌", "上背", "背部", "斜方肌", "脊柱" -> StatsMuscleRegion.BACK
        "三角肌", "肩部" -> StatsMuscleRegion.SHOULDERS
        "肱二头肌", "肱三头肌", "前臂肌", "前臂", "上臂" -> StatsMuscleRegion.ARMS
        "腹肌", "核心", "腰部" -> StatsMuscleRegion.ABS
        "臀肌" -> StatsMuscleRegion.GLUTES
        "股四头肌", "腘绳肌", "大腿" -> StatsMuscleRegion.THIGHS
        "小腿肌", "小腿" -> StatsMuscleRegion.CALVES
        else -> null
    }
}

enum class StatsMuscleRegion {
    CHEST,
    BACK,
    SHOULDERS,
    ARMS,
    ABS,
    GLUTES,
    THIGHS,
    CALVES,
}
