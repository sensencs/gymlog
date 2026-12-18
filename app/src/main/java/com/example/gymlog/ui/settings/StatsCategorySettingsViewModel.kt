package com.example.gymlog.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.domain.model.StatsCategorySetting
import com.example.gymlog.domain.model.StatsTrainingMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StatsCategorySettingsUiState(
    val categories: List<StatsCategorySetting> = StatsTrainingMode.entries.mapIndexed { index, mode ->
        StatsCategorySetting(mode = mode, sortOrder = index, isVisible = true)
    },
    val errorMessage: String? = null,
)

class StatsCategorySettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GymLogRepositories.statsCategories(application)
    private val errorFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<StatsCategorySettingsUiState> = combine(
        repository.observeAll(),
        errorFlow,
    ) { settings, error ->
        StatsCategorySettingsUiState(categories = settings, errorMessage = error)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatsCategorySettingsUiState(),
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.ensureDefaults() }
        }
    }

    fun setVisible(mode: StatsTrainingMode, visible: Boolean) {
        errorFlow.value = null
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.setVisible(mode, visible)
            }.onFailure { failure ->
                errorFlow.value = failure.message ?: "更新统计分类显示失败"
            }
        }
    }
}
