package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.HistoryBucket
import tokenmonitor.mobile.core.model.HistoryDay
import tokenmonitor.mobile.core.prefs.RankMetric

/** The tool or model a trend is about. */
enum class TrendKind { Tool, Model }

/** What each tool or model used of History's days. */
object TrendParts {
    /**
     * [days] with only [name]'s part of each. A day it had no part in is a day without usage; on a day the hub did
     * not split, its part is unknown.
     */
    fun only(days: List<TrendDay>, kind: TrendKind, name: String): List<TrendDay> = days.map { day ->
        val usage = day.usage ?: return@map day
        val buckets = usage.buckets(kind)
        val part = buckets?.get(name)
        val known = usage.copy(tokens = part?.tokens, costUsd = part?.costUsd)
        day.copy(usage = known.takeIf { buckets == null || part != null })
    }

    /** The day's tools or models with an unattributed remainder; null when the hub sent no such split. */
    fun parts(day: HistoryDay, kind: TrendKind, metric: RankMetric): List<RankRow>? =
        parts(listOf(TrendDay(day.date, day)), kind, metric)

    /**
     * The tools or models of all [days] together. What days without a split used is part of the unattributed
     * remainder; null when none of the days has one.
     */
    fun parts(days: List<TrendDay>, kind: TrendKind, metric: RankMetric): List<RankRow>? {
        val split = days.mapNotNull { it.usage?.buckets(kind) }
        if (split.isEmpty() && days.any { it.usage != null }) return null
        val named = split.flatMap { it.entries }.groupBy({ it.key }, { it.value })
        val totals = Trends.totals(days)
        return Attribution.breakdown(
            tokens = named.sums { it.tokens }.mapValues { (_, counts) -> counts.sum() },
            costs = named.sums { it.costUsd }.mapValues { (_, costs) -> costs.sum() },
            totalTokens = totals.tokens,
            totalCost = totals.costUsd,
            metric = metric,
        )
    }

    /** Each name's known figures; a name the hub sent no figure for is left out. */
    private fun <T : Any> Map<String, List<HistoryBucket>>.sums(figure: (HistoryBucket) -> T?): Map<String, List<T>> =
        mapValues { (_, buckets) -> buckets.mapNotNull(figure) }.filterValues { it.isNotEmpty() }

    /** Null without a split: the hub leaves it out, or sends an empty one for a day whose computer sent none. */
    private fun HistoryDay.buckets(kind: TrendKind): Map<String, HistoryBucket>? = when (kind) {
        TrendKind.Tool -> clients
        TrendKind.Model -> models
    }?.takeIf { it.isNotEmpty() }
}
