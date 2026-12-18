package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.UnlockedAchievement
import com.example.gymlog.domain.repository.AchievementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class RecordAchievementProgressUseCaseTest {
    private val rows = linkedMapOf<String, UnlockedAchievement>()
    private var nextId = 1L
    private val repository = object : AchievementRepository {
        override fun observeUnlocked(): Flow<List<UnlockedAchievement>> = flowOf(rows.values.toList())

        override suspend fun getUnlocked(achievementId: String): UnlockedAchievement? = rows[achievementId]

        override suspend fun recordUnlock(
            achievementId: String,
            level: Int,
            snapshotValue: Double,
            timestamp: Long,
        ): Boolean {
            val existing = rows[achievementId]
            if (existing == null) {
                rows[achievementId] = UnlockedAchievement(
                    id = nextId++,
                    achievementId = achievementId,
                    level = level,
                    unlockedAt = timestamp,
                    snapshotValue = snapshotValue,
                )
                return true
            }
            if (level > existing.level || (level == existing.level && snapshotValue > existing.snapshotValue)) {
                rows[achievementId] = existing.copy(level = level, snapshotValue = snapshotValue)
                return true
            }
            return false
        }
    }
    private var clock = 1_000L
    private val useCase = RecordAchievementProgressUseCase(repository, now = { clock })

    @Test
    fun firstUnlockThenHigherLevelUpdatesButKeepsFirstUnlockedAt() = runBlocking {
        assertEquals(AchievementProgressStatus.NOT_REACHED, useCase("training_streak_days", 2.0).status)
        assertEquals(0, rows.size)

        val first = useCase("training_streak_days", 7.0)
        assertEquals(AchievementProgressStatus.UNLOCKED, first.status)
        assertEquals(2, first.unlocked!!.level)
        assertEquals(1_000L, first.unlocked!!.unlockedAt)
        assertEquals(7.0, first.unlocked!!.snapshotValue, 0.001)

        clock = 2_000L
        val lower = useCase("training_streak_days", 6.0)
        assertEquals(AchievementProgressStatus.UNCHANGED, lower.status)
        assertEquals(2, lower.unlocked!!.level)
        assertEquals(1_000L, lower.unlocked!!.unlockedAt)

        clock = 3_000L
        val upgraded = useCase("training_streak_days", 20.0)
        assertEquals(AchievementProgressStatus.LEVELED_UP, upgraded.status)
        assertEquals(3, upgraded.unlocked!!.level)
        assertEquals(20.0, upgraded.unlocked!!.snapshotValue, 0.001)
        assertEquals("首次解锁时间必须保留", 1_000L, upgraded.unlocked!!.unlockedAt)
        assertEquals(1, rows.size)
    }

    @Test
    fun fixedMultiLevelTakesHighestReachedLevelAndRejectsInvalidValues() = runBlocking {
        val volume = useCase("working_volume_tons", 50.5)
        assertEquals(AchievementProgressStatus.UNLOCKED, volume.status)
        assertEquals(6, volume.unlocked!!.level)
        assertEquals(AchievementProgressStatus.NOT_REACHED, useCase("working_volume_tons", -1.0).status)
        assertEquals(AchievementProgressStatus.NOT_REACHED, useCase("working_volume_tons", Double.NaN).status)
        assertEquals("id 不存在不能写库", AchievementProgressStatus.UNKNOWN_ACHIEVEMENT, useCase("missing", 999.0).status)
        assertNull(rows["missing"])
    }

    @Test
    fun personalRecordOnlyUpdatesWhenHigherAndNeverRegresses() = runBlocking {
        val first = useCase("pr_squat_max", 100.0)
        assertEquals(AchievementProgressStatus.UNLOCKED, first.status)
        assertEquals(1, first.unlocked!!.level)
        assertEquals(100.0, first.unlocked!!.snapshotValue, 0.001)

        clock = 2_000L
        val lower = useCase("pr_squat_max", 90.0)
        assertEquals(AchievementProgressStatus.UNCHANGED, lower.status)
        assertEquals(100.0, lower.unlocked!!.snapshotValue, 0.001)

        clock = 3_000L
        val record = useCase("pr_squat_max", 120.0)
        assertEquals(AchievementProgressStatus.RECORD_UPDATED, record.status)
        assertEquals(120.0, record.unlocked!!.snapshotValue, 0.001)
        assertEquals(1_000L, record.unlocked!!.unlockedAt)
        assertEquals(1, record.unlocked!!.level)
        assertFalse(rows["pr_squat_max"]!!.snapshotValue < 120.0)
    }
}
