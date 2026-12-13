package com.etqwfd.promptgenerator.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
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
import com.etqwfd.promptgenerator.data.TranslationDirection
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
import com.etqwfd.promptgenerator.viewmodel.TranslateViewModel

@Composable
fun TranslateScreen(
    container: AppContainer,
    factory: AppViewModelFactory,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val vm: TranslateViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsState()
    val settings by container.settings.settings.collectAsState()
    val palette = iosPalette()
    val context = LocalContext.current

    LaunchedEffect(vm) {
        vm.events.collect { onToast(it) }
    }

    val cursorTransition = rememberInfiniteTransition(label = "translateCursor")
    val cursorAlpha by cursorTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "translateCursorAlpha"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .imePadding()
            .padding(bottom = 32.dp)
    ) {
        IOSTopBar(
            title = "中英互译",
            subtitle = "保留专业术语、权重语法与换行结构",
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
                            "翻译需要配置火山方舟 API Key",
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
                options = TranslationDirection.entries.toList(),
                selected = ui.direction,
                label = { it.title },
                onSelect = vm::setDirection
            )

            Spacer(Modifier.height(18.dp))
            SectionHeader(
                "原文",
                trailing = {
                    if (ui.input.isNotEmpty()) {
                        IOSTextLink("清空", onClick = vm::clear)
                    }
                }
            )
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(14.dp)) {
                IOSTextField(
                    value = ui.input,
                    onValueChange = {
                        vm.setInput(it.take(3000))
                        vm.dismissError()
                    },
                    placeholder = ui.direction.placeholder,
                    minHeight = 128.dp,
                    maxLines = 10
                )
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IOSTextLink("清空并互换方向", onClick = vm::swap)
                    Spacer(Modifier.weight(1f))
                    Text("${ui.input.length} / 3000", style = MaterialTheme.typography.bodySmall, color = palette.tertiaryLabel)
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(
                    text = if (ui.isWorking) "正在翻译" else "开始翻译",
                    onClick = vm::translate,
                    enabled = ui.input.isNotBlank() && !ui.isWorking,
                    loading = ui.isWorking,
                    icon = Icons.Rounded.Translate,
                    modifier = Modifier.weight(1.6f)
                )
                SecondaryButton(
                    text = "互换",
                    onClick = vm::swap,
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.SwapHoriz
                )
            }

            if (ui.error != null) {
                Spacer(Modifier.height(14.dp))
                InlineError(
                    message = ui.error.orEmpty(),
                    onRetry = vm::translate,
                    onSecondary = vm::dismissError,
                    secondaryLabel = "关闭"
                )
            }

            Spacer(Modifier.height(24.dp))
            SectionHeader(
                "译文",
                trailing = {
                    if (ui.output.isNotBlank()) {
                        StatBadge(if (ui.savedToHistory) "已保存" else "已完成")
                    }
                }
            )
            Spacer(Modifier.height(8.dp))
            GlassCard(
                padding = PaddingValues(17.dp),
                modifier = Modifier.heightIn(min = 150.dp)
            ) {
                if (ui.output.isBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp),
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
                                Icons.Rounded.Language,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (ui.isWorking) "正在翻译..." else "翻译结果会显示在这里",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryLabel
                        )
                        if (ui.isWorking) {
                            Spacer(Modifier.height(9.dp))
                            IOSProgress("流式输出中")
                        }
                    }
                } else {
                    SelectionContainer {
                        Text(
                            text = ui.output + if (ui.isWorking && cursorAlpha > 0.35f) "▍" else "",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.label,
                            lineHeight = 25.sp
                        )
                    }
                    Spacer(Modifier.height(7.dp))
                    Text("${ui.output.length} 字符", style = MaterialTheme.typography.bodySmall, color = palette.tertiaryLabel)
                }
            }

            if (ui.output.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton(
                        text = "复制译文",
                        onClick = {
                            if (copyText(context, ui.output)) onToast("译文已复制")
                        },
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.ContentCopy
                    )
                    SecondaryButton(
                        text = "分享",
                        onClick = { shareText(context, ui.output, "提示语译文") },
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.ContentCopy
                    )
                }
                Spacer(Modifier.height(8.dp))
                SecondaryButton(
                    text = "以译文为新原文继续翻译",
                    onClick = vm::swap,
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Rounded.Refresh
                )
            }
        }
    }
}
