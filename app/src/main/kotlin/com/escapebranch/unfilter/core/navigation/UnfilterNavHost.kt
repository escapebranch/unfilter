package com.escapebranch.unfilter.core.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.NavDestination.Companion.hasRoute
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
    val liquidNavigator = LocalLiquidNavigator.current

    fun pushLiquid(route: AppRoute) {
        liquidNavigator.push { navController.navigate(route) }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { MotionTokens.popEnterTransition(this) },
        popExitTransition = { MotionTokens.popExitTransition(this) },
    ) {
        composable<AppRoute.Onboarding>(
            enterTransition = { fadeIn(tween(350)) },
            exitTransition = { fadeOut(tween(350)) },
        ) {
            OnboardingScreen(
                onFinished = {
                    navController.navigate(AppRoute.Scan(fromOnboarding = true)) {
                        popUpTo<AppRoute.Onboarding> { inclusive = true }
                    }
                },
            )
        }

        composable<AppRoute.Scan>(
            enterTransition = {
                if (initialState.destination.hasRoute<AppRoute.Onboarding>()) {
                    fadeIn(tween(350))
                } else {
                    EnterTransition.None
                }
            },
            exitTransition = {
                if (targetState.destination.hasRoute<AppRoute.Home>()) {
                    fadeOut(tween(400))
                } else {
                    ExitTransition.None
                }
            },
        ) { backStackEntry ->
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

        composable<AppRoute.Home>(
            enterTransition = {
                if (initialState.destination.hasRoute<AppRoute.Scan>()) {
                    fadeIn(tween(400))
                } else {
                    EnterTransition.None
                }
            },
        ) {
            HomeScreen(
                onNavigateToScan = { pushLiquid(AppRoute.Scan(fromOnboarding = false)) },
                onNavigateToSearch = { pushLiquid(AppRoute.Search) },
                onNavigateToAppDetails = { app ->
                    pushLiquid(AppRoute.AppDetails(app.packageName, app.appName))
                },
                onNavigateToLanguage = { pushLiquid(AppRoute.Language) },
                onNavigateToAnalytics = { pushLiquid(AppRoute.Analytics) },
                onNavigateToStorage = { pushLiquid(AppRoute.StorageInsights) },
                onNavigateToTaskManager = { pushLiquid(AppRoute.TaskManager) },
                onNavigateToDeeplinkTester = { pushLiquid(AppRoute.DeeplinkTester) },
                onNavigateToSensorDiagnostics = { pushLiquid(AppRoute.SensorDiagnostics) },
                onNavigateToPrivacy = { pushLiquid(AppRoute.Privacy) },
                onNavigateToAbout = { pushLiquid(AppRoute.About) },
                onNavigateToSponsors = { pushLiquid(AppRoute.Sponsors) },
                onNavigateToContributors = { pushLiquid(AppRoute.Contributors) },
                onNavigateToLogs = { pushLiquid(AppRoute.Logs) },
            )
        }

        composable<AppRoute.Search> {
            SearchScreen(
                onBack = { navController.popBackStack() },
                onAppClick = { app ->
                    pushLiquid(AppRoute.AppDetails(app.packageName, app.appName))
                },
            )
        }

        composable<AppRoute.Language> {
            LanguageScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable<AppRoute.AppDetails> {
            AppDetailsScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable<AppRoute.Analytics> {
            AnalyticsScreen(
                onBack = { navController.popBackStack() },
                onNavigateToScan = { pushLiquid(AppRoute.Scan()) },
                onAppClick = { pkg, name -> pushLiquid(AppRoute.AppDetails(pkg, name)) },
            )
        }
        composable<AppRoute.StorageInsights> {
            StorageInsightsScreen(
                onBack = { navController.popBackStack() },
                onAppClick = { pkg, name -> pushLiquid(AppRoute.AppDetails(pkg, name)) },
            )
        }
        composable<AppRoute.TaskManager> {
            TaskManagerScreen(
                onBack = { navController.popBackStack() },
                onNavigateToScan = { pushLiquid(AppRoute.Scan()) },
                onAppClick = { pkg, name -> pushLiquid(AppRoute.AppDetails(pkg, name)) },
            )
        }
        composable<AppRoute.SensorDiagnostics> {
            SensorDiagnosticsScreen(
                onBack = { navController.popBackStack() },
                onSensorClick = { sensor ->
                    pushLiquid(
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
                onNavigateToHowItWorks = { pushLiquid(AppRoute.HowItWorks) },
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
