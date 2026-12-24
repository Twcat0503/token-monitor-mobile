package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.History
import tokenmonitor.mobile.core.model.HistoryBucket
import tokenmonitor.mobile.core.model.HistoryDay
import tokenmonitor.mobile.core.prefs.RankMetric
import java.time.LocalDate
import java.time.YearMonth

/** The span of the daily chart, in calendar days. */
enum class TrendRange(val days: Int) { Week(days = 7), Month(days = 30), Quarter(days = 90) }

/** One calendar day; [usage] is null for a day History has no row for, which had no recorded usage. */
data class TrendDay(val date: LocalDate, val usage: HistoryDay?)

/** [activeDays] with usage; [currentStreak] and [longestStreak] are runs of consecutive active days. */
data class Activity(val activeDays: Int, val currentStreak: Int, val longestStreak: Int)

/**
 * A span's sums. A day without a row had no recorded usage and adds zero, so a span without rows sums to zero; a
 * sum is null only when the span has rows and none of them carries the figure.
 */
data class SpanTotals(val tokens: Long?, val costUsd: Double?)

/**
 * Daily trends and the year calendar from History (docs/research/hub-api.md, "`/api/history`"). Days are the
 * hub's device-local calendar days; a day without a row inside History's window had no recorded usage.
 */
object Trends {
    /** The last day trends cover: History's last row or [today], whichever is later, as upstream's Trends view does. */
    fun end(history: History, today: LocalDate): LocalDate =
        history.daily?.lastOrNull()?.date?.takeIf { it.isAfter(today) } ?: today

    /** Every calendar day of [range] up to [end], oldest first. */
    fun days(history: History, range: TrendRange, end: LocalDate): List<TrendDay> =
        span(history, end.minusDays(range.days - 1L), end)

    /** The twelve calendar months ending with [end]'s, oldest first. */
    fun months(end: LocalDate): List<YearMonth> =
        (CALENDAR_MONTHS - 1 downTo 0).map { YearMonth.from(end).minusMonths(it.toLong()) }

    /** Every calendar day from [from] to [to], oldest first. */
    fun span(history: History, from: LocalDate, to: LocalDate): List<TrendDay> {
        val byDate = history.daily.orEmpty().associateBy { it.date }
        return generateSequence(from) { it.plusDays(1) }
            .takeWhile { !it.isAfter(to) }
            .map { TrendDay(it, byDate[it]) }
            .toList()
    }

    fun value(day: HistoryDay?, metric: RankMetric): Double? = when (metric) {
        RankMetric.Tokens -> day?.tokens?.toDouble()
        RankMetric.Cost -> day?.costUsd
    }

    /** The day's 0–4 heat level for [metric]: the hub's, or the same rule against the peak when it sent none. */
    fun level(day: HistoryDay?, metric: RankMetric, history: History): Int {
        if (day == null) return 0
        val sent = when (metric) {
            RankMetric.Tokens -> day.tokenLevel
            RankMetric.Cost -> day.costLevel
        }
        if (sent != null) return sent
        val peak = history.daily.orEmpty().maxOfOrNull { value(it, metric) ?: 0.0 } ?: 0.0
        return level(value(day, metric) ?: 0.0, peak)
    }

    /** Upstream's buckets (`aggregateDaily`): each quarter of [peak] is a step; anything above zero is at least 1. */
    fun level(value: Double, peak: Double): Int {
        if (value <= 0 || peak <= 0) return 0
        val ratio = value / peak
        return when {
            ratio >= HIGH -> MAX_LEVEL
            ratio >= HALF -> MAX_LEVEL - 1
            ratio >= QUARTER -> MAX_LEVEL - 2
            else -> 1
        }
    }

    /**
     * Active days in [days], the run ending on the last day (or on the day before, while the last has no usage yet,
     * so a streak is not broken before the day's work starts) and the longest run.
     */
    fun activity(days: List<TrendDay>): Activity {
        var longest = 0
        var run = 0
        days.forEach { day ->
            run = if (day.usage.active) run + 1 else 0
            longest = maxOf(longest, run)
        }
        val current = days.dropLast(if (days.lastOrNull()?.usage.active) 0 else 1)
            .takeLastWhile { it.usage.active }
            .size
        return Activity(days.count { it.usage.active }, current, longest)
    }

    fun totals(days: List<TrendDay>): SpanTotals {
        val rows = days.mapNotNull { it.usage }
        return SpanTotals(
            tokens = rows.mapNotNull { it.tokens }.takeIf { it.isNotEmpty() || rows.isEmpty() }?.sum(),
            costUsd = rows.mapNotNull { it.costUsd }.takeIf { it.isNotEmpty() || rows.isEmpty() }?.sum(),
        )
    }

    /** As many days right before [days], or null when History does not reach that far back. */
    fun before(history: History, days: List<TrendDay>): List<TrendDay>? {
        val from = days.firstOrNull()?.date ?: return null
        val earlier = from.minusDays(days.size.toLong())
        return span(history, earlier, from.minusDays(1)).takeIf { history.firstDay?.isAfter(earlier) == false }
    }

    /**
     * How much more or less [days] used than [before]: 0.12 is 12 % more. Null when nothing was used before or a
     * day with usage lacks the figure, since a part of a sum is no ground for a comparison.
     */
    fun change(days: List<TrendDay>, before: List<TrendDay>, metric: RankMetric): Double? {
        if ((days + before).any { it.usage != null && value(it.usage, metric) == null }) return null
        val earlier = before.sumOf { value(it.usage, metric) ?: 0.0 }
        return if (earlier > 0) days.sumOf { value(it.usage, metric) ?: 0.0 } / earlier - 1 else null
    }

    private val HistoryDay?.active: Boolean get() = (this?.tokens ?: 0) > 0 || (this?.costUsd ?: 0.0) > 0

    const val MAX_LEVEL = 4
    private const val CALENDAR_MONTHS = 12
    private const val HIGH = 0.75
    private const val HALF = 0.5
    private const val QUARTER = 0.25
}
