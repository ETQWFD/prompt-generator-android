package com.etqwfd.promptgenerator.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.etqwfd.promptgenerator.AppViewModelFactory
import com.etqwfd.promptgenerator.BuildConfig
import com.etqwfd.promptgenerator.data.AIModel
import com.etqwfd.promptgenerator.data.AppAppearance
import com.etqwfd.promptgenerator.data.AppConfig
import com.etqwfd.promptgenerator.data.ExternalImageConfig
import com.etqwfd.promptgenerator.data.ExternalImageProtocol
import com.etqwfd.promptgenerator.ui.components.CardDivider
import com.etqwfd.promptgenerator.ui.components.CircleIconButton
import com.etqwfd.promptgenerator.ui.components.GlassCard
import com.etqwfd.promptgenerator.ui.components.IOSAlertDialog
import com.etqwfd.promptgenerator.ui.components.IOSChip
import com.etqwfd.promptgenerator.ui.components.IOSProgress
import com.etqwfd.promptgenerator.ui.components.IOSSegmentedControl
import com.etqwfd.promptgenerator.ui.components.IOSSwitch
import com.etqwfd.promptgenerator.ui.components.IOSTextField
import com.etqwfd.promptgenerator.ui.components.IOSTextLink
import com.etqwfd.promptgenerator.ui.components.IOSTopBar
import com.etqwfd.promptgenerator.ui.components.PrimaryButton
import com.etqwfd.promptgenerator.ui.components.SecondaryButton
import com.etqwfd.promptgenerator.ui.components.SectionHeader
import com.etqwfd.promptgenerator.ui.components.StatBadge
import com.etqwfd.promptgenerator.ui.theme.iosPalette
import com.etqwfd.promptgenerator.viewmodel.SettingsViewModel

@Composable
fun SettingsScreen(
    factory: AppViewModelFactory,
    onBack: () -> Unit,
    onToast: (String) -> Unit
) {
    val vm: SettingsViewModel = viewModel(factory = factory)
    val settings by vm.settings.collectAsState()
    val palette = iosPalette()
    val context = LocalContext.current
    var keyInput by rememberSaveable { mutableStateOf("") }
    var baseUrlInput by rememberSaveable { mutableStateOf("") }
    var modelInput by rememberSaveable { mutableStateOf("") }
    var showKey by rememberSaveable { mutableStateOf(false) }
    var extEndpoint by rememberSaveable { mutableStateOf("") }
    var extKey by rememberSaveable { mutableStateOf("") }
    var extModel by rememberSaveable { mutableStateOf("") }
    var extSize by rememberSaveable { mutableStateOf("1024x1024") }
    var extProtocolName by rememberSaveable { mutableStateOf(ExternalImageProtocol.OPENAI.name) }
    var extBody by rememberSaveable { mutableStateOf("") }
    var extPath by rememberSaveable { mutableStateOf("data.0.url") }
    var showExtKey by rememberSaveable { mutableStateOf(false) }
    var showClearHistory by remember { mutableStateOf(false) }
    var showClearCache by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        keyInput = settings.apiKey
        baseUrlInput = settings.baseUrl
        modelInput = settings.modelId
        val ext = settings.externalImage
        extEndpoint = ext.endpoint
        extKey = ext.apiKey
        extModel = ext.model
        extSize = ext.size
        extProtocolName = ext.protocol.name
        extBody = ext.customBody
        extPath = ext.customImagePath
    }
    LaunchedEffect(settings.modelId) {
        modelInput = settings.modelId
    }
    LaunchedEffect(vm) {
        vm.events.collect { onToast(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .imePadding()
            .padding(bottom = 32.dp)
    ) {
        IOSTopBar(
            title = "设置",
            subtitle = "API、模型、外观与本地数据",
            onBack = onBack
        )

        Column(Modifier.padding(horizontal = 20.dp)) {
            SectionHeader("大模型接口 · 方舟 / 中转")
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Key,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("API Key", style = MaterialTheme.typography.titleSmall, color = palette.label)
                    Spacer(Modifier.weight(1f))
                    StatBadge(if (settings.hasApiKey) "已保存" else "未配置")
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        IOSTextField(
                            value = keyInput,
                            onValueChange = { keyInput = it.trim() },
                            placeholder = "粘贴 API Key（方舟或中转）",
                            minHeight = 50.dp,
                            maxLines = 1,
                            singleLine = true,
                            isPassword = true,
                            showPassword = showKey
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    CircleIconButton(
                        icon = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (showKey) "隐藏" else "显示",
                        onClick = { showKey = !showKey }
                    )
                }
                Spacer(Modifier.height(9.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = palette.success,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "Key 使用 Android Keystore AES-256-GCM 加密，仅存本机。",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryLabel,
                        lineHeight = 18.sp
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton(
                        text = "保存密钥",
                        onClick = { vm.saveApiKey(keyInput) },
                        enabled = keyInput.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryButton(
                        text = "测试连接",
                        onClick = { vm.verify(keyInput, baseUrlInput, settings.modelId) },
                        enabled = keyInput.isNotBlank() && !vm.isTesting,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (vm.isTesting) {
                    Spacer(Modifier.height(9.dp))
                    IOSProgress("正在请求火山方舟，验证模型权限")
                }
                if (!vm.testResult.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        vm.testResult.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (vm.testResult?.contains("成功") == true || vm.testResult?.contains("已连接") == true) {
                            palette.success
                        } else {
                            palette.danger
                        },
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionHeader("接口线路")
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(16.dp)) {
                Text(
                    "一键填入常见线路，填入后仍可手动修改地址与模型。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryLabel
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IOSChip(
                        text = "火山方舟",
                        selected = baseUrlInput.contains("volces.com"),
                        onClick = {
                            baseUrlInput = AppConfig.DEFAULT_BASE_URL.removeSuffix("/chat/completions")
                            modelInput = AppConfig.DEFAULT_MODEL
                        },
                        modifier = Modifier.weight(1f)
                    )
                    IOSChip(
                        text = "OpenAI",
                        selected = baseUrlInput.contains("api.openai.com"),
                        onClick = {
                            baseUrlInput = "https://api.openai.com/v1"
                            modelInput = "gpt-4o-mini"
                        },
                        modifier = Modifier.weight(1f)
                    )
                    IOSChip(
                        text = "中转",
                        selected = baseUrlInput.contains("your-relay"),
                        onClick = {
                            baseUrlInput = "https://your-relay.com/v1"
                            modelInput = "gpt-4o-mini"
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(9.dp))
                Text(
                    "中转一般填 https://你的域名/v1，应用会自动补全 /chat/completions；只填域名也会自动加 /v1。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.tertiaryLabel,
                    lineHeight = 17.sp
                )
            }

            Spacer(Modifier.height(18.dp))
            SectionHeader("API 地址")
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(16.dp)) {
                IOSTextField(
                    value = baseUrlInput,
                    onValueChange = { baseUrlInput = it.trim() },
                    placeholder = AppConfig.DEFAULT_BASE_URL,
                    minHeight = 62.dp,
                    maxLines = 2,
                    singleLine = false
                )
                Spacer(Modifier.height(9.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IOSTextLink(
                        "恢复默认地址",
                        onClick = { baseUrlInput = AppConfig.DEFAULT_BASE_URL }
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        "默认北京地域",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.tertiaryLabel
                    )
                }
                Spacer(Modifier.height(11.dp))
                PrimaryButton(
                    text = "保存地址",
                    onClick = { vm.saveBaseUrl(baseUrlInput) },
                    enabled = baseUrlInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(20.dp))
            SectionHeader("默认模型")
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(0.dp)) {
                AIModel.presets.forEachIndexed { index, model ->
                    ModelRow(
                        model = model,
                        selected = settings.modelId == model.id,
                        onClick = { vm.saveModel(model.id) }
                    )
                    if (index != AIModel.presets.lastIndex) {
                        CardDivider(Modifier.padding(start = 58.dp))
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "图片识图会自动使用支持视觉的模型；文本模型用于翻译与推理，速度更快。",
                style = MaterialTheme.typography.bodySmall,
                color = palette.tertiaryLabel,
                lineHeight = 18.sp
            )

            Spacer(Modifier.height(12.dp))
            GlassCard(padding = PaddingValues(16.dp)) {
                Text(
                    "自定义模型 / 接入点 ID",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.label
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "火山方舟控制台创建的推理接入点通常以 ep- 开头。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryLabel
                )
                Spacer(Modifier.height(9.dp))
                IOSTextField(
                    value = modelInput,
                    onValueChange = { modelInput = it.trim() },
                    placeholder = "ep-xxxxxxxxxxxx 或 doubao-seed-1-6-250615",
                    minHeight = 50.dp,
                    maxLines = 1,
                    singleLine = true
                )
                Spacer(Modifier.height(9.dp))
                PrimaryButton(
                    text = "使用这个模型",
                    onClick = { vm.saveModel(modelInput) },
                    enabled = modelInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(24.dp))
            SectionHeader("外部生图 API")
            Spacer(Modifier.height(6.dp))
            Text(
                "不经过第三方中转，直接请求你填写的端点。可用于 OpenAI 兼容服务、Nightmare、SD WebUI 或任意自定义 JSON 接口。",
                style = MaterialTheme.typography.bodySmall,
                color = palette.tertiaryLabel,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(16.dp)) {
                Text("协议类型", style = MaterialTheme.typography.titleSmall, color = palette.label)
                Spacer(Modifier.height(8.dp))
                val protocols = ExternalImageProtocol.entries.toList()
                protocols.chunked(2).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { protocol ->
                            IOSChip(
                                text = protocol.title,
                                selected = extProtocolName == protocol.name,
                                onClick = {
                                    extProtocolName = protocol.name
                                    if (protocol == ExternalImageProtocol.OPENAI && extEndpoint.isBlank()) {
                                        extEndpoint = "https://api.openai.com/v1/images/generations"
                                        extModel = "dall-e-3"
                                    }
                                    if (protocol == ExternalImageProtocol.A1111 && extEndpoint.isBlank()) {
                                        extEndpoint = "http://127.0.0.1:7860/sdapi/v1/txt2img"
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(7.dp))
                }
                Text(
                    ExternalImageProtocol.entries.first { it.name == extProtocolName }.hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryLabel
                )

                Spacer(Modifier.height(14.dp))
                Text("接口地址（完整 URL）", style = MaterialTheme.typography.bodySmall, color = palette.secondaryLabel)
                Spacer(Modifier.height(6.dp))
                IOSTextField(
                    value = extEndpoint,
                    onValueChange = { extEndpoint = it.trim() },
                    placeholder = "https://your-api.example.com/v1/images/generations",
                    minHeight = 62.dp,
                    maxLines = 2
                )

                Spacer(Modifier.height(12.dp))
                Text("API Key（可留空，使用本地接口时通常不需要）", style = MaterialTheme.typography.bodySmall, color = palette.secondaryLabel)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IOSTextField(
                        value = extKey,
                        onValueChange = { extKey = it },
                        placeholder = "sk-... 或接口方要求的 Key",
                        minHeight = 50.dp,
                        maxLines = 1,
                        singleLine = true,
                        isPassword = true,
                        showPassword = showExtKey,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    CircleIconButton(
                        icon = if (showExtKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (showExtKey) "隐藏 Key" else "显示 Key",
                        onClick = { showExtKey = !showExtKey }
                    )
                }
                Text(
                    "同样使用 Android Keystore AES-256-GCM 加密，仅保存在本机。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.tertiaryLabel,
                    modifier = Modifier.padding(top = 6.dp)
                )

                Spacer(Modifier.height(12.dp))
                Text("模型 / 尺寸", style = MaterialTheme.typography.bodySmall, color = palette.secondaryLabel)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IOSTextField(
                        value = extModel,
                        onValueChange = { extModel = it.trim() },
                        placeholder = "模型名称",
                        minHeight = 50.dp,
                        maxLines = 1,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IOSTextField(
                        value = extSize,
                        onValueChange = { extSize = it.trim() },
                        placeholder = "1024x1024",
                        minHeight = 50.dp,
                        maxLines = 1,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (extProtocolName == ExternalImageProtocol.CUSTOM.name) {
                    Spacer(Modifier.height(12.dp))
                    Text("自定义请求体模板", style = MaterialTheme.typography.bodySmall, color = palette.secondaryLabel)
                    Spacer(Modifier.height(6.dp))
                    IOSTextField(
                        value = extBody,
                        onValueChange = { extBody = it },
                        placeholder = "使用 {{prompt}}、{{negative_prompt}}、{{width}}、{{height}}、{{model}} 占位",
                        minHeight = 110.dp,
                        maxLines = 7
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("图片字段路径", style = MaterialTheme.typography.bodySmall, color = palette.secondaryLabel)
                    Spacer(Modifier.height(6.dp))
                    IOSTextField(
                        value = extPath,
                        onValueChange = { extPath = it.trim() },
                        placeholder = "data.0.url / images.0 / output.0",
                        minHeight = 50.dp,
                        maxLines = 1,
                        singleLine = true
                    )
                    Text(
                        "字段可以是 http 图片链接、data:image base64 或纯 base64 字符串。",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.tertiaryLabel,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    text = "保存外部生图配置",
                    onClick = {
                        vm.saveExternalImage(
                            ExternalImageConfig(
                                endpoint = extEndpoint,
                                apiKey = extKey,
                                protocol = ExternalImageProtocol.entries.firstOrNull { it.name == extProtocolName }
                                    ?: ExternalImageProtocol.OPENAI,
                                model = extModel,
                                size = extSize.ifBlank { "1024x1024" },
                                customBody = extBody,
                                customImagePath = extPath
                            )
                        )
                    },
                    enabled = extEndpoint.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(20.dp))
            SectionHeader("外观")
            Spacer(Modifier.height(8.dp))
            IOSSegmentedControl(
                options = AppAppearance.entries.toList(),
                selected = settings.appearance,
                label = { it.title },
                onSelect = vm::setAppearance
            )

            Spacer(Modifier.height(20.dp))
            SectionHeader("更新")
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.accent.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("自动检查更新", style = MaterialTheme.typography.titleSmall, color = palette.label)
                        Text(
                            "启动时每天最多检查一次 GitHub Releases",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryLabel
                        )
                    }
                    IOSSwitch(
                        checked = settings.autoCheckUpdate,
                        onCheckedChange = vm::setAutoCheckUpdate
                    )
                }
                CardDivider(Modifier.padding(vertical = 13.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("当前版本", style = MaterialTheme.typography.bodyMedium, color = palette.label)
                        Text(
                            "v${BuildConfig.VERSION_NAME} · 语义化版本比较",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryLabel
                        )
                    }
                    if (vm.isCheckingUpdate) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = palette.accent
                        )
                    } else {
                        TextButton(onClick = vm::checkUpdate) {
                            Text("检查更新", color = palette.accent)
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionHeader("本地数据")
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(0.dp)) {
                DataActionRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "清空历史记录",
                    subtitle = "删除全部已保存的提示语（不可恢复）",
                    tint = palette.danger,
                    onClick = { showClearHistory = true }
                )
                CardDivider(Modifier.padding(start = 58.dp))
                DataActionRow(
                    icon = Icons.Rounded.Storage,
                    title = "清理缓存",
                    subtitle = "清除拍照临时文件与图片缓存，不影响历史",
                    tint = palette.accent,
                    onClick = { showClearCache = true }
                )
            }

            Spacer(Modifier.height(20.dp))
            GlassCard(padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Cloud,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text("开源项目", style = MaterialTheme.typography.titleSmall, color = palette.label)
                        Text(
                            "github.com/ETQWFD/prompt-generator · MIT License",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showClearHistory) {
        IOSAlertDialog(
            title = "清空历史记录？",
            message = "所有提示语、收藏与备注将被永久删除，此操作不可撤销。",
            confirmLabel = "清空",
            destructive = true,
            onConfirm = {
                vm.clearHistory()
                showClearHistory = false
            },
            onDismiss = { showClearHistory = false }
        )
    }
    if (showClearCache) {
        IOSAlertDialog(
            title = "清理缓存？",
            message = "将删除拍照临时文件与图片缓存，不会影响历史记录和设置。",
            confirmLabel = "清理",
            onConfirm = {
                vm.clearCache(context)
                showClearCache = false
            },
            onDismiss = { showClearCache = false }
        )
    }
}

@Composable
private fun ModelRow(
    model: AIModel,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = iosPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (selected) palette.accent.copy(alpha = 0.14f) else palette.secondaryBackground
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(palette.tertiaryLabel.copy(alpha = 0.35f))
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(model.name, style = MaterialTheme.typography.bodyLarge, color = palette.label)
                if (model.supportsVision) {
                    Spacer(Modifier.width(6.dp))
                    StatBadge("多模态")
                }
            }
            Text(model.detail, style = MaterialTheme.typography.bodySmall, color = palette.secondaryLabel)
        }
    }
}

@Composable
private fun DataActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit
) {
    val palette = iosPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = tint)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.secondaryLabel)
        }
    }
}
