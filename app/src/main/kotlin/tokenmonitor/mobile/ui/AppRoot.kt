package tokenmonitor.mobile.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tokenmonitor.mobile.R
import tokenmonitor.mobile.ui.common.EmptyState
import tokenmonitor.mobile.ui.common.Hairline
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.StationTopBar
import tokenmonitor.mobile.ui.common.connectionMessage
import tokenmonitor.mobile.ui.common.rememberMinuteClock
import tokenmonitor.mobile.ui.devices.DevicesScreen
import tokenmonitor.mobile.ui.limits.LimitsScreen
import tokenmonitor.mobile.ui.overview.OverviewScreen
import tokenmonitor.mobile.ui.settings.AccountsScreen
import tokenmonitor.mobile.ui.settings.AppLanguage
import tokenmonitor.mobile.ui.settings.OverviewLayoutScreen
import tokenmonitor.mobile.ui.settings.SettingsActions
import tokenmonitor.mobile.ui.settings.SettingsScreen
import tokenmonitor.mobile.ui.setup.SetupActions
import tokenmonitor.mobile.ui.setup.SetupScreen
import tokenmonitor.mobile.ui.theme.FieldShape
import tokenmonitor.mobile.ui.theme.Station

/** [parent] is where system Back leads; the main screen has none (Back leaves the app or returns to Overview). */
private enum class Screen {
    Main,
    Settings,
    Setup,
    Accounts,
    OverviewLayout,
    ;

    val parent: Screen?
        get() = when (this) {
            Main -> null
            Settings -> Main
            Setup, Accounts, OverviewLayout -> Settings
        }
}

@Composable
fun AppRoot(viewModel: AppViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val setup by viewModel.setup.state.collectAsStateWithLifecycle()
    val tabRequest by viewModel.tabRequest.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf(Screen.Main) }
    var tab by rememberSaveable { mutableStateOf(Tab.Overview) }

    LifecycleStartEffect(viewModel) {
        viewModel.startPolling()
        onStopOrDispose { viewModel.stopPolling() }
    }
    LaunchedEffect(tabRequest) {
        tabRequest?.let {
            screen = Screen.Main
            tab = it
            viewModel.tabRequestShown()
        }
    }
    LaunchedEffect(setup.saved) {
        if (setup.saved) {
            viewModel.setup.finish()
            screen = Screen.Main
            tab = Tab.Overview
        }
    }

    val source = state.source
    val forcedSetup = source == Source.Unset
    val parent = screen.parent
    BackHandler(enabled = !forcedSetup && parent != null) { parent?.let { screen = it } }
    BackHandler(enabled = !forcedSetup && screen == Screen.Main && tab != Tab.Overview) { tab = Tab.Overview }

    when {
        source == Source.Loading -> Box(
            Modifier
                .fillMaxSize()
                .background(Station.colors.shell),
        )

        forcedSetup || screen == Screen.Setup -> SetupRoute(viewModel, setup, editing = !forcedSetup) {
            screen = Screen.Settings
        }

        screen == Screen.Accounts -> AccountsRoute(viewModel, state) { screen = Screen.Settings }

        screen == Screen.OverviewLayout -> OverviewLayoutRoute(viewModel, state) { screen = Screen.Settings }

        screen == Screen.Settings -> SettingsRoute(
            viewModel,
            state,
            onBack = { screen = Screen.Main },
            onAccounts = { screen = Screen.Accounts },
            onOverviewLayout = { screen = Screen.OverviewLayout },
        ) {
            viewModel.setup.start()
            screen = Screen.Setup
        }

        else -> MainRoute(viewModel, state, tab, onTab = { tab = it }) { screen = Screen.Settings }
    }
}

@Composable
private fun SetupRoute(viewModel: AppViewModel, setup: SetupState, editing: Boolean, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            StationTopBar(
                title = stringResource(if (editing) R.string.settings_hub else R.string.app_name),
                onBack = onBack.takeIf { editing },
            )
        },
    ) { padding ->
        SetupScreen(
            state = setup,
            actions = SetupActions(
                onAddress = viewModel.setup::onAddressChange,
                onSecret = viewModel.setup::onSecretChange,
                validate = viewModel.setup::validateAddress,
                test = viewModel.setup::testAndSave,
                onTrySample = if (editing) null else ({ viewModel.prefs.update { setSampleMode(true) } }),
            ),
            contentPadding = padding,
        )
    }
}

@Composable
private fun SettingsRoute(
    viewModel: AppViewModel,
    state: UiState,
    onBack: () -> Unit,
    onAccounts: () -> Unit,
    onOverviewLayout: () -> Unit,
    onChangeHub: () -> Unit,
) {
    val context = LocalContext.current
    Scaffold(topBar = { StationTopBar(stringResource(R.string.action_settings), onBack = onBack) }) { padding ->
        SettingsScreen(
            source = state.source,
            hubAddress = state.hubAddress,
            display = state.display,
            background = state.background,
            actions = SettingsActions(
                onChangeHub = onChangeHub,
                onDisconnect = viewModel::disconnect,
                onSampleMode = { enabled -> viewModel.prefs.update { setSampleMode(enabled) } },
                onCurrency = { currency -> viewModel.prefs.update { setCurrency(currency) } },
                onRate = { rate -> viewModel.prefs.update { setRateOverride(rate) } },
                onBackground = { viewModel.setBackground(it) },
                onAccounts = onAccounts,
                onAccountNote = { note -> viewModel.prefs.update { setAccountNote(note) } },
                onCriticalPercent = { percent -> viewModel.prefs.update { setCriticalPercent(percent) } },
                onTheme = { theme -> viewModel.prefs.update { setLook(theme = theme) } },
                onLanguage = {
                    AppLanguage.apply(context, it)
                    viewModel.prefs.languageChanged()
                },
                onUnits = { units -> viewModel.prefs.update { setLook(units = units) } },
                onShowUsed = { used -> viewModel.prefs.update { setLook(showUsed = used) } },
                onReset = {
                    viewModel.prefs.update { resetCustomizations() }
                    AppLanguage.apply(context, AppLanguage.System)
                    viewModel.prefs.languageChanged()
                },
                onOverviewLayout = onOverviewLayout,
            ),
            contentPadding = padding,
        )
    }
}

@Composable
private fun AccountsRoute(viewModel: AppViewModel, state: UiState, onBack: () -> Unit) {
    Scaffold(topBar = { StationTopBar(stringResource(R.string.settings_accounts), onBack = onBack) }) { padding ->
        AccountsScreen(
            snapshot = state.snapshot,
            prefs = state.display.view,
            onChoice = { ref, choice -> viewModel.prefs.update { setAccountChoice(ref, choice) } },
            contentPadding = padding,
        )
    }
}

@Composable
private fun OverviewLayoutRoute(viewModel: AppViewModel, state: UiState, onBack: () -> Unit) {
    val now = rememberMinuteClock()
    Scaffold(
        topBar = { StationTopBar(stringResource(R.string.settings_overview_layout), onBack = onBack) },
    ) { padding ->
        OverviewLayoutScreen(
            snapshot = state.snapshot,
            now = now,
            display = state.display,
            onChange = { layout -> viewModel.prefs.update { setOverview(layout) } },
            contentPadding = padding,
        )
    }
}

@Composable
private fun MainRoute(viewModel: AppViewModel, state: UiState, tab: Tab, onTab: (Tab) -> Unit, onSettings: () -> Unit) {
    Scaffold(
        topBar = {
            StationTopBar(stringResource(tab.label)) {
                IconButton(onClick = onSettings) {
                    Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.action_settings))
                }
            }
        },
        bottomBar = { StationNavigationBar(tab, onTab) },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.padding(padding),
        ) {
            MainContent(state, tab, viewModel, onSettings, onTab)
        }
    }
}

/** Flat white bar under a hairline; the selected tab is marked by its filled icon and ink, not a tonal pill. */
@Composable
private fun StationNavigationBar(tab: Tab, onTab: (Tab) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column {
        Hairline()
        NavigationBar(containerColor = scheme.background, tonalElevation = 0.dp) {
            Tab.entries.forEach { item ->
                NavigationBarItem(
                    selected = item == tab,
                    onClick = { onTab(item) },
                    icon = { Icon(painterResource(if (item == tab) item.selectedIcon else item.icon), null) },
                    label = { Text(stringResource(item.label)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = scheme.primary,
                        selectedTextColor = scheme.onSurface,
                        indicatorColor = Color.Transparent,
                        unselectedIconColor = scheme.onSurfaceVariant,
                        unselectedTextColor = scheme.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

@Composable
private fun MainContent(
    state: UiState,
    tab: Tab,
    viewModel: AppViewModel,
    onSettings: () -> Unit,
    onTab: (Tab) -> Unit,
) {
    val now = rememberMinuteClock()
    val snapshot = state.snapshot
    val noPadding = PaddingValues(0.dp)
    when {
        snapshot == null && state.failure != null -> FirstLoadFailed(state, viewModel::refresh, onSettings)

        snapshot == null -> LoadingState()

        else -> {
            val status = @Composable { StatusLine(state, now) }
            when (tab) {
                Tab.Overview -> OverviewScreen(
                    snapshot = snapshot,
                    now = now,
                    display = state.display,
                    status = status,
                    onOpenDevices = { onTab(Tab.Devices) },
                    contentPadding = noPadding,
                    onRankPeriod = { section, period ->
                        val layout = state.display.overview
                        viewModel.prefs.update {
                            setOverview(
                                layout.copy(periods = layout.periods + (section to period)),
                            )
                        }
                    },
                )

                Tab.Limits -> LimitsScreen(
                    snapshot = snapshot,
                    now = now,
                    display = state.display,
                    onShowNotConfigured = { show -> viewModel.prefs.update { setShowNotConfigured(show) } },
                    status = status,
                    contentPadding = noPadding,
                )

                Tab.Devices -> DevicesScreen(snapshot, now, status, noPadding, units = state.display.units)
            }
        }
    }
}

/** The board's navy band with a quiet line, so the first load keeps the shell instead of flashing a spinner. */
@Composable
private fun LoadingState() {
    Column(Modifier.fillMaxSize()) {
        Text(
            stringResource(R.string.status_loading),
            style = MaterialTheme.typography.bodyMedium,
            color = Station.colors.onShellMuted,
            modifier = Modifier
                .fillMaxWidth()
                .background(Station.colors.shell)
                .padding(start = PageMargin, end = PageMargin, top = 8.dp, bottom = 28.dp),
        )
    }
}

@Composable
private fun FirstLoadFailed(state: UiState, onRetry: () -> Unit, onSettings: () -> Unit) {
    val reason = state.failure ?: return
    EmptyState(
        title = stringResource(R.string.status_first_load_failed),
        body = connectionMessage(reason),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onRetry, shape = FieldShape) { Text(stringResource(R.string.action_retry)) }
            TextButton(onClick = onSettings) { Text(stringResource(R.string.action_settings)) }
        }
    }
}
