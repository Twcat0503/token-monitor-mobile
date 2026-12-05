package tokenmonitor.mobile.data

import tokenmonitor.mobile.core.hub.HubAddress
import tokenmonitor.mobile.core.hub.StatsResult
import tokenmonitor.mobile.widget.SurfaceUpdates
import java.time.Instant

/**
 * Where every `/api/stats` fetch ends (ADR-0008's single writer): app polling, pull to refresh, a widget's refresh
 * action and background refresh. A success replaces the saved snapshot and clears the failure mark; a failure keeps
 * the snapshot and marks it, so widgets can say the last refresh failed instead of quietly showing old numbers.
 */
class HubRefresher(
    private val snapshots: SnapshotStore,
    private val status: RefreshStore,
    private val surfaces: SurfaceUpdates,
) {
    /** [urgent] redraws surfaces at once, for refreshes the user asked for; polling stays throttled. */
    suspend fun record(hub: HubAddress, result: StatsResult, fetchedAt: Instant, urgent: Boolean) {
        when (result) {
            is StatsResult.Loaded -> {
                snapshots.save(hub, result.body, fetchedAt)
                status.clearFailure()
                surfaces.dataChanged(urgent)
            }

            is StatsResult.Failed -> if (status.recordFailure(hub, fetchedAt)) surfaces.dataChanged(urgent = true)
        }
    }
}
