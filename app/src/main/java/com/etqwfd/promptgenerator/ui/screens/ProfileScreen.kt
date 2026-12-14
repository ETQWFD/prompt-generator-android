package com.etqwfd.promptgenerator.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.etqwfd.promptgenerator.AppContainer
import com.etqwfd.promptgenerator.AppViewModelFactory
import com.etqwfd.promptgenerator.BuildConfig
import com.etqwfd.promptgenerator.R
import com.etqwfd.promptgenerator.data.AppAppearance
import com.etqwfd.promptgenerator.ui.components.CardDivider
import com.etqwfd.promptgenerator.ui.components.GlassCard
import com.etqwfd.promptgenerator.ui.components.IOSAlertDialog
import com.etqwfd.promptgenerator.ui.components.IOSSegmentedControl
import com.etqwfd.promptgenerator.ui.components.IOSTopBar
import com.etqwfd.promptgenerator.ui.components.SectionHeader
import com.etqwfd.promptgenerator.ui.components.StatBadge
import com.etqwfd.promptgenerator.ui.theme.iosPalette
import com.etqwfd.promptgenerator.util.openUrl
import com.etqwfd.promptgenerator.viewmodel.SettingsViewModel

@Composable
fun ProfileScreen(
    container: AppContainer,
    factory: AppViewModelFactory,
    onNavigate: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val vm: SettingsViewModel = viewModel(factory = factory)
    val settings by vm.settings.collectAsState()
    val records by container.history.records.collectAsState()
    val palette = iosPalette()
    val context = LocalContext.current
    var showAbout by remember { mutableStateOf(false) }

    LaunchedEffect(vm) {
        vm.events.collect { onToast(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(bottom = 30.dp)
    ) {
        IOSTopBar(
            title = "我的",
            subtitle = "配置、历史与关于"
        )

        Column(Modifier.padding(horizontal = 20.dp)) {
            GlassCard(padding = PaddingValues(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.mipmap.ic_launcher),
                        contentDescription = "应用图标",
                        modifier = Modifier
                            .size(62.dp)
                            .clip(RoundedCornerShape(15.dp))
                    )
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "提示语生成器",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.label,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Prompt Generator · v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryLabel
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatBadge("MIT 开源")
                            StatBadge("Compose 原生")
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            GlassCard(padding = PaddingValues(16.dp), onClick = { onNavigate("settings") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (settings.hasApiKey) palette.success.copy(alpha = 0.12f)
                                else palette.warning.copy(alpha = 0.12f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Key,
                            contentDescription = null,
                            tint = if (settings.hasApiKey) palette.success else palette.warning,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text("火山方舟 API", style = MaterialTheme.typography.titleSmall, color = palette.label)
                        Text(
                            if (settings.hasApiKey) "已配置 · ${settings.model.name}" else "未配置，部分 AI 功能受限",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryLabel
                        )
                    }
                    Text(
                        if (settings.hasApiKey) "管理" else "去配置",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent
                    )
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = palette.tertiaryLabel,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            SectionHeader("外观")
            Spacer(Modifier.height(8.dp))
            IOSSegmentedControl(
                options = AppAppearance.entries.toList(),
                selected = settings.appearance,
                label = { it.title },
                onSelect = vm::setAppearance
            )

            Spacer(Modifier.height(22.dp))
            SectionHeader("内容与设置")
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(0.dp)) {
                SettingsRow(
                    icon = Icons.Rounded.History,
                    title = "历史记录",
                    subtitle = "搜索、收藏、复制与分享",
                    trailingText = if (records.isEmpty()) null else "${records.size} 条",
                    onClick = { onNavigate("history") }
                )
                CardDivider(Modifier.padding(start = 58.dp))
                SettingsRow(
                    icon = Icons.Rounded.CollectionsBookmark,
                    title = "提示词百宝箱",
                    subtitle = "23 分类 · 123 模板 · 24 条技巧",
                    onClick = { onNavigate("templates") }
                )
                CardDivider(Modifier.padding(start = 58.dp))
                SettingsRow(
                    icon = Icons.Rounded.SystemUpdate,
                    title = "检查更新",
                    subtitle = "通过 GitHub Releases 获取新版本",
                    trailingContent = {
                        if (vm.isCheckingUpdate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = palette.accent
                            )
                        }
                    },
                    onClick = { vm.checkUpdate() }
                )
                CardDivider(Modifier.padding(start = 58.dp))
                SettingsRow(
                    icon = Icons.Rounded.Apps,
                    title = "图片调用软件",
                    subtitle = "豆包 / 夸克生图与今日额度",
                    onClick = { onNavigate("image-app") }
                )
                CardDivider(Modifier.padding(start = 58.dp))
                SettingsRow(
                    icon = Icons.Rounded.Bolt,
                    title = "Nightmare 连接",
                    subtitle = "本机 API 8820 · token · 直接出图",
                    onClick = { onNavigate("nightmare") }
                )
                CardDivider(Modifier.padding(start = 58.dp))
                SettingsRow(
                    icon = Icons.Rounded.Settings,
                    title = "设置",
                    subtitle = "API Key、模型、缓存与历史",
                    onClick = { onNavigate("settings") }
                )
                CardDivider(Modifier.padding(start = 58.dp))
                SettingsRow(
                    icon = Icons.Rounded.Info,
                    title = "关于",
                    subtitle = "开源协议、项目地址与版本信息",
                    onClick = { showAbout = true }
                )
            }

            Spacer(Modifier.height(22.dp))
            SectionHeader("开源与链接")
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(0.dp)) {
                LinkRow(
                    icon = Icons.Rounded.Code,
                    title = "GitHub 开源仓库",
                    subtitle = "ETQWFD/prompt-generator",
                    onClick = {
                        if (!openUrl(context, "https://github.com/ETQWFD/prompt-generator")) {
                            onToast("无法打开链接")
                        }
                    }
                )
                CardDivider(Modifier.padding(start = 58.dp))
                LinkRow(
                    icon = Icons.Rounded.Person,
                    title = "火山方舟控制台",
                    subtitle = "获取 API Key 与管理模型",
                    onClick = {
                        if (!openUrl(context, "https://console.volcengine.com/ark")) {
                            onToast("无法打开链接")
                        }
                    }
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "本应用基于 MIT License 开源。提示语与设置均保存在本机，API Key 使用 Android Keystore 加密。",
                style = MaterialTheme.typography.bodySmall,
                color = palette.tertiaryLabel,
                lineHeight = 18.sp
            )
        }
    }

    if (showAbout) {
        IOSAlertDialog(
            title = "提示语生成器",
            message = "版本 v${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）\n\n一款原生 Android 提示语创作工具：AI 生成、优化、翻译、正反推理、图片识图、模板库与防畸形负面提示词。\n\nMIT License · Copyright (c) 2026 龙腾OS (ETQWFD)\n\nGitHub: github.com/ETQWFD/prompt-generator",
            confirmLabel = "好的",
            onConfirm = { showAbout = false },
            onDismiss = { showAbout = false },
            showDismiss = false
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailingText: String? = null,
    trailingContent: (@Composable () -> Unit)? = null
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
                .background(palette.accent.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = palette.label)
            Spacer(Modifier.height(1.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.secondaryLabel)
        }
        if (trailingText != null) {
            Text(trailingText, style = MaterialTheme.typography.bodySmall, color = palette.tertiaryLabel)
            Spacer(Modifier.width(5.dp))
        }
        trailingContent?.invoke()
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = palette.tertiaryLabel,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun LinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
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
                .background(palette.accent.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = palette.label)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.secondaryLabel)
        }
        Icon(
            Icons.Rounded.OpenInNew,
            contentDescription = null,
            tint = palette.tertiaryLabel,
            modifier = Modifier.size(17.dp)
        )
    }
}
