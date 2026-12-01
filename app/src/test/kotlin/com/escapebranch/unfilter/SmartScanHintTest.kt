package com.escapebranch.unfilter

import com.escapebranch.unfilter.feature.home.data.SmartScanHintManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartScanHintTest {

    @Test
    fun `smart scan hint triggers strictly on 2nd, 4th, and 8th app opens when apps exist`() {
        assertFalse(SmartScanHintManager.shouldShowForSession(openCount = 1, dismissedSession = 0, hasApps = true))
        assertTrue(SmartScanHintManager.shouldShowForSession(openCount = 2, dismissedSession = 0, hasApps = true))
        assertFalse(SmartScanHintManager.shouldShowForSession(openCount = 3, dismissedSession = 2, hasApps = true))
        assertTrue(SmartScanHintManager.shouldShowForSession(openCount = 4, dismissedSession = 2, hasApps = true))
        assertFalse(SmartScanHintManager.shouldShowForSession(openCount = 5, dismissedSession = 4, hasApps = true))
        assertFalse(SmartScanHintManager.shouldShowForSession(openCount = 7, dismissedSession = 4, hasApps = true))
        assertTrue(SmartScanHintManager.shouldShowForSession(openCount = 8, dismissedSession = 4, hasApps = true))
        assertFalse(SmartScanHintManager.shouldShowForSession(openCount = 9, dismissedSession = 8, hasApps = true))
    }

    @Test
    fun `smart scan hint stays hidden if already dismissed for session or no apps`() {
        assertFalse(SmartScanHintManager.shouldShowForSession(openCount = 2, dismissedSession = 2, hasApps = true))
        assertFalse(SmartScanHintManager.shouldShowForSession(openCount = 4, dismissedSession = 4, hasApps = true))
        assertFalse(SmartScanHintManager.shouldShowForSession(openCount = 8, dismissedSession = 8, hasApps = true))
        assertFalse(SmartScanHintManager.shouldShowForSession(openCount = 2, dismissedSession = 0, hasApps = false))
    }
}
