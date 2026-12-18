package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.WaterAdjustment
import com.example.gymlog.domain.repository.WaterRepository

/** 滑块调整/点击数字保存的总量入口：允许减少到 0，不允许负数或超过单日上限。 */
class SetWaterTotalUseCase(
    private val repository: WaterRepository,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke(date: Long, totalMl: Int): Int? {
        if (totalMl !in WaterAdjustment.MIN_DAY_TOTAL_ML..WaterAdjustment.MAX_DAY_TOTAL_ML) return null
        return repository.setDayTotal(date, totalMl, now())
    }
}
