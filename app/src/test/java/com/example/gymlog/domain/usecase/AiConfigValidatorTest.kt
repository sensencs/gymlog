package com.example.gymlog.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiConfigValidatorTest {
    @Test
    fun acceptsHttpBaseUrlModelAndOptionalApiKey() {
        val result = AiConfigValidator.validate(
            baseUrl = " https://api.openai.com/v1/ ",
            apiKey = " sk-test ",
            model = " gpt-4o-mini ",
        )
        assertTrue(result.isValid)
        assertEquals("https://api.openai.com/v1", result.config?.baseUrl)
        assertEquals("sk-test", result.config?.apiKey)
        assertEquals("gpt-4o-mini", result.config?.model)

        val local = AiConfigValidator.validate("http://127.0.0.1:11434/v1", "", "qwen")
        assertTrue(local.isValid)
        assertEquals("", local.config?.apiKey)
    }

    @Test
    fun invalidUrlAndMissingModelGiveFieldErrors() {
        val missing = AiConfigValidator.validate("", "key", "")
        assertFalse(missing.isValid)
        assertNull(missing.config)
        assertTrue(missing.errors.baseUrl!!.contains("Base URL"))
        assertTrue(missing.errors.model!!.contains("模型"))

        val badScheme = AiConfigValidator.validate("ftp://example.com/v1", "key", "gpt")
        assertFalse(badScheme.isValid)
        assertTrue(badScheme.errors.baseUrl!!.contains("http://"))
        assertNull(badScheme.errors.model)
    }
}
