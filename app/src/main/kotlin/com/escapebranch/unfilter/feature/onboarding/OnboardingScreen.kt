package com.escapebranch.unfilter.feature.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DoNotDisturbAlt
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.theme.AppMotion
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import com.escapebranch.unfilter.core.ui.PremiumSnackbar
import com.escapebranch.unfilter.core.ui.StackVectorIcon
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val isDark = LocalIsDarkTheme.current
    val isUsageGranted by viewModel.isUsageGranted.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissions()
    }

    val floatingAnimProgress = remember { List(4) { Animatable(0f) } }
    val floatingFadeProgress = remember { List(4) { Animatable(0f) } }
    LaunchedEffect(Unit) {
        val delays = listOf(300L, 390L, 450L, 510L)
        delays.forEachIndexed { index, delayMs ->
            launch {
                delay(delayMs)
                launch {
                    floatingAnimProgress[index].animateTo(
                        1f,
                        tween(durationMillis = 300, easing = AppMotion.EaseOut),
                    )
                }
                launch {
                    floatingFadeProgress[index].animateTo(
                        1f,
                        tween(durationMillis = 240, easing = AppMotion.EaseOut),
                    )
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                PremiumSnackbar(data = data, isError = true)
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (pagerState.currentPage == 0) {
                FloatingTechIcons(
                    slideProgress = floatingAnimProgress.map { it.value },
                    fadeProgress = floatingFadeProgress.map { it.value },
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f),
                ) { page ->
                    when (page) {
                        0 -> OnboardingPageContent(
                            title = stringResource(R.string.app_title),
                            description = "The Real Truth Of Apps.",
                            visual = {
                                val logoPath = if (isDark) {
                                    "file:///android_asset/icons/white-unfilter-nobg.png"
                                } else {
                                    "file:///android_asset/icons/black-unfilter-nobg.png"
                                }
                                AsyncImage(
                                    model = logoPath,
                                    contentDescription = stringResource(R.string.app_title),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(120.dp),
                                )
                            },
                            extraContent = { BrandHighlights() },
                        )

                        1 -> OnboardingPageContent(
                            title = "Deep\nInsights",
                            description = "Granular analysis of storage usage, install dates, and app internals.",
                            visual = {
                                Box(
                                    modifier = Modifier.size(100.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PieChart,
                                        contentDescription = null,
                                        modifier = Modifier.size(64.dp),
                                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                    )
                                }
                            },
                            extraContent = { FeatureHighlightsList() },
                        )

                        else -> OnboardingPageContent(
                            title = "System\nAccess",
                            description = "UnFilter runs entirely on-device. Your data never leaves your phone.",
                            visual = {
                                Box(
                                    modifier = Modifier.size(100.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Shield,
                                        contentDescription = null,
                                        modifier = Modifier.size(64.dp),
                                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                    )
                                }
                            },
                            extraContent = {
                                PermissionCard(
                                    title = "Usage Activity",
                                    description = "Analyze app frequency.",
                                    icon = Icons.Rounded.BarChart,
                                    isGranted = isUsageGranted,
                                    onClick = { viewModel.requestUsagePermission() },
                                )
                            },
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(3) { index ->
                            val dotColor by animateColorAsState(
                                targetValue = if (pagerState.currentPage == index) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                                },
                                animationSpec = tween(durationMillis = 300, easing = AppMotion.EaseOut),
                                label = "dot_color",
                            )
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    Button(
                        onClick = {
                            if (pagerState.currentPage < 2) {
                                scope.launch {
                                    pagerState.animateScrollToPage(
                                        page = pagerState.currentPage + 1,
                                        animationSpec = tween(
                                            durationMillis = 500,
                                            easing = AppMotion.EaseOutCubic,
                                        ),
                                    )
                                }
                            } else {
                                if (!isUsageGranted) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            "Please grant all permissions to continue using UnFilter.",
                                        )
                                    }
                                } else {
                                    viewModel.completeOnboarding(onFinished)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                    ) {
                        Text(
                            text = if (pagerState.currentPage == 2) "Get Started" else "Continue",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.2.sp,
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    val underlineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.actionsManager.openUrl("https://unfilter-web.vercel.app/privacy")
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.privacy_policy_title),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                ),
                                modifier = Modifier.drawBehind {
                                    val y = size.height - 1.dp.toPx()
                                    drawLine(
                                        color = underlineColor,
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = 1.dp.toPx(),
                                    )
                                },
                            )
                        }
                        Text(
                            text = "·",
                            modifier = Modifier.padding(horizontal = 4.dp),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.actionsManager.openUrl("https://unfilter-web.vercel.app/terms")
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.privacy_terms_and_conditions_title),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                ),
                                modifier = Modifier.drawBehind {
                                    val y = size.height - 1.dp.toPx()
                                    drawLine(
                                        color = underlineColor,
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = 1.dp.toPx(),
                                    )
                                },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun OnboardingPageContent(
    title: String,
    description: String,
    visual: @Composable () -> Unit,
    extraContent: (@Composable () -> Unit)? = null,
) {
    val contentFade = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        contentFade.animateTo(1f, tween(durationMillis = 400, easing = AppMotion.EaseOut))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .alpha(contentFade.value)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        visual()
        Spacer(modifier = Modifier.height(48.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.5).sp,
                lineHeight = 1.1.em,
                color = MaterialTheme.colorScheme.onSurface,
            ),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                lineHeight = 1.5.em,
                fontSize = 16.sp,
            ),
            textAlign = TextAlign.Center,
        )
        if (extraContent != null) {
            Spacer(modifier = Modifier.height(48.dp))
            extraContent()
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun FloatingTechIcons(
    slideProgress: List<Float>,
    fadeProgress: List<Float>,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val heightDp = maxHeight
        FloatingIconItem(
            assetPath = "file:///android_asset/vectors/icon_flutter.svg",
            size = 52.dp,
            rotation = -15f,
            slideProgress = slideProgress[0],
            fadeProgress = fadeProgress[0],
            fromLeft = true,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-26).dp, y = heightDp * 0.16f),
        )
        FloatingIconItem(
            assetPath = "file:///android_asset/vectors/icon_android.svg",
            size = 40.dp,
            rotation = 12f,
            slideProgress = slideProgress[1],
            fadeProgress = fadeProgress[1],
            fromLeft = true,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-20).dp, y = heightDp * 0.48f),
        )
        FloatingIconItem(
            assetPath = "file:///android_asset/vectors/icon_kotlin.svg",
            size = 28.dp,
            rotation = 20f,
            slideProgress = slideProgress[2],
            fadeProgress = fadeProgress[2],
            fromLeft = false,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-28).dp, y = heightDp * 0.10f),
        )
        FloatingIconItem(
            assetPath = "file:///android_asset/vectors/icon_reactnative.svg",
            size = 36.dp,
            rotation = -8f,
            slideProgress = slideProgress[3],
            fadeProgress = fadeProgress[3],
            fromLeft = false,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-24).dp, y = -(heightDp * 0.30f)),
        )
    }
}

@Composable
private fun FloatingIconItem(
    assetPath: String,
    size: Dp,
    rotation: Float,
    slideProgress: Float,
    fadeProgress: Float,
    fromLeft: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val initialDistancePx = with(density) { (size * 0.5f).toPx() }
    val slideX = ((1f - slideProgress) * (if (fromLeft) -initialDistancePx else initialDistancePx)).roundToInt()

    Box(
        modifier = modifier
            .offset { IntOffset(slideX, 0) }
            .alpha(fadeProgress * 0.35f)
            .rotate(rotation),
    ) {
        StackVectorIcon(
            assetPath = assetPath,
            contentDescription = null,
            modifier = Modifier.size(size),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrandHighlights() {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HighlightChip(text = "Privacy First", icon = Icons.Rounded.PrivacyTip)
        HighlightChip(text = stringResource(R.string.how_it_works_open_source_label), icon = Icons.Rounded.Code)
        HighlightChip(text = "No Ads", icon = Icons.Rounded.DoNotDisturbAlt)
    }
}

@Composable
private fun HighlightChip(text: String, icon: ImageVector) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                shape = RoundedCornerShape(100.dp),
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface,
            ),
        )
    }
}

@Composable
private fun FeatureHighlightsList() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FeatureItem(Icons.Outlined.Analytics, "Storage Analysis")
        FeatureItem(Icons.Rounded.Memory, "Tech Stack Detection")
        FeatureItem(Icons.Outlined.MonitorHeart, "System Monitoring")
    }
}

@Composable
private fun FeatureItem(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface,
            ),
        )
    }
}

@Composable
fun PermissionCard(
    title: String,
    description: String,
    icon: ImageVector,
    isGranted: Boolean,
    onClick: () -> Unit,
    isLoading: Boolean = false,
) {
    val shape = RoundedCornerShape(16.dp)
    val pillBg by animateColorAsState(
        targetValue = if (isGranted) Color.Transparent else MaterialTheme.colorScheme.primary,
        animationSpec = tween(durationMillis = 200, easing = AppMotion.EaseOut),
        label = "perm_pill_bg",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                shape = shape,
            )
            .clickable(enabled = !isGranted && !isLoading, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                ),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                ),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
            )
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(pillBg)
                    .then(
                        if (isGranted) {
                            Modifier.border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(100.dp),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = if (isGranted) "Granted" else "Allow",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = if (isGranted) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.onPrimary
                        },
                    ),
                )
            }
        }
    }
}
