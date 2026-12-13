package com.etqwfd.promptgenerator.ui.screens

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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.etqwfd.promptgenerator.AppContainer
import com.etqwfd.promptgenerator.AppViewModelFactory
import com.etqwfd.promptgenerator.data.OptimizeDirection
import com.etqwfd.promptgenerator.ui.components.CircleIconButton
import com.etqwfd.promptgenerator.ui.components.GlassCard
import com.etqwfd.promptgenerator.ui.components.IOSChip
import com.etqwfd.promptgenerator.ui.components.IOSProgress
import com.etqwfd.promptgenerator.ui.components.IOSSegmentedControl
import com.etqwfd.promptgenerator.ui.components.IOSSwitch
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
import com.etqwfd.promptgenerator.viewmodel.OptimizeViewModel

@Composable
fun OptimizeScreen(
    container: AppContainer,
    factory: AppViewModelFactory,
    onNavigate: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val vm: OptimizeViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsState()
    val settings by container.settings.settings.collectAsState()
    val palette = iosPalette()
    val context = LocalContext.current
    var compareTab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(vm) {
        vm.events.collect { onToast(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .imePadding()
            .padding(bottom = 30.dp)
    ) {
        IOSTopBar(
            title = "提示语优化",
            subtitle = "保留原意，补齐画质、细节、构图与光影",
            actions = {
                CircleIconButton(
                    icon = Icons.Rounded.History,
                    contentDescription = "历史记录",
                    onClick = { onNavigate("history") }
                )
            }
        )

        Column(Modifier.padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = palette.success,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "自动防畸形 · 自动补充负面提示词",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryLabel
                )
            }

            Spacer(Modifier.height(20.dp))
            SectionHeader("原始提示语")
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(14.dp)) {
                IOSTextField(
                    value = ui.input,
                    onValueChange = {
                        vm.setInput(it.take(2000))
                        vm.dismissError()
                    },
                    placeholder = "粘贴需要优化的提示语，例如：一个女孩站在海边，日落，胶片质感",
                    minHeight = 128.dp,
                    maxLines = 10
                )
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!settings.hasApiKey) {
                        IOSTextLink("配置 Key 解锁 AI 深度优化", onClick = { onNavigate("settings") })
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        "${ui.input.length} / 2000",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.tertiaryLabel
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionHeader("优化方向 · 可多选")
            Spacer(Modifier.height(9.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OptimizeDirection.entries.forEach { direction ->
                    IOSChip(
                        text = direction.title,
                        selected = direction in ui.directions,
                        onClick = { vm.toggleDirection(direction) }
                    )
                }
            }

            Spacer(Modifier.height(17.dp))
            GlassCard(padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("补充负面提示词", style = MaterialTheme.typography.titleSmall, color = palette.label)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "覆盖畸形手、五官扭曲、多余肢体等问题",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryLabel
                        )
                    }
                    IOSSwitch(checked = ui.addNegative, onCheckedChange = vm::setAddNegative)
                }
            }

            Spacer(Modifier.height(17.dp))
            PrimaryButton(
                text = if (ui.isWorking) "正在优化提示语" else "开始优化",
                onClick = { vm.optimize(false) },
                enabled = ui.input.isNotBlank() && !ui.isWorking,
                loading = ui.isWorking,
                icon = Icons.Rounded.AutoFixHigh,
                modifier = Modifier.fillMaxWidth()
            )
            if (settings.hasApiKey && !ui.isWorking) {
                Spacer(Modifier.height(9.dp))
                SecondaryButton(
                    text = "仅使用离线增强",
                    onClick = { vm.optimize(true) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (ui.error != null) {
                Spacer(Modifier.height(14.dp))
                InlineError(
                    message = ui.error.orEmpty(),
                    onRetry = { vm.optimize(false) },
                    onSecondary = { vm.optimize(true) },
                    secondaryLabel = "离线增强"
                )
            }

            Spacer(Modifier.height(24.dp))
            SectionHeader(
                "优化对比",
                trailing = {
                    if (ui.hasResult) {
                        StatBadge(if (ui.optimized.length >= ui.original.length) "细节已增强" else "表达更精炼")
                    }
                }
            )
            Spacer(Modifier.height(9.dp))
            IOSSegmentedControl(
                options = listOf(0, 1),
                selected = compareTab,
                label = { if (it == 0) "优化后" else "原提示语" },
                onSelect = { compareTab = it }
            )

            Spacer(Modifier.height(10.dp))
            if (!ui.hasResult) {
                GlassCard(modifier = Modifier.heightIn(min = 170.dp), padding = PaddingValues(18.dp)) {
                    Box(Modifier.fillMaxWidth().heightIn(min = 140.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(24.dp)
                                    )
                            }
                            Spacer(Modifier.height(11.dp))
                            Text(
                                "优化结果会显示在这里",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.secondaryLabel
                            )
                            if (ui.isWorking) {
                                Spacer(Modifier.height(10.dp))
                                IOSProgress("正在分析语义与画面细节")
                            }
                        }
                    }
                }
            } else {
                val content = if (compareTab == 0) ui.optimized else ui.original
                GlassCard(padding = PaddingValues(17.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (compareTab == 0) "优化后提示语" else "原始提示语",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (compareTab == 0) palette.success else palette.secondaryLabel
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "${content.length} 字",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.tertiaryLabel
                        )
                    }
                    Spacer(Modifier.height(9.dp))
                    SelectionContainer {
                        Text(
                            content,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.label,
                            lineHeight = 25.sp
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    SecondaryButton(
                        text = "复制这段",
                        onClick = {
                            if (copyText(context, content)) onToast("已复制到剪贴板")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.ContentCopy
                    )
                }
            }

            if (ui.hasResult && ui.negative.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                GlassCard(padding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = palette.success,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text("负面提示词 Negative Prompt", style = MaterialTheme.typography.titleSmall, color = palette.label)
                        Spacer(Modifier.weight(1f))
                        Text("防畸形", style = MaterialTheme.typography.labelSmall, color = palette.success)
                    }
                    Spacer(Modifier.height(8.dp))
                    SelectionContainer {
                        Text(
                            ui.negative,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryLabel,
                            lineHeight = 19.sp
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton(
                        text = "复制负面词",
                        onClick = {
                            if (copyText(context, ui.negative, "负面提示词")) onToast("负面提示词已复制")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.ContentCopy
                    )
                }
            }

            if (ui.hasResult && ui.notes.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                GlassCard(padding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = palette.warning,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text("优化说明", style = MaterialTheme.typography.titleSmall, color = palette.label)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        ui.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryLabel,
                        lineHeight = 19.sp
                    )
                }
            }

            if (ui.hasResult) {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton(
                        text = "复制优化结果",
                        onClick = {
                            if (copyText(context, ui.optimized)) onToast("已复制优化结果")
                        },
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.ContentCopy
                    )
                    SecondaryButton(
                        text = "分享",
                        onClick = { shareText(context, ui.optimized, "提示语优化结果") },
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Share
                    )
                }
                Spacer(Modifier.height(12.dp))
                TextButton(
                    onClick = {
                        copyText(context, ui.optimized + "\n\nNegative prompt: " + ui.negative)
                        onToast("提示语与负面词已一起复制")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("复制完整组合（提示语 + 负面词）", color = palette.accent)
                }
            }
        }
    }
}
