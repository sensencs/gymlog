package com.example.gymlog.ui.calendar

import java.math.BigDecimal
import java.math.RoundingMode

/** 重量与容量最多显示两位小数，去掉多余的 0。 */
internal fun formatAmount(value: Double): String {
    if (!value.isFinite()) return "0"
    return BigDecimal.valueOf(value)
        .setScale(2, RoundingMode.HALF_UP)
        .stripTrailingZeros()
        .toPlainString()
}
