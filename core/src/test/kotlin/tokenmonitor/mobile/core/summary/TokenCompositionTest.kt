package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.ComponentMaps
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.prefs.RankMetric
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TokenCompositionTest {
    @Test
    fun `input is what the classified parts leave of the total`() {
        val composition = TokenCompositions.period(period(exact = true, unclassified = 0))!!

        assertEquals(TokenComposition(1_000, 700, 50, 200, 50, 0), composition)
        assertEquals(700.0 / 950, composition.cacheHitShare)
        assertEquals(
            listOf(TokenPart.CacheRead, TokenPart.CacheWrite, TokenPart.Input, TokenPart.Output),
            composition.parts.map { it.first },
        )
    }

    @Test
    fun `an unclassified count is taken out before input`() {
        val composition = TokenCompositions.period(period(exact = false, unclassified = 120))!!

        assertEquals(80, composition.input)
        assertEquals(120, composition.unclassified)
    }

    @Test
    fun `without the hub's word the remainder stays unclassified, never guessed to be input`() {
        val composition = TokenCompositions.period(period(exact = null, unclassified = null))!!

        assertEquals(0, composition.input)
        assertEquals(200, composition.unclassified)
        assertNull(composition.cacheHitShare, "uncached input may hide in the unclassified part")
    }

    @Test
    fun `parts larger than the total are capped in order`() {
        val summary = period(exact = true, unclassified = null).copy(cacheReadTokens = 900, outputTokens = 400)

        assertEquals(TokenComposition(1_000, 900, 50, 0, 50, 0), TokenCompositions.period(summary))
    }

    @Test
    fun `a missing part leaves the remainder unclassified, even when the hub says it is exact`() {
        val summary = period(exact = true, unclassified = null).copy(cacheWriteTokens = null)
        val composition = TokenCompositions.period(summary)

        assertEquals(TokenComposition(1_000, 700, 0, 0, 50, 250, inputKnown = false), composition)
        assertNull(composition!!.cacheHitShare)
    }

    @Test
    fun `no components or no total is no composition, not zero`() {
        val bare = period(exact = true, unclassified = 0).copy(
            cacheReadTokens = null,
            cacheWriteTokens = null,
            outputTokens = null,
        )
        assertNull(TokenCompositions.period(bare))
        assertNull(TokenCompositions.period(period(exact = true, unclassified = 0).copy(totalTokens = null)))
        assertNull(TokenCompositions.period(null))
    }

    @Test
    fun `a tool missing from a present map has none of that part`() {
        val summary = tools()

        assertEquals(TokenComposition(400, 300, 0, 60, 40, 0), TokenCompositions.tool(summary, "codex"))
        assertEquals(TokenComposition(600, 400, 50, 140, 10, 0), TokenCompositions.tool(summary, "claude"))
        assertNull(TokenCompositions.model(summary, "model-a"))
    }

    @Test
    fun `a tool's models end with what the hub could not name`() {
        val rows = Attribution.modelsOf(tools(), "claude", RankMetric.Tokens)!!

        assertEquals(
            listOf(
                RankRow("model-a", 450, 0.9),
                RankRow("model-b", 100, 0.05),
                RankRow("", 50, 0.05, unattributed = true),
            ),
            rows,
        )
    }

    @Test
    fun `tokens left after the named rows spent the whole cost have an unknown cost, not a free one`() {
        val summary = tools().copy(
            clientModels = mapOf("claude" to mapOf("model-a" to 450L, "model-b" to 100L)),
            clientModelCosts = mapOf("claude" to mapOf("model-a" to 0.95, "model-b" to 0.05)),
        )
        val rows = Attribution.modelsOf(summary, "claude", RankMetric.Tokens)!!

        assertEquals(RankRow("", 50, null, unattributed = true), rows.last())
    }

    @Test
    fun `cost rounding noise is no remainder`() {
        val summary = tools().copy(
            clientModels = mapOf("claude" to mapOf("model-a" to 300L, "model-b" to 200L, "model-c" to 100L)),
            clientModelCosts = mapOf("claude" to mapOf("model-a" to 0.7, "model-b" to 0.1, "model-c" to 0.2)),
        )
        val rows = Attribution.modelsOf(summary, "claude", RankMetric.Tokens)!!

        assertEquals(listOf("model-a", "model-b", "model-c"), rows.map { it.name })
    }

    @Test
    fun `a model's tools come from every tool that ran it`() {
        val rows = Attribution.toolsOf(tools(), "model-b", RankMetric.Cost)!!

        assertEquals(listOf(RankRow("codex", 400, 0.2), RankRow("claude", 100, 0.05)), rows)
    }

    @Test
    fun `no per-tool model split is unknown rather than empty`() {
        val summary = tools().copy(clientModels = null, clientModelCosts = null)

        assertNull(Attribution.modelsOf(summary, "claude", RankMetric.Tokens))
        assertNull(Attribution.toolsOf(summary, "model-a", RankMetric.Tokens))
        assertEquals(
            listOf(RankRow("", 600, null, unattributed = true)),
            Attribution.modelsOf(summary.copy(clientModels = emptyMap()), "claude", RankMetric.Tokens),
        )
    }

    private fun period(exact: Boolean?, unclassified: Long?) = PeriodSummary(
        totalTokens = 1_000,
        costUsd = null,
        outputTokens = 50,
        cacheReadTokens = 700,
        cacheWriteTokens = 50,
        clients = null,
        clientCosts = null,
        models = null,
        modelCosts = null,
        unclassifiedTokens = unclassified,
        tokenComponentsExact = exact,
    )

    private fun tools() = period(exact = true, unclassified = 0).copy(
        clients = mapOf("claude" to 600L, "codex" to 400L),
        clientCosts = mapOf("claude" to 1.0, "codex" to 0.2),
        models = mapOf("model-a" to 450L, "model-b" to 500L),
        modelCosts = mapOf("model-a" to 0.9, "model-b" to 0.25),
        clientComponents = ComponentMaps(
            cacheRead = mapOf("claude" to 400L, "codex" to 300L),
            cacheWrite = mapOf("claude" to 50L),
            output = mapOf("claude" to 10L, "codex" to 40L),
            unclassified = emptyMap(),
        ),
        clientModels = mapOf(
            "claude" to mapOf("model-a" to 450L, "model-b" to 100L),
            "codex" to mapOf("model-b" to 400L),
        ),
        clientModelCosts = mapOf(
            "claude" to mapOf("model-a" to 0.9, "model-b" to 0.05),
            "codex" to mapOf("model-b" to 0.2),
        ),
    )
}
