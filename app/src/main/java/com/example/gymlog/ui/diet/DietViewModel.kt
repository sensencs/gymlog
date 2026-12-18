package com.example.gymlog.ui.diet

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.domain.model.DietMealSection
import com.example.gymlog.domain.model.DietRecord
import com.example.gymlog.domain.model.MealType
import com.example.gymlog.domain.usecase.EstimateFoodNutritionUseCase
import com.example.gymlog.domain.usecase.ObserveDietDayUseCase
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** 添加/编辑食物表单状态全部在 ViewModel UiState 中，Composable 只读写字段和发事件。 */
data class DietFoodFormState(
    val mealType: MealType,
    val editingId: Long? = null,
    val foodName: String = "",
    val amount: String = "",
    val caloriesText: String = "",
    val proteinText: String = "",
    val fatText: String = "",
    val carbsText: String = "",
    val note: String = "",
    /** 自动估算命中的本地食物名；null 表示尚未估算或未命中。 */
    val matchedFoodName: String? = null,
    val caloriesAuto: Boolean = true,
    val proteinAuto: Boolean = true,
    val fatAuto: Boolean = true,
    val carbsAuto: Boolean = true,
)

data class DietUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val meals: List<DietMealSection> = emptyList(),
    val totalCalories: Int = 0,
    val totalProteinGrams: Double = 0.0,
    val totalFatGrams: Double = 0.0,
    val totalCarbsGrams: Double = 0.0,
    val isLoading: Boolean = true,
    val error: String? = null,
    val formError: String? = null,
    val foodForm: DietFoodFormState? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class DietViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GymLogRepositories.diet(application)
    private val observeDayUseCase = ObserveDietDayUseCase(repository)
    private val estimateNutrition = EstimateFoodNutritionUseCase(
        GymLogRepositories.foodNutrition(application),
    )
    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val formError = MutableStateFlow<String?>(null)
    private val persistenceError = MutableStateFlow<String?>(null)
    private val foodForm = MutableStateFlow<DietFoodFormState?>(null)

    private val daySummary = selectedDate.flatMapLatest { date ->
        observeDayUseCase(date.toEpochDay())
    }

    val uiState: StateFlow<DietUiState> = combine(
        selectedDate,
        daySummary,
        formError,
        persistenceError,
        foodForm,
    ) { date, summary, currentFormError, currentError, currentForm ->
        DietUiState(
            selectedDate = date,
            meals = summary.meals,
            totalCalories = summary.totalCalories,
            totalProteinGrams = summary.totalProteinGrams,
            totalFatGrams = summary.totalFatGrams,
            totalCarbsGrams = summary.totalCarbsGrams,
            isLoading = false,
            error = currentError,
            formError = currentFormError,
            foodForm = currentForm,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DietUiState(),
    )

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        formError.value = null
        foodForm.value = null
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

    fun openFoodForm(mealType: MealType, existing: DietRecord? = null) {
        formError.value = null
        persistenceError.value = null
        foodForm.value = if (existing == null) {
            DietFoodFormState(mealType = mealType)
        } else {
            DietFoodFormState(
                mealType = existing.mealType,
                editingId = existing.id,
                foodName = existing.foodName,
                amount = existing.amount,
                caloriesText = existing.calories?.toString().orEmpty(),
                proteinText = existing.proteinGrams?.let(::formatInputNumber).orEmpty(),
                fatText = existing.fatGrams?.let(::formatInputNumber).orEmpty(),
                carbsText = existing.carbsGrams?.let(::formatInputNumber).orEmpty(),
                note = existing.note.orEmpty(),
                caloriesAuto = false,
                proteinAuto = false,
                fatAuto = false,
                carbsAuto = false,
            )
        }
    }

    fun dismissFoodForm() {
        foodForm.value = null
        formError.value = null
    }

    fun updateFoodName(value: String) {
        updateForm { it.copy(foodName = value) }
        clearFormError()
        autoEstimate()
    }

    fun updateAmount(value: String) {
        updateForm { it.copy(amount = value) }
        clearFormError()
        autoEstimate()
    }

    fun updateCalories(value: String) {
        updateForm {
            it.copy(
                caloriesText = value.filter { ch -> ch.isDigit() }.take(6),
                caloriesAuto = false,
            )
        }
        clearFormError()
    }

    fun updateProtein(value: String) {
        val cleaned = cleanDecimalInput(value)
        updateForm { it.copy(proteinText = cleaned, proteinAuto = false) }
        clearFormError()
    }

    fun updateFat(value: String) {
        updateForm { it.copy(fatText = cleanDecimalInput(value), fatAuto = false) }
        clearFormError()
    }

    fun updateCarbs(value: String) {
        updateForm { it.copy(carbsText = cleanDecimalInput(value), carbsAuto = false) }
        clearFormError()
    }

    fun updateNote(value: String) {
        updateForm { it.copy(note = value) }
        clearFormError()
    }

    private fun updateForm(transform: (DietFoodFormState) -> DietFoodFormState) {
        foodForm.value = foodForm.value?.let(transform)
    }

    private fun autoEstimate() {
        val form = foodForm.value ?: return
        if (form.foodName.isBlank()) return
        val estimate = estimateNutrition(form.foodName, form.amount)
        foodForm.value = if (estimate == null) {
            form.copy(
                matchedFoodName = null,
                caloriesText = if (form.caloriesAuto) "" else form.caloriesText,
                proteinText = if (form.proteinAuto) "" else form.proteinText,
                fatText = if (form.fatAuto) "" else form.fatText,
                carbsText = if (form.carbsAuto) "" else form.carbsText,
            )
        } else {
            form.copy(
                matchedFoodName = estimate.matchedFoodName,
                caloriesText = estimate.caloriesKcal.toString(),
                proteinText = formatInputNumber(estimate.proteinGrams),
                fatText = formatInputNumber(estimate.fatGrams),
                carbsText = formatInputNumber(estimate.carbsGrams),
                caloriesAuto = true,
                proteinAuto = true,
                fatAuto = true,
                carbsAuto = true,
            )
        }
    }

    /** 保存表单（新增或编辑）；失败时 formError 更新并保留表单。 */
    fun saveFood(): Boolean {
        val form = foodForm.value ?: return false
        val name = form.foodName.trim()
        if (name.isEmpty()) {
            formError.value = "请输入食物名称"
            return false
        }
        val calories = if (form.caloriesText.isBlank()) {
            null
        } else {
            val parsed = form.caloriesText.trim().toIntOrNull()
            if (parsed == null || parsed < 0) {
                formError.value = "卡路里请输入非负整数"
                return false
            }
            parsed
        }
        val protein = parseOptionalMacro(form.proteinText, "蛋白质")
        if (protein != null && protein.isNaN()) return false
        val fat = parseOptionalMacro(form.fatText, "脂肪")
        if (fat != null && fat.isNaN()) return false
        val carbs = parseOptionalMacro(form.carbsText, "碳水")
        if (carbs != null && carbs.isNaN()) return false
        formError.value = null
        persistenceError.value = null
        val record = DietRecord(
            id = form.editingId ?: 0L,
            date = selectedDate.value.toEpochDay(),
            mealType = form.mealType,
            foodName = name,
            amount = form.amount.trim(),
            calories = calories,
            note = form.note.trim().takeIf { it.isNotEmpty() },
            proteinGrams = protein,
            fatGrams = fat,
            carbsGrams = carbs,
        )
        foodForm.value = null
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                if (record.id > 0L) repository.update(record) else repository.insert(record)
            }.onFailure { error ->
                persistenceError.value = error.message ?: "保存饮食记录失败"
            }
        }
        return true
    }

    private fun parseOptionalMacro(text: String, label: String): Double? {
        if (text.isBlank()) return null
        val parsed = text.trim().replace(',', '.').toDoubleOrNull()
        if (parsed == null || !parsed.isFinite() || parsed < 0.0) {
            formError.value = "${label}请输入非负数"
            return Double.NaN
        }
        return parsed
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

private fun formatInputNumber(value: Double): String =
    BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()

private fun cleanDecimalInput(value: String): String =
    value.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.').take(7)
