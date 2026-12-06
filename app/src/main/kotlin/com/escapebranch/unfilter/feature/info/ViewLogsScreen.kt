package com.escapebranch.unfilter.feature.info

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CopyAll
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.logging.LogEntry
import com.escapebranch.unfilter.core.logging.LogLevel
import com.escapebranch.unfilter.core.logging.LoggingService
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import com.escapebranch.unfilter.core.ui.PremiumSnackbar
import com.escapebranch.unfilter.engine.AppActionsManager
import com.escapebranch.unfilter.feature.analytics.presentation.usage.AnalyticsSearchBar
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ViewLogsUiState(
    val selectedLevel: LogLevel? = null,
    val searchQuery: String = "",
    val autoScroll: Boolean = true,
    val selectedIds: Set<Long> = emptySet(),
) {
    val isSelectionMode: Boolean get() = selectedIds.isNotEmpty()
}

@HiltViewModel
class ViewLogsViewModel @Inject constructor(
    private val actionsManager: AppActionsManager,
) : ViewModel() {

    val logsFlow: StateFlow<List<LogEntry>> = LoggingService.logsFlow

    private val _uiState = MutableStateFlow(ViewLogsUiState())
    val uiState: StateFlow<ViewLogsUiState> = _uiState.asStateFlow()

    fun toggleSelection(id: Long) {
        _uiState.update { state ->
            val next = if (id in state.selectedIds) state.selectedIds - id else state.selectedIds + id
            state.copy(selectedIds = next)
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedIds = emptySet()) }
    }

    fun toggleAutoScroll() {
        _uiState.update { it.copy(autoScroll = !it.autoScroll) }
    }

    fun setLevelFilter(level: LogLevel?) {
        _uiState.update { current ->
            current.copy(selectedLevel = if (current.selectedLevel == level) null else level)
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearLogs() {
        LoggingService.clearLogs()
        clearSelection()
    }

    fun reportBug() {
        actionsManager.openUrl("https://github.com/r4khul/unfilter/issues")
    }

    fun exportAndShareLogs(
        context: Context,
        subject: String,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            try {
                val zipFile = LoggingService.exportLogsZip(context)
                val shared = actionsManager.shareFile(
                    file = zipFile,
                    mimeType = "application/zip",
                    subject = subject,
                )
                if (!shared) {
                    onError("No share handler available")
                }
            } catch (e: Exception) {
                onError(e.message ?: "Export failed")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ViewLogsScreen(
    onBack: () -> Unit,
    viewModel: ViewLogsViewModel = hiltViewModel(),
) {
    val logs by viewModel.logsFlow.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    var menuExpanded by remember { mutableStateOf(false) }

    val query = uiState.searchQuery.trim().lowercase()
    val filteredLogs = remember(logs, uiState.selectedLevel, query) {
        logs.filter { entry ->
            val levelOk = uiState.selectedLevel == null || entry.level == uiState.selectedLevel
            val queryOk = query.isEmpty() ||
                entry.message.lowercase().contains(query) ||
                entry.tag?.lowercase()?.contains(query) == true
            levelOk && queryOk
        }
    }

    LaunchedEffect(filteredLogs.size, uiState.autoScroll, uiState.isSelectionMode) {
        if (uiState.autoScroll && !uiState.isSelectionMode && filteredLogs.isNotEmpty()) {
            listState.animateScrollToItem(filteredLogs.lastIndex)
        }
    }

    val shareLogsSubject = stringResource(R.string.share_logs)
    var lastSnackbarIsError by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                PremiumSnackbar(data = data, isError = lastSnackbarIsError)
            }
        },
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Text(
                        text = if (uiState.isSelectionMode) {
                            "${uiState.selectedIds.size} Selected"
                        } else {
                            stringResource(R.string.logs_title)
                        },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (uiState.isSelectionMode) viewModel.clearSelection() else onBack()
                        },
                    ) {
                        Icon(
                            imageVector = if (uiState.isSelectionMode) {
                                Icons.Rounded.Close
                            } else {
                                Icons.AutoMirrored.Rounded.ArrowBack
                            },
                            contentDescription = null,
                        )
                    }
                },
                actions = {
                    if (uiState.isSelectionMode) {
                        IconButton(
                            onClick = {
                                val text = logs
                                    .filter { it.id in uiState.selectedIds }
                                    .joinToString("\n") { it.toString() }
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Unfilter Logs", text))
                                viewModel.clearSelection()
                                lastSnackbarIsError = false
                                scope.launch {
                                    snackbarHostState.showSnackbar("Selected logs copied to clipboard")
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CopyAll,
                                contentDescription = "Copy Selected",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else {
                        IconButton(onClick = viewModel::toggleAutoScroll) {
                            Icon(
                                imageVector = if (uiState.autoScroll) {
                                    Icons.Rounded.UnfoldMore
                                } else {
                                    Icons.Rounded.UnfoldLess
                                },
                                contentDescription = "Toggle Auto-scroll",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "More",
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.BugReport,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    },
                                    text = { Text(stringResource(R.string.report_bug)) },
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.reportBug()
                                    },
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.FolderZip,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    },
                                    text = { Text(stringResource(R.string.export_logs)) },
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.exportAndShareLogs(
                                            context = context,
                                            subject = shareLogsSubject,
                                            onError = { msg ->
                                                lastSnackbarIsError = true
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Failed to export logs: $msg")
                                                }
                                            },
                                        )
                                    },
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = "Clear Logs",
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.clearLogs()
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                AnalyticsSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = viewModel::onSearchQueryChanged,
                    hintText = "Filter logs...",
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = uiState.selectedLevel == null,
                        onClick = { viewModel.setLevelFilter(null) },
                        label = { Text("ALL (${logs.size})") },
                    )
                    LogLevel.entries.forEach { level ->
                        FilterChip(
                            selected = uiState.selectedLevel == level,
                            onClick = { viewModel.setLevelFilter(level) },
                            label = { Text(level.name) },
                        )
                    }
                }
            }

            if (filteredLogs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Article,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (logs.isEmpty()) "No logs yet" else "No matching logs",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            ),
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    itemsIndexed(
                        items = filteredLogs,
                        key = { _, entry -> entry.id },
                    ) { _, entry ->
                        val isSelected = entry.id in uiState.selectedIds
                        LogRowItem(
                            log = entry,
                            isSelected = isSelected,
                            isSelectionMode = uiState.isSelectionMode,
                            onClick = {
                                if (uiState.isSelectionMode) {
                                    viewModel.toggleSelection(entry.id)
                                }
                            },
                            onLongClick = { viewModel.toggleSelection(entry.id) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LogRowItem(
    log: LogEntry,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val logColor = when (log.level) {
        LogLevel.ERROR -> if (isDark) Color(0xFFFF8A80) else Color(0xFFD32F2F)
        LogLevel.DEBUG -> if (isDark) Color(0xFF82B1FF) else Color(0xFF1976D2)
        LogLevel.INFO -> if (isDark) Color(0xFFB9F6CA) else Color(0xFF388E3C)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent,
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        if (isSelectionMode) {
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onClick() },
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = "[${log.formattedTimestamp}] ",
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                fontSize = 10.sp,
            ),
        )
        Text(
            text = log.message,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                color = logColor,
                fontSize = 11.sp,
                fontWeight = if (log.level == LogLevel.ERROR) FontWeight.Bold else FontWeight.Normal,
            ),
            modifier = Modifier.weight(1f),
        )
    }
}
