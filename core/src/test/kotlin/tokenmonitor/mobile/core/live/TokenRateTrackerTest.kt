package tokenmonitor.mobile.core.live

import tokenmonitor.mobile.core.model.DeviceSummary
import tokenmonitor.mobile.core.model.Identity
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.Periods
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.model.TimedCounters
import tokenmonitor.mobile.core.summary.ShortDigest
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TokenRateTrackerTest {
    private val start = Instant.parse("2026-01-15T08:00:00Z")
    private val tracker = TokenRateTracker()

    @Test
    fun `the first state only starts the count`() {
        assertNull(observe(0, device("a", counters(1_000, 500, 10_000))))
        assertEquals(rate(100.0, 12_000.0), observe(5, device("a", counters(3_000, 1_500, 20_000)))?.rate)
    }

    @Test
    fun `computers add up, and one that joins or goes stale does not count`() {
        observe(0, device("a", counters(0, 0, 0)), device("b", counters(0, 0, 0)))
        val both = observe(
            1,
            device("a", counters(1_000, 100, 1_000)),
            device("b", counters(1_000, 50, 1_000)),
            device("c", counters(9_000, 9_000, 1_000)),
        )
        assertEquals(rate(150.0, 120_000.0), both?.rate)

        val alone = observe(
            2,
            device("a", counters(2_000, 300, 2_000)),
            device("b", counters(5_000, 900, 2_000), stale = true),
        )
        assertEquals(rate(200.0, 60_000.0), alone?.rate)
    }

    @Test
    fun `models that report in turns count together while both are at work`() {
        observe(0, device("a", counters(0, 0, 0), "x" to counters(0, 0, 0), "y" to counters(0, 0, 0)))
        val first = counters(100, 100, 1_000)
        observe(1, device("a", first, "x" to first, "y" to counters(0, 0, 0)))
        val second = observe(2, device("a", counters(400, 400, 2_000), "x" to first, "y" to counters(300, 300, 1_000)))

        // 400 tokens over 2 s: the last gain alone would read 300 per second.
        assertEquals(200.0, second?.rate?.outputPerSecond)
        val later = counters(500, 500, 3_000)
        val third = observe(12, device("a", later, "x" to counters(200, 200, 2_000), "y" to counters(300, 300, 1_000)))
        assertEquals(100.0, third?.rate?.outputPerSecond)
    }

    @Test
    fun `a gain the models cannot explain counts for the whole computer`() {
        observe(0, device("a", counters(100, 100, 1_000), "x" to counters(100, 100, 1_000)))

        val renamed = observe(1, device("a", counters(300, 300, 2_000), "z" to counters(300, 300, 2_000)))

        assertEquals(200.0, renamed?.rate?.outputPerSecond)
    }

    @Test
    fun `midnight and a rebuilt record void the rate and start a new count`() {
        observe(0, device("a", counters(500, 500, 5_000)))
        observe(1, device("a", counters(900, 900, 7_000)))

        assertNull(observe(2, device("a", counters(10, 10, 100))))
        assertEquals(200.0, observe(3, device("a", counters(30, 30, 200)))?.rate?.outputPerSecond)
    }

    @Test
    fun `an unchanged state keeps the last reading for three minutes`() {
        val still = device("a", counters(200, 200, 1_000))
        observe(0, device("a", counters(0, 0, 0)))
        val reading = observe(1, still)

        assertEquals(start.plusSeconds(181), reading?.until)
        assertEquals(reading, observe(170, still))
        assertNull(observe(181, still))
    }

    @Test
    fun `a break in the connection of three minutes is not read as one gain`() {
        observe(0, device("a", counters(0, 0, 0)))

        assertNull(observe(180, device("a", counters(900, 900, 1_000)), resumed = true))
        val next = observe(181, device("a", counters(1_000, 1_000, 2_000)), resumed = true)
        assertEquals(100.0, next?.rate?.outputPerSecond)
    }

    @Test
    fun `a quiet hub that stayed connected still yields the next gain`() {
        observe(0, device("a", counters(0, 0, 0)))

        assertEquals(50.0, observe(3_600, device("a", counters(100, 50, 1_000)))?.rate?.outputPerSecond)
    }

    @Test
    fun `a hub without timed counters gives no reading, never zero`() {
        observe(0, device("a", null))
        assertNull(observe(1, device("a", null)))

        observe(2, device("b", counters(0, 0, 0)))
        val inputOnly = observe(3, device("b", counters(600, 0, 1_000)))
        assertEquals(TokenRate(outputPerSecond = null, tokensPerMinute = 36_000.0), inputOnly?.rate)
    }

    @Test
    fun `a reading names the computers at work and what each model gained`() {
        val zero = counters(0, 0, 0)
        observe(0, device("a", zero, "x" to zero, "y" to zero), device("b", zero, "x" to zero), device("c", zero))
        val reading = observe(
            1,
            device("a", counters(300, 300, 3_000), "x" to counters(100, 100, 2_000), "y" to counters(200, 200, 1_000)),
            device("b", counters(80, 80, 1_000), "x" to counters(80, 80, 1_000)),
            device("c", zero),
        )

        assertEquals(listOf("a", "b"), reading?.sources?.map { it.name?.value })
        assertEquals(listOf(100.0, 80.0), reading?.sources?.map { it.rate.outputPerSecond })
        assertEquals(
            listOf("y" to 200.0, "x" to 50.0),
            reading?.sources?.first()?.modelsBy(LiveFigure.OutputSpeed)?.map { it.first to it.second.outputPerSecond },
        )
        assertEquals(180.0, reading?.rate?.outputPerSecond)
    }

    @Test
    fun `a gain that no model accounts for counts but has no name`() {
        observe(0, device("a", counters(0, 0, 0), "x" to counters(0, 0, 0)))
        val reading = observe(1, device("a", counters(300, 300, 3_000), "x" to counters(100, 100, 1_000)))

        assertEquals(setOf("x"), reading?.sources?.single()?.models?.keys)
        assertEquals(100.0, reading?.rate?.outputPerSecond)
    }

    @Test
    fun `one chosen computer is followed alone, and a new choice starts from what works then`() {
        val a = ShortDigest.of("a")
        val zero = counters(0, 0, 0)
        observe(0, device("a", zero), device("b", zero))
        val quiet = device("a", counters(100, 100, 1_000))
        val both = arrayOf(quiet, device("b", counters(50, 50, 1_000)))

        assertEquals(100.0, observe(1, *both, only = a)?.rate?.outputPerSecond)
        val busy = arrayOf(quiet, device("b", counters(90, 90, 2_000)))
        assertEquals(100.0, observe(60, *busy, only = a)?.rate?.outputPerSecond, "the other one's work is not its own")
        assertEquals(40.0, observe(61, *busy)?.rate?.outputPerSecond)
        assertNull(observe(62, *busy, only = a))
    }

    private fun rate(output: Double, minute: Double) = TokenRate(output, minute)

    private fun counters(tokens: Long, output: Long, millis: Long) = TimedCounters(tokens, output, millis)

    private fun observe(second: Long, vararg devices: DeviceSummary, resumed: Boolean = false, only: String? = null) =
        tracker.observe(
            StatsSnapshot(null, null, Periods(null, null, null), null, devices.toList()),
            start.plusSeconds(second),
            resumed,
            only,
        )

    private fun device(
        id: String,
        today: TimedCounters?,
        vararg models: Pair<String, TimedCounters>,
        stale: Boolean = false,
    ) = DeviceSummary(
        deviceId = Identity(id),
        hostname = null,
        displayName = null,
        deviceKind = null,
        platform = null,
        osName = null,
        osVersion = null,
        updatedAt = null,
        receivedAt = null,
        ageMs = null,
        stale = stale,
        periods = Periods(period(today, models.toMap().ifEmpty { null }), null, null),
    )

    private fun period(today: TimedCounters?, models: Map<String, TimedCounters>?) = PeriodSummary(
        totalTokens = null,
        costUsd = null,
        outputTokens = null,
        cacheReadTokens = null,
        cacheWriteTokens = null,
        clients = null,
        clientCosts = null,
        models = null,
        modelCosts = null,
        throughput = today,
        modelThroughput = models,
    )
}
