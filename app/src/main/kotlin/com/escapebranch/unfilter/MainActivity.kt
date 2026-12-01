package com.escapebranch.unfilter

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.escapebranch.unfilter.core.preferences.UserPreferencesRepository
import com.escapebranch.unfilter.core.theme.AppThemeMode
import com.escapebranch.unfilter.core.theme.ThemeTransitionWrapper
import com.escapebranch.unfilter.core.theme.UnfilterTheme
import com.escapebranch.unfilter.engine.UpdateManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var prefsRepository: UserPreferencesRepository

    @Inject
    lateinit var updateManager: UpdateManager

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val themeMode by prefsRepository.themeModeFlow.collectAsState(initial = AppThemeMode.SYSTEM)
            val localeCode by prefsRepository.localeCodeFlow.collectAsState(initial = null)

            UnfilterTheme(themeMode = themeMode, localeCode = localeCode) {
                ThemeTransitionWrapper {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "UnFilter",
                                style = MaterialTheme.typography.headlineLarge,
                            )
                        }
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
