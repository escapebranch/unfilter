package com.escapebranch.unfilter.engine

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.TriggerEvent
import android.hardware.TriggerEventListener
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SensorDiagnosticsManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    companion object {
        private const val TAG = "SensorDiagManager"

        fun permissionDisplayName(permission: String): String = when (permission) {
            android.Manifest.permission.ACTIVITY_RECOGNITION -> "Activity Recognition"
            android.Manifest.permission.BODY_SENSORS -> "Body Sensors"
            else -> permission.substringAfterLast('.')
        }
    }

    class SensorException(val code: String, override val message: String) : Exception(message)

    fun getSensorsList(): List<SensorInfo> {
        return try {
            sensorManager.getSensorList(Sensor.TYPE_ALL).map { sensor ->
                val reportingModeStr = when (sensor.reportingMode) {
                    Sensor.REPORTING_MODE_CONTINUOUS -> "continuous"
                    Sensor.REPORTING_MODE_ON_CHANGE -> "on_change"
                    Sensor.REPORTING_MODE_ONE_SHOT -> "one_shot"
                    Sensor.REPORTING_MODE_SPECIAL_TRIGGER -> "special_trigger"
                    else -> "unknown"
                }

                SensorInfo(
                    name = sensor.name,
                    type = sensor.type,
                    stringType = sensor.stringType ?: "",
                    vendor = sensor.vendor,
                    version = sensor.version,
                    power = sensor.power,
                    resolution = sensor.resolution,
                    maximumRange = sensor.maximumRange,
                    reportingMode = reportingModeStr,
                    isWakeUp = sensor.isWakeUpSensor,
                    fifoMaxEventCount = sensor.fifoMaxEventCount,
                    minDelay = sensor.minDelay,
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "[SensorDiag] ERROR: Error getting sensors list: ${e.message}", e)
            emptyList()
        }
    }

    fun observeSensor(sensorType: Int): Flow<SensorReading> = callbackFlow {
        val sensor = sensorManager.getDefaultSensor(sensorType)
            ?: sensorManager.getSensorList(sensorType).firstOrNull()

        if (sensor == null) {
            close(
                SensorException(
                    "SENSOR_NOT_AVAILABLE",
                    "Sensor of type $sensorType is not available on this device",
                ),
            )
            return@callbackFlow
        }

        val permissionError = checkSensorPermissions(sensorType)
        if (permissionError != null) {
            close(SensorException("PERMISSION_DENIED", permissionError))
            return@callbackFlow
        }

        if (sensor.reportingMode == Sensor.REPORTING_MODE_ONE_SHOT) {
            val triggerListener = object : TriggerEventListener() {
                override fun onTrigger(event: TriggerEvent?) {
                    if (event != null) {
                        val values = event.values.map { if (it.isNaN() || it.isInfinite()) 0.0 else it.toDouble() }
                        trySend(
                            SensorReading(
                                values = values,
                                timestamp = event.timestamp,
                                accuracy = 3,
                                isTrigger = true,
                            ),
                        )
                    }
                }
            }
            val success = sensorManager.requestTriggerSensor(triggerListener, sensor)
            if (!success) {
                close(
                    SensorException(
                        "REGISTRATION_FAILED",
                        "Failed to request trigger sensor for type $sensorType",
                    ),
                )
                return@callbackFlow
            }
            awaitClose {
                try {
                    sensorManager.cancelTriggerSensor(triggerListener, sensor)
                } catch (_: Exception) {
                }
            }
        } else {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent?) {
                    if (event != null && event.sensor.type == sensorType) {
                        val rawValues = event.values ?: return
                        val sanitized = rawValues.map { v ->
                            val d = v.toDouble()
                            if (d.isNaN() || d.isInfinite()) 0.0 else d
                        }
                        trySend(
                            SensorReading(
                                values = sanitized,
                                timestamp = event.timestamp,
                                accuracy = event.accuracy,
                                reportingMode = sensor.reportingMode,
                            ),
                        )
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            val registered = try {
                sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI) ||
                    sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME) ||
                    sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL) ||
                    sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_FASTEST)
            } catch (e: SecurityException) {
                close(SensorException("PERMISSION_DENIED", "Security permission denied: ${e.message}"))
                return@callbackFlow
            }

            if (!registered) {
                close(
                    SensorException(
                        "REGISTRATION_FAILED",
                        "Hardware failed to register listener for sensor: ${sensor.name}",
                    ),
                )
                return@callbackFlow
            }

            awaitClose {
                try {
                    sensorManager.unregisterListener(listener)
                } catch (_: Exception) {
                }
            }
        }
    }

    fun checkSensorPermissions(sensorType: Int): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (sensorType == Sensor.TYPE_STEP_COUNTER || sensorType == Sensor.TYPE_STEP_DETECTOR) {
                if (ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.ACTIVITY_RECOGNITION,
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    return android.Manifest.permission.ACTIVITY_RECOGNITION
                }
            }
        }
        if (sensorType == Sensor.TYPE_HEART_RATE || sensorType == Sensor.TYPE_HEART_BEAT) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.BODY_SENSORS,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return android.Manifest.permission.BODY_SENSORS
            }
        }
        return null
    }
}
