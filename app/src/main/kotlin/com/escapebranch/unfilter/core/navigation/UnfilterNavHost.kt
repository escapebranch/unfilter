package com.escapebranch.unfilter.core.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.escapebranch.unfilter.feature.analytics.presentation.storage.StorageInsightsScreen
import com.escapebranch.unfilter.feature.analytics.presentation.usage.AnalyticsScreen
import com.escapebranch.unfilter.feature.apps.presentation.details.AppDetailsScreen
import com.escapebranch.unfilter.feature.home.presentation.HomeScreen
import com.escapebranch.unfilter.feature.info.AboutScreen
import com.escapebranch.unfilter.feature.info.ContributorsScreen
import com.escapebranch.unfilter.feature.info.DeeplinkTesterScreen
import com.escapebranch.unfilter.feature.info.HowItWorksScreen
import com.escapebranch.unfilter.feature.info.PrivacyScreen
import com.escapebranch.unfilter.feature.info.SponsorsScreen
import com.escapebranch.unfilter.feature.info.ViewLogsScreen
import com.escapebranch.unfilter.feature.language.LanguageScreen
import com.escapebranch.unfilter.feature.onboarding.OnboardingScreen
import com.escapebranch.unfilter.feature.scan.ScanScreen
import com.escapebranch.unfilter.feature.search.presentation.SearchScreen
import com.escapebranch.unfilter.feature.sensors.SensorDetailScreen
import com.escapebranch.unfilter.feature.sensors.SensorDiagnosticsScreen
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
                onNavigateToScan = { navController.navigate(AppRoute.Scan()) },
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
                onNavigateToScan = { navController.navigate(AppRoute.Scan()) },
                onAppClick = { pkg, name -> navController.navigate(AppRoute.AppDetails(pkg, name)) },
            )
        }
        composable<AppRoute.SensorDiagnostics> {
            SensorDiagnosticsScreen(
                onBack = { navController.popBackStack() },
                onSensorClick = { sensor ->
                    navController.navigate(
                        AppRoute.SensorDetail(
                            sensorType = sensor.type,
                            sensorName = sensor.name,
                        ),
                    )
                },
            )
        }
        composable<AppRoute.SensorDetail> {
            SensorDetailScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable<AppRoute.DeeplinkTester> {
            DeeplinkTesterScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable<AppRoute.Privacy> {
            PrivacyScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable<AppRoute.About> {
            AboutScreen(
                onBack = { navController.popBackStack() },
                onNavigateToHowItWorks = { navController.navigate(AppRoute.HowItWorks) },
            )
        }
        composable<AppRoute.HowItWorks> {
            HowItWorksScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable<AppRoute.Contributors> {
            ContributorsScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable<AppRoute.Sponsors> {
            SponsorsScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable<AppRoute.Logs> {
            ViewLogsScreen(
                onBack = { navController.popBackStack() },
            )
        }
    }
}
