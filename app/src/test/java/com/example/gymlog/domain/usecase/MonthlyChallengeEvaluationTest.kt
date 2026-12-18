package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.AchievementStats
import com.example.gymlog.domain.model.MonthlyChallenge
import com.example.gymlog.domain.model.MonthlyChallengeCatalog
import com.example.gymlog.domain.model.MonthlyChallengeCompletion
import com.example.gymlog.domain.model.MonthlyChallengeTemplate
import com.example.gymlog.domain.repository.MonthlyChallengeRepository
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MonthlyChallengeEvaluationTest {
    private val rows = mutableMapOf<String, MonthlyChallenge>()
    private var nextId = 1L
    private var completionWrites = 0
    private val repository = object : MonthlyChallengeRepository {
        override fun observeChallenges(): Flow<List<MonthlyChallenge>> =
            MutableStateFlow(rows.values.toList())

        override suspend fun getByMonthKey(monthKey: String): MonthlyChallenge? = rows[monthKey]

        override suspend fun insertIfAbsent(challenge: MonthlyChallenge): MonthlyChallenge {
            rows[challenge.monthKey]?.let { return it }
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
            completionWrites++
            val updated = existing.copy(completed = true, completedAt = completedAt)
            rows[monthKey] = updated
            return MonthlyChallengeCompletion(updated, true)
        }
    }
    private val evaluator = MonthlyChallengeEvaluator()
    private var clock = 1_000L
    private val eventBus = AchievementEventBus()
    private val useCase = EvaluateMonthlyChallengeUseCase(
        repository = repository,
        evaluator = evaluator,
        eventBus = eventBus,
        now = { clock },
    )

    @Test
    fun evaluatorUsesMonthlyValuesAndComputesProgressForAllTemplates() {
        fun template(id: String): MonthlyChallengeTemplate =
            MonthlyChallengeCatalog.byTemplateId.getValue(id)

        fun challenge(t: MonthlyChallengeTemplate) = MonthlyChallenge(
            id = 1L,
            monthKey = "2026-09",
            templateId = t.templateId,
            title = t.title,
            description = t.description,
            targetValue = t.targetValue,
            unit = t.unit,
            emoji = t.emoji,
        )

        val workouts = template("monthly_12_workouts")
        val partial = evaluator.evaluate(
            AchievementStats(totalWorkouts = 100, monthWorkouts = 7),
            challenge(workouts),
        )
        assertEquals(7.0, partial.currentValue, 0.001)
        assertEquals(12.0, partial.targetValue, 0.001)
        assertEquals(7f / 12f, partial.progress, 0.001f)
        assertFalse(partial.completed)
        assertNull(partial.completedAt)
        assertTrue(evaluator.evaluate(AchievementStats(monthWorkouts = 12), challenge(workouts)).completed)

        val volume = template("monthly_50t_volume")
        val volumePartial = evaluator.evaluate(
            AchievementStats(totalWorkingVolumeKg = 100_000.0, monthWorkingVolumeKg = 25_000.0),
            challenge(volume),
        )
        assertEquals(25.0, volumePartial.currentValue, 0.001)
        assertEquals(50.0, volumePartial.targetValue, 0.001)
        assertEquals(0.5f, volumePartial.progress, 0.001f)
        assertFalse(volumePartial.completed)
        assertTrue(
            evaluator.evaluate(AchievementStats(monthWorkingVolumeKg = 50_000.0), challenge(volume)).completed,
        )

        val water = template("monthly_15_water_goal_days")
        assertEquals(
            15.0,
            evaluator.evaluate(AchievementStats(monthWaterGoalDays = 15), challenge(water)).currentValue,
            0.001,
        )
        assertTrue(evaluator.evaluate(AchievementStats(monthWaterGoalDays = 15), challenge(water)).completed)

        val diet = template("monthly_20_diet_days")
        assertEquals(
            0.5f,
            evaluator.evaluate(AchievementStats(monthDietLoggedDays = 10), challenge(diet)).progress,
            0.001f,
        )
        assertTrue(evaluator.evaluate(AchievementStats(monthDietLoggedDays = 20), challenge(diet)).completed)

        val hard = template("monthly_3_warmup_drop_workouts")
        val hardPartial = evaluator.evaluate(
            AchievementStats(monthWarmupDropWorkoutCount = 2),
            challenge(hard),
        )
        assertEquals(2.0, hardPartial.currentValue, 0.001)
        assertFalse(hardPartial.completed)
        assertTrue(
            evaluator.evaluate(AchievementStats(monthWarmupDropWorkoutCount = 3), challenge(hard)).completed,
        )
    }

    @Test
    fun firstCheckGeneratesStableChallengeAndReportsIncompleteProgress() = runBlocking {
        val events = mutableListOf<com.example.gymlog.domain.model.AchievementEvent>()
        val collector = launch(start = CoroutineStart.UNDISPATCHED) { eventBus.events.collect { events += it } }
        try {
            val stats = AchievementStats(monthWorkouts = 6)
            val first = useCase("2026-09", stats)
            yield()
            assertNotNull(first)
            assertEquals("monthly_12_workouts", first!!.challenge.templateId)
            assertEquals(6.0, first.currentValue, 0.001)
            assertEquals(12.0, first.targetValue, 0.001)
            assertEquals(0.5f, first.progress, 0.001f)
            assertFalse(first.completed)
            assertNull(first.completedAt)
            assertFalse(first.challenge.completed)
            assertEquals(1, rows.size)
            assertEquals(1L, first.challenge.id)
            assertTrue(events.isEmpty())

            clock = 2_000L
            val second = useCase("2026-09", stats)
            yield()
            assertEquals(first.challenge, second!!.challenge)
            assertEquals(1, rows.size)
            assertEquals(0, completionWrites)
            assertTrue(events.isEmpty())
        } finally {
            collector.cancel()
        }
    }

    @Test
    fun completionIsPersistedOnlyOnceAndEmitsSingleEvent() = runBlocking {
        val events = mutableListOf<com.example.gymlog.domain.model.AchievementEvent>()
        val collector = launch(start = CoroutineStart.UNDISPATCHED) { eventBus.events.collect { events += it } }
        try {
            val completed = useCase("2026-09", AchievementStats(monthWorkouts = 12))
            yield()
            assertNotNull(completed)
            assertTrue(completed!!.completed)
            assertEquals(1_000L, completed.completedAt)
            assertEquals(1, completionWrites)
            assertTrue(rows.getValue("2026-09").completed)
            assertEquals(1_000L, rows.getValue("2026-09").completedAt)
            assertEquals(
                com.example.gymlog.domain.model.AchievementEvent.MonthlyChallengeCompleted(
                    monthKey = "2026-09",
                    templateId = "monthly_12_workouts",
                    occurredAt = 1_000L,
                ),
                events.single(),
            )

            clock = 5_000L
            val again = useCase("2026-09", AchievementStats(monthWorkouts = 20))
            yield()
            assertTrue(again!!.completed)
            assertEquals("首次完成时间不被覆盖", 1_000L, again.completedAt)
            assertEquals(1, completionWrites)
            assertEquals(1, events.size)
            assertEquals(1, rows.size)

            val regressed = useCase("2026-09", AchievementStats(monthWorkouts = 0))
            yield()
            assertTrue("已完成挑战不会因后续当月无记录而回退", regressed!!.completed)
            assertEquals(1_000L, regressed.completedAt)
            assertEquals(1, completionWrites)
            assertEquals(1, events.size)
        } finally {
            collector.cancel()
        }
    }

    @Test
    fun invalidMonthDoesNotCreateChallengeOrEvent() = runBlocking {
        val events = mutableListOf<com.example.gymlog.domain.model.AchievementEvent>()
        val collector = launch(start = CoroutineStart.UNDISPATCHED) { eventBus.events.collect { events += it } }
        try {
            assertNull(useCase("2026-13", AchievementStats(monthWorkouts = 99)))
            yield()
            assertTrue(rows.isEmpty())
            assertEquals(0, completionWrites)
            assertTrue(events.isEmpty())
        } finally {
            collector.cancel()
        }
    }
}
