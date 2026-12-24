package tokenmonitor.mobile.core.live

import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.core.summary.QuotaSummary
import tokenmonitor.mobile.core.surface.WindowKey
import java.time.Instant

/** The window and end of the last session the user started; null where none was chosen yet. */
data class LiveChoice(val window: WindowKey? = null, val length: LiveLength? = null)

/** The session a start would begin now: [window] as [row] shows it, ending after [length], one of [lengths]. */
class LivePlan(val window: WindowKey, val row: QuotaRow, val lengths: List<LiveLength>, val length: LiveLength) {
    fun start(now: Instant): LiveSession? = LiveSession.start(window, length, row.window.resetsAt, now)

    companion object {
        /**
         * What [choice] says of the [windows] there are, else the [board] window the Overview leads with, else the
         * one with the least left, and the first end on offer. Null without windows.
         */
        fun of(
            windows: List<Pair<WindowKey, QuotaRow>>,
            choice: LiveChoice,
            board: WindowKey?,
            now: Instant,
        ): LivePlan? {
            val tightest = QuotaSummary.tightest(windows.map { it.second })
            val (key, row) = windows.firstOrNull { choice.window?.matches(it.second) == true }
                ?: windows.firstOrNull { board?.matches(it.second) == true }
                ?: windows.firstOrNull { it.second === tightest }
                ?: windows.firstOrNull()
                ?: return null
            val lengths = LiveLength.offered(row.window.resetsAt, now)
            return LivePlan(key, row, lengths, choice.length?.takeIf { it in lengths } ?: lengths.first())
        }
    }
}
