package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.LimitWindow
import tokenmonitor.mobile.core.model.Limits
import tokenmonitor.mobile.core.model.Periods
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.sample.SampleSnapshot
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QuotaSummaryTest {
    private val now = Instant.parse("2026-01-15T08:00:00Z")

    @Test
    fun `rows are sorted by reset time and windows without one go last`() {
        val rows = QuotaSummary.rows(SampleSnapshot.create(now), now)

        val resets = rows.map { it.window.resetsAt }
        assertEquals(resets.filterNotNull().sorted(), resets.filterNotNull())
        assertNull(resets.last())
        assertTrue(rows.none { it.provider.isNotConfigured })
    }

    @Test
    fun `not configured providers are counted and can be included`() {
        val sample = SampleSnapshot.create(now)

        assertEquals(1, QuotaSummary.notConfiguredCount(sample))
        assertTrue(
            QuotaSummary.rows(sample, now, includeNotConfigured = true).size >= QuotaSummary.rows(sample, now).size,
        )
    }

    @Test
    fun `the tightest window ignores additional buckets and meterless rows`() {
        val rows = QuotaSummary.rows(
            snapshot(
                window(remaining = 5.0, additional = true),
                window(remaining = 30.0),
                window(remaining = 1.0, showMeter = false),
                window(remaining = 60.0),
            ),
            now,
        )

        assertEquals(0.3, assertNotNull(QuotaSummary.tightest(rows)).remainingShare)
    }

    @Test
    fun `remaining is derived from used percent and clamped`() {
        val rows = QuotaSummary.rows(snapshot(window(used = 120.0), window(used = 25.0)), now)

        assertEquals(listOf(0.0, 0.75), rows.map { it.remainingShare })
    }

    @Test
    fun `absent percentages stay unknown instead of becoming zero`() {
        val row = QuotaSummary.rows(snapshot(window()), now).single()

        assertNull(row.remainingShare)
        assertNull(row.usedShare)
        assertFalse(row.isCritical)
    }

    @Test
    fun `critical starts at twenty percent left`() {
        val rows = QuotaSummary.rows(snapshot(window(remaining = 20.0), window(remaining = 20.5)), now)

        assertEquals(listOf(true, false), rows.map { it.isCritical })
    }

    @Test
    fun `elapsed share comes from the reset time and window length`() {
        val row = QuotaSummary.rows(
            snapshot(window(remaining = 50.0, resetsAt = now.plus(Duration.ofMinutes(75)), minutes = 300)),
            now,
        ).single()

        assertEquals(0.75, row.elapsedShare)
        assertFalse(row.isAheadOfPace)
        assertNull(
            QuotaSummary.rows(snapshot(window(remaining = 50.0, resetsAt = now), provider = "codex"), now)
                .single().elapsedShare,
        )
    }

    @Test
    fun `claude session and weekly windows without a length last five hours and seven days`() {
        val soon = now.plus(Duration.ofMinutes(75))
        val rows = QuotaSummary.rows(
            snapshot(
                window(resetsAt = soon),
                window(kind = "weekly", resetsAt = now.plus(Duration.ofDays(1))),
                window(kind = "billing"),
            ),
            now,
        )

        assertEquals(listOf(300L, 10_080L, null), rows.map { it.windowMinutes })
        assertEquals(0.75, rows[0].elapsedShare)
        assertEquals(6.0 / 7, assertNotNull(rows[1].elapsedShare), 1e-9)
        assertNull(rows[2].elapsedShare)
    }

    @Test
    fun `the hub's window length wins and other providers get none`() {
        val resetsAt = now.plus(Duration.ofMinutes(30))

        val hub = QuotaSummary.rows(snapshot(window(resetsAt = resetsAt, minutes = 60)), now).single()
        assertEquals(60L, hub.windowMinutes)
        assertEquals(0.5, hub.elapsedShare)
        val codex = QuotaSummary.rows(snapshot(window(resetsAt = resetsAt), provider = "codex"), now).single()
        assertNull(codex.windowMinutes)
        assertNull(codex.elapsedShare)
    }

    @Test
    fun `no pace for expiring windows, a reset behind, or a reset beyond one window length`() {
        fun elapsed(window: LimitWindow) = QuotaSummary.rows(snapshot(window), now).single().elapsedShare
        val soon = now.plus(Duration.ofMinutes(75))

        assertNull(elapsed(window(resetsAt = soon, minutes = 300, boundary = "expiry")))
        assertNull(elapsed(window(resetsAt = soon, minutes = 300, boundary = " Mixed ")))
        assertEquals(0.75, elapsed(window(resetsAt = soon, minutes = 300, boundary = "reset")))
        assertEquals(0.75, elapsed(window(resetsAt = soon, minutes = 300, boundary = "unknown")))
        assertNull(elapsed(window(resetsAt = now.minusSeconds(1), minutes = 300)))
        assertNull(elapsed(window(resetsAt = now.plus(Duration.ofHours(6)), minutes = 300)))
    }

    @Test
    fun `device freshness uses the hub stale flag`() {
        val health = QuotaSummary.devices(SampleSnapshot.create(now))

        assertEquals(3, health.total)
        assertEquals(1, health.stale.size)
        assertEquals(2, health.fresh)
        assertEquals(0, health.unknown)
    }

    @Test
    fun `a device was last seen when the hub says, else its age before the snapshot`() {
        val sample = SampleSnapshot.create(now).copy(updatedAt = now)
        val device = sample.devices.orEmpty().first()
        val received = now.minusSeconds(90)
        val updated = now.minusSeconds(120)
        fun lastSeen(receivedAt: Instant?, updatedAt: Instant?, ageMs: Long?, from: StatsSnapshot = sample) =
            QuotaSummary.lastSeen(device.copy(receivedAt = receivedAt, updatedAt = updatedAt, ageMs = ageMs), from)

        assertEquals(received, lastSeen(received, updated, 5_000))
        assertEquals(updated, lastSeen(null, updated, 5_000))
        assertEquals(now.minusSeconds(5), lastSeen(null, null, 5_000))
        assertNull(lastSeen(null, null, null))
        assertNull(lastSeen(null, null, 5_000, from = sample.copy(updatedAt = null)))
    }

    private fun snapshot(vararg windows: LimitWindow, provider: String = "claude") = StatsSnapshot(
        updatedAt = now,
        staleAfterMs = null,
        periods = Periods(null, null, null),
        limits = Limits(now, listOf(ProviderLimit(provider, null, null, "ok", false, now, windows.toList()))),
        devices = null,
    )

    @Suppress("LongParameterList")
    private fun window(
        remaining: Double? = null,
        used: Double? = null,
        additional: Boolean? = null,
        showMeter: Boolean? = null,
        resetsAt: Instant? = null,
        minutes: Long? = null,
        kind: String = "session",
        boundary: String? = null,
    ) = LimitWindow(
        kind = kind,
        label = null,
        metric = null,
        usedPercent = used,
        remainingPercent = remaining,
        used = null,
        limit = null,
        remaining = null,
        currency = null,
        showMeter = showMeter,
        additional = additional,
        resetsAt = resetsAt,
        windowMinutes = minutes,
        boundaryKind = boundary,
    )
}
