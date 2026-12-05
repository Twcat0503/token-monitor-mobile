package tokenmonitor.mobile.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.format.Compact
import tokenmonitor.mobile.core.format.DisplayCurrency
import tokenmonitor.mobile.data.BackgroundRefresh
import tokenmonitor.mobile.ui.theme.FieldShape
import tokenmonitor.mobile.ui.theme.Station

@Composable
internal fun DisconnectDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = FieldShape,
        title = { Text(stringResource(R.string.settings_disconnect_title)) },
        text = { Text(stringResource(R.string.settings_disconnect_body)) },
        confirmButton = {
            TextButton(onClick = {
                onConfirm()
                onDismiss()
            }) { Text(stringResource(R.string.settings_disconnect)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
internal fun CurrencyDialog(current: DisplayCurrency, onSelect: (DisplayCurrency) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = FieldShape,
        title = { Text(stringResource(R.string.settings_currency)) },
        text = {
            LazyColumn(Modifier.selectableGroup()) {
                items(DisplayCurrency.entries.size) { index ->
                    val currency = DisplayCurrency.entries[index]
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = currency == current,
                                role = Role.RadioButton,
                                onClick = {
                                    onSelect(currency)
                                    onDismiss()
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(selected = currency == current, onClick = null)
                        Text(currency.name, style = Station.figures.inline, modifier = Modifier.weight(1f))
                        Text(
                            currency.symbol.trim(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/** The background refresh interval, as a single-choice list like the currency dialog. */
@Composable
internal fun IntervalDialog(current: Int, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = FieldShape,
        title = { Text(stringResource(R.string.settings_interval)) },
        text = {
            Column(Modifier.selectableGroup()) {
                BackgroundRefresh.INTERVALS.forEach { minutes ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = minutes == current,
                                role = Role.RadioButton,
                                onClick = {
                                    onSelect(minutes)
                                    onDismiss()
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(selected = minutes == current, onClick = null)
                        Text(intervalText(minutes), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
internal fun intervalText(minutes: Int): String = stringResource(
    when (minutes) {
        BackgroundRefresh.INTERVALS[0] -> R.string.settings_interval_15
        BackgroundRefresh.INTERVALS[1] -> R.string.settings_interval_30
        else -> R.string.settings_interval_60
    },
)

@Composable
internal fun RateDialog(
    currency: DisplayCurrency,
    override: Double?,
    onSave: (Double?) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(override?.let(Compact::decimal).orEmpty()) }
    val parsed = text.trim().replace(',', '.').toDoubleOrNull()
    val valid = text.isBlank() || (parsed != null && parsed.isFinite() && parsed > 0)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = FieldShape,
        title = { Text(stringResource(R.string.settings_rate)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(stringResource(R.string.settings_rate_custom)) },
                prefix = { Text("1 USD = ") },
                suffix = { Text(currency.name) },
                singleLine = true,
                isError = !valid,
                shape = FieldShape,
                textStyle = Station.figures.inline,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                supportingText = {
                    Text(
                        if (valid) {
                            stringResource(R.string.settings_rate_hint, Compact.decimal(currency.builtInRate))
                        } else {
                            stringResource(R.string.settings_rate_invalid)
                        },
                    )
                },
                modifier = Modifier.padding(top = 4.dp),
            )
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                onSave(if (text.isBlank()) null else parsed)
                onDismiss()
            }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
