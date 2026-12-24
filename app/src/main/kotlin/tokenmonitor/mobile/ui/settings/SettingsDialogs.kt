package tokenmonitor.mobile.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.format.Compact
import tokenmonitor.mobile.core.format.DisplayCurrency
import tokenmonitor.mobile.data.BackgroundRefresh
import tokenmonitor.mobile.ui.common.ChoiceSheet
import tokenmonitor.mobile.ui.common.ConfirmDialog
import tokenmonitor.mobile.ui.common.FormSheet
import tokenmonitor.mobile.ui.theme.Look

@Composable
internal fun DisconnectDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.settings_disconnect_title),
        text = stringResource(R.string.settings_disconnect_body),
        confirm = stringResource(R.string.settings_disconnect),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
internal fun CurrencySheet(current: DisplayCurrency, onSelect: (DisplayCurrency) -> Unit, onDismiss: () -> Unit) {
    ChoiceSheet(
        title = stringResource(R.string.settings_currency),
        options = DisplayCurrency.entries,
        current = current,
        label = { it.name },
        onSelect = onSelect,
        onDismiss = onDismiss,
        header = stringResource(R.string.settings_currency_body),
        trailing = { it.symbol.trim() },
    )
}

@Composable
internal fun IntervalSheet(current: Int, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    ChoiceSheet(
        title = stringResource(R.string.settings_interval),
        options = BackgroundRefresh.INTERVALS,
        current = current,
        label = { intervalText(it) },
        onSelect = onSelect,
        onDismiss = onDismiss,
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
internal fun RateSheet(
    currency: DisplayCurrency,
    override: Double?,
    onSave: (Double?) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(override?.let(Compact::decimal).orEmpty()) }
    val parsed = text.trim().replace(',', '.').toDoubleOrNull()
    val valid = text.isBlank() || (parsed != null && parsed.isFinite() && parsed > 0)
    FormSheet(
        title = stringResource(R.string.settings_rate),
        confirm = stringResource(R.string.action_save),
        onConfirm = { onSave(if (text.isBlank()) null else parsed) },
        onDismiss = onDismiss,
        enabled = valid,
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(stringResource(R.string.settings_rate_custom)) },
            prefix = { Text("1 USD = ") },
            suffix = { Text(currency.name) },
            singleLine = true,
            isError = !valid,
            shape = MaterialTheme.shapes.large,
            textStyle = Look.figures.inline,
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
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
