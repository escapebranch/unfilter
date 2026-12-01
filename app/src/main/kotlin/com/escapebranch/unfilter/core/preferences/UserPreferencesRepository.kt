package com.escapebranch.unfilter.core.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.escapebranch.unfilter.core.theme.AppThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "unfilter_preferences",
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val dataStore = context.userPrefsDataStore

    object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LOCALE_CODE = stringPreferencesKey("app_locale_code")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val APP_OPEN_COUNT = intPreferencesKey("smart_scan_app_open_count")
        val SMART_SCAN_DISMISSED_SESSION = intPreferencesKey("smart_scan_hint_dismissed_session")
        val AUTOMATED_REVIEW_PROMPT_COUNT = intPreferencesKey("automated_review_prompt_count")
        val APP_ENTRY_COUNT = intPreferencesKey("app_entry_count")
        val REVIEW_TRIGGER_DISABLED = booleanPreferencesKey("review_trigger_disabled")
        val RELEASE_NOTES_CACHE = stringPreferencesKey("release_notes_cache_v1")
        val RELEASE_NOTES_CACHE_TS = longPreferencesKey("release_notes_cache_ts_v1")
        val GITHUB_STARS_CACHE = intPreferencesKey("github_stars_cache_v1")
        val CONTRIBUTORS_CACHE = stringPreferencesKey("contributors_cache_v1")
        val USAGE_SNAPSHOTS = stringPreferencesKey("usage_stats_snapshots")
        val USAGE_LAST_SYNC = stringPreferencesKey("usage_stats_last_sync")
        val USAGE_TRACKING_START = stringPreferencesKey("usage_stats_tracking_start")
        val FLUTTER_MIGRATED = booleanPreferencesKey("flutter_prefs_migrated_v1")
    }

    val themeModeFlow: Flow<AppThemeMode> = dataStore.data.map { prefs ->
        AppThemeMode.fromPref(prefs[Keys.THEME_MODE])
    }

    val localeCodeFlow: Flow<String?> = dataStore.data.map { prefs ->
        prefs[Keys.LOCALE_CODE]?.takeIf { it.isNotBlank() }
    }

    val onboardingCompletedFlow: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_COMPLETED] ?: false
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.prefValue }
    }

    suspend fun setLocaleCode(code: String?) {
        dataStore.edit { prefs ->
            if (code.isNullOrBlank()) {
                prefs.remove(Keys.LOCALE_CODE)
            } else {
                prefs[Keys.LOCALE_CODE] = code
            }
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun <T> get(key: Preferences.Key<T>): T? = dataStore.data.first()[key]

    suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        dataStore.edit { it[key] = value }
    }

    suspend fun <T> remove(key: Preferences.Key<T>) {
        dataStore.edit { it.remove(key) }
    }

    suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        dataStore.edit(block)
    }

    /**
     * Migrates preferences stored by the previous Flutter version (`FlutterSharedPreferences`)
     * so existing users keep their theme, language, onboarding state, and usage history.
     */
    suspend fun migrateFromFlutterIfNeeded() {
        val alreadyMigrated = dataStore.data.first()[Keys.FLUTTER_MIGRATED] == true
        if (alreadyMigrated) return

        val legacy: SharedPreferences =
            context.getSharedPreferences("FlutterSharedPreferences", Context.MODE_PRIVATE)
        val all = legacy.all
        if (all.isEmpty()) {
            dataStore.edit { it[Keys.FLUTTER_MIGRATED] = true }
            return
        }

        fun getLegacyString(name: String): String? = all["flutter.$name"] as? String
        fun getLegacyBool(name: String): Boolean? = all["flutter.$name"] as? Boolean
        fun getLegacyLong(name: String): Long? = (all["flutter.$name"] as? Number)?.toLong()

        dataStore.edit { prefs ->
            getLegacyString("theme_mode")?.let { prefs[Keys.THEME_MODE] = it }
            getLegacyString("app_locale_code")?.let { prefs[Keys.LOCALE_CODE] = it }
            getLegacyBool("onboarding_completed")?.let { prefs[Keys.ONBOARDING_COMPLETED] = it }
            getLegacyLong("smart_scan_app_open_count")?.let { prefs[Keys.APP_OPEN_COUNT] = it.toInt() }
            getLegacyLong("smart_scan_hint_dismissed_session")?.let {
                prefs[Keys.SMART_SCAN_DISMISSED_SESSION] = it.toInt()
            }
            getLegacyLong("automated_review_prompt_count")?.let {
                prefs[Keys.AUTOMATED_REVIEW_PROMPT_COUNT] = it.toInt()
            }
            getLegacyLong("app_entry_count")?.let { prefs[Keys.APP_ENTRY_COUNT] = it.toInt() }
            getLegacyBool("review_trigger_disabled")?.let { prefs[Keys.REVIEW_TRIGGER_DISABLED] = it }
            getLegacyString("release_notes_cache_v1")?.let { prefs[Keys.RELEASE_NOTES_CACHE] = it }
            getLegacyLong("release_notes_cache_ts_v1")?.let { prefs[Keys.RELEASE_NOTES_CACHE_TS] = it }
            getLegacyLong("github_stars_cache_v1")?.let { prefs[Keys.GITHUB_STARS_CACHE] = it.toInt() }
            getLegacyString("contributors_cache_v1")?.let { prefs[Keys.CONTRIBUTORS_CACHE] = it }
            getLegacyString("usage_stats_snapshots")?.let { prefs[Keys.USAGE_SNAPSHOTS] = it }
            getLegacyString("usage_stats_last_sync")?.let { prefs[Keys.USAGE_LAST_SYNC] = it }
            getLegacyString("usage_stats_tracking_start")?.let { prefs[Keys.USAGE_TRACKING_START] = it }
            prefs[Keys.FLUTTER_MIGRATED] = true
        }
    }
}
