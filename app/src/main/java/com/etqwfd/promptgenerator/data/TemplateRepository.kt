package com.etqwfd.promptgenerator.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class TemplateRepository(private val context: Context) {
    @Volatile
    private var cache: TemplateBundle? = null

    suspend fun load(): TemplateBundle = withContext(Dispatchers.IO) {
        cache?.let { return@withContext it }
        val raw = context.assets.open("templates.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val root = JSONObject(raw)
        val categories = ArrayList<TemplateCategory>()
        val categoryArray = root.optJSONArray("categories") ?: org.json.JSONArray()
        for (i in 0 until categoryArray.length()) {
            val categoryObject = categoryArray.optJSONObject(i) ?: continue
            val templates = ArrayList<PromptTemplate>()
            val templateArray = categoryObject.optJSONArray("templates") ?: org.json.JSONArray()
            for (j in 0 until templateArray.length()) {
                val item = templateArray.optJSONObject(j) ?: continue
                val tagsArray = item.optJSONArray("tags")
                val tags = ArrayList<String>()
                if (tagsArray != null) {
                    for (k in 0 until tagsArray.length()) {
                        tagsArray.optString(k).takeIf { it.isNotBlank() }?.let(tags::add)
                    }
                }
                val prompt = item.optString("prompt")
                if (prompt.isBlank()) continue
                templates.add(
                    PromptTemplate(
                        id = item.optString("id"),
                        title = item.optString("title"),
                        prompt = prompt,
                        tags = tags
                    )
                )
            }
            val title = categoryObject.optString("title")
            if (title.isBlank()) continue
            categories.add(
                TemplateCategory(
                    id = categoryObject.optString("id"),
                    title = title,
                    subtitle = categoryObject.optString("subtitle"),
                    icon = categoryObject.optString("icon"),
                    templates = templates
                )
            )
        }
        val techniques = ArrayList<ImageTechnique>()
        val techniqueArray = root.optJSONArray("techniques") ?: org.json.JSONArray()
        for (i in 0 until techniqueArray.length()) {
            val item = techniqueArray.optJSONObject(i) ?: continue
            val detail = item.optString("detail")
            if (detail.isBlank()) continue
            techniques.add(
                ImageTechnique(
                    id = item.optString("id"),
                    title = item.optString("title"),
                    detail = detail,
                    tag = item.optString("tag")
                )
            )
        }
        TemplateBundle(categories, techniques).also { cache = it }
    }

    fun cached(): TemplateBundle? = cache
}
