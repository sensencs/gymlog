package com.example.gymlog.domain.usecase

import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.WorkoutSessionEntity
import com.example.gymlog.data.local.WorkoutSetEntity
import java.time.LocalDate
import java.time.ZoneId

internal fun achievementSet(
    date: LocalDate,
    name: String,
    weightKg: Double,
    reps: Int,
    setType: SetType = SetType.DEFAULT,
    exerciseId: Long = 1L,
): WorkoutSetEntity = WorkoutSetEntity(
    date = date.toEpochDay(),
    exerciseId = exerciseId,
    exerciseName = name,
    setType = setType,
    weightKg = weightKg,
    reps = reps,
    done = true,
)

internal fun achievementSession(
    date: LocalDate,
    hour: Int,
    minute: Int,
    zoneId: ZoneId,
): WorkoutSessionEntity {
    val startedAt = date.atTime(hour, minute).atZone(zoneId).toInstant().toEpochMilli()
    return WorkoutSessionEntity(date = date.toEpochDay(), startedAt = startedAt, lastActivityAt = startedAt)
}
