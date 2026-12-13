package com.etqwfd.promptgenerator.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun copyText(context: Context, text: String, label: String = "提示语"): Boolean {
    if (text.isBlank()) return false
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
    return runCatching {
        manager.setPrimaryClip(ClipData.newPlainText(label, text))
        true
    }.getOrDefault(false)
}

fun shareText(context: Context, text: String, title: String = "分享提示语"): Boolean {
    if (text.isBlank()) return false
    return runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
        true
    }.getOrDefault(false)
}

fun openUrl(context: Context, url: String): Boolean {
    if (url.isBlank()) return false
    return runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        true
    }.getOrDefault(false)
}

fun formatDate(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val sameYear = SimpleDateFormat("yyyy", Locale.CHINA).format(Date(now)) ==
        SimpleDateFormat("yyyy", Locale.CHINA).format(Date(timestamp))
    val pattern = if (sameYear) "MM-dd HH:mm" else "yyyy-MM-dd"
    return SimpleDateFormat(pattern, Locale.CHINA).format(Date(timestamp))
}

fun formatFullDate(timestamp: Long): String =
    SimpleDateFormat("yyyy年MM月dd日 HH:mm", Locale.CHINA).format(Date(timestamp))
