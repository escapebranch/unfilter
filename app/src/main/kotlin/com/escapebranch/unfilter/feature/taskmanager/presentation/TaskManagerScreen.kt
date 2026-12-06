package com.escapebranch.unfilter.feature.taskmanager.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.theme.AppMotion
import com.escapebranch.unfilter.core.theme.TaskManagerTokens
import com.escapebranch.unfilter.core.ui.LocalHazeState
import com.escapebranch.unfilter.core.ui.PremiumAppBar
import com.escapebranch.unfilter.core.ui.ShimmerBox
import com.escapebranch.unfilter.core.ui.TopShadowGradient
import com.escapebranch.unfilter.feature.analytics.presentation.usage.AnalyticsSearchBar
import com.escapebranch.unfilter.feature.analytics.presentation.usage.UsagePermissionCard
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskManagerScreen(
    onBack: () -> Unit,
    onNavigateToScan: () -> Unit,
    onAppClick: (packageName: String, appName: String) -> Unit,
    viewModel: TaskManagerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    val refreshState = rememberPullToRefreshState()

    LifecycleResumeEffect(Unit) {
        viewModel.setPollingActive(true)
        onPauseOrDispose {
            viewModel.setPollingActive(false)
        }
    }

    var showBatterySheet by remember { mutableStateOf(false) }

    val isScrolling by remember { derivedStateOf { listState.isScrollInProgress } }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topBarClearance = statusTop + 62.dp

    val query = uiState.searchQuery.trim().lowercase()
    val filteredProcesses = remember(uiState.processesWithHistory, query) {
        if (query.isEmpty()) {
            uiState.processesWithHistory
        } else {
            uiState.processesWithHistory.filter { proc ->
                proc.process.name.lowercase().contains(query) ||
                    proc.process.user.lowercase().contains(query) ||
                    proc.process.pid.contains(query)
            }
        }
    }
    val filteredActiveApps = remember(uiState.activeApps, query) {
        if (query.isEmpty()) {
            uiState.activeApps
        } else {
            uiState.activeApps.filter { app ->
                app.appName.lowercase().contains(query) ||
                    app.packageName.lowercase().contains(query)
            }
        }
    }

    val hazeState = rememberHazeState()
    CompositionLocalProvider(LocalHazeState provides hazeState) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        AnimatedContent(
            targetState = uiState.isLoading,
            modifier = Modifier.fillMaxSize().hazeSource(state = hazeState),
            transitionSpec = {
                (fadeIn(tween(TaskManagerTokens.SWITCHER_TRANSITION_MS, easing = AppMotion.EaseOutQuart)) +
                    slideInVertically(tween(TaskManagerTokens.SWITCHER_TRANSITION_MS, easing = AppMotion.EaseOutQuart)) { it / 20 }) togetherWith
                    (fadeOut(tween(400, easing = AppMotion.EaseInQuad)) +
                        slideOutVertically(tween(400, easing = AppMotion.EaseInQuad)) { -(it / 50) })
            },
            label = "TaskManagerStage",
        ) { loading ->
            if (loading) {
                TaskManagerLoadingSkeleton(topPadding = topBarClearance)
            } else {
                PullToRefreshBox(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = viewModel::refreshNow,
                    state = refreshState,
                    indicator = {
                        PullToRefreshDefaults.Indicator(
                            state = refreshState,
                            isRefreshing = uiState.isRefreshing,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = statusTop + 64.dp),
                        )
                    },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = topBarClearance,
                            bottom = navBottom + 32.dp,
                        ),
                    ) {
                        item(key = "system_overview") {
                            SystemOverviewCard(
                                cpuPercentage = uiState.cpuPercentage,
                                systemDetails = uiState.systemDetails,
                                batteryLevel = uiState.batteryLevel,
                                isCharging = uiState.isCharging,
                                deviceModel = uiState.deviceModel,
                                androidVersion = uiState.androidVersion,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        item(key = "battery_card") {
                            BatteryImpactCard(
                                batteryData = uiState.batteryData,
                                isLoading = uiState.isBatteryLoading,
                                errorMessage = uiState.batteryError,
                                onClick = { showBatterySheet = true },
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        item(key = "search_bar") {
                            AnalyticsSearchBar(
                                query = uiState.searchQuery,
                                onQueryChange = viewModel::onSearchQueryChanged,
                                hintText = "Search processes...",
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }

                        val procError = uiState.processError
                        if (procError != null && uiState.hasUsagePermission && filteredProcesses.isEmpty() && filteredActiveApps.isEmpty()) {
                            item(key = "error_state") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(56.dp),
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = stringResource(R.string.failed_to_load_processes),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = procError,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(modifier = Modifier.height(24.dp))
                                    Button(onClick = viewModel::refreshNow) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(stringResource(R.string.retry_label))
                                    }
                                }
                            }
                        } else {
                            if (procError != null && filteredProcesses.isEmpty()) {
                                item(key = "proc_error_banner") {
                                    ProcessErrorBanner(
                                        message = stringResource(
                                            R.string.process_data_incomplete_error,
                                            procError,
                                        ),
                                        onRetry = viewModel::refreshNow,
                                    )
                                }
                            }

                            if (filteredProcesses.isNotEmpty()) {
                                item(key = "kernel_header") {
                                    ProcessSectionHeader(
                                        title = stringResource(R.string.kernel_system_section),
                                    )
                                }
                                items(
                                    items = filteredProcesses,
                                    key = { "proc_${it.process.pid}_${it.process.name}" },
                                ) { procWithHistory ->
                                    EnhancedProcessItem(processWithHistory = procWithHistory)
                                }
                            } else if (uiState.hasUsagePermission && query.isEmpty()) {
                                item(key = "sandboxed_banner") {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    ProcessSandboxedBanner(
                                        message = stringResource(R.string.process_sandboxed_message),
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }

                            if (filteredActiveApps.isNotEmpty()) {
                                item(key = "user_space_header") {
                                    UserSpaceSectionHeader(
                                        showSandboxedBadge = filteredProcesses.size < 5,
                                    )
                                }
                                items(
                                    items = filteredActiveApps,
                                    key = { "app_${it.packageName}" },
                                ) { activeApp ->
                                    UserAppItem(
                                        app = activeApp,
                                        matchingProcess = uiState.processMatches[activeApp.packageName],
                                        iconLoader = viewModel.iconLoader,
                                        onClick = { onAppClick(activeApp.packageName, activeApp.appName) },
                                    )
                                }
                            }

                            if (!uiState.hasUsagePermission && query.isEmpty()) {
                                item(key = "permission_card") {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    UsagePermissionCard(
                                        hasPermission = false,
                                        onActionClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.requestUsagePermission()
                                        },
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                            }

                            if (filteredProcesses.isEmpty() && filteredActiveApps.isEmpty() && query.isNotEmpty()) {
                                item(key = "search_empty") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(48.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SearchOff,
                                            contentDescription = null,
                                            modifier = Modifier.size(48.dp),
                                            tint = MaterialTheme.colorScheme.outline,
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text(
                                            text = stringResource(R.string.no_processes_match_search),
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        TopShadowGradient()

        PremiumAppBar(
            title = stringResource(R.string.task_manager_title),
            onBack = onBack,
            isScrolling = isScrolling,
        )
    }
    }

    if (showBatterySheet) {
        BatteryImpactSheet(
            batteryData = uiState.batteryData,
            isLoading = uiState.isBatteryLoading,
            iconLoader = viewModel.iconLoader,
            onSelectAppForHistory = viewModel::loadAppBatteryHistory,
            onDismiss = { showBatterySheet = false },
            errorMessage = uiState.batteryError,
        )
    }

    uiState.selectedBatteryApp?.let { selectedApp ->
        BatteryHistoryDialog(
            app = selectedApp,
            history = uiState.selectedAppBatteryHistory,
            isLoading = uiState.isBatteryHistoryLoading,
            onDismiss = viewModel::dismissBatteryHistory,
        )
    }
}

@Composable
private fun ProcessErrorBanner(
    message: String,
    onRetry: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f))
            .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f), shape)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onErrorContainer,
            ),
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onRetry) {
            Text(stringResource(R.string.retry_label))
        }
    }
}

@Composable
private fun ProcessSandboxedBanner(message: String) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.4f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), shape)
            .padding(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Outlined.Shield,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 19.sp,
            ),
        )
    }
}

@Composable
private fun TaskManagerLoadingSkeleton(topPadding: androidx.compose.ui.unit.Dp) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topPadding + 8.dp, start = 20.dp, end = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(172.dp), cornerRadius = 18.dp)
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(68.dp), cornerRadius = 18.dp)
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(50.dp), cornerRadius = 16.dp)
        Spacer(modifier = Modifier.height(4.dp))
        ShimmerBox(modifier = Modifier.width(140.dp).height(12.dp), cornerRadius = 4.dp)
        repeat(5) {
            ShimmerBox(modifier = Modifier.fillMaxWidth().height(68.dp), cornerRadius = 16.dp)
        }
    }
}
