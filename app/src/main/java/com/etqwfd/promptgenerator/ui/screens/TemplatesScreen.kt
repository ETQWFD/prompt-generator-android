package com.etqwfd.promptgenerator.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.etqwfd.promptgenerator.AppViewModelFactory
import com.etqwfd.promptgenerator.data.ImageTechnique
import com.etqwfd.promptgenerator.data.PromptTemplate
import com.etqwfd.promptgenerator.data.TemplateBundle
import com.etqwfd.promptgenerator.data.TemplateCategory
import com.etqwfd.promptgenerator.ui.components.GlassCard
import com.etqwfd.promptgenerator.ui.components.IOSChip
import com.etqwfd.promptgenerator.ui.components.IOSProgress
import com.etqwfd.promptgenerator.ui.components.IOSSegmentedControl
import com.etqwfd.promptgenerator.ui.components.IOSTextField
import com.etqwfd.promptgenerator.ui.components.IOSTopBar
import com.etqwfd.promptgenerator.ui.components.StatBadge
import com.etqwfd.promptgenerator.ui.theme.iosPalette
import com.etqwfd.promptgenerator.util.copyText
import com.etqwfd.promptgenerator.util.shareText
import com.etqwfd.promptgenerator.viewmodel.TemplatesViewModel

@Composable
fun TemplatesScreen(
    factory: AppViewModelFactory,
    onBack: () -> Unit,
    onToast: (String) -> Unit,
    initialTab: Int = 0
) {
    val vm: TemplatesViewModel = viewModel(factory = factory)
    val bundle = vm.bundle
    val palette = iosPalette()
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab) }
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }

    val categories = remember(bundle, query, selectedCategory) {
        bundle?.categories?.mapNotNull { category ->
            if (selectedCategory != null && category.id != selectedCategory) return@mapNotNull null
            val templates = if (query.isBlank()) {
                category.templates
            } else {
                category.templates.filter { template ->
                    template.title.contains(query, true) ||
                        template.prompt.contains(query, true) ||
                        template.tags.any { it.contains(query, true) }
                }
            }
            if (templates.isEmpty()) null else category.copy(templates = templates)
        }.orEmpty()
    }
    val techniques = remember(bundle, query) {
        bundle?.techniques?.filter { technique ->
            query.isBlank() || technique.title.contains(query, true) ||
                technique.detail.contains(query, true) || technique.tag.contains(query, true)
        }.orEmpty()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        IOSTopBar(
            title = "提示词百宝箱",
            subtitle = "23 分类 · 123 模板 · 24 条生图技巧",
            onBack = onBack
        )

        Column(Modifier.padding(horizontal = 20.dp)) {
            IOSSegmentedControl(
                options = listOf(0, 1),
                selected = selectedTab,
                label = { if (it == 0) "提示词模板" else "生图技巧" },
                onSelect = {
                    selectedTab = it
                    selectedCategory = null
                }
            )
            Spacer(Modifier.height(12.dp))
            Box {
                IOSTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = if (selectedTab == 0) "搜索模板、分类或关键词" else "搜索技巧标签或内容",
                    minHeight = 46.dp,
                    maxLines = 1,
                    singleLine = true
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        if (selectedTab == 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IOSChip(
                    text = "全部",
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null }
                )
                bundle?.categories?.forEach { category ->
                    IOSChip(
                        text = category.title,
                        selected = selectedCategory == category.id,
                        onClick = { selectedCategory = category.id }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        when {
            vm.isLoading -> {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    IOSProgress("正在载入提示词百宝箱")
                }
            }
            vm.error != null -> {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            vm.error.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryLabel
                        )
                        Spacer(Modifier.height(10.dp))
                        TextButton(onClick = vm::load) {
                            Text("重新加载", color = palette.accent)
                        }
                    }
                }
            }
            selectedTab == 0 -> {
                if (categories.isEmpty()) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("没有找到匹配的模板", color = palette.secondaryLabel)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 30.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        categories.forEach { category ->
                            item(key = "header-${category.id}") {
                                CategoryHeader(category)
                            }
                            items(category.templates, key = { it.id }) { template ->
                                TemplateCard(
                                    template = template,
                                    onCopy = {
                                        if (copyText(context, template.prompt, template.title)) onToast("模板已复制")
                                    },
                                    onShare = { shareText(context, template.prompt, template.title) }
                                )
                            }
                        }
                    }
                }
            }
            else -> {
                if (techniques.isEmpty()) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("没有找到匹配的生图技巧", color = palette.secondaryLabel)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 30.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "tech-header") {
                            Column(Modifier.padding(top = 4.dp, bottom = 2.dp)) {
                                Text(
                                    "Nanobanana Pro 生图技巧",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.label
                                )
                                Text(
                                    "24 条经过验证的结构、镜头、光影与防崩坏经验",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.secondaryLabel
                                )
                            }
                        }
                        items(techniques, key = { it.id }) { technique ->
                            TechniqueCard(technique)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryHeader(category: TemplateCategory) {
    val palette = iosPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(category.title, style = MaterialTheme.typography.titleMedium, color = palette.label)
            Text(category.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.secondaryLabel)
        }
        StatBadge("${category.templates.size} 条")
    }
}

@Composable
private fun TemplateCard(
    template: PromptTemplate,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val palette = iosPalette()
    GlassCard(padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                template.title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.label,
                modifier = Modifier.weight(1f)
            )
            if (template.tags.isNotEmpty()) {
                StatBadge(template.tags.first())
            }
        }
        Spacer(Modifier.height(7.dp))
        SelectionContainer {
            Text(
                template.prompt,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryLabel,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 21.sp
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onCopy, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Icon(
                    Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("复制", style = MaterialTheme.typography.labelMedium, color = palette.accent)
            }
            TextButton(onClick = onShare, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Icon(
                    Icons.Rounded.Share,
                    contentDescription = null,
                    tint = palette.secondaryLabel,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("分享", style = MaterialTheme.typography.labelMedium, color = palette.secondaryLabel)
            }
        }
    }
}

@Composable
private fun TechniqueCard(technique: ImageTechnique) {
    val palette = iosPalette()
    GlassCard(padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                technique.title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.label,
                modifier = Modifier.weight(1f)
            )
            StatBadge(technique.tag)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            technique.detail,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.secondaryLabel,
            lineHeight = 21.sp
        )
    }
}
