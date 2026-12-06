package com.escapebranch.unfilter

import com.escapebranch.unfilter.engine.AndroidProcess
import com.escapebranch.unfilter.feature.taskmanager.domain.ProcessHistory
import com.escapebranch.unfilter.feature.taskmanager.domain.ProcessHistoryTracker
import com.escapebranch.unfilter.feature.taskmanager.domain.ResourceTrend
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ProcessHistoryTrackerTest {

    @Test
    fun `ring buffer enforces maxSamples cap and preserves chronological order`() {
        val history = ProcessHistory(pid = "101", maxSamples = 15)
        for (i in 1..20) {
            history.addSnapshotFast(cpu = i.toDouble(), memory = i * 0.5, timestampMillis = i * 1000L)
        }
        assertEquals(15, history.length)
        assertEquals((6..20).map { it.toDouble() }, history.cpuHistory)
        assertEquals(20_000L, history.lastTimestampMillis)
    }

    @Test
    fun `tracker normalizes cpu across cores computes trends and prunes stale processes`() {
        val tracker = ProcessHistoryTracker(maxSamples = 15, staleTimeoutMs = 30_000L)

        // First 3 samples rising on 4-core device: 40%, 80%, 240% -> 10%, 20%, 60%
        tracker.updateWithProcesses(
            processes = listOf(AndroidProcess(pid = "10", user = "u0_a1", name = "app.one", cpu = "40.0", res = "100M")),
            cpuCores = 4,
            nowMillis = 1_000L,
        )
        tracker.updateWithProcesses(
            processes = listOf(AndroidProcess(pid = "10", user = "u0_a1", name = "app.one", cpu = "80.0", res = "100M")),
            cpuCores = 4,
            nowMillis = 4_000L,
        )
        val risingResult = tracker.updateWithProcesses(
            processes = listOf(AndroidProcess(pid = "10", user = "u0_a1", name = "app.one", cpu = "240.0", res = "100M")),
            cpuCores = 4,
            nowMillis = 7_000L,
        )

        assertEquals(1, risingResult.size)
        assertEquals("60.0", risingResult.first().process.cpu)
        assertEquals(ResourceTrend.RISING, risingResult.first().cpuTrend)
        assertEquals(4, risingResult.first().intensityLevel)
        assertNotNull(tracker.getHistory("10"))

        // Advance past staleTimeoutMs with another process present; update 5 triggers cleanup
        tracker.updateWithProcesses(
            processes = listOf(AndroidProcess(pid = "20", user = "u0_a2", name = "app.two", cpu = "4.0")),
            cpuCores = 1,
            nowMillis = 50_000L,
        )
        tracker.updateWithProcesses(
            processes = listOf(AndroidProcess(pid = "20", user = "u0_a2", name = "app.two", cpu = "4.0")),
            cpuCores = 1,
            nowMillis = 55_000L,
        )

        assertNull(tracker.getHistory("10"))
        assertNotNull(tracker.getHistory("20"))
    }
}
