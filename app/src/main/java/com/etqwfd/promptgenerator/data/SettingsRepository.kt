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
    private val externalSecureKeyStore = SecureKeyStore("external_image_api_key_v1")
    private val quotaSecureKeyStore = SecureKeyStore("image_app_quota_key_v1")
    private val officialCookieStore = SecureKeyStore("image_app_official_cookie_v1")
    private val nightmareTokenStore = SecureKeyStore("nightmare_token_v1")

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load(): AppSettings {
        val encryptedKey = prefs.getString(KEY_API_KEY, "").orEmpty()
        val apiKey = runCatching { secureKeyStore.decrypt(encryptedKey) }.getOrDefault("")
        val appearance = runCatching {
            AppAppearance.valueOf(prefs.getString(KEY_APPEARANCE, AppAppearance.SYSTEM.name) ?: "")
        }.getOrDefault(AppAppearance.SYSTEM)
        val externalKey = runCatching {
            externalSecureKeyStore.decrypt(prefs.getString(KEY_EXTERNAL_IMAGE_API_KEY, "").orEmpty())
        }.getOrDefault("")
        val externalProtocol = runCatching {
            ExternalImageProtocol.valueOf(
                prefs.getString(KEY_EXTERNAL_IMAGE_PROTOCOL, ExternalImageProtocol.OPENAI.name)
                    ?: ExternalImageProtocol.OPENAI.name
            )
        }.getOrDefault(ExternalImageProtocol.OPENAI)
        val externalImage = ExternalImageConfig(
            endpoint = prefs.getString(KEY_EXTERNAL_IMAGE_ENDPOINT, null)
                ?.takeIf { it.isNotBlank() } ?: ExternalImageConfig().endpoint,
            apiKey = externalKey,
            protocol = externalProtocol,
            model = prefs.getString(KEY_EXTERNAL_IMAGE_MODEL, null)
                ?.takeIf { it.isNotBlank() } ?: ExternalImageConfig().model,
            size = prefs.getString(KEY_EXTERNAL_IMAGE_SIZE, null)
                ?.takeIf { it.isNotBlank() } ?: ExternalImageConfig().size,
            customBody = prefs.getString(KEY_EXTERNAL_IMAGE_BODY, null)
                ?.takeIf { it.isNotBlank() } ?: ExternalImageConfig().customBody,
            customImagePath = prefs.getString(KEY_EXTERNAL_IMAGE_PATH, null)
                ?.takeIf { it.isNotBlank() } ?: ExternalImageConfig().customImagePath
        )
        val quotaKey = runCatching {
            quotaSecureKeyStore.decrypt(prefs.getString(KEY_QUOTA_API_KEY, "").orEmpty())
        }.getOrDefault("")
        val officialCookie = runCatching {
            officialCookieStore.decrypt(prefs.getString(KEY_OFFICIAL_COOKIE, "").orEmpty())
        }.getOrDefault("")
        val imageApp = ImageAppConfig(
            target = ImageAppTarget.fromName(prefs.getString(KEY_IMAGE_APP_TARGET, null)),
            quotaEndpoint = prefs.getString(KEY_QUOTA_ENDPOINT, "").orEmpty(),
            quotaApiKey = quotaKey,
            imagePath = prefs.getString(KEY_QUOTA_IMAGE_PATH, "images").orEmpty().ifBlank { "images" },
            videoPath = prefs.getString(KEY_QUOTA_VIDEO_PATH, "videos").orEmpty().ifBlank { "videos" },
            totalImagePath = prefs.getString(KEY_QUOTA_TOTAL_IMAGE_PATH, "").orEmpty(),
            totalVideoPath = prefs.getString(KEY_QUOTA_TOTAL_VIDEO_PATH, "").orEmpty(),
            manualImages = prefs.getInt(KEY_QUOTA_MANUAL_IMAGES, -1).takeIf { it >= 0 },
            manualVideos = prefs.getInt(KEY_QUOTA_MANUAL_VIDEOS, -1).takeIf { it >= 0 },
            manualDate = prefs.getString(KEY_QUOTA_MANUAL_DATE, "").orEmpty(),
            officialCookie = officialCookie,
            officialHeaders = prefs.getString(KEY_OFFICIAL_HEADERS, "").orEmpty(),
            officialHitEndpoint = prefs.getString(KEY_OFFICIAL_HIT_ENDPOINT, "").orEmpty(),
            officialHitImagePath = prefs.getString(KEY_OFFICIAL_HIT_IMAGE_PATH, "").orEmpty(),
            officialHitVideoPath = prefs.getString(KEY_OFFICIAL_HIT_VIDEO_PATH, "").orEmpty()
        )
        val nightmareToken = runCatching {
            nightmareTokenStore.decrypt(prefs.getString(KEY_NIGHTMARE_TOKEN, "").orEmpty())
        }.getOrDefault("")
        val nightmare = NightmareConfig(
            packageName = prefs.getString(KEY_NIGHTMARE_PACKAGE, null)
                ?.takeIf { it.isNotBlank() } ?: NightmareConfig().packageName,
            endpoint = prefs.getString(KEY_NIGHTMARE_ENDPOINT, null)
                ?.takeIf { it.isNotBlank() } ?: NightmareConfig().endpoint,
            token = nightmareToken,
            steps = prefs.getInt(KEY_NIGHTMARE_STEPS, 20),
            width = prefs.getInt(KEY_NIGHTMARE_WIDTH, 0),
            height = prefs.getInt(KEY_NIGHTMARE_HEIGHT, 0)
        )
        return AppSettings(
            apiKey = apiKey,
            baseUrl = prefs.getString(KEY_BASE_URL, AppConfig.DEFAULT_BASE_URL)?.takeIf { it.isNotBlank() }
                ?: AppConfig.DEFAULT_BASE_URL,
            modelId = prefs.getString(KEY_MODEL, AppConfig.DEFAULT_MODEL)?.takeIf { it.isNotBlank() }
                ?: AppConfig.DEFAULT_MODEL,
            externalImage = externalImage,
            imageApp = imageApp,
            nightmare = nightmare,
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

    fun saveExternalImage(config: ExternalImageConfig) {
        val encrypted = runCatching { externalSecureKeyStore.encrypt(config.apiKey.trim()) }.getOrDefault("")
        prefs.edit()
            .putString(KEY_EXTERNAL_IMAGE_ENDPOINT, config.endpoint.trim())
            .putString(KEY_EXTERNAL_IMAGE_API_KEY, encrypted)
            .putString(KEY_EXTERNAL_IMAGE_PROTOCOL, config.protocol.name)
            .putString(KEY_EXTERNAL_IMAGE_MODEL, config.model.trim())
            .putString(KEY_EXTERNAL_IMAGE_SIZE, config.size.trim())
            .putString(KEY_EXTERNAL_IMAGE_BODY, config.customBody)
            .putString(KEY_EXTERNAL_IMAGE_PATH, config.customImagePath.trim())
            .apply()
        _settings.value = _settings.value.copy(externalImage = config.copy(apiKey = config.apiKey.trim()))
    }

    fun saveImageApp(config: ImageAppConfig) {
        val encrypted = runCatching { quotaSecureKeyStore.encrypt(config.quotaApiKey.trim()) }.getOrDefault("")
        prefs.edit()
            .putString(KEY_IMAGE_APP_TARGET, config.target.name)
            .putString(KEY_QUOTA_ENDPOINT, config.quotaEndpoint.trim())
            .putString(KEY_QUOTA_API_KEY, encrypted)
            .putString(KEY_QUOTA_IMAGE_PATH, config.imagePath.trim())
            .putString(KEY_QUOTA_VIDEO_PATH, config.videoPath.trim())
            .putString(KEY_QUOTA_TOTAL_IMAGE_PATH, config.totalImagePath.trim())
            .putString(KEY_QUOTA_TOTAL_VIDEO_PATH, config.totalVideoPath.trim())
            .putInt(KEY_QUOTA_MANUAL_IMAGES, config.manualImages ?: -1)
            .putInt(KEY_QUOTA_MANUAL_VIDEOS, config.manualVideos ?: -1)
            .putString(KEY_QUOTA_MANUAL_DATE, config.manualDate)
            .putString(KEY_OFFICIAL_HEADERS, config.officialHeaders.trim())
            .putString(KEY_OFFICIAL_HIT_ENDPOINT, config.officialHitEndpoint.trim())
            .putString(KEY_OFFICIAL_HIT_IMAGE_PATH, config.officialHitImagePath.trim())
            .putString(KEY_OFFICIAL_HIT_VIDEO_PATH, config.officialHitVideoPath.trim())
            .putString(
                KEY_OFFICIAL_COOKIE,
                runCatching { officialCookieStore.encrypt(config.officialCookie.trim()) }.getOrDefault("")
            )
            .apply()
        _settings.value = _settings.value.copy(
            imageApp = config.copy(
                quotaApiKey = config.quotaApiKey.trim(),
                officialCookie = config.officialCookie.trim()
            )
        )
    }

    fun saveManualQuota(images: Int?, videos: Int?) {
        val current = _settings.value.imageApp
        saveImageApp(current.copy(manualImages = images, manualVideos = videos, manualDate = ImageAppConfig.today()))
    }

    fun saveNightmare(config: NightmareConfig) {
        prefs.edit()
            .putString(KEY_NIGHTMARE_PACKAGE, config.packageName.trim())
            .putString(KEY_NIGHTMARE_ENDPOINT, config.endpoint.trim())
            .putString(KEY_NIGHTMARE_TOKEN, runCatching { nightmareTokenStore.encrypt(config.token.trim()) }.getOrDefault(""))
            .putInt(KEY_NIGHTMARE_STEPS, config.steps)
            .putInt(KEY_NIGHTMARE_WIDTH, config.width)
            .putInt(KEY_NIGHTMARE_HEIGHT, config.height)
            .apply()
        _settings.value = _settings.value.copy(
            nightmare = config.copy(
                packageName = config.packageName.trim(),
                endpoint = config.endpoint.trim(),
                token = config.token.trim()
            )
        )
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
        const val KEY_EXTERNAL_IMAGE_ENDPOINT = "external_image_endpoint"
        const val KEY_EXTERNAL_IMAGE_API_KEY = "external_image_api_key_encrypted"
        const val KEY_EXTERNAL_IMAGE_PROTOCOL = "external_image_protocol"
        const val KEY_EXTERNAL_IMAGE_MODEL = "external_image_model"
        const val KEY_EXTERNAL_IMAGE_SIZE = "external_image_size"
        const val KEY_EXTERNAL_IMAGE_BODY = "external_image_body"
        const val KEY_EXTERNAL_IMAGE_PATH = "external_image_path"
        const val KEY_IMAGE_APP_TARGET = "image_app_target"
        const val KEY_QUOTA_ENDPOINT = "image_app_quota_endpoint"
        const val KEY_QUOTA_API_KEY = "image_app_quota_key_encrypted"
        const val KEY_QUOTA_IMAGE_PATH = "image_app_quota_image_path"
        const val KEY_QUOTA_VIDEO_PATH = "image_app_quota_video_path"
        const val KEY_QUOTA_TOTAL_IMAGE_PATH = "image_app_quota_total_image_path"
        const val KEY_QUOTA_TOTAL_VIDEO_PATH = "image_app_quota_total_video_path"
        const val KEY_QUOTA_MANUAL_IMAGES = "image_app_quota_manual_images"
        const val KEY_QUOTA_MANUAL_VIDEOS = "image_app_quota_manual_videos"
        const val KEY_QUOTA_MANUAL_DATE = "image_app_quota_manual_date"
        const val KEY_OFFICIAL_COOKIE = "image_app_official_cookie_encrypted"
        const val KEY_OFFICIAL_HEADERS = "image_app_official_headers"
        const val KEY_OFFICIAL_HIT_ENDPOINT = "image_app_official_hit_endpoint"
        const val KEY_OFFICIAL_HIT_IMAGE_PATH = "image_app_official_hit_image_path"
        const val KEY_OFFICIAL_HIT_VIDEO_PATH = "image_app_official_hit_video_path"
        const val KEY_NIGHTMARE_PACKAGE = "nightmare_package"
        const val KEY_NIGHTMARE_ENDPOINT = "nightmare_endpoint"
        const val KEY_NIGHTMARE_TOKEN = "nightmare_token_encrypted"
        const val KEY_NIGHTMARE_STEPS = "nightmare_steps"
        const val KEY_NIGHTMARE_WIDTH = "nightmare_width"
        const val KEY_NIGHTMARE_HEIGHT = "nightmare_height"
    }
}
