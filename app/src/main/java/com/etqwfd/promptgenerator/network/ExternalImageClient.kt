package com.etqwfd.promptgenerator.network

import com.etqwfd.promptgenerator.data.ExternalImageConfig
import com.etqwfd.promptgenerator.data.ExternalImageProtocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ExternalImageResult(
    val imageUrl: String? = null,
    val imageBase64: String? = null,
    val revisedPrompt: String? = null,
    val rawResponse: String = ""
) {
    val hasImage: Boolean get() = !imageUrl.isNullOrBlank() || !imageBase64.isNullOrBlank()
}

/**
 * 外部生图接口适配器。不依赖任何中转服务，直接请求用户配置的 HTTP 端点。
 *
 * - OPENAI：OpenAI Images API 兼容协议
 * - NIGHTMARE：通用 JSON 生图协议，自动兼容 image_url / url / images / output 等常见返回
 * - A1111：Stable Diffusion WebUI txt2img 协议
 * - CUSTOM：请求体模板 + 响应路径完全自定义，可接入任意 JSON API
 */
class ExternalImageClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(150, TimeUnit.SECONDS)
        .build()

    suspend fun generate(
        config: ExternalImageConfig,
        prompt: String,
        negativePrompt: String
    ): Result<ExternalImageResult> = withContext(Dispatchers.IO) {
        if (prompt.isBlank()) return@withContext Result.failure(IllegalArgumentException("请先输入画面描述"))
        if (config.endpoint.isBlank()) return@withContext Result.failure(IllegalArgumentException("请先在设置中填写外部生图接口地址"))

        val bodyJson = when (config.protocol) {
            ExternalImageProtocol.OPENAI -> JSONObject()
                .put("model", config.model.ifBlank { "dall-e-3" })
                .put("prompt", prompt.trim())
                .put("n", 1)
                .put("size", config.size.ifBlank { "1024x1024" })

            ExternalImageProtocol.NIGHTMARE -> JSONObject()
                .put("prompt", prompt.trim())
                .put("negative_prompt", negativePrompt.trim())
                .put("width", config.width)
                .put("height", config.height)
                .put("model", config.model)
                .put("size", config.size.ifBlank { "1024x1024" })

            ExternalImageProtocol.A1111 -> JSONObject()
                .put("prompt", prompt.trim())
                .put("negative_prompt", negativePrompt.trim())
                .put("width", config.width)
                .put("height", config.height)
                .put("steps", 28)
                .put("cfg_scale", 7)

            ExternalImageProtocol.CUSTOM -> runCatching {
                JSONObject(renderTemplate(config, prompt, negativePrompt))
            }.getOrElse {
                return@withContext Result.failure(IllegalArgumentException("自定义请求体不是合法 JSON：${it.message}"))
            }
        }

        val requestBuilder = Request.Builder()
            .url(config.endpoint.trim())
            .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Accept", "application/json")
            .header("User-Agent", "PromptGeneratorAndroid/1.0.0 ExternalImage")
        if (config.apiKey.isNotBlank()) {
            requestBuilder.header("Authorization", "Bearer ${config.apiKey.trim()}")
            requestBuilder.header("X-API-Key", config.apiKey.trim())
        }

        try {
            client.newCall(requestBuilder.build()).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val message = runCatching {
                        JSONObject(raw).optJSONObject("error")?.optString("message")
                    }.getOrNull().orEmpty()
                    return@withContext Result.failure(
                        IOException("生图接口返回 HTTP ${response.code}${if (message.isBlank()) "" else "：$message"}")
                    )
                }
                val json = runCatching { JSONObject(raw) }.getOrElse {
                    return@withContext Result.failure(IOException("接口返回的不是 JSON：${raw.take(120)}"))
                }
                val path = if (config.protocol == ExternalImageProtocol.CUSTOM) config.customImagePath else ""
                val imageNode = extractImageNode(json, path)
                    ?: return@withContext Result.failure(IOException("接口调用成功，但没有找到图片地址或 base64 数据"))
                val revised = json.optJSONArray("data")?.optJSONObject(0)?.optString("revised_prompt")
                    ?.takeIf { it.isNotBlank() }
                val (url, base64) = when {
                    imageNode.startsWith("data:image/", ignoreCase = true) ->
                        null to imageNode.substringAfter("base64,", "")
                    imageNode.startsWith("http", ignoreCase = true) -> imageNode to null
                    imageNode.length > 80 -> null to imageNode
                    else -> imageNode to null
                }
                Result.success(
                    ExternalImageResult(
                        imageUrl = url,
                        imageBase64 = base64?.takeIf { it.isNotBlank() },
                        revisedPrompt = revised,
                        rawResponse = raw
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun renderTemplate(config: ExternalImageConfig, prompt: String, negative: String): String {
        return config.customBody
            .replace("{{prompt_json}}", JSONObject.quote(prompt.trim()))
            .replace("{{negative_prompt_json}}", JSONObject.quote(negative.trim()))
            .replace("{{prompt}}", jsonEscape(prompt.trim()))
            .replace("{{negative_prompt}}", jsonEscape(negative.trim()))
            .replace("{{width}}", config.width.toString())
            .replace("{{height}}", config.height.toString())
            .replace("{{model}}", jsonEscape(config.model))
            .replace("{{size}}", jsonEscape(config.size))
    }

    private fun jsonEscape(value: String): String = buildString(value.length + 8) {
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) append("\\u%04x".format(ch.code)) else append(ch)
            }
        }
    }

    private fun extractImageNode(root: JSONObject, configuredPath: String): String? {
        if (configuredPath.isNotBlank()) {
            resolvePath(root, configuredPath)?.let { return it }
        }
        val candidates = listOf(
            "data.0.url", "data.0.b64_json", "data.0.image_url",
            "images.0", "output.0", "result.images.0", "result.url",
            "image_url", "url", "image", "base64"
        )
        candidates.forEach { path ->
            resolvePath(root, path)?.let { return it }
        }
        return null
    }

    private fun resolvePath(root: Any?, path: String): String? {
        var current: Any? = root
        path.split(".").filter { it.isNotBlank() }.forEach { token ->
            current = when (val node = current) {
                is JSONObject -> {
                    if (node.has(token)) node.opt(token) else null
                }
                is JSONArray -> token.toIntOrNull()?.let { index ->
                    if (index in 0 until node.length()) node.opt(index) else null
                }
                else -> null
            }
        }
        return when (val value = current) {
            is String -> value.takeIf { it.isNotBlank() }
            is JSONObject -> value.optString("url").takeIf { it.isNotBlank() }
                ?: value.optString("b64_json").takeIf { it.isNotBlank() }
            else -> null
        }
    }
}
