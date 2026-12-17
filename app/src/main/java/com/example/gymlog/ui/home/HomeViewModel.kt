package com.example.gymlog.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.WorkoutRepository
import com.example.gymlog.data.local.GymLogDatabase
import com.example.gymlog.data.local.SetType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class HomeExerciseSummary(
    val exerciseId: Long,
    val exerciseName: String,
    val setCount: Int,
    val doneCount: Int,
)

data class HomeUiState(
    val todayEpochDay: Long = LocalDate.now().toEpochDay(),
    val exercises: List<HomeExerciseSummary> = emptyList(),
    val totalSets: Int = 0,
    val doneSets: Int = 0,
    val formalVolume: Double = 0.0,
) {
    val hasRecords: Boolean get() = totalSets > 0
}

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val database = GymLogDatabase.getInstance(application)
    private val workoutRepository = WorkoutRepository(database)
    private val daySettingDao = database.exerciseDaySettingDao()

    val uiState: StateFlow<HomeUiState> = combine(
        workoutRepository.records,
        daySettingDao.observeAll(),
    ) { records, settings ->
        val today = LocalDate.now().toEpochDay()
        val todaySets = records.filter { it.date == today }
        val metaByExercise = settings.filter { it.date == today }.associateBy { it.exerciseId }
        val exercises = todaySets
            .groupBy { it.exerciseId }
            .map { (exerciseId, sets) ->
                HomeExerciseSummary(
                    exerciseId = exerciseId,
                    exerciseName = sets.first().exerciseName,
                    setCount = sets.size,
                    doneCount = sets.count { it.done },
                )
            }
            .sortedWith(
                compareBy<HomeExerciseSummary> { metaByExercise[it.exerciseId]?.orderIndex ?: Int.MAX_VALUE }
                    .thenBy { it.exerciseId },
            )
        HomeUiState(
            todayEpochDay = today,
            exercises = exercises,
            totalSets = todaySets.size,
            doneSets = todaySets.count { it.done },
            formalVolume = todaySets
                .filter { it.setType == SetType.DEFAULT }
                .sumOf { it.weightKg * it.reps },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )
}
