package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.AiChatMessage
import com.example.gymlog.domain.model.AiChatRole
import com.example.gymlog.domain.model.AiConfig
import com.example.gymlog.domain.repository.AiChatRepository

class SendAiChatUseCase(private val repository: AiChatRepository) {
    suspend operator fun invoke(
        systemContext: String,
        history: List<AiChatMessage>,
        userMessage: String,
        config: AiConfig,
    ): String {
        val messages = buildList {
            if (systemContext.isNotBlank()) {
                add(AiChatMessage(AiChatRole.SYSTEM, systemContext))
            }
            addAll(history.filter { it.role == AiChatRole.USER || it.role == AiChatRole.ASSISTANT })
            add(AiChatMessage(AiChatRole.USER, userMessage))
        }
        return repository.chat(messages, config)
    }
}
