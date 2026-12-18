package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.WeightRecord
import com.example.gymlog.domain.repository.WeightRepository

/** 新增或更新体重记录，统一做数值校验和备注清理。 */
class SaveWeightRecordUseCase(private val repository: WeightRepository) {
    suspend operator fun invoke(record: WeightRecord): Long {
        require(record.weightKg.isFinite() && record.weightKg in 1.0..500.0) {
            "体重请输入 1-500 kg 之间的有效数值"
        }
        val normalized = record.copy(note = record.note?.trim()?.takeIf { it.isNotEmpty() })
        return if (normalized.id > 0L) {
            repository.update(normalized)
            normalized.id
        } else {
            repository.insert(normalized)
        }
    }
}
