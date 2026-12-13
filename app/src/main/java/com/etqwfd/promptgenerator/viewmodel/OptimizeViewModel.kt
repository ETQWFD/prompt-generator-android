package com.etqwfd.promptgenerator.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.etqwfd.promptgenerator.core.PromptEngine
import com.etqwfd.promptgenerator.data.HistoryRepository
import com.etqwfd.promptgenerator.data.OptimizeDirection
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

data class OptimizeUiState(
    val input: String = "",
    val directions: Set<OptimizeDirection> = setOf(
        OptimizeDirection.QUALITY,
        OptimizeDirection.DETAIL,
        OptimizeDirection.COMPOSITION,
        OptimizeDirection.LIGHTING
    ),
    val addNegative: Boolean = true,
    val original: String = "",
    val optimized: String = "",
    val negative: String = "",
    val notes: String = "",
    val hasResult: Boolean = false,
    val isWorking: Boolean = false,
    val error: String? = null
)

class OptimizeViewModel(
    private val settingsRepository: SettingsRepository,
    private val arkClient: ArkClient,
    private val historyRepository: HistoryRepository
) : ViewModel() {

    private val _ui = MutableStateFlow(OptimizeUiState())
    val ui = _ui.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events = _events.asSharedFlow()

    private var job: Job? = null
    private var runId = 0

    fun setInput(value: String) {
        _ui.update { it.copy(input = value) }
    }

    fun toggleDirection(direction: OptimizeDirection) {
        _ui.update { current ->
            val directions = if (direction in current.directions) {
                current.directions - direction
            } else {
                current.directions + direction
            }
            current.copy(directions = directions)
        }
    }

    fun setAddNegative(enabled: Boolean) {
        _ui.update { it.copy(addNegative = enabled) }
    }

    fun optimize(forceLocal: Boolean = false) {
        val state = _ui.value
        val input = state.input.trim()
        if (input.isEmpty()) {
            _ui.update { it.copy(error = "请先输入需要优化的提示语。") }
            return
        }
        job?.cancel()
        val currentRun = ++runId
        val settings = settingsRepository.settings.value

        if (forceLocal || settings.apiKey.isBlank()) {
            applyLocalResult(input, state)
            if (!forceLocal) {
                _events.tryEmit("未配置 API Key，已使用离线增强；配置后可获得 AI 深度优化。")
            } else {
                _events.tryEmit("已使用离线增强")
            }
            return
        }

        _ui.update {
            it.copy(
                original = input,
                optimized = "",
                negative = "",
                notes = "",
                hasResult = false,
                isWorking = true,
                error = null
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
                        ChatTurn(
                            "system",
                            PromptEngine.optimizationSystem(state.directions.toList(), state.addNegative)
                        ),
                        ChatTurn("user", "请优化以下提示语：\n$input")
                    ),
                    temperature = 0.35,
                    maxTokens = 4096
                )
                if (currentRun != runId) return@launch
                val parsed = PromptEngine.parseOptimization(raw, PromptStyle.NONE)
                _ui.update {
                    it.copy(
                        original = input,
                        optimized = parsed.optimized,
                        negative = if (state.addNegative) parsed.negative else "",
                        notes = parsed.notes,
                        hasResult = true,
                        isWorking = false,
                        error = null
                    )
                }
                saveToHistory(input, parsed.optimized, if (state.addNegative) parsed.negative else null, parsed.notes)
                _events.tryEmit("优化完成，已保存到历史记录")
            } catch (e: CancellationException) {
                if (currentRun == runId) _ui.update { it.copy(isWorking = false) }
                throw e
            } catch (e: Exception) {
                if (currentRun == runId) {
                    _ui.update {
                        it.copy(
                            isWorking = false,
                            hasResult = false,
                            error = e.message ?: "优化失败，请稍后重试。"
                        )
                    }
                }
            }
        }
    }

    private fun applyLocalResult(input: String, state: OptimizeUiState) {
        val result = PromptEngine.localOptimize(input, state.directions.toList(), PromptStyle.NONE)
        _ui.update {
            it.copy(
                original = input,
                optimized = result.optimized,
                negative = if (state.addNegative) result.negative else "",
                notes = result.notes,
                hasResult = true,
                isWorking = false,
                error = null
            )
        }
        saveToHistory(input, result.optimized, if (state.addNegative) result.negative else null, result.notes)
    }

    private fun saveToHistory(input: String, optimized: String, negative: String?, notes: String) {
        historyRepository.add(
            PromptRecord(
                title = PromptEngine.recordTitle(input, PromptCategory.OPTIMIZATION),
                content = optimized,
                negativePrompt = negative,
                sourceText = input,
                category = PromptCategory.OPTIMIZATION,
                note = notes
            )
        )
    }

    fun dismissError() {
        _ui.update { it.copy(error = null) }
    }
}
