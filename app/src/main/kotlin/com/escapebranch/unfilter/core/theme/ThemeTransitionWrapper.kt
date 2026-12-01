package com.escapebranch.unfilter.core.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.launch
import kotlin.math.sqrt

typealias ThemeSwitchHandler = (center: Offset, onSwitch: () -> Unit) -> Unit

val LocalThemeSwitchHandler = staticCompositionLocalOf<ThemeSwitchHandler> {
    { _, onSwitch -> onSwitch() }
}

/**
 * Captures the current frame and animates an expanding circular clip reveal when switching themes,
 * matching ThemeTransitionWrapper in the Flutter implementation.
 */
@Composable
fun ThemeTransitionWrapper(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val graphicsLayer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    val animatable = remember { Animatable(0f) }

    var snapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    var revealCenter by remember { mutableStateOf<Offset?>(null) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var isAnimating by remember { mutableStateOf(false) }

    val triggerSwitch: ThemeSwitchHandler = remember(graphicsLayer, scope) {
        { center, onSwitch ->
            if (!isAnimating) {
                scope.launch {
                    isAnimating = true
                    try {
                        val captured = graphicsLayer.toImageBitmap()
                        snapshot = captured
                        revealCenter = center
                        animatable.snapTo(0f)
                        onSwitch()
                        animatable.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 550),
                        )
                    } catch (_: Throwable) {
                        onSwitch()
                    } finally {
                        isAnimating = false
                        val prev = snapshot
                        snapshot = null
                        revealCenter = null
                        prev?.asAndroidBitmap()?.recycle()
                    }
                }
            }
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalThemeSwitchHandler provides triggerSwitch) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onSizeChanged { containerSize = it },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        graphicsLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(graphicsLayer)
                    },
            ) {
                content()
            }

            val currentSnapshot = snapshot
            val currentCenter = revealCenter
            if (currentSnapshot != null && currentCenter != null && isAnimating) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val maxW = size.width
                    val maxH = size.height
                    val dX = if (currentCenter.x > maxW / 2f) currentCenter.x else maxW - currentCenter.x
                    val dY = if (currentCenter.y > maxH / 2f) currentCenter.y else maxH - currentCenter.y
                    val maxRadius = sqrt(dX * dX + dY * dY + 50f)

                    val t = animatable.value
                    val eased = 1f - (1f - t) * (1f - t) * (1f - t)
                    val radius = maxRadius * eased

                    val holePath = Path().apply {
                        addOval(
                            Rect(
                                left = currentCenter.x - radius,
                                top = currentCenter.y - radius,
                                right = currentCenter.x + radius,
                                bottom = currentCenter.y + radius,
                            ),
                        )
                    }

                    clipPath(holePath, clipOp = ClipOp.Difference) {
                        drawImage(
                            image = currentSnapshot,
                            dstSize = containerSize,
                        )
                    }
                }
            }
        }
    }
}
