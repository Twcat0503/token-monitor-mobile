package tokenmonitor.mobile.core.surface

import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.prefs.ViewPrefs
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.core.summary.QuotaSummary
import java.time.Instant
import java.time.ZoneId

/** What a single-window surface shows, decided from a saved snapshot alone (ADR-0008). */
sealed interface WindowReading {
    /** The hub reports no window with a known share left. */
    data object NoLimits : WindowReading

    /** The user picked a window that this snapshot no longer contains. */
    data object ChosenGone : WindowReading

    /**
     * [resetPassed]: the window's reset time is behind [now][SurfaceReading.window]; its quota has been refilled
     * by an unknown amount, so surfaces show it as unknown instead of the saved share.
     */
    data class Shown(val row: QuotaRow, val chosen: Boolean, val resetPassed: Boolean) : WindowReading
}

object SurfaceReading {
    /** The window [choice] names, or the tightest window when there is no choice, as the Overview picks it. */
    fun window(
        snapshot: StatsSnapshot,
        choice: WindowKey?,
        now: Instant,
        prefs: ViewPrefs = ViewPrefs(),
    ): WindowReading {
        val rows = QuotaSummary.rows(snapshot, now, prefs)
        val row = if (choice != null) {
            rows.firstOrNull(choice::matches) ?: return WindowReading.ChosenGone
        } else {
            QuotaSummary.tightest(rows) ?: return WindowReading.NoLimits
        }
        val resetPassed = row.window.resetsAt?.let { !it.isAfter(now) } == true
        return WindowReading.Shown(row, chosen = choice != null, resetPassed = resetPassed)
    }

    /**
     * The windows a single-window surface can follow, one per [WindowKey], in the Overview's order. Windows the hub
     * marks `showMeter = false` (absolute-amount buckets such as credits) have no share to show and are left out.
     */
    fun choices(
        snapshot: StatsSnapshot,
        now: Instant,
        prefs: ViewPrefs = ViewPrefs(),
    ): List<Pair<WindowKey, QuotaRow>> = QuotaSummary.rows(snapshot, now, prefs)
        .filter { it.window.showMeter != false }
        .mapNotNull { row -> WindowKey.of(row)?.let { it to row } }
        .distinctBy { it.first }

    /**
     * When saved data turns stale: the hub's own data time (or the fetch time when the hub sends none) plus the
     * hub's `staleAfterMs`. Null when the hub gives no threshold, so nothing is marked stale on a guess.
     */
    fun staleAt(snapshot: StatsSnapshot, fetchedAt: Instant): Instant? =
        snapshot.staleAfterMs?.let { (snapshot.updatedAt ?: fetchedAt).plusMillis(it) }

    fun isStale(snapshot: StatsSnapshot, fetchedAt: Instant, now: Instant): Boolean =
        staleAt(snapshot, fetchedAt)?.isBefore(now) == true

    /**
     * The next moment a surface drawn from this snapshot changes without new data: a window's reset time, the
     * stale switch, or the local midnight that ends the fetch's day or month ([UsageReading]). Surfaces schedule a
     * local redraw for it instead of redrawing every minute.
     */
    fun nextChange(
        snapshot: StatsSnapshot,
        fetchedAt: Instant,
        now: Instant,
        zone: ZoneId,
        prefs: ViewPrefs = ViewPrefs(),
    ): Instant? {
        val resets = QuotaSummary.rows(snapshot, now, prefs).mapNotNull { it.window.resetsAt }
        val others = listOfNotNull(staleAt(snapshot, fetchedAt), UsageReading.nextTurn(snapshot, fetchedAt, now, zone))
        return (resets + others).filter { it.isAfter(now) }.minOrNull()
    }
}
