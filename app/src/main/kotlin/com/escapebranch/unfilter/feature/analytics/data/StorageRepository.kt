package com.escapebranch.unfilter.feature.analytics.data

import com.escapebranch.unfilter.core.logging.LoggingService
import com.escapebranch.unfilter.engine.StorageAnalyzer
import com.escapebranch.unfilter.engine.StorageBreakdown
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StorageRepository @Inject constructor(
    private val storageAnalyzer: StorageAnalyzer,
) {
    companion object {
        private const val TAG = "StorageRepo"
    }

    suspend fun getStorageBreakdown(
        packageName: String,
        detailed: Boolean = false,
    ): Result<StorageBreakdown> {
        return try {
            val breakdown = storageAnalyzer.analyze(packageName, detailed = detailed)
            Result.success(breakdown)
        } catch (e: Exception) {
            LoggingService.error("Failed to analyze storage for $packageName", tag = TAG, error = e)
            Result.failure(e)
        }
    }

    fun clearCache() {
        storageAnalyzer.clearCache()
    }
}
