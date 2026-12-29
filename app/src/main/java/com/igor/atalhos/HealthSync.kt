package com.igor.atalhos

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class HealthSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            HealthRepository.syncNow(applicationContext)
            Widgets.updateAllHealth(applicationContext)
            Result.success()
        } catch (_: Throwable) {
            Result.success()
        }
    }
}

object HealthSyncScheduler {
    private const val WORK_NAME = "atalhos_health_periodic_sync"
    const val ACTION_HEALTH_REFRESH = "com.igor.atalhos.HEALTH_REFRESH"

    fun schedulePeriodic(ctx: Context) {
        try {
            val req = PeriodicWorkRequestBuilder<HealthSyncWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(ctx.applicationContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req,
            )
        } catch (_: Throwable) {
            // Ignora em ambientes de teste (Robolectric sem WorkManager inicializado).
        }
    }
}

class HealthSyncReceiver : BroadcastReceiver() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext
        val pr = goAsync()
        scope.launch {
            try {
                HealthSyncScheduler.schedulePeriodic(app)
                HealthRepository.syncNow(app)
                Widgets.updateAllHealth(app)
                HealthLiveSyncService.startIfEnabled(app)
            } catch (_: Throwable) {
                // Nunca derruba o receiver.
            } finally {
                pr?.finish()
            }
        }
    }
}
