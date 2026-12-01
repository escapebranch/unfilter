package com.escapebranch.unfilter.feature.apps.presentation.details

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import com.escapebranch.unfilter.core.ui.AppIconImage
import com.escapebranch.unfilter.core.ui.StackVectorIcon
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharePreviewSheet(
    app: DeviceApp,
    iconLoader: AppIconLoader,
    actionsManager: AppActionsManager,
    onDismiss: () -> Unit,
    onShareSuccess: () -> Unit,
    onShareError: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var config by remember { mutableStateOf(ShareOptionsConfig()) }
    var isSharing by remember { mutableStateOf(false) }
    val posterGraphicsLayer = rememberGraphicsLayer()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(0.dp),
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f),
        ) {
            // Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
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
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (config.posterDarkMode) Color.White.copy(alpha = 0.1f)
                                else Color.Black.copy(alpha = 0.05f),
                            )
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
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .shadow(16.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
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
            }

            // Share button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isSharing) {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                            } else if (isDark) {
                                Color.White
                            } else {
                                Color.Black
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
                                    onDismiss()
                                    actionsManager.shareFile(
                                        file = file,
                                        mimeType = "image/png",
                                        text = shareText,
                                    )
                                    onShareSuccess()
                                } catch (e: Exception) {
                                    onShareError(e.message ?: "Share failed")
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
    val fgColor = if (enabled) {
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
            Icon(Icons.Rounded.Check, contentDescription = null, tint = fgColor, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
        }
        Icon(icon, contentDescription = null, tint = fgColor, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = fgColor,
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

    val usageString = Formatters.formatDurationMs(app.totalTimeInForeground)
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
            .padding(28.dp),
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

        Spacer(modifier = Modifier.height(28.dp))

        // Hero card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(cardBg)
                .border(1.dp, cardBorder, RoundedCornerShape(24.dp))
                .padding(22.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIconImage(
                packageName = app.packageName,
                iconLoader = iconLoader,
                size = 64.dp,
                cornerRadius = 16.dp,
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    color = textPrimary,
                    fontSize = 20.sp,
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

        if (config.showVersion || config.showSdk || config.showUsage || config.showInstallDate) {
            Spacer(modifier = Modifier.height(20.dp))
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
                                "${app.minSdkVersion} -> ${app.targetSdkVersion}",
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
                            PosterStatCard("INSTALLED", "${daysSinceInstall}d ago", cardBg, cardBorder, textPrimary, textSecondary, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (insightItems.isNotEmpty()) {
            Spacer(modifier = Modifier.height(20.dp))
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

        Spacer(modifier = Modifier.height(28.dp))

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
            Spacer(modifier = Modifier.height(8.dp))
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
            .padding(vertical = 14.dp, horizontal = 12.dp),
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
            fontSize = 15.sp,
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
    raw.contains("packageinstaller") || raw.contains("shell") -> "Sideloaded"
    else -> raw.take(18)
}
