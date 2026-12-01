package com.escapebranch.unfilter.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.escapebranch.unfilter.core.preferences.UserPreferencesRepository
import com.escapebranch.unfilter.engine.AppActionsManager
import com.escapebranch.unfilter.feature.apps.data.DeviceAppsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val prefsRepository: UserPreferencesRepository,
    private val appsRepository: DeviceAppsRepository,
    val actionsManager: AppActionsManager,
) : ViewModel() {

    private val _isUsageGranted = MutableStateFlow(appsRepository.checkUsagePermission())
    val isUsageGranted: StateFlow<Boolean> = _isUsageGranted.asStateFlow()

    fun refreshPermissions() {
        _isUsageGranted.value = appsRepository.checkUsagePermission()
    }

    fun requestUsagePermission() {
        appsRepository.requestUsagePermission()
    }

    fun completeOnboarding(onDone: () -> Unit) {
        viewModelScope.launch {
            prefsRepository.setOnboardingCompleted(true)
            onDone()
        }
    }
}
