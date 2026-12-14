package com.etqwfd.promptgenerator.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.etqwfd.promptgenerator.AppContainer
import com.etqwfd.promptgenerator.AppViewModelFactory
import com.etqwfd.promptgenerator.data.ImageAppTarget
import com.etqwfd.promptgenerator.data.ReasoningMode
import com.etqwfd.promptgenerator.data.UpdateRelease
import com.etqwfd.promptgenerator.ui.components.IOSAlertDialog
import com.etqwfd.promptgenerator.ui.components.IOSToast
import com.etqwfd.promptgenerator.ui.screens.CookieLoginScreen
import com.etqwfd.promptgenerator.ui.screens.ExternalImageScreen
import com.etqwfd.promptgenerator.ui.screens.HistoryScreen
import com.etqwfd.promptgenerator.ui.screens.ImageAppScreen
import com.etqwfd.promptgenerator.ui.screens.NightmareScreen
import com.etqwfd.promptgenerator.ui.screens.HomeScreen
import com.etqwfd.promptgenerator.ui.screens.ReasoningScreen
import com.etqwfd.promptgenerator.ui.screens.RecordDetailScreen
import com.etqwfd.promptgenerator.ui.screens.SettingsScreen
import com.etqwfd.promptgenerator.ui.screens.TemplatesScreen
import com.etqwfd.promptgenerator.ui.screens.TranslateScreen
import com.etqwfd.promptgenerator.ui.theme.iosPalette
import com.etqwfd.promptgenerator.util.openUrl
import kotlinx.coroutines.delay

@Composable
fun PromptGeneratorApp(container: AppContainer) {
    val navController = rememberNavController()
    val factory = remember(container) { AppViewModelFactory(container) }
    val palette = iosPalette()
    val context = LocalContext.current

    var toastText by remember { mutableStateOf<String?>(null) }
    var toastSequence by remember { mutableIntStateOf(0) }
    val showToast: (String) -> Unit = { message ->
        toastText = message
        toastSequence++
    }
    LaunchedEffect(toastSequence) {
        if (toastText != null) {
            delay(2300)
            toastText = null
        }
    }

    val availableRelease by container.updates.available.collectAsState()
    var updateDialog by remember { mutableStateOf<UpdateRelease?>(null) }
    LaunchedEffect(availableRelease) {
        if (availableRelease != null) updateDialog = availableRelease
    }
    LaunchedEffect(Unit) {
        delay(2600)
        runCatching { container.updates.autoCheckIfNeeded() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                slideInHorizontally(animationSpec = tween(220)) { it / 3 } + fadeIn(tween(160))
            },
            exitTransition = {
                fadeOut(tween(120))
            },
            popEnterTransition = {
                fadeIn(tween(160))
            },
            popExitTransition = {
                slideOutHorizontally(animationSpec = tween(200)) { it / 3 } + fadeOut(tween(120))
            }
        ) {
            composable("home") {
                HomeScreen(
                    container = container,
                    factory = factory,
                    onNavigate = { route ->
                        navController.navigate(route) { launchSingleTop = true }
                    },
                    onToast = showToast
                )
            }
            composable("history") {
                HistoryScreen(
                    factory = factory,
                    onBack = { navController.popBackStack() },
                    onOpenRecord = { id -> navController.navigate("record/$id") },
                    onToast = showToast
                )
            }
            composable(
                route = "record/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { entry ->
                RecordDetailScreen(
                    recordId = entry.arguments?.getString("id").orEmpty(),
                    factory = factory,
                    onBack = { navController.popBackStack() },
                    onToast = showToast
                )
            }
            composable("settings") {
                SettingsScreen(
                    factory = factory,
                    onBack = { navController.popBackStack() },
                    onToast = showToast
                )
            }
            composable("image-app") { entry ->
                val imported = entry.savedStateHandle
                    .getStateFlow<String?>("imported_cookie", null)
                    .collectAsState()
                ImageAppScreen(
                    factory = factory,
                    onBack = { navController.popBackStack() },
                    onToast = showToast,
                    onOpenLogin = { target -> navController.navigate("imageapp-login/${target.name}") },
                    importedCookie = imported.value,
                    onCookieConsumed = { entry.savedStateHandle["imported_cookie"] = null }
                )
            }
            composable(
                route = "imageapp-login/{target}",
                arguments = listOf(navArgument("target") { type = NavType.StringType })
            ) { back ->
                val target = runCatching {
                    ImageAppTarget.valueOf(back.arguments?.getString("target") ?: ImageAppTarget.DOUBAO.name)
                }.getOrDefault(ImageAppTarget.DOUBAO)
                CookieLoginScreen(
                    target = target,
                    onBack = { navController.popBackStack() },
                    onCaptured = { cookie ->
                        navController.previousBackStackEntry?.savedStateHandle?.set("imported_cookie", cookie)
                        navController.popBackStack()
                    },
                    onToast = showToast
                )
            }
            composable("nightmare") {
                NightmareScreen(
                    factory = factory,
                    onBack = { navController.popBackStack() },
                    onToast = showToast
                )
            }
            composable("templates") {
                TemplatesScreen(
                    factory = factory,
                    onBack = { navController.popBackStack() },
                    onToast = showToast,
                    initialTab = 0
                )
            }
            composable("techniques") {
                TemplatesScreen(
                    factory = factory,
                    onBack = { navController.popBackStack() },
                    onToast = showToast,
                    initialTab = 1
                )
            }
            composable("external-image") {
                val settings by container.settings.settings.collectAsState()
                ExternalImageScreen(
                    factory = factory,
                    settings = settings,
                    onBack = { navController.popBackStack() },
                    onOpenSettings = { navController.navigate("settings") { launchSingleTop = true } },
                    onToast = showToast
                )
            }
            composable("translate") {
                TranslateScreen(
                    container = container,
                    factory = factory,
                    onBack = { navController.popBackStack() },
                    onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
                    onToast = showToast
                )
            }
            composable("reasoning-reverse") {
                ReasoningScreen(
                    initialMode = ReasoningMode.REVERSE,
                    container = container,
                    factory = factory,
                    onBack = { navController.popBackStack() },
                    onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
                    onToast = showToast
                )
            }
            composable("reasoning-forward") {
                ReasoningScreen(
                    initialMode = ReasoningMode.FORWARD,
                    container = container,
                    factory = factory,
                    onBack = { navController.popBackStack() },
                    onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
                    onToast = showToast
                )
            }
        }

        IOSToast(
            text = toastText,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 84.dp, start = 24.dp, end = 24.dp)
        )
    }

    updateDialog?.let { release ->
        val notes = release.body.trim().ifBlank { "包含体验优化与问题修复。" }.take(700)
        IOSAlertDialog(
            title = "发现新版本 v${release.version}",
            message = "${release.name}\n\n$notes",
            confirmLabel = "前往下载",
            dismissLabel = "稍后",
            onConfirm = {
                openUrl(context, release.preferredUrl)
                updateDialog = null
                container.updates.dismissAvailable()
            },
            onDismiss = {
                updateDialog = null
                container.updates.dismissAvailable()
            }
        )
    }
}
