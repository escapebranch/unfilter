package com.escapebranch.unfilter.core.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.escapebranch.unfilter.core.ui.UnfilterTopBar
import com.escapebranch.unfilter.feature.analytics.presentation.storage.StorageInsightsScreen
import com.escapebranch.unfilter.feature.analytics.presentation.usage.AnalyticsScreen
import com.escapebranch.unfilter.feature.apps.presentation.details.AppDetailsScreen
import com.escapebranch.unfilter.feature.home.presentation.HomeScreen
import com.escapebranch.unfilter.feature.language.LanguageScreen
import com.escapebranch.unfilter.feature.onboarding.OnboardingScreen
import com.escapebranch.unfilter.feature.scan.ScanScreen
import com.escapebranch.unfilter.feature.search.presentation.SearchScreen
import com.escapebranch.unfilter.feature.taskmanager.presentation.TaskManagerScreen

@Composable
fun UnfilterNavHost(
    startDestination: AppRoute,
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { MotionTokens.enterTransition(this) },
        exitTransition = { MotionTokens.exitTransition(this) },
        popEnterTransition = { MotionTokens.popEnterTransition(this) },
        popExitTransition = { MotionTokens.popExitTransition(this) },
    ) {
        composable<AppRoute.Onboarding> {
            OnboardingScreen(
                onFinished = {
                    navController.navigate(AppRoute.Scan(fromOnboarding = true)) {
                        popUpTo<AppRoute.Onboarding> { inclusive = true }
                    }
                },
            )
        }

        composable<AppRoute.Scan> { backStackEntry ->
            val route = backStackEntry.toRoute<AppRoute.Scan>()
            ScanScreen(
                fromOnboarding = route.fromOnboarding,
                onCompletedToHome = {
                    navController.navigate(AppRoute.Home) {
                        popUpTo<AppRoute.Scan> { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable<AppRoute.Home> {
            HomeScreen(
                onNavigateToScan = { navController.navigate(AppRoute.Scan(fromOnboarding = false)) },
                onNavigateToSearch = { navController.navigate(AppRoute.Search) },
                onNavigateToAppDetails = { app ->
                    navController.navigate(AppRoute.AppDetails(app.packageName, app.appName))
                },
                onNavigateToLanguage = { navController.navigate(AppRoute.Language) },
                onNavigateToAnalytics = { navController.navigate(AppRoute.Analytics) },
                onNavigateToStorage = { navController.navigate(AppRoute.StorageInsights) },
                onNavigateToTaskManager = { navController.navigate(AppRoute.TaskManager) },
                onNavigateToDeeplinkTester = { navController.navigate(AppRoute.DeeplinkTester) },
                onNavigateToSensorDiagnostics = { navController.navigate(AppRoute.SensorDiagnostics) },
                onNavigateToPrivacy = { navController.navigate(AppRoute.Privacy) },
                onNavigateToAbout = { navController.navigate(AppRoute.About) },
                onNavigateToSponsors = { navController.navigate(AppRoute.Sponsors) },
                onNavigateToContributors = { navController.navigate(AppRoute.Contributors) },
                onNavigateToLogs = { navController.navigate(AppRoute.Logs) },
            )
        }

        composable<AppRoute.Search> {
            SearchScreen(
                onBack = { navController.popBackStack() },
                onAppClick = { app ->
                    navController.navigate(AppRoute.AppDetails(app.packageName, app.appName))
                },
            )
        }

        composable<AppRoute.Language> {
            LanguageScreen(
                onBack = { navController.popBackStack() },
            )
        }

        // Milestones 4-6 will replace these routes with full 1:1 screens
        composable<AppRoute.AppDetails> {
            AppDetailsScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable<AppRoute.Analytics> {
            AnalyticsScreen(
                onBack = { navController.popBackStack() },
                onNavigateToScan = { navController.navigate(AppRoute.Scan) },
                onAppClick = { pkg, name -> navController.navigate(AppRoute.AppDetails(pkg, name)) },
            )
        }
        composable<AppRoute.StorageInsights> {
            StorageInsightsScreen(
                onBack = { navController.popBackStack() },
                onAppClick = { pkg, name -> navController.navigate(AppRoute.AppDetails(pkg, name)) },
            )
        }
        composable<AppRoute.TaskManager> {
            TaskManagerScreen(
                onBack = { navController.popBackStack() },
                onNavigateToScan = { navController.navigate(AppRoute.Scan) },
                onAppClick = { pkg, name -> navController.navigate(AppRoute.AppDetails(pkg, name)) },
            )
        }
        composable<AppRoute.SensorDiagnostics> {
            PlaceholderFeatureScreen("Sensor Diagnostics", onBack = { navController.popBackStack() })
        }
        composable<AppRoute.SensorDetail> { backStackEntry ->
            val route = backStackEntry.toRoute<AppRoute.SensorDetail>()
            PlaceholderFeatureScreen(route.sensorName, onBack = { navController.popBackStack() })
        }
        composable<AppRoute.DeeplinkTester> {
            PlaceholderFeatureScreen("Deep Link Tester", onBack = { navController.popBackStack() })
        }
        composable<AppRoute.Privacy> {
            PlaceholderFeatureScreen("Privacy Policy", onBack = { navController.popBackStack() })
        }
        composable<AppRoute.About> {
            PlaceholderFeatureScreen("About", onBack = { navController.popBackStack() })
        }
        composable<AppRoute.HowItWorks> {
            PlaceholderFeatureScreen("How it works", onBack = { navController.popBackStack() })
        }
        composable<AppRoute.Contributors> {
            PlaceholderFeatureScreen("Contributors", onBack = { navController.popBackStack() })
        }
        composable<AppRoute.Sponsors> {
            PlaceholderFeatureScreen("Sponsors", onBack = { navController.popBackStack() })
        }
        composable<AppRoute.Logs> {
            PlaceholderFeatureScreen("App Logs", onBack = { navController.popBackStack() })
        }
    }
}

@Composable
private fun PlaceholderFeatureScreen(
    title: String,
    onBack: () -> Unit,
) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .safeDrawingPadding(),
        ) {
            UnfilterTopBar(title = title, onBack = onBack)
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
