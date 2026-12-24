package tokenmonitor.mobile.ui.limits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.prefs.ViewPrefs
import tokenmonitor.mobile.core.summary.AccountLabels
import tokenmonitor.mobile.core.summary.Balances
import tokenmonitor.mobile.core.summary.CurrencyRates
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.core.summary.QuotaSummary
import tokenmonitor.mobile.core.summary.SubscriptionBoard
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.SubscriptionsState
import tokenmonitor.mobile.ui.common.EmptyState
import tokenmonitor.mobile.ui.common.HeadingGap
import tokenmonitor.mobile.ui.common.QuietLine
import tokenmonitor.mobile.ui.common.QuotaItem
import tokenmonitor.mobile.ui.common.SectionGap
import tokenmonitor.mobile.ui.common.Segment
import tokenmonitor.mobile.ui.common.SheetMargin
import tokenmonitor.mobile.ui.common.SwitchRow
import tokenmonitor.mobile.ui.common.TextEdge
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.theme.Look
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Every window, grouped by provider account in the hub's order, with each account's recorded subscriptions under its
 * windows and the subscription totals at the end; providers not set up stay folded away.
 */
@Composable
fun LimitsScreen(
    snapshot: StatsSnapshot,
    now: Instant,
    display: DisplaySettings,
    subscriptions: SubscriptionsState,
    onShowNotConfigured: (Boolean) -> Unit,
    status: @Composable () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val rows = QuotaSummary.rows(snapshot, now, display.view)
    val hidden = QuotaSummary.hiddenCount(snapshot, display.view)
    val groups = snapshot.limits?.providers.orEmpty()
        .filterNot { it.isNotConfigured || display.view.isHidden(it) }
        .map { provider -> provider to rows.filter { it.provider === provider } }
    val notConfigured = snapshot.limits?.providers.orEmpty().filter { it.isNotConfigured }
    val today = now.atZone(ZoneId.systemDefault()).toLocalDate()
    val rates = CurrencyRates(display.currency, display.rateOverride)
    val board = subscriptions.list?.let {
        SubscriptionBoard.build(
            it.subscriptions,
            snapshot.limits?.providers.orEmpty(),
            display.view::isHidden,
            snapshot.periods.month,
            today,
            rates,
        )
    }
    val place = Place(now, today, rates, board)
    LazyColumn(modifier = modifier, contentPadding = contentPadding) {
        item(key = "status") { status() }
        if (groups.isEmpty() && hidden == 0) {
            item(key = "empty") {
                EmptyState(
                    stringResource(R.string.overview_no_limits_title),
                    stringResource(R.string.overview_no_limits_body),
                )
            }
        }
        groups.forEachIndexed { index, (provider, providerRows) ->
            group(
                index,
                provider,
                providerRows,
                place,
                display,
            )
        }
        subscriptionsSection(board, subscriptions, display, today, rates)
        val hiddenWindows = QuotaSummary.hiddenWindowCount(snapshot, display.view)
        if (hidden + hiddenWindows > 0) item(key = "hidden") { HiddenNote(hidden, hiddenWindows) }
        if (notConfigured.isNotEmpty()) {
            val shown = if (display.showNotConfigured) notConfigured else emptyList()
            val count = shown.size + 1
            item(key = "toggle") {
                val title = stringResource(R.string.limits_show_not_configured, notConfigured.size)
                Column(Modifier.padding(top = SheetMargin)) {
                    SwitchRow(title, null, display.showNotConfigured, onShowNotConfigured, 0, count)
                }
            }
            shown.forEachIndexed { index, provider ->
                item(key = "nc-$index") {
                    Segment(index + 1, count, Modifier.animateItem()) { NotConfiguredRow(provider) }
                }
            }
        }
        item(key = "end") { Spacer(Modifier.height(16.dp)) }
    }
}

/** When Limits is read and the subscription board laid out for it, shared by every provider block. */
private class Place(val now: Instant, val today: LocalDate, val rates: CurrencyRates, val board: SubscriptionBoard?)

/** A provider account's block: its windows, a balance's grants and spend under its row, then its records. */
private fun LazyListScope.group(
    index: Int,
    provider: ProviderLimit,
    rows: List<QuotaRow>,
    place: Place,
    display: DisplaySettings,
) {
    item(key = "provider-$index") { ProviderHeader(provider, display.view) }
    val balanceRow = rows.firstOrNull { Balances.isCredits(it.window) }
    val records = place.board?.under(provider).orEmpty()
    val count = rows.size + records.size
    rows.forEachIndexed { rowIndex, row ->
        item(key = "provider-$index-$rowIndex") {
            val captions = if (row === balanceRow) balanceCaptions(row, place.now) else emptyList()
            Segment(rowIndex, count) {
                QuotaItem(row, place.now, display, showProvider = false, captions = captions)
            }
        }
    }
    records.forEachIndexed { recordIndex, record ->
        item(key = "provider-$index-record-$recordIndex") {
            Segment(rows.size + recordIndex, count) {
                SubscriptionRow(record, provider, place.today, place.rates, showProvider = false)
            }
        }
    }
}

@Composable
private fun ProviderHeader(provider: ProviderLimit, prefs: ViewPrefs) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = TextEdge, end = TextEdge, top = SectionGap, bottom = HeadingGap),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                providerName(provider.provider),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .alignByBaseline()
                    .semantics { heading() },
            )
            AccountLabels.full(provider, prefs)?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .alignByBaseline(),
                )
            }
        }
        if (provider.stale == true) {
            Text(
                stringResource(R.string.limits_provider_stale),
                style = MaterialTheme.typography.bodySmall,
                color = Look.tones.stale,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** What is hidden in Settings leaves every list; this line says so, so a missing row is not a surprise. */
@Composable
private fun HiddenNote(accounts: Int, windows: Int) {
    val lines = listOfNotNull(
        accounts.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.limits_hidden_accounts, it, it) },
        windows.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.limits_hidden_windows, it, it) },
    )
    QuietLine(lines.joinToString("\n"), Modifier.padding(top = SheetMargin))
}

@Composable
private fun NotConfiguredRow(provider: ProviderLimit) {
    Column(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
    ) {
        Text(providerName(provider.provider), style = MaterialTheme.typography.bodyLarge)
        Text(
            stringResource(R.string.limits_not_configured),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
