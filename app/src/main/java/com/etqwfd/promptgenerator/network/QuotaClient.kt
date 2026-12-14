package com.etqwfd.promptgenerator.network

import com.etqwfd.promptgenerator.data.ImageAppConfig
import com.etqwfd.promptgenerator.data.QuotaSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * 额度查询客户端。
 *
 * 豆包 / 夸克客户端本身不对外提供账号额度接口，因此这里走「用户自建或第三方提供的
 * HTTP 接口」：GET 一个返回 JSON 的地址，按配置的路径取剩余图片 / 视频数量。
 * 没有配置接口时由界面使用手动记录，绝不伪造官方数据。
 */
class QuotaClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun fetch(config: ImageAppConfig): Result<QuotaSnapshot> = withContext(Dispatchers.IO) {
        if (!config.endpointConfigured) {
            return@withContext Result.failure(IllegalArgumentException("尚未配置额度接口，可先使用手动记录"))
        }
        val request = Request.Builder()
            .url(config.quotaEndpoint.trim())
            .get()
            .header("Accept", "application/json")
            .header("User-Agent", "PromptGeneratorAndroid/1.2.0 Quota")
            .apply {
                if (config.quotaApiKey.isNotBlank()) {
                    header("Authorization", "Bearer ${config.quotaApiKey.trim()}")
                    header("X-API-Key", config.quotaApiKey.trim())
                }
            }
            .build()
        try {
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IOException("额度接口返回 HTTP ${response.code}，请检查地址与密钥")
                    )
                }
                val json = runCatching { JSONObject(raw) }.getOrElse {
                    return@withContext Result.failure(IOException("额度接口返回的不是 JSON 对象"))
                }
                val images = pick(json, config.imagePath) ?: fallback(json, IMAGE_KEYS)
                val videos = pick(json, config.videoPath) ?: fallback(json, VIDEO_KEYS)
                val totalImages = pick(json, config.totalImagePath)
                val totalVideos = pick(json, config.totalVideoPath)
                if (images == null && videos == null) {
                    return@withContext Result.failure(
                        IOException("接口通了，但没有找到剩余数量字段。可在「字段路径」里填写，例如 data.remaining.images")
                    )
                }
                Result.success(
                    QuotaSnapshot(
                        images = images,
                        videos = videos,
                        totalImages = totalImages,
                        totalVideos = totalVideos,
                        source = "endpoint"
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun pick(root: JSONObject, path: String): Int? {
        if (path.isBlank()) return null
        var current: Any? = root
        path.split(".").filter { it.isNotBlank() }.forEach { token ->
            current = when (val node = current) {
                is JSONObject -> if (node.has(token)) node.opt(token) else null
                is JSONArray -> token.toIntOrNull()?.takeIf { it in 0 until node.length() }?.let { node.opt(it) }
                else -> null
            }
        }
        return toInt(current)
    }

    private fun fallback(root: JSONObject, keys: List<String>): Int? {
        keys.forEach { key ->
            val value = pick(root, key)
            if (value != null) return value
        }
        // 再尝试一层常见嵌套：data / result / quota / usage
        listOf("data", "result", "quota", "usage").forEach { wrapper ->
            val node = root.optJSONObject(wrapper) ?: return@forEach
            keys.forEach { key ->
                val value = pick(node, key)
                if (value != null) return value
            }
        }
        return null
    }

    private fun toInt(value: Any?): Int? = when (value) {
        is Number -> value.toInt()
        is String -> value.trim().toIntOrNull()
        is Boolean -> null
        else -> null
    }

    private companion object {
        val IMAGE_KEYS = listOf(
            "images", "remaining_images", "image", "images_left", "image_quota",
            "remaining.images", "quota.images", "data.images"
        )
        val VIDEO_KEYS = listOf(
            "videos", "remaining_videos", "video", "videos_left", "video_quota",
            "remaining.videos", "quota.videos", "data.videos"
        )
    }
}