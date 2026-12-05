package tokenmonitor.mobile.core.surface

import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.StatsSnapshot
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/**
 * Today's and this month's totals as a surface may show them from a saved snapshot. Once the phone's calendar has
 * moved past the fetch's day (or month), the saved figures belong to a period that is over, so they read as
 * unknown instead of being labelled today. The hub's own day boundary may lie in another time zone; this only
 * keeps a finished day from passing as the current one.
 */
data class UsageReading(
    val today: PeriodSummary?,
    val month: PeriodSummary?,
    val dayTurned: Boolean,
    val monthTurned: Boolean,
) {
    companion object {
        fun of(snapshot: StatsSnapshot, fetchedAt: Instant, now: Instant, zone: ZoneId): UsageReading {
            val fetched = LocalDate.ofInstant(fetchedAt, zone)
            val current = LocalDate.ofInstant(now, zone)
            val dayTurned = current.isAfter(fetched)
            val monthTurned = current.withDayOfMonth(1).isAfter(fetched.withDayOfMonth(1))
            return UsageReading(
                today = snapshot.periods.today.takeUnless { dayTurned },
                month = snapshot.periods.month.takeUnless { monthTurned },
                dayTurned = dayTurned,
                monthTurned = monthTurned,
            )
        }

        /**
         * The next local midnight that changes what [of] returns: the end of the fetch's day, then the end of its
         * month. Null when the snapshot carries neither period or both have already turned.
         */
        fun nextTurn(snapshot: StatsSnapshot, fetchedAt: Instant, now: Instant, zone: ZoneId): Instant? {
            val fetched = LocalDate.ofInstant(fetchedAt, zone)
            val dayEnd = fetched.plusDays(1).atStartOfDay(zone).toInstant()
            val monthEnd = fetched.with(TemporalAdjusters.firstDayOfNextMonth()).atStartOfDay(zone).toInstant()
            return listOfNotNull(
                dayEnd.takeIf { snapshot.periods.today != null },
                monthEnd.takeIf { snapshot.periods.month != null },
            ).filter { it.isAfter(now) }.minOrNull()
        }
    }
}
