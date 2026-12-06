package com.escapebranch.unfilter.feature.info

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Commit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.ForkRight
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.runtime.derivedStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import com.escapebranch.unfilter.core.ui.LocalHazeState
import com.escapebranch.unfilter.core.ui.PremiumAppBar
import com.escapebranch.unfilter.core.ui.ShimmerBox
import com.escapebranch.unfilter.core.ui.TopShadowGradient
import com.escapebranch.unfilter.core.ui.softShadow
import com.escapebranch.unfilter.engine.AppActionsManager
import com.escapebranch.unfilter.feature.home.data.Contributor
import com.escapebranch.unfilter.feature.home.data.HomeCommunityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject

@Immutable
@Serializable
data class SponsorProfile(
    val login: String,
    val name: String = "",
    val avatarUrl: String,
    val profileUrl: String,
)

@Immutable
data class CommunityUiState<T>(
    val isLoading: Boolean = true,
    val items: List<T> = emptyList(),
    val hasError: Boolean = false,
)

@HiltViewModel
class CommunityViewModel @Inject constructor(
    private val communityRepository: HomeCommunityRepository,
    val actionsManager: AppActionsManager,
    private val okHttpClient: OkHttpClient,
    private val json: Json,
) : ViewModel() {

    companion object {
        private val PUBLIC_SPONSOR_USERNAMES = emptyList<String>()
    }

    private val _contributorsState = MutableStateFlow<CommunityUiState<Contributor>>(CommunityUiState())
    val contributorsState: StateFlow<CommunityUiState<Contributor>> = _contributorsState.asStateFlow()

    private val _sponsorsState = MutableStateFlow<CommunityUiState<SponsorProfile>>(CommunityUiState())
    val sponsorsState: StateFlow<CommunityUiState<SponsorProfile>> = _sponsorsState.asStateFlow()

    init {
        loadContributors()
        loadSponsors()
    }

    fun loadContributors() {
        viewModelScope.launch {
            _contributorsState.update { it.copy(isLoading = true, hasError = false) }
            val result = communityRepository.fetchContributorsResult()
            result.fold(
                onSuccess = { list ->
                    _contributorsState.update { CommunityUiState(isLoading = false, items = list, hasError = false) }
                },
                onFailure = {
                    _contributorsState.update { it.copy(isLoading = false, hasError = true) }
                },
            )
        }
    }

    fun loadSponsors() {
        viewModelScope.launch {
            if (PUBLIC_SPONSOR_USERNAMES.isEmpty()) {
                _sponsorsState.value = CommunityUiState(isLoading = false, items = emptyList(), hasError = false)
                return@launch
            }
            _sponsorsState.update { it.copy(isLoading = true, hasError = false) }
            var anyFailed = false
            val loaded = withContext(Dispatchers.IO) {
                PUBLIC_SPONSOR_USERNAMES.mapNotNull { username ->
                    try {
                        val req = Request.Builder().url("https://api.github.com/users/$username").build()
                        okHttpClient.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) {
                                anyFailed = true
                                return@use null
                            }
                            val body = resp.body?.string().orEmpty()
                            val parsed = json.decodeFromString<Map<String, kotlinx.serialization.json.JsonElement>>(body)
                            val login = parsed["login"]?.toString()?.trim('"').orEmpty()
                            val avatar = parsed["avatar_url"]?.toString()?.trim('"').orEmpty()
                            val html = parsed["html_url"]?.toString()?.trim('"').orEmpty()
                            val displayName = parsed["name"]?.toString()?.trim('"')?.takeIf { it != "null" && it.isNotBlank() } ?: login
                            if (login.isNotEmpty() && avatar.isNotEmpty() && html.isNotEmpty()) {
                                SponsorProfile(login = login, name = displayName, avatarUrl = avatar, profileUrl = html)
                            } else {
                                null
                            }
                        }
                    } catch (_: Exception) {
                        anyFailed = true
                        null
                    }
                }.sortedBy { it.login.lowercase() }
            }
            _sponsorsState.value = CommunityUiState(
                isLoading = false,
                items = loaded,
                hasError = anyFailed && loaded.isEmpty(),
            )
        }
    }
}

@Composable
fun ContributorsScreen(
    onBack: () -> Unit,
    viewModel: CommunityViewModel = hiltViewModel(),
) {
    val state by viewModel.contributorsState.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()
    val isScrolling by remember { derivedStateOf { gridState.isScrollInProgress } }

    val widthDp = LocalConfiguration.current.screenWidthDp
    val columns = when {
        widthDp >= 940 -> 4
        widthDp >= 680 -> 3
        else -> 2
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topBarClearance = statusTop + 62.dp

    val count = state.items.size
    val ctaSubtitle = when {
        count == 0 -> stringResource(R.string.contribute_be_first)
        count == 1 -> stringResource(R.string.contribute_be_first_external)
        else -> stringResource(R.string.contribute_nth, count + 1)
    }

    val hazeState = rememberHazeState()
    CompositionLocalProvider(LocalHazeState provides hazeState) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize().hazeSource(state = hazeState),
            contentPadding = PaddingValues(
                top = topBarClearance + 12.dp,
                bottom = navBottom + 28.dp,
                start = 20.dp,
                end = 20.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "header") {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.contributors_header),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.8).sp,
                                lineHeight = 32.sp,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        if (state.items.isNotEmpty()) {
                            val top2 = state.items.take(2)
                            Box(modifier = Modifier.height(56.dp).width(if (top2.size > 1) 78.dp else 56.dp)) {
                                top2.forEachIndexed { idx, c ->
                                    AsyncImage(
                                        model = c.avatarUrl,
                                        contentDescription = c.login,
                                        modifier = Modifier
                                            .offset(x = (idx * 22).dp)
                                            .size(56.dp)
                                            .softShadow(
                                                color = Color.Black.copy(alpha = 0.14f),
                                                blurRadius = 10.dp,
                                                offsetY = 3.dp,
                                                isCircle = true,
                                            )
                                            .clip(CircleShape)
                                            .border(3.dp, MaterialTheme.colorScheme.background, CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                        contentScale = ContentScale.Crop,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.contributors_intro),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                            lineHeight = androidx.compose.ui.unit.TextUnit(1.45f, androidx.compose.ui.unit.TextUnitType.Em),
                        ),
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.42f))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.People,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.contributors_count, count),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))

                    // Contribute CTA Banner (2-row Flutter layout)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .softShadow(
                                color = Color(0xFF4F46E5).copy(alpha = 0.35f),
                                blurRadius = 15.dp,
                                offsetY = 6.dp,
                                cornerRadius = 20.dp,
                            )
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF6366F1), Color(0xFF4F46E5)),
                                ),
                            )
                            .clickable { viewModel.actionsManager.openUrl("https://github.com/r4khul/unfilter") }
                            .padding(16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.25f),
                                                Color.White.copy(alpha = 0.10f),
                                            ),
                                        ),
                                    )
                                    .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Code, contentDescription = null, tint = Color.White)
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.contribute_now),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                    ),
                                )
                                Text(
                                    text = stringResource(R.string.contribute_subtitle),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Color.White.copy(alpha = 0.85f),
                                    ),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.ArrowOutward,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ForkRight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = ctaSubtitle,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = Color.White.copy(alpha = 0.90f),
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(34.dp))
                }
            }

            when {
                state.isLoading -> {
                    items(4) {
                        Box(
                            modifier = Modifier
                                .height(180.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(18.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp,
                            )
                        }
                    }
                }
                state.hasError -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        CommunityErrorCard(
                            title = stringResource(R.string.contributors_error_title),
                            subtitle = stringResource(R.string.contributors_error_subtitle),
                            actionLabel = stringResource(R.string.view_on_github),
                            onAction = { viewModel.actionsManager.openUrl("https://github.com/r4khul/unfilter") },
                        )
                    }
                }
                state.items.isEmpty() -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        CommunityEmptyCard(
                            title = stringResource(R.string.contributors_empty_title),
                            subtitle = stringResource(R.string.contributors_empty_subtitle),
                        )
                    }
                }
                else -> {
                    items(state.items, key = { it.login }) { contributor ->
                        val isDark = LocalIsDarkTheme.current
                        val tileShape = RoundedCornerShape(18.dp)
                        Column(
                            modifier = Modifier
                                .height(180.dp)
                                .softShadow(
                                    color = Color.Black.copy(alpha = 0.04f),
                                    blurRadius = 8.dp,
                                    offsetY = 3.dp,
                                    cornerRadius = 18.dp,
                                )
                                .clip(tileShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f),
                                    tileShape,
                                )
                                .clickable { viewModel.actionsManager.openUrl(contributor.profileUrl) }
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            AsyncImage(
                                model = contributor.avatarUrl,
                                contentDescription = contributor.login,
                                modifier = Modifier
                                    .size(72.dp)
                                    .softShadow(
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                        blurRadius = 12.dp,
                                        offsetY = 4.dp,
                                        isCircle = true,
                                    )
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                contentScale = ContentScale.Crop,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = contributor.login,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Commit,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${contributor.contributions}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        TopShadowGradient()

        PremiumAppBar(
            title = stringResource(R.string.contributors_title),
            onBack = onBack,
            isScrolling = isScrolling,
        )
    }
    }
}

@Composable
fun SponsorsScreen(
    onBack: () -> Unit,
    viewModel: CommunityViewModel = hiltViewModel(),
) {
    val state by viewModel.sponsorsState.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()
    val isScrolling by remember { derivedStateOf { gridState.isScrollInProgress } }

    val widthDp = LocalConfiguration.current.screenWidthDp
    val columns = when {
        widthDp >= 940 -> 4
        widthDp >= 680 -> 3
        else -> 2
    }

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
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize().hazeSource(state = hazeState),
            contentPadding = PaddingValues(
                top = topBarClearance + 12.dp,
                bottom = navBottom + 28.dp,
                start = 20.dp,
                end = 20.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "header") {
                Column {
                    Text(
                        text = stringResource(R.string.sponsors_header),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.8).sp,
                            lineHeight = 32.sp,
                        ),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.sponsors_intro),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                            lineHeight = androidx.compose.ui.unit.TextUnit(1.45f, androidx.compose.ui.unit.TextUnitType.Em),
                        ),
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.sponsors_count, state.items.size),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.42f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFFF58CCB), Color(0xFFDB61A2)),
                                ),
                            )
                            .clickable { viewModel.actionsManager.openUrl("https://github.com/sponsors/r4khul") }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.sponsors_become),
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        Icon(Icons.Rounded.ArrowOutward, contentDescription = null, tint = Color.White)
                    }
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }

            when {
                state.isLoading -> {
                    items(4) {
                        Box(
                            modifier = Modifier
                                .height(206.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                    RoundedCornerShape(18.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                state.hasError -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        CommunityErrorCard(
                            title = stringResource(R.string.sponsors_error_title),
                            subtitle = stringResource(R.string.sponsors_error_subtitle),
                            actionLabel = stringResource(R.string.sponsors_open_git_hub),
                            onAction = { viewModel.actionsManager.openUrl("https://github.com/sponsors/r4khul") },
                        )
                    }
                }
                state.items.isEmpty() -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.sponsors_empty_title),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                ),
                            )
                        }
                    }
                }
                else -> {
                    items(state.items, key = { it.login }) { sponsor ->
                        val tileShape = RoundedCornerShape(18.dp)
                        Column(
                            modifier = Modifier
                                .height(206.dp)
                                .softShadow(
                                    color = Color.Black.copy(alpha = 0.06f),
                                    blurRadius = 12.dp,
                                    offsetY = 4.dp,
                                    cornerRadius = 18.dp,
                                )
                                .clip(tileShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                    tileShape,
                                )
                                .clickable { viewModel.actionsManager.openUrl(sponsor.profileUrl) }
                                .padding(14.dp),
                            horizontalAlignment = Alignment.Start,
                        ) {
                            AsyncImage(
                                model = sponsor.avatarUrl,
                                contentDescription = sponsor.login,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                contentScale = ContentScale.Crop,
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = sponsor.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "@${sponsor.login}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.common_view_profile),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        TopShadowGradient()

        PremiumAppBar(
            title = stringResource(R.string.sponsors_title),
            onBack = onBack,
            isScrolling = isScrolling,
        )
    }
    }
}

@Composable
private fun CommunityEmptyCard(title: String, subtitle: String) {
    val cardShape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp)
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), cardShape)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.People,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(48.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CommunityErrorCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(18.dp),
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = onAction,
            shape = com.escapebranch.unfilter.core.theme.UnfilterButtonStyle.shape,
            border = com.escapebranch.unfilter.core.theme.UnfilterButtonStyle.outlinedBorder(
                MaterialTheme.colorScheme.onSurface,
            ),
            contentPadding = com.escapebranch.unfilter.core.theme.UnfilterButtonStyle.contentPadding,
        ) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = actionLabel,
                style = com.escapebranch.unfilter.core.theme.UnfilterButtonStyle.textStyle,
            )
        }
    }
}
