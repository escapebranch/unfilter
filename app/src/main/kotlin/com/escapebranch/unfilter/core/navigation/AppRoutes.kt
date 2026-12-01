package com.escapebranch.unfilter.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import kotlinx.serialization.Serializable

sealed interface AppRoute {
    @Serializable
    data object Onboarding : AppRoute

    @Serializable
    data object Home : AppRoute

    @Serializable
    data object Search : AppRoute

    @Serializable
    data class Scan(val fromOnboarding: Boolean = false) : AppRoute

    @Serializable
    data class AppDetails(
        val packageName: String,
        val appName: String? = null,
    ) : AppRoute

    @Serializable
    data object Analytics : AppRoute

    @Serializable
    data object StorageInsights : AppRoute

    @Serializable
    data object TaskManager : AppRoute

    @Serializable
    data object SensorDiagnostics : AppRoute

    @Serializable
    data class SensorDetail(
        val sensorType: Int,
        val sensorName: String,
    ) : AppRoute

    @Serializable
    data object DeeplinkTester : AppRoute

    @Serializable
    data object Privacy : AppRoute

    @Serializable
    data object About : AppRoute

    @Serializable
    data object HowItWorks : AppRoute

    @Serializable
    data object Contributors : AppRoute

    @Serializable
    data object Sponsors : AppRoute

    @Serializable
    data object Language : AppRoute

    @Serializable
    data object Logs : AppRoute
}

object MotionTokens {
    const val PAGE_TRANSITION_MS = 350
    const val PAGE_TRANSITION_REVERSE_MS = 300
    val AppleEaseOut = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

    fun enterTransition(scope: AnimatedContentTransitionScope<*>): EnterTransition =
        scope.slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Start,
            animationSpec = tween(PAGE_TRANSITION_MS, easing = AppleEaseOut),
        ) + fadeIn(animationSpec = tween(PAGE_TRANSITION_MS)) +
            scaleIn(
                initialScale = 0.985f,
                animationSpec = tween(PAGE_TRANSITION_MS, easing = AppleEaseOut),
            )

    fun exitTransition(scope: AnimatedContentTransitionScope<*>): ExitTransition =
        scope.slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Start,
            animationSpec = tween(PAGE_TRANSITION_MS, easing = AppleEaseOut),
            targetOffset = { -(it * 0.25f).toInt() },
        ) + fadeOut(animationSpec = tween(PAGE_TRANSITION_MS)) +
            scaleOut(
                targetScale = 0.94f,
                animationSpec = tween(PAGE_TRANSITION_MS, easing = AppleEaseOut),
            )

    fun popEnterTransition(scope: AnimatedContentTransitionScope<*>): EnterTransition =
        scope.slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.End,
            animationSpec = tween(PAGE_TRANSITION_REVERSE_MS, easing = AppleEaseOut),
            initialOffset = { -(it * 0.25f).toInt() },
        ) + fadeIn(animationSpec = tween(PAGE_TRANSITION_REVERSE_MS)) +
            scaleIn(
                initialScale = 0.94f,
                animationSpec = tween(PAGE_TRANSITION_REVERSE_MS, easing = AppleEaseOut),
            )

    fun popExitTransition(scope: AnimatedContentTransitionScope<*>): ExitTransition =
        scope.slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.End,
            animationSpec = tween(PAGE_TRANSITION_REVERSE_MS, easing = AppleEaseOut),
        ) + fadeOut(animationSpec = tween(PAGE_TRANSITION_REVERSE_MS))
}
