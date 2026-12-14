package com.etqwfd.promptgenerator.network

import com.etqwfd.promptgenerator.data.ImageAppTarget
import com.etqwfd.promptgenerator.data.QuotaSnapshot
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

/**
 * 与豆包 / 夸克客户端「同源」的额度读取。
 *
 * 原理和这些 App 自己完全一样：客户端内部就是带 Cookie 去请求自家 HTTP 接口。
 * 这里复刻同一套调用，只是登录凭证必须由用户自己提供——Android 沙箱不允许
 * 直接读别的应用的私有数据，签名校验也会拦下伪造的请求。
 */
data class OfficialEndpoint(
    val label: String,
    val url: String,
    val referer: String,
    val method: String = "GET",
    val body: String? = null
)

data class OfficialProbeLine(
    val label: String,
    val url: String,
    val code: Int?,
    val images: Int?,
    val videos: Int?,
    val note: String
)

data class OfficialProbeResult(
    val lines: List<OfficialProbeLine>,
    val hitUrl: String,
    val imagePath: String,
    val videoPath: String,
    val quota: QuotaSnapshot?
) {
    val hit: Boolean get() = quota?.hasAny == true
}

object OfficialPresets {

    /** 豆包网页版 / 客户端同源接口的常见额度入口，顺序即探测顺序。 */
    private val DOUBAO = listOf(
        OfficialEndpoint("豆包 · 会员权益", "https://www.doubao.com/samantha/benefits/info", "https://www.doubao.com/chat/"),
        OfficialEndpoint("豆包 · 账号权益", "https://www.doubao.com/samantha/user/benefit/info", "https://www.doubao.com/chat/"),
        OfficialEndpoint("豆包 · 会员中心", "https://www.doubao.com/alice/member/benefit/info", "https://www.doubao.com/chat/"),
        OfficialEndpoint("豆包 · 额度信息", "https://www.doubao.com/samantha/quota/info", "https://www.doubao.com/chat/"),
        OfficialEndpoint("豆包 · 生成额度", "https://www.doubao.com/alice/creation/quota", "https://www.doubao.com/chat/")
    )

    /** 夸克 AI（ai.quark.cn）同源接口。 */
    private val QUARK = listOf(
        OfficialEndpoint("夸克 · 用户信息", "https://ai.quark.cn/api/user/info", "https://ai.quark.cn/"),
        OfficialEndpoint("夸克 · 账号额度", "https://ai.quark.cn/api/user/quota", "https://ai.quark.cn/"),
        OfficialEndpoint("夸克 · 权益中心", "https://ai.quark.cn/api/member/benefit", "https://ai.quark.cn/"),
        OfficialEndpoint("夸克 · 生图额度", "https://ai.quark.cn/api/image/quota", "https://ai.quark.cn/"),
        OfficialEndpoint("夸克 · 通用额度", "https://quark.cn/api/user/quota", "https://quark.cn/")
    )

    fun endpoints(target: ImageAppTarget): List<OfficialEndpoint> = when (target) {
        ImageAppTarget.DOUBAO -> DOUBAO
        ImageAppTarget.QUARK -> QUARK
    }

    fun defaultUrls(target: ImageAppTarget): String =
        endpoints(target).joinToString("\n") { it.url }

    fun refererOf(target: ImageAppTarget): String = when (target) {
        ImageAppTarget.DOUBAO -> "https://www.doubao.com/chat/"
        ImageAppTarget.QUARK -> "https://ai.quark.cn/"
    }
}

class OfficialQuotaClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    /**
     * 依次探测候选端点。任一端点返回 2xx 且能解析出图片 / 视频数量即视为命中。
     * 探测日志会完整带回界面，失败也保留 HTTP 码，方便用户判断是没登录还是接口换了。
     */
    suspend fun probe(
        target: ImageAppTarget,
        cookie: String,
        extraHeaders: String,
        customUrls: List<String>
    ): OfficialProbeResult = withContext(Dispatchers.IO) {
        val presets = OfficialPresets.endpoints(target).associateBy { it.url }
        val urls = customUrls.map { it.trim() }.filter { it.startsWith("http") }.distinct()
        val lines = mutableListOf<OfficialProbeLine>()
        for (url in urls) {
            val preset = presets[url]
            val label = preset?.label ?: "自定义端点"
            try {
                val request = buildRequest(url, preset?.referer ?: OfficialPresets.refererOf(target), cookie, extraHeaders, preset)
                client.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        lines += OfficialProbeLine(label, url, response.code, null, null, hintFor(response.code, raw))
                        return@use
                    }
                    val json = runCatching { JSONObject(raw) }.getOrNull()
                    if (json == null) {
                        lines += OfficialProbeLine(label, url, response.code, null, null, "返回不是 JSON 对象")
                        return@use
                    }
                    val pick = QuotaExtractor.extract(json)
                    if (pick == null) {
                        val preview = raw.take(80).replace("\n", " ")
                        lines += OfficialProbeLine(label, url, response.code, null, null, "通了但没有数量字段：$preview")
                        return@use
                    }
                    lines += OfficialProbeLine(
                        label, url, response.code, pick.images, pick.videos,
                        "命中 ${pick.imagePath.ifBlank { "-" }} / ${pick.videoPath.ifBlank { "-" }}"
                    )
                    return@withContext OfficialProbeResult(
                        lines = lines,
                        hitUrl = url,
                        imagePath = pick.imagePath,
                        videoPath = pick.videoPath,
                        quota = QuotaSnapshot(
                            images = pick.images,
                            videos = pick.videos,
                            totalImages = pick.totalImages,
                            totalVideos = pick.totalVideos,
                            source = "official"
                        )
                    )
                }
            } catch (e: Exception) {
                lines += OfficialProbeLine(label, url, null, null, null, e.message ?: "请求失败")
            }
        }
        OfficialProbeResult(lines, "", "", "", null)
    }

    /** 已经命中过端点时，直接单次请求，避免每次都把候选跑一遍。 */
    suspend fun fetch(
        target: ImageAppTarget,
        cookie: String,
        extraHeaders: String,
        endpoint: String,
        imagePath: String,
        videoPath: String
    ): Result<QuotaSnapshot> = withContext(Dispatchers.IO) {
        if (cookie.isBlank()) return@withContext Result.failure(IOException("请先填写 ${target.title} 的 Cookie"))
        if (endpoint.isBlank()) return@withContext Result.failure(IOException("尚未命中官方端点，请先探测"))
        try {
            val preset = OfficialPresets.endpoints(target).firstOrNull { it.url == endpoint }
            val request = buildRequest(endpoint, preset?.referer ?: OfficialPresets.refererOf(target), cookie, extraHeaders, preset)
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IOException("HTTP ${response.code}：${hintFor(response.code, raw)}"))
                }
                val json = runCatching { JSONObject(raw) }.getOrNull()
                    ?: return@withContext Result.failure(IOException("端点返回的不是 JSON，可能登录态已失效"))
                val images = QuotaExtractor.pick(json, imagePath)
                val videos = QuotaExtractor.pick(json, videoPath)
                if (images == null && videos == null) {
                    return@withContext Result.failure(IOException("字段路径取不到值，请在「额度接口」里改成实际路径"))
                }
                Result.success(QuotaSnapshot(images = images, videos = videos, source = "official"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildRequest(
        url: String,
        referer: String,
        cookie: String,
        extraHeaders: String,
        preset: OfficialEndpoint?
    ): Request {
        val builder = Request.Builder()
            .url(url)
            .header("Cookie", cookie.trim())
            .header("Referer", referer)
            .header("Origin", referer.trimEnd('/'))
            .header("Accept", "application/json, text/plain, */*")
            .header("Accept-Language", "zh-CN,zh;q=0.9")
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 13; Pixel 6) AppleWebKit/537.36 (KHTML, like Gecko) " +
                    "Chrome/120.0.0.0 Mobile Safari/537.36"
            )
        extraHeaders.lineSequence()
            .map { it.trim() }
            .filter { it.contains(':') }
            .forEach { line ->
                val key = line.substringBefore(':').trim()
                val value = line.substringAfter(':').trim()
                if (key.isNotEmpty() && value.isNotEmpty()) builder.header(key, value)
            }
        return when ((preset?.method ?: "GET").uppercase()) {
            "POST" -> builder.post((preset?.body ?: "{}").toRequestBody("application/json".toMediaType())).build()
            else -> builder.get().build()
        }
    }

    private fun hintFor(code: Int, body: String): String = when (code) {
        401, 403 -> "未登录或 Cookie 失效，请从浏览器重新复制"
        404 -> "端点不存在，可能已改名"
        429 -> "请求过于频繁"
        in 500..599 -> "服务端错误，稍后再试"
        else -> body.take(70).replace("\n", " ").ifBlank { "HTTP $code" }
    }
}

/** 在任意结构的 JSON 里找「剩余图片 / 剩余视频」。 */
internal object QuotaExtractor {

    data class Pick(
        val images: Int?,
        val videos: Int?,
        val totalImages: Int?,
        val totalVideos: Int?,
        val imagePath: String,
        val videoPath: String
    )

    private val IMAGE_HINTS = listOf("image", "img", "pic", "photo", "draw", "paint", "t2i", "gen_pic")
    private val VIDEO_HINTS = listOf("video", "vid", "movie", "t2v")
    private val REMAIN_HINTS = listOf("remain", "left", "surplus", "available", "avail", "balance", "free", "rest")
    private val COUNT_HINTS = listOf("count", "num", "quota", "limit", "total", "times")

    fun extract(root: JSONObject): Pick? {
        val leaves = mutableListOf<Pair<String, Int>>()
        collect(root, "", leaves)
        if (leaves.isEmpty()) return null

        val imageBest = best(leaves, IMAGE_HINTS)
        val videoBest = best(leaves, VIDEO_HINTS)
        val totalImages = best(leaves.filter { it.first.contains("total", true) }, IMAGE_HINTS)?.second
        val totalVideos = best(leaves.filter { it.first.contains("total", true) }, VIDEO_HINTS)?.second

        if (imageBest == null && videoBest == null) return null
        return Pick(
            images = imageBest?.second,
            videos = videoBest?.second,
            totalImages = totalImages,
            totalVideos = totalVideos,
            imagePath = imageBest?.first.orEmpty(),
            videoPath = videoBest?.first.orEmpty()
        )
    }

    fun pick(root: JSONObject, path: String): Int? {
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

    private fun best(leaves: List<Pair<String, Int>>, subject: List<String>): Pair<String, Int>? =
        leaves
            .map { it to score(it.first, subject) }
            .filter { it.second > 0 }
            .maxByOrNull { it.second }
            ?.first

    /** 名字里同时出现主题词和「剩余」语义才给高分；只有 count/quota 给低分，避免把总量当剩余。 */
    private fun score(path: String, subject: List<String>): Int {
        val key = path.substringAfterLast('.').lowercase()
        if (subject.none { key.contains(it) }) return 0
        var score = 1
        if (REMAIN_HINTS.any { key.contains(it) }) score += 4
        if (COUNT_HINTS.any { key.contains(it) }) score += 1
        // 越浅的字段越可能是主额度，深层的会员权益明细降权
        score -= path.count { it == '.' }.coerceAtMost(3)
        return score
    }

    private fun collect(node: Any?, prefix: String, out: MutableList<Pair<String, Int>>) {
        when (node) {
            is JSONObject -> node.keys().forEach { key ->
                val value = node.opt(key)
                val path = if (prefix.isEmpty()) key else "$prefix.$key"
                val number = toInt(value)
                if (number != null) out += path to number else collect(value, path, out)
            }
            is JSONArray -> for (i in 0 until node.length()) {
                val value = node.opt(i)
                val path = if (prefix.isEmpty()) i.toString() else "$prefix.$i"
                val number = toInt(value)
                if (number != null) out += path to number else collect(value, path, out)
            }
            is String -> toInt(node)?.let { out += prefix to it }
        }
    }

    private fun toInt(value: Any?): Int? = when (value) {
        is Number -> value.toInt()
        is String -> value.trim().toIntOrNull()
        else -> null
    }
}