package com.etqwfd.promptgenerator.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Nightmare（噩梦修图 / NERT）桥接。
 *
 * 优先把提示语直接投递给已安装的 Nightmare 系应用，附带 prompt 与 negative_prompt
 * 两个结构化 extra，对方若有对应接收逻辑可直接读取；没有安装时退回系统分享面板，
 * 用户依然可以手动选择任意支持文本接收的应用。
 */
object NightmareBridge {

    /** 常见包名，按优先级尝试。新增适配只需在这里补一行。 */
    private val candidatePackages = listOf(
        // Nightmare Mobile：github.com/AbrahamPaulJ/nightmare-mobile
        "com.abrah.nightmare.play",
        "com.abrah.nightmare"
    )

    data class Result(val delivered: Boolean, val targetPackage: String? = null, val viaHttp: Boolean = false)

    /** 配置了 HTTP 端点时优先走接口，其次尝试本机已安装的 Nightmare 应用。 */
    fun send(
        context: Context,
        prompt: String,
        negativePrompt: String = "",
        configuredPackage: String? = null,
        endpoint: String? = null
    ): Result {
        val http = sendViaHttp(prompt, negativePrompt, endpoint)
        if (http != null) return http
        val text = buildString {
            append(prompt.trim())
            if (negativePrompt.isNotBlank()) {
                append("\n\nNegative prompt: ").append(negativePrompt.trim())
            }
        }
        if (text.isBlank()) return Result(false)

        val packages = buildList {
            configuredPackage?.trim()?.takeIf { it.isNotBlank() }?.let(::add)
            addAll(candidatePackages)
        }.distinct()

        packages.forEach { pkg ->
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage(pkg)
                putExtra(Intent.EXTRA_TEXT, text)
                putExtra(Intent.EXTRA_SUBJECT, "提示语生成器")
                putExtra("prompt", prompt.trim())
                putExtra("negative_prompt", negativePrompt.trim())
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (isResolvable(context, intent) && runCatching { context.startActivity(intent) }.isSuccess) {
                return Result(true, pkg)
            }
            // 部分应用只注册了 VIEW 文本 scheme，再尝试一次
            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse("nightmare://prompt")).apply {
                setPackage(pkg)
                putExtra("prompt", prompt.trim())
                putExtra("negative_prompt", negativePrompt.trim())
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (isResolvable(context, viewIntent) && runCatching { context.startActivity(viewIntent) }.isSuccess) {
                return Result(true, pkg)
            }
        }

        val chooser = Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
                putExtra(Intent.EXTRA_SUBJECT, "提示语生成器")
            },
            "发送提示语到 Nightmare"
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(chooser) }
        return Result(false)
    }

    /** 端点可用时返回 Result；未配置或失败返回 null，交给应用投递兜底。 */
    private fun sendViaHttp(prompt: String, negativePrompt: String, endpoint: String?): Result? {
        val url = endpoint?.trim().orEmpty()
        if (!url.startsWith("http://") && !url.startsWith("https://")) return null
        return runCatching {
            val client = okhttp3.OkHttpClient.Builder()
                .connectTimeout(6, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(12, java.util.concurrent.TimeUnit.SECONDS)
                .callTimeout(18, java.util.concurrent.TimeUnit.SECONDS)
                .build()
            val body = org.json.JSONObject()
                .put("prompt", prompt.trim())
                .put("negative_prompt", negativePrompt.trim())
                .put("source", "PromptGeneratorAndroid")
                .toString()
                .toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = okhttp3.Request.Builder()
                .url(url)
                .post(body)
                .header("Accept", "application/json")
                .header("User-Agent", "PromptGeneratorAndroid/1.2.0 Nightmare")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) Result(true, "HTTP", viaHttp = true) else null
            }
        }.getOrNull()
    }

    private fun isResolvable(context: Context, intent: Intent): Boolean {
        val manager = context.packageManager
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.resolveActivity(manager) != null
        } else {
            @Suppress("DEPRECATION")
            manager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY).isNotEmpty()
        }
    }
}