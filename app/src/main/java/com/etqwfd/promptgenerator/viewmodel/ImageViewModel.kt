package com.etqwfd.promptgenerator.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.etqwfd.promptgenerator.core.PromptEngine
import com.etqwfd.promptgenerator.data.AppConfig
import com.etqwfd.promptgenerator.data.HistoryRepository
import com.etqwfd.promptgenerator.data.PromptCategory
import com.etqwfd.promptgenerator.data.PromptRecord
import com.etqwfd.promptgenerator.data.SettingsRepository
import com.etqwfd.promptgenerator.network.ArkClient
import com.etqwfd.promptgenerator.network.ChatTurn
import com.etqwfd.promptgenerator.util.ImageUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ImageUiState(
    val selectedUri: Uri? = null,
    val preview: Bitmap? = null,
    val isAnalyzing: Boolean = false,
    val description: String = "",
    val prompt: String = "",
    val negative: String = "",
    val hasResult: Boolean = false,
    val error: String? = null,
    val savedToHistory: Boolean = false
)

class ImageViewModel(
    private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val arkClient: ArkClient,
    private val historyRepository: HistoryRepository
) : ViewModel() {

    private val _ui = MutableStateFlow(ImageUiState())
    val ui = _ui.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events = _events.asSharedFlow()

    fun selectImage(uri: Uri) {
        _ui.update {
            it.copy(
                selectedUri = uri,
                preview = null,
                description = "",
                prompt = "",
                negative = "",
                hasResult = false,
                error = null,
                savedToHistory = false
            )
        }
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) { ImageUtils.loadPreview(appContext, uri) }
            if (bitmap == null) {
                _ui.update { it.copy(error = "图片读取失败，请重新选择一张图片。") }
            } else {
                _ui.update { it.copy(preview = bitmap) }
            }
        }
    }

    fun analyze() {
        val state = _ui.value
        val uri = state.selectedUri
        if (uri == null) {
            _ui.update { it.copy(error = "请先从相册选择或拍摄一张图片。") }
            return
        }
        val settings = settingsRepository.settings.value
        if (settings.apiKey.isBlank()) {
            _ui.update {
                it.copy(
                    error = "识图需要配置火山方舟 API Key，请前往「我的 → 设置」填写。",
                    isAnalyzing = false
                )
            }
            return
        }
        _ui.update {
            it.copy(
                isAnalyzing = true,
                error = null,
                hasResult = false,
                savedToHistory = false
            )
        }
        viewModelScope.launch {
            try {
                val base64 = withContext(Dispatchers.IO) { ImageUtils.encodeBase64(appContext, uri) }
                    ?: throw IllegalStateException("图片处理失败，请重新选择图片。")
                val visionModel = if (settings.model.supportsVision) {
                    settings.modelId
                } else {
                    AppConfig.VISION_FALLBACK_MODEL
                }
                if (visionModel != settings.modelId) {
                    _events.tryEmit("当前模型不支持图片输入，已自动使用 Doubao Seed 1.6 Flash。")
                }
                val raw = arkClient.complete(
                    apiKey = settings.apiKey,
                    baseUrl = settings.baseUrl,
                    model = visionModel,
                    turns = listOf(
                        ChatTurn("system", PromptEngine.imageSystem()),
                        ChatTurn(
                            "user",
                            "请分析这张图片，输出画面描述、可直接复现的生成提示语，以及防畸形负面提示词。",
                            base64
                        )
                    ),
                    temperature = 0.35,
                    maxTokens = 4096
                )
                val parsed = PromptEngine.parseImageResult(raw)
                _ui.update {
                    it.copy(
                        description = parsed.description,
                        prompt = parsed.prompt,
                        negative = parsed.negative,
                        hasResult = true,
                        isAnalyzing = false,
                        error = null
                    )
                }
                saveToHistory(parsed.prompt, parsed.negative, parsed.description)
                _events.tryEmit("识图完成，提示语已保存到历史记录")
            } catch (e: CancellationException) {
                _ui.update { it.copy(isAnalyzing = false) }
                throw e
            } catch (e: Exception) {
                _ui.update {
                    it.copy(
                        isAnalyzing = false,
                        error = e.message ?: "识图失败，请稍后重试。"
                    )
                }
            }
        }
    }

    private fun saveToHistory(prompt: String, negative: String, description: String) {
        historyRepository.add(
            PromptRecord(
                title = PromptEngine.recordTitle(prompt, PromptCategory.IMAGE),
                content = prompt,
                negativePrompt = negative,
                sourceText = description,
                category = PromptCategory.IMAGE,
                note = "图片识图生成"
            )
        )
        _ui.update { it.copy(savedToHistory = true) }
    }

    fun clear() {
        _ui.value = ImageUiState()
    }

    fun dismissError() {
        _ui.update { it.copy(error = null) }
    }
}
