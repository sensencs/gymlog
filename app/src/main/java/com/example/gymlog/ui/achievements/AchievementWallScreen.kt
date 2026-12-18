package com.example.gymlog.ui.achievements

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gymlog.R

/**
 * 独立二级页“成就墙”：只读共享 AchievementViewModel.uiState。
 * 不新增底部导航；返回按钮与 SwipeBackContainer 使用同一个 onBack。
 */
@Composable
fun AchievementWallScreen(
    viewModel: AchievementViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val categoryListState = rememberLazyListState()
    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(uiState.selectedCategory) {
        val selectedIndex = AchievementWallCategory.entries.indexOf(uiState.selectedCategory)
        if (selectedIndex >= 0) {
            categoryListState.animateScrollToItem(selectedIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.achievement_wall_back),
                )
            }
            Text(
                text = stringResource(R.string.achievement_wall_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        LazyRow(
            state = categoryListState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(
                items = AchievementWallCategory.entries,
                key = { "category:${it.name}" },
            ) { category ->
                FilterChip(
                    selected = uiState.selectedCategory == category,
                    onClick = { viewModel.selectCategory(category) },
                    label = { Text(categoryLabel(category)) },
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                if (uiState.errorMessage != null) {
                    Text(
                        text = stringResource(R.string.achievement_wall_error),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (uiState.selectedCategory == AchievementWallCategory.MONTHLY_CHALLENGE) {
                    MonthlyChallengeWallList(challenge = uiState.monthlyChallenge)
                } else {
                    AchievementList(items = uiState.visibleItems)
                }
            }
        }
    }
}

@Composable
private fun AchievementList(items: List<AchievementWallItem>) {
    if (items.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.achievement_wall_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(
            items = items,
            key = { "achievement:${it.id}" },
        ) { item ->
            AchievementWallCard(item = item)
        }
    }
}

@Composable
private fun MonthlyChallengeWallList(challenge: MonthlyChallengeUi?) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "monthly-challenge:${challenge?.monthKey ?: "loading"}") {
            if (challenge == null) {
                Text(
                    text = stringResource(R.string.achievement_home_challenge_loading),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                MonthlyChallengeWallCard(challenge = challenge)
            }
        }
    }
}

@Composable
private fun AchievementWallCard(item: AchievementWallItem) {
    val colors = MaterialTheme.colorScheme
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = colors.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            AchievementMedal(
                emoji = item.emoji,
                unlocked = item.isUnlocked,
                currentLevel = item.currentLevel,
                maxLevel = item.maxLevel,
                size = 68.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (item.isUnlocked) colors.onSurface else colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (item.isUnlocked) {
                                R.string.achievement_wall_unlocked
                            } else {
                                R.string.achievement_wall_locked
                            },
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (item.isUnlocked) colors.primary else colors.onSurfaceVariant,
                    )
                }
                if (item.description.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                if (item.analogy.isNotBlank() && item.analogy != item.description) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.analogy,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant.copy(alpha = 0.86f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = item.progressText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (item.isUnlocked) colors.onSurface else colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { item.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (item.isUnlocked) colors.primary else colors.outline,
                    trackColor = colors.surfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (item.isUnlocked && item.unlockedAt != null) {
                        Text(
                            text = stringResource(
                                R.string.achievement_wall_unlocked_date,
                                formatAchievementDate(item.unlockedAt),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.achievement_wall_locked_progress),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyChallengeWallCard(challenge: MonthlyChallengeUi) {
    val colors = MaterialTheme.colorScheme
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = colors.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AchievementMedal(
                    emoji = challenge.emoji,
                    unlocked = challenge.completed,
                    currentLevel = 1,
                    maxLevel = 1,
                    size = 72.dp,
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = challenge.monthLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = challenge.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = challenge.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        R.string.achievement_home_challenge_progress,
                        challenge.currentValueText,
                        challenge.targetValueText,
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Spacer(Modifier.weight(1f))
                if (challenge.completed) {
                    Text(
                        text = stringResource(R.string.achievement_home_challenge_completed),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.achievement_wall_challenge_remaining, challenge.remainingDays),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { challenge.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (challenge.completed) colors.tertiary else colors.primary,
                trackColor = colors.surfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            if (challenge.completed && challenge.completedDateText != null) {
                Text(
                    text = stringResource(
                        R.string.achievement_wall_challenge_completed_date,
                        challenge.completedDateText,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
            }
            if (challenge.rewardText.isNotBlank()) {
                Text(
                    text = stringResource(R.string.achievement_wall_challenge_reward, challenge.rewardText),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun categoryLabel(category: AchievementWallCategory): String = stringResource(
    when (category) {
        AchievementWallCategory.ALL -> R.string.achievement_category_all
        AchievementWallCategory.STREAK -> R.string.achievement_category_streak
        AchievementWallCategory.VOLUME -> R.string.achievement_category_volume
        AchievementWallCategory.STRENGTH -> R.string.achievement_category_strength
        AchievementWallCategory.HABIT -> R.string.achievement_category_habit
        AchievementWallCategory.FUN -> R.string.achievement_category_fun
        AchievementWallCategory.PERSONAL_RECORD -> R.string.achievement_category_personal_record
        AchievementWallCategory.MONTHLY_CHALLENGE -> R.string.achievement_category_monthly_challenge
    },
)
