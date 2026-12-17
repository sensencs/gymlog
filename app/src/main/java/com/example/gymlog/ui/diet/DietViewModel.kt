package com.example.gymlog.ui.diet

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.domain.model.DietMealSection
import com.example.gymlog.domain.model.DietRecord
import com.example.gymlog.domain.model.MealType
import com.example.gymlog.domain.usecase.ObserveDietDayUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class DietUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val meals: List<DietMealSection> = emptyList(),
    val totalCalories: Int = 0,
    val isLoading: Boolean = true,
    val error: String? = null,
    val formError: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class DietViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GymLogRepositories.diet(application)
    private val observeDayUseCase = ObserveDietDayUseCase(repository)
    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val formError = MutableStateFlow<String?>(null)
    private val persistenceError = MutableStateFlow<String?>(null)

    private val daySummary = selectedDate.flatMapLatest { date ->
        observeDayUseCase(date.toEpochDay())
    }

    val uiState: StateFlow<DietUiState> = combine(
        selectedDate,
        daySummary,
        formError,
        persistenceError,
    ) { date, summary, currentFormError, currentError ->
        DietUiState(
            selectedDate = date,
            meals = summary.meals,
            totalCalories = summary.totalCalories,
            isLoading = false,
            error = currentError,
            formError = currentFormError,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DietUiState(),
    )

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        formError.value = null
    }

    fun previousDay() {
        selectDate(selectedDate.value.minusDays(1))
    }

    fun nextDay() {
        selectDate(selectedDate.value.plusDays(1))
    }

    fun goToday() {
        selectDate(LocalDate.now())
    }

    fun clearFormError() {
        formError.value = null
    }

    fun clearError() {
        persistenceError.value = null
    }

    /**
     * 校验并写入一条食物记录。返回 false 表示表单校验失败（formError 已更新），
     * 由调用方决定保持表单打开。
     */
    fun addFood(
        mealType: MealType,
        foodName: String,
        amount: String,
        caloriesText: String,
        note: String,
    ): Boolean {
        val name = foodName.trim()
        if (name.isEmpty()) {
            formError.value = "请输入食物名称"
            return false
        }
        val calories = if (caloriesText.isBlank()) {
            null
        } else {
            val parsed = caloriesText.trim().toIntOrNull()
            if (parsed == null || parsed < 0) {
                formError.value = "卡路里请输入非负整数"
                return false
            }
            parsed
        }
        formError.value = null
        persistenceError.value = null
        val date = selectedDate.value.toEpochDay()
        val record = DietRecord(
            date = date,
            mealType = mealType,
            foodName = name,
            amount = amount.trim(),
            calories = calories,
            note = note.trim().takeIf { it.isNotEmpty() },
        )
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.insert(record) }
                .onFailure { error ->
                    persistenceError.value = error.message ?: "保存饮食记录失败"
                }
        }
        return true
    }

    fun deleteFood(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.delete(id) }
                .onFailure { error ->
                    persistenceError.value = error.message ?: "删除饮食记录失败"
                }
        }
    }
}
