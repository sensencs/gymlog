package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.repository.WeightRepository

class DeleteWeightRecordUseCase(private val repository: WeightRepository) {
    suspend operator fun invoke(id: Long) {
        require(id > 0L) { "删除体重记录必须带有效 id" }
        repository.delete(id)
    }
}
