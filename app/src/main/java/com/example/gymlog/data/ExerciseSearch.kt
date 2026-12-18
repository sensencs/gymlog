package com.example.gymlog.data

import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.domain.model.resolvedMuscleGroup

private val whitespace = Regex("\\s+")

fun tokenizeExerciseQuery(query: String): List<String> =
    query.trim().lowercase().split(whitespace).filter { it.isNotEmpty() }

fun ExerciseEntity.matchesExerciseTokens(tokens: List<String>): Boolean {
    if (tokens.isEmpty()) return true
    val searchable = buildString {
        append(name)
        append(' ')
        append(bodyPart.orEmpty())
        append(' ')
        append(ExerciseLabels.bodyPart(bodyPart))
        append(' ')
        append(target.orEmpty())
        append(' ')
        append(ExerciseLabels.target(target))
        append(' ')
        append(equipment.orEmpty())
        append(' ')
        append(ExerciseLabels.equipment(equipment))
        append(' ')
        append(displayName.orEmpty())
        append(' ')
        append(searchAliases)
        append(' ')
        append(resolvedMuscleGroup().displayName)
    }.lowercase()
    return tokens.all { token -> token in searchable }
}
