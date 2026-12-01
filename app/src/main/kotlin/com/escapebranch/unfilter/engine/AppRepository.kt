package com.escapebranch.unfilter.engine

import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.storage.StorageManager
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.ZipFile
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val stackDetector: StackDetector,
    private val usageManager: UsageManager,
    private val deepAnalyzer: DeepAnalyzer,
) {
    private val packageManager: PackageManager = context.packageManager
    private val threadCount = Runtime.getRuntime().availableProcessors().coerceIn(3, 6)
    private val scanExecutor = Executors.newFixedThreadPool(threadCount)

    companion object {
        private const val TAG = "AppRepository"
        private const val FUTURE_TIMEOUT_SECONDS = 45L
        private const val MIN_FREE_MEMORY_MB = 30L
    }

    class ScanFailureException(val errorReport: String) : Exception(errorReport)

    private fun getAdaptiveBatchSize(): Int {
        val runtime = Runtime.getRuntime()
        val freeMemoryMB = runtime.freeMemory() / 1024 / 1024
        val usedPercent = ((runtime.totalMemory() - runtime.freeMemory()) * 100) / runtime.maxMemory()

        return when {
            freeMemoryMB < 80 || usedPercent > 85 -> 5
            freeMemoryMB < 200 || usedPercent > 70 -> 8
            freeMemoryMB < 400 -> 12
            else -> 15
        }
    }

    private fun generateErrorReport(
        filteredTotal: Int,
        failedCount: Int,
        timeoutCount: Int,
        exceptionCount: Int,
        initialFreeMemory: Long,
    ): String {
        val runtime = Runtime.getRuntime()
        val currentFreeMemory = runtime.freeMemory() / 1024 / 1024
        val totalMemory = runtime.totalMemory() / 1024 / 1024
        val maxMemory = runtime.maxMemory() / 1024 / 1024

        return buildString {
            append("=======================================\n")
            append("SCAN FAILURE ERROR REPORT\n")
            append("=======================================\n\n")
            append("DEVICE INFO:\n")
            append("  - Manufacturer: ${Build.MANUFACTURER}\n")
            append("  - Model: ${Build.MODEL}\n")
            append("  - Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n")
            append("  - Build: ${Build.DISPLAY}\n")
            append("  - CPU Cores: ${Runtime.getRuntime().availableProcessors()}\n\n")
            append("MEMORY STATUS:\n")
            append("  - Initial Free: ${initialFreeMemory}MB\n")
            append("  - Current Free: ${currentFreeMemory}MB\n")
            append("  - Total: ${totalMemory}MB\n")
            append("  - Max: ${maxMemory}MB\n")
            append("  - Used: ${totalMemory - currentFreeMemory}MB\n\n")
            append("SCAN STATISTICS:\n")
            append("  - Total Packages: $filteredTotal\n")
            append("  - Successful: 0\n")
            append("  - Failed (null): $failedCount\n")
            append("  - Timeouts: $timeoutCount\n")
            append("  - Exceptions: $exceptionCount\n")
            append("  - Success Rate: 0%\n\n")
            append("SCAN CONFIG:\n")
            append("  - Thread Pool: $threadCount threads\n")
            append("  - Timeout: ${FUTURE_TIMEOUT_SECONDS}s\n")
            append("  - Min Free Memory: ${MIN_FREE_MEMORY_MB}MB\n\n")
            append("FAILURE ANALYSIS:\n")
            when {
                currentFreeMemory < 50 -> {
                    append("  CRITICAL: Very low memory (${currentFreeMemory}MB)\n")
                    append("  -> Device is under extreme memory pressure\n")
                }
                timeoutCount > filteredTotal / 2 -> {
                    append("  CRITICAL: High timeout rate ($timeoutCount/$filteredTotal)\n")
                    append("  -> Tasks taking >${FUTURE_TIMEOUT_SECONDS}s to complete\n")
                }
                exceptionCount > filteredTotal / 2 -> {
                    append("  CRITICAL: High exception rate ($exceptionCount/$filteredTotal)\n")
                }
                else -> append("  All tasks failed - unknown cause\n")
            }
            append("\nError Code: SCAN_COMPLETE_FAILURE")
        }
    }

    fun getInstalledApps(
        includeDetails: Boolean,
        onProgress: (current: Int, total: Int, currentApp: String) -> Unit = { _, _, _ -> },
        checkScanCancelled: () -> Boolean = { false },
    ): List<DeviceApp> {
        var detailsFlags = 0
        if (includeDetails) {
            detailsFlags = PackageManager.GET_META_DATA or
                PackageManager.GET_PERMISSIONS or
                PackageManager.GET_SERVICES or
                PackageManager.GET_RECEIVERS or
                PackageManager.GET_PROVIDERS or
                (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    PackageManager.GET_SIGNING_CERTIFICATES
                } else {
                    @Suppress("DEPRECATION")
                    PackageManager.GET_SIGNATURES
                })
        }

        val packages = packageManager.getInstalledPackages(0)
        val launchIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val launchablePackages = packageManager.queryIntentActivities(launchIntent, 0)
            .map { it.activityInfo.packageName }
            .toSet()

        val total = packages.size
        val usageMap = if (includeDetails) usageManager.getUsageMap() else emptyMap()

        if (includeDetails) {
            return processBatchedWithDetails(
                packages = packages,
                launchablePackages = launchablePackages,
                usageMap = usageMap,
                detailsFlags = detailsFlags,
                onProgress = onProgress,
                checkScanCancelled = checkScanCancelled,
            )
        } else {
            val appList = mutableListOf<DeviceApp>()
            for ((index, pkg) in packages.withIndex()) {
                if (checkScanCancelled()) break
                if (index % 10 == 0) {
                    onProgress(index + 1, total, pkg.packageName)
                }
                val appInfo = pkg.applicationInfo ?: continue
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                val shouldInclude = launchablePackages.contains(pkg.packageName) || (!isSystem || isUpdatedSystem)

                if (shouldInclude) {
                    try {
                        appList.add(convertPackageToDeviceApp(pkg, includeDetails = false, usageMap = usageMap))
                    } catch (e: Exception) {
                        Log.w(TAG, "[AppRepository] WARN: Failed to process package ${pkg.packageName}: ${e.message}")
                    }
                }
            }
            return appList
        }
    }

    private fun processBatchedWithDetails(
        packages: List<PackageInfo>,
        launchablePackages: Set<String>,
        usageMap: Map<String, android.app.usage.UsageStats>,
        detailsFlags: Int,
        onProgress: (current: Int, total: Int, currentApp: String) -> Unit,
        checkScanCancelled: () -> Boolean,
    ): List<DeviceApp> {
        val results = mutableListOf<DeviceApp>()
        val counter = AtomicInteger(0)
        var failedCount = 0
        var timeoutCount = 0
        var exceptionCount = 0

        val filteredPackages = packages.filter { pkg ->
            val appInfo = pkg.applicationInfo ?: return@filter false
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            launchablePackages.contains(pkg.packageName) || (!isSystem || isUpdatedSystem)
        }

        val filteredTotal = filteredPackages.size
        val runtime = Runtime.getRuntime()
        val initialFreeMemory = runtime.freeMemory() / 1024 / 1024
        var currentBatchSize = getAdaptiveBatchSize()

        var batchStart = 0
        var batchNumber = 0
        while (batchStart < filteredPackages.size) {
            if (checkScanCancelled()) break
            batchNumber++
            if (batchNumber % 3 == 0) {
                currentBatchSize = getAdaptiveBatchSize()
            }

            val freeMemory = runtime.freeMemory() / 1024 / 1024
            if (freeMemory < MIN_FREE_MEMORY_MB) {
                System.gc()
                try {
                    Thread.sleep(50)
                } catch (_: InterruptedException) {
                    break
                }
            }

            val batchEnd = minOf(batchStart + currentBatchSize, filteredPackages.size)
            val batch = filteredPackages.subList(batchStart, batchEnd)
            val futures = mutableListOf<Pair<String, Future<DeviceApp?>>>()

            for (pkg in batch) {
                if (checkScanCancelled()) break
                val packageName = pkg.packageName
                val future = scanExecutor.submit(Callable {
                    if (checkScanCancelled() || Thread.currentThread().isInterrupted) return@Callable null
                    try {
                        val detailedPkg = packageManager.getPackageInfo(packageName, detailsFlags)
                        convertPackageToDeviceApp(detailedPkg, includeDetails = true, usageMap = usageMap)
                    } catch (_: OutOfMemoryError) {
                        System.gc()
                        null
                    } catch (e: Exception) {
                        Log.w(TAG, "[AppRepository] WARN: Error processing $packageName: ${e.message}")
                        null
                    }
                })
                futures.add(packageName to future)
            }

            for ((packageName, future) in futures) {
                val index = counter.incrementAndGet()
                try {
                    val result = future.get(FUTURE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    if (index % 5 == 0 || index == filteredTotal) {
                        onProgress(index, filteredTotal, packageName)
                    }
                    if (result != null) results.add(result) else failedCount++
                } catch (_: TimeoutException) {
                    timeoutCount++
                    future.cancel(true)
                } catch (_: OutOfMemoryError) {
                    exceptionCount++
                    System.gc()
                } catch (_: Exception) {
                    exceptionCount++
                }
            }

            if (batchNumber % 5 == 0) {
                System.gc()
            }
            batchStart = batchEnd
        }

        if (results.isEmpty() && filteredTotal > 0) {
            throw ScanFailureException(
                generateErrorReport(
                    filteredTotal = filteredTotal,
                    failedCount = failedCount,
                    timeoutCount = timeoutCount,
                    exceptionCount = exceptionCount,
                    initialFreeMemory = initialFreeMemory,
                ),
            )
        }

        return results
    }

    fun getAppsDetails(packageNames: List<String>): List<DeviceApp> {
        val usageMap = usageManager.getUsageMap()
        val flags = PackageManager.GET_META_DATA or
            PackageManager.GET_PERMISSIONS or
            PackageManager.GET_SERVICES or
            PackageManager.GET_RECEIVERS or
            PackageManager.GET_PROVIDERS or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            })

        val futures = packageNames.map { name ->
            name to scanExecutor.submit(Callable {
                try {
                    val pkg = packageManager.getPackageInfo(name, flags)
                    if (pkg.applicationInfo != null) {
                        convertPackageToDeviceApp(pkg, includeDetails = true, usageMap = usageMap)
                    } else {
                        null
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "[AppRepository] WARN: Failed to get details for $name: ${e.message}")
                    null
                }
            })
        }

        val results = mutableListOf<DeviceApp>()
        for ((name, future) in futures) {
            try {
                future.get(FUTURE_TIMEOUT_SECONDS, TimeUnit.SECONDS)?.let(results::add)
            } catch (_: TimeoutException) {
                future.cancel(true)
                Log.e(TAG, "[AppRepository] ERROR: Timeout getting details for $name")
            } catch (e: Exception) {
                Log.e(TAG, "[AppRepository] ERROR: Error getting details for $name: ${e.message}")
            }
        }
        return results
    }

    private fun convertPackageToDeviceApp(
        pkg: PackageInfo,
        includeDetails: Boolean,
        usageMap: Map<String, android.app.usage.UsageStats>?,
    ): DeviceApp {
        if (Thread.currentThread().isInterrupted) {
            throw InterruptedException("Thread interrupted for ${pkg.packageName}")
        }
        val appInfo = pkg.applicationInfo
            ?: throw IllegalStateException("ApplicationInfo is null for ${pkg.packageName}")

        var stack = "Unknown"
        var libs = emptyList<String>()
        var usage: android.app.usage.UsageStats? = null
        var deepData = DeepAnalysisResult()
        var permissions = emptyList<String>()
        var services = emptyList<String>()
        var receivers = emptyList<String>()
        var providers = emptyList<String>()

        if (includeDetails) {
            val sourceDir = appInfo.sourceDir
            var zipFile: ZipFile? = null
            try {
                if (sourceDir != null && File(sourceDir).exists()) {
                    zipFile = ZipFile(File(sourceDir))
                }
            } catch (_: OutOfMemoryError) {
                zipFile = null
            } catch (_: Exception) {
            }

            try {
                if (Thread.currentThread().isInterrupted) return createMinimalDeviceApp(pkg, appInfo)

                val pair = stackDetector.detectStackAndLibs(appInfo, zipFile)
                stack = pair.first
                libs = pair.second
                usage = usageMap?.get(pkg.packageName)

                if (Thread.currentThread().isInterrupted) return createMinimalDeviceApp(pkg, appInfo)

                deepData = try {
                    deepAnalyzer.analyze(pkg, packageManager, zipFile)
                } catch (_: OutOfMemoryError) {
                    DeepAnalysisResult()
                }

                permissions = pkg.requestedPermissions?.toList() ?: emptyList()
                services = pkg.services?.map { it.name } ?: emptyList()
                receivers = pkg.receivers?.map { it.name } ?: emptyList()
                providers = pkg.providers?.map { it.name } ?: emptyList()
            } catch (_: OutOfMemoryError) {
                return createMinimalDeviceApp(pkg, appInfo)
            } catch (_: InterruptedException) {
                return createMinimalDeviceApp(pkg, appInfo)
            } catch (e: Exception) {
                Log.e(TAG, "[AppRepository] ERROR: Detail processing failed for ${pkg.packageName}: ${e.message}")
            } finally {
                try {
                    zipFile?.close()
                } catch (_: Exception) {
                }
            }
        }

        var appSize = 0L
        var dataSize = 0L
        var cacheSize = 0L
        var externalCacheSize = 0L

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val storageStatsManager =
                    context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
                val stats = storageStatsManager.queryStatsForPackage(
                    StorageManager.UUID_DEFAULT,
                    pkg.packageName,
                    Process.myUserHandle(),
                )
                appSize = stats.appBytes
                dataSize = stats.dataBytes
                cacheSize = stats.cacheBytes
                externalCacheSize = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    stats.externalCacheBytes
                } else {
                    0L
                }
            } catch (_: Exception) {
                if (appInfo.sourceDir != null) appSize = File(appInfo.sourceDir).length()
            }
        } else {
            if (appInfo.sourceDir != null) appSize = File(appInfo.sourceDir).length()
        }

        val totalSize = appSize + dataSize + cacheSize
        val appName = try {
            if (includeDetails) {
                packageManager.getApplicationLabel(appInfo).toString()
            } else {
                pkg.packageName
            }
        } catch (_: Exception) {
            pkg.packageName
        }

        val category = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_GAME -> AppCategory.GAME
                ApplicationInfo.CATEGORY_AUDIO -> AppCategory.AUDIO
                ApplicationInfo.CATEGORY_VIDEO -> AppCategory.VIDEO
                ApplicationInfo.CATEGORY_IMAGE -> AppCategory.IMAGE
                ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.SOCIAL
                ApplicationInfo.CATEGORY_NEWS -> AppCategory.NEWS
                ApplicationInfo.CATEGORY_MAPS -> AppCategory.MAPS
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.PRODUCTIVITY
                -1 -> AppCategory.UNKNOWN
                else -> AppCategory.TOOLS
            }
        } else {
            AppCategory.UNKNOWN
        }

        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkg.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            pkg.versionCode.toLong()
        }

        return DeviceApp(
            appName = appName,
            packageName = pkg.packageName,
            version = pkg.versionName ?: "Unknown",
            stack = stack,
            nativeLibraries = libs,
            permissions = permissions,
            services = services,
            receivers = receivers,
            providers = providers,
            firstInstallTime = pkg.firstInstallTime,
            lastUpdateTime = pkg.lastUpdateTime,
            minSdkVersion = appInfo.minSdkVersion,
            targetSdkVersion = appInfo.targetSdkVersion,
            uid = appInfo.uid,
            versionCode = versionCode,
            totalTimeInForeground = usage?.totalTimeInForeground ?: 0L,
            lastTimeUsed = usage?.lastTimeUsed ?: 0L,
            category = category,
            size = totalSize,
            appSize = appSize,
            dataSize = dataSize,
            cacheSize = cacheSize,
            externalCacheSize = externalCacheSize,
            apkPath = appInfo.sourceDir ?: "",
            dataDir = appInfo.dataDir ?: "",
            installerStore = deepData.installerStore,
            signingSha1 = deepData.signingSha1,
            signingSha256 = deepData.signingSha256,
            kotlinVersion = deepData.kotlinVersion,
            activitiesCount = deepData.activitiesCount,
            servicesCount = deepData.servicesCount,
            receiversCount = deepData.receiversCount,
            providersCount = deepData.providersCount,
            splitApks = deepData.splitApks,
            techVersions = deepData.techVersions,
        )
    }

    private fun createMinimalDeviceApp(pkg: PackageInfo, appInfo: ApplicationInfo): DeviceApp {
        val appName = try {
            packageManager.getApplicationLabel(appInfo).toString()
        } catch (_: Exception) {
            pkg.packageName
        }

        val appSize = try {
            if (appInfo.sourceDir != null) File(appInfo.sourceDir).length() else 0L
        } catch (_: Exception) {
            0L
        }

        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkg.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            pkg.versionCode.toLong()
        }

        return DeviceApp(
            appName = appName,
            packageName = pkg.packageName,
            version = pkg.versionName ?: "Unknown",
            stack = "Unknown",
            firstInstallTime = pkg.firstInstallTime,
            lastUpdateTime = pkg.lastUpdateTime,
            minSdkVersion = appInfo.minSdkVersion,
            targetSdkVersion = appInfo.targetSdkVersion,
            uid = appInfo.uid,
            versionCode = versionCode,
            size = appSize,
            appSize = appSize,
            apkPath = appInfo.sourceDir ?: "",
            dataDir = appInfo.dataDir ?: "",
        )
    }

    fun shutdown() {
        try {
            scanExecutor.shutdownNow()
        } catch (_: Exception) {
        }
    }
}
