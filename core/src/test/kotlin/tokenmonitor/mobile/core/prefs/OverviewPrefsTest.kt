package tokenmonitor.mobile.core.prefs

import tokenmonitor.mobile.core.model.LimitWindow
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.core.summary.QuotaSummary
import tokenmonitor.mobile.core.summary.RankRow
import tokenmonitor.mobile.core.summary.Rankings
import kotlin.test.Test
import kotlin.test.assertEquals

class OverviewPrefsTest {
    @Test
    fun `the board comes first and hidden sections leave`() {
        val prefs = OverviewPrefs(
            hidden = OverviewPrefs.OPTIONAL + OverviewSection.StaleDevices + OverviewSection.Tools,
        )

        assertEquals(
            listOf(
                OverviewSection.Board,
                OverviewSection.Windows,
                OverviewSection.Today,
                OverviewSection.Periods,
                OverviewSection.Models,
            ),
            prefs.shown,
        )
        assertEquals(OverviewSection.StaleDevices, OverviewPrefs(hidden = setOf(OverviewSection.Board)).shown.first())
    }

    @Test
    fun `sections move one place and stop at the ends`() {
        val prefs = OverviewPrefs()

        assertEquals(OverviewSection.Today, prefs.moved(OverviewSection.Today, up = true).order[1])
        assertEquals(prefs, prefs.moved(OverviewSection.StaleDevices, up = true))
        assertEquals(prefs, prefs.moved(OverviewPrefs.DEFAULT_ORDER.last(), up = false))
        assertEquals(prefs, prefs.moved(OverviewSection.Board, up = false))
    }

    @Test
    fun `a stored order drops junk and keeps new sections`() {
        assertEquals(
            listOf(OverviewSection.Today, OverviewSection.Windows) +
                (OverviewPrefs.DEFAULT_ORDER - OverviewSection.Today - OverviewSection.Windows),
            OverviewPrefs.normalizedOrder(listOf("Today", "Board", "Nope", "Windows", "Today")),
        )
        assertEquals(OverviewPrefs.DEFAULT_ORDER, OverviewPrefs.normalizedOrder(emptyList()))
    }

    @Test
    fun `rankings sort by the chosen figure and keep unknown figures last`() {
        val summary = PeriodSummary(
            totalTokens = null,
            costUsd = null,
            outputTokens = null,
            cacheReadTokens = null,
            cacheWriteTokens = null,
            clients = mapOf("codex" to 300L, "claude" to 900L),
            clientCosts = mapOf("codex" to 2.5, "claude" to 1.0, "other" to 0.2),
            models = mapOf("model-a" to 10L, "model-b" to 40L),
            modelCosts = mapOf("model-a" to 3.0),
        )

        assertEquals(listOf("model-b", "model-a"), Rankings.models(summary, RankMetric.Tokens).map(RankRow::name))
        assertEquals(listOf("model-a", "model-b"), Rankings.models(summary, RankMetric.Cost).map(RankRow::name))
        assertEquals(
            listOf(RankRow("claude", 900, 1.0), RankRow("codex", 300, 2.5), RankRow("other", null, 0.2)),
            Rankings.tools(summary, RankMetric.Tokens),
        )
        assertEquals(emptyList(), Rankings.models(null, RankMetric.Tokens))
    }

    @Test
    fun `windows sort by reset, least left or provider`() {
        val rows = listOf(row("claude", 0.6), row("codex", 0.1), row("antigravity", null), row("claude", 0.3))

        assertEquals(rows, QuotaSummary.sorted(rows, QuotaSort.ResetTime))
        assertEquals(
            listOf(0.1, 0.3, 0.6, null),
            QuotaSummary.sorted(rows, QuotaSort.LeastLeft).map { it.remainingShare },
        )
        assertEquals(
            listOf("antigravity" to null, "claude" to 0.6, "claude" to 0.3, "codex" to 0.1),
            QuotaSummary.sorted(rows, QuotaSort.Provider).map { it.provider.provider to it.remainingShare },
        )
    }

    private fun row(provider: String, share: Double?) = QuotaRow(
        provider = ProviderLimit(provider, null, null, ProviderLimit.STATUS_OK, false, null, null),
        window = LimitWindow(null, null, null, null, null, null, null, null, null, null, null, null, null),
        remainingShare = share,
        elapsedShare = null,
    )
}
