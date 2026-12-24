package tokenmonitor.mobile.ui.settings

import tokenmonitor.mobile.core.format.DisplayCurrency
import tokenmonitor.mobile.core.format.TokenUnits
import tokenmonitor.mobile.core.names.ModelNames
import tokenmonitor.mobile.core.prefs.AccountNote
import tokenmonitor.mobile.data.BackgroundRefresh
import tokenmonitor.mobile.data.ThemeMode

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
    val onTheme: (ThemeMode) -> Unit,
    val onWallpaperColors: (Boolean) -> Unit,
    val onLanguage: (AppLanguage) -> Unit,
    val onUnits: (TokenUnits) -> Unit,
    val onShowUsed: (Boolean) -> Unit,
    val onModelNames: (ModelNames) -> Unit,
    val onReset: () -> Unit,
    val onOverviewLayout: () -> Unit,
    val onDiagnostics: () -> Unit,
)
