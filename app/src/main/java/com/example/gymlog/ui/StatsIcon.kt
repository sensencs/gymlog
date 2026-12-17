package com.example.gymlog.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** A small bar-chart icon built locally so the stats tab does not need the full icons-extended pack. */
internal val StatsIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Stats",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(4f, 10f)
            verticalLineTo(20f)
            horizontalLineTo(8f)
            verticalLineTo(10f)
            close()
            moveTo(10f, 4f)
            verticalLineTo(20f)
            horizontalLineTo(14f)
            verticalLineTo(4f)
            close()
            moveTo(16f, 13f)
            verticalLineTo(20f)
            horizontalLineTo(20f)
            verticalLineTo(13f)
            close()
        }
    }.build()
}
