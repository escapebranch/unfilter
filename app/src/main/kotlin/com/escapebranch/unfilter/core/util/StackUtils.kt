package com.escapebranch.unfilter.core.util

import androidx.compose.ui.graphics.Color

object StackUtils {
    fun getStackColor(stack: String, isDark: Boolean): Color = when (stack.lowercase()) {
        "flutter" -> if (isDark) Color(0xFF5CACEE) else Color(0xFF1E88E5)
        "react native" -> if (isDark) Color(0xFF61DAFB) else Color(0xFF00ACC1)
        "kotlin" -> if (isDark) Color(0xFFB388FF) else Color(0xFF7C4DFF)
        "jetpack compose", "jetpack" -> if (isDark) Color(0xFF42D08D) else Color(0xFF00C853)
        "java" -> if (isDark) Color(0xFFEF9A9A) else Color(0xFFE53935)
        "capacitor" -> if (isDark) Color(0xFF53C1F4) else Color(0xFF119EFF)
        "ionic" -> if (isDark) Color(0xFF90CAF9) else Color(0xFF42A5F5)
        "cordova" -> if (isDark) Color(0xFFB0BEC5) else Color(0xFF78909C)
        "xamarin" -> if (isDark) Color(0xFF81D4FA) else Color(0xFF29B6F6)
        "nativescript" -> if (isDark) Color(0xFF80CBC4) else Color(0xFF26A69A)
        "unity" -> if (isDark) Color(0xFFEDEDED) else Color(0xFF424242)
        "godot" -> if (isDark) Color(0xFF81D4FA) else Color(0xFF039BE5)
        "corona" -> if (isDark) Color(0xFFFFCC80) else Color(0xFFEF6C00)
        else -> if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
    }

    fun getStackAssetPath(stack: String): String = when (stack.lowercase()) {
        "flutter" -> "file:///android_asset/vectors/icon_flutter.svg"
        "react native" -> "file:///android_asset/vectors/icon_reactnative.svg"
        "kotlin" -> "file:///android_asset/vectors/icon_kotlin.svg"
        "jetpack compose", "jetpack" -> "file:///android_asset/vectors/icon_jetpack.svg"
        "java" -> "file:///android_asset/vectors/icon_java.svg"
        "ionic" -> "file:///android_asset/vectors/icon_ionic.svg"
        "cordova" -> "file:///android_asset/vectors/icon_cordova.svg"
        "xamarin" -> "file:///android_asset/vectors/icon_xamarin.svg"
        "nativescript" -> "file:///android_asset/vectors/icon_nativescript.svg"
        "godot" -> "file:///android_asset/vectors/icon_godot.svg"
        "capacitor" -> "file:///android_asset/vectors/icon_capacitorjs.svg"
        "unity" -> "file:///android_asset/vectors/icon_unity.svg"
        else -> "file:///android_asset/vectors/icon_android.svg"
    }
}
