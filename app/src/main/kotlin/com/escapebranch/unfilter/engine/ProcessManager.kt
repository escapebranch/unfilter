package com.escapebranch.unfilter.engine

import android.util.Log
import java.io.BufferedReader
import java.io.InputStreamReader
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProcessManager @Inject constructor() {

    companion object {
        private const val TAG = "ProcessManager"
    }

    fun getRunningProcesses(): List<AndroidProcess> {
        val processes = mutableListOf<AndroidProcess>()
        try {
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", "top -b -n 2 -d 1"))
            BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                var line: String?
                val headerIndexMap = mutableMapOf<String, Int>()
                var count = 0
                val maxProcesses = 400

                while (reader.readLine().also { line = it } != null) {
                    val trimmed = line?.trim() ?: continue
                    if (trimmed.isEmpty()) continue

                    if (trimmed.startsWith("Tasks:") || trimmed.startsWith("Mem:") ||
                        trimmed.startsWith("Swap:") || trimmed.startsWith("User") || trimmed.contains("System")
                    ) {
                        continue
                    }

                    if (trimmed.contains("PID") && (trimmed.contains("USER") || trimmed.contains("CPU"))) {
                        val headers = trimmed.split("\\s+".toRegex())
                        headerIndexMap.clear()
                        var hasMergedCpuColumn = false
                        headers.forEachIndexed { index, col ->
                            var normalized = col.uppercase()
                                .replace("%", "")
                                .replace("[", "")
                                .replace("]", "")
                            if (normalized.length > 3 && normalized.endsWith("CPU")) {
                                if (normalized.startsWith("S")) hasMergedCpuColumn = true
                                normalized = "CPU"
                            }
                            if (normalized.length > 3 && normalized.endsWith("MEM")) {
                                normalized = "MEM"
                            }
                            headerIndexMap[normalized] = index
                        }
                        headerIndexMap["_HAS_MERGED_CPU"] = if (hasMergedCpuColumn) 1 else 0
                        processes.clear()
                        count = 0
                        continue
                    }

                    if (headerIndexMap.isNotEmpty() && count < maxProcesses) {
                        val parts = trimmed.split("\\s+".toRegex())
                        if (parts.size >= headerIndexMap.size - 2) {
                            try {
                                val hasMergedCpu = headerIndexMap["_HAS_MERGED_CPU"] == 1
                                val cpuOffset = if (hasMergedCpu) 1 else 0

                                val pidIdx = headerIndexMap["PID"]
                                val userIdx = headerIndexMap["USER"] ?: headerIndexMap["UID"]
                                val cpuIdx = headerIndexMap["CPU"]?.let { it + cpuOffset }
                                val memIdx = headerIndexMap["MEM"]?.let { it + cpuOffset }
                                val resIdx = headerIndexMap["RES"] ?: headerIndexMap["RSS"]
                                val thrIdx = headerIndexMap["THR"] ?: headerIndexMap["S"]
                                val statusIdx = headerIndexMap["S"]
                                val nameIdx = (headerIndexMap["ARGS"] ?: headerIndexMap["NAME"] ?: headerIndexMap["COMMAND"])
                                    ?.let { it + cpuOffset } ?: (parts.size - 1)

                                if (pidIdx != null && pidIdx < parts.size) {
                                    val pidStr = parts[pidIdx]
                                    if (pidStr.toIntOrNull() == null) continue

                                    val user = if (userIdx != null && userIdx < parts.size) parts[userIdx] else "?"
                                    val cpuStr = (if (cpuIdx != null && cpuIdx < parts.size) parts[cpuIdx] else "0.0").replace("%", "")
                                    val memStr = (if (memIdx != null && memIdx < parts.size) parts[memIdx] else "0.0").replace("%", "")
                                    val resStr = if (resIdx != null && resIdx < parts.size) parts[resIdx] else "0"
                                    val threads = if (thrIdx != null && thrIdx < parts.size) parts[thrIdx].toIntOrNull() else null
                                    val status = if (statusIdx != null && statusIdx < parts.size) parts[statusIdx] else "S"

                                    val namePart = if (nameIdx < parts.size) {
                                        parts.subList(nameIdx, parts.size).joinToString(" ")
                                    } else {
                                        parts.last()
                                    }
                                    val shortName = namePart.split("/").last().split(" ").first()

                                    processes.add(
                                        AndroidProcess(
                                            pid = pidStr,
                                            user = user,
                                            name = shortName,
                                            cpu = cpuStr,
                                            mem = memStr,
                                            res = resStr,
                                            status = status,
                                            threads = threads,
                                            args = namePart,
                                        ),
                                    )
                                    count++
                                }
                            } catch (_: Exception) {
                            }
                        }
                    }
                }
            }
            process.waitFor()
        } catch (e: Exception) {
            Log.e(TAG, "[ProcessManager] ERROR: Error running top: ${e.message}", e)
        }

        if (processes.isEmpty()) {
            return getProcessesViaPs()
        }

        return processes.sortedByDescending { it.cpuUsage }
    }

    private fun getProcessesViaPs(): List<AndroidProcess> {
        val processes = mutableListOf<AndroidProcess>()
        try {
            val process = Runtime.getRuntime().exec(arrayOf("ps", "-A", "-o", "PID,USER,RSS,VSZ,NAME"))
            BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                reader.readLine()
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val parts = line?.trim()?.split("\\s+".toRegex()) ?: continue
                    if (parts.size < 5) continue
                    processes.add(
                        AndroidProcess(
                            pid = parts[0],
                            user = parts[1],
                            res = parts[2],
                            vsz = parts[3],
                            name = parts.last(),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
        }
        return processes
    }
}
