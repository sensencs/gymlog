package com.example.gymlog.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max

/** 通用曲线数据点；value 为 null 表示该位置断开（不连线、不画点）。 */
data class CurveDataPoint(
    val label: String,
    val value: Float?,
)

/** 一条曲线：名称、颜色、数据点，可选虚线（例如对比周期/目标线）。 */
data class CurveSeries(
    val name: String,
    val color: Color,
    val points: List<CurveDataPoint>,
    val dashed: Boolean = false,
)

/** 指标定义：图表标题、单位、Y 轴是否从 0 起（体重通常 false，营养通常 true）。 */
data class CurveMetric(
    val label: String,
    val unit: String = "",
    val includeZero: Boolean = false,
)

data class CurveBounds(
    val minValue: Float,
    val maxValue: Float,
) {
    val span: Float get() = (maxValue - minValue).coerceAtLeast(1e-6f)
}

internal fun computeCurveBounds(
    values: List<Float?>,
    includeZero: Boolean,
): CurveBounds? {
    val finiteValues = values.filterNotNull().filter { it.isFinite() }
    if (finiteValues.isEmpty()) return null
    val rawMin = finiteValues.min()
    val rawMax = finiteValues.max()
    val baseMin = if (includeZero) minOf(rawMin, 0f) else rawMin
    val baseMax = if (includeZero) maxOf(rawMax, 0f) else rawMax
    val span = baseMax - baseMin
    val pad = if (span <= 0f) max(1f, abs(baseMax) * 0.05f) else span * 0.08f
    val paddedMin = if (includeZero && baseMin >= 0f) 0f else baseMin - pad
    val paddedMax = baseMax + pad
    return CurveBounds(
        minValue = paddedMin,
        maxValue = if (paddedMax > paddedMin) paddedMax else paddedMin + 1f,
    )
}

internal fun computeCurveSeriesBounds(
    series: List<CurveSeries>,
    includeZero: Boolean,
): CurveBounds? = computeCurveBounds(
    values = series.flatMap { curve -> curve.points.map { it.value } },
    includeZero = includeZero,
)

internal fun curveX(index: Int, count: Int, width: Float): Float =
    if (count <= 1) width / 2f else index * width / (count - 1)

internal fun curveY(
    value: Float,
    bounds: CurveBounds,
    top: Float,
    bottom: Float,
): Float {
    val fraction = ((value - bounds.minValue) / bounds.span).coerceIn(0f, 1f)
    return bottom - fraction * (bottom - top).coerceAtLeast(0f)
}

/**
 * 单曲线便捷入口：传入数据点、颜色、指标即可。
 * 主页体重、统计体重、营养曲线后续统一使用本组件，不再复制 Canvas 绘制逻辑。
 */
@Composable
fun CurveChart(
    points: List<CurveDataPoint>,
    color: Color,
    metric: CurveMetric,
    modifier: Modifier = Modifier,
    showDots: Boolean = true,
    dashed: Boolean = false,
    chartHeight: Dp = 160.dp,
) {
    CurveChart(
        series = listOf(CurveSeries(name = metric.label, color = color, points = points, dashed = dashed)),
        metric = metric,
        modifier = modifier,
        showDots = showDots,
        chartHeight = chartHeight,
    )
}

/** 多曲线入口：支持当前/对比两条曲线、单条虚线或 null 断点。 */
@Composable
fun CurveChart(
    series: List<CurveSeries>,
    metric: CurveMetric,
    modifier: Modifier = Modifier,
    showDots: Boolean = true,
    gridLines: Int = 4,
    chartHeight: Dp = 160.dp,
    showLegend: Boolean = true,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val bounds = remember(series, metric.includeZero) {
        computeCurveSeriesBounds(series, metric.includeZero)
    }
    val xLabels = series.firstOrNull()?.points?.map { it.label }.orEmpty()

    Column(modifier = modifier) {
        if (metric.label.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = metric.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = labelColor,
                )
                if (metric.unit.isNotBlank()) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = metric.unit,
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        if (showLegend && series.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                series.forEach { curve ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(curve.color),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = curve.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = labelColor,
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight),
        ) {
            val curveBounds = bounds ?: return@Canvas
            val top = 6.dp.toPx()
            val bottom = (size.height - 4.dp.toPx()).coerceAtLeast(top + 1f)
            val usable = bottom - top
            val lineCount = gridLines.coerceAtLeast(2)
            repeat(lineCount) { index ->
                val y = top + usable * index / (lineCount - 1).toFloat()
                drawLine(
                    color = gridColor.copy(alpha = if (index == lineCount - 1) 0.75f else 0.35f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            val dotRadius = 2.4.dp.toPx()
            val stroke = 2.4.dp.toPx()
            series.forEach { curve ->
                if (curve.points.isEmpty()) return@forEach
                val dashEffect = if (curve.dashed) {
                    PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                } else {
                    null
                }
                val path = Path()
                var pointsInSegment = 0
                fun flushSegment() {
                    if (pointsInSegment >= 2) {
                        drawPath(
                            path = path,
                            color = curve.color,
                            style = Stroke(
                                width = stroke,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                                pathEffect = dashEffect,
                            ),
                        )
                    }
                }
                curve.points.forEachIndexed { index, point ->
                    val value = point.value
                    if (value == null || !value.isFinite()) {
                        flushSegment()
                        path.reset()
                        pointsInSegment = 0
                    } else {
                        val x = curveX(index, curve.points.size, size.width)
                        val y = curveY(value, curveBounds, top, bottom)
                        if (pointsInSegment == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        pointsInSegment++
                        if (showDots) {
                            drawCircle(color = curve.color, radius = dotRadius, center = Offset(x, y))
                        }
                    }
                }
                flushSegment()
            }
        }
        if (xLabels.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = xLabels.first(),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                )
                if (xLabels.size > 1) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = xLabels.last(),
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor,
                    )
                }
            }
        }
    }
}
