package com.example.gymlog.domain.usecase

import java.time.LocalDate

data class AerobicRecordDraft(
    val date: LocalDate,
    val type: String,
    val durationMinutes: Int?,
    val calories: Int?,
    val distanceKm: Double?,
    val note: String?,
)

enum class AerobicRecordValidationError {
    TYPE_REQUIRED,
    DURATION_REQUIRED,
    DURATION_RANGE,
    CALORIES_RANGE,
    DISTANCE_RANGE,
}

object AerobicRecordValidator {
    const val MAX_DURATION_MINUTES = 1440
    const val MAX_CALORIES = 100_000
    const val MAX_DISTANCE_KM = 2_000.0

    fun validate(draft: AerobicRecordDraft): AerobicRecordValidationError? = when {
        draft.type.isBlank() -> AerobicRecordValidationError.TYPE_REQUIRED
        draft.durationMinutes == null -> AerobicRecordValidationError.DURATION_REQUIRED
        draft.durationMinutes !in 1..MAX_DURATION_MINUTES ->
            AerobicRecordValidationError.DURATION_RANGE
        draft.calories != null && draft.calories !in 0..MAX_CALORIES ->
            AerobicRecordValidationError.CALORIES_RANGE
        draft.distanceKm != null &&
            (!draft.distanceKm.isFinite() || draft.distanceKm !in 0.0..MAX_DISTANCE_KM) ->
            AerobicRecordValidationError.DISTANCE_RANGE
        else -> null
    }
}
