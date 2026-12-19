package com.example.gymlog.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt
import com.example.gymlog.R

/** 通用曲线数据点；value 为 null 表示该位置断开（不连线、不画点）。 */
data class CurveDataPoint(
    val label: String,
    val value: Float?,
    /** 可选的 tooltip 标题（如完整日期）；缺省用 label。 */
    val tooltipTitle: String? = null,
    /** 可选的 tooltip 数值文本（如“750 kcal”）；缺省按坐标轴单位格式化。 */
    val tooltipValue: String? = null,
)

enum class CurveAxisSide {
    LEFT,
    RIGHT,
}

/** 多/单曲线图的可选 Y 轴；提供后绘制带单位的刻度与轴标题，并支持按轴分别定标。 */
data class CurveAxis(
    val side: CurveAxisSide,
    val label: String,
    val unit: String,
    val includeZero: Boolean = true,
    val tickCount: Int = 4,
)

data class CurvePointHit(
    val seriesIndex: Int,
    val pointIndex: Int,
)

/** 一条曲线：名称、颜色、数据点，可选虚线（例如对比周期/目标线）。 */
data class CurveSeries(
    val name: String,
    val color: Color,
    val points: List<CurveDataPoint>,
    val dashed: Boolean = false,
    val axis: CurveAxisSide = CurveAxisSide.LEFT,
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

/**
 * 计算多曲线绘制/命中使用的逐序列 bounds：
 * 归一化时每条曲线各自定标；传入 leftAxis/rightAxis 时同轴曲线共享该轴 bounds；
 * 未传轴参数时沿用共享 bounds。
 */
internal fun computeCurveChartBounds(
    series: List<CurveSeries>,
    includeZero: Boolean,
    normalizeEachSeries: Boolean,
    leftAxis: CurveAxis?,
    rightAxis: CurveAxis?,
): List<CurveBounds?> {
    if (normalizeEachSeries) {
        return series.map { curve ->
            computeCurveBounds(curve.points.map { it.value }, includeZero)
        }
    }
    if (leftAxis == null && rightAxis == null) {
        val shared = computeCurveSeriesBounds(series, includeZero)
        return List(series.size) { shared }
    }
    val leftBounds = if (leftAxis != null || series.any { it.axis == CurveAxisSide.LEFT }) {
        computeCurveBounds(
            series.filter { it.axis == CurveAxisSide.LEFT }.flatMap { curve ->
                curve.points.map { it.value }
            },
            leftAxis?.includeZero ?: includeZero,
        )
    } else {
        null
    }
    val rightBounds = if (rightAxis != null || series.any { it.axis == CurveAxisSide.RIGHT }) {
        computeCurveBounds(
            series.filter { it.axis == CurveAxisSide.RIGHT }.flatMap { curve ->
                curve.points.map { it.value }
            },
            rightAxis?.includeZero ?: includeZero,
        )
    } else {
        null
    }
    return series.map { curve ->
        if (curve.axis == CurveAxisSide.RIGHT) rightBounds else leftBounds
    }
}

internal fun curveAxisTickLabels(
    bounds: CurveBounds?,
    tickCount: Int,
    unit: String,
): List<String> {
    if (bounds == null) return emptyList()
    val count = tickCount.coerceAtLeast(2)
    return (0 until count).map { index ->
        val fraction = index.toFloat() / (count - 1).toFloat()
        val value = bounds.maxValue - bounds.span * fraction
        val rounded = if (abs(value) >= 100f) {
            Math.round(value).toString()
        } else {
            val roundedTenth = Math.round(value * 10f) / 10f
            if (roundedTenth % 1f == 0f) roundedTenth.toInt().toString() else roundedTenth.toString()
        }
        "$rounded $unit".trim()
    }
}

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
    seriesBounds: List<CurveBounds?>? = null,
    viewport: CurveViewport? = null,
): Int? {
    if (width <= 0f || thresholdPx <= 0f) return null
    val shared = if (normalizeEachSeries) null else computeCurveSeriesBounds(series, includeZero)
    var bestIndex: Int? = null
    var bestDistance = thresholdPx
    val tap = Offset(tapX, tapY)
    series.forEachIndexed { index, curve ->
        val count = curve.points.size
        if (count == 0) return@forEachIndexed
        val bounds = seriesBounds?.getOrNull(index) ?: if (normalizeEachSeries) {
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
            val point = Offset(
                curvePointX(i, count, width, viewport),
                curveY(value, bounds, top, bottom),
            )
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

/** 数据点命中：返回阈值内最近的曲线与点下标，供 tooltip 使用。 */
internal fun findCurveDataPointAt(
    series: List<CurveSeries>,
    tapX: Float,
    tapY: Float,
    width: Float,
    top: Float,
    bottom: Float,
    includeZero: Boolean,
    normalizeEachSeries: Boolean,
    thresholdPx: Float,
    seriesBounds: List<CurveBounds?>? = null,
    viewport: CurveViewport? = null,
): CurvePointHit? {
    if (width <= 0f || thresholdPx <= 0f) return null
    val shared = if (normalizeEachSeries) null else computeCurveSeriesBounds(series, includeZero)
    var bestHit: CurvePointHit? = null
    var bestDistance = thresholdPx
    val tap = Offset(tapX, tapY)
    series.forEachIndexed { seriesIndex, curve ->
        val count = curve.points.size
        if (count == 0) return@forEachIndexed
        val bounds = seriesBounds?.getOrNull(seriesIndex) ?: if (normalizeEachSeries) {
            computeCurveBounds(curve.points.map { it.value }, includeZero)
        } else {
            shared
        } ?: return@forEachIndexed
        curve.points.forEachIndexed { pointIndex, point ->
            val value = point.value
            if (value == null || !value.isFinite()) return@forEachIndexed
            val center = Offset(
                curvePointX(pointIndex, count, width, viewport),
                curveY(value, bounds, top, bottom),
            )
            val pointDistance = distance(tap, center)
            if (pointDistance < bestDistance) {
                bestDistance = pointDistance
                bestHit = CurvePointHit(seriesIndex, pointIndex)
            }
        }
    }
    return bestHit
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

private fun curvePointX(
    index: Int,
    count: Int,
    width: Float,
    viewport: CurveViewport?,
): Float = if (viewport != null) {
    curveXForViewport(index, viewport, width)
} else {
    curveX(index, count, width)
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
    tooltipEnabled: Boolean = true,
    zoomEnabled: Boolean = true,
    tooltipOnLongPress: Boolean = true,
) {
    CurveChart(
        series = listOf(CurveSeries(name = metric.label, color = color, points = points, dashed = dashed)),
        metric = metric,
        modifier = modifier,
        showDots = showDots,
        chartHeight = chartHeight,
        tooltipEnabled = tooltipEnabled,
        zoomEnabled = zoomEnabled,
        tooltipOnLongPress = tooltipOnLongPress,
    )
}

/**
 * 多曲线入口：支持单/多条曲线、虚线/null 断点、选中高亮与点击联动。
 * 传入 leftAxis/rightAxis 时按轴分别定标并绘制带单位刻度和轴标题（双 Y 轴）。
 * 传入 tooltipEnabled 后，点击或长按数据点显示日期/单位数值提示。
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
    leftAxis: CurveAxis? = null,
    rightAxis: CurveAxis? = null,
    tooltipEnabled: Boolean = true,
    zoomEnabled: Boolean = true,
    tooltipOnLongPress: Boolean = true,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val colorScheme = MaterialTheme.colorScheme
    val effectiveSelected = selectedSeriesIndex?.takeIf { it in series.indices }
    val selectedAxis = effectiveSelected?.let { series.getOrNull(it)?.axis }
    val pointCount = series.maxOfOrNull { it.points.size } ?: 0
    val zoomActive = zoomEnabled && pointCount > 2
    val viewportState = remember(series) { mutableStateOf(fullCurveViewport(pointCount)) }
    val viewport = clampCurveViewport(viewportState.value.start, viewportState.value.span, pointCount)
    val visibleSeries = remember(series, viewport) {
        series.map { curve ->
            curve.copy(
                points = curve.points.filterIndexed { index, _ ->
                    index >= viewport.start - 0.0001f && index <= viewport.end + 0.0001f
                },
            )
        }
    }
    val boundsList = remember(visibleSeries, metric.includeZero, normalizeEachSeries, leftAxis, rightAxis) {
        computeCurveChartBounds(visibleSeries, metric.includeZero, normalizeEachSeries, leftAxis, rightAxis)
    }
    val leftBounds = remember(visibleSeries, metric.includeZero, leftAxis) {
        if (leftAxis == null) {
            null
        } else {
            computeCurveBounds(
                visibleSeries.filter { it.axis == CurveAxisSide.LEFT }.flatMap { curve ->
                    curve.points.map { it.value }
                },
                leftAxis.includeZero,
            )
        }
    }
    val rightBounds = remember(visibleSeries, metric.includeZero, rightAxis) {
        if (rightAxis == null) {
            null
        } else {
            computeCurveBounds(
                visibleSeries.filter { it.axis == CurveAxisSide.RIGHT }.flatMap { curve ->
                    curve.points.map { it.value }
                },
                rightAxis.includeZero,
            )
        }
    }
    val gridBounds = leftBounds ?: rightBounds ?: boundsList.firstOrNull { it != null }
    val allXLabels = series.firstOrNull()?.points?.map { it.label }.orEmpty()
    val firstVisibleIndex = viewport.start.roundToInt().coerceIn(0, (allXLabels.lastIndex).coerceAtLeast(0))
    val lastVisibleIndex = viewport.end.roundToInt().coerceIn(firstVisibleIndex, (allXLabels.lastIndex).coerceAtLeast(0))
    val xLabels = if (allXLabels.isEmpty()) emptyList() else listOf(allXLabels[firstVisibleIndex], allXLabels[lastVisibleIndex])
        .distinct()
    var cursorIndex by remember(series) { mutableStateOf<Int?>(null) }
    val activeCursor = cursorIndex
    val isViewportZoomed = viewport.isZoomed(pointCount)
    var chartWidthPx by remember { mutableStateOf(0f) }
    val currentOnSeriesSelected by rememberUpdatedState(onSeriesSelected)
    val currentViewport by rememberUpdatedState(viewport)
    val currentBoundsList by rememberUpdatedState(boundsList)
    val density = LocalDensity.current
    val chartHeightPx = with(density) { chartHeight.toPx() }
    val topPx = with(density) { 6.dp.toPx() }
    val bottomPx = (chartHeightPx - with(density) { 4.dp.toPx() }).coerceAtLeast(topPx + 1f)

    val canvasModifier = Modifier
        .fillMaxWidth()
        .height(chartHeight)
        .then(
            if (tooltipEnabled || onSeriesSelected != null) {
                Modifier.pointerInput(
                    series,
                    metric.includeZero,
                    normalizeEachSeries,
                    effectiveSelected,
                    leftAxis,
                    rightAxis,
                    tooltipEnabled,
                    tooltipOnLongPress,
                    isViewportZoomed,
                ) {
                    val width = size.width.toFloat()
                    val top = 6.dp.toPx()
                    val bottom = (size.height - 4.dp.toPx()).coerceAtLeast(top + 1f)
                    fun pointAt(offset: Offset, threshold: Float): CurvePointHit? =
                        findCurveDataPointAt(
                            series = series,
                            tapX = offset.x,
                            tapY = offset.y,
                            width = width,
                            top = top,
                            bottom = bottom,
                            includeZero = metric.includeZero,
                            normalizeEachSeries = normalizeEachSeries,
                            thresholdPx = threshold,
                            seriesBounds = currentBoundsList,
                            viewport = currentViewport,
                        )
                    fun curveAt(offset: Offset, threshold: Float): Int? =
                        findCurveSeriesAt(
                            series = series,
                            tapX = offset.x,
                            tapY = offset.y,
                            width = width,
                            top = top,
                            bottom = bottom,
                            includeZero = metric.includeZero,
                            normalizeEachSeries = normalizeEachSeries,
                            thresholdPx = threshold,
                            seriesBounds = currentBoundsList,
                            viewport = currentViewport,
                        )
                    detectTapGestures(
                        onDoubleTap = if (zoomActive && isViewportZoomed) {
                            {
                                viewportState.value = fullCurveViewport(pointCount)
                                cursorIndex = null
                            }
                        } else {
                            null
                        },
                        onLongPress = if (tooltipEnabled && tooltipOnLongPress) {
                            { offset ->
                                cursorIndex = curveCursorIndexForX(
                                    x = offset.x,
                                    width = width,
                                    viewport = viewportState.value,
                                    pointCount = pointCount,
                                )
                            }
                        } else {
                            null
                        },
                        onTap = { offset ->
                            if (tooltipEnabled) {
                                cursorIndex = curveCursorIndexForX(
                                    x = offset.x,
                                    width = width,
                                    viewport = viewportState.value,
                                    pointCount = pointCount,
                                )
                            }
                            if (onSeriesSelected != null) {
                                val pointHit = if (tooltipEnabled) pointAt(offset, 30.dp.toPx()) else null
                                val next = if (pointHit != null) {
                                    if (pointHit.seriesIndex == effectiveSelected) null else pointHit.seriesIndex
                                } else {
                                    val curveHit = curveAt(offset, 28.dp.toPx())
                                    if (curveHit != null && curveHit == effectiveSelected) null else curveHit
                                }
                                currentOnSeriesSelected?.invoke(next)
                            }
                        },
                    )
                }
            } else {
                Modifier
            },
        )
        .then(
            if (zoomActive || (tooltipEnabled && pointCount > 1)) {
                Modifier.pointerInput(series, zoomEnabled, tooltipEnabled) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val width = size.width.toFloat()
                        if (width <= 0f) return@awaitEachGesture
                        // 0=未决, 1=放大后单指水平平移, 2=双指缩放/平移, 3=单指横滑游标, 4=忽略（交给纵向滚动/外层）
                        var mode = 0
                        var initialViewport = viewportState.value
                        var lastCentroidX = 0f
                        var lastDistance = 0f
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break
                            if (pressed.size >= 2) {
                                if (!zoomActive) {
                                    mode = 4
                                    continue
                                }
                                val first = pressed[0]
                                val second = pressed[1]
                                val centroidX = (first.position.x + second.position.x) / 2f
                                val distance = hypot(
                                    (first.position.x - second.position.x).toDouble(),
                                    (first.position.y - second.position.y).toDouble(),
                                ).toFloat()
                                if (mode != 2) {
                                    mode = 2
                                    lastCentroidX = centroidX
                                    lastDistance = distance
                                    initialViewport = viewportState.value
                                } else {
                                    val factor = if (lastDistance > 0.5f && distance > 0.5f) {
                                        distance / lastDistance
                                    } else {
                                        1f
                                    }
                                    val zoomed = zoomCurveViewport(
                                        viewport = viewportState.value,
                                        zoomFactor = factor,
                                        focusFraction = lastCentroidX / width,
                                        pointCount = pointCount,
                                    )
                                    viewportState.value = panCurveViewport(
                                        viewport = zoomed,
                                        deltaFraction = (centroidX - lastCentroidX) / width,
                                        pointCount = pointCount,
                                    )
                                    lastCentroidX = centroidX
                                    lastDistance = distance
                                }
                                pressed.forEach { it.consume() }
                            } else if (mode == 2) {
                                break
                            } else {
                                val change = pressed.first()
                                val dx = change.position.x - down.position.x
                                val dy = change.position.y - down.position.y
                                if (mode == 0) {
                                    val slop = viewConfiguration.touchSlop
                                    if (abs(dx) > slop || abs(dy) > slop) {
                                        val horizontal = abs(dx) > slop && abs(dx) > abs(dy) * 1.2f
                                        mode = when {
                                            !horizontal -> 4
                                            viewportState.value.isZoomed(pointCount) -> 1
                                            tooltipEnabled && pointCount > 1 -> 3
                                            else -> 4
                                        }
                                        if (mode == 1) {
                                            initialViewport = viewportState.value
                                        }
                                    }
                                }
                                when (mode) {
                                    1 -> {
                                        change.consume()
                                        viewportState.value = panCurveViewport(
                                            viewport = initialViewport,
                                            deltaFraction = dx / width,
                                            pointCount = pointCount,
                                        )
                                    }
                                    3 -> {
                                        change.consume()
                                        cursorIndex = curveCursorIndexForX(
                                            x = change.position.x,
                                            width = width,
                                            viewport = viewportState.value,
                                            pointCount = pointCount,
                                        )
                                    }
                                }
                            }
                        }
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
        if (leftAxis != null || rightAxis != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leftAxis != null) {
                    val highlighted = selectedAxis == leftAxis.side
                    Text(
                        text = axisTitle(leftAxis),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (highlighted) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (highlighted) colorScheme.primary else labelColor,
                    )
                }
                if (rightAxis != null) {
                    val highlighted = selectedAxis == rightAxis.side
                    Text(
                        text = axisTitle(rightAxis),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.End,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (highlighted) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (highlighted) colorScheme.primary else labelColor,
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            if (leftAxis != null) {
                CurveAxisLabels(
                    axis = leftAxis,
                    bounds = leftBounds,
                    highlighted = selectedAxis == leftAxis.side,
                    chartHeight = chartHeight,
                    modifier = Modifier.width(58.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartHeight)
                        .clipToBounds()
                        .onSizeChanged { chartWidthPx = it.width.toFloat() },
                ) {
                    Canvas(modifier = canvasModifier) {
                        val bounds = gridBounds ?: return@Canvas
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
                                    val x = curveXForViewport(pointIndex, viewport, size.width)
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
                        val cursorDrawIndex = activeCursor
                        if (tooltipEnabled && cursorDrawIndex != null &&
                            curveCursorVisible(cursorDrawIndex, viewport, pointCount)
                        ) {
                            val cursorX = curveXForViewport(cursorDrawIndex, viewport, size.width)
                            drawLine(
                                color = colorScheme.primary.copy(alpha = 0.55f),
                                start = Offset(cursorX, top),
                                end = Offset(cursorX, bottom),
                                strokeWidth = 1.2.dp.toPx(),
                            )
                            val haloStroke = Stroke(width = 2.dp.toPx())
                            series.forEachIndexed { index, curve ->
                                val value = curve.points.getOrNull(cursorDrawIndex)?.value
                                if (value == null || !value.isFinite()) return@forEachIndexed
                                val curveBounds = boundsList.getOrNull(index) ?: return@forEachIndexed
                                val y = curveY(value, curveBounds, top, bottom)
                                val highlighted = effectiveSelected == null || effectiveSelected == index
                                drawCircle(
                                    color = curve.color.copy(alpha = if (highlighted) 1f else 0.45f),
                                    radius = 5.dp.toPx(),
                                    center = Offset(cursorX, y),
                                    style = haloStroke,
                                )
                                if (highlighted) {
                                    drawCircle(
                                        color = curve.color,
                                        radius = 2.6.dp.toPx(),
                                        center = Offset(cursorX, y),
                                    )
                                }
                            }
                        }
                    }
                    val cursorPointIndex = activeCursor ?: -1
                    if (tooltipEnabled && cursorPointIndex in 0 until pointCount &&
                        chartWidthPx > 0f &&
                        curveCursorVisible(cursorPointIndex, viewport, pointCount)
                    ) {
                        val cursorX = curveXForViewport(cursorPointIndex, viewport, chartWidthPx)
                        val cursorTitle = curveCursorTitle(series, cursorPointIndex)
                        val cursorReadings = curveCursorReadings(
                            series = series,
                            index = cursorPointIndex,
                            metric = metric,
                            leftAxis = leftAxis,
                            rightAxis = rightAxis,
                        )
                        val anchorY = cursorReadings.firstNotNullOfOrNull { reading ->
                            val value = series.getOrNull(reading.seriesIndex)
                                ?.points?.getOrNull(cursorPointIndex)?.value
                                ?.takeIf { it.isFinite() } ?: return@firstNotNullOfOrNull null
                            val bounds = boundsList.getOrNull(reading.seriesIndex)
                                ?: return@firstNotNullOfOrNull null
                            curveY(value, bounds, topPx, bottomPx)
                        } ?: topPx
                        val tooltipWidthPx = with(density) { 204.dp.toPx() }
                        val offsetX = (cursorX - tooltipWidthPx / 2f)
                            .coerceIn(0f, (chartWidthPx - tooltipWidthPx).coerceAtLeast(0f))
                        val offsetY = (anchorY - with(density) { 82.dp.toPx() }).coerceAtLeast(0f)
                        Surface(
                            modifier = Modifier
                                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                                .widthIn(max = 204.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = colorScheme.inverseSurface,
                            contentColor = colorScheme.inverseOnSurface,
                            shadowElevation = 6.dp,
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                if (cursorTitle.isNotBlank()) {
                                    Text(
                                        text = cursorTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                cursorReadings.forEach { reading ->
                                    val dimmed = effectiveSelected != null &&
                                        cursorReadings.size > 1 &&
                                        reading.seriesIndex != effectiveSelected
                                    val emphasized = effectiveSelected == reading.seriesIndex
                                    val alpha = when {
                                        dimmed -> 0.6f
                                        reading.hasValue -> 1f
                                        else -> 0.65f
                                    }
                                    val rowText = if (cursorReadings.size > 1 && reading.name.isNotBlank()) {
                                        "${reading.name} ${reading.valueText}"
                                    } else {
                                        reading.valueText
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    series.getOrNull(reading.seriesIndex)?.color
                                                        ?.copy(alpha = alpha) ?: Color.Transparent,
                                                ),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = rowText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (emphasized) {
                                                FontWeight.Bold
                                            } else {
                                                FontWeight.SemiBold
                                            },
                                            color = colorScheme.inverseOnSurface.copy(alpha = alpha),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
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
                if (zoomActive && viewport.isZoomed(pointCount)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(
                            onClick = {
                                viewportState.value = fullCurveViewport(pointCount)
                                cursorIndex = null
                            },
                        ) {
                            Text(stringResource(R.string.curve_reset_zoom))
                        }
                    }
                }
            }
            if (rightAxis != null) {
                CurveAxisLabels(
                    axis = rightAxis,
                    bounds = rightBounds,
                    highlighted = selectedAxis == rightAxis.side,
                    chartHeight = chartHeight,
                    modifier = Modifier.width(46.dp),
                )
            }
        }
    }
}

@Composable
private fun CurveAxisLabels(
    axis: CurveAxis,
    bounds: CurveBounds?,
    highlighted: Boolean,
    chartHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val labels = remember(bounds, axis.tickCount, axis.unit) {
        curveAxisTickLabels(bounds, axis.tickCount, axis.unit)
    }
    val color = if (highlighted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier = modifier.height(chartHeight),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = if (axis.side == CurveAxisSide.LEFT) Alignment.Start else Alignment.End,
    ) {
        labels.forEach { label ->
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 11.sp),
                color = color,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

private fun axisTitle(axis: CurveAxis): String =
    if (axis.unit.isBlank()) axis.label else "${axis.label} (${axis.unit})"
