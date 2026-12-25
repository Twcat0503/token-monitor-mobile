package tokenmonitor.mobile.core.live

import tokenmonitor.mobile.core.sample.SampleSnapshot
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.core.surface.SurfaceReading
import tokenmonitor.mobile.core.surface.WindowKey
import java.time.Duration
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
        assertEquals(least, plan(LiveChoice(), board = null).row?.remainingShare)
    }

    @Test
    fun `a remembered end is used only where the window offers it`() {
        fun of(reset: Instant?, length: LiveLength?): LivePlan {
            val (key, row) = windows.first()
            val moved: QuotaRow = row.copy(window = row.window.copy(resetsAt = reset))
            return LivePlan.of(listOf(key to moved), LiveChoice(key, length), null, now)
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

    @Test
    fun `the speed alone needs no window and waits for no reset`() {
        val chosen = plan(LiveChoice(windows[1].first, LiveLength.EightHours, speedOnly = true), board = null)

        assertNull(chosen.window)
        assertNull(chosen.row)
        assertTrue(chosen.asChosen)
        assertFalse(LiveLength.UntilReset in chosen.lengths)
        val session = assertNotNull(chosen.start(now))
        assertNull(session.window)
        assertEquals(now.plus(Duration.ofHours(8)), session.endsAt)

        val replaced = plan(LiveChoice(length = LiveLength.UntilReset, speedOnly = true), board = null)
        assertEquals(LiveLength.OneHour, replaced.length)
        assertFalse(replaced.asChosen)
    }

    @Test
    fun `without windows the speed is what is left, but nobody chose it`() {
        for (choice in listOf(LiveChoice(), LiveChoice(window = windows[1].first))) {
            val plan = LivePlan.of(emptyList(), choice, board = null, now)

            assertNull(plan.window)
            assertFalse(plan.asChosen)
        }
        assertTrue(LivePlan.of(emptyList(), LiveChoice(speedOnly = true), board = null, now).asChosen)
    }

    private fun plan(choice: LiveChoice, board: WindowKey?) = LivePlan.of(windows, choice, board, now)
}
