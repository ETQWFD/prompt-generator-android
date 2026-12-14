package com.etqwfd.promptgenerator.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.etqwfd.promptgenerator.AppViewModelFactory
import com.etqwfd.promptgenerator.data.ExternalImageProtocol
import com.etqwfd.promptgenerator.ui.components.GlassCard
import com.etqwfd.promptgenerator.ui.components.IOSChip
import com.etqwfd.promptgenerator.ui.components.IOSProgress
import com.etqwfd.promptgenerator.ui.components.IOSTextField
import com.etqwfd.promptgenerator.ui.components.IOSTopBar
import com.etqwfd.promptgenerator.ui.components.InlineError
import com.etqwfd.promptgenerator.ui.components.PrimaryButton
import com.etqwfd.promptgenerator.ui.components.SecondaryButton
import com.etqwfd.promptgenerator.ui.components.SectionHeader
import com.etqwfd.promptgenerator.ui.theme.iosPalette
import com.etqwfd.promptgenerator.util.NightmareBridge
import com.etqwfd.promptgenerator.util.copyText
import com.etqwfd.promptgenerator.util.openUrl
import com.etqwfd.promptgenerator.util.shareText
import com.etqwfd.promptgenerator.viewmodel.ExternalImageViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private val imageCache = object : LruCache<String, Bitmap>(12 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
}

private val imageClient = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .build()

@Composable
fun ExternalImageScreen(
    factory: AppViewModelFactory,
    settings: com.etqwfd.promptgenerator.data.AppSettings,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onToast: (String) -> Unit
) {
    val vm: ExternalImageViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsState()
    val palette = iosPalette()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(bottom = 30.dp)
    ) {
        IOSTopBar(
            title = "外部生图",
            subtitle = "直连你的生图 API，不经中转",
            onBack = onBack,
            actions = {
                androidx.compose.material3.IconButton(onClick = onOpenSettings) {
                    androidx.compose.material3.Icon(
                        Icons.Rounded.Settings,
                        contentDescription = "接口设置",
                        tint = palette.accent
                    )
                }
            }
        )

        Column(Modifier.padding(horizontal = 20.dp)) {
            val config = settings.externalImage
            GlassCard(padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.accent.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Icon(
                            Icons.Rounded.Link,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            config.protocol.title + " · " + config.model.ifBlank { "默认模型" },
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.label
                        )
                        Text(
                            if (config.endpoint.isBlank()) "尚未配置接口地址"
                            else config.endpoint.substringAfter("://").take(46),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (config.endpoint.isBlank()) palette.danger else palette.secondaryLabel,
                            maxLines = 1
                        )
                    }
                    androidx.compose.material3.TextButton(onClick = onOpenSettings) {
                        Text("配置", color = palette.accent)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "支持 OpenAI 兼容、Nightmare 通用 JSON、SD WebUI 和自定义请求模板。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.tertiaryLabel,
                    lineHeight = 18.sp
                )
            }

            Spacer(Modifier.height(20.dp))
            SectionHeader("画面描述")
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(0.dp)) {
                IOSTextField(
                    value = ui.prompt,
                    onValueChange = vm::setPrompt,
                    placeholder = "例如：雨夜东京街头，霓虹倒映在积水里，35mm 胶片质感，电影感人像",
                    minHeight = 132.dp,
                    maxLines = 7
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "去设置接口",
                        color = palette.accent,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.clickable { onOpenSettings() }
                    )
                    Spacer(Modifier.weight(1f))
                    Text("${ui.prompt.length} / 2000", style = MaterialTheme.typography.bodySmall, color = palette.tertiaryLabel)
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionHeader("负面提示词")
            Spacer(Modifier.height(8.dp))
            IOSTextField(
                value = ui.negativePrompt,
                onValueChange = vm::setNegativePrompt,
                placeholder = "低质量、模糊、畸形手、多余手指、扭曲五官、水印",
                minHeight = 74.dp,
                maxLines = 4
            )

            Spacer(Modifier.height(18.dp))
            SectionHeader("尺寸")
            Spacer(Modifier.height(9.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("512x512", "768x1024", "1024x1024", "1024x768")
                    .chunked(2)
                    .forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { size ->
                                IOSChip(
                                    text = size,
                                    selected = ui.size == size,
                                    onClick = { vm.setSize(size) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
            }

            Spacer(Modifier.height(20.dp))
            PrimaryButton(
                text = if (ui.loading) "正在生成…" else "调用外部接口生成",
                onClick = vm::generate,
                enabled = !ui.loading && ui.prompt.isNotBlank(),
                loading = ui.loading,
                icon = Icons.Rounded.AutoAwesome,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))
            SecondaryButton(
                text = "发送到 Nightmare",
                icon = Icons.Rounded.Send,
                onClick = {
                    val bridge = NightmareBridge.send(context, ui.prompt, ui.negativePrompt)
                    onToast(
                        if (bridge.delivered) "已发送到 Nightmare（${bridge.targetPackage}）"
                        else "已打开分享面板，可选择 Nightmare 接收提示语"
                    )
                },
                enabled = ui.prompt.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            )

            if (ui.loading) {
                Spacer(Modifier.height(12.dp))
                IOSProgress("已提交请求，图片生成通常需要 10–60 秒")
            }

            ui.error?.let { message ->
                Spacer(Modifier.height(12.dp))
                InlineError(message, onRetry = vm::generate)
            }

            ui.result?.let { result ->
                Spacer(Modifier.height(24.dp))
                SectionHeader("生成结果")
                Spacer(Modifier.height(9.dp))
                val image = rememberResultBitmap(result.imageUrl, result.imageBase64)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.card),
                    contentAlignment = Alignment.Center
                ) {
                    if (image != null) {
                        Image(
                            bitmap = image.asImageBitmap(),
                            contentDescription = "外部生图结果",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            androidx.compose.material3.Icon(
                                Icons.Rounded.Image,
                                contentDescription = null,
                                tint = palette.tertiaryLabel,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("正在加载图片…", color = palette.secondaryLabel, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                result.revisedPrompt?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = palette.secondaryLabel, lineHeight = 18.sp)
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!result.imageUrl.isNullOrBlank()) {
                        SecondaryButton(
                            text = "复制链接",
                            icon = Icons.Rounded.ContentCopy,
                            onClick = {
                                if (copyText(context, result.imageUrl!!, "图片链接")) onToast("图片链接已复制")
                                else onToast("复制失败")
                            },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryButton(
                            text = "打开原图",
                            icon = Icons.Rounded.OpenInNew,
                            onClick = { openUrl(context, result.imageUrl!!) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    SecondaryButton(
                        text = "分享提示词",
                        onClick = {
                            shareText(context, buildString {
                                append(ui.prompt.trim())
                                if (ui.negativePrompt.isNotBlank()) append("\n\nNegative: ").append(ui.negativePrompt.trim())
                                result.imageUrl?.let { append("\n\nImage: ").append(it) }
                            }, "分享外部生图提示词")
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            Text(
                "提示：外部接口的计费、内容审核与图片版权由对应服务商负责。应用只负责发送请求与展示结果，不经过任何第三方中转服务器。",
                style = MaterialTheme.typography.bodySmall,
                color = palette.tertiaryLabel,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun rememberResultBitmap(url: String?, base64: String?): Bitmap? {
    val key = url ?: "b64:${base64?.hashCode() ?: 0}"
    val bitmap by produceState<Bitmap?>(initialValue = key.takeIf { url != null }?.let { imageCache.get(it) }, key) {
        value = withContext(Dispatchers.IO) {
            val cached = url?.let { imageCache.get(it) }
            if (cached != null) return@withContext cached
            runCatching {
                val decoded = when {
                    url != null -> imageClient.newCall(
                        Request.Builder().url(url).header("User-Agent", "PromptGeneratorAndroid/1.0.0").build()
                    ).execute().use { response ->
                        if (!response.isSuccessful) null
                        else response.body?.byteStream()?.use { BitmapFactory.decodeStream(it) }
                    }
                    base64 != null -> {
                        val raw = base64.substringAfter("base64,", base64)
                        val bytes = Base64.decode(raw, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    }
                    else -> null
                }
                if (decoded != null && url != null) imageCache.put(url, decoded)
                decoded
            }.getOrNull()
        }
    }
    return bitmap
}
