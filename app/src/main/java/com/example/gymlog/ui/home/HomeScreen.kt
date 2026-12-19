package com.example.gymlog.ui.home

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.example.gymlog.ui.components.DragAxis
import com.example.gymlog.ui.components.DragReorderState
import com.example.gymlog.ui.components.dragReorderItem
import com.example.gymlog.ui.components.normalizeOrder
import com.example.gymlog.ui.components.rememberDragDisplayOrder
import com.example.gymlog.ui.aerobic.AerobicRecordDialogHost
import com.example.gymlog.ui.aerobic.AerobicRecordViewModel
import com.example.gymlog.ui.weight.HomeWeightCard
import com.example.gymlog.ui.weight.WeightFormDialog
import com.example.gymlog.ui.weight.WeightViewModel
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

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

    val dragState = remember { DragReorderState<HomeTile>(DragAxis.VERTICAL) }
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    // 始终按 HomeTile 全量清单渲染，顺序只决定先后：缺失 ID 自动追加到末尾，绝不丢项。
    val persistedOrder = remember(uiState.tileOrder) {
        normalizeOrder(HomeTile.DEFAULT_ORDER, uiState.tileOrder)
    }
    val displayTiles = rememberDragDisplayOrder(dragState, persistedOrder)
    val tileSpacingPx = with(density) { 16.dp.toPx() }
    val edgeThresholdPx = with(density) { 88.dp.toPx() }
    val scrollStepPx = with(density) { 12.dp.toPx() }
    var viewportTopPx by remember { mutableFloatStateOf(0f) }
    var viewportBottomPx by remember { mutableFloatStateOf(0f) }

    // 长按拖拽结束后短暂抑制点击，确保松手不会误触卡片或内部按钮。
    LaunchedEffect(dragState.draggingKey, dragState.suppressClickKey) {
        val suppressed = dragState.suppressClickKey
        if (suppressed != null && dragState.draggingKey == null) {
            delay(350)
            dragState.clearClickSuppression(suppressed)
        }
    }

    // 拖到列表视口上下边缘时限速自动滚动（约 12dp/帧）；滚动量补偿进累计偏移，卡片保持跟手且不会“自己跑”。
    LaunchedEffect(dragState.draggingKey) {
        val draggingKey = dragState.draggingKey ?: return@LaunchedEffect
        while (dragState.draggingKey == draggingKey) {
            val pointerY = dragState.pointerMainAxisPx
            val hasViewport = viewportBottomPx > viewportTopPx
            val delta = when {
                hasViewport && pointerY < viewportTopPx + edgeThresholdPx -> -scrollStepPx
                hasViewport && pointerY > viewportBottomPx - edgeThresholdPx -> scrollStepPx
                else -> 0f
            }
            if (delta == 0f) {
                delay(16)
            } else {
                val consumed = scrollState.scrollBy(delta)
                if (consumed != 0f) dragState.onContainerScrolled(consumed)
                delay(16)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .onGloballyPositioned { coordinates ->
                    val position = coordinates.positionInRoot()
                    viewportTopPx = position.y
                    viewportBottomPx = position.y + coordinates.size.height
                },
        ) {
            // 非虚拟化 Column + verticalScroll：所有磁贴始终参与组合（不会被回收），高度全部实际测量，
            // 拖拽期间长按手势不会因为槽位滚出 LazyColumn 视口而被取消。
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState, enabled = dragState.draggingKey == null)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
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
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.home_open_settings),
                        )
                    }
                }

                displayTiles.forEachIndexed { index, tile ->
                    key(tile) {
                        val isDragging = dragState.draggingKey == tile
                        val tileShape = RoundedCornerShape(20.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .dragReorderItem(
                                    key = tile,
                                    state = dragState,
                                    items = displayTiles,
                                    index = index,
                                    spacingPx = tileSpacingPx,
                                    longPressMillis = 420L,
                                    scaleWhileDragging = 1.02f,
                                    shadowElevationWhileDragging = 18f,
                                    shape = tileShape,
                                    onLongPressStart = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onCommit = viewModel::reorderHomeTiles,
                                )
                                .border(
                                    width = if (isDragging) 2.dp else 0.dp,
                                    color = if (isDragging) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                    } else {
                                        Color.Transparent
                                    },
                                    shape = tileShape,
                                ),
                        ) {
                            HomeTileHost(
                                tile = tile,
                                uiState = uiState,
                                achievementUiState = achievementUiState,
                                weightUiState = weightUiState,
                                clickBlocked = dragState.isClickSuppressed(tile),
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
                    }
                }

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
            chartGesturesEnabled = !clickBlocked,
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
