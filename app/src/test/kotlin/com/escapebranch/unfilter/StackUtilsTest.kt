package com.escapebranch.unfilter

import com.escapebranch.unfilter.core.util.StackUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class StackUtilsTest {

    @Test
    fun `asset paths resolve case-insensitively with android default fallback`() {
        assertEquals("file:///android_asset/vectors/icon_flutter.svg", StackUtils.getStackAssetPath("Flutter"))
        assertEquals("file:///android_asset/vectors/icon_reactnative.svg", StackUtils.getStackAssetPath("react native"))
        assertEquals("file:///android_asset/vectors/icon_jetpack.svg", StackUtils.getStackAssetPath("Jetpack Compose"))
        assertEquals("file:///android_asset/vectors/icon_jetpack.svg", StackUtils.getStackAssetPath("Jetpack"))
        assertEquals("file:///android_asset/vectors/icon_kotlin.svg", StackUtils.getStackAssetPath("Kotlin"))
        assertEquals("file:///android_asset/vectors/icon_android.svg", StackUtils.getStackAssetPath("CustomEngine"))
    }

    @Test
    fun `stack colors adapt between dark and light themes`() {
        assertNotEquals(
            StackUtils.getStackColor("Flutter", isDark = true),
            StackUtils.getStackColor("Flutter", isDark = false),
        )
        assertNotEquals(
            StackUtils.getStackColor("Kotlin", isDark = true),
            StackUtils.getStackColor("Kotlin", isDark = false),
        )
        assertNotEquals(
            StackUtils.getStackColor("Unknown", isDark = true),
            StackUtils.getStackColor("Unknown", isDark = false),
        )
    }
}
