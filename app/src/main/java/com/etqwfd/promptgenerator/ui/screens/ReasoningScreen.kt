package com.etqwfd.promptgenerator.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.etqwfd.promptgenerator.AppContainer
import com.etqwfd.promptgenerator.AppViewModelFactory
import com.etqwfd.promptgenerator.data.ReasoningMode
import com.etqwfd.promptgenerator.ui.components.GlassCard
import com.etqwfd.promptgenerator.ui.components.IOSProgress
import com.etqwfd.promptgenerator.ui.components.IOSSegmentedControl
import com.etqwfd.promptgenerator.ui.components.IOSTextField
import com.etqwfd.promptgenerator.ui.components.IOSTextLink
import com.etqwfd.promptgenerator.ui.components.IOSTopBar
import com.etqwfd.promptgenerator.ui.components.InlineError
import com.etqwfd.promptgenerator.ui.components.PrimaryButton
import com.etqwfd.promptgenerator.ui.components.SecondaryButton
import com.etqwfd.promptgenerator.ui.components.SectionHeader
import com.etqwfd.promptgenerator.ui.components.StatBadge
import com.etqwfd.promptgenerator.ui.theme.iosPalette
import com.etqwfd.promptgenerator.util.copyText
import com.etqwfd.promptgenerator.util.shareText
import com.etqwfd.promptgenerator.viewmodel.ReasoningViewModel

@Composable
fun ReasoningScreen(
    initialMode: ReasoningMode,
    container: AppContainer,
    factory: AppViewModelFactory,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val vm: ReasoningViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsState()
    val settings by container.settings.settings.collectAsState()
    val palette = iosPalette()
    val context = LocalContext.current

    LaunchedEffect(initialMode) {
        if (ui.mode != initialMode) vm.setMode(initialMode)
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
            title = ui.mode.title,
            subtitle = ui.mode.summary,
            onBack = onBack
        )

        Column(Modifier.padding(horizontal = 20.dp)) {
            if (!settings.hasApiKey) {
                GlassCard(padding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = palette.warning,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "此功能需要配置火山方舟 API Key",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryLabel,
                            modifier = Modifier.weight(1f)
                        )
                        IOSTextLink("去配置", onClick = { onNavigate("settings") })
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            IOSSegmentedControl(
                options = ReasoningMode.entries.toList(),
                selected = ui.mode,
                label = { it.title },
                onSelect = vm::setMode
            )

            Spacer(Modifier.height(18.dp))
            SectionHeader(
                if (ui.mode == ReasoningMode.REVERSE) "描述目标结果" else "输入现有提示语"
            )
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(14.dp)) {
                IOSTextField(
                    value = ui.input,
                    onValueChange = {
                        vm.setInput(it.take(3000))
                        vm.dismissError()
                    },
                    placeholder = ui.mode.placeholder,
                    minHeight = 132.dp,
                    maxLines = 11
                )
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (ui.mode == ReasoningMode.REVERSE) Icons.Rounded.ArrowBack else Icons.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        if (ui.mode == ReasoningMode.REVERSE) "从结果反推出提示语" else "从提示语推导画面与风险",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryLabel
                    )
                    Spacer(Modifier.weight(1f))
                    Text("${ui.input.length} / 3000", style = MaterialTheme.typography.bodySmall, color = palette.tertiaryLabel)
                }
            }

            Spacer(Modifier.height(14.dp))
            PrimaryButton(
                text = when {
                    ui.isWorking && ui.mode == ReasoningMode.REVERSE -> "正在反推"
                    ui.isWorking -> "正在推演"
                    ui.mode == ReasoningMode.REVERSE -> "开始反推"
                    else -> "开始预判"
                },
                onClick = vm::run,
                enabled = ui.input.isNotBlank() && !ui.isWorking,
                loading = ui.isWorking,
                icon = Icons.Rounded.Psychology,
                modifier = Modifier.fillMaxWidth()
            )

            if (ui.error != null) {
                Spacer(Modifier.height(14.dp))
                InlineError(
                    message = ui.error.orEmpty(),
                    onRetry = vm::run,
                    onSecondary = vm::dismissError,
                    secondaryLabel = "关闭"
                )
            }
            if (ui.isWorking) {
                Spacer(Modifier.height(12.dp))
                IOSProgress("AI 正在分析结构、语义与画面要素")
            }

            Spacer(Modifier.height(24.dp))
            SectionHeader(
                "推演结果",
                trailing = {
                    if (ui.hasResult) {
                        StatBadge(if (ui.savedToHistory) "已保存" else "已完成")
                    }
                }
            )
            Spacer(Modifier.height(9.dp))

            if (!ui.hasResult) {
                GlassCard(modifier = Modifier.heightIn(min = 180.dp), padding = PaddingValues(18.dp)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 150.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Psychology,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(25.dp)
                                    )
                            }
                            Spacer(Modifier.height(11.dp))
                            Text(
                                "推演结果会显示在这里",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.secondaryLabel
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (ui.mode == ReasoningMode.REVERSE) "将输出提示语、关键要素与负面提示词"
                                else "将输出预期画面、可能偏差与改进建议",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.tertiaryLabel
                            )
                        }
                    }
                }
            } else {
                if (ui.sections.isNotEmpty()) {
                    ui.sections.forEachIndexed { index, section ->
                        GlassCard(padding = PaddingValues(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    section.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (section.title.contains("负面")) palette.danger else palette.accent
                                )
                                Spacer(Modifier.weight(1f))
                                Text(
                                    "${section.content.length} 字",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.tertiaryLabel
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            SelectionContainer {
                                Text(
                                    section.content,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (section.title.contains("负面")) palette.secondaryLabel else palette.label,
                                    lineHeight = 24.sp
                                )
                            }
                            if (section.title.contains("负面")) {
                                Spacer(Modifier.height(10.dp))
                                SecondaryButton(
                                    text = "复制负面提示词",
                                    onClick = {
                                        if (copyText(context, section.content, "负面提示词")) onToast("负面提示词已复制")
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    icon = Icons.Rounded.ContentCopy
                                )
                            }
                        }
                        if (index != ui.sections.lastIndex) Spacer(Modifier.height(12.dp))
                    }
                } else {
                    GlassCard(padding = PaddingValues(16.dp)) {
                        SelectionContainer {
                            Text(
                                ui.raw,
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.label,
                                lineHeight = 25.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton(
                        text = "复制完整结果",
                        onClick = {
                            if (copyText(context, ui.raw)) onToast("完整结果已复制")
                        },
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.ContentCopy
                    )
                    SecondaryButton(
                        text = "分享",
                        onClick = { shareText(context, ui.raw, ui.mode.title) },
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Share
                    )
                }
            }
        }
    }
}
