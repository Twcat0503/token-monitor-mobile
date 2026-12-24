package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.format.DisplayCurrency
import tokenmonitor.mobile.core.model.Subscription
import tokenmonitor.mobile.core.model.TopUp
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.floor

/**
 * A top-up ledger's figures, from upstream's `src/shared/subscriptionDisplay.js` at the pinned commit. A ledger has no
 * schedule: what it says is when money went in, and, beside the account's live balance, how fast it goes out.
 */
object TopUps {
    /** How fast the balance falls and when it runs out; no burn means nothing has been spent since the first top-up. */
    data class Projection(val dailyBurn: Double, val runsOut: LocalDate?, val daysLeft: Long?)

    fun last(ledger: Subscription): TopUp? = ledger.topUps.firstOrNull()

    fun totalMinor(ledger: Subscription): Long = ledger.topUps.sumOf { it.amountMinor }

    /** Everything put in during [today]'s calendar month, the figure a month's usage cost is compared with. */
    fun monthMinor(ledger: Subscription, today: LocalDate): Long {
        val month = YearMonth.from(today)
        return ledger.topUps.filter { YearMonth.from(it.date) == month }.sumOf { it.amountMinor }
    }

    /**
     * Burn measured across the whole ledger: everything topped up, in the balance's currency, less the [balance] left,
     * over the days since the first top-up, assuming the balance was zero just before it. Money carried in from
     * earlier is invisible here, which understates the burn: the safe side for a run-out date. Less than half a
     * hundredth is the noise of a balance summed in floating point, not spending; a run-out date that would be
     * [FORESEEABLE_DAYS] away says nothing, and further on there is no such date at all.
     */
    fun projection(
        ledger: Subscription,
        balance: Double?,
        balanceCurrency: DisplayCurrency,
        today: LocalDate,
        rates: CurrencyRates,
    ): Projection? {
        val first = ledger.topUps.lastOrNull()?.date
        if (first == null || balance == null) return null
        val poured = rates.convertMinor(totalMinor(ledger), ledger.currency, balanceCurrency) / MINOR_PER_UNIT
        val days = ChronoUnit.DAYS.between(first, today)
        if (poured <= 0 || days <= 0) return null
        val spent = poured - balance
        if (spent < NOISE) return Projection(0.0, null, null)
        val burn = spent / days
        val left = floor(balance.coerceAtLeast(0.0) / burn).takeIf { it < FORESEEABLE_DAYS }?.toLong()
        return Projection(burn, left?.let(today::plusDays), left)
    }

    private const val MINOR_PER_UNIT = 100.0
    private const val NOISE = 0.005
    private const val FORESEEABLE_DAYS = 36_500L
}
