package com.etqwfd.promptgenerator.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.etqwfd.promptgenerator.data.NightmareConfig
import com.etqwfd.promptgenerator.data.SettingsRepository
import com.etqwfd.promptgenerator.util.NightmareBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import java.util.concurrent.TimeUnit

data class NightmareUiState(
    val packageName: String = "com.etqwfd.nert",
    val endpoint: String = "",
    val installed: Boolean = false,
    val testing: Boolean = false,
    val testResult: String? = null,
    val testSuccess: Boolean = false
)

class NightmareViewModel(
    application: Application,
    private val settings: SettingsRepository
) : AndroidViewModel(application) {

    private val _ui = MutableStateFlow(NightmareUiState())
    val ui = _ui.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(22, TimeUnit.SECONDS)
        .build()

    init {
        val config = settings.settings.value.nightmare
        _ui.value = _ui.value.copy(packageName = config.packageName, endpoint = config.endpoint)
        detect()
    }

    fun setPackage(value: String) {
        _ui.value = _ui.value.copy(packageName = value.trim(), testResult = null)
    }

    fun setEndpoint(value: String) {
        _ui.value = _ui.value.copy(endpoint = value.trim(), testResult = null)
    }

    fun detect() {
        val context = getApplication<Application>()
        val pkg = _ui.value.packageName.ifBlank { NightmareConfig().packageName }
        val installed = runCatching {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(pkg, android.content.pm.PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(pkg, 0)
            }
        }.isSuccess
        _ui.value = _ui.value.copy(installed = installed)
    }

    fun openApp(): Boolean {
        val context = getApplication<Application>()
        val intent = context.packageManager.getLaunchIntentForPackage(_ui.value.packageName)
        if (intent == null) {
            _events.tryEmit("未找到该包名对应的应用，请检查包名或先安装 Nightmare")
            return false
        }
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        val ok = runCatching { context.startActivity(intent) }.isSuccess
        _events.tryEmit(if (ok) "已打开 Nightmare" else "打开失败，请手动启动")
        return ok
    }

    fun save() {
        val config = NightmareConfig(packageName = _ui.value.packageName.ifBlank { NightmareConfig().packageName }, endpoint = _ui.value.endpoint)
        settings.saveNightmare(config)
        detect()
        _events.tryEmit("Nightmare 连接配置已保存")
    }

    fun testConnection() {
        val endpoint = _ui.value.endpoint
        val pkg = _ui.value.packageName
        detect()
        if (endpoint.isBlank()) {
            _ui.value = _ui.value.copy(
                testResult = if (_ui.value.installed) "应用已安装，可通过 Intent 直投提示语" else "应用未安装，且未配置 HTTP 端点",
                testSuccess = _ui.value.installed
            )
            return
        }
        _ui.value = _ui.value.copy(testing = true, testResult = null)
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val body = """{"prompt":"ping","negative_prompt":"","source":"PromptGeneratorAndroid"}"""
                        .toRequestBody("application/json; charset=utf-8".toMediaType())
                    val request = Request.Builder()
                        .url(endpoint)
                        .post(body)
                        .header("Accept", "application/json")
                        .header("User-Agent", "PromptGeneratorAndroid/1.2.0 NightmareTest")
                        .build()
                    client.newCall(request).execute().use { response ->
                        "HTTP ${response.code}" to response.isSuccessful
                    }
                }.getOrElse { (it.message ?: "连接失败") to false }
            }
            _ui.value = _ui.value.copy(
                testing = false,
                testResult = if (result.second) "端点可用（${result.first}），提示语会直接 POST 过去" else "端点不可用：${result.first}",
                testSuccess = result.second
            )
            if (!result.second && _ui.value.installed) {
                _events.tryEmit("HTTP 不通，但仍可通过应用直投")
            }
        }
    }

    fun sendTestPrompt() {
        val context = getApplication<Application>()
        val result = NightmareBridge.send(
            context = context,
            prompt = "测试提示语：赛博朋克雨夜街头，霓虹倒映，35mm 胶片质感",
            negativePrompt = "低质量、畸形手、水印",
            configuredPackage = _ui.value.packageName,
            endpoint = _ui.value.endpoint
        )
        _events.tryEmit(
            when {
                result.viaHttp -> "测试提示语已通过 HTTP 发送"
                result.delivered -> "测试提示语已发送到 ${result.targetPackage}"
                else -> "已打开分享面板，可选择 Nightmare 接收"
            }
        )
    }
}