package com.escapebranch.unfilter.engine

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
@Serializable
enum class AppCategory(val rawName: String) {
    GAME("game"),
    AUDIO("audio"),
    VIDEO("video"),
    IMAGE("image"),
    SOCIAL("social"),
    NEWS("news"),
    MAPS("maps"),
    PRODUCTIVITY("productivity"),
    TOOLS("tools"),
    UNKNOWN("unknown");

    companion object {
        fun fromRaw(raw: String?): AppCategory =
            entries.firstOrNull { it.rawName.equals(raw, ignoreCase = true) } ?: UNKNOWN
    }
}

@Immutable
@Serializable
data class DeviceApp(
    val appName: String,
    val packageName: String,
    val version: String = "",
    val stack: String = "Unknown",
    val nativeLibraries: List<String> = emptyList(),
    val permissions: List<String> = emptyList(),
    val services: List<String> = emptyList(),
    val receivers: List<String> = emptyList(),
    val providers: List<String> = emptyList(),
    val firstInstallTime: Long = 0L,
    val lastUpdateTime: Long = 0L,
    val minSdkVersion: Int = 0,
    val targetSdkVersion: Int = 0,
    val uid: Int = 0,
    val versionCode: Long = 0L,
    val totalTimeInForeground: Long = 0L,
    val lastTimeUsed: Long = 0L,
    val category: AppCategory = AppCategory.UNKNOWN,
    val size: Long = 0L,
    val appSize: Long = 0L,
    val dataSize: Long = 0L,
    val cacheSize: Long = 0L,
    val externalCacheSize: Long = 0L,
    val apkPath: String = "",
    val dataDir: String = "",
    val installerStore: String = "Unknown",
    val signingSha1: String? = null,
    val signingSha256: String? = null,
    val kotlinVersion: String? = null,
    val activitiesCount: Int = 0,
    val servicesCount: Int = 0,
    val receiversCount: Int = 0,
    val providersCount: Int = 0,
    val splitApks: List<String> = emptyList(),
    val techVersions: Map<String, String> = emptyMap(),
)

@Immutable
data class ScanProgress(
    val status: String,
    val percent: Int,
    val current: Int = 0,
    val total: Int = 0,
)

@Immutable
data class AppUsagePoint(
    val dateMillis: Long,
    val usageMillis: Long,
)

@Immutable
@Serializable
data class UsageDataRange(
    val oldestTimestamp: Long,
    val newestTimestamp: Long,
    val availableDays: Int,
    val hasData: Boolean,
)

@Immutable
@Serializable
data class DailyUsageSnapshot(
    val date: String,
    val timestamp: Long,
    val appUsages: Map<String, Long>,
)

@Immutable
data class ActiveApp(
    val packageName: String,
    val appName: String,
    val lastTimeUsed: Long,
    val totalTimeInForeground: Long = 0L,
) {
    fun toDeviceApp(): DeviceApp = DeviceApp(
        appName = appName,
        packageName = packageName,
        stack = "Loading...",
        firstInstallTime = System.currentTimeMillis(),
        lastUpdateTime = System.currentTimeMillis(),
        totalTimeInForeground = totalTimeInForeground,
        lastTimeUsed = lastTimeUsed,
    )

    fun timeAgo(nowMillis: Long = System.currentTimeMillis()): String {
        val diffSeconds = ((nowMillis - lastTimeUsed) / 1000L).coerceAtLeast(0L)
        return when {
            diffSeconds < 60L -> "Active now"
            diffSeconds < 3600L -> "${diffSeconds / 60L}m ago"
            diffSeconds < 86400L -> "${diffSeconds / 3600L}h ago"
            else -> "${diffSeconds / 86400L}d ago"
        }
    }

    fun isRecentlyActive(nowMillis: Long = System.currentTimeMillis()): Boolean =
        (nowMillis - lastTimeUsed) < 5L * 60L * 1000L

    val formattedUsageTime: String
        get() {
            val minutes = totalTimeInForeground / 60000L
            if (minutes < 60L) return "${minutes}m"
            val hours = minutes / 60L
            val remainingMinutes = minutes % 60L
            return "${hours}h ${remainingMinutes}m"
        }
}

@Immutable
data class AndroidProcess(
    val pid: String,
    val user: String,
    val name: String,
    val cpu: String = "0.0",
    val mem: String = "0.0",
    val res: String = "0",
    val vsz: String = "0",
    val status: String = "S",
    val threads: Int? = null,
    val nice: Int? = null,
    val priority: Int? = null,
    val args: String? = null,
    val startTime: String? = null,
) {
    private val statusUpper: String = status.uppercase()

    val statusDescription: String
        get() = when (statusUpper) {
            "R" -> "Running"
            "S" -> "Sleeping"
            "D" -> "Disk Sleep"
            "T" -> "Stopped"
            "Z" -> "Zombie"
            "X" -> "Dead"
            "I" -> "Idle"
            else -> "Unknown"
        }

    val isRunning: Boolean get() = statusUpper == "R"
    val isSleeping: Boolean get() = statusUpper == "S"
    val isZombie: Boolean get() = statusUpper == "Z"
    val isRootProcess: Boolean get() = user == "root"

    val formattedMemory: String
        get() {
            val trimmed = res.trim().uppercase(java.util.Locale.US)
            if (trimmed.isEmpty()) return "0 KB"
            val unit = trimmed.last()
            val kbValue: Double = when (unit) {
                'G' -> (trimmed.dropLast(1).toDoubleOrNull() ?: 0.0) * 1024.0 * 1024.0
                'M' -> (trimmed.dropLast(1).toDoubleOrNull() ?: 0.0) * 1024.0
                'K' -> trimmed.dropLast(1).toDoubleOrNull() ?: 0.0
                else -> trimmed.toDoubleOrNull() ?: 0.0
            }
            return when {
                kbValue >= 1024.0 * 1024.0 -> String.format(java.util.Locale.US, "%.1f GB", kbValue / (1024.0 * 1024.0))
                kbValue >= 1024.0 -> String.format(java.util.Locale.US, "%.1f MB", kbValue / 1024.0)
                else -> "${kbValue.toLong()} KB"
            }
        }

    val cpuUsage: Double get() = cpu.toDoubleOrNull() ?: 0.0
    val memUsage: Double get() = mem.toDoubleOrNull() ?: 0.0
    val isActive: Boolean get() = cpuUsage > 0.0

    companion object {
        val Empty = AndroidProcess(pid = "0", user = "", name = "")
    }
}

@Immutable
data class AppBatteryImpact(
    val packageName: String,
    val appName: String,
    val foregroundTimeMs: Long,
    val wakeupCount: Int,
    val foregroundTransitions: Int,
    val cpuDrain: Double,
    val wakelockDrain: Double,
    val networkDrain: Double,
    val totalDrain: Double,
    val isBackgroundVampire: Boolean,
) {
    val formattedForegroundTime: String
        get() {
            val minutes = foregroundTimeMs / 60000L
            if (minutes < 60L) return "${minutes}m"
            val hours = minutes / 60L
            val remainingMinutes = minutes % 60L
            return when {
                hours < 24L && remainingMinutes > 0L -> "${hours}h ${remainingMinutes}m"
                hours < 24L -> "${hours}h"
                else -> "${hours / 24L}d ${hours % 24L}h"
            }
        }

    val drainDescription: String
        get() = when {
            totalDrain < 1.0 -> "Minimal"
            totalDrain < 3.0 -> "Low"
            totalDrain < 7.0 -> "Moderate"
            totalDrain < 12.0 -> "High"
            else -> "Very High"
        }

    val formattedDrain: String
        get() = String.format("%.1f%%", totalDrain)
}

@Immutable
data class BatteryImpactData(
    val apps: List<AppBatteryImpact>,
    val vampires: List<AppBatteryImpact>,
    val lastUpdatedMillis: Long,
) {
    val totalTrackedDrain: Double get() = apps.sumOf { it.totalDrain }
    val topDrainers: List<AppBatteryImpact> get() = apps.take(5)
}

@Immutable
data class DailyBatteryUsage(
    val dateMillis: Long,
    val foregroundTimeMs: Long,
    val estimatedDrain: Double,
)

@Immutable
data class SystemDetails(
    val memInfo: Map<String, Long>,
    val cpuTemp: Double,
    val gpuUsage: String,
    val kernel: String,
    val cpuCores: Int,
) {
    val memTotalKb: Long get() = memInfo["MemTotal"] ?: 0L
    val memFreeKb: Long get() = memInfo["MemFree"] ?: 0L
    val memAvailableKb: Long get() = memInfo["MemAvailable"] ?: 0L
    val cachedKb: Long get() = memInfo["Cached"] ?: 0L
    val buffersKb: Long get() = memInfo["Buffers"] ?: 0L
    val swapTotalKb: Long get() = memInfo["SwapTotal"] ?: 0L
    val swapFreeKb: Long get() = memInfo["SwapFree"] ?: 0L
    val memUsedKb: Long get() = (memTotalKb - memAvailableKb).coerceAtLeast(0L)
    val cachedRealKb: Long get() = cachedKb + buffersKb
}

@Immutable
data class SensorInfo(
    val name: String,
    val type: Int,
    val stringType: String,
    val vendor: String,
    val version: Int,
    val power: Float,
    val resolution: Float,
    val maximumRange: Float,
    val reportingMode: String,
    val isWakeUp: Boolean,
    val fifoMaxEventCount: Int,
    val minDelay: Int,
)

@Immutable
data class SensorReading(
    val values: List<Double>,
    val timestamp: Long,
    val accuracy: Int,
    val reportingMode: Int = 0,
    val isTrigger: Boolean = false,
)

@Immutable
data class DeepAnalysisResult(
    val installerStore: String = "Unknown",
    val signingSha1: String? = null,
    val signingSha256: String? = null,
    val kotlinVersion: String? = null,
    val activitiesCount: Int = 0,
    val servicesCount: Int = 0,
    val receiversCount: Int = 0,
    val providersCount: Int = 0,
    val splitApks: List<String> = emptyList(),
    val techVersions: Map<String, String> = emptyMap(),
)
