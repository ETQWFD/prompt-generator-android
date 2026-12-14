package com.etqwfd.promptgenerator.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.etqwfd.promptgenerator.data.HistoryRepository
import com.etqwfd.promptgenerator.data.PromptCategory
import com.etqwfd.promptgenerator.data.PromptRecord
import com.etqwfd.promptgenerator.data.SettingsRepository
import com.etqwfd.promptgenerator.network.ExternalImageClient
import com.etqwfd.promptgenerator.network.ExternalImageResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExternalImageUiState(
    val prompt: String = "",
    val negativePrompt: String = "low quality, blurry, deformed hands, extra fingers, distorted face, watermark, text",
    val size: String = "1024x1024",
    val loading: Boolean = false,
    val result: ExternalImageResult? = null,
    val error: String? = null,
    val savedToHistory: Boolean = false
)

class ExternalImageViewModel(
    private val settingsRepository: SettingsRepository,
    private val client: ExternalImageClient,
    private val historyRepository: HistoryRepository
) : ViewModel() {
    private val _ui = MutableStateFlow(
        ExternalImageUiState(size = settingsRepository.settings.value.externalImage.size)
    )
    val ui = _ui.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private var job: Job? = null

    fun setPrompt(value: String) = _ui.update { it.copy(prompt = value) }
    fun setNegativePrompt(value: String) = _ui.update { it.copy(negativePrompt = value) }
    fun setSize(value: String) = _ui.update { it.copy(size = value) }

    fun generate() {
        val state = _ui.value
        if (state.prompt.isBlank()) {
            _ui.update { it.copy(error = "请先输入画面描述") }
            return
        }
        val baseConfig = settingsRepository.settings.value.externalImage
        if (baseConfig.endpoint.isBlank()) {
            _ui.update { it.copy(error = "请先在设置中配置外部生图接口地址") }
            return
        }
        val config = baseConfig.copy(size = state.size)
        job?.cancel()
        _ui.update { it.copy(loading = true, error = null, result = null, savedToHistory = false) }
        job = viewModelScope.launch {
            client.generate(config, state.prompt, state.negativePrompt)
                .onSuccess { result ->
                    _ui.update { it.copy(loading = false, result = result, error = null) }
                    saveHistory(state, result)
                    _events.tryEmit("图片生成成功")
                }
                .onFailure { throwable ->
                    _ui.update {
                        it.copy(
                            loading = false,
                            error = throwable.message ?: "外部生图接口调用失败，请检查地址、Key 与协议类型"
                        )
                    }
                }
        }
    }

    fun clearResult() {
        _ui.update { it.copy(result = null, error = null) }
    }

    private fun saveHistory(state: ExternalImageUiState, result: ExternalImageResult) {
        val record = PromptRecord(
            title = "外部生图 · ${state.prompt.trim().take(18)}",
            content = state.prompt.trim(),
            negativePrompt = state.negativePrompt.trim().takeIf { it.isNotBlank() },
            category = PromptCategory.GENERATION,
            note = buildString {
                append("外部生图接口")
                result.imageUrl?.let { append(" · ").append(it) }
                if (result.imageBase64 != null) append(" · base64 图片")
                if (result.revisedPrompt != null) append("\n").append(result.revisedPrompt)
            }
        )
        historyRepository.add(record)
        _ui.update { it.copy(savedToHistory = true) }
    }
}
