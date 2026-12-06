package com.escapebranch.unfilter.engine

import androidx.compose.runtime.Immutable

@Immutable
data class StorageBreakdown(
    val apkSize: Long = 0L,
    val codeSize: Long = 0L,
    val appDataInternal: Long = 0L,
    val cacheInternal: Long = 0L,
    val cacheExternal: Long = 0L,
    val obbSize: Long = 0L,
    val externalDataSize: Long = 0L,
    val mediaSize: Long = 0L,
    val databasesSize: Long = 0L,
    val logsSize: Long = 0L,
    val residualSize: Long = 0L,
    val mediaBreakdown: MediaBreakdown = MediaBreakdown(),
    val databaseBreakdown: Map<String, Long> = emptyMap(),
    val totalExact: Long = 0L,
    val totalEstimated: Long = 0L,
    val totalCombined: Long = 0L,
    val scanTimestamp: Long = System.currentTimeMillis(),
    val confidenceLevel: Float = 0.0f,
    val limitations: List<String> = emptyList(),
    val packageName: String = "",
) {
    val totalCache: Long get() = cacheInternal + cacheExternal
    val totalAppData: Long get() = appDataInternal + externalDataSize

    companion object {
        fun minimal(packageName: String, basicSize: Long): StorageBreakdown = StorageBreakdown(
            packageName = packageName,
            apkSize = basicSize,
            totalExact = basicSize,
            totalCombined = basicSize,
            confidenceLevel = 0.3f,
            limitations = listOf("Unable to perform detailed analysis"),
        )
    }
}

@Immutable
data class MediaBreakdown(
    val images: Long = 0L,
    val videos: Long = 0L,
    val audio: Long = 0L,
    val documents: Long = 0L,
) {
    val total: Long get() = images + videos + audio + documents
}

data class CachedBreakdown(
    val breakdown: StorageBreakdown,
    val cachedAt: Long = System.currentTimeMillis(),
) {
    companion object {
        const val CACHE_VALIDITY_MS = 5 * 60 * 1000L
    }

    fun isValid(): Boolean = (System.currentTimeMillis() - cachedAt) < CACHE_VALIDITY_MS
}
