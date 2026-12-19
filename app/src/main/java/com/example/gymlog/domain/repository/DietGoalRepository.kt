package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.DietGoals
import kotlinx.coroutines.flow.Flow

/** 每日饮食目标（宏量营养 + 饮水）：本地持久化并观察变化。 */
interface DietGoalRepository {
    fun observeGoals(): Flow<DietGoals>

    suspend fun saveGoals(goals: DietGoals)
}
