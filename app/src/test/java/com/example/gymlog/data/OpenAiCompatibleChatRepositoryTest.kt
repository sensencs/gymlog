package com.example.gymlog.data

import org.junit.Assert.assertEquals
import org.junit.Test

class OpenAiCompatibleChatRepositoryTest {
    @Test
    fun baseUrlGetsChatCompletionsPathOnlyOnce() {
        assertEquals(
            "https://api.openai.com/v1/chat/completions",
            chatCompletionsUrl("https://api.openai.com/v1/"),
        )
        assertEquals(
            "https://api.deepseek.com/chat/completions",
            chatCompletionsUrl("https://api.deepseek.com"),
        )
        assertEquals(
            "http://127.0.0.1:11434/v1/chat/completions",
            chatCompletionsUrl("http://127.0.0.1:11434/v1/chat/completions"),
        )
    }
}
