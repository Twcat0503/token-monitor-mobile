package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.model.TimedCounters
import tokenmonitor.mobile.core.parse.HubParser
import tokenmonitor.mobile.core.parse.ParseResult
import tokenmonitor.mobile.core.sample.SampleSnapshot
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OutputSpeedTest {
    private val stats = assertIs<ParseResult.Success<StatsSnapshot>>(
        HubParser.parseStats(assertNotNull(javaClass.getResource("/fixtures/stats-full.json")).readText()),
    ).value

    @Test
    fun `throughput counters and the history revision are read`() {
        val today = assertNotNull(stats.periods.today)
        assertEquals("0123456789abcdef", stats.historyRevision)
        assertEquals(TimedCounters(120_000, 4_800, 96_000), today.throughput)
        assertEquals(true, today.throughputReported)
        assertEquals(setOf("model-a", "model-b"), today.modelThroughput?.keys)
        assertNull(today.modelThroughput?.get("model-b")?.timedDurationMs)
        assertNull(stats.periods.allTime?.throughput)
    }

    @Test
    fun `speed is timed output over timed duration`() {
        val today = stats.periods.today
        assertEquals(50.0, assertNotNull(OutputSpeed.period(today)), 1e-9)
        assertEquals(40.0, assertNotNull(OutputSpeed.model(today, "model-a")), 1e-9)
        assertNull(OutputSpeed.model(today, "model-b"), "a malformed counter is no reading")
        assertNull(OutputSpeed.model(today, "model-z"), "a model missing from the map has no reading")
    }

    @Test
    fun `no reading without the throughput capability or with zero counters`() {
        assertNull(OutputSpeed.period(stats.periods.month), "counters without capabilities.throughput")
        val zero = PeriodSummary(
            totalTokens = null,
            costUsd = null,
            outputTokens = null,
            cacheReadTokens = null,
            cacheWriteTokens = null,
            clients = null,
            clientCosts = null,
            models = null,
            modelCosts = null,
            throughput = TimedCounters(10, 0, 1_000),
            throughputReported = true,
        )
        assertNull(OutputSpeed.period(zero))
        assertNull(OutputSpeed.period(null))
    }

    @Test
    fun `sample periods report a speed for every model they ran`() {
        val today = SampleSnapshot.create(Instant.parse("2026-12-07T10:00:00Z")).periods.today
        val speed = assertNotNull(OutputSpeed.period(today))
        assertTrue(speed in 38.0..120.0)
        assertEquals(today?.models?.keys, today?.modelThroughput?.keys)
        assertEquals(132.0, assertNotNull(OutputSpeed.model(today, "model-e")), 0.5)
    }
}
