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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.etqwfd.promptgenerator.AppViewModelFactory
import com.etqwfd.promptgenerator.data.PromptRecord
import com.etqwfd.promptgenerator.ui.components.CircleIconButton
import com.etqwfd.promptgenerator.ui.components.GlassCard
import com.etqwfd.promptgenerator.ui.components.IOSAlertDialog
import com.etqwfd.promptgenerator.ui.components.IOSEmptyState
import com.etqwfd.promptgenerator.ui.components.IOSTopBar
import com.etqwfd.promptgenerator.ui.components.SecondaryButton
import com.etqwfd.promptgenerator.ui.components.SectionHeader
import com.etqwfd.promptgenerator.ui.theme.iosPalette
import com.etqwfd.promptgenerator.util.copyText
import com.etqwfd.promptgenerator.util.formatFullDate
import com.etqwfd.promptgenerator.util.shareText
import com.etqwfd.promptgenerator.viewmodel.HistoryViewModel

@Composable
fun RecordDetailScreen(
    recordId: String,
    factory: AppViewModelFactory,
    onBack: () -> Unit,
    onToast: (String) -> Unit
) {
    val vm: HistoryViewModel = viewModel(factory = factory)
    val records by vm.records.collectAsState()
    val record = records.firstOrNull { it.id == recordId }
    val palette = iosPalette()
    val context = LocalContext.current
    var showDelete by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .imePadding()
            .padding(bottom = 32.dp)
    ) {
        IOSTopBar(
            title = "记录详情",
            subtitle = record?.category?.title,
            onBack = onBack,
            actions = {
                if (record != null) {
                    CircleIconButton(
                        icon = if (record.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = if (record.isFavorite) "取消收藏" else "收藏",
                        tint = if (record.isFavorite) palette.warning else palette.tertiaryLabel,
                        onClick = { vm.toggleFavorite(record.id) }
                    )
                    Spacer(Modifier.width(8.dp))
                    CircleIconButton(
                        icon = Icons.Rounded.Share,
                        contentDescription = "分享",
                        onClick = { shareText(context, buildShareText(record), record.displayTitle) }
                    )
                }
            }
        )

        if (record == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                IOSEmptyState(
                    icon = Icons.Rounded.StarBorder,
                    title = "记录不存在",
                    message = "这条记录可能已经被删除。"
                )
            }
            return@Column
        }

        val accent = categoryColor(record.category, palette)
        Column(Modifier.padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        categoryIcon(record.category),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(9.dp))
                Column {
                    Text(
                        record.displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.label
                    )
                    Text(
                        "${record.category.title} · ${formatFullDate(record.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.tertiaryLabel
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionHeader(
                "提示语",
                trailing = {
                    Text(
                        "${record.content.length} 字",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.tertiaryLabel
                    )
                }
            )
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(17.dp)) {
                SelectionContainer {
                    Text(
                        record.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.label,
                        lineHeight = 25.sp
                    )
                }
                Spacer(Modifier.height(12.dp))
                SecondaryButton(
                    text = "复制提示语",
                    onClick = {
                        if (copyText(context, record.content, record.displayTitle)) onToast("提示语已复制")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Rounded.ContentCopy
                )
            }

            if (!record.sourceText.isNullOrBlank()) {
                Spacer(Modifier.height(14.dp))
                GlassCard(padding = PaddingValues(16.dp)) {
                    Text("原始输入", style = MaterialTheme.typography.titleSmall, color = palette.secondaryLabel)
                    Spacer(Modifier.height(6.dp))
                    SelectionContainer {
                        Text(
                            record.sourceText.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryLabel,
                            lineHeight = 21.sp
                        )
                    }
                }
            }

            if (!record.negativePrompt.isNullOrBlank()) {
                Spacer(Modifier.height(14.dp))
                GlassCard(padding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("负面提示词", style = MaterialTheme.typography.titleSmall, color = palette.label)
                        Spacer(Modifier.weight(1f))
                        Text("防畸形", style = MaterialTheme.typography.labelSmall, color = palette.success)
                    }
                    Spacer(Modifier.height(6.dp))
                    SelectionContainer {
                        Text(
                            record.negativePrompt.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryLabel,
                            lineHeight = 19.sp
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton(
                        text = "复制负面提示词",
                        onClick = {
                            if (copyText(context, record.negativePrompt.orEmpty(), "负面提示词")) {
                                onToast("负面提示词已复制")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.ContentCopy
                    )
                }
            }

            if (!record.note.isNullOrBlank()) {
                Spacer(Modifier.height(14.dp))
                GlassCard(padding = PaddingValues(16.dp)) {
                    Text("备注", style = MaterialTheme.typography.titleSmall, color = palette.secondaryLabel)
                    Spacer(Modifier.height(5.dp))
                    Text(
                        record.note.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryLabel,
                        lineHeight = 19.sp
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(
                    text = "复制完整内容",
                    onClick = {
                        if (copyText(context, buildShareText(record))) onToast("完整内容已复制")
                    },
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.ContentCopy
                )
                SecondaryButton(
                    text = "分享",
                    onClick = { shareText(context, buildShareText(record), record.displayTitle) },
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Share
                )
            }

            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.danger.copy(alpha = 0.1f))
                    .clickable { showDelete = true }
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = palette.danger,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("删除这条记录", style = MaterialTheme.typography.labelLarge, color = palette.danger)
                }
            }
        }
    }

    if (showDelete && record != null) {
        IOSAlertDialog(
            title = "删除这条记录？",
            message = "记录将被永久删除，操作不可撤销。",
            confirmLabel = "删除",
            destructive = true,
            onConfirm = {
                vm.delete(record.id)
                showDelete = false
                onToast("记录已删除")
                onBack()
            },
            onDismiss = { showDelete = false }
        )
    }
}

private fun buildShareText(record: PromptRecord): String = buildString {
    append(record.content)
    if (!record.negativePrompt.isNullOrBlank()) {
        append("\n\nNegative prompt: ")
        append(record.negativePrompt)
    }
    if (!record.sourceText.isNullOrBlank()) {
        append("\n\n原始输入：")
        append(record.sourceText)
    }
}
