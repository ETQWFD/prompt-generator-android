package com.etqwfd.promptgenerator.network

import com.etqwfd.promptgenerator.data.AppConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class ChatTurn(
    val role: String,
    val text: String,
    val imageBase64: String? = null
)

class ArkException(
    override val message: String,
    val retryable: Boolean = false,
    val statusCode: Int? = null
) : Exception(message)

class ArkClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(150, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .callTimeout(240, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    fun streamChat(
        apiKey: String,
        baseUrl: String,
        model: String,
        turns: List<ChatTurn>,
        temperature: Double = 0.7,
        maxTokens: Int = 4096
    ): Flow<String> = flow {
        if (apiKey.isBlank()) throw ArkException(MISSING_KEY_MESSAGE)
        var lastError: ArkException? = null

        for (attempt in 0..2) {
            currentCoroutineContext().ensureActive()
            val request = buildRequest(apiKey, baseUrl, model, turns, true, temperature, maxTokens)
            var attemptEmitted = false
            try {
                executeStream(request) { chunk ->
                    attemptEmitted = true
                    emit(chunk)
                }
                if (!attemptEmitted) {
                    throw ArkException("模型没有返回内容，请稍后重试或更换模型。", retryable = true)
                }
                return@flow
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val mapped = mapException(e)
                lastError = mapped
                if (attemptEmitted || !mapped.retryable || attempt >= 2) throw mapped
                delay(1200L * (attempt + 1))
            }
        }
        throw lastError ?: ArkException("请求失败，请稍后重试。", retryable = true)
    }.flowOn(Dispatchers.IO)

    suspend fun complete(
        apiKey: String,
        baseUrl: String,
        model: String,
        turns: List<ChatTurn>,
        temperature: Double = 0.4,
        maxTokens: Int = 4096
    ): String {
        if (apiKey.isBlank()) throw ArkException(MISSING_KEY_MESSAGE)
        var lastError: ArkException? = null
        for (attempt in 0..2) {
            currentCoroutineContext().ensureActive()
            val request = buildRequest(apiKey, baseUrl, model, turns, false, temperature, maxTokens)
            try {
                return executeComplete(request)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val mapped = mapException(e)
                lastError = mapped
                if (!mapped.retryable || attempt >= 2) throw mapped
                delay(1200L * (attempt + 1))
            }
        }
        throw lastError ?: ArkException("请求失败，请稍后重试。", retryable = true)
    }

    suspend fun verify(apiKey: String, baseUrl: String, model: String): String {
        return complete(
            apiKey = apiKey,
            baseUrl = baseUrl,
            model = model,
            turns = listOf(
                ChatTurn("system", "你是连通性测试助手。只回复：连接成功"),
                ChatTurn("user", "请回复：连接成功")
            ),
            temperature = 0.1,
            maxTokens = 32
        )
    }

    private suspend fun executeComplete(request: Request): String = withContext(Dispatchers.IO) {
        val call = client.newCall(request)
        val handle = currentCoroutineContext()[kotlinx.coroutines.Job]?.invokeOnCompletion { cause ->
            if (cause is CancellationException) call.cancel()
        }
        try {
            call.execute().use { response ->
                val bodyText = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw httpException(response.code, bodyText)
                }
                if (bodyText.isBlank()) throw ArkException("模型返回了空内容，请稍后重试。", retryable = true)
                val root = runCatching { JSONObject(bodyText) }
                    .getOrElse { throw ArkException("返回数据解析失败：${it.message ?: "无法解析 JSON"}", retryable = true) }
                root.optJSONObject("error")?.let { error ->
                    throw ArkException(error.optString("message", "服务返回错误"))
                }
                val choices = root.optJSONArray("choices")
                val first = choices?.optJSONObject(0)
                val content = first?.optJSONObject("message")?.let { message ->
                    if (message.has("content") && !message.isNull("content")) message.optString("content") else ""
                }.orEmpty()
                if (content.isBlank()) {
                    throw ArkException("模型没有返回内容，请稍后重试或更换模型。", retryable = true)
                }
                content.trim()
            }
        } finally {
            handle?.dispose()
        }
    }

    private suspend fun executeStream(request: Request, onChunk: suspend (String) -> Unit) {
        val call = client.newCall(request)
        val handle = currentCoroutineContext()[kotlinx.coroutines.Job]?.invokeOnCompletion { cause ->
            if (cause is CancellationException) call.cancel()
        }
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string().orEmpty()
                    throw httpException(response.code, errorBody)
                }
                val source = response.body?.source()
                    ?: throw ArkException("服务响应为空，请稍后重试。", retryable = true)
                var sawSseData = false
                val rawBuffer = StringBuilder()
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val line = source.readUtf8Line() ?: break
                    if (!line.startsWith("data:")) {
                        if (!sawSseData) rawBuffer.append(line).append('\n')
                        continue
                    }
                    sawSseData = true
                    val payload = line.removePrefix("data:").trim()
                    if (payload == "[DONE]") return
                    if (payload.isBlank()) continue
                    val objectValue = runCatching { JSONObject(payload) }.getOrNull() ?: continue
                    objectValue.optJSONObject("error")?.let { error ->
                        throw ArkException(error.optString("message", "流式返回错误"))
                    }
                    val choices = objectValue.optJSONArray("choices") ?: continue
                    val first = choices.optJSONObject(0) ?: continue
                    val delta = first.optJSONObject("delta")
                    val message = first.optJSONObject("message")
                    val content = when {
                        delta != null && delta.has("content") && !delta.isNull("content") -> delta.optString("content")
                        message != null && message.has("content") && !message.isNull("content") -> message.optString("content")
                        else -> ""
                    }
                    if (content.isNotEmpty()) onChunk(content)
                }
                // 部分中转忽略 stream=true，直接返回一次性 JSON，这里做兼容解析。
                if (!sawSseData) {
                    val text = rawBuffer.toString().trim()
                    if (text.isNotEmpty()) {
                        val json = runCatching { JSONObject(text) }.getOrNull()
                        if (json != null) {
                            json.optJSONObject("error")?.let { error ->
                                throw ArkException(error.optString("message", "接口返回错误"))
                            }
                            val content = json.optJSONArray("choices")
                                ?.optJSONObject(0)
                                ?.optJSONObject("message")
                                ?.optString("content")
                                .orEmpty()
                            if (content.isNotEmpty()) onChunk(content)
                        }
                    }
                }
            }
        } finally {
            handle?.dispose()
        }
    }

    private fun buildRequest(
        apiKey: String,
        baseUrl: String,
        model: String,
        turns: List<ChatTurn>,
        stream: Boolean,
        temperature: Double,
        maxTokens: Int
    ): Request {
        val endpoint = normalizedEndpoint(baseUrl)
        val url = endpoint.toHttpUrlOrNull()
            ?: throw ArkException("API 地址格式不正确，请检查设置中的 Base URL。")
        val messages = JSONArray()
        turns.forEach { turn ->
            val message = JSONObject().put("role", turn.role)
            val image = turn.imageBase64
            if (!image.isNullOrBlank()) {
                val content = JSONArray()
                    .put(JSONObject().put("type", "text").put("text", turn.text))
                    .put(
                        JSONObject().put("type", "image_url").put(
                            "image_url",
                            JSONObject().put("url", "data:image/jpeg;base64,$image")
                        )
                    )
                message.put("content", content)
            } else {
                message.put("content", turn.text)
            }
            messages.put(message)
        }
        val body = JSONObject()
            .put("model", model.trim())
            .put("messages", messages)
            .put("stream", stream)
            .put("temperature", temperature)
            .put("max_tokens", maxTokens)
            .toString()
        return Request.Builder()
            .url(url)
            .post(body.toRequestBody(jsonMediaType))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .header("User-Agent", "PromptGeneratorAndroid/1.0.0")
            .build()
    }

    /**
     * 兼容三类填写方式：
     * 1. 完整地址  https://host/v1/chat/completions
     * 2. 版本根路径 https://host/v1、https://ark.cn-beijing.volces.com/api/v3
     * 3. 仅域名     https://host（自动补 /v1/chat/completions，适配绝大多数中转）
     */
    private fun normalizedEndpoint(raw: String): String {
        var value = raw.trim().ifBlank { AppConfig.DEFAULT_BASE_URL }.trimEnd('/')
        if (value.endsWith("/chat/completions")) return value
        val knownVersionSuffix = value.endsWith("/v1") ||
            value.endsWith("/api/v3") ||
            value.endsWith("/api/v4") ||
            value.endsWith("/openai/v1")
        if (knownVersionSuffix) return "$value/chat/completions"
        // 已带自定义版本段（如 /v2、/api），直接追加对话路径
        val lastSegment = value.substringAfterLast('/')
        if (lastSegment.startsWith("v") && lastSegment.drop(1).toIntOrNull() != null) {
            return "$value/chat/completions"
        }
        return "$value/v1/chat/completions"
    }

    private fun httpException(code: Int, body: String): ArkException {
        val detail = parseErrorMessage(body)
        val message = when (code) {
            401, 403 -> "API Key 无效或没有权限（HTTP $code）。请检查 Key 是否填写正确、是否已开通对应模型。\n$detail"
            429 -> "请求过于频繁或额度不足（HTTP 429）。请稍后重试。\n$detail"
            else -> "服务返回错误（HTTP $code）。\n$detail"
        }
        return ArkException(
            message = message,
            retryable = code == 408 || code == 429 || code in 500..599,
            statusCode = code
        )
    }

    private fun parseErrorMessage(body: String): String {
        if (body.isBlank()) return "无错误详情"
        return runCatching {
            val root = JSONObject(body)
            root.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: root.optString("message").takeIf { it.isNotBlank() }
                ?: body.take(600)
        }.getOrDefault(body.take(600))
    }

    private fun mapException(error: Exception): ArkException {
        if (error is ArkException) return error
        return when (error) {
            is UnknownHostException -> ArkException("网络连接失败，请检查网络后重试。", retryable = true)
            is SocketTimeoutException -> ArkException("请求超时，请检查网络后重试。", retryable = true)
            is IOException -> {
                val message = error.message.orEmpty()
                if (message.contains("timeout", true)) {
                    ArkException("请求超时，请检查网络后重试。", retryable = true)
                } else {
                    ArkException("网络请求失败：${message.ifBlank { "请检查网络连接" }}", retryable = true)
                }
            }
            else -> ArkException("请求失败：${error.message ?: "未知错误"}", retryable = false)
        }
    }

    companion object {
        const val MISSING_KEY_MESSAGE =
            "尚未配置 API Key，请先前往「我的 → 设置」填写火山方舟 API Key。"
    }
}
