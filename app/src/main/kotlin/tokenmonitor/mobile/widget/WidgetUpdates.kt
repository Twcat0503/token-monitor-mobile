package tokenmonitor.mobile.widget

import android.content.Context
import android.os.SystemClock
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.core.surface.SurfaceReading
import tokenmonitor.mobile.log.AppLog
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/** What the app tells its surfaces after the saved snapshot or the data source changed. */
fun interface SurfaceUpdates {
    /** [urgent] skips the throttle: a disconnect, a hub switch or sample mode must not wait. */
    fun dataChanged(urgent: Boolean)
}

/**
 * Redraws widgets from the saved snapshot, at most about once a minute so polling cannot redraw them more often
 * (ADR-0008), and plans a local redraw for the next reset or stale time. None of this contacts the hub.
 */
class WidgetUpdates(context: Context) : SurfaceUpdates {
    private val work = WorkManager.getInstance(context.applicationContext)

    override fun dataChanged(urgent: Boolean) {
        val sinceLast = SystemClock.elapsedRealtime() - lastRedraw.get()
        val wait = if (urgent) 0L else (THROTTLE_MS - sinceLast).coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<WidgetRedrawWorker>()
            .setInitialDelay(wait, TimeUnit.MILLISECONDS)
            .build()
        // A trailing redraw already waiting will read the newest snapshot when it runs, so it is kept.
        val policy = if (wait == 0L) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP
        work.enqueueUniqueWork(REDRAW, policy, request)
    }

    fun scheduleLocalRedraw() {
        val request = OneTimeWorkRequestBuilder<WidgetRedrawWorker>()
            .setInputData(workDataOf(KEY_REDRAW to false))
            .build()
        work.enqueueUniqueWork(PLAN, ExistingWorkPolicy.REPLACE, request)
    }

    internal companion object {
        const val REDRAW = "widgets-redraw"
        const val PLAN = "widgets-plan"
        const val LOCAL = "widgets-local"
        const val KEY_REDRAW = "redraw"
        const val THROTTLE_MS = 60_000L

        /** A redraw scheduled a few seconds after the moment, so the reset or stale time is surely behind it. */
        val LOCAL_MARGIN: Duration = Duration.ofSeconds(5)

        val lastRedraw = AtomicLong(-THROTTLE_MS)

        /** Bumped on every redraw so widgets with an open Glance session read the stores again. */
        val redraws = MutableStateFlow(0L)
    }
}

/**
 * Redraws every placed widget, then plans the next local redraw. A local redraw runs as this same worker under
 * its own unique name and only asks for a redraw, so it never replaces itself while it runs.
 */
class WidgetRedrawWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    private val work = WorkManager.getInstance(applicationContext)

    override suspend fun doWork(): Result {
        val placed = GlanceAppWidgetManager(applicationContext).getGlanceIds(SingleWindowWidget::class.java)
        if (placed.isEmpty()) {
            work.cancelUniqueWork(WidgetUpdates.LOCAL)
            return Result.success()
        }
        if (tags.contains(WidgetUpdates.LOCAL)) {
            WidgetUpdates(applicationContext).dataChanged(urgent = true)
            return Result.success()
        }
        if (inputData.getBoolean(WidgetUpdates.KEY_REDRAW, true)) {
            WidgetUpdates.redraws.update { it + 1 }
            SingleWindowWidget().updateAll(applicationContext)
            WidgetUpdates.lastRedraw.set(SystemClock.elapsedRealtime())
            AppLog.d(LogArea.Widget) { "widgets redrawn count=${placed.size}" }
        }
        planNext()
        return Result.success()
    }

    private suspend fun planNext() {
        val now = Instant.now()
        val data = WidgetSource(applicationContext).load(now)
        val next = (data as? WidgetData.Loaded)
            ?.takeUnless { it.sample }
            ?.let { SurfaceReading.nextChange(it.snapshot, it.fetchedAt, now) }
        if (next == null) {
            work.cancelUniqueWork(WidgetUpdates.LOCAL)
            return
        }
        val delay = Duration.between(now, next).plus(WidgetUpdates.LOCAL_MARGIN)
        val request = OneTimeWorkRequestBuilder<WidgetRedrawWorker>()
            .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
            .addTag(WidgetUpdates.LOCAL)
            .build()
        work.enqueueUniqueWork(WidgetUpdates.LOCAL, ExistingWorkPolicy.REPLACE, request)
        AppLog.d(LogArea.Widget) { "local redraw planned inMinutes=${delay.toMinutes()}" }
    }
}
