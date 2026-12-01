package com.escapebranch.unfilter

import com.escapebranch.unfilter.core.util.Formatters
import com.escapebranch.unfilter.feature.analytics.presentation.usage.formatHoursMinutes
import com.escapebranch.unfilter.feature.analytics.presentation.usage.formatStorageSize
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun `formatBytes formats bytes kilobytes megabytes and gigabytes`() {
        assertEquals("512 B", Formatters.formatBytes(512L))
        assertEquals("2.0 KB", Formatters.formatBytes(2048L))
        assertEquals("5.5 MB", Formatters.formatBytes((5.5 * 1024 * 1024).toLong()))
        assertEquals("1.50 GB", Formatters.formatBytes((1.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun `formatNumber inserts grouping separators`() {
        assertEquals("1,234,567", Formatters.formatNumber(1_234_567))
        assertEquals("0", Formatters.formatNumber(0))
    }

    @Test
    fun `formatDurationMs formats seconds minutes and hours`() {
        assertEquals("45s", Formatters.formatDurationMs(45_000L))
        assertEquals("12m", Formatters.formatDurationMs(12L * 60_000L))
        assertEquals("2h 5m", Formatters.formatDurationMs((2L * 60L + 5L) * 60_000L))
    }

    @Test
    fun `analytics formatters handle zero and boundary values`() {
        assertEquals("0 B", formatStorageSize(0L))
        assertEquals("0 B", formatStorageSize(-10L))
        assertEquals("1.0 GB", formatStorageSize(1024L * 1024L * 1024L))
        assertEquals("0m", formatHoursMinutes(0L))
        assertEquals("1h 30m", formatHoursMinutes(90L * 60_000L))
    }
}
