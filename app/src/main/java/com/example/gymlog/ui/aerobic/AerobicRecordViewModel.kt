package com.example.gymlog.ui.aerobic

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.domain.model.AerobicRecord
import com.example.gymlog.domain.usecase.AerobicRecordDraft
import com.example.gymlog.domain.usecase.AerobicRecordValidationError
import com.example.gymlog.domain.usecase.AerobicRecordValidator
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AerobicRecordUiState(
    val records: List<AerobicRecord> = emptyList(),
    val selectedDate: LocalDate = LocalDate.now(),
    val dialogVisible: Boolean = false,
    val editingId: Long? = null,
    val formDate: LocalDate = LocalDate.now(),
    val typeInput: String = DEFAULT_AEROBIC_TYPE,
    val durationInput: String = "",
    val caloriesInput: String = "",
    val distanceInput: String = "",
    val noteInput: String = "",
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val pendingDelete: AerobicRecord? = null,
) {
    val recordsForFormDate: List<AerobicRecord>
        get() = records.filter { it.date == formDate }.sortedByDescending { it.id }

    val isEditing: Boolean get() = editingId != null
}

const val DEFAULT_AEROBIC_TYPE = "跑步"

/**
 * 有氧记录新增/编辑/删除 ViewModel。
 * 数据流由 Repository 提供；UI 只读取 UiState 并发送事件。
 */
class AerobicRecordViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GymLogRepositories.aerobic(application)
    private val _state = MutableStateFlow(AerobicRecordUiState())

    val uiState: StateFlow<AerobicRecordUiState> = combine(
        repository.observeAll(),
        _state,
    ) { records, state ->
        state.copy(records = records)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = _state.value,
    )

    fun openForDate(date: LocalDate) {
        _state.update {
            it.copy(
                selectedDate = date,
                dialogVisible = true,
                editingId = null,
                formDate = date,
                typeInput = DEFAULT_AEROBIC_TYPE,
                durationInput = "",
                caloriesInput = "",
                distanceInput = "",
                noteInput = "",
                isSaving = false,
                errorMessage = null,
                pendingDelete = null,
            )
        }
    }

    fun dismissDialog() {
        _state.update {
            it.copy(
                dialogVisible = false,
                pendingDelete = null,
                errorMessage = null,
                isSaving = false,
            )
        }
    }

    fun editRecord(record: AerobicRecord) {
        _state.update {
            it.copy(
                editingId = record.id,
                formDate = record.date,
                typeInput = record.type,
                durationInput = record.durationMinutes.toString(),
                caloriesInput = record.calories?.toString().orEmpty(),
                distanceInput = record.distanceKm?.let(::formatDistanceInput).orEmpty(),
                noteInput = record.note.orEmpty(),
                errorMessage = null,
                pendingDelete = null,
            )
        }
    }

    fun cancelEdit() {
        _state.update {
            it.copy(
                editingId = null,
                formDate = it.selectedDate,
                typeInput = DEFAULT_AEROBIC_TYPE,
                durationInput = "",
                caloriesInput = "",
                distanceInput = "",
                noteInput = "",
                errorMessage = null,
            )
        }
    }

    fun updateDate(date: LocalDate) = _state.update {
        it.copy(formDate = date, errorMessage = null)
    }

    fun updateType(value: String) = _state.update {
        it.copy(typeInput = value, errorMessage = null)
    }

    fun updateDuration(value: String) = _state.update {
        it.copy(durationInput = value, errorMessage = null)
    }

    fun updateCalories(value: String) = _state.update {
        it.copy(caloriesInput = value, errorMessage = null)
    }

    fun updateDistance(value: String) = _state.update {
        it.copy(distanceInput = value, errorMessage = null)
    }

    fun updateNote(value: String) = _state.update {
        it.copy(noteInput = value, errorMessage = null)
    }

    fun save() {
        val state = _state.value
        if (state.isSaving) return
        val type = state.typeInput.trim()
        val duration = state.durationInput.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        val calories = state.caloriesInput.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        val distance = state.distanceInput.trim().takeIf { it.isNotEmpty() }
            ?.replace(',', '.')
            ?.toDoubleOrNull()
        val parseError = when {
            state.caloriesInput.isNotBlank() && calories == null -> "卡路里请输入整数"
            state.distanceInput.isNotBlank() && distance == null -> "距离请输入数字"
            else -> null
        }
        val validation = parseError ?: AerobicRecordValidator.validate(
            AerobicRecordDraft(
                date = state.formDate,
                type = type,
                durationMinutes = duration,
                calories = calories,
                distanceKm = distance,
                note = state.noteInput.trim().takeIf { it.isNotEmpty() },
            ),
        )?.let(::validationMessage)
        if (validation != null) {
            _state.update { it.copy(errorMessage = validation) }
            return
        }
        val record = AerobicRecord(
            id = state.editingId ?: 0L,
            date = state.formDate,
            type = type,
            durationMinutes = requireNotNull(duration),
            calories = calories,
            distanceKm = distance,
            note = state.noteInput.trim().takeIf { it.isNotEmpty() },
        )
        _state.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching {
                repository.upsert(record)
            }.onSuccess {
                _state.update {
                    it.copy(
                        editingId = null,
                        typeInput = DEFAULT_AEROBIC_TYPE,
                        durationInput = "",
                        caloriesInput = "",
                        distanceInput = "",
                        noteInput = "",
                        isSaving = false,
                        errorMessage = null,
                    )
                }
            }.onFailure { failure ->
                _state.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = failure.message ?: "保存有氧记录失败",
                    )
                }
            }
        }
    }

    fun requestDelete(record: AerobicRecord) {
        _state.update { it.copy(pendingDelete = record) }
    }

    fun cancelDelete() {
        _state.update { it.copy(pendingDelete = null) }
    }

    fun confirmDelete() {
        val pending = _state.value.pendingDelete ?: return
        _state.update { it.copy(pendingDelete = null, isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching {
                repository.delete(pending.id)
            }.onSuccess {
                _state.update { state ->
                    if (state.editingId == pending.id) {
                        state.copy(
                            editingId = null,
                            formDate = state.selectedDate,
                            typeInput = DEFAULT_AEROBIC_TYPE,
                            durationInput = "",
                            caloriesInput = "",
                            distanceInput = "",
                            noteInput = "",
                            isSaving = false,
                        )
                    } else {
                        state.copy(isSaving = false)
                    }
                }
            }.onFailure { failure ->
                _state.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = failure.message ?: "删除有氧记录失败",
                    )
                }
            }
        }
    }

    private fun validationMessage(error: AerobicRecordValidationError): String = when (error) {
        AerobicRecordValidationError.TYPE_REQUIRED -> "请填写有氧类型"
        AerobicRecordValidationError.DURATION_REQUIRED -> "请输入整数时长（分钟）"
        AerobicRecordValidationError.DURATION_RANGE -> "时长需在 1–1440 分钟之间"
        AerobicRecordValidationError.CALORIES_RANGE -> "卡路里需为 0–100000 的整数"
        AerobicRecordValidationError.DISTANCE_RANGE -> "距离需为 0–2000 km 的数字"
    }
}

private fun formatDistanceInput(value: Double): String =
    if (!value.isFinite()) "" else if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        value.toString().trimEnd('0').trimEnd('.')
    }
