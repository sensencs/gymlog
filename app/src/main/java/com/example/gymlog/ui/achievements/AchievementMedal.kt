package com.example.gymlog.ui.achievements

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * 成就系统唯一勋章组件：六边形底框 + 主题色渐变/描边 + Emoji + 多等级角标。
 * 已解锁高亮，未解锁灰暗；主页最近解锁与成就墙所有卡片共用。
 */
@Composable
fun AchievementMedal(
    emoji: String,
    unlocked: Boolean,
    currentLevel: Int,
    maxLevel: Int,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
) {
    val colors = MaterialTheme.colorScheme
    val unlockedStart = colors.primaryContainer
    val unlockedEnd = colors.tertiaryContainer
    val lockedStart = colors.surfaceVariant.copy(alpha = 0.78f)
    val lockedEnd = colors.outlineVariant.copy(alpha = 0.30f)
    val fill = if (unlocked) {
        listOf(unlockedStart, unlockedEnd)
    } else {
        listOf(lockedStart, lockedEnd)
    }
    val border = if (unlocked) colors.primary else colors.outline.copy(alpha = 0.55f)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = this.size.width
            val height = this.size.height
            val center = Offset(width / 2f, height / 2f)
            val radius = min(width, height) / 2f * 0.97f
            val path = Path()
            repeat(6) { index ->
                val angle = Math.toRadians((-90 + index * 60).toDouble())
                val x = center.x + radius * cos(angle).toFloat()
                val y = center.y + radius * sin(angle).toFloat()
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    colors = fill,
                    start = Offset(0f, 0f),
                    end = Offset(width, height),
                ),
            )
            drawPath(
                path = path,
                color = border,
                style = Stroke(width = (if (unlocked) 2.2.dp else 1.5.dp).toPx()),
            )
            if (unlocked) {
                drawPath(
                    path = path,
                    color = colors.onPrimary.copy(alpha = 0.20f),
                    style = Stroke(width = 0.8.dp.toPx()),
                )
            }
        }
        Text(
            text = emoji,
            fontSize = (size.value * 0.42f).sp,
            modifier = Modifier.alpha(if (unlocked) 1f else 0.34f),
        )
        if (maxLevel > 1) {
            Surface(
                modifier = Modifier.align(Alignment.BottomEnd),
                shape = CircleShape,
                color = if (unlocked) colors.primary else colors.surfaceVariant,
                contentColor = if (unlocked) colors.onPrimary else colors.onSurfaceVariant,
                tonalElevation = 1.dp,
                shadowElevation = 1.dp,
            ) {
                Text(
                    text = "$currentLevel/$maxLevel",
                    fontSize = max(8f, size.value * 0.19f).sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                )
            }
        }
    }
}
