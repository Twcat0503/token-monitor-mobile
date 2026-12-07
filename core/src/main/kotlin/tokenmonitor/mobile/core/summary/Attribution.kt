package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.prefs.RankMetric
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Which models a tool ran and which tools ran a model, from `clientModels` and `clientModelCosts`
 * (docs/research/hub-api.md). Usage the hub counted for the tool or model but could not name becomes one
 * unattributed row, as upstream's `attributionRows` does (`src/electron/renderer/usageAttributionRows.js`), so
 * the rows add up to the total. A null result means the hub sent no per-tool model split at all.
 */
object Attribution {
    /** The models [tool] ran in the period. */
    fun modelsOf(summary: PeriodSummary?, tool: String, metric: RankMetric): List<RankRow>? = summary?.let {
        breakdown(
            tokens = it.clientModels?.let { byTool -> byTool[tool].orEmpty() },
            costs = it.clientModelCosts?.let { byTool -> byTool[tool].orEmpty() },
            totalTokens = it.clients?.get(tool),
            totalCost = it.clientCosts?.get(tool),
            metric = metric,
        )
    }

    /** The tools that ran [model] in the period. */
    fun toolsOf(summary: PeriodSummary?, model: String, metric: RankMetric): List<RankRow>? = summary?.let {
        breakdown(
            tokens = it.clientModels?.let { byTool -> pick(byTool, model) },
            costs = it.clientModelCosts?.let { byTool -> pick(byTool, model) },
            totalTokens = it.models?.get(model),
            totalCost = it.modelCosts?.get(model),
            metric = metric,
        )
    }

    /**
     * [tokens] and [costs] by name, ranked by [metric], then what they leave of [totalTokens] and [totalCost] as
     * one unattributed row. Null when both maps are missing: the hub sent no split at all.
     */
    fun breakdown(
        tokens: Map<String, Long>?,
        costs: Map<String, Double>?,
        totalTokens: Long?,
        totalCost: Double?,
        metric: RankMetric,
    ): List<RankRow>? {
        if (tokens == null && costs == null) return null
        val named = (tokens.orEmpty().keys + costs.orEmpty().keys)
            .map { name -> RankRow(name, tokens?.let { it[name] ?: 0 }, costs?.let { it[name] ?: 0.0 }) }
            .filter { (it.tokens ?: 0) > 0 || (it.costUsd ?: 0.0) > 0 }
        val rest = remainder(named, totalTokens.takeIf { tokens != null }, totalCost.takeIf { costs != null })
        return Rankings.ranked(named, metric) + listOfNotNull(rest)
    }

    private fun <T> pick(byTool: Map<String, Map<String, T>>, model: String): Map<String, T> =
        byTool.mapNotNull { (tool, models) -> models[model]?.let { tool to it } }.toMap()

    /**
     * What [totalTokens] and [totalCost] leave once the named rows are taken out; null when nothing is left.
     * Tokens left with no cost left have an unknown cost: the named rows already spent it, which does not make
     * those tokens free.
     */
    internal fun remainder(named: List<RankRow>, totalTokens: Long?, totalCost: Double?): RankRow? {
        val tokens = totalTokens?.let { max(0, it - named.sumOf { row -> row.tokens ?: 0 }) }
        val costLeft = totalCost?.let { max(0.0, micros(it - named.sumOf { row -> row.costUsd ?: 0.0 })) }
        val cost = costLeft?.takeUnless { it == 0.0 && (tokens ?: 0) > 0 }
        val left = (tokens ?: 0) > 0 || (cost ?: 0.0) > 0
        return if (left) RankRow("", tokens, cost, unattributed = true) else null
    }

    /** Rounds sums of floating-point costs to a millionth of a dollar, so their noise never shows as a remainder. */
    private fun micros(usd: Double): Double = (usd * MICROS).roundToLong() / MICROS

    private const val MICROS = 1_000_000.0
}
