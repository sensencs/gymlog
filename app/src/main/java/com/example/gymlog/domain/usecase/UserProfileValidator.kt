package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.UserProfile

data class UserProfileFormErrors(
    val name: String? = null,
    val age: String? = null,
    val height: String? = null,
    val weight: String? = null,
) {
    val hasErrors: Boolean
        get() = name != null || age != null || height != null || weight != null
}

data class UserProfileValidationResult(
    val profile: UserProfile? = null,
    val errors: UserProfileFormErrors = UserProfileFormErrors(),
) {
    val isValid: Boolean get() = !errors.hasErrors
}

/** 用户信息基本校验：空字段允许保存为 null，非法数值给出字段级错误。 */
object UserProfileValidator {
    private const val MAX_NAME_LENGTH = 30

    fun validate(
        name: String,
        ageText: String,
        heightText: String,
        weightText: String,
    ): UserProfileValidationResult {
        val trimmedName = name.trim()
        var nameError: String? = null
        if (trimmedName.length > MAX_NAME_LENGTH) {
            nameError = "名字不能超过 $MAX_NAME_LENGTH 个字"
        }

        val age = ageText.trim().let { text ->
            if (text.isEmpty()) null else text.toIntOrNull()?.takeIf { it in 1..120 }
        }
        val ageError = if (ageText.isBlank() || age != null) null else "年龄请输入 1–120 的整数"

        val height = parseDecimal(heightText)
        val heightError = if (
            heightText.isBlank() || (height != null && height in 30.0..300.0)
        ) {
            null
        } else {
            "身高请输入 30–300 cm 的数字"
        }
        val heightValue = height?.takeIf { it in 30.0..300.0 }

        val weight = parseDecimal(weightText)
        val weightError = if (
            weightText.isBlank() || (weight != null && weight in 2.0..500.0)
        ) {
            null
        } else {
            "体重请输入 2–500 kg 的数字"
        }
        val weightValue = weight?.takeIf { it in 2.0..500.0 }

        val errors = UserProfileFormErrors(
            name = nameError,
            age = ageError,
            height = heightError,
            weight = weightError,
        )
        if (errors.hasErrors) return UserProfileValidationResult(errors = errors)
        return UserProfileValidationResult(
            profile = UserProfile(
                name = trimmedName.takeIf { it.isNotEmpty() },
                age = age,
                heightCm = heightValue,
                weightKg = weightValue,
            ),
        )
    }

    private fun parseDecimal(raw: String): Double? =
        raw.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}
