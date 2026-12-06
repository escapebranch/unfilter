package com.escapebranch.unfilter.feature.scan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.escapebranch.unfilter.engine.AppRepository
import com.escapebranch.unfilter.engine.ScanProgress
import com.escapebranch.unfilter.feature.apps.data.AppsState
import com.escapebranch.unfilter.feature.apps.data.DeviceAppsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ScanUiEvent {
    data object Completed : ScanUiEvent
    data class Failed(val message: String, val errorReport: String?) : ScanUiEvent
}

@HiltViewModel
class ScanViewModel @Inject constructor(
    private val appsRepository: DeviceAppsRepository,
) : ViewModel() {

    val scanProgress: StateFlow<ScanProgress> = appsRepository.scanProgress

    private val _showPermissionDialog = MutableStateFlow(false)
    val showPermissionDialog: StateFlow<Boolean> = _showPermissionDialog.asStateFlow()

    private val _uiEvent = MutableStateFlow<ScanUiEvent?>(null)
    val uiEvent: StateFlow<ScanUiEvent?> = _uiEvent.asStateFlow()

    private var scanStarted = false
    private var retryCount = 0
    private val maxRetries = 3

    fun initScanIfNeeded() {
        if (scanStarted) return
        if (appsRepository.checkUsagePermission()) {
            startScan()
        } else {
            _showPermissionDialog.value = true
        }
    }

    fun onPermissionResumed() {
        if (_showPermissionDialog.value && appsRepository.checkUsagePermission()) {
            _showPermissionDialog.value = false
            startScan()
        }
    }

    fun dismissPermissionDialogAndScan() {
        _showPermissionDialog.value = false
        startScan()
    }

    fun requestUsagePermission() {
        appsRepository.requestUsagePermission()
    }

    fun startScan() {
        if (scanStarted) return
        scanStarted = true
        _uiEvent.value = null

        viewModelScope.launch {
            val result = appsRepository.fullScan()
            delay(650)

            val apps = (appsRepository.appsState.value as? AppsState.Data)?.apps
            if (result.isSuccess && !apps.isNullOrEmpty()) {
                retryCount = 0
                _uiEvent.value = ScanUiEvent.Completed
            } else {
                val err = result.exceptionOrNull()
                if (retryCount < maxRetries) {
                    retryCount++
                    scanStarted = false
                    delay(500)
                    startScan()
                } else {
                    scanStarted = false
                    retryCount = 0
                    val report = (err as? AppRepository.ScanFailureException)?.errorReport
                    _uiEvent.value = ScanUiEvent.Failed(
                        message = err?.message ?: "Scan failed to retrieve apps.",
                        errorReport = report,
                    )
                }
            }
        }
    }

    fun consumeEvent() {
        _uiEvent.value = null
    }
}
