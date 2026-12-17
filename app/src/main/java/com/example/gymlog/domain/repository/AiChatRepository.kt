package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.AiChatMessage
import com.example.gymlog.domain.model.AiConfig

interface AiChatRepository {
    /** 只能由用户点击发送触发；调用方负责错误提示与取消。 */
    suspend fun chat(messages: List<AiChatMessage>, config: AiConfig): String
}
