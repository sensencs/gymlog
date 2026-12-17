package com.example.gymlog.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.domain.model.UserProfile
import java.math.BigDecimal
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class UserProfileSummaryUiState(
    val summary: String? = null,
    val isLoading: Boolean = true,
)

class UserProfileSummaryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GymLogRepositories.userProfile(application)

    val uiState: StateFlow<UserProfileSummaryUiState> = repository.observeProfile()
        .map { profile ->
            UserProfileSummaryUiState(
                summary = profile?.takeIf { !it.isEmpty }?.let(::buildSummary),
                isLoading = false,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserProfileSummaryUiState(),
        )
}

private fun buildSummary(profile: UserProfile): String = buildList {
    profile.name?.takeIf { it.isNotBlank() }?.let(::add)
    profile.age?.let { add("${it}岁") }
    profile.heightCm?.let { add("${formatNumber(it)} cm") }
    profile.weightKg?.let { add("${formatNumber(it)} kg") }
}.joinToString(" · ")

private fun formatNumber(value: Double): String =
    BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
