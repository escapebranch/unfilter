package com.escapebranch.unfilter.feature.sensors

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.escapebranch.unfilter.core.logging.LoggingService
import com.escapebranch.unfilter.core.navigation.AppRoute
import com.escapebranch.unfilter.engine.SensorDiagnosticsManager
import com.escapebranch.unfilter.engine.SensorInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@Immutable
data class SensorListUiState(
    val isLoading: Boolean = true,
    val allSensors: List<SensorInfo> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: SensorCategory? = null,
    val error: String? = null,
)

@HiltViewModel
class SensorDiagnosticsViewModel @Inject constructor(
    private val sensorManager: SensorDiagnosticsManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SensorListUiState())
    val uiState: StateFlow<SensorListUiState> = _uiState.asStateFlow()

    init {
        loadSensors()
    }

    fun loadSensors() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                val sensors = withContext(Dispatchers.IO) {
                    sensorManager.getSensorsList()
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        allSensors = sensors,
                        error = null,
                    )
                }
            } catch (e: Exception) {
                LoggingService.error("Failed loading sensors list", tag = "Sensors", error = e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = "Error loading sensors: ${e.message}",
                    )
                }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onCategorySelected(category: SensorCategory?) {
        _uiState.update { current ->
            current.copy(
                selectedCategory = if (current.selectedCategory == category) null else category,
            )
        }
    }
}

@Immutable
data class SensorDetailUiState(
    val sensor: SensorInfo? = null,
    val sensorType: Int = -1,
    val sensorName: String = "Sensor",
    val requiredPermission: String? = null,
    val isStreaming: Boolean = true,
    val isWaitingForData: Boolean = false,
    val error: String? = null,
    val currentValues: List<Double> = emptyList(),
    val history: List<List<Double>> = emptyList(),
    val accuracy: Int = 3,
    val minVal: Double? = null,
    val maxVal: Double? = null,
    val avgVal: Double = 0.0,
    val stepCount: Int = 0,
    val stepHistory: List<Int> = List(20) { 0 },
)

@HiltViewModel
class SensorDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val sensorManager: SensorDiagnosticsManager,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<AppRoute.SensorDetail>()

    private val _uiState = MutableStateFlow(
        SensorDetailUiState(
            sensorType = route.sensorType,
            sensorName = route.sensorName,
        ),
    )
    val uiState: StateFlow<SensorDetailUiState> = _uiState.asStateFlow()

    private var streamJob: Job? = null
    private var waitingJob: Job? = null
    private val historyBuffer = ArrayList<List<Double>>(80)
    private val stepHistoryBuffer = ArrayList<Int>(20).apply { repeat(20) { add(0) } }
    private var minScalar: Double? = null
    private var maxScalar: Double? = null
    private var sumScalar: Double = 0.0
    private var sampleCount: Int = 0
    private var stepCounter: Int = 0

    init {
        loadMetadataAndStart()
    }

    private fun loadMetadataAndStart() {
        viewModelScope.launch {
            val all = withContext(Dispatchers.IO) { sensorManager.getSensorsList() }
            val matched = all.firstOrNull { it.type == route.sensorType && it.name == route.sensorName }
                ?: all.firstOrNull { it.type == route.sensorType }
            val perm = sensorManager.checkSensorPermissions(route.sensorType)

            _uiState.update {
                it.copy(
                    sensor = matched,
                    requiredPermission = perm,
                )
            }

            if (perm == null) {
                startStream()
            }
        }
    }

    fun onPermissionGranted() {
        _uiState.update { it.copy(requiredPermission = null, error = null) }
        startStream()
    }

    fun toggleStreaming() {
        if (_uiState.value.isStreaming) {
            stopStream()
        } else {
            startStream()
        }
    }

    fun startStream() {
        if (_uiState.value.requiredPermission != null) return
        streamJob?.cancel()
        waitingJob?.cancel()

        _uiState.update { it.copy(isStreaming = true, error = null) }

        waitingJob = viewModelScope.launch {
            delay(1200)
            if (_uiState.value.currentValues.isEmpty() && _uiState.value.error == null) {
                _uiState.update { it.copy(isWaitingForData = true) }
            }
        }

        streamJob = viewModelScope.launch {
            var lastEmitTime = 0L
            sensorManager.observeSensor(route.sensorType)
                .catch { e ->
                    LoggingService.error("Sensor stream error", tag = "Sensors", error = e)
                    _uiState.update {
                        it.copy(
                            isStreaming = false,
                            isWaitingForData = false,
                            error = e.message ?: "Sensor stream failed",
                        )
                    }
                }
                .collect { reading ->
                    val sanitized = reading.values.map { if (it.isFinite()) it else 0.0 }
                    if (sanitized.isEmpty()) return@collect

                    historyBuffer.add(sanitized)
                    if (historyBuffer.size > 80) historyBuffer.removeAt(0)

                    val first = sanitized.first()
                    minScalar = minScalar?.let { minOf(it, first) } ?: first
                    maxScalar = maxScalar?.let { maxOf(it, first) } ?: first
                    sumScalar += first
                    sampleCount++

                    if (route.sensorType == 19) {
                        stepCounter = first.toInt()
                        stepHistoryBuffer.add(stepCounter)
                        if (stepHistoryBuffer.size > 20) stepHistoryBuffer.removeAt(0)
                    } else if (route.sensorType == 18) {
                        stepCounter++
                        stepHistoryBuffer.add(stepCounter)
                        if (stepHistoryBuffer.size > 20) stepHistoryBuffer.removeAt(0)
                    }

                    val now = System.currentTimeMillis()
                    if (now - lastEmitTime >= 16L) {
                        lastEmitTime = now
                        _uiState.update {
                            it.copy(
                                isWaitingForData = false,
                                error = null,
                                currentValues = sanitized,
                                history = historyBuffer.toList(),
                                accuracy = reading.accuracy,
                                minVal = minScalar,
                                maxVal = maxScalar,
                                avgVal = if (sampleCount > 0) sumScalar / sampleCount else 0.0,
                                stepCount = stepCounter,
                                stepHistory = stepHistoryBuffer.toList(),
                            )
                        }
                    }
                }
        }
    }

    fun stopStream() {
        streamJob?.cancel()
        waitingJob?.cancel()
        _uiState.update { it.copy(isStreaming = false) }
    }

    override fun onCleared() {
        stopStream()
        super.onCleared()
    }
}
