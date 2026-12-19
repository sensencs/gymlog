package com.example.gymlog.ui.home

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.gymlog.R
import com.example.gymlog.data.GymLogSettings
import com.example.gymlog.data.HomeImageStore
import com.example.gymlog.domain.model.HomeTile
import com.example.gymlog.domain.model.MealType
import com.example.gymlog.ui.achievements.AchievementViewModel
import com.example.gymlog.ui.achievements.AchievementWallCategory
import com.example.gymlog.ui.calendar.formatAmount
import com.example.gymlog.ui.components.SortModeBar
import com.example.gymlog.ui.components.SortMoveButtons
import com.example.gymlog.ui.components.rememberSortModeState
import com.example.gymlog.ui.components.sortModeLongPress
import com.example.gymlog.ui.aerobic.AerobicRecordDialogHost
import com.example.gymlog.ui.aerobic.AerobicRecordViewModel
import com.example.gymlog.ui.weight.HomeWeightCard
import com.example.gymlog.ui.weight.WeightFormDialog
import com.example.gymlog.ui.weight.WeightViewModel
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val HOME_TILE_KEY_PREFIX = "home-tile:"

private fun HomeTile.lazyListKey(): String = HOME_TILE_KEY_PREFIX + name

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    onOpenTodayWorkout: () -> Unit,
    onStartTodayWorkout: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDiet: () -> Unit,
    onOpenDietMeal: (MealType) -> Unit = {},
    onOpenDietSearch: () -> Unit = {},
    onOpenWeightHistory: () -> Unit = {},
    onOpenAchievements: (AchievementWallCategory) -> Unit = {},
    achievementViewModel: AchievementViewModel = viewModel(),
    viewModel: HomeViewModel = viewModel(),
    weightViewModel: WeightViewModel = viewModel(),
    aerobicViewModel: AerobicRecordViewModel = viewModel(key = "home-aerobic-record"),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val weightUiState by weightViewModel.uiState.collectAsStateWithLifecycle()
    val aerobicUiState by aerobicViewModel.uiState.collectAsStateWithLifecycle()
    val achievementUiState by achievementViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var homeImagePath by remember { mutableStateOf(GymLogSettings.homeImagePath(context)) }
    var isImporting by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { achievementViewModel.refresh() }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null && !isImporting) {
            scope.launch {
                isImporting = true
                val result = withContext(Dispatchers.IO) {
                    HomeImageStore.importFromUri(context, uri)
                }
                isImporting = false
                result.onSuccess { saved ->
                    homeImagePath = saved.absolutePath
                    Toast.makeText(context, R.string.home_image_changed, Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, R.string.home_image_change_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    val sortState = rememberSortModeState<HomeTile>()
    // 排序模式显示草稿顺序；普通模式显示持久化顺序（始终是包含全部磁贴的完整清单）。
    val displayTiles = if (sortState.active) {
        sortState.displayOrder(HomeTile.DEFAULT_ORDER)
    } else {
        uiState.tileOrder
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (sortState.active) {
            SortModeBar(
                hint = stringResource(R.string.home_tile_sort_hint),
                onSave = {
                    sortState.finish(HomeTile.DEFAULT_ORDER)?.let(viewModel::reorderHomeTiles)
                },
                onCancel = { sortState.cancel() },
            )
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "home-header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.home_title),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (!sortState.active) {
                        TextButton(
                            onClick = {
                                sortState.enter(uiState.tileOrder, HomeTile.DEFAULT_ORDER)
                            },
                        ) {
                            Text(stringResource(R.string.home_tile_sort_entry))
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.home_open_settings),
                        )
                    }
                }
            }

            items(
                items = displayTiles,
                key = { it.lazyListKey() },
            ) { tile ->
                val index = displayTiles.indexOf(tile)
                val tileShape = RoundedCornerShape(20.dp)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .sortModeLongPress(enabled = !sortState.active) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                sortState.enter(uiState.tileOrder, HomeTile.DEFAULT_ORDER)
                            }
                            .then(
                                if (sortState.active) {
                                    Modifier.border(
                                        width = 2.dp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                        shape = tileShape,
                                    )
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        HomeTileHost(
                            tile = tile,
                            uiState = uiState,
                            achievementUiState = achievementUiState,
                            weightUiState = weightUiState,
                            clickBlocked = sortState.active,
                            onOpenTodayWorkout = onOpenTodayWorkout,
                            onStartTodayWorkout = onStartTodayWorkout,
                            onOpenMonthlyChallenge = {
                                onOpenAchievements(AchievementWallCategory.MONTHLY_CHALLENGE)
                            },
                            onOpenAchievementSummary = {
                                onOpenAchievements(AchievementWallCategory.ALL)
                            },
                            onOpenDiet = onOpenDiet,
                            onOpenDietMeal = onOpenDietMeal,
                            onOpenDietSearch = onOpenDietSearch,
                            onEditDietGoals = { viewModel.openDietGoalEditor() },
                            onOpenAerobic = { aerobicViewModel.openForDate(LocalDate.now()) },
                            onAddWeight = { weightViewModel.openAddForm(LocalDate.now()) },
                            onOpenWeightHistory = onOpenWeightHistory,
                        )
                    }
                    if (sortState.active) {
                        SortMoveButtons(
                            canPrevious = index > 0,
                            canNext = index < displayTiles.lastIndex,
                            previousDescription = stringResource(R.string.home_tile_move_up),
                            nextDescription = stringResource(R.string.home_tile_move_down),
                            onMovePrevious = {
                                sortState.move(tile, -1, HomeTile.DEFAULT_ORDER)
                            },
                            onMoveNext = {
                                sortState.move(tile, +1, HomeTile.DEFAULT_ORDER)
                            },
                            modifier = Modifier.align(Alignment.End),
                        )
                    }
                }
            }

            item(key = "home-image-section") {
                HomeImageSection(
                    homeImagePath = homeImagePath,
                    isImporting = isImporting,
                    onPickImage = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    weightUiState.form?.let { form ->
        WeightFormDialog(
            form = form,
            error = weightUiState.formError,
            onDateChange = weightViewModel::updateDate,
            onWeightChange = weightViewModel::updateWeight,
            onNoteChange = weightViewModel::updateNote,
            onSave = { weightViewModel.saveForm() },
            onDismiss = weightViewModel::dismissForm,
        )
    }
    uiState.dietGoalEditor?.let { editor ->
        DietGoalsDialog(
            editor = editor,
            onValueChange = viewModel::updateDietGoalInput,
            onSave = viewModel::saveDietGoals,
            onDismiss = viewModel::dismissDietGoalEditor,
        )
    }
    AerobicRecordDialogHost(
        uiState = aerobicUiState,
        viewModel = aerobicViewModel,
    )
}

/**
 * 主页所有磁贴的唯一宿主：按 HomeTile 只决定内容类型，不包含任何排序手势或排序状态。
 * 点击统一经过 clickBlocked 检查，长按/拖拽后不会误跳转。
 */
@Composable
private fun HomeTileHost(
    tile: HomeTile,
    uiState: HomeUiState,
    achievementUiState: com.example.gymlog.ui.achievements.AchievementUiState,
    weightUiState: com.example.gymlog.ui.weight.WeightUiState,
    clickBlocked: Boolean,
    onOpenTodayWorkout: () -> Unit,
    onStartTodayWorkout: () -> Unit,
    onOpenMonthlyChallenge: () -> Unit,
    onOpenAchievementSummary: () -> Unit,
    onOpenDiet: () -> Unit,
    onOpenDietMeal: (MealType) -> Unit,
    onOpenDietSearch: () -> Unit,
    onEditDietGoals: () -> Unit,
    onOpenAerobic: () -> Unit,
    onAddWeight: () -> Unit,
    onOpenWeightHistory: () -> Unit,
) {
    val guard: (() -> Unit) -> () -> Unit = remember(clickBlocked) {
        { action: () -> Unit -> { if (!clickBlocked) action() } }
    }
    when (tile) {
        HomeTile.TODAY_WORKOUT -> TodayWorkoutCard(
            uiState = uiState,
            onOpenTodayWorkout = guard(onOpenTodayWorkout),
            onStartTodayWorkout = guard(onStartTodayWorkout),
        )

        HomeTile.MONTHLY_CHALLENGE -> MonthlyChallengeHomeCard(
            challenge = achievementUiState.monthlyChallenge,
            onClick = guard(onOpenMonthlyChallenge),
        )

        HomeTile.ACHIEVEMENT_SUMMARY -> AchievementSummaryHomeCard(
            uiState = achievementUiState,
            onClick = guard(onOpenAchievementSummary),
        )

        HomeTile.DIET -> HomeDietDashboardCard(
            dashboard = uiState.dietDashboard,
            onOpenDiet = guard(onOpenDiet),
            onEditGoals = guard(onEditDietGoals),
            onSearchFood = guard(onOpenDietSearch),
            onOpenMeal = { meal -> guard { onOpenDietMeal(meal) }() },
            onOpenWater = guard(onOpenDiet),
            onAddWeight = guard(onAddWeight),
        )

        HomeTile.AEROBIC -> HomeTileCard(onClick = guard(onOpenAerobic)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_aerobic_entry_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.home_aerobic_entry_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = stringResource(R.string.home_aerobic_entry_title),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }

        HomeTile.WEIGHT -> HomeWeightCard(
            uiState = weightUiState,
            onAdd = guard(onAddWeight),
            onOpenAllRecords = guard(onOpenWeightHistory),
        )
    }
}

@Composable
private fun TodayWorkoutCard(
    uiState: HomeUiState,
    onOpenTodayWorkout: () -> Unit,
    onStartTodayWorkout: () -> Unit,
) {
    HomeTileCard(onClick = onOpenTodayWorkout) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.home_today_section),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = stringResource(R.string.home_open_today),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = uiState.todayTitle?.takeIf { it.isNotBlank() }
                ?: stringResource(R.string.home_no_training_today),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (uiState.hasRecords) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (uiState.hasRecords) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HomeTileMetric(
                    label = stringResource(R.string.home_tile_duration),
                    value = formatWorkoutDuration(uiState.totalDurationMillis),
                    modifier = Modifier.weight(1f),
                )
                HomeTileMetric(
                    label = stringResource(R.string.home_tile_done_sets),
                    value = "${uiState.doneSets}/${uiState.totalSets} 组",
                    modifier = Modifier.weight(1f),
                )
                HomeTileMetric(
                    label = stringResource(R.string.home_tile_progress),
                    value = "${uiState.progressPercent}%",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { uiState.progressPercent.coerceIn(0, 100) / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        } else {
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.home_no_training_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onStartTodayWorkout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
            ) {
                Text(stringResource(R.string.home_start_today))
            }
        }
    }
}

@Composable
private fun HomeImageSection(
    homeImagePath: String?,
    isImporting: Boolean,
    onPickImage: () -> Unit,
) {
    val context = LocalContext.current
    val selectedFile = remember(homeImagePath) {
        homeImagePath?.let { File(it) }?.takeIf { it.isFile && it.length() > 0L }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.home_image_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(R.string.home_image_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1080f / 1191f)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            if (selectedFile != null) {
                val imageRequest = remember(selectedFile.absolutePath, selectedFile.lastModified()) {
                    ImageRequest.Builder(context)
                        .data(selectedFile)
                        .crossfade(true)
                        .build()
                }
                AsyncImage(
                    model = imageRequest,
                    contentDescription = stringResource(R.string.home_image_selected_desc),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Image(
                    painter = painterResource(R.drawable.home_default_cat),
                    contentDescription = stringResource(R.string.home_image_default_desc),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (isImporting) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            FilledTonalButton(
                onClick = onPickImage,
                enabled = !isImporting,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.home_change_image))
            }
        }
    }
}
