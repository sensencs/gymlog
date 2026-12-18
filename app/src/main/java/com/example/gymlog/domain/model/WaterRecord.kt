package com.example.gymlog.domain.model

/** 饮水记录领域模型；date 使用 LocalDate.toEpochDay()，timestamp 为可选毫秒时间戳。 */
data class WaterRecord(
    val id: Long = 0L,
    val date: Long,
    val amountMl: Int,
    val timestamp: Long? = null,
)

/** 统计区间饮水汇总：总量与有饮水记录的天数（日均按有记录天数计算）。 */
data class WaterRangeSummary(
    val totalMl: Int = 0,
    val recordedDays: Int = 0,
) {
    /** 日均按有饮水记录的天数计算；无记录时为 0，不按整个区间日历天数稀释。 */
    val dailyAverageMl: Double
        get() = if (recordedDays > 0) totalMl.toDouble() / recordedDays else 0.0
}

/** DAO 查询结果：某天实际有饮水记录时的总量（没有记录的日期不会出现在查询结果中）。 */
data class WaterDailyTotal(
    val date: Long,
    val amountMl: Int,
)

/** 图表趋势点：范围内每天一个点，无记录天 amountMl 为 null，用于曲线断开而不画成 0。 */
data class WaterDailyPoint(
    val date: Long,
    val amountMl: Int?,
)
