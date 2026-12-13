package com.etqwfd.promptgenerator.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.etqwfd.promptgenerator.core.PromptEngine
import com.etqwfd.promptgenerator.data.HistoryRepository
import com.etqwfd.promptgenerator.data.PromptCategory
import com.etqwfd.promptgenerator.data.PromptRecord
import com.etqwfd.promptgenerator.data.SettingsRepository
import com.etqwfd.promptgenerator.data.TranslationDirection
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

data class TranslateUiState(
    val input: String = "",
    val direction: TranslationDirection = TranslationDirection.ZH_TO_EN,
    val output: String = "",
    val isWorking: Boolean = false,
    val error: String? = null,
    val savedToHistory: Boolean = false
)

class TranslateViewModel(
    private val settingsRepository: SettingsRepository,
    private val arkClient: ArkClient,
    private val historyRepository: HistoryRepository
) : ViewModel() {

    private val _ui = MutableStateFlow(TranslateUiState())
    val ui = _ui.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events = _events.asSharedFlow()

    private var job: Job? = null
    private var runId = 0

    fun setInput(value: String) {
        _ui.update { it.copy(input = value) }
    }

    fun setDirection(direction: TranslationDirection) {
        runId++
        job?.cancel()
        job = null
        _ui.update {
            it.copy(
                direction = direction,
                output = "",
                isWorking = false,
                error = null,
                savedToHistory = false
            )
        }
    }

    fun swap() {
        val state = _ui.value
        runId++
        job?.cancel()
        job = null
        val nextDirection = if (state.direction == TranslationDirection.ZH_TO_EN) {
            TranslationDirection.EN_TO_ZH
        } else {
            TranslationDirection.ZH_TO_EN
        }
        val nextInput = state.output.ifBlank { state.input }
        _ui.update {
            it.copy(
                direction = nextDirection,
                input = nextInput,
                output = "",
                isWorking = false,
                error = null,
                savedToHistory = false
            )
        }
    }

    fun translate() {
        val state = _ui.value
        val input = state.input.trim()
        if (input.isEmpty()) {
            _ui.update { it.copy(error = "请先输入需要翻译的提示语。") }
            return
        }
        job?.cancel()
        val currentRun = ++runId
        val settings = settingsRepository.settings.value
        if (settings.apiKey.isBlank()) {
            _ui.update {
                it.copy(
                    error = "翻译需要配置火山方舟 API Key，请前往「我的 → 设置」填写。",
                    isWorking = false
                )
            }
            return
        }
        _ui.update {
            it.copy(
                output = "",
                error = null,
                isWorking = true,
                savedToHistory = false
            )
        }
        job = viewModelScope.launch {
            if (currentRun != runId) return@launch
            try {
                arkClient.streamChat(
                    apiKey = settings.apiKey,
                    baseUrl = settings.baseUrl,
                    model = settings.modelId,
                    turns = listOf(
                        ChatTurn("system", PromptEngine.translationSystem(state.direction)),
                        ChatTurn("user", input)
                    ),
                    temperature = 0.25,
                    maxTokens = 4096
                ).collect { chunk ->
                    if (currentRun == runId) {
                        _ui.update { current -> current.copy(output = current.output + chunk) }
                    }
                }
                if (currentRun != runId) return@launch
                val result = _ui.value.output.trim()
                if (result.isBlank()) throw IllegalStateException("模型没有返回译文，请稍后重试。")
                _ui.update { it.copy(output = result, isWorking = false) }
                saveToHistory(input, result, state.direction)
                _events.tryEmit("翻译完成，已保存到历史记录")
            } catch (e: CancellationException) {
                if (currentRun == runId) _ui.update { it.copy(isWorking = false) }
                throw e
            } catch (e: Exception) {
                if (currentRun == runId) {
                    _ui.update {
                        it.copy(isWorking = false, error = e.message ?: "翻译失败，请稍后重试。")
                    }
                }
            }
        }
    }

    private fun saveToHistory(input: String, output: String, direction: TranslationDirection) {
        historyRepository.add(
            PromptRecord(
                title = PromptEngine.recordTitle(input, PromptCategory.TRANSLATION),
                content = output,
                sourceText = input,
                category = PromptCategory.TRANSLATION,
                note = direction.title
            )
        )
        _ui.update { it.copy(savedToHistory = true) }
    }

    fun clear() {
        runId++
        job?.cancel()
        _ui.update { TranslateUiState(direction = it.direction) }
    }

    fun dismissError() {
        _ui.update { it.copy(error = null) }
    }
}
