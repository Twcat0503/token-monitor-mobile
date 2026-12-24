package tokenmonitor.mobile.ui.limits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.summary.CurrencyRates
import tokenmonitor.mobile.core.summary.SubscriptionBoard
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.SubscriptionsState
import tokenmonitor.mobile.ui.common.Caption
import tokenmonitor.mobile.ui.common.CaptionLine
import tokenmonitor.mobile.ui.common.FigureCell
import tokenmonitor.mobile.ui.common.HeadingGap
import tokenmonitor.mobile.ui.common.QuietLine
import tokenmonitor.mobile.ui.common.SectionGap
import tokenmonitor.mobile.ui.common.Segment
import tokenmonitor.mobile.ui.common.TextEdge
import tokenmonitor.mobile.ui.common.connectionMessage
import tokenmonitor.mobile.ui.common.moneyText
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.theme.Look
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/**
 * The end of Limits (docs/research/hub-api.md, "`/api/subscriptions`"): what the shown records cost a month, each
 * provider's total against its month of API use, the records that bind to no shown account, and what API use means.
 * Absent when the hub keeps no records or predates the list. Whether the figures are stale, or the first read is under
 * way or failed, is said under the heading, before any figure.
 */
internal fun LazyListScope.subscriptionsSection(
    board: SubscriptionBoard?,
    state: SubscriptionsState,
    display: DisplaySettings,
    today: LocalDate,
    rates: CurrencyRates,
) {
    val failure = state.failure
    val heading: LazyListScope.() -> Unit = {
        item(key = "subscriptions") { SectionTitle(stringResource(R.string.subscriptions_heading)) }
    }
    when {
        board != null && !board.isEmpty -> {
            heading()
            if (failure != null) {
                item(key = "subscriptions-stale") {
                    QuietLine(stringResource(R.string.subscriptions_stale), color = Look.tones.stale)
                }
            }
            val count = board.totals.size + 1
            item(key = "subscriptions-month") {
                Segment(0, count) {
                    FigureCell(moneyText(board.monthlyUsd, display), stringResource(R.string.subscriptions_per_month))
                }
            }
            board.totals.forEachIndexed { index, total ->
                item(key = "subscriptions-total-$index") {
                    Segment(index + 1, count) { ProviderTotalRow(total, display) }
                }
            }
            val unbound = board.unbound
            if (unbound.isNotEmpty()) {
                item(key = "subscriptions-unbound") { QuietLine(stringResource(R.string.subscriptions_unbound)) }
                unbound.forEachIndexed { index, record ->
                    item(key = "subscriptions-unbound-$index") {
                        Segment(index, unbound.size) {
                            SubscriptionRow(record, null, today, rates, showProvider = true)
                        }
                    }
                }
            }
            item(key = "subscriptions-note") { QuietLine(stringResource(R.string.subscriptions_note)) }
        }

        state.list == null && failure != null -> {
            heading()
            item(key = "subscriptions-failed") {
                val text = stringResource(R.string.subscriptions_failed, connectionMessage(failure))
                QuietLine(text, color = Look.tones.stale)
            }
        }

        state.list == null && state.loading -> {
            heading()
            item(key = "subscriptions-loading") { QuietLine(stringResource(R.string.subscriptions_loading)) }
        }

        else -> Unit
    }
}

/** A peer of the provider headings above it, so the closing block reads as one more of them. */
@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = TextEdge, end = TextEdge, top = SectionGap, bottom = HeadingGap)
            .semantics { heading() },
    )
}

/** A provider's records together: what they cost a month, and what its tools ran this month at API prices. */
@Composable
private fun ProviderTotalRow(total: SubscriptionBoard.ProviderTotal, display: DisplaySettings) {
    val name = providerName(total.provider)
    val monthly = moneyText(total.monthlyUsd, display)
    val usage = total.usageUsd?.let { stringResource(R.string.subscriptions_api_use, moneyText(it, display)) }
    val multiple = total.multiple?.let { multipleText(it) }
    val parts = listOfNotNull(usage, multiple?.let { stringResource(R.string.subscriptions_multiple, it) })
    val description = listOfNotNull(
        name,
        stringResource(R.string.subscriptions_monthly_spoken, monthly),
        usage,
        multiple?.let { stringResource(R.string.subscriptions_multiple_spoken, it) },
    ).joinToString(". ")
    Row(
        Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            Modifier
                .weight(1f)
                .alignByBaseline(),
        ) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            if (parts.isNotEmpty()) CaptionLine(parts, partMaxLines = Caption.MONEY_LINES)
        }
        Text(
            monthly,
            style = Look.figures.inline,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.alignByBaseline(),
        )
    }
}

/** One decimal, as upstream shows the value multiple: `4.2`, `0.5`. */
private fun multipleText(multiple: Double): String =
    BigDecimal.valueOf(multiple).setScale(1, RoundingMode.HALF_UP).toPlainString()
