package com.escapebranch.unfilter.feature.sensors

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.CompassCalibration
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector

enum class SensorCategory(val label: String) {
    MOTION_3D("3D Motion"),
    ENVIRONMENT_1D("Environment"),
    PEDOMETER("Pedometer"),
    PROXIMITY("Proximity"),
    ORIENTATION("Orientation"),
    GENERIC("Generic"),
}

object SensorUtils {
    fun getSensorCategory(type: Int): SensorCategory = when (type) {
        1, 2, 4, 9, 10, 11 -> SensorCategory.MOTION_3D
        18, 19 -> SensorCategory.PEDOMETER
        5, 6, 12, 13 -> SensorCategory.ENVIRONMENT_1D
        8 -> SensorCategory.PROXIMITY
        3, 36 -> SensorCategory.ORIENTATION
        else -> SensorCategory.GENERIC
    }

    fun getSensorUnit(type: Int): String = when (type) {
        1, 9, 10 -> "m/s²"
        2 -> "μT"
        4 -> "rad/s"
        5 -> "lx"
        6 -> "hPa"
        8 -> "cm"
        12 -> "%"
        13 -> "°C"
        18, 19 -> "steps"
        3, 36 -> "°"
        else -> ""
    }

    fun getSensorIcon(type: Int): ImageVector = when (type) {
        1 -> Icons.AutoMirrored.Rounded.DirectionsRun
        2 -> Icons.Rounded.Explore
        4 -> Icons.Rounded.ScreenRotation
        5 -> Icons.Rounded.WbSunny
        6 -> Icons.Rounded.Compress
        8 -> Icons.Rounded.Hearing
        12 -> Icons.Rounded.Opacity
        13 -> Icons.Rounded.Thermostat
        18, 19 -> Icons.AutoMirrored.Rounded.DirectionsWalk
        3, 36 -> Icons.Rounded.CompassCalibration
        else -> Icons.Rounded.Sensors
    }

    fun getSensorDescription(type: Int): String = when (type) {
        1 -> "Measures acceleration force along the x, y, and z axes."
        2 -> "Measures the ambient magnetic field for all three physical axes."
        4 -> "Measures the device's rate of rotation around the x, y, and z axes."
        5 -> "Measures the ambient light level (illumination)."
        6 -> "Measures the ambient air pressure."
        8 -> "Measures the distance of an object relative to the view screen."
        9 -> "Measures the force of gravity applied to the device on all three axes."
        10 -> "Measures the acceleration force without gravity."
        11 -> "Measures the rotation vector component of the device."
        12 -> "Measures the relative ambient humidity."
        13 -> "Measures the ambient room temperature."
        18 -> "Detects step triggers. Fires an event on each physical step taken."
        19 -> "Measures cumulative steps taken since the last device reboot."
        3 -> "Measures degrees of rotation around all three physical axes."
        36 -> "Measures the angle between two physical device panels."
        else -> "Hardware sensor component."
    }
}
