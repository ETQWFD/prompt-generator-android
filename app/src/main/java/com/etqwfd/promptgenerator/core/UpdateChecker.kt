package com.etqwfd.promptgenerator.core

import android.content.Context
import com.etqwfd.promptgenerator.data.AppConfig
import com.etqwfd.promptgenerator.data.SettingsRepository
import com.etqwfd.promptgenerator.data.UpdateRelease
import com.etqwfd.promptgenerator.data.UpdateResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class UpdateChecker(
    private val context: Context,
    private val settingsRepository: SettingsRepository
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    private val redirectClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private val _available = MutableStateFlow<UpdateRelease?>(null)
    val available = _available.asStateFlow()

    private val _checking = MutableStateFlow(false)
    val checking = _checking.asStateFlow()

    val currentVersion: String
        get() = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "1.0.0"

    fun dismissAvailable() {
        _available.value = null
    }

    suspend fun autoCheckIfNeeded(): UpdateResult? {
        if (!settingsRepository.settings.value.autoCheckUpdate) return null
        val last = settingsRepository.timestamp(KEY_LAST_CHECK)
        val now = System.currentTimeMillis()
        if (last > 0 && now - last < 24 * 60 * 60 * 1000L) return null
        return performCheck()
    }

    suspend fun checkManually(): UpdateResult = performCheck()

    private suspend fun performCheck(): UpdateResult = withContext(Dispatchers.IO) {
        _checking.value = true
        try {
            val request = Request.Builder()
                .url(AppConfig.GITHUB_RELEASES_API)
                .get()
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "PromptGeneratorAndroid/$currentVersion")
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                when {
                    response.code == 404 -> UpdateResult.Failure("仓库尚未发布 Release，当前已是最新开发版本。")
                    response.code == 403 -> checkViaReleasePage()
                    !response.isSuccessful -> UpdateResult.Failure("检查更新失败（HTTP ${response.code}）。")
                    else -> {
                        val root = runCatching { JSONObject(body) }
                            .getOrElse { return@withContext UpdateResult.Failure("更新数据解析失败：${it.message}") }
                        val tagName = root.optString("tag_name")
                        if (tagName.isBlank()) {
                            return@withContext UpdateResult.Failure("更新数据缺少版本号。")
                        }
                        val release = UpdateRelease(
                            tagName = tagName,
                            name = root.optString("name", tagName),
                            body = root.optString("body"),
                            htmlUrl = root.optString("html_url", AppConfig.GITHUB_RELEASES_URL),
                            downloadUrl = preferredDownloadUrl(root)
                        )
                        if (isNewer(release.version, currentVersion)) {
                            _available.value = release
                            UpdateResult.Available(release)
                        } else {
                            _available.value = null
                            UpdateResult.UpToDate(currentVersion)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            UpdateResult.Failure("检查更新失败：${e.message ?: "请检查网络后重试"}")
        } finally {
            settingsRepository.updateTimestamp(KEY_LAST_CHECK, System.currentTimeMillis())
            _checking.value = false
        }
    }

    /**
     * GitHub API 对匿名 IP 有每小时 60 次的限制。触发 403 时改为读取
     * github.com/.../releases/latest 的 302 跳转地址，仍然可以判断版本。
     */
    private fun checkViaReleasePage(): UpdateResult {
        val request = Request.Builder()
            .url(AppConfig.GITHUB_RELEASES_URL + "/latest")
            .get()
            .header("User-Agent", "PromptGeneratorAndroid/$currentVersion")
            .build()
        return try {
            redirectClient.newCall(request).execute().use { response ->
                val location = response.header("Location").orEmpty()
                val tag = location.substringAfterLast("/tag/", "")
                    .substringBefore("?")
                    .takeIf { it.isNotBlank() }
                    ?: return UpdateResult.Failure("GitHub API 请求受限，且无法读取发布页版本号，请稍后再试。")
                val release = UpdateRelease(
                    tagName = tag,
                    name = tag,
                    body = "",
                    htmlUrl = location,
                    downloadUrl = AppConfig.GITHUB_RELEASES_URL
                )
                if (isNewer(release.version, currentVersion)) {
                    _available.value = release
                    UpdateResult.Available(release)
                } else {
                    _available.value = null
                    UpdateResult.UpToDate(currentVersion)
                }
            }
        } catch (e: Exception) {
            UpdateResult.Failure("GitHub API 请求受限，发布页检查也失败：${e.message ?: "网络错误"}")
        }
    }

    private fun preferredDownloadUrl(root: JSONObject): String? {
        val assets = root.optJSONArray("assets") ?: return null
        var firstUrl: String? = null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val url = asset.optString("browser_download_url").takeIf { it.isNotBlank() } ?: continue
            if (firstUrl == null) firstUrl = url
            val name = asset.optString("name").lowercase()
            if (name.endsWith(".apk")) return url
        }
        return firstUrl
    }

    companion object {
        private const val KEY_LAST_CHECK = "update_last_check"

        fun isNewer(candidate: String, current: String): Boolean {
            val lhs = parse(candidate)
            val rhs = parse(current)
            val maxCount = maxOf(lhs.core.size, rhs.core.size)
            for (index in 0 until maxCount) {
                val left = lhs.core.getOrElse(index) { 0 }
                val right = rhs.core.getOrElse(index) { 0 }
                if (left != right) return left > right
            }
            val leftPre = lhs.preRelease
            val rightPre = rhs.preRelease
            if (leftPre == null && rightPre == null) return false
            if (leftPre == null) return true
            if (rightPre == null) return false
            return comparePrerelease(leftPre, rightPre) > 0
        }

        private data class ParsedVersion(val core: List<Int>, val preRelease: List<String>?)

        private fun parse(version: String): ParsedVersion {
            var value = version.trim()
            if (value.startsWith("v") || value.startsWith("V")) value = value.drop(1)
            val split = value.split("-", limit = 2)
            val core = split[0].split(".").map { component ->
                component.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
            }
            val prerelease = split.getOrNull(1)?.takeIf { it.isNotBlank() }
                ?.split(".")?.filter { it.isNotBlank() }
            return ParsedVersion(core, prerelease)
        }

        private fun comparePrerelease(left: List<String>, right: List<String>): Int {
            val maxCount = maxOf(left.size, right.size)
            for (index in 0 until maxCount) {
                val a = left.getOrNull(index)
                val b = right.getOrNull(index)
                if (a == null) return -1
                if (b == null) return 1
                val aNumber = a.toIntOrNull()
                val bNumber = b.toIntOrNull()
                val result = when {
                    aNumber != null && bNumber != null -> aNumber.compareTo(bNumber)
                    aNumber != null -> -1
                    bNumber != null -> 1
                    else -> a.compareTo(b)
                }
                if (result != 0) return result
            }
            return 0
        }
    }
}
