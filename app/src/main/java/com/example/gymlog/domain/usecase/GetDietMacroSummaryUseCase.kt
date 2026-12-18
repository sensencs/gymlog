package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.DietMacroTotals
import com.example.gymlog.domain.repository.DietRepository

/** 饮食宏量汇总：单日或日期区间，统一从 Repository 读取。 */
class GetDietMacroSummaryUseCase(private val repository: DietRepository) {
    suspend operator fun invoke(dateEpochDay: Long): DietMacroTotals =
        repository.getDayMacroTotals(dateEpochDay)

    suspend fun range(startDateEpochDay: Long, endDateEpochDay: Long): DietMacroTotals =
        repository.getRangeMacroTotals(startDateEpochDay, endDateEpochDay)
}
