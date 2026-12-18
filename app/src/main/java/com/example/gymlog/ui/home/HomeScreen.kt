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
import com.example.gymlog.ui.achievements.AchievementViewModel
import com.example.gymlog.ui.achievements.AchievementWallCategory
import com.example.gymlog.ui.calendar.formatAmount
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
    val density = LocalDensity.current
    val reorderState = remember(listState, viewModel) {
        HomeTileReorderState(listState) { from, target ->
            viewModel.moveHomeTile(from, target)
        }
    }
    val edgeThresholdPx = with(density) { 92.dp.toPx() }
    val scrollStepPx = with(density) { 22.dp.toPx() }

    // 长按/拖拽结束后短暂抑制点击，确保长按松手不会误触发卡片原跳转。
    LaunchedEffect(reorderState.draggingTile, reorderState.suppressClickTile) {
        val suppressed = reorderState.suppressClickTile
        if (suppressed != null && reorderState.draggingTile == null) {
            delay(400)
            reorderState.clearClickSuppression(suppressed)
        }
    }

    // 拖到视口上下边缘附近时自动滚动，保证上下所有磁贴都可拖到。
    LaunchedEffect(reorderState.draggingTile) {
        if (reorderState.draggingTile == null) return@LaunchedEffect
        while (true) {
            val bounds = reorderState.draggedBounds() ?: break
            val layout = listState.layoutInfo
            val topEdge = layout.viewportStartOffset + edgeThresholdPx
            val bottomEdge = layout.viewportEndOffset - edgeThresholdPx
            val delta = when {
                bounds.start < topEdge -> -scrollStepPx
                bounds.endInclusive > bottomEdge -> scrollStepPx
                else -> 0f
            }
            if (delta == 0f) {
                delay(40)
            } else {
                val consumed = listState.scrollBy(delta)
                reorderState.onListScrolled(consumed)
                delay(16)
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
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
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.home_open_settings),
                    )
                }
            }
        }

        items(
            items = uiState.tileOrder,
            key = { it.lazyListKey() },
        ) { tile ->
            val isDragging = reorderState.draggingTile == tile
            val isTarget = reorderState.targetTile == tile && !isDragging
            val tileShape = RoundedCornerShape(20.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .homeTileReorderable(
                        tile = tile,
                        state = reorderState,
                        onLongPress = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                    )
                    .then(
                        if (isTarget) {
                            Modifier.border(
                                width = 2.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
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
                    clickBlocked = reorderState.isClickSuppressed(tile),
                    onOpenTodayWorkout = onOpenTodayWorkout,
                    onStartTodayWorkout = onStartTodayWorkout,
                    onOpenMonthlyChallenge = {
                        onOpenAchievements(AchievementWallCategory.MONTHLY_CHALLENGE)
                    },
                    onOpenAchievementSummary = {
                        onOpenAchievements(AchievementWallCategory.ALL)
                    },
                    onOpenDiet = onOpenDiet,
                    onOpenAerobic = { aerobicViewModel.openForDate(LocalDate.now()) },
                    onAddWeight = { weightViewModel.openAddForm(LocalDate.now()) },
                    onOpenWeightHistory = onOpenWeightHistory,
                )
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

        HomeTile.DIET -> HomeTileCard(onClick = guard(onOpenDiet)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_diet_entry_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.home_diet_entry_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = stringResource(R.string.home_diet_entry_title),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }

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
