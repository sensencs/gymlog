package com.example.gymlog.domain.usecase

enum class AerobicTypeValidationError {
    NAME_REQUIRED,
    NAME_TOO_LONG,
    NAME_DUPLICATE,
}

object AerobicTypeValidator {
    const val MAX_NAME_LENGTH = 24

    fun validate(name: String, otherNames: List<String>): AerobicTypeValidationError? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> AerobicTypeValidationError.NAME_REQUIRED
            trimmed.length > MAX_NAME_LENGTH -> AerobicTypeValidationError.NAME_TOO_LONG
            otherNames.any { it.trim().equals(trimmed, ignoreCase = true) } ->
                AerobicTypeValidationError.NAME_DUPLICATE
            else -> null
        }
    }
}
