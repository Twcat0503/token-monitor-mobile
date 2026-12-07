package tokenmonitor.mobile.core.sample

import tokenmonitor.mobile.core.model.History
import tokenmonitor.mobile.core.model.HistoryBucket
import tokenmonitor.mobile.core.model.HistoryDay
import tokenmonitor.mobile.core.sample.SampleSnapshot.Totals
import tokenmonitor.mobile.core.summary.Trends
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.sin

/**
 * Synthetic History for sample mode, consistent with [SampleSnapshot]: today's row is the sample's today and the
 * rows before it add up to the rest of all time. The month is not matched, since squeezing a month's tokens into
 * its first days would draw spikes no real month has. Weekends are quieter, some days have no usage, and only the
 * latest 30 days carry token components, as a hub's History does.
 */
@Suppress("MagicNumber")
object SampleHistory {
    fun create(now: Instant, zone: ZoneId): History {
        val today = now.atZone(zone).toLocalDate()
        val earlier = active(today.minusDays(SPAN_DAYS - 1L), today.minusDays(1))
        val beforeToday = Totals(
            SampleSnapshot.ALL_TIME.tokens - SampleSnapshot.TODAY.tokens,
            SampleSnapshot.ALL_TIME.cost - SampleSnapshot.TODAY.cost,
        )
        val totals = spread(earlier, beforeToday) + (today to SampleSnapshot.TODAY)
        val rows = totals.map { (date, day) -> row(date, day, today) }
        return History(daily = leveled(rows))
    }

    /** The days from [from] to [to] with usage: a few quiet days of each month have none. */
    private fun active(from: LocalDate, to: LocalDate): List<LocalDate> = generateSequence(from) { it.plusDays(1) }
        .takeWhile { !it.isAfter(to) }
        .filter { (it.toEpochDay() * 7 + 3) % 11 != 0L }
        .toList()

    /** [total] spread over [days] by each day's weight; the last day takes what rounding leaves. */
    private fun spread(days: List<LocalDate>, total: Totals): List<Pair<LocalDate, Totals>> {
        if (days.isEmpty()) return emptyList()
        val tokenWeights = days.map(::weight)
        val costWeights = days.mapIndexed { index, day -> tokenWeights[index] * price(day) }
        val tokens = tokenWeights.map { (total.tokens * it / tokenWeights.sum()).toLong() }.toMutableList()
        tokens[tokens.lastIndex] += total.tokens - tokens.sum()
        return days.mapIndexed { index, day ->
            day to Totals(tokens[index], total.cost * costWeights[index] / costWeights.sum())
        }
    }

    private fun weight(day: LocalDate): Double {
        val epoch = day.toEpochDay()
        val weekend = day.dayOfWeek.value >= WEEKEND_FROM
        return (if (weekend) 0.3 else 1.0) * (1 + 0.45 * sin(epoch / 9.0)) * (1 + 0.3 * ((epoch * 37) % 10) / 10)
    }

    /** Some days run pricier models, so the cost calendar differs from the token one. */
    private fun price(day: LocalDate): Double = 0.75 + ((day.toEpochDay() * 13) % 7) / 12.0

    private fun row(date: LocalDate, totals: Totals, today: LocalDate): HistoryDay {
        val period = SampleSnapshot.period(totals.tokens, totals.cost)
        val split = ChronoUnit.DAYS.between(date, today) < COMPONENT_DAYS
        val messages = maxOf(1L, totals.tokens / TOKENS_PER_MESSAGE)
        return HistoryDay(
            date = date,
            tokens = totals.tokens,
            costUsd = totals.cost,
            messages = messages,
            activeTimeMs = messages * MILLIS_PER_MESSAGE,
            cacheReadTokens = if (split) period.cacheReadTokens else 0,
            cacheWriteTokens = if (split) period.cacheWriteTokens else 0,
            outputTokens = if (split) period.outputTokens else 0,
            unclassifiedTokens = if (split) 0 else totals.tokens,
            componentsExact = split,
            clients = buckets(period.clients, period.clientCosts),
            models = buckets(period.models, period.modelCosts),
            tokenLevel = null,
            costLevel = null,
        )
    }

    private fun buckets(tokens: Map<String, Long>?, costs: Map<String, Double>?): Map<String, HistoryBucket> =
        tokens.orEmpty().mapValues { (name, count) -> HistoryBucket(count, costs?.get(name)) }

    /** The hub's heat levels, each against the window's busiest day. */
    private fun leveled(rows: List<HistoryDay>): List<HistoryDay> {
        val tokenPeak = rows.maxOf { it.tokens ?: 0 }.toDouble()
        val costPeak = rows.maxOf { it.costUsd ?: 0.0 }
        return rows.map {
            it.copy(
                tokenLevel = Trends.level((it.tokens ?: 0).toDouble(), tokenPeak),
                costLevel = Trends.level(it.costUsd ?: 0.0, costPeak),
            )
        }
    }

    /** About eleven months, so the year calendar starts with a month before History began. */
    private const val SPAN_DAYS = 330
    private const val COMPONENT_DAYS = 30
    private const val WEEKEND_FROM = 6
    private const val TOKENS_PER_MESSAGE = 38_000L
    private const val MILLIS_PER_MESSAGE = 95_000L
}
