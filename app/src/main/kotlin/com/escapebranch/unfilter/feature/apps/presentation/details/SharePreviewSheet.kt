package com.escapebranch.unfilter.feature.apps.presentation.details

import android.content.Context
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.theme.AppMotion
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import com.escapebranch.unfilter.core.ui.AppIconImage
import com.escapebranch.unfilter.core.ui.LocalHazeState
import com.escapebranch.unfilter.core.ui.StackVectorIcon
import com.escapebranch.unfilter.core.ui.glassEffect
import com.escapebranch.unfilter.core.ui.softShadow
import kotlin.math.roundToInt
import com.escapebranch.unfilter.core.util.Formatters
import com.escapebranch.unfilter.core.util.StackUtils
import com.escapebranch.unfilter.engine.AppActionsManager
import com.escapebranch.unfilter.engine.AppIconLoader
import com.escapebranch.unfilter.engine.DeviceApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Immutable
data class ShareOptionsConfig(
    val showVersion: Boolean = true,
    val showSdk: Boolean = true,
    val showUsage: Boolean = true,
    val showInstallDate: Boolean = true,
    val showSize: Boolean = true,
    val showSource: Boolean = true,
    val showTechVersions: Boolean = true,
    val showComponents: Boolean = true,
    val showSplitApks: Boolean = true,
    val posterDarkMode: Boolean = true,
)

@Composable
fun SharePreviewSheet(
    visible: Boolean,
    app: DeviceApp,
    iconLoader: AppIconLoader,
    actionsManager: AppActionsManager,
    onDismiss: () -> Unit,
    onShareSuccess: () -> Unit,
    onShareError: (String) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current
    val hazeState = LocalHazeState.current
    var config by remember { mutableStateOf(ShareOptionsConfig()) }
    var isSharing by remember { mutableStateOf(false) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val posterGraphicsLayer = rememberGraphicsLayer()

    LaunchedEffect(visible) {
        if (visible) {
            config = ShareOptionsConfig()
            dragOffsetY = 0f
        }
    }

    if (visible) {
        BackHandler(onBack = onDismiss)
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200, easing = AppMotion.EaseOut)),
        exit = fadeOut(tween(200)),
    ) {
        val scrimColor = Color.Black.copy(alpha = 0.70f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .glassEffect(
                    hazeState = hazeState,
                    tintColor = scrimColor,
                    blurRadius = if (isDark) 30.dp else 15.dp,
                    backgroundColor = scrimColor,
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .animateEnterExit(
                        enter = scaleIn(
                            initialScale = 0.94f,
                            transformOrigin = TransformOrigin(0.5f, 1f),
                            animationSpec = tween(250, easing = AppMotion.EaseOutCubic),
                        ),
                        exit = scaleOut(
                            targetScale = 0.94f,
                            transformOrigin = TransformOrigin(0.5f, 1f),
                            animationSpec = tween(200),
                        ),
                    )
                    .offset { IntOffset(0, dragOffsetY.roundToInt()) }
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .background(MaterialTheme.colorScheme.background)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
            // Header with swipe-down-to-dismiss
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        val dismissThresholdPx = with(density) { 120.dp.toPx() }
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, dy ->
                                dragOffsetY = (dragOffsetY + dy).coerceAtLeast(0f)
                            },
                            onDragEnd = {
                                if (dragOffsetY > dismissThresholdPx) {
                                    onDismiss()
                                } else {
                                    dragOffsetY = 0f
                                }
                            },
                            onDragCancel = { dragOffsetY = 0f },
                        )
                    }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                            .clickable(onClick = onDismiss)
                            .padding(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.customize_and_share),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                        ),
                    )
                    // Poster Dark/Light toggle
                    val toggleBg by animateColorAsState(
                        targetValue = if (config.posterDarkMode) {
                            Color.White.copy(alpha = 0.10f)
                        } else {
                            Color.Black.copy(alpha = 0.05f)
                        },
                        animationSpec = tween(durationMillis = 250, easing = AppMotion.EaseOutCubic),
                        label = "poster_theme_toggle",
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(toggleBg)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                                RoundedCornerShape(20.dp),
                            )
                            .clickable { config = config.copy(posterDarkMode = !config.posterDarkMode) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (config.posterDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (config.posterDarkMode) R.string.theme_dark else R.string.theme_light,
                            ),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        )
                    }
                }
            }

            // Options row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OptionChip(
                    label = stringResource(R.string.option_version),
                    icon = Icons.Outlined.Info,
                    enabled = config.showVersion,
                    onClick = { config = config.copy(showVersion = !config.showVersion) },
                )
                OptionChip(
                    label = stringResource(R.string.option_sdk),
                    icon = Icons.Rounded.DeveloperMode,
                    enabled = config.showSdk,
                    onClick = { config = config.copy(showSdk = !config.showSdk) },
                )
                OptionChip(
                    label = stringResource(R.string.option_usage),
                    icon = Icons.Rounded.AccessTime,
                    enabled = config.showUsage,
                    onClick = { config = config.copy(showUsage = !config.showUsage) },
                )
                OptionChip(
                    label = stringResource(R.string.option_install_date),
                    icon = Icons.Rounded.CalendarToday,
                    enabled = config.showInstallDate,
                    onClick = { config = config.copy(showInstallDate = !config.showInstallDate) },
                )
                OptionChip(
                    label = stringResource(R.string.option_size),
                    icon = Icons.Rounded.Storage,
                    enabled = config.showSize,
                    onClick = { config = config.copy(showSize = !config.showSize) },
                )
                if (app.installerStore != "Unknown") {
                    OptionChip(
                        label = stringResource(R.string.option_source),
                        icon = Icons.Rounded.Store,
                        enabled = config.showSource,
                        onClick = { config = config.copy(showSource = !config.showSource) },
                    )
                }
                if (app.techVersions.isNotEmpty()) {
                    OptionChip(
                        label = stringResource(R.string.option_tech),
                        icon = Icons.Rounded.Code,
                        enabled = config.showTechVersions,
                        onClick = { config = config.copy(showTechVersions = !config.showTechVersions) },
                    )
                }
                OptionChip(
                    label = stringResource(R.string.option_components),
                    icon = Icons.Rounded.Widgets,
                    enabled = config.showComponents,
                    onClick = { config = config.copy(showComponents = !config.showComponents) },
                )
                if (app.splitApks.isNotEmpty()) {
                    OptionChip(
                        label = stringResource(R.string.option_splits),
                        icon = Icons.Rounded.Extension,
                        enabled = config.showSplitApks,
                        onClick = { config = config.copy(showSplitApks = !config.showSplitApks) },
                    )
                }
            }

            // Poster preview container
            val density = LocalDensity.current
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp)
                    .softShadow(
                        color = Color.Black.copy(alpha = if (isDark) 0.40f else 0.15f),
                        blurRadius = 30.dp,
                        offsetY = 10.dp,
                        cornerRadius = 20.dp,
                    )
                    .clip(RoundedCornerShape(20.dp))
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.TopCenter,
            ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val posterWidthPx = with(density) { 400.dp.toPx() }
                    val availableWidthPx = constraints.maxWidth.toFloat()
                    val scale = (availableWidthPx / posterWidthPx).coerceAtMost(1f)
                    Layout(
                        content = {
                            Box(
                                modifier = Modifier
                                    .width(400.dp)
                                    .drawWithContent {
                                        posterGraphicsLayer.record {
                                            this@drawWithContent.drawContent()
                                        }
                                        drawLayer(posterGraphicsLayer)
                                    },
                            ) {
                                CustomizableSharePoster(
                                    app = app,
                                    config = config,
                                    iconLoader = iconLoader,
                                )
                            }
                        },
                    ) { measurables, _ ->
                        val placeable = measurables.first().measure(
                            Constraints(
                                minWidth = posterWidthPx.roundToInt(),
                                maxWidth = posterWidthPx.roundToInt(),
                            ),
                        )
                        val scaledWidth = (placeable.width * scale).roundToInt()
                        val scaledHeight = (placeable.height * scale).roundToInt()
                        layout(scaledWidth, scaledHeight) {
                            placeable.placeRelativeWithLayer(0, 0) {
                                scaleX = scale
                                scaleY = scale
                                transformOrigin = TransformOrigin(0f, 0f)
                            }
                        }
                    }
                }
            }

            // Share button
            val btnBrush = if (isSharing) {
                null
            } else {
                Brush.horizontalGradient(
                    if (isDark) listOf(Color(0xFFFFFFFF), Color(0xFFE8E8E8))
                    else listOf(Color(0xFF1A1A1A), Color(0xFF000000)),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (!isSharing) {
                                Modifier.softShadow(
                                    color = (if (isDark) Color.White else Color.Black).copy(alpha = 0.10f),
                                    blurRadius = 16.dp,
                                    offsetY = 6.dp,
                                    cornerRadius = 16.dp,
                                )
                            } else {
                                Modifier
                            },
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .then(
                            if (btnBrush != null) {
                                Modifier.background(btnBrush)
                            } else {
                                Modifier.background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                            },
                        )
                        .clickable(enabled = !isSharing) {
                            scope.launch {
                                isSharing = true
                                try {
                                    delay(80)
                                    val bitmap = posterGraphicsLayer.toImageBitmap().asAndroidBitmap()
                                    val file = savePosterBitmap(context, bitmap, app.packageName)
                                    val shareText = buildShareText(context, app, config)
                                    val shared = actionsManager.shareFile(
                                        file = file,
                                        mimeType = "image/png",
                                        text = shareText,
                                    )
                                    if (shared) {
                                        onDismiss()
                                        onShareSuccess()
                                    } else {
                                        onShareError(resources.getString(R.string.share_failed_error, "No share handler available"))
                                    }
                                } catch (e: Exception) {
                                    onShareError(resources.getString(R.string.share_failed_error, e.message ?: "Unknown error"))
                                } finally {
                                    isSharing = false
                                }
                            }
                        }
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSharing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    } else {
                        val fg = if (isDark) Color.Black else Color.White
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.IosShare, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.share_image),
                                color = fg,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun OptionChip(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val bg by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.2f else 0.1f)
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
        },
        animationSpec = tween(200),
        label = "chip_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        },
        animationSpec = tween(200),
        label = "chip_border",
    )
    val iconColor = if (enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.50f)
    }
    val textColor = if (enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (enabled) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = iconColor, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
        }
        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = if (enabled) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

@Composable
private fun CustomizableSharePoster(
    app: DeviceApp,
    config: ShareOptionsConfig,
    iconLoader: AppIconLoader,
) {
    val dark = config.posterDarkMode
    val bgStart = if (dark) Color(0xFF1A1A1A) else Color(0xFFF8F8F8)
    val bgEnd = if (dark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val textPrimary = if (dark) Color.White else Color(0xFF1A1A1A)
    val textSecondary = textPrimary.copy(alpha = 0.5f)
    val textTertiary = textPrimary.copy(alpha = 0.6f)
    val cardBg = if (dark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.03f)
    val cardBorder = if (dark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.08f)
    val insightBg = if (dark) Color.White.copy(alpha = 0.03f) else Color.Black.copy(alpha = 0.02f)

    val usageString = Formatters.formatDurationMinutes(app.totalTimeInForeground)
    val daysSinceInstall = ((System.currentTimeMillis() - app.firstInstallTime) / (24L * 60L * 60L * 1000L))
        .coerceAtLeast(0L)

    val insightItems = buildList {
        if (config.showSize) add("Size on Device" to Formatters.formatBytes(app.size))
        if (config.showSource && app.installerStore != "Unknown") {
            add("Source" to formatPosterInstaller(app.installerStore))
        }
        if (config.showTechVersions && app.techVersions.isNotEmpty()) {
            app.techVersions.entries.take(2).forEach { add(it.key to it.value) }
        }
        if (config.showSplitApks && app.splitApks.isNotEmpty()) {
            add("Split APKs" to "${app.splitApks.size} modules")
        }
        if (config.showComponents) {
            val total = app.activitiesCount + app.servicesCount + app.receiversCount + app.providersCount
            if (total > 0) add("Components" to "$total total")
        }
    }

    val stackColor = StackUtils.getStackColor(app.stack, dark)
    val stackName = if (app.stack == "Jetpack") "Jetpack Compose" else app.stack

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(bgStart, bgEnd)))
            .padding(32.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "App Details",
                    color = textSecondary,
                    fontSize = 12.sp,
                    letterSpacing = 0.5.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "UnFilter",
                    color = textPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.5).sp,
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            if (dark) listOf(Color.White, Color.White.copy(alpha = 0.5f))
                            else listOf(Color(0xFF1A1A1A), Color(0xFF1A1A1A).copy(alpha = 0.7f)),
                        ),
                    )
                    .padding(8.dp),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = if (dark) {
                        "file:///android_asset/icons/black-unfilter-nobg.png"
                    } else {
                        "file:///android_asset/icons/white-unfilter-nobg.png"
                    },
                    contentDescription = "UnFilter",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(32.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Hero card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(cardBg)
                .border(1.dp, cardBorder, RoundedCornerShape(24.dp))
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIconImage(
                packageName = app.packageName,
                iconLoader = iconLoader,
                size = 64.dp,
                cornerRadius = 16.dp,
                fallbackInitial = app.appName,
                fallbackColor = textPrimary,
                fallbackBgColor = cardBg,
                fallbackFontSizeSp = 28f,
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    color = textPrimary,
                    fontSize = 20.sp,
                    lineHeight = 1.2.em,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(stackColor.copy(alpha = 0.05f))
                        .border(0.8.dp, stackColor.copy(alpha = 0.2f), RoundedCornerShape(24.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StackVectorIcon(
                        assetPath = StackUtils.getStackAssetPath(app.stack),
                        contentDescription = stackName,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stackName,
                        color = stackColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (config.showVersion || config.showSdk || config.showUsage || config.showInstallDate) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (config.showVersion || config.showSdk) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (config.showVersion) {
                            PosterStatCard("VERSION", app.version, cardBg, cardBorder, textPrimary, textSecondary, Modifier.weight(1f))
                        }
                        if (config.showSdk) {
                            PosterStatCard(
                                "SDK",
                                "${app.minSdkVersion} → ${app.targetSdkVersion}",
                                cardBg,
                                cardBorder,
                                textPrimary,
                                textSecondary,
                                Modifier.weight(1f),
                            )
                        }
                    }
                }
                if (config.showUsage || config.showInstallDate) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (config.showUsage) {
                            PosterStatCard("USAGE", usageString, cardBg, cardBorder, textPrimary, textSecondary, Modifier.weight(1f))
                        }
                        if (config.showInstallDate) {
                            PosterStatCard("INSTALLED", "$daysSinceInstall days ago", cardBg, cardBorder, textPrimary, textSecondary, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (insightItems.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(insightBg)
                    .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
            ) {
                Text(
                    text = "More Details",
                    color = textSecondary,
                    fontSize = 11.sp,
                    letterSpacing = 0.3.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(12.dp))
                insightItems.forEach { (k, v) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(text = k, color = textTertiary, fontSize = 13.sp)
                        Text(
                            text = v,
                            color = textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = buildAnnotatedString {
                    append("via ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("UnFilter") }
                },
                color = textTertiary,
                fontSize = 13.sp,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Detection based on primary libraries · Apps may use hybrid frameworks",
                color = textSecondary.copy(alpha = 0.6f),
                fontSize = 9.sp,
                letterSpacing = 0.2.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PosterStatCard(
    label: String,
    value: String,
    bg: Color,
    border: Color,
    textPrimary: Color,
    textSecondary: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .padding(vertical = 16.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            color = textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            color = textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private suspend fun savePosterBitmap(context: Context, bitmap: Bitmap, packageName: String): File =
    withContext(Dispatchers.IO) {
        val shareDir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(shareDir, "unfilter_custom_${packageName.hashCode()}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        file
    }

private fun buildShareText(context: Context, app: DeviceApp, config: ShareOptionsConfig): String = buildString {
    appendLine(context.getString(R.string.share_text_exposed, app.appName))
    appendLine()
    appendLine(context.getString(R.string.share_text_built_with, app.stack))
    if (config.showVersion) appendLine(context.getString(R.string.share_text_version, app.version))
    if (config.showSize) appendLine(context.getString(R.string.share_text_size, Formatters.formatBytes(app.size)))
    appendLine()
    appendLine(context.getString(R.string.share_text_marketing_1))
    appendLine(context.getString(R.string.share_text_marketing_2))
    appendLine()
    appendLine(context.getString(R.string.share_text_marketing_3))
}

private fun formatPosterInstaller(raw: String): String = when {
    raw.contains("vending") -> "Play Store"
    raw.contains("xiaomi") || raw.contains("miui") -> "Xiaomi Store"
    raw.contains("samsung") -> "Galaxy Store"
    raw.contains("amazon") -> "Amazon Appstore"
    raw.contains("huawei") -> "AppGallery"
    raw.contains("oppo") -> "OPPO Store"
    raw.contains("vivo") -> "Vivo Store"
    raw.contains("packageinstaller") || raw.contains("shell") -> "Manual Install"
    else -> raw.split('.')
        .lastOrNull()
        .orEmpty()
        .replace("installer", "", ignoreCase = true)
        .ifBlank { raw }
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
}
