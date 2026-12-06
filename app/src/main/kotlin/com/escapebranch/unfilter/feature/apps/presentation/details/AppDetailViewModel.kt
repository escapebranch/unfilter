package com.escapebranch.unfilter.feature.apps.presentation.details

import android.app.Activity
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.escapebranch.unfilter.core.navigation.AppRoute
import com.escapebranch.unfilter.core.version.ReviewService
import com.escapebranch.unfilter.core.version.ReviewTriggerScenario
import com.escapebranch.unfilter.engine.AppActionsManager
import com.escapebranch.unfilter.engine.AppIconLoader
import com.escapebranch.unfilter.engine.AppUsagePoint
import com.escapebranch.unfilter.engine.DeviceApp
import com.escapebranch.unfilter.feature.apps.data.DeviceAppsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface UsageHistoryUiState {
    data object Loading : UsageHistoryUiState
    data class Data(val points: List<AppUsagePoint>) : UsageHistoryUiState
    data class Error(val message: String) : UsageHistoryUiState
}

@HiltViewModel
class AppDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val appsRepository: DeviceAppsRepository,
    private val reviewService: ReviewService,
    val actionsManager: AppActionsManager,
    val iconLoader: AppIconLoader,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<AppRoute.AppDetails>()
    val packageName: String = route.packageName
    val appName: String? = route.appName

    private val _app = MutableStateFlow<DeviceApp?>(appsRepository.getAppByPackage(packageName))
    val app: StateFlow<DeviceApp?> = _app.asStateFlow()

    private val _isInitialLoading = MutableStateFlow(_app.value == null)
    val isInitialLoading: StateFlow<Boolean> = _isInitialLoading.asStateFlow()

    private val _isResyncing = MutableStateFlow(false)
    val isResyncing: StateFlow<Boolean> = _isResyncing.asStateFlow()

    private val _usageHistory = MutableStateFlow<UsageHistoryUiState>(UsageHistoryUiState.Loading)
    val usageHistory: StateFlow<UsageHistoryUiState> = _usageHistory.asStateFlow()

    private val _appNotFound = MutableStateFlow(false)
    val appNotFound: StateFlow<Boolean> = _appNotFound.asStateFlow()

    init {
        loadInitial()
    }

    private fun loadInitial() {
        viewModelScope.launch {
            val cached = _app.value ?: appsRepository.getOrFetchAppByPackage(packageName)
            if (cached == null) {
                _isInitialLoading.value = false
                _appNotFound.value = true
                return@launch
            }
            _app.value = cached

            val incomplete = cached.stack == "Loading..." ||
                (cached.minSdkVersion == 0 && cached.targetSdkVersion == 0)

            if (incomplete) {
                _isInitialLoading.value = true
                val updated = appsRepository.resyncApp(packageName)
                if (updated != null) {
                    _app.value = updated
                }
            }
            _isInitialLoading.value = false
            loadUsageHistory(_app.value ?: cached)
        }
    }

    private fun loadUsageHistory(targetApp: DeviceApp) {
        viewModelScope.launch {
            _usageHistory.value = UsageHistoryUiState.Loading
            try {
                val points = appsRepository.getAppUsageHistory(
                    packageName = targetApp.packageName,
                    installTime = targetApp.firstInstallTime.takeIf { it > 0L },
                )
                _usageHistory.value = UsageHistoryUiState.Data(points)
            } catch (e: Exception) {
                _usageHistory.value = UsageHistoryUiState.Error(e.message ?: "Unable to load")
            }
        }
    }

    fun resync(activity: Activity?, onResult: (Boolean) -> Unit) {
        if (_isResyncing.value || _isInitialLoading.value) return
        viewModelScope.launch {
            _isResyncing.value = true
            try {
                val updated = appsRepository.resyncApp(packageName)
                if (updated != null) {
                    _app.value = updated
                    loadUsageHistory(updated)
                    onResult(true)
                    reviewService.requestReviewTrigger(ReviewTriggerScenario.SMART_REVALIDATE, activity)
                } else {
                    onResult(false)
                }
            } catch (_: Exception) {
                onResult(false)
            } finally {
                _isResyncing.value = false
            }
        }
    }

    fun onSharedAppDetails(activity: Activity?) {
        viewModelScope.launch {
            reviewService.requestReviewTrigger(ReviewTriggerScenario.SHARE_APP_DETAILS, activity)
        }
    }
}
