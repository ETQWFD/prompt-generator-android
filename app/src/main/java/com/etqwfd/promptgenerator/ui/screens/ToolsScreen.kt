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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.etqwfd.promptgenerator.AppContainer
import com.etqwfd.promptgenerator.AppViewModelFactory
import com.etqwfd.promptgenerator.ui.components.GlassCard
import com.etqwfd.promptgenerator.ui.components.IOSTopBar
import com.etqwfd.promptgenerator.ui.components.SectionHeader
import com.etqwfd.promptgenerator.ui.theme.iosPalette
import com.etqwfd.promptgenerator.viewmodel.TemplatesViewModel

@Composable
fun ToolsScreen(
    container: AppContainer,
    factory: AppViewModelFactory,
    onNavigate: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val templatesVm: TemplatesViewModel = viewModel(factory = factory)
    val bundle = templatesVm.bundle
    val palette = iosPalette()
    val templateCount = bundle?.totalTemplates ?: 123
    val categoryCount = bundle?.categories?.size ?: 23
    val techniqueCount = bundle?.techniques?.size ?: 24

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(bottom = 30.dp)
    ) {
        IOSTopBar(
            title = "工具",
            subtitle = "翻译、推理与提示词百宝箱"
        )

        Column(Modifier.padding(horizontal = 20.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(palette.accent, palette.accentSecondary)
                        )
                    )
                    .clickable { onNavigate("templates") }
                    .padding(20.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.CollectionsBookmark,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(Modifier.width(11.dp))
                        Column {
                            Text(
                                "AI 提示词百宝箱",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "复制即用，覆盖主流创作与工作场景",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroBadge("$categoryCount 分类")
                        HeroBadge("$templateCount 模板")
                        HeroBadge("$techniqueCount 生图技巧")
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "浏览全部模板",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        Spacer(Modifier.width(3.dp))
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            GlassCard(
                padding = PaddingValues(16.dp),
                onClick = { onNavigate("external-image") }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.accent.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Link,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text("外部生图 API", style = MaterialTheme.typography.titleSmall, color = palette.label)
                        Text(
                            "直连你的生图 API，不经中转",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryLabel
                        )
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = palette.tertiaryLabel,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            SectionHeader("快捷工具")
            Spacer(Modifier.height(9.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolTile(
                        icon = Icons.Rounded.Translate,
                        title = "中英互译",
                        subtitle = "保留术语与格式",
                        onClick = { onNavigate("translate") },
                        modifier = Modifier.weight(1f)
                    )
                    ToolTile(
                        icon = Icons.Rounded.ArrowBack,
                        title = "反推提示语",
                        subtitle = "从结果反推",
                        onClick = { onNavigate("reasoning-reverse") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolTile(
                        icon = Icons.Rounded.ArrowForward,
                        title = "正向预判",
                        subtitle = "提前发现崩坏风险",
                        onClick = { onNavigate("reasoning-forward") },
                        modifier = Modifier.weight(1f)
                    )
                    ToolTile(
                        icon = Icons.Rounded.MenuBook,
                        title = "模板库",
                        subtitle = "百宝箱与生图技巧",
                        onClick = { onNavigate("templates") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolTile(
                        icon = Icons.Rounded.History,
                        title = "历史记录",
                        subtitle = "搜索、收藏与分享",
                        onClick = { onNavigate("history") },
                        modifier = Modifier.weight(1f)
                    )
                    ToolTile(
                        icon = Icons.Rounded.Lightbulb,
                        title = "生图技巧",
                        subtitle = "24 条实用方法论",
                        onClick = { onNavigate("techniques") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            SectionHeader("写提示语的三个原则")
            Spacer(Modifier.height(9.dp))
            GlassCard(padding = PaddingValues(18.dp)) {
                PrincipleRow(
                    number = "01",
                    title = "先主体，后修饰",
                    detail = "主体 → 动作 → 环境 → 构图 → 镜头 → 光线 → 色彩 → 画质，越靠前权重越高。"
                )
                Spacer(Modifier.height(14.dp))
                PrincipleRow(
                    number = "02",
                    title = "用具体词替代形容词",
                    detail = "写 85mm、侧逆光、浅景深、磨砂玻璃，而不是只写「高级」「好看」。"
                )
                Spacer(Modifier.height(14.dp))
                PrincipleRow(
                    number = "03",
                    title = "默认携带防畸形负面词",
                    detail = "低质量、模糊、多余手指、畸形手、扭曲五官、水印与文字，应覆盖完整。"
                )
            }

            Spacer(Modifier.height(20.dp))
            GlassCard(
                padding = PaddingValues(16.dp),
                onClick = { onNavigate("templates") }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("不知道怎么写？", style = MaterialTheme.typography.titleSmall, color = palette.label)
                        Text(
                            "直接套用模板，或在生成页输入一句想法。",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryLabel
                        )
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = palette.tertiaryLabel,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = iosPalette()
    GlassCard(
        modifier = modifier,
        padding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = palette.label)
        Spacer(Modifier.height(2.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = palette.secondaryLabel
        )
    }
}

@Composable
private fun PrincipleRow(number: String, title: String, detail: String) {
    val palette = iosPalette()
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(palette.accent.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Text(number, style = MaterialTheme.typography.labelSmall, color = palette.accent)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = palette.label)
            Spacer(Modifier.height(2.dp))
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryLabel,
                lineHeight = 19.sp
            )
        }
    }
}

@Composable
private fun HeroBadge(text: String) {
    Box(
        Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}
