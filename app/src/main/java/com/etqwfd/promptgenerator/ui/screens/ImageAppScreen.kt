package com.etqwfd.promptgenerator.ui.screens

import android.content.Context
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.etqwfd.promptgenerator.AppViewModelFactory
import com.etqwfd.promptgenerator.data.ImageAppTarget
import com.etqwfd.promptgenerator.ui.components.GlassCard
import com.etqwfd.promptgenerator.ui.components.IOSAlertDialog
import com.etqwfd.promptgenerator.ui.components.IOSProgress
import com.etqwfd.promptgenerator.ui.components.IOSTextField
import com.etqwfd.promptgenerator.ui.components.IOSTopBar
import com.etqwfd.promptgenerator.ui.components.InlineError
import com.etqwfd.promptgenerator.ui.components.PrimaryButton
import com.etqwfd.promptgenerator.ui.components.SectionHeader
import com.etqwfd.promptgenerator.ui.components.SecondaryButton
import com.etqwfd.promptgenerator.ui.components.StatBadge
import com.etqwfd.promptgenerator.ui.theme.iosPalette
import com.etqwfd.promptgenerator.viewmodel.ImageAppViewModel

@Composable
fun ImageAppScreen(
    factory: AppViewModelFactory,
    onBack: () -> Unit,
    onToast: (String) -> Unit,
    onOpenLogin: (ImageAppTarget) -> Unit = {},
    importedCookie: String? = null,
    onCookieConsumed: () -> Unit = {}
) {
    val vm: ImageAppViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsState()
    val palette = iosPalette()
    val context = LocalContext.current
    var showQuotaConfig by remember { mutableStateOf(false) }

    LaunchedEffect(vm) {
        vm.events.collect { onToast(it) }
    }
    LaunchedEffect(Unit) { vm.refreshPresence() }
    LaunchedEffect(importedCookie) {
        if (!importedCookie.isNullOrBlank()) {
            vm.importCookie(importedCookie)
            onCookieConsumed()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(bottom = 30.dp)
    ) {
        IOSTopBar(
            title = "图片调用软件",
            subtitle = "调用豆包 / 夸克的图片能力",
            onBack = onBack
        )

        Column(Modifier.padding(horizontal = 20.dp)) {
            GlassCard(padding = PaddingValues(16.dp)) {
                Text(
                    "选择一个已安装的生图应用，应用会先检测安装状态，再帮你打开它。额度面板用于记录或从你自己的接口读取剩余次数。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.secondaryLabel,
                    lineHeight = 21.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "额度有三条来源：粘贴登录 Cookie 走豆包 / 夸克的同源接口（和客户端自己的调用一样）、你自建的 HTTP 接口、手动记录。应用不会伪造官方数字，探测失败会把每个端点的 HTTP 码列出来。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.tertiaryLabel,
                    lineHeight = 18.sp
                )
            }

            Spacer(Modifier.height(18.dp))
            SectionHeader("选择生图应用")
            Spacer(Modifier.height(9.dp))
            ImageAppTarget.entries.forEach { target ->
                ImageAppCard(
                    target = target,
                    installed = vm.isInstalled(target),
                    selected = ui.selected == target,
                    onPrimary = {
                        if (vm.isInstalled(target)) vm.askOpen(target) else vm.openApp(target)
                    },
                    onSecondary = {
                        if (vm.isInstalled(target)) vm.askOpen(target) else vm.openApp(target)
                    }
                )
                Spacer(Modifier.height(10.dp))
            }

            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(16.dp)) {
                Text(
                    "不想手动填 Cookie？直接在应用内登录一次，登录完成后自动读取。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryLabel,
                    lineHeight = 18.sp
                )
                Spacer(Modifier.height(10.dp))
                PrimaryButton(
                    text = "打开${ui.selected.title}登录页，自动获取",
                    onClick = { onOpenLogin(ui.selected) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(8.dp))
            SectionHeader("今日额度")
            Spacer(Modifier.height(9.dp))
            GlassCard(padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${ui.selected.title} 账号剩余",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.label
                    )
                    Spacer(Modifier.weight(1f))
                    StatBadge(
                        when {
                            ui.loadingQuota -> "查询中"
                            ui.quota?.source == "official" -> "官方接口"
                            ui.quota?.source == "endpoint" -> "接口读取"
                            ui.quota != null -> "手动记录"
                            else -> "未设置"
                        }
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuotaTile(
                        label = "剩余图片",
                        value = ui.quota?.images?.toString() ?: "--",
                        suffix = ui.quota?.totalImages?.let { " / $it" } ?: " 张",
                        modifier = Modifier.weight(1f)
                    )
                    QuotaTile(
                        label = "剩余视频",
                        value = ui.quota?.videos?.toString() ?: "--",
                        suffix = ui.quota?.totalVideos?.let { " / $it" } ?: " 条",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    SecondaryButton(
                        text = "刷新额度",
                        icon = Icons.Rounded.Refresh,
                        onClick = { vm.refreshQuota() },
                        enabled = !ui.loadingQuota,
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryButton(
                        text = "额度接口",
                        icon = Icons.Rounded.Settings,
                        onClick = { showQuotaConfig = !showQuotaConfig },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (ui.loadingQuota) {
                    Spacer(Modifier.height(10.dp))
                    IOSProgress("正在请求额度接口…")
                }
                ui.quotaError?.let { error ->
                    Spacer(Modifier.height(10.dp))
                    InlineError(error, onRetry = { vm.refreshQuota() })
                }
                if (showQuotaConfig) {
                    Spacer(Modifier.height(14.dp))
                    Text("额度接口（可选）", style = MaterialTheme.typography.titleSmall, color = palette.label)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "自建或第三方 HTTP 接口，GET 返回 JSON。图片/视频字段路径支持点号，例如 data.remaining.images。",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.tertiaryLabel,
                        lineHeight = 17.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    IOSTextField(
                        value = ui.endpointDraft,
                        onValueChange = vm::setEndpoint,
                        placeholder = "https://your-api.com/quota",
                        minHeight = 50.dp,
                        maxLines = 2,
                        singleLine = false
                    )
                    Spacer(Modifier.height(8.dp))
                    IOSTextField(
                        value = ui.keyDraft,
                        onValueChange = vm::setKey,
                        placeholder = "接口密钥（可选）",
                        minHeight = 50.dp,
                        maxLines = 1,
                        singleLine = true,
                        isPassword = true
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) {
                            IOSTextField(
                                value = ui.imagePathDraft,
                                onValueChange = vm::setImagePath,
                                placeholder = "images",
                                minHeight = 48.dp,
                                maxLines = 1,
                                singleLine = true
                            )
                        }
                        Box(Modifier.weight(1f)) {
                            IOSTextField(
                                value = ui.videoPathDraft,
                                onValueChange = vm::setVideoPath,
                                placeholder = "videos",
                                minHeight = 48.dp,
                                maxLines = 1,
                                singleLine = true
                            )
                        }
                    }
                    Spacer(Modifier.height(9.dp))
                    PrimaryButton(
                        text = "保存并查询",
                        onClick = vm::saveQuotaConfig,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                    Text("手动记录今日剩余（每天零点自动重置）", style = MaterialTheme.typography.titleSmall, color = palette.label)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) {
                            IOSTextField(
                                value = ui.manualImagesDraft,
                                onValueChange = vm::setManualImages,
                                placeholder = "剩余图片",
                                minHeight = 48.dp,
                                maxLines = 1,
                                singleLine = true
                            )
                        }
                        Box(Modifier.weight(1f)) {
                            IOSTextField(
                                value = ui.manualVideosDraft,
                                onValueChange = vm::setManualVideos,
                                placeholder = "剩余视频",
                                minHeight = 48.dp,
                                maxLines = 1,
                                singleLine = true
                            )
                        }
                    }
                    Spacer(Modifier.height(9.dp))
                    SecondaryButton(
                        text = "保存手动额度",
                        onClick = vm::saveManualQuota,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionHeader("官方账号接口 · 同源读取")
            Spacer(Modifier.height(9.dp))
            GlassCard(padding = PaddingValues(16.dp)) {
                Text(
                    "豆包、夸克客户端自己就是带登录 Cookie 去请求自家的 HTTP 接口。这里复刻同一套调用：你把自己的 Cookie 粘进来，应用按同样的请求去读额度，命中后每次刷新只发一条请求。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.secondaryLabel,
                    lineHeight = 21.sp
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatBadge(
                        when {
                            ui.probing -> "探测中"
                            ui.officialHitEndpoint.isNotBlank() -> "已命中"
                            else -> "未探测"
                        }
                    )
                    Spacer(Modifier.weight(1f))
                    if (ui.officialHitEndpoint.isNotBlank()) {
                        Text(
                            ui.officialHitEndpoint.removePrefix("https://").take(34),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.tertiaryLabel,
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("登录 Cookie", style = MaterialTheme.typography.titleSmall, color = palette.label)
                Spacer(Modifier.height(6.dp))
                IOSTextField(
                    value = ui.officialCookieDraft,
                    onValueChange = vm::setOfficialCookie,
                    placeholder = "粘贴 Cookie，例如 ttwid=...; sessionid=...",
                    minHeight = 74.dp,
                    maxLines = 3,
                    singleLine = false,
                    isPassword = true
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "浏览器登录 www.doubao.com / ai.quark.cn 后，开发者工具 Network 里任意请求的 Cookie 整段复制。只存本机 Keystore，不上传任何服务器。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.tertiaryLabel,
                    lineHeight = 16.sp
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("候选端点（每行一个）", style = MaterialTheme.typography.titleSmall, color = palette.label)
                    Spacer(Modifier.weight(1f))
                    Text(
                        "恢复默认",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.accent,
                        modifier = Modifier.clickable { vm.resetOfficialUrls() }
                    )
                }
                Spacer(Modifier.height(6.dp))
                IOSTextField(
                    value = ui.officialUrlsDraft,
                    onValueChange = vm::setOfficialUrls,
                    placeholder = "https://www.doubao.com/samantha/benefits/info",
                    minHeight = 96.dp,
                    maxLines = 5,
                    singleLine = false
                )
                Spacer(Modifier.height(10.dp))
                Text("额外请求头（可选，每行 Key: Value）", style = MaterialTheme.typography.titleSmall, color = palette.label)
                Spacer(Modifier.height(6.dp))
                IOSTextField(
                    value = ui.officialHeadersDraft,
                    onValueChange = vm::setOfficialHeaders,
                    placeholder = "x-flow-trace: ...",
                    minHeight = 60.dp,
                    maxLines = 3,
                    singleLine = false
                )
                Spacer(Modifier.height(12.dp))
                PrimaryButton(
                    text = if (ui.probing) "正在探测…" else "用官方接口读取额度",
                    onClick = { if (!ui.probing) vm.probeOfficial() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !ui.probing
                )
                if (ui.probing) {
                    Spacer(Modifier.height(10.dp))
                    IOSProgress("逐个尝试候选端点…")
                }
                if (ui.officialLogs.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    ui.officialLogs.forEach { line ->
                        Row(Modifier.padding(vertical = 2.dp)) {
                            Text("•", style = MaterialTheme.typography.bodySmall, color = palette.tertiaryLabel)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                line,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (line.contains("命中")) palette.accent else palette.secondaryLabel,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "提示：打开豆包或夸克后，实际可生成数量以对方 App 内展示的会员权益为准。本页只负责跳转与记录，不代登录、不读取账号。",
                style = MaterialTheme.typography.bodySmall,
                color = palette.tertiaryLabel,
                lineHeight = 18.sp
            )
        }
    }

    ui.confirmTarget?.let { target ->
        val installed = vm.isInstalled(target)
        IOSAlertDialog(
            title = if (installed) "打开${target.title}？" else "未安装${target.title}",
            message = if (installed)
                "将跳转到${target.title}使用其图片 / 视频生成能力。登录状态由${target.title}自己维护，返回后可在本页刷新额度。"
            else
                "没有检测到${target.title}，是否前往应用商店安装？安装完成后回到本页会自动刷新安装状态。",
            confirmLabel = if (installed) "打开" else "去安装",
            onConfirm = {
                vm.dismissConfirm()
                if (installed) {
                    vm.openApp(target)
                    // 等待两秒后回到前台刷新一次额度，模拟“进入后取数”的节奏
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        vm.refreshQuota()
                    }, 2000)
                } else {
                    vm.openApp(target)
                }
            },
            onDismiss = vm::dismissConfirm
        )
    }
}

@Composable
private fun ImageAppCard(
    target: ImageAppTarget,
    installed: Boolean,
    selected: Boolean,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit
) {
    val palette = iosPalette()
    GlassCard(
        padding = PaddingValues(16.dp),
        onClick = onPrimary
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        if (target == ImageAppTarget.DOUBAO) palette.accent.copy(alpha = 0.14f)
                        else palette.success.copy(alpha = 0.14f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    target.title.take(1),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (target == ImageAppTarget.DOUBAO) palette.accent else palette.success
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(target.title, style = MaterialTheme.typography.titleMedium, color = palette.label)
                    Spacer(Modifier.width(8.dp))
                    StatBadge(if (installed) "已安装" else "未安装")
                    if (selected) {
                        Spacer(Modifier.width(6.dp))
                        StatBadge("当前")
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(target.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.secondaryLabel)
            }
            Icon(
                Icons.Rounded.OpenInNew,
                contentDescription = null,
                tint = palette.tertiaryLabel,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            PrimaryButton(
                text = if (installed) "打开${target.title}" else "安装${target.title}",
                onClick = onPrimary,
                modifier = Modifier.weight(1f)
            )
            SecondaryButton(
                text = if (installed) "去登录" else "去商店",
                onClick = onSecondary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuotaTile(label: String, value: String, suffix: String, modifier: Modifier = Modifier) {
    val palette = iosPalette()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.field)
            .padding(vertical = 14.dp, horizontal = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (label.contains("图片")) Icons.Rounded.Cloud else Icons.Rounded.Bolt,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = palette.secondaryLabel)
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = palette.label
            )
            Text(
                suffix,
                style = MaterialTheme.typography.bodySmall,
                color = palette.tertiaryLabel,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
    }
}