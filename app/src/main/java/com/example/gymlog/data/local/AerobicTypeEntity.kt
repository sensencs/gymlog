package com.example.gymlog.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** 用户自定义的有氧运动类型；历史 aerobic_record 只保存名称快照，不引用此表。 */
@Entity(
    tableName = "aerobic_type",
    indices = [Index(value = ["name"], unique = true)],
)
data class AerobicTypeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAt: Long,
)

@Dao
interface AerobicTypeDao {
    @Query("SELECT * FROM aerobic_type ORDER BY createdAt ASC, id ASC")
    fun observeAll(): Flow<List<AerobicTypeEntity>>

    @Query("SELECT * FROM aerobic_type ORDER BY createdAt ASC, id ASC")
    suspend fun getAll(): List<AerobicTypeEntity>

    @Query("SELECT * FROM aerobic_type WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AerobicTypeEntity?

    @Insert
    suspend fun insert(type: AerobicTypeEntity): Long

    @Update
    suspend fun update(type: AerobicTypeEntity)

    @Query("DELETE FROM aerobic_type WHERE id = :id")
    suspend fun deleteById(id: Long)
}
