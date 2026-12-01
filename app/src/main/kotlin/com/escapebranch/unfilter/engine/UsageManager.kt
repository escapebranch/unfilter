package com.escapebranch.unfilter.engine

import android.app.AppOpsManager
import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.provider.Settings
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UsageManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val packageManager: PackageManager = context.packageManager

    companion object {
        private const val TAG = "UsageManager"
    }

    fun hasPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun requestPermission() {
        try {
            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "[UsageManager] ERROR: Failed to open usage access settings: ${e.message}", e)
        }
    }

    fun getUsageMap(): Map<String, UsageStats> {
        if (!hasPermission()) {
            Log.d(TAG, "[UsageManager] DEBUG: Usage permission not granted")
            return emptyMap()
        }

        return try {
            val usageStatsManager =
                context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return emptyMap()

            val calendar = Calendar.getInstance()
            val endTime = calendar.timeInMillis
            calendar.add(Calendar.YEAR, -2)
            val startTime = calendar.timeInMillis

            var usageMap = usageStatsManager.queryAndAggregateUsageStats(startTime, endTime)
            if (usageMap == null || usageMap.isEmpty()) {
                usageMap = queryUsageStatsFallback(usageStatsManager, startTime, endTime)
            }
            usageMap ?: emptyMap()
        } catch (e: SecurityException) {
            Log.e(TAG, "[UsageManager] ERROR: SecurityException getting usage stats: ${e.message}")
            emptyMap()
        } catch (e: Exception) {
            Log.e(TAG, "[UsageManager] ERROR: Error getting usage stats: ${e.message}", e)
            emptyMap()
        }
    }

    private fun queryUsageStatsFallback(
        usageStatsManager: UsageStatsManager,
        startTime: Long,
        endTime: Long,
    ): Map<String, UsageStats> {
        return try {
            val usageStatsList = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_BEST,
                startTime,
                endTime,
            ) ?: return emptyMap()

            val aggregated = mutableMapOf<String, UsageStats>()
            for (stats in usageStatsList) {
                val existing = aggregated[stats.packageName]
                if (existing == null || stats.lastTimeUsed > existing.lastTimeUsed) {
                    aggregated[stats.packageName] = stats
                }
            }
            aggregated
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun getAvailableDataRange(): UsageDataRange {
        if (!hasPermission()) {
            return UsageDataRange(0L, 0L, 0, false)
        }

        return try {
            val usageStatsManager =
                context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return UsageDataRange(0L, 0L, 0, false)

            val now = System.currentTimeMillis()
            val twoYearsAgo = now - (730L * 24 * 60 * 60 * 1000)

            var usageMap = usageStatsManager.queryAndAggregateUsageStats(twoYearsAgo, now)
            if (usageMap == null || usageMap.isEmpty()) {
                usageMap = queryUsageStatsFallback(usageStatsManager, twoYearsAgo, now)
            }

            if (usageMap.isEmpty()) {
                return UsageDataRange(0L, 0L, 0, false)
            }

            var oldest = Long.MAX_VALUE
            var newest = 0L

            for (stats in usageMap.values) {
                if (stats.firstTimeStamp > 0 && stats.firstTimeStamp < oldest) {
                    oldest = stats.firstTimeStamp
                }
                if (stats.lastTimeUsed > newest) {
                    newest = stats.lastTimeUsed
                }
            }

            if (oldest == Long.MAX_VALUE) oldest = 0L

            val days = if (oldest > 0L && newest > oldest) {
                ((newest - oldest) / (24L * 60 * 60 * 1000)).toInt()
            } else {
                0
            }

            UsageDataRange(oldest, newest, days, true)
        } catch (e: Exception) {
            Log.e(TAG, "[UsageManager] ERROR: Error getting available data range: ${e.message}", e)
            UsageDataRange(0L, 0L, 0, false)
        }
    }

    fun getDailyUsageSnapshots(startDate: Long, endDate: Long): List<DailyUsageSnapshot> {
        if (!hasPermission()) return emptyList()

        return try {
            val usageStatsManager =
                context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return emptyList()

            val snapshots = mutableListOf<DailyUsageSnapshot>()
            val calendar = Calendar.getInstance()
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

            var currentDate = startDate
            val maxDate = minOf(endDate, System.currentTimeMillis())

            while (currentDate < maxDate) {
                calendar.timeInMillis = currentDate
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                val dayStart = calendar.timeInMillis

                calendar.set(Calendar.HOUR_OF_DAY, 23)
                calendar.set(Calendar.MINUTE, 59)
                calendar.set(Calendar.SECOND, 59)
                calendar.set(Calendar.MILLISECOND, 999)
                val dayEnd = calendar.timeInMillis

                val usageStats = usageStatsManager.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    dayStart,
                    dayEnd,
                )

                if (!usageStats.isNullOrEmpty()) {
                    val appUsages = mutableMapOf<String, Long>()
                    for (stats in usageStats) {
                        if (stats.totalTimeInForeground > 0) {
                            appUsages[stats.packageName] =
                                (appUsages[stats.packageName] ?: 0L) + stats.totalTimeInForeground
                        }
                    }

                    if (appUsages.isNotEmpty()) {
                        snapshots.add(
                            DailyUsageSnapshot(
                                date = dateFormat.format(Date(dayStart)),
                                timestamp = dayStart,
                                appUsages = appUsages,
                            ),
                        )
                    }
                }

                currentDate += 24L * 60 * 60 * 1000
            }

            snapshots
        } catch (e: Exception) {
            Log.e(TAG, "[UsageManager] ERROR: Error getting daily usage snapshots: ${e.message}", e)
            emptyList()
        }
    }

    fun getRecentlyActiveApps(hoursAgo: Int = 24): List<ActiveApp> {
        if (!hasPermission()) return emptyList()

        return try {
            val usageStatsManager =
                context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return emptyList()

            val calendar = Calendar.getInstance()
            val endTime = calendar.timeInMillis
            calendar.add(Calendar.HOUR_OF_DAY, -hoursAgo)
            val startTime = calendar.timeInMillis

            val usageStats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                startTime,
                endTime,
            ) ?: return emptyList()

            val packageUsageMap = mutableMapOf<String, UsageStats>()
            for (stats in usageStats) {
                val existing = packageUsageMap[stats.packageName]
                if (existing == null || stats.lastTimeUsed > existing.lastTimeUsed) {
                    packageUsageMap[stats.packageName] = stats
                }
            }

            packageUsageMap.values
                .filter { it.lastTimeUsed > startTime && it.totalTimeInForeground > 0 }
                .sortedByDescending { it.lastTimeUsed }
                .take(50)
                .mapNotNull { stats ->
                    try {
                        val appInfo = packageManager.getApplicationInfo(stats.packageName, 0)
                        val launchIntent = packageManager.getLaunchIntentForPackage(stats.packageName)
                        if (launchIntent == null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) {
                            return@mapNotNull null
                        }
                        val appName = packageManager.getApplicationLabel(appInfo).toString()
                        ActiveApp(
                            packageName = stats.packageName,
                            appName = appName,
                            lastTimeUsed = stats.lastTimeUsed,
                            totalTimeInForeground = stats.totalTimeInForeground,
                        )
                    } catch (_: Exception) {
                        null
                    }
                }
        } catch (e: Exception) {
            Log.e(TAG, "[UsageManager] ERROR: Error getting recently active apps: ${e.message}", e)
            emptyList()
        }
    }

    fun getAppUsageHistory(packageName: String, installTime: Long? = null): List<AppUsagePoint> {
        if (!hasPermission()) return emptyList()

        return try {
            val usageStatsManager =
                context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return emptyList()

            val calendar = Calendar.getInstance()
            val endTime = calendar.timeInMillis
            val startTime = if (installTime != null && installTime > 0) {
                installTime
            } else {
                calendar.add(Calendar.YEAR, -2)
                calendar.timeInMillis
            }

            val usageStatsList = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                startTime,
                endTime,
            ) ?: return emptyList()

            val dailyUsage = mutableMapOf<Long, Long>()
            for (stats in usageStatsList) {
                if (stats.packageName == packageName) {
                    val cal = Calendar.getInstance()
                    cal.timeInMillis = stats.firstTimeStamp
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    val dayStart = cal.timeInMillis
                    dailyUsage[dayStart] = (dailyUsage[dayStart] ?: 0L) + stats.totalTimeInForeground
                }
            }

            val result = mutableListOf<AppUsagePoint>()
            val todayCal = Calendar.getInstance()
            val daysSinceStart = ((endTime - startTime) / (24L * 60 * 60 * 1000)).toInt().coerceIn(1, 730)

            for (i in 0 until daysSinceStart) {
                val dateCal = Calendar.getInstance()
                dateCal.timeInMillis = todayCal.timeInMillis
                dateCal.add(Calendar.DAY_OF_YEAR, -i)
                dateCal.set(Calendar.HOUR_OF_DAY, 0)
                dateCal.set(Calendar.MINUTE, 0)
                dateCal.set(Calendar.SECOND, 0)
                dateCal.set(Calendar.MILLISECOND, 0)
                val dayStart = dateCal.timeInMillis

                result.add(
                    AppUsagePoint(
                        dateMillis = dayStart,
                        usageMillis = dailyUsage[dayStart] ?: 0L,
                    ),
                )
            }

            result.reversed()
        } catch (e: Exception) {
            Log.e(TAG, "[UsageManager] ERROR: Error getting usage history for $packageName: ${e.message}", e)
            emptyList()
        }
    }
}
