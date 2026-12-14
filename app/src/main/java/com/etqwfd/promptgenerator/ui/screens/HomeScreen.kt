package com.etqwfd.promptgenerator.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.etqwfd.promptgenerator.AppContainer
import com.etqwfd.promptgenerator.AppViewModelFactory
import com.etqwfd.promptgenerator.ui.theme.iosPalette

private data class HomeTab(val title: String, val icon: ImageVector)

private val homeTabs = listOf(
    HomeTab("生成", Icons.Rounded.AutoAwesome),
    HomeTab("优化", Icons.Rounded.AutoFixHigh),
    HomeTab("图片", Icons.Rounded.Image),
    HomeTab("工具", Icons.Rounded.GridView),
    HomeTab("我的", Icons.Rounded.Person)
)

@Composable
fun HomeScreen(
    container: AppContainer,
    factory: AppViewModelFactory,
    onNavigate: (String) -> Unit,
    onToast: (String) -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val palette = iosPalette()
    val stateHolder = rememberSaveableStateHolder()

    Scaffold(
        containerColor = palette.background,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.card.copy(alpha = 0.98f))
                    .navigationBarsPadding()
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(palette.separator.copy(alpha = 0.5f))
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    homeTabs.forEachIndexed { index, tab ->
                        val selected = selectedTab == index
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clickable { selectedTab = index },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) palette.accent.copy(alpha = 0.12f) else androidx.compose.ui.graphics.Color.Transparent
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    tab.icon,
                                    contentDescription = tab.title,
                                    tint = if (selected) palette.accent else palette.tertiaryLabel,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                tab.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) palette.accent else palette.tertiaryLabel
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
        ) {
            // 底部标签切换不做双页面叠加动画，避免旧页与新页同时测量/绘制造成卡顿。
            // SaveableStateHolder 保留各页输入与滚动位置，回切时无需重建状态。
            stateHolder.SaveableStateProvider(selectedTab) {
                when (selectedTab) {
                    0 -> GenerateScreen(container, factory, onNavigate, onToast)
                    1 -> OptimizeScreen(container, factory, onNavigate, onToast)
                    2 -> ImageScreen(container, factory, onNavigate, onToast)
                    3 -> ToolsScreen(container, factory, onNavigate, onToast)
                    else -> ProfileScreen(container, factory, onNavigate, onToast)
                }
            }
        }
    }
}
