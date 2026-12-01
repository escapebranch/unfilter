package com.escapebranch.unfilter.engine

import android.content.pm.ApplicationInfo
import java.io.File
import java.io.InputStream
import java.util.zip.ZipFile
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StackDetector @Inject constructor() {

    private val kotlinMetadataBytes = "Lkotlin/Metadata;".toByteArray(Charsets.UTF_8)
    private val composeMarkerBytes = "Landroidx/compose/ui/".toByteArray(Charsets.UTF_8)

    fun detectStackAndLibs(
        appInfo: ApplicationInfo,
        preOpenedZip: ZipFile? = null,
    ): Pair<String, List<String>> {
        val apkPath = appInfo.sourceDir
        if (apkPath == null || !File(apkPath).exists()) {
            return Pair("Unknown", emptyList())
        }

        val apkPaths = mutableListOf(apkPath)
        appInfo.splitSourceDirs?.let { apkPaths.addAll(it) }

        val libs = mutableSetOf<String>()
        var isKotlin = false
        var hasFlutterAssets = false
        var hasReactNativeBundle = false
        var hasXamarin = false
        var hasIonic = false
        var hasUnity = false
        var hasGodot = false
        var hasCapacitor = false
        var hasCordova = false
        var hasNativeScript = false
        var hasCorona = false

        fun mergeResult(res: ScanResult) {
            if (res.hasFlutterAssets) hasFlutterAssets = true
            if (res.hasReactNativeBundle) hasReactNativeBundle = true
            if (res.hasXamarin) hasXamarin = true
            if (res.hasIonic) hasIonic = true
            if (res.hasUnity) hasUnity = true
            if (res.hasGodot) hasGodot = true
            if (res.hasCapacitor) hasCapacitor = true
            if (res.hasCordova) hasCordova = true
            if (res.hasNativeScript) hasNativeScript = true
            if (res.hasCorona) hasCorona = true
            if (res.isKotlin) isKotlin = true
        }

        for (path in apkPaths) {
            val file = File(path)
            if (!file.exists() || !file.canRead()) continue

            try {
                if (preOpenedZip != null && path == apkPath) {
                    mergeResult(scanZipEntries(preOpenedZip, libs))
                } else {
                    ZipFile(file).use { zip ->
                        mergeResult(scanZipEntries(zip, libs))
                    }
                }
            } catch (_: Exception) {
            }
        }

        var stack = when {
            libs.contains("flutter") || hasFlutterAssets -> "Flutter"
            libs.contains("reactnativejni") || libs.contains("hermes") || hasReactNativeBundle -> "React Native"
            libs.contains("unity") || hasUnity -> "Unity"
            libs.contains("godot_android") || hasGodot -> "Godot"
            hasXamarin -> "Xamarin"
            hasNativeScript -> "NativeScript"
            hasCapacitor -> "Capacitor"
            hasIonic -> "Ionic"
            hasCordova -> "Cordova"
            hasCorona -> "Corona"
            else -> "Native"
        }

        if (stack == "Native") {
            stack = if (isKotlin) {
                if (deepScanForString(apkPaths, composeMarkerBytes, preOpenedZip)) "Jetpack" else "Kotlin"
            } else {
                if (deepScanForString(apkPaths, kotlinMetadataBytes, preOpenedZip)) {
                    if (deepScanForString(apkPaths, composeMarkerBytes, preOpenedZip)) "Jetpack" else "Kotlin"
                } else {
                    "Java"
                }
            }
        }

        return Pair(stack, libs.toList())
    }

    private data class ScanResult(
        var isKotlin: Boolean = false,
        var hasFlutterAssets: Boolean = false,
        var hasReactNativeBundle: Boolean = false,
        var hasXamarin: Boolean = false,
        var hasIonic: Boolean = false,
        var hasUnity: Boolean = false,
        var hasGodot: Boolean = false,
        var hasCapacitor: Boolean = false,
        var hasCordova: Boolean = false,
        var hasNativeScript: Boolean = false,
        var hasCorona: Boolean = false,
    )

    private fun scanZipEntries(zip: ZipFile, libs: MutableSet<String>): ScanResult {
        val result = ScanResult()
        val entries = zip.entries()
        while (entries.hasMoreElements()) {
            val entry = entries.nextElement()
            val name = entry.name

            if (!result.isKotlin) {
                if (name.endsWith(".kotlin_module") ||
                    name.startsWith("kotlin/") ||
                    name.startsWith("META-INF/services/kotlin") ||
                    name.startsWith("META-INF/kotlin") ||
                    name.endsWith(".kotlin_builtins")
                ) {
                    result.isKotlin = true
                }
            }

            if (name.startsWith("lib/") && name.endsWith(".so")) {
                val fileName = name.substringAfterLast('/')
                if (fileName.startsWith("lib") && fileName.endsWith(".so") && fileName.length > 6) {
                    libs.add(fileName.substring(3, fileName.length - 3))
                }
            }

            when {
                name.contains("flutter_assets") || name.endsWith("libapp.so") || name.endsWith("app.so") ->
                    result.hasFlutterAssets = true
                name.contains("index.android.bundle") ->
                    result.hasReactNativeBundle = true
                name.contains("libmonodroid.so") || name.contains("assemblies/Mono.Android.dll") ->
                    result.hasXamarin = true
                name.contains("ionic.js") || name.contains("ionic.css") || name.contains("ionicons") ->
                    result.hasIonic = true
                name.contains("libgodot_android.so") ->
                    result.hasGodot = true
                name.contains("libunity.so") ->
                    result.hasUnity = true
                name.endsWith("capacitor.config.json") || name.contains("public/capacitor.js") ->
                    result.hasCapacitor = true
                name.contains("www/cordova.js") ->
                    result.hasCordova = true
                name.contains("libNativeScript.so") || name.contains("app/tns_modules") ->
                    result.hasNativeScript = true
                name.contains("libcorona.so") || name.endsWith("main.lua") ->
                    result.hasCorona = true
            }
        }
        return result
    }

    private fun deepScanForString(
        apkPaths: List<String>,
        pattern: ByteArray,
        preOpenedZip: ZipFile? = null,
    ): Boolean {
        for (path in apkPaths) {
            if (Thread.currentThread().isInterrupted) return false
            val file = File(path)
            if (!file.exists()) continue

            try {
                if (preOpenedZip != null && path == apkPaths[0]) {
                    if (scanZipForBytes(preOpenedZip, pattern)) return true
                } else {
                    ZipFile(file).use { zip ->
                        if (scanZipForBytes(zip, pattern)) return true
                    }
                }
            } catch (_: Exception) {
            }
        }
        return false
    }

    private fun scanZipForBytes(zip: ZipFile, pattern: ByteArray): Boolean {
        val maxDexSize = 50L * 1024 * 1024
        val entries = zip.entries()
        while (entries.hasMoreElements()) {
            if (Thread.currentThread().isInterrupted) return false
            val entry = entries.nextElement()
            if (entry.name.endsWith(".dex")) {
                if (entry.size > maxDexSize) continue
                zip.getInputStream(entry).use { stream ->
                    if (scanStreamForBytes(stream, pattern)) return true
                }
            }
        }
        return false
    }

    private fun scanStreamForBytes(stream: InputStream, pattern: ByteArray): Boolean {
        val bufferSize = 64 * 1024
        val buffer = ByteArray(bufferSize)
        var bytesRead: Int
        val tailSize = pattern.size - 1
        var carryOverLength = 0

        while (stream.read(buffer, carryOverLength, bufferSize - carryOverLength).also { bytesRead = it } != -1) {
            if (Thread.currentThread().isInterrupted) return false
            val validBytes = carryOverLength + bytesRead
            if (indexOf(buffer, validBytes, pattern) != -1) return true

            if (validBytes >= tailSize) {
                System.arraycopy(buffer, validBytes - tailSize, buffer, 0, tailSize)
                carryOverLength = tailSize
            } else {
                carryOverLength = validBytes
            }
        }
        return false
    }

    private fun indexOf(data: ByteArray, length: Int, pattern: ByteArray): Int {
        if (pattern.isEmpty()) return 0
        if (length < pattern.size) return -1
        val firstByte = pattern[0]
        val maxI = length - pattern.size

        for (i in 0..maxI) {
            if (data[i] != firstByte) continue
            var found = true
            for (j in 1 until pattern.size) {
                if (data[i + j] != pattern[j]) {
                    found = false
                    break
                }
            }
            if (found) return i
        }
        return -1
    }
}
