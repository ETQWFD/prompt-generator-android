package com.etqwfd.promptgenerator.viewmodel

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.etqwfd.promptgenerator.core.UpdateChecker
import com.etqwfd.promptgenerator.data.AppAppearance
import com.etqwfd.promptgenerator.data.ExternalImageConfig
import com.etqwfd.promptgenerator.data.HistoryRepository
import com.etqwfd.promptgenerator.data.SettingsRepository
import com.etqwfd.promptgenerator.data.UpdateResult
import com.etqwfd.promptgenerator.network.ArkClient
import com.etqwfd.promptgenerator.util.ImageUtils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val arkClient: ArkClient,
    private val historyRepository: HistoryRepository,
    private val updateChecker: UpdateChecker
) : ViewModel() {

    val settings = settingsRepository.settings

    var isTesting by mutableStateOf(false)
        private set
    var isCheckingUpdate by mutableStateOf(false)
        private set
    var testResult by mutableStateOf<String?>(null)
        private set

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events = _events.asSharedFlow()

    fun saveApiKey(value: String) {
        settingsRepository.saveApiKey(value)
        testResult = null
        _events.tryEmit("API Key 已使用 Keystore 加密保存")
    }

    fun saveBaseUrl(value: String) {
        settingsRepository.saveBaseUrl(value)
        _events.tryEmit("Base URL 已保存")
    }

    fun saveModel(modelId: String) {
        settingsRepository.saveModel(modelId)
        _events.tryEmit("默认模型已更新")
    }

    fun saveExternalImage(config: ExternalImageConfig) {
        settingsRepository.saveExternalImage(config)
        _events.tryEmit("外部生图接口已保存")
    }

    fun setAppearance(appearance: AppAppearance) {
        settingsRepository.saveAppearance(appearance)
    }

    fun setAutoCheckUpdate(enabled: Boolean) {
        settingsRepository.saveAutoCheckUpdate(enabled)
    }

    fun verify(apiKey: String, baseUrl: String, model: String) {
        if (isTesting) return
        isTesting = true
        testResult = null
        viewModelScope.launch {
            try {
                val result = arkClient.verify(apiKey.trim(), baseUrl, model)
                testResult = if (result.contains("连接成功")) "连接成功，模型可用。" else "已连接：${result.take(60)}"
                _events.tryEmit(testResult ?: "连接成功")
            } catch (e: Exception) {
                testResult = e.message ?: "连接测试失败"
                _events.tryEmit(testResult ?: "连接测试失败")
            } finally {
                isTesting = false
            }
        }
    }

    fun clearHistory() {
        historyRepository.clear()
        _events.tryEmit("历史记录已清空")
    }

    fun clearCache(context: Context) {
        ImageUtils.clearCache(context)
        _events.tryEmit("缓存已清理")
    }

    fun checkUpdate() {
        if (isCheckingUpdate) return
        isCheckingUpdate = true
        viewModelScope.launch {
            when (val result = updateChecker.checkManually()) {
                is UpdateResult.Available -> _events.tryEmit("发现新版本 v${result.release.version}")
                is UpdateResult.UpToDate -> _events.tryEmit("当前已是最新版本 v${result.currentVersion}")
                is UpdateResult.Failure -> _events.tryEmit(result.message)
            }
            isCheckingUpdate = false
        }
    }
}
