package com.example.gymlog.ui.stats

import androidx.annotation.StringRes
import com.example.gymlog.R
import com.example.gymlog.domain.model.StatsTrainingMode

@StringRes
internal fun statsCategoryLabelRes(mode: StatsTrainingMode): Int = when (mode) {
    StatsTrainingMode.STRENGTH -> R.string.stats_mode_strength
    StatsTrainingMode.BODYWEIGHT -> R.string.stats_mode_bodyweight
    StatsTrainingMode.DIET -> R.string.stats_mode_diet
    StatsTrainingMode.WEIGHT -> R.string.stats_mode_weight
    StatsTrainingMode.AEROBIC -> R.string.stats_mode_aerobic
}
