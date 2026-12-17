package com.example.gymlog.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.domain.usecase.SaveUserProfileUseCase
import com.example.gymlog.domain.usecase.UserProfileFormErrors
import com.example.gymlog.domain.usecase.UserProfileValidator
import java.math.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class UserProfileEditUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val name: String = "",
    val age: String = "",
    val heightText: String = "",
    val weightText: String = "",
    val errors: UserProfileFormErrors = UserProfileFormErrors(),
    val errorMessage: String? = null,
    val savedSuccess: Boolean = false,
)

class UserProfileEditViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GymLogRepositories.userProfile(application)
    private val saveUseCase = SaveUserProfileUseCase(repository)
    private val _state = MutableStateFlow(UserProfileEditUiState())
    val uiState: StateFlow<UserProfileEditUiState> = _state.asStateFlow()

    /** 每次进入编辑页从本地重新读取，放弃上次未保存的草稿。 */
    fun load() {
        _state.value = _state.value.copy(
            isLoading = true,
            errorMessage = null,
            savedSuccess = false,
            errors = UserProfileFormErrors(),
        )
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.getProfile() }
                .onSuccess { profile ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        name = profile?.name.orEmpty(),
                        age = profile?.age?.toString().orEmpty(),
                        heightText = profile?.heightCm?.let(::formatInputNumber).orEmpty(),
                        weightText = profile?.weightKg?.let(::formatInputNumber).orEmpty(),
                        errors = UserProfileFormErrors(),
                        errorMessage = null,
                    )
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "读取用户信息失败",
                    )
                }
        }
    }

    fun updateName(value: String) {
        _state.value = _state.value.copy(
            name = value.take(60),
            errors = _state.value.errors.copy(name = null),
            errorMessage = null,
        )
    }

    fun updateAge(value: String) {
        _state.value = _state.value.copy(
            age = value.filter { it.isDigit() }.take(3),
            errors = _state.value.errors.copy(age = null),
            errorMessage = null,
        )
    }

    fun updateHeight(value: String) {
        _state.value = _state.value.copy(
            heightText = sanitizeDecimal(value),
            errors = _state.value.errors.copy(height = null),
            errorMessage = null,
        )
    }

    fun updateWeight(value: String) {
        _state.value = _state.value.copy(
            weightText = sanitizeDecimal(value),
            errors = _state.value.errors.copy(weight = null),
            errorMessage = null,
        )
    }

    fun save() {
        val current = _state.value
        if (current.isSaving) return
        val validation = UserProfileValidator.validate(
            name = current.name,
            ageText = current.age,
            heightText = current.heightText,
            weightText = current.weightText,
        )
        if (!validation.isValid || validation.profile == null) {
            _state.value = current.copy(errors = validation.errors, errorMessage = null)
            return
        }
        val profile = validation.profile
        _state.value = current.copy(
            isSaving = true,
            errors = UserProfileFormErrors(),
            errorMessage = null,
        )
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { saveUseCase(profile) }
                .onSuccess {
                    _state.value = _state.value.copy(isSaving = false, savedSuccess = true)
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "保存用户信息失败",
                    )
                }
        }
    }

    fun consumeSavedSuccess() {
        _state.value = _state.value.copy(savedSuccess = false)
    }

    private fun sanitizeDecimal(value: String): String {
        val cleaned = value.filter { it.isDigit() || it == '.' || it == ',' }
            .replace(',', '.')
            .take(8)
        val firstDot = cleaned.indexOf('.')
        if (firstDot < 0) return cleaned
        return cleaned.take(firstDot + 1) +
            cleaned.substring(firstDot + 1).filter { it != '.' }
    }
}

private fun formatInputNumber(value: Double): String =
    BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
