package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
abstract class MonthlyChallengeDao {
    @Query("SELECT * FROM monthly_challenge ORDER BY monthKey DESC")
    abstract fun observeAll(): Flow<List<MonthlyChallengeEntity>>

    @Query("SELECT * FROM monthly_challenge WHERE monthKey = :monthKey LIMIT 1")
    abstract suspend fun getByMonthKey(monthKey: String): MonthlyChallengeEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertIgnore(entity: MonthlyChallengeEntity): Long

    @Query(
        """
        UPDATE monthly_challenge
        SET completed = 1, completedAt = :completedAt
        WHERE monthKey = :monthKey AND completed = 0
        """,
    )
    /** 返回受影响行数：仅 completed=0 时更新，故首次写入为 1，重复调用为 0（且保留首次 completedAt）。 */
    abstract suspend fun markCompletedIfNot(monthKey: String, completedAt: Long): Int
}
