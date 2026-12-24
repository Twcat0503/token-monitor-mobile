package tokenmonitor.mobile.core.live

import tokenmonitor.mobile.core.sample.SampleSnapshot
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.core.surface.SurfaceReading
import tokenmonitor.mobile.core.surface.WindowKey
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LivePlanTest {
    private val now = Instant.parse("2026-01-15T08:00:00Z")
    private val windows = SurfaceReading.choices(SampleSnapshot.create(now), now)

    @Test
    fun `the last choice comes before the board, and the board before the tightest`() {
        val last = windows[1].first
        val board = windows[2].first

        assertEquals(last, plan(LiveChoice(window = last), board).window)
        assertEquals(board, plan(LiveChoice(), board).window)
        assertEquals(board, plan(LiveChoice(window = WindowKey("gone", "session", null)), board).window)
        val least = windows.mapNotNull { it.second.remainingShare }.min()
        assertEquals(least, plan(LiveChoice(), board = null).row.remainingShare)
        assertNull(LivePlan.of(emptyList(), LiveChoice(last), board, now))
    }

    @Test
    fun `a remembered end is used only where the window offers it`() {
        fun of(reset: Instant?, length: LiveLength?): LivePlan {
            val (key, row) = windows.first()
            val moved: QuotaRow = row.copy(window = row.window.copy(resetsAt = reset))
            return assertNotNull(LivePlan.of(listOf(key to moved), LiveChoice(key, length), null, now))
        }
        val soon = now.plusSeconds(3_600)
        val far = now.plus(LiveSession.LONGEST).plusSeconds(60)

        assertEquals(LiveLength.EightHours, of(soon, LiveLength.EightHours).length)
        assertEquals(LiveLength.UntilReset, of(soon, LiveLength.UntilReset).length)
        assertEquals(soon, of(soon, LiveLength.UntilReset).start(now)?.endsAt)
        assertEquals(LiveLength.OneHour, of(far, LiveLength.UntilReset).length)
        assertEquals(LiveLength.UntilReset, of(soon, null).length)
        assertEquals(LiveLength.OneHour, of(null, null).length)

        assertTrue(of(soon, LiveLength.UntilReset).asChosen)
        assertTrue(of(null, null).asChosen, "nothing was chosen, so nothing was replaced")
        assertFalse(of(far, LiveLength.UntilReset).asChosen)
    }

    @Test
    fun `a window that stands in for the chosen one says so`() {
        val last = windows[1].first

        assertTrue(plan(LiveChoice(window = last), board = null).asChosen)
        assertFalse(plan(LiveChoice(window = WindowKey("gone", "session", null)), board = last).asChosen)
    }

    private fun plan(choice: LiveChoice, board: WindowKey?) = assertNotNull(LivePlan.of(windows, choice, board, now))
}
