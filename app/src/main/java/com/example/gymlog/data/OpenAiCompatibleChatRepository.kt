package com.example.gymlog.data

import com.example.gymlog.domain.model.AiChatMessage
import com.example.gymlog.domain.model.AiConfig
import com.example.gymlog.domain.repository.AiChatRepository
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONArray
import org.json.JSONObject

class AiChatException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * OpenAI 兼容 /chat/completions 客户端（纯手动：只在 chat() 被调用时发一次请求）。
 * 使用 HttpURLConnection，不依赖额外网络库；取消协程时主动 disconnect 中断阻塞读取。
 */
class OpenAiCompatibleChatRepository : AiChatRepository {
    override suspend fun chat(messages: List<AiChatMessage>, config: AiConfig): String {
        if (messages.isEmpty()) throw AiChatException("没有可发送的对话内容")
        return suspendCancellableCoroutine { continuation ->
            val connectionRef = AtomicReference<HttpURLConnection?>()
            val worker = Thread({
                try {
                    val result = executeRequest(messages, config) { connectionRef.set(it) }
                    if (continuation.isActive) continuation.resume(result)
                } catch (error: Throwable) {
                    if (continuation.isActive) continuation.resumeWithException(error)
                }
            }, "gymlog-ai-chat").apply {
                isDaemon = true
                start()
            }
            continuation.invokeOnCancellation {
                runCatching { connectionRef.get()?.disconnect() }
                worker.interrupt()
            }
        }
    }

    private fun executeRequest(
        messages: List<AiChatMessage>,
        config: AiConfig,
        onConnection: (HttpURLConnection) -> Unit,
    ): String {
        val url = chatCompletionsUrl(config.baseUrl)
        val connection = try {
            URL(url).openConnection() as? HttpURLConnection
        } catch (error: Exception) {
            throw AiChatException("Base URL 无效：${error.message ?: url}", error)
        } ?: throw AiChatException("仅支持 http/https 的 AI 接口地址")
        onConnection(connection)
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 30_000
            connection.readTimeout = 120_000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("Accept", "application/json")
            if (config.apiKey.isNotBlank()) {
                connection.setRequestProperty("Authorization", "Bearer ${config.apiKey}")
            }
            val body = buildChatRequestBody(config.model, messages)
            connection.outputStream.use { output ->
                output.write(body.toByteArray(Charsets.UTF_8))
            }
            val code = connection.responseCode
            val responseStream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseText = responseStream
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                .orEmpty()
            if (code !in 200..299) {
                val detail = extractChatErrorMessage(responseText) ?: "HTTP $code"
                throw AiChatException("AI 接口请求失败：$detail")
            }
            return parseChatCompletionContent(responseText)
        } catch (error: AiChatException) {
            throw error
        } catch (error: SocketTimeoutException) {
            throw AiChatException("AI 请求超时，请检查网络或稍后重试", error)
        } catch (error: IOException) {
            throw AiChatException("网络连接失败：${error.message ?: "请检查 Base URL 与网络连接"}", error)
        } catch (error: Exception) {
            throw AiChatException("AI 请求失败：${error.message ?: "返回格式异常"}", error)
        } finally {
            runCatching { connection.disconnect() }
        }
    }
}

internal fun chatCompletionsUrl(baseUrl: String): String {
    val trimmed = baseUrl.trim().trimEnd('/')
    return if (trimmed.endsWith("/chat/completions")) trimmed else "$trimmed/chat/completions"
}

internal fun buildChatRequestBody(model: String, messages: List<AiChatMessage>): String {
    val payload = JSONObject()
    payload.put("model", model)
    payload.put("stream", false)
    val array = JSONArray()
    for (message in messages) {
        array.put(
            JSONObject()
                .put("role", message.role.wireName)
                .put("content", message.content),
        )
    }
    payload.put("messages", array)
    return payload.toString()
}

internal fun parseChatCompletionContent(responseBody: String): String {
    val root = try {
        JSONObject(responseBody)
    } catch (error: Exception) {
        throw AiChatException("AI 返回内容不是有效 JSON", error)
    }
    val choices = root.optJSONArray("choices")
        ?: throw AiChatException("AI 返回格式异常：缺少 choices")
    if (choices.length() == 0) throw AiChatException("AI 返回格式异常：choices 为空")
    val message = choices.optJSONObject(0)?.optJSONObject("message")
        ?: throw AiChatException("AI 返回格式异常：缺少 message")
    val contentValue = message.opt("content")
    val content = when (contentValue) {
        is String -> contentValue
        is JSONArray -> buildString {
            for (index in 0 until contentValue.length()) {
                val part = contentValue.optJSONObject(index)
                val text = part?.optString("text").orEmpty()
                if (text.isNotEmpty()) append(text)
            }
        }
        else -> ""
    }
    if (content.isBlank()) throw AiChatException("AI 返回了空内容")
    return content.trim()
}

internal fun extractChatErrorMessage(responseBody: String): String? {
    if (responseBody.isBlank()) return null
    return try {
        val root = JSONObject(responseBody)
        val errorObject = root.optJSONObject("error")
        val nested = errorObject?.optString("message").orEmpty()
        val flat = root.optString("message").orEmpty()
        when {
            nested.isNotBlank() -> nested.take(500)
            flat.isNotBlank() -> flat.take(500)
            else -> responseBody.trim().take(300).takeIf { it.isNotBlank() }
        }
    } catch (_: Exception) {
        responseBody.trim().take(300).takeIf { it.isNotBlank() }
    }
}
