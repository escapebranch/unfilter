package com.escapebranch.unfilter.feature.apps.presentation.details

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsSystemDaydream
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.theme.AppDetailsTokens
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import com.escapebranch.unfilter.core.ui.AppIconImage
import com.escapebranch.unfilter.core.ui.DetailItem
import com.escapebranch.unfilter.core.ui.LocalHazeState
import com.escapebranch.unfilter.core.ui.PremiumAppBar
import com.escapebranch.unfilter.core.ui.PremiumModalHeader
import com.escapebranch.unfilter.core.ui.PremiumSnackbar
import com.escapebranch.unfilter.core.ui.SectionContainer
import com.escapebranch.unfilter.core.ui.SectionHeader
import com.escapebranch.unfilter.core.ui.ShimmerBox
import com.escapebranch.unfilter.core.ui.StackVectorIcon
import com.escapebranch.unfilter.core.ui.StatDivider
import com.escapebranch.unfilter.core.ui.TopShadowGradient
import com.escapebranch.unfilter.core.ui.softShadow
import com.escapebranch.unfilter.core.util.AndroidUtils
import com.escapebranch.unfilter.core.util.Formatters
import com.escapebranch.unfilter.core.util.StackUtils
import com.escapebranch.unfilter.engine.DeviceApp
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun AppDetailsScreen(
    onBack: () -> Unit,
    viewModel: AppDetailViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var snackbarIsError by remember { mutableStateOf(false) }

    val app by viewModel.app.collectAsStateWithLifecycle()
    val isInitialLoading by viewModel.isInitialLoading.collectAsStateWithLifecycle()
    val isResyncing by viewModel.isResyncing.collectAsStateWithLifecycle()
    val usageHistory by viewModel.usageHistory.collectAsStateWithLifecycle()
    val appNotFound by viewModel.appNotFound.collectAsStateWithLifecycle()

    var showShareSheet by remember { mutableStateOf(false) }
    var showFrameworkSheet by remember { mutableStateOf(false) }
    var showAllLibsSheet by remember { mutableStateOf(false) }
    var showAllPermissionsSheet by remember { mutableStateOf(false) }
    var showAllPackagesSheet by remember { mutableStateOf<List<String>?>(null) }

    val listState = rememberLazyListState()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val refreshedMsg = stringResource(R.string.app_data_refreshed)
    val failedResyncMsg = stringResource(R.string.failed_to_resync)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                PremiumSnackbar(data = data, isError = snackbarIsError)
            }
        },
    ) { innerPadding ->
        when {
            appNotFound -> {
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.app_not_found),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = viewModel.packageName,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = onBack,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.common_go_back_label), fontWeight = FontWeight.SemiBold)
                        }
                    }
                    PremiumAppBar(
                        title = viewModel.appName ?: viewModel.packageName,
                        onBack = onBack,
                        isFixed = true,
                    )
                }
            }

            app == null -> {
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    PremiumAppBar(
                        title = viewModel.appName ?: viewModel.packageName,
                        onBack = onBack,
                        isFixed = true,
                    )
                }
            }

            else -> {
                val targetApp = app!!
                val hazeState = rememberHazeState()
                CompositionLocalProvider(LocalHazeState provides hazeState) {
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().hazeSource(state = hazeState),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = statusTop + 82.dp,
                            bottom = navBottom + 40.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(32.dp),
                    ) {
                        item {
                            AppHeaderCard(
                                app = targetApp,
                                iconLoader = viewModel.iconLoader,
                                onStackClick = { showFrameworkSheet = true },
                                onShareClick = { showShareSheet = true },
                            )
                        }

                        if (isInitialLoading) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    repeat(4) {
                                        ShimmerBox(
                                            modifier = Modifier.fillMaxWidth().height(80.dp),
                                            cornerRadius = 16.dp,
                                        )
                                    }
                                }
                            }
                        } else {
                            item { AppStatsRow(app = targetApp) }
                            item {
                                ActivitySection(
                                    app = targetApp,
                                    usageHistory = usageHistory,
                                )
                            }
                            item {
                                AppInfoSection(
                                    app = targetApp,
                                    onCopied = { msg ->
                                        snackbarIsError = false
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                )
                            }
                            item {
                                DeepInsightsSection(
                                    app = targetApp,
                                    onCopied = { msg ->
                                        snackbarIsError = false
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                )
                            }
                            if (targetApp.nativeLibraries.isNotEmpty()) {
                                item {
                                    NativeLibsSection(
                                        libs = targetApp.nativeLibraries,
                                        onViewMore = { showAllLibsSheet = true },
                                    )
                                }
                            }
                            val detectedPackages = detectDeveloperPackages(targetApp.nativeLibraries)
                            if (detectedPackages.isNotEmpty()) {
                                item {
                                    DeveloperSection(
                                        packages = detectedPackages,
                                        onViewMore = { showAllPackagesSheet = detectedPackages },
                                    )
                                }
                            }
                            if (targetApp.permissions.isNotEmpty()) {
                                item {
                                    PermissionsSection(
                                        permissions = targetApp.permissions,
                                        onViewMore = { showAllPermissionsSheet = true },
                                    )
                                }
                            }
                        }
                    }

                    TopShadowGradient(modifier = Modifier.align(Alignment.TopCenter))

                    PremiumAppBar(
                        title = stringResource(R.string.app_details_title),
                        onBack = onBack,
                        onResync = if (isResyncing || isInitialLoading) null else {
                            {
                                viewModel.resync(activity) { success ->
                                    snackbarIsError = !success
                                    scope.launch {
                                        snackbarHostState.showSnackbar(if (success) refreshedMsg else failedResyncMsg)
                                    }
                                }
                            }
                        },
                        onShare = { showShareSheet = true },
                        isScrolling = listState.isScrollInProgress,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )

                    if (isInitialLoading) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = statusTop + 100.dp)
                                .softShadow(
                                    color = Color.Black.copy(alpha = 0.10f),
                                    blurRadius = 10.dp,
                                    offsetY = 2.dp,
                                    cornerRadius = 24.dp,
                                )
                                .clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f))
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.loading_app_details),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                            )
                        }
                    }
                    SharePreviewSheet(
                        visible = showShareSheet,
                        app = targetApp,
                        iconLoader = viewModel.iconLoader,
                        actionsManager = viewModel.actionsManager,
                        onDismiss = { showShareSheet = false },
                        onShareSuccess = { viewModel.onSharedAppDetails(activity) },
                        onShareError = { msg ->
                            snackbarIsError = true
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        },
                    )
                }
                }

                if (showFrameworkSheet) {
                    FrameworkInfoSheet(
                        stack = targetApp.stack,
                        onOpenDocs = { url -> viewModel.actionsManager.openUrl(url) },
                        onDismiss = { showFrameworkSheet = false },
                    )
                }

                if (showAllLibsSheet) {
                    ModalListSheet(
                        title = stringResource(R.string.native_libraries_label),
                        icon = Icons.Rounded.Memory,
                        items = targetApp.nativeLibraries,
                        onDismiss = { showAllLibsSheet = false },
                    ) { lib ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SettingsSystemDaydream,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(text = lib, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                if (showAllPermissionsSheet) {
                    ModalListSheet(
                        title = stringResource(R.string.permissions_label),
                        icon = Icons.Rounded.Security,
                        items = targetApp.permissions,
                        onDismiss = { showAllPermissionsSheet = false },
                    ) { perm ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircleOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = perm.substringAfterLast('.'),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = perm,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                    ),
                                )
                            }
                        }
                    }
                }

                showAllPackagesSheet?.let { packages ->
                    ModalListSheet(
                        title = stringResource(R.string.detected_packages_title),
                        icon = Icons.Rounded.Extension,
                        items = packages,
                        onDismiss = { showAllPackagesSheet = null },
                    ) { pkg ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Extension,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(text = pkg, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppHeaderCard(
    app: DeviceApp,
    iconLoader: com.escapebranch.unfilter.engine.AppIconLoader,
    onStackClick: () -> Unit,
    onShareClick: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val stackColor = StackUtils.getStackColor(app.stack, isDark)
    val displayName = if (app.stack == "Jetpack") "Jetpack Compose" else app.stack

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(AppDetailsTokens.appIconSize)
                .softShadow(
                    color = Color.Black.copy(alpha = 0.10f),
                    blurRadius = 20.dp,
                    offsetY = 10.dp,
                    cornerRadius = 24.dp,
                )
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface),
        ) {
            AppIconImage(
                packageName = app.packageName,
                iconLoader = iconLoader,
                size = AppDetailsTokens.appIconSize,
                cornerRadius = 24.dp,
                fallbackInitial = app.appName,
                fallbackColor = stackColor,
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = app.appName,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.displaySmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1.0).sp,
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = app.packageName,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(stackColor.copy(alpha = 0.05f))
                .border(0.8.dp, stackColor.copy(alpha = 0.20f), RoundedCornerShape(24.dp))
                .clickable(onClick = onStackClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StackVectorIcon(
                assetPath = StackUtils.getStackAssetPath(app.stack),
                contentDescription = displayName,
                modifier = Modifier.size(AppDetailsTokens.techStackIconSize),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = displayName,
                color = stackColor,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 0.5.sp,
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f))
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.20f), RoundedCornerShape(24.dp))
                .clickable(onClick = onShareClick)
                .padding(horizontal = 21.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.IosShare,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.share_app_details),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
        }
    }
}

@Composable
private fun AppStatsRow(app: DeviceApp) {
    val isDark = LocalIsDarkTheme.current
    val updatedStr = remember(app.lastUpdateTime) {
        val zdt = Instant.ofEpochMilli(app.lastUpdateTime).atZone(ZoneId.systemDefault())
        DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()).format(zdt)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (isDark) Color.White.copy(alpha = 0.05f)
                else Color.Black.copy(alpha = 0.03f),
            )
            .padding(20.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatItem(stringResource(R.string.option_version), app.version, Modifier.weight(1f))
        StatDivider()
        StatItem(
            stringResource(R.string.option_sdk),
            "${app.minSdkVersion} - ${app.targetSdkVersion}",
            Modifier.weight(1f),
        )
        StatDivider()
        StatItem(stringResource(R.string.updated_label), updatedStr, Modifier.weight(1f))
    }
}

@Composable
private fun StatItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
            ),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ActivitySection(
    app: DeviceApp,
    usageHistory: UsageHistoryUiState,
) {
    val totalUsageStr = Formatters.formatDurationMinutes(app.totalTimeInForeground)
    val daysSinceInstall = ((System.currentTimeMillis() - app.firstInstallTime) / (24L * 60L * 60L * 1000L))
        .toInt()
        .coerceAtLeast(0)
    val installDateStr = remember(app.firstInstallTime) {
        val zdt = Instant.ofEpochMilli(app.firstInstallTime).atZone(ZoneId.systemDefault())
        DateTimeFormatter.ofPattern("MMM d, y", Locale.getDefault()).format(zdt)
    }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionHeader(title = stringResource(R.string.activity_label))
            if (app.totalTimeInForeground > 0L) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccessTime,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = totalUsageStr,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }
        if (app.totalTimeInForeground > 0L) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(
                    R.string.activity_usage_since,
                    totalUsageStr,
                    installDateStr,
                    daysSinceInstall,
                ),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                ),
            )
            Spacer(modifier = Modifier.height(20.dp))
        } else {
            Spacer(modifier = Modifier.height(16.dp))
        }

        when (usageHistory) {
            UsageHistoryUiState.Loading -> SectionContainer {
                Box(
                    modifier = Modifier.fillMaxWidth().height(AppDetailsTokens.loadingHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            is UsageHistoryUiState.Error -> SectionContainer {
                Box(
                    modifier = Modifier.fillMaxWidth().height(AppDetailsTokens.smallContainerHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.activity_unable_to_load), style = MaterialTheme.typography.bodySmall)
                }
            }
            is UsageHistoryUiState.Data -> {
                val hasGranular = usageHistory.points.any { it.usageMillis >= 1000L }
                val hasTotal = app.totalTimeInForeground > 0L
                val height = when {
                    hasGranular -> AppDetailsTokens.fullChartHeight
                    hasTotal -> AppDetailsTokens.totalUsageOnlyHeight
                    else -> AppDetailsTokens.emptyStateHeight
                }
                SectionContainer {
                    Box(modifier = Modifier.fillMaxWidth().height(height)) {
                        when {
                            hasGranular -> UsageChart(history = usageHistory.points)
                            hasTotal -> Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Insights,
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp),
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.30f),
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.activity_no_chart_data),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    textAlign = TextAlign.Center,
                                )
                            }
                            else -> Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BarChart,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.20f),
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (usageHistory.points.isEmpty()) {
                                        stringResource(R.string.activity_no_recent_activity)
                                    } else {
                                        stringResource(R.string.activity_no_usage_last_year)
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                    ),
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
private fun AppInfoSection(
    app: DeviceApp,
    onCopied: (String) -> Unit,
) {
    val installStr = remember(app.firstInstallTime) {
        val zdt = Instant.ofEpochMilli(app.firstInstallTime).atZone(ZoneId.systemDefault())
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault()).format(zdt)
    }
    Column {
        SectionHeader(title = stringResource(R.string.app_details_title))
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.20f), RoundedCornerShape(24.dp))
                .padding(horizontal = 20.dp, vertical = 10.dp),
        ) {
            DetailItem(stringResource(R.string.package_label), app.packageName, showDivider = true, onCopied = onCopied)
            DetailItem(stringResource(R.string.uid_label), app.uid.toString(), showDivider = true, onCopied = onCopied)
            DetailItem(stringResource(R.string.install_date_label), installStr, showDivider = false, onCopied = onCopied)
        }
    }
}

@Composable
private fun DeepInsightsSection(
    app: DeviceApp,
    onCopied: (String) -> Unit,
) {
    Column {
        SectionHeader(title = stringResource(R.string.deep_insights_title))
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.20f), RoundedCornerShape(24.dp))
                .padding(20.dp),
        ) {
            if (app.installerStore != "Unknown") {
                DetailItem(
                    label = stringResource(R.string.installer_label),
                    value = AndroidUtils.formatInstallerName(app.installerStore),
                    showDivider = true,
                    onCopied = onCopied,
                )
            }
            app.techVersions.forEach { (k, v) ->
                DetailItem(
                    label = stringResource(R.string.tech_version_label, k),
                    value = v,
                    showDivider = true,
                    onCopied = onCopied,
                )
            }
            if (app.kotlinVersion != null && !app.techVersions.containsKey("Kotlin")) {
                DetailItem(
                    label = stringResource(R.string.kotlin_version_label),
                    value = app.kotlinVersion,
                    showDivider = true,
                    onCopied = onCopied,
                )
            }
            DetailItem(
                label = stringResource(R.string.min_sdk_label),
                value = "${app.minSdkVersion} (${AndroidUtils.getSdkVersionName(app.minSdkVersion)})",
                showDivider = true,
                onCopied = onCopied,
            )
            DetailItem(
                label = stringResource(R.string.target_sdk_label),
                value = "${app.targetSdkVersion} (${AndroidUtils.getSdkVersionName(app.targetSdkVersion)})",
                showDivider = true,
                onCopied = onCopied,
            )
            if (app.signingSha1 != null) {
                DetailItem(
                    label = stringResource(R.string.signature_sha_1_label),
                    value = app.signingSha1,
                    showDivider = true,
                    onCopied = onCopied,
                )
            }
            if (app.splitApks.isNotEmpty()) {
                DetailItem(
                    label = stringResource(R.string.split_apks_label),
                    value = stringResource(R.string.split_apks_value, app.splitApks.size),
                    showDivider = true,
                    onCopied = onCopied,
                )
            }
            DetailItem(
                label = stringResource(R.string.app_size_label),
                value = Formatters.formatBytes(app.size),
                showDivider = true,
                onCopied = onCopied,
            )
            DetailItem(
                label = stringResource(R.string.apk_path_label),
                value = app.apkPath,
                showDivider = true,
                onCopied = onCopied,
            )
            DetailItem(
                label = stringResource(R.string.data_dir_label),
                value = app.dataDir,
                showDivider = false,
                onCopied = onCopied,
            )

            Spacer(modifier = Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ComponentCountBox(stringResource(R.string.activities_label), app.activitiesCount, Modifier.weight(1f))
                ComponentCountBox(stringResource(R.string.services_label), app.servicesCount, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ComponentCountBox(stringResource(R.string.receivers_label), app.receiversCount, Modifier.weight(1f))
                ComponentCountBox(stringResource(R.string.providers_label), app.providersCount, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ComponentCountBox(label: String, count: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.30f))
            .padding(vertical = 16.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "$count",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            ),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NativeLibsSection(
    libs: List<String>,
    onViewMore: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    Column {
        SectionHeader(title = stringResource(R.string.native_libraries_label))
        Spacer(modifier = Modifier.height(16.dp))
        if (libs.size > 6) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.20f), RoundedCornerShape(24.dp))
                    .padding(20.dp),
            ) {
                libs.take(5).forEach { lib ->
                    Row(
                        modifier = Modifier.padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SettingsSystemDaydream,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = lib,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onViewMore,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)),
                    contentPadding = PaddingValues(vertical = 12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.view_more_label, libs.size - 5),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                libs.forEach { lib ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isDark) Color(0xFF2C2C2E) else Color(0xFFF5F5F5))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SettingsSystemDaydream,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = lib,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.80f),
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private fun detectDeveloperPackages(libs: List<String>): List<String> {
    val detected = linkedMapOf<String, String>()
    for (lib in libs) {
        when {
            lib.contains("stripe") -> detected["Stripe"] = "Payment Gateway"
            lib.contains("mapbox") -> detected["Mapbox"] = "Maps & Location"
            lib.contains("realm") -> detected["Realm"] = "Database"
            lib.contains("firebase") -> detected["Firebase"] = "Backend/Analytics"
            lib.contains("appwrite") -> detected["Appwrite"] = "Backend"
            lib.contains("supabase") -> detected["Supabase"] = "Backend"
            lib.contains("sentry") -> detected["Sentry"] = "Crash Reporting"
        }
    }
    return detected.values.toList()
}

@Composable
private fun DeveloperSection(
    packages: List<String>,
    onViewMore: () -> Unit,
) {
    Column {
        SectionHeader(title = stringResource(R.string.detected_packages_title))
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.20f), RoundedCornerShape(24.dp))
                .padding(20.dp),
        ) {
            val visible = if (packages.size > 6) packages.take(5) else packages
            visible.forEach { pkg ->
                Row(
                    modifier = Modifier.padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Extension,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = pkg,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
            if (packages.size > 6) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onViewMore,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)),
                    contentPadding = PaddingValues(vertical = 12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.view_more_label, packages.size - 5),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionsSection(
    permissions: List<String>,
    onViewMore: () -> Unit,
) {
    Column {
        SectionHeader(title = stringResource(R.string.permissions_label))
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.20f), RoundedCornerShape(24.dp))
                .padding(20.dp),
        ) {
            permissions.take(5).forEach { perm ->
                Row(
                    modifier = Modifier.padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = perm.substringAfterLast('.'),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (permissions.size > 5) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onViewMore,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)),
                    contentPadding = PaddingValues(vertical = 12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.view_more_label, permissions.size - 5),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FrameworkInfoSheet(
    stack: String,
    onOpenDocs: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val stackColor = StackUtils.getStackColor(stack, isDark)
    val info = remember(stack) { FrameworkInfoData.getInfo(stack) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(0.dp),
        dragHandle = null,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(stackColor.copy(alpha = 0.1f))
                        .padding(10.dp),
                ) {
                    StackVectorIcon(
                        assetPath = StackUtils.getStackAssetPath(stack),
                        contentDescription = info.name,
                        tint = stackColor,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = info.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                    ),
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                            shape = RoundedCornerShape(12.dp),
                        )
                        .clickable(onClick = onDismiss)
                        .padding(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.70f),
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                Text(
                    text = stringResource(R.string.about_framework, info.name),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = info.description,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        lineHeight = 21.sp,
                    ),
                )
                if (info.docsUrl != null) {
                    Spacer(modifier = Modifier.height(24.dp))
                    OutlinedButton(
                        onClick = { onOpenDocs(info.docsUrl) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.view_official_docs), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> ModalListSheet(
    title: String,
    icon: ImageVector,
    items: List<T>,
    onDismiss: () -> Unit,
    rowContent: @Composable (T) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(0.dp),
        dragHandle = null,
    ) {
        Column(modifier = Modifier.fillMaxWidth().heightIn(max = 580.dp)) {
            PremiumModalHeader(
                title = title,
                icon = icon,
                onClose = onDismiss,
            )
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                items(items) { item ->
                    rowContent(item)
                }
            }
        }
    }
}
