package tokenmonitor.mobile.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tokenmonitor.mobile.core.format.DisplayCurrency
import tokenmonitor.mobile.core.hub.ConnectionResult
import tokenmonitor.mobile.core.hub.HubAddress
import tokenmonitor.mobile.core.hub.HubClient
import tokenmonitor.mobile.core.hub.StatsResult
import tokenmonitor.mobile.core.hub.fetchHistory
import tokenmonitor.mobile.core.hub.fetchModelNames
import tokenmonitor.mobile.core.hub.fetchStats
import tokenmonitor.mobile.core.hub.fetchSubscriptions
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.names.ModelNames
import tokenmonitor.mobile.core.names.SharedModelNames
import tokenmonitor.mobile.core.sample.SampleSnapshot
import tokenmonitor.mobile.data.BackgroundRefresh
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.data.DisplaySettingsStore
import tokenmonitor.mobile.data.HubRefresher
import tokenmonitor.mobile.data.HubSettings
import tokenmonitor.mobile.data.HubSettingsStore
import tokenmonitor.mobile.data.RefreshStore
import tokenmonitor.mobile.data.SnapshotStore
import tokenmonitor.mobile.data.displayDataStore
import tokenmonitor.mobile.data.hubDataStore
import tokenmonitor.mobile.data.refreshDataStore
import tokenmonitor.mobile.data.snapshotDataStore
import tokenmonitor.mobile.live.LiveMode
import tokenmonitor.mobile.live.LiveNews
import tokenmonitor.mobile.log.AppLog
import tokenmonitor.mobile.update.Updater
import tokenmonitor.mobile.widget.HubRefreshWork
import tokenmonitor.mobile.widget.SurfaceUpdates
import tokenmonitor.mobile.widget.WidgetUpdates
import java.time.Duration
import java.time.Instant

/** Where the screens get their data. Sample mode wins over a configured hub so it can be tried at any time. */
sealed interface Source {
    data object Loading : Source

    data object Unset : Source

    data object Sample : Source

    data class Hub(val settings: HubSettings) : Source
}

data class UiState(
    val source: Source = Source.Loading,
    val snapshot: StatsSnapshot? = null,
    val fetchedAt: Instant? = null,
    /** The last refresh failed; [snapshot], if any, is from an earlier one. */
    val failure: ConnectionResult? = null,
    val refreshing: Boolean = false,
    /** [snapshot] is the saved copy from an earlier session and has not been refreshed yet (ADR-0008). */
    val fromSaved: Boolean = false,
    val display: DisplaySettings = DisplaySettings(),
    /** The saved hub, also while sample mode hides it. Identity-bearing: shown in Settings, never logged. */
    val hubAddress: String? = null,
    val background: BackgroundRefresh = BackgroundRefresh(),
    /** The model names the user's computers share through the hub, once known. */
    val sharedNames: SharedModelNames? = null,
) {
    override fun toString(): String = "UiState(source=${source::class.simpleName}, refreshing=$refreshing)"
}

/**
 * Holds the latest snapshot and polls `/api/stats` while the app is started (AGENTS.md section 5 fallback).
 * Every fetch is recorded through [HubRefresher], and the saved copy is shown until the first fetch of a session
 * lands. Widgets redraw from that saved copy whenever it or the data source changes (ADR-0008).
 * [scheduleBackground] keeps the optional background refresh in step with its settings.
 */
class AppViewModel(
    private val hubStore: HubSettingsStore,
    private val displayStore: DisplaySettingsStore,
    private val snapshotStore: SnapshotStore,
    private val refreshStore: RefreshStore,
    private val surfaces: SurfaceUpdates,
    updaterIn: (CoroutineScope) -> Updater?,
    private val scheduleBackground: (BackgroundRefresh) -> Unit,
) : ViewModel() {
    private val mutableState = MutableStateFlow(UiState())

    private val mutableOpening = MutableStateFlow<Opening?>(null)

    /** What was asked for from outside the app, such as by a widget tap; cleared once shown. */
    val opening: StateFlow<Opening?> = mutableOpening.asStateFlow()

    private val http = HubClient.defaultHttpClient()
    private val refresher = HubRefresher(hubStore, snapshotStore, refreshStore, surfaces)
    private var underWay: Pair<Source, Job>? = null
    private var pollJob: Job? = null
    private var savedHub: HubSettings? = null
    private var hubRead = false
    private var cachedClient: Pair<HubSettings, HubClient>? = null

    val setup = SetupFlow(viewModelScope, hubStore, displayStore, http) { savedHub }

    /** Display preference writes; [state] follows them through the store. */
    val prefs = DisplayPrefs(viewModelScope, displayStore, surfaces)

    /** Null in copies of the app that cannot update themselves. */
    val updater: Updater? = updaterIn(viewModelScope)

    private val names = ModelNamesLoader(viewModelScope, snapshotStore) { settings ->
        withContext(Dispatchers.IO) { client(settings).fetchModelNames() }
    }

    /** History for the Trends page, fetched only while it or a day is shown; screens read it from [shown]. */
    val history = HistoryLoader(viewModelScope) { settings ->
        withContext(Dispatchers.IO) { client(settings).fetchHistory() }
    }

    /** The shared subscription list for Limits, fetched only while Limits is shown. */
    val subscriptions = SubscriptionsLoader(viewModelScope) { settings ->
        withContext(Dispatchers.IO) { client(settings).fetchSubscriptions() }
    }

    /** What the screens show: the received state and History under the chosen model names. */
    val shown = ModelNaming(viewModelScope, mutableState, history.state, names.shared)
    val state: StateFlow<UiState> get() = shown.state

    init {
        viewModelScope.launch {
            combine(hubStore.settings, displayStore.settings, ::Pair).collect { (hub, display) ->
                forgetSavedIfHubChanged(hub?.address)
                val firstRead = !hubRead
                savedHub = hub
                hubRead = true
                val source = when {
                    display.sampleMode -> Source.Sample
                    hub != null -> Source.Hub(hub)
                    else -> Source.Unset
                }
                val changed = source != mutableState.value.source
                val shownChanged = mutableState.value.display.drawnDifferently(display)
                val address = hub?.address?.baseUrl
                mutableState.update {
                    if (changed) {
                        UiState(source, display = display, hubAddress = address, background = it.background)
                    } else {
                        it.copy(display = display, hubAddress = address)
                    }
                }
                if (changed) {
                    history.forget(source)
                    subscriptions.forget(source)
                }
                if (changed && source is Source.Hub) restoreSaved(source)
                if ((changed || shownChanged) && !firstRead) surfaces.dataChanged(urgent = true)
                if (changed && pollJob != null) restartPolling()
            }
        }
        viewModelScope.launch { LiveMode.news.filterNotNull().collect(::showNews) }
        viewModelScope.launch {
            mutableState.collect { state ->
                val needed = state.display.modelNames != ModelNames.AsReported
                names.follow(state.source, state.snapshot?.modelNamesRevision.takeIf { needed })
            }
        }
        viewModelScope.launch {
            refreshStore.background.collect { background ->
                mutableState.update { it.copy(background = background) }
                scheduleBackground(background)
            }
        }
    }

    fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            while (isActive) {
                load().join()
                delay(POLL_INTERVAL.toMillis())
            }
        }
    }

    fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    fun refresh() {
        load()
    }

    fun disconnect() {
        viewModelScope.launch {
            hubStore.clear()
            AppLog.i(LogArea.Storage, "hub settings cleared")
        }
    }

    fun setBackground(background: BackgroundRefresh) = viewModelScope.launch { refreshStore.setBackground(background) }

    fun open(opening: Opening) {
        mutableOpening.value = opening
    }

    fun openingShown() {
        mutableOpening.value = null
    }

    /**
     * Disconnecting and switching hubs both pass through here, so the saved copy never outlives its hub. A start
     * without a hub does too, in case the app was closed before the copy was gone.
     */
    private fun forgetSavedIfHubChanged(address: HubAddress?) {
        if (if (hubRead) address != savedHub?.address else address == null) {
            viewModelScope.launch {
                snapshotStore.clear()
                refreshStore.clearFailure()
            }
        }
    }

    /** Live mode hears from the hub between polls, so the screens never trail its notification. */
    private fun showNews(news: LiveNews) = mutableState.update {
        if ((it.source as? Source.Hub)?.settings?.address != news.hub) return@update it
        it.copy(snapshot = news.snapshot, fetchedAt = news.at, failure = null, fromSaved = false)
    }

    private fun restoreSaved(source: Source.Hub) {
        viewModelScope.launch {
            val record = snapshotStore.read(source.settings.address) ?: return@launch
            val (snapshot, savedNames) = withContext(Dispatchers.Default) { record.snapshot() to record.names() }
            if (snapshot == null || mutableState.value.source != source) return@launch
            names.restore(source, savedNames)
            var restored = false
            mutableState.update { current ->
                if (current.source != source || current.snapshot != null) {
                    current
                } else {
                    restored = true
                    current.copy(snapshot = snapshot, fetchedAt = record.fetchedAt, fromSaved = true)
                }
            }
            if (restored) AppLog.i(LogArea.Storage, "snapshot restored")
        }
    }

    private fun restartPolling() {
        stopPolling()
        startPolling()
    }

    /**
     * The load under way for the current source, or a new one. A request to a hub that does not answer can take a
     * minute to give up, so it belongs to its source: neither another source nor a pause in polling waits for it.
     */
    private fun load(): Job {
        val source = mutableState.value.source
        underWay?.let { (of, job) ->
            if (of == source && job.isActive) return job
            job.cancel()
        }
        return viewModelScope.launch { loadFrom(source) }.also { underWay = source to it }
    }

    private suspend fun loadFrom(source: Source) = when (source) {
        Source.Sample -> mutableState.update {
            it.copy(snapshot = SampleSnapshot.create(Instant.now()), fetchedAt = Instant.now(), failure = null)
        }

        is Source.Hub -> loadFromHub(source)

        Source.Loading, Source.Unset -> Unit
    }

    private suspend fun loadFromHub(source: Source.Hub) {
        mutableState.update { it.copy(refreshing = true) }
        val result = withContext(Dispatchers.IO) { client(source.settings).fetchStats() }
        val fetchedAt = Instant.now()
        mutableState.update { current ->
            when {
                current.source != source -> current

                result is StatsResult.Loaded -> current.copy(
                    snapshot = result.snapshot,
                    fetchedAt = fetchedAt,
                    failure = null,
                    refreshing = false,
                    fromSaved = false,
                )

                result is StatsResult.Failed -> current.copy(failure = result.reason, refreshing = false)

                else -> current.copy(refreshing = false)
            }
        }
        when (result) {
            is StatsResult.Loaded -> AppLog.d(LogArea.Hub) {
                val snapshot = result.snapshot
                "stats loaded providers=${snapshot.limits?.providers?.size} devices=${snapshot.devices?.size}"
            }

            is StatsResult.Failed -> AppLog.w(LogArea.Hub, "stats failed reason=${result.reason.logName()}")
        }
        if (mutableState.value.source == source) {
            refresher.record(source.settings.address, result, fetchedAt, urgent = false)
        }
    }

    private fun client(settings: HubSettings): HubClient = cachedClient?.takeIf { it.first == settings }?.second
        ?: HubClient(settings.address, settings.secret, http = http).also { cachedClient = settings to it }

    companion object {
        val POLL_INTERVAL: Duration = Duration.ofSeconds(60)

        fun factory(context: Context) = viewModelFactory {
            initializer {
                val app = context.applicationContext
                AppViewModel(
                    HubSettingsStore(app.hubDataStore),
                    DisplaySettingsStore(app.displayDataStore),
                    SnapshotStore(app.snapshotDataStore),
                    RefreshStore(app.refreshDataStore),
                    WidgetUpdates(app),
                    updaterIn = { Updater.of(app, it) },
                ) { HubRefreshWork.schedule(app, it) }
            }
        }
    }
}

/** Writes display preferences from the screens; each [update] is one DataStore edit. */
class DisplayPrefs(
    private val scope: CoroutineScope,
    private val store: DisplaySettingsStore,
    private val surfaces: SurfaceUpdates,
) {
    fun update(change: suspend DisplaySettingsStore.() -> Unit) = scope.launch { store.change() }

    /** The app language lives in the platform, not the store, so widgets are told about it here. */
    fun languageChanged() = surfaces.dataChanged(urgent = true)
}
