package tokenmonitor.mobile.core.live

import tokenmonitor.mobile.core.model.Identity
import tokenmonitor.mobile.core.model.LimitWindow
import tokenmonitor.mobile.core.model.Limits
import tokenmonitor.mobile.core.model.Periods
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.parse.HubParser
import tokenmonitor.mobile.core.parse.ParseResult
import tokenmonitor.mobile.core.surface.WindowKey
import tokenmonitor.mobile.core.surface.WindowReading
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LiveStateTest {
    private val now = Instant.parse("2026-01-15T08:00:00Z")
    private val utc = ZoneOffset.UTC
    private val reset = now.plus(Duration.ofHours(2))
    private val key = WindowKey("claude", "session", null)

    @Test
    fun `a timed session ends when its time is up, not at the reset`() {
        val state = state(LiveLength.ThreeHours).received(snapshot(reset), now)

        assertNull(state.end(reset))
        assertNull(state.end(now.plus(Duration.ofHours(3)).minusMillis(1)))
        assertEquals(LiveEnd.TimeUp, state.end(now.plus(Duration.ofHours(3))))
    }

    @Test
    fun `a session waiting for the reset ends with it`() {
        val state = state(LiveLength.UntilReset).received(snapshot(reset.plusSeconds(30)), now)

        assertNull(state.end(reset))
        assertEquals(LiveEnd.WindowReset, state.end(reset.plusSeconds(30)))
    }

    @Test
    fun `an early reset ends a waiting session but not a timed one`() {
        val startedOver = snapshot(now.plus(Duration.ofHours(5)))
        val at = now.plusSeconds(60)
        fun after(length: LiveLength) = state(length).received(snapshot(reset), now).received(startedOver, at)

        assertEquals(LiveEnd.WindowReset, after(LiveLength.UntilReset).end(at))
        assertNull(after(LiveLength.OneHour).end(at))
    }

    @Test
    fun `a session started from an old reading takes over the reset the hub gives first`() {
        val current = now.plus(Duration.ofHours(5))
        val state = state(LiveLength.UntilReset).received(snapshot(current), now)

        assertNull(state.end(reset))
        assertEquals(LiveEnd.WindowReset, state.end(current))
    }

    @Test
    fun `a window missing from one snapshot neither ends nor moves the session`() {
        val state = state(LiveLength.UntilReset).received(snapshot(reset, kind = "weekly"), now)

        assertEquals(WindowReading.ChosenGone, state.reading(now))
        assertEquals(reset, state.session.endsAt)
        assertIs<WindowReading.Shown>(state.received(snapshot(reset), now).reading(now))
    }

    @Test
    fun `figures are dated once the hub stops answering, until it answers again`() {
        val state = state(LiveLength.OneHour).received(snapshot(reset), now)
        val later = now.plusSeconds(300)

        assertNull(state.outdatedSince(later))
        assertEquals(now, state.failed().outdatedSince(later))
        assertNull(state.failed().received(snapshot(reset), later).outdatedSince(later))
        assertNull(state(LiveLength.OneHour).failed().outdatedSince(later))
    }

    @Test
    fun `figures are dated by the hub's own data time once that is stale`() {
        val updatedAt = now.minusSeconds(500)
        val state = state(LiveLength.OneHour)
            .received(snapshot(reset, updatedAt = updatedAt, staleAfterMs = 600_000), now)

        assertNull(state.outdatedSince(now.plusSeconds(100)))
        assertEquals(updatedAt, state.outdatedSince(now.plusSeconds(101)))
    }

    @Test
    fun `the next change is the first of the end, the reset, going stale and midnight`() {
        val timed = state(LiveLength.EightHours)

        assertEquals(now.plus(Duration.ofHours(8)), timed.nextChange(now, utc))
        assertEquals(reset, timed.received(snapshot(reset), now).nextChange(now, utc))

        val stale = timed.received(snapshot(reset, staleAfterMs = 600_000), now)
        val staleAt = stale.nextChange(now, utc)
        assertNotNull(stale.outdatedSince(staleAt))
        assertTrue(staleAt.isBefore(now.plusSeconds(601)))
        assertEquals(reset, stale.nextChange(staleAt, utc))

        val evening = ZoneOffset.ofHours(15)
        assertEquals(now.plus(Duration.ofHours(1)), timed.nextChange(now, evening))
    }

    @Test
    fun `a token rate shows until it is too old, and only then changes a session that shows it`() {
        val until = now.plusSeconds(180)
        val state = state(LiveLength.OneHour).received(snapshot(reset), now, reading)

        assertEquals(reading, state.rate(until.minusMillis(1)))
        assertNull(state.rate(until))
        assertEquals(until, state.nextChange(now, utc, rateGone = state.rate(now)?.until))
        assertEquals(now.plus(Duration.ofHours(1)), state.nextChange(now, utc))
        assertNull(state.received(snapshot(reset), now).rate(now))
    }

    @Test
    fun `a session that shows only the speed drops it as soon as the work is over`() {
        fun after(key: WindowKey?, turnEnded: Boolean?) = speedState(key).received(working(turnEnded), now, reading)

        val over = after(key = null, turnEnded = true)
        assertEquals(reading.rate, over.rate(now.plusSeconds(7))?.rate)
        assertNull(over.rate(now.plusSeconds(8)))
        assertEquals(now.plusSeconds(8), over.rate(now)?.until)

        for (open in listOf(after(key = null, turnEnded = false), after(key = null, turnEnded = null))) {
            assertEquals(reading, open.rate(now.plusSeconds(179)), "the pause between two replies is still work")
            assertNull(open.rate(now.plusSeconds(180)))
        }
        assertEquals(reading, after(key, turnEnded = true).rate(now.plusSeconds(179)), "a window's session waits")
    }

    @Test
    fun `a speed stays for as long as the user chose, and never comes back when the work ends`() {
        val short = SpeedPrefs(inPauses = SpeedStay.HalfMinute)
        val long = SpeedPrefs(afterWork = SpeedStay.Minute, inPauses = SpeedStay.HalfMinute)
        fun until(prefs: SpeedPrefs, turnEnded: Boolean, key: WindowKey? = null) =
            speedState(key).received(working(turnEnded), now, reading).rate(now, prefs)?.until

        assertEquals(now.plusSeconds(30), until(short, turnEnded = false))
        assertEquals(now.plusSeconds(8), until(short, turnEnded = true))
        assertEquals(now.plusSeconds(60), until(long, turnEnded = false))
        assertEquals(now.plusSeconds(60), until(long, turnEnded = true))
        assertEquals(now.plusSeconds(30), until(long, turnEnded = true, key))
    }

    @Test
    fun `a session without a window reads none and ends when its time is up`() {
        val state = speedState(null).received(snapshot(reset), now)

        assertNull(state.reading(now))
        assertNull(state.end(reset))
        assertEquals(LiveEnd.TimeUp, state.end(now.plus(Duration.ofHours(3))))
        assertNull(LiveSession.start(null, LiveLength.UntilReset, null, now))
    }

    private val reading = RateReading(
        sources = listOf(RateSource("a", Identity("device-a"), TimedGain(1_000, 100, 1_000))),
        at = now,
        until = now.plusSeconds(180),
    )

    private fun speedState(key: WindowKey?) =
        LiveState(assertNotNull(LiveSession.start(key, LiveLength.ThreeHours, reset, now)))

    private fun working(turnEnded: Boolean?): StatsSnapshot {
        val ended = turnEnded?.let { ",\"turnEnded\":$it" }.orEmpty()
        val json = """{"periods":{"today":{"sessions":{"claude:s":{"lastUsedAt":"$now"$ended}}}}}"""
        return assertIs<ParseResult.Success<StatsSnapshot>>(HubParser.parseStats(json)).value
    }

    private fun state(length: LiveLength) = LiveState(assertNotNull(LiveSession.start(key, length, reset, now)))

    private fun snapshot(
        resetsAt: Instant?,
        kind: String = "session",
        updatedAt: Instant = now,
        staleAfterMs: Long? = null,
    ) = StatsSnapshot(
        updatedAt = updatedAt,
        staleAfterMs = staleAfterMs,
        periods = Periods(null, null, null),
        limits = Limits(now, listOf(provider(window(kind, resetsAt)))),
        devices = null,
    )

    private fun provider(window: LimitWindow) = ProviderLimit("claude", null, "Max", "ok", false, now, listOf(window))

    private fun window(kind: String, resetsAt: Instant?) = LimitWindow(
        kind = kind,
        label = null,
        metric = null,
        usedPercent = null,
        remainingPercent = 58.0,
        used = null,
        limit = null,
        remaining = null,
        currency = null,
        showMeter = null,
        additional = null,
        resetsAt = resetsAt,
        windowMinutes = null,
    )
}
