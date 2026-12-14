package com.etqwfd.promptgenerator.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import com.etqwfd.promptgenerator.data.ImageAppTarget

/** 第三方应用检测与拉起。只做安装态判断和 Intent 跳转，不读取对方数据。 */
object AppPresence {

    fun isInstalled(context: Context, packages: List<String>): Boolean {
        val manager = context.packageManager
        return packages.any { pkg ->
            runCatching {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    manager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    manager.getPackageInfo(pkg, 0)
                }
            }.isSuccess
        }
    }

    fun installedPackage(context: Context, target: ImageAppTarget): String? =
        target.packages.firstOrNull { isInstalled(context, listOf(it)) }

    /** 返回是否成功拉起；失败时由调用方决定是否跳商店。 */
    fun launch(context: Context, target: ImageAppTarget): Boolean {
        val pkg = installedPackage(context, target) ?: return false
        val intent = context.packageManager.getLaunchIntentForPackage(pkg) ?: Intent().apply {
            setPackage(pkg)
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    /** 先尝试应用商店，失败后回退网页商店。 */
    fun openStore(context: Context, target: ImageAppTarget): Boolean {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${target.storeId}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(market) }.isSuccess) return true
        val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${target.storeId}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(web) }.isSuccess
    }
}