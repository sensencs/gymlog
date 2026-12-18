package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MonthlyChallengeDao {
    @Query("SELECT * FROM monthly_challenge ORDER BY monthKey DESC")
    fun observeAll(): Flow<List<MonthlyChallengeEntity>>

    @Query("SELECT * FROM monthly_challenge WHERE monthKey = :monthKey LIMIT 1")
    suspend fun getByMonthKey(monthKey: String): MonthlyChallengeEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: MonthlyChallengeEntity): Long
}
