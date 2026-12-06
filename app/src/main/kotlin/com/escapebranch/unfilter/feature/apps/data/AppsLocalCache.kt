package com.escapebranch.unfilter.feature.apps.data

import android.content.Context
import com.escapebranch.unfilter.core.logging.LoggingService
import com.escapebranch.unfilter.engine.DeviceApp
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppsLocalCache @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json,
) {
    private val cacheFile: File
        get() = File(context.filesDir, "apps_cache_v2.json")

    suspend fun getCachedApps(): List<DeviceApp> = withContext(Dispatchers.IO) {
        try {
            val file = cacheFile
            if (!file.exists()) return@withContext emptyList()
            val content = file.readText(Charsets.UTF_8)
            if (content.isBlank()) return@withContext emptyList()
            json.decodeFromString<List<DeviceApp>>(content)
        } catch (e: Exception) {
            LoggingService.error("Error reading apps cache", tag = "AppsLocalCache", error = e)
            emptyList()
        }
    }

    suspend fun saveApps(apps: List<DeviceApp>) = withContext(Dispatchers.IO) {
        try {
            val tmp = File(context.filesDir, "apps_cache_v2.json.tmp")
            val encoded = json.encodeToString(apps)
            tmp.writeText(encoded, Charsets.UTF_8)
            if (!tmp.renameTo(cacheFile)) {
                cacheFile.writeText(encoded, Charsets.UTF_8)
                tmp.delete()
            }
        } catch (e: Exception) {
            LoggingService.error("Error writing apps cache", tag = "AppsLocalCache", error = e)
        }
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        try {
            if (cacheFile.exists()) {
                cacheFile.delete()
                LoggingService.info("Cache cleared", tag = "AppsLocalCache")
            }
        } catch (e: Exception) {
            LoggingService.error("Error clearing cache", tag = "AppsLocalCache", error = e)
        }
    }
}
