package tokenmonitor.mobile.core.live

import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.prefs.ViewPrefs
import tokenmonitor.mobile.core.surface.SurfaceReading
import tokenmonitor.mobile.core.surface.WindowReading
import java.time.Instant
import java.time.ZoneId

/**
 * What a live session knows: its rules and the newest [snapshot], received at [receivedAt]. [failing]: the hub has
 * not answered since. [rate] is the latest token rate, from the states of this session only. [workOver]: the newest
 * state said that nothing is at work any more.
 */
data class LiveState(
    val session: LiveSession,
    val snapshot: StatsSnapshot? = null,
    val receivedAt: Instant? = null,
    val failing: Boolean = false,
    val rate: RateReading? = null,
    val workOver: Boolean = false,
) {
    override fun toString(): String = "LiveState(endsAt=${session.endsAt}, failing=$failing)"

    /** [only]: the one computer whose speed is followed. */
    fun received(snapshot: StatsSnapshot, at: Instant, rate: RateReading? = null, only: String? = null): LiveState {
        val window = session.window?.let { SurfaceReading.window(snapshot, it, at) } as? WindowReading.Shown
        return copy(
            session = session.following(window?.row?.window?.resetsAt, at),
            snapshot = snapshot,
            receivedAt = at,
            failing = false,
            rate = rate,
            workOver = WorkSigns.isOver(snapshot, at, only),
        )
    }

    fun failed(): LiveState = copy(failing = true)

    /** Null while the session goes on. */
    fun end(now: Instant): LiveEnd? = when {
        now.isBefore(session.endsAt) -> null
        session.untilReset -> LiveEnd.WindowReset
        else -> LiveEnd.TimeUp
    }

    /** The followed window, or null before the first snapshot and in a session that follows none. */
    fun reading(now: Instant, prefs: ViewPrefs = ViewPrefs()): WindowReading? =
        session.window?.let { key -> snapshot?.let { SurfaceReading.window(it, key, now, prefs) } }

    /**
     * What [prefs] show of the latest token rate, until it is too old for them. A session that shows nothing but the
     * speed drops it sooner once the work is over; beside a window it only ever waits for the next reply.
     */
    fun rate(
        now: Instant,
        prefs: SpeedPrefs = SpeedPrefs(),
        figure: LiveFigure = LiveFigure.OutputSpeed,
    ): RateReading? {
        val stay = when {
            session.window != null -> prefs.inPauses
            workOver -> prefs.afterWork
            else -> prefs.pauseStay
        }
        return rate?.run { copy(until = at.plus(stay.duration)) }
            ?.takeIf { now.isBefore(it.until) }
            ?.from(prefs.source, figure)
    }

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
     * going stale, midnight, which changes how days are written, or [rateGone], when the rate on show is too old.
     */
    fun nextChange(now: Instant, zone: ZoneId, rateGone: Instant? = null): Instant {
        val reset = (reading(now) as? WindowReading.Shown)?.row?.window?.resetsAt
        val stale = snapshot?.let { shown -> receivedAt?.let { SurfaceReading.staleAt(shown, it) } }
        val midnight = now.atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant()
        return listOfNotNull(reset, stale?.plusMillis(1), midnight, rateGone).filter { it.isAfter(now) }
            .fold(session.endsAt, ::minOf)
    }
}
