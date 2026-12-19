package com.example.gymlog.domain.model

enum class MealType {
    BREAKFAST,
    LUNCH,
    DINNER,
    SNACK,
    ;

    companion object {
        /** 按当前小时推断默认餐次（4–9 早餐、10–14 午餐、15–20 晚餐、其余加餐），用于主页“搜食物”快捷入口。 */
        fun defaultForHour(hour: Int): MealType {
            val normalized = ((hour % 24) + 24) % 24
            return when (normalized) {
                in 4..9 -> BREAKFAST
                in 10..14 -> LUNCH
                in 15..20 -> DINNER
                else -> SNACK
            }
        }
    }
}
