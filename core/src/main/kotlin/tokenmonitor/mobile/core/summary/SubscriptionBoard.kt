package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.Subscription
import java.time.LocalDate

/**
 * The shared subscription list as Limits lays it out (docs/research/hub-api.md, "`/api/subscriptions`"): each record
 * under the account it binds to, records that bind to no account at the end, and each provider's monthly total
 * against its month of API use. Records bound to an account hidden in Settings stay out of sight and out of every
 * total, as the account does.
 */
data class SubscriptionBoard(val placed: List<Placed>, val totals: List<ProviderTotal>, val monthlyUsd: Double) {
    /** A shown record and the account it binds to; null when it binds to none. */
    data class Placed(val record: Subscription, val account: ProviderLimit?)

    /** A provider's active records together, beside what its tools ran this month at API prices. */
    data class ProviderTotal(
        val provider: String,
        val count: Int,
        val monthlyUsd: Double,
        val usageUsd: Double?,
        val multiple: Double?,
    )

    val isEmpty: Boolean get() = placed.isEmpty()

    /** The records [account] carries, matched by identity because two accounts can read alike. */
    fun under(account: ProviderLimit): List<Subscription> = placed.filter { it.account === account }.map { it.record }

    val unbound: List<Subscription> get() = placed.filter { it.account == null }.map { it.record }

    companion object {
        /**
         * [providers] are the hub's Limits rows; [hidden] says which the user hid. Providers that are not set up
         * carry no account, so their records count as unbound. [month] is this month's usage for the value
         * comparison.
         */
        fun build(
            records: List<Subscription>,
            providers: List<ProviderLimit>,
            hidden: (ProviderLimit) -> Boolean,
            month: PeriodSummary?,
            today: LocalDate,
            rates: CurrencyRates,
        ): SubscriptionBoard {
            val accounts = providers.filterNot { it.isNotConfigured }
            val placed = records.map { Placed(it, SubscriptionAccounts.match(it, accounts)) }
                .filterNot { placed -> placed.account?.let(hidden) == true }
            val shown = placed.map { it.record }
            val ids = accounts.mapNotNull { it.provider?.trim()?.lowercase() }
            val order = (ids + shown.map { it.provider }).distinct()
            val totals = order.mapNotNull { provider ->
                val rollup = SubscriptionAccounts.rollup(shown, provider, today, rates)
                if (rollup.count == 0) return@mapNotNull null
                val usage = SubscriptionAccounts.usageUsd(month, provider)
                ProviderTotal(
                    provider,
                    rollup.count,
                    rollup.monthlyUsd,
                    usage,
                    SubscriptionAccounts.valueMultiple(rollup.monthlyUsd, usage),
                )
            }
            return SubscriptionBoard(placed, totals, Subscriptions.monthlyTotalUsd(shown, today, rates))
        }
    }
}
