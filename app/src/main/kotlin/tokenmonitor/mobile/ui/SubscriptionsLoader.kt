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
import tokenmonitor.mobile.core.hub.SubscriptionsResult
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.core.model.SubscriptionList
import tokenmonitor.mobile.core.sample.SampleSubscriptions
import tokenmonitor.mobile.data.HubSettings
import tokenmonitor.mobile.log.AppLog
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/** The hub's shared subscription list as Limits sees it. */
data class SubscriptionsState(
    val list: SubscriptionList? = null,
    val loading: Boolean = false,
    /** The last fetch failed; [list], if any, is an earlier copy. */
    val failure: ConnectionResult? = null,
    /** The hub is older than the shared list and answered `404`. */
    val unsupported: Boolean = false,
) {
    override fun toString(): String =
        "SubscriptionsState(records=${list?.subscriptions?.size}, loading=$loading, unsupported=$unsupported)"
}

/**
 * Fetches the shared subscription list only while Limits shows it (docs/research/hub-api.md, "`/api/subscriptions`"):
 * first when [want] is called, again when the snapshot's `subscriptionsUpdatedAt` moves, on pull to refresh, or after
 * a failure, then no sooner than [retryAfter] later. A list that was never written (`""`) is known to be empty without
 * a request. The copy lives in memory only and is dropped with its source.
 */
class SubscriptionsLoader(
    private val scope: CoroutineScope,
    private val retryAfter: Duration = RETRY_AFTER,
    private val fetch: suspend (HubSettings) -> SubscriptionsResult,
) {
    private val mutableState = MutableStateFlow(SubscriptionsState())
    val state: StateFlow<SubscriptionsState> = mutableState.asStateFlow()

    private var source: Source? = null
    private var fetchedFor: String? = null
    private var failedAt: Instant? = null
    private var pending: Job? = null

    /** [source]'s list is on screen while the snapshot carries [updatedAt]; [force] is pull to refresh. */
    fun want(source: Source, updatedAt: String?, force: Boolean = false) {
        if (source != this.source) forget(source)
        when (source) {
            Source.Sample -> if (force || mutableState.value.list == null) {
                mutableState.value = SubscriptionsState(SampleSubscriptions.create(LocalDate.now()))
            }

            is Source.Hub -> if (updatedAt == NEVER_WRITTEN) {
                pending?.cancel()
                fetchedFor = NEVER_WRITTEN
                mutableState.value = SubscriptionsState(SubscriptionList(NEVER_WRITTEN, emptyList()))
            } else {
                schedule(source, updatedAt, force)
            }

            Source.Loading, Source.Unset -> Unit
        }
    }

    /** Limits is no longer shown: a fetch that is waiting its turn is dropped; one under way finishes. */
    fun leave() {
        pending?.cancel()
        pending = null
    }

    /** The data source changed: the previous source's list must not be shown for the new one. */
    fun forget(source: Source?) {
        leave()
        this.source = source
        fetchedFor = null
        failedAt = null
        mutableState.value = SubscriptionsState()
    }

    private fun schedule(source: Source.Hub, updatedAt: String?, force: Boolean) {
        val current = mutableState.value
        val missing = current.list == null && !current.unsupported
        val moved = updatedAt != null && updatedAt != fetchedFor && current.list != null
        val due = !(current.loading || pending?.isActive == true) && (missing || moved || current.failure != null)
        if (!force && !due) return
        val wait = if (force) Duration.ZERO else retryWait()
        pending?.cancel()
        pending = scope.launch {
            delay(wait.toMillis())
            withContext(NonCancellable) { load(source, updatedAt) }
        }
    }

    private fun retryWait(): Duration {
        val failed = failedAt ?: return Duration.ZERO
        return Duration.between(Instant.now(), failed.plus(retryAfter)).coerceAtLeast(Duration.ZERO)
    }

    private suspend fun load(source: Source.Hub, updatedAt: String?) {
        if (this.source != source) return
        mutableState.update { it.copy(loading = true) }
        val result = fetch(source.settings)
        if (this.source != source) return
        failedAt = if (result is SubscriptionsResult.Failed) Instant.now() else null
        mutableState.update { current ->
            when (result) {
                is SubscriptionsResult.Loaded -> SubscriptionsState(result.list)
                SubscriptionsResult.Unsupported -> SubscriptionsState(unsupported = true)
                is SubscriptionsResult.Failed -> current.copy(loading = false, failure = result.reason)
            }
        }
        when (result) {
            is SubscriptionsResult.Loaded -> {
                fetchedFor = updatedAt
                AppLog.d(LogArea.Hub) { "subscriptions loaded records=${result.list.subscriptions.size}" }
            }

            SubscriptionsResult.Unsupported -> AppLog.i(LogArea.Hub, "subscriptions unsupported")

            is SubscriptionsResult.Failed -> AppLog.w(
                LogArea.Hub,
                "subscriptions failed reason=${result.reason.logName()}",
            )
        }
    }

    private companion object {
        const val NEVER_WRITTEN = ""
        val RETRY_AFTER: Duration = Duration.ofSeconds(30)
    }
}
