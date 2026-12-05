package tokenmonitor.mobile.widget

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.sample.SampleSnapshot
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.data.DisplaySettingsStore
import tokenmonitor.mobile.data.HubSettings
import tokenmonitor.mobile.data.HubSettingsStore
import tokenmonitor.mobile.data.RefreshFailure
import tokenmonitor.mobile.data.RefreshStore
import tokenmonitor.mobile.data.SnapshotStore
import tokenmonitor.mobile.data.displayDataStore
import tokenmonitor.mobile.data.hubDataStore
import tokenmonitor.mobile.data.refreshDataStore
import tokenmonitor.mobile.data.snapshotDataStore
import java.time.Instant

/** What widgets draw from: sample data, nothing to draw yet, or the snapshot saved for the configured hub. */
internal sealed interface WidgetData {
    data object NotConnected : WidgetData

    data object NoSnapshot : WidgetData

    /**
     * [display] carries the currency and rate for amounts. [failedAt] is set when a fetch after this snapshot
     * failed, so the snapshot is older than the user may think.
     */
    data class Loaded(
        val snapshot: StatsSnapshot,
        val fetchedAt: Instant,
        val sample: Boolean,
        val display: DisplaySettings,
        val failedAt: Instant? = null,
    ) : WidgetData
}

/**
 * [data] as read at [now]; reset and stale states are judged against [now]. [refreshing]: a refresh the user asked
 * for is running.
 */
internal data class WidgetFrame(val data: WidgetData, val now: Instant, val refreshing: Boolean = false)

/**
 * Reads the stores the app writes: display settings, the hub address and the saved snapshot (ADR-0008). It never
 * contacts the hub, so a redraw costs no network and works while the app is closed.
 */
internal class WidgetSource(context: Context) {
    private val app = context.applicationContext
    private val display = DisplaySettingsStore(app.displayDataStore)
    private val hub = HubSettingsStore(app.hubDataStore)
    private val refresh = RefreshStore(app.refreshDataStore)

    /**
     * Read again whenever the settings change or a redraw is requested ([WidgetUpdates.redraws]). An open Glance
     * session composes once and only recomposes on state changes, so widgets collect this instead of reading once.
     */
    fun frames(): Flow<WidgetFrame> = combine(
        display.settings,
        hub.settings,
        refresh.failure,
        WidgetUpdates.redraws,
        HubRefreshWork.refreshing,
    ) { d, h, failure, _, refreshing ->
        val now = Instant.now()
        WidgetFrame(read(d, h, failure, now), now, refreshing)
    }

    suspend fun load(now: Instant): WidgetData =
        read(display.settings.first(), hub.settings.first(), refresh.failure.first(), now)

    private suspend fun read(
        display: DisplaySettings,
        hub: HubSettings?,
        failure: RefreshFailure?,
        now: Instant,
    ): WidgetData {
        if (display.sampleMode) {
            return WidgetData.Loaded(SampleSnapshot.create(now), fetchedAt = now, sample = true, display = display)
        }
        if (hub == null) return WidgetData.NotConnected
        val record = SnapshotStore(app.snapshotDataStore).read(hub.address) ?: return WidgetData.NoSnapshot
        val snapshot = withContext(Dispatchers.Default) { record.snapshot() } ?: return WidgetData.NoSnapshot
        val failedAt = failure?.takeIf { it.isFor(hub.address) && it.at.isAfter(record.fetchedAt) }?.at
        return WidgetData.Loaded(snapshot, record.fetchedAt, sample = false, display = display, failedAt = failedAt)
    }
}
