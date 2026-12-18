package com.example.gymlog.domain.model

/**
 * 月度挑战模板唯一数据源；模板字段与成就共用 AchievementRuleType/AchievementMetric，
 * 后续统计聚合按月份范围对同一指标集求值，UI 不写按模板的判断分支。
 */
object MonthlyChallengeCatalog {
    val TEMPLATES: List<MonthlyChallengeTemplate> = listOf(
        MonthlyChallengeTemplate(
            templateId = "monthly_12_workouts",
            title = "月度训练 12 次",
            description = "本月完成 12 次训练",
            ruleType = AchievementRuleType.FIXED_THRESHOLD,
            targetValue = 12.0,
            unit = "次",
            emoji = "🏋️",
            rewardText = "坚持训练，猫猫为你骄傲",
            metric = AchievementMetric.TOTAL_WORKOUTS,
        ),
        MonthlyChallengeTemplate(
            templateId = "monthly_50t_volume",
            title = "本月累计吨位 50 吨",
            description = "本月累计正式组容量达到 50 吨",
            ruleType = AchievementRuleType.FIXED_THRESHOLD,
            targetValue = 50.0,
            unit = "吨",
            emoji = "🚛",
            rewardText = "每一组，都在积累",
            metric = AchievementMetric.WORKING_SET_VOLUME_TONS,
        ),
        MonthlyChallengeTemplate(
            templateId = "monthly_15_water_goal_days",
            title = "饮水达标 15 天",
            description = "本月有 15 天达到每日饮水目标",
            ruleType = AchievementRuleType.FIXED_THRESHOLD,
            targetValue = 15.0,
            unit = "天",
            emoji = "💧",
            rewardText = "水润每一天",
            metric = AchievementMetric.WATER_GOAL_DAYS,
        ),
        MonthlyChallengeTemplate(
            templateId = "monthly_20_diet_days",
            title = "饮食记录 20 天",
            description = "本月有 20 天记录了饮食",
            ruleType = AchievementRuleType.FIXED_THRESHOLD,
            targetValue = 20.0,
            unit = "天",
            emoji = "🥗",
            rewardText = "看见饮食，掌控节奏",
            metric = AchievementMetric.TOTAL_DIET_LOGGED_DAYS,
        ),
        MonthlyChallengeTemplate(
            templateId = "monthly_3_warmup_drop_workouts",
            title = "硬核训练 3 次",
            description = "本月完成 3 次包含热身组和递减组的训练",
            ruleType = AchievementRuleType.FIXED_THRESHOLD,
            targetValue = 3.0,
            unit = "次",
            emoji = "🔥",
            rewardText = "强度与细节，都在线",
            metric = AchievementMetric.WARMUP_AND_DROP_WORKOUT_COUNT,
        ),
    )

    val byTemplateId: Map<String, MonthlyChallengeTemplate> = TEMPLATES.associateBy { it.templateId }
}
