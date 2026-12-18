package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.AchievementMetric
import com.example.gymlog.domain.model.MonthlyChallenge
import com.example.gymlog.domain.model.MonthlyChallengeCompletion
import com.example.gymlog.domain.model.MonthlyChallengeCatalog
import com.example.gymlog.domain.repository.MonthlyChallengeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class EnsureMonthlyChallengeUseCaseTest {
    private val rows = linkedMapOf<String, MonthlyChallenge>()
    private var nextId = 1L
    private val repository = object : MonthlyChallengeRepository {
        override fun observeChallenges(): Flow<List<MonthlyChallenge>> = flowOf(rows.values.toList())

        override suspend fun getByMonthKey(monthKey: String): MonthlyChallenge? = rows[monthKey]

        override suspend fun insertIfAbsent(challenge: MonthlyChallenge): MonthlyChallenge {
            val existing = rows[challenge.monthKey]
            if (existing != null) return existing
            val inserted = challenge.copy(id = nextId++)
            rows[challenge.monthKey] = inserted
            return inserted
        }

        override suspend fun completeOnce(
            monthKey: String,
            completedAt: Long,
        ): MonthlyChallengeCompletion? {
            val existing = rows[monthKey] ?: return null
            if (existing.completed) return MonthlyChallengeCompletion(existing, false)
            val updated = existing.copy(completed = true, completedAt = completedAt)
            rows[monthKey] = updated
            return MonthlyChallengeCompletion(updated, true)
        }
    }
    private val selector = SelectMonthlyChallengeTemplateUseCase()
    private val useCase = EnsureMonthlyChallengeUseCase(repository, selector)

    @Test
    fun firstCheckCreatesChallengeSnapshotAndRepeatedCheckReturnsSameRow() = runBlocking {
        val first = useCase("2026-12")
        assertNotNull(first)
        val template = selector("2026-12")!!
        assertEquals(1, rows.size)
        assertEquals("2026-12", first!!.monthKey)
        assertEquals(template.templateId, first.templateId)
        assertEquals(template.title, first.title)
        assertEquals(template.description, first.description)
        assertEquals(template.targetValue, first.targetValue, 0.001)
        assertEquals(template.unit, first.unit)
        assertEquals(template.emoji, first.emoji)
        assert(!first.completed)
        assertNull(first.completedAt)

        val second = useCase("2026-12")
        assertEquals(first, second)
        assertEquals(1, rows.size)
    }

    @Test
    fun existingChallengeSnapshotIsNeverOverwritten() = runBlocking {
        val existing = MonthlyChallenge(
            id = 99L,
            monthKey = "2026-12",
            templateId = "historical_snapshot",
            title = "历史快照",
            description = "保留当月首次生成内容",
            targetValue = 7.0,
            unit = "次",
            emoji = "📌",
        )
        rows[existing.monthKey] = existing
        val result = useCase("2026-12")
        assertEquals(existing, result)
        assertEquals(1, rows.size)
    }

    @Test
    fun invalidMonthKeyIsNotPersisted() = runBlocking {
        assertNull(useCase("2026-13"))
        assertNull(useCase("bad"))
        assertEquals(0, rows.size)
    }

    @Test
    fun everyMonthTemplateUsesTheSharedMetricUniverse() {
        val challengeMetrics = MonthlyChallengeCatalog.TEMPLATES.map { it.metric }.toSet()
        assertEquals(
            setOf(
                AchievementMetric.TOTAL_WORKOUTS,
                AchievementMetric.WORKING_SET_VOLUME_TONS,
                AchievementMetric.WATER_GOAL_DAYS,
                AchievementMetric.TOTAL_DIET_LOGGED_DAYS,
                AchievementMetric.WARMUP_AND_DROP_WORKOUT_COUNT,
            ),
            challengeMetrics,
        )
        assert(challengeMetrics.all { metric -> AchievementMetric.entries.contains(metric) })
    }
}
