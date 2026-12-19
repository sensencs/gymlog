package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.DietGoals
import com.example.gymlog.domain.model.DietGoalRules
import com.example.gymlog.domain.model.WaterAdjustment

/** 饮食目标编辑草稿：全部为输入框原文；宏量留空表示不设目标。 */
data class DietGoalDraft(
    val proteinText: String = "",
    val carbsText: String = "",
    val fatText: String = "",
    val waterText: String = "",
)

sealed interface DietGoalValidation {
    data class Valid(val goals: DietGoals) : DietGoalValidation
    data class Invalid(val message: String) : DietGoalValidation
}

/**
 * 饮食目标输入校验（纯函数）：
 * - 蛋白质/碳水/脂肪：留空 = 未设置；否则必须为 1–1000 的整数克；
 * - 饮水：必须为 500–10000 的整数 ml（与饮食页饮水目标范围一致）。
 */
object DietGoalValidator {
    fun validate(draft: DietGoalDraft): DietGoalValidation {
        val protein = when (val parsed = parseMacro(draft.proteinText, "蛋白质")) {
            is MacroParse.Error -> return DietGoalValidation.Invalid(parsed.message)
            is MacroParse.Ok -> parsed.value
        }
        val carbs = when (val parsed = parseMacro(draft.carbsText, "碳水")) {
            is MacroParse.Error -> return DietGoalValidation.Invalid(parsed.message)
            is MacroParse.Ok -> parsed.value
        }
        val fat = when (val parsed = parseMacro(draft.fatText, "脂肪")) {
            is MacroParse.Error -> return DietGoalValidation.Invalid(parsed.message)
            is MacroParse.Ok -> parsed.value
        }
        val water = draft.waterText.trim().toIntOrNull()
        if (water == null || water !in WaterAdjustment.MIN_GOAL_ML..WaterAdjustment.MAX_GOAL_ML) {
            return DietGoalValidation.Invalid(
                "每日饮水目标请输入 ${WaterAdjustment.MIN_GOAL_ML}–${WaterAdjustment.MAX_GOAL_ML} ml 的整数",
            )
        }
        return DietGoalValidation.Valid(
            DietGoals(
                proteinG = protein,
                carbsG = carbs,
                fatG = fat,
                waterMl = water,
            ),
        )
    }

    private fun parseMacro(text: String, label: String): MacroParse {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return MacroParse.Ok(null)
        val value = trimmed.toIntOrNull()
        if (value == null || value !in DietGoalRules.MIN_MACRO_GOAL_G..DietGoalRules.MAX_MACRO_GOAL_G) {
            return MacroParse.Error(
                "${label}目标请输入 ${DietGoalRules.MIN_MACRO_GOAL_G}–${DietGoalRules.MAX_MACRO_GOAL_G} g 的整数，留空表示不设目标",
            )
        }
        return MacroParse.Ok(value)
    }

    private sealed interface MacroParse {
        data class Ok(val value: Int?) : MacroParse
        data class Error(val message: String) : MacroParse
    }
}
