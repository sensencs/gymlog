package com.example.gymlog.data

import com.example.gymlog.data.local.MonthlyChallengeDao
import com.example.gymlog.data.local.MonthlyChallengeEntity
import com.example.gymlog.domain.model.MonthlyChallenge
import com.example.gymlog.domain.model.MonthlyChallengeCompletion
import com.example.gymlog.domain.repository.MonthlyChallengeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomMonthlyChallengeRepository(
    private val dao: MonthlyChallengeDao,
) : MonthlyChallengeRepository {
    override fun observeChallenges(): Flow<List<MonthlyChallenge>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getByMonthKey(monthKey: String): MonthlyChallenge? =
        dao.getByMonthKey(monthKey)?.toDomain()

    override suspend fun insertIfAbsent(challenge: MonthlyChallenge): MonthlyChallenge {
        val insertedId = dao.insertIgnore(challenge.toEntity())
        if (insertedId > 0L) return challenge.copy(id = insertedId)
        return dao.getByMonthKey(challenge.monthKey)?.toDomain() ?: challenge
    }

    override suspend fun completeOnce(
        monthKey: String,
        completedAt: Long,
    ): MonthlyChallengeCompletion? {
        val changed = dao.markCompletedIfNot(monthKey, completedAt) > 0
        val challenge = dao.getByMonthKey(monthKey)?.toDomain() ?: return null
        return MonthlyChallengeCompletion(challenge = challenge, newlyCompleted = changed)
    }
}

private fun MonthlyChallengeEntity.toDomain(): MonthlyChallenge = MonthlyChallenge(
    id = id,
    monthKey = monthKey,
    templateId = templateId,
    title = title,
    description = description,
    targetValue = targetValue,
    unit = unit,
    emoji = emoji,
    completed = completed,
    completedAt = completedAt,
)

private fun MonthlyChallenge.toEntity(): MonthlyChallengeEntity = MonthlyChallengeEntity(
    id = 0L,
    monthKey = monthKey,
    templateId = templateId,
    title = title,
    description = description,
    targetValue = targetValue,
    unit = unit,
    emoji = emoji,
    completed = completed,
    completedAt = completedAt,
)
