package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.repository.WaterRepository

/**
 * 快捷按钮的饮水增加入口：校验单次增量 1..5000ml，由仓库原子累加到当天总量并钳制不低于 0；
 * 日期由调用方传入，时间戳由入口统一注入。减少/直接编辑走 SetWaterTotalUseCase。
 */
class AddWaterUseCase(
    private val repository: WaterRepository,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke(date: Long, amountMl: Int): Int? {
        if (amountMl !in MIN_WATER_AMOUNT_ML..MAX_WATER_AMOUNT_ML) return null
        return repository.adjustDayTotal(date, amountMl, now())
    }

    companion object {
        const val MIN_WATER_AMOUNT_ML = 1
        const val MAX_WATER_AMOUNT_ML = 5000
    }
}
