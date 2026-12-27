package com.example.financetracker.feature.profile.presentation.about

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * Возвращает название версии установленного приложения или «—», если метаданные недоступны.
 */
internal fun Context.resolveAppVersionName(): String = try {
    val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getPackageInfo(
            packageName,
            PackageManager.PackageInfoFlags.of(0L),
        )
    } else {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0)
    }
    packageInfo.versionName ?: "—"
} catch (_: PackageManager.NameNotFoundException) {
    "—"
}
