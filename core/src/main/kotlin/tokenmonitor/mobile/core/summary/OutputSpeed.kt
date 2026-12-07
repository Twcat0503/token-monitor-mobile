package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.TimedCounters

/**
 * Average output speed over a whole period, in tokens per second (docs/research/hub-api.md, "Output speed"):
 * timed output over timed duration, so a fleet-wide speed is duration-weighted. Null is "no reading": the hub did
 * not report throughput, or a counter is missing or not positive. Never zero.
 */
object OutputSpeed {
    fun period(summary: PeriodSummary?): Double? =
        summary?.takeIf { it.throughputReported == true }?.throughput?.let(::perSecond)

    /** [model] as the period's maps name it; a model missing from a present map has no reading either. */
    fun model(summary: PeriodSummary?, model: String): Double? =
        summary?.takeIf { it.throughputReported == true }?.modelThroughput?.get(model)?.let(::perSecond)

    private fun perSecond(counters: TimedCounters): Double? {
        val output = counters.timedOutputTokens?.takeIf { it > 0 } ?: return null
        val millis = counters.timedDurationMs?.takeIf { it > 0 } ?: return null
        return output * MILLIS_PER_SECOND / millis
    }

    private const val MILLIS_PER_SECOND = 1000.0
}
