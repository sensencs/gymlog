package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.MonthlyChallenge
import kotlinx.coroutines.flow.Flow

interface MonthlyChallengeRepository {
    fun observeChallenges(): Flow<List<MonthlyChallenge>>

    suspend fun getByMonthKey(monthKey: String): MonthlyChallenge?

    /** 唯一月份约束 + INSERT OR IGNORE；已存在时返回库中原记录，保证同月挑战不会重复生成。 */
    suspend fun insertIfAbsent(challenge: MonthlyChallenge): MonthlyChallenge
}
