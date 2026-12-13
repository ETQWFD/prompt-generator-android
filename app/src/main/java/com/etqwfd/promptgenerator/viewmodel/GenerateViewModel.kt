package com.etqwfd.promptgenerator.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.etqwfd.promptgenerator.core.PromptEngine
import com.etqwfd.promptgenerator.data.GenerateMode
import com.etqwfd.promptgenerator.data.HistoryRepository
import com.etqwfd.promptgenerator.data.PromptCategory
import com.etqwfd.promptgenerator.data.PromptRecord
import com.etqwfd.promptgenerator.data.PromptStyle
import com.etqwfd.promptgenerator.data.SettingsRepository
import com.etqwfd.promptgenerator.network.ArkClient
import com.etqwfd.promptgenerator.network.ChatTurn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GenerateUiState(
    val input: String = "",
    val mode: GenerateMode = GenerateMode.IMAGE,
    val style: PromptStyle = PromptStyle.NONE,
    val output: String = "",
    val isGenerating: Boolean = false,
    val error: String? = null,
    val savedToHistory: Boolean = false,
    val usedOffline: Boolean = false
)

class GenerateViewModel(
    private val settingsRepository: SettingsRepository,
    private val arkClient: ArkClient,
    private val historyRepository: HistoryRepository
) : ViewModel() {

    private val _ui = MutableStateFlow(GenerateUiState())
    val ui = _ui.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events = _events.asSharedFlow()

    private var job: Job? = null
    private var generationId = 0

    fun setInput(value: String) {
        _ui.update { it.copy(input = value) }
    }

    fun clearInput() {
        _ui.update { it.copy(input = "") }
    }

    fun setMode(mode: GenerateMode) {
        _ui.update { it.copy(mode = mode) }
    }

    fun setStyle(style: PromptStyle) {
        _ui.update { it.copy(style = style) }
    }

    fun generate() {
        val state = _ui.value
        val input = state.input.trim()
        if (input.isEmpty()) {
            _ui.update { it.copy(error = "请先描述你想要的提示语内容。") }
            return
        }
        job?.cancel()
        val runId = ++generationId
        val settings = settingsRepository.settings.value
        if (settings.apiKey.isBlank()) {
            val local = PromptEngine.localGeneration(input, state.mode, state.style)
            _ui.update {
                it.copy(
                    output = local,
                    error = null,
                    isGenerating = false,
                    usedOffline = true
                )
            }
            saveToHistory(local, input, state)
            _events.tryEmit("未配置 API Key，已生成离线基础提示语；配置后可获得 AI 结果。")
            return
        }

        _ui.update {
            it.copy(
                output = "",
                error = null,
                isGenerating = true,
                usedOffline = false,
                savedToHistory = false
            )
        }
        job = viewModelScope.launch {
            if (runId != generationId) return@launch
            try {
                val system = PromptEngine.generationSystem(state.mode, state.style)
                arkClient.streamChat(
                    apiKey = settings.apiKey,
                    baseUrl = settings.baseUrl,
                    model = settings.modelId,
                    turns = listOf(
                        ChatTurn("system", system),
                        ChatTurn("user", input)
                    ),
                    temperature = 0.7,
                    maxTokens = 4096
                ).collect { chunk ->
                    if (runId == generationId) {
                        _ui.update { current -> current.copy(output = current.output + chunk) }
                    }
                }
                if (runId != generationId) return@launch
                val finalText = PromptEngine.cleanedOutput(_ui.value.output)
                if (finalText.isBlank()) {
                    throw IllegalStateException("模型没有返回内容，请稍后重试或更换模型。")
                }
                _ui.update { it.copy(output = finalText, isGenerating = false) }
                saveToHistory(finalText, input, state)
                _events.tryEmit("已生成并保存到历史记录")
            } catch (e: CancellationException) {
                if (runId == generationId) {
                    _ui.update { it.copy(isGenerating = false) }
                }
                throw e
            } catch (e: Exception) {
                if (runId == generationId) {
                    _ui.update {
                        it.copy(
                            isGenerating = false,
                            error = e.message ?: "生成失败，请稍后重试。"
                        )
                    }
                }
            }
        }
    }

    private fun saveToHistory(output: String, input: String, state: GenerateUiState) {
        historyRepository.add(
            PromptRecord(
                title = PromptEngine.recordTitle(input, PromptCategory.GENERATION),
                content = output,
                sourceText = input,
                category = PromptCategory.GENERATION,
                note = "${state.mode.title} · ${state.style.title}"
            )
        )
        _ui.update { it.copy(savedToHistory = true) }
    }

    fun cancel() {
        generationId++
        job?.cancel()
        job = null
        _ui.update { it.copy(isGenerating = false) }
        _events.tryEmit("已停止生成")
    }

    fun dismissError() {
        _ui.update { it.copy(error = null) }
    }
}
