package com.example.gymlog.ui.weight

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.domain.model.WeightCurvePoint
import com.example.gymlog.domain.model.WeightRecord
import com.example.gymlog.domain.usecase.DeleteWeightRecordUseCase
import com.example.gymlog.domain.usecase.ObserveLatestWeightUseCase
import com.example.gymlog.domain.usecase.ObserveWeightCurveUseCase
import com.example.gymlog.domain.usecase.SaveWeightRecordUseCase
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WeightFormState(
    val editingId: Long? = null,
    val dateText: String,
    val weightText: String = "",
    val note: String = "",
)

data class WeightUiState(
    val records: List<WeightRecord> = emptyList(),
    val latest: WeightRecord? = null,
    val curvePoints: List<WeightCurvePoint> = emptyList(),
    val isLoading: Boolean = true,
    val form: WeightFormState? = null,
    val formError: String? = null,
    val error: String? = null,
)

private data class WeightFormUi(
    val form: WeightFormState?,
    val formError: String?,
    val error: String?,
)

class WeightViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GymLogRepositories.weight(application)
    private val observeCurve = ObserveWeightCurveUseCase(repository)
    private val observeLatest = ObserveLatestWeightUseCase(repository)
    private val saveWeight = SaveWeightRecordUseCase(repository)
    private val deleteWeight = DeleteWeightRecordUseCase(repository)
    private val today = LocalDate.now()

    private val formFlow = MutableStateFlow<WeightFormState?>(null)
    private val formErrorFlow = MutableStateFlow<String?>(null)
    private val errorFlow = MutableStateFlow<String?>(null)
    private val formUiFlow = combine(formFlow, formErrorFlow, errorFlow) { form, formError, error ->
        WeightFormUi(form = form, formError = formError, error = error)
    }

    val uiState: StateFlow<WeightUiState> = combine(
        repository.observeAll(),
        observeLatest(),
        observeCurve(today.minusDays(29), today),
        formUiFlow,
    ) { records, latest, curve, formUi ->
        WeightUiState(
            records = records.sortedWith(
                compareByDescending<WeightRecord> { it.date }.thenByDescending { it.id },
            ),
            latest = latest,
            curvePoints = curve,
            isLoading = false,
            form = formUi.form,
            formError = formUi.formError,
            error = formUi.error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WeightUiState(),
    )

    fun openAddForm(date: LocalDate = LocalDate.now()) {
        formErrorFlow.value = null
        errorFlow.value = null
        formFlow.value = WeightFormState(dateText = date.toString())
    }

    fun openEditForm(record: WeightRecord) {
        formErrorFlow.value = null
        errorFlow.value = null
        formFlow.value = WeightFormState(
            editingId = record.id,
            dateText = record.date.toString(),
            weightText = formatWeightInput(record.weightKg),
            note = record.note.orEmpty(),
        )
    }

    fun dismissForm() {
        formFlow.value = null
        formErrorFlow.value = null
    }

    fun updateDate(value: String) {
        formFlow.value = formFlow.value?.copy(dateText = value)
        formErrorFlow.value = null
    }

    fun updateWeight(value: String) {
        val cleaned = value.filter { it.isDigit() || it == '.' || it == ',' }
            .replace(',', '.')
            .take(7)
        formFlow.value = formFlow.value?.copy(weightText = cleaned)
        formErrorFlow.value = null
    }

    fun updateNote(value: String) {
        formFlow.value = formFlow.value?.copy(note = value)
        formErrorFlow.value = null
    }

    fun clearError() {
        errorFlow.value = null
    }

    fun saveForm(): Boolean {
        val form = formFlow.value ?: return false
        val date = runCatching { LocalDate.parse(form.dateText.trim()) }.getOrNull()
        if (date == null) {
            formErrorFlow.value = "日期格式应为 yyyy-MM-dd"
            return false
        }
        val weight = form.weightText.trim().replace(',', '.').toDoubleOrNull()
        if (weight == null || !weight.isFinite() || weight < 1.0 || weight > 500.0) {
            formErrorFlow.value = "体重请输入 1-500 kg 的有效数值"
            return false
        }
        formErrorFlow.value = null
        errorFlow.value = null
        val record = WeightRecord(
            id = form.editingId ?: 0L,
            date = date,
            weightKg = weight,
            note = form.note.trim().takeIf { it.isNotEmpty() },
        )
        formFlow.value = null
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { saveWeight(record) }.onFailure { failure ->
                errorFlow.value = failure.message ?: "保存体重记录失败"
            }
        }
        return true
    }

    fun deleteRecord(id: Long) {
        errorFlow.value = null
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { deleteWeight(id) }.onFailure { failure ->
                errorFlow.value = failure.message ?: "删除体重记录失败"
            }
        }
    }
}

internal fun formatWeightInput(value: Double): String =
    BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
