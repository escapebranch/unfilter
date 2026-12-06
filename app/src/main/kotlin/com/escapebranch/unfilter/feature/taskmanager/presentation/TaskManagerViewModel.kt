package com.escapebranch.unfilter.feature.taskmanager.presentation

import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.escapebranch.unfilter.core.logging.LoggingService
import com.escapebranch.unfilter.engine.ActiveApp
import com.escapebranch.unfilter.engine.AndroidProcess
import com.escapebranch.unfilter.engine.AppBatteryImpact
import com.escapebranch.unfilter.engine.AppIconLoader
import com.escapebranch.unfilter.engine.BatteryAnalyzer
import com.escapebranch.unfilter.engine.BatteryImpactData
import com.escapebranch.unfilter.engine.DailyBatteryUsage
import com.escapebranch.unfilter.engine.ProcessManager
import com.escapebranch.unfilter.engine.SystemDetailReader
import com.escapebranch.unfilter.engine.SystemDetails
import com.escapebranch.unfilter.engine.UsageManager
import com.escapebranch.unfilter.feature.apps.data.DeviceAppsRepository
import com.escapebranch.unfilter.feature.taskmanager.domain.ProcessHistoryTracker
import com.escapebranch.unfilter.feature.taskmanager.domain.ProcessWithHistory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@Immutable
data class TaskManagerUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val hasUsagePermission: Boolean = false,
    val searchQuery: String = "",
    val deviceModel: String = "${Build.BRAND} ${Build.MODEL}".trim(),
    val androidVersion: String = "Android ${Build.VERSION.RELEASE}",
    val batteryLevel: Int = 0,
    val isCharging: Boolean = false,
    val systemDetails: SystemDetails = SystemDetails(
        memInfo = emptyMap(),
        cpuTemp = 0.0,
        gpuUsage = "N/A",
        kernel = "...",
        cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
    ),
    val processesWithHistory: List<ProcessWithHistory> = emptyList(),
    val activeApps: List<ActiveApp> = emptyList(),
    val processMatches: Map<String, AndroidProcess> = emptyMap(),
    val cpuPercentage: Double = 0.0,
    val processError: String? = null,
    val batteryData: BatteryImpactData? = null,
    val isBatteryLoading: Boolean = true,
    val batteryError: String? = null,
    val selectedBatteryApp: AppBatteryImpact? = null,
    val selectedAppBatteryHistory: List<DailyBatteryUsage> = emptyList(),
    val isBatteryHistoryLoading: Boolean = false,
)

@HiltViewModel
class TaskManagerViewModel @Inject constructor(
    private val processManager: ProcessManager,
    private val usageManager: UsageManager,
    private val batteryAnalyzer: BatteryAnalyzer,
    private val systemDetailReader: SystemDetailReader,
    private val appsRepository: DeviceAppsRepository,
    val iconLoader: AppIconLoader,
) : ViewModel() {

    companion object {
        private const val TAG = "TaskManager"
        private const val FAST_POLL_MS = 3_000L
        private const val SLOW_POLL_MS = 30_000L
    }

    private val _uiState = MutableStateFlow(TaskManagerUiState())
    val uiState: StateFlow<TaskManagerUiState> = _uiState.asStateFlow()

    private val historyTracker = ProcessHistoryTracker()
    private var pollingJob: Job? = null
    private var slowPollingJob: Job? = null

    init {
        refreshPermission()
        loadBatteryImpact()
    }

    fun setPollingActive(active: Boolean) {
        if (active) {
            val previouslyGranted = _uiState.value.hasUsagePermission
            refreshPermission()
            if (!previouslyGranted && _uiState.value.hasUsagePermission) {
                loadBatteryImpact()
            }
            startPolling()
        } else {
            stopPolling()
        }
    }

    fun refreshPermission() {
        val granted = appsRepository.checkUsagePermission()
        _uiState.update { it.copy(hasUsagePermission = granted) }
    }

    fun requestUsagePermission() {
        appsRepository.requestUsagePermission()
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun refreshNow() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            fetchSystemAndProcesses()
            fetchActiveApps()
            loadBatteryImpact()
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }

    fun loadAppBatteryHistory(app: AppBatteryImpact) {
        _uiState.update {
            it.copy(
                selectedBatteryApp = app,
                selectedAppBatteryHistory = emptyList(),
                isBatteryHistoryLoading = true,
            )
        }
        viewModelScope.launch {
            val history = withContext(Dispatchers.IO) {
                try {
                    batteryAnalyzer.getAppBatteryHistory(app.packageName, daysBack = 7)
                } catch (e: Exception) {
                    LoggingService.error("Failed loading battery history for ${app.packageName}", tag = TAG, error = e)
                    emptyList()
                }
            }
            _uiState.update {
                it.copy(
                    selectedAppBatteryHistory = history,
                    isBatteryHistoryLoading = false,
                )
            }
        }
    }

    fun dismissBatteryHistory() {
        _uiState.update {
            it.copy(
                selectedBatteryApp = null,
                selectedAppBatteryHistory = emptyList(),
                isBatteryHistoryLoading = false,
            )
        }
    }

    private fun startPolling() {
        if (pollingJob?.isActive == true) return
        pollingJob = viewModelScope.launch {
            while (isActive) {
                fetchSystemAndProcesses()
                delay(FAST_POLL_MS)
            }
        }
        if (slowPollingJob?.isActive == true) return
        slowPollingJob = viewModelScope.launch {
            while (isActive) {
                fetchActiveApps()
                delay(SLOW_POLL_MS)
            }
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
        slowPollingJob?.cancel()
        slowPollingJob = null
    }

    private suspend fun fetchSystemAndProcesses() {
        val (sysDetails, batteryLevel, isCharging) = withContext(Dispatchers.IO) {
            val details = try {
                systemDetailReader.getSystemDetails()
            } catch (e: Exception) {
                LoggingService.error("System details read failed", tag = TAG, error = e)
                _uiState.value.systemDetails
            }
            val level = try {
                batteryAnalyzer.getBatteryLevel().coerceIn(0, 100)
            } catch (_: Exception) {
                _uiState.value.batteryLevel
            }
            val charging = try {
                batteryAnalyzer.isBatteryCharging()
            } catch (_: Exception) {
                _uiState.value.isCharging
            }
            Triple(details, level, charging)
        }

        var procError: String? = null
        val processes = withContext(Dispatchers.IO) {
            try {
                processManager.getRunningProcesses()
            } catch (e: Exception) {
                procError = e.message ?: "Process fetch failed"
                LoggingService.error("Process fetch failed", tag = TAG, error = e)
                emptyList()
            }
        }

        val withHistory = historyTracker.updateWithProcesses(
            processes = processes,
            cpuCores = sysDetails.cpuCores,
        )

        val totalCpu = if (withHistory.isEmpty()) {
            -1.0
        } else {
            withHistory.sumOf { it.currentCpu }.coerceIn(0.0, 100.0)
        }

        val normalizedProcs = withHistory.map { it.process }
        val matches = matchProcessesToApps(_uiState.value.activeApps, normalizedProcs)

        _uiState.update {
            it.copy(
                isLoading = false,
                systemDetails = sysDetails,
                batteryLevel = batteryLevel,
                isCharging = isCharging,
                processesWithHistory = withHistory,
                processMatches = matches,
                cpuPercentage = totalCpu,
                processError = procError,
            )
        }
    }

    private suspend fun fetchActiveApps() {
        val apps = withContext(Dispatchers.IO) {
            try {
                usageManager.getRecentlyActiveApps(hoursAgo = 24)
            } catch (e: Exception) {
                LoggingService.error("Active apps fetch failed", tag = TAG, error = e)
                emptyList()
            }
        }
        val normalizedProcs = _uiState.value.processesWithHistory.map { it.process }
        val matches = matchProcessesToApps(apps, normalizedProcs)

        _uiState.update {
            it.copy(
                isLoading = false,
                activeApps = apps,
                processMatches = matches,
            )
        }
    }

    private fun loadBatteryImpact() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBatteryLoading = true, batteryError = null) }
            var err: String? = null
            val data = withContext(Dispatchers.IO) {
                try {
                    batteryAnalyzer.getBatteryImpactData(hoursBack = 24)
                } catch (e: Exception) {
                    err = e.message ?: "Unable to load data"
                    LoggingService.error("Battery impact fetch failed", tag = TAG, error = e)
                    null
                }
            }
            _uiState.update {
                it.copy(
                    batteryData = data,
                    isBatteryLoading = false,
                    batteryError = err,
                )
            }
        }
    }

    private fun matchProcessesToApps(
        apps: List<ActiveApp>,
        processes: List<AndroidProcess>,
    ): Map<String, AndroidProcess> {
        if (apps.isEmpty() || processes.isEmpty()) return emptyMap()
        val matches = HashMap<String, AndroidProcess>()
        for (app in apps) {
            val match = processes.firstOrNull { proc ->
                proc.name == app.packageName || proc.name.startsWith("${app.packageName}:")
            }
            if (match != null) {
                matches[app.packageName] = match
            }
        }
        return matches
    }
}
