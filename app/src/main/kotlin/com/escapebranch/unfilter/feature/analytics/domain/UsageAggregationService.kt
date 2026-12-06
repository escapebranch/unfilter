package com.escapebranch.unfilter.feature.analytics.domain

import com.escapebranch.unfilter.engine.DailyUsageSnapshot
import com.escapebranch.unfilter.engine.DeviceApp
import javax.inject.Inject
import javax.inject.Singleton

data class UsageSliceResult(
    val matchingApps: List<DeviceApp>,
    val topApps: List<DeviceApp>,
    val totalUsageMillis: Long,
    val otherUsageMillis: Long,
)

@Singleton
class UsageAggregationService @Inject constructor() {

    companion object {
        private const val DAY_MS = 24L * 60L * 60L * 1000L
    }

    fun aggregateUsageStats(
        systemData: Map<String, Long>,
        storedSnapshots: List<DailyUsageSnapshot>,
        systemDataOldestMillis: Long,
    ): Map<String, Long> {
        val aggregated = LinkedHashMap<String, Long>()

        for (snapshot in storedSnapshots) {
            if (snapshot.timestamp < systemDataOldestMillis) {
                for ((pkg, millis) in snapshot.appUsages) {
                    aggregated[pkg] = (aggregated[pkg] ?: 0L) + millis
                }
            }
        }

        for ((pkg, millis) in systemData) {
            aggregated[pkg] = (aggregated[pkg] ?: 0L) + millis
        }

        return aggregated
    }

    fun aggregateSnapshotsForRange(
        snapshots: List<DailyUsageSnapshot>,
        rangeStartMillis: Long,
        rangeEndMillis: Long,
    ): Map<String, Long> {
        val aggregated = LinkedHashMap<String, Long>()
        for (snapshot in snapshots) {
            if (snapshot.timestamp in rangeStartMillis..rangeEndMillis) {
                for ((pkg, millis) in snapshot.appUsages) {
                    aggregated[pkg] = (aggregated[pkg] ?: 0L) + millis
                }
            }
        }
        return aggregated
    }

    fun getTotalTrackedPeriodMillis(
        trackingStartMillis: Long?,
        systemDataOldestMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
    ): Long {
        val earliest = if (trackingStartMillis == null) {
            systemDataOldestMillis
        } else {
            minOf(trackingStartMillis, systemDataOldestMillis)
        }
        return (nowMillis - earliest).coerceAtLeast(0L)
    }

    fun detectDataGap(
        snapshots: List<DailyUsageSnapshot>,
        systemDataOldestMillis: Long,
    ): Boolean {
        if (snapshots.isEmpty()) return false
        val latestTimestamp = snapshots.maxOf { it.timestamp }
        val gapDays = (systemDataOldestMillis - latestTimestamp) / DAY_MS
        return gapDays > 2L
    }

    fun formatTrackedPeriod(periodMillis: Long): String {
        val days = (periodMillis / DAY_MS).toInt().coerceAtLeast(0)
        return when {
            days >= 365 -> {
                val years = days / 365
                val remainingMonths = (days % 365) / 30
                if (remainingMonths > 0) {
                    "$years year${if (years > 1) "s" else ""}, $remainingMonths month${if (remainingMonths > 1) "s" else ""}"
                } else {
                    "$years year${if (years > 1) "s" else ""}"
                }
            }
            days >= 30 -> {
                val months = days / 30
                "$months month${if (months > 1) "s" else ""}"
            }
            days >= 7 -> {
                val weeks = days / 7
                "$weeks week${if (weeks > 1) "s" else ""}"
            }
            else -> "$days day${if (days > 1) "s" else ""}"
        }
    }

    fun getRoastMessage(durationMillis: Long): String {
        val hours = durationMillis / (60L * 60L * 1000L)
        return when {
            hours > 1000L -> "That's... a significant portion of your finite existence."
            hours > 500L -> "You could have walked to Mordor and back."
            hours > 100L -> "Think of the books you could have read."
            hours > 24L -> "A whole day gone. Poof."
            hours > 5L -> "Productivity taking a hit, isn't it?"
            else -> "Surprisingly productive... or just installed?"
        }
    }

    fun sliceTopApps(
        apps: List<DeviceApp>,
        query: String,
        topCount: Int,
    ): UsageSliceResult {
        val trimmed = query.trim().lowercase()
        val matching = apps
            .asSequence()
            .filter { it.totalTimeInForeground > 0L }
            .filter { app ->
                trimmed.isEmpty() ||
                    app.appName.lowercase().contains(trimmed) ||
                    app.packageName.lowercase().contains(trimmed)
            }
            .sortedByDescending { it.totalTimeInForeground }
            .toList()

        val totalUsage = matching.sumOf { it.totalTimeInForeground }
        val topApps = matching.take(topCount.coerceAtLeast(1))
        val topUsage = topApps.sumOf { it.totalTimeInForeground }
        val otherUsage = (totalUsage - topUsage).coerceAtLeast(0L)

        return UsageSliceResult(
            matchingApps = matching,
            topApps = topApps,
            totalUsageMillis = totalUsage,
            otherUsageMillis = otherUsage,
        )
    }
}
