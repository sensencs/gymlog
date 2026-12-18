package com.example.gymlog.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.shownName
import com.example.gymlog.domain.model.HomeTile
import com.example.gymlog.domain.usecase.ObserveTodayWorkoutSummaryUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HomeExerciseSummary(
    val exerciseId: Long,
    val exerciseName: String,
    val setCount: Int,
    val doneCount: Int,
    val displayName: String = exerciseName,
)

data class HomeUiState(
    val todayEpochDay: Long = LocalDate.now().toEpochDay(),
    val exercises: List<HomeExerciseSummary> = emptyList(),
    val totalSets: Int = 0,
    val doneSets: Int = 0,
    val formalVolume: Double = 0.0,
    val progressPercent: Int = 0,
    val totalDurationMillis: Long = 0L,
    val todayTitle: String? = null,
    val tileOrder: List<HomeTile> = HomeTile.DEFAULT_ORDER,
) {
    val hasRecords: Boolean get() = totalSets > 0
}

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val workoutRepository = GymLogRepositories.workout(application)
    private val daySettingRepository = GymLogRepositories.exerciseDaySettings(application)
    private val exerciseRepository = GymLogRepositories.exercise(application)
    private val sessionRepository = GymLogRepositories.workoutSessions(application)
    private val dayTitleRepository = GymLogRepositories.dayTitle(application)
    private val homeTileOrderRepository = GymLogRepositories.homeTileOrder(application)
    private val summaryUseCase = ObserveTodayWorkoutSummaryUseCase(
        workoutRepository = workoutRepository,
        workoutSessionRepository = sessionRepository,
    )
    private val todayEpochDay = LocalDate.now().toEpochDay()

    private val workoutUiState: Flow<HomeUiState> = combine(
        workoutRepository.records,
        daySettingRepository.all,
        exerciseRepository.exercises,
        summaryUseCase(todayEpochDay),
        dayTitleRepository.all,
    ) { records, settings, library, summary, titles ->
        val today = todayEpochDay
        val todaySets = records.filter { it.date == today }
        val metaByExercise = settings.filter { it.date == today }.associateBy { it.exerciseId }
        val libraryById = library.associateBy { it.id }
        val exercises = todaySets
            .groupBy { it.exerciseId }
            .map { (exerciseId, sets) ->
                HomeExerciseSummary(
                    exerciseId = exerciseId,
                    exerciseName = sets.first().exerciseName,
                    setCount = sets.size,
                    doneCount = sets.count { it.done },
                    displayName = libraryById[exerciseId]?.shownName ?: sets.first().exerciseName,
                )
            }
            .sortedWith(
                compareBy<HomeExerciseSummary> { metaByExercise[it.exerciseId]?.orderIndex ?: Int.MAX_VALUE }
                    .thenBy { it.exerciseId },
            )
        val todayTitle = titles.firstOrNull { it.date == today }?.title?.takeIf { it.isNotBlank() }
            ?: exercises.joinToString(" · ") { it.displayName }.takeIf { it.isNotEmpty() }
        HomeUiState(
            todayEpochDay = today,
            exercises = exercises,
            totalSets = summary.totalSets,
            doneSets = summary.doneSets,
            formalVolume = todaySets
                .filter { it.setType == SetType.DEFAULT }
                .sumOf { it.weightKg * it.reps },
            progressPercent = summary.progressPercent,
            totalDurationMillis = summary.totalDurationMillis,
            todayTitle = todayTitle,
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        workoutUiState,
        homeTileOrderRepository.order,
    ) { state, order ->
        state.copy(tileOrder = order)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    /** 拖拽松手后调用：排序规则/持久化统一由 Repository 处理，UI 不保存顺序。 */
    fun moveHomeTile(from: HomeTile, target: HomeTile) {
        if (from == target) return
        viewModelScope.launch {
            homeTileOrderRepository.move(from, target)
        }
    }
}
