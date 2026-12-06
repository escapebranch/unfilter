package com.escapebranch.unfilter.feature.home.presentation

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AppBlocking
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.logging.LoggingService
import com.escapebranch.unfilter.core.theme.AppMotion
import com.escapebranch.unfilter.core.theme.HomeDimensions
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import com.escapebranch.unfilter.core.ui.BackToTopFab
import com.escapebranch.unfilter.core.ui.LocalHazeState
import com.escapebranch.unfilter.core.ui.PremiumSnackbar
import com.escapebranch.unfilter.core.ui.ShimmerBox
import com.escapebranch.unfilter.core.ui.softShadow
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.escapebranch.unfilter.engine.DeviceApp
import com.escapebranch.unfilter.engine.InAppUpdateAvailability
import com.escapebranch.unfilter.feature.apps.data.AppsState
import com.escapebranch.unfilter.feature.apps.presentation.components.AppCard
import com.escapebranch.unfilter.feature.apps.presentation.components.AppCardSkeleton
import com.escapebranch.unfilter.feature.apps.presentation.components.AppCountOverlayBadge
import com.escapebranch.unfilter.feature.apps.presentation.components.CategorySlider
import com.escapebranch.unfilter.feature.home.presentation.components.AppDrawerContent
import com.escapebranch.unfilter.feature.home.presentation.components.PermissionDialog
import com.escapebranch.unfilter.feature.home.presentation.components.ReportIssueDialog
import com.escapebranch.unfilter.feature.home.presentation.components.RevalidateLoadingDialog
import com.escapebranch.unfilter.feature.home.presentation.components.ScanOptionsDialog
import com.escapebranch.unfilter.feature.home.presentation.components.SmartScanPopover
import com.escapebranch.unfilter.feature.home.presentation.components.VersionGateOverlay
import com.escapebranch.unfilter.feature.search.presentation.TechStackFilterButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    onNavigateToScan: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToAppDetails: (DeviceApp) -> Unit,
    onNavigateToLanguage: () -> Unit,
    onNavigateToAnalytics: () -> Unit,
    onNavigateToStorage: () -> Unit,
    onNavigateToTaskManager: () -> Unit,
    onNavigateToDeeplinkTester: () -> Unit,
    onNavigateToSensorDiagnostics: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToSponsors: () -> Unit,
    onNavigateToContributors: () -> Unit,
    onNavigateToLogs: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val updateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { }

    val appsState by viewModel.appsState.collectAsStateWithLifecycle()
    val filteredApps by viewModel.filteredApps.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedTechStack by viewModel.selectedTechStack.collectAsStateWithLifecycle()
    val showSmartScanHint by viewModel.showSmartScanHint.collectAsStateWithLifecycle()
    val showPermissionDialog by viewModel.showPermissionDialog.collectAsStateWithLifecycle()
    val isRevalidating by viewModel.isRevalidatingDialogVisible.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val githubStars by viewModel.githubStars.collectAsStateWithLifecycle()
    val starsLoading by viewModel.starsLoading.collectAsStateWithLifecycle()
    val contributors by viewModel.contributors.collectAsStateWithLifecycle()
    val contributorsLoading by viewModel.contributorsLoading.collectAsStateWithLifecycle()
    val contributorsError by viewModel.contributorsError.collectAsStateWithLifecycle()
    val updateInfo by viewModel.inAppUpdateInfo.collectAsStateWithLifecycle()
    val installState by viewModel.updateInstallState.collectAsStateWithLifecycle()
    val updateBannerDismissed by viewModel.updateBannerDismissed.collectAsStateWithLifecycle()

    var showScanOptions by remember { mutableStateOf(false) }
    var showReportIssue by remember { mutableStateOf(false) }
    var scrollToTopTrigger by remember { mutableIntStateOf(0) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val listState = rememberLazyListState()
    val hazeState = rememberHazeState()

    // Debounced AppCountOverlay visibility (hides immediately when scrolling, shows 400ms after idle)
    var showCountBadge by remember { mutableStateOf(true) }
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            showCountBadge = false
        } else {
            delay(400)
            showCountBadge = true
        }
    }

    LaunchedEffect(Unit) {
        viewModel.checkPermissionsAndInitialScan(
            fromResume = false,
            onNavigateToScan = onNavigateToScan,
        )
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onAppResumed(onNavigateToScan = onNavigateToScan)
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val shareLogsSubject = stringResource(R.string.share_logs)

    CompositionLocalProvider(LocalHazeState provides hazeState) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Right-side drawer via RTL layout direction wrapper (resetting to LTR inside children)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    scrimColor = Color.Black.copy(alpha = 0.54f),
                    drawerContent = {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            AppDrawerContent(
                                themeMode = themeMode,
                                appVersion = viewModel.appVersion,
                                isUpdateAvailable = updateInfo.availability == InAppUpdateAvailability.AVAILABLE,
                                githubStars = githubStars,
                                starsLoading = starsLoading,
                                contributors = contributors,
                                contributorsLoading = contributorsLoading,
                                contributorsError = contributorsError,
                                actionsManager = viewModel.actionsManager,
                                onThemeModeChange = viewModel::setThemeMode,
                                onClose = { scope.launch { drawerState.close() } },
                                onNavigateLanguage = onNavigateToLanguage,
                                onNavigateAnalytics = onNavigateToAnalytics,
                                onNavigateStorage = onNavigateToStorage,
                                onNavigateTaskManager = onNavigateToTaskManager,
                                onNavigateDeeplinkTester = onNavigateToDeeplinkTester,
                                onNavigateSensorDiagnostics = onNavigateToSensorDiagnostics,
                                onNavigatePrivacy = onNavigateToPrivacy,
                                onNavigateAbout = onNavigateToAbout,
                                onNavigateSponsors = onNavigateToSponsors,
                                onNavigateContributors = onNavigateToContributors,
                                onReportIssue = { showReportIssue = true },
                            )
                        }
                    },
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        HomeMainScaffold(
                            appsState = appsState,
                            filteredApps = filteredApps,
                            selectedCategory = selectedCategory,
                            selectedTechStack = selectedTechStack,
                            hasUpdateBadge = updateInfo.availability == InAppUpdateAvailability.AVAILABLE,
                            showSmartScanHint = showSmartScanHint,
                            showCountBadge = showCountBadge,
                            scrollToTopTrigger = scrollToTopTrigger,
                            listState = listState,
                            snackbarHostState = snackbarHostState,
                            hazeState = hazeState,
                            iconLoader = viewModel.iconLoader,
                            onOpenScanOptions = {
                                viewModel.dismissSmartScanHint()
                                showScanOptions = true
                            },
                            onDismissSmartScanHint = viewModel::dismissSmartScanHint,
                            onOpenDrawer = { scope.launch { drawerState.open() } },
                            onOpenSearch = onNavigateToSearch,
                            onSelectCategory = viewModel::setCategory,
                            onSelectTechStack = viewModel::setTechStack,
                            onAppClick = onNavigateToAppDetails,
                            onScrollToTop = { scrollToTopTrigger++ },
                            updateOverlay = {
                                VersionGateOverlay(
                                    updateInfo = updateInfo,
                                    installState = installState,
                                    dismissed = updateBannerDismissed,
                                    onStartUpdate = {
                                        viewModel.updateManager.startFlexibleUpdate(updateLauncher)
                                    },
                                    onCompleteUpdate = { viewModel.updateManager.completeUpdate() },
                                    onDismiss = viewModel::dismissUpdateBanner,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding(),
                                )
                            },
                        )
                    }
                }
            }

            PermissionDialog(
                visible = showPermissionDialog,
                isPermanent = true,
                onGrantClick = { viewModel.requestUsagePermission() },
                onDismiss = { viewModel.dismissPermissionDialog() },
            )

            ScanOptionsDialog(
                visible = showScanOptions,
                onFullScan = {
                    showScanOptions = false
                    onNavigateToScan()
                },
                onRevalidate = {
                    showScanOptions = false
                    viewModel.triggerSmartRevalidate()
                },
                onDismiss = { showScanOptions = false },
            )

            RevalidateLoadingDialog(visible = isRevalidating)

            ReportIssueDialog(
                visible = showReportIssue,
                onReportBug = {
                    showReportIssue = false
                    viewModel.actionsManager.openUrl("https://github.com/r4khul/unfilter/issues")
                },
                onViewLogs = {
                    showReportIssue = false
                    onNavigateToLogs()
                },
                onExportLogs = {
                    showReportIssue = false
                    scope.launch {
                        try {
                            val zipFile = LoggingService.exportLogsZip(context)
                            val shared = viewModel.actionsManager.shareFile(
                                file = zipFile,
                                mimeType = "application/zip",
                                subject = shareLogsSubject,
                            )
                            if (!shared) {
                                snackbarHostState.showSnackbar("Failed to export logs: No share handler available")
                            }
                        } catch (e: Exception) {
                            snackbarHostState.showSnackbar("Failed to export logs: ${e.message}")
                        }
                    }
                },
                onDismiss = { showReportIssue = false },
            )
        }
    }
}

@Composable
private fun HomeMainScaffold(
    appsState: AppsState,
    filteredApps: List<DeviceApp>,
    selectedCategory: com.escapebranch.unfilter.engine.AppCategory?,
    selectedTechStack: String?,
    hasUpdateBadge: Boolean,
    showSmartScanHint: Boolean,
    showCountBadge: Boolean,
    scrollToTopTrigger: Int,
    listState: androidx.compose.foundation.lazy.LazyListState,
    snackbarHostState: SnackbarHostState,
    hazeState: dev.chrisbanes.haze.HazeState,
    iconLoader: com.escapebranch.unfilter.engine.AppIconLoader,
    onOpenScanOptions: () -> Unit,
    onDismissSmartScanHint: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onSelectCategory: (com.escapebranch.unfilter.engine.AppCategory?) -> Unit,
    onSelectTechStack: (String?) -> Unit,
    onAppClick: (DeviceApp) -> Unit,
    onScrollToTop: () -> Unit,
    updateOverlay: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val expandedHeight = HomeDimensions.expandedHeaderHeight + statusBarTop
    val collapsedHeight = HomeDimensions.collapsedHeaderHeight + statusBarTop
    val maxCollapsePx = with(density) { (expandedHeight - collapsedHeight).toPx() }

    var headerOffsetPx by remember { mutableFloatStateOf(0f) }
    var scanButtonCenterX by remember { mutableFloatStateOf(0f) }
    var screenWidthPx by remember { mutableFloatStateOf(0f) }
    var popoverBounds by remember { mutableStateOf(Rect.Zero) }

    val showBackToTop by remember {
        derivedStateOf {
            val totalScrolledPx = (-headerOffsetPx) +
                listState.firstVisibleItemIndex * with(density) { 108.dp.toPx() } +
                listState.firstVisibleItemScrollOffset
            totalScrolledPx > with(density) { 300.dp.toPx() }
        }
    }

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            kotlinx.coroutines.coroutineScope {
                launch {
                    animate(
                        initialValue = headerOffsetPx,
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 500, easing = AppMotion.EaseOutCubic),
                    ) { value, _ ->
                        headerOffsetPx = value
                    }
                }
                launch {
                    listState.animateScrollToItem(0)
                }
            }
        }
    }

    val nestedScrollConnection = remember(maxCollapsePx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                if (delta < 0) {
                    val prev = headerOffsetPx
                    val next = (prev + delta).coerceIn(-maxCollapsePx, 0f)
                    headerOffsetPx = next
                    return Offset(0f, next - prev)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val delta = available.y
                if (delta > 0) {
                    val prev = headerOffsetPx
                    val next = (prev + delta).coerceIn(-maxCollapsePx, 0f)
                    headerOffsetPx = next
                    return Offset(0f, next - prev)
                }
                return Offset.Zero
            }
        }
    }

    val collapsePercent = if (maxCollapsePx > 0f) (-headerOffsetPx / maxCollapsePx).coerceIn(0f, 1f) else 0f
    val currentHeaderHeight = expandedHeight + with(density) { headerOffsetPx.toDp() }

    val isLoading = appsState is AppsState.Loading || (appsState is AppsState.Data && appsState.apps.isEmpty())
    val totalAppCount = (appsState as? AppsState.Data)?.apps?.size ?: 0

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data -> PremiumSnackbar(data = data, isError = true) }
        },
        floatingActionButton = {
            BackToTopFab(
                isVisible = showBackToTop,
                onClick = onScrollToTop,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .onGloballyPositioned { coords -> screenWidthPx = coords.size.width.toFloat() }
                .nestedScroll(nestedScrollConnection)
                .pointerInput(showSmartScanHint) {
                    if (showSmartScanHint) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val down = event.changes.firstOrNull { it.changedToDownIgnoreConsumed() }
                                if (down != null && !popoverBounds.contains(down.position)) {
                                    onDismissSmartScanHint()
                                }
                            }
                        }
                    }
                },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState),
            ) {
                // Collapsing Top Header occupies its exact height in Column so scroll content never 2x jumps
                HomeCollapsingHeader(
                    statusBarTop = statusBarTop,
                    headerHeight = currentHeaderHeight,
                    collapsePercent = collapsePercent,
                    shrinkOffsetPx = -headerOffsetPx,
                    totalAppCount = totalAppCount,
                    isLoading = isLoading,
                    hasUpdateBadge = hasUpdateBadge,
                    selectedCategory = selectedCategory,
                    selectedTechStack = selectedTechStack,
                    onScanButtonPositioned = { centerX -> scanButtonCenterX = centerX },
                    onOpenScanOptions = onOpenScanOptions,
                    onOpenDrawer = onOpenDrawer,
                    onOpenSearch = onOpenSearch,
                    onSelectCategory = onSelectCategory,
                    onSelectTechStack = onSelectTechStack,
                )

                val bodyKey = when {
                    appsState is AppsState.Error -> "error"
                    isLoading -> "loading"
                    filteredApps.isEmpty() -> "empty"
                    else -> "data"
                }

                AnimatedContent(
                    targetState = bodyKey,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
                    label = "home_body_state",
                ) { stateKey ->
                    when (stateKey) {
                        "error" -> {
                            val errMsg = (appsState as? AppsState.Error)?.message.orEmpty()
                            Box(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.something_went_wrong_scanning) + errMsg,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.error),
                                )
                            }
                        }
                        "empty" -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(20.dp),
                            ) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillParentMaxWidth()
                                            .fillParentMaxHeight(0.75f),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                imageVector = Icons.Outlined.AppBlocking,
                                                contentDescription = null,
                                                modifier = Modifier.size(64.dp),
                                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                            )
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Text(
                                                text = stringResource(R.string.no_apps_found),
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                userScrollEnabled = !isLoading,
                                contentPadding = PaddingValues(
                                    start = 20.dp,
                                    end = 20.dp,
                                    top = 10.dp,
                                    bottom = 32.dp + navBarBottom,
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (isLoading) {
                                    items(10) {
                                        AppCardSkeleton()
                                    }
                                } else {
                                    items(filteredApps, key = { it.packageName }) { app ->
                                        AppCard(
                                            app = app,
                                            iconLoader = iconLoader,
                                            onClick = { onAppClick(app) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AppCountOverlayBadge(
                count = if (isLoading) 10 else filteredApps.size,
                isVisible = showCountBadge,
                modifier = Modifier.align(Alignment.CenterStart),
            )

            val pointerOffsetFromRight = if (screenWidthPx > 0f && scanButtonCenterX > 0f) {
                val pxOffset = (screenWidthPx - with(density) { 20.dp.toPx() }) - scanButtonCenterX
                with(density) { pxOffset.toDp() }.coerceIn(16.dp, 180.dp)
            } else {
                48.dp
            }

            SmartScanPopover(
                visible = showSmartScanHint,
                pointerOffsetFromRight = pointerOffsetFromRight,
                onTap = onOpenScanOptions,
                onDismiss = onDismissSmartScanHint,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = (statusBarTop + 40.dp).coerceAtLeast(0.dp), end = 4.dp)
                    .onGloballyPositioned { coords -> popoverBounds = coords.boundsInRoot() },
            )

            updateOverlay()
        }
    }
}

@Composable
private fun HomeCollapsingHeader(
    statusBarTop: Dp,
    headerHeight: Dp,
    collapsePercent: Float,
    shrinkOffsetPx: Float,
    totalAppCount: Int,
    isLoading: Boolean,
    hasUpdateBadge: Boolean,
    selectedCategory: com.escapebranch.unfilter.engine.AppCategory?,
    selectedTechStack: String?,
    onScanButtonPositioned: (Float) -> Unit,
    onOpenScanOptions: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onSelectCategory: (com.escapebranch.unfilter.engine.AppCategory?) -> Unit,
    onSelectTechStack: (String?) -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    val titleLogoTransition = ((collapsePercent - 0.6f) / 0.3f).coerceIn(0f, 1f)
    val statsOpacity = (1f - (collapsePercent * 3f)).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(headerHeight)
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Stats section fading up & out on scroll
        if (statsOpacity > 0.01f) {
            Column(
                modifier = Modifier
                    .padding(start = 20.dp, top = statusBarTop + 60.dp)
                    .offset { IntOffset(0, -(shrinkOffsetPx * 0.8f).roundToInt()) }
                    .alpha(statsOpacity),
            ) {
                if (isLoading) {
                    ShimmerBox(modifier = Modifier.width(110.dp).height(14.dp), cornerRadius = 4.dp)
                    Spacer(modifier = Modifier.height(6.dp))
                    ShimmerBox(modifier = Modifier.width(210.dp).height(26.dp), cornerRadius = 6.dp)
                } else {
                    Text(
                        text = stringResource(R.string.home_stats_title),
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        ),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.home_stats_count_text, totalAppCount.toString()),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }

        // Pinned Search + Tech Filter + Category Slider
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(HomeDimensions.searchBarHeight)
                        .softShadow(
                            color = Color.Black.copy(alpha = 0.03f),
                            blurRadius = 10.dp,
                            offsetY = 4.dp,
                            cornerRadius = 16.dp,
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            width = 1.5.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(16.dp),
                        )
                        .clickable(onClick = onOpenSearch)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.search_installed_apps),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                TechStackFilterButton(
                    selectedStack = selectedTechStack,
                    onSelectStack = onSelectTechStack,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            CategorySlider(
                selectedCategory = selectedCategory,
                onSelectCategory = onSelectCategory,
                isCompact = true,
                horizontalPadding = 20.dp,
            )
        }

        // Top App Bar (Title <-> Logo+Badge, ScanButton, SettingsMenu)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    MaterialTheme.colorScheme.background.copy(
                        alpha = if (collapsePercent > 0.8f) 0.90f else 0f,
                    ),
                )
                .padding(top = statusBarTop),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = stringResource(R.string.app_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier
                            .offset { IntOffset(0, (-10f * titleLogoTransition * density.density).roundToInt()) }
                            .alpha((1f - titleLogoTransition).coerceIn(0f, 1f)),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .offset { IntOffset(0, (10f * (1f - titleLogoTransition) * density.density).roundToInt()) }
                            .alpha(titleLogoTransition),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(10.dp))
                                .padding(4.dp),
                        ) {
                            AsyncImage(
                                model = if (isDark) {
                                    "file:///android_asset/icons/white-unfilter-nobg.png"
                                } else {
                                    "file:///android_asset/icons/black-unfilter-nobg.png"
                                },
                                contentDescription = stringResource(R.string.app_title),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.height(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.InstallMobile,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$totalAppCount",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        }
                    }
                }

                // Scan pill button
                Row(
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInRoot()
                            onScanButtonPositioned(pos.x + coords.size.width / 2f)
                        }
                        .softShadow(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                            blurRadius = 8.dp,
                            offsetY = 2.dp,
                            cornerRadius = 30.dp,
                            clipOutInterior = true,
                        )
                        .clip(RoundedCornerShape(30.dp))
                        .background(
                            if (isDark) Color(0xCC424242) else Color(0xCCEEEEEE),
                        )
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(30.dp),
                        )
                        .clickable(onClick = onOpenScanOptions)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Radar,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.scan),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Settings Drawer Menu button (48.dp minimum touch target, 8.dp left padding matching Flutter IconButton)
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .padding(start = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenDrawer),
                    contentAlignment = Alignment.Center,
                ) {
                    Box {
                        Box(
                            modifier = Modifier
                                .softShadow(
                                    color = Color.Black.copy(alpha = 0.02f),
                                    blurRadius = 8.dp,
                                    offsetY = 2.dp,
                                    cornerRadius = 14.dp,
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(
                                    width = 1.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .padding(11.5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = stringResource(R.string.premium_app_bar_menu_tooltip),
                                modifier = Modifier.size(22.dp),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (hasUpdateBadge) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 2.dp, y = (-2).dp)
                                    .size(12.dp)
                                    .softShadow(
                                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.2f),
                                        blurRadius = 4.dp,
                                        offsetY = 2.dp,
                                        isCircle = true,
                                    )
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.error)
                                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                            )
                        }
                    }
                }
            }
        }

        if (collapsePercent > 0.95f) {
            HorizontalDivider(
                modifier = Modifier.align(Alignment.BottomCenter),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.10f),
            )
        }
    }
}
