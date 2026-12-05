package tokenmonitor.mobile.core.surface

import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.Periods
import tokenmonitor.mobile.core.model.StatsSnapshot
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class UsageReadingTest {
    private val taipei = ZoneId.of("Asia/Taipei")
    private val today = period(tokens = 1_200_000)
    private val month = period(tokens = 34_500_000)
    private val snapshot = StatsSnapshot(
        updatedAt = null,
        staleAfterMs = null,
        periods = Periods(today, month, null),
        limits = null,
        devices = null,
    )

    /** 23:30 on 31 January in Taipei. */
    private val fetchedAt = Instant.parse("2026-01-31T15:30:00Z")

    @Test
    fun `figures from the current day are shown`() {
        val reading = UsageReading.of(snapshot, fetchedAt, fetchedAt.plusSeconds(60), taipei)

        assertSame(today, reading.today)
        assertSame(month, reading.month)
        assertFalse(reading.dayTurned)
    }

    @Test
    fun `after local midnight today reads unknown and a new month does the same for the month`() {
        val reading = UsageReading.of(snapshot, fetchedAt, Instant.parse("2026-01-31T16:05:00Z"), taipei)

        assertNull(reading.today)
        assertNull(reading.month)
        assertTrue(reading.dayTurned)
        assertTrue(reading.monthTurned)
    }

    @Test
    fun `a turned day inside the same month keeps the month`() {
        val midMonth = Instant.parse("2026-01-14T15:30:00Z")

        val reading = UsageReading.of(snapshot, midMonth, Instant.parse("2026-01-15T03:00:00Z"), taipei)

        assertNull(reading.today)
        assertSame(month, reading.month)
    }

    @Test
    fun `the midnight is the phone's, not UTC's`() {
        val utcMidnightPassed = Instant.parse("2026-01-31T00:10:00Z")
        val fetched = Instant.parse("2026-01-30T23:50:00Z")

        assertNull(UsageReading.of(snapshot, fetched, utcMidnightPassed, ZoneId.of("UTC")).today)
        assertSame(today, UsageReading.of(snapshot, fetched, utcMidnightPassed, taipei).today)
    }

    @Test
    fun `the next turn is the end of the fetch's day, then the end of its month`() {
        val dayEnd = Instant.parse("2026-01-31T16:00:00Z")

        assertEquals(dayEnd, UsageReading.nextTurn(snapshot, fetchedAt, fetchedAt, taipei))

        val midMonth = Instant.parse("2026-01-14T15:30:00Z")
        val monthEnd = Instant.parse("2026-01-31T16:00:00Z")
        assertEquals(monthEnd, UsageReading.nextTurn(snapshot, midMonth, Instant.parse("2026-01-15T03:00:00Z"), taipei))
        assertNull(UsageReading.nextTurn(snapshot, fetchedAt, dayEnd.plusSeconds(1), taipei))
    }

    @Test
    fun `a snapshot without period figures has nothing to turn`() {
        val empty = snapshot.copy(periods = Periods(null, null, null))

        assertNull(UsageReading.nextTurn(empty, fetchedAt, fetchedAt, taipei))
    }

    private fun period(tokens: Long) = PeriodSummary(tokens, 12.5, null, null, null, null, null, null, null)
}
