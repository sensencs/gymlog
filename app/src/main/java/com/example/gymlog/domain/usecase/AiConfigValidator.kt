package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.AiConfig

data class AiConfigErrors(
    val baseUrl: String? = null,
    val model: String? = null,
) {
    val hasErrors: Boolean get() = baseUrl != null || model != null
}

data class AiConfigValidationResult(
    val config: AiConfig? = null,
    val errors: AiConfigErrors = AiConfigErrors(),
) {
    val isValid: Boolean get() = !errors.hasErrors

    val firstError: String?
        get() = errors.baseUrl ?: errors.model
}

/** 校验手动填写的 OpenAI 兼容接口配置；API Key 允许留空（本地兼容服务可能不需要）。 */
object AiConfigValidator {
    fun validate(baseUrl: String, apiKey: String, model: String): AiConfigValidationResult {
        val normalizedUrl = baseUrl.trim().trimEnd('/')
        val baseUrlError = when {
            normalizedUrl.isEmpty() -> "请输入 Base URL"
            !(normalizedUrl.startsWith("http://") || normalizedUrl.startsWith("https://")) ->
                "Base URL 需以 http:// 或 https:// 开头"
            normalizedUrl.length > 500 -> "Base URL 过长"
            else -> null
        }
        val normalizedModel = model.trim()
        val modelError = when {
            normalizedModel.isEmpty() -> "请输入模型名"
            normalizedModel.length > 200 -> "模型名过长"
            else -> null
        }
        val errors = AiConfigErrors(baseUrl = baseUrlError, model = modelError)
        if (errors.hasErrors) return AiConfigValidationResult(errors = errors)
        return AiConfigValidationResult(
            config = AiConfig(
                baseUrl = normalizedUrl,
                apiKey = apiKey.trim(),
                model = normalizedModel,
            ),
        )
    }
}
