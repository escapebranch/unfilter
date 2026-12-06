package com.escapebranch.unfilter.feature.taskmanager.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BatteryUnknown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.escapebranch.unfilter.core.ui.AppIconImage
import com.escapebranch.unfilter.core.ui.PremiumModalHeader
import com.escapebranch.unfilter.engine.AppBatteryImpact
import com.escapebranch.unfilter.engine.AppIconLoader
import com.escapebranch.unfilter.engine.BatteryImpactData
import com.escapebranch.unfilter.engine.DailyBatteryUsage
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun BatteryImpactCard(
    batteryData: BatteryImpactData?,
    isLoading: Boolean,
    errorMessage: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    val errorColor = MaterialTheme.colorScheme.error

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 8.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.50f), shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            errorColor.copy(alpha = 0.2f),
                            errorColor.copy(alpha = 0.1f),
                        ),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.BatteryAlert,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = errorColor,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Battery Impact",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                ),
            )
            Spacer(modifier = Modifier.height(2.dp))
            val isErr = errorMessage != null && batteryData == null
            val subtitle = when {
                isErr -> "Unable to load data"
                isLoading && batteryData == null -> "Loading battery data..."
                batteryData != null && batteryData.apps.isNotEmpty() -> String.format(
                    Locale.US,
                    "%d apps analyzed • %.1f%% total",
                    batteryData.apps.size,
                    batteryData.totalTrackedDrain,
                )
                else -> "Tap to view battery details"
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (isErr) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    },
                    fontSize = 10.sp,
                ),
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatteryImpactSheet(
    batteryData: BatteryImpactData?,
    isLoading: Boolean,
    iconLoader: AppIconLoader,
    onSelectAppForHistory: (AppBatteryImpact) -> Unit,
    onDismiss: () -> Unit,
    errorMessage: String? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            PremiumModalHeader(
                title = "Battery Impact",
                icon = Icons.Rounded.BatteryAlert,
                onClose = onDismiss,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 36.dp),
            ) {
                when {
                    isLoading && batteryData == null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    batteryData == null || batteryData.apps.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.BatteryUnknown,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = errorMessage?.let { "Error: $it" } ?: "No battery data available",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = if (errorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Use your device normally to collect data",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                ),
                            )
                        }
                    }
                    else -> {
                        val topDrainers = batteryData.topDrainers
                        if (topDrainers.isNotEmpty()) {
                            Row(
                                modifier = Modifier.padding(fromStart = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "TOP BATTERY DRAINERS",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error,
                                        letterSpacing = 0.5.sp,
                                        fontSize = 10.sp,
                                    ),
                                )
                            }
                            topDrainers.forEach { app ->
                                AppBatteryRow(
                                    app = app,
                                    iconLoader = iconLoader,
                                    onClick = { onSelectAppForHistory(app) },
                                )
                            }
                        }

                        if (batteryData.vampires.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NightlightRound,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.tertiary,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "BATTERY VAMPIRES",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        letterSpacing = 0.5.sp,
                                        fontSize = 10.sp,
                                    ),
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = "High background activity",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.tertiary,
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            batteryData.vampires.take(3).forEach { app ->
                                VampireAppRow(
                                    app = app,
                                    iconLoader = iconLoader,
                                    onClick = { onSelectAppForHistory(app) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.padding(fromStart: androidx.compose.ui.unit.Dp, top: androidx.compose.ui.unit.Dp, end: androidx.compose.ui.unit.Dp, bottom: androidx.compose.ui.unit.Dp) =
    this.padding(start = fromStart, top = top, end = end, bottom = bottom)

@Composable
private fun AppBatteryRow(
    app: AppBatteryImpact,
    iconLoader: AppIconLoader,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconImage(
            packageName = app.packageName,
            iconLoader = iconLoader,
            size = 40.dp,
            cornerRadius = 10.dp,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.appName,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = app.formattedForegroundTime,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp,
                    ),
                )
                Spacer(modifier = Modifier.width(8.dp))
                val breakdown = listOf(
                    "CPU" to app.cpuDrain,
                    "Wake" to app.wakelockDrain,
                    "Net" to app.networkDrain,
                ).filter { it.second > 0.1 }.take(2)
                breakdown.forEach { (label, value) ->
                    Text(
                        text = String.format(Locale.US, "%s %.1f%%", label, value),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        DrainBadge(drain = app.totalDrain)
    }
}

@Composable
private fun VampireAppRow(
    app: AppBatteryImpact,
    iconLoader: AppIconLoader,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.05f))
            .border(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconImage(
            packageName = app.packageName,
            iconLoader = iconLoader,
            size = 36.dp,
            cornerRadius = 8.dp,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.appName,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    modifier = Modifier.size(10.dp),
                    tint = MaterialTheme.colorScheme.tertiary,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Woke device ${app.wakeupCount} times today",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.tertiary,
                    ),
                )
            }
        }
        Text(
            text = app.formattedForegroundTime,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                .padding(horizontal = 6.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun DrainBadge(drain: Double) {
    val (bg, fg) = when {
        drain > 10.0 -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f) to MaterialTheme.colorScheme.error
        drain > 5.0 -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f) to MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) to MaterialTheme.colorScheme.primary
    }
    Text(
        text = String.format(Locale.US, "%.1f%%", drain),
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = fg,
            fontSize = 11.sp,
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
fun BatteryHistoryDialog(
    app: AppBatteryImpact,
    history: List<DailyBatteryUsage>,
    isLoading: Boolean,
    onDismiss: () -> Unit,
) {
    val dateFormat = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = app.appName,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else if (history.isEmpty()) {
                Text(
                    text = "No battery history available",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppBatteryHistoryChart(history = history)
                    history.forEach { day ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = dateFormat.format(
                                    Instant.ofEpochMilli(day.dateMillis).atZone(ZoneId.systemDefault()),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%dm • %.1f%%",
                                    day.foregroundTimeMs / 60_000L,
                                    day.estimatedDrain,
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(androidx.compose.ui.res.stringResource(android.R.string.ok))
            }
        },
    )
}

@Composable
private fun AppBatteryHistoryChart(
    history: List<DailyBatteryUsage>,
    modifier: Modifier = Modifier,
) {
    val maxDrain = remember(history) {
        history.maxOfOrNull { it.estimatedDrain }?.coerceIn(1.0, 15.0) ?: 1.0
    }
    val today = remember { java.time.LocalDate.now() }
    val zone = remember { ZoneId.systemDefault() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(80.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom,
    ) {
        history.forEach { day ->
            val ratio = (day.estimatedDrain / maxDrain).coerceIn(0.0, 1.0).toFloat()
            val dayDate = Instant.ofEpochMilli(day.dateMillis).atZone(zone).toLocalDate()
            val isToday = dayDate == today

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height((50f * ratio).coerceAtLeast(2f).dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (isToday) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)
                            },
                        ),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${dayDate.dayOfMonth}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.sp,
                        color = if (isToday) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    ),
                )
            }
        }
    }
}
