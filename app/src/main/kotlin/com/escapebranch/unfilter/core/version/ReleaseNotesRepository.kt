package com.escapebranch.unfilter.core.version

import android.content.Context
import android.os.Build
import androidx.compose.runtime.Immutable
import com.escapebranch.unfilter.BuildConfig
import com.escapebranch.unfilter.core.logging.LoggingService
import com.escapebranch.unfilter.core.preferences.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class VersionConfigDto(
    @SerialName("latest_native_version") val latestNativeVersion: String = "",
    @SerialName("min_supported_native_version") val minSupportedNativeVersion: String = "1.0.0+1",
    @SerialName("release_page_url") val releasePageUrl: String = "",
    @SerialName("apk_direct_download_url") val apkDirectDownloadUrl: String = "",
    @SerialName("apk_per_abi_urls") val apkPerAbiUrls: Map<String, String> = emptyMap(),
    @SerialName("use_per_abi") val usePerAbi: Boolean = false,
    @SerialName("release_notes") val releaseNotes: String = "",
    @SerialName("force_update") val forceUpdate: Boolean = false,
    val features: List<String> = emptyList(),
    val fixes: List<String> = emptyList(),
)

@Immutable
data class ReleaseNotesData(
    val latestVersion: String,
    val minSupportedVersion: String,
    val releasePageUrl: String,
    val apkDirectDownloadUrl: String,
    val apkPerAbiUrls: Map<String, String>,
    val usePerAbi: Boolean,
    val releaseNotes: String,
    val features: List<String>,
    val fixes: List<String>,
    val forceUpdate: Boolean,
    val isUpdateAvailable: Boolean,
    val isForceUpdateRequired: Boolean,
) {
    fun bestDownloadUrl(): String {
        if (usePerAbi && apkPerAbiUrls.isNotEmpty()) {
            val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull()
            if (primaryAbi != null && apkPerAbiUrls.containsKey(primaryAbi)) {
                return apkPerAbiUrls.getValue(primaryAbi)
            }
        }
        return apkDirectDownloadUrl.ifBlank { releasePageUrl }
    }
}

@Singleton
class ReleaseNotesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefs: UserPreferencesRepository,
    private val okHttpClient: OkHttpClient,
    private val json: Json,
) {
    companion object {
        private const val VERSION_CONFIG_URL =
            "https://raw.githubusercontent.com/r4khul/unfilter/main/version_config.json"
        private const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L
    }

    fun getCurrentVersion(): String = "${BuildConfig.VERSION_NAME}+${BuildConfig.VERSION_CODE}"

    suspend fun loadReleaseNotes(forceRefresh: Boolean = false): ReleaseNotesData? {
        val currentVersion = getCurrentVersion()
        if (!forceRefresh) {
            val cachedJson = prefs.get(UserPreferencesRepository.Keys.RELEASE_NOTES_CACHE)
            val cachedTs = prefs.get(UserPreferencesRepository.Keys.RELEASE_NOTES_CACHE_TS) ?: 0L
            val now = System.currentTimeMillis()
            if (!cachedJson.isNullOrBlank() && (now - cachedTs) < CACHE_TTL_MS) {
                parseDto(cachedJson, currentVersion)?.let { return it }
            }
        }
        return fetchRemote(currentVersion)
    }

    private suspend fun fetchRemote(currentVersion: String): ReleaseNotesData? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(VERSION_CONFIG_URL).build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    LoggingService.error(
                        "Remote version config fetch failed with HTTP ${response.code}",
                        tag = "ReleaseNotes",
                    )
                    return@withContext loadFallbackCache(currentVersion)
                }
                val raw = response.body?.string().orEmpty()
                if (raw.isBlank()) return@withContext loadFallbackCache(currentVersion)

                prefs.edit {
                    it[UserPreferencesRepository.Keys.RELEASE_NOTES_CACHE] = raw
                    it[UserPreferencesRepository.Keys.RELEASE_NOTES_CACHE_TS] = System.currentTimeMillis()
                }
                parseDto(raw, currentVersion)
            }
        } catch (e: Exception) {
            LoggingService.error("Remote version config fetch failed", tag = "ReleaseNotes", error = e)
            loadFallbackCache(currentVersion)
        }
    }

    private suspend fun loadFallbackCache(currentVersion: String): ReleaseNotesData? {
        val cached = prefs.get(UserPreferencesRepository.Keys.RELEASE_NOTES_CACHE) ?: return null
        return parseDto(cached, currentVersion)
    }

    private fun parseDto(raw: String, currentVersion: String): ReleaseNotesData? {
        return try {
            val dto = json.decodeFromString<VersionConfigDto>(raw)
            val latestSemver = dto.latestNativeVersion.substringBefore("+")
            val minSemver = dto.minSupportedNativeVersion.substringBefore("+")
            val currentSemver = currentVersion.substringBefore("+")

            val updateAvailable = compareSemver(latestSemver, currentSemver) > 0
            val belowMin = compareSemver(minSemver, currentSemver) > 0

            ReleaseNotesData(
                latestVersion = dto.latestNativeVersion,
                minSupportedVersion = dto.minSupportedNativeVersion,
                releasePageUrl = dto.releasePageUrl,
                apkDirectDownloadUrl = dto.apkDirectDownloadUrl,
                apkPerAbiUrls = dto.apkPerAbiUrls,
                usePerAbi = dto.usePerAbi,
                releaseNotes = dto.releaseNotes,
                features = dto.features,
                fixes = dto.fixes,
                forceUpdate = dto.forceUpdate,
                isUpdateAvailable = updateAvailable,
                isForceUpdateRequired = dto.forceUpdate && (belowMin || updateAvailable),
            )
        } catch (e: Exception) {
            LoggingService.debug("Failed to parse version_config.json: ${e.message}", tag = "ReleaseNotes")
            null
        }
    }

    private fun compareSemver(a: String, b: String): Int {
        val partsA = a.split(".").map { it.toIntOrNull() ?: 0 }
        val partsB = b.split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}
