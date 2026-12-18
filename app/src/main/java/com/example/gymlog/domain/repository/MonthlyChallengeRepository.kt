package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.MonthlyChallenge
import com.example.gymlog.domain.model.MonthlyChallengeCompletion
import kotlinx.coroutines.flow.Flow

interface MonthlyChallengeRepository {
    fun observeChallenges(): Flow<List<MonthlyChallenge>>

    suspend fun getByMonthKey(monthKey: String): MonthlyChallenge?

    /** 唯一月份约束 + INSERT OR IGNORE；已存在时返回库中原记录，保证同月挑战不会重复生成。 */
    suspend fun insertIfAbsent(challenge: MonthlyChallenge): MonthlyChallenge

    /**
     * 仅当该月挑战尚未完成时写入 completed=true 与首次完成时间；
     * 已完成后再次调用不改写 completedAt，返回库中当前记录。
     */
    suspend fun completeOnce(monthKey: String, completedAt: Long): MonthlyChallengeCompletion?
}
