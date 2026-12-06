package com.escapebranch.unfilter

import android.Manifest
import com.escapebranch.unfilter.engine.AndroidProcess
import com.escapebranch.unfilter.engine.SensorDiagnosticsManager
import com.escapebranch.unfilter.feature.analytics.presentation.usage.resolveCustomDateRangeWindow
import com.escapebranch.unfilter.feature.info.parseDeeplinkComponents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class MigrationAndFeatureFixesTest {

    @Test
    fun parseDeeplinkComponents_handlesOpaqueMailtoTelSms() {
        val mailto = parseDeeplinkComponents("mailto:user@example.com?subject=Hello")
        assertNotNull(mailto)
        assertEquals("mailto", mailto!!.scheme)
        assertEquals("", mailto.host)
        assertEquals("user@example.com", mailto.path)
        assertEquals("subject=Hello", mailto.query)
        assertEquals("", mailto.fragment)

        val tel = parseDeeplinkComponents("tel:+1234567890")
        assertNotNull(tel)
        assertEquals("tel", tel!!.scheme)
        assertEquals("+1234567890", tel.path)
        assertEquals("", tel.query)

        val sms = parseDeeplinkComponents("sms:+1234567890?body=Hi")
        assertNotNull(sms)
        assertEquals("sms", sms!!.scheme)
        assertEquals("+1234567890", sms.path)
        assertEquals("body=Hi", sms.query)
    }

    @Test
    fun parseDeeplinkComponents_handlesHierarchicalAndInvalid() {
        val https = parseDeeplinkComponents("https://unfilter.app/apps/details?id=com.foo#top")
        assertNotNull(https)
        assertEquals("https", https!!.scheme)
        assertEquals("unfilter.app", https.host)
        assertEquals("/apps/details", https.path)
        assertEquals("id=com.foo", https.query)
        assertEquals("top", https.fragment)

        val custom = parseDeeplinkComponents("myapp://open/item/42")
        assertNotNull(custom)
        assertEquals("myapp", custom!!.scheme)
        assertEquals("open", custom.host)
        assertEquals("/item/42", custom.path)

        assertNull(parseDeeplinkComponents("not a url"))
    }

    @Test
    fun resolveCustomDateRangeWindow_mapsUtcPickerDatesToLocalBoundariesAcrossTimezones() {
        val utcStart = LocalDate.of(2026, 3, 10).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val utcEnd = LocalDate.of(2026, 3, 10).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

        val kolkata = ZoneId.of("Asia/Kolkata")
        val singleDayIst = resolveCustomDateRangeWindow(utcStart, utcEnd, kolkata)
        assertEquals(1, singleDayIst.windowDays)
        assertEquals(
            LocalDate.of(2026, 3, 10),
            Instant.ofEpochMilli(singleDayIst.startMillis).atZone(kolkata).toLocalDate(),
        )
        assertEquals(
            LocalDate.of(2026, 3, 10),
            Instant.ofEpochMilli(singleDayIst.endMillis).atZone(kolkata).toLocalDate(),
        )
        assertEquals(0, Instant.ofEpochMilli(singleDayIst.startMillis).atZone(kolkata).hour)
        assertEquals(23, Instant.ofEpochMilli(singleDayIst.endMillis).atZone(kolkata).hour)

        val ny = ZoneId.of("America/New_York")
        val utcEndMulti = LocalDate.of(2026, 3, 12).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val multiDayEst = resolveCustomDateRangeWindow(utcStart, utcEndMulti, ny)
        assertEquals(3, multiDayEst.windowDays)
        assertEquals(
            LocalDate.of(2026, 3, 10),
            Instant.ofEpochMilli(multiDayEst.startMillis).atZone(ny).toLocalDate(),
        )
        assertEquals(
            LocalDate.of(2026, 3, 12),
            Instant.ofEpochMilli(multiDayEst.endMillis).atZone(ny).toLocalDate(),
        )
    }

    @Test
    fun permissionDisplayName_mapsRuntimeConstants() {
        assertEquals(
            "Activity Recognition",
            SensorDiagnosticsManager.permissionDisplayName(Manifest.permission.ACTIVITY_RECOGNITION),
        )
        assertEquals(
            "Body Sensors",
            SensorDiagnosticsManager.permissionDisplayName(Manifest.permission.BODY_SENSORS),
        )
    }

    @Test
    fun androidProcess_formattedMemory_parsesTopUnitsAndRawKb() {
        assertEquals("333.0 MB", AndroidProcess(pid = "1", user = "u0_a1", name = "app", res = "333M").formattedMemory)
        assertEquals("5.5 MB", AndroidProcess(pid = "2", user = "u0_a2", name = "app", res = "5.5M").formattedMemory)
        assertEquals("1.2 GB", AndroidProcess(pid = "3", user = "u0_a3", name = "app", res = "1.2G").formattedMemory)
        assertEquals("512 KB", AndroidProcess(pid = "4", user = "u0_a4", name = "app", res = "512K").formattedMemory)
        assertEquals("2.0 MB", AndroidProcess(pid = "5", user = "u0_a5", name = "app", res = "2048").formattedMemory)
        assertEquals("0 KB", AndroidProcess(pid = "6", user = "u0_a6", name = "app", res = "0").formattedMemory)
    }
}
