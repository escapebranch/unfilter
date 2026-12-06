package com.escapebranch.unfilter.feature.info

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SubdirectoryArrowLeft
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.preferences.UserPreferencesRepository
import com.escapebranch.unfilter.core.theme.AppColors
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import com.escapebranch.unfilter.core.ui.LocalHazeState
import com.escapebranch.unfilter.core.ui.PremiumAppBar
import com.escapebranch.unfilter.core.ui.PremiumModalHeader
import com.escapebranch.unfilter.core.ui.TopShadowGradient
import com.escapebranch.unfilter.engine.AppActionsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

@Immutable
data class DeeplinkUiState(
    val fullUrlInput: String = "",
    val scheme: String = "",
    val host: String = "",
    val path: String = "",
    val query: String = "",
    val fragment: String = "",
    val parsedUri: Uri? = null,
    val canLaunch: Boolean? = null,
    val didLaunch: Boolean? = null,
    val statusMessage: String = "",
    val recentLinks: List<String> = emptyList(),
)

@HiltViewModel
class DeeplinkTesterViewModel @Inject constructor(
    private val actionsManager: AppActionsManager,
    private val preferences: UserPreferencesRepository,
    private val json: Json,
) : ViewModel() {

    companion object {
        private val RECENT_LINKS_KEY = stringPreferencesKey("deeplink_recent_history_v1")
        private const val MAX_HISTORY = 6
    }

    private val _uiState = MutableStateFlow(DeeplinkUiState())
    val uiState: StateFlow<DeeplinkUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val raw = preferences.get(RECENT_LINKS_KEY)
            if (!raw.isNullOrBlank()) {
                try {
                    val saved = json.decodeFromString<List<String>>(raw)
                    _uiState.update { it.copy(recentLinks = saved) }
                } catch (_: Exception) {
                }
            }
        }
    }

    fun onFullUrlChanged(value: String) {
        _uiState.update { it.copy(fullUrlInput = value) }
    }

    fun parseFullUrl(raw: String) {
        val parsed = parseDeeplinkComponents(raw) ?: return
        _uiState.update {
            it.copy(
                fullUrlInput = "",
                scheme = parsed.scheme,
                host = parsed.host,
                path = parsed.path,
                query = parsed.query,
                fragment = parsed.fragment,
            )
        }
    }

    fun updateScheme(v: String) = _uiState.update { it.copy(scheme = v) }
    fun updateHost(v: String) = _uiState.update { it.copy(host = v) }
    fun updatePath(v: String) = _uiState.update { it.copy(path = v) }
    fun updateQuery(v: String) = _uiState.update { it.copy(query = v) }
    fun updateFragment(v: String) = _uiState.update { it.copy(fragment = v) }

    fun clearAll(initialStatus: String) {
        _uiState.update {
            DeeplinkUiState(
                statusMessage = initialStatus,
                recentLinks = it.recentLinks,
            )
        }
    }

    fun buildPreviewUrl(state: DeeplinkUiState = _uiState.value): String {
        val scheme = state.scheme.trim()
        val host = state.host.trim()
        val path = state.path.trim()
        val query = state.query.trim()
        val fragment = state.fragment.trim()
        if (scheme.isEmpty()) return ""

        return try {
            if (host.isEmpty()) {
                // Opaque URI like mailto:user@example.com or tel:+12345
                val opaquePath = path.trimStart('/')
                val ssp = buildString {
                    append(opaquePath)
                    if (query.isNotEmpty()) append('?').append(query)
                }
                val builder = Uri.Builder().scheme(scheme)
                if (ssp.isNotEmpty()) builder.encodedOpaquePart(ssp)
                if (fragment.isNotEmpty()) builder.fragment(fragment)
                builder.build().toString()
            } else {
                val cleanPath = if (path.isEmpty()) "" else if (path.startsWith("/")) path else "/$path"
                Uri.Builder()
                    .scheme(scheme)
                    .authority(host)
                    .path(cleanPath.ifEmpty { null })
                    .encodedQuery(query.ifEmpty { null })
                    .encodedFragment(fragment.ifEmpty { null })
                    .build()
                    .toString()
            }
        } catch (_: Exception) {
            ""
        }
    }

    fun testDeeplink(
        enterSchemeError: String,
        invalidError: String,
        canHandleMsg: String,
        noHandlerMsg: String,
        launchedSuccessMsg: String,
        launchFailedRecognizedMsg: String,
        launchFailedMsg: String,
    ) {
        val url = buildPreviewUrl()
        if (url.isEmpty()) {
            _uiState.update { it.copy(statusMessage = enterSchemeError) }
            return
        }

        val uri = runCatching { Uri.parse(url) }.getOrNull()
        if (uri == null || uri.scheme.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    parsedUri = null,
                    canLaunch = false,
                    didLaunch = false,
                    statusMessage = invalidError,
                )
            }
            return
        }

        val canHandle = actionsManager.canHandleUri(uri)
        var didLaunch = false
        var status = if (canHandle) canHandleMsg else noHandlerMsg

        if (canHandle) {
            didLaunch = actionsManager.launchUri(uri)
            status = if (didLaunch) launchedSuccessMsg else launchFailedRecognizedMsg
        } else {
            // Try direct launch on newer Android where package visibility may block resolveActivity
            val directAttempt = actionsManager.launchUri(uri)
            if (directAttempt) {
                didLaunch = true
                status = launchedSuccessMsg
            }
        }

        val updatedRecent = (listOf(url) + _uiState.value.recentLinks.filterNot { it == url })
            .take(MAX_HISTORY)

        _uiState.update {
            it.copy(
                parsedUri = uri,
                canLaunch = canHandle || didLaunch,
                didLaunch = didLaunch,
                statusMessage = status,
                recentLinks = updatedRecent,
            )
        }

        viewModelScope.launch {
            try {
                preferences.set(RECENT_LINKS_KEY, json.encodeToString(updatedRecent))
            } catch (_: Exception) {
            }
        }
    }
}

@Composable
fun DeeplinkTesterScreen(
    onBack: () -> Unit,
    viewModel: DeeplinkTesterViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val isScrolling by remember { derivedStateOf { listState.isScrollInProgress } }
    val isDark = LocalIsDarkTheme.current
    val context = LocalContext.current

    var showExamplesSheet by remember { mutableStateOf(false) }

    val initialStatus = stringResource(R.string.deeplink_initial_status)
    val enterSchemeError = stringResource(R.string.deeplink_enter_scheme_error)
    val invalidError = stringResource(R.string.deeplink_invalid_error)
    val canHandleMsg = stringResource(R.string.deeplink_can_handle)
    val noHandlerMsg = stringResource(R.string.deeplink_no_handler)
    val launchedSuccessMsg = stringResource(R.string.deeplink_launched_success)
    val launchFailedRecognizedMsg = stringResource(R.string.deeplink_launch_failed_recognized)
    val launchFailedMsg = stringResource(R.string.deeplink_launch_failed)

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topBarClearance = statusTop + 62.dp

    val previewUrl = remember(state.scheme, state.host, state.path, state.query, state.fragment) {
        viewModel.buildPreviewUrl(state)
    }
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
                top = topBarClearance + 32.dp,
                bottom = navBottom + 32.dp,
                start = 24.dp,
                end = 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "input_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            RoundedCornerShape(20.dp),
                        )
                        .padding(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.deeplink_components_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f),
                        )
                        if (state.scheme.isNotEmpty() || state.host.isNotEmpty() || state.fullUrlInput.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.1f))
                                    .clickable { viewModel.clearAll(initialStatus) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.common_clear_label),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    val fieldFill = if (isDark) AppColors.DarkGrey else AppColors.UltraLightGrey
                    OutlinedTextField(
                        value = state.fullUrlInput,
                        onValueChange = viewModel::onFullUrlChanged,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.deeplink_paste_full_url_hint),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                ),
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            )
                        },
                        trailingIcon = if (state.fullUrlInput.isNotEmpty()) {
                            {
                                IconButton(onClick = { viewModel.parseFullUrl(state.fullUrlInput) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Parse",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { viewModel.parseFullUrl(state.fullUrlInput) },
                        ),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = fieldFill,
                            focusedContainerColor = fieldFill,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.deeplink_autofill_hint),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        ),
                    )

                    if (state.recentLinks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            state.recentLinks.forEach { link ->
                                SuggestionChip(
                                    onClick = { viewModel.parseFullUrl(link) },
                                    label = {
                                        Text(
                                            text = link,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                        )
                                    },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    DeeplinkComponentField(
                        label = stringResource(R.string.deeplink_label_scheme),
                        value = state.scheme,
                        onValueChange = viewModel::updateScheme,
                        hint = stringResource(R.string.deeplink_hint_scheme),
                        icon = Icons.Rounded.Link,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    DeeplinkComponentField(
                        label = stringResource(R.string.deeplink_label_host),
                        value = state.host,
                        onValueChange = viewModel::updateHost,
                        hint = stringResource(R.string.deeplink_hint_host),
                        icon = Icons.Rounded.Dns,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    DeeplinkComponentField(
                        label = stringResource(R.string.deeplink_label_path),
                        value = state.path,
                        onValueChange = viewModel::updatePath,
                        hint = stringResource(R.string.deeplink_hint_path),
                        icon = Icons.Rounded.Folder,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    DeeplinkComponentField(
                        label = stringResource(R.string.deeplink_label_query),
                        value = state.query,
                        onValueChange = viewModel::updateQuery,
                        hint = stringResource(R.string.deeplink_hint_query),
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    DeeplinkComponentField(
                        label = stringResource(R.string.deeplink_label_fragment),
                        value = state.fragment,
                        onValueChange = viewModel::updateFragment,
                        hint = stringResource(R.string.deeplink_hint_fragment),
                        icon = Icons.Rounded.Tag,
                    )

                    if (previewUrl.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                    RoundedCornerShape(12.dp),
                                )
                                .padding(12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.common_preview_label),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = previewUrl,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                ),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Test Button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(30.dp))
                            .background(
                                if (isDark) Color(0xCC424242) else Color(0xCCEEEEEE),
                            )
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                                RoundedCornerShape(30.dp),
                            )
                            .clickable {
                                viewModel.testDeeplink(
                                    enterSchemeError = enterSchemeError,
                                    invalidError = invalidError,
                                    canHandleMsg = canHandleMsg,
                                    noHandlerMsg = noHandlerMsg,
                                    launchedSuccessMsg = launchedSuccessMsg,
                                    launchFailedRecognizedMsg = launchFailedRecognizedMsg,
                                    launchFailedMsg = launchFailedMsg,
                                )
                            }
                            .padding(horizontal = 17.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.deeplink_test_button),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Try Examples Button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(30.dp))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                RoundedCornerShape(30.dp),
                            )
                            .clickable { showExamplesSheet = true }
                            .padding(horizontal = 17.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.deeplink_try_examples_button),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }

            item(key = "status_card") {
                val statusIcon = when {
                    state.didLaunch == true -> Icons.Rounded.CheckCircle
                    state.canLaunch == false || state.didLaunch == false -> Icons.Outlined.ErrorOutline
                    else -> Icons.Outlined.Info
                }
                val statusColor = when {
                    state.didLaunch == true -> MaterialTheme.colorScheme.primary
                    state.canLaunch == false || state.didLaunch == false -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            RoundedCornerShape(20.dp),
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = statusColor,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = state.statusMessage.ifEmpty { initialStatus },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                }
            }

            item(key = "parsed_details") {
                val uri = state.parsedUri
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            RoundedCornerShape(20.dp),
                        )
                        .padding(16.dp),
                ) {
                    val parsedDetails = if (uri != null) parseDeeplinkComponents(previewUrl) else null
                    if (uri == null || parsedDetails == null) {
                        Text(
                            text = stringResource(R.string.deeplink_parsed_empty),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.deeplink_parsed_details_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        ParsedRow(stringResource(R.string.deeplink_label_scheme), parsedDetails.scheme)
                        ParsedRow(stringResource(R.string.deeplink_label_host), parsedDetails.host.ifEmpty { "-" })
                        ParsedRow(stringResource(R.string.deeplink_label_path), parsedDetails.path.ifEmpty { "/" })
                        if (parsedDetails.query.isNotEmpty()) {
                            ParsedRow(stringResource(R.string.deeplink_label_query), parsedDetails.query)
                        }
                        ParsedRow(
                            stringResource(R.string.deeplink_label_fragment),
                            parsedDetails.fragment.ifEmpty { "-" },
                        )
                    }
                }
            }
        }

        TopShadowGradient()

        PremiumAppBar(
            title = stringResource(R.string.deeplink_tester_title),
            onBack = onBack,
            isScrolling = isScrolling,
        )
    }
    }

    if (showExamplesSheet) {
        DeeplinkExamplesSheet(
            onSelectExample = { link ->
                viewModel.parseFullUrl(link)
                showExamplesSheet = false
            },
            onDismiss = { showExamplesSheet = false },
        )
    }
}

@Composable
private fun DeeplinkComponentField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    icon: ImageVector,
) {
    val isDark = LocalIsDarkTheme.current
    val fieldFill = if (isDark) AppColors.DarkGrey else AppColors.UltraLightGrey

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.width(90.dp),
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
            ),
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(fieldFill)
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    RoundedCornerShape(10.dp),
                )
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ParsedRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.width(110.dp),
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
            ),
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeeplinkExamplesSheet(
    onSelectExample: (String) -> Unit,
    onDismiss: () -> Unit,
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
                title = stringResource(R.string.deeplink_examples_title),
                icon = Icons.Rounded.Code,
                onClose = onDismiss,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            ) {

            ExampleLinkCard(
                title = stringResource(R.string.deeplink_example_compose_email),
                link = "mailto:user@example.com?subject=Hello",
                icon = Icons.Rounded.Email,
                accentColor = Color(0xFF448AFF),
                onUse = { onSelectExample("mailto:user@example.com?subject=Hello") },
            )
            ExampleLinkCard(
                title = stringResource(R.string.deeplink_example_phone_call),
                link = "tel:+1234567890",
                icon = Icons.Rounded.Phone,
                accentColor = Color(0xFF4CAF50),
                onUse = { onSelectExample("tel:+1234567890") },
            )
            ExampleLinkCard(
                title = stringResource(R.string.deeplink_example_send_sms),
                link = "sms:+1234567890?body=Hi",
                icon = Icons.AutoMirrored.Rounded.Message,
                accentColor = Color(0xFFFF9800),
                onUse = { onSelectExample("sms:+1234567890?body=Hi") },
            )

            Spacer(modifier = Modifier.height(16.dp))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.deeplink_more_configs_soon),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ExampleLinkCard(
    title: String,
    link: String,
    icon: ImageVector,
    accentColor: Color,
    onUse: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 20.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.3f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .clickable(onClick = onUse)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(accentColor.copy(alpha = 0.15f))
                .padding(10.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
            Text(
                text = link,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onUse) {
            Icon(
                imageVector = Icons.Rounded.SubdirectoryArrowLeft,
                contentDescription = "Use",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

data class ParsedDeeplinkComponents(
    val scheme: String,
    val host: String,
    val path: String,
    val query: String,
    val fragment: String,
)

fun parseDeeplinkComponents(rawUrl: String): ParsedDeeplinkComponents? {
    val trimmed = rawUrl.trim()
    val colonIdx = trimmed.indexOf(':')
    if (colonIdx <= 0) return null
    val scheme = trimmed.substring(0, colonIdx)
    if (!scheme.all { it.isLetterOrDigit() || it == '+' || it == '-' || it == '.' }) {
        return null
    }

    var rest = trimmed.substring(colonIdx + 1)
    val hashIdx = rest.indexOf('#')
    val fragment = if (hashIdx >= 0) {
        val frag = rest.substring(hashIdx + 1)
        rest = rest.substring(0, hashIdx)
        frag
    } else {
        ""
    }

    val queryIdx = rest.indexOf('?')
    val query = if (queryIdx >= 0) {
        val q = rest.substring(queryIdx + 1)
        rest = rest.substring(0, queryIdx)
        q
    } else {
        ""
    }

    val host: String
    val path: String
    if (rest.startsWith("//")) {
        val afterSlashes = rest.substring(2)
        val slashIdx = afterSlashes.indexOf('/')
        if (slashIdx >= 0) {
            host = afterSlashes.substring(0, slashIdx)
            path = afterSlashes.substring(slashIdx)
        } else {
            host = afterSlashes
            path = ""
        }
    } else {
        host = ""
        path = rest
    }

    return ParsedDeeplinkComponents(
        scheme = scheme,
        host = host,
        path = path,
        query = query,
        fragment = fragment,
    )
}
