package com.etqwfd.promptgenerator.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.etqwfd.promptgenerator.data.ImageAppTarget
import com.etqwfd.promptgenerator.ui.components.IOSTopBar
import com.etqwfd.promptgenerator.ui.components.PrimaryButton
import com.etqwfd.promptgenerator.ui.theme.iosPalette

/**
 * 应用内登录页：用系统 WebView 打开豆包 / 夸克网页版，登录完成后直接读 CookieManager。
 * 这样用户既不用装抓包工具，也不用从开发者工具里手抄 Cookie —— 登录一次就够。
 *
 * 布局用 Box 叠放：WebView 铺满，顶栏和底部操作条各自带底色压在上面，
 * 避免 WebView 把顶栏顶出可视区域。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CookieLoginScreen(
    target: ImageAppTarget,
    onBack: () -> Unit,
    onCaptured: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val palette = iosPalette()
    val homeUrl = when (target) {
        ImageAppTarget.DOUBAO -> "https://www.doubao.com/chat/"
        ImageAppTarget.QUARK -> "https://ai.quark.cn/"
    }
    var currentUrl by remember { mutableStateOf(homeUrl) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            if (url != null) currentUrl = url
                        }

                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = false
                    }
                    loadUrl(homeUrl)
                }
            }
        )

        Column(Modifier.align(Alignment.TopCenter)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.background)
                    .statusBarsPadding()
            ) {
                IOSTopBar(
                    title = "登录${target.title}",
                    subtitle = "登录后点下方按钮自动取 Cookie",
                    onBack = onBack
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(palette.background)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                "在这一页正常登录。登录成功后点下面的按钮，应用会从 WebView 的 CookieManager 读取整段登录 Cookie，直接用于额度查询，不需要抓包工具。",
                style = MaterialTheme.typography.bodySmall,
                color = palette.tertiaryLabel,
                lineHeight = 17.sp
            )
            Spacer(Modifier.height(8.dp))
            PrimaryButton(
                text = "已登录，导入 Cookie",
                onClick = {
                    val cookie = readCookie(homeUrl, currentUrl)
                    if (cookie.isNullOrBlank()) {
                        onToast("还没有拿到 Cookie，请先完成登录再点一次")
                    } else {
                        onCaptured(cookie)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** 同时读主域与当前页，登录态可能落在 .doubao.com 或 ai.quark.cn 上。 */
private fun readCookie(homeUrl: String, currentUrl: String): String? {
    val manager = CookieManager.getInstance()
    val parts = linkedSetOf<String>()
    listOf(homeUrl, currentUrl, "https://www.doubao.com", "https://ai.quark.cn", "https://quark.cn")
        .distinct()
        .forEach { url ->
            runCatching { manager.getCookie(url) }.getOrNull()
                ?.split(';')
                ?.map { it.trim() }
                ?.filter { it.contains('=') }
                ?.forEach { parts += it }
        }
    return parts.joinToString("; ").ifBlank { null }
}
