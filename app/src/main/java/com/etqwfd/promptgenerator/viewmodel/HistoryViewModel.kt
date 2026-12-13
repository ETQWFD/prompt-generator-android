package com.etqwfd.promptgenerator.viewmodel

import androidx.lifecycle.ViewModel
import com.etqwfd.promptgenerator.data.HistoryRepository
import com.etqwfd.promptgenerator.data.PromptRecord

class HistoryViewModel(private val repository: HistoryRepository) : ViewModel() {
    val records = repository.records

    fun toggleFavorite(id: String) = repository.toggleFavorite(id)
    fun delete(id: String) = repository.delete(id)
    fun clear() = repository.clear()
    fun find(id: String): PromptRecord? = repository.find(id)

    fun filter(
        source: List<PromptRecord>,
        query: String,
        favoritesOnly: Boolean
    ): List<PromptRecord> {
        val text = query.trim()
        return source.asSequence()
            .filter { !favoritesOnly || it.isFavorite }
            .filter {
                text.isEmpty() ||
                    it.title.contains(text, ignoreCase = true) ||
                    it.content.contains(text, ignoreCase = true) ||
                    it.category.title.contains(text, ignoreCase = true) ||
                    it.sourceText?.contains(text, ignoreCase = true) == true
            }
            .sortedByDescending { it.createdAt }
            .toList()
    }
}
