package com.holoraperformance.shielddns

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.holoraperformance.shielddns.data.repository.BlocklistRepository
import com.holoraperformance.shielddns.service.NotificationHelper
import com.holoraperformance.shielddns.worker.WorkScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * Application entry point. Runs in BOTH the main and `:vpn` processes (each gets
 * its own Hilt graph). Logging is planted only in debug builds — release ships
 * with no Timber tree, so log statements are inert (and stripped by R8).
 */
@HiltAndroidApp
class ShieldApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var workScheduler: WorkScheduler
    @Inject lateinit var blocklistRepo: BlocklistRepository

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.LOGGING_ENABLED) {
            Timber.plant(Timber.DebugTree())
        }

        // Notification channels are needed in whichever process posts (the :vpn
        // process posts the foreground notification; main posts nothing critical).
        NotificationHelper(this).createChannels()

        if (isMainProcess()) {
            appScope.launch {
                // Seed built-in blocklists on first run so protection works offline.
                runCatching { blocklistRepo.seedBuiltinsIfNeeded() }
            }
            workScheduler.scheduleAll()
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(if (BuildConfig.LOGGING_ENABLED) android.util.Log.DEBUG else android.util.Log.ERROR)
            .build()

    private fun isMainProcess(): Boolean {
        val pid = android.os.Process.myPid()
        val am = getSystemService(android.app.ActivityManager::class.java) ?: return true
        val procName = am.runningAppProcesses?.firstOrNull { it.pid == pid }?.processName
        return procName == null || procName == packageName
    }
}
