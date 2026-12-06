package com.escapebranch.unfilter.feature.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.escapebranch.unfilter.BuildConfig
import com.escapebranch.unfilter.core.preferences.UserPreferencesRepository
import com.escapebranch.unfilter.core.theme.AppThemeMode
import com.escapebranch.unfilter.core.version.ReleaseNotesData
import com.escapebranch.unfilter.core.version.ReleaseNotesRepository
import com.escapebranch.unfilter.engine.AppActionsManager
import com.escapebranch.unfilter.engine.AppCategory
import com.escapebranch.unfilter.engine.AppIconLoader
import com.escapebranch.unfilter.engine.InAppUpdateAvailability
import com.escapebranch.unfilter.engine.InAppUpdateInfo
import com.escapebranch.unfilter.engine.InAppUpdateInstallState
import com.escapebranch.unfilter.engine.UpdateManager
import com.escapebranch.unfilter.feature.apps.data.AppsState
import com.escapebranch.unfilter.feature.apps.data.DeviceAppsRepository
import com.escapebranch.unfilter.feature.home.data.Contributor
import com.escapebranch.unfilter.feature.home.data.HomeCommunityRepository
import com.escapebranch.unfilter.feature.home.data.SmartScanHintManager
import com.escapebranch.unfilter.feature.search.data.AppFilterStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val appsRepository: DeviceAppsRepository,
    private val filterStore: AppFilterStore,
    private val prefsRepository: UserPreferencesRepository,
    private val smartScanHintManager: SmartScanHintManager,
    private val communityRepository: HomeCommunityRepository,
    private val releaseNotesRepository: ReleaseNotesRepository,
    val updateManager: UpdateManager,
    val actionsManager: AppActionsManager,
    val iconLoader: AppIconLoader,
) : ViewModel() {

    val appsState: StateFlow<AppsState> = appsRepository.appsState
    val selectedCategory: StateFlow<AppCategory?> = filterStore.selectedCategory
    val selectedTechStack: StateFlow<String?> = filterStore.selectedTechStack
    val showSmartScanHint: StateFlow<Boolean> = smartScanHintManager.shouldShowHint

    val themeMode: StateFlow<AppThemeMode> = prefsRepository.themeModeFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppThemeMode.SYSTEM,
    )

    val filteredApps = combine(
        appsState,
        selectedCategory,
        selectedTechStack,
    ) { state, category, techStack ->
        when (state) {
            is AppsState.Data -> filterStore.filterApps(
                apps = state.apps,
                query = "",
                category = category,
                techStack = techStack,
            )
            else -> emptyList()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _showPermissionDialog = MutableStateFlow(false)
    val showPermissionDialog: StateFlow<Boolean> = _showPermissionDialog.asStateFlow()

    private val _isRevalidatingDialogVisible = MutableStateFlow(false)
    val isRevalidatingDialogVisible: StateFlow<Boolean> = _isRevalidatingDialogVisible.asStateFlow()

    private val _githubStars = MutableStateFlow<Int?>(null)
    val githubStars: StateFlow<Int?> = _githubStars.asStateFlow()

    private val _starsLoading = MutableStateFlow(true)
    val starsLoading: StateFlow<Boolean> = _starsLoading.asStateFlow()

    private val _contributors = MutableStateFlow<List<Contributor>>(emptyList())
    val contributors: StateFlow<List<Contributor>> = _contributors.asStateFlow()

    private val _contributorsLoading = MutableStateFlow(true)
    val contributorsLoading: StateFlow<Boolean> = _contributorsLoading.asStateFlow()

    private val _contributorsError = MutableStateFlow(false)
    val contributorsError: StateFlow<Boolean> = _contributorsError.asStateFlow()

    private val _inAppUpdateInfo = MutableStateFlow(InAppUpdateInfo())
    val inAppUpdateInfo: StateFlow<InAppUpdateInfo> = _inAppUpdateInfo.asStateFlow()

    val updateInstallState: StateFlow<InAppUpdateInstallState> = updateManager.installState

    private val _updateBannerDismissed = MutableStateFlow(false)
    val updateBannerDismissed: StateFlow<Boolean> = _updateBannerDismissed.asStateFlow()

    private val _releaseNotes = MutableStateFlow<ReleaseNotesData?>(null)
    val releaseNotes: StateFlow<ReleaseNotesData?> = _releaseNotes.asStateFlow()

    val appVersion: String = BuildConfig.VERSION_NAME

    init {
        viewModelScope.launch {
            _starsLoading.value = true
            _githubStars.value = communityRepository.getGithubStars()
            _starsLoading.value = false
        }
        viewModelScope.launch {
            _contributorsLoading.value = true
            val result = communityRepository.fetchContributorsResult()
            _contributors.value = result.getOrElse { emptyList() }
            _contributorsError.value = result.isFailure
            _contributorsLoading.value = false
        }
        viewModelScope.launch {
            _inAppUpdateInfo.value = updateManager.checkForUpdate()
        }
        viewModelScope.launch {
            _releaseNotes.value = releaseNotesRepository.loadReleaseNotes()
        }
        viewModelScope.launch {
            appsState.collect { state ->
                if (state is AppsState.Data && state.apps.isNotEmpty()) {
                    smartScanHintManager.evaluateOnSessionStart(hasApps = true)
                }
            }
        }
    }

    fun checkPermissionsAndInitialScan(
        fromResume: Boolean,
        onNavigateToScan: () -> Unit,
    ) {
        viewModelScope.launch {
            val hasPermission = appsRepository.checkUsagePermission()
            if (hasPermission) {
                _showPermissionDialog.value = false
                val cached = appsRepository.loadFromCache()
                val current = (appsState.value as? AppsState.Data)?.apps ?: cached
                if (current.isEmpty()) {
                    delay(120)
                    onNavigateToScan()
                }
            } else if (!fromResume && !_showPermissionDialog.value) {
                _showPermissionDialog.value = true
            }
        }
    }

    fun onAppResumed(onNavigateToScan: () -> Unit) {
        checkPermissionsAndInitialScan(fromResume = true, onNavigateToScan = onNavigateToScan)
        viewModelScope.launch {
            appsRepository.backgroundRevalidate()
        }
    }

    fun requestUsagePermission() {
        appsRepository.requestUsagePermission()
    }

    fun dismissPermissionDialog() {
        _showPermissionDialog.value = false
    }

    fun setCategory(category: AppCategory?) = filterStore.setCategory(category)

    fun setTechStack(stack: String?) = filterStore.setTechStack(stack)

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            prefsRepository.setThemeMode(mode)
        }
    }

    fun dismissSmartScanHint() {
        viewModelScope.launch {
            smartScanHintManager.dismiss()
        }
    }

    fun dismissUpdateBanner() {
        _updateBannerDismissed.value = true
    }

    fun triggerSmartRevalidate() {
        if (_isRevalidatingDialogVisible.value) return
        viewModelScope.launch {
            _isRevalidatingDialogVisible.value = true
            try {
                val start = System.currentTimeMillis()
                withTimeoutOrNull(30_000L) {
                    appsRepository.revalidate()
                }
                val elapsed = System.currentTimeMillis() - start
                if (elapsed < 1200L) delay(1200L - elapsed)
            } finally {
                _isRevalidatingDialogVisible.value = false
            }
        }
    }

    val isUpdateAvailable: Boolean
        get() = _inAppUpdateInfo.value.availability == InAppUpdateAvailability.AVAILABLE
}
