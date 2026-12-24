package tokenmonitor.mobile.data

import tokenmonitor.mobile.core.hub.HubAddress
import tokenmonitor.mobile.core.hub.StatsResult
import tokenmonitor.mobile.widget.SurfaceUpdates
import java.time.Instant

/**
 * Where every `/api/stats` fetch ends (ADR-0008's single writer): app polling, pull to refresh, a widget's refresh
 * action and background refresh. A success replaces the saved snapshot and clears the failure mark; a failure keeps
 * the snapshot and marks it, so widgets can say the last refresh failed instead of quietly showing old numbers.
 *
 * A fetch can take a minute, and the user may disconnect or change the hub meanwhile, which deletes what was saved
 * from the old one. Its answer is then dropped: nothing of a hub comes back after it was removed.
 */
class HubRefresher(
    private val hubs: HubSettingsStore,
    private val snapshots: SnapshotStore,
    private val status: RefreshStore,
    private val surfaces: SurfaceUpdates,
) {
    /** [urgent] redraws surfaces at once, for refreshes the user asked for; polling stays throttled. */
    suspend fun record(hub: HubAddress, result: StatsResult, fetchedAt: Instant, urgent: Boolean) {
        if (hubs.address() != hub) return
        val atOnce = when (result) {
            is StatsResult.Loaded -> {
                snapshots.save(hub, result.body, fetchedAt)
                status.clearFailure()
                urgent
            }

            is StatsResult.Failed -> if (status.recordFailure(hub, fetchedAt)) true else return
        }
        if (hubs.address() != hub) {
            // Removed between the check above and the write, so the write came after the deletion.
            snapshots.clear(of = hub)
            status.clearFailure()
            return
        }
        surfaces.dataChanged(atOnce)
    }
}
