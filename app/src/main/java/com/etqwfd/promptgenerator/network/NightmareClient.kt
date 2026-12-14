package com.etqwfd.promptgenerator.network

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

/** Nightmare Mobile（github.com/AbrahamPaulJ/nightmare-mobile）本机 HTTP API 客户端。
 *
 * 对接的是它自带的本地接口：
 *   GET  /info                      —— 不用 token，返回 app/version/api/busy
 *   GET  /sdapi/v1/sd-models        —— 已安装的绘图模型
 *   GET  /sdapi/v1/options          —— 当前 checkpoint
 *   GET  /sdapi/v1/progress         —— 当前渲染进度 0..1
 *   POST /run                       —— 跑一个流程，返回 {run, results:[{url}], warnings}
 *   POST /cancel                    —— 停止 API 发起的渲染
 *
 * App 里要在 Settings → Advanced → API → Listen on the local network 打开，
 * 端口 8820，token 就在开关旁边。所有调用除 /info 外都要 Bearer token。
 */
data class NightmareInfo(val version: String, val api: Int, val busy: Boolean)

data class NightmareEndpointState(
    val info: NightmareInfo,
    val models: List<String>,
    val checkpoint: String?
)

data class NightmareRunResult(
    val runId: String,
    val urls: List<String>,
    val warnings: List<String>,
    val ms: Long
)

class NightmareClient {

    private val quick = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .build()

    /** 渲染可能跑几分钟，读超时关掉，靠 /cancel 中断。 */
    private val long = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    fun baseUrl(endpoint: String): String {
        var base = endpoint.trim().ifBlank { DEFAULT_ENDPOINT }
        if (!base.startsWith("http://") && !base.startsWith("https://")) base = "http://$base"
        base = base.trimEnd('/')
        listOf("/sdapi/v1/txt2img", "/sdapi/v1/progress", "/sdapi/v1/sd-models", "/sdapi/v1", "/sdapi").forEach {
            if (base.endsWith(it)) base = base.removeSuffix(it)
        }
        return base.trimEnd('/')
    }

    suspend fun test(endpoint: String, token: String): Result<NightmareEndpointState> = withContext(Dispatchers.IO) {
        val base = baseUrl(endpoint)
        try {
            val info = quick.newCall(get("$base/info", null)).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IOException("$base 有响应但 /info 返回 HTTP ${response.code}，确认是 Nightmare 的端口")
                    )
                }
                val json = runCatching { JSONObject(raw) }.getOrNull()
                    ?: return@withContext Result.failure(IOException("$base 返回的不是 Nightmare 的 JSON，端口可能被其它应用占用"))
                if (json.optString("app") != "nightmare") {
                    return@withContext Result.failure(IOException("该端口是「${json.optString("app")}」，不是 Nightmare"))
                }
                NightmareInfo(
                    version = json.optString("version", "?"),
                    api = json.optInt("api", 0),
                    busy = json.optBoolean("busy", false)
                )
            }
            val models = quick.newCall(get("$base/sdapi/v1/sd-models", token)).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (response.code == 401) {
                    return@withContext Result.failure(IOException("Token 不对：从 Nightmare 的 API 页复制最新 token"))
                }
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IOException("读取模型列表失败：HTTP ${response.code}"))
                }
                val array = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
                (0 until array.length()).mapNotNull { i ->
                    array.optJSONObject(i)?.optString("model_name")?.takeIf { it.isNotBlank() }
                }
            }
            val checkpoint = quick.newCall(get("$base/sdapi/v1/options", token)).execute().use { response ->
                if (!response.isSuccessful) null
                else runCatching {
                    JSONObject(response.body?.string().orEmpty()).optString("sd_model_checkpoint").takeIf { it.isNotBlank() }
                }.getOrNull()
            }
            Result.success(NightmareEndpointState(info, models, checkpoint))
        } catch (e: Exception) {
            Result.failure(IOException(friendly(e, base), e))
        }
    }

    suspend fun run(
        endpoint: String,
        token: String,
        prompt: String,
        negative: String,
        steps: Int,
        width: Int,
        height: Int
    ): Result<NightmareRunResult> = withContext(Dispatchers.IO) {
        val base = baseUrl(endpoint)
        if (prompt.isBlank()) return@withContext Result.failure(IOException("提示语不能为空"))
        val payload = JSONObject()
            .put("flow", "txt2img")
            .put("prompt", prompt.trim())
            .put("negative", negative.trim())
            .put("steps", steps.coerceIn(1, 60))
        if (width > 0) payload.put("width", width)
        if (height > 0) payload.put("height", height)
        try {
            val request = Request.Builder()
                .url("$base/run")
                .post(payload.toString().toRequestBody(JSON))
                .header("Accept", "application/json")
                .apply { if (token.isNotBlank()) header("Authorization", "Bearer ${token.trim()}") }
                .build()
            long.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                when {
                    response.code == 401 -> return@withContext Result.failure(IOException("Token 失效，重新复制 Nightmare 的 token"))
                    response.code == 409 -> return@withContext Result.failure(IOException("Nightmare 正在渲染，等它跑完或先取消"))
                    !response.isSuccessful -> return@withContext Result.failure(
                        IOException("HTTP ${response.code}：${raw.take(140).ifBlank { "请求被拒绝" }}")
                    )
                }
                val json = runCatching { JSONObject(raw) }.getOrNull()
                    ?: return@withContext Result.failure(IOException("返回不是 JSON：${raw.take(120)}"))
                val runId = json.optString("run")
                val results = json.optJSONArray("results") ?: JSONArray()
                val urls = (0 until results.length()).mapNotNull { i ->
                    results.optJSONObject(i)?.optString("url")?.takeIf { it.isNotBlank() }
                }
                val warnings = json.optJSONArray("warnings")?.let { array ->
                    (0 until array.length()).mapNotNull { array.optString(it).takeIf { s -> s.isNotBlank() } }
                }.orEmpty()
                Result.success(NightmareRunResult(runId, urls, warnings, json.optLong("ms", 0)))
            }
        } catch (e: Exception) {
            Result.failure(IOException(friendly(e, base), e))
        }
    }

    /** 0..100，拿不到返回 null。 */
    suspend fun progress(endpoint: String, token: String): Int? = withContext(Dispatchers.IO) {
        val base = baseUrl(endpoint)
        runCatching {
            quick.newCall(get("$base/sdapi/v1/progress", token)).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val json = JSONObject(response.body?.string().orEmpty())
                (json.optDouble("progress", 0.0) * 100).toInt().coerceIn(0, 100)
            }
        }.getOrNull()
    }

    suspend fun cancel(endpoint: String, token: String): Boolean = withContext(Dispatchers.IO) {
        val base = baseUrl(endpoint)
        runCatching {
            val request = Request.Builder()
                .url("$base/cancel")
                .post("{}".toRequestBody(JSON))
                .apply { if (token.isNotBlank()) header("Authorization", "Bearer ${token.trim()}") }
                .build()
            quick.newCall(request).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    fun resultUrl(endpoint: String, token: String, path: String): String {
        val base = baseUrl(endpoint)
        val absolute = if (path.startsWith("http")) path else base + (if (path.startsWith("/")) path else "/$path")
        return if (token.isBlank()) absolute else "$absolute?token=${token.trim()}"
    }

    private fun get(url: String, token: String?): Request =
        Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .apply {
                token?.takeIf { it.isNotBlank() }?.let { header("Authorization", "Bearer ${it.trim()}") }
            }
            .build()

    private fun friendly(e: Exception, base: String): String = when (e) {
        is java.net.ConnectException, is java.net.NoRouteToHostException ->
            "连不上 $base。先在 Nightmare 里打开 Settings → Advanced → API → Listen on the local network"
        is java.net.SocketTimeoutException -> "请求超时：$base 没有响应"
        is java.net.UnknownHostException -> "地址无法解析：$base"
        else -> e.message ?: "请求失败"
    }

    companion object {
        const val DEFAULT_ENDPOINT = "http://127.0.0.1:8820"
        private val JSON = "application/json; charset=utf-8".toMediaType()
    }
}