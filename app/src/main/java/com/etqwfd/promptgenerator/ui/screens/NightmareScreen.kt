package com.etqwfd.promptgenerator.ui.screens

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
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
            subtitle = "把提示语直投噩梦修图",
            onBack = onBack
        )

        Column(Modifier.padding(horizontal = 20.dp)) {
            GlassCard(padding = PaddingValues(16.dp)) {
                Row {
                    Text("连接状态", style = MaterialTheme.typography.titleSmall, color = palette.label)
                    Spacer(Modifier.weight(1f))
                    StatBadge(if (ui.installed) "已安装" else "未检测到")
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "优先通过 HTTP 端点提交提示语；没有端点时复用 Android 分享 / Intent 直投。\n" +
                        "投递内容包含 prompt、negative_prompt 两个字段，Nightmare 侧可按需读取。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryLabel,
                    lineHeight = 18.sp
                )
            }

            Spacer(Modifier.height(18.dp))
            SectionHeader("Nightmare 包名")
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(16.dp)) {
                IOSTextField(
                    value = ui.packageName,
                    onValueChange = vm::setPackage,
                    placeholder = "com.etqwfd.nert",
                    minHeight = 50.dp,
                    maxLines = 1,
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "默认填入 NERT 的包名；如果你的 Nightmare 版本使用其它包名，改这里即可。",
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
            SectionHeader("HTTP 端点（可选）")
            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(16.dp)) {
                IOSTextField(
                    value = ui.endpoint,
                    onValueChange = vm::setEndpoint,
                    placeholder = "http://127.0.0.1:8188/api/prompt",
                    minHeight = 50.dp,
                    maxLines = 2,
                    singleLine = false
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "填了端点就会 POST JSON；不填则走应用投递。端点必须是设备能访问的地址。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.tertiaryLabel,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(10.dp))
                PrimaryButton(
                    text = "保存并测试",
                    onClick = {
                        vm.save()
                        vm.testConnection()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (ui.testing) {
                    Spacer(Modifier.height(10.dp))
                    IOSProgress("正在测试端点…")
                }
                ui.testResult?.let { message ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ui.testSuccess) palette.success else palette.danger,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            SecondaryButton(
                text = "发送一条测试提示语",
                icon = Icons.Rounded.Send,
                onClick = vm::sendTestPrompt,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(14.dp))
            Text(
                "说明：HTTP 端点只负责转发提示语，图片是否生成、额度如何计算由 Nightmare 自身决定。",
                style = MaterialTheme.typography.bodySmall,
                color = palette.tertiaryLabel,
                lineHeight = 18.sp
            )
        }
    }
}