package tokenmonitor.mobile.core.live

import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.core.summary.QuotaSummary
import tokenmonitor.mobile.core.surface.WindowKey
import java.time.Instant

/**
 * The window and end of the last session the user started; null where none was chosen yet. With [speedOnly] the
 * session follows no window, and [window] is the one to go back to.
 */
data class LiveChoice(val window: WindowKey? = null, val length: LiveLength? = null, val speedOnly: Boolean = false)

/**
 * The session a start would begin now: [window] as [row] shows it, or the token speed alone when both are null,
 * ending after [length], one of [lengths]. [asChosen]: false when the window or end the user chose is not there any
 * more and another one stands in for it.
 */
class LivePlan(
    val window: WindowKey?,
    val row: QuotaRow?,
    val lengths: List<LiveLength>,
    val length: LiveLength,
    val asChosen: Boolean,
) {
    fun start(now: Instant): LiveSession? = LiveSession.start(window, length, row?.window?.resetsAt, now)

    companion object {
        /**
         * What [choice] says of the [windows] there are, else the [board] window the Overview leads with, else the
         * one with the least left, and the first end on offer. Without windows only the token speed is left, which
         * nobody chose then.
         */
        fun of(
            windows: List<Pair<WindowKey, QuotaRow>>,
            choice: LiveChoice,
            board: WindowKey?,
            now: Instant,
        ): LivePlan {
            if (choice.speedOnly || windows.isEmpty()) {
                val lengths = LiveLength.offered(resetsAt = null, now)
                val length = choice.length?.takeIf { it in lengths } ?: lengths.first()
                val asChosen = choice.speedOnly && (choice.length ?: length) == length
                return LivePlan(null, null, lengths, length, asChosen)
            }
            val tightest = QuotaSummary.tightest(windows.map { it.second })
            val (key, row) = windows.firstOrNull { choice.window?.matches(it.second) == true }
                ?: windows.firstOrNull { board?.matches(it.second) == true }
                ?: windows.firstOrNull { it.second === tightest }
                ?: windows.first()
            val lengths = LiveLength.offered(row.window.resetsAt, now)
            val length = choice.length?.takeIf { it in lengths } ?: lengths.first()
            val asChosen = choice.window?.matches(row) != false && (choice.length ?: length) == length
            return LivePlan(key, row, lengths, length, asChosen)
        }
    }
}
