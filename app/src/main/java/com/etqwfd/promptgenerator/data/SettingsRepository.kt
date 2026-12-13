package com.etqwfd.promptgenerator.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("prompt_generator_settings", Context.MODE_PRIVATE)
    private val secureKeyStore = SecureKeyStore()

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load(): AppSettings {
        val encryptedKey = prefs.getString(KEY_API_KEY, "").orEmpty()
        val apiKey = runCatching { secureKeyStore.decrypt(encryptedKey) }.getOrDefault("")
        val appearance = runCatching {
            AppAppearance.valueOf(prefs.getString(KEY_APPEARANCE, AppAppearance.SYSTEM.name) ?: "")
        }.getOrDefault(AppAppearance.SYSTEM)
        return AppSettings(
            apiKey = apiKey,
            baseUrl = prefs.getString(KEY_BASE_URL, AppConfig.DEFAULT_BASE_URL)?.takeIf { it.isNotBlank() }
                ?: AppConfig.DEFAULT_BASE_URL,
            modelId = prefs.getString(KEY_MODEL, AppConfig.DEFAULT_MODEL)?.takeIf { it.isNotBlank() }
                ?: AppConfig.DEFAULT_MODEL,
            appearance = appearance,
            autoCheckUpdate = prefs.getBoolean(KEY_AUTO_UPDATE, true)
        )
    }

    fun saveApiKey(value: String) {
        val trimmed = value.trim()
        val encrypted = runCatching { secureKeyStore.encrypt(trimmed) }.getOrDefault("")
        prefs.edit().putString(KEY_API_KEY, encrypted).apply()
        _settings.value = _settings.value.copy(apiKey = trimmed)
    }

    fun saveBaseUrl(value: String) {
        val trimmed = value.trim().ifBlank { AppConfig.DEFAULT_BASE_URL }
        prefs.edit().putString(KEY_BASE_URL, trimmed).apply()
        _settings.value = _settings.value.copy(baseUrl = trimmed)
    }

    fun saveModel(modelId: String) {
        val trimmed = modelId.trim().ifBlank { AppConfig.DEFAULT_MODEL }
        prefs.edit().putString(KEY_MODEL, trimmed).apply()
        _settings.value = _settings.value.copy(modelId = trimmed)
    }

    fun saveAppearance(appearance: AppAppearance) {
        prefs.edit().putString(KEY_APPEARANCE, appearance.name).apply()
        _settings.value = _settings.value.copy(appearance = appearance)
    }

    fun saveAutoCheckUpdate(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_UPDATE, enabled).apply()
        _settings.value = _settings.value.copy(autoCheckUpdate = enabled)
    }

    fun updateTimestamp(key: String, value: Long) {
        prefs.edit().putLong(key, value).apply()
    }

    fun timestamp(key: String): Long = prefs.getLong(key, 0L)

    private companion object {
        const val KEY_API_KEY = "api_key_encrypted"
        const val KEY_BASE_URL = "base_url"
        const val KEY_MODEL = "model_id"
        const val KEY_APPEARANCE = "appearance"
        const val KEY_AUTO_UPDATE = "auto_check_update"
    }
}
