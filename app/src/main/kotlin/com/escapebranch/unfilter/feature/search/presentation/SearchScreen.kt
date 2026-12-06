package com.escapebranch.unfilter.feature.search.presentation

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.theme.AppColors
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import com.escapebranch.unfilter.core.ui.LocalHazeState
import com.escapebranch.unfilter.core.ui.PremiumModalHeader
import com.escapebranch.unfilter.core.ui.StackVectorIcon
import kotlinx.coroutines.delay
import com.escapebranch.unfilter.engine.AppCategory
import com.escapebranch.unfilter.engine.AppIconLoader
import com.escapebranch.unfilter.engine.DeviceApp
import com.escapebranch.unfilter.feature.apps.data.AppsState
import com.escapebranch.unfilter.feature.apps.data.DeviceAppsRepository
import com.escapebranch.unfilter.feature.apps.presentation.components.AppCard
import com.escapebranch.unfilter.feature.apps.presentation.components.AppCountOverlayBadge
import com.escapebranch.unfilter.feature.apps.presentation.components.CategorySlider
import com.escapebranch.unfilter.feature.search.data.AppFilterStore
import com.escapebranch.unfilter.feature.search.data.TechStacks
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

private data class StackOption(val name: String, val assetPath: String)

private val STACK_OPTIONS = listOf(
    StackOption(TechStacks.ALL, "file:///android_asset/vectors/icon_android.svg"),
    StackOption(TechStacks.FLUTTER, "file:///android_asset/vectors/icon_flutter.svg"),
    StackOption(TechStacks.REACT_NATIVE, "file:///android_asset/vectors/icon_reactnative.svg"),
    StackOption(TechStacks.JETPACK, "file:///android_asset/vectors/icon_jetpack.svg"),
    StackOption(TechStacks.KOTLIN, "file:///android_asset/vectors/icon_kotlin.svg"),
    StackOption(TechStacks.JAVA, "file:///android_asset/vectors/icon_java.svg"),
    StackOption(TechStacks.IONIC, "file:///android_asset/vectors/icon_ionic.svg"),
    StackOption(TechStacks.XAMARIN, "file:///android_asset/vectors/icon_xamarin.svg"),
    StackOption(TechStacks.UNITY, "file:///android_asset/vectors/icon_unity.svg"),
    StackOption(TechStacks.GODOT, "file:///android_asset/vectors/icon_godot.svg"),
    StackOption(TechStacks.CAPACITOR, "file:///android_asset/vectors/icon_capacitorjs.svg"),
    StackOption(TechStacks.NATIVE_SCRIPT, "file:///android_asset/vectors/icon_nativescript.svg"),
    StackOption(TechStacks.CORDOVA, "file:///android_asset/vectors/icon_cordova.svg"),
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    appsRepository: DeviceAppsRepository,
    private val filterStore: AppFilterStore,
    val iconLoader: AppIconLoader,
) : ViewModel() {

    val searchQuery: StateFlow<String> = filterStore.searchQuery
    val selectedCategory: StateFlow<AppCategory?> = filterStore.selectedCategory
    val selectedTechStack: StateFlow<String?> = filterStore.selectedTechStack

    val filteredApps: StateFlow<List<DeviceApp>> = combine(
        appsRepository.appsState,
        filterStore.searchQuery,
        filterStore.selectedCategory,
        filterStore.selectedTechStack,
    ) { state, query, cat, stack ->
        val apps = (state as? AppsState.Data)?.apps.orEmpty()
        filterStore.filterApps(apps, query, cat, stack)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setQuery(q: String) = filterStore.setSearchQuery(q)
    fun clearQuery() = filterStore.clearSearchQuery()
    fun setCategory(c: AppCategory?) = filterStore.setCategory(c)
    fun setTechStack(s: String?) = filterStore.setTechStack(s)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechStackFilterButton(
    selectedStack: String?,
    onSelectStack: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSheet by remember { mutableStateOf(false) }
    val currentIcon = STACK_OPTIONS.firstOrNull {
        it.name == (selectedStack ?: TechStacks.ALL)
    }?.assetPath ?: STACK_OPTIONS.first().assetPath

    Box(
        modifier = modifier
            .size(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.8f))
            .border(1.dp, AppColors.DarkTextSecondary, RoundedCornerShape(16.dp))
            .clickable { showSheet = true }
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        StackVectorIcon(
            assetPath = currentIcon,
            contentDescription = "Filter by Tech",
            modifier = Modifier.size(24.dp),
        )
    }

    if (showSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val density = LocalDensity.current
        val maxHeightDp = with(density) { (LocalWindowInfo.current.containerSize.height * 0.85f).toDp() }
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(0.dp),
            dragHandle = null,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeightDp),
            ) {
                PremiumModalHeader(
                    title = "Filter by Tech",
                    icon = Icons.Rounded.FilterAlt,
                    onClose = { showSheet = false },
                )

                Spacer(modifier = Modifier.height(24.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 32.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(STACK_OPTIONS) { stack ->
                        val isSelected = selectedStack == stack.name ||
                            (selectedStack == null && stack.name == TechStacks.ALL)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .aspectRatio(0.70f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSelectStack(if (stack.name == TechStacks.ALL) null else stack.name)
                                    showSheet = false
                                },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                        else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                                    )
                                    .border(
                                        width = 2.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(16.dp),
                                    )
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                StackVectorIcon(
                                    assetPath = stack.assetPath,
                                    contentDescription = stack.name,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stack.name,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    fontSize = 10.sp,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onAppClick: (DeviceApp) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val apps by viewModel.filteredApps.collectAsStateWithLifecycle()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val category by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val techStack by viewModel.selectedTechStack.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val isDark = LocalIsDarkTheme.current
    val focusRequester = remember { FocusRequester() }
    val hazeState = rememberHazeState()

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    var showCountBadge by remember { mutableStateOf(true) }
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            showCountBadge = false
        } else {
            delay(400)
            showCountBadge = true
        }
    }

    CompositionLocalProvider(LocalHazeState provides hazeState) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .safeDrawingPadding(),
        ) {
            Column(modifier = Modifier.fillMaxSize().hazeSource(state = hazeState)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(end = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.width(56.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isDark) MaterialTheme.colorScheme.surface else Color.White)
                            .border(
                                width = 1.5.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(16.dp),
                            )
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_apps),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                    ),
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = viewModel::setQuery,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 16.sp,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
                            )
                        }
                        if (query.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { viewModel.clearQuery() },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    TechStackFilterButton(
                        selectedStack = techStack,
                        onSelectStack = viewModel::setTechStack,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                CategorySlider(
                    selectedCategory = category,
                    onSelectCategory = viewModel::setCategory,
                    isCompact = true,
                    horizontalPadding = 20.dp,
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (apps.isEmpty()) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.SearchOff,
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
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(apps, key = { it.packageName }) { app ->
                            AppCard(
                                app = app,
                                iconLoader = viewModel.iconLoader,
                                onClick = { onAppClick(app) },
                            )
                        }
                    }
                }
            }

            AppCountOverlayBadge(
                count = apps.size,
                isVisible = showCountBadge,
                modifier = Modifier.align(Alignment.CenterStart),
            )
        }
    }
    }
}
