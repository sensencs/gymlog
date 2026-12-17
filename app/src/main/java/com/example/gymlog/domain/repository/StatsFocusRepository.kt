package com.example.gymlog.domain.repository

import kotlinx.coroutines.flow.Flow

interface StatsFocusRepository {
    fun observeFocusExerciseIds(): Flow<List<Long>>

    suspend fun addFocusExercise(exerciseId: Long)

    suspend fun removeFocusExercise(exerciseId: Long)

    suspend fun replaceFocusExercises(exerciseIds: List<Long>)
}
