package com.escapebranch.unfilter.core.logging

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private val LOG_TIME_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm:ss.SSS", Locale.US)
private val EXPORT_TIME_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss", Locale.US)

enum class LogLevel {
    INFO,
    DEBUG,
    ERROR,
}

@Immutable
data class LogEntry(
    val id: Long,
    val timestampMillis: Long,
    val message: String,
    val level: LogLevel = LogLevel.INFO,
    val tag: String? = null,
) {
    val formattedTimestamp: String
        get() = LOG_TIME_FORMATTER.format(
            Instant.ofEpochMilli(timestampMillis).atZone(ZoneId.systemDefault()),
        )

    override fun toString(): String {
        val tagStr = tag?.let { "[$it] " } ?: ""
        return "[$formattedTimestamp] [${level.name}] $tagStr$message"
    }
}

/**
 * Thread-safe application logger. Uses plain ASCII text with zero emojis per AGENTS.md.
 * Implemented as a process-wide singleton so CrashRecoveryActivity can read/export logs without DI.
 */
object LoggingService {
    private const val MAX_LOGS = 2000
    private val lock = Any()
    private var nextId = 1L
    private val buffer = ArrayList<LogEntry>(256)

    private val _logsFlow = MutableStateFlow<List<LogEntry>>(emptyList())
    val logsFlow: StateFlow<List<LogEntry>> = _logsFlow.asStateFlow()

    val logs: List<LogEntry>
        get() = synchronized(lock) { buffer.toList() }

    fun info(message: String, tag: String? = null) {
        addLog(message, LogLevel.INFO, tag)
        Log.i(tag ?: "Unfilter", "[${tag ?: "App"}] INFO: $message")
    }

    fun debug(message: String, tag: String? = null) {
        addLog(message, LogLevel.DEBUG, tag)
        Log.d(tag ?: "Unfilter", "[${tag ?: "App"}] DEBUG: $message")
    }

    fun error(
        message: String,
        tag: String? = null,
        error: Throwable? = null,
    ) {
        val fullMessage = buildString {
            append(message)
            if (error != null) {
                append("\nError: ").append(error.javaClass.simpleName).append(": ").append(error.message)
                append("\nStackTrace:\n").append(error.stackTraceToString().take(1500))
            }
        }
        addLog(fullMessage, LogLevel.ERROR, tag)
        Log.e(tag ?: "Unfilter", "[${tag ?: "App"}] ERROR: $message", error)
    }

    private fun addLog(message: String, level: LogLevel, tag: String?) {
        val sanitized = sanitizeMessage(message)
        synchronized(lock) {
            val entry = LogEntry(
                id = nextId++,
                timestampMillis = System.currentTimeMillis(),
                message = sanitized,
                level = level,
                tag = tag,
            )
            buffer.add(entry)
            if (buffer.size > MAX_LOGS) {
                buffer.removeAt(0)
            }
            _logsFlow.value = buffer.toList()
        }
    }

    private fun sanitizeMessage(raw: String): String =
        raw.replace(Regex("[\\u2600-\\u27BF\\uD83C-\\uDBFF\\uDC00-\\uDFFF]+"), "").trim()

    fun getLogString(): String = logs.joinToString("\n") { it.toString() }

    suspend fun exportLogsZip(context: Context): File = withContext(Dispatchers.IO) {
        val logsDir = File(context.cacheDir, "logs").apply { mkdirs() }
        val now = ZonedDateTime.now()
        val timestamp = EXPORT_TIME_FORMATTER.format(now)
        val txtName = "unfilter-log-$timestamp.txt"
        val zipFile = File(logsDir, "unfilter-log-$timestamp.zip")

        val content = buildString {
            appendLine("Unfilter App Logs - Exported at ${DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(now)}")
            appendLine("--------------------------------------------------")
            val currentLogs = logs
            if (currentLogs.isNotEmpty()) {
                for (entry in currentLogs) {
                    appendLine(entry.toString())
                }
            }
            val lastCrash = File(logsDir, "last_crash.log")
            if (lastCrash.exists()) {
                if (currentLogs.isNotEmpty()) {
                    appendLine()
                    appendLine("=== Persisted Crash Snapshot ===")
                }
                appendLine(lastCrash.readText(Charsets.UTF_8))
            }
        }

        ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
            zos.putNextEntry(ZipEntry(txtName))
            zos.write(content.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        zipFile
    }

    fun persistCrashSnapshotSync(context: Context, throwable: Throwable) {
        try {
            val logsDir = File(context.cacheDir, "logs").apply { mkdirs() }
            val crashFile = File(logsDir, "last_crash.log")
            val content = buildString {
                appendLine("Unfilter Crash Snapshot - ${DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(ZonedDateTime.now())}")
                appendLine("--------------------------------------------------")
                for (entry in logs) {
                    appendLine(entry.toString())
                }
                appendLine("--------------------------------------------------")
                appendLine("Fatal Throwable: ${throwable.javaClass.name}: ${throwable.message}")
                appendLine(throwable.stackTraceToString())
            }
            crashFile.writeText(content, Charsets.UTF_8)
        } catch (_: Throwable) {
        }
    }

    fun clearLogs() {
        synchronized(lock) {
            buffer.clear()
            _logsFlow.value = emptyList()
        }
    }
}
