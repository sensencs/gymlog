package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface UserProfileRepository {
    fun observeProfile(): Flow<UserProfile?>

    suspend fun getProfile(): UserProfile?

    suspend fun saveProfile(profile: UserProfile)
}
