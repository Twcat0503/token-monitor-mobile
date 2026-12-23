package tokenmonitor.mobile.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.BuildConfig
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.format.DisplayCurrency
import tokenmonitor.mobile.core.names.SharedModelNames
import tokenmonitor.mobile.data.BackgroundRefresh
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.Source
import tokenmonitor.mobile.ui.common.Hairline
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.rateText
import tokenmonitor.mobile.ui.theme.Station
import tokenmonitor.mobile.update.Updater

private enum class Dialog { None, Disconnect, Currency, Rate, Interval, Note, Critical, Display, Reset }

/** A text button's own horizontal padding, pulled back so its label starts on the page margin. */
internal val TextButtonInset = 12.dp

@Composable
fun SettingsScreen(
    source: Source,
    hubAddress: String?,
    display: DisplaySettings,
    background: BackgroundRefresh,
    sharedNames: SharedModelNames?,
    updater: Updater?,
    actions: SettingsActions,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    var dialog by rememberSaveable { mutableStateOf(Dialog.None) }
    var displayChoice by rememberSaveable { mutableStateOf(DisplayChoice.Theme) }
    LazyColumn(modifier = modifier, contentPadding = contentPadding) {
        item(key = "hub") { HubSection(source, hubAddress, actions.onChangeHub) { dialog = Dialog.Disconnect } }
        item(key = "data") {
            SectionHeading(stringResource(R.string.settings_data))
            SwitchRow(
                title = stringResource(R.string.settings_sample),
                body = stringResource(R.string.settings_sample_body),
                checked = display.sampleMode,
                onChange = actions.onSampleMode,
            )
        }
        item(key = "accounts") {
            AccountsSection(
                display.view,
                onAccounts = actions.onAccounts,
                onNote = { dialog = Dialog.Note },
                onCritical = { dialog = Dialog.Critical },
            )
        }
        item(key = "display") {
            DisplaySection(display, actions.onOverviewLayout) {
                displayChoice = it
                dialog = Dialog.Display
            }
        }
        item(key = "widgets") { WidgetsSection(background, actions.onBackground) { dialog = Dialog.Interval } }
        item(key = "currency") { CurrencySection(display, { dialog = Dialog.Currency }, { dialog = Dialog.Rate }) }
        item(key = "reset") { ResetSection { dialog = Dialog.Reset } }
        item(key = "about") { AboutSection() }
        if (updater != null) item(key = "updates") { UpdateSection(updater) }
        item(key = "licenses") { LicensesSection() }
    }
    when (dialog) {
        Dialog.None -> Unit

        Dialog.Disconnect -> DisconnectDialog(onConfirm = actions.onDisconnect, onDismiss = { dialog = Dialog.None })

        Dialog.Currency -> CurrencyDialog(display.currency, actions.onCurrency) { dialog = Dialog.None }

        Dialog.Rate -> RateDialog(display.currency, display.rateOverride, actions.onRate) { dialog = Dialog.None }

        Dialog.Display -> DisplayDialog(displayChoice, display, sharedNames, actions) { dialog = Dialog.None }

        Dialog.Reset -> ResetDialog(onConfirm = actions.onReset, onDismiss = { dialog = Dialog.None })

        Dialog.Note -> NoteDialog(display.view.note, actions.onAccountNote) { dialog = Dialog.None }

        Dialog.Critical -> CriticalDialog(display.view.criticalPercent, actions.onCriticalPercent) {
            dialog = Dialog.None
        }

        Dialog.Interval -> IntervalDialog(
            background.intervalMinutes,
            onSelect = { actions.onBackground(background.copy(intervalMinutes = it)) },
            onDismiss = { dialog = Dialog.None },
        )
    }
}

@Composable
private fun HubSection(source: Source, hubAddress: String?, onChangeHub: () -> Unit, onDisconnect: () -> Unit) {
    Column {
        SectionHeading(stringResource(R.string.settings_hub))
        Text(
            hubAddress ?: stringResource(R.string.settings_hub_none),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(horizontal = PageMargin),
        )
        if (source == Source.Sample) {
            Text(
                stringResource(R.string.settings_hub_sample),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = PageMargin, vertical = 4.dp),
            )
        }
        Row(Modifier.padding(horizontal = PageMargin - TextButtonInset, vertical = 4.dp)) {
            TextButton(onClick = onChangeHub) {
                Text(
                    stringResource(
                        if (hubAddress != null) R.string.settings_change_hub else R.string.settings_connect_hub,
                    ),
                )
            }
            if (hubAddress != null) {
                TextButton(onClick = onDisconnect) {
                    Text(stringResource(R.string.settings_disconnect))
                }
            }
        }
        Hairline(Modifier.padding(horizontal = PageMargin))
    }
}

@Composable
private fun CurrencySection(display: DisplaySettings, onCurrency: () -> Unit, onRate: () -> Unit) {
    Column {
        SectionHeading(stringResource(R.string.settings_currency))
        ValueRow(
            title = "${display.currency.name}  ${display.currency.symbol.trim()}",
            body = stringResource(R.string.settings_currency_body),
            onClick = onCurrency,
        )
        if (display.currency != DisplayCurrency.USD) {
            Hairline(Modifier.padding(horizontal = PageMargin))
            ValueRow(
                title = rateText(display.currency, display.currency.rate(display.rateOverride)),
                body = stringResource(
                    if (display.rateOverride != null) R.string.settings_rate_custom else R.string.settings_rate_builtin,
                ),
                onClick = onRate,
            )
        }
        Hairline(Modifier.padding(horizontal = PageMargin))
    }
}

@Composable
private fun AboutSection() {
    Column {
        SectionHeading(stringResource(R.string.settings_about))
        Column(Modifier.padding(horizontal = PageMargin), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                stringResource(R.string.settings_unofficial),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LicensesSection() {
    Column(Modifier.padding(bottom = 24.dp)) {
        SectionHeading(stringResource(R.string.settings_licenses))
        Column(Modifier.padding(horizontal = PageMargin), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                R.string.license_geist,
                R.string.license_symbols,
                R.string.license_currency,
                R.string.license_libraries,
            )
                .forEach {
                    Text(
                        stringResource(it),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
        }
    }
}

/** Background refresh for widgets: off by default; its schedule and network rule show only while it is on. */
@Composable
private fun WidgetsSection(
    background: BackgroundRefresh,
    onChange: (BackgroundRefresh) -> Unit,
    onInterval: () -> Unit,
) {
    Column {
        SectionHeading(stringResource(R.string.settings_widgets))
        SwitchRow(
            title = stringResource(R.string.settings_background),
            body = stringResource(R.string.settings_background_body),
            checked = background.enabled,
            onChange = { onChange(background.copy(enabled = it)) },
        )
        if (background.enabled) {
            ValueRow(stringResource(R.string.settings_interval), intervalText(background.intervalMinutes), onInterval)
            SwitchRow(
                title = stringResource(R.string.settings_unmetered),
                body = stringResource(R.string.settings_unmetered_body),
                checked = background.unmeteredOnly,
                onChange = { onChange(background.copy(unmeteredOnly = it)) },
            )
        }
    }
}

@Composable
internal fun ValueRow(title: String, body: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = PageMargin, vertical = 12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun SwitchRow(title: String, body: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = PageMargin, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}
