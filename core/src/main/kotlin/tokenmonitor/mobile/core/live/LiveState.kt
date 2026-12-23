package tokenmonitor.mobile.core.live

import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.prefs.ViewPrefs
import tokenmonitor.mobile.core.surface.SurfaceReading
import tokenmonitor.mobile.core.surface.WindowReading
import java.time.Instant
import java.time.ZoneId

/**
 * What a live session knows: its rules and the newest [snapshot], received at [receivedAt]. [failing]: the hub has
 * not answered since. [rate] is the latest token rate, from the states of this session only.
 */
data class LiveState(
    val session: LiveSession,
    val snapshot: StatsSnapshot? = null,
    val receivedAt: Instant? = null,
    val failing: Boolean = false,
    val rate: RateReading? = null,
) {
    override fun toString(): String = "LiveState(endsAt=${session.endsAt}, failing=$failing)"

    fun received(snapshot: StatsSnapshot, at: Instant, rate: RateReading? = null): LiveState {
        val window = SurfaceReading.window(snapshot, session.window, at) as? WindowReading.Shown
        return copy(
            session = session.following(window?.row?.window?.resetsAt, at),
            snapshot = snapshot,
            receivedAt = at,
            failing = false,
            rate = rate,
        )
    }

    fun failed(): LiveState = copy(failing = true)

    /** Null while the session goes on. */
    fun end(now: Instant): LiveEnd? = when {
        now.isBefore(session.endsAt) -> null
        session.untilReset -> LiveEnd.WindowReset
        else -> LiveEnd.TimeUp
    }

    /** The followed window, or null before the first snapshot. */
    fun reading(now: Instant, prefs: ViewPrefs = ViewPrefs()): WindowReading? =
        snapshot?.let { SurfaceReading.window(it, session.window, now, prefs) }

    /** The latest token rate, until it is too old to show. */
    fun rate(now: Instant): TokenRate? = rate?.takeIf { now.isBefore(it.until) }?.rate

    /** The time the figures are from when they may be out of date, else null. */
    fun outdatedSince(now: Instant): Instant? {
        val snapshot = snapshot ?: return null
        val receivedAt = receivedAt ?: return null
        return when {
            failing -> receivedAt
            SurfaceReading.isStale(snapshot, receivedAt, now) -> snapshot.updatedAt ?: receivedAt
            else -> null
        }
    }

    /**
     * The next moment the notification changes without news from the hub: the end, the window's reset, the figures
     * going stale, or midnight, which changes how days are written; with [rateShown] also a rate getting too old.
     */
    fun nextChange(now: Instant, zone: ZoneId, rateShown: Boolean = false): Instant {
        val reset = (reading(now) as? WindowReading.Shown)?.row?.window?.resetsAt
        val stale = snapshot?.let { shown -> receivedAt?.let { SurfaceReading.staleAt(shown, it) } }
        val midnight = now.atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant()
        val rateGone = rate?.until?.takeIf { rateShown }
        return listOfNotNull(reset, stale?.plusMillis(1), midnight, rateGone).filter { it.isAfter(now) }
            .fold(session.endsAt, ::minOf)
    }
}
