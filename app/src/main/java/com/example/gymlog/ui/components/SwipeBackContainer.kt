package com.example.gymlog.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * 二级页面横向滑动返回：只保留在非主 Tab 页面；主 Tab 的 HorizontalPager 不使用本容器。
 * 不拦截系统返回键，不处理纵向手势；横向滑动超过阈值时调用与返回按钮相同的 onBack。
 */
@Composable
fun SwipeBackContainer(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val currentOnBack by rememberUpdatedState(onBack)
    val thresholdPx = with(LocalDensity.current) { 72.dp.toPx() }
    var totalDrag by remember { mutableFloatStateOf(0f) }
    // 系统返回手势/返回键也走同一个 onBack；放在 Box 之前注册，页面内部更具体的 BackHandler 优先。
    BackHandler(onBack = onBack)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(thresholdPx) {
                detectHorizontalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onDragCancel = { totalDrag = 0f },
                    onDragEnd = {
                        if (shouldTriggerSwipeBack(totalDrag, thresholdPx)) {
                            currentOnBack()
                        }
                        totalDrag = 0f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (!change.isConsumed) {
                            change.consume()
                            totalDrag += dragAmount
                        }
                    },
                )
            },
    ) {
        content()
    }
}

internal fun shouldTriggerSwipeBack(totalDragPx: Float, thresholdPx: Float): Boolean =
    abs(totalDragPx) >= thresholdPx
