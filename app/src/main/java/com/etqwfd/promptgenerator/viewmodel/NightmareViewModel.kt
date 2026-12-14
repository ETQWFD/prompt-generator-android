package com.etqwfd.promptgenerator.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.etqwfd.promptgenerator.data.NightmareConfig
import com.etqwfd.promptgenerator.data.SettingsRepository
import com.etqwfd.promptgenerator.network.NightmareClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class NightmareUiState(
    val packageName: String = NightmareConfig().packageName,
    val endpoint: String = NightmareConfig().endpoint,
    val token: String = "",
    val steps: String = "20",
    val width: String = "",
    val height: String = "",
    val installed: Boolean = false,
    val testing: Boolean = false,
    val connected: Boolean = false,
    val connectionMessage: String? = null,
    val appVersion: String? = null,
    val models: List<String> = emptyList(),
    val checkpoint: String? = null,
    val prompt: String = "",
    val negative: String = "",
    val running: Boolean = false,
    val progress: Int? = null,
    val runMessage: String? = null,
    val resultUrl: String? = null,
    val runFailed: Boolean = false
)

class NightmareViewModel(
    application: Application,
    private val settings: SettingsRepository,
    private val client: NightmareClient
) : AndroidViewModel(application) {

    private val _ui = MutableStateFlow(NightmareUiState())
    val ui = _ui.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    private var runJob: Job? = null

    init {
        val config = settings.settings.value.nightmare
        _ui.value = _ui.value.copy(
            packageName = config.packageName,
            endpoint = config.endpoint,
            token = config.token,
            steps = config.steps.toString(),
            width = config.width.takeIf { it > 0 }?.toString().orEmpty(),
            height = config.height.takeIf { it > 0 }?.toString().orEmpty()
        )
        detect()
    }

    fun setPackage(value: String) {
        _ui.value = _ui.value.copy(packageName = value.trim(), connected = false, connectionMessage = null)
    }

    fun setEndpoint(value: String) {
        _ui.value = _ui.value.copy(endpoint = value, connected = false, connectionMessage = null)
    }

    fun setToken(value: String) {
        _ui.value = _ui.value.copy(token = value, connected = false, connectionMessage = null)
    }

    fun setSteps(value: String) {
        _ui.value = _ui.value.copy(steps = value.filter { it.isDigit() }.take(2))
    }

    fun setWidth(value: String) {
        _ui.value = _ui.value.copy(width = value.filter { it.isDigit() }.take(4))
    }

    fun setHeight(value: String) {
        _ui.value = _ui.value.copy(height = value.filter { it.isDigit() }.take(4))
    }

    fun setPrompt(value: String) {
        _ui.value = _ui.value.copy(prompt = value)
    }

    fun setNegative(value: String) {
        _ui.value = _ui.value.copy(negative = value)
    }

    fun detect() {
        val context = getApplication<Application>()
        // Play 版 com.abrah.nightmare.play 与 GitHub APK 版 com.abrah.nightmare 都算装了。
        val candidates = listOf(_ui.value.packageName.ifBlank { NightmareConfig().packageName })
            .plus(listOf("com.abrah.nightmare", "com.abrah.nightmare.play"))
            .distinct()
        val found = candidates.firstOrNull { pkg ->
            runCatching {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(pkg, android.content.pm.PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(pkg, 0)
                }
            }.isSuccess
        }
        _ui.value = _ui.value.copy(
            installed = found != null,
            packageName = found ?: _ui.value.packageName
        )
    }

    fun openApp(): Boolean {
        val context = getApplication<Application>()
        if (!_ui.value.installed) detect()
        val intent = context.packageManager.getLaunchIntentForPackage(_ui.value.packageName)
            ?: context.packageManager.getLaunchIntentForPackage("com.abrah.nightmare")
            ?: context.packageManager.getLaunchIntentForPackage("com.abrah.nightmare.play")
        if (intent == null) {
            _events.tryEmit("没找到 ${_ui.value.packageName}，先从 GitHub Releases 或 Play 装 Nightmare")
            return false
        }
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        val ok = runCatching { context.startActivity(intent) }.isSuccess
        _events.tryEmit(if (ok) "已打开 Nightmare，去 Settings → Advanced → API 打开接口" else "打开失败，请手动启动")
        return ok
    }

    private fun currentConfig(): NightmareConfig = NightmareConfig(
        packageName = _ui.value.packageName.ifBlank { NightmareConfig().packageName },
        endpoint = _ui.value.endpoint.ifBlank { NightmareConfig().endpoint },
        token = _ui.value.token,
        steps = _ui.value.steps.toIntOrNull() ?: 20,
        width = _ui.value.width.toIntOrNull() ?: 0,
        height = _ui.value.height.toIntOrNull() ?: 0
    )

    fun save() {
        settings.saveNightmare(currentConfig())
        detect()
        _events.tryEmit("Nightmare 连接配置已保存")
    }

    fun testConnection() {
        val config = currentConfig()
        settings.saveNightmare(config)
        detect()
        _ui.value = _ui.value.copy(testing = true, connectionMessage = null, connected = false)
        viewModelScope.launch {
            val result = client.test(config.endpoint, config.token)
            _ui.value = result.fold(
                onSuccess = { state ->
                    _ui.value.copy(
                        testing = false,
                        connected = true,
                        appVersion = state.info.version,
                        models = state.models,
                        checkpoint = state.checkpoint,
                        connectionMessage = buildString {
                            append("已连上 Nightmare v${state.info.version}")
                            append(" · ${state.models.size} 个绘图模型")
                            if (state.info.busy) append(" · 正在渲染")
                        }
                    )
                },
                onFailure = {
                    _ui.value.copy(
                        testing = false,
                        connected = false,
                        connectionMessage = it.message ?: "连接失败",
                        appVersion = null,
                        models = emptyList(),
                        checkpoint = null
                    )
                }
            )
            if (_ui.value.connected) _events.tryEmit("Nightmare 接口可用")
        }
    }

    fun startRun() {
        if (_ui.value.running) return
        val config = currentConfig()
        if (_ui.value.prompt.isBlank()) {
            _events.tryEmit("先填提示语")
            return
        }
        settings.saveNightmare(config)
        _ui.value = _ui.value.copy(
            running = true,
            progress = 0,
            runMessage = "已提交，等 Nightmare 开始渲染…",
            resultUrl = null,
            runFailed = false
        )
        runJob = viewModelScope.launch {
            val poller = launch {
                while (_ui.value.running) {
                    val p = client.progress(config.endpoint, config.token)
                    if (p != null) {
                        _ui.value = _ui.value.copy(
                            progress = p,
                            runMessage = if (p <= 0) "排队中，等 Nightmare 加载模型…" else "渲染中 $p%"
                        )
                    }
                    delay(3000)
                }
            }
            val result = client.run(
                endpoint = config.endpoint,
                token = config.token,
                prompt = _ui.value.prompt,
                negative = _ui.value.negative,
                steps = config.steps,
                width = config.width,
                height = config.height
            )
            poller.cancel()
            _ui.value = result.fold(
                onSuccess = { run ->
                    val first = run.urls.firstOrNull()
                    _ui.value.copy(
                        running = false,
                        progress = 100,
                        runFailed = false,
                        runMessage = buildString {
                            append("完成")
                            if (run.ms > 0) append(" · ${run.ms / 1000}s")
                            if (run.warnings.isNotEmpty()) append(" · ${run.warnings.first()}")
                        },
                        resultUrl = first?.let { client.resultUrl(config.endpoint, config.token, it) }
                    )
                },
                onFailure = {
                    _ui.value.copy(
                        running = false,
                        progress = null,
                        runFailed = true,
                        runMessage = it.message ?: "生成失败"
                    )
                }
            )
            if (_ui.value.resultUrl != null) _events.tryEmit("Nightmare 已出图")
        }
    }

    fun cancelRun() {
        val config = currentConfig()
        viewModelScope.launch {
            val ok = client.cancel(config.endpoint, config.token)
            runJob?.cancel()
            _ui.value = _ui.value.copy(
                running = false,
                progress = null,
                runFailed = !ok,
                runMessage = if (ok) "已请求 Nightmare 停止" else "取消没成功，可能已经跑完"
            )
        }
    }

    fun clearResult() {
        _ui.value = _ui.value.copy(resultUrl = null, runMessage = null, progress = null)
    }
}