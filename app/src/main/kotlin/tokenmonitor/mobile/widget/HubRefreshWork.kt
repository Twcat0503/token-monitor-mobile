package tokenmonitor.mobile.widget

import android.content.Context
import android.os.Build
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import tokenmonitor.mobile.core.hub.HubClient
import tokenmonitor.mobile.core.hub.StatsResult
import tokenmonitor.mobile.core.hub.fetchStats
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.data.BackgroundRefresh
import tokenmonitor.mobile.data.DisplaySettingsStore
import tokenmonitor.mobile.data.HubRefresher
import tokenmonitor.mobile.data.HubSettingsStore
import tokenmonitor.mobile.data.RefreshStore
import tokenmonitor.mobile.data.SnapshotStore
import tokenmonitor.mobile.data.displayDataStore
import tokenmonitor.mobile.data.hubDataStore
import tokenmonitor.mobile.data.refreshDataStore
import tokenmonitor.mobile.data.snapshotDataStore
import tokenmonitor.mobile.log.AppLog
import tokenmonitor.mobile.ui.logName
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * The two ways a fetch starts without the app open: a widget's refresh action, which the user asked for, and the
 * optional background schedule (ADR-0008). Both run [HubRefreshWorker]; neither uses a foreground service, which
 * AGENTS.md keeps for live mode.
 */
object HubRefreshWork {
    private const val NOW = "hub-refresh-now"
    private const val BACKGROUND = "hub-refresh-background"
    internal const val KEY_BACKGROUND = "background"

    /** True while a refresh the user asked for runs, so widgets can dim their refresh action. */
    internal val refreshing = MutableStateFlow(false)

    /**
     * One fetch now. Expedited from Android 12, where it needs no foreground notification; on older versions it runs
     * as ordinary work, which the system usually starts within seconds after a tap. It has no network constraint:
     * offline, it fails at once and the widgets say so, instead of a tap that seems to do nothing.
     */
    fun refreshNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<HubRefreshWorker>()
            .setInputData(workDataOf(KEY_BACKGROUND to false))
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                }
            }
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(NOW, ExistingWorkPolicy.KEEP, request)
    }

    /** Starts, changes or stops the periodic background refresh to match [settings]. */
    fun schedule(context: Context, settings: BackgroundRefresh) {
        val work = WorkManager.getInstance(context)
        if (!settings.enabled) {
            work.cancelUniqueWork(BACKGROUND)
            return
        }
        val network = if (settings.unmeteredOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
        val request = PeriodicWorkRequestBuilder<HubRefreshWorker>(settings.intervalMinutes.toLong(), TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(network).build())
            .setInputData(workDataOf(KEY_BACKGROUND to true))
            .build()
        work.enqueueUniquePeriodicWork(BACKGROUND, ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}

/** A widget's refresh action. */
class RefreshCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        HubRefreshWork.refreshNow(context)
    }
}

/**
 * Fetches `/api/stats` once with the saved hub settings and records the outcome through [HubRefresher]. It does
 * nothing in sample mode or without a hub, and a background run skips the fetch when no widget is placed.
 */
class HubRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext
        val background = inputData.getBoolean(HubRefreshWork.KEY_BACKGROUND, false)
        if (DisplaySettingsStore(app.displayDataStore).settings.first().sampleMode) return Result.success()
        val hubs = HubSettingsStore(app.hubDataStore)
        val hub = hubs.settings.first() ?: return Result.success()
        if (background && Widgets.placed(app) == 0) return Result.success()
        val updates = WidgetUpdates(app)
        if (!background) {
            HubRefreshWork.refreshing.value = true
            updates.dataChanged(urgent = true)
        }
        try {
            val result = withContext(Dispatchers.IO) {
                HubClient(hub.address, hub.secret, http = HubClient.defaultHttpClient()).fetchStats()
            }
            val refresher = HubRefresher(
                hubs,
                SnapshotStore(app.snapshotDataStore),
                RefreshStore(app.refreshDataStore),
                updates,
            )
            refresher.record(hub.address, result, Instant.now(), urgent = true)
            when (result) {
                is StatsResult.Loaded -> AppLog.i(LogArea.Widget, "refresh done background=$background")

                is StatsResult.Failed ->
                    AppLog.w(LogArea.Widget, "refresh failed background=$background reason=${result.reason.logName()}")
            }
        } finally {
            if (!background) {
                HubRefreshWork.refreshing.value = false
                updates.dataChanged(urgent = true)
            }
        }
        return Result.success()
    }
}
