package com.escapebranch.unfilter.engine

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SystemDetailReader @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun getSystemDetails(): SystemDetails = SystemDetails(
        memInfo = getMemInfo(),
        cpuTemp = getCpuTemp(),
        gpuUsage = getGpuUsage(),
        kernel = getKernelVersion(),
        cpuCores = getCpuCoreCount(),
    )

    fun getMemInfo(): Map<String, Long> {
        val info = mutableMapOf<String, Long>()
        try {
            File("/proc/meminfo").forEachLine { line ->
                val parts = line.split("\\s+".toRegex())
                if (parts.size >= 2) {
                    val key = parts[0].replace(":", "")
                    val value = parts[1].toLongOrNull() ?: 0L
                    info[key] = value
                }
            }
        } catch (_: Exception) {
        }
        return info
    }

    fun getCpuTemp(): Double {
        var maxTemp = 0.0
        for (i in 0..20) {
            val dir = File("/sys/class/thermal/thermal_zone$i")
            try {
                if (dir.exists() && dir.isDirectory) {
                    val typeFile = File(dir, "type")
                    val tempFile = File(dir, "temp")
                    if (tempFile.exists() && tempFile.canRead()) {
                        val type = if (typeFile.exists() && typeFile.canRead()) {
                            typeFile.readText().trim().lowercase()
                        } else {
                            ""
                        }
                        if (type.contains("batt") || type.contains("battery") || type.contains("chg")) {
                            continue
                        }
                        val rawTemp = tempFile.readText().trim().toDoubleOrNull()
                        if (rawTemp != null && rawTemp > 0) {
                            val normalized = if (rawTemp > 1000) rawTemp / 1000.0 else rawTemp
                            if (type.contains("cpu") ||
                                type.contains("soc") ||
                                type.contains("processor") ||
                                type.contains("ap_therm") ||
                                type.contains("mtk_ts_cpu")
                            ) {
                                return normalized
                            }
                            if (normalized > maxTemp) maxTemp = normalized
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }
        return if (maxTemp <= 0) getBatteryTemp() else maxTemp
    }

    private fun getBatteryTemp(): Double {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val tempInt = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
            tempInt / 10.0
        } catch (_: Exception) {
            0.0
        }
    }

    fun getGpuUsage(): String {
        val paths = listOf(
            "/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage",
            "/sys/class/kgsl/kgsl-3d0/gpubusy",
            "/sys/kernel/gpu/gpu_busy",
            "/sys/module/mali/parameters/gpu_utilization",
            "/sys/devices/platform/gpusysfs/gpu_busy_level",
        )
        for (path in paths) {
            try {
                val file = File(path)
                if (file.exists() && file.canRead()) {
                    return file.readText().trim()
                }
            } catch (_: Exception) {
            }
        }
        return "N/A"
    }

    fun getKernelVersion(): String {
        try {
            val version = System.getProperty("os.version")
            if (!version.isNullOrBlank() && version != "?") {
                return "Linux $version"
            }
        } catch (_: Exception) {
        }
        try {
            val file = File("/proc/version")
            if (file.exists() && file.canRead()) {
                file.readLines().firstOrNull()?.let {
                    return it.split(" ").take(3).joinToString(" ")
                }
            }
        } catch (_: Exception) {
        }
        return "Linux ${Build.VERSION.RELEASE}"
    }

    fun getCpuCoreCount(): Int = Runtime.getRuntime().availableProcessors()
}
