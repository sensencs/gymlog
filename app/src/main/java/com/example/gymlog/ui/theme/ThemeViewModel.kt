package com.example.gymlog.ui.theme

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.domain.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ThemeUiState(
    val mode: ThemeMode = ThemeMode.SYSTEM,
)

class ThemeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GymLogRepositories.theme(application)
    private val _uiState = MutableStateFlow(ThemeUiState(mode = repository.getThemeMode()))
    val uiState: StateFlow<ThemeUiState> = _uiState.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        if (_uiState.value.mode == mode) return
        repository.setThemeMode(mode)
        _uiState.value = ThemeUiState(mode = mode)
    }
}
