package com.example.gymlog.ui.diet

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.gymlog.R
import kotlin.math.PI
import kotlin.math.sin

/*
 * Cup geometry is shared by the Atlas Icons Water Glass SVG outline (ic_water_glass.xml)
 * and the inset interior region used to clip the two Compose Canvas sine-wave layers.
 */
private const val VIEWPORT = 24f
private const val INTERIOR_TOP = 3.2f
private const val INTERIOR_BOTTOM = 21.15f
private const val INTERIOR_LEFT_TOP = 4.8f
private const val INTERIOR_RIGHT_TOP = 19.2f
private const val INTERIOR_LEFT_BOTTOM = 7.15f
private const val INTERIOR_RIGHT_BOTTOM = 16.85f

/**
 * 饮水水杯：
 * - 轮廓：res/drawable/ic_water_glass.xml（Atlas Icons Water Glass，MIT）
 * - 水位：UiState.fillFraction（已由领域规则从 total/goal 计算），从杯底向上填充
 * - 水波：仅 Compose Canvas 绘制的两层正弦波，随水位移动并轻微循环摆动，无第三方动效依赖
 * - 手势：上下拖动把杯内位置映射为 0..1 水位比例，由 ViewModel 统一换算为 50ml 步进并持久化
 */
@Composable
fun WaterGlassCup(
    fillFraction: Float,
    onDragFraction: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val waveColor = colorScheme.tertiary
    val outlineColor = colorScheme.onSurfaceVariant
    val cupDescription = stringResource(R.string.diet_water_cup_description)
    val infiniteTransition = rememberInfiniteTransition(label = "water_wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "water_phase",
    )
    Box(
        modifier = modifier
            .size(124.dp)
            .semantics { contentDescription = cupDescription }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    val height = size.height.toFloat()
                    if (height <= 0f) return@detectVerticalDragGestures
                    val top = height * INTERIOR_TOP / VIEWPORT
                    val bottom = height * INTERIOR_BOTTOM / VIEWPORT
                    val rawFraction = 1f - ((change.position.y - top) / (bottom - top))
                    onDragFraction(rawFraction.coerceIn(0f, 1f))
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val fraction = fillFraction.coerceIn(0f, 1f)
            if (fraction <= 0f) return@Canvas

            val interior = Path().apply {
                moveTo(width * INTERIOR_LEFT_TOP / VIEWPORT, height * INTERIOR_TOP / VIEWPORT)
                lineTo(width * INTERIOR_RIGHT_TOP / VIEWPORT, height * INTERIOR_TOP / VIEWPORT)
                lineTo(width * INTERIOR_RIGHT_BOTTOM / VIEWPORT, height * INTERIOR_BOTTOM / VIEWPORT)
                lineTo(width * INTERIOR_LEFT_BOTTOM / VIEWPORT, height * INTERIOR_BOTTOM / VIEWPORT)
                close()
            }
            val top = height * INTERIOR_TOP / VIEWPORT
            val bottom = height * INTERIOR_BOTTOM / VIEWPORT
            val surfaceY = bottom - (bottom - top) * fraction
            val amplitude = height * 0.022f
            val wavelength = width * 0.44f
            val steps = 56

            fun wavePath(phaseOffset: Float, verticalOffset: Float): Path {
                val path = Path()
                path.moveTo(0f, height)
                for (index in 0..steps) {
                    val x = width * index / steps
                    val theta = (x / wavelength) * (2.0 * PI).toFloat() + phase + phaseOffset
                    path.lineTo(x, surfaceY + verticalOffset + sin(theta) * amplitude)
                }
                path.lineTo(width, height)
                path.close()
                return path
            }

            // 夜间两层的 alpha 更低，使用主题 tertiary 的柔和蓝色；日间同色系略清晰。
            val backAlpha = if (isDark) 0.26f else 0.36f
            val frontAlpha = if (isDark) 0.46f else 0.60f
            clipPath(interior) {
                drawPath(
                    path = wavePath(phaseOffset = 1.4f, verticalOffset = -height * 0.012f),
                    color = with(waveColor) { copy(alpha = backAlpha) },
                )
                drawPath(
                    path = wavePath(phaseOffset = 0f, verticalOffset = 0f),
                    color = with(waveColor) { copy(alpha = frontAlpha) },
                )
            }
        }
        Icon(
            painter = painterResource(R.drawable.ic_water_glass),
            contentDescription = null,
            tint = outlineColor,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
