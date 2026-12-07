package tokenmonitor.mobile.ui.limits

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.format.Money
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.Subscription
import tokenmonitor.mobile.core.summary.Balances
import tokenmonitor.mobile.core.summary.CurrencyRates
import tokenmonitor.mobile.core.summary.Subscriptions
import tokenmonitor.mobile.core.summary.TopUps
import tokenmonitor.mobile.ui.common.Caption
import tokenmonitor.mobile.ui.common.CaptionLine
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.amountText
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.timeColumnWidth
import tokenmonitor.mobile.ui.theme.Station
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** Where a record's row stands: what it is about, its day on the board, its parts and its figure. */
private class RecordLine(
    val title: String,
    val day: LocalDate?,
    val dayNote: String?,
    val parts: List<String>,
    val figure: String,
    val spoken: List<String?>,
    val ended: Boolean,
)

/**
 * A recorded subscription or top-up ledger as a departure row (docs/research/hub-api.md, "`/api/subscriptions`"):
 * the next charge, the end of what was paid for, or a ledger's run-out day over the days left; what the record is with
 * its parts; and its price or this month's top-ups as the figure, in the record's own currency, a step below
 * a window's figure so a price never outweighs what is left. An ended plan is muted, never red. [account] is the
 * account the record binds to; [showProvider] names the provider for a record that binds to none.
 */
@Composable
internal fun SubscriptionRow(
    record: Subscription,
    account: ProviderLimit?,
    today: LocalDate,
    rates: CurrencyRates,
    showProvider: Boolean,
) {
    val line = if (record.isTopUp) {
        topUpLine(record, account, today, rates, showProvider)
    } else {
        planLine(record, today, showProvider)
    }
    val colors = MaterialTheme.colorScheme
    val ink = if (line.ended) colors.onSurfaceVariant else colors.onSurface
    val description = (listOf(line.title) + line.spoken + line.parts).filterNotNull().joinToString(". ")
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = PageMargin, vertical = 14.dp)
            .clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.width(timeColumnWidth())) {
            line.day?.let {
                Text(
                    calendarDayText(it, today, short = true),
                    style = Station.figures.inline.copy(fontWeight = FontWeight.Medium),
                    color = ink,
                )
            }
            line.dayNote?.let { Text(it, style = Station.figures.inline, color = colors.onSurfaceVariant) }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(line.title, style = MaterialTheme.typography.bodyLarge, color = ink)
            if (line.parts.isNotEmpty()) CaptionLine(line.parts, partMaxLines = Caption.MONEY_LINES)
        }
        Text(
            line.figure,
            style = Station.figures.inline,
            color = ink,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 56.dp),
        )
    }
}

/** Where a plan stands today, which decides its day on the board and how that day is read. */
private enum class PlanState { Renewing, NotStarted, Ending, Ended }

private fun planState(record: Subscription, today: LocalDate): PlanState = when {
    !Subscriptions.isActive(record, today) -> PlanState.Ended
    Subscriptions.elapsed(record, today) == Subscriptions.Elapsed.NotStarted -> PlanState.NotStarted
    record.autoRenew && Subscriptions.coverageStop(record) == null -> PlanState.Renewing
    else -> PlanState.Ending
}

@Composable
private fun planLine(record: Subscription, today: LocalDate, showProvider: Boolean): RecordLine {
    val state = planState(record, today)
    val day = when (state) {
        PlanState.Ended -> Subscriptions.coverageStop(record)
        PlanState.Renewing, PlanState.NotStarted -> Subscriptions.scheduledRenewal(record, today)
        PlanState.Ending -> Subscriptions.coverageEnd(record, today)
    }
    val price = Money.formatMinor(record.amountMinor, record.currency)
    val paid = Subscriptions.paidMinor(record, today)
    val status = when (state) {
        PlanState.Ended -> null
        PlanState.NotStarted -> stringResource(R.string.subscription_not_started)
        PlanState.Renewing -> stringResource(R.string.subscription_renews, cadenceText(record))
        PlanState.Ending -> stringResource(R.string.subscription_no_renew)
    }
    return RecordLine(
        title = recordTitle(record, showProvider, stringResource(R.string.subscription_title)),
        day = day,
        dayNote = when (state) {
            PlanState.Ended -> stringResource(R.string.subscription_ended)
            else -> day?.let { daysLeftText(today, it) }
        },
        parts = listOfNotNull(
            record.planName?.takeUnless { showProvider },
            status,
            elapsedText(Subscriptions.elapsed(record, today)),
            stringResource(R.string.subscription_paid, Money.formatMinor(paid, record.currency)).takeIf { paid > 0 },
        ),
        figure = price,
        spoken = listOf(stringResource(R.string.subscription_price_spoken, price), planDaySpoken(state, day, today)),
        ended = state == PlanState.Ended,
    )
}

/** The plan's day as TalkBack reads it: the next charge, the last day paid for, or when it ended. */
@Composable
private fun planDaySpoken(state: PlanState, day: LocalDate?, today: LocalDate): String? {
    val text = day?.let { calendarDayText(it, today) } ?: return null
    val format = when (state) {
        PlanState.Ended -> R.string.subscription_ended_spoken
        PlanState.Renewing, PlanState.NotStarted -> R.string.subscription_next_charge_spoken
        PlanState.Ending -> R.string.subscription_paid_until_spoken
    }
    return stringResource(format, text)
}

/**
 * A ledger's run-out day needs the account's live balance in a currency the display table knows; points or an unknown
 * code leave the burn and the run-out day out.
 */
@Composable
private fun topUpLine(
    record: Subscription,
    account: ProviderLimit?,
    today: LocalDate,
    rates: CurrencyRates,
    showProvider: Boolean,
): RecordLine {
    val credits = account?.windows?.firstOrNull(Balances::isCredits)
    val left = credits?.let { Balances.creditsAmount(account, it) } ?: account?.balance?.amount
    val currency = Money.known(credits?.let { Balances.currency(account, it) } ?: account?.balance?.currency)
    val projection = currency?.let { TopUps.projection(record, left, it, today, rates) }
    val runsOut = projection?.runsOut
    val month = Money.formatMinor(TopUps.monthMinor(record, today), record.currency)
    val last = TopUps.last(record)
    val runsOutText = runsOut?.let { calendarDayText(it, today) }
    return RecordLine(
        title = recordTitle(record, showProvider, stringResource(R.string.subscription_topups_title)),
        day = runsOut,
        dayNote = runsOut?.let { daysLeftText(today, it) },
        parts = listOfNotNull(
            last?.let {
                stringResource(
                    R.string.topup_last,
                    Money.formatMinor(it.amountMinor, record.currency),
                    calendarDayText(it.date, today),
                )
            },
            stringResource(R.string.topup_total, Money.formatMinor(TopUps.totalMinor(record), record.currency)),
            projection?.dailyBurn?.takeIf { it > 0 && currency != null }
                ?.let {
                    stringResource(
                        if (runsOut != null) R.string.topup_burn_until else R.string.topup_burn,
                        amountText(it, currency?.name),
                    )
                },
        ),
        figure = month,
        spoken = listOf(
            stringResource(R.string.topup_month_spoken, month),
            runsOutText?.let { stringResource(R.string.topup_runs_out, it) },
        ),
        ended = false,
    )
}

@Composable
private fun recordTitle(record: Subscription, showProvider: Boolean, kind: String): String = if (showProvider) {
    stringResource(R.string.provider_window, providerName(record.provider), record.planName ?: kind)
} else {
    kind
}

@Composable
private fun cadenceText(record: Subscription): String {
    val count = record.intervalCount
    return when (record.interval) {
        Subscription.Interval.Month if count == 1 -> stringResource(R.string.subscription_cadence_month)
        Subscription.Interval.Month -> stringResource(R.string.subscription_cadence_months, count)
        Subscription.Interval.Year if count == 1 -> stringResource(R.string.subscription_cadence_year)
        Subscription.Interval.Year -> stringResource(R.string.subscription_cadence_years, count)
    }
}

@Composable
private fun elapsedText(elapsed: Subscriptions.Elapsed?): String? = when (elapsed) {
    is Subscriptions.Elapsed.Months -> pluralStringResource(
        R.plurals.subscription_for_months,
        elapsed.count,
        elapsed.count,
    )

    is Subscriptions.Elapsed.Days -> elapsed.count.toInt().let {
        pluralStringResource(R.plurals.subscription_for_days, it, it)
    }

    Subscriptions.Elapsed.NotStarted, null -> null
}

@Composable
private fun daysLeftText(today: LocalDate, day: LocalDate): String {
    val days = ChronoUnit.DAYS.between(today, day).coerceAtLeast(0)
    return if (days == 0L) {
        stringResource(R.string.subscription_today)
    } else {
        stringResource(R.string.duration_days, days.toInt())
    }
}

/**
 * A calendar day such as a renewal date, with its year only when that is not [today]'s. [short] leaves the year out
 * for the departure column, where the days left beneath it already say how far away it is.
 */
@Composable
internal fun calendarDayText(date: LocalDate, today: LocalDate, short: Boolean = false): String {
    val locale = LocalConfiguration.current.locales[0]
    val skeleton = if (short || date.year == today.year) "MMMd" else "yMMMd"
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale).format(date)
}
