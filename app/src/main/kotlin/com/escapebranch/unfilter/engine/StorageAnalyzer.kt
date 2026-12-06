package com.escapebranch.unfilter.engine

import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.storage.StorageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StorageAnalyzer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val directoryScanner: DirectoryScanner,
    private val mediaAttributor: MediaAttributor,
) {
    private val packageManager: PackageManager = context.packageManager

    private val cache = object : LinkedHashMap<String, CachedBreakdown>(100, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedBreakdown>?): Boolean =
            size > 100
    }

    companion object {
        private const val PER_APP_TIMEOUT_MS = 10_000L
    }

    suspend fun analyze(packageName: String, detailed: Boolean = false): StorageBreakdown {
        val cacheKey = "$packageName:$detailed"
        synchronized(cache) {
            val cached = cache[cacheKey]
            if (cached != null && cached.isValid()) {
                return cached.breakdown
            }
        }

        return withContext(Dispatchers.IO) {
            withTimeout(PER_APP_TIMEOUT_MS) {
                val breakdown = if (detailed) analyzeDetailed(packageName) else analyzeBasic(packageName)
                synchronized(cache) {
                    cache[cacheKey] = CachedBreakdown(breakdown)
                }
                breakdown
            }
        }
    }

    private fun analyzeBasic(packageName: String): StorageBreakdown {
        val limitations = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val storageStatsManager =
                    context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
                val stats = storageStatsManager.queryStatsForPackage(
                    StorageManager.UUID_DEFAULT,
                    packageName,
                    Process.myUserHandle(),
                )
                val apkSize = stats.appBytes
                val dataSize = stats.dataBytes - stats.cacheBytes
                val cacheSize = stats.cacheBytes
                val externalCacheSize = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    stats.externalCacheBytes
                } else {
                    0L
                }
                val internalCacheSize = cacheSize - externalCacheSize
                val totalExact = apkSize + dataSize + cacheSize

                return StorageBreakdown(
                    packageName = packageName,
                    apkSize = apkSize,
                    appDataInternal = dataSize,
                    cacheInternal = internalCacheSize,
                    cacheExternal = externalCacheSize,
                    totalExact = totalExact,
                    totalCombined = totalExact,
                    confidenceLevel = 0.7f,
                    limitations = listOf("Basic scan - enable detailed scan for breakdown"),
                )
            } catch (_: SecurityException) {
                limitations.add("Usage Stats permission required")
            } catch (e: Exception) {
                limitations.add("StorageStatsManager unavailable: ${e.message}")
            }
        }

        return getFallbackBreakdown(packageName, limitations)
    }

    private fun analyzeDetailed(packageName: String): StorageBreakdown {
        val limitations = mutableListOf<String>()
        var apkSize = 0L
        var appDataInternal = 0L
        var cacheInternal = 0L
        var cacheExternal = 0L

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val storageStatsManager =
                    context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
                val stats = storageStatsManager.queryStatsForPackage(
                    StorageManager.UUID_DEFAULT,
                    packageName,
                    Process.myUserHandle(),
                )
                apkSize = stats.appBytes
                val totalCache = stats.cacheBytes
                cacheExternal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    stats.externalCacheBytes
                } else {
                    0L
                }
                cacheInternal = totalCache - cacheExternal
                appDataInternal = stats.dataBytes - totalCache
            } catch (_: SecurityException) {
                limitations.add("Usage Stats permission required for exact measurements")
            } catch (e: Exception) {
                limitations.add("StorageStatsManager failed: ${e.message}")
            }
        }

        if (apkSize == 0L) {
            try {
                val appInfo = packageManager.getApplicationInfoCompat(packageName, 0)
                if (appInfo.sourceDir != null) {
                    apkSize = File(appInfo.sourceDir).length()
                }
            } catch (_: Exception) {
                limitations.add("Cannot access APK")
            }
        }

        var obbSize = 0L
        try {
            val obbDir = File(Environment.getExternalStorageDirectory(), "Android/obb/$packageName")
            if (obbDir.exists() && obbDir.canRead()) {
                obbSize = directoryScanner.quickSizeCalculation(obbDir)
            }
        } catch (_: Exception) {
            limitations.add("OBB scan failed")
        }

        var externalDataSize = 0L
        var databasesSize = 0L
        var logsSize = 0L
        var residualSize = 0L
        var databaseBreakdown = emptyMap<String, Long>()
        var mediaFromFiles = 0L
        var imagesFromFiles = 0L
        var videosFromFiles = 0L
        var audioFromFiles = 0L
        var documentsFromFiles = 0L

        try {
            val externalDataDir = File(Environment.getExternalStorageDirectory(), "Android/data/$packageName")
            if (externalDataDir.exists() && externalDataDir.canRead()) {
                val scanResult = directoryScanner.scanDirectory(externalDataDir)
                externalDataSize = scanResult.totalSize
                databasesSize = scanResult.databasesSize
                logsSize = scanResult.logsSize
                mediaFromFiles = scanResult.mediaSize
                imagesFromFiles = scanResult.imagesSize
                videosFromFiles = scanResult.videosSize
                audioFromFiles = scanResult.audioSize
                documentsFromFiles = scanResult.documentsSize
                residualSize = scanResult.residualSize
                databaseBreakdown = scanResult.databaseBreakdown

                if (scanResult.limitReached) {
                    limitations.add("File scan limit reached - results incomplete")
                }
            }
        } catch (_: Exception) {
            limitations.add("External data scan failed")
        }

        var mediaImages = 0L
        var mediaVideos = 0L
        var mediaAudio = 0L
        var mediaDocuments = 0L
        var totalMediaFromStore = 0L

        if (mediaAttributor.isMediaAttributionSupported()) {
            try {
                val mediaAttribution = mediaAttributor.attributeMedia(packageName)
                if (mediaAttribution.accessible) {
                    mediaImages = mediaAttribution.images
                    mediaVideos = mediaAttribution.videos
                    mediaAudio = mediaAttribution.audio
                    mediaDocuments = mediaAttribution.documents
                    totalMediaFromStore = mediaAttribution.totalMedia
                } else if (mediaAttribution.limitation != null) {
                    limitations.add(mediaAttribution.limitation)
                }
            } catch (_: Exception) {
                limitations.add("Media attribution failed")
            }
        } else {
            limitations.add("Media attribution requires Android 10+")
        }

        val finalMediaImages = maxOf(mediaImages, imagesFromFiles)
        val finalMediaVideos = maxOf(mediaVideos, videosFromFiles)
        val finalMediaAudio = maxOf(mediaAudio, audioFromFiles)
        val finalMediaDocuments = maxOf(mediaDocuments, documentsFromFiles)
        val totalMedia = finalMediaImages + finalMediaVideos + finalMediaAudio + finalMediaDocuments

        val totalExact = apkSize + appDataInternal + cacheInternal + cacheExternal
        val totalEstimated = obbSize + externalDataSize + totalMedia
        val totalCombined = totalExact + totalEstimated

        val confidenceLevel = calculateConfidence(
            hasStorageStats = apkSize > 0 && appDataInternal >= 0,
            hasObb = obbSize > 0,
            hasExternalData = externalDataSize > 0,
            hasMediaAttribution = totalMediaFromStore > 0,
            limitationsCount = limitations.size,
        )

        return StorageBreakdown(
            packageName = packageName,
            apkSize = apkSize,
            appDataInternal = appDataInternal,
            cacheInternal = cacheInternal,
            cacheExternal = cacheExternal,
            obbSize = obbSize,
            externalDataSize = (externalDataSize - databasesSize - logsSize - mediaFromFiles).coerceAtLeast(0L),
            mediaSize = totalMedia,
            databasesSize = databasesSize,
            logsSize = logsSize,
            residualSize = residualSize,
            mediaBreakdown = MediaBreakdown(
                images = finalMediaImages,
                videos = finalMediaVideos,
                audio = finalMediaAudio,
                documents = finalMediaDocuments,
            ),
            databaseBreakdown = databaseBreakdown,
            totalExact = totalExact,
            totalEstimated = totalEstimated,
            totalCombined = totalCombined,
            confidenceLevel = confidenceLevel,
            limitations = limitations,
        )
    }

    private fun getFallbackBreakdown(packageName: String, limitations: List<String>): StorageBreakdown {
        var apkSize = 0L
        try {
            val appInfo = packageManager.getApplicationInfoCompat(packageName, 0)
            if (appInfo.sourceDir != null) apkSize = File(appInfo.sourceDir).length()
        } catch (_: Exception) {
        }
        return StorageBreakdown.minimal(packageName, apkSize).copy(
            limitations = limitations + "Fallback mode - limited data available",
        )
    }

    private fun calculateConfidence(
        hasStorageStats: Boolean,
        hasObb: Boolean,
        hasExternalData: Boolean,
        hasMediaAttribution: Boolean,
        limitationsCount: Int,
    ): Float {
        var confidence = 0.0f
        if (hasStorageStats) confidence += 0.6f
        if (hasObb) confidence += 0.1f
        if (hasExternalData) confidence += 0.15f
        if (hasMediaAttribution) confidence += 0.15f
        confidence -= (limitationsCount * 0.05f)
        return confidence.coerceIn(0.0f, 1.0f)
    }

    fun clearCache() {
        synchronized(cache) { cache.clear() }
    }
}
