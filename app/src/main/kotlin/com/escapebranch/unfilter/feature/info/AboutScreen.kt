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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.escapebranch.unfilter.BuildConfig
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import com.escapebranch.unfilter.core.ui.ExternalLinkTile
import com.escapebranch.unfilter.core.ui.PremiumAppBar
import com.escapebranch.unfilter.core.ui.TopShadowGradient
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

    fun triggerPlayUpdate(launcher: ActivityResultLauncher<IntentSenderRequest>) {
        updateManager.startFlexibleUpdate(launcher)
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
    val topBarClearance = statusTop + 66.dp

    val isUpdateAvailable = uiState.updateInfo.availability == InAppUpdateAvailability.AVAILABLE ||
        uiState.releaseNotes?.isUpdateAvailable == true

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = topBarClearance + 12.dp,
                bottom = navBottom + 32.dp,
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
                    Column {
                        Text(
                            text = "UnFilter",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp,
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

            if (isUpdateAvailable || uiState.releaseNotes != null) {
                item(key = "update_banner") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                RoundedCornerShape(20.dp),
                            )
                            .clickable { showReleaseNotes = true }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NewReleases,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isUpdateAvailable) {
                                    "Update Available (${uiState.releaseNotes?.latestVersion ?: "New"})"
                                } else {
                                    "Release Notes (${uiState.releaseNotes?.latestVersion ?: "v${uiState.versionName}"})"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "Tap to view changelog & release notes",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            item(key = "description") {
                Text(
                    text = "Built for developers, tinkerers, and anyone who likes knowing what the apps they use are made of. UnFilter turns installed apps into a fun little dossier of frameworks, libraries, and device clues.",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        lineHeight = 25.sp,
                    ),
                )
                Spacer(modifier = Modifier.height(32.dp))
            }

            item(key = "how_it_works_card") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            RoundedCornerShape(24.dp),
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
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.how_it_works_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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
                Spacer(modifier = Modifier.height(16.dp))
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
                Spacer(modifier = Modifier.height(40.dp))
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
            }
        }

        TopShadowGradient()

        PremiumAppBar(
            title = "About",
            onBack = onBack,
            isScrolling = isScrolling,
        )
    }

    if (showReleaseNotes) {
        ReleaseNotesBottomSheet(
            notes = uiState.releaseNotes,
            isLoading = uiState.isLoadingNotes,
            isPlayUpdateAvailable = uiState.updateInfo.availability == InAppUpdateAvailability.AVAILABLE,
            onRefresh = { viewModel.loadReleaseNotes(forceRefresh = true) },
            onDownload = { url -> viewModel.actionsManager.openUrl(url) },
            onPlayUpdate = { viewModel.triggerPlayUpdate(updateLauncher) },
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
fun GithubCtaCard(
    actionsManager: AppActionsManager,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(24.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(Color(0xFF1A1A1A), Color(0xFF0E0E0E))
                    } else {
                        listOf(Color(0xFFF6F6F6), Color(0xFFECECEC))
                    },
                ),
            )
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), shape)
            .clickable { actionsManager.openUrl("https://github.com/r4khul/unfilter") }
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Code,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Open Source on GitHub",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Star the repository, fork, or contribute",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
        Icon(
            imageVector = Icons.Rounded.Star,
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
    onPlayUpdate: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Release Notes",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
                notes == null -> {
                    Text(
                        text = "Unable to load release notes right now.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(onClick = onRefresh) {
                        Text(stringResource(R.string.retry_label))
                    }
                }
                else -> {
                    Text(
                        text = "Latest: ${notes.latestVersion}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    if (notes.releaseNotes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = notes.releaseNotes,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (notes.features.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("What's New", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Spacer(modifier = Modifier.height(6.dp))
                        notes.features.forEach { feat ->
                            Text("• $feat", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
                        }
                    }
                    if (notes.fixes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Fixes", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Spacer(modifier = Modifier.height(6.dp))
                        notes.fixes.forEach { fix ->
                            Text("• $fix", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    Spacer(modifier = Modifier.height(16.dp))
                    if (isPlayUpdateAvailable) {
                        Button(
                            onClick = onPlayUpdate,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Update via Play Store")
                        }
                    } else if (notes.bestDownloadUrl().isNotBlank()) {
                        OutlinedButton(
                            onClick = { onDownload(notes.bestDownloadUrl()) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("View Release Page")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
