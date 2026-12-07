package tokenmonitor.mobile.ui.limits

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.CreditGrant
import tokenmonitor.mobile.core.summary.Balances
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.ui.common.amountText
import java.time.Instant
import java.time.ZoneId

/**
 * The lines under a balance's name on Limits (docs/research/hub-api.md, "Credits, balances and spend"): its prepaid
 * grants with their expiry, soonest first, then what was spent in each period the hub knows. Empty for any other row.
 */
@Composable
internal fun balanceCaptions(row: QuotaRow, now: Instant): List<List<String>> {
    val balance = row.provider.balance
    if (!Balances.isCredits(row.window) || balance == null) return emptyList()
    val currency = Balances.currency(row.provider, row.window)
    val grants = balance.grants.orEmpty().mapNotNull { grantText(it, currency, now) }
    val spends = Balances.spends(balance).mapIndexed { index, (period, amount) ->
        stringResource(
            if (index == 0) R.string.balance_spend_first else R.string.balance_spend_more,
            amountText(amount, currency),
            stringResource(periodWord(period)),
        )
    }
    return listOf(grants, spends).filter { it.isNotEmpty() }
}

@Composable
private fun grantText(grant: CreditGrant, currency: String, now: Instant): String? {
    val amount = grant.amount ?: return null
    val money = amountText(amount, grant.currency ?: currency)
    val expires = grant.expiresAt
    val zone = ZoneId.systemDefault()
    return when {
        expires == null -> stringResource(R.string.balance_grant_no_expiry, money)

        !expires.isAfter(now) -> stringResource(R.string.balance_grant_expired, money)

        else -> stringResource(
            R.string.balance_grant_until,
            money,
            calendarDayText(expires.atZone(zone).toLocalDate(), now.atZone(zone).toLocalDate()),
        )
    }
}

private fun periodWord(period: Balances.SpendPeriod): Int = when (period) {
    Balances.SpendPeriod.Today -> R.string.spend_period_today
    Balances.SpendPeriod.Week -> R.string.spend_period_week
    Balances.SpendPeriod.Month -> R.string.spend_period_month
    Balances.SpendPeriod.AllTime -> R.string.spend_period_all_time
}
