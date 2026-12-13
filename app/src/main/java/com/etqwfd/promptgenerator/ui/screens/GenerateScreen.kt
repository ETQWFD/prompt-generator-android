package com.etqwfd.promptgenerator.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.etqwfd.promptgenerator.AppContainer
import com.etqwfd.promptgenerator.AppViewModelFactory
import com.etqwfd.promptgenerator.data.GenerateMode
import com.etqwfd.promptgenerator.data.PromptStyle
import com.etqwfd.promptgenerator.ui.components.GlassCard
import com.etqwfd.promptgenerator.ui.components.IOSChip
import com.etqwfd.promptgenerator.ui.components.IOSProgress
import com.etqwfd.promptgenerator.ui.components.IOSTextField
import com.etqwfd.promptgenerator.ui.components.IOSTopBar
import com.etqwfd.promptgenerator.ui.components.IOSTextLink
import com.etqwfd.promptgenerator.ui.components.InlineError
import com.etqwfd.promptgenerator.ui.components.PrimaryButton
import com.etqwfd.promptgenerator.ui.components.SecondaryButton
import com.etqwfd.promptgenerator.ui.components.SectionHeader
import com.etqwfd.promptgenerator.ui.components.StatBadge
import com.etqwfd.promptgenerator.ui.theme.iosPalette
import com.etqwfd.promptgenerator.util.copyText
import com.etqwfd.promptgenerator.util.shareText
import com.etqwfd.promptgenerator.viewmodel.GenerateViewModel

@Composable
fun GenerateScreen(
    container: AppContainer,
    factory: AppViewModelFactory,
    onNavigate: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val vm: GenerateViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsState()
    val settings by container.settings.settings.collectAsState()
    val palette = iosPalette()
    val context = LocalContext.current

    LaunchedEffect(vm) {
        vm.events.collect { onToast(it) }
    }

    val cursorTransition = rememberInfiniteTransition(label = "cursor")
    val cursorAlpha by cursorTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "cursorAlpha"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .imePadding()
            .padding(bottom = 30.dp)
    ) {
        IOSTopBar(
            title = "提示语生成器",
            subtitle = "把脑海里的想法，变成专业、可复现的提示语",
            actions = {
                com.etqwfd.promptgenerator.ui.components.CircleIconButton(
                    icon = Icons.Rounded.History,
                    contentDescription = "历史记录",
                    onClick = { onNavigate("history") }
                )
            }
        )

        Column(Modifier.padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (settings.hasApiKey) palette.success else palette.warning)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (settings.hasApiKey) "火山方舟 API 已配置" else "尚未配置 API Key，可离线起草",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryLabel
                )
                Spacer(Modifier.width(8.dp))
                if (!settings.hasApiKey) {
                    IOSTextLink("去配置", onClick = { onNavigate("settings") })
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionHeader("生成类型")
            Spacer(Modifier.height(9.dp))
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    GenerateMode.entries.take(2).forEach { mode ->
                        ModeTile(
                            mode = mode,
                            selected = ui.mode == mode,
                            onClick = { vm.setMode(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    GenerateMode.entries.drop(2).forEach { mode ->
                        ModeTile(
                            mode = mode,
                            selected = ui.mode == mode,
                            onClick = { vm.setMode(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionHeader("视觉风格")
            Spacer(Modifier.height(9.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PromptStyle.entries.forEach { style ->
                    IOSChip(
                        text = style.title,
                        selected = ui.style == style,
                        onClick = { vm.setStyle(style) }
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            SectionHeader(
                title = "描述你的想法",
                trailing = {
                    if (ui.input.isNotEmpty()) {
                        IOSTextLink("清空", onClick = vm::clearInput)
                    }
                }
            )
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(14.dp)) {
                IOSTextField(
                    value = ui.input,
                    onValueChange = {
                        vm.setInput(it.take(2000))
                        vm.dismissError()
                    },
                    placeholder = ui.mode.hint,
                    minHeight = 116.dp,
                    maxLines = 9
                )
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IOSTextLink(
                        "从模板库找灵感",
                        onClick = { onNavigate("templates") },
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "${ui.input.length} / 2000",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.tertiaryLabel
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                text = if (ui.isGenerating) "正在生成提示语" else "生成提示语",
                onClick = vm::generate,
                enabled = ui.input.isNotBlank() && !ui.isGenerating,
                loading = ui.isGenerating,
                icon = Icons.Rounded.AutoAwesome,
                modifier = Modifier.fillMaxWidth()
            )
            if (ui.isGenerating) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(onClick = vm::cancel) {
                        Text("停止生成", color = palette.secondaryLabel)
                    }
                }
            }

            if (ui.error != null) {
                Spacer(Modifier.height(14.dp))
                InlineError(
                    message = ui.error.orEmpty(),
                    onRetry = vm::generate,
                    onSecondary = vm::dismissError,
                    secondaryLabel = "关闭"
                )
            }

            Spacer(Modifier.height(24.dp))
            SectionHeader(
                "生成结果",
                trailing = {
                    if (ui.output.isNotBlank()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconOnly(
                                icon = Icons.Rounded.ContentCopy,
                                description = "复制",
                                onClick = {
                                    if (copyText(context, ui.output)) onToast("已复制到剪贴板")
                                    else onToast("复制失败")
                                }
                            )
                            IconOnly(
                                icon = Icons.Rounded.Share,
                                description = "分享",
                                onClick = {
                                    if (shareText(context, ui.output)) onToast("已打开分享面板")
                                }
                            )
                        }
                    }
                }
            )
            Spacer(Modifier.height(8.dp))
            GlassCard(
                padding = PaddingValues(17.dp),
                modifier = Modifier.heightIn(min = 190.dp)
            ) {
                if (ui.output.isBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 150.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(palette.accent.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (ui.isGenerating) "正在连接豆包大模型..." else "生成结果会显示在这里",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryLabel
                        )
                        if (ui.isGenerating) {
                            Spacer(Modifier.height(10.dp))
                            IOSProgress("流式输出中")
                        }
                    }
                } else {
                    SelectionContainer {
                        Text(
                            text = ui.output + if (ui.isGenerating && cursorAlpha > 0.35f) "▍" else "",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.label,
                            lineHeight = 25.sp
                        )
                    }
                }
            }

            if (ui.output.isNotBlank()) {
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (ui.usedOffline) {
                        StatBadge("离线草稿")
                        Spacer(Modifier.width(7.dp))
                    }
                    if (ui.savedToHistory) {
                        StatBadge("已保存")
                        Spacer(Modifier.width(7.dp))
                    }
                    Text(
                        "${ui.output.length} 字",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.tertiaryLabel,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton(
                        text = "复制",
                        onClick = {
                            if (copyText(context, ui.output)) onToast("已复制到剪贴板")
                        },
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.ContentCopy
                    )
                    SecondaryButton(
                        text = "分享",
                        onClick = {
                            shareText(context, ui.output)
                        },
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Share
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Text(
                "提示语由豆包大模型生成，建议根据实际模型效果微调。所有内容仅保存在本机。",
                style = MaterialTheme.typography.bodySmall,
                color = palette.tertiaryLabel,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun ModeTile(
    mode: GenerateMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = iosPalette()
    val icon = modeIcon(mode)
    GlassCard(
        modifier = modifier,
        padding = PaddingValues(horizontal = 13.dp, vertical = 13.dp),
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (selected) palette.accent.copy(alpha = 0.16f) else palette.secondaryBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (selected) palette.accent else palette.secondaryLabel,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    mode.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) palette.accent else palette.label
                )
                Text(
                    when (mode) {
                        GenerateMode.IMAGE -> "画面描述"
                        GenerateMode.IMAGE_TO_IMAGE -> "保留与替换"
                        GenerateMode.VIDEO -> "镜头与运动"
                        GenerateMode.COPYWRITING -> "角色与结构"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.tertiaryLabel
                )
            }
        }
    }
}

private fun modeIcon(mode: GenerateMode): ImageVector = when (mode) {
    GenerateMode.IMAGE -> Icons.Rounded.Image
    GenerateMode.IMAGE_TO_IMAGE -> Icons.Rounded.Layers
    GenerateMode.VIDEO -> Icons.Rounded.Videocam
    GenerateMode.COPYWRITING -> Icons.Rounded.Article
}

@Composable
private fun IconOnly(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    val palette = iosPalette()
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(palette.secondaryBackground)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = palette.accent,
            modifier = Modifier.size(17.dp)
        )
    }
}
