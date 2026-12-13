package com.etqwfd.promptgenerator.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.etqwfd.promptgenerator.core.PromptEngine
import com.etqwfd.promptgenerator.data.HistoryRepository
import com.etqwfd.promptgenerator.data.PromptCategory
import com.etqwfd.promptgenerator.data.PromptRecord
import com.etqwfd.promptgenerator.data.PromptSection
import com.etqwfd.promptgenerator.data.ReasoningMode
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

data class ReasoningUiState(
    val mode: ReasoningMode = ReasoningMode.REVERSE,
    val input: String = "",
    val raw: String = "",
    val sections: List<PromptSection> = emptyList(),
    val isWorking: Boolean = false,
    val error: String? = null,
    val hasResult: Boolean = false,
    val savedToHistory: Boolean = false
)

class ReasoningViewModel(
    private val settingsRepository: SettingsRepository,
    private val arkClient: ArkClient,
    private val historyRepository: HistoryRepository
) : ViewModel() {

    private val _ui = MutableStateFlow(ReasoningUiState())
    val ui = _ui.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events = _events.asSharedFlow()

    private var job: Job? = null
    private var runId = 0

    fun setMode(mode: ReasoningMode) {
        runId++
        job?.cancel()
        job = null
        _ui.update {
            it.copy(
                mode = mode,
                raw = "",
                sections = emptyList(),
                hasResult = false,
                isWorking = false,
                error = null,
                savedToHistory = false
            )
        }
    }

    fun setInput(value: String) {
        _ui.update { it.copy(input = value) }
    }

    fun run() {
        val state = _ui.value
        val input = state.input.trim()
        if (input.isEmpty()) {
            _ui.update { it.copy(error = "请先输入内容。") }
            return
        }
        job?.cancel()
        val currentRun = ++runId
        val settings = settingsRepository.settings.value
        if (settings.apiKey.isBlank()) {
            _ui.update {
                it.copy(
                    error = "此功能需要配置火山方舟 API Key，请前往「我的 → 设置」填写。",
                    isWorking = false
                )
            }
            return
        }
        _ui.update {
            it.copy(
                raw = "",
                sections = emptyList(),
                isWorking = true,
                error = null,
                hasResult = false,
                savedToHistory = false
            )
        }
        job = viewModelScope.launch {
            if (currentRun != runId) return@launch
            try {
                val raw = arkClient.complete(
                    apiKey = settings.apiKey,
                    baseUrl = settings.baseUrl,
                    model = settings.modelId,
                    turns = listOf(
                        ChatTurn("system", PromptEngine.reasoningSystem(state.mode)),
                        ChatTurn("user", input)
                    ),
                    temperature = 0.4,
                    maxTokens = 4096
                )
                if (currentRun != runId) return@launch
                val markers = if (state.mode == ReasoningMode.REVERSE) {
                    listOf("【反推提示语】", "【关键要素】", "【负面提示词】")
                } else {
                    listOf("【预期画面】", "【可能偏差】", "【改进建议】")
                }
                val sections = PromptEngine.sections(raw, markers)
                _ui.update {
                    it.copy(
                        raw = raw,
                        sections = sections,
                        hasResult = true,
                        isWorking = false,
                        error = null
                    )
                }
                saveToHistory(input, raw, state.mode, sections)
                _events.tryEmit("推演完成，已保存到历史记录")
            } catch (e: CancellationException) {
                if (currentRun == runId) _ui.update { it.copy(isWorking = false) }
                throw e
            } catch (e: Exception) {
                if (currentRun == runId) {
                    _ui.update {
                        it.copy(isWorking = false, error = e.message ?: "推演失败，请稍后重试。")
                    }
                }
            }
        }
    }

    private fun saveToHistory(
        input: String,
        raw: String,
        mode: ReasoningMode,
        sections: List<PromptSection>
    ) {
        val negative = sections.firstOrNull { it.title.contains("负面") }?.content
        historyRepository.add(
            PromptRecord(
                title = PromptEngine.recordTitle(
                    input,
                    if (mode == ReasoningMode.REVERSE) PromptCategory.REVERSE else PromptCategory.FORWARD
                ),
                content = raw,
                negativePrompt = negative,
                sourceText = input,
                category = if (mode == ReasoningMode.REVERSE) PromptCategory.REVERSE else PromptCategory.FORWARD,
                note = mode.title
            )
        )
        _ui.update { it.copy(savedToHistory = true) }
    }

    fun dismissError() {
        _ui.update { it.copy(error = null) }
    }
}
