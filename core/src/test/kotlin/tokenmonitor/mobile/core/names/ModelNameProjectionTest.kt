package tokenmonitor.mobile.core.names

import tokenmonitor.mobile.core.model.History
import tokenmonitor.mobile.core.model.HistoryBucket
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.model.TimedCounters
import tokenmonitor.mobile.core.parse.HubParser
import tokenmonitor.mobile.core.parse.ParseResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class ModelNameProjectionTest {
    private val duplicates = NameRules(emptyMap(), ModelGrouping.Duplicates)

    @Test
    fun `every breakdown of a period adds up under the shared name`() {
        val today = ModelNameProjection.snapshot(stats(), duplicates).periods.today!!

        assertEquals(mapOf("model-a" to 100L, "model-b" to 7L), today.models)
        assertEquals(mapOf("model-a" to 1.5), today.modelCosts)
        assertEquals(mapOf("model-a" to 30L), today.modelComponents?.cacheRead)
        assertEquals(mapOf("model-a" to TimedCounters(90, 45, 900)), today.modelThroughput)
        assertEquals(mapOf("claude" to mapOf("model-a" to 100L)), today.clientModels)
        assertEquals(mapOf("model-a" to 100L), today.projects?.values?.single()?.models)
        val session = today.sessions?.values?.single()
        assertEquals(mapOf("model-a" to 100L), session?.models)
        assertEquals("model-a", session?.latestModel)
        assertEquals(107L, today.totalTokens)
    }

    @Test
    fun `data no rule touches is returned as it came`() {
        val snapshot = stats()
        val aliases = NameRules(mapOf("model-z" to "zeta"), ModelGrouping.Off)
        val history = history("model-a")

        assertSame(snapshot, ModelNameProjection.snapshot(snapshot, aliases))
        assertSame(history, ModelNameProjection.history(history, null, aliases))
    }

    @Test
    fun `a day with one spelling carries the name the other screens show`() {
        val history = history("vendor/model-a")

        val alone = ModelNameProjection.history(history, null, duplicates)
        val beside = ModelNameProjection.history(history, stats(), duplicates)

        assertEquals(setOf("vendor/model-a"), alone.daily?.single()?.models?.keys)
        assertEquals(mapOf("model-a" to HistoryBucket(5, 0.1)), beside.daily?.single()?.models)
    }

    @Test
    fun `a day's figures add up and stay unknown only when nobody knew them`() {
        val body = """{"daily":[{"date":"2026-01-15","perModel":{
            "model-a":{"tokens":5},"vendor/model-a":{"tokens":6,"cost":0.25},"model-b":{"cost":1}}}]}"""
        val history = assertIs<ParseResult.Success<History>>(HubParser.parseHistory(body)).value

        val day = ModelNameProjection.history(history, null, duplicates).daily?.single()

        assertEquals(HistoryBucket(11, 0.25), day?.models?.get("model-a"))
        assertEquals(null, day?.models?.get("model-b")?.tokens)
    }

    @Test
    fun `half-reported counters do not bend a merged speed`() {
        val period = """"modelThroughput":{"model-a":{"timedTokens":10,"timedOutputTokens":5,"timedDurationMs":100},
            "vendor/model-a":{"timedOutputTokens":500}}"""

        val today = ModelNameProjection.snapshot(stats(period), duplicates).periods.today

        assertEquals(mapOf("model-a" to TimedCounters(10, 5, 100)), today?.modelThroughput)
    }

    private fun history(model: String): History {
        val body = """{"daily":[{"date":"2026-01-15","perModel":{"$model":{"tokens":5,"cost":0.1}}}]}"""
        return assertIs<ParseResult.Success<History>>(HubParser.parseHistory(body)).value
    }

    private fun stats(period: String = PERIOD): StatsSnapshot {
        val body = """{"periods":{"today":{"totalTokens":107,$period}}}"""
        return assertIs<ParseResult.Success<StatsSnapshot>>(HubParser.parseStats(body)).value
    }

    private companion object {
        const val SPLIT = """{"model-a":60,"vendor/model-a":40}"""
        const val PERIOD = """"models":{"model-a":60,"vendor/model-a":40,"model-b":7},
            "modelCosts":{"model-a":1.0,"vendor/model-a":0.5},
            "modelCacheReads":{"model-a":10,"vendor/model-a":20},
            "modelThroughput":{"model-a":{"timedTokens":60,"timedOutputTokens":30,"timedDurationMs":600},
                "vendor/model-a":{"timedTokens":30,"timedOutputTokens":15,"timedDurationMs":300}},
            "clientModels":{"claude":$SPLIT},
            "projects":{"p":{"label":"p","models":$SPLIT}},
            "sessions":{"claude:s":{"client":"claude","models":$SPLIT,"latestModel":"vendor/model-a"}}"""
    }
}
