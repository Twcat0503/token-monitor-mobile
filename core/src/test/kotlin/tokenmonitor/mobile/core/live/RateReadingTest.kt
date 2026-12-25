package tokenmonitor.mobile.core.live

import tokenmonitor.mobile.core.model.Identity
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RateReadingTest {
    private val at = Instant.parse("2026-01-15T08:00:00Z")

    /** Writes 100 tokens per second, but goes through fewer tokens a minute than [second]. */
    private val first = source("a", "x" to TimedGain(1_000, 100, 1_000), "y" to TimedGain(1_000, 100, 1_000))
    private val second = source("b", "x" to TimedGain(9_000, 50, 1_000))
    private val reading = RateReading(listOf(second, first), at, until = at)

    @Test
    fun `computers come in the order of the speed on show`() {
        assertEquals(listOf("a", "b"), reading.sourcesBy(LiveFigure.OutputSpeed).map { it.ref })
        assertEquals(listOf("b", "a"), reading.sourcesBy(LiveFigure.TokenBurn).map { it.ref })
        assertEquals(150.0, reading.rate.outputPerSecond)
    }

    @Test
    fun `a model that runs on two computers is one model with the average speed`() {
        val models = reading.modelsBy(LiveFigure.OutputSpeed).map { it.first to it.second.outputPerSecond }

        assertEquals(listOf("y" to 100.0, "x" to 75.0), models)
    }

    @Test
    fun `a choice of computers leaves only those`() {
        assertEquals(reading, reading.from(SpeedSource.All, LiveFigure.OutputSpeed))
        assertEquals(listOf(first), reading.from(SpeedSource.Fastest, LiveFigure.OutputSpeed)?.sources)
        assertEquals(listOf(second), reading.from(SpeedSource.Fastest, LiveFigure.TokenBurn)?.sources)
        assertEquals(listOf(second), reading.from(SpeedSource.One("b"), LiveFigure.OutputSpeed)?.sources)
        assertNull(reading.from(SpeedSource.One("c"), LiveFigure.OutputSpeed))
    }

    @Test
    fun `models of one computer that share a shown name are one`() {
        val named = reading.named { "z" }

        assertEquals(mapOf("z" to first.gain), named.sources.last().models)
        assertEquals(reading.rate, named.rate)
    }

    @Test
    fun `speeds add up, and none is not zero`() {
        val burnOnly = TimedGain(600, 0, 1_000).rate

        assertEquals(TokenRate(null, 36_000.0), burnOnly)
        assertEquals(TokenRate(5.0, 36_000.0), burnOnly + TokenRate(5.0, null))
        assertEquals(TokenRate.NONE, TimedGain.NONE.rate)
    }

    @Test
    fun `a stored choice of computers reads back, and anything else means all`() {
        for (source in listOf(SpeedSource.All, SpeedSource.Fastest, SpeedSource.One("0011"))) {
            assertEquals(source, SpeedSource.decode(source.encode()))
        }
        for (text in listOf(null, "", "one:", "other")) assertEquals(SpeedSource.All, SpeedSource.decode(text))
    }

    private fun source(name: String, vararg models: Pair<String, TimedGain>) =
        RateSource(name, Identity(name), models.map { it.second }.reduce(TimedGain::plus), models.toMap())
}
