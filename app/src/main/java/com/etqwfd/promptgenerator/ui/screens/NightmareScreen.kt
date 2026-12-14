package com.etqwfd.promptgenerator.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.etqwfd.promptgenerator.AppViewModelFactory
import com.etqwfd.promptgenerator.ui.components.GlassCard
import com.etqwfd.promptgenerator.ui.components.IOSProgress
import com.etqwfd.promptgenerator.ui.components.IOSTextField
import com.etqwfd.promptgenerator.ui.components.IOSTopBar
import com.etqwfd.promptgenerator.ui.components.PrimaryButton
import com.etqwfd.promptgenerator.ui.components.SectionHeader
import com.etqwfd.promptgenerator.ui.components.SecondaryButton
import com.etqwfd.promptgenerator.ui.components.StatBadge
import com.etqwfd.promptgenerator.ui.theme.iosPalette
import com.etqwfd.promptgenerator.viewmodel.NightmareViewModel

@Composable
fun NightmareScreen(
    factory: AppViewModelFactory,
    onBack: () -> Unit,
    onToast: (String) -> Unit
) {
    val vm: NightmareViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsState()
    val palette = iosPalette()
    val context = LocalContext.current

    LaunchedEffect(vm) {
        vm.events.collect { onToast(it) }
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
            title = "Nightmare 连接",
            subtitle = "本机 API · 8820",
            onBack = onBack
        )

        Column(Modifier.padding(horizontal = 20.dp)) {
            GlassCard(padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("连接状态", style = MaterialTheme.typography.titleSmall, color = palette.label)
                    Spacer(Modifier.weight(1f))
                    StatBadge(
                        when {
                            ui.testing -> "测试中"
                            ui.connected -> "已连接"
                            ui.installed -> "已安装"
                            else -> "未检测到"
                        }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "对接 Nightmare Mobile 自带的本地接口：在 Nightmare 里打开 Settings → Advanced → API → Listen on the local network，页面会给出地址和 token，填到下面即可。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryLabel,
                    lineHeight = 18.sp
                )
            }

            Spacer(Modifier.height(18.dp))
            SectionHeader("Nightmare 应用")
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(16.dp)) {
                IOSTextField(
                    value = ui.packageName,
                    onValueChange = vm::setPackage,
                    placeholder = "com.abrah.nightmare.play",
                    minHeight = 50.dp,
                    maxLines = 1,
                    singleLine = true
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "GitHub / APK 版是 com.abrah.nightmare，Play 测试版是 com.abrah.nightmare.play，两个都会自动识别。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.tertiaryLabel,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(10.dp))
                Row {
                    SecondaryButton(
                        text = "检测安装",
                        icon = Icons.Rounded.Search,
                        onClick = vm::detect,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(9.dp))
                    SecondaryButton(
                        text = "打开",
                        icon = Icons.Rounded.OpenInNew,
                        onClick = { vm.openApp() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionHeader("本机接口")
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(16.dp)) {
                IOSTextField(
                    value = ui.endpoint,
                    onValueChange = vm::setEndpoint,
                    placeholder = "http://127.0.0.1:8820",
                    minHeight = 50.dp,
                    maxLines = 2,
                    singleLine = false
                )
                Spacer(Modifier.height(8.dp))
                IOSTextField(
                    value = ui.token,
                    onValueChange = vm::setToken,
                    placeholder = "API token（Nightmare 的 API 页复制）",
                    minHeight = 50.dp,
                    maxLines = 1,
                    singleLine = true,
                    isPassword = true
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "只认本机 / 局域网的地址。同一台手机上用 127.0.0.1；走 Wi-Fi 就换成 Nightmare 显示的 192.168.x.x:8820。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.tertiaryLabel,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(10.dp))
                PrimaryButton(
                    text = "保存并测试",
                    onClick = vm::testConnection,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !ui.testing
                )
                if (ui.testing) {
                    Spacer(Modifier.height(10.dp))
                    IOSProgress("正在请求 /info 和模型列表…")
                }
                ui.connectionMessage?.let { message ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ui.connected) palette.success else palette.danger,
                        lineHeight = 18.sp
                    )
                }
                if (ui.connected) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        buildString {
                            append("当前模型：")
                            append(ui.checkpoint ?: ui.models.firstOrNull() ?: "未选择")
                            if (ui.models.isNotEmpty()) {
                                append("\n可用：")
                                append(ui.models.take(3).joinToString("、"))
                                if (ui.models.size > 3) append(" 等 ${ui.models.size} 个")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryLabel,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionHeader("直接出图")
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(16.dp)) {
                IOSTextField(
                    value = ui.prompt,
                    onValueChange = vm::setPrompt,
                    placeholder = "正向提示语",
                    minHeight = 96.dp,
                    maxLines = 5,
                    singleLine = false
                )
                Spacer(Modifier.height(8.dp))
                IOSTextField(
                    value = ui.negative,
                    onValueChange = vm::setNegative,
                    placeholder = "负面提示语（可选）",
                    minHeight = 64.dp,
                    maxLines = 3,
                    singleLine = false
                )
                Spacer(Modifier.height(9.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        IOSTextField(
                            value = ui.steps,
                            onValueChange = vm::setSteps,
                            placeholder = "步数",
                            minHeight = 48.dp,
                            maxLines = 1,
                            singleLine = true
                        )
                    }
                    Box(Modifier.weight(1f)) {
                        IOSTextField(
                            value = ui.width,
                            onValueChange = vm::setWidth,
                            placeholder = "宽（可选）",
                            minHeight = 48.dp,
                            maxLines = 1,
                            singleLine = true
                        )
                    }
                    Box(Modifier.weight(1f)) {
                        IOSTextField(
                            value = ui.height,
                            onValueChange = vm::setHeight,
                            placeholder = "高（可选）",
                            minHeight = 48.dp,
                            maxLines = 1,
                            singleLine = true
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "尺寸留空就用模型自己的原生尺寸；步数默认 20。生成在手机 NPU 上跑，SDXL 一般几十秒，Qwen Image 这类要几分钟。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.tertiaryLabel,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(10.dp))
                if (ui.running) {
                    SecondaryButton(
                        text = "取消渲染",
                        onClick = vm::cancelRun,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    PrimaryButton(
                        text = "开始生成",
                        icon = Icons.Rounded.Send,
                        onClick = vm::startRun,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                ui.progress?.let { value ->
                    Spacer(Modifier.height(12.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette.field)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth((value / 100f).coerceIn(0f, 1f))
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(palette.accent)
                        )
                    }
                }
                ui.runMessage?.let { message ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ui.runFailed) palette.danger else palette.secondaryLabel,
                        lineHeight = 18.sp
                    )
                }
                ui.resultUrl?.let { url ->
                    Spacer(Modifier.height(10.dp))
                    PrimaryButton(
                        text = "打开生成结果",
                        icon = Icons.Rounded.OpenInNew,
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "没开 API 也能用：Nightmare 的 Flows 页可以把流程分享成 .json，或用下面的系统分享把提示语发过去。",
                style = MaterialTheme.typography.bodySmall,
                color = palette.tertiaryLabel,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(10.dp))
            SecondaryButton(
                text = "用分享面板发送提示语",
                onClick = {
                    val text = buildString {
                        append(ui.prompt.trim())
                        if (ui.negative.isNotBlank()) append("\n\nNegative prompt: ").append(ui.negative.trim())
                    }
                    if (text.isBlank()) {
                        onToast("先填提示语")
                    } else {
                        runCatching {
                            context.startActivity(
                                Intent.createChooser(
                                    Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, text)
                                    },
                                    "发送提示语到 Nightmare"
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}