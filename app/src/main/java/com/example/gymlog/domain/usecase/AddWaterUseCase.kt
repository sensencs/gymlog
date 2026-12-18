package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.WaterRecord
import com.example.gymlog.domain.repository.WaterRepository

/**
 * 新增一次饮水记录：校验单次份量（1..5000ml），由入口统一注入时间戳，日期由调用方传入。
 * 记录按单次插入 water_record，不覆盖或合并历史，方便后续扩展单条删除/明细。
 */
class AddWaterUseCase(
    private val repository: WaterRepository,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke(date: Long, amountMl: Int): Long? {
        if (amountMl !in MIN_WATER_AMOUNT_ML..MAX_WATER_AMOUNT_ML) return null
        return repository.add(
            WaterRecord(
                date = date,
                amountMl = amountMl,
                timestamp = now(),
            ),
        )
    }

    companion object {
        const val MIN_WATER_AMOUNT_ML = 1
        const val MAX_WATER_AMOUNT_ML = 5000
    }
}
