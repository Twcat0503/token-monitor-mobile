package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.format.Money
import tokenmonitor.mobile.core.model.LimitWindow
import tokenmonitor.mobile.core.model.ProviderBalance
import tokenmonitor.mobile.core.model.ProviderLimit

/**
 * Money windows, after upstream's `src/shared/limits/balanceDisplay.js` and `windowText.js` at the pinned commit
 * (docs/research/hub-api.md, "Credits, balances and spend"): a `credits` window is money or points left, a `spend`
 * window money already used.
 */
object Balances {
    enum class SpendPeriod { Today, Week, Month, AllTime }

    fun isCredits(window: LimitWindow): Boolean = window.metric == CREDITS

    /** A `spend` window, or the metric-less `Usage credits` billing window hubs older than the metric send. */
    fun isSpend(window: LimitWindow): Boolean = window.metric == SPEND ||
        (window.metric == null && window.kind == BILLING && window.label == LEGACY_SPEND_LABEL)

    /** Money windows have no quota to refill: without a boundary they have no reset to wait for. */
    fun isMoney(window: LimitWindow): Boolean = isCredits(window) || isSpend(window)

    /** What a `credits` window has left: its own `remaining`, else the provider's balance. */
    fun creditsAmount(provider: ProviderLimit, window: LimitWindow): Double? =
        window.remaining ?: provider.balance?.amount

    /** The window's currency when it names one (an unreadable one reads as USD), else the balance's, else USD. */
    fun currency(provider: ProviderLimit, window: LimitWindow): String = Money.code(
        window.currency.takeUnless { it.isNullOrBlank() } ?: provider.balance?.currency,
    ) ?: USD

    /**
     * A meter for a balance without a quota: what is left over this month's inferred starting funds, left plus spent
     * this month. Null where the hub forbids a meter or sends a real percentage. Display-only: it is never a quota
     * share, so it never turns a row critical or picks the tightest window.
     */
    fun derivedShare(provider: ProviderLimit, window: LimitWindow): Double? {
        if (!isCredits(window) || window.showMeter == false) return null
        if (window.usedPercent != null || window.remainingPercent != null) return null
        val funds = creditsAmount(provider, window)?.coerceAtLeast(0.0) ?: return null
        if (funds == 0.0) return 0.0
        val spent = provider.balance?.monthSpend?.coerceAtLeast(0.0) ?: 0.0
        return (funds / (funds + spent)).coerceIn(0.0, 1.0)
    }

    /** The periods the balance says money was spent in, in order. */
    fun spends(balance: ProviderBalance?): List<Pair<SpendPeriod, Double>> = listOfNotNull(
        balance?.todaySpend?.let { SpendPeriod.Today to it },
        balance?.weekSpend?.let { SpendPeriod.Week to it },
        balance?.monthSpend?.let { SpendPeriod.Month to it },
        balance?.allTimeSpend?.let { SpendPeriod.AllTime to it },
    )

    private const val CREDITS = "credits"
    private const val SPEND = "spend"
    private const val BILLING = "billing"
    private const val LEGACY_SPEND_LABEL = "Usage credits"
    private const val USD = "USD"
}
