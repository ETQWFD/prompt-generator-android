package com.etqwfd.promptgenerator.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.etqwfd.promptgenerator.AppContainer
import com.etqwfd.promptgenerator.AppViewModelFactory
import com.etqwfd.promptgenerator.ui.components.ActionSheetOption
import com.etqwfd.promptgenerator.ui.components.GlassCard
import com.etqwfd.promptgenerator.ui.components.IOSActionSheet
import com.etqwfd.promptgenerator.ui.components.IOSEmptyState
import com.etqwfd.promptgenerator.ui.components.IOSProgress
import com.etqwfd.promptgenerator.ui.components.IOSTopBar
import com.etqwfd.promptgenerator.ui.components.InlineError
import com.etqwfd.promptgenerator.ui.components.PrimaryButton
import com.etqwfd.promptgenerator.ui.components.SecondaryButton
import com.etqwfd.promptgenerator.ui.components.SectionHeader
import com.etqwfd.promptgenerator.ui.components.StatBadge
import com.etqwfd.promptgenerator.ui.theme.iosPalette
import com.etqwfd.promptgenerator.util.ImageUtils
import com.etqwfd.promptgenerator.util.copyText
import com.etqwfd.promptgenerator.util.shareText
import com.etqwfd.promptgenerator.viewmodel.ImageViewModel

@Composable
fun ImageScreen(
    container: AppContainer,
    factory: AppViewModelFactory,
    onNavigate: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val vm: ImageViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsState()
    val settings by container.settings.settings.collectAsState()
    val palette = iosPalette()
    val context = LocalContext.current
    var showSourceSheet by remember { mutableStateOf(false) }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(vm) {
        vm.events.collect { onToast(it) }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) vm.selectImage(uri)
    }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            cameraUri?.let(vm::selectImage)
        } else {
            cameraUri?.let { ImageUtils.deleteTemp(context, it) }
        }
    }

    if (showSourceSheet) {
        IOSActionSheet(
            title = "添加一张图片",
            options = listOf(
                ActionSheetOption("从相册选择", Icons.Rounded.PhotoLibrary) {
                    galleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                ActionSheetOption("拍照", Icons.Rounded.PhotoCamera) {
                    val uri = ImageUtils.createCameraUri(context)
                    cameraUri = uri
                    cameraLauncher.launch(uri)
                }
            ),
            onDismiss = { showSourceSheet = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(bottom = 30.dp)
    ) {
        IOSTopBar(
            title = "图片识图",
            subtitle = "上传一张图，反推出能复现它的提示语"
        )

        Column(Modifier.padding(horizontal = 20.dp)) {
            if (!settings.hasApiKey) {
                GlassCard(padding = PaddingValues(15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = palette.warning,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text("识图需要 API Key", style = MaterialTheme.typography.titleSmall, color = palette.label)
                            Text(
                                "配置火山方舟 Key 后，多模态模型会自动分析画面。",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.secondaryLabel
                            )
                        }
                        SecondaryButton(text = "去设置", onClick = { onNavigate("settings") })
                    }
                }
                Spacer(Modifier.height(15.dp))
            }

            GlassCard(
                padding = PaddingValues(0.dp),
                modifier = Modifier.heightIn(min = 240.dp)
            ) {
                val preview = ui.preview
                if (preview != null) {
                    Box {
                        Image(
                            bitmap = preview.asImageBitmap(),
                            contentDescription = "已选择的图片",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(270.dp),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .clip(CircleShape)
                                .background(Color(0x99000000))
                                .clickable { showSourceSheet = true }
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                        ) {
                            Text(
                                "更换",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 250.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        palette.accent.copy(alpha = 0.07f),
                                        palette.accentSecondary.copy(alpha = 0.05f)
                                    )
                                )
                            )
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(palette.accent.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Image,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "从相册选择或拍摄一张图片",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.label
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            "AI 会识别主体、构图、光线与风格，并生成可复现提示语",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryLabel,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(
                    text = if (ui.preview == null) "选择图片" else "更换图片",
                    onClick = { showSourceSheet = true },
                    modifier = Modifier.weight(1f),
                    icon = if (ui.preview == null) Icons.Rounded.PhotoLibrary else Icons.Rounded.Refresh
                )
                PrimaryButton(
                    text = if (ui.isAnalyzing) "正在识图" else "生成提示语",
                    onClick = vm::analyze,
                    enabled = ui.preview != null && !ui.isAnalyzing,
                    loading = ui.isAnalyzing,
                    icon = Icons.Rounded.AutoAwesome,
                    modifier = Modifier.weight(1.25f)
                )
            }

            if (ui.error != null) {
                Spacer(Modifier.height(14.dp))
                InlineError(
                    message = ui.error.orEmpty(),
                    onRetry = vm::analyze,
                    onSecondary = vm::dismissError,
                    secondaryLabel = "关闭"
                )
            }

            if (ui.isAnalyzing) {
                Spacer(Modifier.height(14.dp))
                IOSProgress("多模态模型正在分析画面，请稍候")
            }

            Spacer(Modifier.height(26.dp))
            SectionHeader(
                "识图结果",
                trailing = {
                    if (ui.hasResult) {
                        StatBadge("已保存")
                    }
                }
            )
            Spacer(Modifier.height(9.dp))
            if (!ui.hasResult) {
                GlassCard(padding = PaddingValues(0.dp)) {
                    IOSEmptyState(
                        icon = Icons.Rounded.CameraAlt,
                        title = "等待识图",
                        message = "选择图片并点击生成，结果会分为画面描述、生成提示语与负面提示词。"
                    )
                }
            } else {
                if (ui.description.isNotBlank()) {
                    GlassCard(padding = PaddingValues(16.dp)) {
                        Text("画面描述", style = MaterialTheme.typography.titleSmall, color = palette.label)
                        Spacer(Modifier.height(6.dp))
                        SelectionContainer {
                            Text(
                                ui.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.secondaryLabel,
                                lineHeight = 21.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                GlassCard(padding = PaddingValues(17.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("生成提示语", style = MaterialTheme.typography.titleSmall, color = palette.label)
                        Spacer(Modifier.weight(1f))
                        Text("${ui.prompt.length} 字", style = MaterialTheme.typography.bodySmall, color = palette.tertiaryLabel)
                    }
                    Spacer(Modifier.height(8.dp))
                    SelectionContainer {
                        Text(
                            ui.prompt,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.label,
                            lineHeight = 25.sp
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryButton(
                            text = "复制",
                            onClick = {
                                if (copyText(context, ui.prompt)) onToast("提示语已复制")
                            },
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.ContentCopy
                        )
                        SecondaryButton(
                            text = "分享",
                            onClick = { shareText(context, ui.prompt, "图片提示语") },
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Share
                        )
                    }
                }

                if (ui.negative.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    GlassCard(padding = PaddingValues(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("负面提示词", style = MaterialTheme.typography.titleSmall, color = palette.label)
                            Spacer(Modifier.weight(1f))
                            Text("防畸形", style = MaterialTheme.typography.labelSmall, color = palette.success)
                        }
                        Spacer(Modifier.height(7.dp))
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
                            text = "复制负面提示词",
                            onClick = {
                                if (copyText(context, ui.negative, "负面提示词")) onToast("负面提示词已复制")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            icon = Icons.Rounded.ContentCopy
                        )
                    }
                }
            }
        }
    }
}
