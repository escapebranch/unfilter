package com.escapebranch.unfilter

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import com.escapebranch.unfilter.core.navigation.AppRoute
import com.escapebranch.unfilter.core.navigation.UnfilterNavHost
import com.escapebranch.unfilter.core.preferences.UserPreferencesRepository
import com.escapebranch.unfilter.core.theme.AppThemeMode
import com.escapebranch.unfilter.core.theme.ThemeTransitionWrapper
import com.escapebranch.unfilter.core.theme.UnfilterTheme
import com.escapebranch.unfilter.core.version.ReviewService
import com.escapebranch.unfilter.core.version.ReviewTriggerScenario
import com.escapebranch.unfilter.engine.UpdateManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var prefsRepository: UserPreferencesRepository

    @Inject
    lateinit var updateManager: UpdateManager

    @Inject
    lateinit var reviewService: ReviewService

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        var startRoute by mutableStateOf<AppRoute?>(null)
        splashScreen.setKeepOnScreenCondition { startRoute == null }

        setContent {
            val themeMode by prefsRepository.themeModeFlow.collectAsState(initial = AppThemeMode.SYSTEM)
            val localeCode by prefsRepository.localeCodeFlow.collectAsState(initial = null)
            val systemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            LaunchedEffect(Unit) {
                val onboarded = prefsRepository.onboardingCompletedFlow.first()
                startRoute = if (onboarded) AppRoute.Home else AppRoute.Onboarding
                if (onboarded) {
                    reviewService.requestReviewTrigger(ReviewTriggerScenario.APP_ENTRY, this@MainActivity)
                }
            }

            LaunchedEffect(isDark) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
                @Suppress("DEPRECATION")
                window.navigationBarColor = if (isDark) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            }

            UnfilterTheme(themeMode = themeMode, localeCode = localeCode) {
                ThemeTransitionWrapper {
                    val destination = startRoute
                    if (destination != null) {
                        UnfilterNavHost(startDestination = destination)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateManager.handleOnResume(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        updateManager.unregisterListener()
    }
}
