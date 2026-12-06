package com.escapebranch.unfilter.feature.home.data

import androidx.annotation.VisibleForTesting
import com.escapebranch.unfilter.core.logging.LoggingService
import com.escapebranch.unfilter.core.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SmartScanHintManager @Inject constructor(
    private val prefs: UserPreferencesRepository,
) {
    private val _shouldShowHint = MutableStateFlow(false)
    val shouldShowHint: StateFlow<Boolean> = _shouldShowHint.asStateFlow()

    private var sessionIncrementedThisProcess = false

    suspend fun evaluateOnSessionStart(hasApps: Boolean) {
        try {
            if (!sessionIncrementedThisProcess) {
                sessionIncrementedThisProcess = true
                val oldCount = prefs.get(UserPreferencesRepository.Keys.APP_OPEN_COUNT) ?: 0
                val newCount = oldCount + 1
                prefs.set(UserPreferencesRepository.Keys.APP_OPEN_COUNT, newCount)
                LoggingService.info("App open count incremented to #$newCount", tag = "SmartScanHint")
            }

            val currentOpenCount = prefs.get(UserPreferencesRepository.Keys.APP_OPEN_COUNT) ?: 1
            val dismissedSession = prefs.get(UserPreferencesRepository.Keys.SMART_SCAN_DISMISSED_SESSION) ?: 0

            _shouldShowHint.value = shouldShowForSession(
                openCount = currentOpenCount,
                dismissedSession = dismissedSession,
                hasApps = hasApps,
            )
        } catch (e: Exception) {
            LoggingService.error("Error evaluating smart scan hint state", tag = "SmartScanHint", error = e)
            _shouldShowHint.value = false
        }
    }

    fun updateAppsAvailability(hasApps: Boolean) {
        if (!hasApps) {
            _shouldShowHint.value = false
        }
    }

    suspend fun dismiss() {
        _shouldShowHint.value = false
        try {
            val currentOpenCount = prefs.get(UserPreferencesRepository.Keys.APP_OPEN_COUNT) ?: 1
            prefs.set(UserPreferencesRepository.Keys.SMART_SCAN_DISMISSED_SESSION, currentOpenCount)
            LoggingService.info(
                "Smart scan hint dismissed for session #$currentOpenCount",
                tag = "SmartScanHint",
            )
        } catch (e: Exception) {
            LoggingService.error("Failed to save smart scan hint dismissal", tag = "SmartScanHint", error = e)
        }
    }

    @VisibleForTesting
    fun resetSessionFlagForTesting() {
        sessionIncrementedThisProcess = false
    }

    companion object {
        val TARGET_SESSIONS = setOf(2, 4, 8)

        fun shouldShowForSession(
            openCount: Int,
            dismissedSession: Int,
            hasApps: Boolean,
        ): Boolean {
            if (!TARGET_SESSIONS.contains(openCount)) return false
            if (dismissedSession >= openCount) return false
            return hasApps
        }
    }
}
