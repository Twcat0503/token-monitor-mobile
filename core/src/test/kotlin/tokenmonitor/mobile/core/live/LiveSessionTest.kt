package tokenmonitor.mobile.core.live

import tokenmonitor.mobile.core.surface.WindowKey
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class LiveSessionTest {
    private val now = Instant.parse("2026-01-15T08:00:00Z")
    private val key = WindowKey("claude", "session", null)
    private val reset = now.plus(Duration.ofHours(2))

    @Test
    fun `a chosen duration sets the end and ignores the reset`() {
        val session = start(LiveLength.OneHour, reset)

        assertEquals(now.plus(Duration.ofHours(1)), session.endsAt)
        assertEquals(session, session.following(now.plus(Duration.ofMinutes(5)), now))
        assertEquals(session, session.following(now.plus(Duration.ofHours(7)), now))
    }

    @Test
    fun `waiting for the reset ends at the reset`() {
        assertEquals(reset, start(LiveLength.UntilReset, reset).endsAt)
    }

    @Test
    fun `waiting is offered only for a reset ahead and within the longest session`() {
        val timed = listOf(LiveLength.OneHour, LiveLength.ThreeHours, LiveLength.EightHours)

        assertEquals(LiveLength.entries, LiveLength.offered(reset, now))
        assertEquals(LiveLength.entries, LiveLength.offered(now.plus(LiveSession.LONGEST), now))
        listOf(null, now, now.minusSeconds(1), now.plus(LiveSession.LONGEST).plusSeconds(1)).forEach {
            assertEquals(timed, LiveLength.offered(it, now))
            assertNull(LiveSession.start(key, LiveLength.UntilReset, it, now))
        }
    }

    @Test
    fun `no chosen duration outlasts the longest session`() {
        LiveLength.entries.mapNotNull { it.duration }.forEach { assert(it <= LiveSession.LONGEST) }
    }

    @Test
    fun `the end follows small corrections of the reset both ways`() {
        val session = start(LiveLength.UntilReset, reset)

        val later = session.following(reset.plusSeconds(40), now)
        val earlier = later.following(reset.minusSeconds(600), now)

        assertEquals(reset.plusSeconds(40), later.endsAt)
        assertEquals(reset.minusSeconds(600), earlier.endsAt)
        assertEquals(earlier, earlier.following(null, now))
    }

    @Test
    fun `a window that started over early ends the session at once`() {
        val session = start(LiveLength.UntilReset, reset).following(reset, now)

        assertEquals(now, session.following(reset.plus(Duration.ofHours(5)), now).endsAt)
    }

    @Test
    fun `the first word from the hub corrects a saved reset however far it has moved`() {
        val session = start(LiveLength.UntilReset, reset)
        val moved = reset.plus(Duration.ofHours(3))

        val corrected = session.following(moved, now)

        assertEquals(moved, corrected.endsAt)
        assertEquals(now, corrected.following(moved.plus(Duration.ofHours(1)), now).endsAt)
        assertEquals(now.plus(LiveSession.LONGEST), session.following(now.plus(Duration.ofDays(5)), now).endsAt)
        assertEquals(session, session.following(null, now), "no reset sent confirms nothing")
    }

    @Test
    fun `a reset that keeps moving cannot stretch the session past the longest one`() {
        var session = start(LiveLength.UntilReset, now.plus(Duration.ofHours(5)))
        var at = now

        while (at.isBefore(session.endsAt)) {
            at = at.plus(Duration.ofMinutes(10))
            session = session.following(at.plus(Duration.ofHours(5)), at)
        }

        assert(!at.isAfter(now.plus(LiveSession.LONGEST)))
    }

    private fun start(length: LiveLength, resetsAt: Instant?) =
        assertNotNull(LiveSession.start(key, length, resetsAt, now))
}
