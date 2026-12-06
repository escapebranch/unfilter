package com.escapebranch.unfilter.feature.taskmanager.domain

import androidx.compose.runtime.Immutable
import com.escapebranch.unfilter.engine.AndroidProcess
import java.util.Locale

@Immutable
data class ProcessSnapshot(
    val cpu: Double,
    val memory: Double,
    val timestampMillis: Long,
)

enum class ResourceTrend {
    RISING,
    STABLE,
    FALLING,
}

@Immutable
data class ProcessWithHistory(
    val process: AndroidProcess,
    val cpuHistory: List<Double> = emptyList(),
    val memoryHistory: List<Double> = emptyList(),
) {
    val currentCpu: Double = process.cpu.toDoubleOrNull() ?: 0.0
    val intensityLevel: Int = computeIntensity(currentCpu)
    val shouldGlow: Boolean = intensityLevel >= 3
    val hasHistory: Boolean = cpuHistory.size >= 2

    val cpuTrend: ResourceTrend
        get() {
            val len = cpuHistory.size
            if (len < 3) return ResourceTrend.STABLE
            val sum = cpuHistory[len - 1] + cpuHistory[len - 2] + cpuHistory[len - 3]
            val avg = sum / 3.0
            val diff = avg - cpuHistory[len - 3]
            return when {
                diff > 5.0 -> ResourceTrend.RISING
                diff < -5.0 -> ResourceTrend.FALLING
                else -> ResourceTrend.STABLE
            }
        }

    companion object {
        val Empty = ProcessWithHistory(process = AndroidProcess.Empty)

        fun computeIntensity(cpu: Double): Int = when {
            cpu < 5.0 -> 0
            cpu < 15.0 -> 1
            cpu < 35.0 -> 2
            cpu < 60.0 -> 3
            else -> 4
        }

        fun fromHistory(process: AndroidProcess, history: ProcessHistory?): ProcessWithHistory =
            ProcessWithHistory(
                process = process,
                cpuHistory = history?.cpuHistory ?: emptyList(),
                memoryHistory = history?.memoryHistory ?: emptyList(),
            )
    }
}

class ProcessHistory(
    val pid: String,
    val maxSamples: Int = DEFAULT_MAX_SAMPLES,
) {
    companion object {
        const val DEFAULT_MAX_SAMPLES = 15
    }

    private val buffer = ArrayList<ProcessSnapshot>(maxSamples)

    val length: Int get() = buffer.size

    val lastTimestampMillis: Long? get() = buffer.lastOrNull()?.timestampMillis

    val cpuHistory: List<Double> get() = buffer.map { it.cpu }

    val memoryHistory: List<Double> get() = buffer.map { it.memory }

    val snapshots: List<ProcessSnapshot> get() = buffer.toList()

    val currentCpu: Double get() = buffer.lastOrNull()?.cpu ?: 0.0

    val currentMemory: Double get() = buffer.lastOrNull()?.memory ?: 0.0

    val hasEnoughData: Boolean get() = buffer.size >= 2

    val cpuTrend: Double
        get() {
            if (buffer.size < 3) return 0.0
            val start = buffer.size - 3
            val oldest = buffer[start].cpu
            val avg = (buffer[start].cpu + buffer[start + 1].cpu + buffer[start + 2].cpu) / 3.0
            return avg - oldest
        }

    fun addSnapshotFast(
        cpu: Double,
        memory: Double,
        timestampMillis: Long = System.currentTimeMillis(),
    ) {
        addSnapshot(ProcessSnapshot(cpu = cpu, memory = memory, timestampMillis = timestampMillis))
    }

    fun addSnapshot(snapshot: ProcessSnapshot) {
        if (maxSamples <= 0) return
        if (buffer.size >= maxSamples) {
            buffer.removeAt(0)
        }
        buffer.add(snapshot)
    }

    fun clear() {
        buffer.clear()
    }
}

class ProcessHistoryTracker(
    private val maxSamples: Int = ProcessHistory.DEFAULT_MAX_SAMPLES,
    private val staleTimeoutMs: Long = 30_000L,
) {
    private val historyMap = LinkedHashMap<String, ProcessHistory>()
    private val currentPids = HashSet<String>()
    private var updateCount = 0

    fun updateWithProcesses(
        processes: List<AndroidProcess>,
        cpuCores: Int = 1,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<ProcessWithHistory> {
        currentPids.clear()
        val result = ArrayList<ProcessWithHistory>(processes.size)
        val normalizedCores = cpuCores.coerceAtLeast(1)

        for (process in processes) {
            val pid = process.pid
            currentPids.add(pid)

            val history = historyMap.getOrPut(pid) {
                ProcessHistory(pid = pid, maxSamples = maxSamples)
            }

            val rawCpu = process.cpu.toDoubleOrNull() ?: 0.0
            val normalizedCpu = (rawCpu / normalizedCores).coerceIn(0.0, 100.0)
            val formattedCpu = String.format(Locale.US, "%.1f", normalizedCpu)

            history.addSnapshotFast(
                cpu = normalizedCpu,
                memory = parseMemoryFast(process.res),
                timestampMillis = nowMillis,
            )

            val normalizedProcess = if (process.cpu == formattedCpu) {
                process
            } else {
                process.copy(cpu = formattedCpu)
            }

            result.add(ProcessWithHistory.fromHistory(normalizedProcess, history))
        }

        updateCount++
        if (updateCount >= 5) {
            updateCount = 0
            cleanupStaleProcesses(nowMillis)
        }

        return result
    }

    private fun parseMemoryFast(memString: String): Double {
        if (memString.isEmpty()) return 0.0
        val trimmed = memString.trim()
        val memMb = when (val lastChar = trimmed.last().uppercaseChar()) {
            'G', 'M', 'K' -> {
                val number = trimmed.dropLast(1).toDoubleOrNull() ?: 0.0
                when (lastChar) {
                    'G' -> number * 1024.0
                    'M' -> number
                    else -> number / 1024.0
                }
            }
            else -> {
                // ProcessManager emits raw KB from top's RES column when numeric
                val kb = trimmed.toDoubleOrNull() ?: 0.0
                kb / 1024.0
            }
        }
        return ((memMb / 8192.0) * 100.0).coerceIn(0.0, 100.0)
    }

    private fun cleanupStaleProcesses(nowMillis: Long) {
        val threshold = nowMillis - staleTimeoutMs
        val toRemove = historyMap.entries
            .filter { (pid, history) ->
                pid !in currentPids && (history.lastTimestampMillis == null || history.lastTimestampMillis!! < threshold)
            }
            .map { it.key }
        toRemove.forEach { historyMap.remove(it) }
    }

    fun getHistory(pid: String): ProcessHistory? = historyMap[pid]

    fun trackedProcessCount(): Int = historyMap.size

    fun reset() {
        historyMap.clear()
        currentPids.clear()
        updateCount = 0
    }
}
