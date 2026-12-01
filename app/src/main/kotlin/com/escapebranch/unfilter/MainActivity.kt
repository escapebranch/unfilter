package com.escapebranch.unfilter

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.escapebranch.unfilter.core.navigation.AppRoute
import com.escapebranch.unfilter.core.navigation.LiquidNavigationWrapper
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

    private val immediateUpdateLauncher =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        var startRoute by mutableStateOf<AppRoute?>(null)
        splashScreen.setKeepOnScreenCondition { startRoute == null }

        setContent {
            val themeMode by prefsRepository.themeModeFlow.collectAsStateWithLifecycle(
                initialValue = AppThemeMode.SYSTEM,
            )
            val localeCode by prefsRepository.localeCodeFlow.collectAsStateWithLifecycle(
                initialValue = null,
            )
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

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.argb(0x80, 0x1B, 0x1B, 0x1B),
                        )
                    },
                )
                onDispose {}
            }

            UnfilterTheme(themeMode = themeMode, localeCode = localeCode) {
                ThemeTransitionWrapper {
                    LiquidNavigationWrapper {
                        val destination = startRoute
                        if (destination != null) {
                            UnfilterNavHost(startDestination = destination)
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateManager.handleOnResume(immediateUpdateLauncher)
    }

    override fun onDestroy() {
        super.onDestroy()
        updateManager.unregisterListener()
    }
}
