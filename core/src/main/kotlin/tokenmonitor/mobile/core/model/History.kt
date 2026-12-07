package tokenmonitor.mobile.core.model

import java.time.LocalDate

/**
 * The subset of `GET /api/history` the app reads (docs/research/hub-api.md). [daily] is null when the hub sent no
 * daily rows at all, which is not the same as a History without usage.
 */
data class History(val daily: List<HistoryDay>?) {
    /** The first day with a row: before it History holds no record at all, which is not a record of no usage. */
    val firstDay: LocalDate? get() = daily?.minOfOrNull { it.date }

    /** The latest day with a row before [date]. */
    fun dayBefore(date: LocalDate): LocalDate? = daily?.filter { it.date < date }?.maxOfOrNull { it.date }

    /** The earliest day with a row after [date]. */
    fun dayAfter(date: LocalDate): LocalDate? = daily?.filter { it.date > date }?.minOfOrNull { it.date }
}

/**
 * One device-local calendar day with usage. The component fields may be `0` for "not known" on older rows;
 * [componentsExact] is the hub's `tokenComponentsAvailable`. [tokenLevel] and [costLevel] are the hub's 0–4 heat
 * levels for the day.
 */
data class HistoryDay(
    val date: LocalDate,
    val tokens: Long?,
    val costUsd: Double?,
    val messages: Long?,
    val activeTimeMs: Long?,
    val cacheReadTokens: Long?,
    val cacheWriteTokens: Long?,
    val outputTokens: Long?,
    val unclassifiedTokens: Long?,
    val componentsExact: Boolean?,
    val clients: Map<String, HistoryBucket>?,
    val models: Map<String, HistoryBucket>?,
    val tokenLevel: Int?,
    val costLevel: Int?,
)

/** A tool's or model's part of a day. */
data class HistoryBucket(val tokens: Long?, val costUsd: Double?)
