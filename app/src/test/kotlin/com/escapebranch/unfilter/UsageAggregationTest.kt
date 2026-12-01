package com.escapebranch.unfilter

import com.escapebranch.unfilter.engine.DailyUsageSnapshot
import com.escapebranch.unfilter.engine.DeviceApp
import com.escapebranch.unfilter.feature.analytics.domain.UsageAggregationService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageAggregationTest {

    private val service = UsageAggregationService()
    private val dayMs = 24L * 60L * 60L * 1000L

    @Test
    fun `aggregateUsageStats merges snapshots strictly older than system oldest date`() {
        val oldestSystem = 10L * dayMs
        val snapshots = listOf(
            DailyUsageSnapshot(date = "d5", timestamp = 5L * dayMs, appUsages = mapOf("com.a" to 100L, "com.old" to 50L)),
            DailyUsageSnapshot(date = "d10", timestamp = 10L * dayMs, appUsages = mapOf("com.a" to 999L)),
            DailyUsageSnapshot(date = "d11", timestamp = 11L * dayMs, appUsages = mapOf("com.a" to 999L)),
        )
        val systemData = mapOf("com.a" to 250L, "com.b" to 300L)

        val result = service.aggregateUsageStats(systemData, snapshots, oldestSystem)

        assertEquals(350L, result["com.a"])
        assertEquals(50L, result["com.old"])
        assertEquals(300L, result["com.b"])
    }

    @Test
    fun `detectDataGap flags gaps strictly greater than two days`() {
        val snapshots = listOf(DailyUsageSnapshot(date = "d1", timestamp = 1L * dayMs, appUsages = emptyMap()))
        assertFalse(service.detectDataGap(snapshots, systemDataOldestMillis = 3L * dayMs))
        assertTrue(service.detectDataGap(snapshots, systemDataOldestMillis = 4L * dayMs))
        assertFalse(service.detectDataGap(emptyList(), systemDataOldestMillis = 10L * dayMs))
    }

    @Test
    fun `sliceTopApps filters by search query sorts descending and separates others`() {
        val apps = listOf(
            DeviceApp(appName = "Alpha", packageName = "com.alpha", totalTimeInForeground = 500L),
            DeviceApp(appName = "Beta", packageName = "com.beta", totalTimeInForeground = 1000L),
            DeviceApp(appName = "Gamma", packageName = "com.gamma", totalTimeInForeground = 250L),
            DeviceApp(appName = "Zero", packageName = "com.zero", totalTimeInForeground = 0L),
        )

        val top2 = service.sliceTopApps(apps, query = "", topCount = 2)
        assertEquals(listOf("Beta", "Alpha"), top2.topApps.map { it.appName })
        assertEquals(1750L, top2.totalUsageMillis)
        assertEquals(250L, top2.otherUsageMillis)

        val searched = service.sliceTopApps(apps, query = "gam", topCount = 5)
        assertEquals(listOf("Gamma"), searched.topApps.map { it.appName })
        assertEquals(250L, searched.totalUsageMillis)
        assertEquals(0L, searched.otherUsageMillis)
    }

    @Test
    fun `formatTrackedPeriod formats days weeks months and years`() {
        assertEquals("5 days", service.formatTrackedPeriod(5L * dayMs))
        assertEquals("2 weeks", service.formatTrackedPeriod(14L * dayMs))
        assertEquals("3 months", service.formatTrackedPeriod(90L * dayMs))
        assertEquals("1 year, 1 month", service.formatTrackedPeriod(400L * dayMs))
    }
}
