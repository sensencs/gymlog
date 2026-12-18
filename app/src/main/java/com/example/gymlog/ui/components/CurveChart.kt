package com.example.gymlog.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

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
 * 通用多曲线点击命中：返回距离点击位置最近且不超过阈值的曲线下标。
 * 与 Canvas 绘制共用 curveX/curveY 与同一 bounds 计算；归一化模式下每条曲线按自身 bounds 计算。
 */
internal fun findCurveSeriesAt(
    series: List<CurveSeries>,
    tapX: Float,
    tapY: Float,
    width: Float,
    top: Float,
    bottom: Float,
    includeZero: Boolean,
    normalizeEachSeries: Boolean,
    thresholdPx: Float,
): Int? {
    if (width <= 0f || thresholdPx <= 0f) return null
    val shared = if (normalizeEachSeries) null else computeCurveSeriesBounds(series, includeZero)
    var bestIndex: Int? = null
    var bestDistance = thresholdPx
    val tap = Offset(tapX, tapY)
    series.forEachIndexed { index, curve ->
        val count = curve.points.size
        if (count == 0) return@forEachIndexed
        val bounds = if (normalizeEachSeries) {
            computeCurveBounds(curve.points.map { it.value }, includeZero)
        } else {
            shared
        } ?: return@forEachIndexed
        var previous: Offset? = null
        for (i in 0 until count) {
            val value = curve.points[i].value
            if (value == null || !value.isFinite()) {
                previous = null
                continue
            }
            val point = Offset(curveX(i, count, width), curveY(value, bounds, top, bottom))
            val pointDistance = distance(tap, point)
            if (pointDistance < bestDistance) {
                bestDistance = pointDistance
                bestIndex = index
            }
            previous?.let { start ->
                val segmentDistance = distancePointToSegment(tap, start, point)
                if (segmentDistance < bestDistance) {
                    bestDistance = segmentDistance
                    bestIndex = index
                }
            }
            previous = point
        }
    }
    return bestIndex
}

private fun distance(a: Offset, b: Offset): Float =
    sqrt((a.x - b.x) * (a.x - b.x) + (a.y - b.y) * (a.y - b.y))

private fun distancePointToSegment(point: Offset, start: Offset, end: Offset): Float {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val lengthSquared = dx * dx + dy * dy
    if (lengthSquared <= 1e-6f) return distance(point, start)
    val t = (((point.x - start.x) * dx + (point.y - start.y) * dy) / lengthSquared)
        .coerceIn(0f, 1f)
    val projection = Offset(start.x + t * dx, start.y + t * dy)
    return distance(point, projection)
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

/**
 * 多曲线入口：支持当前/对比两条曲线、单条虚线或 null 断点。
 * selectedSeriesIndex 非空时该曲线加粗、其余变细变淡；传入 onSeriesSelected 后
 * 图例名称和 Canvas 曲线均可点击（再次点击/点空白回调 null）。
 * normalizeEachSeries=true 时每条曲线按自身数值范围归一化，适合不同单位指标同图对比。
 */
@Composable
fun CurveChart(
    series: List<CurveSeries>,
    metric: CurveMetric,
    modifier: Modifier = Modifier,
    showDots: Boolean = true,
    gridLines: Int = 4,
    chartHeight: Dp = 160.dp,
    showLegend: Boolean = true,
    selectedSeriesIndex: Int? = null,
    onSeriesSelected: ((Int?) -> Unit)? = null,
    normalizeEachSeries: Boolean = false,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val effectiveSelected = selectedSeriesIndex?.takeIf { it in series.indices }
    val boundsList = remember(series, metric.includeZero, normalizeEachSeries) {
        if (normalizeEachSeries) {
            series.map { curve -> computeCurveBounds(curve.points.map { it.value }, metric.includeZero) }
        } else {
            val shared = computeCurveSeriesBounds(series, metric.includeZero)
            List(series.size) { shared }
        }
    }
    val xLabels = series.firstOrNull()?.points?.map { it.label }.orEmpty()
    val canvasModifier = Modifier
        .fillMaxWidth()
        .height(chartHeight)
        .then(
            if (onSeriesSelected != null) {
                Modifier.pointerInput(series, metric.includeZero, normalizeEachSeries, effectiveSelected) {
                    detectTapGestures { tap ->
                        val top = 6.dp.toPx()
                        val bottom = (size.height - 4.dp.toPx()).coerceAtLeast(top + 1f)
                        val hit = findCurveSeriesAt(
                            series = series,
                            tapX = tap.x,
                            tapY = tap.y,
                            width = size.width.toFloat(),
                            top = top,
                            bottom = bottom,
                            includeZero = metric.includeZero,
                            normalizeEachSeries = normalizeEachSeries,
                            thresholdPx = 28.dp.toPx(),
                        )
                        onSeriesSelected(if (hit != null && hit == effectiveSelected) null else hit)
                    }
                }
            } else {
                Modifier
            },
        )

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
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                series.forEachIndexed { index, curve ->
                    val isSelected = effectiveSelected == index
                    val dimmed = effectiveSelected != null && !isSelected
                    val legendModifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .then(
                            if (onSeriesSelected != null) {
                                Modifier.clickable { onSeriesSelected(if (isSelected) null else index) }
                            } else {
                                Modifier
                            },
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                    Row(
                        modifier = legendModifier,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(curve.color.copy(alpha = if (dimmed) 0.35f else 1f)),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = curve.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) {
                                curve.color
                            } else {
                                labelColor.copy(alpha = if (dimmed) 0.45f else 1f)
                            },
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        Canvas(modifier = canvasModifier) {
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
            val normalStroke = 2.4.dp.toPx()
            val drawOrder = series.indices.sortedBy { index -> if (effectiveSelected == index) 1 else 0 }
            drawOrder.forEach { index ->
                val curve = series[index]
                val curveBounds = boundsList.getOrNull(index) ?: return@forEach
                if (curve.points.isEmpty()) return@forEach
                val isSelected = effectiveSelected == index
                val dimmed = effectiveSelected != null && !isSelected
                val strokeWidth = when {
                    isSelected -> 4.2.dp.toPx()
                    dimmed -> 1.6.dp.toPx()
                    else -> normalStroke
                }
                val curveColor = curve.color.copy(alpha = if (dimmed) 0.28f else 1f)
                val dot = if (isSelected) 3.8.dp.toPx() else dotRadius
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
                            color = curveColor,
                            style = Stroke(
                                width = strokeWidth,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                                pathEffect = dashEffect,
                            ),
                        )
                    }
                }
                curve.points.forEachIndexed { pointIndex, point ->
                    val value = point.value
                    if (value == null || !value.isFinite()) {
                        flushSegment()
                        path.reset()
                        pointsInSegment = 0
                    } else {
                        val x = curveX(pointIndex, curve.points.size, size.width)
                        val y = curveY(value, curveBounds, top, bottom)
                        if (pointsInSegment == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        pointsInSegment++
                        if (showDots) {
                            drawCircle(color = curveColor, radius = dot, center = Offset(x, y))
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
