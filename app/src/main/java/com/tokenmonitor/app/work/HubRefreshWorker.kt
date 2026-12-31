package com.tokenmonitor.app.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tokenmonitor.app.data.HubPreferences
import com.tokenmonitor.app.data.SessionAlertManager
import com.tokenmonitor.app.data.TokenMonitorApi
import com.tokenmonitor.app.data.WidgetSnapshotStore
import com.tokenmonitor.app.widget.TokenMonitorWidget
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class HubRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val preferences = HubPreferences(applicationContext)
        val url = preferences.hubUrl.first().trim()
        val secret = preferences.hubSecret.first()
        if (url.isEmpty()) return Result.success()
        val api = TokenMonitorApi(url, secret)
        return try {
            val stats = api.getStats().getOrNull() ?: return Result.retry()
            WidgetSnapshotStore.saveIfChanged(
                applicationContext,
                WidgetSnapshotStore.buildFromStats(stats)
            )
            TokenMonitorWidget.refreshAll(applicationContext)
            runCatching { SessionAlertManager.update(applicationContext, stats) }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        } finally {
            runCatching { api.close() }
        }
    }
}

object HubRefreshScheduler {

    private const val UNIQUE_PERIODIC = "hub_refresh_periodic"
    private const val UNIQUE_NOW = "hub_refresh_now"

    fun schedule(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val periodic = PeriodicWorkRequestBuilder<HubRefreshWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        val workManager = WorkManager.getInstance(context)
        workManager.enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC,
            ExistingPeriodicWorkPolicy.KEEP,
            periodic
        )
        val now = OneTimeWorkRequestBuilder<HubRefreshWorker>()
            .setConstraints(constraints)
            .build()
        workManager.enqueueUniqueWork(UNIQUE_NOW, ExistingWorkPolicy.KEEP, now)
    }

    fun refreshNow(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val now = OneTimeWorkRequestBuilder<HubRefreshWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_NOW,
            ExistingWorkPolicy.REPLACE,
            now
        )
    }
}
