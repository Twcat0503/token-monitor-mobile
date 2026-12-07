package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.format.DisplayCurrency
import tokenmonitor.mobile.core.model.Subscription
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * The exchange rates totals are converted with: the built-in table's, and the user's manual rate for the display
 * currency, as costs are shown.
 */
class CurrencyRates(private val display: DisplayCurrency = DisplayCurrency.USD, private val override: Double? = null) {
    fun rate(currency: DisplayCurrency): Double =
        if (currency == display) currency.rate(override) else currency.builtInRate

    /** [amountMinor] hundredths of [currency] in USD. */
    fun usd(amountMinor: Long, currency: DisplayCurrency): Double = amountMinor / MINOR_PER_UNIT / rate(currency)

    /** [amountMinor] hundredths of [from] in hundredths of [to], through USD as upstream converts. */
    fun convertMinor(amountMinor: Long, from: DisplayCurrency, to: DisplayCurrency): Long =
        Math.round(usd(amountMinor, from) * rate(to) * MINOR_PER_UNIT)

    private companion object {
        const val MINOR_PER_UNIT = 100.0
    }
}

/**
 * A recorded plan's schedule and cost, ported from upstream's `src/shared/subscriptionDisplay.js` at the pinned
 * commit (docs/research/hub-api.md, "`/api/subscriptions`"). Dates are calendar days and [today] is the phone's.
 * Periods always step from the start date, so a plan that began on the 31st renews on the last day of short
 * months and returns to the 31st after them.
 */
object Subscriptions {
    /** How long a plan has run, frozen where its coverage stopped; null for a top-up ledger. */
    sealed interface Elapsed {
        data object NotStarted : Elapsed

        data class Months(val count: Int) : Elapsed

        /** Under a month, where "0 months" would read as a bug beside a paid total. */
        data class Days(val count: Long) : Elapsed
    }

    /** The period boundary on or after [today], charged or not; an override wins until it has passed. */
    fun scheduledRenewal(subscription: Subscription, today: LocalDate): LocalDate? {
        val override = subscription.nextRenewalOverride?.takeIf { !it.isBefore(today) }
        return when {
            subscription.isTopUp -> null
            override != null -> override
            subscription.startDate == null -> null
            else -> firstBoundaryFrom(subscription, today)
        }
    }

    private fun firstBoundaryFrom(subscription: Subscription, today: LocalDate): LocalDate {
        val anchor = requireNotNull(subscription.startDate)
        var periods = (monthsBetween(anchor, today) / intervalMonths(subscription)).coerceAtLeast(0)
        while (boundary(subscription, periods).isBefore(today)) periods++
        while (periods > 0 && !boundary(subscription, periods - 1).isBefore(today)) periods--
        return boundary(subscription, periods)
    }

    /** The next charge, which exists only while the plan renews. */
    fun nextCharge(subscription: Subscription, today: LocalDate): LocalDate? =
        if (subscription.autoRenew) scheduledRenewal(subscription, today) else null

    /** Where charges stop for good: the end date, or one period after the start for a plan that does not renew. */
    fun coverageStop(subscription: Subscription): LocalDate? = when {
        subscription.isTopUp -> null
        subscription.endDate != null -> subscription.endDate
        subscription.autoRenew -> null
        else -> subscription.startDate?.let { boundary(subscription, 1) }
    }

    /** How long the money paid lasts: the stop date once there is one, else the next renewal. */
    fun coverageEnd(subscription: Subscription, today: LocalDate): LocalDate? =
        if (subscription.isTopUp) null else coverageStop(subscription) ?: scheduledRenewal(subscription, today)

    /** Calendar days from [today] to [coverageEnd]; negative once a plan has ended. */
    fun daysLeft(subscription: Subscription, today: LocalDate): Long? =
        coverageEnd(subscription, today)?.let { ChronoUnit.DAYS.between(today, it) }

    /** The price times the charges taken so far, the first on the start date (never a trial start). */
    fun paidMinor(subscription: Subscription, today: LocalDate): Long =
        subscription.amountMinor * charges(subscription, today)

    fun elapsed(subscription: Subscription, today: LocalDate): Elapsed? {
        val start = subscription.startDate
        if (subscription.isTopUp || start == null) return null
        val asOf = coverageStop(subscription)?.takeIf { it.isBefore(today) } ?: today
        val days = ChronoUnit.DAYS.between(start, asOf)
        val months = subscribedMonths(subscription, asOf)
        return when {
            days < 0 -> Elapsed.NotStarted
            months >= 1 -> Elapsed.Months(months)
            else -> Elapsed.Days(days)
        }
    }

    /** Charges taken so far: one on the start date, then one per boundary passed before the stop date. */
    private fun charges(subscription: Subscription, today: LocalDate): Int {
        val anchor = subscription.startDate
        if (subscription.isTopUp || anchor == null || anchor.isAfter(today)) return 0
        var periods = (monthsBetween(anchor, today) / intervalMonths(subscription)).coerceAtLeast(0)
        while (!boundary(subscription, periods + 1).isAfter(today)) periods++
        while (periods > 0 && boundary(subscription, periods).isAfter(today)) periods--
        coverageStop(subscription)?.let { stop ->
            while (periods > 0 && !boundary(subscription, periods).isBefore(stop)) periods--
        }
        return periods + 1
    }

    /** Whole months since the start date, as of [asOf]. */
    private fun subscribedMonths(subscription: Subscription, asOf: LocalDate): Int {
        val anchor = subscription.startDate
        if (subscription.isTopUp || anchor == null) return 0
        var months = monthsBetween(anchor, asOf)
        if (asOf.dayOfMonth < anchor.dayOfMonth) months--
        return months.coerceAtLeast(0)
    }

    /** A plan still being paid for; an ended one drops out of every total but stays listed. */
    fun isActive(subscription: Subscription, today: LocalDate): Boolean =
        coverageStop(subscription)?.isAfter(today) ?: true

    /** What a record costs this month in USD: a plan's price over its months, a ledger's top-ups this month. */
    fun monthlyUsd(subscription: Subscription, today: LocalDate, rates: CurrencyRates): Double = when {
        subscription.isTopUp -> rates.usd(TopUps.monthMinor(subscription, today), subscription.currency)
        else -> rates.usd(subscription.amountMinor, subscription.currency) / intervalMonths(subscription)
    }

    fun monthlyTotalUsd(subscriptions: List<Subscription>, today: LocalDate, rates: CurrencyRates): Double =
        subscriptions.filter { isActive(it, today) }.sumOf { monthlyUsd(it, today, rates) }

    private fun intervalMonths(subscription: Subscription): Int = when (subscription.interval) {
        Subscription.Interval.Year -> subscription.intervalCount * MONTHS_PER_YEAR
        Subscription.Interval.Month -> subscription.intervalCount
    }

    private fun boundary(subscription: Subscription, periods: Int): LocalDate =
        requireNotNull(subscription.startDate).plusMonths(periods.toLong() * intervalMonths(subscription))

    private fun monthsBetween(from: LocalDate, to: LocalDate): Int =
        (to.year - from.year) * MONTHS_PER_YEAR + (to.monthValue - from.monthValue)

    private const val MONTHS_PER_YEAR = 12
}
