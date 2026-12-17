package com.example.gymlog.data

import com.example.gymlog.data.local.AiConfigDao
import com.example.gymlog.data.local.AiConfigEntity
import com.example.gymlog.domain.model.AiConfig
import com.example.gymlog.domain.repository.AiConfigRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RoomAiConfigRepository(private val dao: AiConfigDao) : AiConfigRepository {
    override fun observeConfig(): Flow<AiConfig> =
        dao.observeConfig().map { it?.toDomain() ?: AiConfig() }

    override suspend fun getConfig(): AiConfig = withContext(Dispatchers.IO) {
        dao.getConfig()?.toDomain() ?: AiConfig()
    }

    override suspend fun saveConfig(config: AiConfig) = withContext(Dispatchers.IO) {
        dao.upsert(config.toEntity())
    }
}

private fun AiConfigEntity.toDomain(): AiConfig = AiConfig(
    baseUrl = baseUrl,
    apiKey = apiKey,
    model = model,
)

private fun AiConfig.toEntity(): AiConfigEntity = AiConfigEntity(
    id = 1,
    baseUrl = baseUrl.trim(),
    apiKey = apiKey.trim(),
    model = model.trim(),
)
