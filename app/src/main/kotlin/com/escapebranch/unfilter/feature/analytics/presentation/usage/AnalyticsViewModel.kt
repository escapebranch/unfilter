package com.escapebranch.unfilter.feature.analytics.presentation.usage

import android.app.Activity
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.escapebranch.unfilter.core.version.ReviewService
import com.escapebranch.unfilter.core.version.ReviewTriggerScenario
import com.escapebranch.unfilter.engine.AppActionsManager
import com.escapebranch.unfilter.engine.AppIconLoader
import com.escapebranch.unfilter.engine.DeviceApp
import com.escapebranch.unfilter.feature.analytics.data.UsageStatsLocalCache
import com.escapebranch.unfilter.feature.analytics.domain.UsageAggregationService
import com.escapebranch.unfilter.feature.analytics.domain.UsageStatsSyncService
import com.escapebranch.unfilter.feature.apps.data.AppsState
import com.escapebranch.unfilter.feature.apps.data.DeviceAppsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject

enum class UsageTimeRange(val label: String, val windowDays: Int?) {
    ALL("All", null),
    DAILY("Daily", 1),
    WEEKLY("Weekly", 7),
    MONTHLY("Monthly", 30),
    CUSTOM("Custom", null),
}

@Immutable
data class PersistentUsageStats(
    val aggregatedUsage: Map<String, Long> = emptyMap(),
    val trackedPeriodMillis: Long = 0L,
    val hasDataGap: Boolean = false,
    val systemAvailableDays: Int = 0,
    val storedSnapshotCount: Int = 0,
)

@Immutable
data class AnalyticsUiState(
    val isLoading: Boolean = true,
    val isRangeLoading: Boolean = false,
    val hasUsagePermission: Boolean = false,
    val selectedRange: UsageTimeRange = UsageTimeRange.ALL,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null,
    val searchQuery: String = "",
    val topCount: Int = 5,
    val touchedIndex: Int = -1,
    val persistentStats: PersistentUsageStats? = null,
    val trackedPeriodLabel: String = "",
    val allMatchingApps: List<DeviceApp> = emptyList(),
    val topApps: List<DeviceApp> = emptyList(),
    val totalUsageMillis: Long = 0L,
    val otherUsageMillis: Long = 0L,
    val roastMessage: String = "",
    val errorMessage: String? = null,
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val appsRepository: DeviceAppsRepository,
    private val localCache: UsageStatsLocalCache,
    private val aggregationService: UsageAggregationService,
    private val syncService: UsageStatsSyncService,
    private val actionsManager: AppActionsManager,
    private val reviewService: ReviewService,
    val iconLoader: AppIconLoader,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    private var cachedInstalledApps: List<DeviceApp> = emptyList()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            syncService.initializeTracking()
            syncService.syncUsageStats()
        }

        refreshPermission()

        viewModelScope.launch {
            appsRepository.appsState.collect { state ->
                when (state) {
                    is AppsState.Loading -> {
                        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                    }
                    is AppsState.Error -> {
                        _uiState.update {
                            it.copy(isLoading = false, errorMessage = state.message)
                        }
                    }
                    is AppsState.Data -> {
                        cachedInstalledApps = state.apps
                        computeStatsAndSlice()
                    }
                }
            }
        }
    }

    fun refreshPermission() {
        val granted = appsRepository.checkUsagePermission()
        _uiState.update { it.copy(hasUsagePermission = granted) }
    }

    fun requestUsagePermission() {
        appsRepository.requestUsagePermission()
    }

    fun setTimeRange(range: UsageTimeRange) {
        _uiState.update {
            it.copy(
                selectedRange = range,
                touchedIndex = -1,
                isRangeLoading = range != UsageTimeRange.ALL,
            )
        }
        viewModelScope.launch { computeStatsAndSlice() }
    }

    fun setCustomDateRange(startMillis: Long, endMillis: Long) {
        val endCalendar = Calendar.getInstance().apply {
            timeInMillis = endMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        _uiState.update {
            it.copy(
                selectedRange = UsageTimeRange.CUSTOM,
                customStartMillis = startMillis,
                customEndMillis = endCalendar.timeInMillis,
                touchedIndex = -1,
                isRangeLoading = true,
            )
        }
        viewModelScope.launch { computeStatsAndSlice() }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query, touchedIndex = -1) }
        applySliceOnly()
    }

    fun onTopCountSelected(count: Int) {
        _uiState.update { it.copy(topCount = count, touchedIndex = -1) }
        applySliceOnly()
    }

    fun onSectionTouched(index: Int) {
        _uiState.update { it.copy(touchedIndex = index) }
    }

    private suspend fun computeStatsAndSlice() {
        val stateSnapshot = _uiState.value
        val apps = cachedInstalledApps
        val range = stateSnapshot.selectedRange

        val stats: PersistentUsageStats = if (range == UsageTimeRange.ALL) {
            val dataRange = appsRepository.getAvailableDataRange()
            val storedSnapshots = localCache.getDailySnapshots()
            val metadata = localCache.getMetadata()

            val systemData = HashMap<String, Long>(apps.size)
            for (app in apps) {
                if (app.totalTimeInForeground > 0L) {
                    systemData[app.packageName] = app.totalTimeInForeground
                }
            }

            val oldestMillis = if (dataRange.hasData) {
                dataRange.oldestTimestamp
            } else {
                System.currentTimeMillis()
            }

            val aggregated = aggregationService.aggregateUsageStats(
                systemData = systemData,
                storedSnapshots = storedSnapshots,
                systemDataOldestMillis = oldestMillis,
            )
            val trackedMillis = aggregationService.getTotalTrackedPeriodMillis(
                trackingStartMillis = metadata.trackingStartMillis,
                systemDataOldestMillis = oldestMillis,
            )
            val hasGap = aggregationService.detectDataGap(
                snapshots = storedSnapshots,
                systemDataOldestMillis = oldestMillis,
            )

            PersistentUsageStats(
                aggregatedUsage = aggregated,
                trackedPeriodMillis = trackedMillis,
                hasDataGap = hasGap,
                systemAvailableDays = dataRange.availableDays,
                storedSnapshotCount = storedSnapshots.size,
            )
        } else {
            val (rangeStart, rangeEnd, windowDays) = resolveRangeWindow(
                range = range,
                customStart = stateSnapshot.customStartMillis,
                customEnd = stateSnapshot.customEndMillis,
            )

            val systemSnapshots = appsRepository.getDailyUsageSnapshots(rangeStart, rangeEnd)
            val snapshots = if (systemSnapshots.isNotEmpty()) {
                systemSnapshots
            } else {
                localCache.getDailySnapshots().filter { it.timestamp in rangeStart..rangeEnd }
            }

            val aggregated = aggregationService.aggregateSnapshotsForRange(
                snapshots = snapshots,
                rangeStartMillis = rangeStart,
                rangeEndMillis = rangeEnd,
            )

            PersistentUsageStats(
                aggregatedUsage = aggregated,
                trackedPeriodMillis = windowDays.toLong() * 24L * 60L * 60L * 1000L,
                hasDataGap = false,
                systemAvailableDays = windowDays,
                storedSnapshotCount = snapshots.size,
            )
        }

        val periodLabel = formatPeriodLabel(range, stats.trackedPeriodMillis, stateSnapshot.customStartMillis, stateSnapshot.customEndMillis)

        _uiState.update {
            it.copy(
                isLoading = false,
                isRangeLoading = false,
                persistentStats = stats,
                trackedPeriodLabel = periodLabel,
                errorMessage = null,
            )
        }
        applySliceOnly()
    }

    private fun applySliceOnly() {
        val current = _uiState.value
        val stats = current.persistentStats
        val aggregated = stats?.aggregatedUsage

        val rangeAwareApps = if (current.selectedRange == UsageTimeRange.ALL && aggregated == null) {
            cachedInstalledApps
        } else {
            cachedInstalledApps.map { app ->
                val usage = aggregated?.get(app.packageName)
                    ?: if (current.selectedRange == UsageTimeRange.ALL) app.totalTimeInForeground else 0L
                app.copy(totalTimeInForeground = usage)
            }
        }

        val sliced = aggregationService.sliceTopApps(
            apps = rangeAwareApps,
            query = current.searchQuery,
            topCount = current.topCount,
        )

        _uiState.update {
            it.copy(
                allMatchingApps = sliced.matchingApps,
                topApps = sliced.topApps,
                totalUsageMillis = sliced.totalUsageMillis,
                otherUsageMillis = sliced.otherUsageMillis,
                roastMessage = aggregationService.getRoastMessage(sliced.totalUsageMillis),
            )
        }
    }

    private fun resolveRangeWindow(
        range: UsageTimeRange,
        customStart: Long?,
        customEnd: Long?,
    ): Triple<Long, Long, Int> {
        val now = System.currentTimeMillis()
        if (range == UsageTimeRange.CUSTOM && customStart != null && customEnd != null) {
            val days = (((customEnd - customStart) / (24L * 60L * 60L * 1000L)).toInt() + 1)
                .coerceAtLeast(1)
            return Triple(customStart, customEnd, days)
        }
        val windowDays = range.windowDays ?: 1
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -(windowDays - 1))
        }
        return Triple(cal.timeInMillis, now, windowDays)
    }

    private fun formatPeriodLabel(
        range: UsageTimeRange,
        trackedMillis: Long,
        customStart: Long?,
        customEnd: Long?,
    ): String {
        if (range == UsageTimeRange.CUSTOM && customStart != null && customEnd != null) {
            val startCal = Calendar.getInstance().apply { timeInMillis = customStart }
            val endCal = Calendar.getInstance().apply { timeInMillis = customEnd }
            val shortFmt = SimpleDateFormat("MMM d", Locale.getDefault())
            val yearFmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
            return if (startCal.get(Calendar.YEAR) == endCal.get(Calendar.YEAR)) {
                "${shortFmt.format(Date(customStart))} – ${yearFmt.format(Date(customEnd))}"
            } else {
                "${yearFmt.format(Date(customStart))} – ${yearFmt.format(Date(customEnd))}"
            }
        }
        return aggregationService.formatTrackedPeriod(trackedMillis)
    }

    fun sharePosterFile(file: File, shareText: String, activity: Activity?) {
        actionsManager.shareFile(
            file = file,
            mimeType = "image/png",
            text = shareText,
        )
        viewModelScope.launch {
            reviewService.requestReviewTrigger(ReviewTriggerScenario.SHARE_USAGE_STATISTICS, activity)
        }
    }
}
