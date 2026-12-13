package com.etqwfd.promptgenerator.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.etqwfd.promptgenerator.data.TemplateBundle
import com.etqwfd.promptgenerator.data.TemplateRepository
import kotlinx.coroutines.launch

class TemplatesViewModel(private val repository: TemplateRepository) : ViewModel() {
    var bundle by mutableStateOf<TemplateBundle?>(repository.cached())
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var isLoading by mutableStateOf(bundle == null)
        private set

    init {
        if (bundle == null) load()
    }

    fun load() {
        if (isLoading && bundle != null) return
        isLoading = true
        error = null
        viewModelScope.launch {
            runCatching { repository.load() }
                .onSuccess { bundle = it }
                .onFailure { error = it.message ?: "模板加载失败" }
            isLoading = false
        }
    }
}
