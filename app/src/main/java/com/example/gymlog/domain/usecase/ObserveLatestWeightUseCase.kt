package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.WeightRecord
import com.example.gymlog.domain.repository.WeightRepository
import kotlinx.coroutines.flow.Flow

class ObserveLatestWeightUseCase(private val repository: WeightRepository) {
    operator fun invoke(): Flow<WeightRecord?> = repository.observeLatest()
}
