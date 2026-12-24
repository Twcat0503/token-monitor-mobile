package tokenmonitor.mobile.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tokenmonitor.mobile.core.hub.ConnectionResult
import tokenmonitor.mobile.core.hub.HistoryResult
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.core.model.History
import tokenmonitor.mobile.core.sample.SampleHistory
import tokenmonitor.mobile.data.HubSettings
import tokenmonitor.mobile.log.AppLog
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** The hub's History as the Trends page and day details see it. */
data class HistoryState(
    val history: History? = null,
    val loading: Boolean = false,
    /** The last fetch failed; [history], if any, is an earlier copy. */
    val failure: ConnectionResult? = null,
    /** The hub is older than History and answered `404`. */
    val unsupported: Boolean = false,
) {
    override fun toString(): String =
        "HistoryState(days=${history?.daily?.size}, loading=$loading, unsupported=$unsupported)"
}

/**
 * Fetches History only while a screen shows it (docs/research/hub-api.md, "`/api/history`"): first when [want] is
 * called, again when the snapshot's `historyRevision` moves (at most every 5 minutes), on pull to refresh, or after
 * a failure, then no sooner than [retryAfter] later. The last good copy is kept through failures and dropped with its
 * source.
 */
class HistoryLoader(
    private val scope: CoroutineScope,
    private val retryAfter: Duration = RETRY_AFTER,
    private val fetch: suspend (HubSettings) -> HistoryResult,
) {
    private val mutableState = MutableStateFlow(HistoryState())
    val state: StateFlow<HistoryState> = mutableState.asStateFlow()

    private var source: Source? = null
    private var wanted: String? = null
    private var fetchedFor: String? = null
    private var lastAttempt: Instant? = null
    private var pending: Job? = null

    /** [source]'s History is on screen while the snapshot carries [revision]; [force] is pull to refresh. */
    fun want(source: Source, revision: String?, force: Boolean = false) {
        if (source != this.source) forget(source)
        when (source) {
            Source.Sample -> if (force || mutableState.value.history == null) {
                mutableState.value = HistoryState(SampleHistory.create(Instant.now(), ZoneId.systemDefault()))
            }

            is Source.Hub -> schedule(source, revision, force)

            Source.Loading, Source.Unset -> Unit
        }
    }

    /** Nothing shows History any more: a fetch that is waiting its turn is dropped; one under way finishes. */
    fun leave() {
        pending?.cancel()
        pending = null
    }

    /** The data source changed: the previous source's copy must not be shown for the new one. */
    fun forget(source: Source?) {
        leave()
        this.source = source
        wanted = null
        fetchedFor = null
        lastAttempt = null
        mutableState.value = HistoryState()
    }

    private fun schedule(source: Source.Hub, revision: String?, force: Boolean) {
        wanted = revision
        val current = mutableState.value
        val missing = current.history == null && !current.unsupported
        val moved = revision != null && revision != fetchedFor && current.history != null
        val due = !(current.loading || pending?.isActive == true) && (missing || moved || current.failure != null)
        if (!force && !due) return
        val wait = if (force) Duration.ZERO else waitBefore(current)
        pending?.cancel()
        pending = scope.launch {
            delay(wait.toMillis())
            withContext(NonCancellable) { load(source) }
        }
    }

    private fun waitBefore(current: HistoryState): Duration {
        val last = lastAttempt ?: return Duration.ZERO
        val gap = if (current.failure != null) retryAfter else REFETCH_AFTER
        return Duration.between(Instant.now(), last.plus(gap)).coerceAtLeast(Duration.ZERO)
    }

    private suspend fun load(source: Source.Hub) {
        if (this.source != source) return
        // The wait may have been long: the answer belongs to the revision the snapshot carries by now.
        val revision = wanted
        mutableState.update { it.copy(loading = true) }
        val result = fetch(source.settings)
        if (this.source != source) return
        lastAttempt = Instant.now()
        mutableState.update { current ->
            when (result) {
                is HistoryResult.Loaded -> HistoryState(result.history)
                HistoryResult.Unsupported -> HistoryState(unsupported = true)
                is HistoryResult.Failed -> current.copy(loading = false, failure = result.reason)
            }
        }
        when (result) {
            is HistoryResult.Loaded -> {
                fetchedFor = revision
                AppLog.d(LogArea.Hub) { "history loaded days=${result.history.daily?.size}" }
            }

            HistoryResult.Unsupported -> AppLog.i(LogArea.Hub, "history unsupported")

            is HistoryResult.Failed -> AppLog.w(LogArea.Hub, "history failed reason=${result.reason.logName()}")
        }
    }

    private companion object {
        val REFETCH_AFTER: Duration = Duration.ofMinutes(5)
        val RETRY_AFTER: Duration = Duration.ofSeconds(30)
    }
}
