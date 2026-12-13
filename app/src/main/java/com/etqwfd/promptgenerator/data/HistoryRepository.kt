package com.etqwfd.promptgenerator.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class HistoryRepository(context: Context) {
    private val file = File(context.filesDir, "history.json")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()

    private val _records = MutableStateFlow<List<PromptRecord>>(emptyList())
    val records: StateFlow<List<PromptRecord>> = _records.asStateFlow()

    init {
        scope.launch {
            val loaded = runCatching { readFromDisk() }.getOrDefault(emptyList())
            if (loaded.isNotEmpty() && _records.value.isEmpty()) {
                _records.value = loaded.sortedByDescending { it.createdAt }
            }
        }
    }

    fun add(record: PromptRecord) {
        val merged = (_records.value + record).sortedByDescending { it.createdAt }
        _records.value = if (merged.size <= MAX_RECORDS) {
            merged
        } else {
            val favorites = merged.filter { it.isFavorite }.take(MAX_RECORDS)
            val others = merged.filterNot { it.isFavorite }
                .take((MAX_RECORDS - favorites.size).coerceAtLeast(0))
            (favorites + others).sortedByDescending { it.createdAt }
        }
        persist()
    }

    fun toggleFavorite(id: String) {
        _records.value = _records.value.map {
            if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it
        }.sortedByDescending { it.createdAt }
        persist()
    }

    fun delete(id: String) {
        _records.value = _records.value.filterNot { it.id == id }
        persist()
    }

    fun clear() {
        _records.value = emptyList()
        persist()
    }

    fun find(id: String): PromptRecord? = _records.value.firstOrNull { it.id == id }

    private fun persist() {
        val snapshot = _records.value
        scope.launch {
            writeMutex.withLock {
                runCatching { writeToDisk(snapshot) }
            }
        }
    }

    private fun writeToDisk(records: List<PromptRecord>) {
        file.parentFile?.mkdirs()
        val array = JSONArray()
        records.forEach { record ->
            array.put(
                JSONObject().apply {
                    put("id", record.id)
                    put("title", record.title)
                    put("content", record.content)
                    put("negativePrompt", record.negativePrompt ?: JSONObject.NULL)
                    put("sourceText", record.sourceText ?: JSONObject.NULL)
                    put("category", record.category.name)
                    put("createdAt", record.createdAt)
                    put("isFavorite", record.isFavorite)
                    put("note", record.note ?: JSONObject.NULL)
                }
            )
        }
        val temp = File(file.parentFile, "history.json.tmp")
        temp.writeText(array.toString(), Charsets.UTF_8)
        if (!temp.renameTo(file)) {
            file.writeText(array.toString(), Charsets.UTF_8)
            temp.delete()
        }
    }

    private fun readFromDisk(): List<PromptRecord> {
        if (!file.exists()) return emptyList()
        val raw = file.readText(Charsets.UTF_8)
        if (raw.isBlank()) return emptyList()
        val array = JSONArray(raw)
        val output = ArrayList<PromptRecord>(array.length())
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val category = runCatching {
                PromptCategory.valueOf(item.optString("category", PromptCategory.GENERATION.name))
            }.getOrDefault(PromptCategory.GENERATION)
            val id = item.optString("id").ifBlank { java.util.UUID.randomUUID().toString() }
            val title = item.optString("title")
            val content = item.optString("content")
            if (content.isBlank()) continue
            output.add(
                PromptRecord(
                    id = id,
                    title = title,
                    content = content,
                    negativePrompt = if (item.isNull("negativePrompt")) null
                    else item.optString("negativePrompt").takeIf { it.isNotBlank() },
                    sourceText = if (item.isNull("sourceText")) null
                    else item.optString("sourceText").takeIf { it.isNotBlank() },
                    category = category,
                    createdAt = item.optLong("createdAt", System.currentTimeMillis()),
                    isFavorite = item.optBoolean("isFavorite", false),
                    note = if (item.isNull("note")) null
                    else item.optString("note").takeIf { it.isNotBlank() }
                )
            )
        }
        return output
    }

    private companion object {
        const val MAX_RECORDS = 1200
    }
}
