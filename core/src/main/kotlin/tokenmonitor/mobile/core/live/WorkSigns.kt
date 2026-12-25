package tokenmonitor.mobile.core.live

import tokenmonitor.mobile.core.model.DeviceSummary
import tokenmonitor.mobile.core.model.StatsSnapshot
import java.time.Duration
import java.time.Instant

/**
 * What the hub's sessions say about work going on, with the rules of upstream's `src/shared/sessionLive.js` (MIT),
 * described in docs/research/hub-api.md, "Sessions at work".
 */
object WorkSigns {
    /** A session that was quiet for longer says nothing about now. */
    private val RECENT: Duration = Duration.ofMinutes(10)

    /**
     * Whether every recent session has finished its turn or waits for its user. False without a recent session, and
     * for tools that do not report the end of a turn: no word is not a sign that the work is over. [only]: the
     * [ref][DeviceSummary.ref] of the one computer to look at.
     */
    fun isOver(snapshot: StatsSnapshot, at: Instant, only: String? = null): Boolean {
        val periods = if (only == null) snapshot.periods else snapshot.devices?.firstOrNull { it.ref == only }?.periods
        val recent = periods?.today?.sessions.orEmpty().values
            .filter { session -> session.lastUsedAt?.isBefore(at.minus(RECENT)) == false }
        return recent.isNotEmpty() && recent.all { it.turnEnded == true || it.waitingForInput == true }
    }
}
