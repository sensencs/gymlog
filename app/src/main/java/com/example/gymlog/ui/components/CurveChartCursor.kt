package com.example.gymlog.ui.components

import kotlin.math.abs
import kotlin.math.roundToInt

/** 游标在某条曲线/日期上的读数，供 tooltip 逐条渲染；空值显示 "--"。 */
internal data class CurveCursorReading(
    val seriesIndex: Int,
    val name: String,
    val valueText: String,
    val hasValue: Boolean,
)

/**
 * 股票式游标：把画布横坐标吸附到最近数据点下标（0..pointCount-1）。
 * 空数据或非法宽度返回 null；单点固定 0；缩放后按当前视口映射。
 */
internal fun curveCursorIndexForX(
    x: Float,
    width: Float,
    viewport: CurveViewport,
    pointCount: Int,
): Int? {
    if (pointCount <= 0 || width <= 0f || !width.isFinite() || !x.isFinite()) return null
    if (pointCount == 1) return 0
    val clamped = clampCurveViewport(viewport.start, viewport.span, pointCount)
    val fraction = (x / width).coerceIn(0f, 1f)
    val rawIndex = clamped.start + fraction * clamped.span
    return rawIndex.roundToInt().coerceIn(0, pointCount - 1)
}

/** 游标下标是否落在当前可见视口内（缩放/平移后决定是否绘制指示线与 tooltip）。 */
internal fun curveCursorVisible(
    index: Int,
    viewport: CurveViewport,
    pointCount: Int,
): Boolean {
    if (pointCount <= 0 || index !in 0 until pointCount) return false
    val clamped = clampCurveViewport(viewport.start, viewport.span, pointCount)
    val visibleStart = clamped.start - 0.0001f
    val visibleEnd = clamped.end + 0.0001f
    return index.toFloat() in visibleStart..visibleEnd
}

/** 游标 tooltip 的日期标题：优先完整日期 tooltipTitle，其次短日期 label。 */
internal fun curveCursorTitle(
    series: List<CurveSeries>,
    index: Int,
): String {
    val point = series.firstNotNullOfOrNull { it.points.getOrNull(index) } ?: return ""
    return point.tooltipTitle?.takeIf { it.isNotBlank() } ?: point.label
}

/**
 * 游标当天的各曲线读数：单/多曲线统一生成，单位按轴优先、其次 metric.unit；
 * 有 tooltipValue 时沿用，空/非有限值显示 "--"。
 */
internal fun curveCursorReadings(
    series: List<CurveSeries>,
    index: Int,
    metric: CurveMetric,
    leftAxis: CurveAxis?,
    rightAxis: CurveAxis?,
): List<CurveCursorReading> = series.mapIndexed { seriesIndex, curve ->
    val point = curve.points.getOrNull(index)
    val value = point?.value?.takeIf { it.isFinite() }
    val customText = point?.tooltipValue?.takeIf { it.isNotBlank() }
    val unit = when (curve.axis) {
        CurveAxisSide.LEFT -> leftAxis?.unit ?: metric.unit
        CurveAxisSide.RIGHT -> rightAxis?.unit ?: metric.unit
    }
    val valueText = when {
        value == null -> "--"
        customText != null -> customText
        else -> formatCurveValue(value, unit)
    }
    CurveCursorReading(
        seriesIndex = seriesIndex,
        name = curve.name,
        valueText = valueText,
        hasValue = value != null,
    )
}

internal fun formatCurveValue(value: Float, unit: String): String {
    val rounded = if (abs(value) >= 100f) {
        value.roundToInt().toString()
    } else {
        val tenth = Math.round(value * 10f) / 10f
        if (tenth % 1f == 0f) tenth.toInt().toString() else tenth.toString()
    }
    return "$rounded $unit".trim()
}
