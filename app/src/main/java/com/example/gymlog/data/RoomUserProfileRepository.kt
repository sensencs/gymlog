package com.example.gymlog.data

import androidx.room.withTransaction
import com.example.gymlog.data.local.GymLogDatabase
import com.example.gymlog.data.local.UserProfileEntity
import com.example.gymlog.domain.model.UserProfile
import com.example.gymlog.domain.repository.UserProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RoomUserProfileRepository(private val database: GymLogDatabase) : UserProfileRepository {
    private val dao = database.userProfileDao()

    override fun observeProfile(): Flow<UserProfile?> =
        dao.observeProfile().map { entity -> entity?.toDomain() }

    override suspend fun getProfile(): UserProfile? = withContext(Dispatchers.IO) {
        dao.getProfile()?.toDomain()
    }

    override suspend fun saveProfile(profile: UserProfile) = withContext(Dispatchers.IO) {
        database.withTransaction {
            dao.upsert(profile.toEntity())
        }
    }
}

private fun UserProfileEntity.toDomain(): UserProfile = UserProfile(
    name = name?.takeIf { it.isNotBlank() },
    age = age,
    heightCm = heightCm,
    weightKg = weightKg,
)

private fun UserProfile.toEntity(): UserProfileEntity = UserProfileEntity(
    id = 1,
    name = name?.trim()?.takeIf { it.isNotEmpty() },
    age = age,
    heightCm = heightCm,
    weightKg = weightKg,
)
