package com.example.gymlog.domain.model

import java.time.LocalDate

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
    /** 生成这条回复时实际使用的日期范围；计划同步按该范围预览/应用。 */
    val rangeStart: LocalDate? = null,
    val rangeEnd: LocalDate? = null,
)
