package com.escapebranch.unfilter.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Easing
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
    const val PARALLAX_OFFSET = 0.30f
    const val BACKGROUND_SCALE = 0.94f
    const val FOREGROUND_START_SCALE = 0.985f

    /** Matches Flutter `_AppleEaseOut`: `1 - (1 - t)^3`. */
    val AppleEaseOut = Easing { t ->
        val inv = 1f - t
        1f - inv * inv * inv
    }

    fun enterTransition(scope: AnimatedContentTransitionScope<*>): EnterTransition =
        scope.slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Start,
            animationSpec = tween(PAGE_TRANSITION_MS, easing = AppleEaseOut),
        ) + fadeIn(animationSpec = tween(PAGE_TRANSITION_MS, easing = AppleEaseOut)) +
            scaleIn(
                initialScale = FOREGROUND_START_SCALE,
                animationSpec = tween(PAGE_TRANSITION_MS, easing = AppleEaseOut),
            )

    fun exitTransition(scope: AnimatedContentTransitionScope<*>): ExitTransition =
        scope.slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Start,
            animationSpec = tween(PAGE_TRANSITION_MS, easing = AppleEaseOut),
            targetOffset = { -(it * PARALLAX_OFFSET).toInt() },
        ) + fadeOut(animationSpec = tween(PAGE_TRANSITION_MS, easing = AppleEaseOut)) +
            scaleOut(
                targetScale = BACKGROUND_SCALE,
                animationSpec = tween(PAGE_TRANSITION_MS, easing = AppleEaseOut),
            )

    fun popEnterTransition(scope: AnimatedContentTransitionScope<*>): EnterTransition =
        scope.slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.End,
            animationSpec = tween(PAGE_TRANSITION_REVERSE_MS, easing = AppleEaseOut),
            initialOffset = { -(it * PARALLAX_OFFSET).toInt() },
        ) + fadeIn(animationSpec = tween(PAGE_TRANSITION_REVERSE_MS, easing = AppleEaseOut)) +
            scaleIn(
                initialScale = BACKGROUND_SCALE,
                animationSpec = tween(PAGE_TRANSITION_REVERSE_MS, easing = AppleEaseOut),
            )

    fun popExitTransition(scope: AnimatedContentTransitionScope<*>): ExitTransition =
        scope.slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.End,
            animationSpec = tween(PAGE_TRANSITION_REVERSE_MS, easing = AppleEaseOut),
        ) + fadeOut(animationSpec = tween(PAGE_TRANSITION_REVERSE_MS, easing = AppleEaseOut)) +
            scaleOut(
                targetScale = FOREGROUND_START_SCALE,
                animationSpec = tween(PAGE_TRANSITION_REVERSE_MS, easing = AppleEaseOut),
            )
}
