package com.escapebranch.unfilter.core.util

import java.text.NumberFormat
import java.util.Locale

object Formatters {
    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        if (bytes < 1024L * 1024L) return String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        if (bytes < 1024L * 1024L * 1024L) {
            return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        }
        return String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    }

    fun formatNumber(number: Int): String = NumberFormat.getIntegerInstance(Locale.US).format(number)

    fun formatDurationMs(millis: Long): String {
        val totalMinutes = (millis / 60_000L).coerceAtLeast(0L)
        if (totalMinutes < 1L) {
            val seconds = (millis / 1000L).coerceAtLeast(0L)
            return "${seconds}s"
        }
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return if (hours > 0L) "${hours}h ${mins}m" else "${mins}m"
    }

    /** Matches Flutter app_card.dart / activity_section.dart / customizable_share_poster.dart (`0m` under 1m). */
    fun formatDurationMinutes(millis: Long): String {
        val totalMinutes = (millis / 60_000L).coerceAtLeast(0L)
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return if (hours > 0L) "${hours}h ${mins}m" else "${mins}m"
    }
}

object AndroidUtils {
    fun getSdkVersionName(sdk: Int): String = when {
        sdk >= 36 -> "Android 16"
        sdk == 35 -> "Android 15"
        sdk == 34 -> "Android 14"
        sdk == 33 -> "Android 13"
        sdk == 32 -> "Android 12L"
        sdk == 31 -> "Android 12"
        sdk == 30 -> "Android 11"
        sdk == 29 -> "Android 10"
        sdk == 28 -> "Pie"
        sdk == 27 -> "Oreo 8.1"
        sdk == 26 -> "Oreo 8.0"
        sdk == 25 -> "Nougat 7.1"
        sdk == 24 -> "Nougat 7.0"
        sdk == 23 -> "Marshmallow"
        sdk == 22 -> "Lollipop 5.1"
        sdk == 21 -> "Lollipop 5.0"
        else -> "API $sdk"
    }

    fun formatInstallerName(installer: String): String = when {
        installer.contains("google") || installer.contains("com.android.vending") -> "Google Play Store"
        installer.contains("samsung") -> "Samsung Galaxy Store"
        installer.contains("amazon") -> "Amazon Appstore"
        installer.contains("xiaomi") || installer.contains("miui") -> "Mi GetApps"
        installer.contains("huawei") -> "Huawei AppGallery"
        installer.contains("oppo") -> "Oppo App Market"
        installer.contains("vivo") -> "Vivo App Store"
        installer.contains("oneplus") -> "OnePlus Store"
        installer.contains("fdroid") -> "F-Droid"
        installer.contains("apkpure") -> "APKPure"
        installer.contains("apkmirror") -> "APKMirror"
        installer.contains("package.installer") || installer.contains("com.android.packageinstaller") ->
            "Package Installer (Sideloaded)"
        else -> installer
    }
}
