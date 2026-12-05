package tokenmonitor.mobile.ui.settings

import tokenmonitor.mobile.core.format.DisplayCurrency

class SettingsActions(
    val onChangeHub: () -> Unit,
    val onDisconnect: () -> Unit,
    val onSampleMode: (Boolean) -> Unit,
    val onCurrency: (DisplayCurrency) -> Unit,
    val onRate: (Double?) -> Unit,
)
