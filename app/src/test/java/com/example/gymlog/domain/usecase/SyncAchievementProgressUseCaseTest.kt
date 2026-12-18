package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.AchievementEvent
import com.example.gymlog.domain.model.AchievementStats
import com.example.gymlog.domain.model.UnlockedAchievement
import com.example.gymlog.domain.repository.AchievementRepository
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncAchievementProgressUseCaseTest {
    private val rows = MutableStateFlow<Map<String, UnlockedAchievement>>(emptyMap())
    private val calls = mutableListOf<String>()
    private var nextId = 1L
    private val repository = object : AchievementRepository {
        override fun observeUnlocked(): Flow<List<UnlockedAchievement>> =
            MutableStateFlow(rows.value.values.toList())

        override suspend fun getUnlocked(achievementId: String): UnlockedAchievement? =
            rows.value[achievementId]

        override suspend fun recordUnlock(
            achievementId: String,
            level: Int,
            snapshotValue: Double,
            timestamp: Long,
        ): Boolean {
            calls += achievementId
            val existing = rows.value[achievementId]
            if (existing == null) {
                rows.value = rows.value + (
                    achievementId to UnlockedAchievement(
                        id = nextId++,
                        achievementId = achievementId,
                        level = level,
                        unlockedAt = timestamp,
                        snapshotValue = snapshotValue,
                    )
                    )
                return true
            }
            if (level > existing.level || (level == existing.level && snapshotValue > existing.snapshotValue)) {
                rows.value = rows.value + (
                    achievementId to existing.copy(level = level, snapshotValue = snapshotValue)
                    )
                return true
            }
            return false
        }
    }
    private var clock = 1_000L
    private val eventBus = AchievementEventBus()
    private val useCase = SyncAchievementProgressUseCase(
        repository = repository,
        eventBus = eventBus,
        now = { clock },
    )

    @Test
    fun newUnlockLevelUpAndNoChangeEmitExactlyOneEventPerWrite() = runBlocking {
        val events = mutableListOf<AchievementEvent>()
        val collector = launch(start = CoroutineStart.UNDISPATCHED) { eventBus.events.collect { events += it } }
        try {
            val first = useCase(AchievementStats(longestTrainingStreakDays = 8))
            yield()
            val streak = first.single { it.definition.id == "training_streak_days" }
            assertEquals(2, streak.currentLevel)
            assertTrue(streak.isUnlocked)
            assertEquals(1_000L, streak.unlockedAt)
            assertEquals(1, rows.value.size)
            assertEquals(
                AchievementEvent.AchievementUnlocked(
                    achievementId = "training_streak_days",
                    level = 2,
                    value = 8.0,
                    occurredAt = 1_000L,
                ),
                events.single(),
            )

            val callsAfterFirst = calls.size
            clock = 2_000L
            useCase(AchievementStats(longestTrainingStreakDays = 8))
            yield()
            assertEquals("没有新进度不应写库或发事件", callsAfterFirst, calls.size)
            assertEquals(1, events.size)

            clock = 3_000L
            val upgraded = useCase(AchievementStats(longestTrainingStreakDays = 16))
            yield()
            val streakAfter = upgraded.single { it.definition.id == "training_streak_days" }
            assertEquals(3, streakAfter.currentLevel)
            assertEquals(16.0, streakAfter.currentValue, 0.001)
            assertEquals("升级保留首次解锁时间", 1_000L, streakAfter.unlockedAt)
            assertEquals(1, rows.value.size)
            assertEquals(16.0, rows.value.getValue("training_streak_days").snapshotValue, 0.001)
            assertEquals(
                AchievementEvent.AchievementLeveledUp(
                    achievementId = "training_streak_days",
                    level = 3,
                    value = 16.0,
                    occurredAt = 3_000L,
                ),
                events.last(),
            )
            assertEquals(2, events.size)
        } finally {
            collector.cancel()
        }
    }

    @Test
    fun personalRecordOnlyWritesOnNewBestAndPublishesRecordUpdated() = runBlocking {
        val events = mutableListOf<AchievementEvent>()
        val collector = launch(start = CoroutineStart.UNDISPATCHED) { eventBus.events.collect { events += it } }
        try {
            useCase(AchievementStats(maxDailyWorkingVolumeKg = 1000.0))
            yield()
            assertEquals(1, rows.value.size)
            assertEquals(
                AchievementEvent.AchievementUnlocked(
                    achievementId = "pr_session_volume",
                    level = 1,
                    value = 1000.0,
                    occurredAt = 1_000L,
                ),
                events.single(),
            )
            val callsAfterFirst = calls.size

            clock = 2_000L
            useCase(AchievementStats(maxDailyWorkingVolumeKg = 900.0))
            yield()
            assertEquals(callsAfterFirst, calls.size)
            assertEquals(1, events.size)
            assertEquals(1000.0, rows.value.getValue("pr_session_volume").snapshotValue, 0.001)

            clock = 3_000L
            useCase(AchievementStats(maxDailyWorkingVolumeKg = 1200.0))
            yield()
            assertEquals(1200.0, rows.value.getValue("pr_session_volume").snapshotValue, 0.001)
            assertEquals(1_000L, rows.value.getValue("pr_session_volume").unlockedAt)
            assertEquals(1, rows.value.getValue("pr_session_volume").level)
            assertEquals(
                AchievementEvent.AchievementRecordUpdated(
                    achievementId = "pr_session_volume",
                    value = 1200.0,
                    occurredAt = 3_000L,
                ),
                events.last(),
            )
            assertEquals(2, events.size)
        } finally {
            collector.cancel()
        }
    }

    @Test
    fun emptyStatsProduceNoWritesAndNoEvents() = runBlocking {
        val events = mutableListOf<AchievementEvent>()
        val collector = launch(start = CoroutineStart.UNDISPATCHED) { eventBus.events.collect { events += it } }
        try {
            val result = useCase(AchievementStats())
            yield()
            assertEquals(32, result.size)
            assertTrue(result.none { it.isUnlocked })
            assertEquals(0, rows.value.size)
            assertEquals(0, calls.size)
            assertEquals(0, events.size)
        } finally {
            collector.cancel()
        }
    }
}
