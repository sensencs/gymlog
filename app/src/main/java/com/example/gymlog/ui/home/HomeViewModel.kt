package com.example.gymlog.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.shownName
import com.example.gymlog.domain.model.DietDashboard
import com.example.gymlog.domain.model.DietGoals
import com.example.gymlog.domain.model.HomeTile
import com.example.gymlog.domain.model.normalizeHomeTileOrder
import com.example.gymlog.domain.usecase.DietDashboardCalculator
import com.example.gymlog.domain.usecase.DietGoalDraft
import com.example.gymlog.domain.usecase.DietGoalValidation
import com.example.gymlog.domain.usecase.DietGoalValidator
import com.example.gymlog.domain.usecase.ObserveTodayWorkoutSummaryUseCase
import kotlinx.coroutines.flow.MutableStateFlow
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
    val dietGoals: DietGoals = DietGoals(),
    val dietDashboard: DietDashboard = DietDashboardCalculator.calculate(emptyList(), 0, DietGoals()),
    val dietGoalEditor: DietGoalEditorState? = null,
) {
    val hasRecords: Boolean get() = totalSets > 0
}

enum class DietGoalField { PROTEIN, CARBS, FAT, WATER }

data class DietGoalEditorState(
    val proteinText: String = "",
    val carbsText: String = "",
    val fatText: String = "",
    val waterText: String = "",
    val error: String? = null,
)

private data class DietHomeState(
    val goals: DietGoals = DietGoals(),
    val dashboard: DietDashboard = DietDashboardCalculator.calculate(emptyList(), 0, DietGoals()),
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val workoutRepository = GymLogRepositories.workout(application)
    private val daySettingRepository = GymLogRepositories.exerciseDaySettings(application)
    private val exerciseRepository = GymLogRepositories.exercise(application)
    private val sessionRepository = GymLogRepositories.workoutSessions(application)
    private val dayTitleRepository = GymLogRepositories.dayTitle(application)
    private val homeTileOrderRepository = GymLogRepositories.homeTileOrder(application)
    private val dietRepository = GymLogRepositories.diet(application)
    private val waterRepository = GymLogRepositories.water(application)
    private val dietGoalRepository = GymLogRepositories.dietGoals(application)
    private val dietGoalEditor = MutableStateFlow<DietGoalEditorState?>(null)

    /** 保存后等 Room 回写期间的乐观顺序；仅用于保持界面不回弹，不参与“有哪些磁贴”的判断。 */
    private val pendingTileOrder = MutableStateFlow<List<HomeTile>?>(null)
    private val effectiveTileOrder: Flow<List<HomeTile>> = combine(
        homeTileOrderRepository.order,
        pendingTileOrder,
    ) { persisted, pending ->
        normalizeHomeTileOrder(pending ?: persisted)
    }

    init {
        viewModelScope.launch {
            homeTileOrderRepository.order.collect { persisted ->
                if (pendingTileOrder.value == persisted) pendingTileOrder.value = null
            }
        }
    }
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

    /** 今日饮食仪表盘：当日饮食记录 + 当日饮水 + 饮食目标 → 四环进度（纯计算在 Calculator）。 */
    private val dietHomeFlow: Flow<DietHomeState> = combine(
        dietRepository.observeByDate(todayEpochDay),
        waterRepository.observeDayTotal(todayEpochDay),
        dietGoalRepository.observeGoals(),
    ) { records, waterMl, goals ->
        DietHomeState(
            goals = goals,
            dashboard = DietDashboardCalculator.calculate(records, waterMl, goals),
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        workoutUiState,
        effectiveTileOrder,
        dietHomeFlow,
        dietGoalEditor,
    ) { state, order, dietHome, goalEditor ->
        state.copy(
            tileOrder = order,
            dietGoals = dietHome.goals,
            dietDashboard = dietHome.dashboard,
            dietGoalEditor = goalEditor,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    /**
     * 排序模式点保存时调用：先乐观更新界面顺序，再交给 Repository 持久化；
     * 写入失败回退到持久化顺序，绝不增删磁贴。
     */
    fun reorderHomeTiles(ordered: List<HomeTile>) {
        val normalized = normalizeHomeTileOrder(ordered)
        if (normalized == uiState.value.tileOrder) return
        pendingTileOrder.value = normalized
        viewModelScope.launch {
            runCatching { homeTileOrderRepository.reorder(normalized) }
                .onFailure {
                    if (pendingTileOrder.value == normalized) pendingTileOrder.value = null
                }
        }
    }

    fun openDietGoalEditor() {
        val goals = uiState.value.dietGoals
        dietGoalEditor.value = DietGoalEditorState(
            proteinText = goals.proteinG?.toString().orEmpty(),
            carbsText = goals.carbsG?.toString().orEmpty(),
            fatText = goals.fatG?.toString().orEmpty(),
            waterText = goals.waterMl.toString(),
        )
    }

    fun updateDietGoalInput(field: DietGoalField, value: String) {
        val current = dietGoalEditor.value ?: return
        val cleaned = value.filter { it.isDigit() }.take(5)
        dietGoalEditor.value = when (field) {
            DietGoalField.PROTEIN -> current.copy(proteinText = cleaned, error = null)
            DietGoalField.CARBS -> current.copy(carbsText = cleaned, error = null)
            DietGoalField.FAT -> current.copy(fatText = cleaned, error = null)
            DietGoalField.WATER -> current.copy(waterText = cleaned, error = null)
        }
    }

    fun saveDietGoals() {
        val editor = dietGoalEditor.value ?: return
        val result = DietGoalValidator.validate(
            DietGoalDraft(
                proteinText = editor.proteinText,
                carbsText = editor.carbsText,
                fatText = editor.fatText,
                waterText = editor.waterText,
            ),
        )
        when (result) {
            is DietGoalValidation.Invalid -> {
                dietGoalEditor.value = editor.copy(error = result.message)
            }
            is DietGoalValidation.Valid -> {
                dietGoalEditor.value = null
                viewModelScope.launch {
                    dietGoalRepository.saveGoals(result.goals)
                }
            }
        }
    }

    fun dismissDietGoalEditor() {
        dietGoalEditor.value = null
    }
}
