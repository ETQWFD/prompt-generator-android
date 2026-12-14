package com.etqwfd.promptgenerator.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.etqwfd.promptgenerator.data.ImageAppConfig
import com.etqwfd.promptgenerator.data.ImageAppTarget
import com.etqwfd.promptgenerator.data.QuotaSnapshot
import com.etqwfd.promptgenerator.data.SettingsRepository
import com.etqwfd.promptgenerator.network.OfficialPresets
import com.etqwfd.promptgenerator.network.OfficialQuotaClient
import com.etqwfd.promptgenerator.network.QuotaClient
import com.etqwfd.promptgenerator.util.AppPresence
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ImageAppUiState(
    val installedDoubao: Boolean = false,
    val installedQuark: Boolean = false,
    val selected: ImageAppTarget = ImageAppTarget.DOUBAO,
    val confirmTarget: ImageAppTarget? = null,
    val quota: QuotaSnapshot? = null,
    val loadingQuota: Boolean = false,
    val quotaError: String? = null,
    val editing: Boolean = false,
    val endpointDraft: String = "",
    val keyDraft: String = "",
    val imagePathDraft: String = "images",
    val videoPathDraft: String = "videos",
    val manualImagesDraft: String = "",
    val manualVideosDraft: String = "",
    val officialCookieDraft: String = "",
    val officialHeadersDraft: String = "",
    val officialUrlsDraft: String = "",
    val officialLogs: List<String> = emptyList(),
    val probing: Boolean = false,
    val officialHitEndpoint: String = "",
    val officialHitImagePath: String = "",
    val officialHitVideoPath: String = ""
)

class ImageAppViewModel(
    application: Application,
    private val settings: SettingsRepository,
    private val quotaClient: QuotaClient,
    private val officialClient: OfficialQuotaClient
) : AndroidViewModel(application) {

    private val _ui = MutableStateFlow(ImageAppUiState())
    val ui = _ui.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    init {
        refreshPresence()
        val config = settings.settings.value.imageApp
        _ui.value = _ui.value.copy(
            selected = config.target,
            endpointDraft = config.quotaEndpoint,
            keyDraft = config.quotaApiKey,
            imagePathDraft = config.imagePath,
            videoPathDraft = config.videoPath,
            manualImagesDraft = config.manualImages?.toString().orEmpty(),
            manualVideosDraft = config.manualVideos?.toString().orEmpty(),
            officialCookieDraft = config.officialCookie,
            officialHeadersDraft = config.officialHeaders,
            officialUrlsDraft = OfficialPresets.defaultUrls(config.target),
            officialHitEndpoint = config.officialHitEndpoint,
            officialHitImagePath = config.officialHitImagePath,
            officialHitVideoPath = config.officialHitVideoPath
        )
        val (images, videos) = config.manualForToday()
        if (images != null || videos != null) {
            _ui.value = _ui.value.copy(quota = QuotaSnapshot(images = images, videos = videos, source = "manual"))
        }
    }

    fun refreshPresence() {
        val context = getApplication<Application>()
        _ui.value = _ui.value.copy(
            installedDoubao = AppPresence.isInstalled(context, ImageAppTarget.DOUBAO.packages),
            installedQuark = AppPresence.isInstalled(context, ImageAppTarget.QUARK.packages)
        )
    }

    fun isInstalled(target: ImageAppTarget): Boolean = when (target) {
        ImageAppTarget.DOUBAO -> _ui.value.installedDoubao
        ImageAppTarget.QUARK -> _ui.value.installedQuark
    }

    fun select(target: ImageAppTarget) {
        _ui.value = _ui.value.copy(
            selected = target,
            confirmTarget = null,
            officialUrlsDraft = OfficialPresets.defaultUrls(target),
            officialLogs = emptyList()
        )
        val config = settings.settings.value.imageApp.copy(target = target)
        settings.saveImageApp(config)
    }

    fun askOpen(target: ImageAppTarget) {
        refreshPresence()
        _ui.value = _ui.value.copy(confirmTarget = target)
    }

    fun dismissConfirm() {
        _ui.value = _ui.value.copy(confirmTarget = null)
    }

    /** 打开应用；未安装时跳商店。返回是否成功拉起。 */
    fun openApp(target: ImageAppTarget): Boolean {
        val context = getApplication<Application>()
        if (!isInstalled(target)) {
            AppPresence.openStore(context, target)
            _events.tryEmit("未检测到${target.title}，已跳转应用商店")
            return false
        }
        val ok = AppPresence.launch(context, target)
        _events.tryEmit(if (ok) "已打开${target.title}，登录后即可使用其图片额度" else "无法打开${target.title}，请手动启动")
        return ok
    }

    fun refreshQuota() {
        val config = settings.settings.value.imageApp
        _ui.value = _ui.value.copy(loadingQuota = true, quotaError = null)
        viewModelScope.launch {
            val result = if (config.officialConfigured && config.officialHitEndpoint.isNotBlank()) {
                officialClient.fetch(
                    target = config.target,
                    cookie = config.officialCookie,
                    extraHeaders = config.officialHeaders,
                    endpoint = config.officialHitEndpoint,
                    imagePath = config.officialHitImagePath,
                    videoPath = config.officialHitVideoPath
                )
            } else {
                quotaClient.fetch(config)
            }
            _ui.value = result.fold(
                onSuccess = { _ui.value.copy(loadingQuota = false, quota = it, quotaError = null) },
                onFailure = {
                    _ui.value.copy(
                        loadingQuota = false,
                        quotaError = it.message ?: "额度查询失败",
                        quota = _ui.value.quota
                    )
                }
            )
        }
    }

    fun setEditing(editing: Boolean) {
        _ui.value = _ui.value.copy(editing = editing)
    }

    fun setEndpoint(value: String) {
        _ui.value = _ui.value.copy(endpointDraft = value.trim())
    }

    fun setKey(value: String) {
        _ui.value = _ui.value.copy(keyDraft = value.trim())
    }

    fun setImagePath(value: String) {
        _ui.value = _ui.value.copy(imagePathDraft = value.trim())
    }

    fun setVideoPath(value: String) {
        _ui.value = _ui.value.copy(videoPathDraft = value.trim())
    }

    fun setManualImages(value: String) {
        _ui.value = _ui.value.copy(manualImagesDraft = value.filter { it.isDigit() }.take(4))
    }

    fun setManualVideos(value: String) {
        _ui.value = _ui.value.copy(manualVideosDraft = value.filter { it.isDigit() }.take(4))
    }

    fun saveQuotaConfig() {
        val current = settings.settings.value.imageApp
        val config = current.copy(
            quotaEndpoint = _ui.value.endpointDraft,
            quotaApiKey = _ui.value.keyDraft,
            imagePath = _ui.value.imagePathDraft.ifBlank { "images" },
            videoPath = _ui.value.videoPathDraft.ifBlank { "videos" }
        )
        settings.saveImageApp(config)
        _events.tryEmit("额度接口已保存")
        _ui.value = _ui.value.copy(editing = false)
        if (config.endpointConfigured) refreshQuota()
    }

    fun saveManualQuota() {
        val images = _ui.value.manualImagesDraft.toIntOrNull()
        val videos = _ui.value.manualVideosDraft.toIntOrNull()
        if (images == null && videos == null) {
            _events.tryEmit("请至少填写一项剩余数量")
            return
        }
        settings.saveManualQuota(images, videos)
        _ui.value = _ui.value.copy(
            quota = QuotaSnapshot(images = images, videos = videos, source = "manual"),
            quotaError = null
        )
        _events.tryEmit("今日额度已记录，明天会自动重置")
    }

    fun setOfficialCookie(value: String) {
        _ui.value = _ui.value.copy(officialCookieDraft = value)
    }

    fun setOfficialHeaders(value: String) {
        _ui.value = _ui.value.copy(officialHeadersDraft = value)
    }

    fun setOfficialUrls(value: String) {
        _ui.value = _ui.value.copy(officialUrlsDraft = value)
    }

    fun resetOfficialUrls() {
        _ui.value = _ui.value.copy(officialUrlsDraft = OfficialPresets.defaultUrls(_ui.value.selected))
    }

    /** 用豆包 / 夸克自己的接口探测额度；Cookie 只在本机加密保存。 */
    fun probeOfficial() {
        val state = _ui.value
        if (state.officialCookieDraft.isBlank()) {
            _events.tryEmit("请先粘贴${state.selected.title}的 Cookie")
            return
        }
        val current = settings.settings.value.imageApp
        settings.saveImageApp(
            current.copy(
                target = state.selected,
                officialCookie = state.officialCookieDraft,
                officialHeaders = state.officialHeadersDraft
            )
        )
        _ui.value = state.copy(probing = true, officialLogs = emptyList(), quotaError = null)
        viewModelScope.launch {
            val result = officialClient.probe(
                target = state.selected,
                cookie = state.officialCookieDraft,
                extraHeaders = state.officialHeadersDraft,
                customUrls = state.officialUrlsDraft.lines()
            )
            val logs = result.lines.map { line ->
                val code = line.code?.toString() ?: "ERR"
                "${line.label} · $code · ${line.note}"
            }
            if (result.hit && result.quota != null) {
                settings.saveImageApp(
                    settings.settings.value.imageApp.copy(
                        officialHitEndpoint = result.hitUrl,
                        officialHitImagePath = result.imagePath,
                        officialHitVideoPath = result.videoPath
                    )
                )
                _ui.value = _ui.value.copy(
                    probing = false,
                    officialLogs = logs,
                    quota = result.quota,
                    officialHitEndpoint = result.hitUrl,
                    officialHitImagePath = result.imagePath,
                    officialHitVideoPath = result.videoPath,
                    quotaError = null
                )
                _events.tryEmit("已命中${state.selected.title}接口，额度已更新")
            } else {
                _ui.value = _ui.value.copy(
                    probing = false,
                    officialLogs = logs,
                    quotaError = "候选端点都没有返回可用额度，可能是 Cookie 失效或端点改名，可在下面直接改地址重试"
                )
                _events.tryEmit("未命中，请看探测日志")
            }
        }
    }

    /** WebView 登录拿到的 Cookie：保存后立刻探测一次，省掉用户再点一次。 */
    fun importCookie(cookie: String) {
        val current = settings.settings.value.imageApp
        settings.saveImageApp(current.copy(officialCookie = cookie))
        _ui.value = _ui.value.copy(officialCookieDraft = cookie, officialLogs = emptyList())
        _events.tryEmit("已获取 Cookie，开始探测额度")
        probeOfficial()
    }
}
