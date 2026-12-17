package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.UserProfile
import com.example.gymlog.domain.repository.UserProfileRepository

class SaveUserProfileUseCase(private val repository: UserProfileRepository) {
    suspend operator fun invoke(profile: UserProfile) = repository.saveProfile(profile)
}
