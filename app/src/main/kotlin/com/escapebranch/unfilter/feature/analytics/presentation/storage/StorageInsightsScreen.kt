package com.escapebranch.unfilter.feature.analytics.presentation.storage

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.ui.LocalHazeState
import com.escapebranch.unfilter.core.ui.PremiumAppBar
import com.escapebranch.unfilter.core.ui.TopShadowGradient
import com.escapebranch.unfilter.feature.analytics.presentation.usage.AnalyticsEmptyState
import com.escapebranch.unfilter.feature.analytics.presentation.usage.AnalyticsPieChart
import com.escapebranch.unfilter.feature.analytics.presentation.usage.AnalyticsSearchBar
import com.escapebranch.unfilter.feature.analytics.presentation.usage.TopCountFilterButton
import com.escapebranch.unfilter.feature.analytics.presentation.usage.formatStorageSize

@Composable
fun StorageInsightsScreen(
    onBack: () -> Unit,
    onAppClick: (packageName: String, appName: String) -> Unit,
    viewModel: StorageViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current

    val isScrolling by remember { derivedStateOf { listState.isScrollInProgress } }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topBarClearance = statusTop + 62.dp

    val hazeState = rememberHazeState()
    CompositionLocalProvider(LocalHazeState provides hazeState) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Box(modifier = Modifier.fillMaxSize().hazeSource(state = hazeState)) {
        when {
            uiState.isLoading -> {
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
            uiState.validApps.isEmpty() -> {
                val emptyMsg = if (uiState.searchQuery.isEmpty()) {
                    stringResource(R.string.no_storage_info_available)
                } else {
                    stringResource(R.string.search_empty_state)
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topBarClearance + 12.dp, start = 20.dp, end = 20.dp),
                ) {
                    AnalyticsSearchBar(
                        query = uiState.searchQuery,
                        onQueryChange = viewModel::onSearchQueryChanged,
                        hintText = stringResource(R.string.search_storage_hint),
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        AnalyticsEmptyState(message = emptyMsg)
                    }
                }
            }
            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = topBarClearance + 10.dp,
                        bottom = navBottom,
                    ),
                ) {
                    item(key = "search_bar") {
                        AnalyticsSearchBar(
                            query = uiState.searchQuery,
                            onQueryChange = viewModel::onSearchQueryChanged,
                            hintText = stringResource(R.string.search_storage_hint),
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    item(key = "stats_card") {
                        StorageStatsCard(
                            totalSize = uiState.totalSize,
                            appCodeSize = uiState.appCodeSize,
                            dataSize = uiState.dataSize,
                            cacheSize = uiState.cacheSize,
                            isFiltered = uiState.searchQuery.isNotEmpty(),
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    item(key = "filter_row") {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                            Spacer(modifier = Modifier.weight(1f))
                            TopCountFilterButton(
                                currentCount = uiState.topCount,
                                onCountSelected = viewModel::onTopCountSelected,
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    item(key = "pie_chart") {
                        AnalyticsPieChart(
                            apps = uiState.topAppsForChart,
                            total = uiState.totalSize,
                            otherValue = uiState.otherSizeForChart,
                            touchedIndex = uiState.touchedIndex,
                            onSectionTouched = viewModel::onSectionTouched,
                            getValue = { it.size },
                            formatTotal = { formatStorageSize(it) },
                            iconLoader = viewModel.iconLoader,
                            centerLabel = "Total",
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    item(key = "section_header") {
                        Text(
                            text = if (uiState.searchQuery.isEmpty()) {
                                stringResource(R.string.heaviest_apps_section)
                            } else {
                                stringResource(R.string.search_results_section)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                            ),
                            modifier = Modifier.padding(
                                start = 20.dp,
                                end = 20.dp,
                                top = 0.dp,
                                bottom = 16.dp,
                            ),
                        )
                    }

                    itemsIndexed(
                        items = uiState.validApps,
                        key = { _, app -> app.packageName },
                    ) { index, app ->
                        val percent = if (uiState.totalSize > 0L) {
                            (app.size.toDouble() / uiState.totalSize.toDouble()).toFloat()
                        } else {
                            0f
                        }
                        StorageAppItem(
                            app = app,
                            iconLoader = viewModel.iconLoader,
                            percent = percent,
                            isTouched = index == uiState.touchedIndex && index < uiState.topAppsForChart.size,
                            onClick = { onAppClick(app.packageName, app.appName) },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.onSectionTouched(
                                    if (uiState.touchedIndex == index) -1 else index,
                                )
                            },
                            onInspectBreakdown = { viewModel.openDetailedBreakdown(app) },
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }
            }
        }
        }

        TopShadowGradient()

        PremiumAppBar(
            title = stringResource(R.string.storage_insights_title),
            onBack = onBack,
            isScrolling = isScrolling,
        )
    }
    }

    uiState.selectedAppForSheet?.let { app ->
        StorageBreakdownSheet(
            app = app,
            iconLoader = viewModel.iconLoader,
            isLoading = uiState.isSheetLoading,
            breakdown = uiState.activeBreakdown,
            errorMessage = uiState.sheetError,
            onOpenDetails = {
                viewModel.closeBreakdownSheet()
                onAppClick(app.packageName, app.appName)
            },
            onDismiss = viewModel::closeBreakdownSheet,
        )
    }
}
