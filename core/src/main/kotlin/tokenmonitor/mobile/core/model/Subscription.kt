package tokenmonitor.mobile.core.model

import tokenmonitor.mobile.core.format.DisplayCurrency
import java.time.LocalDate

/**
 * The hub's shared subscription list (docs/research/hub-api.md, "`/api/subscriptions`"), normalized as upstream's
 * readers do. [updatedAt] is `""` until the list is first written.
 */
data class SubscriptionList(val updatedAt: String?, val subscriptions: List<Subscription>) {
    override fun toString(): String = "SubscriptionList(records=${subscriptions.size})"
}

/**
 * One recorded subscription or top-up ledger. Amounts are integer hundredths of [currency]; dates are calendar days.
 * A [Kind.Subscription] always has a [startDate], a [Kind.TopUp] at least one entry in [topUps], newest first. The
 * hub's `note` is never read: it is free text the user wrote for the desktop app.
 */
data class Subscription(
    val id: String,
    val provider: String,
    val kind: Kind,
    val binding: SubscriptionBinding,
    val planName: String?,
    val amountMinor: Long,
    val currency: DisplayCurrency,
    val interval: Interval,
    val intervalCount: Int,
    val startDate: LocalDate?,
    val topUps: List<TopUp>,
    val autoRenew: Boolean,
    val nextRenewalOverride: LocalDate?,
    val endDate: LocalDate?,
) {
    val isTopUp: Boolean get() = kind == Kind.TopUp

    enum class Kind { Subscription, TopUp }

    enum class Interval { Month, Year }
}

/** Which account a record belongs to; every part is identity-bearing and only ever compared, never shown. */
data class SubscriptionBinding(val profileName: Identity?, val accountKey: Identity?, val accountEmail: Identity?)

/** One payment into a top-up ledger. */
data class TopUp(val date: LocalDate, val amountMinor: Long)
