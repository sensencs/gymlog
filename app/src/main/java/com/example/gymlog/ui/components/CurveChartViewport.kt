package com.example.gymlog.ui.components

/**
 * X 轴可见窗口，单位为数据点下标；start/span 允许连续浮点以支持平滑捏合与拖动。
 * 所有变换都必须经过 clampCurveViewport，保证不会拖出数据范围留下空白。
 */
data class CurveViewport(
    val start: Float = 0f,
    val span: Float = 0f,
) {
    val end: Float get() = start + span
}

internal fun curveFullSpan(pointCount: Int): Float =
    (pointCount - 1).coerceAtLeast(0).toFloat()

internal fun fullCurveViewport(pointCount: Int): CurveViewport =
    CurveViewport(start = 0f, span = curveFullSpan(pointCount))

internal fun CurveViewport.isZoomed(pointCount: Int): Boolean =
    pointCount > 2 && span < curveFullSpan(pointCount) - 0.001f

internal fun clampCurveViewport(
    start: Float,
    span: Float,
    pointCount: Int,
): CurveViewport {
    val fullSpan = curveFullSpan(pointCount)
    if (pointCount <= 2) return CurveViewport(0f, fullSpan)
    val minSpan = 1f
    val safeSpan = if (span.isFinite()) span.coerceIn(minSpan, fullSpan) else fullSpan
    val maxStart = (fullSpan - safeSpan).coerceAtLeast(0f)
    val safeStart = if (start.isFinite()) start.coerceIn(0f, maxStart) else 0f
    return CurveViewport(start = safeStart, span = safeSpan)
}

/** 以 focusFraction（0..1 对应图表画布宽度）为中心缩放；span 变小即放大。 */
internal fun zoomCurveViewport(
    viewport: CurveViewport,
    zoomFactor: Float,
    focusFraction: Float,
    pointCount: Int,
): CurveViewport {
    val base = clampCurveViewport(viewport.start, viewport.span, pointCount)
    if (pointCount <= 2) return base
    val safeFactor = if (zoomFactor.isFinite() && zoomFactor > 0f) zoomFactor else 1f
    val fraction = if (focusFraction.isFinite()) focusFraction.coerceIn(0f, 1f) else 0.5f
    val focusIndex = base.start + fraction * base.span
    val newSpan = base.span / safeFactor
    val newStart = focusIndex - fraction * newSpan
    return clampCurveViewport(newStart, newSpan, pointCount)
}

/** 单指水平拖动：向右拖 deltaFraction>0 时查看更早的数据。 */
internal fun panCurveViewport(
    viewport: CurveViewport,
    deltaFraction: Float,
    pointCount: Int,
): CurveViewport {
    val base = clampCurveViewport(viewport.start, viewport.span, pointCount)
    if (!base.isZoomed(pointCount) || !deltaFraction.isFinite()) return base
    return clampCurveViewport(base.start - deltaFraction * base.span, base.span, pointCount)
}

internal fun curveXForViewport(
    index: Int,
    viewport: CurveViewport,
    width: Float,
): Float = if (viewport.span <= 0.0001f) {
    width / 2f
} else {
    ((index.toFloat() - viewport.start) / viewport.span) * width
}
