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
        assertNull(QuotaSummary.rows(snapshot(window(remaining = 50.0, resetsAt = now)), now).single().elapsedShare)
    }

    @Test
    fun `device freshness uses the hub stale flag`() {
        val health = QuotaSummary.devices(SampleSnapshot.create(now))

        assertEquals(3, health.total)
        assertEquals(1, health.stale.size)
        assertEquals(2, health.fresh)
        assertEquals(0, health.unknown)
    }

    private fun snapshot(vararg windows: LimitWindow) = StatsSnapshot(
        updatedAt = now,
        staleAfterMs = null,
        periods = Periods(null, null, null),
        limits = Limits(now, listOf(ProviderLimit("claude", null, null, "ok", false, now, windows.toList()))),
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
    ) = LimitWindow(
        kind = "session",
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
    )
}
