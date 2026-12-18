package com.example.gymlog.ui.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gymlog.domain.model.ExerciseCategoryFilter

/**
 * 动作库与动作选择器共用的横向分类标签栏。
 * 12 个筛选项来自 ExerciseCategoryFilter，标签与计数均由数据驱动，不写死分类分支。
 */
@Composable
fun ExerciseCategoryChips(
    selected: ExerciseCategoryFilter,
    counts: Map<ExerciseCategoryFilter, Int>,
    onSelect: (ExerciseCategoryFilter) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
    showCounts: Boolean = true,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = ExerciseCategoryFilter.entries,
            key = { category -> "exercise-category-${category.name}" },
        ) { category ->
            FilterChip(
                selected = selected == category,
                onClick = { onSelect(category) },
                label = {
                    Text(
                        if (showCounts) {
                            "${category.displayName} ${counts[category] ?: 0}"
                        } else {
                            category.displayName
                        },
                    )
                },
            )
        }
    }
}
