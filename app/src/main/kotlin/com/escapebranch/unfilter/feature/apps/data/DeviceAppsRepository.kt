package com.escapebranch.unfilter.feature.apps.data

import androidx.compose.runtime.Immutable
import com.escapebranch.unfilter.core.logging.LoggingService
import com.escapebranch.unfilter.engine.AppRepository
import com.escapebranch.unfilter.engine.AppUsagePoint
import com.escapebranch.unfilter.engine.DailyUsageSnapshot
import com.escapebranch.unfilter.engine.DeviceApp
import com.escapebranch.unfilter.engine.ScanProgress
import com.escapebranch.unfilter.engine.UsageDataRange
import com.escapebranch.unfilter.engine.UsageManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
sealed interface AppsState {
    data object Loading : AppsState
    data class Data(val apps: List<DeviceApp>) : AppsState
    data class Error(val message: String, val errorReport: String? = null) : AppsState
}

@Singleton
class DeviceAppsRepository @Inject constructor(
    private val appRepository: AppRepository,
    private val usageManager: UsageManager,
    private val localCache: AppsLocalCache,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val scanMutex = Mutex()

    private val _appsState = MutableStateFlow<AppsState>(AppsState.Loading)
    val appsState: StateFlow<AppsState> = _appsState.asStateFlow()

    private val _scanProgress = MutableStateFlow(
        ScanProgress(status = "Initializing...", percent = 0, current = 0, total = 1),
    )
    val scanProgress: StateFlow<ScanProgress> = _scanProgress.asStateFlow()

    private var activeScanDeferred: CompletableDeferred<List<DeviceApp>>? = null

    @Volatile
    private var isRevalidating = false

    @Volatile
    private var lastRevalidationMillis = 0L

    companion object {
        private const val REVALIDATION_COOLDOWN_MS = 30_000L
        private const val TAG = "DeviceAppsRepo"
    }

    init {
        scope.launch {
            loadFromCache()
        }
    }

    suspend fun loadFromCache(): List<DeviceApp> {
        val cached = localCache.getCachedApps()
        if (cached.isNotEmpty() && _appsState.value is AppsState.Loading) {
            _appsState.value = AppsState.Data(cached)
        } else if (cached.isEmpty() && _appsState.value is AppsState.Loading) {
            _appsState.value = AppsState.Data(emptyList())
        }
        return cached
    }

    suspend fun fullScan(): Result<List<DeviceApp>> {
        val existing = scanMutex.withLock {
            activeScanDeferred?.takeIf { !it.isCompleted }
        }
        if (existing != null) {
            return try {
                Result.success(existing.await())
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        val deferred = CompletableDeferred<List<DeviceApp>>()
        scanMutex.withLock {
            activeScanDeferred = deferred
        }

        return withContext(Dispatchers.IO) {
            try {
                LoggingService.info("Starting full app scan", tag = TAG)
                _appsState.value = AppsState.Loading
                _scanProgress.value = ScanProgress("Fetching app list...", 0, 0, 1)
                localCache.clear()

                val apps = appRepository.getInstalledApps(
                    includeDetails = true,
                    onProgress = { current, total, appName ->
                        val pct = if (total > 0) ((current.toDouble() / total) * 100).toInt() else 0
                        _scanProgress.value = ScanProgress(
                            status = "Scanning $appName",
                            percent = pct.coerceIn(0, 100),
                            current = current,
                            total = total,
                        )
                    },
                    checkScanCancelled = { false },
                )

                _scanProgress.value = ScanProgress("Complete", 100, apps.size, apps.size)
                localCache.saveApps(apps)
                _appsState.value = AppsState.Data(apps)
                lastRevalidationMillis = System.currentTimeMillis()
                LoggingService.info("Scan completed: ${apps.size} apps", tag = TAG)
                deferred.complete(apps)
                Result.success(apps)
            } catch (e: CancellationException) {
                deferred.cancel(e)
                throw e
            } catch (e: AppRepository.ScanFailureException) {
                LoggingService.error("Scan failed with error report", tag = TAG, error = e)
                _appsState.value = AppsState.Error(e.message ?: "Scan failed", e.errorReport)
                deferred.completeExceptionally(e)
                Result.failure(e)
            } catch (e: OutOfMemoryError) {
                val report = "OutOfMemoryError during full scan: ${e.message}"
                LoggingService.error(report, tag = TAG)
                _appsState.value = AppsState.Error("Out of memory during scan", report)
                deferred.completeExceptionally(e)
                Result.failure(e)
            } catch (e: Exception) {
                LoggingService.error("Full scan failed", tag = TAG, error = e)
                _appsState.value = AppsState.Error(e.message ?: "Scan failed")
                deferred.completeExceptionally(e)
                Result.failure(e)
            } finally {
                scanMutex.withLock {
                    if (activeScanDeferred === deferred) activeScanDeferred = null
                }
            }
        }
    }

    suspend fun backgroundRevalidate() {
        val currentState = _appsState.value
        val currentApps = (currentState as? AppsState.Data)?.apps ?: return
        if (currentApps.isEmpty()) return
        if (activeScanDeferred != null || isRevalidating) return

        val elapsed = System.currentTimeMillis() - lastRevalidationMillis
        if (lastRevalidationMillis > 0 && elapsed < REVALIDATION_COOLDOWN_MS) return

        revalidate(currentApps)
    }

    suspend fun revalidate(cachedApps: List<DeviceApp>? = null) = withContext(Dispatchers.IO) {
        if (isRevalidating) return@withContext
        isRevalidating = true
        try {
            val baseApps = cachedApps ?: localCache.getCachedApps()
            val cachedMap = baseApps.associateBy { it.packageName }

            val liteApps = appRepository.getInstalledApps(includeDetails = false)
            val finalApps = mutableListOf<DeviceApp>()
            val toResolve = mutableListOf<String>()

            for (liteApp in liteApps) {
                val cached = cachedMap[liteApp.packageName]
                if (cached != null && cached.lastUpdateTime == liteApp.lastUpdateTime) {
                    finalApps.add(cached)
                } else {
                    toResolve.add(liteApp.packageName)
                }
            }

            if (toResolve.isNotEmpty()) {
                finalApps.addAll(appRepository.getAppsDetails(toResolve))
            }

            localCache.saveApps(finalApps)
            _appsState.value = AppsState.Data(finalApps)
            lastRevalidationMillis = System.currentTimeMillis()
            LoggingService.info("Revalidation complete: ${finalApps.size} apps (${toResolve.size} updated)", tag = TAG)
        } catch (e: Exception) {
            LoggingService.error("Revalidation failed", tag = TAG, error = e)
        } finally {
            isRevalidating = false
        }
    }

    suspend fun resyncApp(packageName: String): DeviceApp? = withContext(Dispatchers.IO) {
        try {
            val details = appRepository.getAppsDetails(listOf(packageName))
            val updated = details.firstOrNull() ?: return@withContext null

            val current = (_appsState.value as? AppsState.Data)?.apps ?: localCache.getCachedApps()
            val exists = current.any { it.packageName == packageName }
            val updatedList = if (exists) {
                current.map { if (it.packageName == packageName) updated else it }
            } else {
                current + updated
            }
            localCache.saveApps(updatedList)
            _appsState.value = AppsState.Data(updatedList)
            updated
        } catch (e: Exception) {
            LoggingService.error("Failed to resync $packageName", tag = TAG, error = e)
            null
        }
    }

    suspend fun getOrFetchAppByPackage(packageName: String): DeviceApp? = withContext(Dispatchers.IO) {
        val current = (_appsState.value as? AppsState.Data)?.apps.orEmpty()
        current.firstOrNull { it.packageName == packageName }?.let { return@withContext it }

        val details = appRepository.getAppsDetails(listOf(packageName))
        details.firstOrNull()
    }

    fun getAppByPackage(packageName: String): DeviceApp? =
        (_appsState.value as? AppsState.Data)?.apps?.firstOrNull { it.packageName == packageName }

    fun checkUsagePermission(): Boolean = usageManager.hasPermission()

    fun requestUsagePermission() = usageManager.requestPermission()

    suspend fun getAppUsageHistory(packageName: String, installTime: Long? = null): List<AppUsagePoint> =
        withContext(Dispatchers.IO) {
            usageManager.getAppUsageHistory(packageName, installTime)
        }

    suspend fun getAvailableDataRange(): UsageDataRange = withContext(Dispatchers.IO) {
        usageManager.getAvailableDataRange()
    }

    suspend fun getDailyUsageSnapshots(startDate: Long, endDate: Long): List<DailyUsageSnapshot> =
        withContext(Dispatchers.IO) {
            usageManager.getDailyUsageSnapshots(startDate, endDate)
        }
}
