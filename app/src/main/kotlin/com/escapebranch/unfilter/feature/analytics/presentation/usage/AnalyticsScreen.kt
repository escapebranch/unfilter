package com.escapebranch.unfilter.feature.analytics.presentation.usage

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.ui.BackToTopFab
import com.escapebranch.unfilter.core.ui.PremiumAppBar
import com.escapebranch.unfilter.core.ui.PremiumAppBarMenuAction
import com.escapebranch.unfilter.core.ui.TopShadowGradient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    onBack: () -> Unit,
    onNavigateToScan: () -> Unit,
    onAppClick: (packageName: String, appName: String) -> Unit,
    viewModel: AnalyticsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val activity = context as? Activity
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var isSharing by remember { mutableStateOf(false) }
    var renderHiddenPoster by remember { mutableStateOf(false) }
    var showGapDialog by remember { mutableStateOf(false) }

    val posterGraphicsLayer = rememberGraphicsLayer()

    val isScrolling by remember { derivedStateOf { listState.isScrollInProgress } }
    val showBackToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 2 }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topBarClearance = statusTop + 66.dp

    val menuActions = UsageTimeRange.entries.map { range ->
        PremiumAppBarMenuAction(
            icon = usageRangeIcon(range),
            label = range.label,
            isSelected = uiState.selectedRange == range,
            onClick = {
                if (range == UsageTimeRange.CUSTOM) {
                    showDatePicker = true
                } else {
                    viewModel.setTimeRange(range)
                }
            },
        )
    }

    val shareViralText = stringResource(R.string.share_analytics_viral_text)
    val shareFailedFormat = stringResource(R.string.share_failed_error, "%s")

    fun triggerShare() {
        if (isSharing || uiState.topApps.isEmpty()) return
        scope.launch {
            isSharing = true
            renderHiddenPoster = true
            try {
                delay(140)
                val bitmap = posterGraphicsLayer.toImageBitmap().asAndroidBitmap()
                val file = withContext(Dispatchers.IO) {
                    saveUsagePosterBitmap(context, bitmap)
                }
                viewModel.sharePosterFile(file, shareViralText, activity)
            } catch (e: Exception) {
                snackbarHostState.showSnackbar(
                    message = shareFailedFormat.replace("%s", e.message ?: "Error"),
                )
            } finally {
                renderHiddenPoster = false
                isSharing = false
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Hidden poster rendered behind the opaque main UI layer only during share capture
        if (renderHiddenPoster && uiState.topApps.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .zIndex(0f)
                    .drawWithContent {
                        posterGraphicsLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(posterGraphicsLayer)
                    },
            ) {
                UsageStatsSharePoster(
                    topApps = uiState.topApps.take(6),
                    iconLoader = viewModel.iconLoader,
                    totalUsageMillis = uiState.totalUsageMillis,
                    dateText = DateFormat.getDateInstance(DateFormat.LONG).format(Date()),
                    roastContent = uiState.roastMessage,
                )
            }
        }

        // Foreground opaque layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(1f)
                .background(MaterialTheme.colorScheme.background),
        ) {
            when {
                uiState.isLoading || (uiState.isRangeLoading && uiState.topApps.isEmpty() && uiState.selectedRange != UsageTimeRange.ALL) -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                uiState.errorMessage != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.common_error_with_details,
                                uiState.errorMessage.orEmpty(),
                            ),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                uiState.topApps.isEmpty() && uiState.searchQuery.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = topBarClearance),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (uiState.selectedRange == UsageTimeRange.CUSTOM) {
                            Icon(
                                imageVector = Icons.Rounded.EventBusy,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.outline,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.no_data_available),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.try_different_date_range),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        } else {
                            UsagePermissionCard(
                                hasPermission = uiState.hasUsagePermission,
                                onActionClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (uiState.hasUsagePermission) {
                                        onNavigateToScan()
                                    } else {
                                        viewModel.requestUsagePermission()
                                    }
                                },
                            )
                        }
                    }
                }
                uiState.topApps.isEmpty() && uiState.searchQuery.isNotEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = topBarClearance + 12.dp, start = 20.dp, end = 20.dp),
                    ) {
                        AnalyticsSearchBar(
                            query = uiState.searchQuery,
                            onQueryChange = viewModel::onSearchQueryChanged,
                            hintText = stringResource(R.string.search_usage_stats_hint),
                        )
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            AnalyticsEmptyState(message = stringResource(R.string.search_empty_state))
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = topBarClearance + 10.dp,
                            bottom = navBottom + 88.dp,
                        ),
                    ) {
                        uiState.persistentStats?.let { stats ->
                            item(key = "tracked_period") {
                                TrackedPeriodBanner(
                                    periodLabel = uiState.trackedPeriodLabel,
                                    storedSnapshotCount = stats.storedSnapshotCount,
                                    hasDataGap = stats.hasDataGap,
                                    onGapClick = { showGapDialog = true },
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }

                        item(key = "search_bar") {
                            AnalyticsSearchBar(
                                query = uiState.searchQuery,
                                onQueryChange = viewModel::onSearchQueryChanged,
                                hintText = stringResource(R.string.search_usage_stats_hint),
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                        }

                        item(key = "roast_card") {
                            UsageRoastCard(
                                totalUsageMillis = uiState.totalUsageMillis,
                                roastMessage = uiState.roastMessage,
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                        }

                        item(key = "actions_row") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ShareStatsPillButton(
                                    isSharing = isSharing,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        triggerShare()
                                    },
                                )
                                TopCountFilterButton(
                                    currentCount = uiState.topCount,
                                    onCountSelected = viewModel::onTopCountSelected,
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        item(key = "pie_chart") {
                            AnalyticsPieChart(
                                apps = uiState.topApps,
                                total = uiState.totalUsageMillis,
                                otherValue = uiState.otherUsageMillis,
                                touchedIndex = uiState.touchedIndex,
                                onSectionTouched = viewModel::onSectionTouched,
                                getValue = { it.totalTimeInForeground },
                                formatTotal = { formatHoursMinutes(it) },
                                iconLoader = viewModel.iconLoader,
                                centerLabel = "Total",
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                        }

                        item(key = "section_header") {
                            Text(
                                text = if (uiState.searchQuery.isEmpty()) {
                                    stringResource(R.string.top_contributors_section)
                                } else {
                                    stringResource(R.string.search_results_section)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                ),
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            )
                        }

                        itemsIndexed(
                            items = uiState.topApps,
                            key = { _, app -> app.packageName },
                        ) { index, app ->
                            val percent = if (uiState.totalUsageMillis > 0L) {
                                (app.totalTimeInForeground.toDouble() / uiState.totalUsageMillis.toDouble()).toFloat()
                            } else {
                                0f
                            }
                            UsageAppItem(
                                app = app,
                                iconLoader = viewModel.iconLoader,
                                percent = percent,
                                isTouched = index == uiState.touchedIndex,
                                onClick = { onAppClick(app.packageName, app.appName) },
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.onSectionTouched(
                                        if (uiState.touchedIndex == index) -1 else index,
                                    )
                                },
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                        }
                    }
                }
            }

            TopShadowGradient()

            PremiumAppBar(
                title = stringResource(R.string.usage_statistics_title),
                onBack = onBack,
                menuActions = menuActions,
                isScrolling = isScrolling,
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = navBottom + 24.dp),
            ) {
                BackToTopFab(
                    isVisible = showBackToTop,
                    onClick = { scope.launch { listState.animateScrollToItem(0) } },
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = navBottom + 16.dp),
            )
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDateRangePickerState(
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis <= System.currentTimeMillis()
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    enabled = pickerState.selectedStartDateMillis != null &&
                        pickerState.selectedEndDateMillis != null,
                    onClick = {
                        val start = pickerState.selectedStartDateMillis
                        val end = pickerState.selectedEndDateMillis
                        showDatePicker = false
                        if (start != null && end != null) {
                            viewModel.setCustomDateRange(start, end)
                        }
                    },
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        ) {
            DateRangePicker(state = pickerState, modifier = Modifier.height(420.dp))
        }
    }

    if (showGapDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showGapDialog = false },
            title = { Text(stringResource(R.string.usage_statistics_title)) },
            text = { Text(stringResource(R.string.historical_data_cleared)) },
            confirmButton = {
                TextButton(onClick = { showGapDialog = false }) {
                    Text(stringResource(android.R.string.ok))
                }
            },
        )
    }
}

@Composable
private fun TrackedPeriodBanner(
    periodLabel: String,
    storedSnapshotCount: Int,
    hasDataGap: Boolean,
    onGapClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), shape)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Timeline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.tracking_for_period, periodLabel),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            if (storedSnapshotCount > 0) {
                Text(
                    text = stringResource(R.string.days_stored_locally, storedSnapshotCount),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }
        AnimatedVisibility(visible = hasDataGap, enter = fadeIn(), exit = fadeOut()) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = stringResource(R.string.historical_data_cleared),
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier
                    .size(20.dp)
                    .clickable(onClick = onGapClick),
            )
        }
    }
}

@Composable
private fun ShareStatsPillButton(
    isSharing: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), shape)
            .clickable(enabled = !isSharing, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isSharing) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.IosShare,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.share_label),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                ),
            )
        }
    }
}

private fun usageRangeIcon(range: UsageTimeRange): ImageVector = when (range) {
    UsageTimeRange.ALL -> Icons.Rounded.AllInclusive
    UsageTimeRange.DAILY -> Icons.Rounded.Today
    UsageTimeRange.WEEKLY -> Icons.Rounded.ViewWeek
    UsageTimeRange.MONTHLY -> Icons.Rounded.CalendarMonth
    UsageTimeRange.CUSTOM -> Icons.Rounded.EditCalendar
}
