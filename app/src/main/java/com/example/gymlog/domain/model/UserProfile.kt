package com.example.gymlog.domain.model

data class UserProfile(
    val name: String? = null,
    val age: Int? = null,
    val heightCm: Double? = null,
    val weightKg: Double? = null,
) {
    val isEmpty: Boolean
        get() = name.isNullOrBlank() && age == null && heightCm == null && weightKg == null
}
