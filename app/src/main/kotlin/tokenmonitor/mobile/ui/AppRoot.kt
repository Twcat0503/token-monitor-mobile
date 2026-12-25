package tokenmonitor.mobile.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButtonShapes
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.prefs.OverviewSection
import tokenmonitor.mobile.core.prefs.RankPeriod
import tokenmonitor.mobile.data.UsageView
import tokenmonitor.mobile.live.LiveMode
import tokenmonitor.mobile.ui.common.BarButton
import tokenmonitor.mobile.ui.common.BarPair
import tokenmonitor.mobile.ui.common.EmptyState
import tokenmonitor.mobile.ui.common.LoadingState
import tokenmonitor.mobile.ui.common.MainButton
import tokenmonitor.mobile.ui.common.PageColumn
import tokenmonitor.mobile.ui.common.PageFrame
import tokenmonitor.mobile.ui.common.RefreshBox
import tokenmonitor.mobile.ui.common.connectionMessage
import tokenmonitor.mobile.ui.common.fadeThrough
import tokenmonitor.mobile.ui.common.isWideWindow
import tokenmonitor.mobile.ui.common.rememberMinuteClock
import tokenmonitor.mobile.ui.devices.DevicesScreen
import tokenmonitor.mobile.ui.limits.LimitsScreen
import tokenmonitor.mobile.ui.live.LiveActions
import tokenmonitor.mobile.ui.live.LiveScreen
import tokenmonitor.mobile.ui.overview.OverviewScreen
import tokenmonitor.mobile.ui.settings.AccountsScreen
import tokenmonitor.mobile.ui.settings.AppLanguage
import tokenmonitor.mobile.ui.settings.DiagnosticsScreen
import tokenmonitor.mobile.ui.settings.OverviewLayoutScreen
import tokenmonitor.mobile.ui.settings.SettingsActions
import tokenmonitor.mobile.ui.settings.SettingsScreen
import tokenmonitor.mobile.ui.setup.SetupActions
import tokenmonitor.mobile.ui.setup.SetupScreen
import tokenmonitor.mobile.ui.theme.Look
import tokenmonitor.mobile.ui.usage.DetailPage
import tokenmonitor.mobile.ui.usage.TrendActions
import tokenmonitor.mobile.ui.usage.UsageActions
import tokenmonitor.mobile.ui.usage.UsageDetailScreen
import tokenmonitor.mobile.ui.usage.UsageScreen
import tokenmonitor.mobile.ui.usage.UsageTarget
import tokenmonitor.mobile.ui.usage.usageTitle

/** [parent] is where Back leads; Live and Settings open over the main screen. */
private enum class Screen {
    Main,
    Settings,
    Setup,
    Accounts,
    OverviewLayout,
    Diagnostics,
    Live,
    ;

    val parent: Screen?
        get() = when (this) {
            Main -> null
            Settings, Live -> Main
            Setup, Accounts, OverviewLayout, Diagnostics -> Settings
        }
}

/** One page of the stack. */
private sealed interface Page {
    val key: String

    data object Main : Page {
        override val key = "main"
    }

    /** The first setup, which has nothing behind it to go back to. */
    data object Welcome : Page {
        override val key = "welcome"
    }

    data class Detail(val target: UsageTarget, val depth: Int) : Page {
        override val key = "detail-$depth-${target.kind}-${target.name}"
    }

    data class Sub(val screen: Screen) : Page {
        override val key = screen.name
    }
}

/**
 * Where the user is: a tab, the Usage details open over it, and a screen over those. [notificationsOff]: Live was
 * opened by the Quick Settings tile, which could not start it for that reason.
 */
@Stable
private class Navigator(
    screen: MutableState<Screen>,
    tab: MutableState<Tab>,
    details: MutableState<List<UsageTarget>>,
    notificationsOff: MutableState<Boolean>,
) {
    var screen by screen
    var tab by tab
    var details by details
    var notificationsOff by notificationsOff

    val pages: List<Page>
        get() = buildList {
            add(Page.Main)
            details.forEachIndexed { index, target -> add(Page.Detail(target, index)) }
            generateSequence(screen) { it.parent }
                .filter { it != Screen.Main }
                .toList()
                .asReversed()
                .forEach { add(Page.Sub(it)) }
        }

    fun back() {
        val parent = screen.parent
        if (parent != null) screen = parent else details = details.dropLast(1)
    }

    fun go(to: Screen, on: Tab) {
        screen = to
        details = emptyList()
        tab = on
    }

    fun open(target: UsageTarget) {
        if (target != details.lastOrNull()) details = details + target
    }

    fun openLive(notificationsOff: Boolean = false) {
        this.notificationsOff = notificationsOff
        screen = Screen.Live
    }
}

@Composable
private fun rememberNavigator(): Navigator {
    val screen = rememberSaveable { mutableStateOf(Screen.Main) }
    val tab = rememberSaveable { mutableStateOf(Tab.Overview) }
    val details = rememberSaveable(stateSaver = UsageTarget.StackSaver) { mutableStateOf(emptyList<UsageTarget>()) }
    val notificationsOff = rememberSaveable { mutableStateOf(false) }
    return remember { Navigator(screen, tab, details, notificationsOff) }
}

@Composable
fun AppRoot(viewModel: AppViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val setup by viewModel.setup.state.collectAsStateWithLifecycle()
    val nav = rememberNavigator()

    LifecycleStartEffect(viewModel) {
        viewModel.startPolling()
        onStopOrDispose { viewModel.stopPolling() }
    }
    OpeningEffect(viewModel, nav)
    SetupEffect(viewModel, state.source, nav)
    LaunchedEffect(setup.saved) {
        if (setup.saved) {
            viewModel.setup.finish()
            nav.go(Screen.Main, Tab.Overview)
        }
    }

    // The welcome page replaces every screen, so what comes after it starts from Overview.
    LaunchedEffect(state.source == Source.Unset) {
        if (state.source == Source.Unset) nav.go(Screen.Main, Tab.Overview)
    }

    if (state.source == Source.Loading) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Look.tones.ground),
        )
        return
    }
    val pages = if (state.source == Source.Unset) listOf(Page.Welcome) else nav.pages
    // From another tab Back returns to Overview before it leaves the app.
    val tabBack = remember { BackGesture() }
    BackGestureHandler(tabBack, enabled = pages.last() == Page.Main && nav.tab != Tab.Overview) {
        nav.tab = Tab.Overview
    }
    LaunchedEffect(tabBack.active) { if (!tabBack.active) tabBack.release() }
    val shown = rememberShown(viewModel, state, nav)
    PageStack(pages, Page::key, nav::back, Modifier.background(Look.tones.ground)) { page ->
        when (page) {
            Page.Main -> MainRoute(viewModel, state, shown, nav, tabBack)
            Page.Welcome -> SetupRoute(viewModel, setup, onBack = null)
            is Page.Detail -> DetailRoute(state, shown, page.target, detailActions(viewModel, nav, page))
            is Page.Sub -> SubRoute(page.screen, viewModel, state, setup, nav)
        }
    }
}

@Composable
private fun SubRoute(screen: Screen, viewModel: AppViewModel, state: UiState, setup: SetupState, nav: Navigator) {
    val onBack = nav::back
    when (screen) {
        Screen.Main -> Unit
        Screen.Setup -> SetupRoute(viewModel, setup, onBack)
        Screen.Accounts -> AccountsRoute(viewModel, state, onBack)
        Screen.OverviewLayout -> OverviewLayoutRoute(viewModel, state, onBack)
        Screen.Diagnostics -> DiagnosticsRoute(onBack)
        Screen.Live -> LiveRoute(viewModel, state, nav.notificationsOff, onBack)
        Screen.Settings -> SettingsRoute(viewModel, state, nav)
    }
}

/** Goes where something outside the app asked to, once. */
@Composable
private fun OpeningEffect(viewModel: AppViewModel, nav: Navigator) {
    val opening by viewModel.opening.collectAsStateWithLifecycle()
    LaunchedEffect(opening) {
        when (val asked = opening) {
            null -> Unit

            is Opening.Live -> {
                nav.go(Screen.Main, Tab.Overview)
                nav.openLive(asked.notificationsOff)
            }

            is Opening.OnTab -> nav.go(Screen.Main, asked.tab)
        }
        viewModel.openingShown()
    }
}

/** Ties the connection form to the two pages that show it: the welcome page and "Change hub". */
@Composable
private fun SetupEffect(viewModel: AppViewModel, source: Source, nav: Navigator) {
    if (source == Source.Loading) return
    val shown = source == Source.Unset || nav.screen == Screen.Setup
    LaunchedEffect(shown) { if (shown) viewModel.setup.open() else viewModel.setup.leave() }
}

/** Whether the shown screen reads History: the Trends page, the Overview's last 7 days, or a detail made of days. */
private fun showsHistory(state: UiState, nav: Navigator): Boolean {
    val top = nav.details.lastOrNull()
    return when {
        nav.screen != Screen.Main -> false
        top != null -> top.kind.readsHistory
        nav.tab == Tab.Overview -> OverviewSection.Week in state.display.overview.shown
        else -> nav.tab == Tab.Usage && state.display.usageView == UsageView.Trends
    }
}

/** Whether the shown screen reads the shared subscription list: Limits, with no detail over it. */
private fun showsSubscriptions(nav: Navigator): Boolean =
    nav.screen == Screen.Main && nav.tab == Tab.Limits && nav.details.isEmpty()

/** History and subscriptions as the shown screen needs them, and the pull to refresh that reloads what is shown. */
private class Shown(
    val history: HistoryState,
    val subscriptions: SubscriptionsState,
    val refreshing: Boolean,
    val onRefresh: () -> Unit,
)

/**
 * Fetches History and the subscription list only while a screen reads them (docs/research/hub-api.md), and again as
 * the snapshot says they moved. Each poll asks for them again, so a failed read is retried without a pull.
 */
@Composable
private fun rememberShown(viewModel: AppViewModel, state: UiState, nav: Navigator): Shown {
    val history by viewModel.shown.history.collectAsStateWithLifecycle()
    val subscriptions by viewModel.subscriptions.state.collectAsStateWithLifecycle()
    val readingHistory = showsHistory(state, nav)
    val readingSubscriptions = showsSubscriptions(nav)
    val source = state.source
    val revision = state.snapshot?.historyRevision
    val updatedAt = state.snapshot?.subscriptionsUpdatedAt
    LaunchedEffect(readingHistory, source, revision, state.fetchedAt) {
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

/** Setting up the hub, or changing it when there is a page to go [onBack] to. */
@Composable
private fun SetupRoute(viewModel: AppViewModel, setup: SetupState, onBack: (() -> Unit)?) {
    val editing = onBack != null
    PageFrame(stringResource(if (editing) R.string.settings_hub else R.string.app_name), onBack = onBack) { padding ->
        PageColumn(padding) { page ->
            SetupScreen(
                state = setup,
                actions = SetupActions(
                    onAddress = viewModel.setup::onAddressChange,
                    onSecret = viewModel.setup::onSecretChange,
                    validate = viewModel.setup::validate,
                    test = viewModel.setup::testAndSave,
                    onTrySample = if (editing) null else ({ viewModel.prefs.update { setSampleMode(true) } }),
                ),
                contentPadding = page,
            )
        }
    }
}

/** A sub-page: its title and way back over one page column. */
@Composable
private fun SubPage(title: String, onBack: () -> Unit, content: @Composable (PaddingValues) -> Unit) {
    PageFrame(title, onBack = onBack) { insets -> PageColumn(insets, content = content) }
}

@Composable
private fun SettingsRoute(viewModel: AppViewModel, state: UiState, nav: Navigator) {
    val context = LocalContext.current
    SubPage(stringResource(R.string.action_settings), nav::back) { padding ->
        SettingsScreen(
            source = state.source,
            hubAddress = state.hubAddress,
            display = state.display,
            background = state.background,
            sharedNames = state.sharedNames,
            updater = viewModel.updater,
            actions = SettingsActions(
                onChangeHub = {
                    viewModel.setup.open()
                    nav.screen = Screen.Setup
                },
                onDisconnect = viewModel::disconnect,
                onSampleMode = { enabled -> viewModel.prefs.update { setSampleMode(enabled) } },
                onCurrency = { currency -> viewModel.prefs.update { setCurrency(currency) } },
                onRate = { rate -> viewModel.prefs.update { setRateOverride(rate) } },
                onBackground = { viewModel.setBackground(it) },
                onAccounts = { nav.screen = Screen.Accounts },
                onAccountNote = { note -> viewModel.prefs.update { setAccountNote(note) } },
                onCriticalPercent = { percent -> viewModel.prefs.update { setCriticalPercent(percent) } },
                onTheme = { theme -> viewModel.prefs.update { setLook(theme = theme) } },
                onWallpaperColors = { on -> viewModel.prefs.update { setLook(wallpaperColors = on) } },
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
                onOverviewLayout = { nav.screen = Screen.OverviewLayout },
                onDiagnostics = { nav.screen = Screen.Diagnostics },
            ),
            contentPadding = padding,
        )
    }
}

@Composable
private fun LiveRoute(viewModel: AppViewModel, state: UiState, notificationsOff: Boolean, onBack: () -> Unit) {
    val status by LiveMode.status.collectAsStateWithLifecycle()
    val now = rememberMinuteClock()
    SubPage(stringResource(R.string.live_title), onBack) { padding ->
        LiveScreen(
            status,
            state.snapshot,
            state.display,
            now,
            padding,
            notificationsOff,
            LiveActions(
                onFigure = { figure -> viewModel.prefs.update { setLook(liveFigure = figure) } },
                onSpeed = { speed -> viewModel.prefs.update { setLook(speed = speed) } },
                onIcon = { icon -> viewModel.prefs.update { setLook(liveIcon = icon) } },
                onStarted = { choice -> viewModel.prefs.update { setLook(live = choice) } },
            ),
        )
    }
}

@Composable
private fun AccountsRoute(viewModel: AppViewModel, state: UiState, onBack: () -> Unit) {
    SubPage(stringResource(R.string.settings_accounts), onBack) { padding ->
        AccountsScreen(
            snapshot = state.snapshot,
            prefs = state.display.view,
            onChoice = { ref, choice -> viewModel.prefs.update { setAccountChoice(ref, choice) } },
            contentPadding = padding,
        )
    }
}

@Composable
private fun DiagnosticsRoute(onBack: () -> Unit) {
    SubPage(stringResource(R.string.settings_diagnostics), onBack) { padding -> DiagnosticsScreen(padding) }
}

@Composable
private fun OverviewLayoutRoute(viewModel: AppViewModel, state: UiState, onBack: () -> Unit) {
    val now = rememberMinuteClock()
    SubPage(stringResource(R.string.settings_overview_layout), onBack) { padding ->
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
    val trends: TrendActions,
    val onStep: (UsageTarget) -> Unit,
)

private fun detailActions(viewModel: AppViewModel, nav: Navigator, page: Page.Detail) = DetailActions(
    onBack = nav::back,
    onPeriod = { period ->
        nav.details = nav.details.map { it.inPeriod(period) }
        if (nav.tab == Tab.Usage) viewModel.prefs.update { setUsage(period = period) }
    },
    onOpen = nav::open,
    trends = usageActions(viewModel, nav::open).trends(page.target.period),
    onStep = { nav.details = nav.details.dropLast(1) + it },
)

/**
 * A tool's, model's, project's, session's or day's detail. Its period switch moves every open detail but sessions
 * and days, and the Usage tab's own when the stack was opened there, so the screens Back returns to never disagree
 * about the period. Stepping to another day replaces the day, so Back still returns to where it was opened.
 */
@Composable
private fun DetailRoute(state: UiState, shown: Shown, target: UsageTarget, actions: DetailActions) {
    val now = rememberMinuteClock()
    PageFrame(usageTitle(target, state.snapshot), onBack = actions.onBack) { insets ->
        RefreshBox(shown.refreshing, shown.onRefresh) {
            val snapshot = state.snapshot
            if (snapshot == null) {
                LoadingState()
            } else {
                PageColumn(insets) { page ->
                    UsageDetailScreen(
                        page = DetailPage(
                            target,
                            snapshot,
                            state.display,
                            now,
                            actions.onPeriod,
                            actions.onOpen,
                            actions.trends,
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
private fun MainRoute(viewModel: AppViewModel, state: UiState, shown: Shown, nav: Navigator, back: BackGesture) {
    val onTab = { tab: Tab -> nav.tab = tab }
    val wide = isWideWindow()
    val saved = rememberSaveableStateHolder()
    PageFrame(
        title = stringResource(nav.tab.label),
        actions = {
            BarPair(
                { shapes -> LiveButton(shapes, nav::openLive) },
                { shapes -> SettingsButton(viewModel.updater, shapes) { nav.screen = Screen.Settings } },
            )
        },
        rail = if (wide) ({ inset -> AppNavigationRail(nav.tab, onTab, inset) }) else null,
        bottomBar = if (wide) null else ({ AppNavigationBar(nav.tab, onTab) }),
    ) { insets ->
        RefreshBox(shown.refreshing, shown.onRefresh) {
            AnimatedContent(nav.tab, transitionSpec = { fadeThrough() }, label = "tab") { tab ->
                // Another source is other data, which starts at its top and without the last one's search.
                val source = if (state.source == Source.Sample) "sample" else state.hubAddress.hashCode().toString()
                saved.SaveableStateProvider("${tab.name}-$source") {
                    // A back gesture only ever leads to Overview, so that tab has nothing to give way to.
                    val held = if (tab == Tab.Overview) Modifier else Modifier.graphicsLayer { with(back) { hold(1f) } }
                    Box(held) { MainContent(state, tab, viewModel, nav, shown, insets) }
                }
            }
        }
    }
}

/** Opens live mode from every tab; it is lit while a session runs. */
@Composable
private fun LiveButton(shapes: IconButtonShapes, onClick: () -> Unit) {
    val status by LiveMode.status.collectAsStateWithLifecycle()
    val running = status.session != null
    val state = stringResource(R.string.live_running)
    BarButton(
        if (running) R.drawable.ic_live_filled else R.drawable.ic_live,
        stringResource(R.string.action_live),
        onClick,
        Modifier.semantics { if (running) stateDescription = state },
        shapes,
        lit = running,
    )
}

@Composable
private fun MainContent(
    state: UiState,
    tab: Tab,
    viewModel: AppViewModel,
    nav: Navigator,
    shown: Shown,
    insets: PaddingValues,
) {
    val now = rememberMinuteClock()
    val snapshot = state.snapshot
    when {
        snapshot == null && state.failure != null ->
            FirstLoadFailed(state, viewModel::refresh) { nav.screen = Screen.Settings }

        snapshot == null -> LoadingState()

        else -> {
            val status = @Composable { StatusLine(state, now) }
            when (tab) {
                Tab.Overview -> OverviewScreen(
                    snapshot = snapshot,
                    now = now,
                    display = state.display,
                    status = status,
                    onOpenDevices = { nav.tab = Tab.Devices },
                    contentPadding = insets,
                    onRankPeriod = { section, period ->
                        val layout = state.display.overview
                        viewModel.prefs.update {
                            setOverview(
                                layout.copy(periods = layout.periods + (section to period)),
                            )
                        }
                    },
                    onOpen = nav::open,
                    history = shown.history,
                )

                Tab.Usage -> PageColumn(insets) { page ->
                    UsageScreen(
                        snapshot = snapshot,
                        display = state.display,
                        now = now,
                        status = status,
                        actions = usageActions(viewModel, nav::open),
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
    onSessionSort = { sort -> viewModel.prefs.update { setUsage(sessionSort = sort) } },
)

@Composable
private fun FirstLoadFailed(state: UiState, onRetry: () -> Unit, onSettings: () -> Unit) {
    val reason = state.failure ?: return
    EmptyState(
        title = stringResource(R.string.status_first_load_failed),
        body = connectionMessage(reason),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            MainButton(stringResource(R.string.action_retry), onRetry)
            TextButton(onClick = onSettings, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.action_settings))
            }
        }
    }
}
