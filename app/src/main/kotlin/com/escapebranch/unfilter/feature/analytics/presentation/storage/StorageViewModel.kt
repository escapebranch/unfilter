package com.escapebranch.unfilter.feature.analytics.presentation.storage

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.escapebranch.unfilter.engine.AppIconLoader
import com.escapebranch.unfilter.engine.DeviceApp
import com.escapebranch.unfilter.engine.StorageBreakdown
import com.escapebranch.unfilter.feature.analytics.data.StorageRepository
import com.escapebranch.unfilter.feature.apps.data.AppsState
import com.escapebranch.unfilter.feature.apps.data.DeviceAppsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class StorageUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val topCount: Int = 5,
    val touchedIndex: Int = -1,
    val validApps: List<DeviceApp> = emptyList(),
    val topAppsForChart: List<DeviceApp> = emptyList(),
    val totalSize: Long = 0L,
    val appCodeSize: Long = 0L,
    val dataSize: Long = 0L,
    val cacheSize: Long = 0L,
    val otherSizeForChart: Long = 0L,
    val selectedAppForSheet: DeviceApp? = null,
    val isSheetLoading: Boolean = false,
    val activeBreakdown: StorageBreakdown? = null,
    val sheetError: String? = null,
)

@HiltViewModel
class StorageViewModel @Inject constructor(
    private val appsRepository: DeviceAppsRepository,
    private val storageRepository: StorageRepository,
    val iconLoader: AppIconLoader,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StorageUiState())
    val uiState: StateFlow<StorageUiState> = _uiState.asStateFlow()

    private var cachedApps: List<DeviceApp> = emptyList()

    init {
        viewModelScope.launch {
            appsRepository.appsState.collect { state ->
                when (state) {
                    is AppsState.Loading -> _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                    is AppsState.Error -> _uiState.update { it.copy(isLoading = false, errorMessage = state.message) }
                    is AppsState.Data -> {
                        cachedApps = state.apps
                        recompute()
                    }
                }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query, touchedIndex = -1) }
        recompute()
    }

    fun onTopCountSelected(count: Int) {
        _uiState.update { it.copy(topCount = count, touchedIndex = -1) }
        recompute()
    }

    fun onSectionTouched(index: Int) {
        _uiState.update { it.copy(touchedIndex = index) }
    }

    fun openDetailedBreakdown(app: DeviceApp) {
        _uiState.update {
            it.copy(
                selectedAppForSheet = app,
                isSheetLoading = true,
                activeBreakdown = null,
                sheetError = null,
            )
        }
        viewModelScope.launch {
            val result = storageRepository.getStorageBreakdown(app.packageName, detailed = true)
            result.fold(
                onSuccess = { breakdown ->
                    _uiState.update {
                        it.copy(
                            isSheetLoading = false,
                            activeBreakdown = breakdown,
                            sheetError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSheetLoading = false,
                            sheetError = error.message ?: "Storage analysis failed",
                        )
                    }
                },
            )
        }
    }

    fun closeBreakdownSheet() {
        _uiState.update {
            it.copy(
                selectedAppForSheet = null,
                isSheetLoading = false,
                activeBreakdown = null,
                sheetError = null,
            )
        }
    }

    private fun recompute() {
        val current = _uiState.value
        val query = current.searchQuery.trim().lowercase()
        val valid = cachedApps
            .asSequence()
            .filter { it.size > 0L }
            .filter { app ->
                query.isEmpty() ||
                    app.appName.lowercase().contains(query) ||
                    app.packageName.lowercase().contains(query)
            }
            .sortedByDescending { it.size }
            .toList()

        val total = valid.sumOf { it.size }
        val appCode = valid.sumOf { it.appSize }
        val data = valid.sumOf { it.dataSize }
        val cache = valid.sumOf { it.cacheSize }

        val topChart = valid.take(current.topCount.coerceAtLeast(1))
        val topChartSize = topChart.sumOf { it.size }
        val otherSize = (total - topChartSize).coerceAtLeast(0L)

        _uiState.update {
            it.copy(
                isLoading = false,
                errorMessage = null,
                validApps = valid,
                topAppsForChart = topChart,
                totalSize = total,
                appCodeSize = appCode,
                dataSize = data,
                cacheSize = cache,
                otherSizeForChart = otherSize,
            )
        }
    }
}
