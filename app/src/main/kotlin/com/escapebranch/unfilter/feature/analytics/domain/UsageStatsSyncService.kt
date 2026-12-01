package com.escapebranch.unfilter.feature.analytics.domain

import com.escapebranch.unfilter.core.logging.LoggingService
import com.escapebranch.unfilter.feature.analytics.data.UsageStatsLocalCache
import com.escapebranch.unfilter.feature.apps.data.DeviceAppsRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UsageStatsSyncService @Inject constructor(
    private val appsRepository: DeviceAppsRepository,
    private val localCache: UsageStatsLocalCache,
) {
    companion object {
        private const val TAG = "UsageSync"
        private const val DAY_MS = 24L * 60L * 60L * 1000L
    }

    suspend fun syncUsageStats() {
        try {
            LoggingService.debug("Starting sync...", tag = TAG)
            val dataRange = appsRepository.getAvailableDataRange()
            if (!dataRange.hasData) {
                LoggingService.debug("No data available from system", tag = TAG)
                return
            }

            val metadata = localCache.getMetadata()
            val lastSyncMillis = metadata.lastSyncMillis ?: dataRange.oldestTimestamp
            val nowMillis = System.currentTimeMillis()
            val daysSinceLastSync = (nowMillis - lastSyncMillis) / DAY_MS

            if (daysSinceLastSync == 0L && metadata.lastSyncMillis != null) {
                LoggingService.debug("Already synced today, skipping", tag = TAG)
                return
            }

            val newSnapshots = appsRepository.getDailyUsageSnapshots(
                startDate = lastSyncMillis,
                endDate = nowMillis,
            )

            if (newSnapshots.isEmpty()) {
                LoggingService.debug("No new snapshots to save", tag = TAG)
                return
            }

            localCache.saveDailySnapshots(newSnapshots)
            localCache.pruneOldData(nowMillis)
            LoggingService.info("Sync complete: ${newSnapshots.size} snapshots", tag = TAG)
        } catch (e: Exception) {
            LoggingService.error("Usage sync failed", tag = TAG, error = e)
        }
    }

    suspend fun initializeTracking() {
        try {
            localCache.initializeTracking()
        } catch (e: Exception) {
            LoggingService.error("Error initializing tracking", tag = TAG, error = e)
        }
    }
}
