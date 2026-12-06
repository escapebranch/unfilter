package com.escapebranch.unfilter.feature.info

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.runtime.derivedStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.escapebranch.unfilter.BuildConfig
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.theme.AppBorderRadius
import com.escapebranch.unfilter.core.theme.AppOpacity
import com.escapebranch.unfilter.core.theme.AppSpacing
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import com.escapebranch.unfilter.core.ui.ExternalLinkTile
import com.escapebranch.unfilter.core.ui.LocalHazeState
import com.escapebranch.unfilter.core.ui.PremiumAppBar
import com.escapebranch.unfilter.core.ui.PremiumModalHeader
import com.escapebranch.unfilter.core.ui.StackVectorIcon
import com.escapebranch.unfilter.core.ui.TopShadowGradient
import com.escapebranch.unfilter.core.ui.softShadow
import com.escapebranch.unfilter.core.version.ReleaseNotesData
import com.escapebranch.unfilter.core.version.ReleaseNotesRepository
import com.escapebranch.unfilter.engine.AppActionsManager
import com.escapebranch.unfilter.engine.InAppUpdateAvailability
import com.escapebranch.unfilter.engine.InAppUpdateInfo
import com.escapebranch.unfilter.engine.UpdateManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class AboutUiState(
    val versionName: String = BuildConfig.VERSION_NAME,
    val updateInfo: InAppUpdateInfo = InAppUpdateInfo(),
    val releaseNotes: ReleaseNotesData? = null,
    val isLoadingNotes: Boolean = false,
)

@HiltViewModel
class ExternalActionsViewModel @Inject constructor(
    val actionsManager: AppActionsManager,
) : ViewModel()

@HiltViewModel
class AboutViewModel @Inject constructor(
    val actionsManager: AppActionsManager,
    private val updateManager: UpdateManager,
    private val releaseNotesRepository: ReleaseNotesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AboutUiState())
    val uiState: StateFlow<AboutUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val info = updateManager.checkForUpdate()
            _uiState.update { it.copy(updateInfo = info) }
        }
        loadReleaseNotes()
    }

    fun loadReleaseNotes(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingNotes = true) }
            val notes = releaseNotesRepository.loadReleaseNotes(forceRefresh)
            _uiState.update { it.copy(releaseNotes = notes, isLoadingNotes = false) }
        }
    }

    fun triggerPlayUpdate(
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        onResult: (started: Boolean, error: String?) -> Unit = { _, _ -> },
    ) {
        updateManager.startFlexibleUpdate(launcher, onResult)
    }
}

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onNavigateToHowItWorks: () -> Unit,
    viewModel: AboutViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isDark = LocalIsDarkTheme.current
    val listState = rememberLazyListState()
    val isScrolling by remember { derivedStateOf { listState.isScrollInProgress } }
    val updateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { }

    var showReleaseNotes by remember { mutableStateOf(false) }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topBarClearance = statusTop + 62.dp

    val isUpdateAvailable = uiState.updateInfo.availability == InAppUpdateAvailability.AVAILABLE
    val isPlayUpdateReady = uiState.updateInfo.availability == InAppUpdateAvailability.AVAILABLE &&
        uiState.updateInfo.isFlexibleUpdateAllowed
    val showBanner = isUpdateAvailable ||
        (uiState.releaseNotes != null && uiState.releaseNotes?.isUpdateAvailable != true)
    val hazeState = rememberHazeState()

    CompositionLocalProvider(LocalHazeState provides hazeState) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().hazeSource(state = hazeState),
            contentPadding = PaddingValues(
                top = topBarClearance + 12.dp,
                bottom = navBottom + 12.dp,
                start = 24.dp,
                end = 24.dp,
            ),
        ) {
            item(key = "hero") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .softShadow(
                                color = Color.Black.copy(alpha = if (isDark) 0.20f else 0.05f),
                                blurRadius = 20.dp,
                                offsetY = 8.dp,
                                cornerRadius = 20.dp,
                            )
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                RoundedCornerShape(20.dp),
                            )
                            .padding(12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        AsyncImage(
                            model = if (isDark) {
                                "file:///android_asset/icons/white-unfilter-nobg.png"
                            } else {
                                "file:///android_asset/icons/black-unfilter-nobg.png"
                            },
                            contentDescription = "UnFilter",
                            modifier = Modifier.size(48.dp),
                            contentScale = ContentScale.Fit,
                        )
                    }
                    Spacer(modifier = Modifier.width(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "UnFilter",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp,
                                lineHeight = 1.1.em,
                            ),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                    RoundedCornerShape(12.dp),
                                )
                                .clickable { showReleaseNotes = true }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "v${uiState.versionName}${if (isUpdateAvailable) " • Update" else " • Stable"}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            if (showBanner) {
                item(key = "update_banner") {
                    val notes = uiState.releaseNotes
                    UpdateBannerCard(
                        version = notes?.latestVersion?.substringBefore('+') ?: uiState.versionName,
                        featureCount = notes?.features?.size ?: 0,
                        fixCount = notes?.fixes?.size ?: 0,
                        isUpdateAvailable = isUpdateAvailable,
                        onClick = { showReleaseNotes = true },
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            item(key = "description") {
                Text(
                    text = "Built for developers, tinkerers, and anyone who likes knowing what the apps they use are made of. UnFilter turns installed apps into a fun little dossier of frameworks, libraries, and device clues.",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        lineHeight = 1.6.em,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                )
                Spacer(modifier = Modifier.height(32.dp))
            }

            item(key = "how_it_works_card") {
                val cardShape = RoundedCornerShape(24.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .softShadow(
                            color = Color.Black.copy(alpha = if (isDark) 0.30f else 0.05f),
                            blurRadius = 15.dp,
                            offsetY = 5.dp,
                            cornerRadius = 24.dp,
                        )
                        .clip(cardShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            cardShape,
                        )
                        .clickable(onClick = onNavigateToHowItWorks)
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                            .padding(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.how_it_works_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                            ),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "See how the app turns clues into useful dev insight",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.height(32.dp))
            }

            item(key = "credits") {
                SectionMicroHeader("CREDITS")
                Spacer(modifier = Modifier.height(16.dp))
                AboutInfoRow("Developer", "Rakhul")
                AboutInfoRow("License", "GPLv3 Open Source")
                Spacer(modifier = Modifier.height(32.dp))
            }

            item(key = "connect") {
                SectionMicroHeader("CONNECT")
                Spacer(modifier = Modifier.height(16.dp))
                ExternalLinkTile("Twitter", "@r4khul", "https://twitter.com/r4khul", viewModel.actionsManager)
                ExternalLinkTile("GitHub", "r4khul", "https://github.com/r4khul", viewModel.actionsManager)
                ExternalLinkTile("LinkedIn", "rakhul", "https://linkedin.com/in/rakhul", viewModel.actionsManager)
                Spacer(modifier = Modifier.height(16.dp))
            }

            item(key = "github_cta") {
                GithubCtaCard(actionsManager = viewModel.actionsManager)
                Spacer(modifier = Modifier.height(48.dp))
            }

            item(key = "copyright") {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "© 2026 UNFILTER",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        ),
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        TopShadowGradient()

        PremiumAppBar(
            title = "About",
            onBack = onBack,
            isScrolling = isScrolling,
        )
    }
    }

    if (showReleaseNotes) {
        ReleaseNotesBottomSheet(
            notes = uiState.releaseNotes,
            isLoading = uiState.isLoadingNotes,
            isPlayUpdateAvailable = isPlayUpdateReady,
            onRefresh = { viewModel.loadReleaseNotes(forceRefresh = true) },
            onDownload = { url -> viewModel.actionsManager.openUrl(url) },
            onPlayUpdate = { onComplete ->
                viewModel.triggerPlayUpdate(updateLauncher) { started, _ ->
                    onComplete(started)
                }
            },
            onDismiss = { showReleaseNotes = false },
        )
    }
}

@Composable
private fun SectionMicroHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.5.sp,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
        ),
    )
}

@Composable
private fun AboutInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                fontWeight = FontWeight.Medium,
            ),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            ),
        )
    }
}

@Composable
private fun UpdateBannerCard(
    version: String,
    featureCount: Int,
    fixCount: Int,
    isUpdateAvailable: Boolean,
    onClick: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(AppBorderRadius.xl)
    val borderColor = if (isUpdateAvailable) {
        MaterialTheme.colorScheme.primary.copy(alpha = AppOpacity.MEDIUM)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = AppOpacity.MEDIUM_HIGH)
    }
    val shadowColor = if (isUpdateAvailable) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.12f else 0.06f)
    } else {
        Color.Black.copy(alpha = if (isDark) 0.20f else 0.04f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .softShadow(
                color = shadowColor,
                blurRadius = 20.dp,
                offsetY = 6.dp,
                cornerRadius = AppBorderRadius.xl,
            )
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(AppSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(AppBorderRadius.md))
                .background(
                    if (isUpdateAvailable) {
                        MaterialTheme.colorScheme.primary.copy(alpha = AppOpacity.LIGHT)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isUpdateAvailable) {
                    Icons.Rounded.SystemUpdateAlt
                } else {
                    Icons.Outlined.NewReleases
                },
                contentDescription = null,
                tint = if (isUpdateAvailable) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(AppSpacing.standard))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isUpdateAvailable) "Update Available" else "What's New",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp,
                    ),
                )
                if (version.isNotBlank()) {
                    Spacer(modifier = Modifier.width(AppSpacing.sm))
                    Text(
                        text = "v$version",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.3.sp,
                            fontFamily = FontFamily.Monospace,
                            color = if (isUpdateAvailable) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(AppBorderRadius.sm))
                            .background(
                                if (isUpdateAvailable) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = AppOpacity.LIGHT)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f)
                                },
                            )
                            .padding(horizontal = AppSpacing.sm, vertical = 2.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            val changeCount = featureCount + fixCount
            Text(
                text = when {
                    isUpdateAvailable && changeCount > 0 ->
                        "$featureCount new features · $fixCount fixes — tap to update"
                    isUpdateAvailable -> "A new update is available — tap to update"
                    changeCount > 0 -> "$changeCount ${if (changeCount == 1) "change" else "changes"} in this release"
                    else -> "See the latest release notes"
                },
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = androidx.compose.ui.unit.TextUnit(1.4f, androidx.compose.ui.unit.TextUnitType.Em),
                ),
            )
        }
        Spacer(modifier = Modifier.width(AppSpacing.sm))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = AppOpacity.HALF),
        )
    }
}

@Composable
fun GithubCtaCard(
    actionsManager: AppActionsManager,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(24.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp)
            .softShadow(
                color = Color.Black.copy(alpha = if (isDark) 0.30f else 0.05f),
                blurRadius = 16.dp,
                offsetY = 8.dp,
                cornerRadius = 24.dp,
            )
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), shape)
            .clickable { actionsManager.openUrl("https://github.com/r4khul/unfilter") }
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(if (isDark) Color(0xFF161B22) else Color(0xFFF6F8FA))
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            StackVectorIcon(
                assetPath = "file:///android_asset/vectors/icon_github.svg",
                contentDescription = "GitHub",
                modifier = Modifier.size(24.dp),
                tint = if (isDark) Color.White else Color.Black,
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.github_cta_title),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                ),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.github_cta_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                ),
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReleaseNotesBottomSheet(
    notes: ReleaseNotesData?,
    isLoading: Boolean,
    isPlayUpdateAvailable: Boolean,
    onRefresh: () -> Unit,
    onDownload: (String) -> Unit,
    onPlayUpdate: (onComplete: (Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(0.dp),
        dragHandle = null,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            PremiumModalHeader(
                title = "What's New",
                icon = Icons.Outlined.NewReleases,
                onClose = onDismiss,
            )
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = AppOpacity.HIGH),
                            )
                            Spacer(modifier = Modifier.height(AppSpacing.standard))
                            Text(
                                text = "Fetching release notes...",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
                notes == null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AppSpacing.xl, vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Could not load release notes",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Check your connection and try again.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            ),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        TextButton(onClick = onRefresh) {
                            Text(
                                text = stringResource(R.string.retry_label),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
                else -> {
                    val versionShort = notes.latestVersion.substringBefore('+')
                    val updateAvail = isPlayUpdateAvailable || notes.isUpdateAvailable
                    val greenColor = Color(0xFF4CAF50)
                    val pillColor = if (updateAvail) MaterialTheme.colorScheme.primary else greenColor
                    val pillTextColor = if (updateAvail) {
                        MaterialTheme.colorScheme.primary
                    } else if (isDark) {
                        Color(0xFF69F0AE)
                    } else {
                        Color(0xFF388E3C)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(
                                start = AppSpacing.xl,
                                end = AppSpacing.xl,
                                top = AppSpacing.lg,
                                bottom = AppSpacing.xl + 16.dp,
                            ),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (updateAvail) {
                                        "Version $versionShort is available"
                                    } else {
                                        "You're on the latest version"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.3).sp,
                                    ),
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (updateAvail) {
                                        "Update to get the latest improvements"
                                    } else {
                                        "v$versionShort — all up to date"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                            Spacer(modifier = Modifier.width(AppSpacing.md))
                            Text(
                                text = if (updateAvail) "UPDATE" else "LATEST",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.2.sp,
                                    fontSize = 10.sp,
                                    color = pillTextColor,
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(AppBorderRadius.circular))
                                    .background(pillColor.copy(alpha = AppOpacity.LIGHT))
                                    .border(
                                        1.dp,
                                        pillColor.copy(alpha = AppOpacity.MEDIUM),
                                        RoundedCornerShape(AppBorderRadius.circular),
                                    )
                                    .padding(horizontal = AppSpacing.md, vertical = 5.dp),
                            )
                        }

                        if (notes.releaseNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(AppSpacing.lg))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(AppBorderRadius.standard))
                                    .background(
                                        if (isDark) {
                                            Color.White.copy(alpha = AppOpacity.SUBTLE)
                                        } else {
                                            Color.Black.copy(alpha = AppOpacity.VERY_SUBTLE)
                                        },
                                    )
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = AppOpacity.LIGHT),
                                        RoundedCornerShape(AppBorderRadius.standard),
                                    )
                                    .padding(AppSpacing.standard),
                            ) {
                                Text(
                                    text = notes.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = AppOpacity.VERY_HIGH),
                                        lineHeight = 1.6.em,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                    ),
                                )
                            }
                        }

                        if (notes.features.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(AppSpacing.xxl))
                            ChangelogSection(
                                label = "NEW FEATURES",
                                isFeature = true,
                                items = notes.features,
                            )
                        }

                        if (notes.fixes.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(AppSpacing.xl))
                            ChangelogSection(
                                label = "BUG FIXES",
                                isFeature = false,
                                items = notes.fixes,
                            )
                        }

                        Spacer(modifier = Modifier.height(AppSpacing.xxl))

                        if (isPlayUpdateAvailable) {
                            var isStartingPlayUpdate by remember { mutableStateOf(false) }
                            Button(
                                onClick = {
                                    isStartingPlayUpdate = true
                                    onPlayUpdate { started ->
                                        isStartingPlayUpdate = false
                                        if (started) onDismiss()
                                    }
                                },
                                enabled = !isStartingPlayUpdate,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                shape = RoundedCornerShape(AppBorderRadius.standard),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.50f),
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            ) {
                                if (isStartingPlayUpdate) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                } else {
                                    Text(
                                        text = "Update Now",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.2.sp,
                                        ),
                                    )
                                }
                            }
                        } else if (updateAvail && notes.bestDownloadUrl().isNotBlank()) {
                            Button(
                                onClick = { onDownload(notes.bestDownloadUrl()) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                shape = RoundedCornerShape(AppBorderRadius.standard),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            ) {
                                Text(
                                    text = "Download Update",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.2.sp,
                                    ),
                                )
                            }
                            if (notes.releasePageUrl.isNotBlank()) {
                                Spacer(modifier = Modifier.height(AppSpacing.md))
                                ReleaseGithubButton(
                                    label = "View on GitHub",
                                    onClick = { onDownload(notes.releasePageUrl) },
                                )
                            }
                        } else if (notes.releasePageUrl.isNotBlank() || notes.bestDownloadUrl().isNotBlank()) {
                            ReleaseGithubButton(
                                label = "View on GitHub",
                                onClick = {
                                    onDownload(notes.releasePageUrl.ifBlank { notes.bestDownloadUrl() })
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangelogSection(
    label: String,
    isFeature: Boolean,
    items: List<String>,
) {
    val isDark = LocalIsDarkTheme.current
    val labelColor = if (isFeature) {
        MaterialTheme.colorScheme.primary.copy(alpha = AppOpacity.HIGH)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = AppOpacity.HALF)
    }
    val dotColor = if (isFeature) {
        MaterialTheme.colorScheme.primary
    } else if (isDark) {
        Color.White.copy(alpha = 0.54f)
    } else {
        Color.Black.copy(alpha = 0.45f)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isFeature) Icons.Rounded.AutoAwesome else Icons.Outlined.BugReport,
                contentDescription = null,
                tint = labelColor,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(AppSpacing.xs))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.5.sp,
                    fontSize = 11.sp,
                    color = labelColor,
                ),
            )
        }
        Spacer(modifier = Modifier.height(AppSpacing.standard))
        items.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = AppSpacing.md),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 7.dp)
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
                Spacer(modifier = Modifier.width(AppSpacing.md))
                Text(
                    text = item,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = AppOpacity.VERY_HIGH),
                        lineHeight = 1.5.em,
                    ),
                )
            }
        }
    }
}

@Composable
private fun ReleaseGithubButton(
    label: String,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(AppBorderRadius.standard),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = AppOpacity.MEDIUM_HIGH),
        ),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = AppOpacity.VERY_HIGH),
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = AppOpacity.VERY_HIGH),
                letterSpacing = 0.2.sp,
            ),
        )
    }
}
