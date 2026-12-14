package com.etqwfd.promptgenerator.data

import java.util.UUID

object AppConfig {
    const val DEFAULT_BASE_URL = "https://ark.cn-beijing.volces.com/api/v3/chat/completions"
    const val GITHUB_REPOSITORY = "ETQWFD/prompt-generator-android"
    const val GITHUB_REPOSITORY_URL = "https://github.com/ETQWFD/prompt-generator-android"
    const val GITHUB_RELEASES_URL = "https://github.com/ETQWFD/prompt-generator-android/releases"
    const val GITHUB_RELEASES_API = "https://api.github.com/repos/ETQWFD/prompt-generator-android/releases/latest"
    const val DEFAULT_MODEL = "doubao-seed-1-6-250615"
    const val VISION_FALLBACK_MODEL = "doubao-seed-1-6-flash-250615"
}

enum class PromptCategory(val title: String, val shortTitle: String) {
    GENERATION("AI 生成", "生成"),
    OPTIMIZATION("提示语优化", "优化"),
    TRANSLATION("中英互译", "翻译"),
    REVERSE("反推提示语", "反推"),
    FORWARD("正向预判", "预判"),
    IMAGE("图片生成提示语", "识图")
}

data class PromptRecord(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val negativePrompt: String? = null,
    val sourceText: String? = null,
    val category: PromptCategory,
    val createdAt: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val note: String? = null
) {
    val displayTitle: String
        get() = title.trim().ifEmpty { content.take(24) }
}

data class AIModel(
    val id: String,
    val name: String,
    val detail: String,
    val supportsVision: Boolean
) {
    companion object {
        val presets = listOf(
            AIModel(
                "doubao-seed-1-6-250615",
                "Doubao Seed 1.6",
                "旗舰多模态模型，适合提示语创作与图片理解",
                true
            ),
            AIModel(
                "doubao-seed-1-6-flash-250615",
                "Doubao Seed 1.6 Flash",
                "轻量快速版本，响应更快、成本更低",
                true
            ),
            AIModel(
                "doubao-1-5-pro-32k-250115",
                "Doubao 1.5 Pro 32K",
                "长上下文文本模型，适合长提示语与翻译",
                false
            )
        )

        fun find(id: String): AIModel? = presets.firstOrNull { it.id == id }
    }
}

enum class GenerateMode(val title: String, val hint: String) {
    IMAGE("文生图", "描述你脑海中的画面，例如：雨夜的东京街头，霓虹灯倒映在积水里，电影感"),
    IMAGE_TO_IMAGE("图生图", "描述参考图的改造方向，例如：保留人物姿态，把背景换成赛博朋克城市，冷色调"),
    VIDEO("视频生成", "描述镜头内容与运动，例如：航拍雪山日出，镜头缓慢推进，金色光线穿过云层"),
    COPYWRITING("文案写作", "描述写作目标，例如：为咖啡品牌写一条小红书种草文案，轻松真诚，带 3 个卖点")
}

enum class PromptStyle(val title: String) {
    NONE("自动"),
    REALISTIC("写实摄影"),
    ILLUSTRATION("插画"),
    CINEMATIC("电影感"),
    CG3D("3D / CG"),
    MINIMALIST("极简"),
    RETRO("复古胶片")
}

enum class OptimizeDirection(val title: String, val instruction: String) {
    QUALITY("提升画质", "补充清晰度、分辨率、镜头与渲染质量描述"),
    DETAIL("增加细节", "补充材质、纹理、微小的环境与人物细节"),
    COMPOSITION("增强构图", "补充景别、机位、主体位置与画面层次"),
    LIGHTING("光影氛围", "补充光源方向、色温、明暗对比与氛围"),
    CONSISTENCY("风格统一", "统一术语、风格与画质要求，去除互相冲突的描述"),
    STYLE("指定风格", "明确艺术风格与参考流派，保持风格一致性")
}

enum class TranslationDirection(val title: String, val placeholder: String) {
    ZH_TO_EN("中 → 英", "粘贴中文提示语，翻译结果保留专业术语与原有格式"),
    EN_TO_ZH("英 → 中", "Paste an English prompt. The translation keeps terminology and formatting.")
}

enum class ReasoningMode(val title: String, val summary: String, val placeholder: String) {
    REVERSE(
        "反推提示语",
        "描述你最终想要的结果，AI 反推出能够生成它的提示语。",
        "例如：一张雨夜霓虹街头的人像，35mm 胶片质感，蓝紫色调，人物回头看向镜头"
    ),
    FORWARD(
        "正向预判",
        "输入现有提示语，AI 推导可能得到的画面与效果，提前发现风险。",
        "粘贴你准备使用的提示语，AI 将描述它最可能生成的结果"
    )
}

enum class AppAppearance(val title: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色")
}

enum class ExternalImageProtocol(val title: String, val hint: String) {
    OPENAI("OpenAI 兼容", "POST /images/generations"),
    NIGHTMARE("Nightmare", "通用 JSON 生图接口"),
    A1111("SD WebUI", "POST /sdapi/v1/txt2img"),
    CUSTOM("自定义 JSON", "请求体与返回路径可配置")
}

data class ExternalImageConfig(
    val endpoint: String = "https://api.openai.com/v1/images/generations",
    val apiKey: String = "",
    val protocol: ExternalImageProtocol = ExternalImageProtocol.OPENAI,
    val model: String = "dall-e-3",
    val size: String = "1024x1024",
    val customBody: String = """{"prompt": "{{prompt}}", "negative_prompt": "{{negative_prompt}}", "width": {{width}}, "height": {{height}}, "model": "{{model}}"}""",
    val customImagePath: String = "data.0.url"
) {
    val width: Int get() = size.substringBefore("x").toIntOrNull()?.coerceIn(64, 4096) ?: 1024
    val height: Int get() = size.substringAfter("x", "1024").toIntOrNull()?.coerceIn(64, 4096) ?: 1024
    val configured: Boolean get() = endpoint.isNotBlank()
}

data class AppSettings(
    val apiKey: String = "",
    val baseUrl: String = AppConfig.DEFAULT_BASE_URL,
    val modelId: String = AppConfig.DEFAULT_MODEL,
    val externalImage: ExternalImageConfig = ExternalImageConfig(),
    val imageApp: ImageAppConfig = ImageAppConfig(),
    val nightmare: NightmareConfig = NightmareConfig(),
    val appearance: AppAppearance = AppAppearance.SYSTEM,
    val autoCheckUpdate: Boolean = true
) {
    val hasApiKey: Boolean get() = apiKey.isNotBlank()
    val model: AIModel
        get() = AIModel.find(modelId) ?: AIModel(
            modelId,
            modelId,
            "自定义模型或接入点 ID",
            true
        )
}

data class PromptTemplate(
    val id: String,
    val title: String,
    val prompt: String,
    val tags: List<String> = emptyList()
)

data class TemplateCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: String,
    val templates: List<PromptTemplate>
)

data class ImageTechnique(
    val id: String,
    val title: String,
    val detail: String,
    val tag: String
)

data class TemplateBundle(
    val categories: List<TemplateCategory>,
    val techniques: List<ImageTechnique>
) {
    val totalTemplates: Int get() = categories.sumOf { it.templates.size }
}

data class PromptSection(val title: String, val content: String)

data class UpdateRelease(
    val tagName: String,
    val name: String,
    val body: String,
    val htmlUrl: String,
    val downloadUrl: String?
) {
    val version: String
        get() = tagName.removePrefix("v").removePrefix("V")

    val preferredUrl: String get() = downloadUrl ?: htmlUrl
}

sealed interface UpdateResult {
    data class Available(val release: UpdateRelease) : UpdateResult
    data class UpToDate(val currentVersion: String) : UpdateResult
    data class Failure(val message: String) : UpdateResult
}

data class ToastEvent(val id: Long, val text: String)
