package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.AiConfig
import kotlinx.coroutines.flow.Flow

interface AiConfigRepository {
    fun observeConfig(): Flow<AiConfig>

    suspend fun getConfig(): AiConfig

    suspend fun saveConfig(config: AiConfig)
}
