package com.example.gymlog.ui.ai

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.domain.usecase.AiConfigValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AiConfigUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val baseUrl: String = "",
    val apiKey: String = "",
    val model: String = "",
    val isConfigured: Boolean = false,
    val baseUrlError: String? = null,
    val modelError: String? = null,
    val savedMessage: String? = null,
)

class AiConfigViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GymLogRepositories.aiConfig(application)
    private val _state = MutableStateFlow(AiConfigUiState())
    val uiState: StateFlow<AiConfigUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.getConfig() }
                .onSuccess { config ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        baseUrl = config.baseUrl,
                        apiKey = config.apiKey,
                        model = config.model,
                        isConfigured = config.baseUrl.isNotBlank() && config.model.isNotBlank(),
                    )
                }
                .onFailure {
                    _state.value = _state.value.copy(isLoading = false)
                }
        }
    }

    fun updateBaseUrl(value: String) {
        _state.value = _state.value.copy(baseUrl = value, baseUrlError = null, savedMessage = null)
    }

    fun updateApiKey(value: String) {
        _state.value = _state.value.copy(apiKey = value, savedMessage = null)
    }

    fun updateModel(value: String) {
        _state.value = _state.value.copy(model = value, modelError = null, savedMessage = null)
    }

    fun save() {
        val current = _state.value
        if (current.isSaving) return
        val validation = AiConfigValidator.validate(current.baseUrl, current.apiKey, current.model)
        if (!validation.isValid || validation.config == null) {
            _state.value = current.copy(
                baseUrlError = validation.errors.baseUrl,
                modelError = validation.errors.model,
                savedMessage = null,
            )
            return
        }
        val config = validation.config
        _state.value = current.copy(
            isSaving = true,
            baseUrlError = null,
            modelError = null,
            savedMessage = null,
        )
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.saveConfig(config) }
                .onSuccess {
                    _state.value = _state.value.copy(
                        isSaving = false,
                        baseUrl = config.baseUrl,
                        apiKey = config.apiKey,
                        model = config.model,
                        isConfigured = true,
                        savedMessage = "AI 配置已保存到本机",
                    )
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        isSaving = false,
                        savedMessage = "保存失败：${error.message ?: "请重试"}",
                    )
                }
        }
    }
}
