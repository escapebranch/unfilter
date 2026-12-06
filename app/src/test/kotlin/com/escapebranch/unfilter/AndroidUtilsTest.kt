package com.escapebranch.unfilter

import com.escapebranch.unfilter.core.util.AndroidUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class AndroidUtilsTest {

    @Test
    fun `getSdkVersionName maps Android versions accurately`() {
        assertEquals("Android 16", AndroidUtils.getSdkVersionName(36))
        assertEquals("Android 15", AndroidUtils.getSdkVersionName(35))
        assertEquals("Android 14", AndroidUtils.getSdkVersionName(34))
        assertEquals("Android 12L", AndroidUtils.getSdkVersionName(32))
        assertEquals("Pie", AndroidUtils.getSdkVersionName(28))
        assertEquals("Nougat 7.0", AndroidUtils.getSdkVersionName(24))
        assertEquals("API 19", AndroidUtils.getSdkVersionName(19))
    }

    @Test
    fun `formatInstallerName identifies known stores and preserves unknown names`() {
        assertEquals("Google Play Store", AndroidUtils.formatInstallerName("com.android.vending"))
        assertEquals("Samsung Galaxy Store", AndroidUtils.formatInstallerName("com.sec.android.app.samsungapps"))
        assertEquals("F-Droid", AndroidUtils.formatInstallerName("org.fdroid.fdroid"))
        assertEquals("Package Installer (Sideloaded)", AndroidUtils.formatInstallerName("com.android.packageinstaller"))
        assertEquals("CustomStore", AndroidUtils.formatInstallerName("CustomStore"))
    }
}
