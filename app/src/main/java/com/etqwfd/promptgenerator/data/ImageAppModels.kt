package com.etqwfd.promptgenerator.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 可被调用的第三方生图应用。这里只做「检测 / 拉起 / 跳商店」，
 * 不读取对方账号数据——Android 沙箱不允许，且官方也没有公开额度接口。
 */
enum class ImageAppTarget(
    val title: String,
    val subtitle: String,
    val packages: List<String>,
    val storeId: String,
    val webUrl: String
) {
    DOUBAO(
        "豆包",
        "图片生成 · 视频生成",
        listOf("com.larus.nova"),
        "com.larus.nova",
        "https://www.doubao.com/chat/"
    ),
    QUARK(
        "夸克",
        "AI 生图 · 图片处理",
        listOf("com.quark.browser", "com.ucmobile"),
        "com.quark.browser",
        "https://quark.cn/"
    );

    companion object {
        fun fromName(name: String?): ImageAppTarget =
            entries.firstOrNull { it.name == name } ?: DOUBAO
    }
}

/** 今日额度快照。null 表示该项未知。 */
data class QuotaSnapshot(
    val images: Int? = null,
    val videos: Int? = null,
    val totalImages: Int? = null,
    val totalVideos: Int? = null,
    val source: String = "manual",
    val fetchedAt: Long = System.currentTimeMillis()
) {
    val hasAny: Boolean get() = images != null || videos != null
}

data class ImageAppConfig(
    val target: ImageAppTarget = ImageAppTarget.DOUBAO,
    val quotaEndpoint: String = "",
    val quotaApiKey: String = "",
    val imagePath: String = "images",
    val videoPath: String = "videos",
    val totalImagePath: String = "",
    val totalVideoPath: String = "",
    val manualImages: Int? = null,
    val manualVideos: Int? = null,
    val manualDate: String = "",
    /** 从豆包 / 夸克网页版或抓包得到的登录 Cookie，只存本机 Keystore。 */
    val officialCookie: String = "",
    val officialHeaders: String = "",
    val officialHitEndpoint: String = "",
    val officialHitImagePath: String = "",
    val officialHitVideoPath: String = ""
) {
    val endpointConfigured: Boolean get() = quotaEndpoint.isNotBlank()

    val officialConfigured: Boolean get() = officialCookie.isNotBlank()

    /** 手动额度按自然日重置，避免昨天填的数字被当成今天。 */
    fun manualForToday(): Pair<Int?, Int?> {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return if (manualDate == today) manualImages to manualVideos else null to null
    }

    companion object {
        fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
}

data class NightmareConfig(
    /** Nightmare Mobile 的 applicationId（Play 与 GitHub 包一致）。 */
    val packageName: String = "com.abrah.nightmare",
    /** 它自带的本地 API，默认端口 8820，面板里开启。 */
    val endpoint: String = "http://127.0.0.1:8820",
    val token: String = "",
    val steps: Int = 20,
    val width: Int = 0,
    val height: Int = 0
) {
    val configured: Boolean get() = endpoint.isNotBlank()
}