package tokenmonitor.mobile.core.surface

import tokenmonitor.mobile.core.model.Identity
import tokenmonitor.mobile.core.model.LimitWindow
import tokenmonitor.mobile.core.model.Limits
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.Periods
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.summary.QuotaSummary
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SurfaceReadingTest {
    private val now = Instant.parse("2026-01-15T08:00:00Z")
    private val utc = ZoneOffset.UTC
    private val session = window("session", remaining = 40.0, resetsAt = now.plus(Duration.ofHours(2)))
    private val weekly = window("weekly", remaining = 15.0, resetsAt = now.plus(Duration.ofDays(3)))

    @Test
    fun `without a choice the tightest window is shown`() {
        val reading = assertIs<WindowReading.Shown>(SurfaceReading.window(snapshot(session, weekly), null, now))

        assertEquals("weekly", reading.row.window.kind)
        assertFalse(reading.chosen)
        assertFalse(reading.resetPassed)
    }

    @Test
    fun `a chosen window is followed even when another is tighter`() {
        val key = WindowKey("claude", "session", null)

        val reading = assertIs<WindowReading.Shown>(SurfaceReading.window(snapshot(session, weekly), key, now))

        assertEquals("session", reading.row.window.kind)
        assertTrue(reading.chosen)
    }

    @Test
    fun `a chosen window the hub stopped reporting is said to be gone`() {
        val key = WindowKey("codex", "session", null)

        assertEquals(WindowReading.ChosenGone, SurfaceReading.window(snapshot(session), key, now))
    }

    @Test
    fun `no window with a known share reads as no limits`() {
        val unknown = window("session", remaining = null, resetsAt = null)

        assertEquals(WindowReading.NoLimits, SurfaceReading.window(snapshot(unknown), null, now))
        assertEquals(WindowReading.NoLimits, SurfaceReading.window(snapshot(), null, now))
    }

    @Test
    fun `a reset time behind now is marked as passed`() {
        val past = window("session", remaining = 10.0, resetsAt = now.minusSeconds(1))

        val reading = assertIs<WindowReading.Shown>(SurfaceReading.window(snapshot(past), null, now))

        assertTrue(reading.resetPassed)
    }

    @Test
    fun `stale time comes from the hub's data time and threshold`() {
        val hubTime = now.minus(Duration.ofMinutes(5))
        val snapshot = snapshot(session).copy(updatedAt = hubTime, staleAfterMs = Duration.ofMinutes(10).toMillis())

        assertEquals(hubTime.plus(Duration.ofMinutes(10)), SurfaceReading.staleAt(snapshot, fetchedAt = now))
        assertFalse(SurfaceReading.isStale(snapshot, now, now))
        assertTrue(SurfaceReading.isStale(snapshot, now, now.plus(Duration.ofMinutes(6))))
    }

    @Test
    fun `without a threshold nothing is ever stale`() {
        val snapshot = snapshot(session).copy(staleAfterMs = null)

        assertNull(SurfaceReading.staleAt(snapshot, now))
        assertFalse(SurfaceReading.isStale(snapshot, now, now.plus(Duration.ofDays(30))))
    }

    @Test
    fun `the next change is the earliest future reset or stale time`() {
        val snapshot = snapshot(session, weekly).copy(updatedAt = null, staleAfterMs = Duration.ofHours(1).toMillis())

        assertEquals(
            now.plus(Duration.ofHours(1)),
            SurfaceReading.nextChange(snapshot, fetchedAt = now, now = now, zone = utc),
        )

        val later = now.plus(Duration.ofMinutes(90))
        assertEquals(session.resetsAt, SurfaceReading.nextChange(snapshot, fetchedAt = now, now = later, zone = utc))
    }

    @Test
    fun `nothing left to change means no redraw`() {
        val past = window("session", remaining = 10.0, resetsAt = now.minusSeconds(60))

        assertNull(SurfaceReading.nextChange(snapshot(past), fetchedAt = now, now = now, zone = utc))
    }

    @Test
    fun `the end of the fetch's day is a change when the snapshot has today's figures`() {
        val past = window("session", remaining = 10.0, resetsAt = now.minusSeconds(60))
        val withToday = snapshot(past).copy(periods = Periods(period(), null, null))

        assertEquals(
            Instant.parse("2026-01-16T00:00:00Z"),
            SurfaceReading.nextChange(withToday, fetchedAt = now, now = now, zone = utc),
        )
    }

    @Test
    fun `choices leave out windows without a known share and repeat no key`() {
        val credits = window("credits", remaining = 50.0, resetsAt = null).copy(showMeter = false)
        val balance = window("balance", remaining = null, resetsAt = null).copy(remaining = 12.5, currency = "USD")

        val keys = SurfaceReading.choices(snapshot(weekly, session, credits, session, balance), now).map { it.first }

        assertEquals(listOf("session", "weekly"), keys.map { it.kind })
    }

    @Test
    fun `window keys survive encoding and match by provider, kind and label`() {
        val row = assertNotNull(QuotaSummary.rows(snapshot(session, weekly), now).first())
        val key = assertNotNull(WindowKey.of(row))

        assertEquals(key, WindowKey.decode(key.encode()))
        assertTrue(key.matches(row))
        val labelled = WindowKey("claude", "credits", "Usage · credits")
        assertEquals(labelled, WindowKey.decode("claude\u001Fcredits\u001FUsage · credits"))
        assertNull(WindowKey.decode(null))
        assertNull(WindowKey.decode("garbage"))
        assertNull(WindowKey.decode("\u001Fsession\u001F"))
    }

    @Test
    fun `a widget follows the account it picked when a provider reports several`() {
        val max = ProviderLimit("claude", Identity("sha256:a"), "Max", "ok", false, now, listOf(session))
        val pro = ProviderLimit(
            "claude",
            Identity("sha256:b"),
            "Pro",
            "ok",
            false,
            now,
            listOf(weekly.copy(kind = "session")),
        )
        val twoAccounts = snapshot().copy(limits = Limits(now, listOf(max, pro)))

        val choices = SurfaceReading.choices(twoAccounts, now)
        assertEquals(2, choices.size)
        val proKey = choices.single { it.second.provider === pro }.first
        assertEquals(proKey, WindowKey.decode(proKey.encode()))

        val reading = assertIs<WindowReading.Shown>(SurfaceReading.window(twoAccounts, proKey, now))
        assertEquals("Pro", reading.row.provider.planLabel)
        val legacy = assertNotNull(WindowKey.decode("claude\u001Fsession\u001F"))
        assertNull(legacy.account)
        assertIs<WindowReading.Shown>(SurfaceReading.window(twoAccounts, legacy, now))
        val gone = proKey.copy(account = "0".repeat(16))
        assertEquals(WindowReading.ChosenGone, SurfaceReading.window(twoAccounts, gone, now))
    }

    private fun snapshot(vararg windows: LimitWindow) = StatsSnapshot(
        updatedAt = now,
        staleAfterMs = null,
        periods = Periods(null, null, null),
        limits = Limits(now, listOf(ProviderLimit("claude", null, "Max", "ok", false, now, windows.toList()))),
        devices = null,
    )

    private fun period() = PeriodSummary(1_000, 1.5, null, null, null, null, null, null, null)

    private fun window(kind: String, remaining: Double?, resetsAt: Instant?) = LimitWindow(
        kind = kind,
        label = null,
        metric = null,
        usedPercent = null,
        remainingPercent = remaining,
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
