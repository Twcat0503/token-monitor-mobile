package tokenmonitor.mobile.ui.limits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.prefs.ViewPrefs
import tokenmonitor.mobile.core.summary.AccountLabels
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.core.summary.QuotaSummary
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.common.DepartureRow
import tokenmonitor.mobile.ui.common.EmptyState
import tokenmonitor.mobile.ui.common.Hairline
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.theme.Station
import java.time.Instant

/** Every window, grouped by provider account in the hub's order; providers not set up stay folded away. */
@Composable
fun LimitsScreen(
    snapshot: StatsSnapshot,
    now: Instant,
    display: DisplaySettings,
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
        groups.forEachIndexed { index, (provider, providerRows) -> group(index, provider, providerRows, now, display) }
        if (hidden > 0) item(key = "hidden") { HiddenAccounts(hidden) }
        if (notConfigured.isNotEmpty()) {
            item(key = "toggle") {
                NotConfiguredToggle(notConfigured.size, display.showNotConfigured, onShowNotConfigured)
            }
            if (display.showNotConfigured) {
                notConfigured.forEachIndexed { index, provider ->
                    item(key = "nc-$index") { NotConfiguredRow(provider) }
                }
            }
        }
    }
}

private fun LazyListScope.group(
    index: Int,
    provider: ProviderLimit,
    rows: List<QuotaRow>,
    now: Instant,
    display: DisplaySettings,
) {
    item(key = "provider-$index") { ProviderHeader(provider, display.view) }
    rows.forEachIndexed { rowIndex, row ->
        item(key = "provider-$index-$rowIndex") {
            Hairline(Modifier.padding(horizontal = PageMargin))
            DepartureRow(row, now, display, showProvider = false)
        }
    }
    item(key = "provider-$index-end") { Hairline(Modifier.padding(horizontal = PageMargin)) }
}

@Composable
private fun ProviderHeader(provider: ProviderLimit, prefs: ViewPrefs) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = PageMargin, end = PageMargin, top = 28.dp, bottom = 10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                providerName(provider.provider),
                style = MaterialTheme.typography.headlineSmall,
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
                color = Station.colors.stale,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** Accounts hidden in Settings leave every list; this line says so, so a missing provider is not a surprise. */
@Composable
private fun HiddenAccounts(count: Int) {
    Text(
        pluralStringResource(R.plurals.limits_hidden_accounts, count, count),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = PageMargin, end = PageMargin, top = 20.dp),
    )
}

@Composable
private fun NotConfiguredToggle(count: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 20.dp)
            .heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = PageMargin),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(R.string.limits_show_not_configured, count),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun NotConfiguredRow(provider: ProviderLimit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = PageMargin, vertical = 12.dp)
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
