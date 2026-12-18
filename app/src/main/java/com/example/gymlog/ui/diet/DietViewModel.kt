package com.example.gymlog.ui.diet

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.data.GymLogSettings
import com.example.gymlog.domain.model.DietMealSection
import com.example.gymlog.domain.model.DietRecord
import com.example.gymlog.domain.model.FoodNutritionEntry
import com.example.gymlog.domain.model.FoodPortionUnit
import com.example.gymlog.domain.model.MealType
import com.example.gymlog.domain.model.WaterAdjustment
import com.example.gymlog.domain.usecase.CalculateFoodPortionUseCase
import com.example.gymlog.domain.usecase.AddWaterUseCase
import com.example.gymlog.domain.usecase.ObserveDietDayUseCase
import com.example.gymlog.domain.usecase.SearchFoodCompositionUseCase
import com.example.gymlog.domain.usecase.SetWaterTotalUseCase
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * 添加/编辑食物表单状态全部在 ViewModel UiState 中。
 * 本地库搜索、每 100g 营养值换算、份量单位转换均在 ViewModel/UseCase 完成，Composable 只渲染和回传事件。
 */
data class DietFoodFormState(
    val mealType: MealType,
    val editingId: Long? = null,
    val foodName: String = "",
    /** 从本地食物库选中的食物（每 100g 数据）；null 表示尚未选中，未自动生成的营养值不作为结果。 */
    val selectedFood: FoodNutritionEntry? = null,
    val searchCandidates: List<FoodNutritionEntry> = emptyList(),
    val isSearching: Boolean = false,
    val searchPerformed: Boolean = false,
    /** 手动输入模式：未选中候选时允许填写份量说明与营养值；旧记录编辑默认进入此模式。 */
    val isManualEntry: Boolean = false,
    val portionAmountText: String = "100",
    val portionUnit: FoodPortionUnit = FoodPortionUnit.GRAMS,
    /** 手动模式/旧记录保留的原始份量说明，例如 “100g”“1碗”。 */
    val amount: String = "",
    val caloriesText: String = "",
    val proteinText: String = "",
    val fatText: String = "",
    val carbsText: String = "",
    val note: String = "",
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
    val water: WaterUiState = WaterUiState(),
)

/** 饮水卡片状态：当天累计、目标、手动输入与目标修改弹窗全部来自 ViewModel。 */
data class WaterUiState(
    val date: LocalDate = LocalDate.now(),
    val totalMl: Int = 0,
    val goalMl: Int = GymLogSettings.DEFAULT_WATER_GOAL_ML,
    val manualInput: String = "",
    val manualError: String? = null,
    val goalDialogVisible: Boolean = false,
    val goalInput: String = "",
    val goalError: String? = null,
    val sliderMaxMl: Int = 3000,
    val isEditingTotal: Boolean = false,
    val totalInput: String = "",
    val totalError: String? = null,
)

private data class WaterFormState(
    val manualInput: String = "",
    val manualError: String? = null,
    val goalDialogVisible: Boolean = false,
    val goalInput: String = "",
    val goalError: String? = null,
    val isEditingTotal: Boolean = false,
    val totalInput: String = "",
    val totalError: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class DietViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GymLogRepositories.diet(application)
    private val observeDayUseCase = ObserveDietDayUseCase(repository)
    private val waterRepository = GymLogRepositories.water(application)
    private val recordWaterUseCase = AddWaterUseCase(waterRepository)
    private val setWaterTotalUseCase = SetWaterTotalUseCase(waterRepository)
    private val searchFoodComposition = SearchFoodCompositionUseCase(
        GymLogRepositories.foodNutrition(application),
    )
    private val calculateFoodPortion = CalculateFoodPortionUseCase()
    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val formError = MutableStateFlow<String?>(null)
    private val persistenceError = MutableStateFlow<String?>(null)
    private val foodForm = MutableStateFlow<DietFoodFormState?>(null)
    private val waterGoal = MutableStateFlow(GymLogSettings.waterGoalMl(application))
    private val waterForm = MutableStateFlow(WaterFormState())
    private var foodSearchJob: Job? = null
    private val waterWriteMutex = Mutex()

    private val daySummary = selectedDate.flatMapLatest { date ->
        observeDayUseCase(date.toEpochDay())
    }
    private val waterTotalState: StateFlow<Int> = selectedDate
        .flatMapLatest { date -> waterRepository.observeDayTotal(date.toEpochDay()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val dietBaseFlow: Flow<DietUiState> = combine(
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
    }

    private val waterUiFlow: Flow<WaterUiState> = combine(
        selectedDate,
        waterTotalState,
        waterGoal,
        waterForm,
    ) { date, totalMl, goalMl, form ->
        val sliderMax = WaterAdjustment.sliderMaxMl(totalMl, goalMl)
        WaterUiState(
            date = date,
            totalMl = totalMl,
            goalMl = goalMl,
            manualInput = form.manualInput,
            manualError = form.manualError,
            goalDialogVisible = form.goalDialogVisible,
            goalInput = form.goalInput,
            goalError = form.goalError,
            sliderMaxMl = sliderMax,
            isEditingTotal = form.isEditingTotal,
            totalInput = form.totalInput,
            totalError = form.totalError,
        )
    }

    val uiState: StateFlow<DietUiState> = combine(dietBaseFlow, waterUiFlow) { base, water ->
        base.copy(water = water)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DietUiState(),
    )

    fun selectDate(date: LocalDate) {
        cancelFoodSearch()
        selectedDate.value = date
        formError.value = null
        foodForm.value = null
        waterForm.value = WaterFormState()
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
        cancelFoodSearch()
        formError.value = null
        persistenceError.value = null
        foodForm.value = if (existing == null) {
            DietFoodFormState(mealType = mealType)
        } else {
            // 旧记录不迁移、不改写数据库：原样保留名称/份量/营养值，手动修正后仍可保存。
            DietFoodFormState(
                mealType = existing.mealType,
                editingId = existing.id,
                foodName = existing.foodName,
                selectedFood = null,
                isManualEntry = true,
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
        cancelFoodSearch()
        foodForm.value = null
        formError.value = null
    }

    fun updateFoodName(value: String) {
        val form = foodForm.value ?: return
        val name = value.take(MAX_FOOD_NAME_LENGTH)
        val selectionCleared = form.selectedFood != null && name != form.selectedFood.name
        val updated = if (selectionCleared) {
            // 改回手动搜索其他食物时，丢弃上一食物自动生成/修正的营养值，避免张冠李戴。
            form.copy(
                foodName = name,
                selectedFood = null,
                searchCandidates = emptyList(),
                isSearching = false,
                searchPerformed = false,
                caloriesText = "",
                proteinText = "",
                fatText = "",
                carbsText = "",
                caloriesAuto = true,
                proteinAuto = true,
                fatAuto = true,
                carbsAuto = true,
            )
        } else {
            form.copy(
                foodName = name,
                searchCandidates = if (form.selectedFood == null) emptyList() else form.searchCandidates,
                isSearching = false,
                searchPerformed = false,
            )
        }
        foodForm.value = updated
        clearFormError()
        if (updated.selectedFood == null) scheduleFoodSearch(name.trim())
    }

    /** 输入停顿期间防抖：取消旧搜索，结果只在仍对应同一查询时回写 UiState。 */
    private fun scheduleFoodSearch(query: String) {
        cancelFoodSearch()
        val current = foodForm.value ?: return
        if (query.isEmpty()) {
            foodForm.value = current.copy(
                searchCandidates = emptyList(),
                isSearching = false,
                searchPerformed = false,
            )
            return
        }
        foodForm.value = current.copy(
            searchCandidates = emptyList(),
            isSearching = true,
            searchPerformed = false,
        )
        foodSearchJob = viewModelScope.launch {
            val results = try {
                searchFoodComposition(query)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                emptyList()
            }
            val latest = foodForm.value ?: return@launch
            if (latest.selectedFood != null || latest.foodName.trim() != query) return@launch
            foodForm.value = latest.copy(
                searchCandidates = results,
                isSearching = false,
                searchPerformed = true,
                isManualEntry = latest.isManualEntry || results.isEmpty(),
            )
        }
    }

    private fun cancelFoodSearch() {
        foodSearchJob?.cancel()
        foodSearchJob = null
    }

    /** 点击候选：只带入每 100g 数据并给默认 100g，随后等待用户填份量自动计算。 */
    fun selectFoodCandidate(food: FoodNutritionEntry) {
        cancelFoodSearch()
        updateForm { form ->
            calculateNutrition(
                form.copy(
                    selectedFood = food,
                    foodName = food.name,
                    searchCandidates = emptyList(),
                    isSearching = false,
                    searchPerformed = false,
                    isManualEntry = false,
                    portionAmountText = "100",
                    portionUnit = FoodPortionUnit.GRAMS,
                    amount = "",
                    caloriesText = "",
                    proteinText = "",
                    fatText = "",
                    carbsText = "",
                    caloriesAuto = true,
                    proteinAuto = true,
                    fatAuto = true,
                    carbsAuto = true,
                ),
            )
        }
        clearFormError()
    }

    /** 未找到/不合适时进入手动模式；不自动填 0。 */
    fun startManualEntry() {
        cancelFoodSearch()
        updateForm { form ->
            form.copy(
                selectedFood = null,
                isManualEntry = true,
                searchCandidates = emptyList(),
                isSearching = false,
                searchPerformed = false,
                caloriesAuto = false,
                proteinAuto = false,
                fatAuto = false,
                carbsAuto = false,
            )
        }
        clearFormError()
    }

    fun updatePortionAmount(value: String) {
        val cleaned = cleanDecimalInput(value).take(MAX_PORTION_TEXT_LENGTH)
        updateForm { form -> calculateNutrition(form.copy(portionAmountText = cleaned)) }
        clearFormError()
    }

    /** 切换克/份时保持实际克数不变（1 份 = 100g）；无法解析时给出对应默认值。 */
    fun updatePortionUnit(unit: FoodPortionUnit) {
        val form = foodForm.value ?: return
        if (form.portionUnit == unit) return
        val value = parsePositiveAmount(form.portionAmountText)
        val newText = if (value == null) {
            if (unit == FoodPortionUnit.GRAMS) "100" else "1"
        } else {
            formatInputNumber(value * form.portionUnit.gramsPerUnit / unit.gramsPerUnit)
        }
        updateForm { current ->
            calculateNutrition(
                current.copy(portionUnit = unit, portionAmountText = newText),
            )
        }
        clearFormError()
    }

    /** 恢复自动计算：仅作用于当前选中的本地食物。 */
    fun resetAutoNutrition() {
        updateForm { form ->
            calculateNutrition(
                form.copy(
                    caloriesAuto = true,
                    proteinAuto = true,
                    fatAuto = true,
                    carbsAuto = true,
                ),
            )
        }
    }

    /** 手动模式/旧记录可编辑原始份量说明；选中本地食物时使用结构化克/份份量。 */
    fun updateAmount(value: String) {
        updateForm { it.copy(amount = value.take(MAX_AMOUNT_TEXT_LENGTH)) }
        clearFormError()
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
        updateForm { it.copy(proteinText = cleanDecimalInput(value), proteinAuto = false) }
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

    fun addWater(amountMl: Int) {
        if (amountMl !in AddWaterUseCase.MIN_WATER_AMOUNT_ML..AddWaterUseCase.MAX_WATER_AMOUNT_ML) return
        adjustWater(amountMl)
    }

    private fun adjustWater(amountMl: Int) {
        val date = selectedDate.value.toEpochDay()
        launchWaterWrite {
            recordWaterUseCase(date, amountMl)
        }
    }

    private fun applyWaterTotal(totalMl: Int) {
        val date = selectedDate.value.toEpochDay()
        launchWaterWrite {
            setWaterTotalUseCase(date, totalMl)
        }
    }

    /** 所有饮水写入串行化，避免快速拖动滑块时多个 IO 写入乱序导致最终总量回退。 */
    private fun launchWaterWrite(block: suspend () -> Unit) {
        viewModelScope.launch {
            waterWriteMutex.withLock {
                try {
                    withContext(Dispatchers.IO) { block() }
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (error: Exception) {
                    persistenceError.value = error.message ?: "保存饮水记录失败"
                }
            }
        }
    }

    fun updateWaterManualInput(value: String) {
        val negative = value.trimStart().startsWith("-")
        val digits = value.filter { it.isDigit() }.take(5)
        val cleaned = if (negative) "-$digits" else digits
        waterForm.value = waterForm.value.copy(manualInput = cleaned, manualError = null)
    }

    fun submitWaterManualInput() {
        val amount = waterForm.value.manualInput.toIntOrNull()
        if (amount == null || amount == 0 || abs(amount) > AddWaterUseCase.MAX_WATER_AMOUNT_ML) {
            waterForm.value = waterForm.value.copy(manualError = "请输入 -5000–5000 ml 之间的非零增减量")
            return
        }
        adjustWater(amount)
        waterForm.value = waterForm.value.copy(manualInput = "", manualError = null)
    }

    /** 滑块每格 50ml，取整与范围钳制规则在 WaterAdjustment 中统一维护。 */
    fun updateWaterSlider(rawValue: Float) {
        applyWaterTotal(WaterAdjustment.snapSliderValue(rawValue))
    }

    fun openWaterTotalEditor() {
        waterForm.value = waterForm.value.copy(
            isEditingTotal = true,
            totalInput = waterTotalState.value.toString(),
            totalError = null,
        )
    }

    fun updateWaterTotalInput(value: String) {
        val cleaned = value.filter { it.isDigit() }.take(5)
        waterForm.value = waterForm.value.copy(totalInput = cleaned, totalError = null)
    }

    fun saveWaterTotalEditor() {
        val total = waterForm.value.totalInput.toIntOrNull()
        if (total == null || total !in WaterAdjustment.MIN_DAY_TOTAL_ML..WaterAdjustment.MAX_DAY_TOTAL_ML) {
            waterForm.value = waterForm.value.copy(totalError = "请输入 0–50000 ml 的饮水量")
            return
        }
        waterForm.value = waterForm.value.copy(isEditingTotal = false, totalError = null)
        applyWaterTotal(total)
    }

    fun dismissWaterTotalEditor() {
        waterForm.value = waterForm.value.copy(isEditingTotal = false, totalError = null)
    }

    fun openWaterGoalEditor() {
        waterForm.value = waterForm.value.copy(
            goalDialogVisible = true,
            goalInput = waterGoal.value.toString(),
            goalError = null,
        )
    }

    fun updateWaterGoalInput(value: String) {
        val cleaned = value.filter { it.isDigit() }.take(5)
        waterForm.value = waterForm.value.copy(goalInput = cleaned, goalError = null)
    }

    fun saveWaterGoal() {
        val value = waterForm.value.goalInput.toIntOrNull()
        if (value == null || value !in GymLogSettings.MIN_WATER_GOAL_ML..GymLogSettings.MAX_WATER_GOAL_ML) {
            waterForm.value = waterForm.value.copy(goalError = "每日目标请输入 500–10000 ml")
            return
        }
        GymLogSettings.setWaterGoalMl(getApplication(), value)
        waterGoal.value = value
        waterForm.value = waterForm.value.copy(goalDialogVisible = false, goalError = null)
    }

    fun dismissWaterGoalEditor() {
        waterForm.value = waterForm.value.copy(goalDialogVisible = false, goalError = null)
    }

    private fun updateForm(transform: (DietFoodFormState) -> DietFoodFormState) {
        foodForm.value = foodForm.value?.let(transform)
    }

    /**
     * 仅重算仍处于自动模式的字段；用户手动修正过的字段保留。
     * 份量无效或为 0 时自动字段留空，绝不生成 0 值假数据。
     */
    private fun calculateNutrition(form: DietFoodFormState): DietFoodFormState {
        val food = form.selectedFood ?: return form
        val amount = parsePositiveAmount(form.portionAmountText)
        val portion = amount?.let { calculateFoodPortion(food, it, form.portionUnit) }
        return form.copy(
            caloriesText = if (form.caloriesAuto) portion?.caloriesKcal?.toString().orEmpty() else form.caloriesText,
            proteinText = if (form.proteinAuto) {
                portion?.proteinGrams?.let(::formatInputNumber).orEmpty()
            } else {
                form.proteinText
            },
            fatText = if (form.fatAuto) {
                portion?.fatGrams?.let(::formatInputNumber).orEmpty()
            } else {
                form.fatText
            },
            carbsText = if (form.carbsAuto) {
                portion?.carbsGrams?.let(::formatInputNumber).orEmpty()
            } else {
                form.carbsText
            },
        )
    }

    /** 保存表单（新增或编辑）；失败时 formError 更新并保留表单。 */
    fun saveFood(): Boolean {
        val form = foodForm.value ?: return false
        val name = form.foodName.trim()
        if (name.isEmpty()) {
            formError.value = "请输入食物名称"
            return false
        }
        val selectedFood = form.selectedFood
        if (selectedFood == null && !form.isManualEntry) {
            formError.value = "请选择本地食物候选，或点击手动输入营养值"
            return false
        }
        val portionAmount = if (selectedFood != null) {
            val parsed = parsePositiveAmount(form.portionAmountText)
            if (parsed == null || calculateFoodPortion(selectedFood, parsed, form.portionUnit) == null) {
                formError.value = "请输入大于 0 的份量（克或份）"
                return false
            }
            parsed
        } else {
            null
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
        val savedAmount = if (selectedFood != null && portionAmount != null) {
            val amountText = formatInputNumber(portionAmount)
            when (form.portionUnit) {
                FoodPortionUnit.GRAMS -> "${amountText}g"
                FoodPortionUnit.SERVINGS -> "${amountText}份（100g/份）"
            }
        } else {
            form.amount.trim()
        }
        val record = DietRecord(
            id = form.editingId ?: 0L,
            date = selectedDate.value.toEpochDay(),
            mealType = form.mealType,
            foodName = name,
            amount = savedAmount,
            calories = calories,
            note = form.note.trim().takeIf { it.isNotEmpty() },
            proteinGrams = protein,
            fatGrams = fat,
            carbsGrams = carbs,
        )
        cancelFoodSearch()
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

    private companion object {
        const val MAX_FOOD_NAME_LENGTH = 80
        const val MAX_PORTION_TEXT_LENGTH = 10
        const val MAX_AMOUNT_TEXT_LENGTH = 40
    }
}

private fun parsePositiveAmount(text: String): Double? =
    text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }

private fun formatInputNumber(value: Double): String =
    BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()

private fun cleanDecimalInput(value: String): String =
    value.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.').take(10)
