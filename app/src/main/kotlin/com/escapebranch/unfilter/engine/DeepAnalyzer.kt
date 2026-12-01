package com.escapebranch.unfilter.engine

import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.ByteArrayInputStream
import java.io.File
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.Properties
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeepAnalyzer @Inject constructor() {

    fun analyze(
        pkg: PackageInfo,
        pm: PackageManager,
        preOpenedZip: ZipFile? = null,
    ): DeepAnalysisResult {
        val appInfo = pkg.applicationInfo ?: return DeepAnalysisResult()
        val installer = getInstallerPackageName(pkg.packageName, pm) ?: "Unknown"

        val signatures = getSignatures(pkg)
        var sha1: String? = null
        var sha256: String? = null
        if (signatures.isNotEmpty()) {
            val cert = signatures[0]
            sha1 = getFingerprint(cert, "SHA-1")
            sha256 = getFingerprint(cert, "SHA-256")
        }

        val techVersions = mutableMapOf<String, String>()
        val apkPath = appInfo.sourceDir
        if (preOpenedZip != null) {
            detectVersionsFromZip(preOpenedZip, techVersions)
        } else if (apkPath != null && File(apkPath).exists()) {
            try {
                ZipFile(File(apkPath)).use { zip ->
                    detectVersionsFromZip(zip, techVersions)
                }
            } catch (_: Exception) {
            }
        }

        val splitNames = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appInfo.splitNames?.toList() ?: emptyList()
        } else {
            emptyList()
        }

        return DeepAnalysisResult(
            installerStore = installer,
            signingSha1 = sha1,
            signingSha256 = sha256,
            kotlinVersion = techVersions["Kotlin"],
            activitiesCount = pkg.activities?.size ?: 0,
            servicesCount = pkg.services?.size ?: 0,
            receiversCount = pkg.receivers?.size ?: 0,
            providersCount = pkg.providers?.size ?: 0,
            splitApks = splitNames,
            techVersions = techVersions.toMap(),
        )
    }

    private fun detectVersionsFromZip(zip: ZipFile, techVersions: MutableMap<String, String>) {
        detectKotlinVersion(zip)?.let { techVersions["Kotlin"] = it }
        detectReactNativeVersion(zip)?.let { techVersions["React Native"] = it }
        detectUnityVersion(zip)?.let { techVersions["Unity"] = it }
        detectFlutterVersion(zip)?.let { techVersions["Flutter"] = it }
        detectCordovaVersion(zip)?.let { techVersions["Cordova"] = it }
    }

    private fun getInstallerPackageName(packageName: String, pm: PackageManager): String? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(packageName)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun getSignatures(pkg: PackageInfo): List<ByteArray> {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = pkg.signingInfo ?: return emptyList()
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners.map { it.toByteArray() }
                } else {
                    signingInfo.signingCertificateHistory.map { it.toByteArray() }
                }
            } else {
                @Suppress("DEPRECATION")
                pkg.signatures?.map { it.toByteArray() } ?: emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun getFingerprint(signature: ByteArray, algorithm: String): String {
        return try {
            val certFactory = CertificateFactory.getInstance("X509")
            val x509Cert = certFactory.generateCertificate(ByteArrayInputStream(signature)) as X509Certificate
            val md = MessageDigest.getInstance(algorithm)
            val digest = md.digest(x509Cert.encoded)
            digest.joinToString(":") { "%02X".format(it) }
        } catch (_: Exception) {
            "Error"
        }
    }

    private fun detectKotlinVersion(zip: ZipFile): String? {
        try {
            val entry = zip.getEntry("META-INF/maven/org.jetbrains.kotlin/kotlin-stdlib/pom.properties")
                ?: return null
            zip.getInputStream(entry).use { stream ->
                val props = Properties()
                props.load(stream)
                return props.getProperty("version")
            }
        } catch (_: Exception) {
        }
        return null
    }

    private fun detectFlutterVersion(zip: ZipFile): String? {
        try {
            val abis = arrayOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
            var libEntry: ZipEntry? = null
            for (abi in abis) {
                libEntry = zip.getEntry("lib/$abi/libflutter.so")
                if (libEntry != null) break
            }
            if (libEntry != null) {
                zip.getInputStream(libEntry).use { stream ->
                    val buffer = ByteArray(32 * 1024)
                    val read = stream.read(buffer)
                    if (read > 0) {
                        val content = String(buffer, 0, read)
                        val match = "Flutter (\\d+\\.\\d+\\.\\d+)".toRegex().find(content)
                        if (match != null) return match.groupValues[1]
                    }
                }
            }
        } catch (_: Exception) {
        }
        return null
    }

    private fun detectReactNativeVersion(zip: ZipFile): String? {
        try {
            val entry = zip.getEntry("assets/index.android.bundle") ?: return null
            zip.getInputStream(entry).use { stream ->
                val buffer = ByteArray(4096)
                val read = stream.read(buffer)
                if (read > 0) {
                    val header = String(buffer, 0, read)
                    if (header.contains("Hermes")) {
                        val match = "Hermes JavaScript bytecode, version (\\d+)".toRegex().find(header)
                        return if (match != null) {
                            "Hermes Bytecode v${match.groupValues[1]}"
                        } else {
                            "Hermes Enabled"
                        }
                    }
                    return "Standard Bundle"
                }
            }
        } catch (_: Exception) {
        }
        return null
    }

    private fun detectUnityVersion(zip: ZipFile): String? {
        try {
            val entry = zip.getEntry("assets/bin/Data/ProjectSettings")
                ?: zip.getEntry("assets/bin/Data/globalgamemanagers")
                ?: zip.getEntry("assets/bin/Data/data.unity3d")
                ?: return null
            zip.getInputStream(entry).use { stream ->
                val buffer = ByteArray(8192)
                val read = stream.read(buffer)
                if (read > 0) {
                    val text = String(buffer, 0, read)
                    val match = "(\\d+\\.\\d+\\.\\d+[a-z]\\d+)".toRegex().find(text)
                    if (match != null) return match.groupValues[1]
                }
            }
        } catch (_: Exception) {
        }
        return null
    }

    private fun detectCordovaVersion(zip: ZipFile): String? {
        try {
            val entry = zip.getEntry("assets/www/cordova.js") ?: return null
            zip.getInputStream(entry).use { stream ->
                val buffer = ByteArray(4096)
                val read = stream.read(buffer)
                if (read > 0) {
                    val text = String(buffer, 0, read)
                    val match = "PLATFORM_VERSION_BUILD_LABEL\\s*=\\s*['\"]([\\d.]+)['\"]".toRegex().find(text)
                    if (match != null) return match.groupValues[1]
                }
            }
        } catch (_: Exception) {
        }
        return null
    }
}
