package com.example.gymlog.ui.achievements

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.data.GymLogSettings
import com.example.gymlog.domain.model.AchievementCatalog
import com.example.gymlog.domain.model.AchievementEvent
import com.example.gymlog.domain.model.AchievementEventType
import com.example.gymlog.domain.model.MonthlyChallengeCatalog
import com.example.gymlog.domain.usecase.AchievementEvaluator
import com.example.gymlog.domain.usecase.BuildAchievementStatsUseCase
import com.example.gymlog.domain.usecase.EvaluateMonthlyChallengeUseCase
import com.example.gymlog.domain.usecase.MonthlyChallengeEvaluator
import com.example.gymlog.domain.usecase.SyncAchievementProgressUseCase
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 主页成就摘要/本月挑战与成就墙的唯一共享 ViewModel。
 *
 * 只负责编排与 UI 适配：
 * - 统一统计模型来自 BuildAchievementStatsUseCase；
 * - 规则全部来自 AchievementEvaluator / MonthlyChallengeEvaluator；
 * - 写入 Room 只经 SyncAchievementProgressUseCase / EvaluateMonthlyChallengeUseCase；
 * - 数据变化通过现有 Repository Flow 驱动刷新，UI 只读 [uiState]。
 */
class AchievementViewModel(application: Application) : AndroidViewModel(application) {
    private val achievementRepository = GymLogRepositories.achievements(application)
    private val monthlyChallengeRepository = GymLogRepositories.monthlyChallenges(application)
    private val eventRepository = GymLogRepositories.achievementEvents(application)
    private val eventBus = GymLogRepositories.achievementEventBus

    private val workoutRepository = GymLogRepositories.workout(application)
    private val workoutSessionRepository = GymLogRepositories.workoutSessions(application)
    private val dietRepository = GymLogRepositories.diet(application)
    private val waterRepository = GymLogRepositories.water(application)
    private val weightRepository = GymLogRepositories.weight(application)
    private val exerciseRepository = GymLogRepositories.exercise(application)
    private val aerobicTypeRepository = GymLogRepositories.aerobicTypes(application)

    private val achievementEvaluator = AchievementEvaluator()
    private val monthlyChallengeEvaluator = MonthlyChallengeEvaluator()
    private val buildStatsUseCase = BuildAchievementStatsUseCase(
        workoutRepository = workoutRepository,
        workoutSessionRepository = workoutSessionRepository,
        dietRepository = dietRepository,
        waterRepository = waterRepository,
        weightRepository = weightRepository,
        exerciseRepository = exerciseRepository,
        aerobicTypeRepository = aerobicTypeRepository,
        achievementEventRepository = eventRepository,
        waterGoalProvider = { GymLogSettings.waterGoalMl(application) },
    )
    private val syncAchievementUseCase = SyncAchievementProgressUseCase(
        repository = achievementRepository,
        evaluator = achievementEvaluator,
        eventBus = eventBus,
    )
    private val evaluateMonthlyChallengeUseCase = EvaluateMonthlyChallengeUseCase(
        repository = monthlyChallengeRepository,
        evaluator = monthlyChallengeEvaluator,
        eventBus = eventBus,
    )

    private val refreshRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private var nextNotificationId = 1L

    private val _uiState = MutableStateFlow(
        AchievementUiState(
            isLoading = true,
            totalCount = AchievementCatalog.ALL.size,
        ),
    )
    val uiState: StateFlow<AchievementUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            eventBus.events.collect(::onAchievementEvent)
        }
        @OptIn(FlowPreview::class)
        viewModelScope.launch {
            val today = LocalDate.now()
            val triggers = merge(
                workoutRepository.records.map { Unit },
                workoutSessionRepository.sessions.map { Unit },
                dietRepository.observeAll().map { Unit },
                // 应用饮水目标是全局设置；监听全部饮水日期以刷新历史连续达标与当月累计。
                waterRepository.observeDailyTotals(0L, today.toEpochDay()).map { Unit },
                weightRepository.observeAll().map { Unit },
                exerciseRepository.exercises.map { Unit },
                aerobicTypeRepository.observeAll().map { Unit },
                eventRepository.observeCount(AchievementEventType.AI_PLAN_SYNC).map { Unit },
                eventRepository.observeCount(AchievementEventType.CSV_EXPORT).map { Unit },
                refreshRequests.map { Unit },
            )
            triggers.debounce(REFRESH_DEBOUNCE_MS).collect {
                refreshNow()
            }
        }
    }

    /** 主页/成就墙进入前台时显式请求一次刷新（跨日/跨月/目标变化兜底）。 */
    fun refresh() {
        refreshRequests.tryEmit(Unit)
    }

    fun selectCategory(category: AchievementWallCategory) {
        _uiState.update { current ->
            current.copy(
                selectedCategory = category,
                visibleItems = AchievementUiMapper.filterItems(current.allItems, category),
            )
        }
    }

    fun onNotificationShown(id: Long) {
        _uiState.update { current ->
            current.copy(notifications = current.notifications.filterNot { it.id == id })
        }
    }

    private suspend fun refreshNow() {
        try {
            val today = LocalDate.now()
            val stats = buildStatsUseCase(today)
            val achievementEvaluations = syncAchievementUseCase(stats)
            val monthKey = YearMonth.from(today).toString()
            val monthlyEvaluation = evaluateMonthlyChallengeUseCase(monthKey, stats)
            val items = AchievementUiMapper.toWallItems(achievementEvaluations)
            val monthlyUi = monthlyEvaluation?.let {
                AchievementUiMapper.toMonthlyChallenge(it, today)
            }
            _uiState.update { current ->
                current.copy(
                    isLoading = false,
                    unlockedCount = items.count { it.isUnlocked },
                    totalCount = items.size,
                    recentUnlocked = AchievementUiMapper.recentUnlocked(items, limit = 2),
                    monthlyChallenge = monthlyUi,
                    allItems = items,
                    visibleItems = AchievementUiMapper.filterItems(items, current.selectedCategory),
                    errorMessage = null,
                )
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            _uiState.update { current ->
                current.copy(
                    isLoading = false,
                    errorMessage = error.message,
                )
            }
        }
    }

    private fun onAchievementEvent(event: AchievementEvent) {
        val notification = when (event) {
            is AchievementEvent.AchievementUnlocked -> {
                val definition = AchievementCatalog.byId[event.achievementId] ?: return
                AchievementNotification(
                    id = nextNotificationId++,
                    kind = AchievementNotificationKind.UNLOCKED,
                    dedupeKey = "unlocked:${event.achievementId}:${event.level}",
                    title = definition.title,
                    emoji = definition.emoji,
                    level = event.level,
                    value = event.value,
                    unit = definition.unit,
                )
            }

            is AchievementEvent.AchievementLeveledUp -> {
                val definition = AchievementCatalog.byId[event.achievementId] ?: return
                AchievementNotification(
                    id = nextNotificationId++,
                    kind = AchievementNotificationKind.LEVELED_UP,
                    dedupeKey = "leveled_up:${event.achievementId}:${event.level}",
                    title = definition.title,
                    emoji = definition.emoji,
                    level = event.level,
                    value = event.value,
                    unit = definition.unit,
                )
            }

            is AchievementEvent.AchievementRecordUpdated -> {
                val definition = AchievementCatalog.byId[event.achievementId] ?: return
                AchievementNotification(
                    id = nextNotificationId++,
                    kind = AchievementNotificationKind.RECORD_UPDATED,
                    dedupeKey = "record_updated:${event.achievementId}",
                    title = definition.title,
                    emoji = definition.emoji,
                    value = event.value,
                    unit = definition.unit,
                )
            }

            is AchievementEvent.MonthlyChallengeCompleted -> {
                val template = MonthlyChallengeCatalog.byTemplateId[event.templateId] ?: return
                AchievementNotification(
                    id = nextNotificationId++,
                    kind = AchievementNotificationKind.MONTHLY_CHALLENGE_COMPLETED,
                    dedupeKey = "challenge:${event.monthKey}",
                    title = template.title,
                    emoji = template.emoji,
                    detail = template.rewardText,
                    monthKey = event.monthKey,
                )
            }
        }
        _uiState.update { current ->
            if (current.notifications.any { it.dedupeKey == notification.dedupeKey }) {
                current
            } else {
                current.copy(
                    notifications = (current.notifications + notification).takeLast(MAX_NOTIFICATION_QUEUE),
                )
            }
        }
    }

    private companion object {
        const val REFRESH_DEBOUNCE_MS = 250L
        const val MAX_NOTIFICATION_QUEUE = 8
    }
}
