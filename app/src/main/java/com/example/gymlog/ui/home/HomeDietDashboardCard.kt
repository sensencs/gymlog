package com.example.gymlog.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gymlog.R
import com.example.gymlog.domain.model.DietDashboard
import com.example.gymlog.domain.model.MealType
import com.example.gymlog.domain.model.NutrientProgress
import com.example.gymlog.ui.diet.formatMacroGrams
import com.example.gymlog.ui.diet.mealTitle

/**
 * 主页今日饮食仪表盘：只读 HomeUiState 中的 DietDashboard 快照，不包含任何营养计算。
 * 搜食物 / 四环（点击改目标） / 早餐·午餐·晚餐·加餐·饮水·记体重快捷入口。
 */
@Composable
fun HomeDietDashboardCard(
    dashboard: DietDashboard,
    onOpenDiet: () -> Unit,
    onEditGoals: () -> Unit,
    onSearchFood: () -> Unit,
    onOpenMeal: (MealType) -> Unit,
    onOpenWater: () -> Unit,
    onAddWeight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    HomeTileCard(onClick = onOpenDiet, modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(colorScheme.surfaceVariant)
                .clickable(onClick = onSearchFood)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.home_diet_dashboard_search),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(
                R.string.home_diet_dashboard_kcal,
                dashboard.calories,
                dashboard.calorieGoalKcal?.toString() ?: "--",
            ),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = colorScheme.onSurface,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            NutrientRing(
                label = stringResource(R.string.home_diet_dashboard_protein),
                progress = dashboard.protein,
                color = colorScheme.primary,
                onClick = onEditGoals,
                modifier = Modifier.weight(1f),
            )
            NutrientRing(
                label = stringResource(R.string.home_diet_dashboard_carbs),
                progress = dashboard.carbs,
                color = colorScheme.tertiary,
                onClick = onEditGoals,
                modifier = Modifier.weight(1f),
            )
            NutrientRing(
                label = stringResource(R.string.home_diet_dashboard_fat),
                progress = dashboard.fat,
                color = colorScheme.secondary,
                onClick = onEditGoals,
                modifier = Modifier.weight(1f),
            )
            NutrientRing(
                label = stringResource(R.string.home_diet_dashboard_water),
                progress = dashboard.water,
                color = colorScheme.tertiary,
                onClick = onEditGoals,
                modifier = Modifier.weight(1f),
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(top = 12.dp, bottom = 10.dp),
            color = colorScheme.outlineVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            QuickAction(emoji = "🍳", label = mealTitle(MealType.BREAKFAST)) {
                onOpenMeal(MealType.BREAKFAST)
            }
            QuickAction(emoji = "🍱", label = mealTitle(MealType.LUNCH)) {
                onOpenMeal(MealType.LUNCH)
            }
            QuickAction(emoji = "🍲", label = mealTitle(MealType.DINNER)) {
                onOpenMeal(MealType.DINNER)
            }
            QuickAction(emoji = "🍎", label = mealTitle(MealType.SNACK)) {
                onOpenMeal(MealType.SNACK)
            }
            QuickAction(
                emoji = "💧",
                label = stringResource(R.string.diet_water_title),
                onClick = onOpenWater,
            )
            QuickAction(
                emoji = "⚖️",
                label = stringResource(R.string.home_diet_dashboard_record_weight),
                onClick = onAddWeight,
            )
        }
    }
}

@Composable
private fun NutrientRing(
    label: String,
    progress: NutrientProgress,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val currentText = formatMacroGrams(progress.current)
    val goalText = progress.goal?.let { formatMacroGrams(it) } ?: "--"
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 6.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                val topLeft = Offset(inset, inset)
                drawArc(
                    color = color.copy(alpha = 0.18f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                if (progress.fraction > 0f) {
                    drawArc(
                        color = color,
                        startAngle = -90f,
                        sweepAngle = 360f * progress.fraction,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
            }
            Text(
                text = currentText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurface,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "$currentText / $goalText",
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = "${progress.percent}%",
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun RowScope.QuickAction(
    emoji: String,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = emoji, fontSize = 20.sp, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
