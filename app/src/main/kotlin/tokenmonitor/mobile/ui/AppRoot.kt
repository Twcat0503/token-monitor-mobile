package tokenmonitor.mobile.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.prefs.RankPeriod
import tokenmonitor.mobile.data.UsageView
import tokenmonitor.mobile.live.LiveMode
import tokenmonitor.mobile.ui.common.EmptyState
import tokenmonitor.mobile.ui.common.PageColumn
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.StationTopBar
import tokenmonitor.mobile.ui.common.connectionMessage
import tokenmonitor.mobile.ui.common.isWideWindow
import tokenmonitor.mobile.ui.common.rememberMinuteClock
import tokenmonitor.mobile.ui.devices.DevicesScreen
import tokenmonitor.mobile.ui.limits.LimitsScreen
import tokenmonitor.mobile.ui.live.LiveScreen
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
import tokenmonitor.mobile.ui.usage.DetailPage
import tokenmonitor.mobile.ui.usage.UsageActions
import tokenmonitor.mobile.ui.usage.UsageDetailScreen
import tokenmonitor.mobile.ui.usage.UsageScreen
import tokenmonitor.mobile.ui.usage.UsageTarget
import tokenmonitor.mobile.ui.usage.usageTitle

/** [parent] is where system Back leads; the main screen has none (Back leaves the app or returns to Overview). */
private enum class Screen {
    Main,
    Settings,
    Setup,
    Accounts,
    OverviewLayout,
    Live,
    ;

    val parent: Screen?
        get() = when (this) {
            Main -> null
            Settings, Live -> Main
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
    var details by rememberSaveable(stateSaver = UsageTarget.StackSaver) { mutableStateOf(emptyList<UsageTarget>()) }

    LifecycleStartEffect(viewModel) {
        viewModel.startPolling()
        onStopOrDispose { viewModel.stopPolling() }
    }
    LaunchedEffect(tabRequest) {
        tabRequest?.let {
            screen = Screen.Main
            details = emptyList()
            tab = it
            viewModel.tabRequestShown()
        }
    }
    LaunchedEffect(setup.saved) {
        if (setup.saved) {
            viewModel.setup.finish()
            screen = Screen.Main
            details = emptyList()
            tab = Tab.Overview
        }
    }

    val source = state.source
    val forcedSetup = source == Source.Unset
    val parent = screen.parent
    BackHandler(enabled = !forcedSetup && parent != null) { parent?.let { screen = it } }
    TabBack(!forcedSetup && screen == Screen.Main, tab, details) { tab = Tab.Overview }

    when {
        source == Source.Loading -> Box(
            Modifier
                .fillMaxSize()
                .background(Station.colors.shell),
        )

        forcedSetup || screen == Screen.Setup ->
            SetupRoute(viewModel, setup, editing = !forcedSetup) { screen = Screen.Settings }

        screen == Screen.Accounts -> AccountsRoute(viewModel, state) { screen = Screen.Settings }

        screen == Screen.OverviewLayout -> OverviewLayoutRoute(viewModel, state) { screen = Screen.Settings }

        screen == Screen.Live -> LiveRoute(viewModel, state) { screen = Screen.Main }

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

        else -> MainOrDetail(
            viewModel,
            state,
            MainNavigation(tab, details, { tab = it }, { details = it }, onScreen = { screen = it }),
        )
    }
}

/** The main screen's place: its tab, and the Usage details open over it, the last one on top. */
private class MainNavigation(
    val tab: Tab,
    val details: List<UsageTarget>,
    val onTab: (Tab) -> Unit,
    val onDetails: (List<UsageTarget>) -> Unit,
    val onScreen: (Screen) -> Unit,
)

/** On the main screen Back returns to Overview before it leaves the app; an open detail handles Back itself. */
@Composable
private fun TabBack(onMain: Boolean, tab: Tab, details: List<UsageTarget>, onOverview: () -> Unit) {
    BackHandler(enabled = onMain && details.isEmpty() && tab != Tab.Overview, onBack = onOverview)
}

/**
 * The main screen, or the top detail over it. Each keeps its saved state (scroll position, expanded sections)
 * while a detail covers it, so Back returns to where the user was.
 */
@Composable
private fun MainOrDetail(viewModel: AppViewModel, state: UiState, nav: MainNavigation) {
    val saved = rememberSaveableStateHolder()
    val details = nav.details
    val top = details.lastOrNull()
    val key = { depth: Int, target: UsageTarget -> "detail-$depth-${target.kind}-${target.name}" }
    val shown = rememberShown(viewModel, state, nav)
    if (top == null) {
        saved.SaveableStateProvider("main") {
            MainRoute(viewModel, state, shown, nav) { nav.onDetails(details + it) }
        }
    } else {
        saved.SaveableStateProvider(key(details.size, top)) {
            DetailRoute(
                state = state,
                shown = shown,
                target = top,
                actions = DetailActions(
                    onBack = {
                        saved.removeState(key(details.size, top))
                        nav.onDetails(details.dropLast(1))
                    },
                    onPeriod = { period ->
                        nav.onDetails(details.map { it.inPeriod(period) })
                        if (nav.tab == Tab.Usage) viewModel.prefs.update { setUsage(period = period) }
                    },
                    onOpen = { nav.onDetails(details + it) },
                    onStep = {
                        saved.removeState(key(details.size, top))
                        nav.onDetails(details.dropLast(1) + it)
                    },
                ),
            )
        }
    }
}

/** Whether the shown screen reads History: the Trends page, or a day's detail over any screen. */
private fun showsHistory(state: UiState, nav: MainNavigation): Boolean {
    val top = nav.details.lastOrNull() ?: return nav.tab == Tab.Usage && state.display.usageView == UsageView.Trends
    return top.kind == UsageTarget.Kind.Day
}

/** Whether the shown screen reads the shared subscription list: Limits, with no detail over it. */
private fun showsSubscriptions(nav: MainNavigation): Boolean = nav.tab == Tab.Limits && nav.details.isEmpty()

/** History and subscriptions as the shown screen needs them, and the pull to refresh that reloads what is shown. */
private class Shown(
    val history: HistoryState,
    val subscriptions: SubscriptionsState,
    val refreshing: Boolean,
    val onRefresh: () -> Unit,
)

/**
 * Fetches History and the subscription list only while a screen reads them (docs/research/hub-api.md), and again as
 * the snapshot says they moved. Each poll asks for the list again, so a failed read is retried without a pull.
 */
@Composable
private fun rememberShown(viewModel: AppViewModel, state: UiState, nav: MainNavigation): Shown {
    val history by viewModel.shown.history.collectAsStateWithLifecycle()
    val subscriptions by viewModel.subscriptions.state.collectAsStateWithLifecycle()
    val readingHistory = showsHistory(state, nav)
    val readingSubscriptions = showsSubscriptions(nav)
    val source = state.source
    val revision = state.snapshot?.historyRevision
    val updatedAt = state.snapshot?.subscriptionsUpdatedAt
    LaunchedEffect(readingHistory, source, revision) {
        if (readingHistory) viewModel.history.want(source, revision) else viewModel.history.leave()
    }
    LaunchedEffect(readingSubscriptions, source, updatedAt, state.fetchedAt) {
        if (readingSubscriptions) {
            viewModel.subscriptions.want(source, updatedAt)
        } else {
            viewModel.subscriptions.leave()
        }
    }
    val loading = (readingHistory && history.loading) || (readingSubscriptions && subscriptions.loading)
    return Shown(history, subscriptions, state.refreshing || loading) {
        viewModel.refresh()
        if (readingHistory) viewModel.history.want(source, revision, force = true)
        if (readingSubscriptions) viewModel.subscriptions.want(source, updatedAt, force = true)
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

/** A sub-screen: its title and way back over one page column. */
@Composable
private fun PageScaffold(title: String, onBack: () -> Unit, content: @Composable (PaddingValues) -> Unit) {
    Scaffold(topBar = { StationTopBar(title, onBack = onBack) }) { insets -> PageColumn(insets, content = content) }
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
    PageScaffold(stringResource(R.string.action_settings), onBack) { padding ->
        SettingsScreen(
            source = state.source,
            hubAddress = state.hubAddress,
            display = state.display,
            background = state.background,
            sharedNames = state.sharedNames,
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
                onModelNames = { names -> viewModel.prefs.update { setLook(modelNames = names) } },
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
private fun LiveRoute(viewModel: AppViewModel, state: UiState, onBack: () -> Unit) {
    val status by LiveMode.status.collectAsStateWithLifecycle()
    val now = rememberMinuteClock()
    Scaffold(topBar = { StationTopBar(stringResource(R.string.live_title), onBack = onBack) }) { padding ->
        LiveScreen(status, state.snapshot, state.display, now, padding) { figure ->
            viewModel.prefs.update { setLook(liveFigure = figure) }
        }
    }
}

@Composable
private fun AccountsRoute(viewModel: AppViewModel, state: UiState, onBack: () -> Unit) {
    PageScaffold(stringResource(R.string.settings_accounts), onBack) { padding ->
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
    PageScaffold(stringResource(R.string.settings_overview_layout), onBack) { padding ->
        OverviewLayoutScreen(
            snapshot = state.snapshot,
            now = now,
            display = state.display,
            onChange = { layout -> viewModel.prefs.update { setOverview(layout) } },
            contentPadding = padding,
        )
    }
}

/** Where a detail leads: back, a period for the whole stack, another detail on top, or another day in its place. */
private class DetailActions(
    val onBack: () -> Unit,
    val onPeriod: (RankPeriod) -> Unit,
    val onOpen: (UsageTarget) -> Unit,
    val onStep: (UsageTarget) -> Unit,
)

/**
 * A tool's, model's, project's, session's or day's detail. Its period switch moves every open detail but sessions
 * and days, and the Usage tab's own when the stack was opened there, so the screens Back returns to never disagree
 * about the period. Stepping to another day replaces the day, so Back still returns to where it was opened.
 */
@Composable
private fun DetailRoute(state: UiState, shown: Shown, target: UsageTarget, actions: DetailActions) {
    val onBack = actions.onBack
    val title = usageTitle(target, state.snapshot)
    val now = rememberMinuteClock()
    BackHandler(onBack = onBack)
    Scaffold(topBar = { StationTopBar(title, onBack = onBack) }) { padding ->
        PullToRefreshBox(
            isRefreshing = shown.refreshing,
            onRefresh = shown.onRefresh,
            modifier = Modifier.padding(padding),
        ) {
            val snapshot = state.snapshot
            if (snapshot == null) {
                LoadingState()
            } else {
                PageColumn(PaddingValues(0.dp)) { page ->
                    UsageDetailScreen(
                        page = DetailPage(
                            target,
                            snapshot,
                            state.display,
                            now,
                            actions.onPeriod,
                            actions.onOpen,
                            shown.history,
                            actions.onStep,
                        ),
                        status = { StatusLine(state, now) },
                        contentPadding = page,
                    )
                }
            }
        }
    }
}

@Composable
private fun MainRoute(
    viewModel: AppViewModel,
    state: UiState,
    shown: Shown,
    nav: MainNavigation,
    onOpen: (UsageTarget) -> Unit,
) {
    val tab = nav.tab
    val onTab = nav.onTab
    val onSettings = { nav.onScreen(Screen.Settings) }
    val wide = isWideWindow()
    Scaffold(
        topBar = {
            StationTopBar(stringResource(tab.label)) {
                LiveButton { nav.onScreen(Screen.Live) }
                IconButton(onClick = onSettings) {
                    Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.action_settings))
                }
            }
        },
        bottomBar = { if (!wide) StationNavigationBar(tab, onTab) },
    ) { padding ->
        val direction = LocalLayoutDirection.current
        // On a wide window the page runs to the bottom edge; its lists and the board clear the system bar themselves.
        val bottomInset = if (wide) padding.calculateBottomPadding() else 0.dp
        Row(
            Modifier.padding(
                start = padding.calculateStartPadding(direction),
                top = padding.calculateTopPadding(),
                end = padding.calculateEndPadding(direction),
                bottom = padding.calculateBottomPadding() - bottomInset,
            ),
        ) {
            if (wide) StationNavigationRail(tab, onTab, bottomInset)
            PullToRefreshBox(
                isRefreshing = shown.refreshing,
                onRefresh = shown.onRefresh,
                modifier = Modifier.weight(1f),
            ) {
                MainContent(state, tab, viewModel, MainActions(onSettings, onTab, onOpen), shown, bottomInset)
            }
        }
    }
}

/** Opens live mode from every tab; the filled icon says that a session runs. */
@Composable
private fun LiveButton(onClick: () -> Unit) {
    val status by LiveMode.status.collectAsStateWithLifecycle()
    val running = status.session != null
    val state = stringResource(R.string.live_running)
    IconButton(onClick = onClick, modifier = Modifier.semantics { if (running) stateDescription = state }) {
        Icon(
            painterResource(if (running) R.drawable.ic_live_filled else R.drawable.ic_live),
            stringResource(R.string.action_live),
        )
    }
}

/** Where the main screen's tabs lead: Settings, another tab, or a tool's or model's detail. */
private class MainActions(val onSettings: () -> Unit, val onTab: (Tab) -> Unit, val onOpen: (UsageTarget) -> Unit)

@Composable
private fun MainContent(
    state: UiState,
    tab: Tab,
    viewModel: AppViewModel,
    actions: MainActions,
    shown: Shown,
    bottomInset: Dp,
) {
    val now = rememberMinuteClock()
    val snapshot = state.snapshot
    val insets = PaddingValues(bottom = bottomInset)
    when {
        snapshot == null && state.failure != null -> FirstLoadFailed(state, viewModel::refresh, actions.onSettings)

        snapshot == null -> LoadingState()

        else -> {
            val status = @Composable { StatusLine(state, now) }
            when (tab) {
                Tab.Overview -> OverviewScreen(
                    snapshot = snapshot,
                    now = now,
                    display = state.display,
                    status = status,
                    onOpenDevices = { actions.onTab(Tab.Devices) },
                    contentPadding = insets,
                    onRankPeriod = { section, period ->
                        val layout = state.display.overview
                        viewModel.prefs.update {
                            setOverview(
                                layout.copy(periods = layout.periods + (section to period)),
                            )
                        }
                    },
                    onOpen = actions.onOpen,
                )

                Tab.Usage -> PageColumn(insets) { page ->
                    UsageScreen(
                        snapshot = snapshot,
                        display = state.display,
                        now = now,
                        status = status,
                        actions = usageActions(viewModel, actions.onOpen),
                        contentPadding = page,
                        history = shown.history,
                    )
                }

                Tab.Limits -> PageColumn(insets) { page ->
                    LimitsScreen(
                        snapshot = snapshot,
                        now = now,
                        display = state.display,
                        subscriptions = shown.subscriptions,
                        onShowNotConfigured = { show -> viewModel.prefs.update { setShowNotConfigured(show) } },
                        status = status,
                        contentPadding = page,
                    )
                }

                Tab.Devices -> PageColumn(insets) { page ->
                    DevicesScreen(snapshot, now, status, page, units = state.display.units)
                }
            }
        }
    }
}

private fun usageActions(viewModel: AppViewModel, onOpen: (UsageTarget) -> Unit) = UsageActions(
    onView = { view -> viewModel.prefs.update { setUsage(view = view) } },
    onPeriod = { period -> viewModel.prefs.update { setUsage(period = period) } },
    onOpen = onOpen,
    onRange = { range -> viewModel.prefs.update { setUsage(range = range) } },
    onMetric = { metric -> viewModel.prefs.update { setUsage(metric = metric) } },
)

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
