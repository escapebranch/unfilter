package com.escapebranch.unfilter.feature.analytics.data

import com.escapebranch.unfilter.core.logging.LoggingService
import com.escapebranch.unfilter.core.preferences.UserPreferencesRepository
import com.escapebranch.unfilter.engine.DailyUsageSnapshot
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

data class UsageTrackingMetadata(
    val trackingStartMillis: Long? = null,
    val lastSyncMillis: Long? = null,
)

@Singleton
class UsageStatsLocalCache @Inject constructor(
    private val preferences: UserPreferencesRepository,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    companion object {
        private const val TAG = "UsageStatsLocal"
        private const val TWO_YEARS_MS = 730L * 24L * 60L * 60L * 1000L
    }

    suspend fun saveDailySnapshots(snapshots: List<DailyUsageSnapshot>) {
        try {
            val existing = getDailySnapshots()
            val merged = mergeSnapshots(existing, snapshots)
            val encoded = json.encodeToString(merged)
            preferences.set(UserPreferencesRepository.Keys.USAGE_SNAPSHOTS, encoded)
            preferences.set(
                UserPreferencesRepository.Keys.USAGE_LAST_SYNC,
                System.currentTimeMillis().toString(),
            )
            LoggingService.debug(
                "Saved ${merged.size} snapshots (${snapshots.size} new)",
                tag = TAG,
            )
        } catch (e: Exception) {
            LoggingService.error("Error saving snapshots", tag = TAG, error = e)
        }
    }

    suspend fun getDailySnapshots(): List<DailyUsageSnapshot> {
        return try {
            val raw = preferences.get(UserPreferencesRepository.Keys.USAGE_SNAPSHOTS)
            if (raw.isNullOrBlank()) return emptyList()
            val decoded = json.decodeFromString<List<DailyUsageSnapshot>>(raw)
            LoggingService.debug("Loaded ${decoded.size} snapshots", tag = TAG)
            decoded
        } catch (e: Exception) {
            LoggingService.error("Error loading snapshots", tag = TAG, error = e)
            emptyList()
        }
    }

    private fun mergeSnapshots(
        existing: List<DailyUsageSnapshot>,
        newSnapshots: List<DailyUsageSnapshot>,
    ): List<DailyUsageSnapshot> {
        val merged = LinkedHashMap<String, DailyUsageSnapshot>(existing.size + newSnapshots.size)
        for (snapshot in existing) {
            merged[snapshot.date] = snapshot
        }
        for (snapshot in newSnapshots) {
            merged[snapshot.date] = snapshot
        }
        return merged.values.sortedBy { it.timestamp }
    }

    suspend fun getMetadata(): UsageTrackingMetadata {
        return try {
            val startRaw = preferences.get(UserPreferencesRepository.Keys.USAGE_TRACKING_START)
            val syncRaw = preferences.get(UserPreferencesRepository.Keys.USAGE_LAST_SYNC)
            UsageTrackingMetadata(
                trackingStartMillis = parseTimestampFlexible(startRaw),
                lastSyncMillis = parseTimestampFlexible(syncRaw),
            )
        } catch (e: Exception) {
            LoggingService.error("Error loading metadata", tag = TAG, error = e)
            UsageTrackingMetadata()
        }
    }

    suspend fun initializeTracking() {
        try {
            val existing = preferences.get(UserPreferencesRepository.Keys.USAGE_TRACKING_START)
            if (existing.isNullOrBlank()) {
                preferences.set(
                    UserPreferencesRepository.Keys.USAGE_TRACKING_START,
                    System.currentTimeMillis().toString(),
                )
                LoggingService.info("Initialized tracking", tag = TAG)
            }
        } catch (e: Exception) {
            LoggingService.error("Error initializing tracking", tag = TAG, error = e)
        }
    }

    suspend fun pruneOldData(nowMillis: Long = System.currentTimeMillis()) {
        try {
            val snapshots = getDailySnapshots()
            val cutoff = nowMillis - TWO_YEARS_MS
            val filtered = snapshots.filter { it.timestamp > cutoff }
            if (filtered.size < snapshots.size) {
                val encoded = json.encodeToString(filtered)
                preferences.set(UserPreferencesRepository.Keys.USAGE_SNAPSHOTS, encoded)
                LoggingService.debug(
                    "Pruned ${snapshots.size - filtered.size} old snapshots",
                    tag = TAG,
                )
            }
        } catch (e: Exception) {
            LoggingService.error("Error pruning data", tag = TAG, error = e)
        }
    }

    suspend fun clearAllData() {
        try {
            preferences.remove(UserPreferencesRepository.Keys.USAGE_SNAPSHOTS)
            preferences.remove(UserPreferencesRepository.Keys.USAGE_TRACKING_START)
            preferences.remove(UserPreferencesRepository.Keys.USAGE_LAST_SYNC)
            LoggingService.info("Cleared all usage stats data", tag = TAG)
        } catch (e: Exception) {
            LoggingService.error("Error clearing data", tag = TAG, error = e)
        }
    }

    private fun parseTimestampFlexible(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        raw.toLongOrNull()?.let { return it }
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd",
        )
        for (pattern in patterns) {
            try {
                val fmt = SimpleDateFormat(pattern, Locale.US)
                if (pattern.endsWith("'Z'")) {
                    fmt.timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = fmt.parse(raw)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return null
    }
}
