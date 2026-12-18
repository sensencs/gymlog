package com.example.gymlog.ui.exercises

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.data.local.ExerciseEntity
import com.example.gymlog.domain.model.ExerciseCategoryFilter
import com.example.gymlog.domain.usecase.ExerciseCatalogQueryUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ExercisePickerUiState(
    val exercises: List<ExerciseEntity> = emptyList(),
    val totalCount: Int = 0,
    val query: String = "",
    val selectedCategory: ExerciseCategoryFilter = ExerciseCategoryFilter.ALL,
    val categoryCounts: Map<ExerciseCategoryFilter, Int> = emptyMap(),
    val isLoading: Boolean = true,
)

/**
 * 添加/替换动作选择器专用 ViewModel：与动作库使用同一 ExerciseRepository Flow、
 * 同一中文/英文搜索规则和同一筛选 UseCase，不在 Composable 内做分类判断。
 */
class ExercisePickerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GymLogRepositories.exercise(application)
    private val queryUseCase = ExerciseCatalogQueryUseCase()
    private val query = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow(ExerciseCategoryFilter.ALL)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.seedIfNeeded() }
        }
    }

    val uiState: StateFlow<ExercisePickerUiState> = combine(
        repository.exercises,
        query,
        selectedCategory,
    ) { exercises, currentQuery, category ->
        ExercisePickerUiState(
            exercises = queryUseCase.filter(exercises, category, currentQuery),
            totalCount = exercises.size,
            query = currentQuery,
            selectedCategory = category,
            categoryCounts = queryUseCase.countByCategory(exercises),
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExercisePickerUiState(),
    )

    fun updateQuery(value: String) {
        query.value = value
    }

    fun selectCategory(category: ExerciseCategoryFilter) {
        selectedCategory.value = category
    }
}
