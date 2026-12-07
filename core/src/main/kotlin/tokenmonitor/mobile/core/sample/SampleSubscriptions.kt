package tokenmonitor.mobile.core.sample

import tokenmonitor.mobile.core.format.DisplayCurrency
import tokenmonitor.mobile.core.model.Identity
import tokenmonitor.mobile.core.model.Subscription
import tokenmonitor.mobile.core.model.SubscriptionBinding
import tokenmonitor.mobile.core.model.SubscriptionList
import tokenmonitor.mobile.core.model.TopUp
import java.time.LocalDate

/**
 * A synthetic shared subscription list for sample mode, bound to [SampleSnapshot]'s accounts with `user@example.com`
 * style addresses and dates relative to [create]'s today: a renewing plan, one that does not renew, one in another
 * currency, a top-up ledger beside a balance, and a yearly plan for a provider the hub does not report.
 */
@Suppress("MagicNumber")
object SampleSubscriptions {
    const val UPDATED_AT = "2026-12-01T09:00:00.000Z"

    fun create(today: LocalDate): SubscriptionList = SubscriptionList(
        updatedAt = UPDATED_AT,
        subscriptions = listOf(
            plan("sample-claude-max", "claude", "user@example.com", "Max", 10_000, DisplayCurrency.USD)
                .copy(startDate = today.plusDays(13).minusMonths(8)),
            plan("sample-claude-pro", "claude", "work@example.com", "Pro", 2_000, DisplayCurrency.USD).copy(
                startDate = today.plusDays(12).minusMonths(5),
                autoRenew = false,
                endDate = today.plusDays(12),
            ),
            plan("sample-codex-plus", "codex", "user@example.com", "Plus", 16_000, DisplayCurrency.HKD)
                .copy(startDate = today.plusDays(4).minusMonths(3)),
            plan("sample-deepseek", "deepseek", null, null, 0, DisplayCurrency.CNY).copy(
                kind = Subscription.Kind.TopUp,
                topUps = listOf(TopUp(today.minusDays(9), 5_000), TopUp(today.minusDays(61), 10_000)),
            ),
            plan("sample-cursor", "cursor", "user@example.com", "Pro", 19_200, DisplayCurrency.USD).copy(
                interval = Subscription.Interval.Year,
                startDate = today.plusDays(140).minusYears(1),
            ),
        ),
    )

    @Suppress("LongParameterList")
    private fun plan(
        id: String,
        provider: String,
        email: String?,
        planName: String?,
        amountMinor: Long,
        currency: DisplayCurrency,
    ) = Subscription(
        id = id,
        provider = provider,
        kind = Subscription.Kind.Subscription,
        binding = SubscriptionBinding(null, null, email?.let(::Identity)),
        planName = planName,
        amountMinor = amountMinor,
        currency = currency,
        interval = Subscription.Interval.Month,
        intervalCount = 1,
        startDate = null,
        topUps = emptyList(),
        autoRenew = true,
        nextRenewalOverride = null,
        endDate = null,
    )
}
