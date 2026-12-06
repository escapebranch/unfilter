package com.escapebranch.unfilter.core.version

import android.app.Activity
import com.escapebranch.unfilter.core.logging.LoggingService
import com.escapebranch.unfilter.core.preferences.UserPreferencesRepository
import com.escapebranch.unfilter.engine.UpdateManager
import javax.inject.Inject
import javax.inject.Singleton

enum class ReviewTriggerScenario {
    APP_ENTRY,
    SHARE_USAGE_STATISTICS,
    SHARE_APP_DETAILS,
    SMART_REVALIDATE,
}

@Singleton
class ReviewService @Inject constructor(
    private val prefs: UserPreferencesRepository,
    private val updateManager: UpdateManager,
) {
    private var hasCheckedEntryThisSession = false

    suspend fun requestReviewTrigger(scenario: ReviewTriggerScenario, activity: Activity?) {
        if (activity == null) return
        if (prefs.get(UserPreferencesRepository.Keys.REVIEW_TRIGGER_DISABLED) == true) return

        val promptCount = prefs.get(UserPreferencesRepository.Keys.AUTOMATED_REVIEW_PROMPT_COUNT) ?: 0
        if (promptCount >= 3) {
            prefs.set(UserPreferencesRepository.Keys.REVIEW_TRIGGER_DISABLED, true)
            return
        }

        val shouldTrigger = when (scenario) {
            ReviewTriggerScenario.APP_ENTRY -> {
                if (hasCheckedEntryThisSession) return
                hasCheckedEntryThisSession = true
                val entryCount = prefs.get(UserPreferencesRepository.Keys.APP_ENTRY_COUNT) ?: 0
                val newCount = entryCount + 1
                prefs.set(UserPreferencesRepository.Keys.APP_ENTRY_COUNT, newCount)
                newCount == 2 || newCount == 10
            }
            ReviewTriggerScenario.SHARE_USAGE_STATISTICS,
            ReviewTriggerScenario.SHARE_APP_DETAILS,
            ReviewTriggerScenario.SMART_REVALIDATE -> true
        }

        if (shouldTrigger) {
            LoggingService.info("Triggering automated review for: ${scenario.name}", tag = "ReviewService")
            prefs.set(UserPreferencesRepository.Keys.AUTOMATED_REVIEW_PROMPT_COUNT, promptCount + 1)
            updateManager.requestReviewFlow(activity)
        }
    }
}
