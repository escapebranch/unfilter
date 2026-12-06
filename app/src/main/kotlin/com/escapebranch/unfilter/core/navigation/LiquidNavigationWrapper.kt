package com.escapebranch.unfilter.core.navigation

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import com.escapebranch.unfilter.core.theme.AppMotion
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import com.escapebranch.unfilter.core.ui.captureViewBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sqrt

/**
 * Tracks the last pointer-down coordinate in root coordinates so liquid navigation
 * transitions originate from the user's exact tap location, matching Flutter's TapTracker.
 */
object TapTracker {
    var lastTapPosition: Offset = Offset.Zero
}

fun Modifier.trackGlobalTaps(): Modifier = composed {
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val downChange = event.changes.firstOrNull { it.changedToDownIgnoreConsumed() }
                if (downChange != null) {
                    TapTracker.lastTapPosition = downChange.position
                }
            }
        }
    }
}

fun interface LiquidNavigator {
    fun push(overrideColor: Color?, onNavigate: () -> Unit)
}

fun LiquidNavigator.push(onNavigate: () -> Unit) = push(null, onNavigate)

val LocalLiquidNavigator = staticCompositionLocalOf<LiquidNavigator> {
    LiquidNavigator { _, onNavigate -> onNavigate() }
}

/**
 * Captures the current screen frame and expands a liquid circular bubble from
 * [TapTracker.lastTapPosition] over 450ms (EaseInOutCubic) before swapping routes,
 * holding 60ms, and fading out over 300ms (EaseOut) — 1:1 with Flutter's PremiumNavigation.
 */
@Composable
fun LiquidNavigationWrapper(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val isDark = LocalIsDarkTheme.current
    val scaffoldBg = MaterialTheme.colorScheme.background

    val liquidAnim = remember { Animatable(0f) }
    val fadeAnim = remember { Animatable(1f) }

    var snapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    var bubbleOrigin by remember { mutableStateOf(Offset.Zero) }
    var bubbleColor by remember { mutableStateOf(Color.Black) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var isAnimating by remember { mutableStateOf(false) }

    BackHandler(enabled = isAnimating) {}

    val navigator = remember(view, scope, isDark, scaffoldBg) {
        LiquidNavigator { overrideColor, onNavigate ->
            if (isAnimating) return@LiquidNavigator
            scope.launch {
                isAnimating = true
                var navigated = false
                try {
                    val captured = captureViewBitmap(view)
                    if (captured == null) {
                        navigated = true
                        onNavigate()
                        return@launch
                    }
                    val size = containerSize
                    val rawTap = TapTracker.lastTapPosition
                    val origin = if (rawTap != Offset.Zero) {
                        rawTap
                    } else {
                        Offset(size.width / 2f, size.height / 2f)
                    }

                    bubbleColor = overrideColor ?: if (isDark) Color.Black else scaffoldBg
                    bubbleOrigin = origin
                    snapshot = captured
                    liquidAnim.snapTo(0f)
                    fadeAnim.snapTo(1f)
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)

                    liquidAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 450, easing = AppMotion.EaseInOutCubic),
                    )

                    navigated = true
                    onNavigate()
                    delay(60L)

                    fadeAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 300, easing = AppMotion.EaseOut),
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    if (!navigated) {
                        onNavigate()
                    }
                } finally {
                    isAnimating = false
                    snapshot = null
                }
            }
        }
    }

    CompositionLocalProvider(LocalLiquidNavigator provides navigator) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .trackGlobalTaps()
                .onSizeChanged { containerSize = it },
        ) {
            content()

            val currentSnapshot = snapshot
            if (isAnimating && currentSnapshot != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                        .graphicsLayer { alpha = fadeAnim.value }
                        .background(bubbleColor),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawImage(
                            image = currentSnapshot,
                            dstSize = containerSize,
                        )
                        val progress = liquidAnim.value
                        if (progress > 0f) {
                            val maxRadius = sqrt(size.width * size.width + size.height * size.height) * 1.1f
                            drawCircle(
                                color = bubbleColor,
                                radius = maxRadius * progress,
                                center = bubbleOrigin,
                            )
                        }
                    }
                }
            }
        }
    }
}
