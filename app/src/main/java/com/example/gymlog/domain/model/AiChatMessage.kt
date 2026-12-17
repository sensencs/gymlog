package com.example.gymlog.domain.model

enum class AiChatRole(val wireName: String) {
    SYSTEM("system"),
    USER("user"),
    ASSISTANT("assistant"),
}

data class AiChatMessage(
    val role: AiChatRole,
    val content: String,
)

data class ChatUiMessage(
    val id: Long,
    val role: AiChatRole,
    val content: String,
    val planSyncAvailable: Boolean = false,
    val planParseWarning: Boolean = false,
)
