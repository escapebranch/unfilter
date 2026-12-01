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
import androidx.compose.runtime.derivedStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.ui.BackToTopFab
import com.escapebranch.unfilter.core.ui.PremiumAppBar
import com.escapebranch.unfilter.core.ui.TopShadowGradient
import com.escapebranch.unfilter.feature.analytics.presentation.usage.AnalyticsEmptyState
import com.escapebranch.unfilter.feature.analytics.presentation.usage.AnalyticsPieChart
import com.escapebranch.unfilter.feature.analytics.presentation.usage.AnalyticsSearchBar
import com.escapebranch.unfilter.feature.analytics.presentation.usage.TopCountFilterButton
import com.escapebranch.unfilter.feature.analytics.presentation.usage.formatStorageSize
import kotlinx.coroutines.launch

@Composable
fun StorageInsightsScreen(
    onBack: () -> Unit,
    onAppClick: (packageName: String, appName: String) -> Unit,
    viewModel: StorageViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    val isScrolling by remember { derivedStateOf { listState.isScrollInProgress } }
    val showBackToTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 2 } }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topBarClearance = statusTop + 66.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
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
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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
                        bottom = navBottom + 88.dp,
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
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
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
                            isTouched = index == uiState.touchedIndex,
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

        TopShadowGradient()

        PremiumAppBar(
            title = stringResource(R.string.storage_insights_title),
            onBack = onBack,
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
