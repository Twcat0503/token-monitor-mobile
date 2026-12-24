package tokenmonitor.mobile.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.BuildConfig
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.format.DisplayCurrency
import tokenmonitor.mobile.core.names.SharedModelNames
import tokenmonitor.mobile.data.BackgroundRefresh
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.Source
import tokenmonitor.mobile.ui.common.GroupRow
import tokenmonitor.mobile.ui.common.QuietLine
import tokenmonitor.mobile.ui.common.RowGroup
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.Segment
import tokenmonitor.mobile.ui.common.SwitchRow
import tokenmonitor.mobile.ui.common.TextEdge
import tokenmonitor.mobile.ui.common.ValueRow
import tokenmonitor.mobile.ui.common.rateText
import tokenmonitor.mobile.update.Updater

private enum class Dialog { None, Disconnect, Currency, Rate, Interval, Note, Critical, Display, Reset }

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
        item(key = "hub") {
            Column { HubSection(source, hubAddress, actions.onChangeHub) { dialog = Dialog.Disconnect } }
        }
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
            DisplaySection(display, actions.onWallpaperColors, actions.onOverviewLayout) {
                displayChoice = it
                dialog = Dialog.Display
            }
        }
        item(key = "widgets") { WidgetsSection(background, actions.onBackground) { dialog = Dialog.Interval } }
        item(key = "currency") { CurrencySection(display, { dialog = Dialog.Currency }, { dialog = Dialog.Rate }) }
        item(key = "reset") { ResetSection { dialog = Dialog.Reset } }
        item(key = "about") { AboutSection(actions.onDiagnostics) }
        if (updater != null) item(key = "updates") { UpdateSection(updater) }
        item(key = "licenses") { LicensesSection() }
    }
    when (dialog) {
        Dialog.None -> Unit

        Dialog.Disconnect -> DisconnectDialog(onConfirm = actions.onDisconnect, onDismiss = { dialog = Dialog.None })

        Dialog.Currency -> CurrencySheet(display.currency, actions.onCurrency) { dialog = Dialog.None }

        Dialog.Rate -> RateSheet(display.currency, display.rateOverride, actions.onRate) { dialog = Dialog.None }

        Dialog.Display -> DisplaySheet(displayChoice, display, sharedNames, actions) { dialog = Dialog.None }

        Dialog.Reset -> ResetDialog(onConfirm = actions.onReset, onDismiss = { dialog = Dialog.None })

        Dialog.Note -> NoteSheet(display.view.note, actions.onAccountNote) { dialog = Dialog.None }

        Dialog.Critical -> CriticalSheet(display.view.criticalPercent, actions.onCriticalPercent) {
            dialog = Dialog.None
        }

        Dialog.Interval -> IntervalSheet(
            background.intervalMinutes,
            onSelect = { actions.onBackground(background.copy(intervalMinutes = it)) },
            onDismiss = { dialog = Dialog.None },
        )
    }
}

@Composable
private fun HubSection(source: Source, hubAddress: String?, onChangeHub: () -> Unit, onDisconnect: () -> Unit) {
    SectionHeading(stringResource(R.string.settings_hub), first = true)
    RowGroup(
        listOfNotNull<GroupRow>(
            { index, count ->
                val change = if (hubAddress != null) R.string.settings_change_hub else R.string.settings_connect_hub
                ValueRow(
                    hubAddress ?: stringResource(R.string.settings_hub_none),
                    stringResource(change),
                    index,
                    count,
                    onChangeHub,
                )
            },
            hubAddress?.let {
                { index, count ->
                    ValueRow(stringResource(R.string.settings_disconnect), null, index, count, onDisconnect)
                }
            },
        ),
    )
    if (source == Source.Sample) QuietLine(stringResource(R.string.settings_hub_sample))
}

@Composable
private fun CurrencySection(display: DisplaySettings, onCurrency: () -> Unit, onRate: () -> Unit) {
    val currency = display.currency
    val count = if (currency == DisplayCurrency.USD) 1 else 2
    SectionHeading(stringResource(R.string.settings_currency))
    ValueRow(
        "${currency.name}  ${currency.symbol.trim()}",
        stringResource(R.string.settings_currency_body),
        0,
        count,
        onCurrency,
    )
    if (currency != DisplayCurrency.USD) {
        val source = if (display.rateOverride != null) R.string.settings_rate_custom else R.string.settings_rate_builtin
        val rate = rateText(currency, currency.rate(display.rateOverride))
        ValueRow(rate, stringResource(source), 1, count, onRate)
    }
}

@Composable
private fun AboutSection(onDiagnostics: () -> Unit) {
    SectionHeading(stringResource(R.string.settings_about))
    Segment(0, 2) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
    ValueRow(
        stringResource(R.string.settings_diagnostics),
        stringResource(R.string.settings_diagnostics_body),
        1,
        2,
        onDiagnostics,
    )
}

@Composable
private fun LicensesSection() {
    SectionHeading(stringResource(R.string.settings_licenses))
    Column(
        Modifier.padding(start = TextEdge, end = TextEdge, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(
            R.string.license_geist,
            R.string.license_symbols,
            R.string.license_currency,
            R.string.license_libraries,
        ).forEach {
            Text(
                stringResource(it),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
    val count = if (background.enabled) 3 else 1
    SectionHeading(stringResource(R.string.settings_widgets))
    SwitchRow(
        stringResource(R.string.settings_background),
        stringResource(R.string.settings_background_body),
        background.enabled,
        { onChange(background.copy(enabled = it)) },
        0,
        count,
    )
    AnimatedVisibility(background.enabled) {
        Column {
            val interval = intervalText(background.intervalMinutes)
            ValueRow(stringResource(R.string.settings_interval), interval, 1, count = 3, onInterval)
            SwitchRow(
                stringResource(R.string.settings_unmetered),
                stringResource(R.string.settings_unmetered_body),
                background.unmeteredOnly,
                { onChange(background.copy(unmeteredOnly = it)) },
                2,
                count = 3,
            )
        }
    }
}
