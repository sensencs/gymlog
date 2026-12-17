package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.AiChatMessage
import com.example.gymlog.domain.model.AiChatRole
import com.example.gymlog.domain.model.AiConfig
import com.example.gymlog.domain.repository.AiChatRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class SendAiChatUseCaseTest {
    @Test
    fun sendsSystemContextThenVisibleHistoryThenUserMessage() {
        var captured: List<AiChatMessage> = emptyList()
        val repository = object : AiChatRepository {
            override suspend fun chat(messages: List<AiChatMessage>, config: AiConfig): String {
                captured = messages
                return "建议略增加卧推强度。\n## 计划调整数据\n```csv\ndate,exercise,sets,reps,weight\n2026-12-18,杠铃卧推,4,8,60kg\n```"
            }
        }
        val useCase = SendAiChatUseCase(repository)
        val history = listOf(
            AiChatMessage(AiChatRole.USER, "分析最近训练"),
            AiChatMessage(AiChatRole.ASSISTANT, "最近完成率不错。"),
        )
        val reply = runBlocking {
            useCase(
                systemContext = "系统上下文：训练数据 + 计划数据块输出要求",
                history = history,
                userMessage = "调整下周计划",
                config = AiConfig("https://api.example.com/v1", "key", "model"),
            )
        }
        assertEquals(4, captured.size)
        assertEquals(AiChatRole.SYSTEM, captured[0].role)
        assertEquals(history[0], captured[1])
        assertEquals(history[1], captured[2])
        assertEquals(AiChatRole.USER, captured[3].role)
        assertEquals("调整下周计划", captured[3].content)
        assertEquals(true, reply.contains("计划"))
    }
}
