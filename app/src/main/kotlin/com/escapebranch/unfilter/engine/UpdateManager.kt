package com.escapebranch.unfilter.engine

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.compose.runtime.Immutable
import com.escapebranch.unfilter.BuildConfig
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestAppUpdateInfo
import com.google.android.play.core.ktx.requestReview
import com.google.android.play.core.review.ReviewManagerFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class InAppUpdateAvailability {
    AVAILABLE,
    IN_PROGRESS,
    NOT_AVAILABLE,
    UNKNOWN,
}

enum class InAppUpdateInstallStatus {
    CANCELED,
    DOWNLOADED,
    DOWNLOADING,
    FAILED,
    INSTALLED,
    INSTALLING,
    PENDING,
    UNKNOWN,
}

@Immutable
data class InAppUpdateInfo(
    val availability: InAppUpdateAvailability = InAppUpdateAvailability.NOT_AVAILABLE,
    val availableVersionCode: Int = 0,
    val updatePriority: Int = 0,
    val isFlexibleUpdateAllowed: Boolean = false,
    val isImmediateUpdateAllowed: Boolean = false,
    val bytesDownloaded: Long = 0L,
    val totalBytesToDownload: Long = 0L,
    val clientVersionStalenessDays: Int? = null,
    val installStatus: InAppUpdateInstallStatus = InAppUpdateInstallStatus.UNKNOWN,
)

@Immutable
data class InAppUpdateInstallState(
    val status: InAppUpdateInstallStatus = InAppUpdateInstallStatus.UNKNOWN,
    val bytesDownloaded: Long = 0L,
    val totalBytesToDownload: Long = 0L,
    val installErrorCode: Int = 0,
)

@Singleton
class UpdateManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(context)
    private val reviewManager = ReviewManagerFactory.create(context)
    private var installStateUpdatedListener: InstallStateUpdatedListener? = null

    private val _installState = MutableStateFlow(InAppUpdateInstallState())
    val installState: StateFlow<InAppUpdateInstallState> = _installState.asStateFlow()

    companion object {
        private const val TAG = "UpdateManager"
    }

    suspend fun checkForUpdate(): InAppUpdateInfo {
        if (BuildConfig.DEBUG) {
            return InAppUpdateInfo(availability = InAppUpdateAvailability.NOT_AVAILABLE)
        }
        return try {
            val info = appUpdateManager.requestAppUpdateInfo()
            InAppUpdateInfo(
                availability = mapAvailability(info.updateAvailability()),
                availableVersionCode = info.availableVersionCode(),
                updatePriority = info.updatePriority(),
                isFlexibleUpdateAllowed = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE),
                isImmediateUpdateAllowed = info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE),
                bytesDownloaded = info.bytesDownloaded(),
                totalBytesToDownload = info.totalBytesToDownload(),
                clientVersionStalenessDays = info.clientVersionStalenessDays(),
                installStatus = mapInstallStatus(info.installStatus()),
            )
        } catch (e: Exception) {
            Log.w(TAG, "[UpdateManager] WARN: Play update check failed: ${e.message}")
            InAppUpdateInfo(availability = InAppUpdateAvailability.UNKNOWN)
        }
    }

    fun startFlexibleUpdate(
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        onResult: (started: Boolean, error: String?) -> Unit = { _, _ -> },
    ) {
        appUpdateManager.appUpdateInfo
            .addOnSuccessListener { info ->
                if (info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
                    registerInstallStateListener()
                    try {
                        appUpdateManager.startUpdateFlowForResult(
                            info,
                            launcher,
                            AppUpdateOptions.defaultOptions(AppUpdateType.FLEXIBLE),
                        )
                        onResult(true, null)
                    } catch (e: Exception) {
                        Log.e(TAG, "[UpdateManager] ERROR: Failed to start flexible update: ${e.message}", e)
                        onResult(false, e.message)
                    }
                } else {
                    onResult(false, "Update is no longer available")
                }
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "[UpdateManager] WARN: Failed to resolve Play update flow: ${e.message}")
                onResult(false, e.message)
            }
    }

    fun handleOnResume(launcher: ActivityResultLauncher<IntentSenderRequest>) {
        appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
            if (info.installStatus() == InstallStatus.DOWNLOADED) {
                _installState.value = InAppUpdateInstallState(
                    status = InAppUpdateInstallStatus.DOWNLOADED,
                    bytesDownloaded = info.bytesDownloaded(),
                    totalBytesToDownload = info.totalBytesToDownload(),
                )
            }
            if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                try {
                    appUpdateManager.startUpdateFlowForResult(
                        info,
                        launcher,
                        AppUpdateOptions.defaultOptions(AppUpdateType.IMMEDIATE),
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "[UpdateManager] ERROR: Failed to resume immediate update: ${e.message}", e)
                }
            }
        }
    }

    fun completeUpdate() {
        appUpdateManager.completeUpdate()
    }

    suspend fun requestReviewFlow(activity: Activity) {
        try {
            val reviewInfo = reviewManager.requestReview()
            reviewManager.launchReview(activity, reviewInfo)
        } catch (e: Exception) {
            Log.w(TAG, "[UpdateManager] WARN: Review flow unavailable: ${e.message}")
        }
    }

    private fun registerInstallStateListener() {
        if (installStateUpdatedListener != null) return
        val listener = InstallStateUpdatedListener { state ->
            _installState.value = InAppUpdateInstallState(
                status = mapInstallStatus(state.installStatus()),
                bytesDownloaded = state.bytesDownloaded(),
                totalBytesToDownload = state.totalBytesToDownload(),
                installErrorCode = state.installErrorCode(),
            )
        }
        installStateUpdatedListener = listener
        appUpdateManager.registerListener(listener)
    }

    fun unregisterListener() {
        installStateUpdatedListener?.let {
            appUpdateManager.unregisterListener(it)
            installStateUpdatedListener = null
        }
    }

    private fun mapAvailability(availability: Int): InAppUpdateAvailability = when (availability) {
        UpdateAvailability.UPDATE_AVAILABLE -> InAppUpdateAvailability.AVAILABLE
        UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> InAppUpdateAvailability.IN_PROGRESS
        UpdateAvailability.UPDATE_NOT_AVAILABLE -> InAppUpdateAvailability.NOT_AVAILABLE
        else -> InAppUpdateAvailability.UNKNOWN
    }

    private fun mapInstallStatus(status: Int): InAppUpdateInstallStatus = when (status) {
        InstallStatus.CANCELED -> InAppUpdateInstallStatus.CANCELED
        InstallStatus.DOWNLOADED -> InAppUpdateInstallStatus.DOWNLOADED
        InstallStatus.DOWNLOADING -> InAppUpdateInstallStatus.DOWNLOADING
        InstallStatus.FAILED -> InAppUpdateInstallStatus.FAILED
        InstallStatus.INSTALLED -> InAppUpdateInstallStatus.INSTALLED
        InstallStatus.INSTALLING -> InAppUpdateInstallStatus.INSTALLING
        InstallStatus.PENDING -> InAppUpdateInstallStatus.PENDING
        else -> InAppUpdateInstallStatus.UNKNOWN
    }
}
