package com.escapebranch.unfilter

import android.app.Application
import android.os.Process
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import com.escapebranch.unfilter.core.crash.CrashRecoveryActivity
import com.escapebranch.unfilter.core.logging.LoggingService
import com.escapebranch.unfilter.core.preferences.UserPreferencesRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.system.exitProcess

@HiltAndroidApp
class UnfilterApplication : Application(), SingletonImageLoader.Factory {

    @Inject
    lateinit var prefsRepository: UserPreferencesRepository

    @Inject
    lateinit var imageLoader: ImageLoader

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun newImageLoader(context: PlatformContext): ImageLoader = imageLoader

    override fun onCreate() {
        installCrashHandler()
        super.onCreate()
        LoggingService.info("Unfilter application initialized", tag = "App")
        appScope.launch {
            try {
                prefsRepository.migrateFromFlutterIfNeeded()
            } catch (e: Exception) {
                LoggingService.error("Flutter preferences migration failed", tag = "Prefs", error = e)
            }
        }
    }

    private fun installCrashHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                LoggingService.error(
                    "Uncaught exception on thread ${thread.name}",
                    tag = "GlobalError",
                    error = throwable,
                )
                LoggingService.persistCrashSnapshotSync(this, throwable)
                CrashRecoveryActivity.launch(this, throwable)
                Process.killProcess(Process.myPid())
                exitProcess(10)
            } catch (_: Throwable) {
                defaultHandler?.uncaughtException(thread, throwable)
            }
        }
    }
}
