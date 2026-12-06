package com.escapebranch.unfilter.engine

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BatteryAnalyzer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val usageManager: UsageManager,
) {
    private val packageManager: PackageManager = context.packageManager
    private val usageStatsManager: UsageStatsManager? by lazy {
        context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
    }
    private val powerManager: PowerManager? by lazy {
        context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    }
    private val batteryManager: BatteryManager? by lazy {
        context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
    }

    fun getBatteryImpactData(hoursBack: Int = 24): BatteryImpactData {
        if (!usageManager.hasPermission()) {
            return BatteryImpactData(emptyList(), emptyList(), System.currentTimeMillis())
        }
        val manager = usageStatsManager
            ?: return BatteryImpactData(emptyList(), emptyList(), System.currentTimeMillis())

        return try {
            val endInstant = Instant.now()
            val endTime = endInstant.toEpochMilli()
            val startTime = endInstant.minus(hoursBack.toLong(), ChronoUnit.HOURS).toEpochMilli()

            val usageEvents = manager.queryEvents(startTime, endTime)
            val appStats = mutableMapOf<String, AppBatteryStats>()
            val currentEvent = UsageEvents.Event()
            val foregroundStartTimes = mutableMapOf<String, Long>()

            while (usageEvents.hasNextEvent()) {
                usageEvents.getNextEvent(currentEvent)
                val packageName = currentEvent.packageName ?: continue
                val stats = appStats.getOrPut(packageName) { AppBatteryStats(packageName) }

                when {
                    isForegroundEvent(currentEvent.eventType) -> {
                        foregroundStartTimes[packageName] = currentEvent.timeStamp
                        stats.foregroundTransitions++
                    }
                    isBackgroundEvent(currentEvent.eventType) -> {
                        val startTs = foregroundStartTimes.remove(packageName)
                        if (startTs != null) {
                            stats.totalForegroundTimeMs += (currentEvent.timeStamp - startTs).coerceAtLeast(0L)
                        }
                    }
                }

                if (isForegroundEvent(currentEvent.eventType)) {
                    val lastActivity = stats.lastActivityTimestamp
                    if (lastActivity > 0 && currentEvent.timeStamp - lastActivity > 60_000L) {
                        stats.wakeupCount++
                    }
                }
                stats.lastActivityTimestamp = currentEvent.timeStamp
            }

            val usageStatsList = manager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                startTime,
                endTime,
            ) ?: emptyList()

            for (usage in usageStatsList) {
                val stats = appStats.getOrPut(usage.packageName) { AppBatteryStats(usage.packageName) }
                stats.totalForegroundTimeMs = maxOf(stats.totalForegroundTimeMs, usage.totalTimeInForeground)
            }

            val results = mutableListOf<AppBatteryImpact>()
            val totalDeviceUptime = (endTime - startTime).coerceAtLeast(1L)

            for ((packageName, stats) in appStats) {
                try {
                    val appInfo = packageManager.getApplicationInfoCompat(packageName, 0)
                    val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
                    if (launchIntent == null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) {
                        val isKnownSystemApp = packageName.contains("google") ||
                            packageName.contains("samsung") ||
                            packageName.contains("android.gms")
                        if (!isKnownSystemApp) continue
                    }

                    val appName = packageManager.getApplicationLabel(appInfo).toString()
                    val cpuDrain = calculateCpuDrain(stats)
                    val wakelockDrain = calculateWakelockDrain(stats)
                    val networkDrain = calculateNetworkDrain(stats)
                    val totalDrain = cpuDrain + wakelockDrain + networkDrain

                    if (stats.totalForegroundTimeMs < 1000 && stats.wakeupCount == 0 && totalDrain < 0.1) {
                        continue
                    }

                    results.add(
                        AppBatteryImpact(
                            packageName = packageName,
                            appName = appName,
                            foregroundTimeMs = stats.totalForegroundTimeMs,
                            wakeupCount = stats.wakeupCount,
                            foregroundTransitions = stats.foregroundTransitions,
                            cpuDrain = cpuDrain,
                            wakelockDrain = wakelockDrain,
                            networkDrain = networkDrain,
                            totalDrain = totalDrain,
                            isBackgroundVampire = isBackgroundVampire(stats, totalDeviceUptime),
                        ),
                    )
                } catch (_: Exception) {
                }
            }

            val sorted = results.sortedByDescending { it.totalDrain }
            val vampires = sorted.filter { it.isBackgroundVampire }
            BatteryImpactData(
                apps = sorted,
                vampires = vampires,
                lastUpdatedMillis = System.currentTimeMillis(),
            )
        } catch (_: Exception) {
            BatteryImpactData(emptyList(), emptyList(), System.currentTimeMillis())
        }
    }

    fun getAppBatteryHistory(packageName: String, daysBack: Int = 7): List<DailyBatteryUsage> {
        val manager = usageStatsManager ?: return emptyList()
        val results = mutableListOf<DailyBatteryUsage>()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        for (day in 0 until daysBack) {
            val targetDate = today.minusDays(day.toLong())
            val dayStartMillis = targetDate.atStartOfDay(zone).toInstant().toEpochMilli()
            val dayEndMillis = targetDate.atTime(LocalTime.of(23, 59, 59)).atZone(zone).toInstant().toEpochMilli()

            val usageStats = manager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                dayStartMillis,
                dayEndMillis,
            ) ?: emptyList()

            var foregroundTime = 0L
            for (stats in usageStats) {
                if (stats.packageName == packageName) {
                    foregroundTime += stats.totalTimeInForeground
                }
            }
            val estimatedDrain = ((foregroundTime.toDouble() / 3_600_000.0) * 1.5).coerceAtMost(15.0)
            results.add(
                DailyBatteryUsage(
                    dateMillis = dayStartMillis,
                    foregroundTimeMs = foregroundTime,
                    estimatedDrain = estimatedDrain,
                ),
            )
        }
        return results.reversed()
    }

    private fun isForegroundEvent(eventType: Int): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            eventType == UsageEvents.Event.ACTIVITY_RESUMED
        } else {
            @Suppress("DEPRECATION")
            eventType == UsageEvents.Event.MOVE_TO_FOREGROUND || eventType == UsageEvents.Event.ACTIVITY_RESUMED
        }

    private fun isBackgroundEvent(eventType: Int): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            eventType == UsageEvents.Event.ACTIVITY_PAUSED
        } else {
            @Suppress("DEPRECATION")
            eventType == UsageEvents.Event.MOVE_TO_BACKGROUND || eventType == UsageEvents.Event.ACTIVITY_PAUSED
        }

    fun isBatteryCharging(): Boolean {
        val batteryIntent = try {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        } catch (_: Exception) {
            null
        }
        if (batteryIntent != null) {
            val status = batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val plugged = batteryIntent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
            if (status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL ||
                plugged != 0
            ) {
                return true
            }
            if (status == BatteryManager.BATTERY_STATUS_DISCHARGING ||
                status == BatteryManager.BATTERY_STATUS_NOT_CHARGING
            ) {
                return false
            }
        }
        val bm = batteryManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            bm.isCharging
        } else {
            bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_STATUS) == BatteryManager.BATTERY_STATUS_CHARGING
        }
    }

    fun getBatteryLevel(): Int =
        batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1

    fun isPowerSaveMode(): Boolean = powerManager?.isPowerSaveMode ?: false

    private fun calculateCpuDrain(stats: AppBatteryStats): Double {
        val hoursInForeground = stats.totalForegroundTimeMs.toDouble() / 3_600_000.0
        return (hoursInForeground * 2.0).coerceAtMost(25.0)
    }

    private fun calculateWakelockDrain(stats: AppBatteryStats): Double =
        (stats.wakeupCount * 0.05 + stats.foregroundTransitions * 0.02).coerceAtMost(10.0)

    private fun calculateNetworkDrain(stats: AppBatteryStats): Double {
        val hoursInForeground = stats.totalForegroundTimeMs.toDouble() / 3_600_000.0
        return (hoursInForeground * 0.3).coerceAtMost(5.0)
    }

    private fun isBackgroundVampire(stats: AppBatteryStats, totalTime: Long): Boolean {
        val foregroundRatio = stats.totalForegroundTimeMs.toDouble() / totalTime
        val hasHighWakeups = stats.wakeupCount > 10 || stats.foregroundTransitions > 20
        return foregroundRatio < 0.01 && hasHighWakeups
    }

    private data class AppBatteryStats(
        val packageName: String,
        var totalForegroundTimeMs: Long = 0,
        var wakeupCount: Int = 0,
        var foregroundTransitions: Int = 0,
        var lastActivityTimestamp: Long = 0,
    )
}
