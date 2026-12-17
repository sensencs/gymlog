package com.example.gymlog.domain.repository

import com.example.gymlog.data.local.DayTitleEntity
import kotlinx.coroutines.flow.Flow

interface DayTitleRepository {
    val all: Flow<List<DayTitleEntity>>

    suspend fun upsert(date: Long, title: String)

    suspend fun deleteByDate(date: Long)
}
