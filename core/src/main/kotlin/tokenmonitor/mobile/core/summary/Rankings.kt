package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.Periods
import tokenmonitor.mobile.core.prefs.RankMetric
import tokenmonitor.mobile.core.prefs.RankPeriod

/**
 * One model or tool in a ranking. Either figure may be unknown: the hub sends tokens and costs separately.
 * An [unattributed] row is usage the hub counted but could not name; its [name] is empty.
 */
data class RankRow(val name: String, val tokens: Long?, val costUsd: Double?, val unattributed: Boolean = false)

/**
 * Models and tools (the hub's "clients") ranked for one period, from the `/api/stats` periods
 * (docs/research/hub-api.md). Rows without the ranking figure go last, never ranked as zero.
 */
object Rankings {
    fun period(periods: Periods, period: RankPeriod): PeriodSummary? = when (period) {
        RankPeriod.Today -> periods.today
        RankPeriod.Month -> periods.month
        RankPeriod.AllTime -> periods.allTime
    }

    fun models(summary: PeriodSummary?, metric: RankMetric): List<RankRow> =
        rank(summary?.models, summary?.modelCosts, metric)

    fun tools(summary: PeriodSummary?, metric: RankMetric): List<RankRow> =
        rank(summary?.clients, summary?.clientCosts, metric)

    private fun rank(tokens: Map<String, Long>?, costs: Map<String, Double>?, metric: RankMetric): List<RankRow> {
        val names = tokens.orEmpty().keys + costs.orEmpty().keys
        return ranked(names.map { RankRow(it, tokens?.get(it), costs?.get(it)) }, metric)
    }

    /** [rows] by [metric], largest first; rows without the figure go last, then by name. */
    internal fun ranked(rows: List<RankRow>, metric: RankMetric): List<RankRow> {
        val figure: (RankRow) -> Double? = when (metric) {
            RankMetric.Tokens -> { row -> row.tokens?.toDouble() }
            RankMetric.Cost -> { row -> row.costUsd }
        }
        return rows.sortedWith(compareBy<RankRow, Double?>(nullsLast(reverseOrder())) { figure(it) }.thenBy { it.name })
    }
}
