package tokenmonitor.mobile.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import tokenmonitor.mobile.core.format.DisplayCurrency
import tokenmonitor.mobile.core.hub.ConnectionResult
import tokenmonitor.mobile.core.hub.HubClient
import tokenmonitor.mobile.core.hub.StatsResult
import tokenmonitor.mobile.core.hub.fetchStats
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.sample.SampleSnapshot
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.data.DisplaySettingsStore
import tokenmonitor.mobile.data.HubSettings
import tokenmonitor.mobile.data.HubSettingsStore
import tokenmonitor.mobile.data.displayDataStore
import tokenmonitor.mobile.data.hubDataStore
import tokenmonitor.mobile.log.AppLog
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
    val display: DisplaySettings = DisplaySettings(),
    /** The saved hub, also while sample mode hides it. Identity-bearing: shown in Settings, never logged. */
    val hubAddress: String? = null,
) {
    override fun toString(): String = "UiState(source=${source::class.simpleName}, refreshing=$refreshing)"
}

/** Holds the latest snapshot and polls `/api/stats` while the app is started (AGENTS.md section 5 fallback). */
class AppViewModel(private val hubStore: HubSettingsStore, private val displayStore: DisplaySettingsStore) :
    ViewModel() {
    private val mutableState = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = mutableState.asStateFlow()

    private val http = HubClient.defaultHttpClient()
    private val loading = Mutex()
    private var pollJob: Job? = null
    private var savedHub: HubSettings? = null
    private var cachedClient: Pair<HubSettings, HubClient>? = null

    val setup = SetupFlow(viewModelScope, hubStore, displayStore, http) { savedHub }

    init {
        viewModelScope.launch {
            combine(hubStore.settings, displayStore.settings, ::Pair).collect { (hub, display) ->
                savedHub = hub
                val source = when {
                    display.sampleMode -> Source.Sample
                    hub != null -> Source.Hub(hub)
                    else -> Source.Unset
                }
                val changed = source != mutableState.value.source
                val address = hub?.address?.baseUrl
                mutableState.update {
                    if (changed) {
                        UiState(source = source, display = display, hubAddress = address)
                    } else {
                        it.copy(display = display, hubAddress = address)
                    }
                }
                if (changed && pollJob != null) restartPolling()
            }
        }
    }

    fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            while (isActive) {
                load()
                delay(POLL_INTERVAL.toMillis())
            }
        }
    }

    fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    fun refresh() {
        viewModelScope.launch { load() }
    }

    fun disconnect() {
        viewModelScope.launch {
            hubStore.clear()
            AppLog.i(LogArea.Storage, "hub settings cleared")
        }
    }

    fun setSampleMode(enabled: Boolean) = viewModelScope.launch { displayStore.setSampleMode(enabled) }

    fun setCurrency(currency: DisplayCurrency) = viewModelScope.launch { displayStore.setCurrency(currency) }

    fun setRateOverride(rate: Double?) = viewModelScope.launch { displayStore.setRateOverride(rate) }

    fun setShowNotConfigured(show: Boolean) = viewModelScope.launch { displayStore.setShowNotConfigured(show) }

    private fun restartPolling() {
        stopPolling()
        startPolling()
    }

    private suspend fun load() {
        if (!loading.tryLock()) return
        try {
            when (val source = mutableState.value.source) {
                Source.Sample -> mutableState.update {
                    it.copy(snapshot = SampleSnapshot.create(Instant.now()), fetchedAt = Instant.now(), failure = null)
                }

                is Source.Hub -> loadFromHub(source)

                Source.Loading, Source.Unset -> Unit
            }
        } finally {
            loading.unlock()
        }
    }

    private suspend fun loadFromHub(source: Source.Hub) {
        mutableState.update { it.copy(refreshing = true) }
        val result = withContext(Dispatchers.IO) { client(source.settings).fetchStats() }
        mutableState.update { current ->
            when {
                current.source != source -> current

                result is StatsResult.Loaded -> current.copy(
                    snapshot = result.snapshot,
                    fetchedAt = Instant.now(),
                    failure = null,
                    refreshing = false,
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
    }

    private fun client(settings: HubSettings): HubClient = cachedClient?.takeIf { it.first == settings }?.second
        ?: HubClient(settings.address, settings.secret, http = http).also { cachedClient = settings to it }

    companion object {
        val POLL_INTERVAL: Duration = Duration.ofSeconds(60)

        fun factory(context: Context) = viewModelFactory {
            initializer {
                val app = context.applicationContext
                AppViewModel(HubSettingsStore(app.hubDataStore), DisplaySettingsStore(app.displayDataStore))
            }
        }
    }
}
