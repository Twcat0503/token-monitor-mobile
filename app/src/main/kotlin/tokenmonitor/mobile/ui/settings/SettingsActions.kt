package tokenmonitor.mobile.ui.settings

import tokenmonitor.mobile.core.format.DisplayCurrency
import tokenmonitor.mobile.core.prefs.AccountNote
import tokenmonitor.mobile.data.BackgroundRefresh

class SettingsActions(
    val onChangeHub: () -> Unit,
    val onDisconnect: () -> Unit,
    val onSampleMode: (Boolean) -> Unit,
    val onCurrency: (DisplayCurrency) -> Unit,
    val onRate: (Double?) -> Unit,
    val onBackground: (BackgroundRefresh) -> Unit,
    val onAccounts: () -> Unit,
    val onAccountNote: (AccountNote) -> Unit,
    val onCriticalPercent: (Int) -> Unit,
)
