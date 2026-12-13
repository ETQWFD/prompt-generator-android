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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.etqwfd.promptgenerator.data.PromptCategory
import com.etqwfd.promptgenerator.data.PromptRecord
import com.etqwfd.promptgenerator.ui.components.CircleIconButton
import com.etqwfd.promptgenerator.ui.components.ClearIconButton
import com.etqwfd.promptgenerator.ui.components.GlassCard
import com.etqwfd.promptgenerator.ui.components.IOSAlertDialog
import com.etqwfd.promptgenerator.ui.components.IOSChip
import com.etqwfd.promptgenerator.ui.components.IOSEmptyState
import com.etqwfd.promptgenerator.ui.components.IOSTextField
import com.etqwfd.promptgenerator.ui.components.IOSTopBar
import com.etqwfd.promptgenerator.ui.components.StatBadge
import com.etqwfd.promptgenerator.ui.theme.IOSPalette
import com.etqwfd.promptgenerator.ui.theme.iosPalette
import com.etqwfd.promptgenerator.util.copyText
import com.etqwfd.promptgenerator.util.formatDate
import com.etqwfd.promptgenerator.util.shareText
import com.etqwfd.promptgenerator.viewmodel.HistoryViewModel

@Composable
fun HistoryScreen(
    factory: AppViewModelFactory,
    onBack: () -> Unit,
    onOpenRecord: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val vm: HistoryViewModel = viewModel(factory = factory)
    val records by vm.records.collectAsState()
    val palette = iosPalette()
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<PromptRecord?>(null) }
    var showClearAll by remember { mutableStateOf(false) }

    val filtered = remember(records, query, favoritesOnly) {
        vm.filter(records, query, favoritesOnly)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        IOSTopBar(
            title = "历史记录",
            subtitle = if (records.isEmpty()) "所有生成结果仅保存在本机" else "共 ${records.size} 条，收藏 ${records.count { it.isFavorite }} 条",
            onBack = onBack,
            actions = {
                if (records.isNotEmpty()) {
                    CircleIconButton(
                        icon = Icons.Rounded.DeleteSweep,
                        contentDescription = "清空历史",
                        onClick = { showClearAll = true },
                        tint = palette.danger
                    )
                }
            }
        )

        Column(Modifier.padding(horizontal = 20.dp)) {
            IOSTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = "搜索标题、内容或分类",
                minHeight = 48.dp,
                maxLines = 1,
                singleLine = true
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IOSChip("全部", !favoritesOnly, { favoritesOnly = false })
                IOSChip("收藏", favoritesOnly, { favoritesOnly = true })
                Spacer(Modifier.weight(1f))
                Text(
                    "${filtered.size} 条结果",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.tertiaryLabel,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        when {
            records.isEmpty() -> {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    IOSEmptyState(
                        icon = Icons.Rounded.Inbox,
                        title = "还没有历史记录",
                        message = "生成、优化、翻译或识图后，结果会自动保存在这里。"
                    )
                }
            }
            filtered.isEmpty() -> {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = palette.tertiaryLabel,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("没有找到匹配的记录", color = palette.secondaryLabel)
                        if (query.isNotBlank() || favoritesOnly) {
                            TextButton(onClick = { query = ""; favoritesOnly = false }) {
                                Text("清除筛选", color = palette.accent)
                            }
                        }
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 30.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { record ->
                        HistoryCard(
                            record = record,
                            onOpen = { onOpenRecord(record.id) },
                            onFavorite = { vm.toggleFavorite(record.id) },
                            onCopy = {
                                if (copyText(context, record.content, record.displayTitle)) onToast("提示语已复制")
                            },
                            onShare = {
                                val text = buildString {
                                    append(record.content)
                                    if (!record.negativePrompt.isNullOrBlank()) {
                                        append("\n\nNegative prompt: ")
                                        append(record.negativePrompt)
                                    }
                                }
                                shareText(context, text, record.displayTitle)
                            },
                            onDelete = { deleteTarget = record }
                        )
                    }
                }
            }
        }
    }

    deleteTarget?.let { target ->
        IOSAlertDialog(
            title = "删除这条记录？",
            message = "「${target.displayTitle}」将被永久删除，操作不可撤销。",
            confirmLabel = "删除",
            destructive = true,
            onConfirm = {
                vm.delete(target.id)
                deleteTarget = null
                onToast("记录已删除")
            },
            onDismiss = { deleteTarget = null }
        )
    }
    if (showClearAll) {
        IOSAlertDialog(
            title = "清空全部历史？",
            message = "共 ${records.size} 条记录，包含收藏内容，全部删除后不可恢复。",
            confirmLabel = "清空",
            destructive = true,
            onConfirm = {
                vm.clear()
                showClearAll = false
                onToast("历史记录已清空")
            },
            onDismiss = { showClearAll = false }
        )
    }
}

@Composable
private fun HistoryCard(
    record: PromptRecord,
    onOpen: () -> Unit,
    onFavorite: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = iosPalette()
    val accent = categoryColor(record.category, palette)
    GlassCard(
        padding = PaddingValues(15.dp),
        onClick = onOpen
    ) {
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
            Column(Modifier.weight(1f)) {
                Text(
                    record.displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        record.category.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                    Text(
                        " · ${formatDate(record.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.tertiaryLabel
                    )
                }
            }
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onFavorite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (record.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = if (record.isFavorite) "取消收藏" else "收藏",
                    tint = if (record.isFavorite) palette.warning else palette.tertiaryLabel,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            record.content,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.secondaryLabel,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 20.sp
        )
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onCopy, contentPadding = PaddingValues(horizontal = 7.dp)) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text("复制", style = MaterialTheme.typography.labelSmall, color = palette.accent)
            }
            TextButton(onClick = onShare, contentPadding = PaddingValues(horizontal = 7.dp)) {
                Icon(Icons.Rounded.Share, contentDescription = null, tint = palette.secondaryLabel, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text("分享", style = MaterialTheme.typography.labelSmall, color = palette.secondaryLabel)
            }
            Spacer(Modifier.weight(1f))
            if (!record.negativePrompt.isNullOrBlank()) {
                StatBadge("含负面词")
                Spacer(Modifier.width(4.dp))
            }
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = "删除",
                    tint = palette.danger.copy(alpha = 0.8f),
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

internal fun categoryIcon(category: PromptCategory) = when (category) {
    PromptCategory.GENERATION -> Icons.Rounded.AutoAwesome
    PromptCategory.OPTIMIZATION -> Icons.Rounded.AutoFixHigh
    PromptCategory.TRANSLATION -> Icons.Rounded.Translate
    PromptCategory.REVERSE -> Icons.Rounded.ArrowBack
    PromptCategory.FORWARD -> Icons.Rounded.ArrowForward
    PromptCategory.IMAGE -> Icons.Rounded.Image
}

internal fun categoryColor(category: PromptCategory, palette: IOSPalette): Color = when (category) {
    PromptCategory.GENERATION -> palette.accent
    PromptCategory.OPTIMIZATION -> palette.accentSecondary
    PromptCategory.TRANSLATION -> Color(0xFF32ADE6)
    PromptCategory.REVERSE -> Color(0xFFAF52DE)
    PromptCategory.FORWARD -> Color(0xFFFF9500)
    PromptCategory.IMAGE -> Color(0xFF30B0C7)
}
